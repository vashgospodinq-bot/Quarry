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
      if(WinterVillage.active()&&WinterVillage.draw(g,w,h))return;
      if(Config.setting("mainmenu","wall")>=3){PredScene.draw(g,w,h,Config.setting("mainmenu","wall"),Config.setting("menustyle","motion")==3?0:System.nanoTime()*1e-9);return;}
      if(Config.setting("mainmenu","wall")==2){
         double t=Config.setting("menustyle","motion")==3?0:System.nanoTime()*1e-9;
         g.fillGradient(0,0,w,h,0xff060718,0xff301454);
         OrbitScene.stars(g,0,0,w,h,t,215);
         OrbitScene.draw(g,w*4/5,h*2/5,Math.min(w,h*2),t);
         return;
      }
      // сколько пикселей текстуры попадает на экран при масштабе cover
      double scale = Math.max((double)w / TW, (double)h / TH);
      int rw = Math.min(TW, (int)Math.ceil(w / scale));
      int rh = Math.min(TH, (int)Math.ceil(h / scale));
      float u = (TW - rw) / 2.0F;
      float v = (TH - rh) / 2.0F;
      g.drawTexture(RenderPipelines.GUI_TEXTURED, BG, 0, 0, u, v, w, h, rw, rh, TW, TH);
      if(Config.get("livingmenu"))Universe.ribbons(g,0,0,w,h,System.nanoTime()*1e-9);
      int mode=Config.setting("mainmenu","wall");
      if(mode==0)return;
      double time=System.nanoTime()*1e-9;
      g.fillGradient(0,0,w,h,0x94111b3d,0x26101e38);
      for(int i=0;i<72;i++){
         int x=(i*7537)%w,y=(i*3917)%(h*2/3);
         g.fill(x,y,x+1,y+1,((int)(139+100*Math.sin(time*2+i*5))<<24)|0xdafaff);
      }
   }
}
