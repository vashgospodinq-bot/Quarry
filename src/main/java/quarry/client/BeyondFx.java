package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class BeyondFx {
    private record Event(int type,Vec3d pos,long born,double h,double w,double yaw){}
    private static final ArrayDeque<Event> events=new ArrayDeque<>();
    private static Object player;
    private static Vec3d last;
    private static long hitTime;
    private static double top;
    private static boolean falling;
    static double angle(double time,double arc){return PI/4+toRadians(arc)*sin(time*1.65);}
    static void pendulum(double x,double y,double z,double time,double size,float fade,int c1,int c2,int hurt){
        double phase=angle(time,Config.setting("target_esp","arc"));
        double hit=sin(PI*clamp(hurt*.1,0.,1.));
        double radius=size*.46*(1+.12*hit),width=size*.008*Config.setting("target_esp","thickness");
        float light=Config.setting("target_esp","bloom")*.01F;
        for(int i=0;i<4;i++){
            double a=phase+i*PI/2;
            int tint=Ui.lerp(c1,c2,(float)(.5+.5*sin(a+time)));
            double dx=radius*cos(a),dy=radius*sin(a);
            double X=x+rx*dx+ux*dy,Y=y+ry*dx+uy*dy,Z=z+rz*dx+uz*dy;
            for(int side=-1;side<=1;side+=2){
                double u=.36*radius*(cos(a+side*PI/2)-cos(a));
                double v=.36*radius*(sin(a+side*PI/2)-sin(a));
                double U=X+rx*u+ux*v,V=Y+ry*u+uy*v,W=Z+rz*u+uz*v;
                for(int k=0;k<=7;k++){
                    double t=k/7.;
                    glow(X+(U-X)*t,Y+(V-Y)*t,Z+(W-Z)*t,width*3.45,tint,fade*light*.115F);
                }
                line(X,Y,Z,U,V,W,width,width,tint,fade,fade);
                line(X,Y,Z,U,V,W,width*.46,width*.46,Ui.lerp(tint,-1,(float)(.36+.5*hit)),fade,fade);
                glow(U,V,W,width,tint,fade);
                glow(U,V,W,width*.59,Ui.lerp(tint,-1,.48F),fade);
            }
            glow(X,Y,Z,width*1.04,Ui.lerp(tint,-1,.29F),fade);
        }
    }
    static void preview(DrawContext g,int x,int y,double time,int ink){
        double a=angle(time*Config.setting("target_esp","speed")/8.,Config.setting("target_esp","arc"));
        int r=clamp(Config.setting("target_esp","size")+6,10,20);
        for(int i=0;i<4;i++,a+=PI/2)for(int side=-1;side<=1;side+=2)for(int k=0;k<=9;k++){
            double s=k*.04;
            int u=x+(int)round(r*((1-s)*cos(a)-side*s*sin(a))),v=y+(int)round(r*((1-s)*sin(a)+side*s*cos(a)));
            Ui.rrect(g,u-2,v-2,5,5,2,0x40000000|(ink&0xffffff));
            g.fill(u-1,v-1,u+2,v+2,ink|0xff000000);
        }
    }
    private static void emit(int type,Vec3d at,double h,double w,double yaw){
        if(events.size()>=16)events.removeFirst();
        events.add(new Event(type,at,System.nanoTime(),h,w,yaw));
    }
    static void burst(LivingEntity e,int type){
        emit(type,new Vec3d(e.getX(),e.getY()+e.getHeight()*.56,e.getZ()),e.getHeight(),e.getWidth(),min(8,Combat.combo));
    }
    static void hit(LivingEntity e){
        if(Config.get("gravityhit"))burst(e,3);
        if(Config.get("comboprism"))burst(e,4);
        if(Config.get("refracthit"))hitTime=System.nanoTime();
        if(Config.get("voidslash"))emit(0,new Vec3d(e.getX(),e.getY()+e.getHeight()*.55,e.getZ()),1,1,0);
    }
    static float pulse(){return hitTime==0?0:clamp(1-(System.nanoTime()-hitTime)/440000000F,0F,1F);}
    static void kill(LivingEntity e){
        int style=Config.setting("killfx","style");
        if(style>=35&&style<=43)emit(style,new Vec3d(e.getX(),e.getY(),e.getZ()),e.getHeight(),e.getWidth(),toRadians(e.getYaw()));
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(p!=player||mc.world==null){
            events.clear();last=null;falling=false;player=p;hitTime=0;Radiance.clear();
        }
        if(p==null||mc.world==null||mc.isPaused())return;
        Radiance.tick(mc);
        Vec3d here=new Vec3d(p.getX(),p.getY(),p.getZ());
        if(last!=null&&last.squaredDistanceTo(here)>49){
            if(Config.get("enderrift")){emit(2,here,0,0,0);emit(2,last,0,0,0);}
            falling=false;
        }
        if(p.isOnGround()){
            if(falling&&top-here.y>1.5&&Config.get("impactcracks"))emit(1,here,0,min(2.8,.65+(top-here.y)*.18),0);
            falling=false;
        }else if(!p.isGliding()&&!p.isTouchingWater()){
            top=falling?max(here.y,top):here.y;falling=true;
        }else falling=false;
        last=here;
    }
    static void draw(MinecraftClient mc,Vec3d cam,double time,double x,double y,double z,boolean third){
        int c=Config.uiAccent(),d=Config.accent2();
        if(third&&!mc.player.isInvisible())Radiance.wear(mc,time,x,y,z,c,d);
        if(third&&Config.get("dragonflight")&&!mc.player.isInvisible()){
            double a=toRadians(mc.player.bodyYaw),flap=sin(time*(mc.player.isGliding()?3:6)*(1+Ledger.growth()*.45));
            for(int side=-1;side<=1;side+=2){
                double px=x,py=y+1.35,pz=z;
                for(int i=0;i<=32;i++){
                    double u=i/32.,r=side*(.17+(1.52+.55*Ledger.growth())*u),b=.21+.48*u+.38*u*flap;
                    double X=x+r*cos(a)+b*sin(a),Z=z+r*sin(a)-b*cos(a);
                    double Y=y+1.37+sin(u*2.35)*.83+flap*.49*u;
                    int ink=Ui.lerp(c,d,(float)u);
                    line(px,py,pz,X,Y,Z,.038,.038,ink,.95F,.95F);
                    double h=(.91+.25*cos(u*PI*8))*(1-pow(u,3));
                    line(X,Y,Z,X-r*.22,Y-h,Z-b*.22,.044,.027,ink,.47F,.08F);
                    if(i%8==0)line(X,Y,Z,X-r*.22,Y-h,Z-b*.22,.023,.015,ink,.97F,.68F);
                    px=X;py=Y;pz=Z;
                }
            }
        }
        long now=System.nanoTime();
        events.removeIf(e->now-e.born>1800000000L);
        for(Event e:events){
            double u=(now-e.born)*1e-9/(e.type==0?.36:e.type==1?1.28:e.type>=3&&e.type<=5?.54:1.8);
            if(u<0||u>=1)continue;
            double X=e.pos.x-cam.x,Y=e.pos.y-cam.y,Z=e.pos.z-cam.z;
            if(abs(X)+abs(Z)>96)continue;
            float f=(float)(1-u*u);
            if(e.type>=37||e.type>=3&&e.type<=6){
                Radiance.burst(e.type,X,Y,Z,u,e.h,e.yaw,c,d);
            }else if(e.type==0){
                for(int i=0;i<30;i++){
                    double a=i/30.,v=2.6*(a-.5),k=sin(a*PI)*sin(PI*u);
                    double xx=X+rx*v,yy=Y+v*.54+.29*sin(PI*a)+.32*u,zz=Z+rz*v;
                    glow(xx,yy,zz,.21*k,c,f*.58F);
                    line(xx,yy,zz,xx+.09*rx,yy+.05,zz+.09*rz,.077*k,.073*k,0x120829,f,f);
                    glow(xx,yy+.037*k,zz,.056*k,-1,f);
                }
            }else if(e.type==1){
                for(int i=0;i<9;i++){
                    double a=i*2.4,xx=X,zz=Z;
                    for(int j=1;j<=6;j++){
                        double r=e.w*j/6.*min(1,u*6),b=a+.34*(rnd(i,j)-.5);
                        double l=X+r*cos(b),n=Z+r*sin(b);
                        line(xx,Y+.024,zz,l,Y+.024,n,.036,.019,0x190e28,f,f);
                        line(xx,Y+.027,zz,l,Y+.027,n,.013,.006,c,f,f);
                        if(j%2==0)line(l,Y+.025,n,l+.19*cos(b+.84),Y+.025,n+.19*sin(b+.84),.016,.002,c,f,f);
                        xx=l;zz=n;
                    }
                }
            }else if(e.type==2){
                for(int i=0;i<48;i++){
                    double a=i*TAU/48+u*3,r=.72*sin(PI*sqrt(u));
                    glow(X+rx*r*cos(a),Y+1+1.5*r*sin(a),Z+rz*r*cos(a),.13,i%4==0?-1:c,f);
                }
            }else{
                // Body samples, arranged in head, torso, arms and legs.
                for(int j=0;j<14;j++)for(int i=-4;i<=4;i++){
                    if(j>=10&&abs(i)>2||j<5&&(i==0||abs(i)>2))continue;
                    double sx=i*e.w*.15,sy=(j+.5)*e.h/14,a=j*17+i*3;
                    double l=X+sx*cos(e.yaw),m=Y+sy,n=Z+sx*sin(e.yaw);
                    if(e.type==35){
                        double r=u*(.38+rnd(i,j)*1.85);
                        l+=cos(a)*r;n+=sin(a)*r;m=Y+abs(sy+u*(2+rnd(j,i))-u*u*6)*f;
                        double h=.085*f,b=a+u*9;
                        quad(l-h,m,n,c,f,l,m+h*1.8,n+h,d,f,l+h*cos(b),m,n+h*sin(b),-1,f,l-h,m,n,c,f);
                    }else{
                        m+=u*2.9;l+=u*.31*sin(a+u*4);n+=u*.31*cos(a+u*4);
                        glow(l,m,n,.137,Ui.lerp(c,0xc6ffff,j/14F),f*.78F);
                    }
                }
            }
        }
    }
}
