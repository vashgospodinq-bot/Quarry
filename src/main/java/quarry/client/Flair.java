package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Семь новых визуальных функций:
 * Loot Beams, Energy Shield, Glitter Dust, Thunder Sky (мир),
 * Damage Flash, Radar (экран), Rainbow (см. Sky).
 */
@Environment(EnvType.CLIENT)
final class Flair {
   private static long boltAt = -100000L;
   private static long nextBolt = 0L;
   private static int boltSeed = 1;
   private static double boltAz = 0.0;
   private static float hurtFade = 0.0F;

   // ---------------------------------------------------------------- мир (аддитивный слой)

   static void world(Vec3d cam, MinecraftClient mc, float pt, double t, double px, double py, double pz, double h, boolean third) {
      if (Config.get("lootbeams")) {
         lootBeams(cam, mc, pt, t);
      }

      if (third && Config.get("shield")) {
         shield(px, py, pz, h, t);
      }

      if (Config.get("glitter")) {
         glitter(cam, py, px, pz, t);
      }
   }

   /** Световые столбы над выпавшими предметами, цвет по редкости. */
   private static void lootBeams(Vec3d cam, MinecraftClient mc, float pt, double t) {
      int min = Config.setting("lootbeams", "min");
      int count = 0;

      for (Entity e : mc.world.getEntities()) {
         if (!(e instanceof ItemEntity)) {
            continue;
         }

         ItemEntity item = (ItemEntity)e;
         int rar = item.getStack().getRarity().ordinal();
         if (rar < min) {
            continue;
         }

         double x = MathHelper.lerp((double)pt, e.lastX, e.getX()) - cam.x;
         double y = MathHelper.lerp((double)pt, e.lastY, e.getY()) - cam.y;
         double z = MathHelper.lerp((double)pt, e.lastZ, e.getZ()) - cam.z;
         if (x * x + y * y + z * z > 48.0 * 48.0) {
            continue;
         }

         if (++count > 48) {
            break;
         }

         int col = rar == 0 ? 0xFFDDE6F5 : rar == 1 ? 0xFFFFE27A : rar == 2 ? 0xFF59D4FF : 0xFFD45BFF;
         float pulse = (float)(0.75 + 0.25 * Math.sin(t * 3.0 + e.getId()));
         Gfx.line(x, y + 0.1, z, x, y + 2.8, z, 0.10, 0.015, col, 0.7F * pulse, 0.0F);
         Gfx.glow(x, y + 0.3, z, 0.38, col, 0.42F * pulse);
      }
   }

   private static double[] spherePoint(double px, double cy, double pz, double rad, double az, double el) {
      return new double[]{px + rad * Math.cos(el) * Math.cos(az), cy + rad * Math.sin(el) * 1.15, pz + rad * Math.cos(el) * Math.sin(az)};
   }

