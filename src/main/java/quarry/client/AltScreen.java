package quarry.client;

import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.gui.Click;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public class AltScreen extends Screen {
   private final Screen parent;
   private String input = "";
   private String msg = "";
   private final long born = System.currentTimeMillis();
   private final List<int[]> rects = new ArrayList<>();
   private final List<Runnable> acts = new ArrayList<>();

   public AltScreen(Screen parent) {
      super(Text.literal("Accounts"));
      this.parent = parent;
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext g, int mx, int my, float delta) {
   }

   private void hit(int x, int y, int w, int h, Runnable r) {
      this.rects.add(new int[]{x, y, w, h});
      this.acts.add(r);
   }

   public void render(DrawContext g, int mx, int my, float delta) {
      MinecraftClient mc = MinecraftClient.getInstance();
      this.rects.clear();
      this.acts.clear();
      float t = Math.min(1.0F, (float)(System.currentTimeMillis() - this.born) / 220.0F);
      float e = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
      Ui.GA = e;
      int acc = Config.uiAccent();
      g.fill(0, 0, this.width, this.height, (int)(176.0F * e) << 24);
      List<String> names = Alts.list();
      int rows = Math.min(8, names.size());
      int w = 300;
      int h = 124 + Math.max(1, rows) * 24;
      int x = this.width / 2 - w / 2;
      int y = this.height / 2 - h / 2 + Math.round((1.0F - e) * 12.0F);
      Ui.glass(g, x, y, w, h, 18);
      Ui.text(g, this.textRenderer, "Accounts", x + 18, y + 14, -1, 1.4F, true, false);
      Ui.draw(g, this.textRenderer, "Playing as  " + mc.getSession().getUsername(), x + 18, y + 36, acc, false);
      LiquidUI.surface(g, x + 18, y + 54, w - 36 - 120, 24, 12, 0x30FFFFFF);
      boolean caret = System.currentTimeMillis() / 500L % 2L == 0L;
      Ui.draw(
         g, this.textRenderer, this.input.isEmpty() ? "Nickname" : this.input + (caret ? "|" : ""), x + 30, y + 61, this.input.isEmpty() ? -7505040 : -1, false
      );
      int bx = x + w - 18 - 112;
      LiquidUI.surface(g, bx, y + 54, 54, 24, 12, acc & 16777215 | -536870912);
      Ui.draw(g, this.textRenderer, "Add", bx + 27 - Ui.w(this.textRenderer, "Add") / 2, y + 61, -16051946, false);
      this.hit(bx, y + 54, 54, 24, this::addInput);
      LiquidUI.surface(g, bx + 58, y + 54, 54, 24, 12, 0x38FFFFFF);
      Ui.draw(g, this.textRenderer, "Random", bx + 58 + 27 - Ui.w(this.textRenderer, "Random") / 2, y + 61, -1, false);
      this.hit(bx + 58, y + 54, 54, 24, () -> this.input = Alts.random());
      if (names.isEmpty()) {
         Ui.draw(g, this.textRenderer, "No accounts yet", x + 18, y + 94, -5202544, false);
      }

      for (int i = 0; i < rows; i++) {
         String n = names.get(i);
         int ry = y + 88 + i * 24;
         boolean cur = n.equals(mc.getSession().getUsername());
         LiquidUI.surface(g, x + 18, ry, w - 36, 20, 10, cur ? acc & 16777215 | 939524096 : 0x30FFFFFF);
         Ui.draw(g, this.textRenderer, n, x + 30, ry + 6, -1, false);
         int ux = x + w - 18 - 84;
         LiquidUI.surface(g, ux, ry + 2, 44, 16, 8, 0x38FFFFFF);
         Ui.draw(g, this.textRenderer, "Use", ux + 22 - Ui.w(this.textRenderer, "Use") / 2, ry + 6, acc, false);
         this.hit(ux, ry + 2, 44, 16, () -> this.msg = Alts.use(mc, n) ? "Now playing as " + n : "Could not switch the account");
         LiquidUI.surface(g, ux + 48, ry + 2, 30, 16, 8, 0x38FFFFFF);
         Ui.draw(g, this.textRenderer, "\u00d7", ux + 63 - Ui.w(this.textRenderer, "\u00d7") / 2, ry + 6, -30070, false);
         this.hit(ux + 48, ry + 2, 30, 16, () -> Alts.remove(n));
      }

      Ui.draw(
         g,
         this.textRenderer,
         this.msg.isEmpty() ? "Works on servers without license check. Esc to go back." : this.msg,
         x + 18,
         y + h - 22,
         this.msg.isEmpty() ? -7505040 : -8593270,
         false
      );
      Ui.GA = 1.0F;
   }

   private void addInput() {
      if (this.input.length() >= 3) {
         Alts.add(this.input);
         this.input = "";
         this.msg = "Added";
      } else {
         this.msg = "Nickname must be at least 3 characters";
      }
   }

   public boolean mouseClicked(Click click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      for (int i = 0; i < this.rects.size(); i++) {
         int[] r = this.rects.get(i);
         if (mx >= (double)r[0] && mx < (double)(r[0] + r[2]) && my >= (double)r[1] && my < (double)(r[1] + r[3])) {
            this.acts.get(i).run();
            return true;
         }
      }

      return super.mouseClicked(click, doubled);
   }

   private static final String RU = "йцукенгшщзфывапролджячсмитьЙЦУКЕНГШЩЗФЫВАПРОЛДЖЯЧСМИТЬ";
   private static final String EN = "qwertyuiopasdfghjklzxcvbnmQWERTYUIOPASDFGHJKLZXCVBNM";

   public boolean charTyped(CharInput input) {
      char c = (char)input.codepoint();
      int mods = input.modifiers();
      int k = RU.indexOf(c);
      if (k >= 0) {
         c = EN.charAt(k);
      }
      if (this.input.length() < 16 && (Character.isLetterOrDigit(c) || c == '_') && c < 128) {
         this.input = this.input + c;
         return true;
      } else {
         return false;
      }
   }

   public boolean keyPressed(KeyInput input) {
      int key = input.key();
      int scan = input.scancode();
      int mods = input.modifiers();
      if (key == 256) {
         MinecraftClient.getInstance().setScreen(this.parent);
         return true;
      } else if (key == 257) {
         this.addInput();
         return true;
      } else if (key == 86 && (mods & 2) != 0) {
         String clip = MinecraftClient.getInstance().keyboard.getClipboard();
         StringBuilder sb = new StringBuilder(this.input);
         for (int i = 0; i < clip.length() && sb.length() < 16; i++) {
            char ch = clip.charAt(i);
            if ((Character.isLetterOrDigit(ch) || ch == '_') && ch < 128) {
               sb.append(ch);
            }
         }
         this.input = sb.toString();
         return true;
      } else if (key == 259 && !this.input.isEmpty()) {
         this.input = this.input.substring(0, this.input.length() - 1);
         return true;
      } else {
         return super.keyPressed(input);
      }
   }
}
