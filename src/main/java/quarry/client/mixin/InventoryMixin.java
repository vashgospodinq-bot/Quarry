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
   @Shadow protected Slot focusedSlot;
   @Inject(method="drawSlot",at=@At("HEAD"))
   private void quarry$back(DrawContext g,Slot slot,int mx,int my,CallbackInfo ci){Utility.back(g,slot,slot==focusedSlot);}
   @Inject(method="drawSlot",at=@At("TAIL"))
   private void quarry$slot(DrawContext g,Slot slot,int mx,int my,CallbackInfo ci){Utility.slot(g,slot);}
   @Inject(method="renderMain",at=@At("RETURN"))
   private void quarry$focus(DrawContext g,int mx,int my,float pt,CallbackInfo ci){Utility.focus(focusedSlot);}

   @Shadow protected int x;
   @Shadow protected int y;
   @Shadow protected int backgroundWidth;
   @Shadow protected int backgroundHeight;
   @Inject(method="renderMain",at=@At("HEAD"))
   private void quarry$frame(DrawContext g,int mx,int my,float pt,CallbackInfo ci){
      quarry.client.PulseHud.inventory(g,x,y,backgroundWidth,backgroundHeight);
   }
}
