package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;

@Environment(EnvType.CLIENT)
public class Info {
   private static long start = 0L;

   public static void tick(MinecraftClient mc) {
      if (mc.player == null) {
         start = 0L;
      } else if (start == 0L) {
         start = System.currentTimeMillis();
      }
   }

   public static String session() {
      long s = start == 0L ? 0L : (System.currentTimeMillis() - start) / 1000L;
      String t = s >= 3600L ? s / 3600L + "h " + String.format("%02d", s % 3600L / 60L) + "m" : s / 60L + "m " + String.format("%02d", s % 60L) + "s";
      return t + "   Kills " + Fx.kills;
   }

   public static String direction(MinecraftClient mc) {
      float heading = (MathHelper.wrapDegrees(mc.player.getYaw()) + 180.0F + 360.0F) % 360.0F;
      String[] n = new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
      return n[(int)((heading + 22.5F) / 45.0F) % 8] + "  " + (int)heading + "\u00b0";
   }

   public static String biome(MinecraftClient mc) {
      try {
         BlockPos p = mc.player.getBlockPos();
         return mc.world.getBiome(p).getKey().map(k -> pretty(k.getValue().getPath())).orElse("?");
      } catch (Exception var2) {
         return "?";
      }
   }

   public static String light(MinecraftClient mc) {
      try {
         return String.valueOf(mc.world.getLightLevel(mc.player.getBlockPos()));
      } catch (Exception var2) {
         return "?";
      }
   }

   public static int ping(MinecraftClient mc) {
      try {
         PlayerListEntry info = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
         return info == null ? 0 : info.getLatency();
      } catch (Exception var2) {
         return 0;
      }
   }

   public static String server(MinecraftClient mc) {
      ServerInfo sd = mc.getCurrentServerEntry();
      if (sd == null) {
         return "Singleplayer";
      } else {
         int n = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerList().size() : 0;
         return sd.address + "   " + n + " online";
      }
   }

   private static String pretty(String s) {
      StringBuilder b = new StringBuilder();

      for (String w : s.split("_")) {
         if (!w.isEmpty()) {
            if (b.length() > 0) {
               b.append(' ');
            }

            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
         }
      }

      return b.toString();
   }
}
