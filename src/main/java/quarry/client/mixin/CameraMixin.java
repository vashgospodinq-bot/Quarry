package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import quarry.client.CamFx;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({Camera.class})
public abstract class CameraMixin {
   @org.spongepowered.asm.mixin.Shadow protected abstract void setPos(double x,double y,double z);

   @org.spongepowered.asm.mixin.injection.Inject(method="update",at=@At("TAIL"))
   private void quarry$route(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
      var point=quarry.client.Cinema.position();
      if(point!=null)setPos(point.x,point.y,point.z);
   }
   @ModifyArgs(method = {"update"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"), require = 0)
   private void quarry$freelook(Args args) {
      float[] frame=quarry.client.Cinema.angles();
      if(frame!=null){args.set(0,frame[0]);args.set(1,frame[1]);return;}
      float[] off = CamFx.camOffsets();
      if (CamFx.freelook) {
         args.set(0, CamFx.yaw + off[0]);
         args.set(1, CamFx.pitch + off[1]);
      } else if (off[0] != 0.0F || off[1] != 0.0F) {
         float y = args.get(0);
         float p = args.get(1);
         args.set(0, y + off[0]);
         args.set(1, p + off[1]);
      }
   }

   @ModifyVariable(method = {"clipToSpace"}, at = @At("HEAD"), argsOnly = true, require = 0)
   private float quarry$dist(float d) {
      return quarry.client.Cinema.distance(Config.get("camdist") ? d * (float)Config.setting("camdist", "distance") / 4.0F : d);
   }
}
