package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({InGameOverlayRenderer.class})
public abstract class WallOverlayMixin {
   @Inject(
      method = {"renderInWallOverlay"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void quarry$noWallOverlay(Sprite sprite, MatrixStack poseStack, VertexConsumerProvider buffers, CallbackInfo ci) {
      if (quarry.client.SystemCore.hide("in_wall")||Config.get("seeinblocks")) {
         ci.cancel();
      }
   }
}
