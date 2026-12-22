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
import quarry.client.SystemCore;
import quarry.client.Fx;

@Environment(EnvType.CLIENT)
@Mixin({LivingEntityRenderer.class})
public abstract class HitTintMixin {
   @Inject(method="updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V", at=@At("TAIL"))
   private void quarry$scanTarget(net.minecraft.entity.LivingEntity entity, LivingEntityRenderState state, float progress,
                                  org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      quarry.client.ScanLayer.track(entity, state);
   }

   @Inject(method="setupTransforms",at=@At("HEAD"),require=0)
   private void quarry$pull(LivingEntityRenderState state, net.minecraft.client.util.math.MatrixStack stack,
                            float yaw, float scale, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      if(SystemCore.on("playerscaler")&&state instanceof net.minecraft.client.render.entity.state.PlayerEntityRenderState){
         float factor=(float)SystemCore.num("playerscaler.scale");stack.scale(factor,factor,factor);
      }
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
      if(SystemCore.on("hitcolor")&&state.hurt){cir.setReturnValue(SystemCore.ink("hitcolor.color"));return;}
      if(SystemCore.on("playerchams")&&state instanceof net.minecraft.client.render.entity.state.PlayerEntityRenderState)cir.setReturnValue(SystemCore.ink("playerchams.color"));
      if (Config.get("hitcolor")) {
         int t = Fx.tintFor(state.x, state.y, state.z);
         if (t != 0) {
            cir.setReturnValue(t);
         }
      }
   }
}
