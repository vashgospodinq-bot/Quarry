package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** World-space precipitation. Positions are wrapped only at the edge of the camera volume. */
final class ClimateFX {
    private static final int LIMIT=1050;
    private static final double[] X=new double[LIMIT],Y=new double[LIMIT],Z=new double[LIMIT];
    static {
        var random=new java.util.Random(4614L);
        for(int i=0;i<LIMIT;i++){X[i]=random.nextDouble();Y[i]=random.nextDouble();Z[i]=random.nextDouble();}
    }
    private static double wrap(double value,double span){
        return value-span*floor(value/span+.5);
    }
    private static long last;
    private static double time,windX,windZ,fall,snowX,snowZ,snowFall;
    private static void flake(double x,double y,double z,double r,double a,float alpha,boolean crystal){
        double c=cos(a),s=sin(a),k=.61+.29*cos(a*2.36);
        double base=r;
        if(crystal)r*=.48;
        double ax=r*(rx*c+ux*s),ay=r*(ry*c+uy*s),az=r*(rz*c+uz*s);
        double bx=r*k*(ux*c-rx*s),by=r*k*(uy*c-ry*s),bz=r*k*(uz*c-rz*s);
        quad(x-ax,y-ay,z-az,0xc4dcff,alpha,x-bx,y-by,z-bz,0xf2faff,alpha,
             x+ax,y+ay,z+az,0xffffff,alpha,x+bx,y+by,z+bz,0xdcefff,alpha);
        if(!crystal)return;
        r=base;
        for(int j=0;j<3;j++){
            double phase=a+j*PI/3,l=r*1.74*cos(phase),m=r*1.74*sin(phase);
            double dx=l*rx+m*ux,dy=l*ry+m*uy,dz=l*rz+m*uz;
            line(x-dx,y-dy,z-dz,x+dx,y+dy,z+dz,r*.115,r*.115,-1,alpha,alpha);
            if(x*x+y*y+z*z<10)for(int sign=-1;sign<=1;sign+=2)for(int k2=-1;k2<=1;k2+=2){
                double v=sign*.49,w=sign*.77,b=k2*.19;
                line(x+dx*v,y+dy*v,z+dz*v,x+dx*w+b*(l*ux-m*rx),y+dy*w+b*(l*uy-m*ry),z+dz*w+b*(l*uz-m*rz),r*.083,r*.023,0xe3f5ff,alpha,alpha*.69F);
            }
            if(r>.025)for(int end=-1;end<=1;end+=2)for(int sign=-1;sign<=1;sign+=2){
                double px=x+dx*.58*end,py=y+dy*.58*end,pz=z+dz*.58*end;
                double p=phase+sign*.88;
                double du=r*.5*cos(p)*end,dv=r*.5*sin(p)*end;
                line(px,py,pz,px+rx*du+ux*dv,py+ry*du+uy*dv,pz+rz*du+uz*dv,r*.11,r*.05,0xf4faff,alpha,alpha*.76F);
            }
        }
    }
    static void draw(MinecraftClient mc,Vec3d eye){
        long now=System.nanoTime();
        double dt=mc.isPaused()||last==0?0:min(.08,(now-last)*1e-9);
        last=now;time+=dt;
        if(!mc.world.getDimension().hasSkyLight()||mc.player.isSubmergedInWater())return;
        boolean rain=Config.get("rain")&&(Habitat.season()!=4||Config.setting("yearcycle","replace")==0);
        int season=Habitat.season();
        if(!rain && season==0)return;
        var pos=new BlockPos.Mutable();
        if(rain){
            double speed=18*Config.setting("rain","fall")*.01;
            fall+=dt*speed;
            windX+=dt*speed*Rain.windX;windZ+=dt*speed*Rain.windZ;
            boolean backup=Rain.fallback();
            double span=backup?32:16;
            int count=min(LIMIT,(backup?1000:430)*Config.setting("rain","density")/100);
            for(int i=0;i<count;i++){
                double ratio=.77+.47*Gfx.rnd(i,79);
                double x=wrap(span*X[i]+windX*ratio-eye.x,span),z=wrap(span*Z[i]+windZ*ratio-eye.z,span);
                double y=wrap(14*Y[i]-fall*ratio-eye.y,14),d=x*x+z*z;
                if(d<.24 || d>span*span*.24)continue;
                pos.set((int)floor(x+eye.x),(int)floor(y+eye.y),(int)floor(z+eye.z));
                if(!mc.world.isSkyVisible(pos))continue;
                double len=.24+.31*ratio,w=.008+.006*X[i];
                float alpha=(float)(.66*(1-d/(span*span*.25))*clamp(7-abs(y),0.,1.));
                line(x,y,z,x-Rain.windX*len,y+len,z-Rain.windZ*len,w,w*.35,0xc0eaff,alpha,.02F);
            }
        }
        if(season==0)return;
        int count=min(LIMIT,Config.budget((180+190*Config.setting("yearcycle","quality"))*Config.setting("yearcycle","power")/100));
        boolean winter=season==4,summer=season==2;
        double drift=Config.setting("yearcycle","wind")*.01;
        boolean crystals=Config.setting("yearcycle","crystals")==1;
        double size=Config.setting("yearcycle","flakes")*.01;
        if(LivingYear.active()||Config.get("windcloth")){
            snowX+=dt*Rain.windX*5.7;snowZ+=dt*Rain.windZ*5.7;
            snowFall+=dt*Config.setting("yearcycle","snowfall")*.01;
        }else if(winter){
            double dir=toRadians(Config.setting("rain","bearing"))+.26*sin(time*.57);
            double gust=drift*(2.14+.83*sin(time*.83)+.44*cos(time*1.67));
            snowX+=dt*gust*cos(dir);snowZ+=dt*gust*sin(dir);
            snowFall+=dt*Config.setting("yearcycle","snowfall")*.01;
        }
        for(int i=0;i<count;i++){
            double a=time*(1+Y[i])+i;
            double x=wrap(24*X[i]-eye.x+time*drift*2+.42*sin(a),24);
            double z=wrap(24*Z[i]-eye.z+time*drift+.26*cos(a),24);
            double y=wrap(14*Y[i]-eye.y+time*(summer?.18:winter?-2.1:-.91)+.13*sin(a*1.7),14);
            if(!winter&&LivingYear.active()){
                x=wrap(24*X[i]-eye.x+snowX*(.7+.34*Y[i])+.43*sin(a),24);
                z=wrap(24*Z[i]-eye.z+snowZ*(.7+.34*Y[i])+.35*cos(a),24);
            }
            if(winter){
                double span=i%3==0?22:12;
                double gust=sin(time*1.31+Z[i]*5)+.45*sin(time*2.33+Y[i]*4);
                x=wrap(span*X[i]-eye.x+snowX*(.8+Z[i]*.4)+.35*sin(a*.77)+drift*gust*.64,span);
                z=wrap(span*Z[i]-eye.z+snowZ*(.8+Z[i]*.4)+.26*cos(a*.94)+drift*.49*sin(a+gust),span);
                y=wrap(13*Y[i]-eye.y-snowFall*(.87+1.43*X[i])+.13*sin(a)+drift*.29*gust,13);
            }
            double d=x*x+z*z+y*y;
            if(d>140||d<.1)continue;
            pos.set((int)floor(x+eye.x),(int)floor(y+eye.y),(int)floor(z+eye.z));
            if(!mc.world.isSkyVisible(pos))continue;
            float alpha=(float)(min(1,(140-d)*.03)*min(1,d*2));
            double r=.023+.042*X[i];
            if(winter){
                double edge=(i%3==0?11:6)-max(abs(x),abs(z));
                alpha*=clamp(min(edge,6.5-abs(y)),0.,1.)*min(1.,(d-.1)*1.4);
                if(alpha<.015F)continue;
                r=(.011+.026*Z[i])*size*min(1.,.52+.23*sqrt(d));
                flake(x,y,z,r,a*(.41+X[i]),alpha,crystals&&(i%4==0||d<6)&&d<30);
            }else if(summer){
                glow(x,y,z,r*1.4,0xffda60,alpha*(float)(.48+.32*sin(a)));
            }else{
                int tint=season==1?0xffbbdc:i%2==0?0xff762a:0xffbf48;
                double dx=r*sin(a),dz=r*cos(a);
                if(LivingYear.active()){
                    double h=r*.78*cos(a*1.4),u=r*.56*cos(a),v=-r*.56*sin(a);
                    quad(x-dx,y,z-dz,tint,alpha,x+u,y+h,z+v,tint,alpha,x+dx,y+r*.3,z+dz,tint,alpha,x-u,y-h,z-v,0xffce98,alpha);
                }
                line(x-dx,y-r*.45,z-dz,x+dx,y+r*.45,z+dz,r*.8,r*.35,tint,alpha,alpha*.66F);
            }
        }
    }
    static void flight(MinecraftClient mc,double x,double y,double z,boolean third){
        if(!third||!Config.get("windtrail")||!mc.player.isGliding())return;
        Vec3d velocity=mc.player.getVelocity();
        if(velocity.lengthSquared()<.01)return;
        Vec3d back=velocity.normalize().multiply(-1);
        double yaw=toRadians(mc.player.getYaw());
        for(int side=-1;side<=1;side+=2){
            double ox=x+side*cos(yaw)*1.15,oz=z+side*sin(yaw)*1.15;
            for(int i=0;i<12;i++){
                double k=i*.25,l=k+.25;
                double speed=clamp(velocity.length()-.57,0,1);
                if(speed>0){
                    double angle=side*(i*.65+mc.player.age*.26);
                    double radius=.08+.024*i;
                    glow(ox+back.x*k+radius*cos(angle)*cos(yaw),y+.42+back.y*k+radius*sin(angle),
                         oz+back.z*k+radius*cos(angle)*sin(yaw),.13+.024*i,0xe0f8ff,(float)(.31*speed*(1-i/12.)));
                }
                float alpha=(12-i)*.045F;
                line(ox+back.x*k,y+.42+back.y*k,oz+back.z*k,ox+back.x*l,y+.42+back.y*l,oz+back.z*l,
                    .034,.028,side==1?Config.accent():Config.accent2(),alpha,alpha-.045F);
            }
        }
    }
}
