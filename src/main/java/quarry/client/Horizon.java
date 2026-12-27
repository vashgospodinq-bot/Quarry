package quarry.client;

import static java.lang.Math.*;
import static quarry.client.Gfx.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/** Camera-relative sky geometry and a local, non-destructive impact sequence. */
final class Horizon {
    private static long impactAt;
    private static Object dimension;
    private static Vec3d impact;

    static void draw(MinecraftClient mc,Vec3d cam,double t){
        if(!mc.world.getDimension().hasSkyLight())return;
        float beat=BeatClock.energy();
        if(Config.get("planetary")||beat>0){
            double a=t*.019+Config.setting("planetary","bearing")*PI/180;
            double radius=min(60,mc.options.getClampedViewDistance()*10);
            double x=sin(a)*radius,z=cos(a)*radius,y=radius*(.47+.13*sin(a*3));
            double size=radius*Config.setting("planetary","size")*.01*(1+.12*beat);
            if(x*fx+y*fy+z*fz>-size*2){
                globe(x,y,z,size,t);
                if(beat>0)for(int j=0;j<48;j++){
                    double q=j*2.4+t*.15;
                    glow(x+2.3*size*cos(q),y+size*sin(j+q),z+2.3*size*sin(q),size*(.03+.06*beat),Config.uiAccent(),.45F+beat*.5F);
                }
                double k=t*.21;
                glow(x+size*2*cos(k),y+size*.7*sin(k),z+size*2*sin(k),size*.16,0xe0d9ff,.96F);
            }
        }
        if(!Config.get("meteorfall")){impact=null;dimension=null;return;}
        long now=System.nanoTime();
        if(dimension!=mc.world || now-impactAt>Config.setting("meteorfall","period")*1_000_000_000L){
            dimension=mc.world;impactAt=now;
            double a=toRadians(mc.player.getYaw())+.55*sin(t);
            int x=(int)floor(cam.x-sin(a)*19),z=(int)floor(cam.z+cos(a)*19);
            impact=mc.world.isChunkLoaded(x>>4,z>>4)?new Vec3d(x+.5,mc.world.getTopY(Heightmap.Type.WORLD_SURFACE,x,z)+.09,z+.5):null;
        }
        double u=(now-impactAt)*1e-9;
        if(u>3.4||impact==null)return;
        double x=impact.x-cam.x,y=impact.y-cam.y,z=impact.z-cam.z;
        if(u<1.8){
            double k=1-u/1.8;
            x+=k*18;y+=k*38;z-=k*9;
            line(x,y,z,x+9,y+19,z-4.5,.68,.07,0xff531d,.99F,0);
            line(x,y,z,x+4.5,y+9.5,z-2.25,.25,.04,0xffdd74,1,0);
            glow(x,y,z,2.3,0xff7337,.93F);
            glow(x,y,z,.71,-1,1);
        }else{
            double k=(u-1.8)/1.6;
            float fade=(float)(1-k);
            glow(x,y+.42,z,5*fade,0xff984a,fade);
            ring(x,y,z,.24+7*sqrt(k),.23*fade,0xff984d,fade);
            for(int i=0;i<Config.budget(42);i++){
                double angle=i*2.4,r=k*(1.+rnd(i,2)*6.),h=k*(1-k)*(6+9*rnd(i,5));
                double a=x+cos(angle)*r,b=z+sin(angle)*r;
                line(a,y+h,b,a-.24*cos(angle),y+h-.34+ k*.65,b-.24*sin(angle),.07,.02,0xffb24d,fade,0);
            }
        }
    }
    // Parametric sphere, lit from above-left. The back and front halves of the ring are separated.
    private static void globe(double x,double y,double z,double r,double t){
        glow(x,y,z,r*1.58,0x8547ff,.42F);
        int n=max(10,Config.budget(28));
        for(int side=0;side<2;side++){
            if(side==1){
                for(int i=-n;i<n;i++){
                    double f=(i+.5)/n,w=sqrt(1-f*f),a=f*r;
                    double band=.48+.22*sin(24*f+.2*t)+.10*sin(53*f-t*.15)+.18*f;
                    int col=Ui.lerp(0x311353,0xe1beff,(float)band);
                    double cx=x+a*ux,cy=y+a*uy,cz=z+a*uz;
                    double thick=r/n*.86;
                    line(cx-w*r*rx,cy-w*r*ry,cz-w*r*rz,cx+w*r*rx,cy+w*r*ry,cz+w*r*rz,thick,thick,col,1,.87F);
                }
            }
            for(int j=0;j<n*2;j++){
                double a=PI*(j/(2.*n)+side),b=a+PI/(2*n);
                double q=1.7*r*cos(a),v=.31*r*sin(a)+q*.29;
                double Q=1.7*r*cos(b),V=.31*r*sin(b)+Q*.29;
                line(x+rx*q+ux*v,y+ry*q+uy*v,z+rz*q+uz*v,x+rx*Q+ux*V,y+ry*Q+uy*V,z+rz*Q+uz*V,r*.07,r*.07,0xf5cdff,.85F,.85F);
            }
        }
    }
}
