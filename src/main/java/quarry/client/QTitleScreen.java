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
   private static final String[] NAMES={"Одиночная игра","Сетевая игра","Моды","Настройки","Аккаунты","Язык","Версия","Infinity","Фон","Выход"};
   private static final String[] ICONS={"person","people","gear","gear","people","globe","gear","globe","gear","power"};
   private boolean sliding;
   private float progress;
   private float scale(){return Math.min(1.7f,Math.min((width-16)/310f,(height-8)/412f));}
   private int u(double x){return (int)Math.floor((x-width*.5)/scale());}
   private int v(double y){return (int)Math.floor((y-height*.5)/scale());}
   private void drag(double x){progress=Math.clamp((u(x)+75)/150f,0,1);}
   @Override public boolean mouseReleased(Click c){
      if(!sliding)return false;
      boolean done=c.button()==0&&progress>=.98&&v(c.y())>=161&&v(c.y())<=207&&u(c.x())>=72;
      progress=0;sliding=false;if(done)client.scheduleStop();return true;
   }
   @Override protected void init(){sliding=false;progress=0;}
   private final Smooth[] hover=new Smooth[NAMES.length];
   private final Smooth dx=new Smooth(),dy=new Smooth();
   private final long born=System.nanoTime();
   private int focus=-1;
   private float planetZoom=1,spin,tilt;
   @Override public boolean mouseDragged(Click c,double x,double y){
      if(sliding){drag(c.x());return true;}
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
   private int x(int i){return i<4?(i%2==0?-150:7):i==4?-150:i==9?-90:-121+(i-5)*62;}
   private int y(int i){return i<4?9+46*(i/2):i==4?101:i==9?171:144;}
   private int w(int i){return i<4?143:i==4?300:i==9?180:56;}
   private int h(int i){return i<5?36:i==9?29:20;}
   private boolean hit(int i,double mx,double my){
      int a=u(mx),b=v(my);return a>=x(i)&&a<x(i)+w(i)&&b>=y(i)&&b<y(i)+h(i);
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
      m.pushMatrix();m.translate(width*.5f,height*.5f);m.scale(scale(),scale());
      int lift=Config.setting("menustyle","motion")==3?0:(int)(Math.sin(time*1.42)*2);
      Ui.tex(g,"glow",-78,-216+lift,156,156,128,0x7eae8cff);
      for(int i=4;i>=0;i--)Ui.tex(g,"quarry_mark",-35,-177+i+lift,70,70,128,i==0?-1:0xff534683);
      center(g,"Quarry Visuals",0,-87,1.56f,-1,true);
      center(g,"Minecraft 1.21.11   /   "+Config.VERSION,0,-66,.87f,0xffe6dbff,false);
      center(g,Config.get("streamer")?"Добро пожаловать":"Добро пожаловать  "+client.getSession().getUsername(),0,-18,1.04f,-1,false);
      for(int i=0;i<9;i++){
         float a=hover[i].to(hit(i,mx,my)||i==focus?1:0,14);
         int x=x(i),y=y(i),w=w(i),h=h(i);
         LiquidUI.surface(g,x,y,w,h,i<5?10:7,Ui.lerp(0xd00d0e17,0xf044365c,a));
         Ui.ring(g,x,y,w,h,i<5?10:7,Ui.lerp(0x29ffffff,0xc3dfcfff,a));
         if(i<5){
            Ui.text(g,textRenderer,NAMES[i],x+13+Math.round(3*a),y+13,-1,1.01f,false,false);
            Ui.tex(g,i==2?"cat_cosmetics":"title_"+ICONS[i],x+w-25,y+11,13,13,128,-1);
         }else center(g,NAMES[i],x+w/2,y+6,.83f,-1,false);
      }
      Ui.rrect(g,-90,171,180,29,10,0xd311101a);
      Ui.rrect(g,-90,171,30+Math.round(progress*150),29,10,Ui.lerp(0xff393148,0xffbe5a81,progress));
      if(progress<.18)center(g,"Сдвинь для выхода",13,181,.9f,0xffe8e2f7,false);
      Ui.tex(g,"title_power",-82+Math.round(progress*150),178,14,14,128,-1);
      m.popMatrix();
      if(Config.setting("mainmenu","clock")==1)Ui.draw(g,textRenderer,java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),10,10,0xddffffff,false);
      Ui.GA=1;
      if(Config.setting("mainmenu","intro")==1 && time<1.6 && Config.setting("menustyle","motion")!=3)Beyond.intro(g,width,height,time);
   }
   private void open(int i){
      MenuAudio.play("tap");
      switch(i){
         case 0->client.setScreen(new SelectWorldScreen(this));
         case 1->client.setScreen(new MultiplayerScreen(this));
         case 2->client.setScreen(new ModIndex(this));
         case 3->client.setScreen(new OptionsScreen(this,client.options));
         case 4->client.setScreen(new AltScreen(this));
         case 5->client.setScreen(new LanguageOptionsScreen(this,client.options,client.getLanguageManager()));
         case 6->client.setScreen(new BetaScreen(this));
         case 7->client.setScreen(new Observatory(this));
         case 8->{
            if(Config.get("universe"))Config.toggle("universe");
            int wall=Config.setting("mainmenu","wall");
            if(wall==0&&WinterVillage.active())Config.setSetting("mainmenu","winter",0);
            else if(wall>=6){Config.setSettingQuiet("mainmenu","winter",1);Config.setSetting("mainmenu","wall",0);}
            else Config.setSetting("mainmenu","wall",wall+1);
         }
      }
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      if(c.button()==0&&hit(9,c.x(),c.y())&&u(c.x())< -60){sliding=true;return true;}
      if(c.button()==1&&Config.get("universe")){OrbitScene.cycle();return true;}
      if(c.button()==0)for(int i=0;i<9;i++)if(hit(i,c.x(),c.y())){open(i);return true;}
      return false;
   }
   @Override public boolean keyPressed(KeyInput k){
      if(k.key()==258 || k.key()==264 || k.key()==265){focus=Math.floorMod(focus+(k.key()==265?-1:1),9);return true;}
      if(k.key()==257 && focus>=0){open(focus);return true;}
      return super.keyPressed(k);
   }
}
