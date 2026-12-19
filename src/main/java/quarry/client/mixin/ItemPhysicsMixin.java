package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({ItemEntityRenderer.class})
public abstract class ItemPhysicsMixin {
   private static final String RENDER = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;"
         + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

   @Redirect(method = {RENDER}, require = 0,
         at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V", ordinal = 0))
   private void quarry$noBob(MatrixStack matrices, float x, float y, float z) {
      matrices.translate(x, Config.get("itemphysics") ? 0.03F : y, z);
   }

   @Redirect(method = {RENDER}, require = 0,
         at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionf;)V"))
   private void quarry$layFlat(MatrixStack matrices, Quaternionf spin) {
      if (Config.get("itemphysics")) {
         matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
      } else {
         matrices.multiply(spin);
      }
   }
}
