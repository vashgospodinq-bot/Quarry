package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({InGameHud.class})
public abstract class CrosshairMixin {
   @Inject(
      method = {"renderCrosshair"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void quarry$hideCrosshair(DrawContext graphics, RenderTickCounter delta, CallbackInfo ci) {
      if (Config.get("crosshair") || Config.get("reticlelab")) {
         ci.cancel();
      }
   }
   @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
      method="renderHotbar",
      at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"),
      require=0)
   private void quarry$bar(DrawContext g,com.mojang.blaze3d.pipeline.RenderPipeline pipeline,
                           net.minecraft.util.Identifier id,int x,int y,int w,int h,
                           com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
      if(!quarry.client.PrismBar.decorate(g,id.getPath(),x,y,w,h))original.call(g,pipeline,id,x,y,w,h);
   }

   @Inject(method="renderHealthBar",at=@At("HEAD"),cancellable=true)
   private void quarry$health(DrawContext g,net.minecraft.entity.player.PlayerEntity p,int x,int y,int rows,int regen,float max,int hp,int shown,int absorb,boolean blink,CallbackInfo ci){
      if(quarry.client.SystemCore.on("cleanhud")&&quarry.client.SystemCore.yes("cleanhud.health")||quarry.client.PulseHud.life(g))ci.cancel();
   }
   @Inject(method="renderFood",at=@At("HEAD"),cancellable=true)
   private void quarry$food(DrawContext g,net.minecraft.entity.player.PlayerEntity p,int x,int y,CallbackInfo ci){
      if(quarry.client.SystemCore.on("cleanhud")&&quarry.client.SystemCore.yes("cleanhud.food")||quarry.client.PulseHud.hunger(g))ci.cancel();
   }
   @Inject(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At("HEAD"),cancellable=true)
   private void quarry$board(DrawContext g,net.minecraft.scoreboard.ScoreboardObjective o,CallbackInfo ci){
      if(quarry.client.SystemCore.hide("scoreboard")||quarry.client.PulseHud.score(g,o))ci.cancel();
   }
   @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="renderHotbarItem")
   private void quarry$zoom(DrawContext g,int x,int y,RenderTickCounter tick,net.minecraft.entity.player.PlayerEntity player,
                             net.minecraft.item.ItemStack stack,int seed,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
      boolean zoom=Config.get("barmagnify")&&!stack.isEmpty()&&stack==player.getMainHandStack();
      if(zoom){
         float f=Config.setting("barmagnify","size")*.01F;
         var m=g.getMatrices();m.pushMatrix();m.translate(x+8F,y+16F);m.scale(f,f);m.translate(-x-8F,-y-16F);
      }
      try{original.call(g,x,y,tick,player,stack,seed);}
      finally{if(zoom)g.getMatrices().popMatrix();}
   }
}
