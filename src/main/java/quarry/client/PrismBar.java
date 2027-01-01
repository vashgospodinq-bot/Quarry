package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import static java.lang.Math.*;

public final class PrismBar {
   static final String[] STYLES={"Prism","Islands","Pulse","Minimal","Arcade"};
   private static final Smooth slide=new Smooth();
   private static Object owner;
   private static double cursor,velocity;
   private static long sample;
   private static float position(int target,int motion,boolean reset){
      long now=System.nanoTime();
      double dt=(now-sample)*1e-9;
      sample=now;
      if(reset||dt>.22||motion==0){
         cursor=target;velocity=0;slide.snap(target);
      }else if(motion!=3){
         velocity=0;cursor=slide.to(target,motion==1?21:36);
      }else{
         // Exact damped spring, independent of frame rate.
         double offset=cursor-target,b=(velocity+21*offset)/19;
         double f=exp(-21*dt),cosine=cos(19*dt),sine=sin(19*dt);
         cursor=target+f*(offset*cosine+b*sine);
         velocity=f*19*(b*cosine-offset*sine)-21*(cursor-target);
         slide.snap((float)cursor);
      }
      return (float)clamp(cursor,0.,8.);
   }
   private static int option(String key){return Config.setting("hotbarplus",key);}
   static boolean enabled(){return Config.get("hotbarplus");}

   // Decorate the four vanilla background sprites. Keep item and attack indicator passes intact.
   public static boolean decorate(DrawContext g,String path,int x,int y,int w,int h){
      if(!enabled())return false;
      var mc=MinecraftClient.getInstance();
      var p=mc.player;
      if(p==null||p.isSpectator()||mc.getCameraEntity()!=p)return false;
      int style=option("style");
      switch(path){
         case "hud/hotbar" -> {
            if(w!=182||h!=22)return false;
            int selected=p.getInventory().getSelectedSlot();
            float pos=position(selected,option("motion"),owner!=p||Config.setting("menustyle","motion")==3);
            owner=p;
            paint(g,x,y,style,pos,selected);
            for(int i=0;i<9;i++){
               var item=p.getInventory().getStack(i);
               if(!item.isDamageable())continue;
               float ratio=1-item.getDamage()/(float)item.getMaxDamage();
               int sx=x+4+i*20;
               Ui.fill(g,sx,y+20,sx+14,y+21,0xff241f31);
               Ui.fill(g,sx,y+20,sx+Math.round(14*ratio),y+21,Ui.lerp(0xffff5279,0xff6eeace,ratio));
            }
         }
         case "hud/hotbar_selection" -> {return true;}
         case "hud/hotbar_offhand_left","hud/hotbar_offhand_right" -> {
            int sx=path.endsWith("left")?x+3:x+w-25;
            LiquidUI.panel(g,sx,y+1,22,22,style==4?3:7,0xeb111423);
            Ui.ring(g,sx,y+1,22,22,6,0x91000000|(Config.uiAccent2()&0xffffff));
         }
         default -> {return false;}
      }
      return true;
   }
   static void paint(DrawContext g,int x,int y,int style,float pos,int selected){
      int a=Config.uiAccent(),b=Config.uiAccent2();
      int alpha=option("opacity")*255/100;
      int bg=alpha<<24|0x090c19;
      boolean still=Config.setting("menustyle","motion")==3||option("motion")==0;
      double phase=still?0:System.nanoTime()*2.8e-9;
      if(Look.id()==2&&style==0){
         Ui.rrect(g,x-1,y-1,184,24,8,alpha<<24|0x0d0e12);
         for(int i=0;i<9;i++){
            int sx=x+2+20*i;
            Ui.rrect(g,sx,y+2,18,18,5,0x16ffffff);
            if(Utility.locked(i))Ui.rrect(g,sx+13,y+2,4,4,2,0xffffc46a);
            if(option("keys")==1)Ui.text(g,MinecraftClient.getInstance().textRenderer,""+(i+1),sx,y+1,-1,.65f,false,false);
         }
         int cursor=x+1+round(pos*20);
         Ui.rrect(g,cursor,y+1,20,20,6,0x41eeeaff);
         Ui.ring(g,cursor,y+1,20,20,6,0xb9ffffff);
         return;
      }
      if(style==0||style==2){
         LiquidUI.panel(g,x,y,182,22,8,bg);
         Ui.rrect(g,x+1,y+1,180,20,7,(alpha/3<<24)|0x07081b);
      }else if(style==4){
         Ui.rrect(g,x,y,182,22,2,bg);
         Ui.ring(g,x,y,182,22,2,0x66ffffff);
      }
      for(int i=0;i<9;i++){
         int sx=x+1+20*i;
         int ink=Ui.lerp(a,b,i/8F);
         if(style==1)LiquidUI.panel(g,sx+1,y+1,18,20,5,bg);
         else if(style==3)Ui.rrect(g,sx+2,y+19,16,2,1,0x73ffffff);
         else if(i>0)Ui.fill(g,sx,y+5,sx+1,y+17,0x39ffffff);
         if(style==2){
            for(int j=0;j<4;j++){
               int bar=1+(int)(4*(.5+.5*sin(phase*2+i*1.5+j*.55)));
               Ui.fill(g,sx+j*5+1,y+21-bar,sx+j*5+4,y+21,0x80000000|(ink&0xffffff));
            }
         }
         if(Utility.locked(i))Ui.rrect(g,sx+14,y+2,4,4,2,0xffffc46a);
      }
      int px=x+1+round(pos*20);
      int ink=Ui.lerp(a,b,pos/8);
      int rad=style==4?2:6;
      if(style!=3){
         Ui.rrect(g,px,y+1,20,20,rad,0x80000000|(ink&0xffffff));
         Ui.ring(g,px,y+1,20,20,rad,Ui.lerp(ink,-1,.57F));
         Ui.rrect(g,px+4,y+1,12,1,0,-1);
      }
      Ui.rrect(g,px+2,y+19,16,3,1,ink);
      Ui.rrect(g,px+6,y+20,8,1,0,-1);
      if(option("keys")==1){
         for(int i=0;i<9;i++){
            int sx=x+1+20*i;
            Ui.rrect(g,sx+1,y+1,7,8,2,i==selected?ink:0xd0070911);
            Ui.text(g,MinecraftClient.getInstance().textRenderer,""+(i+1),sx+3,y+2,-1,.62F,true,false);
         }
      }
   }

