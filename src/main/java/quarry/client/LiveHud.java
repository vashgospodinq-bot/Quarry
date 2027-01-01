package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import static java.lang.Math.*;

final class LiveHud {
    private static double speed,health=1,flash,combo;
    private static long last;
    private static int hit;
    static void sample(MinecraftClient mc){
        var p=mc.player;
        if(p==null)return;
        long now=System.nanoTime();
        double dt=min(1,(now-last)*1e-9);last=now;
        speed+=(min(1,sqrt(p.getVelocity().horizontalLengthSquared())*3)-speed)*(1-exp(-9*dt));
        health=clamp(p.getHealth()/max(1,p.getMaxHealth()),0f,1f);
        flash=max(p.hurtTime*.1,flash*exp(-6*dt));
        combo=hit!=Combat.combo?1:combo*exp(-4*dt);hit=Combat.combo;
    }
    static void paint(DrawContext g,int i,int x,int y,int w,int h,int r,int alpha,float focus){
        boolean motion=Config.setting("menustyle","motion")!=3;
        double t=motion?System.nanoTime()*1e-9:0;
        int a=Look.A[i],b=Look.B[i],base=Look.BASE[i-8];
        int tint=Ui.lerp(a,b,(float)(.5+.5*sin(t+x*.01)));
        int offset=min(r,max(1,w/5)),span=w-offset*2;
        Ui.rrect(g,x,y,w,h,r,alpha<<24|(Ui.lerp(base,tint,.04f+.09f*focus)&0xffffff));
        int n=min(span,84);
        for(int k=0;k<n;k++){
            double u=(k+.5)/n,edge=sin(PI*u),v=0,q=0;
            int top=y+1,bot=y+h-1;
            int c=Ui.lerp(a,b,(float)(.5+.5*cos(u*4-t*.93)))&0xffffff;
            switch(i){
                case 14 -> { // silk ribbons
                    q=.5+.5*sin(6*u-t*1.7+1.4*cos(3*u+t));
                    v=.12+.26*q;top+= (int)((1-q)*h*.38);
                }
                case 15 -> { // ECG
                    double phase=t*(1.06+.86*(1-health))-u;phase-=floor(phase);
                    q=exp(-58*phase)+.64*exp(-2600*pow(phase-.14,2));
                    v=.08+.41*q+.22*flash;
                    c=Ui.lerp(c,0xffff4059,(float)flash)&0xffffff;
                }
                case 16 -> { // moving speed ticks
                    double pos=u*6-t*2;
                    q=pow(.5+.5*cos(TAU*pos),4)*(.42+speed*.58);
                    v=.06+.33*q;
                }
                case 17 -> { // constellations
                    q=pow(.5+.5*sin(23*u+t+cos(44*u)),6);
                    v=.09+.18*q+.1*combo;
                }
                default -> { // audio bars
                    double beat=motion&&!Config.get("streamer")&&Media.playing()?BeatClock.phase():t*.7;
                    q=.5+.5*sin(u*24-beat*TAU+sin(t+u*17));
                    v=.07+.21*q;top=bot-(int)((.18+.56*q)*h);
                }
            }
            int l=x+offset+k*span/n,end=x+offset+(k+1)*span/n;
            if(h>4)Ui.gradV(g,l,top,end,bot,c,((int)(alpha*v*edge)<<24)|c);
            int ink=((int)(alpha*min(1,.22+q+.22*focus)*edge)<<24)|c;
            if(i==14&&h>=9){
                int y1=y+(int)((.25+.46*q)*h);
                Ui.fill(g,l,y1,end,y1+1,((int)(alpha*.29*edge)<<24)|c);
            }
            if(i==17){
                if(k%5==0){
                    int yy=y+2+(int)((h-5)*(.5+.38*sin(t*.71+u*13)));
                    Ui.fill(g,l,yy,l+1,yy+1,ink);
                    if(q>.58&&h>9){
                        int dust=((int)(alpha*q*.38*edge)<<24)|c;
                        Ui.fill(g,l-1,yy,l+2,yy+1,dust);Ui.fill(g,l,yy-1,l+1,yy+2,dust);
                    }
                }
            }else if(i!=16||k%3!=0){
                int yy=y+h-1-(int)(edge*q*min(h*.24, i==15?6:i==18?4:2));
                Ui.fill(g,l,yy,end,yy+1,ink);
            }
        }
        Ui.ring(g,x,y,w,h,r,((int)(alpha*(.24+.23*focus+.24*combo))<<24)|(tint&0xffffff));
    }
}
