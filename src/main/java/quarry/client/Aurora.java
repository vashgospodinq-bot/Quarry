package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

/**
 * Aurora Sky: анимированные занавесы северного сияния над горизонтом.
 * Рисуется в мире кольцом вокруг камеры (двигается вместе с игроком, как небо),
 * аддитивным слоем без записи глубины, поэтому горы и деревья корректно закрывают сияние.
 */
@Environment(EnvType.CLIENT)
public class Aurora {
   private static final int COLUMNS = 96;
   private static final int SLICES = 10;
   // палитры: низ -> середина -> верх (RGB)
   private static final int[][] PALETTES = new int[][]{
      {0x39FF8A, 0x20D9C0, 0x9B5CFF},
      {0xC04CFF, 0x6A5CFF, 0x35B8FF},
      {0x7FE8FF, 0xBDF3FF, 0xFFFFFF}
   };

   public static void init() {
      WorldRenderEvents.AFTER_ENTITIES.register(Aurora::render);
   }

   private static double clamp01(double v) {
      return Math.max(0.0, Math.min(1.0, v));
   }

   private static int mix(int a, int b, double t) {
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      int r = (int)Math.round(ar + (br - ar) * t);
      int g = (int)Math.round(ag + (bg - ag) * t);
      int bl = (int)Math.round(ab + (bb - ab) * t);
      return r << 16 | g << 8 | bl;
   }

   /** Цвет на высоте v (0 = низ занавеса, 1 = верх). */
   private static int colorAt(int[] pal, double v) {
      return v < 0.5 ? mix(pal[0], pal[1], v * 2.0) : mix(pal[1], pal[2], (v - 0.5) * 2.0);
   }

