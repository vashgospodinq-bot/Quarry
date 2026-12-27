package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class MotionPack {
    private static int ticks,win=-200,block=-200,combo,beat;
    private static Vec3d origin;
    private static Object world;
    static void shield(){block=ticks;}
    static void win(LivingEntity target){
        win=ticks;combo=Combat.combo;
        origin=new Vec3d(target.getX(),target.getY(),target.getZ());
    }
    static void tick(MinecraftClient mc){
        if(world!=mc.world){world=mc.world;ticks=beat=0;win=block=-200;origin=null;}
        if(mc.player==null||mc.isPaused())return;
        ticks++;
        if(Config.get("rhythmfight")&&Ledger.fighting()&&ticks>=beat){
            int interval=Combat.combo>=4?4:5;
            beat=ticks+interval;
            int k=ticks/interval;
            float pitch=switch((k/4)%4){case 1->.89F;case 2->1.19F;case 3->.75F;default->1F;};
            note(mc,k%2==0?"bass":"hat",pitch,k%2==0?1F:.35F);
            if(k%4==2||Combat.combo>2&&k%2==1)note(mc,"chime",pitch*(k%8==3?1.5F:1.25F),.42F);
        }
    }
    private static void note(MinecraftClient mc,String instrument,float pitch,float volume){
        float v=volume*Config.setting("rhythmfight","volume")*.01F;
        if(v>0)mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvent.of(Identifier.of("minecraft","block.note_block."+instrument)),pitch,v));
    }
    static void draw(MinecraftClient mc,Vec3d eye,double t,double x,double y,double z,boolean third){
        var p=mc.player;
        double a=toRadians(p.bodyYaw),dx=cos(a),dz=sin(a);
        int c=Config.uiAccent(),d=Config.accent2();
        if(Config.get("clash")&&ticks-block<10){
            double f=(ticks-block+.5)/10;
            Vec3d v=p.getRotationVec(1);
            for(int i=0;i<19;i++){
                double u=x+v.x*.94,m=y+p.getHeight()*.79+v.y*.94,n=z+v.z*.94;
                double l=cos(i*12.1)*f*.66,h=sin(i*12.1)*f*.64;
                line(u+l*dx,m+h,n+l*dz,u+l*dx*.66,m+h*.66,n+l*dz*.66,.017,.002,0xffce69,(float)(1-f),.09F);
            }
        }
        if(Config.get("shieldarc")&&p.isBlocking()){
            double yaw=toRadians(p.getYaw());
            for(int j=0;j<=12;j++){
                double b=j*.12-1.18,h=y+1+.91*sin(b),r=.86*cos(b);
                for(int i=0;i<16;i++){
                    double q=yaw-.95+i*.12;
                    line(x-r*sin(q),h,z+r*cos(q),x-r*sin(q+.12),h,z+r*cos(q+.12),.012,.012,c,.33F,.33F);
                }
            }
        }
        if(origin!=null&&ticks-win<30&&Config.get("finisher")){
            Vec3d q=origin.subtract(eye);double f=(ticks-win+.2)/30;
            for(int j=0;j<1+min(4,combo/2);j++){
                double r=1.9*sqrt(f)*(.6+.1*j);
                ring(q.x,q.y+.06+f*j*.85,q.z,r,.037,j%2==0?c:0xffcb68,(float)(1-f));
            }
            if(combo>=4)line(q.x,q.y,q.z,q.x,q.y+7*f,q.z,.32,.03,0xffe3a5,(float)(1-f),0);
        }
        if(!third||p.isInvisible())return;
        double h=y+p.getHeight();
        if(Config.get("winhalo")&&ticks-win<82){
            float fade=min(1,(82+win-ticks)/18F);
            for(int j=0;j<16;j++){
                double u=t+j*PI/8,v=u+PI/8;
                line(x+.33*cos(u),h+.18+.17*(j%2),z+.33*sin(u),x+.33*cos(v),h+.35-.17*(j%2),z+.33*sin(v),.037,.037,0xffd548,fade,fade);
            }
            ring(x,h+.15,z,.33,.034,0xffb832,fade);
        }
        if(p.isGliding()||p.isSwimming()||p.isSleeping())return;
        double scale=1;
        if(Config.get("stylelab")){
            scale=Config.setting("stylelab","size")*.01;
            h+=Config.setting("stylelab","up")*.01;
            int hue=Config.setting("stylelab","hue");
            if(hue!=0)c=Fx.hsv(hue/360F,.65F,1);
        }
        if(Config.get("starwings"))for(int side=-1;side<=1;side+=2){
            for(int row=0;row<4;row++){
                double l=x+dz*.28,m=h-.49,n=z-dx*.28;
                for(int i=1;i<=8;i++){
                    double f=i/8.,r=scale*f*side*(1.45-row*.19),s=.27+scale*f*(.52+.35*sin(t*3.7));
                    double X=x+dx*r+dz*s,Y=h-.49+scale*(sin(f*2.15)*(.98-.39*row)+.14*sin(i*4+row)),Z=z+dz*r-dx*s;
                    line(l,m,n,X,Y,Z,.008,.007,c,.77F,.62F);
                    glow(X,Y,Z,.036+.023*cos(t*3+i),i%3==0?-1:d,1);l=X;m=Y;n=Z;
                }
            }
        }
        if(Config.get("bladeorbit"))for(int j=0;j<3;j++){
            double f=j-1,q=.11*sin(t*2+j),r=f*.49*scale,b=.43+q+.33*p.getHandSwingProgress(1F);
            double l=x+dx*r+dz*b,m=h-.88+q,n=z+dz*r-dx*b;
            double u=l+dx*f*.31*scale,v=m+1.24*scale,w=n+dz*f*.31*scale;
            line(l,m,n,u,v,w,.108,.005,c,1,1);
            line(l,m,n,u,v,w,.027,.003,-1,1,1);
            line(l-.18*dx,m,n-.18*dz,l+.18*dx,m,n+.18*dz,.038,.038,d,1,1);
            line(l,m,n,l,m-.26,n,.032,.029,0xf4d371,1,.85F);
        }
        if(Config.get("faceholo")){
            double q=toRadians(p.getYaw()),pitch=toRadians(p.getPitch()),r=.34*scale;
            for(int i=-9;i<=9;i++){
                double u=i*.066,l=x-r*sin(q+u),n=z+r*cos(q+u),m=h-.18-r*sin(pitch);
                double e=abs(i)>=3&&abs(i)<=6?.036*(.1+.9*min(1,abs(sin(t*.82))*8)):.009;
                line(l,m-e,n,l,m+e,n,.023,.023,e>.01?-1:c,.97F,.86F);
                if(abs(i)<5)glow(l,m-.097+.014*(i*i/16.)*cos(t),n,.018,c,1);
            }
        }
        if(Config.get("minidrake")){
            double flight=clamp(.45+.8*sin(t*.64),0.,1.),b=t*1.52;
            double l=x+dx*.45*(1-flight)+scale*flight*cos(b),m=h-.29+flight*(.59+.23*sin(t*3)),n=z+dz*.45*(1-flight)+scale*flight*sin(b);
            for(int i=0;i<13;i++){
                double r=i*.035*scale,s=sin(i*.53+t*4)*r*.32;
                glow(l+dz*r+dx*s,m-r*.27,n-dx*r+dz*s,(.116-i*.007)*scale,c,.95F);
            }
            for(int side=-1;side<=1;side+=2){
                double r=.32*side*scale,f=(.1+.18*sin(t*10))*scale;
                quad(l,m,n,c,1,l+dx*r,m+f,n+dz*r,d,.97F,l+dx*r*.7+.23*dz,m+f-.08,n+dz*r*.7-.23*dx,c,.75F,l+.19*dz,m,n-.19*dx,c,.87F);
                glow(l+dx*.05*side-dz*.08,m+.025,n+dz*.05*side+dx*.08,.03,-1,1);
                line(l+dx*.05*side,m,n+dz*.05*side,l+dx*.09*side,m+.15,n+dz*.09*side,.024,.002,0xffebac,1,1);
            }
        }
    }
}
