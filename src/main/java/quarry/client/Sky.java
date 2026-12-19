package quarry.client;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import org.joml.Matrix4f;

/**
 * Небо: купол с картинкой (4 стиля), метеоры, радуга. Вызывается из Extras.
 * Картинка раскладывается на купол зеркально (два зеркальных куска по 180 градусов),
 * поэтому шва нет, а верх картинки уходит в зенит.
 */
@Environment(EnvType.CLIENT)
final class Sky {
   static final String[] STYLES = new String[]{"Overcast", "Sunset", "Clouds", "Aurora"};
   private static final int COLS = 360;
   private static final int ROWS = 90;
   private static final int HORIZON_FADE_ROWS = 7;

   /** Цвета вершин купола: [стиль][ряд][колонка], RGB. null, пока не загружено. */
   private static final int[][][] GRIDS = new int[STYLES.length][][];
   private static final boolean[] LOADING = new boolean[STYLES.length];
   private static final float[] DIR_X = new float[COLS];
   private static final float[] DIR_Z = new float[COLS];
   private static final float[] COS_EL = new float[ROWS + 1];
   private static final float[] SIN_EL = new float[ROWS + 1];
   private static boolean tablesReady = false;

   private static int shownStyle = -1;
   private static int fromStyle = -1;
   private static long changedAt = 0L;

   private static void tables() {
      if (tablesReady) {
         return;
      }

      for (int i = 0; i < COLS; i++) {
         double az = Math.toRadians(i);
         DIR_X[i] = (float)Math.cos(az);
         DIR_Z[i] = (float)Math.sin(az);
      }

      for (int j = 0; j <= ROWS; j++) {
         double el = Math.toRadians(j);
         COS_EL[j] = (float)Math.cos(el);
         SIN_EL[j] = (float)Math.sin(el);
      }

      tablesReady = true;
   }

   /** Грузит картинку в фоне и сводит её к сетке цветов купола. */
   private static void request(int style) {
      if (GRIDS[style] != null || LOADING[style]) {
         return;
      }

      LOADING[style] = true;
      Thread th = new Thread(() -> {
         try (InputStream in = Sky.class.getResourceAsStream("/assets/quarry_client/textures/sky/sky_" + style + ".png")) {
            if (in != null) {
               BufferedImage img = ImageIO.read(in);
               if (img != null) {
                  GRIDS[style] = bake(img);
               }
            }
         } catch (Exception e) {
            // картинки нет: небо просто не рисуется
         }
      }, "quarry-sky-" + style);
      th.setDaemon(true);
      th.start();
   }

