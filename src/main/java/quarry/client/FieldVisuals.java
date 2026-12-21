package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

final class FieldVisuals {
    private record Echo(Vec3d p,float width,float height,long time){}
    private static final Deque<Echo> echoes=new ArrayDeque<>();
    private static final List<Vec3d> carts=new ArrayList<>();
    private static final List<List<Vec3d>> paths=new ArrayList<>();
    private static Object world;
    private static boolean respawn;
    static void tick(MinecraftClient mc){
        var me=mc.player;
        if(world!=mc.world || me==null){
            world=mc.world;echoes.clear();paths.clear();carts.clear();respawn=false;
        }
        if(world==null || me==null)return;
        if(!me.isDead())respawn=false;
        if(Config.get("playerutils") && !respawn && me.isDead() && mc.currentScreen instanceof net.minecraft.client.gui.screen.DeathScreen){
            respawn=true;me.requestRespawn();
        }
        if(Config.get("blinkfx")){
            long now=System.nanoTime();
            while(!echoes.isEmpty() && now-echoes.peekFirst().time()>Config.setting("blinkfx","lifetime")*1000000L)echoes.removeFirst();
            if(me.age%Config.setting("blinkfx","interval")==0){
                for(var p:mc.world.getPlayers()){
                    if(p.isSpectator() || p.isInvisibleTo(me) || p.squaredDistanceTo(me)>2304 || p.getVelocity().horizontalLength()<.025)continue;
                    if(p!=me && (!Config.get("friends") || !Friends.is(p.getName().getString())))continue;
                    echoes.addLast(new Echo(new Vec3d(p.getX(),p.getY(),p.getZ()),p.getWidth(),p.getHeight(),now));
                    if(echoes.size()>32)echoes.removeFirst();
                }
            }
        }else echoes.clear();
        paths.clear();
        boolean scan=Config.get("cartfinder") && me.age%5==0;
        if(scan || !Config.get("cartfinder"))carts.clear();
        boolean predict=Config.get("prediction");
        if(!scan && !predict)return;
        if(predict){
            var held=me.getMainHandStack();
            boolean bow=held.isOf(Items.BOW) && me.isUsingItem();
            if(bow || held.isOf(Items.ENDER_PEARL) || held.isOf(Items.SNOWBALL) || held.isOf(Items.EGG)){
                double strength=Math.min(1,me.getItemUseTime()/20.);
                double speed=bow?strength*(strength+2):1.5;
                trace(mc,me.getEyePos(),me.getRotationVec(1).multiply(speed).add(me.getVelocity().multiply(1,me.isOnGround()?0:1,1)),bow?.05:.03);
            }
        }
        for(var entity:mc.world.getEntities()){
            if(scan && entity instanceof AbstractMinecartEntity && carts.size()<12 && entity.distanceTo(me)<Config.setting("cartfinder","radius"))
                carts.add(new Vec3d(entity.getX(),entity.getY()+.12,entity.getZ()));
            if(predict && entity instanceof ProjectileEntity && paths.size()<6 && entity.squaredDistanceTo(me)<2304 && entity.getVelocity().lengthSquared()>.015)
                trace(mc,new Vec3d(entity.getX(),entity.getY(),entity.getZ()),entity.getVelocity(),entity instanceof net.minecraft.entity.projectile.PersistentProjectileEntity?.05:.03);
        }
    }
    static void trace(MinecraftClient mc,Vec3d p,Vec3d v,double gravity){
        var line=new ArrayList<Vec3d>();line.add(p);
        for(int i=0;i<70;i++){
            var next=p.add(v);
            var hit=mc.world.raycast(new RaycastContext(p,next,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,mc.player));
            if(hit.getType()!=HitResult.Type.MISS){line.add(hit.getPos());break;}
            line.add(next);p=next;v=v.multiply(.99).add(0,-gravity,0);
        }
        paths.add(line);
    }
    static void draw(MinecraftClient mc,Vec3d camera){
        if(mc.world!=world)return;
        int color=Config.accent();
        for(var points:paths){
            Vec3d a=points.getFirst().subtract(camera);
            for(int i=1;i<points.size();i++){
                var b=points.get(i).subtract(camera);
                Gfx.line(a.x,a.y,a.z,b.x,b.y,b.z,.013,.013,color,.87f,.82f);a=b;
            }
            Gfx.ring(a.x,a.y+.015,a.z,.23,.025,color,.94f);
        }
        for(var p:carts){
            var a=p.subtract(camera);Gfx.ring(a.x,a.y,a.z,.8,.03,color,.96f);Gfx.glow(a.x,a.y+.6,a.z,.33,color,.74f);
        }
        for(var echo:echoes){
            var a=echo.p.subtract(camera);
            float fade=(float)Math.clamp(1-(System.nanoTime()-echo.time)*1e-6/Config.setting("blinkfx","lifetime"),0.,1.);
            double w=echo.width*.5;
            for(int i=0;i<4;i++){
                double x=a.x+(i<2?w:-w),z=a.z+(i==0||i==3?w:-w);
                Gfx.line(x,a.y,z,x,a.y+echo.height,z,.012,.012,color,fade*.38f,fade*.62f);
                for(double y:new double[]{a.y,a.y+echo.height})Gfx.line(x,y,z,i%2==0?x:2*a.x-x,y,i%2==0?2*a.z-z:z,.011,.011,color,fade*.65f,fade*.65f);
            }
        }
        if(Config.get("rghelper")){
            var p=mc.player.getBlockPos();
            int r=Config.setting("rghelper","radius");
            double x=p.getX()+.5-camera.x,z=p.getZ()+.5-camera.z,y=p.getY()+.03-camera.y;
            for(int i=-r;i<=r;i++){
                float opacity=Math.abs(i)==r?.95f:.22f;
                Gfx.line(x-r,y,z+i,x+r,y,z+i,.012,.012,color,opacity,opacity);
                Gfx.line(x+i,y,z-r,x+i,y,z+r,.012,.012,color,opacity,opacity);
            }
        }
    }
}
