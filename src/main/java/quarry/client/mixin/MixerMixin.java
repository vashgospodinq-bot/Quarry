package quarry.client.mixin;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.Config;

@Mixin(SoundSystem.class)
abstract class MixerMixin {
   @Inject(method="getAdjustedVolume(Lnet/minecraft/client/sound/SoundInstance;)F",at=@At("RETURN"),cancellable=true)
   private void quarry$mix(SoundInstance sound,CallbackInfoReturnable<Float> ci){
      if(quarry.client.SystemCore.on("sound_reducer")){
         String id=sound.getId().getPath();
         if(id.contains("splash")||id.contains("explode")||id.contains("totem"))ci.setReturnValue(ci.getReturnValueF()*(float)quarry.client.SystemCore.num("sound_reducer.volume"));
      }
      if(!Config.get("soundmix"))return;
      String path=sound.getId().getPath();
      String key=path.startsWith("weather.rain")?"rain":path.contains("portal")?"portal":
         path.contains("explode") || path.contains("explosion")?"blast":
         switch(sound.getCategory()){case HOSTILE,NEUTRAL,AMBIENT->"mobs";default->null;};
      if(key!=null)ci.setReturnValue(ci.getReturnValueF()*Config.setting("soundmix",key)*.01F);
   }
}
