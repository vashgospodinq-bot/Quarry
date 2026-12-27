package quarry.client;

import java.util.WeakHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** Физический плащ: цепочка пружин по высоте + волны по ширине, рисуется сеткой с текстурой. */
@Environment(EnvType.CLIENT)
final class Cape {
   static final Identifier[] TEXS = {
      Identifier.of("quarry_client", "textures/cape/quarry.png"),
      Identifier.of("quarry_client", "textures/cape/galaxy.png"),
      Identifier.of("quarry_client", "textures/cape/flame.png"),
      Identifier.of("quarry_client", "textures/cape/ocean.png"),
      Identifier.of("quarry_client", "textures/cape/aurora.png"),
      Identifier.of("quarry_client", "textures/cape/rose.png"),
      Identifier.of("quarry_client", "textures/cape/beta.png")
   };
   private static final int R = 16; // рядов по высоте
   private static final int C = 8; // колонок по ширине
   private static final float W = 10.0F / 16.0F; // ширина, блоки
   private static final float H = 1.0F; // высота, блоки

   private static final class Sim {
      final double[] a = new double[R];
      final double[] av = new double[R];
      final double[] p = new double[R];
      final double[] pv = new double[R];
      long last;
      double t;
   }

   private static final Map<PlayerEntity, Sim> SIMS = new WeakHashMap<>();

