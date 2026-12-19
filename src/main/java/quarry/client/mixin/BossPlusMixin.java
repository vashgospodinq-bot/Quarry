package quarry.client.mixin;
import net.minecraft.client.gui.hud.BossBarHud;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BossBarHud.class)
abstract class BossPlusMixin {
   @Inject(method="render",at=@At("HEAD"),cancellable=true)
   private void quarry$boss(DrawContext g,CallbackInfo ci){
      if(quarry.client.Config.get("bossplus") && net.minecraft.client.MinecraftClient.getInstance().player!=null)ci.cancel();
   }
}
