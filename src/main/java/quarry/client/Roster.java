package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;

/** All presence and cached faces are scoped to the current connection. */
final class Roster {
   private static final Map<String,Contact> entries=new HashMap<>();
   static final class Contact {
      String name;
      SkinTextures face;
      PlayerListEntry entry;
      long since,lastSeen;
      Contact(String key){name=Friends.display(key);}
      boolean online(){return entry!=null;}
      String ping(){return !online() || entry.getLatency()<0?"—":entry.getLatency()+" ms";}
      String mode(){
         if(!online() || entry.getGameMode()==null)return "—";
         return switch(entry.getGameMode()){
            case SURVIVAL->"Выживание";
            case CREATIVE->"Творчество";
            case ADVENTURE->"Приключение";
            case SPECTATOR->"Наблюдатель";
            default->"—";
         };
      }
      String activity(){
         if(lastSeen==0)return "Не встречался в этой сессии";
         long seconds=Math.max(0,(System.nanoTime()-(online()?since:lastSeen))/1_000_000_000L);
         String elapsed=seconds<60?seconds+" с":seconds/60+" мин";
         return online()?"В списке "+elapsed:"Был в списке "+elapsed+" назад";
      }
      String team(){
         return online() && entry.getScoreboardTeam()!=null?entry.getScoreboardTeam().getName():"—";
      }
   }
   static Contact get(String id){return entries.computeIfAbsent(id,Contact::new);}
   static void reset(){entries.clear();}
   static void update(MinecraftClient mc){
      var names=Friends.all();
      entries.keySet().retainAll(names);
      if(names.isEmpty() || mc.getNetworkHandler()==null)return;
      long now=System.nanoTime();
      for(var e:mc.getNetworkHandler().getPlayerList()){
         String name=e.getProfile().name(),key=name.toLowerCase(Locale.ROOT);
         if(!names.contains(key))continue;
         Contact c=get(key);
         if(!c.online()){
            if(c.since!=0 && Config.get("friendalerts") && !Config.get("streamer"))Hud.notice(name+"  ·  Онлайн");
            c.since=now;
         }
         c.name=name;c.entry=e;c.lastSeen=now;
         if(mc.currentScreen instanceof Hub)c.face=e.getSkinTextures();
      }
      for(String key:names){
         Contact c=get(key);
         if(c.lastSeen!=now){
            if(c.online() && Config.get("friendalerts") && !Config.get("streamer"))Hud.notice(c.name+"  ·  Офлайн");
            if(c.since==0)c.since=now;
            c.entry=null;
         }
      }
   }
}
