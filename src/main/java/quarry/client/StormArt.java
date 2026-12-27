package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class StormArt {
    static void draw(MinecraftClient mc,Vec3d eye,double t,double x,double y,double z,boolean third){
        if(Config.get("fxforge")&&(third||mc.currentScreen instanceof LabScreen||mc.currentScreen instanceof Deck))forge(t,x,y,z);
        if(!Config.get("branchstorm")||!mc.world.getDimension().hasSkyLight()
            || Config.setting("branchstorm","rain")==1&&!Config.get("rain")&&!mc.world.isRaining())return;
        double clock=mc.world.getTime()*.05+mc.getRenderTickCounter().getTickProgress(false)*.05;
        int period=Config.setting("branchstorm","delay"),seed=(int)(clock/period);
        double age=clock%period;
        if(age>.84)return;
        float fade=(float)(exp(-age*5)+.48*exp(-abs(age-.29)*18));
        double angle=TAU*rnd(seed,22);
        double sx=floor(mc.player.getX()/32)*32+16+cos(angle)*38;
        double sz=floor(mc.player.getZ()/32)*32+16+sin(angle)*38;
        if(!mc.world.isChunkLoaded((int)sx>>4,(int)sz>>4))return;
        double sy=mc.world.getTopY(net.minecraft.world.Heightmap.Type.WORLD_SURFACE,(int)sx,(int)sz);
        int branches=Config.setting("branchstorm","forks");
        double a=sx-eye.x,b=sy-eye.y,c=sz-eye.z;
        Ledger.lightning(seed,a,b,c);
        for(int i=1;i<=27;i++){
            double u=a+(rnd(seed,i)-.5)*5,v=b+2.8,w=c+(rnd(seed+1,i)-.5)*5;
            strand(a,b,c,u,v,w,fade,.16);
            if(i%3==0&&i/3<=branches){
                double l=u,m=v,n=w,dir=TAU*rnd(seed+5,i);
                for(int k=0;k<6;k++){
                    double r=l+cos(dir)*1.9+rnd(i,k)-.5,s=m-1.27,q=n+sin(dir)*1.9+rnd(k,i)-.5;
                    strand(l,m,n,r,s,q,fade*(6-k)*.115F,.09);
                    l=r;m=s;n=q;
                }
            }
            a=u;b=v;c=w;
        }
    }
    private static void strand(double a,double b,double c,double u,double v,double w,float f,double r){
        line(a,b,c,u,v,w,r*5,r*5,0x775cff,f*.35F,f*.35F);
        line(a,b,c,u,v,w,r,r,0xecfcff,f,f);
    }
    private static void forge(double t,double x,double y,double z){
        int count=Config.setting("fxforge","count"),shape=Config.setting("fxforge","shape");
        double clock=t*Config.setting("fxforge","speed")*.01,r=Config.setting("fxforge","r")*.01;
        int color=switch(Config.setting("fxforge","tone")){
            case 1->0x5aecff;case 2->0xff7138;case 3->0xb287ff;default->Config.uiAccent();};
        int steps=max(12,Config.budget(44));
        for(int j=0;j<count;j++){
            double a=0,b=0,c=0;
            for(int i=0;i<=steps;i++){
                double u=i/(double)steps,p=TAU*j/count+clock+u*TAU,rad=r,h;
                switch(shape){
                    case 1->{rad*=.67+.33*cos(5*p-clock*4);h=.23+.16*sin(5*p-clock*4)+j*.12;}
                    case 2->{h=.95+.43*sin(3*p+clock+j);rad*=.65+j*.11;}
                    case 3->{h=2.14+.27*abs(sin(4*p))+.06*j;rad*=.36+.025*j;}
                    default->h=.08+1.89*u;
                }
                double l=x+rad*cos(p),m=y+h,n=z+rad*sin(p);
                if(i>0)line(a,b,c,l,m,n,.024,.024,Ui.lerp(color,0xffffff,(float)(.34+.3*cos(clock+p))),.83F,.83F);
                if(i%8==0)glow(l,m,n,.098,color,.62F);
                a=l;b=m;c=n;
            }
        }
    }
}
