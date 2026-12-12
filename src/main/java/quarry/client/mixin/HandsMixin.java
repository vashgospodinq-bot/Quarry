package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({HeldItemRenderer.class})
public abstract class HandsMixin {
   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At("HEAD")},
      require = 0
   )
   private void quarry$armBegin(
      AbstractClientPlayerEntity player,
      float partial,
      float pitch,
      Hand hand,
      float swing,
      ItemStack stack,
      float equip,
      MatrixStack poseStack,
      VertexConsumerProvider buffers,
      int light,
      CallbackInfo ci
   ) {
      poseStack.push();
      if (Config.get("hands")) {
         boolean off = hand == Hand.OFF_HAND;
         String p = off ? "o" : "";
         poseStack.translate(
            (float)Config.setting("hands", p + "x") / 100.0F,
            (float)Config.setting("hands", p + "y") / 100.0F,
            (float)Config.setting("hands", p + "z") / 100.0F
         );
         float s = (float)Config.setting("hands", p + "scale") / 100.0F;
         poseStack.scale(s, s, s);
      }
   }

   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At("RETURN")},
      require = 0
   )
   private void quarry$armEnd(
      AbstractClientPlayerEntity player,
      float partial,
      float pitch,
      Hand hand,
      float swing,
      ItemStack stack,
      float equip,
      MatrixStack poseStack,
      VertexConsumerProvider buffers,
      int light,
      CallbackInfo ci
   ) {
      poseStack.pop();
   }
}
