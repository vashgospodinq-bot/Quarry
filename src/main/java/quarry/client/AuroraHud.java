package quarry.client;

import java.util.*;
import java.nio.file.Files;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.ItemEntity;
import net.minecraft.network.packet.s2c.play.ItemPickupAnimationS2CPacket;
import org.lwjgl.glfw.GLFW;
import quarry.client.mixin.BossBarAccessor;

public final class AuroraHud {
   public static void pop(net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket packet){
      var mc=MinecraftClient.getInstance();
      if(packet.getStatus()!=35 || mc.world==null || mc.player==null)return;
      var target=packet.getEntity(mc.world);
      Living22.totem(target);
      if(target==mc.player)Report.pops++;
      else if(target instanceof net.minecraft.entity.player.PlayerEntity player)Pvp.pop(player);
   }
   private static final Set<String> floating=Set.of("statistics","doll","pickup","damagehistory","mousehud","visualizer","comboanim");
   static boolean autoArrange(String id){return floating.contains(id);}
   private record Event(String text,long ends){}
   private static final Deque<Event> gains=new ArrayDeque<>(), losses=new ArrayDeque<>();
   static final String[] awards={"First kill","5 hit combo","Walk 1 km","Wear a pet","Studio photo","30 minutes","Full backpack","10 hit combo","10 kills","Second chance"};
   static int medals,ticks;
   static double distance;
   private static Object player,world;
   private static boolean held,loaded;
   private static float health,yaw,pitch,dx,dy;
   private static double x,z;
   private static final Smooth mouseX=new Smooth(),mouseY=new Smooth();

