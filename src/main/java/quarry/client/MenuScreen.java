package quarry.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public class MenuScreen extends Screen {
   private static final String[] TAB_CAT = new String[]{"Visuals", "Interface", "Helper"};
   private static final String[] TAB_RU = new String[]{"Visuals", "HUD", "Utilities"};
   private static final int W = 480;
   private static final int H = 300;
   private static final int SIDE_W = 214;
   private static int tab = 0;
   private static int page = 0;
   private int scroll = 0;
   private int maxScroll = 0;
   private int clipTop = 0;
   private int clipBottom = 0;
   private String query = "";
   private boolean searching = false;
   private String settingsFor = null;
   private int sx;
   private int sy;
   private int sw;
   private int sh;
   private boolean modal = false;
   private String tip = null;
   private MenuScreen.Row dragRow = null;
   private final long opened = System.currentTimeMillis();
   private boolean closing = false;
   private long closeStart = 0L;
   private String shownFor = null;
   private final Smooth settingsAnim = new Smooth();
   private final Map<String, Float> anim = new HashMap<>();
   private final List<MenuScreen.Hit> hits = new ArrayList<>();
   private final List<MenuScreen.Row> rows = new ArrayList<>();

   public MenuScreen() {
      super(Text.literal("Quarry"));
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
   }

   public boolean isClosing() {
      return this.closing;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      long now = System.currentTimeMillis();
      float p;
      if (this.closing) {
         float c = Math.min(1.0F, (float)(now - this.closeStart) / 190.0F);
         p = 1.0F - c * c;
      } else {
         float o = Math.min(1.0F, (float)(now - this.opened) / 230.0F);
         p = 1.0F - (1.0F - o) * (1.0F - o) * (1.0F - o);
      }

      Ui.GA = p;

      try {
         this.renderMenu(ctx, mouseX, mouseY, delta, p);
      } finally {
         Ui.GA = 1.0F;
      }
   }

   private void renderMenu(DrawContext ctx, int mouseX, int mouseY, float delta, float prog) {
      this.hits.clear();
      this.rows.clear();
      this.tip = null;
      int acc = Config.accent();
      Ui.fill(ctx, 0, 0, this.width, this.height, -2013265920);
      boolean xmas = Config.get("christmas");
      if (xmas && Config.setting("christmas", "menu_snow") == 1) {
         Snow.render(ctx, this.width, this.height, Config.setting("christmas", "density"));
      }

      float sc = 0.92F + 0.08F * prog;
      ctx.getMatrices().push();
      ctx.getMatrices().translate(0.0F, (1.0F - prog) * 14.0F, 0.0F);
      ctx.getMatrices().translate((float)this.width / 2.0F, (float)this.height / 2.0F, 0.0F);
      ctx.getMatrices().scale(sc, sc, 1.0F);
      ctx.getMatrices().translate((float)(-this.width) / 2.0F, (float)(-this.height) / 2.0F, 0.0F);
      int px = (this.width - 480) / 2;
      int py = (this.height - 300) / 2 - 24;
      Ui.glass(ctx, px, py, 480, 36, 18);
      Ui.glass(ctx, px, py + 44, 480, 256, 22);
      if (xmas && Config.setting("christmas", "garland") == 1) {
         this.garland(ctx, px, py);
      }

      int tx = px + 26;

      for (int i = 0; i < TAB_RU.length; i++) {
         boolean sel = tab == i && page == 0 && this.query.isEmpty();
         String nm = TAB_RU[i];
         int w = Ui.width(this.textRenderer, nm, sel);
         if (sel) {
            Ui.rrect(ctx, tx - 10, py + 5, w + 20, 26, 13, acc & 16777215 | 0x55000000);
            Ui.ring(ctx, tx - 10, py + 5, w + 20, 26, 13, acc & 16777215 | 0xAA000000);
         }

         Ui.text(ctx, this.textRenderer, nm, tx, py + 14, sel ? -1 : -5202544, 1.0F, sel, false);
         int idx = i;
         this.hits.add(new MenuScreen.Hit(tx - 10, py + 5, w + 20, 26, () -> {
            tab = idx;
            page = 0;
            this.query = "";
            this.scroll = 0;
         }, null, false));
         tx += w + 24;
      }

      int sbx = px + 480 - 176;
      int sby = py + 6;
      int sbw = 156;
      Ui.rrect(ctx, sbx, sby, sbw, 24, 12, 0x30FFFFFF);
      Ui.ring(ctx, sbx, sby, sbw, 24, 12, this.searching ? acc : 0x55FFFFFF);
      Ui.glyph(ctx, "search", sbx + 9, sby + 7, 10, -5202544);
      boolean caret = this.searching && System.currentTimeMillis() / 500L % 2L == 0L;
      if (this.query.isEmpty() && !this.searching) {
         Ui.draw(ctx, this.textRenderer, "Search", sbx + 24, sby + 8, -7505040, false);
      } else {
         Ui.draw(ctx, this.textRenderer, this.query + (caret ? "|" : ""), sbx + 24, sby + 8, -1, false);
      }

      this.hits.add(new MenuScreen.Hit(sbx, sby, sbw, 24, () -> this.searching = true, null, false));
      this.clipTop = py + 56;
      this.clipBottom = py + 300 - 12;
      ctx.enableScissor(px + 8, this.clipTop, px + 480 - 8, this.clipBottom);
      boolean themes = page == 1 && this.query.isEmpty();
      if (themes) {
         int cardW = 106;

         for (int i = 0; i < Config.THEME_COLORS.length; i++) {
            int bx = px + 16 + i % 4 * (cardW + 8);
            int by = this.clipTop + i / 4 * 76;
            boolean selx = i == Config.theme();
            int c1 = Config.THEME_COLORS[i];
            int c2 = Config.THEME_COLORS2[i];
            Ui.rrect(ctx, bx, by, cardW, 68, 16, selx ? c1 & 16777215 | 0x40000000 : 0x26FFFFFF);
            Ui.ring(ctx, bx, by, cardW, 68, 16, selx ? c1 : 0x44FFFFFF);
            Ui.rrect(ctx, bx + cardW / 2 - 14, by + 9, 28, 28, 14, c1);
            int gx = bx + cardW / 2 - 18;

            for (int k = 0; k < 36; k++) {
               Ui.fill(ctx, gx + k, by + 43, gx + k + 1, by + 46, Ui.lerp(c1, c2, (float)k / 35.0F));
            }

            String nmx = Config.THEME_NAMES[i];
            Ui.draw(ctx, this.textRenderer, nmx, bx + cardW / 2 - Ui.w(this.textRenderer, nmx) / 2, by + 52, selx ? -1 : -5202544, false);
            int idx = i;
            this.hits.add(new MenuScreen.Hit(bx, by, cardW, 68, () -> Config.setTheme(idx), null, false));
         }

         this.maxScroll = 0;
      } else {
         List<String[]> shown = new ArrayList<>();
         String q = this.query.toLowerCase();

         for (String[] f : Config.FEATURES) {
            if (q.isEmpty() ? f[0].equals(TAB_CAT[tab]) : f[2].toLowerCase().contains(q) || f[3].toLowerCase().contains(q)) {
               shown.add(f);
            }
         }

         int cardW = 220;
         int rowsN = (shown.size() + 1) / 2;
         this.maxScroll = Math.max(0, rowsN * 44 - (this.clipBottom - this.clipTop) + 4);
         this.scroll = Math.max(0, Math.min(this.maxScroll, this.scroll));
         if (shown.isEmpty()) {
            Ui.draw(ctx, this.textRenderer, "Nothing found", px + 18, this.clipTop + 8, -7505040, false);
         }

         for (int n = 0; n < shown.size(); n++) {
            int bx = px + 16 + n % 2 * (cardW + 8);
            int by = this.clipTop + n / 2 * 44 - this.scroll;
            if (by + 36 >= this.clipTop && by <= this.clipBottom) {
               this.card(ctx, shown.get(n), bx, by, cardW, mouseX, mouseY, delta, acc);
            }
         }
      }

      ctx.disableScissor();
      if (this.maxScroll > 0) {
         int trackH = this.clipBottom - this.clipTop;
         int barH = Math.max(24, trackH * trackH / (trackH + this.maxScroll));
         Ui.rrect(ctx, px + 480 - 12, this.clipTop + (trackH - barH) * this.scroll / this.maxScroll, 3, barH, 1, 0x66FFFFFF);
      }

      int dw = 106;
      int dh = 46;
      int dx = (this.width - dw) / 2;
      int dy = py + 300 + 14;
      Ui.glass(ctx, dx, dy, dw, dh, 23);
      String[] dockIcons = new String[]{"gear", "palette"};

      for (int i = 0; i < 2; i++) {
         int bx = dx + 12 + i * 46;
         boolean selx = page == i;
         Ui.rrect(ctx, bx, dy + 6, 34, 34, 17, selx ? acc : 0x30FFFFFF);
         Ui.glyph(ctx, dockIcons[i], bx + 8, dy + 14, 18, selx ? -16051946 : -5202544);
         int pg = i;
         this.hits.add(new MenuScreen.Hit(bx, dy + 6, 34, 34, () -> {
            page = pg;
            this.query = "";
            this.scroll = 0;
         }, null, false));
      }

      String hint = "LMB toggle   \u00b7   RMB settings   \u00b7   Right Shift close   \u00b7   v0.9";
      Ui.draw(ctx, this.textRenderer, hint, (this.width - Ui.w(this.textRenderer, hint)) / 2, dy + dh + 10, -7505040, false);
      float sa = this.settingsAnim.to(this.settingsFor != null ? 1.0F : 0.0F, 16.0F);
      if (this.settingsFor != null) {
         this.shownFor = this.settingsFor;
      } else if (sa < 0.02F) {
         this.shownFor = null;
      }

      if (this.shownFor != null) {
         String keep = this.settingsFor;
         this.settingsFor = this.shownFor;
         float save = Ui.GA;
         Ui.GA = save * sa;
         ctx.getMatrices().push();
         ctx.getMatrices().translate((1.0F - sa) * -12.0F, 0.0F, 0.0F);
         this.drawSettings(ctx, px, py, acc);
         ctx.getMatrices().pop();
         Ui.GA = save;
         this.settingsFor = keep;
      }

      if (this.tip != null && this.settingsFor == null) {
         int tw = Ui.w(this.textRenderer, this.tip) + 14;
         int tipX = Math.min(this.width - tw - 4, mouseX + 12);
         int tipY = mouseY + 14;
         Ui.glass(ctx, tipX, tipY, tw, 18, 8);
         Ui.draw(ctx, this.textRenderer, this.tip, tipX + 7, tipY + 5, -594716, false);
      }

      ctx.getMatrices().pop();
      super.render(ctx, mouseX, mouseY, delta);
   }

   private void garland(DrawContext ctx, int px, int py) {
      for (int x = px + 14; x < px + 480 - 24; x += 11) {
         Ui.rrect(ctx, x, py - 3, 15, 5 + x * 7 % 3, 3, -722949);
      }

      int[] cols = new int[]{-1555125, -868018, -12599446, -11826177};
      long t = System.currentTimeMillis();

      for (int x = px + 24; x < px + 480 - 24; x += 2) {
         double u = (double)(x - px - 24) / 432.0;
         Ui.fill(
            ctx,
            x,
            py + 5 + (int)Math.round(5.0 * Math.abs(Math.sin(u * Math.PI * 6.0))),
            x + 2,
            py + 6 + (int)Math.round(5.0 * Math.abs(Math.sin(u * Math.PI * 6.0))),
            -13739206
         );
      }

      for (int i = 0; i < 10; i++) {
         double u = ((double)i + 0.5) / 10.0;
         int bx = px + 24 + (int)(u * 432.0);
         int by = py + 8 + (int)Math.round(5.0 * Math.abs(Math.sin(u * Math.PI * 6.0)));
         float tw = 0.6F + 0.4F * (float)Math.sin((double)t / 300.0 + (double)i * 1.7);
         int c = cols[i % 4];
         Ui.rrect(ctx, bx - 4, by - 3, 10, 10, 5, c & 16777215 | (int)(70.0F * tw) << 24);
         Ui.rrect(ctx, bx - 2, by - 1, 6, 6, 3, c);
      }
   }

   private void card(DrawContext ctx, String[] f, int bx, int by, int w, int mx, int my, float delta, int acc) {
      boolean hov = mx >= bx && mx < bx + w && my >= by && my < by + 36 && my >= this.clipTop && my < this.clipBottom;
      boolean on = Config.get(f[1]);
      float a = this.anim.getOrDefault(f[1], on ? 1.0F : 0.0F);
      a += ((on ? 1.0F : 0.0F) - a) * Math.min(1.0F, delta * 0.5F);
      this.anim.put(f[1], a);
      if (a > 0.02F) {
         for (int k = 6; k >= 1; k--) {
            int al = (int)(46.0 * (1.0 - (double)k / 7.0) * (double)a);
            Ui.rrectLow(ctx, bx - k, by - k, w + 2 * k, 36 + 2 * k, 18 + k, acc & 16777215 | al << 24);
         }
      }

      Ui.rrect(ctx, bx, by, w, 36, 18, hov ? 0x3CFFFFFF : 0x26FFFFFF);
      if (a > 0.02F) {
         Ui.rrect(ctx, bx, by, w, 36, 18, acc & 16777215 | (int)(a * 52.0F) << 24);
      }

      Ui.gradV(ctx, bx + 18, by + 1, bx + w - 18, by + 12, 0x22FFFFFF, 0x00FFFFFF);
      Ui.ring(ctx, bx, by, w, 36, 18, Ui.lerp(hov ? 0x77FFFFFF : 0x44FFFFFF, acc, a * 0.85F));
      if (a > 0.02F) {
         Ui.rrect(ctx, bx + 7, by + 9, 3, 18, 1, acc & 16777215 | (int)(255.0F * a) << 24);
      }

      Ui.draw(ctx, this.textRenderer, f[2], bx + 16, by + 14, on ? -1 : -7505040, false);
      int tx = bx + w - 46;
      int ty = by + 10;
      Ui.rrect(ctx, tx, ty, 34, 16, 8, Ui.lerp(0x40FFFFFF, acc, a));
      Ui.rrect(ctx, tx + 2 + Math.round(a * 18.0F), ty + 2, 12, 12, 6, -1);
      if (Config.SETTINGS.containsKey(f[1])) {
         for (int i = 0; i < 3; i++) {
            Ui.fill(ctx, tx - 16 + i * 4, by + 17, tx - 14 + i * 4, by + 19, -7505040);
         }
      }

      if (hov) {
         this.tip = f[3];
      }

      this.hits.add(new MenuScreen.Hit(bx, by, w, 36, () -> Config.toggle(f[1]), () -> this.settingsFor = f[1].equals(this.settingsFor) ? null : f[1], true));
   }

   private void drawSettings(DrawContext ctx, int px, int py, int acc) {
      String[] feat = null;

      for (String[] f : Config.FEATURES) {
         if (f[1].equals(this.settingsFor)) {
            feat = f;
         }
      }

      if (feat == null) {
         this.settingsFor = null;
      } else {
         List<Config.Setting> list = Config.SETTINGS.getOrDefault(this.settingsFor, List.of());
         int ph = 46;

         for (Config.Setting s : list) {
            ph += s.choices() != null ? 36 : 52;
         }

         if (list.isEmpty()) {
            ph += 30;
         }

         ph += 8;
         this.sw = 214;
         this.sh = ph;
         this.modal = px - this.sw - 12 < 4;
         if (this.modal) {
            this.sx = (this.width - this.sw) / 2;
            this.sy = (this.height - this.sh) / 2;
            Ui.rrect(ctx, px, py, 480, 300, 18, -1610612736);
         } else {
            this.sx = px - this.sw - 12;
            this.sy = py + 40;
         }

         Ui.glass(ctx, this.sx, this.sy, this.sw, this.sh, 18);
         Ui.text(ctx, this.textRenderer, feat[2], this.sx + 16, this.sy + 14, -1, 1.1F, true, true);
         int ry = this.sy + 40;
         if (list.isEmpty()) {
            Ui.draw(ctx, this.textRenderer, "No extra settings", this.sx + 16, ry + 8, -7505040, false);
         } else {
            for (Config.Setting s : list) {
               int v = Config.setting(this.settingsFor, s.key());
               if (s.choices() != null) {
                  Ui.draw(ctx, this.textRenderer, s.label(), this.sx + 16, ry + 11, -594716, false);
                  int pw = 92;
                  int pxx = this.sx + this.sw - 16 - pw;
                  Ui.rrect(ctx, pxx, ry + 2, pw, 24, 12, 0x30FFFFFF);
                  Ui.ring(ctx, pxx, ry + 2, pw, 24, 12, 0x55FFFFFF);
                  String val = s.choices()[v];
                  Ui.draw(ctx, this.textRenderer, val, pxx + 10, ry + 10, acc, false);
                  Ui.fill(ctx, pxx + pw - 16, ry + 12, pxx + pw - 9, ry + 13, -5202544);
                  Ui.fill(ctx, pxx + pw - 15, ry + 13, pxx + pw - 10, ry + 14, -5202544);
                  Ui.fill(ctx, pxx + pw - 14, ry + 14, pxx + pw - 11, ry + 15, -5202544);
                  this.rows.add(new MenuScreen.Row(s, this.sx + 8, ry, this.sw - 16, 36, 0, 0));
                  ry += 36;
               } else {
                  Ui.draw(ctx, this.textRenderer, s.label(), this.sx + 16, ry + 4, -594716, false);
                  String val = String.valueOf(v);
                  int bw = Ui.w(this.textRenderer, val) + 14;
                  Ui.rrect(ctx, this.sx + this.sw - 16 - bw, ry, bw, 18, 9, 0x30FFFFFF);
                  Ui.draw(ctx, this.textRenderer, val, this.sx + this.sw - 16 - bw + 7, ry + 5, -1, false);
                  int trackX = this.sx + 16;
                  int trackW = this.sw - 32;
                  Ui.rrect(ctx, trackX, ry + 31, trackW, 4, 2, 0x40FFFFFF);
                  float frac = (float)(v - s.min()) / (float)Math.max(1, s.max() - s.min());
                  int fw = Math.round((float)trackW * frac);
                  Ui.rrect(ctx, trackX, ry + 31, Math.max(4, fw), 4, 2, acc);
                  Ui.rrect(ctx, trackX + fw - 6, ry + 27, 12, 12, 6, -1);
                  this.rows.add(new MenuScreen.Row(s, this.sx + 8, ry, this.sw - 16, 52, trackX, trackW));
                  ry += 52;
               }
            }
         }
      }
   }

   private void setSlider(MenuScreen.Row r, double mx) {
      double f = Math.max(0.0, Math.min(1.0, (mx - (double)r.trackX()) / (double)Math.max(1, r.trackW())));
      int v = r.s().min() + (int)Math.round(f * (double)(r.s().max() - r.s().min()));
      Config.setSettingQuiet(this.settingsFor, r.s().key(), v);
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (this.closing) {
         return true;
      } else {
         if (this.settingsFor != null) {
            if (mx >= (double)this.sx && mx < (double)(this.sx + this.sw) && my >= (double)this.sy && my < (double)(this.sy + this.sh)) {
               for (MenuScreen.Row r : this.rows) {
                  if (!(mx < (double)r.x()) && !(mx >= (double)(r.x() + r.w())) && !(my < (double)r.y()) && !(my >= (double)(r.y() + r.h()))) {
                     if (r.s().choices() != null) {
                        int n = r.s().choices().length;
                        int v = Config.setting(this.settingsFor, r.s().key());
                        Config.setSetting(this.settingsFor, r.s().key(), (v + (button == 1 ? n - 1 : 1)) % n);
                     } else if (button == 0) {
                        this.setSlider(r, mx);
                        this.dragRow = r;
                     }

                     return true;
                  }
               }

               return true;
            }

            if (this.modal) {
               this.settingsFor = null;
               return true;
            }
         }

         this.searching = false;

         for (MenuScreen.Hit h : this.hits) {
            if (h.in(mx, my) && (!h.scrolls() || !(my < (double)this.clipTop) && !(my >= (double)this.clipBottom))) {
               if (button == 0) {
                  h.action().run();
                  return true;
               }

               if (button == 1 && h.alt() != null) {
                  h.alt().run();
                  return true;
               }
            }
         }

         return super.mouseClicked(mx, my, button);
      }
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (this.dragRow != null) {
         this.setSlider(this.dragRow, mx);
         return true;
      } else {
         return super.mouseDragged(mx, my, button, dx, dy);
      }
   }

   public boolean mouseReleased(double mx, double my, int button) {
      if (this.dragRow != null) {
         this.dragRow = null;
         Config.save();
         return true;
      } else {
         return super.mouseReleased(mx, my, button);
      }
   }

   public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
      this.scroll = Math.max(0, Math.min(this.maxScroll, this.scroll - (int)(scrollY * 26.0)));
      return true;
   }

   public boolean charTyped(char c, int modifiers) {
      if (this.searching && c >= ' ' && this.query.length() < 24) {
         this.query = this.query + c;
         this.scroll = 0;
         return true;
      } else {
         return super.charTyped(c, modifiers);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.closing) {
         return true;
      } else if (!this.searching) {
         if (keyCode == 256 && this.settingsFor != null) {
            this.settingsFor = null;
            return true;
         } else if (keyCode == 344) {
            this.close();
            return true;
         } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
         }
      } else {
         if (keyCode == 259 && !this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.length() - 1);
            this.scroll = 0;
         } else if (keyCode == 256 || keyCode == 257) {
            this.searching = false;
         }

         return true;
      }
   }

   public void close() {
      if (!this.closing) {
         this.closing = true;
         this.closeStart = System.currentTimeMillis();
         Config.save();
      }
   }

   public void tick() {
      super.tick();
      if (this.closing && System.currentTimeMillis() - this.closeStart >= 200L) {
         super.close();
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Hit(int x, int y, int w, int h, Runnable action, Runnable alt, boolean scrolls) {
      boolean in(double mx, double my) {
         return mx >= (double)this.x && mx < (double)(this.x + this.w) && my >= (double)this.y && my < (double)(this.y + this.h);
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Row(Config.Setting s, int x, int y, int w, int h, int trackX, int trackW) {
   }
}
