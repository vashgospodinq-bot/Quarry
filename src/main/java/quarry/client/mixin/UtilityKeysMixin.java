package quarry.client.mixin;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Utility;

@Mixin(Keyboard.class)
abstract class UtilityKeysMixin {
   @Inject(method="onChar",at=@At("HEAD"),cancellable=true)
   private void quarry$char(long window,net.minecraft.client.input.CharInput input,CallbackInfo ci){
      if(Utility.character(input.codepoint()))ci.cancel();
   }
   @Inject(method="onKey",at=@At("HEAD"),cancellable=true)
   private void quarry$key(long window,int action,KeyInput input,CallbackInfo ci){
      if(action==0)Utility.release21(input.key());
      if(action!=0 && Utility.key(input,action==1))ci.cancel();
   }
}
