package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import quarry.client.ChatFx;

@Environment(EnvType.CLIENT)
@Mixin({ChatHud.class})
public abstract class ChatHudMixin {
   @ModifyVariable(
      method = {"addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V"},
      at = @At("HEAD"), argsOnly = true, require = 0)
   private Text quarry$chat(Text msg) {
      return ChatFx.decorate(msg);
   }
}
