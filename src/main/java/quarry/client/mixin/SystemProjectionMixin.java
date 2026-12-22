package quarry.client.mixin;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.SystemCore;
@Mixin(GameRenderer.class)
abstract class SystemProjectionMixin {
    @Inject(method="getBasicProjectionMatrix",at=@At("RETURN"),require=1)
    private void system$stretch(float fov,CallbackInfoReturnable<Matrix4f> cir){
        if(!SystemCore.on("aspectratio"))return;
        Matrix4f matrix=cir.getReturnValue();
        matrix.m00(matrix.m00()*(float)SystemCore.num("aspectratio.stretch"));
    }
}
