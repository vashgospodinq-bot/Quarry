package quarry.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import net.minecraft.util.Uuids;
import net.minecraft.client.session.Session.AccountType;
import quarry.client.mixin.UserAccessor;

@Environment(EnvType.CLIENT)
public class Alts {
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("quarry_alts.txt");
   private static final List<String> NAMES = new ArrayList<>();
   private static boolean loaded = false;

   public static List<String> list() {
      if (!loaded) {
         loaded = true;

         try {
            if (Files.exists(FILE)) {
               for (String l : Files.readAllLines(FILE)) {
                  if (!l.isBlank()) {
                     NAMES.add(l.trim());
                  }
               }
            }
         } catch (Exception var2) {
         }
      }

      return NAMES;
   }

   private static void save() {
      try {
         Files.write(FILE, NAMES);
      } catch (Exception var1) {
      }
   }

   public static void add(String name) {
      if (name.length() >= 3 && !list().contains(name)) {
         NAMES.add(name);
         save();
      }
   }

   public static void remove(String name) {
      list().remove(name);
      save();
   }

   public static String random() {
      String[] a = new String[]{"Nova", "Frost", "Ember", "Pixel", "Ghost", "Storm", "Lunar", "Vortex", "Blaze", "Shadow"};
      String[] b = new String[]{"Fox", "Wolf", "Hawk", "Rider", "Knight", "Spirit", "Hunter", "Raven", "Tiger", "Drift"};
      return a[(int)(Math.random() * (double)a.length)] + b[(int)(Math.random() * (double)b.length)] + (int)(Math.random() * 100.0);
   }

   public static boolean use(MinecraftClient mc, String name) {
      try {
         Session u = new Session(name, Uuids.getOfflinePlayerUuid(name), "0", Optional.empty(), Optional.empty(), AccountType.LEGACY);
         ((UserAccessor)mc).quarry$setUser(u);
         return true;
      } catch (Throwable var3) {
         return false;
      }
   }
}
