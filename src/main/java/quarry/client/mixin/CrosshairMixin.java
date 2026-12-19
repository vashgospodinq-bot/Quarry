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
   @org.spongepowered.asm.mixin.Unique private final quarry.client.Smooth quarry$slot=new quarry.client.Smooth();
   @org.spongepowered.asm.mixin.injection.ModifyArg(method="renderHotbar",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V",ordinal=1),index=2,require=0)
   private int quarry$slide(int x){
      if(!Config.get("hotbarplus") || Math.abs(quarry$slot.v-x)>165 || quarry$slot.v==0)quarry$slot.snap(x);
      return Math.round(quarry$slot.to(x,24));
   }
}