   private static void vtx(VertexConsumer vc, Matrix4f m, double x, double y, double z, int rgb, int a) {
      vc.vertex(m, (float)x, (float)y, (float)z).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, a);
   }

   /** Квад в обе стороны (у слоя включено отсечение граней). */
   private static void quad(VertexConsumer vc, Matrix4f m,
         double x0, double y0, double z0, int c0, int a0,
         double x1, double y1, double z1, int c1, int a1,
         double x2, double y2, double z2, int c2, int a2,
         double x3, double y3, double z3, int c3, int a3) {
      vtx(vc, m, x0, y0, z0, c0, a0);
      vtx(vc, m, x1, y1, z1, c1, a1);
      vtx(vc, m, x2, y2, z2, c2, a2);
      vtx(vc, m, x3, y3, z3, c3, a3);
      vtx(vc, m, x3, y3, z3, c3, a3);
      vtx(vc, m, x2, y2, z2, c2, a2);
      vtx(vc, m, x1, y1, z1, c1, a1);
      vtx(vc, m, x0, y0, z0, c0, a0);
   }

   private static void render(WorldRenderContext ctx) {
      if (!Config.get("aurora")) {
         return;
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null || mc.player == null || !mc.world.getDimension().hasSkyLight()) {
         return;
      }

      VertexConsumerProvider consumers = ctx.consumers();
      MatrixStack ps = ctx.matrices();
      if (consumers == null || ps == null) {
         return;
      }

      float pt = mc.getRenderTickCounter().getTickProgress(false);
      // 0 днём, 1 в полночь
      double night = clamp01((-Math.cos(((mc.world.getTimeOfDay() + pt) / 24000.0 - 0.25) * Math.PI * 2.0) - 0.02) * 3.5);
      boolean nightOnly = Config.setting("aurora", "night") == 1;
      double base = nightOnly ? night : Math.max(night, 0.4);
      double rain = mc.world.getRainGradient(pt);
      double strength = base * (1.0 - rain * 0.85) * ((double)Config.setting("aurora", "intensity") / 100.0);
      if (strength < 0.01) {
         return;
      }

      int pal = Config.setting("aurora", "palette");
      int[] colors = pal < PALETTES.length
         ? PALETTES[pal]
         : new int[]{Config.accent() & 0xFFFFFF, Ui.lerp(Config.accent(), Config.accent2(), 0.5F) & 0xFFFFFF, Config.accent2() & 0xFFFFFF};

      double t = (double)(System.currentTimeMillis() % 1000000L) / 1000.0 * ((double)Config.setting("aurora", "speed") / 8.0);
      double heightK = (double)Config.setting("aurora", "height") / 100.0;
      // радиус держим внутри дальности прорисовки, чтобы туман не съедал сияние
      double viewDist = (double)(mc.options.getClampedViewDistance() * 16);
      double radius = Math.max(40.0, Math.min(110.0, viewDist * 0.55));

      ps.push();
      Matrix4f m = ps.peek().getPositionMatrix();
      VertexConsumer vc = consumers.getBuffer(net.minecraft.client.render.RenderLayers.lightning());

      for (int layer = 0; layer < 2; layer++) {
         double r = radius * (1.0 - 0.18 * (double)layer);
         double ph = (double)layer * 1.7;
         double lk = layer == 0 ? 1.0 : 0.65;
         double curtainH = r * (0.25 + 0.65 * heightK);

         double[] px = new double[COLUMNS + 1];
         double[] pz = new double[COLUMNS + 1];
         double[] by = new double[COLUMNS + 1];
         double[] amp = new double[COLUMNS + 1];

         for (int i = 0; i <= COLUMNS; i++) {
            double th = Math.PI * 2.0 * (double)(i % COLUMNS) / (double)COLUMNS;
            px[i] = Math.cos(th) * r;
            pz[i] = Math.sin(th) * r;
            by[i] = r * 0.20 + 6.0 * Math.sin(th * 3.0 + t * 0.25 + ph) + 4.0 * Math.sin(th * 7.0 - t * 0.4 + ph);
            double w1 = 0.5 + 0.5 * Math.sin(th * 2.0 + t * 0.20 + ph);
            double w2 = 0.5 + 0.5 * Math.sin(th * 3.0 - t * 0.13 + ph * 1.9 + 1.3);
            double band = Math.pow(clamp01(w1 * w2 * 1.7), 1.4);
            double ray = 0.62 + 0.38 * Math.sin(th * 47.0 + t * 0.9 + ph * 3.0);
            amp[i] = band * ray * strength * lk;
         }

         for (int i = 0; i < COLUMNS; i++) {
            int n = i + 1;
            if (amp[i] < 0.01 && amp[n] < 0.01) {
               continue;
            }

            for (int j = 0; j < SLICES; j++) {
               double v0 = (double)j / (double)SLICES;
               double v1 = (double)(j + 1) / (double)SLICES;
               double p0 = (1.0 - Math.exp(-v0 * 14.0)) * Math.exp(-v0 * 2.6) * (1.0 - v0 * v0);
               double p1 = (1.0 - Math.exp(-v1 * 14.0)) * Math.exp(-v1 * 2.6) * (1.0 - v1 * v1);
               int a00 = (int)Math.round(255.0 * clamp01(amp[i] * p0 * 0.6));
               int a10 = (int)Math.round(255.0 * clamp01(amp[n] * p0 * 0.6));
               int a11 = (int)Math.round(255.0 * clamp01(amp[n] * p1 * 0.6));
               int a01 = (int)Math.round(255.0 * clamp01(amp[i] * p1 * 0.6));
               if (a00 + a10 + a11 + a01 == 0) {
                  continue;
               }

               int c0 = colorAt(colors, v0);
               int c1 = colorAt(colors, v1);
               double y00 = by[i] + curtainH * v0;
               double y10 = by[n] + curtainH * v0;
               double y11 = by[n] + curtainH * v1;
               double y01 = by[i] + curtainH * v1;
               quad(vc, m,
                  px[i], y00, pz[i], c0, a00,
                  px[n], y10, pz[n], c0, a10,
                  px[n], y11, pz[n], c1, a11,
                  px[i], y01, pz[i], c1, a01);
            }
         }
      }

      ps.pop();
   }
}
