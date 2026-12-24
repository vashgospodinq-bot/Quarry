package quarry.client;

import net.minecraft.client.gui.DrawContext;

/** Animated accents shared by the menu and every HUD card. */
final class Polish {
   private Polish() {}

   /** Gradient rim with a light running along the top and bottom edges. */
   static void edge(DrawContext g, int x, int y, int w, int h, int r) {
      if (w < 16 || h < 10) return;
      int a = Config.accent() & 0xFFFFFF, b = Config.accent2() & 0xFFFFFF;
      double t = (System.nanoTime() % 600_000_000_000L) * 1e-9;
      float wave = .5F + .5F * (float)Math.sin(t * 1.4 + (x + y) * .012);
      Ui.ring(g, x, y, w, h, r, 0x78000000 | Ui.lerp(a, b, wave) & 0xFFFFFF);
      int inset = Math.max(2, r), span = w - inset * 2;
      if (span < 8) return;
      int len = Math.max(6, span / 3);
      double k = (t * .28 + (x * .0031 + y * .0017)) % 1.0;
      shine(g, x + inset, y, span, (int)(k * (span + len)) - len, len, a);
      shine(g, x + inset, y + h - 1, span, span - (int)(k * (span + len)), len, b);
   }

   private static void shine(DrawContext g, int left, int y, int span, int at, int len, int rgb) {
      for (int i = 0; i < len; i += 4) {
         int px = at + i;
         if (px < 0 || px >= span) continue;
         float s = (float)Math.sin(Math.PI * i / len);
         g.fill(left + px, y, left + Math.min(span, px + 4), y + 1, (int)(230 * s * s * Ui.GA) << 24 | Ui.lerp(rgb, 0xFFFFFF, s * .5F) & 0xFFFFFF);
      }
   }

   /** Darker readable backing, drifting stars and a glowing rim behind the menu. */
   static void menu(DrawContext g, int x, int y, int w, int h) {
      int a = Config.accent() & 0xFFFFFF, b = Config.accent2() & 0xFFFFFF;
      double t = (System.nanoTime() % 600_000_000_000L) * 1e-9;
      Ui.rrect(g, x, y, w, h, 20, 0x8C070914);
      for (int i = 0; i < 64; i++) {
         double v = Math.sin(i * 91.7 + 13.1) * 43758.5453;
         float seed = (float)(v - Math.floor(v));
         int sx = x + 10 + (int)((seed * w + t * (2 + i % 5)) % Math.max(1, w - 20));
         int sy = y + 10 + (int)(((i * 37.3) + Math.sin(t * .4 + i) * 6 + h) % Math.max(1, h - 20));
         float tw = .5F + .5F * (float)Math.sin(t * 1.8 + i * 2.1);
         int c = i % 2 == 0 ? a : b;
         g.fill(sx, sy, sx + 1, sy + 1, (int)(40 + 170 * tw) << 24 | c);
         if (i % 7 == 0) {
            g.fill(sx - 2, sy, sx + 3, sy + 1, (int)(90 * tw) << 24 | c);
            g.fill(sx, sy - 2, sx + 1, sy + 3, (int)(90 * tw) << 24 | c);
         }
      }
      for (int i = 3; i >= 1; i--)
         Ui.ring(g, x - i, y - i, w + i * 2, h + i * 2, 20 + i, (70 / i) << 24 | Ui.lerp(a, b, .5F + .5F * (float)Math.sin(t + i * .5)) & 0xFFFFFF);
      edge(g, x, y, w, h, 20);
   }
}
