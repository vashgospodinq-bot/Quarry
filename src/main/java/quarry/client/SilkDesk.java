package quarry.client;

import com.google.gson.JsonObject;
import java.util.*;

/** A preview is detached from the active configuration until explicit confirmation. */
final class SilkDesk {
   static final String[] scopes={"Всё","HUD","Палитра","Модули"};
   private static boolean geometry(String k){
      return k.startsWith("pos.")||k.startsWith("scale.")||k.startsWith("ink.");
   }
   static boolean accepts(String k,int scope){
      return switch(scope){
         case 0 -> true;
         case 1 -> geometry(k)||k.startsWith("hud_")||k.startsWith("s_hud_")||k.startsWith("s_hudscale.");
         case 2 -> k.equals("theme")||k.matches("custom(A|Mid|B)|gradient[0-5]|stop[0-6]|slot[0-2]_[0-6]");
         case 3 -> modules.contains(k);
         default -> false;
      };
   }
   private static final Set<String> modules=new HashSet<>();
   static {for(var f:Config.FEATURES)modules.add(f[1]);}
   static JsonObject blend(JsonObject current,JsonObject source,int scope){
      if(scope==0)return source.deepCopy();
      JsonObject result=current.deepCopy();
      if(scope==1)result.keySet().removeIf(SilkDesk::geometry);
      if(scope==2)result.keySet().removeIf(k->k.matches("stop[0-6]|slot[0-2]_[0-6]"));
      for(var e:source.entrySet())if(accepts(e.getKey(),scope))result.add(e.getKey(),e.getValue().deepCopy());
      return result;
   }
   static List<String> compare(JsonObject a,JsonObject b){
      List<String> rows=new ArrayList<>();
      Set<String> keys=new TreeSet<>(a.keySet());keys.addAll(b.keySet());
      for(var f:Config.FEATURES){
         String k=f[1];
         if(!keys.remove(k)||Objects.equals(a.get(k),b.get(k)))continue;
         rows.add((b.has(k)&&b.get(k).getAsBoolean()?"+  ":"−  ")+f[2]);
      }
      for(String k:keys)if(!Objects.equals(a.get(k),b.get(k)))rows.add(k+"   "+shortValue(a,k)+" → "+shortValue(b,k));
      return rows;
   }
   private static String shortValue(JsonObject data,String k){
      if(!data.has(k))return "—";
      var v=data.get(k);
      return v.isJsonPrimitive()&&(v.getAsJsonPrimitive().isNumber()||v.getAsJsonPrimitive().isBoolean())?v.getAsString():"…";
   }
   static List<String[]> find(String text){
      String q=text.strip().toLowerCase(Locale.ROOT);
      if(q.length()<2)return List.of();
      return Arrays.stream(Config.FEATURES).filter(f->f[2].toLowerCase(Locale.ROOT).contains(q)||f[1].contains(q))
         .sorted(Comparator.comparingInt(f->f[2].equalsIgnoreCase(q)?0:f[2].toLowerCase(Locale.ROOT).startsWith(q)?1:2))
         .limit(3).toList();
   }
}
