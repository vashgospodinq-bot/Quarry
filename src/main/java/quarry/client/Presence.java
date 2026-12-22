package quarry.client;

import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;

/** Public, unauthenticated display hints. No access rights or commands depend on these messages. */
public final class Presence {
   private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
   private static final Map<String,Seen> users=new ConcurrentHashMap<>();
   private static final Map<String,String> ids=new HashMap<>();
   private static volatile String topic="";
   private static volatile long received;
   private static volatile boolean failed;
   private static long refresh,post,allowed,day;
   private static String last="",me="";
   private static volatile Thread reader;
   private static boolean sending;
   record Seen(long at,Outfit outfit,int move,long started,int pattern){}
   static int pattern(String name){var hit=find(name);return hit==null?-1:hit.pattern;}
   static String status(){return topic.isEmpty()?"Local":failed?"Retrying":received==0?"Sync…":"Sync · ON";}
   private static String token(UUID id,long epoch){
      return UUID.nameUUIDFromBytes(("quarry-13/"+epoch+"/"+id).getBytes(StandardCharsets.UTF_8)).toString().replace("-","");
   }
   private static Seen find(String name){
      String key=ids.get(name.toLowerCase(Locale.ROOT));
      var hit=key==null?null:users.get(key);
      return hit!=null && System.currentTimeMillis()-hit.at<210000?hit:null;
   }
   static Outfit outfit(String name){var hit=find(name);return hit==null?Outfit.EMPTY:hit.outfit;}
   static Seen dance(String name){var hit=find(name);return hit!=null&&hit.move>=0?hit:null;}
   public static boolean isUser(String name){return name!=null && (me.equalsIgnoreCase(name)||find(name)!=null);}
   private static void reset(){
      topic="";me=last="";received=refresh=post=allowed=0;failed=false;
      if(reader!=null)reader.interrupt();
      reader=null;ids.clear();users.clear();
   }
   public static void tick(MinecraftClient mc){
      var server=mc.getCurrentServerEntry();
      if(mc.player==null || mc.world==null || server==null || BetaSystem.safe){
         if(!topic.isEmpty())reset();
         return;
      }
      long now=System.currentTimeMillis(),epoch=now/86400000L;
      if(now>=refresh || day!=epoch){
         String room="https://ntfy.sh/quarry-v13-"+token(UUID.nameUUIDFromBytes(server.address.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)),epoch);
         if(!room.equals(topic)){
            if(topic.isEmpty())Hud.notice("Sync · образ и эмоции через ntfy.sh");
            reset();day=epoch;topic=room;
            reader=new Thread(()->listen(room),"quarry-outfits");
            reader.setDaemon(true);reader.start();
         }
         refresh=now+2000;
         ids.clear();me=mc.player.getName().getString();
         for(var p:mc.world.getPlayers())ids.put(p.getName().getString().toLowerCase(Locale.ROOT),token(p.getUuid(),day));
         if(mc.getNetworkHandler()!=null)for(var e:mc.getNetworkHandler().getPlayerList()){
            var profile=e.getProfile();
            ids.putIfAbsent(profile.name().toLowerCase(Locale.ROOT),token(profile.id(),day));
         }
         users.entrySet().removeIf(e->now-e.getValue().at>210000);
      }
      if(sending||now<allowed)return;
      allowed=now+500;
      String payload=token(mc.player.getUuid(),day)+" "+Outfit.local().encode()+" "+Stage.signal()+" "+(Config.get("capedesign")?Config.setting("capedesign","pattern"):-1);
      if(payload.equals(last)&&now<post)return;
      String room=topic;
      sending=true;
      var request=HttpRequest.newBuilder(URI.create(room)).timeout(Duration.ofSeconds(7))
         .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
      HTTP.sendAsync(request,HttpResponse.BodyHandlers.discarding()).whenComplete((response,error)->mc.execute(()->{
         sending=false;
         if(!room.equals(topic))return;
         failed=error!=null||response.statusCode()!=200;
         if(failed)allowed=System.currentTimeMillis()+60000;
         else{last=payload;post=System.currentTimeMillis()+120000;}
      }));
   }
   private static void listen(String room){
      while(Thread.currentThread()==reader && room.equals(topic)){
         try{
            var request=HttpRequest.newBuilder(URI.create(room+"/json?since=3m")).timeout(Duration.ofSeconds(15)).GET().build();
            var response=HTTP.send(request,HttpResponse.BodyHandlers.ofLines());
            try(var lines=response.body()){
               if(response.statusCode()!=200)throw new java.io.IOException();
               var it=lines.iterator();
               while(it.hasNext()){
                  String line=it.next();
                  if(Thread.currentThread()!=reader||!room.equals(topic))return;
                  received=System.currentTimeMillis();
                  if(line.length()>1024)continue;
                  try{
                     var event=JsonParser.parseString(line).getAsJsonObject();
                     if(event.has("message"))accept(event.get("message").getAsString(),event.get("time").getAsLong()*1000,received);
                  }catch(RuntimeException ignored){}
               }
            }
         }catch(InterruptedException stop){return;}
         catch(java.io.IOException|RuntimeException ignored){}
         if(Thread.currentThread()!=reader)return;
         received=0;
         try{Thread.sleep(15000);}catch(InterruptedException stop){return;}
      }
   }
   static void accept(String msg,long at,long now){
      accept(users,msg,at,now);
   }
   static void accept(Map<String,Seen> users,String msg,long at,long now){
      if(msg.length()>170 || at<=now-210000 || at>now+10000)return;
      String[] a=msg.split(" ",-1);
      if((a.length!=4&&a.length!=5) || !a[0].matches("[a-f0-9]{32}"))return;
      Outfit look=Outfit.decode(a[1]);
      if(look==null || users.size()>=1024&&!users.containsKey(a[0]))return;
      try{
         int move=Integer.parseInt(a[2]);long started=Long.parseLong(a[3]);
         int pattern=a.length==5?Integer.parseInt(a[4]):-1;
         if(pattern< -1||pattern>3)return;
         if(move< -1||move>18||started>now+3000||started<0)return;
         users.compute(a[0],(id,old)->old!=null&&old.at>at?old:new Seen(at,look,move,started,pattern));
      }catch(NumberFormatException ignored){}
   }
}
