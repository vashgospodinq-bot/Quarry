package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({EntityRenderer.class})
public abstract class NameTagMixin {
   @Inject(
      method = {"renderLabelIfPresent"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void quarry$hideNameTag(EntityRenderState state, MatrixStack poseStack, net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
         net.minecraft.client.render.state.CameraRenderState camera, CallbackInfo ci) {
      if(quarry.client.LocalDesk.capturing()){ci.cancel();return;}
      if (!(state instanceof PlayerEntityRenderState player) || !Config.get("nametags")
            || Config.setting("nametags","players")==0 || Config.setting("nametags","tags")==0) return;
      var mc=net.minecraft.client.MinecraftClient.getInstance();
      if (mc.world==null || mc.player==null) return;
      var target=mc.world.getEntityById(player.id);
      int range=Config.setting("nametags","range");
      if (target!=null && !target.isSpectator() && target.isAlive() && target.squaredDistanceTo(mc.player)<=range*range) ci.cancel();
   }
}
