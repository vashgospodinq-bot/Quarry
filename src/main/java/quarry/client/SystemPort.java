package quarry.client;

import java.util.*;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import static quarry.client.SystemCore.*;
import static quarry.client.Gfx.*;
import static java.lang.Math.*;

final class SystemPort {
    private record Spark(Vec3d pos, Vec3d velocity,long start,String id){}
    private static final Deque<Spark> sparks=new ArrayDeque<>();
    private static final Deque<Vec3d> trail=new ArrayDeque<>();
    private static boolean middle,ground;
    private static LivingEntity victim;
    private static long deadline;
    private static Vec3d pos(Entity e){return new Vec3d(e.getX(),e.getY(),e.getZ());}
    static boolean protectedPlayer(Entity e){
        return on("nofrienddamage")&&e instanceof PlayerEntity&&friends.contains(e.getName().getString());
    }
    static void install(){
        AttackEntityCallback.EVENT.register((p,w,hand,e,hit)->{
            if(p!=MinecraftClient.getInstance().player)return ActionResult.PASS;
            if(protectedPlayer(e)||on("noarmorstand")&&e instanceof ArmorStandEntity)return ActionResult.FAIL;
            if(e instanceof LivingEntity l){
                SystemVisuals.hit(l);
                victim=l;deadline=System.nanoTime()+3_000_000_000L;
                burst("hit_particles",pos(l).add(0,l.getHeight()*.6,0),17);
            }
            return ActionResult.PASS;
        });
        UseEntityCallback.EVENT.register((p,w,hand,e,hit)->
            p==MinecraftClient.getInstance().player&&on("noarmorstand")&&e instanceof ArmorStandEntity&&!p.isSneaking()
                ?ActionResult.FAIL:ActionResult.PASS);
    }
    static void reset(){
        sparks.clear();trail.clear();middle=ground=false;victim=null;
    }
    private static void burst(String id,Vec3d at,int count){
        if(!on(id))return;
        long now=System.nanoTime();
        for(int i=0;i<count;i++){
            double a=TAU*i/count,r=.45+random()*1.1;
            var vel=new Vec3d(r*cos(a),.6+random()*(id.equals("kill_effect")?3:1),r*sin(a));
            if(sparks.size()>=220)sparks.removeFirst();
            sparks.addLast(new Spark(at,vel,now,id));
        }
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;
        long now=System.nanoTime();
        var here=pos(p);
        boolean down=mc.currentScreen==null&&mc.isWindowFocused()&&GLFW.glfwGetMouseButton(mc.getWindow().getHandle(),2)==1;
        if(on("mcf")&&down&&!middle&&mc.targetedEntity instanceof PlayerEntity target){
            String name=target.getName().getString();
            boolean add=friends.add(name);
            if(!add)friends.remove(name);
            notice((add?"+ ":"− ")+name);save();
        }
        middle=down;
        if(ground&&!p.isOnGround()&&p.getVelocity().y>0)burst("jump_particles",here,24);
        ground=p.isOnGround();
        if(victim!=null){
            if(now>deadline||victim.isRemoved()||victim.isDead()){
                if(now<=deadline&&victim.isDead())burst("kill_effect",pos(victim),70);
                victim=null;
            }
        }
        while(!sparks.isEmpty()&&now-sparks.peek().start>900_000_000L)sparks.removeFirst();
        if(on("trails")){
            if(!trail.isEmpty()&&here.squaredDistanceTo(trail.getLast())>36)trail.clear();
            trail.addLast(here);if(trail.size()>22)trail.removeFirst();
        }else trail.clear();
        if(on("pearl_particles"))for(var e:mc.world.getEntities()){
            if(e.getType()==EntityType.ENDER_PEARL&&e.squaredDistanceTo(p)<4096)burst("pearl_particles",pos(e),2);
        }
    }
    static void draw(Vec3d cam){
        var mc=MinecraftClient.getInstance();var p=mc.player;
        var rel=pos(p).subtract(cam);
        double t=(System.nanoTime()%1_000_000_000_000L)*1e-9;
        if(on("blockoutline")&&mc.crosshairTarget instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK){
            var v=Vec3d.of(hit.getBlockPos()).subtract(cam);
            for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit*=2)if((i&bit)==0){
                double x=v.x+(i&1),y=v.y+((i>>1)&1),z=v.z+((i>>2)&1);
                line(x,y,z,x+(bit==1?1:0),y+(bit==2?1:0),z+(bit==4?1:0),.012,.012,ink("blockoutline.color"),.92f,.92f);
            }
        }
        if(on("itemradius")&&!p.getMainHandStack().isEmpty())ring(rel.x,rel.y+.04,rel.z,num("itemradius.radius"),.02,ink("itemradius.color"),.8f);
        if(on("headorbs")&&!mc.options.getPerspective().isFirstPerson())for(int i=0;i<3;i++){
            double a=t*2.4+i*TAU/3,r=num("headorbs.radius");
            glow(rel.x+r*cos(a),rel.y+p.getHeight()+.12+.09*sin(a*2),rel.z+r*sin(a),.16,ink("headorbs.color"),.95f);
        }
        if(on("particles"))for(int i=0;i<64;i++){
            double a=i*2.4+t*.08,r=1+i%9;
            glow(rel.x+cos(a)*r,rel.y+((t*.36+i*.74)%5)-1,rel.z+sin(a)*r,.06,ink("particles.color"),.58f);
        }
        if(on("trails")){
            Vec3d prev=null;int i=0;
            for(var point:trail){
                var v=point.subtract(cam);float f=++i/22f;
                if(prev!=null&&v.squaredDistanceTo(prev)>.001)
                    line(prev.x,prev.y+.14,prev.z,v.x,v.y+.14,v.z,.055*f,.055*f,ink("trails.color"),f,f);
                prev=v;
            }
        }
        long now=System.nanoTime();
        for(var s:sparks)if(on(s.id)){
            double dt=(now-s.start)*1e-9;
            if(dt<0||dt>=.9)continue;
            var v=s.pos.subtract(cam).add(s.velocity.multiply(dt)).add(0,-1.6*dt*dt,0);
            glow(v.x,v.y,v.z,.095,ink(s.id+".color"),(float)(1-dt/.9));
        }
    }
}
