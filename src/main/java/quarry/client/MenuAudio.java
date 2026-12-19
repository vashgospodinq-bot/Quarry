package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

final class MenuAudio {
   static void play(String cue) {
      if (!Config.get("uisounds")) return;
      float level=Config.setting("uisounds","volume")/100F;
      if (level<=0) return;
      SoundEvent sound=SoundEvent.of(Identifier.of("quarry_client","ui."+cue));
      MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(sound,1F,level));
   }
}
