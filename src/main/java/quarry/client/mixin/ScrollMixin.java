package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.CamFx;
import quarry.client.QuarryClient;

@Environment(EnvType.CLIENT)
@Mixin({Mouse.class})
public abstract class ScrollMixin {
   @Inject(method = {"onMouseScroll"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void quarry$scroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if(quarry.client.SystemCore.scroll(vertical)||quarry.client.PlayerBoard.scroll(vertical)){ci.cancel();return;}
      if (QuarryClient.zoomScrollActive()) {
         CamFx.zoomAdj = Math.max(-25.0F, Math.min(40.0F, CamFx.zoomAdj - (float)vertical * 3.0F));
         ci.cancel();
      }
   }
}
