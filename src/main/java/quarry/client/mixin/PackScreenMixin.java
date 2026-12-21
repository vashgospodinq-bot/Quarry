package quarry.client.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarry.client.Config;
import quarry.client.PulseHud;

@Mixin(InventoryScreen.class)
abstract class PackScreenMixin extends HandledScreen<PlayerScreenHandler> {
    protected PackScreenMixin(PlayerScreenHandler handler,PlayerInventory inventory,Text title){
        super(handler,inventory,title);
    }

    @Inject(method="drawBackground",at=@At("HEAD"),cancellable=true)
    private void quarry$background(DrawContext g,float delta,int mx,int my,CallbackInfo ci){
        if(!Config.get("packstyle"))return;
        PulseHud.inventory(g,x,y,backgroundWidth,backgroundHeight,mx,my);
        ci.cancel();
    }

    @Inject(method="drawForeground",at=@At("HEAD"),cancellable=true)
    private void quarry$labels(DrawContext g,int mx,int my,CallbackInfo ci){
        if(Config.get("packstyle"))ci.cancel();
    }
}
