package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.QuarryClient;

@Environment(EnvType.CLIENT)
@Mixin({GameRenderer.class})
public abstract class ZoomMixin {
   @Inject(method = {"getFov"}, at = {@At("RETURN")}, cancellable = true, require = 0)
   private void quarry$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
      float k = QuarryClient.zoomProgress();
      if (k > 0.001F) {
         float base = cir.getReturnValue();
         float target = Math.min(base, QuarryClient.zoomFov());
         cir.setReturnValue(base + (target - base) * k);
      }
   }
}
