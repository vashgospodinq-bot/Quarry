package quarry.client;

import net.minecraft.client.gui.Click;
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
   private final Smooth label = new Smooth();
   private String lastName = "";
   private static boolean shown;
   private boolean intro=!shown;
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
      float k = 1.0F - x;
      return 1.0F - k * k * k * k;
   }

   /** Появление с лёгким перелётом. */
   private static float back(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x)) - 1.0F;
      return 1.0F + 2.4F * x * x * x + 1.4F * x * x;
   }

   public void render(DrawContext g, int mx, int my, float delta) {
      MinecraftClient mc = MinecraftClient.getInstance();
      int acc = Config.uiAccent();
      int acc2 = Config.uiAccent2();
      float t = (float)(System.currentTimeMillis() - this.born) / 1000.0F;
      float zoom = 1.05F + 0.02F * (float)Math.sin((double)t * 0.25);
      float ox = this.px.to(((float)mx - (float)this.width / 2.0F) * -0.012F, 4.0F);
      float oy = this.py.to(((float)my - (float)this.height / 2.0F) * -0.012F, 4.0F);
      g.getMatrices().pushMatrix();
      g.getMatrices().translate((float)this.width / 2.0F + ox, (float)this.height / 2.0F + oy);
      g.getMatrices().scale(zoom, zoom);
      g.getMatrices().translate((float)(-this.width) / 2.0F, (float)(-this.height) / 2.0F);
      Wallpaper.draw(g, this.width, this.height);
      g.getMatrices().popMatrix();
      g.fillGradient(0, 0, this.width, this.height / 3, -1879048192, 0);
      g.fillGradient(0, this.height * 2 / 3, this.width, this.height, 0, -1610612736);
      int veil = (int)((1.0F - ease(t / 0.7F)) * 255.0F);
      if (veil > 0) {
         g.fill(0, 0, this.width, this.height, veil << 24);
      }

      if(intro && Config.setting("mainmenu","intro")==1 && t<1.25F){
         float f=ease(t/.8F);
         int size=32+Math.round(f*48);
         Ui.GA=ease(t/.3F)*ease((1.25F-t)/.3F);
         Ui.tex(g,"quarry_mark",(width-size)/2,(height-size)/2,size,size,128,-1);
         Ui.rrect(g,width/2-36,height/2+51,Math.max(1,(int)(72*f)),2,1,acc);
         Ui.GA=1;return;
      }
      shown=true;intro=false;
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
         float raw = (t - 0.35F - (float)i * 0.09F) / 0.65F;
         float in = ease(raw);
         if (!(in <= 0.01F)) {
            int x = this.bx(i);
            boolean over = in > 0.9F && mx >= x && mx < x + 40 && my >= this.by() && my < this.by() + 40;
            if (over) {
               hover = i;
            }

            float h = this.hov[i].to(over ? 1.0F : 0.0F, 10.0F);
            float cx = x + 20.0F;
            float cy = this.by() + 20.0F + (1.0F - back(raw)) * 26.0F - 4.0F * h;
            float d = 40.0F * (1.0F + 0.14F * h) * (0.7F + 0.3F * back(raw));
            Ui.GA = in;
            Ui.tex(g, "glow", cx - d, cy - d, d * 2.0F, d * 2.0F, 128, acc & 16777215 | (int)(h * 150.0F) << 24);
            Ui.tex(g, "circle", cx - d / 2.0F, cy - d / 2.0F + 2.0F, d, d, 256, 0x40000000);
            Ui.tex(g, "circle", cx - d / 2.0F, cy - d / 2.0F, d, d, 256, Ui.lerp(0x8C101822, acc & 16777215 | 0xD0000000, h * 0.7F));
            Ui.tex(g, "circle_ring", cx - d / 2.0F, cy - d / 2.0F, d, d, 256, Ui.lerp(0x60FFFFFF, 0xE0FFFFFF, h));
            float s = d * 0.52F;
            Ui.tex(g, "title_" + ICONS[i], cx - s / 2.0F, cy - s / 2.0F, s, s, 128, Ui.lerp(0xFFE8EAF0, -1, h));
            Ui.GA = 1.0F;
         }
      }

      if (hover >= 0) {
         this.lastName = NAMES[hover];
      }

      float shown = this.label.to(hover >= 0 ? 1.0F : 0.0F, 10.0F);
      if (shown > 0.05F && !this.lastName.isEmpty()) {
         Ui.GA = shown;
         Ui.draw(g, this.textRenderer, this.lastName, this.width / 2 - Ui.w(this.textRenderer, this.lastName) / 2,
               this.by() + 40 + 10 + Math.round((1.0F - shown) * 6.0F) + 4, -1, false);
         Ui.GA = 1.0F;
      }

      if (Config.get("alts") && cin > 0.01F) {
         Ui.GA = cin;
         boolean ov = mx >= this.width - 100 && mx < this.width - 10 && my >= this.height - 32 && my < this.height - 12;
         float ah = this.accHov.to(ov ? 1.0F : 0.0F, 10.0F);
         Ui.pill(g, this.width - 100, this.height - 32, 90, 20, Ui.lerp(0x8C101822, acc & 16777215 | 0xD0000000, ah * 0.7F));
         Ui.draw(g, this.textRenderer, "Accounts", this.width - 55 - Ui.w(this.textRenderer, "Accounts") / 2, this.height - 26, -1, false);
         Ui.GA = 1.0F;
      }

      float fin = ease((t - 0.7F) / 0.5F);
      Ui.GA = fin;
      String user = mc.getSession().getUsername();
      Ui.draw(g, this.textRenderer, user, this.width / 2 - Ui.w(this.textRenderer, user) / 2, this.height - 22, -5202544, false);
      Ui.themeBand(g,8,9,91,20,8,Config.theme(),.65F);
      Ui.text(g,textRenderer,"BETA   /   Hub",19,15,-1,1F,true,false);
      String brand = "Quarry  v" + Config.VERSION;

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

   public boolean mouseClicked(Click click, boolean doubled) {
      if(intro){intro=false;shown=true;return true;}
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      MinecraftClient mc = MinecraftClient.getInstance();
      if (button==0 && mx>=8 && mx<99 && my>=9 && my<29) {
         mc.setScreen(new BetaScreen(this));
         return true;
      }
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

         return super.mouseClicked(click, doubled);
      }
   }
}
