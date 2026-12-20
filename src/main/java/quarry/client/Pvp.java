package quarry.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;

import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class Pvp {
   public static int swings = 0;

   private static final Map<String, Integer> POPS = new HashMap<>();
   private static boolean prevAttack = false;
   private static int prevHurt = 0;
   private static long lastTaken = 0L;

   static void reset(){
      swings=prevHurt=0;lastTaken=0;prevAttack=false;POPS.clear();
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

         if(!Config.get("totempops"))POPS.clear();
      }
   }

   static void pop(PlayerEntity player){
      if(!Config.get("totempops"))return;
      if(POPS.size()>=256)POPS.clear();
      String name=player.getName().getString();
      int count=POPS.merge(name,1,Integer::sum);
      Hud.notice((Config.get("streamer")?"Player":name)+"  ·  Totem ×"+count);
   }
   static int pops(PlayerEntity player){return POPS.getOrDefault(player.getName().getString(),0);}

   public static float combatLeft() {
      long last = Math.max(lastTaken, Combat.hitMs());
      return last == 0L ? 0.0F : Math.max(0.0F, 15.0F - (float)(System.currentTimeMillis() - last) / 1000.0F);
   }
}
