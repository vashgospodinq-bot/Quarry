package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class PulseGear {
    private static final EquipmentSlot[] pieces={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final int[] remaining=new int[4];
    private static Object owner;
    private static boolean bow,armed;
    private static long release,shatter,clash;
    private static int broken;
    private static Vec3d front,origin,aim,collision;
    private static final Deque<Wave> wakes=new ArrayDeque<>();
    private record Wave(Vec3d point,long born){}
    private static int tick;
    private static long shotDeadline,duel;
    private static Vec3d crossing;
    private static final ArrayList<Vec3d> arc=new ArrayList<>(62);
    static void contact(net.minecraft.entity.LivingEntity p,net.minecraft.entity.LivingEntity e){
        if(!Config.get("gearfx")||!p.getMainHandStack().isIn(net.minecraft.registry.tag.ItemTags.SWORDS)
            ||!e.getMainHandStack().isIn(net.minecraft.registry.tag.ItemTags.SWORDS)||e.getHandSwingProgress(.5F)<=0)return;
        duel=System.nanoTime();crossing=p.getEyePos().lerp(e.getEyePos(),.66).add(0,-.28,0);
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(owner!=p){
            owner=p;bow=armed=false;aim=front=collision=null;
            shotDeadline=duel=0;crossing=null;arc.clear();Arrays.fill(remaining,0);wakes.clear();shatter=release=0;
        }
        if(p==null||mc.world==null)return;
        tick++;
        long now=System.nanoTime();
        var item=p.getActiveItem();
        boolean enabled=Config.get("gearfx");
        boolean draw=enabled&&p.isUsingItem()&&item.isOf(Items.BOW);
        if(bow&&!draw&&armed&&enabled&&p.getMainHandStack().isOf(Items.BOW)&&mc.currentScreen==null){
            shotDeadline=now+360000000L;
        }
        if(enabled&&now<shotDeadline){
            for(var arrow:mc.world.getEntitiesByClass(net.minecraft.entity.projectile.ArrowEntity.class,p.getBoundingBox().expand(9),
                a->a.getOwner()==p&&a.age<=4&&a.getVelocity().lengthSquared()>.2)){
                front=arrow.getVelocity().normalize();origin=p.getEyePos().add(front.multiply(.52));release=now;shotDeadline=0;break;
            }
        }
        bow=draw;armed=draw&&p.getItemUseTime()>=20;
        for(int i=0;i<4;i++){
            var piece=p.getEquippedStack(pieces[i]);
            if(enabled&&piece.isEmpty()&&remaining[i]>0&&remaining[i]<12&&p.hurtTime>0){
                broken=i;shatter=now;
            }
            remaining[i]=piece.isDamageable()?piece.getMaxDamage()-piece.getDamage():0;
        }
        if(Config.get("surfacefx")&&tick%5==0&&(p.isTouchingWater()||p.hasVehicle()&&p.getVehicle().isTouchingWater())&&
            (p.hasVehicle()?p.getVehicle():p).getVelocity().horizontalLengthSquared()>.002){
            var b=p.getBlockPos();
            if(!mc.world.getFluidState(b).isEmpty()&&!mc.world.getFluidState(b.up()).isEmpty())b=b.up();
            if(mc.world.getFluidState(b).isEmpty())b=b.down();
            var water=mc.world.getFluidState(b);
            if(water.isIn(net.minecraft.registry.tag.FluidTags.WATER)&&mc.world.getFluidState(b.up()).isEmpty()){
                wakes.add(new Wave(new Vec3d(p.getX(),b.getY()+water.getHeight(mc.world,b)+.03,p.getZ()),now));
                if(wakes.size()>12)wakes.removeFirst();
            }
        }
        while(!wakes.isEmpty()&&now-wakes.peekFirst().born>2100000000L)wakes.removeFirst();
        aim=null;arc.clear();
        if(Config.get("kitcheck")&&(p.getMainHandStack().isOf(Items.SPLASH_POTION)||p.getMainHandStack().isOf(Items.LINGERING_POTION))){
            double yaw=toRadians(p.getYaw()),pitch=toRadians(p.getPitch());
            Vec3d pos=p.getEyePos().add(0,-.1,0);
            Vec3d v=new Vec3d(-sin(yaw)*cos(pitch),-sin(pitch-.349),cos(yaw)*cos(pitch)).normalize().multiply(.5).add(p.getVelocity());
            arc.add(pos);
            var entities=mc.world.getOtherEntities(p,p.getBoundingBox().expand(35),a->a instanceof net.minecraft.entity.LivingEntity&&a.isAlive()&&!a.isSpectator());
            for(int j=0;j<60;j++){
                var hit=mc.world.raycast(new RaycastContext(pos,pos.add(v),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
                Vec3d end=hit.getType()==HitResult.Type.MISS?pos.add(v):hit.getPos();
                boolean contact=false;
                for(var entity:entities){
                    var clip=entity.getBoundingBox().expand(.15).raycast(pos,end);
                    if(clip.isPresent()){end=clip.get();contact=true;}
                }
                arc.add(end);
                if(contact||hit.getType()!=HitResult.Type.MISS){aim=end;break;}
                pos=pos.add(v);v=v.multiply(.99).add(0,-.05,0);
            }
        }
    }
    static void block(){
        var p=MinecraftClient.getInstance().player;
        if(p==null||!Config.get("gearfx"))return;
        clash=System.nanoTime();collision=p.getEyePos().add(p.getRotationVec(1).multiply(.88)).add(0,-.25,0);
    }
    static double vibration(){
        double t=(System.nanoTime()-release)*1e-9;
        return t<.38&&Config.get("gearfx")?.024*exp(-11*t)*sin(t*83):0;
    }
    static void render(MinecraftClient mc,Vec3d eye,double t){
        long now=System.nanoTime();
        if(aim!=null&&Config.get("kitcheck")){
            for(int i=1;i<arc.size();i++){
                var l=arc.get(i-1).subtract(eye);var r=arc.get(i).subtract(eye);
                line(l.x,l.y,l.z,r.x,r.y,r.z,.008,.008,Ui.lerp(0x96eaff,0xc5a1ff,i/(float)arc.size()),.71F,.5F);
            }
            var a=aim.subtract(eye);ring(a.x,a.y+.025,a.z,4,.018,0x82e4ff,.55F);
            glow(a.x,a.y+.027,a.z,.12,0xe4fcff,.86F);
        }
        if(Config.get("surfacefx"))for(var w:wakes){
            double u=(now-w.born)*1e-9/2.1;var a=w.point.subtract(eye);
            if(u>=0&&u<1)ring(a.x,a.y,a.z,.17+u*1.21,.025*(1-u),0xcafcff,(float)(.38*(1-u)));
        }
        if(!Config.get("gearfx"))return;
        double spark=(now-duel)*1.e-9/.42;
        if(crossing!=null&&spark<1){
            var c=crossing.subtract(eye);
            glow(c.x,c.y,c.z,.64*(1-spark),0xffefcf,(float)(.94*(1-spark)));
            for(int j=0;j<24;j++){
                double angle=j*2.4,r=(.36+rnd(j,17))*sqrt(spark),l=r*(.48+.46*spark);
                double dx=cos(angle),dy=sin(angle),dz=sin(7.*angle);
                line(c.x+l*dx,c.y+l*dy-spark*spark*.6,c.z+l*dz,c.x+r*dx,c.y+r*dy-spark*spark*.6,c.z+r*dz,
                    .012,.002,j%3==0?0x95ddff:0xffb450,(float)(1-spark),0);
            }
        }
        double u=(now-release)*1.e-9/.34;
        if(front!=null&&u<1){
            var center=origin.subtract(eye).add(front.multiply(u*2.5));
            Vec3d side=front.crossProduct(abs(front.y)>.95?new Vec3d(1,0,0):new Vec3d(0,1,0)).normalize(),up=front.crossProduct(side);
            double r=.06+.76*sqrt(u);
            Vec3d prev=center.add(side.multiply(r));
            for(int j=1;j<=36;j++){
                var point=center.add(side.multiply(r*cos(TAU*j/36))).add(up.multiply(r*sin(TAU*j/36)));
                line(prev.x,prev.y,prev.z,point.x,point.y,point.z,.013,.013,0xbeeaff,(float)(1-u),(float)(1-u));prev=point;
            }
        }
        var p=mc.player;
        double x=p.getX()-eye.x,y=p.getY()-eye.y,z=p.getZ()-eye.z;
        double v=(now-shatter)*1e-9/.7;
        if(v<1&&!mc.options.getPerspective().isFirstPerson()){
            double base=y+switch(broken){case 0->1.47;case 1->.78;case 2->.32;default->.04;};
            double height=switch(broken){case 0->.51;case 1->.72;case 2->.59;default->.31;};
            double radius=broken==0?.34:.305;
            for(int row=0;row<6;row++)for(int i=0;i<16;i++){
                double f=rnd(i+row*16,12)*.46+.36*row/6.,k=(v-f)/.21;
                if(k>=1)continue;
                double alpha=.61*(1-max(0,k)),h=base+height*row/6.+.18*max(0,k);
                double a=i*TAU/16,b=(i+1)*TAU/16,r=radius+.12*max(0,k);
                double x0=x+r*cos(a),x1=x+r*cos(b),z0=z+r*sin(a),z1=z+r*sin(b);
                int color=k>0?0xe4ffff:0x87a4d6;
                quad(x0,h,z0,color,(float)alpha,x1,h,z1,color,(float)alpha,
                    x1,h+height/6.,z1,color,(float)alpha,x0,h+height/6.,z0,color,(float)alpha);
            }
        }
        if(v<1)for(int i=0;i<18;i++){
            double q=i*2.4,r=.19+v*(.33+.4*rnd(i,3)),h=y+1.68-broken*.46+v*.6-v*v*1.2;
            line(x+r*cos(q),h,z+r*sin(q),x+r*cos(q)+.05*cos(q),h+.071,z+r*sin(q),.028,.003,0x9cfaff,(float)(1-v),0);
        }
        double age=(now-clash)*1e-9/.28;
        if(collision!=null&&age<1){
            var q=collision.subtract(eye);
            for(int j=0;j<8;j++){
                double a=j*2.4,r=.11+.41*age;
                line(q.x,q.y,q.z,q.x+r*cos(a),q.y+r*sin(a),q.z+.16*cos(a*5),.012,.001,0xffe1a6,(float)(1-age),0);
            }
        }
        var active=p.getActiveItem();
        if(p.isUsingItem()&&active.isOf(Items.ENCHANTED_GOLDEN_APPLE)){
            for(int i=0;i<18;i++){
                double a=t*5+TAU*i/18,h=(t*1.2+i*.11)%1.7;
                glow(x+.43*cos(a),y+h,z+.43*sin(a),.099,i%3==0?0xe093ff:0xffce51,(float)(.61*sin(h*PI/1.7)));
            }
        }
    }
}
