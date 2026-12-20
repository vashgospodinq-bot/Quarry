package quarry.client.mixin;

import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.*;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class CastMixin extends EntityRenderer<LivingEntity,LivingEntityRenderState> {
   protected CastMixin(EntityRendererFactory.Context ctx){super(ctx);}
   @Inject(method="render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",at=@At("HEAD"),cancellable=true)
   private void quarry$cast(LivingEntityRenderState state,MatrixStack ps,OrderedRenderCommandQueue q,CameraRenderState camera,CallbackInfo ci){
      if(state instanceof PlayerEntityRenderState player && ((LivingEntityRenderer<?,?,?>)(Object)this).getModel() instanceof PlayerEntityModel model
         && quarry.client.Cast.render(player,model,ps,q)){
         super.render(state,ps,q,camera);
         ci.cancel();
      }
   }
}
