package quarry.client.mixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.SystemCore;
@Mixin(MinecraftClient.class)
abstract class SystemOutlineMixin {
    @Inject(method="hasOutline",at=@At("RETURN"),cancellable=true,require=1)
    private void system$outline(Entity e,CallbackInfoReturnable<Boolean> cir){
        if(SystemCore.on("playeroutlines")&&e instanceof PlayerEntity p&&p!=MinecraftClient.getInstance().player
            &&!p.isInvisible()&&!p.isSpectator()&&p.isAlive())cir.setReturnValue(true);
    }
}
