package quarry.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public final class QTitleScreen extends Screen {
   private static final String[] NAMES={"Multiplayer game","Singleplayer game","Аккаунты","Options","Exit","Language",Config.VERSION};
   private static final String[] ICONS={"people","person","person","gear","power","globe","gear"};
   private final Smooth[] hover=new Smooth[NAMES.length];
   private final Smooth dx=new Smooth(),dy=new Smooth();
   private final long born=System.nanoTime();
   private int focus=-1;
   private float planetZoom=1,spin,tilt;
   @Override public boolean mouseDragged(Click c,double x,double y){
      if(!Config.get("universe")||c.button()!=0)return false;
      spin+=x*.38F;tilt=Math.clamp(tilt+(float)y,-height*.21F,height*.21F);return true;
   }
   @Override public boolean mouseScrolled(double x,double y,double sx,double sy){
      if(!Config.get("universe"))return false;
      planetZoom=Math.clamp(planetZoom+(float)sy*.11F,.45F,2.4F);return true;
   }
   public QTitleScreen(){
      super(Text.literal("Quarry Visual"));
      for(int i=0;i<hover.length;i++)hover[i]=new Smooth();
   }
   @Override public boolean shouldCloseOnEsc(){return false;}
   @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
   private int x(int i){return i==5?width-33:i==6?10:width/2-100+(i==4?104:0);}
   private int y(int i){return i>=5?9:height/2-31+Math.min(i,3)*29;}
   private int w(int i){return i==5?23:i==6?65:i<3?200:96;}
   private boolean hit(int i,double mx,double my){
      return mx>=x(i)&&mx<x(i)+w(i)&&my>=y(i)&&my<y(i)+23;
   }
   private void center(DrawContext g,String text,int cx,int y,float size,int color,boolean bold){
      Ui.text(g,textRenderer,text,cx-Math.round(Ui.width(textRenderer,text,bold)*size*.5F),y,color,size,bold,false);
   }
   @Override public void render(DrawContext g,int mx,int my,float delta){
      float time=(System.nanoTime()-born)*1e-9F;
      var m=g.getMatrices();
      m.pushMatrix();
      m.translate(width*.5F+dx.to((width/2F-mx)*.012F,4),height*.5F+dy.to((height/2F-my)*.012F,4));
      float zoom=1.035F+.009F*(float)Math.sin(time*.4);
      m.scale(zoom,zoom);m.translate(-width*.5F,-height*.5F);
      if(Config.get("universe")){
         g.fillGradient(0,0,width,height,0xff040413,0xff1c1031);
         OrbitScene.stars(g,0,0,width,height,time,170);
         OrbitScene.draw(g,width*3/4,height/2+(int)tilt,(int)(height*1.65*planetZoom),time+spin);
      }else Wallpaper.draw(g,width,height);
      m.popMatrix();
      Beyond22.wall(g,width,height,mx,my,time);
      g.fillGradient(0,0,width,height,0x41060b13,0x81060b11);
      boolean festive=Config.get("christmas");
      if(festive && Config.setting("christmas","menu_snow")==1)
         Snow.render(g,width,height,Config.budget(Config.setting("christmas","density")));
      float alpha=Config.setting("mainmenu","intro")==1?Math.min(1,time*2.6F):1;
      Ui.GA=alpha;
      center(g,"Welcome you to Quarry Visual!",width/2,height/2-76,1.41F,-1,true);
      center(g,festive?"С Новым годом!":"Make the world your own.",width/2,height/2-58,.84F,0xffd1dce8,false);
      if(Config.setting("mainmenu","clock")==1)center(g,java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),width/2,height-20,.9F,0xb9ffffff,false);
      for(int i=0;i<NAMES.length;i++){
         boolean slide=Config.get("smoothbuttons") && Config.setting("menustyle","motion")!=3;
         float a=hover[i].to(hit(i,mx,my)||i==focus?1:0,slide?Config.setting("smoothbuttons","speed"):13);
         int x=x(i),y=y(i),w=w(i);
         if(slide && i<5){int expansion=Math.round(a*Config.setting("smoothbuttons","slide"));x-=expansion;w+=expansion*2;}
         LiquidUI.surface(g,x,y,w,23,7,Ui.lerp(0x9309101b,0xd4394056,a));
         Ui.ring(g,x,y,w,23,7,Ui.lerp(0x20ffffff,0xaad6cbff,a));
         if(i!=5)center(g,NAMES[i],x+w/2-(i>=3?6:0),y+8,.91F,-1,false);
         Ui.tex(g,"title_"+ICONS[i],x+w-17,y+6,11,11,128,Ui.lerp(0xb0e1e7f1,-1,a));
      }
      boolean over=mx>=10&&mx<86&&my>=height-33&&my<height-10;
      Ui.rrect(g,10,height-33,76,23,9,over?0xe446275f:0xbf120d25);
      Ui.ring(g,10,height-33,76,23,9,over?0xfff3ceff:0x88c997ff);
      Ui.rrect(g,19,height-25,7,7,3,Config.saved("infinity")?0xff88efdf:0xffdc9eff);
      center(g,"Infinity",55,height-25,.94F,-1,true);
      Ui.GA=1;
      if(Config.setting("mainmenu","intro")==1 && time<1.6 && Config.setting("menustyle","motion")!=3)Beyond.intro(g,width,height,time);
   }
   private void open(int i){
      MenuAudio.play("tap");
      switch(i){
         case 0->client.setScreen(new MultiplayerScreen(this));
         case 1->client.setScreen(new SelectWorldScreen(this));
         case 2->client.setScreen(new AltScreen(this));
         case 3->client.setScreen(new OptionsScreen(this,client.options));
         case 4->client.scheduleStop();
         case 5->client.setScreen(new LanguageOptionsScreen(this,client.options,client.getLanguageManager()));
         case 6->client.setScreen(new BetaScreen(this));
      }
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      if(c.button()==0&&c.x()>=10&&c.x()<86&&c.y()>=height-33&&c.y()<height-10){
         client.setScreen(new Observatory(this));return true;
      }
      if(c.button()==1&&Config.get("universe")){OrbitScene.cycle();return true;}
      if(c.button()==0)for(int i=0;i<NAMES.length;i++)if(hit(i,c.x(),c.y())){open(i);return true;}
      return false;
   }
   @Override public boolean keyPressed(KeyInput k){
      if(k.key()==258 || k.key()==264 || k.key()==265){focus=Math.floorMod(focus+(k.key()==265?-1:1),NAMES.length);return true;}
      if(k.key()==257 && focus>=0){open(focus);return true;}
      return super.keyPressed(k);
   }
}