   private static int[][] bake(BufferedImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      int[] px = img.getRGB(0, 0, w, h, null, 0, w);
      int[][] out = new int[ROWS + 1][COLS];
      // одна колонка купола = w / 180 пикселей картинки (картинка занимает 180 градусов)
      double bw = Math.max(1.0, w / 180.0);
      double bh = Math.max(1.0, h / (double)ROWS);

      for (int j = 0; j <= ROWS; j++) {
         double cy = (1.0 - j / (double)ROWS) * (h - 1);
         int y0 = (int)Math.max(0, Math.floor(cy - bh / 2.0));
         int y1 = (int)Math.min(h - 1, Math.ceil(cy + bh / 2.0));

         for (int i = 0; i < COLS; i++) {
            double t = i / 180.0;
            double u = t <= 1.0 ? t : 2.0 - t;
            double cx = u * (w - 1);
            int x0 = (int)Math.max(0, Math.floor(cx - bw / 2.0));
            int x1 = (int)Math.min(w - 1, Math.ceil(cx + bw / 2.0));
            long r = 0L;
            long g = 0L;
            long b = 0L;
            int n = 0;

            for (int y = y0; y <= y1; y++) {
               int row = y * w;

               for (int x = x0; x <= x1; x++) {
                  int c = px[row + x];
                  r += c >> 16 & 0xFF;
                  g += c >> 8 & 0xFF;
                  b += c & 0xFF;
                  n++;
               }
            }

            n = Math.max(1, n);
            out[j][i] = (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
         }
      }

      return out;
   }

   private static int mix(int a, int b, float f) {
      int r = (int)((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * f);
      int g = (int)((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * f);
      int bl = (int)((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * f);
      return r << 16 | g << 8 | bl;
   }

   private static int shade(int rgb, float k) {
      if (k >= 0.999F) {
         return rgb;
      }

      return (int)((rgb >> 16 & 0xFF) * k) << 16 | (int)((rgb >> 8 & 0xFF) * k) << 8 | (int)((rgb & 0xFF) * k);
   }

   /** Рисует купол с картинкой. Вызывается до остальных эффектов, поверх ванильного неба. */
   static void dome(MinecraftClient mc, VertexConsumerProvider consumers, Matrix4f matrix, double yaw, double pitch, float pt, double t) {
      if ((!Config.get("skyfx") && !Config.get("dynamicsky")) || mc.world == null || !mc.world.getDimension().hasSkyLight()) {
         return;
      }

      if (Config.get("dynamicsky")) {
         Gfx.begin(consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads()), matrix, yaw, pitch);
         dynamic(mc, Math.max(32, mc.options.getClampedViewDistance()*15.5), pt, (float)((mc.world.getTime()%120000L + pt)/20.0));
         return;
      }
      tables();
      int style = Math.max(0, Math.min(STYLES.length - 1, Config.setting("skyfx", "style")));
      long now = System.currentTimeMillis();
      if (style != shownStyle) {
         fromStyle = shownStyle;
         shownStyle = style;
         changedAt = now;
      }

      request(style);
      if (GRIDS[style] == null) {
         return;
      }

      double night = Math.max(0.0, Math.min(1.0, (-Math.cos(((mc.world.getTimeOfDay() + pt) / 24000.0 - 0.25) * Math.PI * 2.0) - 0.02) * 3.5));
      float rain = mc.world.getRainGradient(pt);
      float alpha = Config.setting("skyfx", "night") == 1 ? (float)night : 1.0F;
      float bright = Config.setting("skyfx", "intensity") / 100.0F * (1.0F - rain * 0.45F);
      if (alpha < 0.01F) {
         return;
      }

      double view = mc.options.getClampedViewDistance() * 16;
      double radius = Math.max(64.0, view * 0.95);
      float fade = Math.min(1.0F, (now - changedAt) / 600.0F);
      double drift = Config.setting("skyfx", "drift") == 1 ? t * 0.5 : 0.0;

      Gfx.begin(consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads()), matrix, yaw, pitch);
      if (fade < 1.0F && fromStyle >= 0 && fromStyle != style && GRIDS[fromStyle] != null) {
         draw(GRIDS[fromStyle], radius, bright, alpha, drift, mc);
      }

      draw(GRIDS[style], radius * (fade < 1.0F ? 0.995 : 1.0), bright, alpha * fade, drift, mc);
   }

   private static final int SKY_COLS = 96;
   private static final int SKY_ROWS = 26;
   private static final int[][] GRADIENT = new int[SKY_ROWS+1][SKY_COLS];

   /** Low resolution sky mesh with a continuous horizon and a single zenith color. */
   private static void dynamic(MinecraftClient mc, double radius, float partial, float time) {
      double day = switch (Config.setting("dynamicsky","system")) {
         case 1 -> ((mc.world.getTime() % 2400L) + partial) / 2400.0;
         case 2 -> .49;
         case 3 -> .75;
         default -> ((mc.world.getTimeOfDay() % 24000L) + partial) / 24000.0;
      };
      double angle = day * 2 * Math.PI;
      float sun = (float)Math.sin(angle);
      float daylight = Math.clamp(.5F + sun*2.3F, 0F, 1F);
      float sunset = (float)Math.exp(-sun*sun*16);
      float rain = mc.world.getRainGradient(partial);
      float alpha = Config.setting("dynamicsky","intensity")*.01F;
      int top = mix(0x100D34, 0x326ECE, daylight);
      int base = mix(0x504580, 0xB2E6FF, daylight);
      for (int i=0; i<SKY_COLS; i++) {
         double az = i * 2*Math.PI/SKY_COLS;
         float warmth = sunset * (.64F+.36F*(float)(Math.cos(az)*Math.cos(angle)));
         int horizon = mix(base,0xFF9966,warmth);
         float ripple = (float)(.35 + .08*Math.sin(az*3+time*.23)+.045*Math.sin(az*7-time*.17));
         int ribbon = mix(0x43F8D2,0xBD75FF,.5F+.5F*(float)Math.sin(az*4+time*.36));
         for (int j=0; j<=SKY_ROWS; j++) {
            float f = j/(float)SKY_ROWS;
            float delta = f-ripple;
            int color = mix(horizon,top,(float)Math.sqrt(f));
            color = mix(color,0xEC76A5, warmth * (1-f)*.58F);
            color = mix(color,ribbon,(1-daylight)*(1-sunset)*.47F*(float)Math.exp(-delta*delta*135));
            GRADIENT[j][i] = mix(color,0x65748C,rain*.68F);
         }
      }
      for (int j=0; j<SKY_ROWS; j++) {
         double y0=radius*Math.sin(j*Math.PI/(2*SKY_ROWS)), y1=radius*Math.sin((j+1)*Math.PI/(2*SKY_ROWS));
         double r0=radius*Math.cos(j*Math.PI/(2*SKY_ROWS)), r1=radius*Math.cos((j+1)*Math.PI/(2*SKY_ROWS));
         float a0 = alpha * Math.min(1F,j*.5F), a1 = alpha * Math.min(1F,(j+1)*.5F);
         for (int i=0; i<SKY_COLS; i++) {
            int n = (i+1)%SKY_COLS;
            double x0 = DX[i], z0 = DZ[i], x1 = DX[n], z1 = DZ[n];
            if ((x0*Gfx.fx+z0*Gfx.fz)*r0+y0*Gfx.fy < -radius*.15) continue;
            Gfx.quad(x0*r0,y0,z0*r0,GRADIENT[j][i],a0, x1*r0,y0,z1*r0,GRADIENT[j][n],a0,
               x1*r1,y1,z1*r1,GRADIENT[j+1][n],a1, x0*r1,y1,z0*r1,GRADIENT[j+1][i],a1);
         }
      }
      float stars = alpha*(1-daylight)*(1-rain)*(1-sunset);
      if (stars < .02F) return;
      for (int i=1;i<=260;i++) {
         double y = .13+.87*i/261.0;
         double r = Math.sqrt(1-y*y);
         double x = r*Math.cos(i*2.399963), z=r*Math.sin(i*2.399963);
         if (x*Gfx.fx+y*Gfx.fy+z*Gfx.fz < .05) continue;
         double d = radius*.986;
         Gfx.glow(d*x,d*y,d*z,d*(.0025+.001*(i%3)),0xF1F5FF, stars*(.72F+.27F*(float)Math.sin(i+time*1.5)));
      }
   }

   private static final double[] DX = new double[SKY_COLS], DZ = new double[SKY_COLS];
   static {
      for (int i=0;i<SKY_COLS;i++) {
         DX[i] = Math.cos(2*Math.PI*i/SKY_COLS);
         DZ[i] = Math.sin(2*Math.PI*i/SKY_COLS);
      }
   }

   private static void draw(int[][] grid, double radius, float bright, float alpha, double drift, MinecraftClient mc) {
      if (alpha < 0.004F) {
         return;
      }

      // половина диагонали экрана + запас на спринт и зум
      double vfov = Math.toRadians(mc.options.getFov().getValue());
      double aspect = (double)mc.getWindow().getFramebufferWidth() / Math.max(1, mc.getWindow().getFramebufferHeight());
      double tv = Math.tan(vfov / 2.0);
      double th = tv * aspect;
      double half = Math.atan(Math.sqrt(tv * tv + th * th)) + Math.toRadians(14.0);
      double limit = half >= Math.PI / 2.0 ? -1.0 : Math.cos(half);
      int shift = (int)Math.floor(drift);
      float frac = (float)(drift - shift);

      for (int j = 0; j < ROWS; j++) {
         float a0 = alpha * Math.min(1.0F, j / (float)HORIZON_FADE_ROWS);
         float a1 = alpha * Math.min(1.0F, (j + 1) / (float)HORIZON_FADE_ROWS);
         double midCos = (COS_EL[j] + COS_EL[j + 1]) * 0.5;
         double midSin = (SIN_EL[j] + SIN_EL[j + 1]) * 0.5;

         for (int i = 0; i < COLS; i++) {
            int n = (i + 1) % COLS;
            double cdx = (DIR_X[i] + DIR_X[n]) * 0.5 * midCos;
            double cdz = (DIR_Z[i] + DIR_Z[n]) * 0.5 * midCos;
            double dot = cdx * Gfx.fx + midSin * Gfx.fy + cdz * Gfx.fz;
            if (dot < limit) {
               continue;
            }

            int ia = Math.floorMod(i + shift, COLS);
            int ib = Math.floorMod(i + 1 + shift, COLS);
            int ic = Math.floorMod(i + 2 + shift, COLS);
            int c00 = shade(mix(grid[j][ia], grid[j][ib], frac), bright);
            int c10 = shade(mix(grid[j][ib], grid[j][ic], frac), bright);
            int c11 = shade(mix(grid[j + 1][ib], grid[j + 1][ic], frac), bright);
            int c01 = shade(mix(grid[j + 1][ia], grid[j + 1][ib], frac), bright);
            double r0 = radius * COS_EL[j];
            double r1 = radius * COS_EL[j + 1];
            double y0 = radius * SIN_EL[j];
            double y1 = radius * SIN_EL[j + 1];
            Gfx.quad(DIR_X[i] * r0, y0, DIR_Z[i] * r0, c00, a0,
                  DIR_X[n] * r0, y0, DIR_Z[n] * r0, c10, a0,
                  DIR_X[n] * r1, y1, DIR_Z[n] * r1, c11, a1,
                  DIR_X[i] * r1, y1, DIR_Z[i] * r1, c01, a1);
         }
      }
   }

   /** Аддитивные небесные эффекты: метеоры, радуга, грозовые вспышки. Буфер свечения уже открыт. */
   static void render(MinecraftClient mc, float pt, double t) {
      boolean meteors = Config.get("meteors");
      boolean rainbow = Config.get("rainbow");
      boolean thunder = Config.get("thunder");
      if (!meteors && !rainbow && !thunder || !mc.world.getDimension().hasSkyLight()) {
         return;
      }

      double night = Math.max(0.0, Math.min(1.0, (-Math.cos(((mc.world.getTimeOfDay() + pt) / 24000.0 - 0.25) * Math.PI * 2.0) - 0.02) * 3.5));
      double clear = 1.0 - mc.world.getRainGradient(pt) * 0.85;
      double view = mc.options.getClampedViewDistance() * 16;
      double r = Math.max(40.0, Math.min(110.0, view * 0.55));

      if (rainbow) {
         double sunny = (1.0 - night) * Math.max(0.0, 1.0 - mc.world.getRainGradient(pt) * 4.0);
         if (sunny > 0.02) {
            rainbow(r, t, (float)sunny * Config.setting("rainbow", "power") / 100.0F);
         }
      }

      if (thunder) {
         Flair.thunder(mc, r, pt);
      }

      if (meteors) {
         float k = (float)(Math.max(night, 0.5) * clear);
         if (k > 0.01F) {
            streaks(r, t, k, Config.setting("meteors", "count"), 0.38, Gfx.color("meteors", 0.0), Gfx.color("meteors", 1.0), 1.0);
         }
      }
   }

   static double[] dir(double az, double el, double r) {
      return new double[]{Math.cos(az) * Math.cos(el) * r, Math.sin(el) * r, Math.sin(az) * Math.cos(el) * r};
   }

   private static final int[] RAINBOW = new int[]{0xFFFF3B3B, 0xFFFF8A2B, 0xFFFFE23B, 0xFF4BE05A, 0xFF3BB8FF, 0xFF4B5BFF, 0xFFA24BFF};

   /** Радуга: дуга из семи полос на куполе. */
   private static void rainbow(double r, double t, float k) {
      double az0 = 2.2 + Math.sin(t * 0.01) * 0.05;
      double cx = Math.cos(az0);
      double cz = Math.sin(az0);
      double sx = -cz;
      double sz = cx;
      int seg = 40;
      double rho0 = 0.62;
      double band = 0.028;

      for (int b = 0; b < RAINBOW.length; b++) {
         double rhoOut = rho0 + (RAINBOW.length - b) * band;
         double rhoIn = rhoOut - band;

         for (int s = 0; s < seg; s++) {
            double th0 = Math.PI * s / seg;
            double th1 = Math.PI * (s + 1) / seg;
            float f0 = (float)Math.pow(Math.sin(th0), 0.6);
            float f1 = (float)Math.pow(Math.sin(th1), 0.6);
            double[] p0 = arc(cx, cz, sx, sz, rhoOut, th0, r);
            double[] p1 = arc(cx, cz, sx, sz, rhoOut, th1, r);
            double[] p2 = arc(cx, cz, sx, sz, rhoIn, th1, r);
            double[] p3 = arc(cx, cz, sx, sz, rhoIn, th0, r);
            float a0 = 0.30F * k * f0;
            float a1 = 0.30F * k * f1;
            Gfx.quad(p0[0], p0[1], p0[2], RAINBOW[b], a0, p1[0], p1[1], p1[2], RAINBOW[b], a1,
                  p2[0], p2[1], p2[2], RAINBOW[b], a1, p3[0], p3[1], p3[2], RAINBOW[b], a0);
         }
      }
   }

   private static double[] arc(double cx, double cz, double sx, double sz, double rho, double th, double r) {
      double cr = Math.cos(rho);
      double sr = Math.sin(rho);
      double ct = Math.cos(th);
      double st = Math.sin(th);
      return new double[]{(cx * cr + sx * ct * sr) * r, st * sr * r, (cz * cr + sz * ct * sr) * r};
   }

   /** Падающие звёзды и метеоры: каждый слот времени даёт новую траекторию. */
   private static void streaks(double r, double t, float k, int count, double len, int head, int tail, double fat) {
      for (int i = 0; i < count; i++) {
         double period = 1.8 + Gfx.rnd(i, 31) * 2.4;
         double shifted = t + Gfx.rnd(i, 32) * period;
         int slot = (int)(shifted / period) * 31 + i;
         double life = shifted % period / period;
         double az = Gfx.rnd(slot, 33) * 6.283;
         double el = 0.45 + Gfx.rnd(slot, 34) * 0.8;
         double daz = (Gfx.rnd(slot, 35) - 0.5) * 1.4;
         double del = -0.35 - Gfx.rnd(slot, 36) * 0.3;
         float a = (float)Math.sin(Math.PI * life) * k;
         double[] prev = dir(az + daz * life, el + del * life, r);
         Gfx.glow(prev[0], prev[1], prev[2], r * 0.018 * fat, head, a);
         Gfx.glow(prev[0], prev[1], prev[2], r * 0.005 * fat, 0xFFFFFFFF, a);

         for (int s = 1; s <= 10; s++) {
            double back = life - len * s / 10.0;
            double[] p = dir(az + daz * back, el + del * back, r);
            float f0 = 1.0F - (s - 1) / 10.0F;
            float f1 = 1.0F - s / 10.0F;
            Gfx.line(prev[0], prev[1], prev[2], p[0], p[1], p[2], r * 0.007 * fat * f0, r * 0.007 * fat * f1,
                  Ui.lerp(head, tail, s / 10.0F), a * f0, a * f1);
            prev = p;
         }
      }
   }
}
