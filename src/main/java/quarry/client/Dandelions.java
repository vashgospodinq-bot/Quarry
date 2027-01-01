package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.*;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class Dandelions {
    private static final String KEY="nova112";
    private static final List<Bloom> flowers=new ArrayList<>();
    private static final Random random=new Random();
    private static Object world;
    private static final class Bloom {
        Vec3d p,prev;
        final double seed=random.nextDouble()*6.28, radius=.068+random.nextDouble()*.064;
        final int life=100+random.nextInt(81);
        int age,rest;
        Bloom(Vec3d pos){p=prev=pos;}
    }
    static void tick(MinecraftClient mc){
        if(world!=mc.world||mc.player==null||!Config.get(KEY)){
            flowers.clear();world=mc.world;
        }
        if(mc.world==null||mc.player==null||!Config.get(KEY))return;
        var w=mc.world;var player=mc.player;
        double rate=Config.setting(KEY,"speed")*.01;
        for(var iter=flowers.iterator();iter.hasNext();){
            Bloom f=iter.next();f.prev=f.p;
            var block=BlockPos.ofFloored(f.p);
            if(!w.isChunkLoaded(block.getX()>>4,block.getZ()>>4)||f.p.squaredDistanceTo(player.getX(),player.getY(),player.getZ())>4096){iter.remove();continue;}
            if(f.rest>0){
                if(++f.rest>=f.life){iter.remove();continue;}
                if(f.rest%8!=0)continue;
                var floor=w.raycast(new RaycastContext(f.p,f.p.add(0,-.045,0),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.ANY,player));
                if(floor.getType()!=HitResult.Type.MISS)continue;
                f.rest=0;
            }
            if(++f.age>950){iter.remove();continue;}
            double a=f.seed+f.age*.053*rate;
            Vec3d end=f.p.add((.012*cos(a)+.003)*rate,-(.032+.008*sin(a*1.61))*rate,.01*sin(a*.93)*rate);
            var hit=w.raycast(new RaycastContext(f.p,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.ANY,player));
            if(hit.getType()==HitResult.Type.MISS)f.p=end;
            else if(hit.getSide()==Direction.UP){f.p=hit.getPos().add(0,.009,0);f.rest=1;}
            else {
                Vec3d down=f.p.add(0,end.y-f.p.y,0);
                var floor=w.raycast(new RaycastContext(f.p,down,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.ANY,player));
                if(floor.getType()==HitResult.Type.MISS)f.p=down;
                else if(floor.getSide()==Direction.UP){f.p=floor.getPos().add(0,.009,0);f.rest=1;}
                else iter.remove();
            }
        }
        if(flowers.size()>=240)return;
        for(int i=0;i<2;i++){
            double a=random.nextDouble()*2*PI,d=sqrt(random.nextDouble())*11;
            Vec3d p=new Vec3d(player.getX()+d*cos(a),player.getY()+3+random.nextDouble()*4,player.getZ()+d*sin(a));
            var b=BlockPos.ofFloored(p);
            if(w.isChunkLoaded(b.getX()>>4,b.getZ()>>4)&&w.isAir(b)&&w.isSkyVisible(b)){
                flowers.add(new Bloom(p));break;
            }
        }
    }
    static void render(Vec3d cam,float partial){
        if(!Config.get(KEY)||world!=MinecraftClient.getInstance().world)return;
        float power=Config.setting(KEY,"power")*.01f;
        for(var f:flowers){
            var p=f.prev.lerp(f.p,partial).subtract(cam);
            double x=p.x,y=p.y+Habitat.powderLift(f.p),z=p.z,r=f.radius;
            double t=(f.age+(f.rest==0?partial:0))*.05*Config.setting(KEY,"speed")*.01;
            double turn=f.seed+t*.74,tilt=f.rest>0?0:.86+.56*sin(t*2.4+f.seed);
            float fade=(float)min(1,min(f.age/15.,(f.life-f.rest)/42.));
            float alpha=power*fade*fade*(3-2*fade);
            int tip=Ui.lerp(color(KEY,f.seed),0xfffff8db,.52f);
            for(int j=0;j<22;j++){
                double a=turn+j*2.39996,dx=cos(a),dz=sin(a)*cos(tilt),dy=sin(a)*sin(tilt);
                double len=r*(j<13?1:.66),w=r*.174;
                double u=x+dx*len*.67,v=y+dy*len*.67+.006,l=z+dz*len*.67;
                double wx=-sin(a)*w,wy=cos(a)*sin(tilt)*w,wz=cos(a)*cos(tilt)*w;
                quad(x,y,z,0xffb333,alpha,u+wx,v+wy,l+wz,tip,alpha,x+dx*len,y+dy*len+.013,z+dz*len,0xfff9e1,alpha,u-wx,v-wy,l-wz,tip,alpha);
            }
            glow(x,y+.008,z,r*.31,0xffb926,alpha);
            glow(x,y+.012,z,r*.13,0xfff4bb,alpha);
        }
    }
}
