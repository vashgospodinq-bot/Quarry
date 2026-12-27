package quarry.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Новые визуальные эффекты в мире. */
@Environment(EnvType.CLIENT)
public class Extras {
   /** {x, y, z, время, поворот, сторона} */
   private static final List<double[]> STEPS = new ArrayList<>();
   /** {x, y, z, поворот тела, время} */
   private static final List<double[]> PHANTOMS = new ArrayList<>();
   /** {x, y, z, время, seed} */

   private static final List<double[]> BOLTS = new ArrayList<>();
   private static final Map<Integer, ArrayDeque<double[]>> SHOTS = new HashMap<>();
   private static double lastStepX;
   private static double lastStepZ;
   private static int stepSide = 1;
   private static int ticks = 0;
   private static int seed = 1;

   public static void init() {
      Habitat.init();
      WorldRenderEvents.AFTER_ENTITIES.register(Extras::render);
   }

   public static void onKill(double x, double y, double z) {
      long now = System.currentTimeMillis();
      seed++;
      if (Config.get("killfx") && Config.setting("killfx", "style") == 5) MotionEffects.ascend(x,y,z);
      if (Config.get("killfx") && Config.setting("killfx", "style") == 4) {
         BOLTS.add(new double[]{x, y, z, now, seed});
      }
   }

   public static void tick(MinecraftClient mc) {
      ClientPlayerEntity p = mc.player;
      EclipseWorld.tick(mc);Nova.tick(mc);More.tick(mc);
      Habitat.tick(mc);
      MotionEffects.tick(mc);
      AuroraEffects.tick(mc);
      Singularity.tick(mc);
      BusScene.tick(mc);
      if (p == null || mc.world == null) {
         Rain.close();
         STEPS.clear();
         PHANTOMS.clear();

         BOLTS.clear();
         SHOTS.clear();
         return;
      }

      ticks++;
      long now = System.currentTimeMillis();
      if ((Config.get("footsteps") || Config.get("footprints")) && p.isOnGround()) {
         double dx = p.getX() - lastStepX;
         double dz = p.getZ() - lastStepZ;
         if (dx * dx + dz * dz > 0.6) {
            lastStepX = p.getX();
            lastStepZ = p.getZ();
            stepSide = -stepSide;
            STEPS.add(new double[]{p.getX(), p.getY() + 0.02, p.getZ(), now, Math.atan2(dz, dx), stepSide,WeatherFX.ground(mc)});
         }
      }

      STEPS.removeIf(s -> now - s[3] > 3000.0);
      double moved = (p.getX() - p.lastX) * (p.getX() - p.lastX) + (p.getZ() - p.lastZ) * (p.getZ() - p.lastZ);
      if (Config.get("phantom") && ticks % 3 == 0 && (moved > 0.03 || !p.isOnGround())) {
         PHANTOMS.add(new double[]{p.getX(), p.getY(), p.getZ(), Math.toRadians(p.bodyYaw), now});
      }

      PHANTOMS.removeIf(s -> now - s[4] > 600.0);
      if (Config.get("projtrails")) {
         for (Entity e : mc.world.getEntities()) {
            if (e instanceof ProjectileEntity) {
               double ex = e.getX() - e.lastX;
               double ey = e.getY() - e.lastY;
               double ez = e.getZ() - e.lastZ;
               if (ex * ex + ey * ey + ez * ez > 0.01) {
                  ArrayDeque<double[]> q = SHOTS.computeIfAbsent(e.getId(), k -> new ArrayDeque<>());
                  q.addLast(new double[]{e.getX(), e.getY() + e.getHeight() / 2.0, e.getZ(), now});
               }
            }
         }
      }

      for (Iterator<ArrayDeque<double[]>> it = SHOTS.values().iterator(); it.hasNext();) {
         ArrayDeque<double[]> q = it.next();

         while (!q.isEmpty() && now - q.peekFirst()[3] > 900.0) {
            q.pollFirst();
         }

         if (q.isEmpty()) {
            it.remove();
         }
      }
   }

