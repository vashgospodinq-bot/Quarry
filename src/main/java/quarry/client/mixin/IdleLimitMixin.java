package quarry.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.Config;

@Mixin(InactivityFpsLimiter.class)
abstract class IdleLimitMixin {
    @Inject(method="update()I",at=@At("RETURN"),cancellable=true,require=0)
    private void quarry$limit(CallbackInfoReturnable<Integer> result){
        var mc=MinecraftClient.getInstance();
        if(mc==null||mc.options==null||!Config.get("economyfps"))return;
        int cap=!mc.isWindowFocused()?Config.setting("economyfps","background"):
            mc.currentScreen!=null?Config.setting("economyfps","menu"):0;
        if(cap>0&&result.getReturnValueI()>cap)result.setReturnValue(cap);
    }
}
