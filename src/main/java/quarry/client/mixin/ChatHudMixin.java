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
   @org.spongepowered.asm.mixin.Unique private String quarry$previous="";
   @org.spongepowered.asm.mixin.Unique private long quarry$stamp;
   @org.spongepowered.asm.mixin.injection.Inject(
      method="addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
      at=@At("HEAD"),cancellable=true,require=0)
   private void quarry$merge(Text msg,net.minecraft.network.message.MessageSignatureData sig,net.minecraft.client.gui.hud.MessageIndicator indicator,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
      if(msg==null || !quarry.client.Config.get("chathelper")&&!quarry.client.SystemCore.on("chattweaks")){quarry$previous="";return;}
      long now=System.nanoTime();
      String line=msg.getString();
      if(!line.isBlank() && line.equals(quarry$previous) && now-quarry$stamp<3500000000L)ci.cancel();
      else{quarry$stamp=now;quarry$previous=line;}
   }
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