   /** ps уже стоит в точке крепления плаща на спине (после трансформации тела). */
   static void render(MatrixStack ps, OrderedRenderCommandQueue queue, PlayerEntity pl, int light, boolean sneak,Outfit look) {
      Sim s = SIMS.computeIfAbsent(pl, k -> new Sim());
      long now = System.nanoTime();
      double dt = s.last == 0L ? 0.016 : Math.min(0.05, (now - s.last) / 1.0e9);
      if (dt >= 0.001) {
         int steps=Math.max(1,(int)Math.ceil(dt*120));
         for(int n=0;n<steps;n++)step(s,pl,dt/steps,sneak);
         s.last = now;
      }

      // позиции узлов: [ряд][колонка] -> x,y,z
      float[][][] v = new float[R + 1][C + 1][3];
      double px = 0.0, py = 0.0, pz = 0.0;
      double seg = H / R;
      double speed = Math.min(1.0, Math.hypot(pl.getX() - pl.lastX, pl.getZ() - pl.lastZ) * 3.5);
      for (int i = 0; i <= R; i++) {
         if (i > 0) {
            double aa = s.a[i - 1];
            double pp = s.p[i - 1];
            double dx = Math.sin(pp);
            double dy = Math.cos(aa) * Math.cos(pp);
            double dz = Math.sin(aa) * Math.cos(pp);
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            px += dx / len * seg;
            py += dy / len * seg;
            pz += dz / len * seg;
         }

         double k = (double)i / R;
         double wind=(Config.get("windcloth")||LivingYear.active())?Rain.windX*Math.cos(Math.toRadians(pl.bodyYaw))+Rain.windZ*Math.sin(Math.toRadians(pl.bodyYaw)):0;
         double amp=(.006+.05*speed+.13*Math.abs(wind))*k;
         for (int c = 0; c <= C; c++) {
            double x = -W / 2.0 + W * c / C;
            double wave = Math.sin(s.t * (2.2 + 3.0 * speed) + i * 0.55 + c * 0.9);
            double wave2 = Math.cos(s.t * 1.7 + i * 0.4 - c * 1.2);
            v[i][c][0] = (float)(x * (1.0 - 0.06 * speed * k) + px + wave2 * amp * 0.35 + wind*k*k*.64);
            v[i][c][1] = (float)py;
            v[i][c][2] = (float)(Math.max(0.0, pz) + wave * amp);
         }
      }

      int style = Math.clamp(look.cape()-1, 0, 16);
      boolean local=pl==net.minecraft.client.MinecraftClient.getInstance().player;
      int pattern=local?(Config.get("capedesign")?Config.setting("capedesign","pattern"):-1):Presence.pattern(pl.getName().getString());
      boolean custom=pattern>=0;
      int tint = look.color(0, 0xFFFFFF);
      // Compute the moving highlight once per mesh vertex, shared by adjacent faces.
      float[] uvRows = new float[R + 1];
      int[] colors = new int[(R + 1) * (C + 1)];
      for (int row = 0; row <= R; row++) {
         // Anchor both ends to prevent wrapping at the hem.
         float fraction = row / (float)R;
         uvRows[row] = row == 0 || row == R ? fraction : fraction +
            (float)(.009 * Math.sin(fraction*Math.PI) * Math.sin(s.t*2.5 + style + 7*fraction));
         for (int col = 0; col <= C; col++) {
            double u = col / (double)C, y = row / (double)R;
            double wave = switch (style) {
               case 1 -> Math.sin(13*u + s.t*2) * Math.cos(21*y - s.t*3);
               case 2 -> Math.sin(10*y + s.t*4 + 1.8*Math.cos(u*11 + s.t*2));
               case 3 -> Math.sin(16*y - s.t*2 + Math.cos(7*u + s.t));
               case 4 -> Math.sin(7*u + s.t*1.5 + 2*Math.sin(5*y+s.t));
               case 5 -> Math.sin(14*Math.hypot(u-.5, y-.5) - s.t*2);
               case 6 -> Math.cos(6.28*(y + u*.36 - s.t*.46));
               default -> Math.sin(6*y - s.t*2 + u*3);
            };
            float shine = (float)Math.pow((wave + 1)*.5, 3);
            int shaded = Ui.lerp(0xAFA1D3, 0xFFFFFF, .22F + shine*.78F);
            if(style==6)shaded=Ui.lerp(0x819cff,0xffedaf,shine);
            if(style==1){
               float star=(float)Math.pow(.5+.5*Math.sin(row*71+col*19+s.t*3),12);
               shaded=Ui.lerp(0x7262cd,0xffffff,Math.min(1,.43F*shine+star));
            }
            if(style>=7)shaded=Yule.fabric(style-7,u,fraction,s.t);
            colors[row*(C+1)+col] = Ui.lerp(shaded, tint, tint == 0xFFFFFF ? 0F : .55F);
            if(local&&Config.get("fluidcloth")){
               double ripples=Math.sin(9*u+5*fraction+s.t*3+2*Math.sin(8*fraction-s.t*2));
               int base=Config.themeColor(Config.theme(),ripples+fraction*3+s.t*.6);
               colors[row*(C+1)+col]=Ui.lerp(base,-1,(float)(.66*Math.pow(.5+.5*ripples,6)));
            }else if(custom){
               double phase=s.t*1.14+fraction*3.6+u;
               int color=local?Config.themeColor(Config.theme(),phase):Ui.lerp(look.accent()|0xff000000,look.secondary()|0xff000000,.5F-.5F*(float)Math.cos(phase));
               double dx=Math.abs(u-.5),dy=Math.abs(fraction-.46);
               boolean mark=switch(pattern){
                  case 0->Math.abs(dx+dy-.32)<.062;
                  case 1->dx+dy<.38 && (dx<.08||dy<.04||Math.abs(dx-dy)<.05);
                  case 2->(row+col)%6==0;
                  default->false;
               };
               colors[row*(C+1)+col]=mark?0xffffffff:color;
            }
         }
      }
      queue.submitCustom(ps, RenderLayers.entityCutoutNoCull(!custom&&!(local&&Config.get("fluidcloth"))&&style<7?TEXS[style]:Yule.WHITE), (entry, vc) -> {
         Matrix4f m = entry.getPositionMatrix();
         final float T = 0.028F;
         for (int layer = 0; layer < 2; layer++) {
            float dz = layer == 0 ? 0.0F : T;
            int sh = layer == 0 ? 120 : 255;
            for (int i = 0; i < R; i++) {
               for (int c = 0; c < C; c++) {
                  float u0 = 1.0F - (float)c / C;
                  float u1 = 1.0F - (float)(c + 1) / C;
                  float v0 = uvRows[i];
                  float v1 = uvRows[i+1];
                  vert(entry, m, vc, v[i][c], dz, u0, v0, light, sh, colors[(i)*(C+1)+c]);
                  vert(entry, m, vc, v[i][c + 1], dz, u1, v0, light, sh, colors[(i)*(C+1)+c + 1]);
                  vert(entry, m, vc, v[i + 1][c + 1], dz, u1, v1, light, sh, colors[(i + 1)*(C+1)+c + 1]);
                  vert(entry, m, vc, v[i + 1][c], dz, u0, v1, light, sh, colors[(i + 1)*(C+1)+c]);
               }
            }
         }

         // боковые кромки и низ, чтобы плащ имел толщину
         for (int i = 0; i < R; i++) {
            float v0 = uvRows[i];
            float v1 = uvRows[i+1];
            vert(entry, m, vc, v[i][0], 0.0F, 1.0F, v0, light, 150, tint);
            vert(entry, m, vc, v[i][0], T, 1.0F, v0, light, 150, tint);
            vert(entry, m, vc, v[i + 1][0], T, 1.0F, v1, light, 150, tint);
            vert(entry, m, vc, v[i + 1][0], 0.0F, 1.0F, v1, light, 150, tint);
            vert(entry, m, vc, v[i][C], 0.0F, 0.0F, v0, light, 150, tint);
            vert(entry, m, vc, v[i][C], T, 0.0F, v0, light, 150, tint);
            vert(entry, m, vc, v[i + 1][C], T, 0.0F, v1, light, 150, tint);
            vert(entry, m, vc, v[i + 1][C], 0.0F, 0.0F, v1, light, 150, tint);
         }

         for (int c = 0; c < C; c++) {
            float u0 = 1.0F - (float)c / C;
            float u1 = 1.0F - (float)(c + 1) / C;
            vert(entry, m, vc, v[R][c], 0.0F, u0, 1.0F, light, 150, tint);
            vert(entry, m, vc, v[R][c], T, u0, 1.0F, light, 150, tint);
            vert(entry, m, vc, v[R][c + 1], T, u1, 1.0F, light, 150, tint);
            vert(entry, m, vc, v[R][c + 1], 0.0F, u1, 1.0F, light, 150, tint);
         }
      });
   }

