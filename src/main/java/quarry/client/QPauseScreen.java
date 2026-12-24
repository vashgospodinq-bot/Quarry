package quarry.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;

final class QPauseScreen extends Screen {
   static boolean vanilla;
   private static final String[] ITEMS = {"Продолжить", "Визуалы Quarry", "Настройки", "Выход и прочее"};
   private static final String[] HINTS = {"Назад в мир", "Модули и косметика", "Игра, звук, графика", "Обычное меню Minecraft"};
   private final float[] hover = new float[ITEMS.length];
   private final long opened = System.nanoTime();
   private long last = System.nanoTime();

   QPauseScreen() { super(Text.literal("Quarry Pause")); }

   @Override public void renderBackground(DrawContext g, int x, int y, float delta) {}

   private boolean model() { return width >= 390; }
   private int cardW() { return model() ? 370 : 240; }
   private int left() { return (width - cardW()) / 2; }
   private int top() { return (height - 224) / 2; }
   private int buttonX() { return left() + (model() ? 140 : 12); }

   private boolean over(int i, double mx, double my) {
      int x = buttonX(), y = top() + 44 + i * 38;
      return mx >= x && mx < x + 218 && my >= y && my < y + 32;
   }

   @Override public void render(DrawContext g, int mx, int my, float delta) {
      long now = System.nanoTime();
      float step = Math.min(1F, (now - last) * 1.2e-8F);
      last = now;
      float in = Math.min(1F, (now - opened) / 340_000_000F);
      in = 1F - (1F - in) * (1F - in) * (1F - in);
      double t = (now % 600_000_000_000L) * 1e-9;
      int a = Config.accent() & 0xFFFFFF, b = Config.accent2() & 0xFFFFFF;

      g.fillGradient(0, 0, width, height, (int)(165 * in) << 24 | 0x04060E, (int)(235 * in) << 24 | 0x100821);
      grid(g, mx, my, t, in, a, b);
      for (int i = 0; i < 40; i++) {
         int x = (int)((i * 97.31 + t * (4 + i % 6)) % Math.max(1, width));
         int y = (int)((i * 57.77) % Math.max(1, height));
         int alpha = (int)((90 + 80 * Math.sin(t * 2 + i)) * in);
         if (alpha < 8) continue;
         g.fill(x, y, x + 1, y + 1, alpha << 24 | (i % 2 == 0 ? a : 0xFFFFFF));
         if (i % 11 == 0) {
            g.fill(x - 2, y, x + 3, y + 1, (alpha / 2) << 24 | b);
            g.fill(x, y - 2, x + 1, y + 3, (alpha / 2) << 24 | b);
         }
      }

      int slide = (int)((1F - in) * 30), x0 = left(), y0 = top() + slide, cw = cardW();
      Polish.menu(g, x0, y0, cw, 224);
      Ui.rrect(g, x0, y0, cw, 224, 20, 0x9A0C0E1C);
      Ui.text(g, textRenderer, "QUARRY", x0 + 16, y0 + 13, 0xFFFFFFFF, 1.45F, true, false);
      Ui.themeBand(g, x0 + 16, y0 + 31, 54, 3, 1, Config.theme(), 1F);
      if (client.world != null && client.player != null) {
         long day = client.world.getTimeOfDay();
         String clock = String.format("%02d:%02d   %d FPS", (day / 1000 + 6) % 24, day % 1000 * 60 / 1000, client.getCurrentFps());
         Ui.text(g, textRenderer, clock, x0 + cw - 16 - Ui.width(textRenderer, clock, false), y0 + 16, 0xFFB9C2E0, 1F, false, false);
      }

      if (model() && client.player != null) {
         int px = x0 + 12, py = y0 + 44;
         Ui.rrect(g, px, py, 118, 146, 14, 0x40000000);
         Ui.ring(g, px, py, 118, 146, 14, 0x60000000 | a);
         for (int i = 0; i < 40; i++) {
            double q = i / 40.0 * Math.PI * 2 + t;
            int ex = px + 59 + (int)(Math.cos(q) * 38), ey = py + 130 + (int)(Math.sin(q) * 8);
            g.fill(ex, ey, ex + 2, ey + 1, (40 + i * 5) << 24 | (i % 2 == 0 ? a : b));
         }
         InventoryScreen.drawEntity(g, px, py + 6, px + 118, py + 136, 52, 0.0625F, mx, my, client.player);
         String name = client.getSession().getUsername();
         Ui.text(g, textRenderer, name, px + 59 - Ui.width(textRenderer, name, true) / 2, y0 + 198, 0xFF000000 | a, 1F, true, false);
      }

      for (int i = 0; i < ITEMS.length; i++) {
         hover[i] += ((over(i, mx, my) ? 1F : 0F) - hover[i]) * step;
         float h = hover[i];
         int stagger = (int)((1F - Math.min(1F, Math.max(0F, (now - opened - i * 45_000_000L) / 300_000_000F))) * 26);
         int x = buttonX() + (int)(h * 4) + stagger, y = y0 + 44 + i * 38;
         Ui.rrect(g, x, y, 218, 32, 11, (int)(30 + 40 * h) << 24 | 0xFFFFFF);
         if (h > .02F) {
            Ui.themeBand(g, x, y, 218, 32, 11, Config.theme(), h * .55F);
            Polish.edge(g, x, y, 218, 32, 11);
         }
         Ui.rrect(g, x + 5, y + 4, 24, 24, 8, 0x70000000);
         icon(g, i, x + 17, y + 16, 0xFF000000 | Ui.lerp(a, 0xFFFFFF, h) & 0xFFFFFF, t + h);
         Ui.text(g, textRenderer, ITEMS[i], x + 37, y + 6, 0xFFFFFFFF, 1F, true, false);
         Ui.text(g, textRenderer, HINTS[i], x + 37, y + 19, 0xFFA9B0CC, .75F, false, false);
      }

      if (client.player != null) {
         var pos = client.player.getBlockPos();
         var biome = client.world.getBiome(pos).getKey().orElse(null);
         String place = biome == null ? "" : "   ·   " + Text.translatable("biome." + biome.getValue().getNamespace() + "." + biome.getValue().getPath()).getString();
         Ui.text(g, textRenderer, "XYZ  " + pos.getX() + "  " + pos.getY() + "  " + pos.getZ() + place, buttonX() + 4, y0 + 204, 0xFF8E96B5, .85F, false, false);
      }
   }

