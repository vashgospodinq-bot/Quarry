package quarry.client;

import java.util.HashMap;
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
      Identifier.of("quarry_client", "textures/cape/rose.png")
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

   private static final Map<Integer, Sim> SIMS = new HashMap<>();

   /** ps уже стоит в точке крепления плаща на спине (после трансформации тела). */
   static void render(MatrixStack ps, OrderedRenderCommandQueue queue, PlayerEntity pl, int light, boolean sneak) {
      Sim s = SIMS.computeIfAbsent(pl.getId(), k -> new Sim());
      long now = System.nanoTime();
      double dt = s.last == 0L ? 0.016 : Math.min(0.05, (now - s.last) / 1.0e9);
      if (dt >= 0.001) {
         step(s, pl, dt, sneak);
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
         double amp = (0.006 + 0.05 * speed) * k;
         for (int c = 0; c <= C; c++) {
            double x = -W / 2.0 + W * c / C;
            double wave = Math.sin(s.t * (2.2 + 3.0 * speed) + i * 0.55 + c * 0.9);
            double wave2 = Math.cos(s.t * 1.7 + i * 0.4 - c * 1.2);
            v[i][c][0] = (float)(x * (1.0 - 0.06 * speed * k) + px + wave2 * amp * 0.35);
            v[i][c][1] = (float)py;
            v[i][c][2] = (float)(Math.max(0.0, pz) + wave * amp);
         }
      }

      queue.submitCustom(ps, RenderLayers.entityCutoutNoCull(TEXS[Math.max(0, Math.min(TEXS.length - 1, Config.setting("cosmetics", "capestyle")))]), (entry, vc) -> {
         Matrix4f m = entry.getPositionMatrix();
         final float T = 0.028F;
         for (int layer = 0; layer < 2; layer++) {
            float dz = layer == 0 ? 0.0F : T;
            int sh = layer == 0 ? 120 : 255;
            for (int i = 0; i < R; i++) {
               for (int c = 0; c < C; c++) {
                  float u0 = 1.0F - (float)c / C;
                  float u1 = 1.0F - (float)(c + 1) / C;
                  float v0 = (float)i / R;
                  float v1 = (float)(i + 1) / R;
                  vert(entry, m, vc, v[i][c], dz, u0, v0, light, sh);
                  vert(entry, m, vc, v[i][c + 1], dz, u1, v0, light, sh);
                  vert(entry, m, vc, v[i + 1][c + 1], dz, u1, v1, light, sh);
                  vert(entry, m, vc, v[i + 1][c], dz, u0, v1, light, sh);
               }
            }
         }

         // боковые кромки и низ, чтобы плащ имел толщину
         for (int i = 0; i < R; i++) {
            float v0 = (float)i / R;
            float v1 = (float)(i + 1) / R;
            vert(entry, m, vc, v[i][0], 0.0F, 1.0F, v0, light, 150);
            vert(entry, m, vc, v[i][0], T, 1.0F, v0, light, 150);
            vert(entry, m, vc, v[i + 1][0], T, 1.0F, v1, light, 150);
            vert(entry, m, vc, v[i + 1][0], 0.0F, 1.0F, v1, light, 150);
            vert(entry, m, vc, v[i][C], 0.0F, 0.0F, v0, light, 150);
            vert(entry, m, vc, v[i][C], T, 0.0F, v0, light, 150);
            vert(entry, m, vc, v[i + 1][C], T, 0.0F, v1, light, 150);
            vert(entry, m, vc, v[i + 1][C], 0.0F, 0.0F, v1, light, 150);
         }

         for (int c = 0; c < C; c++) {
            float u0 = 1.0F - (float)c / C;
            float u1 = 1.0F - (float)(c + 1) / C;
            vert(entry, m, vc, v[R][c], 0.0F, u0, 1.0F, light, 150);
            vert(entry, m, vc, v[R][c], T, u0, 1.0F, light, 150);
            vert(entry, m, vc, v[R][c + 1], T, u1, 1.0F, light, 150);
            vert(entry, m, vc, v[R][c + 1], 0.0F, u1, 1.0F, light, 150);
         }
      });
   }

   private static void vert(MatrixStack.Entry e, Matrix4f m, net.minecraft.client.render.VertexConsumer vc, float[] p,
         float dz, float u, float v, int light, int shade) {
      vc.vertex(m, p[0], p[1], p[2] + dz).color(shade, shade, shade, 255).texture(u, v)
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
