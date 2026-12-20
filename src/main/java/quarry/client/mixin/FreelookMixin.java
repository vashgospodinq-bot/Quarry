package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.CamFx;

@Environment(EnvType.CLIENT)
@Mixin({Entity.class})
public abstract class FreelookMixin {
   @Inject(method = {"changeLookDirection"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void quarry$look(double dx, double dy, CallbackInfo ci) {
      if((Object)this==MinecraftClient.getInstance().player && quarry.client.Cinema.look(dx,dy)){ci.cancel();return;}
      if (CamFx.freelook && (Object)this == MinecraftClient.getInstance().player) {
         CamFx.look(dx, dy);
         ci.cancel();
      }
   }
}
