package quarry.client;

import net.minecraft.client.gui.DrawContext;
import static java.lang.Math.*;

final class PredScene {
    private static final int[] SKY={0xff250f41,0xff031734,0xff090520,0xff04091e};
    private static final int[] HAZE={0xffff814f,0xff68dedf,0xffa62486,0xff6262bf};
    static void draw(DrawContext g,int w,int h,int mode,double t){
        int m=clamp(mode-3,0,3),horizon=h*3/5;
        g.fillGradient(0,0,w,horizon,SKY[m],HAZE[m]);
        OrbitScene.stars(g,0,0,w,horizon,t,128);
        int r=max(10,min(w,h)/7),cx=m==2?w/2:w*3/4,cy=m==3?h/4:horizon-r;
        if(m==1){
            for(int x=0;x<w;x+=3){
                int y=(int)(h*(.21+.06*sin(x*.013+t*.25)+.035*sin(.043*x+t*.4)));
                g.fillGradient(x,y-h/6,x+3,y,0x0011ffbb,0x8811ffbb);
                g.fillGradient(x,y,x+3,y+h/12,0x8811ffbb,0x0011ffbb);
            }
        }else for(int i=-r;i<=r;i++){
            if(m==2&&i>0&&(i%7)<3)continue;
            int d=(int)sqrt(r*r-i*i);
            int col=m==3?0xffdfebff:Ui.lerp(0xfffff2a2,0xffff4088,(i+r)/(2F*r));
            g.fill(cx-d,cy+i,cx+d,cy+i+1,col);
        }
        for(int layer=0;layer<3;layer++){
            int color=Ui.lerp(HAZE[m],SKY[m],.56F+.18F*layer);
            for(int x=0;x<w;x+=3){
                double u=x*6./w+t*.029*(1+layer)+layer*4;
                double peak=abs(sin(u)+.49*sin(3*u)+.24*sin(7*u));
                int y=horizon-(int)(h*(.19-layer*.045)*peak);
                if(m==2)y=horizon-(int)(h*.26*abs(x*2./w-1)*(.5+peak));
                g.fill(x,y,x+3,horizon,color);
                if(m==1&&peak>1)g.fill(x,y,x+3,y+max(1,(horizon-y)/9),0x80ddffff);
            }
        }
        g.fillGradient(0,horizon,w,h,Ui.lerp(HAZE[m],SKY[m],.56F),SKY[m]);
        if(m==2){
            for(int i=0;i<20;i++){
                int y=horizon+(int)((h-horizon)*pow((i+t*2)%20/20.,2));
                g.fill(0,y,w,y+1,0x9ef766ff);
            }
            for(int j=0;j<h-horizon;j++){
                int y=horizon+j;
                for(int i=-7;i<=7;i++){
                    int span=max(1,8*(h-horizon)),x=w/2+w*i*j/span,next=w/2+w*i*(j+1)/span;
                    if(x>=0&&x<w)g.fill(min(x,next),y,max(x,next)+1,y+1,0x90568aff);
                }
            }
        }else for(int j=0;j<124;j++){
            int y=horizon+(int)((h-horizon)*Gfx.rnd(j,1));
            int x=cx+(int)(r*(Gfx.rnd(j,7)-.5)*1.8+sin(t+j)*r*.15);
            g.fill(x,y,x+2+(int)(r*.45*Gfx.rnd(j,3)),y+1,0x42fff4de);
        }
    }
}
