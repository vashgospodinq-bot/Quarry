package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.text.Text;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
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
   private void quarry$hideNameTag(EntityRenderState state, Text name, MatrixStack poseStack, VertexConsumerProvider buffers, int light, CallbackInfo ci) {
      if (state instanceof PlayerEntityRenderState && Config.get("nametags")) {
         ci.cancel();
      }
   }
}
