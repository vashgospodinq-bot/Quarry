package quarry.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;

final class QPauseScreen extends Screen {
   static boolean vanilla;
   private static final String[] ITEMS={"Продолжить","Визуалы Quarry","Настройки игры","Меню Minecraft","NightRun","HUD Editor"};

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
      int id=Config.setting("hudscale","edition");
      int ink=Look.tone(id,.25),base=Ui.lerp(0xff080b14,Look.B[id],.078f);
      float px=moving?Math.clamp(mx/(float)width-.5f,-.5f,.5f):0;
      float py=moving?Math.clamp(my/(float)height-.5f,-.5f,.5f):0;
      int ice=Ui.lerp(ink,-1,.55F);
      for(int i=0;i<hover.length;i++)hover[i]+=((hot==i?1:0)-hover[i])*step;
      g.fillGradient(0,0,width,height,0x73000000|(base&0xffffff),0xd9060810);
      mesh(g,width,height,t,ink,moving?mx:-999,moving?my:-999);
      plane(g,l);
      if(Config.get("liquidui"))LiquidUI.lens(g,-9,-7,244,272,19,0xb0000000|(base&0xffffff),true);
      else Ui.rrect(g,-9,-7,244,272,19,0xe9000000|(base&0xffffff));
      Ui.ring(g,-9,-7,244,272,19,0x55000000|(ink&0xffffff));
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
         stage(g,id,ink,t,px,py);
      }
      g.getMatrices().popMatrix();
      if(l.wide()&&client.player!=null){
         InventoryScreen.drawEntity(g,l.sx(274),l.sy(31),l.sx(448),l.sy(199),
            Math.max(1,Math.round(69*l.scale())),.0625F,moving?mx:l.sx(361),moving?my:l.sy(106),client.player);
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
      for(int i:PauseLayout.ORDER){
         float a=moving?Math.clamp(((now-born)*1e-6f-i*14)/205f,0,1):1;
         g.getMatrices().pushMatrix();
         g.getMatrices().translate(0,6*(1-a)*(1-a));
         button(g,l,i,t,ink,ice,hot==i);
         g.getMatrices().popMatrix();
      }
      g.getMatrices().popMatrix();
   }
   private static double ripple(double x,double y,double t){
      return 12*Math.sin(.022*x+.014*y+t*.55)+7*Math.cos(.012*x-.034*y-t*.36);
   }
   private static void mesh(DrawContext g,int w,int h,double t,int ink,int mx,int my){
      double unit=Math.max(13,w/45.),step=unit*Math.sqrt(3);
      for(int k=-1;k<20;k++)for(int i=-1;i<2+w/(1.5*unit);i++){
         double x=i*unit*1.5,y=k*step+(i&1)*step*.5;
         double depth=.12+y/(22*step);
         double sy=h*(.38+.66*depth*depth)+ripple(x,y,t);
         double edge=Math.min(1,Math.abs(x-w*.5)/(w*.4));
         double glow=Math.exp(-Math.pow(Math.hypot(x-mx,sy-my)/64,2));
         double wave=Math.pow(.5+.5*Math.cos(.034*x+.012*y-t*.76),12);
         int alpha=(int)(edge*(21+23*wave)+55*glow);
         if(alpha<2)continue;
         int rgb=Ui.lerp(ink,0xffffce62,(float)(wave*.82))&0xffffff;
         for(int n=0;n<3;n++){
            double a=n*Math.PI/3,b=a+Math.PI/3;
            double u=x+unit*Math.cos(a),v=y+unit*Math.sin(a);
            double p=x+unit*Math.cos(b),q=y+unit*Math.sin(b);
            double r=h*(.38+.66*Math.pow(.12+v/(22*step),2))+ripple(u,v,t);
            double s=h*(.38+.66*Math.pow(.12+q/(22*step),2))+ripple(p,q,t);
            var m=g.getMatrices();
            m.pushMatrix();m.translate((float)u,(float)r);
            m.rotate((float)Math.atan2(s-r,p-u));m.scale((float)Math.hypot(s-r,p-u),.62f);
            g.fill(0,0,1,1,alpha<<24|rgb);m.popMatrix();
            if(n==0&&(wave>.89||glow>.72)){
               int a1=(int)(edge*wave*109+glow*116);
               Ui.rrect(g,(int)u-3,(int)r-3,7,7,3,(a1/6)<<24|rgb);
               g.fill((int)u,(int)r,(int)u+2,(int)r+2,a1<<24|rgb);
            }
         }
      }
   }
   private static final net.minecraft.util.Identifier ART=net.minecraft.util.Identifier.of("quarry_client","textures/supernova.png");
   private static final int[] PANELS={0,1,0,1,0,1,3,0,1,2,3,1,3,2,0,2,1,0,3};
   private static void stage(DrawContext g,int id,int ink,double t,float dx,float dy){
      int rgb=ink&0xffffff;
      Ui.rrect(g,251,-7,220,272,20,0xe6090e15);
      Ui.ring(g,251,-7,220,272,20,0x57000000|rgb);
      int scene=PANELS[id];
      float u=512*(scene%2)+35+dx*43,v=512*(scene/2)+62+dy*49;
      g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,ART,260,32,u,v,202,174,442,380,1024,1024,-1);
      g.fillGradient(260,32,462,206,0x0d000000|rgb,0x94070a13);
      for(int k=0;k<22;k++){
         double a=k*2.4+t*.43;
         int x=272+(k*53)%175+(int)(5*Math.sin(a)),y=43+(k*29)%140+(int)(6*Math.cos(a));
         int intensity=(int)(68+62*Math.sin(a*1.8));
         g.fill(x,y,x+2,y+2,(intensity<<24)|rgb);
      }
      for(int k=0;k<10;k++)Ui.rrect(g,291+k*5,182+k/2,140-k*10,18-k,8-k/2,0x10000000|rgb);
      Ui.rrect(g,269,37,64,15,6,0xa30a0d19);
      Ui.text(g,MinecraftClient.getInstance().textRenderer,Look.NAMES[id],275,41,-1,.77f,true,false);
   }
   private void button(DrawContext g,PauseLayout l,int i,double t,int ink,int ice,boolean selected){
      int x=l.left(i),y=l.top(i),w=l.width(i),h=l.height(i),r=l.radius(i);
      float a=hover[i];
      int color=i==0?Ui.lerp(ink,-1,.14F+.25F*a):Ui.lerp(0xff151e28,0xff2b3847,a);
      int id=Config.setting("hudscale","edition");
      r=Math.min(h/2,id==10||id==16?4:id==2?6:r);
      if(i==0){
         Ui.rrect(g,x,y,w,h,r,color);
         Ui.gradV(g,x+r,y+1,x+w-r,y+h-1,0x2effffff,0x33000000|(Look.B[id]&0xffffff));
      }else if(id>=14)LiveHud.paint(g,id,x,y,w,h,r,210,.34f+a*.64f);
      else Ui.rrect(g,x,y,w,h,r,Ui.lerp(color,ink,.045f+.14f*a));
      if(selected||i==6)Ui.ring(g,x,y,w,h,r,selected?ice:0x35ffffff);
      if(i>=4){
         String label=i==6?"Supernova":ITEMS[i];
         if(i==6)Ui.rrect(g,x+8,y+8,7,7,3,ink);
         center(g,label,x+w/2+(i==6?5:0),y+h/2-4,selected?-1:0xffd7d9e6,.9F,w-(i==6?25:14));
         return;
      }
      int cy=y+h/2,fg=i==0?0xff11111c:-1;
      icon(g,i,x+18,cy+(int)Math.round(a*1.45*Math.sin(t*6)),i==0?fg:ink,t);
      int tx=x+36+Math.round(3*a);
      Ui.text(g,textRenderer,ITEMS[i],tx,cy-(i==0?6:5),fg,i==0?1.16F:.98F,true,false);
      if(i==0){
         Ui.rrect(g,x+w-41,cy-9,31,18,5,0x23000000);
         center(g,"ESC",x+w-26,cy-3,fg,.78F,26);
      }else{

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
      if(i==6){MenuAudio.play("tap");client.setScreen(new NovaLab(this));return;}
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