   private static void vert(MatrixStack.Entry e, Matrix4f m, net.minecraft.client.render.VertexConsumer vc, float[] p,
         float dz, float u, float v, int light, int shade, int color) {
      vc.vertex(m, p[0], p[1], p[2] + dz).color(
         (color >> 16 & 255) * shade / 255, (color >> 8 & 255) * shade / 255, (color & 255) * shade / 255, 255).texture(u, v)
         .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, 0.0F, 0.0F, 1.0F);
   }

   private static void step(Sim s, PlayerEntity pl, double dt, boolean sneak) {
      s.t += dt;
      double yaw = Math.toRadians(pl.bodyYaw);
      double vx = pl.getX() - pl.lastX;
      double vy = pl.getY() - pl.lastY;
      double vz = pl.getZ() - pl.lastZ;
      double fwd = vx * -Math.sin(yaw) + vz * Math.cos(yaw);
      double side = vx * -Math.cos(yaw) + vz * -Math.sin(yaw);
      double base = 0.07 + (sneak ? 0.22 : 0.0);
      double top = clamp(base + 5.5 * fwd - 1.4 * vy, 0.03, 1.45);
      double lat = clamp(-side * 4.0, -0.7, 0.7);
      for (int i = 0; i < R; i++) {
         double breeze = 0.03 * Math.sin(s.t * 1.3 + i * 0.45) + 0.015 * Math.sin(s.t * 2.9 + i * 0.8);
         double prevA = i == 0 ? top : s.a[i - 1];
         double prevP = i == 0 ? lat : s.p[i - 1];
         double ta = clamp(top * 0.35 + prevA * 0.65 + breeze * (1.0 + i * 0.1), 0.03, 1.5);
         double tp = prevP * 0.7 + lat * 0.3 + breeze * 0.8;
         double k = 55.0;
         double c = 6.5;
         s.av[i] += (-k * (s.a[i] - ta) - c * s.av[i]) * dt;
         s.a[i] += s.av[i] * dt;
         s.pv[i] += (-k * (s.p[i] - tp) - c * s.pv[i]) * dt;
         s.p[i] += s.pv[i] * dt;
         s.a[i] = clamp(s.a[i], 0.03, 1.5);
         s.p[i] = clamp(s.p[i], -0.9, 0.9);
      }
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }
}
