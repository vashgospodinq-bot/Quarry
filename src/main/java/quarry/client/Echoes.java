package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** Live, session-local memories. No coordinates leave the client. */
final class Echoes {
    private static Object world,dimension;
    private static long jump;
    private static boolean returning;
    private static void crossing(DrawContext g,int w,int h){
        double u=(System.nanoTime()-jump)*1e-9/1.32;
        if(jump==0||u>=1||!Config.get("dimensionart")||Config.setting("menustyle","motion")==3)return;
        int shade=returning?0x7ef5e1:dimension==net.minecraft.world.World.NETHER?0xff825d:0xb090ff;
        for(int i=0;i<56;i++){
            double a=i*2.39996,phase=(i*.618034+u*.91)%1;
            double r=returning?1-phase:phase;
            int alpha=(int)(160*sin(PI*phase)*sin(PI*u));
            for(int j=0;j<8;j++){
                double k=.13+.56*r*r+.002*j*(1+r*2);
                int x=(int)(w*(.5+cos(a)*k)),y=(int)(h*(.5+sin(a)*k));
                Ui.fill(g,x,y,x+2,y+1,shade|(alpha*(j+1)/8<<24));
            }
        }
    }
    private static Vec3d grave;
    private static boolean dead;
    private static long born,fallen,glide;
    private static final Deque<Vec3d> trace=new ArrayDeque<>();
    private static int frame;
    private static long last;
    private static double health;
    static void tick(MinecraftClient mc){
        if(Origins.pending&&mc.currentScreen==null){Origins.pending=false;mc.setScreen(new Origins(null));}
        var p=mc.player;
        if(mc.world==null){if(mc.getNetworkHandler()==null){dimension=null;jump=0;}}
        else if(mc.world.getRegistryKey()!=dimension){
            if(dimension!=null)jump=System.nanoTime();
            dimension=mc.world.getRegistryKey();returning=dimension==net.minecraft.world.World.OVERWORLD;
        }
        if(mc.world!=world||p==null){
            trace.clear();world=mc.world;born=System.nanoTime();dead=false;grave=null;health=0;last=0;glide=0;
        }
        if(p==null||mc.world==null)return;
        long now=System.nanoTime();
        if(!dead&&p.isDead()&&Config.get("memories9")){
            grave=new Vec3d(p.getX(),p.getY(),p.getZ());fallen=now;
        }
        dead=p.isDead();
        if(!Config.get("memories9")){trace.clear();grave=null;return;}
        if(health>6&&p.getHealth()<=6&&!dead)last=now;
        health=p.getHealth();
        if(!p.isGliding())glide=0;
        else if(glide==0)glide=now;
        if(System.currentTimeMillis()-Combat.hitMs()<4500&&!dead&&++frame%2==0){
            if(trace.size()>=48)trace.removeFirst();
            trace.addLast(new Vec3d(p.getX(),p.getY(),p.getZ()));
        }
    }
    static void hud(DrawContext g,MinecraftClient mc){
        if(mc.player==null||mc.currentScreen!=null||mc.options.hudHidden)return;
        crossing(g,g.getScaledWindowWidth(),g.getScaledWindowHeight());
        if(!Config.get("memories9"))return;
        double now=System.nanoTime();
        int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
        double age=(now-born)*1e-9;
        if(age<3){
            int width=(int)(min(165,w*.31)*sin(PI*age/3));
            for(int i=0;i<width;i++){
                int ink=Iris.hue(i*.021);
                Ui.fill(g,w/2+i,17,w/2+i+1,18,ink);
                Ui.fill(g,w/2-i,17,w/2-i+1,18,ink);
            }
            if(width>55)g.drawCenteredTextWithShadow(mc.textRenderer,"Q U A R R Y",w/2,25,-1);
        }
        double pause=(now-last)*1e-9;
        if(pause<2.8){
            float k=(float)((1-pause/2.8)*pow(.5+.5*cos(PI*pause*4),3));
            Ui.gradV(g,0,h-h/6,w,h,0x00ed4367,((int)(96*k)<<24)|0xff4969);
            Ui.gradV(g,0,0,w,h/6,((int)(96*k)<<24)|0xff4969,0x00ed4367);
        }
    }
    static void world(MinecraftClient mc,Vec3d eye,double t){
        if(!Config.get("memories9"))return;
        var p=mc.player;
        if(grave!=null&&grave.squaredDistanceTo(eye)<900){
            var a=grave.subtract(eye);
            double f=1-(System.nanoTime()-fallen)*1e-9/120;
            if(f<=0)grave=null;
            else for(int i=0;i<12;i++){
                double q=i*2.4,r=.17+.22*rnd(i,14);
                double x=a.x+cos(q)*r,z=a.z+sin(q)*r,h=a.y+.12+.33*rnd(i,31);
                line(x,a.y,z,x,h,z,.009,.004,0x92ffe1,(float)f,.65F);
                for(int j=0;j<5;j++)glow(x+.034*cos(j*TAU/5),h,z+.034*sin(j*TAU/5),.052,0xdacbff,(float)(.8*f));
            }
        }
        double x=p.getX()-eye.x,y=p.getY()-eye.y,z=p.getZ()-eye.z;
        if(Habitat.season()==4&&p.isSneaking()&&p.isOnGround()&&mc.world.isSkyVisible(p.getBlockPos().up())){
            for(int i=0;i<6;i++){
                double a=i*PI/3,r=.61+.08*sin(t*1.8),h=y+.14;
                line(x,h,z,x+r*cos(a),h,z+r*sin(a),.015,.004,0xb9eaff,.36F,.9F);
                for(int j=-1;j<=1;j+=2){
                    double v=a+.79*j;
                    line(x+.31*cos(a),h,z+.31*sin(a),x+.31*cos(a)+.19*cos(v),h,z+.31*sin(a)+.19*sin(v),.008,.003,0xc4faff,.76F,.25F);
                }
            }
        }
        if(!mc.options.getPerspective().isFirstPerson()){
            double a=toRadians(p.bodyYaw),u=x+.64*cos(a),v=z+.64*sin(a),h=y+1.68+.085*sin(t*2.1);
            int tint=p.getHealth()<7?0xff496d:0xb58aff;
            for(int j=0;j<4;j++){
                double b=t*1.7+j*PI/2;
                double dx=.09*cos(b),dz=.09*sin(b);
                for(int k=-1;k<=1;k+=2)line(u,h+k*.139,v,u+dx,h,v+dz,.01,.008,tint,.94F,.73F);
            }
            glow(u,h,v,.184,tint,.65F);
        }
        if(glide!=0){
            double k=min(1,(System.nanoTime()-glide)*1e-9);
            for(int i=0;i<42;i++){
                double angle=i*2.4,r=2.+4*rnd(i,43),d=(t*9+i*.79)%13;
                double X=r*cos(angle),Y=r*sin(angle);
                double u=rx*X+ux*Y+fx*d,v=ry*X+uy*Y+fy*d,w=rz*X+uz*Y+fz*d;
                line(u,v,w,u+fx*1.6,v+fy*1.6,w+fz*1.6,.01,.002,0xbcbfff,(float)(.55*k*sin(PI*d/13)),0);
            }
        }
    }
    static String review(){
        if(trace.size()<2)return "Включи Echoes и проведи бой";
        double distance=0;Vec3d previous=null;
        for(var point:trace){
            if(previous!=null)distance+=previous.distanceTo(point);
            previous=point;
        }
        return String.format(Locale.ROOT,"Манёвр · %.1f м по пути · %.1f м по прямой · %d точек",distance,trace.getFirst().distanceTo(trace.getLast()),trace.size());
    }
}
