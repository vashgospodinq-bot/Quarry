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

   @org.spongepowered.asm.mixin.injection.Inject(method="render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V",at=@At("HEAD"))
   private void quarry$glass(net.minecraft.client.gui.DrawContext g,net.minecraft.client.font.TextRenderer tr,int ticks,int mx,int my,boolean focused,boolean hidden,
                             org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
      var chat=(ChatHud)(Object)this;
      var options=net.minecraft.client.MinecraftClient.getInstance().options;
      int width=(int)Math.floor(280*options.getChatWidth().getValue()+40);
      quarry.client.PulseHud.chat(g,width,chat.getVisibleLineCount(),options.getChatScale().getValue());
   }
}
