package quarry.client;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.*;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** Camera-relative ambient effects. No entities or world edits. */
public final class FrostWorld {
    private record Site(double x,double y,double z,int type,int rgb){}
    private record Burst(double x,double y,double z,int born){}
    private static Object world;
    private static int frame;
    static float wet;
    private static final List<Site> sites=new ArrayList<>();
    private static final List<Burst> bursts=new ArrayList<>();
    private static final WeakHashMap<SoundInstance,Boolean> played=new WeakHashMap<>();
    public static synchronized void blast(SoundInstance sound){
        if(world==null||played.put(sound,true)!=null)return;
        if(bursts.size()>=24)bursts.removeFirst();
        bursts.add(new Burst(sound.getX(),sound.getY(),sound.getZ(),frame));
    }
    static synchronized void tick(MinecraftClient mc){
        if(world!=mc.world||mc.player==null){
            world=mc.world;sites.clear();played.clear();bursts.clear();frame=0;wet=0;
        }
        if(world==null||mc.player==null)return;
        frame++;
        wet=mc.player.isTouchingWater()?1f:max(0,wet-1f/120);
        bursts.removeIf(b->frame-b.born>34);
        if(frame%5!=1)return;
        sites.clear();
        boolean fire=Config.get("qflame"),window=Config.get("qglass"),portal=Config.get("qportal");
        if(!fire&&!window&&!portal)return;
        var w=mc.world;var pos=new BlockPos.Mutable();var origin=mc.player.getBlockPos();
        for(int dx=-10;dx<=10;dx++)for(int dz=-10;dz<=10;dz++){
            int x=origin.getX()+dx,z=origin.getZ()+dz;
            if(!w.isChunkLoaded(x>>4,z>>4))continue;
            for(int y=origin.getY()-5;y<=origin.getY()+9;y++){
                pos.set(x,y,z);
                var state=w.getBlockState(pos);
                if(state.isAir())continue;
                boolean camp=state.getBlock() instanceof CampfireBlock && state.get(CampfireBlock.LIT);
                if(fire&&(state.isOf(Blocks.FIRE)||state.isOf(Blocks.SOUL_FIRE)||camp)){
                    boolean blue=state.isOf(Blocks.SOUL_FIRE)||state.isOf(Blocks.SOUL_CAMPFIRE);
                    sites.add(new Site(x+.5,y+(camp?.39:.07),z+.5,0,blue?0x45eaff:0xff7321));
                }else if(portal&&state.isOf(Blocks.NETHER_PORTAL)){
                    sites.add(new Site(x+.5,y+.5,z+.5,state.get(NetherPortalBlock.AXIS)==Direction.Axis.X?1:2,0xc994ff));
                }else if(window&&state.getBlock() instanceof StainedGlassBlock glass&&w.isSkyVisible(pos.up())){
                    for(int j=1;j<=9;j++){
                        pos.set(x,y-j,z);
                        var below=w.getBlockState(pos);
                        if(below.isAir())continue;
                        if(below.isSideSolidFullSquare(w,pos,Direction.UP))
                            sites.add(new Site(x+.5,y-j+1.006,z+.5,3,glass.getColor().getEntityColor()&0xffffff));
                        break;
                    }
                }
            }
        }
    }
    static synchronized void draw(MinecraftClient mc,Vec3d cam,double t,boolean winter){
        if(world!=mc.world||mc.player==null)return;
        for(var s:sites){
            double x=s.x-cam.x,y=s.y-cam.y,z=s.z-cam.z;
            double phase=17*s.x+9*s.z+s.y*4;
            int c=s.rgb;
            if(s.type==0){
                glow(x,y+.28,z,.86,c,.18f);
                for(int i=0;i<8;i++){
                    double a=i*2.4+phase,h=.53+.3*sin(t*8+a)+.25*rnd(i,8);
                    double u=x+.29*cos(a),v=z+.29*sin(a),bend=.12*sin(6*t+a);
                    line(u,y,v,u+bend,y+h*.58,v+.05,.19,.086,c,.77f,.54f);
                    line(u+bend,y+h*.58,v+.05,u+.05-bend,y+h,v,.09,.002,c,.54f,0);
                    glow(u,y+.16,v,.23,0xfff5cd,.28f);
                    double k=t*.69+a;k-=floor(k);
                    glow(u+.2*sin(5*k+a),y+.5+1.6*k,v,.028,c,(float)(1-k));
                }
            }else if(s.type==3){
                for(int i=0;i<6;i++){
                    double lastX=0,lastZ=0;
                    for(int n=0;n<=18;n++){
                        double a=PI*n/9,r=.18+.058*sin(3*a+t*1.7+i)+.022*sin(a*6-t);
                        double u=x+.22*cos(i*2.4)+r*cos(a),v=z+.22*sin(i*2.4)+r*sin(a);
                        if(n>0)line(lastX,y,lastZ,u,y,v,.014,.014,c,.43f,.43f);
                        lastX=u;lastZ=v;
                    }
                }
            }else{
                boolean across=s.type==1;
                double side=copySign(.145,across?-z:-x);
                for(int i=0;i<12;i++){
                    double d=.04+.12*rnd(i,2);
                    double a=phase+i*4.9+t*.42;
                    double u=.39*sin(a)+d*tanh(across?x:z),v=.39*cos(a*1.61)+d*tanh(y);
                    glow(x+(across?u:side),y+v,z+(across?side:u),.014+d*.19,c,(float)(.48+.35*sin(a*4)));
                }
            }
        }
        if(Config.get("qshade"))
            for(var it:mc.world.getEntitiesByClass(ItemEntity.class,mc.player.getBoundingBox().expand(14),e->e.isOnGround()&&e.getStack().hasGlint())){
                double x=it.getX()-cam.x,y=it.getY()-cam.y+.009,z=it.getZ()-cam.z,r=.32+.04*sin(t*3+it.getId());
                int c=0x975aff;
                for(int i=0;i<32;i++){
                    double a=i*PI/16,b=(i+1)*PI/16;
                    quad(x,y,z,c,.66f,x+r*cos(a),y,z+r*sin(a),c,0,x+r*cos(b),y,z+r*sin(b),c,0,x,y,z,c,.66f);
                }
            }
        if(Config.get("qblast"))for(var b:bursts){
            double k=min(1,(frame-b.born+t*20-floor(t*20))/34.);
            double x=b.x-cam.x,y=b.y-cam.y,z=b.z-cam.z;
            if(x*x+y*y+z*z>16384)continue;
            glow(x,y,z,3.6,0xffefc5,(float)exp(-14*k));
            for(int i=0;i<58;i++){
                double a=i*2.4,h=2*rnd(i,5)-1,r=sqrt(k)*(1.3+rnd(i,7)*2.1),w=r*sqrt(max(0,1-h*h));
                double u=x+cos(a)*w,v=y+h*r*.67+k*k*2.1,l=z+sin(a)*w;
                glow(u,v,l,.41+.72*sqrt(k),k<.18+.29*rnd(i,11)?0xff902c:0x483b42,(float)(.49*(1-k)));
                if(k<.45)line(u,v,l,u+(u-x)*.52,v+(v-y)*.52,l+(l-z)*.52,.036,.004,0xffbf65,(float)(.9-2*k),0);
            }
        }
        if(winter){
            var pos=new BlockPos.Mutable();
            for(int i=0;i<180;i++){
                double u=rnd(i,8)*24+t*(1.4+.7*rnd(i,7)),v=rnd(i,9)*24+.35*sin(t*1.9+i);
                double x=u-24*floor((u-cam.x+12)/24),z=v-24*floor((v-cam.z+12)/24);
                int bx=(int)floor(x),bz=(int)floor(z);
                if(!mc.world.isChunkLoaded(bx>>4,bz>>4))continue;
                int h=Rain.roofY(mc.world,bx,bz,pos);
                if(abs(h-cam.y)>5||!mc.world.getBlockState(pos).isSideSolidFullSquare(mc.world,pos,Direction.UP))continue;
                double lift=.5+.5*sin(t*2.2+i);
                float alpha=(float)(.16*lift*max(0,1-hypot(x-cam.x,z-cam.z)/11)*Rain.snow());
                if(alpha>.002)glow(x-cam.x,h-cam.y+.105+.27*lift*lift,z-cam.z,.14+.29*rnd(i,14),0xe0efff,alpha);
            }
        }
    }
}
