package quarry.client;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.*;

public interface BladeState {
    void quarry$blade(int blade,boolean first,boolean left);
    static void bind(Object state,ItemStack stack,ItemDisplayContext display,Object holder){
        if(!(state instanceof BladeState target))return;
        target.quarry$blade(0,false,false);
        if(!(holder instanceof PlayerEntity p) || BetaSystem.safe)return;
        boolean diamond=stack.isOf(Items.DIAMOND_SWORD);
        if(!diamond && !stack.isOf(Items.NETHERITE_SWORD))return;
        boolean first=display==ItemDisplayContext.FIRST_PERSON_LEFT_HAND || display==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        if(!first && display!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND && display!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)return;
        boolean left=display==ItemDisplayContext.FIRST_PERSON_LEFT_HAND || display==ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        int model=p==MinecraftClient.getInstance().player?Config.setting("collectionfx",diamond?"diamond":"sword"):
            Presence.outfit(p.getName().getString()).piece(diamond?5:4);
        target.quarry$blade(model,first,left);
    }
    static boolean draw(MatrixStack ps,OrderedRenderCommandQueue queue,int index,boolean first,boolean left,int light,int overlay){
        return CollectionFX.blade(ps,queue,index,first,left,light,overlay);
    }
}
