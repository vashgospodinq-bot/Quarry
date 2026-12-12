package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWScrollCallback;

@Environment(EnvType.CLIENT)
public class Wheel {
   private static boolean installed = false;

   public static void tick(MinecraftClient mc) {
      if (!installed && mc.getWindow() != null) {
         installed = true;
         GLFWScrollCallback[] prev = new GLFWScrollCallback[1];
         prev[0] = GLFW.glfwSetScrollCallback(mc.getWindow().getHandle(), (w, x, y) -> {
            boolean used = false;

            try {
               used = handle(mc, y);
            } catch (Exception var10) {
            }

            if (!used && prev[0] != null) {
               prev[0].invoke(w, x, y);
            }
         });
      }
   }

   private static boolean handle(MinecraftClient mc, double dy) {
      if (dy != 0.0 && mc.player != null) {
         int dir = dy > 0.0 ? 1 : -1;
         if (mc.currentScreen instanceof ChatScreen) {
            double mx = mc.mouse.getX() * (double)mc.getWindow().getScaledWidth() / (double)mc.getWindow().getWidth();
            double my = mc.mouse.getY() * (double)mc.getWindow().getScaledHeight() / (double)mc.getWindow().getHeight();
            if (Hud.scaleAt(mx, my, dir)) {
               return true;
            }

            if (Config.get("hands")) {
               long win = mc.getWindow().getHandle();
               boolean shift = GLFW.glfwGetKey(win, 340) == 1 || GLFW.glfwGetKey(win, 344) == 1;
               change("hands", shift ? "oscale" : "scale", 50, 150, 5 * dir, shift ? "Off hand size" : "Main hand size");
               return true;
            }
         }

         if (mc.currentScreen == null && Config.get("wheelbind")) {
            long win = mc.getWindow().getHandle();
            int k = Config.setting("wheelbind", "key");
            int key1 = k == 0 ? 342 : (k == 1 ? 341 : 340);
            if (GLFW.glfwGetKey(win, key1) != 1) {
               return false;
            } else {
               switch (Config.setting("wheelbind", "action")) {
                  case 0:
                     change("hands", "scale", 50, 150, 5 * dir, "Hands size");
                     break;
                  case 1:
                     change("zoom", "fov", 30, 60, 2 * dir, "Zoom FOV");
                     break;
                  case 2:
                     change("crosshair", "size", 2, 20, dir, "Crosshair size");
                     break;
                  default:
                     change("target_esp", "size", 5, 20, dir, "ESP size");
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void change(String feature, String key, int min, int max, int step, String label) {
      int v = Math.max(min, Math.min(max, Config.setting(feature, key) + step));
      Config.setSettingQuiet(feature, key, v);
      Config.save();
      Hud.notice(label + "  " + v);
   }
}
