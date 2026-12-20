package quarry.client;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;

final class CollectionsIndex {
   static final String[] folders={"Все","PvP","PvE","FPS","Стиль"};
   static final Path path=Config.file().resolveSibling("quarry-collections.txt");
   private static final Map<String,Integer> index=new TreeMap<>();
   static {
      try{
         if(Files.exists(path))for(String row:Files.readAllLines(path)){
            String[] pair=row.split(" ");
            if(pair.length==2 && pair[1].matches("[1-4]"))index.put(pair[0],Integer.parseInt(pair[1]));
         }
      }catch(IOException e){Hud.notice("Ошибка чтения коллекций");}
   }
   static int get(String name){return index.getOrDefault(name,0);}
   static boolean pinned(String name){return get("@"+name)>0;}
   static void set(String name,int n)throws IOException{
      var next=new TreeMap<>(index);
      if(n==0)next.remove(name);else next.put(name,n);
      StringBuilder text=new StringBuilder();
      next.forEach((k,v)->text.append(k).append(" ").append(v).append("\n"));
      BetaSystem.write(path,text.toString());
      index.clear();index.putAll(next);
   }
}
