package quarry.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;

final class QPauseScreen extends Screen {
   static boolean vanilla;
   private static final String[] ITEMS = {"Продолжить", "Визуалы Quarry", "Настройки", "Обычное меню / Выход"};
   private final float[] hover = new float[ITEMS.length];
   private final long opened = System.nanoTime();
   private long last = System.nanoTime();

   QPauseScreen() { super(Text.literal("Quarry Pause")); }

   @Override public void renderBackground(DrawContext g, int x, int y, float delta) {}

   private int top() { return height / 2 - 40; }

   private boolean over(int i, double mx, double my) {
      int x = width / 2 - 100, y = top() + i * 28;
      return mx >= x && mx < x + 200 && my >= y && my < y + 24;
   }

   @Override public void render(DrawContext g, int mx, int my, float delta) {
      long now = System.nanoTime();
      float step = Math.min(1F, (now - last) * 1e-8F);
      last = now;
      float in = Math.min(1F, (now - opened) / 280_000_000F);
      in = 1F - (1F - in) * (1F - in) * (1F - in);
      int a = Config.accent() & 0xFFFFFF, b = Config.accent2() & 0xFFFFFF;
      g.fillGradient(0, 0, width, height, (int)(150 * in) << 24 | 0x05070F, (int)(225 * in) << 24 | 0x0B0718);
      double t = (now % 600_000_000_000L) * 1e-9;
      for (int i = 0; i < 70; i++) {
         int x = (int)((i * 97.31 + t * (3 + i % 5)) % Math.max(1, width));
         int y = (int)((i * 57.77) % Math.max(1, height));
         int alpha = (int)((60 + 60 * Math.sin(t * 2 + i)) * in);
         if (alpha < 4) continue;
         g.fill(x, y, x + 1, y + 1, alpha << 24 | (i % 2 == 0 ? a : b));
         if (i % 9 == 0) {
            g.fill(x - 2, y, x + 3, y + 1, (alpha / 2) << 24 | 0xFFFFFF);
            g.fill(x, y - 2, x + 1, y + 3, (alpha / 2) << 24 | 0xFFFFFF);
         }
      }
      int cx = width / 2, slide = (int)((1F - in) * 24), top = top() + slide;
      panel(g, cx - 112, top - 70, 224, 70 + ITEMS.length * 28 + 8, (int)(190 * in) << 24 | 0x12101F);
      g.fillGradient(cx - 108, top - 70, cx + 108, top - 68, 0xFF000000 | a, 0xFF000000 | b);
      if (client.player != null) PlayerSkinDrawer.draw(g, client.player.getSkin(), cx - 100, top - 58, 36);
      g.drawTextWithShadow(textRenderer, "Пауза", cx - 54, top - 52, 0xFFFFFFFF);
      g.drawTextWithShadow(textRenderer, client.getSession().getUsername(), cx - 54, top - 38, 0xFF000000 | a);
      for (int i = 0; i < ITEMS.length; i++) {
         hover[i] += ((over(i, mx, my) ? 1F : 0F) - hover[i]) * step;
         int y = top + i * 28, grow = (int)(hover[i] * 4);
         panel(g, cx - 100 - grow, y, 200 + grow * 2, 24, (int)((35 + 70 * hover[i]) * in) << 24 | (hover[i] > .5F ? a : 0xFFFFFF));
         g.fill(cx - 100 - grow, y + 6, cx - 98 - grow, y + 18, (int)(255 * hover[i]) << 24 | b);
         g.drawCenteredTextWithShadow(textRenderer, ITEMS[i], cx, y + 8, 0xFFFFFFFF);
      }
   }

   private static void panel(DrawContext g, int x, int y, int w, int h, int color) {
      g.fill(x + 2, y, x + w - 2, y + 1, color);
      g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
      g.fill(x, y + 2, x + w, y + h - 2, color);
      g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
      g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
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
