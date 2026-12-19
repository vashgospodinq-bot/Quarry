package quarry.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Ещё 15 визуальных эффектов: аура, погода, эффекты удара и экранные. */
@Environment(EnvType.CLIENT)
public final class More {
   /** {x, y, z, время, seed} */
   private static final List<double[]> SLASHES = new ArrayList<>();
   private static final List<double[]> WAVES = new ArrayList<>();
   private static int lastHits = 0;
   private static ClientPlayerEntity lastPlayer;
   private static boolean wasAir = false;
   private static double fall = 0.0;
   private static long hitAt = 0L;
   private static float speedFade = 0.0F;
   private static float barsFade = 0.0F;

   static void tick(MinecraftClient mc) {
      ClientPlayerEntity p = mc.player;
      if (p == null || mc.world == null || p != lastPlayer) {
         lastPlayer = p;
         wasAir = false;
         fall = 0;
         SLASHES.clear();
         WAVES.clear();
         lastHits = Combat.hits;
         return;
      }

      long now = System.currentTimeMillis();
      if (Combat.hits > lastHits) {
         hitAt = now;
         LivingEntity t = Combat.target;
         if (t != null && Config.get("hitslash")) {
            SLASHES.add(new double[]{t.getX(), t.getY() + t.getHeight() * 0.6, t.getZ(), now, Combat.hits});
         }
      }

      lastHits = Combat.hits;
      if (!Config.get("shockwave") || p.isTouchingWater() || p.hasVehicle()) {
         WAVES.clear();
         fall = 0;
         wasAir = false;
      } else if (!p.isOnGround()) {
         wasAir = true;
         fall = Math.max(fall, -p.getVelocity().y);
      } else {
         if (wasAir && fall > 0.25 && Config.get("shockwave")) {
            if (WAVES.size() >= 5) WAVES.remove(0);
            WAVES.add(new double[]{p.getX(), p.getY() + 0.05, p.getZ(), now, Math.min(2.0, fall * 2.2)});
         }

         wasAir = false;
         fall = 0.0;
      }

      SLASHES.removeIf(s -> now - s[3] > 450.0);
      WAVES.removeIf(s -> now - s[3] > 700.0);
   }

