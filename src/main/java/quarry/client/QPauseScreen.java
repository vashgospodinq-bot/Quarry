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
   private static final String[] ITEMS={"Продолжить","Визуалы Quarry","Настройки игры","Меню Minecraft"};
   private static final String[] HINTS={"Вернуться в мир","Модули, темы, косметика","Графика, звук и управление","Выход и другие действия"};
   private final float[] hover=new float[4];
   private int focus=-1;
   private long last=System.nanoTime();

   QPauseScreen(){super(Text.literal("Quarry"));}
   @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
   private boolean large(){return width>=400;}
   private int left(){return (width-(large()?380:230))/2;}
   private int bx(){return left()+(large()?162:12);}
   private int top(){return (height-220)/2;}
   private int hit(double x,double y){
      if(x>=bx()&&x<bx()+206){
         for(int i=0;i<4;i++)if(y>=top()+43+i*36 && y<top()+75+i*36)return i;
         if(y>=top()+189 && y<top()+211)return 4;
      }
      return -1;
   }
   @Override public void render(DrawContext g,int mx,int my,float delta){
      long now=System.nanoTime();
      boolean moving=Config.setting("menustyle","motion")!=3;
      double t=moving?now*1e-9:0;
      float step=moving?Math.clamp((now-last)*1.4e-8F,0F,1F):1;
      last=now;
      int x=left(),y=top(),w=large()?380:230,b=bx(),accent=Ui.lerp(0xff9664ff,Config.accent(),.35F);
      g.fillGradient(0,0,width,height,0x9d070719,0xe40d0625);
      OrbitScene.stars(g,0,0,width,height,t,105);
      OrbitScene.draw(g,(int)(width*.83+(mx-width*.5)*.028),height/5,Math.min(width,2*height),t);
      Ui.panel(g,x,y,w,220,16,0xf40c0b19,0x456f60ae);
      Ui.text(g,textRenderer,"QUARRY",x+14,y+14,-1,1.28F,true,false);
      Ui.text(g,textRenderer,"/   ПАУЗА",x+91,y+16,0xffc5b1fb,.83F,true,false);
      String fps=client.getCurrentFps()+" FPS";
      Ui.draw(g,textRenderer,fps,x+w-15-Ui.w(textRenderer,fps),y+15,0xffbeb3df,false);
      Ui.fill(g,x+12,y+33,x+w-12,y+34,0x20d7cfff);
      if(large()&&client.player!=null){
         int a=x+10;
         Ui.rrect(g,a,y+43,143,167,11,0xff1f1738);
         OrbitScene.stars(g,a+5,y+47,131,131,t,54);
         Ui.themeBand(g,a+26,y+165,91,6,3,Config.theme(),.72F);
         InventoryScreen.drawEntity(g,a+3,y+46,a+140,y+172,53,.0625F,mx,my,client.player);
         String name=Config.get("streamer")?"Player":client.getSession().getUsername();
         Ui.text(g,textRenderer,name,a+71-Ui.width(textRenderer,name,true)/2,y+179,-1,1,true,false);
         long time=client.world.getTimeOfDay();
         String clock=String.format("%02d:%02d",(time/1000+6)%24,time%1000*60/1000);
         Ui.draw(g,textRenderer,clock,a+71-Ui.w(textRenderer,clock)/2,y+194,0xffbea9ea,false);
      }
      int hot=hit(mx,my);
      for(int i=0;i<4;i++){
         float a=hover[i]+=((hot==i||focus==i?1:0)-hover[i])*step;
         int v=y+43+i*36;
         int color=i==0?Ui.lerp(0xff6232b6,accent,a*.85F):Ui.lerp(0xff1a182d,0xff3b2958,a);
         Ui.rrect(g,b,v,206,32,8,color);
         Ui.ring(g,b,v,206,32,8,Ui.lerp(0x20ffffff,0xc1ceb8ff,a));
         int shift=(int)(3*a);
         icon(g,i,b+16+shift,v+16,i==0?-1:0xffd6c2ff,t);
         Ui.text(g,textRenderer,ITEMS[i],b+34+shift,v+6,-1,1,true,false);
         Ui.text(g,textRenderer,HINTS[i],b+34+shift,v+19,i==0?0xffeadfff:0xffbeb6d3,.77F,false,false);
         Ui.draw(g,textRenderer,">",b+190,v+12,0xffd8ccff,false);
      }
      Ui.rrect(g,b,y+189,206,21,7,hot==4||focus==4?0xff422e65:0xff241a3c);
      Ui.text(g,textRenderer,"NIGHTRUN    /    Мини-игра",b+12,y+196,0xffd9c5ff,.87F,true,false);
      Ui.draw(g,textRenderer,">",b+190,y+195,0xff74f5ff,false);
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

   private void open(int i){
      MenuAudio.play("tap");
      switch(i){
         case 0 -> client.setScreen(null);
         case 1 -> client.setScreen(new MenuScreen());
         case 2 -> client.setScreen(new OptionsScreen(this,client.options));
         case 3 -> {vanilla=true;client.setScreen(new GameMenuScreen(true));}
         case 4 -> client.setScreen(new NightRun(this));
      }
   }
   @Override public boolean keyPressed(net.minecraft.client.input.KeyInput input){
      int key=input.key();
      if(key==264||key==265||key==258){focus=Math.floorMod(focus+(key==265?-1:1),5);return true;}
      if(key==257&&focus>=0){open(focus);return true;}
      return super.keyPressed(input);
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      int i=hit(c.x(),c.y());
      if(c.button()==0&&i>=0){open(i);return true;}
      return super.mouseClicked(c,twice);
   }
}
