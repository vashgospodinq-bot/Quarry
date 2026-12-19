package quarry.client;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;

/** Cosmetic hints only. The public relay cannot authenticate a player or grant any permissions. */
public final class Presence {
   private static final String TOPIC="https://ntfy.sh/quarry-visuals-presence-7f3a9c";
   private static final Pattern NAME=Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
   private static final Path OPT_IN=Config.file().resolveSibling("quarry-outfit-share.txt");
   private static String consent=loadConsent(),me="",last="";
   private static long nextPost,nextPoll,lastPost,check;
   private static volatile boolean busy,failed;
   private static volatile int generation;
   record Seen(long at,Outfit outfit){}
   private static volatile Map<String,Seen> users=Map.of();

   private static String loadConsent(){
      try{return Files.readString(OPT_IN).strip();}catch(IOException ignored){return "";}
   }
   private static String nick(){
      var player=MinecraftClient.getInstance().player;
      return player==null?"":player.getName().getString().toLowerCase(Locale.ROOT);
   }
   static boolean sharing(){return !consent.isEmpty() && consent.equals(nick()) && !BetaSystem.safe;}
   static String status(){return !sharing()?"Sync off":failed?"Retrying":last.isEmpty()?"Sync...":"Sync on";}
   static void share(boolean on){
      String name=nick();
      if(on && (BetaSystem.safe || !NAME.matcher(name).matches())){Hud.notice("Sync unavailable");return;}
      try{
         if(on)BetaSystem.write(OPT_IN,name);
         else Files.deleteIfExists(OPT_IN);
         consent=on?name:"";
         reset();
      }catch(IOException e){Hud.notice("Cannot save sync settings");}
   }
   private static void reset(){
      generation++;
      me=last="";
      users=Map.of();
      nextPost=nextPoll=lastPost=check=0;
      failed=false;
   }
   static Outfit outfit(String name){
      Seen hit=users.get(name.toLowerCase(Locale.ROOT));
      return hit!=null && System.currentTimeMillis()-hit.at<210000?hit.outfit:Outfit.EMPTY;
   }
   public static boolean isUser(String name){
      if(name==null)return false;
      String key=name.toLowerCase(Locale.ROOT);
      Seen hit=users.get(key);
      return key.equals(me) || hit!=null && System.currentTimeMillis()-hit.at<420000;
   }
   public static void tick(MinecraftClient mc){
      if(mc.player==null || mc.world==null || (!Config.get("quarryusers") && !sharing())){
         if(!me.isEmpty())reset();
         return;
      }
      long now=System.currentTimeMillis();
      if(busy || now<check)return;
      String name=nick();
      if(!NAME.matcher(name).matches())return;
      if(!name.equals(me)){reset();me=name;}
      check=now+1000;
      boolean share=sharing();
      String payload=share?"Q2 "+name+" "+Outfit.local().encode():name;
      boolean post=now>=nextPost || (!payload.equals(last) && now-lastPost>=10000);
      boolean poll=now>=nextPoll;
      if(!poll && !post)return;
      if(post){lastPost=now;nextPost=now+(share?120000:300000);}
      if(poll)nextPoll=now+(share?20000:60000);
      busy=true;
      int token=generation;
      Thread worker=new Thread(()->{
         try{
            if(post && generation==token){
               var request=HttpRequest.newBuilder(URI.create(TOPIC)).timeout(Duration.ofSeconds(7))
                  .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
               if(HTTP.send(request,HttpResponse.BodyHandlers.discarding()).statusCode()!=200)throw new IOException();
               mc.execute(()->{if(token==generation)last=payload;});
            }
            if(poll && generation==token){
               Map<String,Seen> result=poll();
               mc.execute(()->{if(token==generation)users=result;});
            }
            if(token==generation)failed=false;
         }catch(IOException|InterruptedException ex){
            mc.execute(()->{
               if(token==generation){
                  failed=true;
                  long retry=System.currentTimeMillis()+60000;
                  nextPost=nextPoll=check=retry;
               }
            });
         }finally{busy=false;}
      },"quarry-presence");
      worker.setDaemon(true);
      worker.start();
   }
   static void accept(Map<String,Seen> found,String msg,long at,long now){
      if(msg.length()>120 || at<=now-420000 || at>now+15000)return;
      String[] parts=msg.split(" ",-1);
      boolean modern=parts.length==3 && parts[0].equals("Q2");
      if(!modern && parts.length!=1)return;
      String key=(modern?parts[1]:parts[0]).toLowerCase(Locale.ROOT);
      if(!NAME.matcher(key).matches())return;
      Outfit look=modern?Outfit.decode(parts[2]):Outfit.EMPTY;
      if(look==null)return;
      Seen old=found.get(key);
      if(old!=null && old.at>at || old==null && found.size()>=1024)return;
      found.put(key,new Seen(at,look));
   }
   private static Map<String,Seen> poll() throws IOException,InterruptedException {
      var request=HttpRequest.newBuilder(URI.create(TOPIC+"/json?poll=1&since=7m")).timeout(Duration.ofSeconds(8)).GET().build();
      var response=HTTP.send(request,HttpResponse.BodyHandlers.ofInputStream());
      Map<String,Seen> found=new HashMap<>();
      long now=System.currentTimeMillis();
      try(var stream=response.body()){
         if(response.statusCode()!=200)throw new IOException();
         byte[] data=stream.readNBytes(1048577);
         if(data.length>1048576)throw new IOException();
         for(String line:new String(data,StandardCharsets.UTF_8).split("\n")){
            if(line.length()>1024 || line.isBlank())continue;
            try{
               var entry=JsonParser.parseString(line).getAsJsonObject();
               if(entry.has("message") && entry.has("time"))
                  accept(found,entry.get("message").getAsString().strip(),Math.multiplyExact(entry.get("time").getAsLong(),1000L),now);
            }catch(RuntimeException ignored){ /* ignore malformed public events */ }
         }
      }
      return Map.copyOf(found);
   }
}
