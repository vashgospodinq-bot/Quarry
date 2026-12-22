package quarry.client.mixin;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.entity.effect.StatusEffects;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import quarry.client.Config;
import quarry.client.SystemCore;

@Mixin(FogRenderer.class)
abstract class FogMixin {
   // Modify the world UBO only, never the empty fog buffer used for hands and GUI.
   @ModifyArgs(
      method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/fog/FogRenderer;applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"),
      require = 1)
   private void quarry$atmosphere(Args args) {
      boolean system=SystemCore.on("atmosphere");
      if (!system&&!Config.get("customfog")) return;
      MinecraftClient mc = MinecraftClient.getInstance();
      var medium = mc.gameRenderer.getCamera().getSubmersionType();
      if (medium != CameraSubmersionType.NONE && medium != CameraSubmersionType.ATMOSPHERIC) return;
      if (mc.player == null || mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
         || mc.player.hasStatusEffect(StatusEffects.DARKNESS)) return;
      float d = system?(float)SystemCore.num("atmosphere.density")/3F:Config.setting("customfog", "density") / 100F;
      if (d <= 0) return;
      int rgb = system?SystemCore.ink("atmosphere.dawn_color"):switch (Config.setting("customfog","color")) {
         case 1 -> 0x9374DC;
         case 2 -> 0xFFAACD;
         case 3 -> 0x689BE9;
         case 4 -> 0xD45560;
         case 5 -> 0x78CFAC;
         case 6 -> 0xF4F8FF;
         case 7 -> 0x0C0E18;
         default -> Config.uiAccent();
      };
      Vector4f original = args.get(2);
      original.lerp(new Vector4f((rgb >> 16 & 255)/255F,(rgb >> 8 & 255)/255F,(rgb & 255)/255F,original.w), d);
      float far = args.get(6);
      float start = args.get(3), end = args.get(4);
      if (far > 1F) {
         float limit = Math.min(end, far * (1F - .81F*d));
         args.set(3, Math.min(start, limit * (.94F - .86F*d)));
         args.set(4, limit);
      }
   }
}
