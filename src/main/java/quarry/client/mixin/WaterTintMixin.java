package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.CamFx;

@Environment(EnvType.CLIENT)
@Mixin({BiomeColors.class})
public abstract class WaterTintMixin {
   @Inject(method = {"getWaterColor"}, at = {@At("RETURN")}, cancellable = true, require = 0)
   private static void quarry$water(BlockRenderView world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
      int c = CamFx.waterColor();
      if (c != 0) {
         cir.setReturnValue(c);
      }
   }

   @Inject(method = {"getGrassColor"}, at = {@At("RETURN")}, cancellable = true, require = 0)
   private static void quarry$grass(BlockRenderView world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
      int c = CamFx.tint("grasstint");
      if (c != 0) {
         cir.setReturnValue(c);
      }
   }

   @Inject(method = {"getFoliageColor"}, at = {@At("RETURN")}, cancellable = true, require = 0)
   private static void quarry$foliage(BlockRenderView world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
      int c = CamFx.tint("foliagetint");
      if (c != 0) {
         cir.setReturnValue(c);
      }
   }
}