   private static void render(WorldRenderContext ctx) {
      MinecraftClient mc = MinecraftClient.getInstance();
      FrameTest.frame(mc);
      VertexConsumerProvider consumers = ctx.consumers();
      MatrixStack ps = ctx.matrices();
      if (mc.world == null || mc.player == null || consumers == null || ps == null) {
         return;
      }

      Vec3d cam = net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
      float pt = mc.getRenderTickCounter().getTickProgress(false);
      long now = System.currentTimeMillis();
      double t = (now % 1000000L) / 1000.0;
      ClientPlayerEntity p = mc.player;
      boolean third = !mc.options.getPerspective().isFirstPerson();
      double px = MathHelper.lerp((double)pt, p.lastX, p.getX()) - cam.x;
      double py = MathHelper.lerp((double)pt, p.lastY, p.getY()) - cam.y;
      double pz = MathHelper.lerp((double)pt, p.lastZ, p.getZ()) - cam.z;

      ps.push();
      // картинка неба рисуется первой (обычное смешивание), остальное свечение поверх
      long measure=ReleaseTools.sample();
      Rain.draw(mc,cam,ps.peek().getPositionMatrix(),pt);ReleaseTools.finish(0,measure);
      Sky.dome(mc, consumers, ps.peek().getPositionMatrix(), net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getYaw(), net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getPitch(), pt, t);
      Gfx.begin(consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads()), ps.peek().getPositionMatrix(),
            net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getYaw(), net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getPitch());

      Gfx.decoration=Ledger.decor();
      Horizon.draw(mc,cam,t);
      measure=ReleaseTools.sample();
      ClimateFX.draw(mc,cam);ReleaseTools.finish(1,measure);measure=ReleaseTools.sample();
      StormArt.draw(mc,cam,t,px,py,pz,third);
      Gfx.decoration=1;
      MotionPack.draw(mc,cam,t,px,py,pz,third);
      FieldLife.render(mc,cam,t,px,py,pz,third);
      BeyondFx.draw(mc,cam,t,px,py,pz,third);ReleaseTools.finish(2,measure);
      ClimateFX.flight(mc,px,py,pz,third);
      Sky.render(mc, pt, t);
      EclipseWorld.draw(mc,cam,t);FieldVisuals.draw(mc,cam);
      Vfx.render(cam, pt);
      MotionEffects.render(p, cam, px, py, pz, pt, third);
      AuroraEffects.draw(cam,px,py,pz,pt,third);
      Singularity.draw(cam,px,py,pz,t,third);
      OrbitFX.impacts(cam,mc.world);Atmosphere.draw(cam,t);
      Nova.draw(cam,px,py,pz,third,t);
      WeatherFX.draw(mc,cam,t,px,py,pz,third);
      measure=ReleaseTools.sample();Habitat.draw(mc,cam,pt);ReleaseTools.finish(3,measure);
      Armory.trail(mc,px,py,pz,pt,third);
      Flair.world(cam, mc, pt, t, px, py, pz, p.getHeight(), third);
      if (Config.get("footsteps") || Config.get("footprints")) {
         footsteps(cam, now);
      }

      if (third && Config.get("magiccircle")) {
         magicCircle(px, py + 0.03, pz, t);
      }

      if (third && Config.get("phantom")) {
         phantoms(cam, now);
      }

      if (third && Config.get("dragon")) {
         dragons(px, py, pz, t, third);
      }

      if (Config.get("fireflies")) {
         fireflies(cam, px, py, pz, t);
      }

      if (Config.get("projtrails")) {
         shots(cam, now);
      }

      if (Config.get("bladetrail")) {
         bladeTrail(mc, pt, px, py, pz, third);
      }

