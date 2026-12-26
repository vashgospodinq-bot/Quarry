package quarry.client.mixin;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
abstract class PotionHudMixin {
    @Inject(method="renderStatusEffectOverlay", at=@At("HEAD"), cancellable=true, require=0)
    private void quarry$hideVanillaEffects(CallbackInfo ci) {
        if (quarry.client.Config.get("hud_effects")) ci.cancel();
    }
}