   /** Вызывается из Extras, когда буфер свечения уже открыт. */
   static void world(Vec3d cam, float pt, double t, double px, double py, double pz, double h, boolean third) {
      long now = System.currentTimeMillis();
      if (Config.get("halo") && third) {
         double y = py + h + 0.28 + Math.sin(t * 2.0) * 0.03;
         // мягкое свечение вокруг объёмного кольца (само кольцо рисуется в solid)
         Gfx.ring(px, y, pz, 0.3, 0.14, Gfx.color("halo", 0.0), 0.4F);
      }

      if (third && Config.get("orbs")) {
         int n = Config.setting("orbs", "count");

         for (int i = 0; i < n; i++) {
            double a = t * 1.8 + i * Math.PI * 2.0 / n;

            for (int k = 0; k < 9; k++) {
               double b = a - k * 0.09;
               Gfx.glow(px + Math.cos(b) * 1.05, py + h * 0.55 + Math.sin(t * 2.3 + i - k * 0.1) * 0.3, pz + Math.sin(b) * 1.05,
                     0.16 * (1.0 - k / 11.0), Gfx.color("orbs", (double)i / n), 0.75F * (1.0F - k / 9.0F));
            }
         }
      }

      if (third && Config.get("saturn")) {
         for (int r = 0; r < 3; r++) {
            double rad = 0.75 + r * 0.2;
            double[] prev = null;

            for (int k = 0; k <= 48; k++) {
               double a = k * Math.PI / 24.0;
               double[] cur = new double[]{px + Math.cos(a) * rad, py + h * 0.5 + Math.sin(a + t * 0.8) * rad * 0.3, pz + Math.sin(a) * rad};
               if (prev != null) {
                  Gfx.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], 0.045, 0.045, Gfx.color("saturn", r / 2.0), 0.6F, 0.6F);
               }

               prev = cur;
            }
         }
      }

      if (third && Config.get("tornado")) {
         for (int s = 0; s < 3; s++) {
            double[] prev = null;

            for (int k = 0; k <= 36; k++) {
               double f = k / 36.0;
               double a = t * 5.0 + s * 2.0944 + f * 8.0;
               double rad = 0.35 + f * 0.75;
               double[] cur = new double[]{px + Math.cos(a) * rad, py + f * (h + 0.3), pz + Math.sin(a) * rad};
               if (prev != null) {
                  float al = (float)Math.sin(Math.PI * f) * 0.75F;
                  Gfx.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], 0.06, 0.06, Gfx.color("tornado", f), al, al);
               }

               prev = cur;
            }
         }
      }

      if (Config.get("bubbles")) {
         cells(cam, px, pz, 3.0, 10.0, 1, 41, (wx, wz, hs, fade) -> {
            double[] r = random(hs);
            double base = cam.y + py - 0.5;
            double wy = wrap(r[2] * 5.0 + t * (0.25 + r[3] * 0.35), base, 5.0);
            float al = (float)(fade * Math.min(1.0, Math.sin(Math.PI * (wy - base) / 5.0) * 2.0));
            double x = wx + Math.sin(t * 0.8 + r[0] * 6.0) * 0.25 - cam.x;
            double z = wz + Math.cos(t * 0.7 + r[1] * 6.0) * 0.25 - cam.z;
            bubble(x, wy - cam.y, z, 0.06 + r[4] * 0.1, Gfx.color("bubbles", r[5]), al);
         });
      }

      if (Config.get("constellation")) {
         List<double[]> pts = new ArrayList<>();
         double base = cam.y + py - 0.2;
         cells(cam, px, pz, 3.0, 9.0, 1, 51, (wx, wz, hs, fade) -> {
            double[] r = random(hs);
            double wy = wrap(r[2] * 4.0, base, 4.0);
            double a = fade * Math.min(1.0, Math.sin(Math.PI * (wy - base) / 4.0) * 2.5);
            pts.add(new double[]{wx - cam.x, wy - cam.y + Math.sin(t * 0.7 + r[0] * 6.0) * 0.12, wz - cam.z, a});
         });
         int col = Gfx.color("constellation", 0.5);

         for (int i = 0; i < pts.size(); i++) {
            double[] p = pts.get(i);
            Gfx.glow(p[0], p[1], p[2], 0.1, col, (float)p[3] * 0.9F);
            Gfx.glow(p[0], p[1], p[2], 0.03, 0xFFFFFFFF, (float)p[3]);

            for (int j = i + 1; j < pts.size(); j++) {
               double[] q = pts.get(j);
               double dx = p[0] - q[0];
               double dy = p[1] - q[1];
               double dz = p[2] - q[2];
               double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
               if (d < 3.6) {
                  float al = (float)((1.0 - d / 3.6) * Math.min(p[3], q[3]));
                  Gfx.line(p[0], p[1], p[2], q[0], q[1], q[2], 0.016, 0.016, col, al, al);
               }
            }
         }
      }

      if (Config.get("lanterns")) {
         cells(cam, px, pz, 9.0, 30.0, 1, 61, (wx, wz, hs, fade) -> {
            double[] r = random(hs);
            double base = cam.y + py;
            double wy = wrap(r[2] * 20.0 + t * 0.35, base, 20.0);
            float al = (float)(fade * Math.min(1.0, Math.sin(Math.PI * (wy - base) / 20.0) * 2.0));
            double x = wx + Math.sin(t * 0.2 + r[0] * 6.0) * 0.8 - cam.x;
            double y = wy - cam.y + 1.0;
            double z = wz - cam.z;
            Gfx.line(x, y - 0.22, z, x, y + 0.22, z, 0.2, 0.2, 0xFFFF9A3C, al * 0.85F, al * 0.85F);
            Gfx.glow(x, y, z, 0.8, 0xFFFF7A1F, al * 0.3F);
            Gfx.glow(x, y - 0.14, z, 0.1, 0xFFFFF0B0, al);
         });
      }

      LivingEntity target = Combat.target;
      if (Config.get("targetbeam") && target != null && target.isAlive()) {
         double x = MathHelper.lerp((double)pt, target.lastX, target.getX()) - cam.x;
         double y = MathHelper.lerp((double)pt, target.lastY, target.getY()) - cam.y;
         double z = MathHelper.lerp((double)pt, target.lastZ, target.getZ()) - cam.z;
         int col = Gfx.color("targetbeam", 0.0);
         float al = 0.6F + 0.2F * (float)Math.sin(t * 6.0);
         Gfx.line(x, y + target.getHeight() + 0.3, z, x, y + 14.0, z, 0.3, 0.05, col, al, 0.0F);
         Gfx.line(x, y + target.getHeight() + 0.3, z, x, y + 9.0, z, 0.06, 0.01, 0xFFFFFFFF, al, 0.0F);
         Gfx.ring(x, y + 0.05, z, target.getWidth() * 0.9 + 0.2, 0.1, col, al);
      }

      for (double[] s : SLASHES) {
         double age = Math.min(1.0, (now - s[3]) / 450.0);
         float al = (float)(1.0 - age);
         double x = s[0] - cam.x;
         double y = s[1] - cam.y;
         double z = s[2] - cam.z;
         double ang = Gfx.rnd((int)s[4], 71) * Math.PI;
         double len = 0.4 + Math.min(1.0, age * 3.0) * 0.9;
         double dx = (Gfx.rx * Math.cos(ang) + Gfx.ux * Math.sin(ang)) * len;
         double dy = Gfx.uy * Math.sin(ang) * len;
         double dz = (Gfx.rz * Math.cos(ang) + Gfx.uz * Math.sin(ang)) * len;
         int col = Gfx.color("hitslash", 0.3);
         Gfx.line(x, y, z, x + dx, y + dy, z + dz, 0.13 * al, 0.0, col, al, al);
         Gfx.line(x, y, z, x - dx, y - dy, z - dz, 0.13 * al, 0.0, col, al, al);
         Gfx.line(x, y, z, x + dx * 0.8, y + dy * 0.8, z + dz * 0.8, 0.035 * al, 0.0, 0xFFFFFFFF, al, al);
         Gfx.line(x, y, z, x - dx * 0.8, y - dy * 0.8, z - dz * 0.8, 0.035 * al, 0.0, 0xFFFFFFFF, al, al);
      }

      for (double[] s : WAVES) {
         double age = Math.clamp((now - s[3]) / 700.0, 0.0, 1.0);
         double power = s[4] * Config.setting("shockwave", "size") / 100.0;
         MotionEffects.landing(s[0]-cam.x, s[1]-cam.y, s[2]-cam.z, age, power);
      }
   }

   interface Cell {
      void draw(double worldX, double worldZ, int hash, double fade);
   }

   /** Обходит клетки мира вокруг игрока. Положение частиц зависит только от клетки, а не от игрока. */
   static void cells(Vec3d cam, double px, double pz, double size, double radius, int per, int salt, Cell out) {
      double cx = cam.x + px;
      double cz = cam.z + pz;

      for (int ix = MathHelper.floor((cx - radius) / size); ix <= MathHelper.floor((cx + radius) / size); ix++) {
         for (int iz = MathHelper.floor((cz - radius) / size); iz <= MathHelper.floor((cz + radius) / size); iz++) {
            for (int k = 0; k < per; k++) {
               int h = ix * 73856093 ^ iz * 19349663 ^ (k + salt) * 83492791;
               h ^= h >>> 13;
               h *= 1274126177;
               h ^= h >>> 16;
               double wx = (ix + (h & 1023) / 1024.0) * size;
               double wz = (iz + (h >>> 10 & 1023) / 1024.0) * size;
               double d = Math.sqrt((wx - cx) * (wx - cx) + (wz - cz) * (wz - cz));
               double fade = Math.min(1.0, (radius - d) / (radius * 0.35));
               if (fade > 0.0) {
                  out.draw(wx, wz, h, fade);
               }
            }
         }
      }
   }

   static double[] random(int h) {
      double[] r = new double[6];

      for (int i = 0; i < 6; i++) {
         h = h * 1103515245 + 12345;
         r[i] = (h >>> 8 & 0xFFFF) / 65536.0;
      }

      return r;
   }

   /** Высота в мире, перенесённая в окно [base, base + period). */
   static double wrap(double y, double base, double period) {
      double m = (y - base) % period;
      return base + (m < 0.0 ? m + period : m);
   }

   private static void bubble(double x, double y, double z, double size, int col, float al) {
      for (int k = 0; k < 24; k++) {
         double b0 = k * Math.PI / 12.0;
         double b1 = (k + 1) * Math.PI / 12.0;
         Gfx.line(x + (Gfx.rx * Math.cos(b0) + Gfx.ux * Math.sin(b0)) * size, y + Gfx.uy * Math.sin(b0) * size,
               z + (Gfx.rz * Math.cos(b0) + Gfx.uz * Math.sin(b0)) * size,
               x + (Gfx.rx * Math.cos(b1) + Gfx.ux * Math.sin(b1)) * size, y + Gfx.uy * Math.sin(b1) * size,
               z + (Gfx.rz * Math.cos(b1) + Gfx.uz * Math.sin(b1)) * size, 0.012, 0.012, col, al * 0.8F, al * 0.8F);
      }

      Gfx.glow(x, y, z, size, col, al * 0.15F);
      Gfx.glow(x - Gfx.rx * size * 0.35, y + size * 0.4, z - Gfx.rz * size * 0.35, size * 0.3, 0xFFFFFFFF, al * 0.8F);
   }

   /** Непрозрачные вещи (обычное смешивание): лепестки сакуры и объёмный нимб. */
   static void solid(Vec3d cam, double t, double px, double py, double pz, double h, boolean third) {
      if (Config.get("sakura")) {
         int per = Math.max(1, Config.budget(Config.setting("sakura", "count")) / 40);
         cells(cam, px, pz, 3.0, 11.0, per, 31, (wx, wz, hash, fade) -> {
            double[] r = random(hash);
            double base = cam.y + py - 1.0;
            double wy = wrap(r[2] * 8.0 - t * (0.45 + r[3] * 0.4), base, 8.0);
            float al = (float)(fade * Math.min(1.0, Math.sin(Math.PI * (wy - base) / 8.0) * 3.0));
            double x = wx + Math.sin(t * 1.1 + r[0] * 6.0) * 0.6 - cam.x;
            double z = wz + Math.cos(t * 0.9 + r[1] * 6.0) * 0.6 - cam.z;
            // две оси плоскости лепестка, кувыркаются в полёте
            double s = t * (0.8 + r[4]) + r[0] * 6.0;
            double q = 0.6 + Math.sin(t * 1.4 + r[1] * 6.0) * 0.7;
            double[] a = new double[]{Math.cos(s), 0.0, Math.sin(s)};
            double[] b = new double[]{-Math.sin(s) * Math.cos(q), Math.sin(q), Math.cos(s) * Math.cos(q)};
            int tint = Config.setting("sakura", "color") == 0 ? 0xFFF4719F : Gfx.color("sakura", r[5]);
            int tip = Ui.lerp(tint, 0xFFFFFFFF, 0.72F);
            double y = wy - cam.y;
            if (r[5] < 0.14) {
               for (int i = 0; i < 5; i++) {
                  double ang = i * Math.PI * 2.0 / 5.0;
                  petal(x, y, z, a, b, ang, 0.13, tint, tip, al);
               }

               Gfx.glow(x, y + 0.004, z, 0.04, 0xFFFFD54A, al);
               Gfx.glow(x, y - 0.004, z, 0.04, 0xFFFFD54A, al);
            } else {
               petal(x, y, z, a, b, 0.0, 0.15, tint, tip, al);
            }
         });
      }

      if (third && Config.get("halo")) {
         halo(px, py + h + 0.28 + Math.sin(t * 2.0) * 0.03, pz, t);
      }
   }

   /** Лепесток сакуры: сердечко с выемкой на конце. */
   private static void petal(double x, double y, double z, double[] a, double[] b, double ang, double len,
         int base, int tip, float al) {
      double[][] shape = new double[][]{{0.0, 0.0}, {0.3, 0.3}, {0.68, 0.43}, {0.98, 0.24}, {0.8, 0.0},
            {0.98, -0.24}, {0.68, -0.43}, {0.3, -0.3}};
      double c = Math.cos(ang);
      double s = Math.sin(ang);
      double[][] p = new double[shape.length][];
      int[] col = new int[shape.length];

      for (int i = 0; i < shape.length; i++) {
         double u = shape[i][0] * c - shape[i][1] * s;
         double v = shape[i][0] * s + shape[i][1] * c;
         p[i] = new double[]{x + (a[0] * u + b[0] * v) * len, y + (a[1] * u + b[1] * v) * len, z + (a[2] * u + b[2] * v) * len};
         col[i] = Ui.lerp(base, tip, (float)Math.min(1.0, shape[i][0] * 1.1));
      }

      double mu = 0.5 * c;
      double mv = 0.5 * s;
      double cx = x + (a[0] * mu + b[0] * mv) * len;
      double cy = y + (a[1] * mu + b[1] * mv) * len;
      double cz = z + (a[2] * mu + b[2] * mv) * len;
      int mid = Ui.lerp(base, tip, 0.55F);

      for (int i = 0; i < shape.length; i++) {
         int j = (i + 1) % shape.length;
         Gfx.quad(cx, cy, cz, mid, al, p[i][0], p[i][1], p[i][2], col[i], al,
               p[j][0], p[j][1], p[j][2], col[j], al, cx, cy, cz, mid, al);
      }
   }

   /** Объёмный нимб: тор с простым освещением, слегка покачивается. */
   private static void halo(double x, double y, double z, double t) {
      int n = 40;
      int m = 12;
      int base = Gfx.color("halo", 0.0);
      double tiltX = Math.sin(t * 1.3) * 0.12;
      double tiltZ = Math.cos(t * 1.1) * 0.12;

      for (int i = 0; i < n; i++) {
         for (int j = 0; j < m; j++) {
            double[][] p = new double[4][];
            int[] col = new int[4];

            for (int k = 0; k < 4; k++) {
               double u = (i + (k == 1 || k == 2 ? 1 : 0)) * Math.PI * 2.0 / n;
               double v = (j + (k >= 2 ? 1 : 0)) * Math.PI * 2.0 / m;
               double ring = 0.3 + 0.05 * Math.cos(v);
               double ox = Math.cos(u) * ring;
               double oz = Math.sin(u) * ring;
               p[k] = new double[]{x + ox, y + 0.05 * Math.sin(v) + ox * tiltX + oz * tiltZ, z + oz};
               double light = Math.cos(v) * Math.cos(u - t * 1.5) * 0.45 + Math.sin(v) * 0.8;
               col[k] = light > 0.0 ? Ui.lerp(base, 0xFFFFFFFF, (float)Math.min(1.0, light * light * 1.3))
                     : Ui.lerp(base, 0xFF4A3510, (float)Math.min(0.75, -light));
            }

            Gfx.quad(p[0][0], p[0][1], p[0][2], col[0], 1.0F, p[1][0], p[1][1], p[1][2], col[1], 1.0F,
                  p[2][0], p[2][1], p[2][2], col[2], 1.0F, p[3][0], p[3][1], p[3][2], col[3], 1.0F);
         }
      }
   }

   /** Экранные эффекты, рисуются под HUD. */
   static void hud(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
      long now = System.currentTimeMillis();
      ClientPlayerEntity p = mc.player;
      Flair.hud(ctx, mc, sw, sh);
      if (Config.get("vignette")) {
         int max = Config.setting("vignette", "power");
         float pulse = 0.85F + 0.15F * (float)Math.sin(now / 900.0);
         int rgb = Config.accent() & 0xFFFFFF;
         int bands = 14;

         for (int i = 0; i < bands; i++) {
            float f = 1.0F - (float)i / bands;
            int col = (int)(max * 1.6F * f * f * pulse) << 24 | rgb;
            int in = i * 3;
            ctx.fill(in, in, sw - in, in + 3, col);
            ctx.fill(in, sh - in - 3, sw - in, sh - in, col);
            ctx.fill(in, in + 3, in + 3, sh - in - 3, col);
            ctx.fill(sw - in - 3, in + 3, sw - in, sh - in - 3, col);
         }
      }

      speedFade += ((Config.get("speedlines") && p.isSprinting() ? 1.0F : 0.0F) - speedFade) * 0.08F;
      if (speedFade > 0.02F) {
         double cx = sw / 2.0;
         double cy = sh / 2.0;
         double edge = Math.sqrt(cx * cx + cy * cy);

         for (int i = 0; i < 46; i++) {
            double life = (now / 420.0 + Gfx.rnd(i, 81)) % 1.0;
            double a = Gfx.rnd(i + (int)(now / 420.0 + Gfx.rnd(i, 81)) * 46, 82) * 6.283;
            double start = edge * (0.55 + 0.35 * life);
            int len = (int)(edge * 0.16);
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate((float)cx, (float)cy);
            ctx.getMatrices().rotate((float)a);
            int al = (int)(110.0 * speedFade * Math.sin(Math.PI * life));
            ctx.fill((int)start, 0, (int)start + len, 1, al << 24 | 0xFFFFFF);
            ctx.getMatrices().popMatrix();
         }
      }

      barsFade += ((Config.get("cinebars") ? 1.0F : 0.0F) - barsFade) * 0.1F;
      if (barsFade > 0.01F) {
         int h = Math.round(sh * Config.setting("cinebars", "size") / 100.0F * barsFade);
         ctx.fill(0, 0, sw, h, 0xFF000000);
         ctx.fill(0, sh - h, sw, sh, 0xFF000000);
      }

      long age = now - hitAt;
      if (Config.get("hitmarker") && age < 260L) {
         float al = 1.0F - age / 260.0F;
         int col = (int)(255.0F * al) << 24 | Gfx.color("hitmarker", 0.0) & 0xFFFFFF;
         int off = 4 + (int)(age / 60L);

         for (int k = 0; k < 4; k++) {
            int x = sw / 2 + off + k;
            int y = sh / 2 + off + k;
            int mx = sw / 2 - off - k;
            int my = sh / 2 - off - k;
            ctx.fill(x, y, x + 1, y + 1, col);
            ctx.fill(mx, y, mx + 1, y + 1, col);
            ctx.fill(x, my, x + 1, my + 1, col);
            ctx.fill(mx, my, mx + 1, my + 1, col);
         }
      }
   }
}
