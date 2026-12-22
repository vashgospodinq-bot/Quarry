package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Config;
import quarry.client.SystemCore;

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
      OrderedRenderCommandQueue buffers,
      int light,
      CallbackInfo ci
   ) {
      poseStack.push();
      if(SystemCore.on("handtweaks"))poseStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((hand==Hand.MAIN_HAND?1:-1)*(float)SystemCore.num("handtweaks.tilt")));
      if(SystemCore.on("swinganimation")&&swing>0)poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float)(Math.sin(swing*Math.PI)*SystemCore.num("swinganimation.angle"))));
      if(SystemCore.on("swordblock")&&hand==Hand.MAIN_HAND&&stack.isIn(net.minecraft.registry.tag.ItemTags.SWORDS)&&net.minecraft.client.MinecraftClient.getInstance().options.useKey.isPressed())poseStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)SystemCore.num("swordblock.angle")));
      if(quarry.client.SystemCore.on("view_model")){
         boolean left=hand==Hand.OFF_HAND;
         String prefix="view_model."+(left&&!quarry.client.SystemCore.yes("view_model.mirror")?"left_":"right_");
         float size=(float)quarry.client.SystemCore.num(prefix+"scale");
         poseStack.translate((left?-1:1)*quarry.client.SystemCore.num(prefix+"x"),quarry.client.SystemCore.num(prefix+"y"),0);
         poseStack.scale(size,size,size);
      }
      quarry.client.WeaponGlow.track(stack);
      quarry.client.Armory.motion(player,hand,poseStack,stack,partial,swing);
      if(Config.get("hands3d")){
         float power=Config.setting("hands3d","power")*.01f;
         float lean=(float)Math.clamp(player.getVelocity().y,-.6,.6);
         float run=(float)Math.min(1,player.getVelocity().horizontalLength()*3.5);
         float phase=(player.age+partial)*.55f+(hand==Hand.MAIN_HAND?0:3.14f);
         poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(power*(lean*8+run*(float)Math.sin(phase)*2)));
         poseStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(power*(player.isSwimming()?10:3)*run*(float)Math.cos(phase)));
      }
      if(Config.get("viewmodel")){
         String side=hand==Hand.MAIN_HAND?"main":"off";
         poseStack.translate(Config.setting("viewmodel",side+"translatex")*.01f,Config.setting("viewmodel",side+"translatey")*.01f,Config.setting("viewmodel",side+"translatez")*.01f);
         poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(Config.setting("viewmodel",side+"rotatex")));
         poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(Config.setting("viewmodel",side+"rotatey")));
         poseStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(Config.setting("viewmodel",side+"rotatez")));
      }
      if (Config.get("hands")) {
         boolean off = hand == Hand.OFF_HAND;
         String p = off ? "o" : "";
         poseStack.translate(
            (float)Config.setting("hands", p + "x") / 100.0F,
            (float)Config.setting("hands", p + "y") / 100.0F,
            (float)Config.setting("hands", p + "z") / 100.0F
         );
         float s = (float)Config.setting("hands", p + "scale") / 100.0F;
         // Scaling about the camera cancels out under perspective projection.
         float grip=(player.getMainArm()==Arm.RIGHT ^ off)?.56F:-.56F;
         poseStack.translate(grip,-.52F,-.72F);
         poseStack.scale(s,s,s);
         poseStack.translate(-grip,.52F,.72F);
      }

      if (Config.get("swinganim") && hand == Hand.MAIN_HAND && swing > 0.0F) {
         float k = (float)Math.sin(Math.sqrt(swing) * Math.PI);
         float side = player.getMainArm() == Arm.RIGHT ? 1.0F : -1.0F;
         int style = Config.setting("swinganim", "style");
         // вращаем вокруг руки, а не вокруг камеры
         poseStack.translate(0.56F * side, -0.52F, -0.72F);
         switch (style) {
            case 0:
               poseStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(55.0F * k * side));
               poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(35.0F * k * side));
               break;
            case 1:
               poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360.0F * swing));
               break;
            case 2:
               poseStack.translate(-0.25F * k * side, 0.12F * k, -0.55F * k);
               break;
            case 3:
               poseStack.translate(0.0F, 0.3F * k, 0.0F);
               poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-70.0F * k));
               break;
            default:
               poseStack.translate(-0.18F * k * side, 0.08F * k, 0.0F);
               poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30.0F * k * side));
         }

         poseStack.translate(-0.56F * side, 0.52F, 0.72F);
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
      OrderedRenderCommandQueue buffers,
      int light,
      CallbackInfo ci
   ) {
      poseStack.pop();
   }
}
