package quarry.client.mixin;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Utility;

@Mixin(ClientPlayerInteractionManager.class)
abstract class ThrowMixin {
   @Inject(method="clickSlot",at=@At("HEAD"),cancellable=true)
   private void quarry$lock(int sync,int slot,int button,SlotActionType type,PlayerEntity p,CallbackInfo ci){
      if(type==SlotActionType.THROW && slot>=0 && slot<p.currentScreenHandler.slots.size()
         && Utility.protectedSlot(p.currentScreenHandler.getSlot(slot)))ci.cancel();
   }
}
