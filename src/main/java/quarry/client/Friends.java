package quarry.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.CLIENT)
public class Friends {
   private static final Set<String> SET = new TreeSet<>();
   private static final java.util.Map<String,String> spelling=new java.util.HashMap<>();
   static String display(String id){return spelling.getOrDefault(id,id);}
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("quarry_friends.txt");

   public static void init() {
      try {
         if (Files.exists(FILE)) {
            for (String l : Files.readAllLines(FILE)) {
               if (!l.isBlank()) {
                  String key=l.trim().toLowerCase(Locale.ROOT);SET.add(key);spelling.put(key,l.trim());
               }
            }
         }
      } catch (Exception var2) {
      }

      FriendBook.load();
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hit) -> {
         if (world.isClient() && Config.get("pvpsafe") && entity instanceof PlayerEntity p && is(p.getName().getString())) {
            return ActionResult.FAIL;
         }

         return ActionResult.PASS;
      });
   }

   public static boolean is(String name) {
      return name != null && Config.get("friends") && SET.contains(name.toLowerCase(Locale.ROOT));
   }

   public static boolean add(String name) {
      if(name==null || !name.matches("[A-Za-z0-9_]{1,16}"))return false;
      String key=name.toLowerCase(Locale.ROOT);
      if(SET.contains(key))return false;
      try{
         merge(java.util.Map.of(key,name));
         FriendBook.update(key,new FriendBook.Detail("",System.currentTimeMillis()));
      }catch(java.io.IOException ex){Hud.notice("Ошибка записи друзей");}
      return SET.contains(key);
   }

   static void merge(java.util.Map<String,String> additions)throws java.io.IOException{
      var next=new java.util.TreeMap<>(spelling);
      additions.forEach(next::putIfAbsent);
      if(next.size()>4096)throw new java.io.IOException();
      BetaSystem.write(FILE,String.join("\n",next.values()));
      spelling.putAll(next);SET.addAll(next.keySet());
   }
   public static boolean remove(String name) {
      String key=name.toLowerCase(Locale.ROOT);
      if(!SET.contains(key))return false;
      try{
         BetaSystem.write(FILE,String.join("\n",SET.stream().filter(n->!n.equals(key)).map(Friends::display).toList()));
         SET.remove(key);spelling.remove(key);
         FriendBook.update(key,null);
      }catch(java.io.IOException ex){Hud.notice("Ошибка записи друзей");}
      return !SET.contains(key);
   }
   public static Set<String> all(){return java.util.Collections.unmodifiableSet(SET);}
}
