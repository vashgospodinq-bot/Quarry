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
   @org.spongepowered.asm.mixin.Unique
   private final java.util.Map<LivingEntityRenderState, java.lang.ref.WeakReference<net.minecraft.entity.LivingEntity>> quarry$targets = new java.util.WeakHashMap<>();
   @Inject(method="updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V", at=@At("TAIL"))
   private void quarry$scanTarget(net.minecraft.entity.LivingEntity entity, LivingEntityRenderState state, float progress,
                                  org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      quarry$targets.put(state, new java.lang.ref.WeakReference<>(entity));
      Fx.trackHitState(entity, state);
      quarry.client.ScanLayer.track(entity, state);
   }

   @Inject(method="setupTransforms",at=@At("HEAD"),require=0)
   private void quarry$pull(LivingEntityRenderState state, net.minecraft.client.util.math.MatrixStack stack,
                            float yaw, float scale, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      if (state instanceof net.minecraft.client.render.entity.state.PlayerEntityRenderState player && state.deathTime>0)
         quarry.client.Singularity.pull(player.id,stack);
   }

   @Inject(
      method = {"getMixColor"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private void quarry$hitTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
      if (Config.get("hitcolor")) {
         var target = quarry$targets.get(state);
         int t = Fx.tintFor(target == null ? null : target.get());
         if (t != 0) {
            cir.setReturnValue(t);
         }
      }
   }
}
