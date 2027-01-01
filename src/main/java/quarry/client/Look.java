package quarry.client;

/** Shared presentation presets. IDs 0..2 remain compatible with existing profiles. */
final class Look {
    static final String[] NAMES={"OLD","NEW","Minimalism","Liquid","Obsidian","Frost","OLED","Iris","Opal","Sakura","Carbon","Lagoon","Solar","Velvet","Silk","Pulse","Velocity","Stardust","Equalizer"};
    static final String[] MENU=new String[NAMES.length+1];
    static { MENU[0]="Как HUD"; System.arraycopy(NAMES,0,MENU,1,NAMES.length); }
    static boolean inMenu;
    static int compare=-1;
    static int menuId(){if(compare>=0)return compare;int skin=Config.setting("menustyle","skin");return skin==0?Config.setting("hudscale","edition"):skin-1;}
    static int id(){return inMenu?menuId():Config.setting("hudscale","edition");}
    static final int[] A={0xff9f8cff,0xff8abaff,0xffdce3f0,0xff9adfff,0xffac68ff,0xff84dafa,0xffdadbe2,0xffa58aff,0xff8beeff,0xffff9ab8,0xffc9f879,0xff4cf7c6,0xffffcf75,0xffbd89ff,0xff7cecff,0xffff5886,0xffcdff6c,0xffb394ff,0xffffbc52};
    static final int[] B={0xffe29aff,0xff80efdf,0xff878d9a,0xff6763ff,0xff7533bc,0xffeefaff,0xffffffff,0xff64daff,0xffe3a0ff,0xffffdeac,0xff6ae3ae,0xff489cff,0xffff7059,0xffff59ae,0xffbd80ff,0xffffb392,0xff21d9bd,0xff5be5ff,0xffff46aa};
    static final int[] BASE={0xde15172e,0xf523101e,0xfc10141a,0xea03242f,0xf4271712,0xf51c0c2a,0xe40b162b,0xed22121e,0xe8101b19,0xef100e26,0xe8211021};
    static int tone(int i,double phase){
        float mix=Config.setting("menustyle","motion")==3?.42f:(float)(.5+.5*Math.sin(Config.themePhase()+phase));
        return Ui.lerp(A[i],B[i],mix);
    }
    static int radius(){return switch(id()){case 14->16;case 15->8;case 16->4;case 17->12;case 18->7;case 8->12;case 9->17;case 10->3;case 11->9;case 12->6;default->14;};}
    static void panel(net.minecraft.client.gui.DrawContext g,int x,int y,int w,int h,int radius,int alpha,float level){
        if(w<2||h<2)return;
        int i=id(), r=Math.clamp(radius,0,Math.min(w,h)/2);
        if(i>=14){LiveHud.paint(g,i,x,y,w,h,r,alpha,level);return;}
        int color=tone(i,x*.012+y*.015);
        int bg=Ui.lerp(BASE[i-8],color,.025f+level*.116f);
        Ui.rrect(g,x,y,w,h,r,(alpha<<24)|(bg&0xffffff));
        int span=w-2*r;
        for(int k=0;k<Math.min(36,span);k++){
            int n=Math.min(36,span);
            double t=(k+.5)/n;
            int c=tone(i,t*3.8+y*.016)&0xffffff;
            int left=x+r+k*span/n,right=x+r+(k+1)*span/n;
            int strength=(int)(alpha*(.05+.18*level)*Math.sin(t*Math.PI));
            boolean bottom=i==11||i==13;
            if(i!=10)Ui.gradV(g,left,y+1,right,y+h-1,bottom?c:c|(strength<<24),bottom?c|(strength<<24):c);
            if(i==8||i==12||i==11){
                int line=bottom?y+h-1:y;
                Ui.fill(g,left,line,right,line+1,((int)(alpha*.75*Math.sin(t*Math.PI))<<24)|c);
            }
        }
        Ui.ring(g,x,y,w,h,r,((int)(alpha*(.19+.32*level))<<24)|(color&0xffffff));
        if(i==10&&h>9)Ui.rrect(g,x+1,y+4,2,h-8,1,color);
        if(i==9&&w>25)Ui.rrect(g,x+w/2-6,y,12,1,0,color);
        if(i==13&&w>24&&h>14)Ui.ring(g,x+2,y+2,w-4,h-4,Math.max(0,r-2),0x23ffb3de);
    }
    static boolean compact(){return id()>=2;}
    static boolean glass(){return Config.get("liquidui")||id()==3;}
    static int surface(int original){
        if(id()>=8)return BASE[id()-8];
        return switch(id()){
            case 1 -> inMenu?0xeb10243b:original;
            case 3 -> 0xb2141730;
            case 4 -> 0xfa0e0918;
            case 5 -> 0xe321364e;
            case 6 -> 0xff000000;
            case 7 -> 0xed121226;
            default -> original;
        };
    }
    static int accent(int original){
        if(id()>=8)return tone(id(),0);
        return switch(id()){
            case 1 -> inMenu?0xff80efdf:original;
            case 4 -> 0xffac68ff;
            case 5 -> 0xff84dafa;
            case 6 -> 0xffdadbe2;
            case 7 -> Iris.hue(0);
            default -> original;
        };
    }
}
