package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import java.util.Comparator;

public final class PlayerBoard {
    private static int page,total;
    private static long stamp;
    public static boolean scroll(double amount){
        var mc=MinecraftClient.getInstance();
        if(mc.currentScreen!=null || !Config.get("fulltab") || !mc.options.playerListKey.isPressed() || total<2 || System.nanoTime()-stamp>350000000L)return false;
        page=Math.floorMod(page-(int)Math.signum(amount),total);return true;
    }
    private static DrawContext tabFrame;
    static boolean covers(DrawContext g){
        boolean visible=tabFrame==g;
        tabFrame=null;
        return visible;
    }
    public static boolean draw(DrawContext g,int width){
        tabFrame=g;
        var mc=MinecraftClient.getInstance();
        if(!Config.get("fulltab") || mc.getNetworkHandler()==null || Config.get("streamer"))return false;
        long now=System.nanoTime();if(now-stamp>350000000L)page=0;stamp=now;
        var entries=mc.getNetworkHandler().getPlayerList().stream()
            .sorted(Comparator.comparing((net.minecraft.client.network.PlayerListEntry e)->!Friends.is(e.getProfile().name())).thenComparing(e->e.getProfile().name(),String.CASE_INSENSITIVE_ORDER)).toList();
        int rows=Math.max(1,(g.getScaledWindowHeight()-66)/15);
        int cols=Math.clamp((entries.size()+rows-1)/rows,1,Math.max(1,(width-12)/145));
        int size=cols*rows;
        total=Math.max(1,(entries.size()+size-1)/size);page=Math.min(total-1,page);
        int left=(width-cols*145)/2;
        LiquidUI.panel(g,left-4,7,cols*145+8,24+Math.min(rows,entries.size())*15,9,0xe210111c);
        Ui.draw(g,mc.textRenderer,"Online  "+entries.size(),left+4,14,-1,false);
        Ui.draw(g,mc.textRenderer,(page+1)+" / "+total,left+cols*145-50,14,Config.uiAccent(),false);
        for(int i=0;i<size && i+page*size<entries.size();i++){
            var e=entries.get(i+page*size);
            String name=e.getProfile().name();
            int x=left+145*(i/rows),y=28+15*(i%rows);
            PlayerSkinDrawer.draw(g,e.getSkinTextures(),x+3,y,11);
            Ui.draw(g,mc.textRenderer,Ui.trim(mc.textRenderer,name,92),x+18,y+2,SystemCore.tabFriend(name)?SystemCore.ink("tabtweaks.color"):Friends.is(name)?0xff72f4c6:-1,false);
            Ui.draw(g,mc.textRenderer,String.valueOf(e.getLatency()),x+115,y+2,0xffbbc2d8,false);
        }
        return true;
    }
}
