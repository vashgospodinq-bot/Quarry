package quarry.client;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

@Environment(EnvType.CLIENT)
public class QTitleScreen extends Screen {
   private static final String[] NAMES = new String[]{"Singleplayer", "Multiplayer", "Settings", "Language", "Quit"};
   private static final String[] ICONS = new String[]{"person", "people", "gear", "globe", "power"};
   private static final int B = 40;
   private static final int GAP = 14;
   private final Smooth[] hov = new Smooth[5];
   private final Smooth px = new Smooth();
   private final Smooth py = new Smooth();
   private final Smooth accHov = new Smooth();
   private final long born = System.currentTimeMillis();

   public QTitleScreen() {
      super(Text.literal("Quarry"));

      for (int i = 0; i < this.hov.length; i++) {
         this.hov[i] = new Smooth();
      }
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext g, int mx, int my, float delta) {
   }

   private int bx(int i) {
      int total = NAMES.length * 40 + (NAMES.length - 1) * 14;
      return this.width / 2 - total / 2 + i * 54;
   }

   private int by() {
      return this.height / 2 + 16;
   }

   private static float ease(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
   }

   public void render(DrawContext g, int mx, int my, float delta) {
      MinecraftClient mc = MinecraftClient.getInstance();
      int acc = Config.accent();
      int acc2 = Config.accent2();
      float t = (float)(System.currentTimeMillis() - this.born) / 1000.0F;
      float zoom = 1.05F + 0.02F * (float)Math.sin((double)t * 0.25);
      float ox = this.px.to(((float)mx - (float)this.width / 2.0F) * -0.012F, 4.0F);
      float oy = this.py.to(((float)my - (float)this.height / 2.0F) * -0.012F, 4.0F);
      g.getMatrices().push();
      g.getMatrices().translate((float)this.width / 2.0F + ox, (float)this.height / 2.0F + oy, 0.0F);
      g.getMatrices().scale(zoom, zoom, 1.0F);
      g.getMatrices().translate((float)(-this.width) / 2.0F, (float)(-this.height) / 2.0F, 0.0F);
      Wallpaper.draw(g, this.width, this.height);
      g.getMatrices().pop();
      g.fillGradient(0, 0, this.width, this.height / 3, -1879048192, 0);
      g.fillGradient(0, this.height * 2 / 3, this.width, this.height, 0, -1610612736);
      int veil = (int)((1.0F - ease(t / 0.7F)) * 255.0F);
      if (veil > 0) {
         g.fill(0, 0, this.width, this.height, veil << 24);
      }

      float cin = ease((t - 0.15F) / 0.6F);
      if (Config.setting("mainmenu", "clock") == 1 && cin > 0.01F) {
         Ui.GA = cin;
         String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
         float sc = 4.4F;
         int cw = Math.round((float)Ui.width(this.textRenderer, clock, true) * sc);
         int cy = this.height / 2 - 64 + Math.round((1.0F - cin) * 14.0F);
         Ui.text(g, this.textRenderer, clock, this.width / 2 - cw / 2, cy, -1, sc, true, false);
         String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()));
         date = date.isEmpty() ? date : Character.toUpperCase(date.charAt(0)) + date.substring(1);
         Ui.draw(g, this.textRenderer, date, this.width / 2 - Ui.w(this.textRenderer, date) / 2, cy - 16, -5202544, false);
         Ui.GA = 1.0F;
      }

      int hover = -1;

      for (int i = 0; i < NAMES.length; i++) {
         float in = ease((t - 0.35F - (float)i * 0.08F) / 0.45F);
         if (!(in <= 0.01F)) {
            int x = this.bx(i);
            int y = this.by() + Math.round((1.0F - in) * 18.0F);
            boolean over = in > 0.9F && mx >= x && mx < x + 40 && my >= this.by() && my < this.by() + 40;
            if (over) {
               hover = i;
            }

            float h = this.hov[i].to(over ? 1.0F : 0.0F, 14.0F);
            Ui.GA = in;
            if (h > 0.02F) {
               Ui.rrectLow(g, x - 4, y - 4, 48, 48, 24, acc & 16777215 | (int)(h * 70.0F) << 24);
            }

            g.getMatrices().push();
            float s = 1.0F + 0.1F * h;
            g.getMatrices().translate((float)x + 20.0F, (float)y + 20.0F, 0.0F);
            g.getMatrices().scale(s, s, 1.0F);
            g.getMatrices().translate(-20.0F, -20.0F, 0.0F);
            Ui.rrect(g, 0, 0, 40, 40, 20, Ui.lerp(1477448736, acc & 16777215 | -939524096, h));
            Ui.rrect(g, 0, 0, 40, 1, 0, 0);
            Ui.glyph(g, ICONS[i], 10, 10, 20, Ui.lerp(-1512718, -1, h));
            g.getMatrices().pop();
            Ui.GA = 1.0F;
         }
      }

      if (hover >= 0) {
         String n = NAMES[hover];
         Ui.draw(g, this.textRenderer, n, this.width / 2 - Ui.w(this.textRenderer, n) / 2, this.by() + 40 + 14, -1, false);
      }

      if (Config.get("alts") && cin > 0.01F) {
         Ui.GA = cin;
         boolean ov = mx >= this.width - 100 && mx < this.width - 10 && my >= this.height - 32 && my < this.height - 12;
         float ah = this.accHov.to(ov ? 1.0F : 0.0F, 14.0F);
         Ui.rrect(g, this.width - 100, this.height - 32, 90, 20, 10, Ui.lerp(1477448736, acc & 16777215 | -1342177280, ah));
         Ui.draw(g, this.textRenderer, "Accounts", this.width - 55 - Ui.w(this.textRenderer, "Accounts") / 2, this.height - 26, -1, false);
         Ui.GA = 1.0F;
      }

      float fin = ease((t - 0.7F) / 0.5F);
      Ui.GA = fin;
      String user = mc.getSession().getUsername();
      Ui.draw(g, this.textRenderer, user, this.width / 2 - Ui.w(this.textRenderer, user) / 2, this.height - 22, -5202544, false);
      String brand = "Quarry  v0.9";

      for (int ix = 0; ix < brand.length(); ix++) {
         Ui.draw(
            g,
            this.textRenderer,
            brand.substring(ix, ix + 1),
            10 + Ui.w(this.textRenderer, brand.substring(0, ix)),
            this.height - 18,
            Ui.lerp(acc, acc2, Math.min(1.0F, (float)ix / 5.0F)),
            false
         );
      }

      Ui.GA = 1.0F;
   }

   public boolean mouseClicked(double mx, double my, int button) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (Config.get("alts")
         && mx >= (double)(this.width - 100)
         && mx < (double)(this.width - 10)
         && my >= (double)(this.height - 32)
         && my < (double)(this.height - 12)) {
         mc.setScreen(new AltScreen(this));
         return true;
      } else {
         for (int i = 0; i < NAMES.length; i++) {
            int x = this.bx(i);
            int y = this.by();
            if (mx >= (double)x && mx < (double)(x + 40) && my >= (double)y && my < (double)(y + 40)) {
               switch (i) {
                  case 0:
                     mc.setScreen(new SelectWorldScreen(this));
                     break;
                  case 1:
                     mc.setScreen(new MultiplayerScreen(this));
                     break;
                  case 2:
                     mc.setScreen(new OptionsScreen(this, mc.options));
                     break;
                  case 3:
                     mc.setScreen(new LanguageOptionsScreen(this, mc.options, mc.getLanguageManager()));
                     break;
                  default:
                     mc.scheduleStop();
               }

               return true;
            }
         }

         return super.mouseClicked(mx, my, button);
      }
   }
}
