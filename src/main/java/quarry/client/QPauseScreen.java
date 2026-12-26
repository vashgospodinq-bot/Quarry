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
   private static final String[] ITEMS={"Продолжить","Визуалы Quarry","Настройки игры","Меню Minecraft","NightRun","HUD Editor"};
   private static final String[] HINTS={"Вернуться в мир","Модули, темы и косметика","Графика, звук и управление","Выход из мира и другие действия"};
   private final float[] hover=new float[7];
   private int focus=-1,oldX=-1,oldY=-1;
   private final long born=System.nanoTime();
   private long last=born;

   QPauseScreen(){super(Text.literal("Quarry"));}
   @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
   private PauseLayout layout(){return PauseLayout.fit(width,height);}
   private void center(DrawContext g,String text,int cx,int y,int color,float size,int max){
      int w=Math.max(1,Ui.width(textRenderer,text,true));
      size=Math.min(size,max/(float)w);
      Ui.text(g,textRenderer,text,cx-Math.round(w*size*.5F),y,color,size,true,false);
   }
   private static void plane(DrawContext g,PauseLayout l){
      g.getMatrices().pushMatrix();
      g.getMatrices().translate(l.x(),l.y());
      g.getMatrices().scale(l.scale(),l.scale());
   }
   @Override public void render(DrawContext g,int mx,int my,float delta){
      PauseLayout l=layout();
      long now=System.nanoTime();
      boolean moving=Config.setting("menustyle","motion")!=3;
      double t=moving?now*1e-9:0;
      float step=moving?1-(float)Math.exp(-(now-last)*1.6e-8):1;
      float intro=moving?1-(float)Math.exp(-(now-born)*1.5e-8):1;
      last=now;
      if(oldX!=mx||oldY!=my){focus=-1;oldX=mx;oldY=my;}
      int hot=focus>=0?PauseLayout.ORDER[focus]:l.hit(mx,my);
      int ink=Ui.lerp(0xffa278ff,Config.accent(),.56F);
      int ice=Ui.lerp(ink,0xff80eaff,.76F);
      for(int i=0;i<hover.length;i++)hover[i]+=((hot==i?1:0)-hover[i])*step;
      g.fillGradient(0,0,width,height,0xb4070715,0xe0080617);
      OrbitScene.stars(g,0,0,width,height,t,Math.min(180,width/4));
      int dx=moving?(int)(12*(mx/(float)Math.max(1,width)-.5)):0;
      int dy=moving?(int)(8*(my/(float)Math.max(1,height)-.5)):0;
      OrbitScene.draw(g,l.sx(l.wide()?362:172)+dx,l.sy(l.wide()?105:48)+dy,
          Math.round((l.wide()?425:365)*l.scale()*(.92F+.08F*intro)),t);
      if(!l.wide())g.fill(0,0,width,height,0x72050414);
      plane(g,l);
      Ui.tex(g,"quarry_mark",0,2,30,30,128,-1);
      Ui.text(g,textRenderer,"Quarry",36,5,-1,1.65F,true,false);
      boolean paused=client.isInSingleplayer()&&client.isPaused();
      String state=paused?"ПАУЗА":"ИГРА ИДЁТ";
      int status=paused?0xff87f9d2:0xffffc582;
      Ui.rrect(g,37,25,4,4,2,status);
      Ui.text(g,textRenderer,state,45,24,status,.71F,true,false);
      if(l.wide()){
         String clock="";
         if(client.world!=null){
            long ticks=Math.floorMod(client.world.getTimeOfDay(),24000L);
            long hours=(ticks/1000+6)%24,min=ticks%1000*60/1000;
            clock=(hours<10?"0":"")+hours+":"+(min<10?"0":"")+min;
         }
         center(g,clock,202,14,0xffe6dfff,.96F,46);
         orbit(g,t,ink,false);
      }
      Ui.text(g,textRenderer,client.getCurrentFps()+" FPS",3,38,0xffd9cff8,.80F,true,false);
      String network=client.isInSingleplayer()?"Одиночная игра":BetaMonitor.ping<0?"Сервер":BetaMonitor.ping+" ms";
      Ui.text(g,textRenderer,network,126,38,0xffd9cff8,.8F,false,false);
      int peak=Math.max(1,2*BetaMonitor.average);
      for(int j=0;j<22;j++){
         int sample=j<22-BetaMonitor.count?0:BetaMonitor.fps[Math.floorMod(BetaMonitor.cursor-22+j,BetaMonitor.fps.length)];
         int h=Math.clamp(Math.round(12F*sample/peak),1,10);
         g.fill(66+j*2,46-h,67+j*2,46,Ui.lerp(ink,ice,j/21F));
      }
      g.getMatrices().popMatrix();
      if(l.wide()&&client.player!=null){
         InventoryScreen.drawEntity(g,l.sx(274),l.sy(31),l.sx(448),l.sy(199),
            Math.round(73*l.scale()),.0625F,moving?mx:l.sx(361),moving?my:l.sy(106),client.player);
      }
      plane(g,l);
      if(l.wide()&&client.player!=null){
         orbit(g,t,ink,true);
         Petal.shell(g,260,211,202,44,22,ink,222);
         String name=Config.get("streamer")?"Player":client.getSession().getUsername();
         center(g,name,361,219,-1,1.04F,172);
         int hp=Math.max(0,(int)Math.ceil(client.player.getHealth()));
         int cap=Math.max(1,(int)Math.ceil(client.player.getMaxHealth()));
         Ui.rrect(g,277,238,104,5,2,0x36ffffff);
         Ui.rrect(g,277,238,Math.clamp(Math.round(104F*hp/cap),0,104),5,2,0xfffe7eab);
         center(g,hp+" / "+cap+" HP",414,237,0xffffc5d6,.76F,58);
      }
      for(int i:PauseLayout.ORDER)button(g,l,i,t,ink,ice,hot==i);
      g.getMatrices().popMatrix();
   }
   private static void orbit(DrawContext g,double t,int ink,boolean front){
      for(int i=0;i<112;i++){
         double a=i*Math.TAU/112+t*.44;
         if((Math.sin(a)>0)!=front)continue;
         int x=361+(int)Math.round(90*Math.cos(a)),y=187+(int)Math.round(12*Math.sin(a)-4*Math.cos(a));
         int tint=Ui.lerp(ink,0xffb8f8ff,(float)(.5+.5*Math.sin(a-t)));
         if(i%28==0){
            Ui.rrect(g,x-4,y-4,9,9,4,0x40000000|(tint&0xffffff));
            Ui.rrect(g,x-1,y-1,3,3,1,-1);
         }else g.fill(x,y,x+2,y+1,(front?0xcb000000:0x65000000)|(tint&0xffffff));
      }
   }
   private void button(DrawContext g,PauseLayout l,int i,double t,int ink,int ice,boolean selected){
      int x=l.left(i),y=l.top(i),w=l.width(i),h=l.height(i),r=l.radius(i);
      float a=hover[i];
      int col=Ui.lerp(0xf0101022,0xff372d54,a);
      if(i==0){
         Ui.rrect(g,x,y,w,h,r,0xff48218d);
         Ui.themeBand(g,x,y,w,h,r,Config.theme(),.62F+.13F*a);
         Ui.rrect(g,x,y,w,h,r,0x34090220);
      }else LiquidUI.panel(g,x,y,w,h,r,col);
      Ui.ring(g,x,y,w,h,r,selected?Ui.lerp(ink,-1,.58F):i==0?0x90ffffff:0x39e1daff);
      if(i>=4){
         String label=i==6?OrbitScene.name():ITEMS[i];
         if(i==6)Ui.ring(g,x+8,y+7,9,9,4,ice);
         center(g,label,x+w/2+(i==6?5:0),y+h/2-4,Ui.lerp(0xffd8ccff,-1,a),.91F,w-(i==6?25:14));
         return;
      }
      int cy=y+h/2;
      Ui.rrect(g,x+6,cy-12,24,24,12,i==0?0x39ffffff:0x22000000|(ink&0xffffff));
      icon(g,i,x+18,cy,i==0?-1:Ui.lerp(ink,-1,.55F),t);
      int tx=x+38+Math.round(3*a);
      Ui.text(g,textRenderer,ITEMS[i],tx,cy-(i==0?12:10),-1,i==0?1.19F:.98F,true,false);
      Ui.text(g,textRenderer,HINTS[i],tx,cy+3,i==0?0xfff4ecff:0xffbfbcd5,.78F,false,false);
      if(i==0)center(g,"ESC",x+w-24,cy-3,0xffeeeaff,.74F,28);
      else Ui.symbol(g,17,x+w-25+Math.round(4*a),cy-5,10,Ui.lerp(0xffb6add4,ice,a));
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
      if(i==6){OrbitScene.cycle();return;}
      MenuAudio.play("tap");
      switch(i){
         case 0 -> client.setScreen(null);
         case 1 -> client.setScreen(new MenuScreen());
         case 2 -> client.setScreen(new OptionsScreen(this,client.options));
         case 3 -> {vanilla=true;client.setScreen(new GameMenuScreen(true));}
         case 4 -> client.setScreen(new NightRun(this));
         case 5 -> client.setScreen(new StudioScreen(this,true));
      }
   }
   @Override public boolean keyPressed(net.minecraft.client.input.KeyInput input){
      int key=input.key();
      if(key==264||key==265||key==258||key==262||key==263){
         boolean back=key==265||key==263||key==258&&(input.modifiers()&1)!=0;
         int count=PauseLayout.ORDER.length;
         focus=focus<0?(back?count-1:0):Math.floorMod(focus+(back?-1:1),count);
         return true;
      }
      if(key==257||key==335||key==32){open(focus<0?0:PauseLayout.ORDER[focus]);return true;}
      return super.keyPressed(input);
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      int i=layout().hit(c.x(),c.y());
      if(c.button()==0&&i>=0){open(i);return true;}
      return super.mouseClicked(c,twice);
   }
}
