package quarry.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class Hitbox {
   private static final int GHOSTS = 0;
   private static final int DIAMOND = 1;
   private static final int DIAMONDS = 2;
   private static final int HALO = 3;
   private static final int ORBS = 4;
   private static final int DASHED = 5;
   private static final int SOLID = 6;
   private static final int GHOST_V2 = 7;
   private static final List<Hitbox.Item> ITEMS = new ArrayList<>();
   private static double RX;
   private static double RY;
   private static double RZ;
   private static double UX;
   private static double UY;
   private static double UZ;
   private static float espHp = 1.0F;
   private static int lastId = -1;
   private static long since = 0L;

   public static void init() {
      WorldRenderEvents.AFTER_ENTITIES.register(Hitbox::render);
   }

   private static int colorOf(int choice) {
      switch (choice) {
         case 1:
            return -1;
         case 2:
            return -46261;
         case 3:
            return -11804548;
         default:
            return Config.accent();
      }
   }

   static int espColor(int choice, double phase) {
      int n = Config.THEME_COLORS.length;
      if (choice <= 0) {
         return Config.accent();
      } else if (choice <= n) {
         return Config.THEME_COLORS[choice - 1];
      } else if (choice == n + 1) {
         return -1;
      } else if (choice == n + 3) {
         return Ui.lerp(-46261, -8593270, espHp);
      } else {
         float h = (float)(((double)System.currentTimeMillis() / 5000.0 + phase) % 1.0);
         return hsv(h, 0.62F, 1.0F);
      }
   }

   private static int hsv(float h, float s, float v) {
      float hh = (h - (float)Math.floor((double)h)) * 6.0F;
      int i = (int)Math.floor((double)hh);
      float f = hh - (float)i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - f * s);
      float t = v * (1.0F - (1.0F - f) * s);
      float r;
      float g;
      float b;
      switch (i % 6) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return 0xFF000000 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
   }

   private static void render(WorldRenderContext ctx) {
      boolean boxes = Config.get("hitbox");
      boolean esp = Config.get("target_esp");
      if (boxes || esp) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null && mc.player != null) {
            VertexConsumerProvider consumers = ctx.consumers();
            MatrixStack ps = ctx.matrices();
            if (consumers != null && ps != null) {
               Vec3d cam = net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
               float pt = mc.getRenderTickCounter().getTickProgress(false);
               LivingEntity target = null;
               float fade = 0.0F;
               if (esp) {
                  LivingEntity c = Combat.target;
                  long now = System.currentTimeMillis();
                  if (c != null && c.isAlive() && c != mc.player) {
                     if (c.getId() != lastId) {
                        lastId = c.getId();
                        since = now;
                     }

                     long gone = now - Combat.seenMs();
                     float fadeOut = gone < 900L ? 1.0F : Math.max(0.0F, 1.0F - (float)(gone - 900L) / 600.0F);
                     float fadeIn = Math.min(1.0F, (float)(now - since) / 250.0F);
                     fade = fadeOut * fadeIn;
                     fade = fade * fade * (3 - 2 * fade);
                     target = c;
                  } else {
                     lastId = -1;
                  }
               }

               if (target != null) {
                  espHp = Math.max(0.0F, Math.min(1.0F, target.getHealth() / Math.max(1.0F, target.getMaxHealth())));
               }

               int style = Config.setting("target_esp", "style");
               boolean boxStyle = style == 5 || style == 6;
               if (boxes || target != null && boxStyle) {
                  VertexConsumer vc = consumers.getBuffer(net.minecraft.client.render.RenderLayers.lines());
                  ps.push();
                  ps.translate(-cam.x, -cam.y, -cam.z);
                  if (boxes) {
                     int which = Config.setting("hitbox", "target");
                     double range = (double)Config.setting("hitbox", "range");
                     float alpha = (float)Config.setting("hitbox", "alpha") / 100.0F;
                     int col = colorOf(Config.setting("hitbox", "color"));
                     float r = (float)(col >> 16 & 0xFF) / 255.0F;
                     float g = (float)(col >> 8 & 0xFF) / 255.0F;
                     float b = (float)(col & 0xFF) / 255.0F;

                     for (Entity e : mc.world.getEntities()) {
                        if ((e != mc.player || !mc.options.getPerspective().isFirstPerson()) && !(e.squaredDistanceTo(mc.player) > range * range)) {
                           boolean isPlayer = e instanceof PlayerEntity;
                           if ((which != 0 || isPlayer) && (which != 1 || e instanceof LivingEntity && !isPlayer)) {
                              Lines.box(ps, vc, movedBox(e, pt), r, g, b, alpha);
                           }
                        }
                     }
                  }

                  if (target != null && boxStyle && fade > 0.01F) {
                     boxEsp(ps, vc, target, pt, style == 5, fade);
                  }

                  ps.pop();
               }

               if (target != null && !ScanLayer.on(style) && !boxStyle && fade > 0.01F) {
                  glowEsp(ctx, ps, consumers, cam, target, pt, style, fade);
               }
            }
         }
      }
   }

   private static void boxEsp(MatrixStack ps, VertexConsumer vc, LivingEntity t, float pt, boolean dashed, float fade) {
      int col = espColor(Config.setting("target_esp", "color"), 0.0);
      float r = (float)(col >> 16 & 0xFF) / 255.0F;
      float g = (float)(col >> 8 & 0xFF) / 255.0F;
      float b = (float)(col & 0xFF) / 255.0F;
      Box box = movedBox(t, pt).expand(0.05);
      double dash = (double)Config.setting("target_esp", "dash") / 100.0;
      double phase = (double)(System.currentTimeMillis() % 100000L) / 1000.0 * (double)Config.setting("target_esp", "speed") * 0.05;
      if (dashed) {
         dashedBox(ps, vc, box.expand(0.06), r, g, b, 0.3F * fade, dash * 1.6, dash * 0.8, phase);
         dashedBox(ps, vc, box, r, g, b, fade, dash, dash * 0.7, phase);
         dashedBox(ps, vc, box.expand(0.012), r, g, b, fade, dash, dash * 0.7, phase);
      } else {
         Lines.box(ps, vc, box.expand(0.06), r, g, b, 0.3F * fade);
         Lines.box(ps, vc, box, r, g, b, fade);
         Lines.box(ps, vc, box.expand(0.012), r, g, b, fade);
      }
   }

   private static Box movedBox(Entity e, float pt) {
      double dx = MathHelper.lerp((double)pt, e.lastX, e.getX()) - e.getX();
      double dy = MathHelper.lerp((double)pt, e.lastY, e.getY()) - e.getY();
      double dz = MathHelper.lerp((double)pt, e.lastZ, e.getZ()) - e.getZ();
      return e.getBoundingBox().offset(dx, dy, dz);
   }

   private static void dashedBox(MatrixStack ps, VertexConsumer vc, Box b, float r, float g, float bl, float a, double dash, double gap, double phase) {
      double[] xs = new double[]{b.minX, b.maxX};
      double[] ys = new double[]{b.minY, b.maxY};
      double[] zs = new double[]{b.minZ, b.maxZ};

      for (double y : ys) {
         for (double z : zs) {
            dashLine(ps, vc, b.minX, y, z, b.maxX, y, z, r, g, bl, a, dash, gap, phase);
         }
      }

      for (double x : xs) {
         for (double z : zs) {
            dashLine(ps, vc, x, b.minY, z, x, b.maxY, z, r, g, bl, a, dash, gap, phase);
         }
      }

      for (double x : xs) {
         for (double y : ys) {
            dashLine(ps, vc, x, y, b.minZ, x, y, b.maxZ, r, g, bl, a, dash, gap, phase);
         }
      }
   }

   private static void dashLine(
      MatrixStack ps,
      VertexConsumer vc,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      float r,
      float g,
      float b,
      float a,
      double dash,
      double gap,
      double phase
   ) {
      double len = Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1)));
      if (!(len <= 0.0)) {
         double period = Math.max(0.02, dash + gap);

         for (double s = -period + phase % period; s < len; s += period) {
            double a0 = Math.max(0.0, s);
            double a1 = Math.min(len, s + dash);
            if (!(a1 <= a0)) {
               double f0 = a0 / len;
               double f1 = a1 / len;
               Box seg = new Box(
                  x1 + (x2 - x1) * f0, y1 + (y2 - y1) * f0, z1 + (z2 - z1) * f0, x1 + (x2 - x1) * f1, y1 + (y2 - y1) * f1, z1 + (z2 - z1) * f1
               );
               Lines.box(ps, vc, seg, r, g, b, a);
            }
         }
      }
   }

   private static void glowEsp(WorldRenderContext ctx, MatrixStack ps, VertexConsumerProvider consumers, Vec3d cam, LivingEntity t, float pt, int style, float fade) {
      int choice = Config.setting("target_esp", "color");
      double speed = (double)Config.setting("target_esp", "speed") / 8.0;
      double sc = (double)Config.setting("target_esp", "size") / 10.0;
      boolean dust = Config.setting("target_esp", "dust") == 1;
      double yaw = Math.toRadians((double)net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getYaw());
      double pitch = Math.toRadians((double)net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getPitch());
      double lx = -Math.sin(yaw) * Math.cos(pitch);
      double ly = -Math.sin(pitch);
      double lz = Math.cos(yaw) * Math.cos(pitch);
      RX = -Math.cos(yaw);
      RY = 0.0;
      RZ = -Math.sin(yaw);
      UX = RY * lz - RZ * ly;
      UY = RZ * lx - RX * lz;
      UZ = RX * ly - RY * lx;
      double x = MathHelper.lerp((double)pt, t.lastX, t.getX()) - cam.x;
      double y = MathHelper.lerp((double)pt, t.lastY, t.getY()) - cam.y;
      double z = MathHelper.lerp((double)pt, t.lastZ, t.getZ()) - cam.z;
      double w = (double)t.getWidth();
      double h = (double)t.getHeight();
      double ts = style>ScanLayer.STYLE ? System.nanoTime()*1e-9*speed : (System.currentTimeMillis() % 1000000L) * .001 * speed;
      ITEMS.clear();
      if(style>=12 && style!=ScanLayer.STYLE){
         Gfx.begin(consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads()),ps.peek().getPositionMatrix(),Math.toDegrees(yaw),Math.toDegrees(pitch));
         if(style==42){
            // Shift the billboard towards the eye so the model does not hide its corners.
            double depth=x*lx+(y+h*.55)*ly+z*lz;
            double front=Math.clamp(depth-.23,0.,Math.min(w*.72+h*.5*Math.abs(ly),depth>0?depth*.46:0));
            BeyondFx.pendulum(x-front*lx,y+h*.55-front*ly,z-front*lz,ts,sc,fade,espColor(choice,0),choice==0?Config.accent2():espColor(choice,.55),t.hurtTime);
            return;
         }
         if(style==37) OrbitFX.healthRing(t.getId(),x,y,z,w,sc,fade,t.getHealth()/Math.max(1.0F,t.getMaxHealth()),espColor(choice,0));
         else OrbitFX.render(style,x,y,z,w,h,ts,fade,sc,espColor(choice,0),choice==0?Config.accent2():espColor(choice,.55));
         if(!dust)return;
      }
      if(style<12) switch (style) {
         case 0:
            ghosts(x, y, z, w, h, ts, choice, fade, sc);
            break;
         case 1:
            diamond(x, y, z, h, ts, espColor(choice, 0.0), fade, sc);
            break;
         case 2:
            diamonds(x, y, z, w, h, ts, choice, fade, sc);
            break;
         case 3:
            halo(x, y, z, w, h, ts, espColor(choice, 0.0), fade, sc);
            break;
         case 9:
            eclipse(x,y,z,w,h,ts,choice,fade,sc);
            break;
         case 10:
            helix(x,y,z,w,h,ts,choice,fade,sc);
            break;
         case 11:
            shardCrown(x,y,z,w,h,ts,choice,fade,sc);
            break;
         case 8:
            blades(x, y, z, w, h, ts, choice, fade, sc);
            break;
         case 7:
            ghostV2(x, y, z, w, h, ts, choice, fade, sc);
            break;
         default:
            orbs(x, y, z, w, h, ts, choice, fade, sc);
      }

      if (dust) {
         dust(x, y, z, w, h, ts, espColor(choice, 0.5), fade, sc);
      }

      ITEMS.sort((a, b) -> Double.compare(b.dist(), a.dist()));
      ps.push();
      Matrix4f m = ps.peek().getPositionMatrix();
      VertexConsumer gv = consumers.getBuffer(net.minecraft.client.render.RenderLayers.lightning());

      for (Hitbox.Item it : ITEMS) {
         it.e().run(gv, m);
      }

      ps.pop();
      ITEMS.clear();
   }

   private static void ghosts(double x, double y, double z, double w, double h, double ts, int choice, float fade, double sc) {
      int n = 26;
      double radius = (w * 0.5 + 0.42) * sc;

      for (int g = 0; g < 3; g++) {
         double phase = (double)g * 2.0944;
         int col = espColor(choice, (double)g / 3.0);
         double head = ts * 2.3 + phase;

         for (int k = n - 1; k >= 0; k--) {
            double th = head - (double)k * 0.05;
            double px = x + Math.cos(th) * radius;
            double pz = z + Math.sin(th) * radius;
            double py = y + h * (0.5 + 0.32 * Math.sin(th * 0.8 + phase * 1.7));
            double f = (double)k / (double)(n - 1);
            double rad = (0.12 - 0.095 * Math.pow(f, 0.7)) * sc;
            float al = (float)(Math.pow(1.0 - f, 1.5) * 0.55) * fade;
            disc(px, py, pz, rad, col, al);
         }

         double px = x + Math.cos(head) * radius;
         double pz = z + Math.sin(head) * radius;
         double py = y + h * (0.5 + 0.32 * Math.sin(head * 0.8 + phase * 1.7));
         disc(px, py, pz, 0.045 * sc, Ui.lerp(col, -1, 0.7F), 0.9F * fade);
      }
   }

   /** Позиция призрака Ghost V2: круг вокруг цели плюс полный ход от ног до макушки. */
   private static double[] ghostPos(double th, double phase, double x, double y, double z, double h, double radius) {
      return new double[]{
         x + Math.cos(th) * radius,
         y + h * (0.5 + 0.5 * Math.sin(th * 1.25 + phase * 2.0)),
         z + Math.sin(th) * radius
      };
   }

   /** Ghost V2: как Ghosts, но толще и ярче, с длинным шлейфом, летают по кругу и вверх-вниз. */
   private static void ghostV2(double x, double y, double z, double w, double h, double ts, int choice, float fade, double sc) {
      int n = 44;
      double radius = (w * 0.5 + 0.45) * sc;

      for (int g = 0; g < 3; g++) {
         double phase = (double)g * 2.0944;
         int col = espColor(choice, (double)g / 3.0);
         double head = ts * 2.6 + phase;

         for (int k = n - 1; k >= 0; k--) {
            double[] p = ghostPos(head - (double)k * 0.032, phase, x, y, z, h, radius);
            double f = (double)k / (double)(n - 1);
            double rad = (0.25 - 0.19 * f) * sc;
            float al = (float)(Math.pow(1.0 - f, 1.2) * 0.5) * fade;
            disc(p[0], p[1], p[2], rad, col, al);
            disc(p[0], p[1], p[2], rad * 0.5, col, al);
         }

         double[] p = ghostPos(head, phase, x, y, z, h, radius);
         disc(p[0], p[1], p[2], 0.34 * sc, col, 0.45F * fade);
         disc(p[0], p[1], p[2], 0.13 * sc, Ui.lerp(col, -1, 0.75F), 0.95F * fade);
      }
   }

   /** Blades: изогнутые светящиеся "кометы"-серпы, крутящиеся вокруг цели. */
   private static void eclipse(double x,double y,double z,double w,double h,double t,int choice,float fade,double size){
      double r=(w*.5+.36)*size;
      for(int i=0;i<2;i++){
         double tilt=i==0?.58:-.58,phase=t*(i==0?2:-1.6)+i*Math.PI;
         int color=espColor(choice,.15+i*.53);
         double mid=y+h*.51;
         for(int j=0;j<2;j++){
            double a=phase+j*Math.PI;
            ribbon(x,mid,z,r,r*tilt,a,Math.PI*.88,0,0,color,fade,size);
            double tx=x+r*Math.cos(a),ty=mid+r*tilt*Math.sin(a),tz=z+r*Math.sin(a);
            disc(tx,ty,tz,.14*size,color,.62F*fade);
            disc(tx,ty,tz,.046*size,-1,fade);
         }
      }
   }

   private static void helix(double x,double y,double z,double w,double h,double t,int choice,float fade,double size){
      double r=(w*.5+.18)*size;
      for(int side=0;side<2;side++){
         double phase=t*2.4+side*Math.PI;
         int col=espColor(choice,.1+side*.55);
         ribbon(x,y+h,z,r,0,phase,Math.TAU*1.38,h,1,col,fade,size);
         for(int i=0;i<8;i++){
            double u=(i+(t*.8%1))/8,angle=phase-u*Math.TAU*1.38;
            double a=x+r*Math.cos(angle),b=y+h*(1-u),c=z+r*Math.sin(angle);
            disc(a,b,c,.066*size,col,(float)Math.sin(Math.PI*u)*fade);
         }
      }
   }

   // Two translucent edge strips and a narrow moving core, batched per trail.
   private static void ribbon(double x,double y,double z,double r,double tilt,double start,double arc,
                              double height,int mode,int color,float fade,double size){
      int steps=Config.get("optimize")?28:54;
      ITEMS.add(new Item(x*x+y*y+z*z,(vc,m)->{
         double px=x+r*Math.cos(start),py=y+tilt*Math.sin(start),pz=z+r*Math.sin(start);
         for(int i=1;i<=steps;i++){
            double u=(double)i/steps,a=start-u*arc;
            double nx=x+r*Math.cos(a),ny=y+tilt*Math.sin(a)-height*u,nz=z+r*Math.sin(a);
            float opacity=fade*(float)(mode==0?1-u:.22+.78*Math.sin(Math.PI*u));
            for(int layer=0;layer<3;layer++){
               double b=size*(layer==0?.094:layer==1?.034:.009);
               int alpha=Math.round(opacity*(layer==0?40:layer==1?146:242));
               quad(vc,m,layer==2?Ui.lerp(color,-1,.68F):color,
                  px,py-b,pz,alpha,nx,ny-b,nz,alpha,nx,ny+b,nz,alpha,px,py+b,pz,alpha);
            }
            px=nx;py=ny;pz=nz;
         }
      }));
   }

   private static void shardCrown(double x,double y,double z,double w,double h,double t,int choice,float fade,double size){
      double r=(w*.48+.14)*size,mid=y+h+.25*size+.057*Math.sin(t*3);
      ring(x,mid,z,r,.018*size,espColor(choice,0),fade*.86F);
      for(int i=0;i<10;i++){
         double a=t*1.35+i*Math.TAU/10,dx=x+r*Math.cos(a),dz=z+r*Math.sin(a);
         double height=(i%2==0?.18:.10)*size*(1+.18*Math.sin(t*5+i));
         int color=espColor(choice,i*.1);
         float power=fade*(i<espHp*10?1:.2F);
         octa(dx,mid+height*.66,dz,.075*size,height,t*2+a,color,power);
         disc(dx,mid+height*1.68,dz,.053*size,Ui.lerp(color,-1,.4F),power);
      }
   }

   private static void blades(double x, double y, double z, double w, double h, double ts, int choice, float fade, double sc) {
      double radius = (w * 0.5 + 0.38) * sc;

      for (int i = 0; i < 4; i++) {
         int col = espColor(choice, (double)i / 4.0);
         double head = ts * 3.4 + (double)i * Math.PI / 2.0;
         double baseY = y + h * (0.28 + 0.17 * (double)i) + h * 0.12 * Math.sin(ts * 2.1 + (double)i * 1.9);
         double tilt = (i % 2 == 0 ? 1.0 : -1.0) * h * 0.2;
         blade(x, baseY, z, radius, head, tilt, 0.2 * sc, col, 0.22F * fade);
         blade(x, baseY, z, radius, head, tilt, 0.1 * sc, col, 0.85F * fade);
         blade(x, baseY, z, radius, head, tilt, 0.035 * sc, Ui.lerp(col, -1, 0.75F), 0.95F * fade);
         disc(x + Math.cos(head - 0.3) * radius, baseY + tilt * 0.2, z + Math.sin(head - 0.3) * radius, 0.2 * sc, col, 0.5F * fade);
      }
   }

   private static void blade(double x, double y, double z, double radius, double head, double tilt, double half, int rgb, float alpha) {
      if (alpha < 0.004F) {
         return;
      }

      ITEMS.add(new Hitbox.Item(x * x + y * y + z * z, (vc, m) -> {
         int n = 18;

         for (int k = 0; k < n; k++) {
            double f0 = (double)k / n;
            double f1 = (double)(k + 1) / n;
            double a0 = head - f0 * 1.5;
            double a1 = head - f1 * 1.5;
            double w0 = half * Math.sin(Math.PI * Math.pow(f0, 0.6));
            double w1 = half * Math.sin(Math.PI * Math.pow(f1, 0.6));
            double x0 = x + Math.cos(a0) * radius;
            double z0 = z + Math.sin(a0) * radius;
            double x1 = x + Math.cos(a1) * radius;
            double z1 = z + Math.sin(a1) * radius;
            double y0 = y + tilt * (f0 - 0.5);
            double y1 = y + tilt * (f1 - 0.5);
            int al0 = Math.round(255.0F * alpha * (float)(1.0 - f0 * 0.8));
            int al1 = Math.round(255.0F * alpha * (float)(1.0 - f1 * 0.8));
            quad(vc, m, rgb, x0, y0, z0, al0, x0, y0 + w0, z0, 0, x1, y1 + w1, z1, 0, x1, y1, z1, al1);
            quad(vc, m, rgb, x0, y0, z0, al0, x0, y0 - w0, z0, 0, x1, y1 - w1, z1, 0, x1, y1, z1, al1);
            // горизонтальная плоскость, чтобы серп был виден и сверху
            double o0 = (radius + w0) / radius;
            double o1 = (radius + w1) / radius;
            quad(vc, m, rgb, x0, y0, z0, al0, x + (x0 - x) * o0, y0, z + (z0 - z) * o0, 0,
                  x + (x1 - x) * o1, y1, z + (z1 - z) * o1, 0, x1, y1, z1, al1);
         }
      }));
   }

   private static void diamond(double x, double y, double z, double h, double ts, int col, float fade, double sc) {
      double cy = y + h + (0.42 + 0.06 * Math.sin(ts * 2.0)) * sc;
      octa(x, cy, z, 0.13 * sc, 0.23 * sc, ts * 2.2, col, 0.85F * fade);
      disc(x, cy, z, 0.42 * sc, col, 0.3F * fade);
      int white = Ui.lerp(col, -1, 0.6F);

      for (int k = 0; k < 3; k++) {
         double th = ts * 2.5 + (double)k * 2.0944;
         disc(x + Math.cos(th) * 0.26 * sc, cy + Math.sin(th * 1.3) * 0.08 * sc, z + Math.sin(th) * 0.26 * sc, 0.05 * sc, white, 0.7F * fade);
      }
   }

   private static void diamonds(double x, double y, double z, double w, double h, double ts, int choice, float fade, double sc) {
      double radius = (w * 0.5 + 0.5) * sc;

      for (int k = 0; k < 4; k++) {
         int col = espColor(choice, (double)k / 4.0);
         double th = ts * 1.8 + (double)k * Math.PI / 2.0;
         double bob = h * 0.2;
         double px = x + Math.cos(th) * radius;
         double pz = z + Math.sin(th) * radius;
         double py = y + h * 0.5 + Math.sin(ts * 2.0 + (double)k * 1.7) * bob;
         octa(px, py, pz, 0.07 * sc, 0.13 * sc, ts * 3.0 + (double)k, col, 0.9F * fade);
         disc(px, py, pz, 0.22 * sc, col, 0.28F * fade);

         for (int j = 1; j <= 7; j++) {
            double t2 = th - (double)j * 0.11;
            disc(x + Math.cos(t2) * radius, py, z + Math.sin(t2) * radius, (0.06 - 0.005 * (double)j) * sc, col, 0.4F * (1.0F - (float)j / 8.0F) * fade);
         }
      }
   }

   private static void halo(double x, double y, double z, double w, double h, double ts, int col, float fade, double sc) {
      double radius = (w * 0.5 + 0.3) * sc;
      double sweep = 0.5 + 0.5 * Math.sin(ts * 1.6);
      double sweep2 = 0.5 + 0.5 * Math.sin(ts * 1.6 - 0.4);
      ring(x, y + h * sweep, z, radius, 0.07 * sc, col, 0.85F * fade);
      ring(x, y + h * sweep2, z, radius, 0.05 * sc, col, 0.35F * fade);
      ring(x, y + 0.03, z, radius * 1.25, 0.05 * sc, col, 0.3F * fade);
   }

   private static void orbs(double x, double y, double z, double w, double h, double ts, int choice, float fade, double sc) {
      double radius = (w * 0.5 + 0.5) * sc;

      for (int k = 0; k < 5; k++) {
         int col = espColor(choice, (double)k / 5.0);
         double dir = k % 2 == 0 ? 1.0 : -1.0;
         double sp = (1.5 + 0.22 * (double)k) * dir;
         double tilt = 0.35 + (double)k * 0.28;
         double az = (double)k * 1.2566;
         double head = ts * sp + (double)k * 1.7;

         for (int j = 9; j >= 0; j--) {
            double th = head - (double)j * 0.075 * dir;
            double lx = radius * Math.cos(th);
            double ly = radius * Math.sin(th) * Math.sin(tilt);
            double lz = radius * Math.sin(th) * Math.cos(tilt);
            double gx = lx * Math.cos(az) - lz * Math.sin(az);
            double gz = lx * Math.sin(az) + lz * Math.cos(az);
            double f = (double)j / 9.0;
            disc(x + gx, y + h * 0.5 + ly * 0.75, z + gz, (0.085 - 0.06 * f) * sc, col, (float)(Math.pow(1.0 - f, 1.3) * 0.6) * fade);
            if (j == 0) {
               disc(x + gx, y + h * 0.5 + ly * 0.75, z + gz, 0.035 * sc, Ui.lerp(col, -1, 0.7F), 0.9F * fade);
            }
         }
      }
   }

   private static void dust(double x, double y, double z, double w, double h, double ts, int col, float fade, double sc) {
      for (int i = 0; i < 14; i++) {
         double ang = rnd(i, 0) * 6.2832 + ts * (0.3 + 0.4 * rnd(i, 1));
         double rad = (w * 0.5 + 0.3 + rnd(i, 2) * 1.1) * sc;
         double life = (ts * (0.1 + 0.12 * rnd(i, 3)) + rnd(i, 4)) % 1.0;
         double py = y - 0.1 + life * (h + 0.9);
         float al = (float)(Math.sin(Math.PI * life) * 0.55) * fade;
         disc(x + Math.cos(ang) * rad, py, z + Math.sin(ang) * rad, (0.035 + 0.05 * rnd(i, 5)) * sc, col, al);
      }
   }

   private static double rnd(int i, int k) {
      double s = Math.sin((double)i * 12.9898 + (double)k * 78.233) * 43758.5453;
      return s - Math.floor(s);
   }

   private static void vtx(VertexConsumer vc, Matrix4f m, double x, double y, double z, int rgb, int a) {
      vc.vertex(m, (float)x, (float)y, (float)z).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, a);
   }

   private static void quad(
      VertexConsumer vc,
      Matrix4f m,
      int rgb,
      double x0,
      double y0,
      double z0,
      int a0,
      double x1,
      double y1,
      double z1,
      int a1,
      double x2,
      double y2,
      double z2,
      int a2,
      double x3,
      double y3,
      double z3,
      int a3
   ) {
      vtx(vc, m, x0, y0, z0, rgb, a0);
      vtx(vc, m, x1, y1, z1, rgb, a1);
      vtx(vc, m, x2, y2, z2, rgb, a2);
      vtx(vc, m, x3, y3, z3, rgb, a3);
      vtx(vc, m, x3, y3, z3, rgb, a3);
      vtx(vc, m, x2, y2, z2, rgb, a2);
      vtx(vc, m, x1, y1, z1, rgb, a1);
      vtx(vc, m, x0, y0, z0, rgb, a0);
   }

   private static void disc(double x, double y, double z, double rad, int rgb, float alpha) {
      if (!(alpha < 0.004F) && !(rad <= 0.0)) {
         int a = Math.round(Math.min(1.0F, alpha) * 255.0F);
         ITEMS.add(new Hitbox.Item(x * x + y * y + z * z, (vc, m) -> {
            double[] px = new double[8];
            double[] py = new double[8];
            double[] pz = new double[8];

            for (int k = 0; k < 8; k++) {
               double ang = (double)k * Math.PI / 4.0;
               double cs = Math.cos(ang) * rad;
               double sn = Math.sin(ang) * rad;
               px[k] = x + RX * cs + UX * sn;
               py[k] = y + RY * cs + UY * sn;
               pz[k] = z + RZ * cs + UZ * sn;
            }

            for (int i = 0; i < 4; i++) {
               int i0 = 2 * i;
               int i1 = 2 * i + 1;
               int i2 = (2 * i + 2) % 8;
               quad(vc, m, rgb, x, y, z, a, px[i0], py[i0], pz[i0], 0, px[i1], py[i1], pz[i1], 0, px[i2], py[i2], pz[i2], 0);
            }
         }));
      }
   }

   private static void octa(double x, double y, double z, double hw, double hh, double rot, int rgb, float alpha) {
      if (!(alpha < 0.004F)) {
         int a = Math.round(Math.min(1.0F, alpha) * 255.0F);
         int am = a / 2;
         ITEMS.add(new Hitbox.Item(x * x + y * y + z * z, (vc, m) -> {
            double[] rx = new double[4];
            double[] rz = new double[4];

            for (int k = 0; k < 4; k++) {
               double ang = rot + (double)k * Math.PI / 2.0 + (Math.PI / 4);
               rx[k] = x + Math.cos(ang) * hw;
               rz[k] = z + Math.sin(ang) * hw;
            }

            for (int k = 0; k < 4; k++) {
               int n = (k + 1) % 4;
               quad(vc, m, rgb, x, y + hh, z, a, rx[k], y, rz[k], am, rx[n], y, rz[n], am, rx[n], y, rz[n], am);
               quad(vc, m, rgb, x, y - hh, z, a, rx[n], y, rz[n], am, rx[k], y, rz[k], am, rx[k], y, rz[k], am);
            }
         }));
      }
   }

   private static void ring(double x, double y, double z, double rad, double half, int rgb, float alpha) {
      if (!(alpha < 0.004F)) {
         int a = Math.round(Math.min(1.0F, alpha) * 255.0F);
         ITEMS.add(
            new Hitbox.Item(
               x * x + y * y + z * z,
               (vc, m) -> {
                  int n = 40;

                  for (int k = 0; k < n; k++) {
                     double a0 = (Math.PI * 2) * (double)k / (double)n;
                     double a1 = (Math.PI * 2) * (double)(k + 1) / (double)n;
                     double c0 = Math.cos(a0);
                     double s0 = Math.sin(a0);
                     double c1 = Math.cos(a1);
                     double s1 = Math.sin(a1);
                     double ri = rad - half;
                     double ro = rad + half;
                     quad(
                        vc,
                        m,
                        rgb,
                        x + c0 * ri,
                        y,
                        z + s0 * ri,
                        0,
                        x + c0 * rad,
                        y,
                        z + s0 * rad,
                        a,
                        x + c1 * rad,
                        y,
                        z + s1 * rad,
                        a,
                        x + c1 * ri,
                        y,
                        z + s1 * ri,
                        0
                     );
                     quad(
                        vc,
                        m,
                        rgb,
                        x + c0 * rad,
                        y,
                        z + s0 * rad,
                        a,
                        x + c0 * ro,
                        y,
                        z + s0 * ro,
                        0,
                        x + c1 * ro,
                        y,
                        z + s1 * ro,
                        0,
                        x + c1 * rad,
                        y,
                        z + s1 * rad,
                        a
                     );
                     double vh = half * 0.9;
                     quad(
                        vc,
                        m,
                        rgb,
                        x + c0 * rad,
                        y - vh,
                        z + s0 * rad,
                        0,
                        x + c0 * rad,
                        y,
                        z + s0 * rad,
                        a,
                        x + c1 * rad,
                        y,
                        z + s1 * rad,
                        a,
                        x + c1 * rad,
                        y - vh,
                        z + s1 * rad,
                        0
                     );
                     quad(
                        vc,
                        m,
                        rgb,
                        x + c0 * rad,
                        y,
                        z + s0 * rad,
                        a,
                        x + c0 * rad,
                        y + vh,
                        z + s0 * rad,
                        0,
                        x + c1 * rad,
                        y + vh,
                        z + s1 * rad,
                        0,
                        x + c1 * rad,
                        y,
                        z + s1 * rad,
                        a
                     );
                  }
               }
            )
         );
      }
   }

   @Environment(EnvType.CLIENT)
   private interface Emit {
      void run(VertexConsumer var1, Matrix4f var2);
   }

   @Environment(EnvType.CLIENT)
   private static record Item(double dist, Hitbox.Emit e) {
   }
}
