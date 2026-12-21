package quarry.client.mixin;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.ItemPickupAnimationS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ClientPlayNetworkHandler.class)
abstract class PickupMixin {
   @Inject(method="onEntityStatus",at=@At("TAIL"))
   private void quarry$status(net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket packet,CallbackInfo ci){quarry.client.AuroraHud.pop(packet);quarry.client.Armory.status(packet);}
   @Inject(method="onItemPickupAnimation",at=@At("HEAD"))
   private void quarry$pickup(ItemPickupAnimationS2CPacket packet,CallbackInfo ci){quarry.client.AuroraHud.pickup(packet);}

   @Inject(method="onEntityDamage",at=@At("TAIL"))
   private void quarry$direction(net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket packet,CallbackInfo ci){
      quarry.client.PulseHud.damage(packet);
   }
}
