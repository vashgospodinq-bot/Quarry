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
      int ink=switch(OrbitScene.name()){
         case "Glacier"->0xff72daee;case "Solstice"->0xffffad75;case "Eclipse"->0xffff75aa;
         default->Ui.lerp(0xffb19aff,Config.accent(),.22F);
      };
      int ice=Ui.lerp(ink,-1,.55F);
      for(int i=0;i<hover.length;i++)hover[i]+=((hot==i?1:0)-hover[i])*step;
      g.fillGradient(0,0,width,height,0xa205060b,0xde090911);
      plane(g,l);
      Ui.rrect(g,-9,-7,244,272,19,0xd40c0d14);
      Ui.ring(g,-9,-7,244,272,19,0x24ffffff);
      Ui.rrect(g,2,3,27,27,9,ink);
      g.fill(11,11,14,22,0xff171323);
      g.fill(17,11,20,22,0xff171323);
      Ui.text(g,textRenderer,"Quarry",36,4,-1,1.51F,true,false);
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
         stage(g,t,ink,intro);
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

         Ui.rrect(g,260,211,202,44,12,0xe213141e);
         String name=Config.get("streamer")?"Player":client.getSession().getUsername();
         center(g,name,361,219,-1,1.04F,172);
         if(Config.get("exitstats")){
            Ui.rrect(g,271,175,180,24,7,0xee14151e);
            center(g,Info.session(),361,178,-1,.8F,163);
            center(g,"Удары "+Report.hits+"  ·  Комбо ×"+Report.combo+"  ·  Тотемы "+Report.pops,361,189,ice,.72F,163);
         }
         int hp=Math.max(0,(int)Math.ceil(client.player.getHealth()));
         int cap=Math.max(1,(int)Math.ceil(client.player.getMaxHealth()));
         Ui.rrect(g,277,238,104,5,2,0x36ffffff);
         Ui.rrect(g,277,238,Math.clamp(Math.round(104F*hp/cap),0,104),5,2,0xfffe7eab);
         center(g,hp+" / "+cap+" HP",414,237,0xffffc5d6,.76F,58);
      }
      if(!l.wide()&&Config.get("exitstats")){
         Ui.rrect(g,0,34,225,15,4,0xff101118);
         center(g,Info.session()+"   ·   Удары "+Report.hits+"   ×"+Report.combo,112,37,ice,.85F,217);
      }
      for(int i:PauseLayout.ORDER)button(g,l,i,t,ink,ice,hot==i);
      g.getMatrices().popMatrix();
   }
   private static void stage(DrawContext g,double t,int ink,float open){
      Ui.rrect(g,251,-7,220,272,20,0xdf101118);
      Ui.ring(g,251,-7,220,272,20,0x32ffffff);
      int rgb=ink&0xffffff;
      for(int j=0;j<15;j++){
         int r=90-j*5;
         Ui.rrect(g,361-r,116-r,r*2,r*2,Math.min(r,24),((int)(open*6)<<24)|rgb);
      }
      for(int i=0;i<13;i++){
         int k=i*15;
         g.fill(271+k,32,272+k,202,0x0effffff);
         if(i<12)g.fill(267,34+k,455,35+k,0x0effffff);
      }
      for(int j=0;j<4;j++){
         int x=j%2==0?266:455,y=j<2?33:202;
         g.fill(x-(j%2)*8,y,x+9-(j%2)*8,y+1,ink);
         g.fill(x,y-(j/2)*8,x+1,y+9-(j/2)*8,ink);
      }
      for(int j=0;j<7;j++)Ui.rrect(g,301+j*5,182+j,120-j*10,15-j*2,7-j,0x17000000|rgb);
      for(int i=0;i<2;i++){
         int x=i==0?274:448,y=45+(int)(69*(1+Math.sin(t*1.25)));
         g.fill(x,y,x+2,y+12,ink);
      }
   }
   private void button(DrawContext g,PauseLayout l,int i,double t,int ink,int ice,boolean selected){
      int x=l.left(i),y=l.top(i),w=l.width(i),h=l.height(i),r=l.radius(i);
      float a=hover[i];
      int color=i==0?Ui.lerp(ink,-1,.14F+.25F*a):Ui.lerp(0xff1b1c25,0xff323241,a);
      Ui.rrect(g,x,y,w,h,r,color);
      if(selected||i==6)Ui.ring(g,x,y,w,h,r,selected?ice:0x35ffffff);
      if(i>=4){
         String label=i==6?OrbitScene.name():ITEMS[i];
         if(i==6)Ui.rrect(g,x+8,y+8,7,7,3,ink);
         center(g,label,x+w/2+(i==6?5:0),y+h/2-4,selected?-1:0xffd7d9e6,.9F,w-(i==6?25:14));
         return;
      }
      int cy=y+h/2,fg=i==0?0xff11111c:-1;
      icon(g,i,x+18,cy,i==0?fg:ink,t);
      int tx=x+36+Math.round(3*a);
      Ui.text(g,textRenderer,ITEMS[i],tx,cy-(i==0?6:10),fg,i==0?1.16F:.98F,true,false);
      if(i==0){
         Ui.rrect(g,x+w-41,cy-9,31,18,5,0x23000000);
         center(g,"ESC",x+w-26,cy-3,fg,.78F,26);
      }else{
         Ui.text(g,textRenderer,HINTS[i],tx,cy+3,0xffa7adbf,.76F,false,false);
         Ui.symbol(g,17,x+w-24+Math.round(3*a),cy-5,10,selected?ice:0xffaab1c2);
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