   static void tick(MinecraftClient mc,KeyBinding binding){
      boolean pressed=false;
      while(binding.wasPressed())pressed=true;
      boolean valid=enabled()&&option("wheel")==1&&mc.isWindowFocused()&&mc.player!=null&&!mc.player.isDead()&&!mc.player.isSpectator();
      if(mc.currentScreen instanceof Dial d){
         if(!valid||mc.player!=d.player||GLFW.glfwGetKey(mc.getWindow().getHandle(),d.key)!=1){
            mc.setScreen(null);
            if(valid&&mc.player==d.player&&d.pick>=0)mc.player.getInventory().setSelectedSlot(d.pick);
         }
         return;
      }
      if(!valid||!pressed||mc.currentScreen!=null)return;
      int key=net.minecraft.client.util.InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey()).getCode();
      if(key>=32&&key<=GLFW.GLFW_KEY_LAST)mc.setScreen(new Dial(key,mc.player));
   }
   private static final class Dial extends Screen {
      final int key;
      final Object player;
      int pick=-1;
      final Smooth reveal=new Smooth();
      Dial(int key,Object p){super(Text.literal("Hotbar"));this.key=key;player=p;}
      @Override public boolean shouldPause(){return false;}
      @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
      @Override public void render(DrawContext g,int mx,int my,float dt){
         if(client.player==null)return;
         int x=width/2,y=height/2;
         double radius=min(102,min(width,height)*.34);
         int next=hypot(mx-x,my-y)<radius*.43?-1:floorMod((int)round(atan2(mx-x,y-my)*9/TAU),9);
         if(next!=pick&&next>=0)MenuAudio.play("tap");
         pick=next;
         double r=radius*(Config.setting("menustyle","motion")==3?1:.74+.26*reveal.to(1,22));
         g.fillGradient(0,0,width,height,0x54090b19,0xa0090c17);
         for(int i=0;i<9;i++){
            double angle=TAU*i/9;
            int u=x+(int)round(r*sin(angle)),v=y-(int)round(r*cos(angle));
            boolean hot=pick==i;
            int w=hot?36:30;
            LiquidUI.panel(g,u-w/2,v-w/2,w,w,10,hot?Config.uiAccent():0xed121528);
            Ui.ring(g,u-w/2,v-w/2,w,w,10,hot?-1:0x42ffffff);
            var item=client.player.getInventory().getStack(i);
            g.drawItem(item,u-8,v-8);
            g.drawStackOverlay(textRenderer,item,u-8,v-8);
            Ui.text(g,textRenderer,""+(i+1),u-12,v-12,-1,.7F,true,false);
         }
         String label="Отмена";
         if(pick>=0){
            var stack=client.player.getInventory().getStack(pick);
            label=stack.isEmpty()?"Слот "+(pick+1):stack.getName().getString();
         }
         label=Ui.trim(textRenderer,label,(int)radius);
         int w=Ui.w(textRenderer,label);
         Ui.rrect(g,x-w/2-6,y-10,w+12,20,7,0xe5070a17);
         Ui.draw(g,textRenderer,label,x-w/2,y-4,-1,false);
      }
   }
}
