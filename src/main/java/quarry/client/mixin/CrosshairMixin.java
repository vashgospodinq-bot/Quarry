package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({InGameHud.class})
public abstract class CrosshairMixin {
   @Inject(
      method = {"renderCrosshair"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void quarry$hideCrosshair(DrawContext graphics, RenderTickCounter delta, CallbackInfo ci) {
      if (Config.get("crosshair")) {
         ci.cancel();
      }
   }
   @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
      method="renderHotbar",
      at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"),
      require=0)
   private void quarry$bar(DrawContext g,com.mojang.blaze3d.pipeline.RenderPipeline pipeline,
                           net.minecraft.util.Identifier id,int x,int y,int w,int h,
                           com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
      if(!quarry.client.PrismBar.decorate(g,id.getPath(),x,y,w,h))original.call(g,pipeline,id,x,y,w,h);
   }
}
