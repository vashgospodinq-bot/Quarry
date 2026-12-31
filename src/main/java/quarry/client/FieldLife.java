package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.*;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** Only client-observed geometry. World queries run on ticks, with bounded sample counts. */
final class FieldLife {
    record Mark(Vec3d pos,double rot,int color,int at,int life,int kind){}
    private static final Deque<Mark> marks=new ArrayDeque<>();
    private static final List<Vec3d> shadows=new ArrayList<>(),edges=new ArrayList<>();
    private static final Deque<Vec3d> track=new ArrayDeque<>();
    private static Vec3d foot,landing,pearl;
    private static int tick,side,landColor,until,totem;
    private static Object owner,dimension;
    private static boolean cold,cave;
    private static Vec3d ray(MinecraftClient mc,Vec3d a,Vec3d b){
        var h=mc.world.raycast(new RaycastContext(a,b,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,mc.player));
        return h.getType()==HitResult.Type.BLOCK?h.getPos():null;
    }
    static boolean inCave(){return cave;}
    static void sanctuary(){if(Config.get("sanctuary"))totem=tick+44;}
    static void finish(){if(Config.get("impactmemory"))until=tick+100;}
    static void reset(){
        marks.clear();edges.clear();shadows.clear();track.clear();
        until=totem=tick=0;foot=landing=pearl=null;cold=cave=false;
    }
    private static void mark(Vec3d p,double a,int c,int life,int kind){
        if(marks.size()>=56)marks.removeFirst();
        marks.add(new Mark(p,a,c,tick,life,kind));
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;var w=mc.world;
        if(owner!=p||dimension!=w){owner=p;dimension=w;reset();}
        if(p==null||w==null||mc.isPaused())return;
        tick++;
        marks.removeIf(m->tick-m.at>=m.life);
        var here=new Vec3d(p.getX(),p.getY(),p.getZ());
        var b=p.getBlockPos();
        if(Config.get("impactmemory")&&until<=tick&&tick%6==0){
            if(!Ledger.fighting())track.clear();
            else if(track.isEmpty()||track.getLast().squaredDistanceTo(here)>.15){
                track.add(here);if(track.size()>8)track.removeFirst();
            }
        }
        if(!Config.get("impactmemory"))track.clear();
        pearl=landing=null;
        if(Config.get("pearlland")&&(p.getMainHandStack().isOf(Items.ENDER_PEARL)||p.getOffHandStack().isOf(Items.ENDER_PEARL))){
            var v=p.getRotationVec(1).multiply(1.5).add(p.getVelocity().multiply(1,p.isOnGround()?0:1,1));
            Vec3d q=p.getEyePos().add(0,-.1,0);
            for(int i=0;i<76;i++){
                Vec3d n=q.add(v);pearl=ray(mc,q,n);if(pearl!=null)break;
                q=n;v=v.multiply(.99).add(0,-.03,0);
            }
        }
        if(Config.get("flightpad")&&p.isGliding()){
            Vec3d v=p.getVelocity();
            landing=ray(mc,here,here.add(v.multiply(min(65.,88/max(.1,v.length())))));
            landColor=v.y<-.8||v.length()>2.3?0xff576c:v.length()>1.45?0xffbf65:0x66ffc4;
        }
        if(Config.get("dynprints")&&p.isOnGround()&&(foot==null||here.squaredDistanceTo(foot)>.31)){
            var s=w.getBlockState(b.down());
            int c=s.isOf(Blocks.SAND)||s.isOf(Blocks.RED_SAND)?0x8f5d34:s.isOf(Blocks.MUD)||s.isOf(Blocks.DIRT)||w.getBlockState(b).isOf(Blocks.MUD)?0x43291a:
              s.isOf(Blocks.SNOW_BLOCK)||w.getBlockState(b).isOf(Blocks.SNOW)||Habitat.season()==4?0x849bb9:0;
            foot=here;double a=toRadians(p.bodyYaw);double r=(side++%2==0?1:-1)*.13;
            if(c!=0)mark(here.add(cos(a)*r,.015,sin(a)*r),a,c,125,0);
        }
        if(tick%4==0){
            shadows.clear();
            boolean shade=Config.get("contactshade"),water=Config.get("livingwater");
            if(shade||water){
                int count=0;
                for(var e:w.getOtherEntities(null,p.getBoundingBox().expand(13))){
                    if(!(e instanceof LivingEntity||e instanceof ItemEntity)||e.isInvisible()||e.isSpectator())continue;
                    if(++count>26)break;
                    Vec3d q=new Vec3d(e.getX(),e.getY(),e.getZ());
                    if(water&&e.isTouchingWater()&&(tick+e.getId()*4)%16<4){
                        var pos=e.getBlockPos();
                        if(w.getFluidState(pos).isEmpty())pos=pos.down();
                        for(int j=0;j<3&&!w.getBlockState(pos.up()).getFluidState().isEmpty();j++)pos=pos.up();
                        if(w.getBlockState(pos).isOf(Blocks.WATER)&&w.getBlockState(pos.up()).isAir())
                            mark(new Vec3d(q.x,pos.getY()+.902,q.z),0,0x9beaff,26,1);
                    }
                    if(shade&&!e.isTouchingWater()&&!(Config.get("softshadows")&&e.isOnGround()&&(e instanceof ItemEntity||e instanceof net.minecraft.entity.player.PlayerEntity))){
                        var h=ray(mc,q.add(0,.35,0),q.add(0,-1.4,0));
                        if(h!=null)shadows.add(h.add(0,.018,0));
                    }
                }
            }
            cave=Config.get("caveair")&&w.getDimension().hasSkyLight()&&!w.isSkyVisible(b.up())&&p.getY()<63&&!p.isSubmergedInWater();
            cold=Config.get("frostbreath")&&!p.isSubmergedInWater()&&(Scenes.cold()||Habitat.season()==4);
        }
        if(tick%12==0){
            edges.clear();
            if(Config.get("roofdrips")&&(Config.get("rain")||w.isRaining())&&Habitat.season()!=4&&w.getDimension().hasSkyLight()){
                for(int i=-6;i<=6&&edges.size()<18;i++)for(int j=-6;j<=6&&edges.size()<18;j++){
                    var q=b.add(i,0,j);
                    if(!w.isChunkLoaded(q.getX()>>4,q.getZ()>>4))continue;
                    int h=w.getTopY(net.minecraft.world.Heightmap.Type.WORLD_SURFACE,q.getX(),q.getZ());
                    if(h<=p.getY()+1||h>p.getY()+9)continue;
                    var roof=new BlockPos(q.getX(),h-1,q.getZ());
                    if(!w.getBlockState(roof.down()).isAir())continue;
                    for(Direction dir:Direction.Type.HORIZONTAL){
                        var air=roof.offset(dir);
                        if(w.getBlockState(air).isAir()&&w.isSkyVisible(air)){
                            var start=new Vec3d(roof.getX()+.5+dir.getOffsetX()*.56,h,roof.getZ()+.5+dir.getOffsetZ()*.56);
                            var stop=ray(mc,start,start.add(0,-11,0));
                            if(stop!=null){edges.add(start);edges.add(stop);}
                            break;
                        }
                    }
                }
            }
        }
    }
    private static void beacon(Vec3d target,Vec3d cam,double t,int color,double r){
        if(target==null)return;
        var v=target.subtract(cam);double y=v.y+.038;
        ring(v.x,y,v.z,r,.025,color,.9F);
        ring(v.x,y+.06+.08*sin(t*3),v.z,r*.64,.014,color,.68F);
        for(int i=0;i<4;i++){
            double a=t+i*PI/2,x=v.x+r*cos(a),z=v.z+r*sin(a);
            line(x,y,z,x,y+.44,z,.025,.006,color,.9F,0);
        }
    }
    static void render(MinecraftClient mc,Vec3d cam,double t,double x,double y,double z,boolean third){
        int ink=Config.uiAccent();var p=mc.player;
        beacon(pearl,cam,t,ink,.41);beacon(landing,cam,t,landColor,1.12);
        for(Mark m:marks){
            var q=m.pos.subtract(cam);float f=1-(tick-m.at)/(float)m.life;
            if(m.kind==1){
                if(Config.get("livingwater"))ring(q.x,q.y,q.z,.12+1.18*(1-f),.018,m.color,.65F*f);
            }else if(Config.get("dynprints")){
                double u=sin(m.rot)*.108,v=cos(m.rot)*.108;
                line(q.x+u,q.y,q.z-v,q.x-u,q.y,q.z+v,.067,.079,m.color,.87F*f,.86F*f);
            }
        }
        for(var pt:shadows){
            var q=pt.subtract(cam);
            SoftContact.draw(q.x,q.y,q.z,.4,.34,.38F);
        }
        for(int j=0;j+1<edges.size();j+=2){
            var a=edges.get(j).subtract(cam);var b=edges.get(j+1).subtract(cam);
            double u=t*1.65+j*.31;u-=floor(u);
            double m=a.y+(b.y-a.y)*u*u;
            line(a.x,m,a.z,a.x,min(a.y,m+.52),a.z,.016,.004,0xa0deff,.85F,.05F);
            ring(b.x,b.y+.024,b.z,.31*u,.013,0xb9edff,(float)(1-u));
        }
        if(cave)for(int i=0;i<36;i++){
            double u=x+4*sin(i*45),v=z+4*cos(i*73),h=(t*.7+i*.618)%1;
            if(i%5==0)line(u,y+3-h*3,v,u,y+3.12-h*3,v,.012,.002,0x96dafa,.5F,.06F);
            else glow(u,y+1+sin(t*.4+i),v,.028,0xffdeaf,.44F);
            if(i%3==0)glow(u+sin(t*.45),y+.25,v,1.2,0x99b6db,.049F);
        }
        if(cold){
            double phase=t%3;
            var v=p.getRotationVec(1);double head=p.getEyeY()-p.getY();
            for(int j=0;j<12;j++){
                double u=phase-j*.052;if(u<0||u>1)continue;
                double r=.32+.75*u;
                glow(x+v.x*r+.06*sin(j),y+head-.14+v.y*r+.22*u,z+v.z*r+.055*cos(j),.07+.16*u,0xdbefff,(float)(.2*sin(PI*u)));
            }
        }
        if(totem>tick&&Config.get("sanctuary")){
            float f=(totem-tick)/44F;double r=2.2*min(1,(1-f)*6);
            for(int i=0;i<9;i++){
                double a=i*PI/18;
                ring(x,y+.1+r*sin(a),z,r*cos(a),.022,0xffd278,.77F*f);
            }
            for(int i=0;i<12;i++)glow(x+r*cos(i*PI/6+t),y+.12+(1-f)*1.5,z+r*sin(i*PI/6+t),.13,0xffeeab,f);
        }
        if(until>tick&&Config.get("impactmemory"))for(var pt:track){
            var q=pt.subtract(cam);float f=(until-tick)*.004F;
            glow(q.x,q.y+1.59,q.z,.26,ink,f);
            for(int i=-1;i<=1;i++)line(q.x+rx*i*.18,q.y+.1,q.z+rz*i*.18,q.x,q.y+1.38,q.z,.115,.28,ink,.1F*f,f);
        }
        if(third&&!p.isInvisible()&&Config.get("potionaura")){
            int j=0;
            for(var effect:p.getStatusEffects()){
                int color=effect.getEffectType().value().getColor();
                for(int i=0;i<14;i++){
                    double a=t*2+j*2.4+i*.21;
                    glow(x+.56*cos(a),y+.1+(t*.72+i*.07+j*.43)%1.8,z+.56*sin(a),.07,color,.77F);
                }
                if(++j==5)break;
            }
        }
        if(third&&!p.isInvisible()&&Config.get("armorfracture")){
            double a=toRadians(p.bodyYaw);
            for(int j=0;j<4;j++){
                var piece=p.getEquippedStack(ARMOR[j]);
                if(!piece.isDamageable())continue;
                double wear=piece.getDamage()/(double)piece.getMaxDamage();
                for(int i=0;i<(int)(wear*8);i++){
                    double u=.09*sin(i*41),v=.09*sin((i+1)*41),h=y+p.getHeight()* (.98-j*.232)-i*.044;
                    for(int s=-1;s<=1;s+=2){
                        double r=(j==0?.33:.265)*s;
                        line(x+u*cos(a)-r*sin(a),h,z+u*sin(a)+r*cos(a),x+v*cos(a)-r*sin(a),h-.044,z+v*sin(a)+r*cos(a),.013,.012,0xff8044,.96F,.85F);
                    }
                }
            }
        }
    }
    private static final EquipmentSlot[] ARMOR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
}
