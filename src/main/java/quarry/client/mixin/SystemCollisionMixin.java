package quarry.client.mixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.SystemCore;
@Mixin(Entity.class)
abstract class SystemCollisionMixin {
    @Inject(method="pushAwayFrom",at=@At("HEAD"),cancellable=true,require=1)
    private void system$collision(Entity other,CallbackInfo ci){
        if(SystemCore.on("nopush")){
            var local=MinecraftClient.getInstance().player;
            if(local!=null&&((Object)this==local||other==local))ci.cancel();
        }
    }
}
