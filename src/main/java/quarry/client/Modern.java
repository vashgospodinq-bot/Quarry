package quarry.client;

import net.minecraft.client.gui.DrawContext;

final class Modern {
    private static final boolean bundled=Modern.class.getResource("/assets/quarry_client/textures/gui/hud/heart.png")!=null;
    static void icon(DrawContext g,String asset,int x,int y,int size,int color,int fallback){
        if(bundled)Ui.tex(g,asset,x,y,size,size,64,color);
        else Ui.symbol(g,fallback,x,y,size,color);
    }
    static void panel(DrawContext g,int x,int y,int w,int h,int accent,int alpha){
        int radius=Math.min(7,Math.min(w,h)/2);
        int ink=alpha<<24|0x111116;
        if(Config.get("liquidui"))LiquidUI.lens(g,x,y,w,h,radius,ink,false);
        else Ui.rrect(g,x,y,w,h,radius,ink);
        Ui.ring(g,x,y,w,h,radius,(alpha/7<<24)|0xffffff);
        if(h>=32 && w>=52){
            Ui.rrect(g,x+2,y+2,w-4,16,5,(alpha/7<<24)|(accent&0xffffff));
            Ui.fill(g,x+6,y+18,x+w-6,y+19,0x19ffffff);
        }
    }
    static boolean glyph(DrawContext g,String id,int x,int y,int color){
        String asset=switch(id){
            case "contacts","ally","betternear"->"player";
            case "activebinds"->"keybinds";
            case "armor"->"armor";
            case "combat","clock","afktimer","tnttimer"->"clock";
            case "acc","reach","combo","crits"->"target";
            case "totemstock","dmg","dps"->"heart";
            default->null;
        };
        if(asset==null || !bundled)return false;
        Ui.tex(g,"hud/"+asset,x,y,10,10,64,color);return true;
    }
}