   /** Thin lab-paper grid that lights up around the cursor. */
   private void grid(DrawContext g, int mx, int my, double t, float in, int a, int b) {
      int cell = 22, ox = (width / 2) % cell, oy = (height / 2) % cell;
      for (int x = ox; x < width; x += cell) {
         float near = 1F - Math.abs(x - width / 2F) / (width / 2F + 1);
         int c = (int)((10 + 30 * near) * in) << 24 | 0xC8D2FF;
         g.fillGradient(x, 0, x + 1, height / 2, 0x00C8D2FF, c);
         g.fillGradient(x, height / 2, x + 1, height, c, 0x00C8D2FF);
      }
      for (int y = oy; y < height; y += cell) {
         float near = 1F - Math.abs(y - height / 2F) / (height / 2F + 1);
         g.fill(0, y, width, y + 1, (int)((6 + 26 * near) * in) << 24 | 0xC8D2FF);
      }
      int reach = 80;
      for (int x = ox; x < width; x += cell) {
         if (Math.abs(x - mx) >= reach) continue;
         for (int y = my - reach; y < my + reach; y += 5) {
            float k = 1F - (float)Math.hypot(x - mx, y - my) / reach;
            if (k > 0) g.fill(x, y, x + 1, y + 5, (int)(170 * k * in) << 24 | a);
         }
      }
      for (int y = oy; y < height; y += cell) {
         if (Math.abs(y - my) >= reach) continue;
         for (int x = mx - reach; x < mx + reach; x += 5) {
            float k = 1F - (float)Math.hypot(x - mx, y - my) / reach;
            if (k > 0) g.fill(x, y, x + 5, y + 1, (int)(170 * k * in) << 24 | b);
         }
      }
      for (int i = 0; i < 6; i++) {
         int y = oy + cell * ((i * 5 + 1) % Math.max(1, height / cell));
         int x = (int)((t * (38 + i * 9) + i * 173) % (width + 80)) - 60;
         for (int s = 0; s < 10; s++) g.fill(x + s * 4, y, x + s * 4 + 4, y + 1, (int)(20 * s * in) << 24 | (i % 2 == 0 ? a : b));
      }
   }

   private static void icon(DrawContext g, int i, int cx, int cy, int color, double t) {
      if (i == 0) {
         for (int r = -5; r <= 5; r++) g.fill(cx - 3, cy + r, cx + 5 - Math.abs(r) * 8 / 5, cy + r + 1, color);
      } else if (i == 1) {
         for (int d = 0; d <= 6; d++) {
            int half = d < 2 ? 2 : d < 4 ? 1 : 0;
            g.fill(cx - half, cy - d, cx + half + 1, cy - d + 1, color);
            g.fill(cx - half, cy + d, cx + half + 1, cy + d + 1, color);
            g.fill(cx - d, cy - half, cx - d + 1, cy + half + 1, color);
            g.fill(cx + d, cy - half, cx + d + 1, cy + half + 1, color);
         }
      } else if (i == 2) {
         Ui.ring(g, cx - 4, cy - 4, 9, 9, 4, color);
         for (int k = 0; k < 8; k++) {
            double q = k * Math.PI / 4 + t * .8;
            int x = cx + (int)Math.round(Math.cos(q) * 6), y = cy + (int)Math.round(Math.sin(q) * 6);
            g.fill(x - 1, y - 1, x + 1, y + 1, color);
         }
      } else {
         g.fill(cx - 6, cy - 6, cx + 1, cy - 5, color);
         g.fill(cx - 6, cy + 5, cx + 1, cy + 6, color);
         g.fill(cx - 6, cy - 6, cx - 5, cy + 6, color);
         g.fill(cx - 2, cy, cx + 7, cy + 1, color);
         for (int d = 1; d < 4; d++) {
            g.fill(cx + 6 - d, cy - d, cx + 7 - d, cy - d + 1, color);
            g.fill(cx + 6 - d, cy + d, cx + 7 - d, cy + d + 1, color);
         }
      }
   }

   @Override public boolean mouseClicked(Click c, boolean twice) {
      if (c.button() == 0) for (int i = 0; i < ITEMS.length; i++) if (over(i, c.x(), c.y())) {
         switch (i) {
            case 0 -> client.setScreen(null);
            case 1 -> client.setScreen(new MenuScreen());
            case 2 -> client.setScreen(new OptionsScreen(this, client.options));
            default -> { vanilla = true; client.setScreen(new GameMenuScreen(true)); }
         }
         return true;
      }
      return super.mouseClicked(c, twice);
   }
}
