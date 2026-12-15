package quarry.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Waypoints {
   private static final List<Waypoints.Wp> LIST = new ArrayList<>();
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("quarry_waypoints.txt");
   private static boolean loaded = false;
   private static boolean wasDead = false;
   private static double lx;
   private static double ly;
   private static double lz;

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            if (Files.exists(FILE)) {
               for (String l : Files.readAllLines(FILE)) {
                  try {
                     String[] p = l.split(";", -1);
                     if (p.length != 5 || p[0].isBlank() || p[1].isBlank()) {
                        continue;
                     }
                     double x = Double.parseDouble(p[2]);
                     double y = Double.parseDouble(p[3]);
                     double z = Double.parseDouble(p[4]);
                     if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                        LIST.add(new Waypoints.Wp(p[0], p[1], x, y, z));
                     }
                  } catch (RuntimeException ignored) {
                     // Ignore a malformed entry without losing valid waypoints.
                  }
               }
            }
         } catch (Exception var3) {
         }
      }
   }

   private static void save() {
      try {
         List<String> out = new ArrayList<>();

         for (Waypoints.Wp w : LIST) {
            out.add(w.world() + ";" + w.name() + ";" + w.x() + ";" + w.y() + ";" + w.z());
         }

         Files.createDirectories(FILE.getParent());
         Path temp = FILE.resolveSibling(FILE.getFileName().toString() + ".tmp");
         Files.write(temp, out);
         try {
            Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
            Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (Exception var3) {
      }
   }

   private static String world(MinecraftClient mc) {
      return mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address.replace(";", "") : "local";
   }

   public static void add(MinecraftClient mc, String name, double x, double y, double z) {
      load();
      String w = world(mc);
      LIST.removeIf(p -> p.world().equals(w) && p.name().equalsIgnoreCase(name));
      LIST.add(new Waypoints.Wp(w, name.replace(";", ""), x, y, z));
      save();
   }

   public static boolean remove(MinecraftClient mc, String name) {
      load();
      String w = world(mc);
      boolean r = LIST.removeIf(p -> p.world().equals(w) && p.name().equalsIgnoreCase(name));
      save();
      return r;
   }

   public static void clear(MinecraftClient mc) {
      load();
      String w = world(mc);
      LIST.removeIf(p -> p.world().equals(w));
      save();
   }

   public static List<String> names(MinecraftClient mc) {
      load();
      List<String> r = new ArrayList<>();
      String w = world(mc);

      for (Waypoints.Wp p : LIST) {
         if (p.world().equals(w)) {
            r.add(p.name() + "  " + Math.round(p.x()) + " " + Math.round(p.y()) + " " + Math.round(p.z()));
         }
      }

      return r;
   }

   public static void tick(MinecraftClient mc) {
      if (mc.player != null && mc.world != null) {
         boolean dead = mc.player.isDead();
         if (dead && !wasDead && Config.get("waypoints")) {
            add(mc, "Death", lx, ly, lz);
         }

         if (!dead) {
            lx = mc.player.getX();
            ly = mc.player.getY();
            lz = mc.player.getZ();
         }

         wasDead = dead;
      }
   }

   public static void render(DrawContext ctx, MinecraftClient mc, TextRenderer font) {
      if (Config.get("waypoints") && mc.player != null && mc.world != null) {
         load();
         String w = world(mc);
         float size = (float)Config.setting("waypoints", "size") / 100.0F;
         boolean dist = Config.setting("waypoints", "dist") == 1;
         int acc = Config.accent();

         for (Waypoints.Wp p : LIST) {
            if (p.world().equals(w)) {
               float[] s = Nametags.project(p.x() + 0.5, p.y() + 1.4, p.z() + 0.5, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
               if (s != null) {
                  double d = Math.sqrt(mc.player.squaredDistanceTo(p.x(), p.y(), p.z()));
                  String label = dist ? p.name() + "  " + Math.round(d) + "m" : p.name();
                  int tw = Ui.w(font, label);
                  ctx.getMatrices().push();
                  ctx.getMatrices().translate(s[0], s[1], 0.0F);
                  ctx.getMatrices().scale(size, size, 1.0F);
                  Ui.rrect(ctx, -tw / 2 - 7, -22, tw + 14, 17, 8, -1071967728);
                  Ui.draw(ctx, font, label, -tw / 2, -17, -1, false);
                  Ui.draw(ctx, font, "\u25c6", -Ui.w(font, "\u25c6") / 2, -5, acc, false);
                  ctx.getMatrices().pop();
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Wp(String world, String name, double x, double y, double z) {
   }
}