      More.world(cam, pt, t, px, py, pz, p.getHeight(), third);
      if (Config.get("sakura")) {
         Gfx.layer(consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads()));
         More.solid(cam, t, px, py, pz, p.getHeight(), third);
         Gfx.layer(consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads()));
      }

      if (!BOLTS.isEmpty()) {
         Gfx.layer(consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads()));
         Gfx.dark=Config.setting("killfx","color")==6;
         bolts(cam, now);
         Gfx.dark = false;
      }

      BusScene.draw(cam,ps.peek().getPositionMatrix(),consumers);
      ps.pop();
   }

   private static void footsteps(Vec3d cam, long now) {
      for (double[] s : STEPS) {
         float a = (float)Math.max(0.0, 1.0 - (now - s[3]) / 3000.0);
         double c = Math.cos(s[4]);
         double sn = Math.sin(s[4]);
         double x = s[0] - cam.x - sn * 0.16 * s[5];
         double z = s[2] - cam.z + c * 0.16 * s[5];
         double y = s[1] - cam.y;
         if(Config.get("footprints")){
            int mode=Config.setting("footprints","style");
            if(mode==0)WeatherFX.print(x,y,z,c,sn,(int)s[6],a);
            else Atmosphere.step(mode,x,y,z,a);
         }
         if(!Config.get("footsteps"))continue;
         int col = Gfx.color("footsteps", a);
         Gfx.flat(x - c * 0.13, z - sn * 0.13, x + c * 0.13, z + sn * 0.13, y, 0.11, col, a * 0.85F);
         Gfx.ring(x, y, z, 0.18 + 0.2 * (1.0 - a), 0.04, col, a * 0.35F);
      }
   }

   private static void magicCircle(double x, double y, double z, double t) {
      double r = Config.setting("magiccircle", "size") / 10.0;
      double rot = t * 0.6;
      int c0 = Gfx.color("magiccircle", 0.0);
      int c1 = Gfx.color("magiccircle", 1.0);
      Gfx.ring(x, y, z, r, 0.05, c0, 0.8F);
      Gfx.ring(x, y, z, r * 0.86, 0.025, c1, 0.6F);
      Gfx.ring(x, y, z, r * 0.42, 0.035, c0, 0.7F);

      // два треугольника навстречу друг другу
      for (int tri = 0; tri < 2; tri++) {
         double base = (tri == 0 ? rot : -rot + Math.PI / 3.0);
         int col = tri == 0 ? c0 : c1;

         for (int i = 0; i < 3; i++) {
            double a0 = base + i * Math.PI * 2.0 / 3.0;
            double a1 = base + (i + 1) * Math.PI * 2.0 / 3.0;
            Gfx.flat(x + Math.cos(a0) * r * 0.86, z + Math.sin(a0) * r * 0.86,
                  x + Math.cos(a1) * r * 0.86, z + Math.sin(a1) * r * 0.86, y, 0.03, col, 0.65F);
         }
      }

      for (int i = 0; i < 24; i++) {
         double a = -rot * 1.5 + i * Math.PI / 12.0;
         double in = r * (i % 3 == 0 ? 1.07 : 1.1);
         double out = r * (i % 3 == 0 ? 1.28 : 1.18);
         Gfx.flat(x + Math.cos(a) * in, z + Math.sin(a) * in, x + Math.cos(a) * out, z + Math.sin(a) * out, y, 0.028, c1, 0.6F);
      }

      for (int i = 0; i < 6; i++) {
         double a = rot + i * Math.PI / 3.0;
         Gfx.glow(x + Math.cos(a) * r, y + 0.05, z + Math.sin(a) * r, 0.12, c1, 0.8F);
      }
   }

   private static void phantoms(Vec3d cam, long now) {
      for (double[] s : PHANTOMS) {
         double age = (now - s[4]) / 600.0;
         if (age < 0.15 || age > 1.0) {
            continue;
         }

         float a = (float)(1.0 - age) * 0.5F;
         int col = Gfx.color("phantom", age);
         double x = s[0] - cam.x;
         double y = s[1] - cam.y;
         double z = s[2] - cam.z;
         double sx = -Math.cos(s[3]);
         double sz = -Math.sin(s[3]);
         // ноги, туловище, руки, голова
         Gfx.line(x + sx * 0.13, y, z + sz * 0.13, x + sx * 0.12, y + 0.75, z + sz * 0.12, 0.14, 0.14, col, a, a);
         Gfx.line(x - sx * 0.13, y, z - sz * 0.13, x - sx * 0.12, y + 0.75, z - sz * 0.12, 0.14, 0.14, col, a, a);
         Gfx.line(x, y + 0.75, z, x, y + 1.38, z, 0.3, 0.3, col, a, a);
         Gfx.line(x + sx * 0.36, y + 0.75, z + sz * 0.36, x + sx * 0.34, y + 1.36, z + sz * 0.34, 0.12, 0.12, col, a, a);
         Gfx.line(x - sx * 0.36, y + 0.75, z - sz * 0.36, x - sx * 0.34, y + 1.36, z - sz * 0.34, 0.12, 0.12, col, a, a);
         Gfx.glow(x, y + 1.62, z, 0.33, col, a);
      }
   }

   private static void dragons(double x, double y, double z, double t, boolean third) {
      for (int d = 0; d < 2; d++) {
         double head = t * 2.0 + d * Math.PI;
         double[] prev = null;

         for (int k = 0; k <= 34; k++) {
            double a = head - k * 0.09;
            double r = 1.15 + 0.18 * Math.sin(a * 2.0);
            double wave = Math.sin(a * 3.0 + d) * 0.12;
            double[] cur = new double[]{
               x + Math.cos(a) * r,
               y + (third ? 1.0 : 0.6) + Math.sin(a * 0.7 + d * Math.PI) * 0.6 + wave,
               z + Math.sin(a) * r
            };
            double f = k / 34.0;
            int col = Gfx.color("dragon", d * 0.6 + f * 0.4);
            if (prev != null) {
               double w = 0.16 * (1.0 - f) + 0.015;
               Gfx.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], w, w, col,
                     (float)(0.85 * (1.0 - f)), (float)(0.85 * (1.0 - f)));
               if (k % 5 == 0) {
                  Gfx.line(cur[0], cur[1], cur[2], cur[0], cur[1] + 0.3 * (1.0 - f), cur[2], 0.05, 0.005, col, 0.7F, 0.0F);
               }
            } else {
               Gfx.glow(cur[0], cur[1], cur[2], 0.3, col, 0.8F);
               Gfx.glow(cur[0], cur[1], cur[2], 0.09, 0xFFFFFFFF, 1.0F);
               double tx = -Math.sin(a);
               double tz = Math.cos(a);

               for (int s = -1; s <= 1; s += 2) {
                  Gfx.line(cur[0], cur[1], cur[2], cur[0] - tx * 0.3 + Math.cos(a) * 0.14 * s,
                        cur[1] + 0.24, cur[2] - tz * 0.3 + Math.sin(a) * 0.14 * s, 0.05, 0.005, col, 0.9F, 0.1F);
               }
            }

            prev = cur;
         }
      }
   }

   /** Светлячки привязаны к клеткам мира: идёшь вперёд, и они остаются позади. */
   private static void fireflies(Vec3d cam, double px, double py, double pz, double t) {
      var level=MinecraftClient.getInstance().world;
      float night=(float)Math.clamp(-Math.sin((level.getTimeOfDay()%24000L)*Math.PI/12000)*4,0,1);
      if(night==0)return;
      int per = Math.max(1, Config.budget(Config.setting("fireflies", "count")) / 28);
      More.cells(cam, px, pz, 4.0, 12.0, per, 11, (wx, wz, h, fade) -> {
         double[] r = More.random(h);
         double x = wx + Math.sin(t * 0.5 + r[0] * 6.0) * 0.9 - cam.x;
         double z = wz + Math.cos(t * 0.4 + r[1] * 6.0) * 0.9 - cam.z;
         double wy = More.wrap(r[2] * 5.0 + Math.sin(t * 0.9 + r[3] * 6.0) * 0.4, cam.y + py - 0.5, 5.0);
         double u = (wy - (cam.y + py - 0.5)) / 5.0;
         float a = (float)(fade * Math.min(1.0, Math.sin(Math.PI * u) * 2.5));
         float blink = (float)(0.55 + 0.45 * Math.sin(t * (1.5 + r[4] * 2.0) + r[0] * 9.0)) * a;
         int col = Gfx.color("fireflies", r[5]);
         blink*=night;
         for(int j=1;j<=3;j++){
            double prev=t-j*.1;
            Gfx.glow(wx+Math.sin(prev*.5+r[0]*6)*.9-cam.x,wy-cam.y-.02*j,wz+Math.cos(prev*.4+r[1]*6)*.9-cam.z,.045,col,blink*(4-j)*.12F);
         }
         Gfx.glow(x, wy - cam.y, z, 0.16, col, 0.45F * blink);
         Gfx.glow(x, wy - cam.y, z, 0.035, 0xFFFFFFFF, blink);
      });
   }

   private static void shots(Vec3d cam, long now) {
      for (ArrayDeque<double[]> q : SHOTS.values()) {
         double[] prev = null;

         for (double[] c : q) {
            if (prev != null) {
               float a0 = (float)Math.max(0.0, 1.0 - (now - prev[3]) / 900.0);
               float a1 = (float)Math.max(0.0, 1.0 - (now - c[3]) / 900.0);
               int col = Gfx.color("projtrails", a1);
               Gfx.line(prev[0] - cam.x, prev[1] - cam.y, prev[2] - cam.z, c[0] - cam.x, c[1] - cam.y, c[2] - cam.z,
                     0.14 * a0, 0.14 * a1, col, a0 * 0.9F, a1 * 0.9F);
            }

            prev = c;
         }
      }
   }

   private static void bladeTrail(MinecraftClient mc, float pt, double px, double py, double pz, boolean third) {
      ClientPlayerEntity p = mc.player;
      float swing = p.getHandSwingProgress(pt);
      if (swing <= 0.01F) {
         return;
      }

      ItemStack stack = p.getMainHandStack();
      if (Config.setting("bladetrail", "weapons") == 1 && !stack.isIn(ItemTags.SWORDS) && !(stack.getItem() instanceof AxeItem)) {
         return;
      }

      float fade = (float)Math.sin(Math.PI * swing);
      double lead = Math.min(1.0, swing * 1.6);
      double yaw = Math.toRadians(p.getYaw(pt));
      double[] prev = null;

      for (int k = 0; k <= 20; k++) {
         double f = k / 20.0;
         double u = Math.max(0.0, lead - f * 0.6);
         double ang = 0.25 + u * 2.6;
         double[] c;
         if (!third) {
            double r = Math.cos(ang) * 0.75;
            double up = Math.sin(ang) * 0.45 - 0.22;
            c = new double[]{
               Gfx.fx * 1.15 + Gfx.rx * r + Gfx.ux * up,
               Gfx.fy * 1.15 + Gfx.ry * r + Gfx.uy * up,
               Gfx.fz * 1.15 + Gfx.rz * r + Gfx.uz * up
            };
         } else {
            double a = yaw + Math.PI / 2.0 - 1.4 + u * 2.8;
            c = new double[]{px + Math.cos(a) * 1.3, py + 1.3 - u * 0.5, pz + Math.sin(a) * 1.3};
         }

         if (prev != null) {
            float a = (float)(1.0 - f) * fade;
            int col = Gfx.color("bladetrail", f);
            double w = 0.11 * (1.0 - f) + 0.01;
            Gfx.line(prev[0], prev[1], prev[2], c[0], c[1], c[2], w, w, col, a * 0.85F, a * 0.85F);
            Gfx.line(prev[0], prev[1], prev[2], c[0], c[1], c[2], w * 0.25, w * 0.25, 0xFFFFFFFF, a * 0.8F, a * 0.8F);
         }

         prev = c;
      }
   }

   /** Непрозрачный чёрный диск лицом к камере. */
   private static void bolts(Vec3d cam, long now) {
      for (Iterator<double[]> it = BOLTS.iterator(); it.hasNext();) {
         double[] b = it.next();
         double age = (now - b[3]) / 1100.0;
         if (age >= 1.0) {
            it.remove();
            continue;
         }

         float a = (float)Math.pow(1.0 - age, 1.5);
         double x = b[0] - cam.x;
         double y = b[1] - cam.y - 0.9;
         double z = b[2] - cam.z;
         int s = (int)b[4] * 97 + (int)(age * 9.0);
         int col = Gfx.color("killfx", 0.3);
         if (age < 0.55) {
            double cx = x;
            double cy = y;
            double cz = z;

            for (int i = 1; i <= 14; i++) {
               double nx = x + (Gfx.rnd(s + i, 1) - 0.5) * 1.3;
               double ny = y + i * 1.0;
               double nz = z + (Gfx.rnd(s + i, 2) - 0.5) * 1.3;
               Gfx.line(cx, cy, cz, nx, ny, nz, 0.3, 0.3, col, a * 0.7F, a * 0.7F);
               Gfx.line(cx, cy, cz, nx, ny, nz, 0.06, 0.06, 0xFFFFFFFF, a, a);
               if (i % 4 == 0) {
                  Gfx.line(nx, ny, nz, nx + (Gfx.rnd(s + i, 3) - 0.5) * 3.0, ny - 1.2,
                        nz + (Gfx.rnd(s + i, 4) - 0.5) * 3.0, 0.14, 0.01, col, a * 0.8F, 0.0F);
               }

               cx = nx;
               cy = ny;
               cz = nz;
            }
         }

         Gfx.glow(x, y + 0.5, z, 1.6 * (1.0 - age) + 0.3, col, a * 0.7F);
         Gfx.ring(x, y + 0.04, z, 0.3 + age * 3.0, 0.2, col, a * 0.8F);
         double reach = Math.min(1.0, age * 5.0);

         for (int i = 0; i < 9; i++) {
            double ang = i * 0.698 + Gfx.rnd((int)b[4], i);
            double cx = x;
            double cz = z;

            for (int k = 1; k <= 5; k++) {
               double r = k * 0.5 * reach;
               double j = (Gfx.rnd((int)b[4] + i, k) - 0.5) * 0.45;
               double nx = x + Math.cos(ang + j) * r;
               double nz = z + Math.sin(ang + j) * r;
               Gfx.flat(cx, cz, nx, nz, y + 0.03, 0.07 * (1.0 - k / 7.0), col, a);
               cx = nx;
               cz = nz;
            }
         }
      }
   }
}
