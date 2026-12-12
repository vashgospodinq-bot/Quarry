package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.Config;
import quarry.client.Fx;

@Environment(EnvType.CLIENT)
@Mixin({LivingEntityRenderer.class})
public abstract class HitTintMixin {
   @Inject(
      method = {"getMixColor"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private void quarry$hitTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
      if (Config.get("hitcolor")) {
         int t = Fx.tintFor(state.x, state.y, state.z);
         if (t != 0) {
            cir.setReturnValue(t);
         }
      }
   }
}
