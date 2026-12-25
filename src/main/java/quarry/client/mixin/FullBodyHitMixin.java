package quarry.client.mixin;

import net.minecraft.client.model.Model;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.RenderCommandQueue;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Fx;

/** Replace textured biped model submissions, including armor, with a flat-color material. */
@Mixin(targets = {"net.minecraft.client.render.command.BatchingRenderCommandQueue", "net.minecraft.client.render.command.OrderedRenderCommandQueueImpl"})
abstract class FullBodyHitMixin {
    @Unique private static final Identifier quarry$flatTexture = Identifier.of("quarry_client", "textures/gui/cosmetic/white.png");
    @Unique private boolean quarry$replacing;

    @Inject(method = "submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private <S> void quarry$flatModel(Model<? super S> model, S state, MatrixStack matrices,
            RenderLayer layer, int light, int overlay, int tint, Sprite sprite, int outline,
            ModelCommandRenderer.CrumblingOverlayCommand crumbling, CallbackInfo ci) {
        if (quarry$replacing || !(model instanceof BipedEntityModel<?>)) return;
        int color = Fx.fullBodyTint(state);
        if (color == 0) return;
        quarry$replacing = true;
        try {
            ((RenderCommandQueue)(Object)this).submitModel(model, state, matrices,
                RenderLayers.entityTranslucentEmissive(quarry$flatTexture), 0xF000F0,
                OverlayTexture.DEFAULT_UV, color, null, outline, null);
            ci.cancel();
        } finally {
            quarry$replacing = false;
        }
    }
}
