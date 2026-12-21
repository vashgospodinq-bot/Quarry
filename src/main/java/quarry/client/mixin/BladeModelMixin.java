package quarry.client.mixin;

import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.BladeState;

@Mixin(ItemModelManager.class)
abstract class BladeModelMixin {
    @Inject(method="clearAndUpdate",at=@At("RETURN"),require=1)
    private void quarry$select(ItemRenderState state, ItemStack stack, ItemDisplayContext mode, World world,
                               HeldItemContext owner,int seed,CallbackInfo ci){
        BladeState.bind(state,stack,mode,owner);
    }
}
