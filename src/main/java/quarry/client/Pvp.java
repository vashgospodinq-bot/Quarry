package quarry.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class Pvp {
   public static int swings = 0;
   private static final Map<Integer, Boolean> HAD = new HashMap<>();
   private static final Map<String, Integer> POPS = new HashMap<>();
   private static boolean prevAttack = false;
   private static int prevHurt = 0;
   private static long lastTaken = 0L;

   static void reset(){
      swings=prevHurt=0;lastTaken=0;prevAttack=false;HAD.clear();POPS.clear();
   }
   public static void tick(MinecraftClient mc) {
      if (mc.player != null && mc.world != null) {
         boolean atk = mc.options.attackKey.isPressed();
         if (atk && !prevAttack && mc.currentScreen == null) {
            swings++;
         }

         prevAttack = atk;
         if (mc.player.hurtTime > 0 && prevHurt == 0) {
            lastTaken = System.currentTimeMillis();
         }

         prevHurt = mc.player.hurtTime;
         if (mc.player.isDead()) {
            Fx.streak = 0;
         }

         if (!Config.get("totempops")) {
            HAD.clear();
         } else {
            for (PlayerEntity p : mc.world.getPlayers()) {
               if (p != mc.player && !(p.squaredDistanceTo(mc.player) > 1600.0)) {
                  boolean has = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) || p.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING);
                  Boolean was = HAD.put(p.getId(), has);
                  if (was != null && was && !has && p.isAlive() && p.getAbsorptionAmount() > 0.0F) {
                     String n = p.getName().getString();
                     int c = POPS.merge(n, 1, Integer::sum);
                     Hud.notice((Config.get("streamer")?"Player":n) + " popped a totem  (" + c + ")");
                  }
               }
            }

            if (HAD.size() > 200) {
               HAD.clear();
            }
         }
      } else {
         HAD.clear();
      }
   }

   public static float combatLeft() {
      long last = Math.max(lastTaken, Combat.hitMs());
      return last == 0L ? 0.0F : Math.max(0.0F, 15.0F - (float)(System.currentTimeMillis() - last) / 1000.0F);
   }
}
