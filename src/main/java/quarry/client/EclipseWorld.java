package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class EclipseWorld {
    private record Bloom(double x,double y,double z,long born,boolean landing){}
    private static final ArrayDeque<Bloom> blooms=new ArrayDeque<>();
    private static Object world;
    private static double x,z,fall;
    private static long entered,snowStart;
    static float snowCover(){
        return snowStart==0?0:min(1,(System.nanoTime()-snowStart)/45000000000F);
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(!Config.get("snowphysics")||p==null)snowStart=0;
        else if(world!=mc.world||snowStart==0)snowStart=System.nanoTime();
        if(world!=mc.world||p==null){
            blooms.clear();fall=0;world=mc.world;entered=System.nanoTime();
            if(p!=null){x=p.getX();z=p.getZ();}
            return;
        }
        long now=System.nanoTime();
        while(!blooms.isEmpty()&&now-blooms.peek().born>1600000000L)blooms.remove();
        if(!p.isOnGround()){fall=min(fall,p.getVelocity().y);return;}
        if(fall<-.19&&Config.get("butterburst"))blooms.add(new Bloom(p.getX(),p.getY(),p.getZ(),now,true));
        fall=0;
        if(hypot(p.getX()-x,p.getZ()-z)>.62){
            x=p.getX();z=p.getZ();
            if(Config.get("crystalsteps"))blooms.add(new Bloom(x,p.getY(),z,now,false));
        }
    }
    static void draw(MinecraftClient mc,Vec3d cam,double t){
        if(Config.get("bloodmoon")&&!mc.world.isDay()&&mc.world.getDimension().hasSkyLight()){
            double a=(mc.world.getTimeOfDay()%24000-12000)*PI/12000;
            double X=cos(a)*60,Y=sin(a)*34,Z=39;
            glow(X,Y,Z,15,0xff213e,.42F);
            for(int i=0;i<46;i++){
                double u=(i-22.5)/23,v=4.6*u,r=sqrt(1-u*u)*4.6;
                line(X-r*rx+v*ux,Y+v*uy,Z-r*rz+v*uz,X+r*rx+v*ux,Y+v*uy,Z+r*rz+v*uz,.125,.125,
                    Ui.lerp(0x790732,0xff7649,(float)(.52+.43*u+.045*sin(i*2.))),.93F,.93F);
            }
        }
        long now=System.nanoTime();
        for(var b:blooms){
            if(!Config.get(b.landing?"butterburst":"crystalsteps"))continue;
            double u=(now-b.born)/1.6e9;
            if(u<0||u>=1)continue;
            float alpha=(float)min(1,(1-u)*3);
            double X=b.x-cam.x,Y=b.y-cam.y+.025,Z=b.z-cam.z;
            for(int i=0;i<(b.landing?12:5);i++){
                double a=2.4*i+.4*sin(u*5+i),r=b.landing?.17+u*(1.4+rnd(i,7)):.19;
                double px=X+cos(a)*r,pz=Z+sin(a)*r;
                int c=Config.themeColor(Config.theme(),t+i*.7);
                if(b.landing){
                    double py=Y+u*(1.1+rnd(i,2))+.09*sin(13*u+i);
                    double flap=sin(49*u+3*i);
                    for(int side=-1;side<=1;side+=2){
                        double dx=.12*cos(a)*side,dz=.12*sin(a)*side;
                        line(px,py,pz,px+dx,py+.07*flap,pz+dz,.012,.058,c,alpha,alpha);
                        line(px,py-.02,pz,px+dx*.68,py+.06*flap-.048,pz+dz*.68,.012,.035,0xffcdfc,alpha,alpha);
                    }
                }else{
                    double h=(.16+.32*rnd(i,3))*min(1,u*7)*min(1,(1-u)*2);
                    line(px,Y,pz,px+.08*cos(a),Y+h,pz+.08*sin(a),.064,0,c,.93F*alpha,alpha);
                    line(px,Y,pz,px+.08*cos(a),Y+h,pz+.08*sin(a),.012,.002,0xffffff,.3F*alpha,alpha);
                    glow(px,Y+h,pz,.09,c,.6F*alpha);
                }
            }
        }
    }
    static void transition(DrawContext g){
        if(Config.get("bloodmoon") && MinecraftClient.getInstance().world!=null && !MinecraftClient.getInstance().world.isDay()){
            int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
            g.fillGradient(0,h/3,w,h,0x00b00d29,0x33b00d29);
        }
        float f=(System.nanoTime()-entered)/1200000000F;
        if(!Config.get("dimensionshift")||f<0||f>=1)return;
        int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
        int n=(int)(h*.5*pow(1-f,3)),c=((int)(205*(1-f))<<24)|(Config.uiAccent()&0xffffff);
        g.fillGradient(0,0,w,n+1,c,0);g.fillGradient(0,h-n-1,w,h,0,c);
    }
}
