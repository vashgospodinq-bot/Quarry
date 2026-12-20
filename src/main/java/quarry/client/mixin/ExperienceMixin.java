package quarry.client.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.bar.ExperienceBar;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceBar.class)
abstract class ExperienceMixin {
    @Inject(method="renderBar",at=@At("HEAD"),cancellable=true)
    private void quarry$wave(DrawContext g, RenderTickCounter tick, CallbackInfo ci){
        if(quarry.client.PulseHud.progress(g))ci.cancel();
    }
}
