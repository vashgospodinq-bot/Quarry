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
      if(changingFov&&QuarryClient.photoFov>0){QuarryClient.worldFov=QuarryClient.photoFov;cir.setReturnValue((float)QuarryClient.photoFov);return;}
      if (changingFov) {
         if(quarry.client.Config.get("fixedfov"))cir.setReturnValue((float)quarry.client.Config.setting("fixedfov","fov"));
         float boost = quarry.client.CamFx.fovBoost();
         if (boost != 0.0F) {
            cir.setReturnValue(cir.getReturnValue() + boost);
         }

         QuarryClient.worldFov = cir.getReturnValue();
      }
      QuarryClient.zoomMixinHit = true;
      float k = QuarryClient.zoomProgress(tickDelta);
      if (k > 0.001F) {
         float base = cir.getReturnValue();
         float target = Math.min(base, QuarryClient.zoomFov());
         float zoomed = base + (target - base) * k;
         cir.setReturnValue(zoomed);
         if (changingFov) {
            QuarryClient.worldFov = zoomed;
         }
      }
   }
}
