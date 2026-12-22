package quarry.client.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(net.minecraft.entity.LivingEntity.class)
public interface SystemJumpAccess {
    @Accessor("jumpingCooldown") int system$getJump();
    @Accessor("jumpingCooldown") void system$setJump(int value);
}
