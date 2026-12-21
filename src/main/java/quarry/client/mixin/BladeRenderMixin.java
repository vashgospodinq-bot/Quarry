package quarry.client.mixin;

import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.BladeState;

@Mixin(ItemRenderState.class)
abstract class BladeRenderMixin implements BladeState {
    @Unique private int quarry$model;
    @Unique private boolean quarry$first,quarry$left;
    public void quarry$blade(int id,boolean first,boolean left){
        quarry$model=id;quarry$first=first;quarry$left=left;
    }
    @Inject(method="clear",at=@At("HEAD"),require=1)
    private void quarry$reset(CallbackInfo ci){quarry$model=0;}
    @Inject(method="render",at=@At("HEAD"),cancellable=true,require=1)
    private void quarry$draw(MatrixStack ps,OrderedRenderCommandQueue queue,int light,int overlay,int outline,CallbackInfo ci){
        if(quarry$model>0 && BladeState.draw(ps,queue,quarry$model,quarry$first,quarry$left,light,overlay))ci.cancel();
    }
}
