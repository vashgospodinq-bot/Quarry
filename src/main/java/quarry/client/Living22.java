package quarry.client;

import java.util.*;
import java.nio.ByteBuffer;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.registry.tag.*;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class Living22 {
    private record Patch(Vec3d p,int kind,int seed){}
    private record Trace(Vec3d p,double angle,int kind,int born,Direction side){}
    private record Gate(Vec3d p,boolean x,int width,int height){}
    private static final List<Patch> patches=new ArrayList<>();
    private static final ArrayDeque<Trace> marks=new ArrayDeque<>();
    private static final Map<Integer,Vec3d> shots=new HashMap<>();
    private static final List<ArrowEntity> arrows=new ArrayList<>();
    private static Object world;
    private static int tick,wet,foot;
    private static final Map<Trace,Vec3d> landed=new HashMap<>();
    private static Vec3d prev,crit;
    private static Gate gate;
    private static EnderPearlEntity pearl;
    private static long strike;
    private static void add(Vec3d p,double a,int type,Direction normal){
        if(marks.size()>=240)marks.removeFirst();
        marks.add(new Trace(p,a,type,tick,normal));
    }
    static Vec3d at(Entity e){return new Vec3d(e.getX(),e.getY(),e.getZ());}
    static void totem(Entity e){if(e!=null&&Config.get("goldform"))add(at(e),toRadians(e.getYaw()),3,Direction.UP);}
    static void critical(Entity e){
        if(Config.get("critbend")){crit=at(e).add(0,e.getHeight()*.52,0);strike=System.nanoTime();}
    }
    static void shield(Entity e){
        if(Config.get("shieldfall"))add(at(e).add(0,1.27,0).add(e.getRotationVec(1).multiply(.82)),toRadians(e.getYaw()),2,Direction.UP);
    }
    private static HitResult surface(MinecraftClient mc,Vec3d a,Vec3d b){
        return mc.world.raycast(new RaycastContext(a,b,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,mc.player));
    }
    static void tick(MinecraftClient mc){
        var w=mc.world;var p=mc.player;
        if(world!=w||p==null){
            world=w;patches.clear();marks.clear();landed.clear();shots.clear();arrows.clear();prev=crit=null;pearl=null;gate=null;wet=tick=0;
        }
        if(w==null||p==null||mc.isPaused())return;
        tick++;marks.removeIf(m->tick-m.born>180);
        landed.keySet().removeIf(m->tick-m.born>180);
        for(Trace m:marks)if(m.kind==1&&!landed.containsKey(m)){
            double q=min(1,(tick-m.born)/92.),r=max(0,q-1./92);
            Vec3d u=m.p.add(sin(m.angle+r*6)*.59+r*.81,-9*r,cos(m.angle+r*6)*.53);
            Vec3d v=m.p.add(sin(m.angle+q*6)*.59+q*.81,-9*q,cos(m.angle+q*6)*.53);
            var h=(net.minecraft.util.hit.BlockHitResult)surface(mc,new Vec3d(v.x,u.y,v.z),v);
            if(h.getType()==HitResult.Type.BLOCK&&h.getSide()==Direction.UP)landed.put(m,h.getPos().add(0,.012,0));
        }
        Vec3d pos=at(p);
        if(p.isTouchingWater()){wet=155;prev=pos;}
        else if(wet>0&&--wet>0&&Config.get("wetprint")&&p.isOnGround()&&prev!=null&&prev.squaredDistanceTo(pos)>.26){
            double a=atan2(prev.x-pos.x,pos.z-prev.z),side=(foot++%2==0?.126:-.126);
            prev=pos;
            var u=pos.add(side*cos(a),.23,side*sin(a));
            var hit=surface(mc,u,u.add(0,-.6,0));
            if(hit.getType()==HitResult.Type.BLOCK)add(hit.getPos().add(0,.006,0),a,0,Direction.UP);
        }
        if(tick%11==1)scan(mc);
        if(Config.get("leafrest")&&tick%3==0&&!patches.isEmpty()){
            int start=floorMod(tick*149,patches.size());
            for(int j=0;j<min(30,patches.size());j++){
                Patch l=patches.get((start+j)%patches.size());
                if(l.kind==2){add(l.p,tick*2.4,1,Direction.UP);break;}
            }
        }
        arrows.clear();pearl=null;
        var alive=new HashSet<Integer>();
        if(Config.get("arrowwake")||Config.get("stonehit")||Config.get("pearlbend"))
        for(Entity e:w.getEntities()){
            if(e.squaredDistanceTo(p)>64*64)continue;
            if(e instanceof EnderPearlEntity orb&&(pearl==null||orb.squaredDistanceTo(p)<pearl.squaredDistanceTo(p)))pearl=orb;
            if(e instanceof ArrowEntity a){
                var here=at(a);int id=e.getId();alive.add(id);
                if(a.getVelocity().lengthSquared()>.006){
                    arrows.add(a);shots.put(id,here);
                }else{
                    var old=shots.remove(id);
                    if(old==null||!Config.get("stonehit"))continue;
                    var hit=(net.minecraft.util.hit.BlockHitResult)surface(mc,old,here.add(here.subtract(old).normalize().multiply(.35)));
                    if(hit.getType()==HitResult.Type.BLOCK)add(hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(.009)),id,4,hit.getSide());
                }
            }
        }
        shots.keySet().retainAll(alive);
    }
    private static void scan(MinecraftClient mc){
        var w=mc.world;var p=mc.player;patches.clear();gate=null;
        boolean flowers=Config.get("glowgarden")||Config.get("floraecho"),leaves=Config.get("leafrest"),water=Config.get("cascadefog"),portal=Config.get("portalnight");
        if(!flowers&&!leaves&&!water&&!portal)return;
        var root=p.getBlockPos();
        double best=1e6;
        for(int i=-12;i<=12;i++)for(int j=-12;j<=12;j++){
            var base=root.add(i,0,j);
            if(!w.isChunkLoaded(base.getX()>>4,base.getZ()>>4))continue;
            for(int k=-5;k<=9;k++){
                var b=base.up(k);var s=w.getBlockState(b);
                if(s.isAir())continue;
                Vec3d center=Vec3d.ofCenter(b);
                int seed=b.hashCode()&65535;
                if(flowers&&(s.isIn(BlockTags.FLOWERS)||s.isOf(Blocks.FERN)||s.isOf(Blocks.SHORT_GRASS)))
                    patches.add(new Patch(center,s.isIn(BlockTags.FLOWERS)?0:5,seed));
                if((water||flowers)&&s.getFluidState().isIn(FluidTags.WATER)){
                    boolean falling=w.getFluidState(b.up()).isIn(FluidTags.WATER)&&!w.getFluidState(b.down()).isIn(FluidTags.WATER);
                    if(water&&falling&&(w.isAir(b.north())||w.isAir(b.south())||w.isAir(b.east())||w.isAir(b.west())))
                        patches.add(new Patch(center.add(0,-.32,0),1,seed));
                    else if(flowers&&seed%7==0&&w.isAir(b.up()))patches.add(new Patch(center.add(0,.5,0),3,seed));
                }
                if(leaves&&s.isIn(BlockTags.LEAVES)&&w.isAir(b.down()))patches.add(new Patch(center.add(0,-.53,0),2,seed));
                if(portal&&s.isOf(Blocks.NETHER_PORTAL)){
                    boolean x=s.get(NetherPortalBlock.AXIS)==Direction.Axis.X;
                    var dir=x?Direction.EAST:Direction.SOUTH;
                    if(w.getBlockState(b.down()).isOf(Blocks.NETHER_PORTAL)||w.getBlockState(b.offset(dir,-1)).isOf(Blocks.NETHER_PORTAL))continue;
                    int width=1,height=1;
                    while(width<21&&w.getBlockState(b.offset(dir,width)).isOf(Blocks.NETHER_PORTAL))width++;
                    while(height<21&&w.getBlockState(b.up(height)).isOf(Blocks.NETHER_PORTAL))height++;
                    double d=center.squaredDistanceTo(at(p));
                    if(d<best){best=d;gate=new Gate(center.add(x?(width-1)*.5:0,(height-1)*.5,x?0:(width-1)*.5),x,width,height);}
                }
            }
        }
    }
    static int effects(MinecraftClient mc){
        int mask=0;
        if(Config.get("riverprism")&&mc.player.isSubmergedInWater())mask|=1;
        if(Config.get("dawnveil")&&mc.world.getDimension().hasSkyLight())mask|=2;
        if(Config.get("critbend")&&crit!=null&&System.nanoTime()-strike<460000000L)mask|=4;
        if(Config.get("pearlbend")&&pearl!=null&&!pearl.isRemoved())mask|=8;
        if(Config.get("portalnight")&&gate!=null)mask|=16;
        if(Config.get("solardisk")&&mc.world.isDay()&&mc.world.getDimension().hasSkyLight())mask|=32;
        if(Config.get("branchstorm")&&mc.world.getDimension().hasSkyLight()&&(Config.setting("branchstorm","rain")==0||Config.get("rain")||mc.world.isRaining()))mask|=64;
        return mask;
    }
    private static void point(ByteBuffer b,Vec3d v,float a){b.putFloat((float)v.x).putFloat((float)v.y).putFloat((float)v.z).putFloat(a);}
    static void uniforms(ByteBuffer b,MinecraftClient mc,Vec3d eye,float partial,int mask){
        double day=floorMod(mc.world.getTimeOfDay(),24000L);
        double dawn=exp(-pow(min(day,24000-day)/1650.,2));
        double clock=(mc.world.getTime()+partial)*.05;
        double age=clock%max(1,Config.setting("branchstorm","delay"));
        double flash=age>.84?0:exp(-age*7)+.46*exp(-abs(age-.29)*18);
        b.putFloat(mask).putFloat((float)dawn).putFloat((float)flash).putFloat((float)(clock%4096));
        point(b,(mask&4)==0?Vec3d.ZERO:crit.subtract(eye),(float)clamp((System.nanoTime()-strike)*1e-9/.46,0,1));
        point(b,(mask&8)==0?Vec3d.ZERO:pearl.getLerpedPos(partial).subtract(eye),gate==null?0:gate.height);
        point(b,gate==null?Vec3d.ZERO:gate.p.subtract(eye),gate==null?0:gate.x?gate.width:-gate.width);
    }
    static void draw(MinecraftClient mc,Vec3d cam,float partial){
        if(mc.world==null||world!=mc.world)return;
        double t=(tick+partial)*.05;
        boolean night=!mc.world.isDay();
        for(var l:patches){
            var v=l.p.subtract(cam);double x=v.x,y=v.y,z=v.z,s=l.seed+t;
            if(l.kind==1&&Config.get("cascadefog")){
                for(int j=0;j<19;j++){
                    double age=t*.84+rnd(j,l.seed);age-=floor(age);
                    double a=j*2.4+l.seed,r=.32+age*1.26;
                    glow(x+r*cos(a),y+age*.9,z+r*sin(a),.26+age*.62,0xc6edff,(float)(.18*sin(age*PI)));
                    glow(x+.81*r*cos(a),y+.69*sin(PI*age),z+.81*r*sin(a),.032,0xeaffff,(float)(.6*(1-age)));
                }
            }
            if(!night)continue;
            if((l.kind==0||l.kind==3)&&Config.get("glowgarden")){
                for(int i=0;i<3;i++){
                    double a=s+i*17,u=x+.62*cos(a),h=y+.54+.39*sin(a*1.53),b=z+.73*sin(a*.77);
                    float f=(float)pow(.5+.5*cos(a*2.4),2);
                    glow(u,h,b,.15,0xc2ff73,f*.42f);glow(u,h,b,.026,0xfff999,f);
                }
            }
            if((l.kind==5||l.kind==0)&&Config.get("floraecho")){
                double distance=l.p.squaredDistanceTo(at(mc.player));
                float a=(float)(exp(-distance*.065)*(.68+.32*sin(s*2-sqrt(distance)*1.5)));
                glow(x,y,z,.69,0x3693fa,a*.34f);
                for(int i=0;i<5;i++)glow(x+.18*cos(s+i*2.4),y+.16+.12*sin(s+i),z+.18*sin(s+i*2.4),.058,0x79ffdc,a);
            }
        }
        if(Config.get("arrowwake"))for(var a:arrows){
            var v=a.getVelocity().normalize();var u=v.crossProduct(abs(v.y)>.9?new Vec3d(1,0,0):new Vec3d(0,1,0)).normalize();
            var side=v.crossProduct(u);var start=a.getLerpedPos(partial).subtract(cam);
            for(int k=0;k<2;k++){
                Vec3d last=start;
                for(int i=1;i<=22;i++){
                    double q=i/22.,angle=t*8+q*8+k*PI;
                    Vec3d p=start.add(v.multiply(-q*2.25)).add(u.multiply(.13*q*cos(angle))).add(side.multiply(.13*q*sin(angle)));
                    line(last.x,last.y,last.z,p.x,p.y,p.z,.013,.011,0xc6edff,(float)(.51*(1-q)),(float)(.51*(1-q)));last=p;
                }
            }
        }
        for(var m:marks){
            double age=tick+partial-m.born,a=m.angle;
            Vec3d v=m.p.subtract(cam);
            double x=v.x,y=v.y,z=v.z;
            if(m.kind==0&&Config.get("wetprint")){
                float f=(float)max(0,1-age/140);
                for(int i=0;i<9;i++){
                    double d=(i-4)*.039;
                    if(i==3)continue;
                    double w=i<3?.055:.075-.008*abs(i-6);
                    flat(x-d*sin(a),z+d*cos(a),x-(d+.034)*sin(a),z+(d+.034)*cos(a),y,w,0x16324e,f*.54f);
                }
            }else if(m.kind==1&&Config.get("leafrest")){
                double q=min(1,age/92.),u=x+sin(a+q*6)*.59+q*.81,b=z+cos(a+q*6)*.53;
                var spot=landed.get(m);
                if(spot==null&&q>=1)continue;
                double height=spot==null?y-9:spot.y-cam.y;
                double l=spot==null?y-9*q:height;
                if(spot!=null){u=spot.x-cam.x;b=spot.z-cam.z;}
                double turn=a+min(q,(y-height)/9)*5,dx=cos(turn)*.12,dz=sin(turn)*.12;
                float f=(float)min(1,max(0,(180-age)/48));
                int c=Habitat.season()==3?0xf09738:0x94be4d;
                quad(u-dx,l,b-dz,c,f,u-dz*.5,l+.02,b+dx*.5,0xffd25b,f,u+dx,l,b+dz,c,f,u+dz*.5,l+.02,b-dx*.5,0x668733,f);
            }else if(m.kind==2&&age<19&&Config.get("shieldfall")){
                double q=age/19;
                for(int j=0;j<29;j++){
                    double dx=cos(a+j*2.4),dz=sin(a+j*2.4),u=x+dx*q,h=y+q*rnd(j,1)*1.7-2*q*q,b=z+dz*q;
                    line(u,h,b,u+.09*dx,h+.09*sin(j+q*9),b+.09*dz,.066,.006,j%3==0?0xe2eefc:0xb27646,(float)(1-q),.02f);
                }
            }else if(m.kind==3&&age<40&&Config.get("goldform")){
                double q=age/40;
                for(int j=0;j<156;j++){
                    double h=rnd(j,3)*1.79,d=(h>1.42?.24:h>.76?.31:.19)*(j%2==0?1:-1);
                    if(h>.87&&h<1.37&&j%3==0)d*=1.55;
                    double k=pow(1-q,3),r=(.6+rnd(j,4))*k,angle=j*2.4+q*5;
                    glow(x+cos(a)*d+r*cos(angle),y+h*(1-k),z+sin(a)*d+r*sin(angle),.064,j%4==0?0xfffee2:0xffbc22,(float)sin(q*PI));
                }
            }else if(m.kind==4&&Config.get("stonehit")){
                var normal=Vec3d.of(m.side.getVector());
                var u=m.side.getAxis()==Direction.Axis.Y?new Vec3d(1,0,0):new Vec3d(0,1,0);
                var b=normal.crossProduct(u);float f=(float)max(0,min(1,(180-age)/70));
                for(int j=0;j<9;j++){
                    Vec3d last=v;
                    for(int k=1;k<=4;k++){
                        double angle=a+j*.698+sin(k*3.6+j)*.29,r=.058*k*(.5+rnd(j,7));
                        var next=v.add(u.multiply(r*cos(angle))).add(b.multiply(r*sin(angle)));
                        line(last.x,last.y,last.z,next.x,next.y,next.z,.012/k,.009/k,0x251725,f,f);last=next;
                    }
                }
            }
        }
    }
}
