package quarry.client.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(net.minecraft.client.MinecraftClient.class)
public interface SystemUseAccess {
    @Accessor("itemUseCooldown") int system$getUse();
    @Accessor("itemUseCooldown") void system$setUse(int value);
}
