package quarry.client.mixin;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.Utility;

@Mixin(ClientPlayerEntity.class)
abstract class DropMixin {
   @Inject(method="dropSelectedItem",at=@At("HEAD"),cancellable=true)
   private void quarry$lock(boolean all,CallbackInfoReturnable<Boolean> ci){
      if(Utility.locked(((ClientPlayerEntity)(Object)this).getInventory().getSelectedSlot())||Utility.preventDrop(((ClientPlayerEntity)(Object)this).getMainHandStack()))ci.setReturnValue(false);
   }
}
