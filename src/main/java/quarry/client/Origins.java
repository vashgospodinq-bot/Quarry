package quarry.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import static java.lang.Math.*;

final class Origins extends Screen {
    static boolean pending;
    private long start;
    private final Screen parent;
    Origins(Screen parent){super(Text.literal("46 KB"));this.parent=parent;}
    @Override public boolean shouldPause(){return false;}
    @Override public void close(){client.setScreen(parent);}
    @Override public void renderBackground(DrawContext g,int x,int y,float dt){}
    private void label(DrawContext g,String s,double cy,float size,double amount){
        float scale=min(size,width*.9F/max(1,Ui.width(textRenderer,s,true)));
        Ui.text(g,textRenderer,s,(width-round(scale*Ui.width(textRenderer,s,true)))/2,(int)(cy-scale*4.5),
                ((int)(255*clamp(amount,0.,1.))<<24)|0xf6f3ff,scale,true,false);
    }
    @Override public void render(DrawContext g,int mx,int my,float dt){
        if(start==0)start=System.nanoTime();
        double t=(System.nanoTime()-start)*1.e-9;
        if(Config.setting("menustyle","motion")==3)t=6.8;
        int cx=width/2,cy=height/2,d=min(width,height);
        g.fillGradient(0,0,width,height,0xff070618,0xff1c1133);
        OrbitScene.stars(g,0,0,max(1,width),max(1,height),t,145);
        double burst=clamp((t-2.25)/1.65,0.,1.);
        double curve=burst*burst*(3-2*burst);
        if(curve>.01)OrbitScene.draw(g,cx+(int)((mx-cx)*.05),cy-(int)(d*.119),max(4,(int)(d*.93*curve)),t);
        for(int i=0;i<46;i++){
            double a=i*2.39996+.13*t+curve*.72,r=d*(.31+.024*sin(i+t))* (1+curve*i*.053);
            int x=cx+(int)(r*cos(a)),y=cy+(int)(r*sin(a)*(1-.28*curve));
            int size=max(1,(int)(d*(.006+.005*sin(i*5.+t))));
            Ui.rrect(g,x,y,size,size,1,Iris.hue(i*.092));
        }
        if(t<3){
            double f=clamp(t*2.,0.,1.)*clamp(3.-t,0.,1.);
            label(g,"46 КБ",cy,d*.013F,f);
            label(g,"С этого всё началось",cy+d*.114,d*.0035F,f);
        }else{
            label(g,"QUARRY",cy+.182*d,d*.011F,curve);
            label(g,"V  I  S  U  A  L  S",cy+.271*d,d*.003F,curve);
            label(g,"Н О В А Я    Э Р А",cy+.374*d,d*.0034F,(t-4.8)*1.5);
        }
        Ui.draw(g,textRenderer,"ESC",10,height-17,0x99d9d1ff,false);
    }
}
