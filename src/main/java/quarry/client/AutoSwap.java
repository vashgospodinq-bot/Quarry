package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class AutoSwap {
   private static final int[] KEYS = new int[]{82, 71, 88, 67, 86, 90, 66};
   private static boolean wasDown = false;
   private static boolean hadTotem = false;
   private static long last = 0L;

   public static void tick(MinecraftClient mc) {
      if (Config.get("autoswap") && mc.player != null && mc.interactionManager != null && mc.currentScreen == null) {
         long now = System.currentTimeMillis();
         int delay = Config.setting("autoswap", "delay");
         boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), KEYS[Config.setting("autoswap", "key") % KEYS.length]) == 1;
         if (down && !wasDown && now - last >= (long)delay) {
            swap(mc, 36 + Config.setting("autoswap", "slot") - 1);
            last = now;
         }

         wasDown = down;
         boolean totem = mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
         if (Config.setting("autoswap", "refill") == 1 && hadTotem && !totem && now - last >= (long)delay) {
            int slot = findTotem(mc);
            if (slot >= 0) {
               swap(mc, slot);
               last = now;
            }
         }

         hadTotem = mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
      } else {
         wasDown = false;
         hadTotem = false;
      }
   }

   private static int findTotem(MinecraftClient mc) {
      PlayerInventory inv = mc.player.getInventory();

      for (int i = 9; i < 36; i++) {
         if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
            return i;
         }
      }

      for (int ix = 0; ix < 9; ix++) {
         if (inv.getStack(ix).isOf(Items.TOTEM_OF_UNDYING)) {
            return 36 + ix;
         }
      }

      return -1;
   }

   private static void swap(MinecraftClient mc, int menuSlot) {
      mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, menuSlot, 40, SlotActionType.SWAP, mc.player);
   }
}
