package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.Config;
import quarry.client.Presence;

@Environment(EnvType.CLIENT)
@Mixin({PlayerListHud.class})
public abstract class TabMixin {
   @Inject(
      method = {"getPlayerName"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private void quarry$badge(PlayerListEntry info, CallbackInfoReturnable<Text> cir) {
      if (Config.get("quarryusers") && Presence.isUser(info.getProfile().getName())) {
         Text badge = Text.literal("\u25c6 ").fillStyle(Style.EMPTY.withColor(Config.accent() & 16777215));
         cir.setReturnValue(badge.copy().append((Text)cir.getReturnValue()));
      }
   }
}
