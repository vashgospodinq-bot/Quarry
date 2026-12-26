package quarry.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import static java.lang.Math.*;

/** Local three-lane arcade. Never touches player controls or world state. */
final class NightRun extends Screen {
    private final Screen parent;
    private static int best;
    private int lane,points,lives=3,next;
    private double offset,travel,flash;
    private long clock;
    private boolean running;
    NightRun(Screen parent){super(Text.literal("Nightrun"));this.parent=parent;}
    @Override public void close(){client.setScreen(parent);}
    @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
    private void act(int side){
        if(!running){
            clock=System.nanoTime();running=true;lane=points=next=0;
            flash=offset=travel=0;lives=3;
        }
        lane=clamp(lane+side,-1,1);
    }
    private int barrier(int i){return floorMod(i*31+(i*i>>2)+2,3)-1;}
    private int crystal(int i){return (barrier(i)+2+(i&1))%3-1;}
    private void text(DrawContext g,String s,int y,float size,int color){
        Ui.text(g,textRenderer,s,width/2-round(size*Ui.width(textRenderer,s,true)/2),y,color,size,true,false);
    }
    @Override public void render(DrawContext g,int mx,int my,float delta){
        long now=System.nanoTime();
        double dt=clamp((now-clock)*1e-9,0.,.055);clock=now;
        if(running){
            flash=max(0,flash-dt);
            offset+=(lane-offset)*(1-exp(-18*dt));
            travel+=dt*min(2.35,.9+next*.033);
            if(travel>=next+1.6){
                if(abs(offset-barrier(next))<.54){lives--;flash=.22;MenuAudio.play("close");}
                else if(abs(offset-crystal(next))<.48){points+=5;MenuAudio.play("tap");}
                points++;next++;best=max(points,best);
                if(lives==0)running=false;
            }
        }
        int mid=width/2,h=height*2/5,span=min(width/5,height/2);
        g.fillGradient(0,0,width,height,0xff06031f,0xff552586);
        OrbitScene.stars(g,0,0,width,h,now*1e-9,95);
        OrbitScene.draw(g,mid,h*2/3,h*2,now*1e-9);
        g.fillGradient(0,h,width,height,0xff471b62,0xff06061b);
        for(int y=h;y<height;y++){
            double k=(y-h)/(.41*height);
            int w=(int)(k*span);
            g.fill(mid-w*3/2,y,mid+w*3/2,y+1,0xff130c29);
            for(int sign=-1;sign<=1;sign+=2){
                int edge=mid+sign*w*3/2;
                g.fill(edge-1,y,edge+1,y+1,0xffeb54f2);
                if(((int)(20/(.02+k)+travel*8)&3)<2)g.fill(mid+sign*w/2,y,mid+sign*w/2+1,y+1,0xff736baa);
            }
        }
        for(int i=next+6;i>=next;i--){
            double k=1/(1+(i+1.6-travel)*1.9);
            int w=(int)(span*k),y=h+(int)(height*.41*k),x=mid+w*barrier(i),a=mid+w*crystal(i),r=max(1,w/9);
            Ui.rrect(g,x-w/3,y-3*r,w*2/3+1,3*r,2,0xffb51b60);
            g.fill(x-w/3,y-3*r,x+w/3+1,y-3*r+2,0xffff91ae);
            for(int j=-r;j<=r;j++)g.fill(a-r+abs(j),y-2*r+j,a+r-abs(j)+1,y-2*r+j+1,0xff51faff);
        }
        int x=mid+(int)(span*offset),y=(int)(height*.81);
        for(int i=0;i<18;i++)g.fill(x-i,y-16+i,x+i+1,y-15+i,i<12?0xffe6e7ff:0xff9876ff);
        g.fill(x-4,y+2,x+4,y+6,0xff76fdff);
        if(flash>0)g.fill(0,0,width,height,(int)(flash*440)<<24|0xff2255);
        text(g,"NIGHTRUN    /    "+points+"    ·    "+lives+" HP",12,1,-1);
        text(g,"A / D   ·   ← / →     |     Esc",height-17,.85F,0xffd6c7ff);
        if(!running){
            int cy=height/2;
            Ui.panel(g,mid-110,cy-29,220,58,10,0xf5140c2a,0x598260e3);
            text(g,lives==0?"Финиш   /   "+points+"    Рекорд "+best:"Лови кристаллы",cy-15,1.1F,-1);
            text(g,"Пробел или клик для старта",cy+6,.86F,0xff82faff);
        }
    }
    @Override public boolean keyPressed(KeyInput k){
        switch(k.key()){
            case 263,65 -> act(-1);
            case 262,68 -> act(1);
            case 32,257 -> act(0);
            default -> {return super.keyPressed(k);}
        }
        return true;
    }
    @Override public boolean mouseClicked(Click c,boolean twice){
        if(c.button()!=0)return false;
        act(!running?0:c.x()<width*.5?-1:1);return true;
    }
}
