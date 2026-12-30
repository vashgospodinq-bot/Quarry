package quarry.client;

import net.minecraft.client.gui.DrawContext;

/** Geometry is shared between the renderer and pointer tests. */
final class Petal {
    static int radius(){
        if(Look.id()>=8)return Look.radius();
        if(Iris.on())return 11;
        return switch(Config.setting("menustyle","curve")){case 1->18;case 2->10;default->15;};
    }
    static boolean inside(double x,double y,int w,int h,int radius){
        if(x<0||x>=w||y<0||y>=h)return false;
        double r=Math.min(radius,Math.min(w,h)*.5);
        double dx=Math.max(0,Math.abs(x-w*.5)-(w*.5-r)),dy=Math.max(0,Math.abs(y-h*.5)-(h*.5-r));
        return dx*dx+dy*dy<=r*r;
    }
    static void shell(DrawContext g,int x,int y,int w,int h,int r,int ink,int opacity){
        if(Look.id()>=8){Look.panel(g,x,y,w,h,Math.min(r,Look.radius()),opacity,.24f);return;}
        if(Iris.on()){Iris.panel(g,x,y,w,h,Math.min(r,14),opacity,.32F);return;}
        int base=Look.surface(0xf00e0e1c);
        int c=(Math.min(base>>>24,opacity)<<24)|(Ui.lerp(base,ink,.043F)&0xffffff);
        LiquidUI.panel(g,x,y,w,h,r,c);
        Ui.ring(g,x,y,w,h,r,0x34ffffff);
        int span=Math.max(1,w-2*r);
        for(int i=0;i<16;i++){
            int left=x+r+span*i/16;
            g.fill(left,y,x+r+span*(i+1)/16,y+1,(int)(74*Math.sin(Math.PI*(i+.5)/16))<<24|(ink&0xffffff));
        }
    }
    static void tile(DrawContext g,int x,int y,int w,int tint,int opacity,float level,float hover,boolean focus){
        int r=radius(),base=Look.surface(0xff141420);
        if(Look.id()>=8){
            float levelNow=Math.min(1,level*.65f+hover*.35f+(focus?.4f:0));
            Look.panel(g,x,y,w,37,r,Math.max(148,opacity),levelNow);
            Ui.rrect(g,x+5,y+7,23,23,Math.min(11,r),((int)(21+42*levelNow)<<24)|(Look.accent(tint)&0xffffff));
            if(focus)Ui.ring(g,x,y,w,37,r,Look.accent(tint));
            return;
        }
        if(Iris.on()){
            float emphasis=Math.min(1,level*.63F+hover*.37F+(focus?.35F:0F));
            Iris.panel(g,x,y,w,37,r,Math.max(148,opacity),emphasis);
            Ui.rrect(g,x+5,y+7,23,23,8,((int)(19+42*emphasis)<<24)|(tint&0xffffff));
            if(focus)Ui.ring(g,x,y,w,37,r,Ui.lerp(tint,-1,.4F));
            return;
        }
        int hue=Ui.lerp(base,tint,.032F+level*.176F+hover*.10F);
        int bg=Math.min(base>>>24,Math.max(148,opacity))<<24|(hue&0xffffff);
        LiquidUI.panel(g,x,y,w,37,r,bg);
        int edge=Ui.lerp(0x27ffffff,0xa8000000|(tint&0xffffff),Math.min(1,level*.58F+hover*.8F));
        Ui.ring(g,x,y,w,37,r,focus?Ui.lerp(tint,-1,.5F):edge);
        Ui.rrect(g,x+5,y+7,23,23,11,((int)(27+47*level+22*hover)<<24)|(tint&0xffffff));
        if(level>.02F)Ui.ring(g,x+5,y+7,23,23,11,((int)(90*level)<<24)|(tint&0xffffff));
        if(hover>.02F)Ui.themeBand(g,x+w/2-18,y+35,36,1,0,Config.theme(),hover*.85F);
    }
}
