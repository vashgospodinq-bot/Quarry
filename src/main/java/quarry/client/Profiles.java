package quarry.client;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Local intent matcher. Always returns a draft, never writes the config. */
final class Profiles {
   static final String[] prompts={"Оптимизация","PvP","PvE","Комфорт"};
   private static final String[] words={"оптим|слаб|фпс|fps|производ|лаг|потян|бюджет","pvp|пвп|дуэл|(?<![а-я])бой|битв|соревн|комбо|арен","pve|пве|выжив|ферм|моб|шахт|(?<![а-я])строй|приключ","комфор|comfort|спокой|красив|уют|расслаб|чил|атмосфер"};
   private static final String[] options={
      "optimize hud_fps hud_ping hud_armor hud_warn toolsaver",
      "adaptivehud smartnotice fightsummary hud_fps hud_ping hud_armor hud_warn hud_target hud_cooldowns hud_keys hud_effects hud_combo hud_cps hud_reach pvpsafe hitmarker pvppace pvpwindow pvpbest pvpburst pvpsupply pvpshield pvpguard pvpfriend",
      "hud_armor hud_coords hud_effects hud_items hud_warn toolsaver invfull invsearch itemcounter compassplus waypoints shulkerpeek",
      "hud_clock hud_coords hud_armor liquidui saturation meadowwind silksky glasswater sunpaths morningdew toolsaver invsearch shulkerpeek"
   };
   static final Set<String> heavy=Set.of("nebula","auroraarmor","impactlens","torchlight","glintfx","snowphysics","softshadows","mistbanks","blackholesky","shootingstars","oceandepth","sunflare","rain","prismforge","crystalweapons","galaxyhand","liquidglass","saturation","skyfx","silksky","glasswater","polarveil","dustlane","cloudshade","hud_minimap","waterlace","meadowwind","canopywind","wildflowers","leafdrift","leaflight","morningdew","moonplankton","sunpaths","horizonfire","weaponglow");
   static JsonObject plan(String request){
      String q=request.toLowerCase(Locale.ROOT).replace("ё","е").replace("пвп","pvp").replace("пве","pve");
      var chosen=new HashSet<String>();
      boolean light=false;
      for(int i=0;i<words.length;i++)if(q.matches(".*("+words[i]+").*")){
         if(i==0)light=true;
         Collections.addAll(chosen,options[i].split(" "));
      }
      if(chosen.isEmpty())throw new IllegalArgumentException("Попробуй «ПвП для слабого ПК» или «Комфорт без дождя»");
      JsonObject next=Config.snapshot();
      var managed=new HashSet<>(heavy);
      for(String opt:options)Collections.addAll(managed,opt.split(" "));
      for(String[] f:Config.FEATURES){
         String id=f[1];
         if(managed.contains(id))next.addProperty(id,chosen.contains(id)&&!(light&&heavy.contains(id)));
         if(light && !chosen.contains(id) && f[0].equals("New") && !id.equals("statistics") && !id.equals("doll"))next.addProperty(id,false);
         if(!f[0].equals("Helper") && q.contains(f[2].toLowerCase(Locale.ROOT)) && f[2].length()>3)
            next.addProperty(id,!q.contains("без "+f[2].toLowerCase(Locale.ROOT)));
      }
      for(String pair:List.of("дожд:rain","брон:hud_armor","координ:hud_coords","листв:canopywind","насыщ:saturation","пинг:hud_ping","облак:silksky","трав:meadowwind")){
         String[] a=pair.split(":");
         int at=q.lastIndexOf(a[0]);
         if(at>=0)next.addProperty(a[1],!q.substring(0,at).matches(".*(без|убери|отключи|не надо) +"));
      }
      if(q.contains("фиолет"))next.addProperty("theme",6);
      if(q.lastIndexOf("розов")>q.lastIndexOf("фиолет"))next.addProperty("theme",4);
      if(q.contains("без шейдер"))for(String id:heavy)next.addProperty(id,false);
      if(next.get("saturation").getAsBoolean())next.addProperty("s_saturation.amount",115);
      return next;
   }
   static List<String> diff(JsonObject next){
      var now=Config.snapshot();var list=new ArrayList<String>();
      for(String[] f:Config.FEATURES)if(next.has(f[1]) && !Objects.equals(now.get(f[1]),next.get(f[1])))list.add((next.get(f[1]).getAsBoolean()?"+  ":"−  ")+f[2]);
      for(var e:next.entrySet())if(!Objects.equals(now.get(e.getKey()),e.getValue())&&!e.getValue().isJsonObject()&&!e.getValue().getAsJsonPrimitive().isBoolean())list.add(e.getKey()+"   "+e.getValue());
      for(String k:now.keySet())if(widgetKey(k) && !next.has(k))list.add("−  "+k);
      return list;
   }
   private static boolean local(String id){
      if(Set.of("playerutils","autoheal","autofix","autocommand","keycommand","corddropper","commandmarkers").contains(id))return true;
      return Set.of("replay","director","qmemories","party","quickwheel","streamer","smartprofiles","quickbind","alts","friends","quarryusers","worldlyrics","hud_media","configs","chatcopy","chatsearch","rejoin","translate","chestsort","invsort","invprofiles","photoedit","wordfilter","gallery","autoswap").contains(id);
   }
   private static boolean allowed(String k){
      if(k.equals("s_hud_watermark.music"))return false;
      if(k.startsWith("s_") && k.contains("."))return !local(k.substring(2,k.indexOf('.'))) && !k.contains("sync") && !k.contains("relay");
      return !local(k) && !k.startsWith("outfit") && !k.startsWith("fav.");
   }
   private static boolean paletteKey(String key){return key.matches("(stop|slot[0-2]_)[0-6]");}
   private static boolean widgetKey(String k){
      return k.matches("(pos[.][a-zA-Z0-9_-]{1,48}[.][xy]|scale[.][a-zA-Z0-9_-]{1,48}|ink[.]((motion|style|shape|alpha|group)[.])?[a-zA-Z0-9_-]{1,48})");
   }
   static String exportCode() throws IOException{
      return exportCode(Config.snapshot());
   }
   static String exportCode(JsonObject saved)throws IOException{
      var data=saved.deepCopy();
      var known=Config.snapshot();
      data.entrySet().removeIf(e->!allowed(e.getKey()) || !e.getValue().isJsonPrimitive()
         || !(e.getValue().getAsJsonPrimitive().isNumber() || e.getValue().getAsJsonPrimitive().isBoolean())
         || !(known.has(e.getKey()) || paletteKey(e.getKey()) || widgetKey(e.getKey())));
      data.addProperty("completeLayout",true);
      var bytes=new ByteArrayOutputStream();
      try(var zip=new GZIPOutputStream(bytes)){zip.write(data.toString().getBytes(StandardCharsets.UTF_8));}
      return "QV7-"+Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
   }
   static JsonObject readCode(String code) throws IOException{
      if(code.length()>65536 || !code.startsWith("QV7-"))throw new IOException();
      byte[] raw;
      try(var zip=new GZIPInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(code.substring(4))))){raw=zip.readNBytes(131073);}
      if(raw.length>131072)throw new IOException();
      var data=JsonParser.parseString(new String(raw,StandardCharsets.UTF_8)).getAsJsonObject();
      if(!data.has("theme") || !data.has("hud_armor"))throw new IOException();
      var next=Config.snapshot();
      if(data.has("customA"))next.entrySet().removeIf(e->paletteKey(e.getKey()));
      if(data.has("completeLayout") && data.get("completeLayout").getAsBoolean())
         next.entrySet().removeIf(e->widgetKey(e.getKey()));
      for(var e:data.entrySet()){
         String k=e.getKey();var v=e.getValue();
         if(!allowed(k) || !v.isJsonPrimitive())continue;
         if(k.equals("theme") && (v.getAsInt()<0 || v.getAsInt()>Config.CUSTOM))throw new IOException();
         if(k.startsWith("s_collectionfx.") && CollectionFX.ids[0].length==1)continue;
         if(k.startsWith("s_") && next.has(k)){
            int dot=k.indexOf('.');
            var settings=Config.SETTINGS.get(k.substring(2,dot));
            for(var option:settings)if(option.key().equals(k.substring(dot+1))){
               int n=v.getAsBigDecimal().intValueExact();
               if(option.choices()!=null?(n<0 || n>=option.choices().length):(n<option.min() || n>option.max()))throw new IOException();
            }
         }
         if(paletteKey(k)&&v.getAsJsonPrimitive().isNumber()){
            next.addProperty(k,v.getAsBigDecimal().intValueExact());
         }else if(widgetKey(k) && k.startsWith("ink.")){
            int value=v.getAsBigDecimal().intValueExact();
            if(value<0 || value>6)throw new IOException();
            next.addProperty(k,value);
         }else if(widgetKey(k)){
            double n=v.getAsDouble();
            if(!Double.isFinite(n)||Math.abs(n)>16384 || k.startsWith("scale.") && (n<.25||n>4))throw new IOException();
            next.addProperty(k,n);
         }else if(next.has(k)){
            var old=next.getAsJsonPrimitive(k);
            if(old.isBoolean() && v.getAsJsonPrimitive().isBoolean())next.addProperty(k,v.getAsBoolean());
            else if(old.isNumber() && v.getAsJsonPrimitive().isNumber())next.addProperty(k,v.getAsBigDecimal().intValueExact());
            else throw new IOException();
         }
      }
      return next;
   }
}
