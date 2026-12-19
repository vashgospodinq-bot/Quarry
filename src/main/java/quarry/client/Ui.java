package quarry.client;

import net.minecraft.client.gl.RenderPipelines;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Ui {
   public static final int PANEL = -266726896;
   public static final int PANEL_BORDER = -12899549;
   public static final int SIDE = -15594486;
   public static final int CARD = -14411500;
   public static final int CARD_HOV = -13754342;
   public static final int CARD_BORDER = -13162207;
   public static final int TEXT = -594716;
   public static final int DIM = -5202544;
   public static final int OFF = -7505040;
   public static final int TRACK = -12965085;
   public static final int PILL = -14937071;
   public static final int HUD_BG = -1071967728;
   public static float GA = 1.0F;
   private static final Identifier FONT = Identifier.of("quarry_client", "ui");
   private static final Identifier FONT_BOLD = Identifier.of("quarry_client", "ui_bold");
   public static final Map<String, String[]> ICONS = Map.of(
      "layers",
      new String[]{"...##...", "..####..", ".######.", "........", ".######.", "........", ".######.", "........"},
      "spark",
      new String[]{"...#....", "...#....", "..###...", "#######.", "..###...", "...#....", "...#....", "........"},
      "search",
      new String[]{"..###...", ".#...#..", ".#...#..", ".#...#..", "..###...", "....##..", ".....##.", "......#."},
      "gear",
      new String[]{"..#..#..", ".######.", ".##..##.", "##....##", "##....##", ".##..##.", ".######.", "..#..#.."},
      "drop",
      new String[]{"...#....", "..###...", ".#####..", ".#####..", "#######.", "#######.", ".#####..", "..###..."},
      "flake",
      new String[]{"#..#..#.", ".#.#.#..", "..###...", "#######.", "..###...", ".#.#.#..", "#..#..#.", "........"}
   );

   public static int fade(int col) {
      if (GA >= 0.999F) {
         return col;
      } else {
         int a = (int)((float)(col >>> 24 & 0xFF) * Math.max(0.0F, GA));
         return a << 24 | col & 16777215;
      }
   }

   public static void fill(DrawContext c, int x1, int y1, int x2, int y2, int col) {
      col = fade(col);
      if (col >>> 24 != 0) {
         c.fill(x1, y1, x2, y2, col);
      }
   }

   static int face() {
      return Config.get("uifont") ? Config.setting("uifont","face") : 2;
   }

   public static Text comp(String s, boolean bold) {
      int face = face();
      if (face == 2) return Text.literal(s).fillStyle(Style.EMPTY.withBold(bold));
      bold |= face == 1;
      return Text.literal(s).fillStyle(Style.EMPTY.withFont(new net.minecraft.text.StyleSpriteSource.Font(bold ? FONT_BOLD : FONT)));
   }

   public static void draw(DrawContext c, TextRenderer f, String s, int x, int y, int col, boolean shadow) {
      col = fade(col);
      if (col >>> 24 >= 5) {
         c.drawText(f, comp(s, false), x, y, col, shadow);
      }
   }

   public static int w(TextRenderer f, String s) {
      return f.getWidth(comp(s, false));
   }

   public static int width(TextRenderer f, String s, boolean bold) {
      return f.getWidth(comp(s, bold));
   }

   public static String trim(TextRenderer f, String s, int maxW) {
      if (w(f, s) <= maxW) {
         return s;
      } else {
         int n = s.length();

         while (n > 0 && w(f, s.substring(0, n) + "\u2026") > maxW) {
            n--;
         }

         return s.substring(0, n) + "\u2026";
      }
   }

   public static void text(DrawContext c, TextRenderer f, String s, int x, int y, int col, float scale, boolean bold, boolean shadow) {
      col = fade(col);
      if (col >>> 24 >= 5) {
         c.getMatrices().pushMatrix();
         c.getMatrices().translate((float)x, (float)y);
         c.getMatrices().scale(scale, scale);
         c.drawText(f, comp(s, bold), 0, 0, col, shadow);
         c.getMatrices().popMatrix();
      }
   }

   public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int col) {
      col = fade(col);
      if (col >>> 24 != 0 && w > 0 && h > 0) {
         int k = (int)Math.max(1L, Math.round(MinecraftClient.getInstance().getWindow().getScaleFactor()));
         if (k > 1) {
            c.getMatrices().pushMatrix();
            c.getMatrices().scale(1.0F / (float)k, 1.0F / (float)k);
            rr(c, x * k, y * k, w * k, h * k, r * k, col);
            c.getMatrices().popMatrix();
         } else {
            rr(c, x, y, w, h, r, col);
         }
      }
   }

   public static void rrectLow(DrawContext c, int x, int y, int w, int h, int r, int col) {
      col = fade(col);
      if (col >>> 24 != 0 && w > 0 && h > 0) {
         rr(c, x, y, w, h, r, col);
      }
   }

   private static void rr(DrawContext c, int x, int y, int w, int h, int r, int col) {
      r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
      c.fill(x, y + r, x + w, y + h - r, col);
      int a0 = col >>> 24 & 0xFF;

      for (int i = 0; i < r; i++) {
         double dy = (double)r - ((double)i + 0.5);
         double inset = (double)r - Math.sqrt(Math.max(0.0, (double)(r * r) - dy * dy));
         int whole = (int)Math.ceil(inset);
         c.fill(x + whole, y + i, x + w - whole, y + i + 1, col);
         c.fill(x + whole, y + h - 1 - i, x + w - whole, y + h - i, col);
         if (whole > 0) {
            int ac = col & 16777215 | (int)((double)a0 * ((double)whole - inset)) << 24;
            c.fill(x + whole - 1, y + i, x + whole, y + i + 1, ac);
            c.fill(x + w - whole, y + i, x + w - whole + 1, y + i + 1, ac);
            c.fill(x + whole - 1, y + h - 1 - i, x + whole, y + h - i, ac);
            c.fill(x + w - whole, y + h - 1 - i, x + w - whole + 1, y + h - i, ac);
         }
      }
   }

   public static void panel(DrawContext c, int x, int y, int w, int h, int r, int fill, int border) {
      rrect(c, x, y, w, h, r, border);
      rrect(c, x + 1, y + 1, w - 2, h - 2, r - 1, fill);
   }

   /** Вертикальный градиент с учётом общей прозрачности (GA). */
   public static void themeBand(DrawContext ctx, int x, int y, int w, int h, int r, int index, float amount) {
      if (w <= 0 || h <= 0) return;
      int radius = Math.min(r, Math.min(w,h)/2);
      double phase = Config.themePhase() + y*.009;
      for (int i=0;i<w;i++) {
         double d = Math.max(0, radius - Math.min(i+.5, w-i-.5));
         int inset = (int)Math.round(radius-Math.sqrt(radius*radius-d*d));
         int color = Config.themeColor(index, phase + 4.6*(i+.5)/w);
         if (amount < 1F) color = lerp(0xC0141A28, color, amount);
         fill(ctx,x+i,y+inset,x+i+1,y+h-inset,color);
      }
   }

   public static void gradV(DrawContext c, int x1, int y1, int x2, int y2, int top, int bottom) {
      top = fade(top);
      bottom = fade(bottom);
      if ((top >>> 24 != 0 || bottom >>> 24 != 0) && x2 > x1 && y2 > y1) {
         c.fillGradient(x1, y1, x2, y2, top, bottom);
      }
   }

   /** Тонкая скруглённая рамка (только контур), рисуется в физических пикселях. */
   public static void ring(DrawContext c, int x, int y, int w, int h, int r, int col) {
      col = fade(col);
      if (col >>> 24 != 0 && w > 2 && h > 2) {
         int k = (int)Math.max(1L, Math.round(MinecraftClient.getInstance().getWindow().getScaleFactor()));
         int t = Math.max(1, k / 2);
         int X = x * k;
         int Y = y * k;
         int W = w * k;
         int H = h * k;
         int R = Math.max(0, Math.min(r * k, Math.min(W, H) / 2));
         c.getMatrices().pushMatrix();
         c.getMatrices().scale(1.0F / (float)k, 1.0F / (float)k);
         c.fill(X + R, Y, X + W - R, Y + t, col);
         c.fill(X + R, Y + H - t, X + W - R, Y + H, col);
         c.fill(X, Y + R, X + t, Y + H - R, col);
         c.fill(X + W - t, Y + R, X + W, Y + H - R, col);
         double innerR = (double)(R - t);

         for (int i = 0; i < R; i++) {
            double dy = (double)R - ((double)i + 0.5);
            int outer = (int)Math.ceil((double)R - Math.sqrt(Math.max(0.0, (double)(R * R) - dy * dy)));
            double exact = (double)R - Math.sqrt(Math.max(0.0, (double)(R * R) - dy * dy));
            if (outer > 0) {
               int edge = col & 16777215 | (int)((col >>> 24) * Math.max(0.0, Math.min(1.0, outer - exact))) << 24;
               c.fill(X + outer - 1, Y + i, X + outer, Y + i + 1, edge);
               c.fill(X + W - outer, Y + i, X + W - outer + 1, Y + i + 1, edge);
               c.fill(X + outer - 1, Y + H - 1 - i, X + outer, Y + H - i, edge);
               c.fill(X + W - outer, Y + H - 1 - i, X + W - outer + 1, Y + H - i, edge);
            }

            int inner;
            if (dy > innerR) {
               inner = R;
            } else {
               inner = (int)Math.ceil((double)t + (innerR - Math.sqrt(Math.max(0.0, innerR * innerR - dy * dy))));
               inner = Math.min(R, Math.max(outer + 1, inner));
            }

            if (inner > outer) {
               c.fill(X + outer, Y + i, X + inner, Y + i + 1, col);
               c.fill(X + W - inner, Y + i, X + W - outer, Y + i + 1, col);
               c.fill(X + outer, Y + H - 1 - i, X + inner, Y + H - i, col);
               c.fill(X + W - inner, Y + H - 1 - i, X + W - outer, Y + H - i, col);
            }
         }

         c.getMatrices().popMatrix();
      }
   }

   public static void glass(DrawContext c, int x, int y, int w, int h, int r) {
      glass(c, x, y, w, h, r, 0);
   }

   private static final Identifier GLASS = Identifier.of("quarry_client", "textures/gui/glass.png");
   private static final Identifier GLASS_HUD = Identifier.of("quarry_client", "textures/gui/glass_hud.png");
   private static final int GW = 1024;
   private static final int GH = 620;

   /** Крупные трещины для меню функций (только с Glass GUI). */
   public static void cracks(DrawContext c, int x, int y, int w, int h, int r, int alpha) {
      if (Config.get("glassgui")) {
         shards(c, GLASS, x, y, w, h, r, alpha, 3.0F);
      }
   }

   /**
    * Трещины стекла внутри скруглённой плашки. Кусок картинки зависит от места на экране:
    * плашка в левом верхнем углу берёт угол картинки, остальные другие участки.
    */
   public static void shards(DrawContext c, Identifier tex, int x, int y, int w, int h, int r, int alpha, float scale) {
      int col = fade(alpha << 24 | 0xFFFFFF);
      if (col >>> 24 < 5 || w <= 2 || h <= 2) {
         return;
      }

      r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
      int k = (int)Math.max(1L, Math.round(MinecraftClient.getInstance().getWindow().getScaleFactor()));
      // пикселей картинки на один пиксель интерфейса
      float zoom = Math.min(scale, Math.min((float)GW / w, (float)GH / h));
      int u = Math.floorMod((x - 6) * 5, Math.max(1, GW - (int)(w * zoom)));
      int v = Math.floorMod((y - 6) * 7, Math.max(1, GH - (int)(h * zoom)));
      int pw = w * k;
      int ph = h * k;
      int pr = r * k;
      float unit = k / zoom;
      int tw = Math.round(GW * unit);
      int th = Math.round(GH * unit);
      float pu = u * unit;
      float pv = v * unit;
      c.getMatrices().pushMatrix();
      c.getMatrices().translate((float)x, (float)y);
      c.getMatrices().scale(1.0F / k, 1.0F / k);
      if (ph > 2 * pr) {
         c.drawTexture(RenderPipelines.GUI_TEXTURED, tex, 0, pr, pu, pv + pr, pw, ph - 2 * pr, tw, th, col);
      }

      for (int i = 0; i < pr; i++) {
         double dy = pr - (i + 0.5);
         int inset = (int)Math.ceil(pr - Math.sqrt(Math.max(0.0, (double)pr * pr - dy * dy)));
         int lw = pw - 2 * inset;
         if (lw > 0) {
            c.drawTexture(RenderPipelines.GUI_TEXTURED, tex, inset, i, pu + inset, pv + i, lw, 1, tw, th, col);
            c.drawTexture(RenderPipelines.GUI_TEXTURED, tex, inset, ph - 1 - i, pu + inset, pv + ph - 1 - i, lw, 1, tw, th, col);
         }
      }

      c.getMatrices().popMatrix();
   }

   /**
    * Плашка HUD. С Glass GUI: нейтральное стекло с мелкими трещинами. Без него: тёмное, как обычно.
    * tint = 0 или ARGB-подсветка (alpha = сила).
    */
   public static void glass(DrawContext c, int x, int y, int w, int h, int r, int tint) {
      if (w > 2 && h > 2) {
         r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
         boolean crack = Config.get("glassgui");
         rrect(c, x, y, w, h, r, crack ? 0x9A4A5466 : 0x8C101822);
         if (tint >>> 24 != 0) {
            rrect(c, x, y, w, h, r, tint);
         }

         if (crack) {
            shards(c, GLASS_HUD, x, y, w, h, r, 0x8C, 2.4F);
         }

         ring(c, x, y, w, h, r, crack ? 0x66E8F4FF : 0x55FFFFFF);
      }
   }

   /** Гладкая картинка с линейной фильтрацией, растянутая в w x h и окрашенная в col. */
   public static void tex(DrawContext c, String name, float x, float y, float w, float h, int size, int col) {
      col = fade(col);
      if (col >>> 24 < 4 || w <= 0.0F || h <= 0.0F) {
         return;
      }

      Identifier id = Identifier.of("quarry_client", "textures/gui/" + name + ".png");
      c.getMatrices().pushMatrix();
      c.getMatrices().translate(x, y);
      c.getMatrices().scale(w / size, h / size);
      c.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0.0F, 0.0F, size, size, size, size, col);
      c.getMatrices().popMatrix();
   }

   /** Гладкая капсула из двух половинок круга и середины. */
   public static void pill(DrawContext c, int x, int y, int w, int h, int col) {
      int fc = fade(col);
      if (fc >>> 24 < 4 || w < h) {
         return;
      }

      Identifier id = Identifier.of("quarry_client", "textures/gui/circle.png");
      c.getMatrices().pushMatrix();
      c.getMatrices().translate((float)x, (float)y);
      c.getMatrices().scale(h / 256.0F, h / 256.0F);
      int total = Math.round(w * 256.0F / h);
      c.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0.0F, 0.0F, 128, 256, 256, 256, fc);
      c.drawTexture(RenderPipelines.GUI_TEXTURED, id, total - 128, 0, 128.0F, 0.0F, 128, 256, 256, 256, fc);
      c.fill(128, 2, total - 128, 254, fc);
      c.getMatrices().popMatrix();
   }

   public static void shadow(DrawContext c, int x, int y, int w, int h, int r) {
      for (int k = 9; k >= 1; k--) {
         int a = (int)(26.0 * (1.0 - (double)k / 10.0));
         rrectLow(c, x - k, y - k + 3, w + 2 * k, h + 2 * k, r + k, a << 24);
      }
   }

   public static void icon(DrawContext c, String name, int x, int y, int s, int col) {
      String[] m = ICONS.get(name);
      if (m != null) {
         for (int r = 0; r < m.length; r++) {
            for (int k = 0; k < m[r].length(); k++) {
               if (m[r].charAt(k) == '#') {
                  fill(c, x + k * s, y + r * s, x + k * s + s, y + r * s + s, col);
               }
            }
         }
      }
   }

   public static void glyph(DrawContext c, String name, int x, int y, int size, int col) {
      int k = (int)Math.max(1L, Math.round(MinecraftClient.getInstance().getWindow().getScaleFactor()));
      int p = size * k;
      int[] a = Glyphs.sample(name, p);
      if (a != null) {
         int ca = col >>> 24 & 0xFF;
         c.getMatrices().pushMatrix();
         c.getMatrices().scale(1.0F / (float)k, 1.0F / (float)k);

         for (int py = 0; py < p; py++) {
            int px = 0;

            while (px < p) {
               int v = a[py * p + px];
               if (v == 0) {
                  px++;
               } else {
                  int e = px;

                  while (e < p && a[py * p + e] == v) {
                     e++;
                  }

                  int al = Math.round((float)(ca * v) / 15.0F);
                  fill(c, x * k + px, y * k + py, x * k + e, y * k + py + 1, al << 24 | col & 16777215);
                  px = e;
               }
            }
         }

         c.getMatrices().popMatrix();
      }
   }

   public static int lerp(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int out = 0;

      for (int s = 24; s >= 0; s -= 8) {
         int ca = a >> s & 0xFF;
         int cb = b >> s & 0xFF;
         out |= ((int)((float)ca + (float)(cb - ca) * t) & 0xFF) << s;
      }

      return out;
   }
}
