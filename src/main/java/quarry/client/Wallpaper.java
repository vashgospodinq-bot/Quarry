package quarry.client;

import net.minecraft.client.gl.RenderPipelines;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/**
 * Фон главного меню: картинка из ресурсов мода (assets/quarry_client/textures/gui/menu_bg.png).
 * Рисуется обычной текстурой через DrawContext, поэтому всегда лежит ПОД кнопками.
 * Масштаб "cover": картинка заполняет весь экран без растягивания, лишнее по краям обрезается.
 */
@Environment(EnvType.CLIENT)
public final class Wallpaper {
   /** Размер файла menu_bg.png. Если заменишь картинку на другую, поменяй эти два числа. */
   private static final int TW = 1600;
   private static final int TH = 841;
   private static final Identifier BG = Identifier.of("quarry_client", "textures/gui/menu_bg.png");

   public static void draw(DrawContext g, int w, int h) {
      // сколько пикселей текстуры попадает на экран при масштабе cover
      double scale = Math.max((double)w / TW, (double)h / TH);
      int rw = Math.min(TW, (int)Math.ceil(w / scale));
      int rh = Math.min(TH, (int)Math.ceil(h / scale));
      float u = (TW - rw) / 2.0F;
      float v = (TH - rh) / 2.0F;
      g.drawTexture(RenderPipelines.GUI_TEXTURED, BG, 0, 0, u, v, w, h, rw, rh, TW, TH);
      int mode=Config.setting("mainmenu","wall");
      if(mode==0)return;
      double time=System.nanoTime()*1e-9;
      g.fillGradient(0,0,w,h,0x94111b3d,0x26101e38);
      if(mode==1)for(int i=0;i<112;i++){
         double p=i/112.;
         int bottom=(int)(h*(.38+.09*Math.sin(8*p+time*.56)+.05*Math.sin(17*p-time*.75)));
         int c=Ui.lerp(0x425bffe3,0x6c975bff,(float)(.5+.5*Math.sin(time+7*p)));
         g.fillGradient(i*w/112,bottom-h/3,(i+1)*w/112,bottom,c&0xffffff,c);
         g.fillGradient(i*w/112,bottom,(i+1)*w/112,bottom+h/12,c,c&0xffffff);
      }
      for(int i=0;i<72;i++){
         int x=(i*7537)%w,y=(i*3917)%(h*2/3);
         g.fill(x,y,x+1,y+1,((int)(139+100*Math.sin(time*2+i*5))<<24)|0xdafaff);
      }
      if(mode==2)for(int i=0;i<5;i++){
         double p=(time*.27+i*.217)%1;
         int x=(int)(w*(1-p)+w*.28*Math.sin(i*43)),y=(int)(h*p*.76);
         for(int k=0;k<20;k++)g.fill(x+2*k,y-k,x+2*k+3,y-k+1,((20-k)*11<<24)|0xb4eaff);
      }
   }
}
