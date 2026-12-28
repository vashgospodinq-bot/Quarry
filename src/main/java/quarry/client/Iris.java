package quarry.client;

import net.minecraft.client.gui.DrawContext;

/** Shared spatial phase keeps adjacent highlights continuous as panels move. */
final class Iris {
    private static final int[] PEARL={0xffa58aff,0xff737dff,0xff64daff,0xffb6afff,0xffea90dd};
    private static long frame;
    private static double wave;
    static boolean on(){return Look.id()==7;}
    static int hue(double position){
        long tick=System.nanoTime()/16666667L;
        if(tick!=frame){
            frame=tick;
            wave=Config.setting("menustyle","motion")==3?0:tick%960*5./960;
        }
        double k=wave+position;
        int i=(int)Math.floor(k),j=Math.floorMod(i,5);
        float u=(float)(k-i);
        return Ui.lerp(PEARL[j],PEARL[(j+1)%5],u*u*(3-2*u));
    }
    static void panel(DrawContext g,int x,int y,int w,int h,int radius,int alpha,float active){
        if(w<=0||h<=0)return;
        int r=Math.max(0,Math.min(Math.min(w,h)/2,radius));
        double phase=x*.006+y*.008;
        int tint=hue(phase),end=hue(phase+1.42);
        int a=Math.clamp(alpha,0,255)<<24;
        int base=Ui.lerp(0xff0b0c1b,tint,.042F+active*.089F);
        Ui.rrect(g,x,y,w,h,r,a|(base&0xffffff));
        int span=w-2*r;
        if(span>0){
            int n=Math.min(28,span);
            for(int i=0;i<n;i++){
                double u=(i+.5)/n;
                int left=x+r+span*i/n,right=x+r+span*(i+1)/n;
                int color=hue(phase+1.74*u);
                double shine=Math.pow(Math.sin(Math.PI*u),1.5);
                double lobe=.5+.5*Math.sin(phase*2+u*5+wave*Math.PI*.4);
                int strength=(int)(alpha*(.068+.18*active)*shine*(.46+.54*lobe));
                Ui.gradV(g,left,y+1,right,y+h-1,(strength<<24)|(color&0xffffff),color&0xffffff);
                Ui.fill(g,left,y,right,y+1,((int)(alpha*shine*(.26+.44*active))<<24)|(color&0xffffff));
            }
        }
        Ui.ring(g,x,y,w,h,r,((int)(alpha*(.19+.36*active))<<24)|(Ui.lerp(tint,end,.43F)&0xffffff));
    }
}
