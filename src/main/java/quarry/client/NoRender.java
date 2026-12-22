package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;

@Environment(EnvType.CLIENT)
public class NoRender {
   private static boolean applied = false;
   private static double oFov;
   private static double oScreen;
   private static boolean oBob;

   public static boolean on() {
      return Config.get("norender");
   }

   public static boolean hideFire() {
      return SystemCore.hide("fire") || on() && Config.setting("norender", "fire") == 0;
   }

   public static boolean hideHurt() {
      return on() && Config.setting("norender", "hurt") == 0;
   }

   public static void tick(MinecraftClient mc) {
      GameOptions o = mc.options;
      if (o != null) {
         if (on()) {
            if (!applied) {
               oFov = (Double)o.getFovEffectScale().getValue();
               oScreen = (Double)o.getDistortionEffectScale().getValue();
               oBob = (Boolean)o.getBobView().getValue();
               applied = true;
            }

            o.getFovEffectScale().setValue(Config.setting("norender", "fov") == 0 ? 0.0 : oFov);
            o.getDistortionEffectScale().setValue(Config.setting("norender", "nausea") == 0 ? 0.0 : oScreen);
            o.getBobView().setValue(Config.setting("norender", "bob") == 0 ? false : oBob);
            if (hideHurt() && mc.player != null) {
               mc.player.hurtTime = 0;
            }
         } else if (applied) {
            restore(mc);
         }
      }
   }

   public static void restore(MinecraftClient mc) {
      if (applied && mc.options != null) {
         mc.options.getFovEffectScale().setValue(oFov);
         mc.options.getDistortionEffectScale().setValue(oScreen);
         mc.options.getBobView().setValue(oBob);
         applied = false;
      }
   }
}
