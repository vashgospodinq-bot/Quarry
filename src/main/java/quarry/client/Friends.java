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
      spelling.put(name.toLowerCase(Locale.ROOT),name);
      boolean r = SET.add(name.toLowerCase(Locale.ROOT));
      save();
      return r;
   }

   public static boolean remove(String name) {
      spelling.remove(name.toLowerCase(Locale.ROOT));
      boolean r = SET.remove(name.toLowerCase(Locale.ROOT));
      save();
      return r;
   }

   public static Set<String> all() {
      return SET;
   }

   private static void save() {
      try {
         Files.write(FILE, SET.stream().map(Friends::display).toList());
      } catch (Exception var1) {
      }
   }
}
