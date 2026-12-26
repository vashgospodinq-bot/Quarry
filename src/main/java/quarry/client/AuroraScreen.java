package quarry.client;

import java.util.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.text.Text;

final class AuroraScreen extends Screen {
   static boolean requestPhoto;
   static void tickPhoto(net.minecraft.client.MinecraftClient mc){
      if(!requestPhoto)return;
      requestPhoto=false;
      if(mc.player!=null)mc.setScreen(new Photo(null));
   }
   private final Screen parent;
   private record Action(String name,int icon,String id,Runnable run){
      Action(String name,int icon,Runnable run){this(name,icon,null,run);}
   }
   private final List<Action> actions=new ArrayList<>();
   private String query="";
   private int selected,first;
   private boolean profile;

   AuroraScreen(Screen parent){
      super(Text.literal("Quarry  /  Commands"));
      this.parent=parent;
      actions.add(new Action("Quarry Assist",22,()->client.setScreen(new Hub(this,0))));
      actions.add(new Action("Quarry Profile",22,()->client.setScreen(new Hub(this,5))));
      actions.add(new Action("Configs / Share",20,()->client.setScreen(new Hub(this,1))));
      actions.add(new Action("Friends / Messages",30,()->client.setScreen(new Hub(this,2))));
      actions.add(new Action("Chat History",20,()->client.setScreen(new Hub(this,3))));
      actions.add(new Action("Screenshot Gallery",29,()->client.setScreen(new Hub(this,4))));
      actions.add(new Action("Profile   /   Achievements",22,()->profile=true));
      actions.add(new Action("HUD Designer",18,()->client.setScreen(new StudioScreen(this,true))));
      actions.add(new Action("Theme Creator",33,()->client.setScreen(new PaletteScreen(this))));
      actions.add(new Action("Screenshot Studio",29,()->client.setScreen(new Photo(this))));
      for(String[] f:Config.FEATURES)if(!f[1].equals("configs")){
         actions.add(new Action(f[2],20,f[1],()->Config.toggle(f[1])));}
   }
   @Override public boolean shouldPause(){return false;}
   @Override public void renderBackground(DrawContext g,int x,int y,float d){}
   @Override public void close(){if(profile)profile=false;else client.setScreen(parent);}
   private List<Action> results(){
      return actions.stream().filter(a->a.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
   }
   private void move(int n){
      selected=Math.clamp(n,0,Math.max(0,results().size()-1));
      first=Math.clamp(first,Math.max(0,selected-5),selected);
   }
   @Override public void render(DrawContext g,int mx,int my,float d){
      int x=width/2-143,y=height/2-99,a=Config.uiAccent();
      g.fill(0,0,width,height,0x78060b19);
      LiquidUI.panel(g,x,y,286,198,17,0xf012192b);
      Ui.ring(g,x,y,286,198,17,0x54c9dfff);
      Ui.symbol(g,15,x+260,y+13,11,-1);
      if(profile && client.player!=null){
         PlayerSkinDrawer.draw(g,client.player.getSkin(),x+14,y+12,32);
         Ui.text(g,textRenderer,Config.get("streamer")?"Player":client.player.getName().getString(),x+57,y+14,-1,1.1F,true,false);
         Ui.draw(g,textRenderer,Info.session()+"   /   "+Fx.kills+" kills   /   "+(int)AuroraHud.distance+" m",x+57,y+31,0xffcedefc,false);
         Ui.draw(g,textRenderer,"Achievements     "+Integer.bitCount(AuroraHud.medals)+" / 6",x+15,y+56,a,false);
         for(int i=0;i<6;i++){
            boolean on=(AuroraHud.medals&(1<<i))!=0;
            int ty=y+75+i*19;
            Ui.symbol(g,on?14:22,x+18,ty,10,on?a:0xff768198);
            Ui.draw(g,textRenderer,AuroraHud.awards[i],x+38,ty+1,on?-1:0xffadb6ca,false);
         }
         return;
      }
      Ui.symbol(g,13,x+15,y+13,11,a);
      Ui.draw(g,textRenderer,query.isEmpty()?"Search Quarry...":query+"_",x+35,y+15,-1,false);
      var rows=results();
      if(rows.isEmpty())Ui.draw(g,textRenderer,"No matches",x+17,y+46,0xffadb6ca,false);
      for(int i=first;i<Math.min(rows.size(),first+6);i++){
         Action row=rows.get(i);
         int top=y+35+(i-first)*23;
         boolean hover=mx>=x+9&&mx<x+277&&my>=top&&my<top+22;
         LiquidUI.surface(g,x+9,top,268,21,7,i==selected?0x55000000|(a&0xffffff):hover?0x30ffffff:0x11000000);
         Ui.symbol(g,row.icon,x+17,top+5,11,a);
         Ui.draw(g,textRenderer,row.name,x+36,top+7,-1,false);
         if(row.id==null)Ui.symbol(g,17,x+254,top+5,10,-1);
         else {
            boolean on=Config.get(row.id);
            Ui.draw(g,textRenderer,on?"ON":"OFF",x+244,top+7,on?0xff84ffda:0xffadbbcd,false);
         }
      }
      Ui.draw(g,textRenderer,"Enter   Select       /       Esc   Back",x+17,y+180,0xffb5c2dd,false);
   }
   @Override public boolean mouseScrolled(double x,double y,double h,double v){move(selected-(int)Math.signum(v));return true;}
   @Override public boolean mouseClicked(Click c,boolean twice){
      double x=c.x()-width/2+143,y=c.y()-height/2+99;
      if(x>249&&y<31){close();return true;}
      if(!profile&&x>=9&&x<277&&y>=35&&y<173){
         int n=first+(int)((y-35)/23);
         var rows=results();
         if(n<rows.size()){move(n);rows.get(n).run.run();}
      }
      return true;
   }
   @Override public boolean charTyped(CharInput c){
      if(!profile && query.length()<26 && !Character.isISOControl(c.codepoint())){query+=Character.toString(c.codepoint());move(0);}
      return true;
   }
   @Override public boolean keyPressed(KeyInput k){
      if(k.key()==256){close();return true;}
      if(profile)return true;
      switch(k.key()){
         case 265 -> move(selected-1);
         case 264 -> move(selected+1);
         case 259 -> {if(!query.isEmpty())query=query.substring(0,query.offsetByCodePoints(query.length(),-1));move(0);}
         case 257,335 -> {var rows=results();if(!rows.isEmpty())rows.get(selected).run.run();}
      }
      return true;
   }

   private static final class Photo extends Screen {
      private final Screen parent;
      private final String[] names={"Clean","Sunset","Glacier","Cinema"};
      private boolean hidden,ready,grid=true;
      private int mode,capture;
      Photo(Screen parent){super(Text.literal("Screenshot Studio"));this.parent=parent;}
      @Override protected void init(){if(!ready){hidden=client.options.hudHidden;ready=true;QuarryClient.photoFov=client.options.getFov().getValue();}
         client.options.hudHidden=true;}
      @Override public void removed(){client.options.hudHidden=hidden;QuarryClient.photoFov=0;}
      @Override public void close(){client.setScreen(parent);}
      @Override public boolean shouldPause(){return false;}
      @Override public void renderBackground(DrawContext g,int x,int y,float d){}
      @Override public void render(DrawContext g,int x,int y,float d){
         if(mode==1)g.fillGradient(0,0,width,height,0x55ef6183,0x42ffbb46);
         if(mode==2)g.fillGradient(0,0,width,height,0x494886ff,0x3323ffd8);
         if(mode==3){
            g.fillGradient(0,0,width,height,0x34135863,0x30fe8d35);
            g.fill(0,0,width,height/10,0xff000000);g.fill(0,height-height/10,width,height,0xff000000);
         }
         if(capture>0){
            if(--capture==0)ScreenshotRecorder.saveScreenshot(client.runDirectory,client.getFramebuffer(),msg->client.execute(()->{
               client.inGameHud.getChatHud().addMessage(msg);
               if(msg.getContent() instanceof net.minecraft.text.TranslatableTextContent t && t.getKey().equals("screenshot.success"))AuroraHud.award(4);
            }));
            return;
         }
         if(grid)for(int i=1;i<=2;i++){
            g.fill(width*i/3,0,width*i/3+1,height,0x58ffffff);
            g.fill(0,height*i/3,width,height*i/3+1,0x58ffffff);
         }
         Ui.draw(g,textRenderer,"G · Сетка    ↑ ↓ · FOV "+QuarryClient.photoFov+"°",width/2-60,height-49,-1,false);
         LiquidUI.panel(g,width/2-135,height-35,270,24,10,0xed101425);
         Ui.draw(g,textRenderer,"<   "+names[mode]+"   >       Enter   Capture       Esc   Back",width/2-125,height-27,-1,false);
      }
      @Override public boolean keyPressed(KeyInput k){
         switch(k.key()){
            case 256 -> close();
            case 257,335 -> capture=3;
            case 71 -> grid=!grid;
            case 264,265 -> QuarryClient.photoFov=Math.clamp(QuarryClient.photoFov+(k.key()==264?-3:3),30,110);
            case 262,263 -> mode=(mode+(k.key()==262?1:3))%4;
         }
         return true;
      }
   }
}
