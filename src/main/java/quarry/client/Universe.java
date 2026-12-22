package quarry.client;

import net.minecraft.client.gui.DrawContext;
import static java.lang.Math.*;

final class Universe {
    static final String[] titles={"Orbit","Frost","Sakura"};
    static int scene,emote=-1;
    static void ribbons(DrawContext g,int x,int y,int w,int h,double t){
        for(int i=0;i<w;i+=4){
            double u=i/(double)w;
            int v=(int)(h*(.29+.105*sin(u*6+t*.58)+.037*sin(u*19-t)));
            int rgb=Config.themeColor(Config.theme(),u*6+t*.5)&0xffffff;
            g.fillGradient(x+i,y,x+i+min(4,w-i),y+v,rgb,0x65000000|rgb);
            g.fillGradient(x+i,y+v,x+i+min(4,w-i),y+v+h/7,0x65000000|rgb,rgb);
        }
    }
    static void draw(DrawContext g,int x,int y,int w,int h){
        double t=System.nanoTime()*1e-9;
        int cx=x+w/2,base=y+h-40;
        int color=scene==0?Config.uiAccent()&0xffffff:scene==1?0x76dfff:0xff97cb;
        g.enableScissor(x+4,y+4,x+w-4,y+h-4);
        g.fillGradient(x,y,x+w,y+h,0xff0c0e22,0x83000000|color);
        if(scene==0){
            for(int i=0;i<4;i++){
                int radius=max(4,w/(10+6*i)),px=cx+(int)(w*.38*sin(t*.13+i*2.2));
                int py=y+(int)(h*(.24+.13*cos(t*.16+i*2.2)));
                Ui.rrect(g,px-radius,py-radius,2*radius,2*radius,radius,0x80000000|color);
                Ui.rrect(g,px-radius+2,py-radius+2,2*radius-3,2*radius-3,radius-2,0xff232039);
                Ui.ring(g,px-radius*2,py-radius/4,4*radius,max(4,radius/2),radius/4,0x88949cfe);
            }
        }else if(scene==1){
            ribbons(g,x,y,w,h,t);
            for(int i=0;i<17;i++){
                int px=x+i*w/16,n=(int)(h*(.12+.30*Gfx.rnd(i,13)));
                for(int j=0;j<10;j++){
                    int r=1+j*n/46;
                    Ui.fill(g,px-r,base-n+j*n/10,px+r,base-n+(j+1)*n/10+1,0xff14263e);
                    Ui.fill(g,px-r,base-n+j*n/10,px+r,base-n+j*n/10+1,0x78c8efff);
                }
            }
        }else{
            for(int side:new int[]{x,x+w-4}){
                Ui.fill(g,side-4,y+h/4,side+7,base,0xff382139);
                for(int i=0;i<24;i++){
                    int r=max(4,w/15),px=side+(int)(sin(i*7)*w*.22),py=y+(int)(h*(.18+.11*cos(i*2.1)));
                    Ui.rrect(g,px-r,py-r,r*2,r*2,r,0x88482347|(i%3)*0x331429);
                }
            }
        }
        for(int i=0;i<65;i++){
            double a=i*55.64+t*.32;
            int px=x+(int)(w*Gfx.rnd(i,2)+8*sin(a));
            int py=y+(int)(h*((Gfx.rnd(i,6)+(scene==0?0:t*(.043+.056*Gfx.rnd(i,4))))%1));
            int size=scene==2?3:1+i%2;
            Ui.fill(g,px,py,px+size,py+size,((int)(142+100*cos(a*4))<<24)|(scene==2?0xffb3df:0xeff8ff));
        }
        for(int j=0;j<6;j++){
            int r=(int)(w*(.43-.06*j)),v=max(4,r/5);
            Ui.rrect(g,cx-r,base-v,2*r,2*v,v,0x1b000000|color);
            Ui.ring(g,cx-r,base-v,2*r,2*v,v,(j==0?0xca000000:0x54000000)|color);
        }
        for(int j=0;j<28;j++){
            double a=t*.45+j*TAU/28;
            int px=cx+(int)(w*.42*cos(a)),py=base+(int)(w*.078*sin(a));
            Ui.fill(g,px,py,px+2,py+2,0xdfffffff);
        }
        g.disableScissor();
    }
}
