package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

public final class Stage extends Screen {
   static final String[] names=Gestures.available?Gestures.names:new String[]{"Диско","Привет","Шаффл","Поклон","Робот","Даб","Джамп","Сердце","Лезгинка","Волна","Балет","Бокс","Скип","Самба","Шаг луны","Крылья","Салют","Твист","Jingle Bells"};
   private static int move=-1,queued=-1,hold;
   private static long start,wall;
   static String signal(){return move+" "+(move<0?0:wall);}
   private static Perspective restore;
   private static Object owner;
   private final int key;
   private int hovered=-1,page;
   private static final int[] NOTES={4,4,4,-1,4,4,4,-1,4,7,0,2,4,-1,-1,-1,5,5,5,5,5,4,4,4,4,2,2,4,2,-1,7,-1};
   private static int played=-1;
   static boolean jingle;

   private static double duration=6;
   private static Gestures.Clip clip;
   private static int pages(){return (names.length+7)/8;}
   private static String title(int i){return i==18?"Jingle Bells":names[i];}
   static boolean festive(){return move==18;}
   private static void chime(MinecraftClient mc){
      int i=(int)(age()*NOTES.length/6);
      if(i==played||i>=NOTES.length)return;
      played=i;
      float vol=Config.setting("emotes","bells")*.01F;
      if(vol<=0||NOTES[i]<0)return;
      var sound=net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.ofVanilla("block.note_block.bell"));
      float pitch=(float)pow(2,(NOTES[i]-6)/12.);
      mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(sound,pitch,vol));
   }
   @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
      page=floorMod(page-(int)signum(dy),pages());hovered=-1;return true;
   }
   private final Smooth appear=new Smooth();
   Stage(int key){super(Text.literal("Quarry • Emotes"));this.key=key;}
   @Override public boolean shouldPause(){return false;}
   @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
   static double age(){return (System.nanoTime()-start)*1e-9;}
   static void stop(MinecraftClient mc){
      if(restore!=null && mc.options.getPerspective()==Perspective.THIRD_PERSON_FRONT)mc.options.setPerspective(restore);
      if(move>=0)Gestures.audio(mc,-1);
      restore=null;move=queued=-1;clip=null;
   }
   static void play(MinecraftClient mc,int id){
      if(id<0){stop(mc);return;}
      if(Config.get("dancecam") && mc.options.getPerspective().isFirstPerson()){
         restore=mc.options.getPerspective();mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
      }
      clip=Gestures.load(id);
      if(Gestures.available && id!=18 && clip==null){stop(mc);return;}
      duration=clip==null?6:clip.loop()?Math.ceil(5/clip.seconds())*clip.seconds():clip.seconds();
      Gestures.audio(mc,id);
      move=id;wall=System.currentTimeMillis();played=-1;start=System.nanoTime();
   }
   static void win(){
      var mc=MinecraftClient.getInstance();
      if(Config.get("victorymove") && Config.get("emotes") && move<0 && mc.currentScreen==null && !mc.options.attackKey.isPressed())play(mc,0);
   }
   static boolean tick(MinecraftClient mc,int key,boolean tapped){
      if(mc.player!=owner){stop(mc);hold=0;owner=mc.player;}
      if(mc.player==null || !mc.isWindowFocused() || mc.player.isDead() || !Config.get("emotes")){
         stop(mc);hold=0;jingle=false;
         if(mc.currentScreen instanceof Stage)mc.setScreen(null);
         return tapped;
      }
      if(jingle && mc.currentScreen==null){
         jingle=false;
         if(festive())stop(mc);else play(mc,18);
      }
      if(move>=0){
         if(mc.player.hurtTime>0 || mc.options.attackKey.isPressed() || mc.options.useKey.isPressed() ||
            mc.player.isSneaking() || mc.player.hasVehicle() || mc.player.isSwimming() || mc.player.isSleeping() ||
            (mc.currentScreen!=null && !(mc.currentScreen instanceof Stage)))stop(mc);
         else if(age()>=duration){
            if(queued>=0){play(mc,queued);queued=-1;}
            else if(Config.get("danceloop"))play(mc,move);else stop(mc);
         }
      }
      if(festive())chime(mc);
      if(mc.currentScreen instanceof Stage dial){
         if(GLFW.glfwGetKey(mc.getWindow().getHandle(),dial.key)!=GLFW.GLFW_PRESS){
            mc.setScreen(null);play(mc,dial.hovered);
         }
         return false;
      }
      if(mc.currentScreen!=null || key<32 || key>GLFW.GLFW_KEY_LAST){hold=0;return tapped;}
      boolean down=GLFW.glfwGetKey(mc.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;
      if(down && (tapped || hold>0)){
         if(++hold>=4){hold=0;mc.setScreen(new Stage(key));}
         return false;
      }
      boolean shortTap=hold>0 || tapped;hold=0;
      if(shortTap && move>=0){stop(mc);return false;}
      return shortTap;
   }
   static int sector(double x,double y,double radius){
      if(hypot(x,y)<radius*.42)return -1;
      return floorMod((int)round(atan2(x,-y)*4/PI),8);
   }
   @Override public boolean mouseClicked(net.minecraft.client.gui.Click c,boolean twice){
      if(c.button()==1 && Config.get("dancequeue"))queued=hovered;
      return true;
   }
   @Override public void close(){queued=-1;super.close();}
   @Override public void render(DrawContext g,int mx,int my,float delta){
      int x=width/2,y=height/2;
      double r=min(133,min(width,height)*.335);
      float p=appear.to(1,20);
      int pick=sector(mx-x,my-y,r);
      if(pick>=0)pick+=page*8;
      if(pick>=names.length)pick=-1;
      if(pick!=hovered){hovered=pick;if(pick>=0)MenuAudio.play("tap");}
      g.fill(0,0,width,height,0x76070a18);
      for(int i=0;i<8;i++){
         int id=i+page*8;if(id>=names.length)break;
         boolean hot=hovered==id;
         double a=i*PI/4;
         int cx=x+(int)(sin(a)*r*(.84+.16*p)),cy=y-(int)(cos(a)*r*(.84+.16*p));
         int w=(int)(r*.65),h=(int)(r*.48);
         if(hot)Ui.themeBand(g,cx-w/2,cy-h/2,w,h,10,Config.theme(),.95F);
         else LiquidUI.surface(g,cx-w/2,cy-h/2,w,h,10,0xef1c2137);
         Ui.ring(g,cx-w/2,cy-h/2,w,h,10,queued==id?0xffffd781:hot?-1:0x469694cf);
         int icon=h/3;
         Ui.symbol(g,new int[]{22,21,7,19,2,28,8,30}[i],cx-icon/2,cy-h/3,icon,hot?-1:0xffbda3ff);
         float scale=min(1F,(w-5)/max(1F,Ui.width(textRenderer,names[id],true)));
         Ui.text(g,textRenderer,names[id],cx-round(Ui.width(textRenderer,names[id],true)*scale/2),cy+3,-1,scale,true,false);
      }
      int d=(int)(r*.79);
      LiquidUI.surface(g,x-d/2,y-d/2,d,d,d/2,0xee101427);
      Ui.tex(g,"quarry_mark",x-10,y-17,20,20,128,-1);
      String title=pick<0?"Стоп":names[pick];
      Ui.draw(g,textRenderer,title,x-Ui.w(textRenderer,title)/2,y+8,-1,false);
      String nav="Колесо мыши   ·   "+(page+1)+" / "+pages();
      Ui.draw(g,textRenderer,nav,x-Ui.w(textRenderer,nav)/2,7,-1,false);
      String hint=queued>=0?"Далее   /   "+names[queued]:"Отпусти клавишу для выбора"+(Config.get("dancequeue")?"    ·    ПКМ в очередь":"");
      Ui.draw(g,textRenderer,hint,x-Ui.w(textRenderer,hint)/2,height-16,0xffe0dcff,false);
   }
   public static void pose(PlayerEntityModel m,PlayerEntityRenderState state){
      var p=MinecraftClient.getInstance().player;
      if(p==null || state.spectator)return;
      int action=move;
      double t=age(),length=duration;
      Gestures.Clip dance=clip;
      if(state.id==p.getId() && Universe.emote>=0 && MinecraftClient.getInstance().currentScreen instanceof MenuScreen){
         action=Universe.emote;
         dance=Gestures.load(action);
         length=dance==null?6:dance.seconds();
         t=System.nanoTime()*1e-9%length;
      }else if(state.id!=p.getId()){
         var world=MinecraftClient.getInstance().world;
         if(world==null||!(world.getEntityById(state.id) instanceof net.minecraft.entity.player.PlayerEntity other))return;
         var event=Presence.dance(other.getName().getString());
         if(event==null)return;
         action=event.move();t=(System.currentTimeMillis()-event.started())*.001;
         if(t<0||t>60)return;
         dance=Gestures.load(action);
         length=dance==null?6:dance.loop()?Math.ceil(5/dance.seconds())*dance.seconds():dance.seconds();
      }
      if(action<0 || t>=length)return;
      double phase=t*PI*2;
      float k=(float)clamp(min(t*6,(length-t)*5),0,1);
      if(dance!=null){Gestures.pose(m,dance,t,k);return;}
      float swing=(float)sin(phase),step=(float)cos(phase),beat=abs(swing);
      float wave=0,left=0,right=0,spread=0,lean=0,leg=0,roll=0,hop=0;
      switch(action){
         case 0->{left=-.7F+.6F*swing;right=-2.5F+.5F*step;spread=.44F;roll=.22F*swing;leg=.32F*step;}
         case 1->{right=-2.78F;spread=.32F;roll=.09F*step;wave=k*.49F*(float)sin(phase*2);}
         case 2->{left=-.64F+.65F*swing;right=-.64F-.65F*swing;leg=.9F*swing;hop=.95F*beat;roll=.18F*step;}
         case 3->{lean=.98F*(1-step)*.5F;left=right=-.35F;spread=.28F;}
         case 4->{float snap=(float)tanh(swing*5);left=-1.4F+snap;right=-1.4F-snap;leg=.35F*snap;roll=.18F*snap;}
         case 5->{left=-1.95F;right=-1.4F;roll=.34F;lean=.23F;m.leftArm.yaw+=k*1.12F;m.rightArm.yaw+=k*1.15F;}
         case 6->{hop=3.6F*beat;leg=.41F*step;left=right=-2.68F*beat;spread=.9F*beat;}
         case 8->{left=-1.48F;right=-.45F;spread=1.4F;leg=.84F*step;hop=2*beat;roll=.24F*swing;}
         case 9->{left=-1.4F+swing;right=-1.4F+step;lean=.24F*beat;roll=.32F*swing;wave=.74F*(float)sin(phase*2);}
         case 10->{left=right=-2.89F;spread=.46F;leg=.48F;hop=3*beat;roll=.12F*step;m.body.yaw+=k*.66F*swing;}
         case 11->{left=-1.1F-.62F*max(0,swing);right=-1.1F-.62F*max(0,-swing);lean=.27F;roll=.16F*step;m.body.yaw+=.56F*swing*k;}
         case 12->{leg=1.06F*step;left=-.57F+swing;right=-.57F-swing;hop=2.7F*beat;}
         case 13->{spread=.75F;left=-.95F+step;right=-1.12F+swing;roll=.34F*step;leg=.45F*swing;hop=.55F*beat;}
         case 14->{leg=.6F*swing;left=.26F*step;right=-.26F*step;lean=-.23F;m.leftLeg.originZ+=k*2*step;m.rightLeg.originZ-=k*2*step;}
         case 15->{spread=1.25F+.67F*swing;lean=.36F;hop=1.83F*(1-step);leg=.24F*step;}
         case 16->{right=-2.57F;wave=.52F;left=-.14F;lean=.06F;m.rightArm.yaw+=k*.48F;}
         case 17->{left=right=-.95F;spread=.4F;leg=step*.5F;roll=.16F*step;m.body.yaw+=k*.84F*swing;m.leftLeg.roll+=.25F*swing*k;m.rightLeg.roll+=.25F*swing*k;}
         case 18->{float b=(float)sin(phase*4/3);left=-1.44F+.96F*b;right=-1.44F-.96F*b;leg=.56F*b;hop=1.44F*abs(b);spread=.51F;roll=.21F*b;wave=.23F*step;}
         case 7->{left=right=-1.64F+.14F*step;m.leftArm.yaw-=k*.42F;m.rightArm.yaw+=k*.42F;lean=.11F;}
      }
      if(move==0 && Config.get("emotestudio")){
         double music=phase*Config.setting("emotestudio","beat")/60.;
         float s=(float)sin(music);
         left=-.8F+s*Config.setting("emotestudio","arms")*.01F;right=-1.6F-left;
         leg=s*Config.setting("emotestudio","legs")*.01F;
         roll=(float)cos(music)*Config.setting("emotestudio","lean")*.01F;
         hop=abs(s)*Config.setting("emotestudio","jump")*.1F;
      }
      if(Config.get("dancemirror")){m.leftArm.roll-=wave;float swap=left;left=right;right=swap;roll=-roll;leg=-leg;
         float yaw=m.leftArm.yaw;m.leftArm.yaw=-m.rightArm.yaw;m.rightArm.yaw=-yaw;}else m.rightArm.roll+=wave;
      m.leftArm.pitch+=(left-m.leftArm.pitch)*k;m.rightArm.pitch+=(right-m.rightArm.pitch)*k;
      m.leftArm.roll-=spread*k;m.rightArm.roll+=spread*k;
      m.body.roll+=roll*k;m.body.pitch+=lean*k;
      m.head.roll+=roll*k*.72F;m.head.pitch+=(lean+.1F*swing)*k;
      m.leftLeg.pitch+=leg*k;m.rightLeg.pitch-=leg*k;
      m.head.originY-=hop*k;m.body.originY-=hop*k;
      m.leftArm.originY+=(roll*5-hop)*k;m.rightArm.originY-=k*(hop+roll*5);
      m.leftLeg.originY-=hop*k;m.rightLeg.originY-=hop*k;
   }
   static void hud(DrawContext g,MinecraftClient mc,int w,int h){
      if(move<0 || !Config.get("dancetimer"))return;
      double elapsed=age();
      String s=title(move)+"   ·   "+(int)max(0,ceil(duration-elapsed))+" с"+(queued>=0?"   →   "+names[queued]:"");
      int width=Ui.w(mc.textRenderer,s)+22,x=(w-width)/2,y=h-76;
      LiquidUI.surface(g,x,y,width,22,7,0xce151a31);
      Ui.draw(g,mc.textRenderer,s,x+11,y+6,-1,false);
      Ui.themeBand(g,x+5,y+18,(int)((width-10)*clamp(1-elapsed/duration,0,1)),2,1,Config.theme(),1);
   }
   static void effects(double x,double y,double z){
      if(move<0)return;
      double t=age(),p=t%1,a=t*PI*2;
      float fade=(float)clamp(min(t*5,(duration-t)*4),0,1);
      int primary=Config.uiAccent(),secondary=Config.uiAccent2();
      y+=.036;
      if(festive()){
         primary=0xff304c;secondary=0x5dfbb8;
         for(int i=0;i<Config.budget(54);i++){
            double q=i*2.4+t*.64,r=.83+rnd(i,32)*.81;
            double px=x+r*cos(q),pz=z+r*sin(q),h=3.3*(1-(rnd(i,11)+t*.39)%1);
            double size=.024+.038*rnd(i,6);
            int col=i%6==0?0xffd958:0xf4fbff;
            glow(px,y+h,pz,size*2,col,fade*.65F);
            for(int j=0;j<3;j++){
               double b=j*PI/3+t,dx=size*(rx*cos(b)+ux*sin(b)),dy=size*uy*sin(b),dz=size*(rz*cos(b)+uz*sin(b));
               line(px-dx,y+h-dy,pz-dz,px+dx,y+h+dy,pz+dz,.008,.008,col,fade,fade);
            }
         }
         for(int i=0;i<36;i++){
            double b=TAU*i/36+t*.45;
            glow(x+1.18*cos(b),y+.08+.055*sin(3*b+a),z+1.18*sin(b),.106,i%3==0?0xffdc83:i%3==1?primary:secondary,fade);
         }
      }
      if(Config.get("beatrings")){
         ring(x,y,z,.36+p*1.65,.055,primary,(1-(float)p)*fade);
         ring(x,y,z,.91+.05*cos(a*2),.032,secondary,.9F*fade);
      }
      if(Config.get("dancefloor"))for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++){
         if(i*i+j*j>12)continue;
         double u=x+i*.49,w=z+j*.49;
         int col=Ui.lerp(primary,secondary,(float)(.5+.5*sin(a+i+j)));
         float f=(float)(.28+.18*cos(i-j+a))*fade;
         quad(u-.23,y,w-.23,col,f,u-.23,y,w+.23,col,f,u+.23,y,w+.23,col,f,u+.23,y,w-.23,col,f);
      }
      for(int i=0;i<8;i++){
         double b=i*PI/4+t;
         int col=i%2==0?primary:secondary;
         if(Config.get("laserfan")){
            double k=2+sin(a+i)*1.2;
            line(x+cos(b),y,z+sin(b),x+cos(b)*k,y+3.4,z+sin(b)*k,.033,.12,col,.7F*fade,0);
         }
         if(Config.get("musicorbit")){
            double u=x+cos(b)*1.2,v=y+1.4+.45*sin(a+i),w=z+sin(b)*1.2;
            glow(u,v,w,.115,col,fade);
            line(u,v,w,u,v+.22,w,.028,.025,col,fade,fade);
            line(u,v+.22,w,u+.11,v+.17,w,.034,.022,col,fade,fade);
         }
         if(Config.get("starcrown")){
            double u=x+.48*cos(b),v=y+2.45+.08*sin(i+a),w=z+.48*sin(b);
            glow(u,v,w,.15,0xffcf64,fade);
            line(u,v-.12,w,u,v+.12,w,.018,.018,0xfff2a5,fade,fade);
         }
      }
      for(int i=0;i<Config.budget(60);i++){
         double b=i*2.4+t,life=(t*.66+rnd(i,1))%1;
         if(Config.get("danceconfetti")){
            double r=.45+1.55*rnd(i,4),u=x+r*cos(b),w=z+r*sin(b),v=y+life*9*(1-life);
            line(u,v,w,u+.09*cos(b*9),v+.08,w+.08*sin(b*9),.038,.027,Fx.hsv((float)rnd(i,8),.7F,1),fade,fade);
         }
         if(Config.get("spiraldance")){
            double ang=life*PI*4-a+i%2*PI;
            glow(x+.88*cos(ang),y+life*2.5,z+.88*sin(ang),.09,i%2==0?primary:secondary,fade*(float)sin(life*PI));
         }
         if(Config.get("heartburst")){
            double h=2*PI*i/Config.budget(60),r=.041+.004*sin(a);
            double u=16*pow(sin(h),3)*r,v=(13*cos(h)-5*cos(2*h)-2*cos(3*h)-cos(4*h))*r;
            glow(x+u*rx,y+3.06+v,z+u*rz,.092,0xff539b,fade);
         }
      }
   }
}
