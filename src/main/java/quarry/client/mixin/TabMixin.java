package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.Config;
import quarry.client.Presence;

@Environment(EnvType.CLIENT)
@Mixin({PlayerListHud.class})
public abstract class TabMixin {
   @org.spongepowered.asm.mixin.Unique private long quarry$start,quarry$last;
   @Inject(method="render",at=@At("HEAD"),cancellable=true,require=0)
   private void quarry$begin(net.minecraft.client.gui.DrawContext g,int w,net.minecraft.scoreboard.Scoreboard scoreboard,net.minecraft.scoreboard.ScoreboardObjective objective,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
      if(quarry.client.PlayerBoard.draw(g,w)){ci.cancel();return;}
      g.getMatrices().pushMatrix();
      long now=System.nanoTime();
      if(now-quarry$last>170000000L)quarry$start=now;
      quarry$last=now;
      if(Config.get("smoothtab")){
         float k=Math.max(0,1-(now-quarry$start)/145000000f);
         g.getMatrices().translate(0,-10*k*k);
      }
   }
   @Inject(method="render",at=@At("RETURN"),require=0)
   private void quarry$end(net.minecraft.client.gui.DrawContext g,int w,net.minecraft.scoreboard.Scoreboard scoreboard,net.minecraft.scoreboard.ScoreboardObjective objective,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
      g.getMatrices().popMatrix();
   }
   @Inject(
      method = {"getPlayerName"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private void quarry$badge(PlayerListEntry info, CallbackInfoReturnable<Text> cir) {
      if(quarry.client.SystemCore.tabFriend(info.getProfile().name()))cir.setReturnValue(Text.literal("★ ").fillStyle(Style.EMPTY.withColor(quarry.client.SystemCore.ink("tabtweaks.color")&0xffffff)).append(cir.getReturnValue()));
      if (Config.get("quarryusers") && Presence.isUser(info.getProfile().name())) {
         Text badge = Text.literal("\u25c6 ").fillStyle(Style.EMPTY.withColor(Config.accent() & 16777215));
         cir.setReturnValue(badge.copy().append((Text)cir.getReturnValue()));
      }
   }
}