   static void award(int n){
      if((medals&(1<<n))!=0)return;
      medals|=1<<n;
      Hud.notice("Quarry  /  "+awards[n]);
      try{BetaSystem.write(Config.file().resolveSibling("quarry-awards.txt"),Integer.toString(medals));}
      catch(java.io.IOException e){Hud.notice("Cannot save achievements");}
   }
   static void tick(MinecraftClient mc){
      var p=mc.player;
      long handle=mc.getWindow().getHandle();
      boolean key=GLFW.glfwGetKey(handle,75)==1 && (GLFW.glfwGetKey(handle,341)==1 || GLFW.glfwGetKey(handle,345)==1);
      if(Config.get("spotlight") && key && !held && mc.currentScreen==null && p!=null)mc.setScreen(new AuroraScreen(null));
      held=key;
      if(!loaded){
         loaded=true;
         try{medals=Integer.parseInt(Files.readString(Config.file().resolveSibling("quarry-awards.txt")).trim())&1023;}
         catch(java.io.IOException|NumberFormatException ignored){}
      }
      boolean changed=world!=mc.world || player!=p;
      world=mc.world;player=p;
      if(changed){gains.clear();losses.clear();dx=dy=0;}
      if(p==null || mc.isPaused())return;
      ticks++;
      float hp=p.getHealth()+p.getAbsorptionAmount();
      if(!changed){
         double d=Math.hypot(p.getX()-x,p.getZ()-z);
         if(d<2 && p.isOnGround() && !p.hasVehicle())distance+=d;
         if(hp<health && Config.get("damagehistory"))add(losses,String.format(Locale.ROOT,"-%.1f HP",health-hp));
         dx=Math.clamp(net.minecraft.util.math.MathHelper.wrapDegrees(p.getYaw()-yaw),-12,12);
         dy=Math.clamp(p.getPitch()-pitch,-8,8);
      }
      x=p.getX();z=p.getZ();health=hp;yaw=p.getYaw();pitch=p.getPitch();
      if(Fx.kills>0)award(0);
      if(Combat.combo>=5)award(1);
      if(distance>=1000)award(2);
      if(!BetaSystem.safe && Config.setting("cosmetics","pet")>0)award(3);
      if(ticks>=36000)award(5);
   }
   public static void pickup(ItemPickupAnimationS2CPacket packet){
      var mc=MinecraftClient.getInstance();
      if(!mc.isOnThread() || mc.player==null || mc.world==null )return;
      if(packet.getCollectorEntityId()==mc.player.getId() && mc.world.getEntityById(packet.getEntityId()) instanceof ItemEntity item){
         Prismatic.pickup(item.getStack());
         if(Config.get("pickup"))add(gains,"+"+packet.getStackAmount()+"  "+item.getStack().getName().getString());
      }
   }
   private static void add(Deque<Event> queue,String text){
      if(queue.size()>=3)queue.removeLast();
      queue.addFirst(new Event(text,System.currentTimeMillis()+5000));
   }
   static void list(DrawContext g,String id,int x,int y,String title,int icon,int accent,String...rows){
      int h=22+13*rows.length;
      var font=MinecraftClient.getInstance().textRenderer;
      int color=Hud.tint(id,accent);
      Hud.widget(id,x,y,118,h,()->{
         Hud.card(x,y,118,h,9);
         Ui.symbol(g,icon,x+7,y+5,10,color);
         Ui.text(g,font,title,x+22,y+6,-1,1,true,false);
         for(int i=0;i<rows.length;i++){
            Ui.rrect(g,x+9,y+23+i*13,3,3,1,color);
            Ui.draw(g,font,Ui.trim(font,rows[i],92),x+17,y+21+i*13,Ui.lerp(color,-1,.72F),false);
         }
      });
   }
   private static void log(DrawContext g,String id,int x,int y,Deque<Event> q,String title,String sample,int color,int icon){
      long now=System.currentTimeMillis();
      q.removeIf(e->e.ends<now);
      if(!Config.get(id) || q.isEmpty() && !Hud.editing())return;
      list(g,id,x,y,title,icon,color,Hud.editing()?new String[]{sample,sample,sample}:q.stream().map(Event::text).toArray(String[]::new));
   }
   static void render(DrawContext g,MinecraftClient mc,int w,int h){
      Prismatic.render(g,mc,w,h);
      boolean edit=Hud.editing();
      int a=Config.uiAccent(),b=Config.uiAccent2();
      long now=System.currentTimeMillis();
      if(Config.get("statistics"))list(g,"statistics",7,h/2,"Session",2,a,Info.session()+"   /   "+(int)distance+" m",Combat.hits+" hits   "+Fx.kills+" kills");
      log(g,"pickup",w-125,h/2,gains,"Picked up","+2  Diamond",0xff74edd3,11);
      log(g,"damagehistory",w-125,h/2+65,losses,"Damage","-3.5 HP",0xffff859f,12);
      if(Config.get("doll")) Hud.armorDoll();
      if(Config.get("mousehud"))Hud.widget("mousehud",w/2+100,h-48,46,40,()->{
         int left=w/2+100,top=h-48,color=Hud.tint("mousehud",a);
         Hud.card(left,top,46,40,9);
         for(int i=0;i<2;i++)Ui.rrect(g,left+5+19*i,top+4,17,8,3,GLFW.glfwGetMouseButton(mc.getWindow().getHandle(),i)==1?color:0x42ffffff);
         Ui.rrect(g,left+6,top+24,34,1,0,0x38ffffff);
         Ui.rrect(g,left+22,top+15,1,19,0,0x38ffffff);
         Ui.rrect(g,left+20+Math.round(mouseX.to(dx,16)),top+22+Math.round(mouseY.to(dy,16)),5,5,2,color);
      });
      if(Config.get("visualizer") && (edit||Media.playing()))Hud.widget("visualizer",w/2-51,h-82,102,28,()->{
         Hud.card(w/2-51,h-82,102,28,9);
         for(int i=0;i<23;i++){
            double t=now*.006+i*.49;
            int size=3+(int)(16*Math.abs(Math.sin(t)*Math.cos(t*.43-i*.2)));
            Ui.rrect(g,w/2-45+4*i,h-68-size/2,3,size,1,Ui.lerp(Hud.tint("visualizer",a),b,i/22F));
         }
      });
      long age=now-Combat.hitMs();
      if(Config.get("comboanim") && (edit||Combat.combo>0 && age<1700))Hud.widget("comboanim",w/2+25,h/2-10,76,23,()->{
         int left=w/2+25,top=h/2-10,col=Hud.tint("comboanim",a);
         Hud.card(left,top,76,23,8);
         Ui.text(g,mc.textRenderer,"x"+(edit?5:Combat.combo),left+6,top+6,col,1.1F+.35F*Math.max(0,1-age/260F),true,false);
         Ui.draw(g,mc.textRenderer,"Combo",left+37,top+6,-1,false);
         Ui.rrect(g,left+6,top+18,edit?48:Math.max(1,(int)(64*(1-age/1700F))),2,1,col);
      });
      if(Config.get("bossplus") && mc.inGameHud.getBossBarHud() instanceof BossBarAccessor access){
         var bars=access.quarry$events().values().stream().limit(Math.max(1,h/78)).toList();
         int count=Math.max(edit?1:0,bars.size());
         if(count>0)Hud.widget("bossplus",w/2-95,3,190,count*23,()->{
            int col=Hud.tint("bossplus",a);
            for(int i=0;i<count;i++){
               var bar=bars.isEmpty()?null:bars.get(i);
               int left=w/2-95,top=3+i*23;
               float hp=bar==null?.72F:bar.getPercent();
               Hud.card(left,top,190,21,7);
               Ui.draw(g,mc.textRenderer,Ui.trim(mc.textRenderer,bar==null?"Ender Dragon":bar.getName().getString(),139),left+7,top+4,-1,false);
               Ui.draw(g,mc.textRenderer,Math.round(hp*100)+"%",left+155,top+4,col,false);
               Ui.rrect(g,left+7,top+15,176,3,1,0x40ffffff);
               if(hp>0)Ui.rrect(g,left+7,top+15,Math.round(176*hp),3,1,col);
            }
         });
      }
   }
}
