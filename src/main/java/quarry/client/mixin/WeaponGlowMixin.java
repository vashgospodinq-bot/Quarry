package quarry.client.mixin;

import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.WeaponGlow;

@Mixin(GameRenderer.class)
abstract class WeaponGlowMixin {
   @Inject(method="shouldRenderBlockOutline",at=@At("HEAD"),cancellable=true,require=0)
   private void quarry$replaceOutline(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir){
      if(quarry.client.Config.get("blockoutline")&&!quarry.client.BlockAura.fallback())cir.setReturnValue(false);
   }
   @Inject(method = "renderWorld", at = @At("HEAD"), require = 1)
   private void quarry$resetHand(CallbackInfo ci) {
      WeaponGlow.beginFrame();
   }

   @Inject(method="renderWorld",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"),require=0)
   private void quarry$worldFilters(CallbackInfo ci){WeaponGlow.worldFilters();}

   @Inject(method = "renderHand", at = @At("HEAD"), require = 1)
   private void quarry$beforeHand(CallbackInfo ci) {

      WeaponGlow.captureBackground();
   }

   // The item renderer only queues draws. Wait for the hand buffers to flush.
   @Inject(method = "renderWorld", at = @At("TAIL"), require = 1)
   private void quarry$outlineHand(CallbackInfo ci) {
      WeaponGlow.draw();
      quarry.client.LiquidUI.capture();
      quarry.client.LocalDesk.finishWorld();
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void quarry$freeGlow(CallbackInfo ci) {
      quarry.client.LiquidUI.close();
      quarry.client.Rain.close();
      quarry.client.BlockAura.close();
      WeaponGlow.close();
   }
}
