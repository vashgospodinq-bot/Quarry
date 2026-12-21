package quarry.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** UI state is local to this installation, independent of shareable mod presets. */
final class MenuMemory {
   private static final Path FILE=Config.file().resolveSibling("quarry_menu.json");
   private static final Map<String,Integer> rows=new LinkedHashMap<>();
   private static final Map<String,Integer> searches=new LinkedHashMap<>();
   static int tab,shelf,category=1;
   static boolean themes,stars,active,home=true;
   static String query="";
   static {
      try {
         if(Files.exists(FILE) && Files.size(FILE)<65536){
            JsonObject o=JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if(o.has("home"))home=o.get("home").getAsBoolean();
            tab=Math.clamp(o.get("tab").getAsInt(),0,4);
            if(o.has("shelf"))shelf=Math.clamp(o.get("shelf").getAsInt(),0,ShaderShelf.LABELS.length-1);
            category=Math.clamp(o.get("category").getAsInt(),0,8);
            themes=o.get("themes").getAsBoolean();
            stars=o.get("stars").getAsBoolean();
            active=o.get("active").getAsBoolean();
            for(var e:o.getAsJsonObject("rows").entrySet()){
               if(rows.size()>=512)break;
               rows.put(e.getKey(),Math.clamp(e.getValue().getAsInt(),0,1024));
            }
         }
      } catch(Exception bad){org.slf4j.LoggerFactory.getLogger("Quarry").warn("Ignoring invalid menu history",bad);}
   }
   private static Map<String,Integer> store(String key){return key.startsWith("?")?searches:rows;}
   static int get(String key){return store(key).getOrDefault(key,0);}
   static void put(String key,int row){
      if(key.isEmpty())return;
      if(row<=0)store(key).remove(key);else store(key).put(key,row);
      if(searches.size()>48)searches.remove(searches.keySet().iterator().next());
   }
   static void save(){
      JsonObject o=new JsonObject(),list=new JsonObject();
      o.addProperty("home",home);o.addProperty("tab",tab);o.addProperty("shelf",shelf);
      o.addProperty("category",category);
      o.addProperty("themes",themes);
      o.addProperty("stars",stars);
      o.addProperty("active",active);
      rows.forEach((key,value)->list.addProperty(key,value));
      o.add("rows",list);
      try {BetaSystem.write(FILE,o.toString());}
      catch(java.io.IOException e){org.slf4j.LoggerFactory.getLogger("Quarry").warn("Menu history not saved",e);}
   }
}