   /** Энергетический купол: сетка из колец и меридианов с бегущим бликом. */
   private static void shield(double px, double py, double pz, double h, double t) {
      double cy = py + h * 0.5;
      double rad = 1.0 + 0.03 * Math.sin(t * 3.0);
      int rings = 5;
      int meridians = 10;

      for (int i = 1; i <= rings; i++) {
         double el = -Math.PI / 2.0 + Math.PI * i / (rings + 1);
         double[] prev = null;

         for (int k = 0; k <= 24; k++) {
            double[] cur = spherePoint(px, cy, pz, rad, k * Math.PI / 12.0 + t * 0.2, el);
            if (prev != null) {
               Gfx.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], 0.014, 0.014, Gfx.color("shield", i / (double)rings), 0.42F, 0.42F);
            }

            prev = cur;
         }
      }

      for (int m = 0; m < meridians; m++) {
         double az = m * Math.PI * 2.0 / meridians + t * 0.3;
         double[] prev = null;

         for (int k = 0; k <= 16; k++) {
            double[] cur = spherePoint(px, cy, pz, rad, az, -Math.PI / 2.0 + k * Math.PI / 16.0);
            if (prev != null) {
               Gfx.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], 0.012, 0.012, Gfx.color("shield", m / (double)meridians), 0.32F, 0.32F);
            }

            prev = cur;
         }
      }

      // бегущий блик
      double scan = Math.sin(t * 1.3) * 1.1;
      double sy = cy + rad * Math.sin(scan) * 1.15;
      Gfx.ring(px, sy, pz, rad * Math.cos(scan), 0.05, Gfx.color("shield", 0.5), 0.55F);
   }

   /** Мерцающая пыль вокруг камеры. */
   private static void glitter(Vec3d cam, double py, double px, double pz, double t) {
      int per = Config.setting("glitter", "density");
      More.cells(cam, px, pz, 2.5, 9.0, per, 91, (wx, wz, hs, fade) -> {
         double[] r = More.random(hs);
         double base = cam.y + py - 1.0;
         double wy = More.wrap(r[2] * 6.0 + t * (0.04 + r[3] * 0.07), base, 6.0);
         double x = wx + Math.sin(t * 0.6 + r[0] * 6.0) * 0.3 - cam.x;
         double z = wz + Math.cos(t * 0.5 + r[1] * 6.0) * 0.3 - cam.z;
         float tw = (float)Math.max(0.0, Math.sin(t * (2.0 + r[4] * 4.0) + r[0] * 20.0));
         float al = (float)(fade * tw * tw);
         Gfx.glow(x, wy - cam.y, z, 0.03 + r[5] * 0.04, Gfx.color("glitter", r[5]), al);
      });
   }

   // ---------------------------------------------------------------- гроза

   private static float pulse(long age) {
      if (age < 0L || age > 520L) {
         return 0.0F;
      }

      if (age < 80L) {
         return 1.0F;
      }

      if (age < 150L) {
         return 0.15F;
      }

      if (age < 240L) {
         return 0.95F;
      }

      return Math.max(0.0F, 1.0F - (age - 240L) / 280.0F);
   }

   /** Далёкие молнии на небе. */
   static void thunder(MinecraftClient mc, double r, float pt) {
      if (Config.setting("thunder", "rain") == 1 && !Config.get("rain") && mc.world.getRainGradient(pt) < 0.3F) {
         return;
      }

      long now = System.currentTimeMillis();
      if (now >= nextBolt) {
         boltAt = now;
         boltSeed++;
         boltAz = Gfx.rnd(boltSeed, 71) * 6.283;
         int freq = Config.setting("thunder", "freq");
         nextBolt = now + (long)((9500.0 - freq * 800.0) * (0.5 + Gfx.rnd(boltSeed, 72)));
      }

      float a = pulse(now - boltAt);
      if (a <= 0.01F) {
         return;
      }

      int col = Gfx.color("thunder", 0.0);
      double el = 1.1;
      double az = boltAz;
      double[] prev = Sky.dir(az, el, r);
      Gfx.glow(prev[0], prev[1], prev[2], r * 0.12, col, 0.16F * a);
      int segs = 16;
      double[] branchFrom = null;

      for (int k = 1; k <= segs; k++) {
         el = 1.1 - 1.08 * k / segs;
         az += (Gfx.rnd(boltSeed * 31 + k, 73) - 0.5) * 0.07;
         double[] cur = Sky.dir(az, el, r);
         double fat = r * 0.0085 * (1.0 - 0.5 * k / segs);
         Gfx.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], fat, fat * 0.9, 0xFFFFFFFF, a, a);
         Gfx.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], fat * 3.0, fat * 2.7, col, a * 0.5F, a * 0.5F);
         Gfx.glow(cur[0], cur[1], cur[2], r * 0.035, col, 0.12F * a);
         if (k == 5 || k == 10) {
            branchFrom = cur;
            double baz = az;
            double bel = el;
            double[] bp = branchFrom;

            for (int b = 1; b <= 4; b++) {
               baz += (Gfx.rnd(boltSeed * 17 + k * 5 + b, 74) - 0.35) * 0.1 * (k == 5 ? 1.0 : -1.0);
               bel -= 0.06;
               double[] bc = Sky.dir(baz, bel, r);
               Gfx.line(bp[0], bp[1], bp[2], bc[0], bc[1], bc[2], fat * 0.6, fat * 0.4, col, a * 0.8F, a * 0.5F);
               bp = bc;
            }
         }

         prev = cur;
      }
   }

   /** Яркость белой вспышки на экране от молнии: 0..1. */
   static float flash() {
      if (!Config.get("thunder")) {
         return 0.0F;
      }

      return pulse(System.currentTimeMillis() - boltAt);
   }

   // ---------------------------------------------------------------- экран

   private static void edge(DrawContext ctx, int sw, int sh, int rgb, float power) {
      int bands = 14;

      for (int i = 0; i < bands; i++) {
         float f = 1.0F - (float)i / bands;
         int a = Math.min(255, (int)(power * f * f));
         if (a < 1) {
            continue;
         }

         int col = a << 24 | rgb & 0xFFFFFF;
         int in = i * 3;
         ctx.fill(in, in, sw - in, in + 3, col);
         ctx.fill(in, sh - in - 3, sw - in, sh - in, col);
         ctx.fill(in, in + 3, in + 3, sh - in - 3, col);
         ctx.fill(sw - in - 3, in + 3, sw - in, sh - in - 3, col);
      }
   }

   static void hud(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
      ClientPlayerEntity p = mc.player;
      if (p == null || mc.world == null) {
         return;
      }

      float hurt = p.hurtTime > 0 ? Math.min(1.0F, p.hurtTime / 10.0F) : 0.0F;
      hurtFade += (hurt - hurtFade) * 0.4F;
      if (Config.get("dmgflash") && hurtFade > 0.02F) {
         edge(ctx, sw, sh, Gfx.color("dmgflash", 0.0), Config.setting("dmgflash", "power") * 3.0F * hurtFade);
      }

      float fl = flash();
      if (fl > 0.01F) {
         int a = (int)(fl * Config.setting("thunder", "flash") * 0.8F);
         if (a > 0) {
            ctx.fill(0, 0, sw, sh, Math.min(255, a) << 24 | 0xFFFFFF);
         }
      }

      if (Config.get("radar")) {
         radar(ctx, mc, p, sw, sh);
      }
   }

   /** Круглый радар: игроки, враги и звери вокруг, верх = куда вы смотрите. */
   private static void radar(DrawContext ctx, MinecraftClient mc, ClientPlayerEntity p, int sw, int sh) {
      int size = Config.setting("radar", "size");
      int corner = Config.setting("radar", "corner");
      int range = Config.setting("radar", "range");
      int show = Config.setting("radar", "show");
      int x = corner == 0 || corner == 2 ? 10 : sw - size - 10;
      int y = corner == 0 || corner == 1 ? 40 : sh - size - 44;
      Hud.widget("radar",x,y,size,size,()->{
         int cx = x + size / 2;
         int cy = y + size / 2;
         int inner = size / 2 - 5;

         Ui.glass(ctx, x, y, size, size, size / 2);
         ctx.fill(cx, y + 6, cx + 1, y + size - 6, 0x28FFFFFF);
         ctx.fill(x + 6, cy, x + size - 6, cy + 1, 0x28FFFFFF);

         double yaw = Math.toRadians(p.getYaw());
         double fx = -Math.sin(yaw);
         double fz = Math.cos(yaw);
         double rx = -Math.cos(yaw);
         double rz = -Math.sin(yaw);

         for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity) || e == p || !e.isAlive()) {
               continue;
            }

            boolean player = e instanceof PlayerEntity;
            boolean hostile = e instanceof HostileEntity;
            if(show==3 && (!player || !Friends.is(e.getName().getString())))continue;
            if (show == 0 && !player || show == 1 && !player && !hostile) {
               continue;
            }

            double dx = e.getX() - p.getX();
            double dz = e.getZ() - p.getZ();
            double u = dx * rx + dz * rz;
            double v = dx * fx + dz * fz;
            double d = Math.sqrt(u * u + v * v);
            if (d > range) {
               continue;
            }

            int dotX = cx + (int)Math.round(u / range * inner);
            int dotY = cy - (int)Math.round(v / range * inner);
            int col;
            int s;
            if (player) {
               boolean friend = false;
               String name = e.getName().getString();

               for (String f : Friends.all()) {
                  if (f.equalsIgnoreCase(name)) {
                     friend = true;
                     break;
                  }
               }

               if(show==3)Ui.draw(ctx,mc.textRenderer,Math.round(d)+"m",dotX+3,dotY-4,0xffadffdc,true);
               col = friend ? 0xFF5CFF8A : 0xFFFFFFFF;
               s = 2;
            } else if (hostile) {
               col = 0xFFFF4B4B;
               s = 1;
            } else {
               col = 0xFF8FA0B8;
               s = 1;
            }

            ctx.fill(dotX - s, dotY - s, dotX + s + 1, dotY + s + 1, col);
         }

         // вы: стрелка в центре
         int acc = Config.uiAccent();
         ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, acc);
         ctx.fill(cx, cy - 3, cx + 1, cy - 1, acc);
      });
   }
}
