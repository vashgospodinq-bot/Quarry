package quarry.client.mixin;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Utility;

@Mixin(HandledScreen.class)
abstract class InventoryMixin {
   @org.spongepowered.asm.mixin.Unique private final long quarry$opened=System.nanoTime();
   @Shadow protected Slot focusedSlot;
   @Inject(method="drawSlot",at=@At("HEAD"))
   private void quarry$back(DrawContext g,Slot slot,int mx,int my,CallbackInfo ci){Utility.back(g,slot,slot==focusedSlot);}
   @Inject(method="drawSlot",at=@At("RETURN"))
   private void quarry$slot(DrawContext g,Slot slot,int mx,int my,CallbackInfo ci){Utility.slot(g,slot);}
   @Inject(method="renderMain",at=@At("RETURN"))
   private void quarry$focus(DrawContext g,int mx,int my,float pt,CallbackInfo ci){Utility.focus(focusedSlot);g.getMatrices().popMatrix();}

   @Inject(method="renderMain",at=@At("HEAD"))
   private void quarry$frame(DrawContext g,int mx,int my,float pt,CallbackInfo ci){
      if(quarry.client.Config.get("christmas") && quarry.client.Config.setting("christmas","inv_snow")==1)
         quarry.client.Snow.render(g,g.getScaledWindowWidth(),g.getScaledWindowHeight(),quarry.client.Config.budget(quarry.client.Config.setting("christmas","density")));
      g.getMatrices().pushMatrix();
      if(quarry.client.Config.get("smoothcontainers")){
         float k=Math.max(0f,1-(System.nanoTime()-quarry$opened)/180000000f);
         g.getMatrices().translate(0,8*k*k*k);
      }
   }
}
