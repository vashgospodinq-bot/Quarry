package quarry.client;

import java.util.ArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;

/** Replay the observed path without moving the player or simulating an entity. */
final class ArrowTake {
    private static final ArrayList<Vec3d> points=new ArrayList<>();
    private static Object world;
    private static ArrowEntity tracked;
    private static long start;
    private static int newest;
    private static Vec3d[] path;
    static void tick(MinecraftClient mc){
        if(world!=mc.world||mc.player==null||!Config.get("arrowfilm")){
            world=mc.world;tracked=null;newest=-1;points.clear();path=null;
            return;
        }
        if(active()){
            if(mc.player.isDead()||mc.player.hurtTime>0||mc.options.attackKey.isPressed()||mc.currentScreen!=null||Cinema.running()||frame()>=path.length-1)path=null;
            return;
        }
        if(mc.isPaused())return;
        for(var a:mc.world.getEntities())if(a instanceof ArrowEntity arrow&&a.getId()>newest&&arrow.getOwner()==mc.player&&a.getVelocity().lengthSquared()>.02){
            newest=a.getId();tracked=arrow;points.clear();
        }
        if(tracked==null)return;
        if(tracked.isRemoved()||points.size()>=120||tracked.squaredDistanceTo(mc.player)>120*120){tracked=null;return;}
        Vec3d q=new Vec3d(tracked.getX(),tracked.getY(),tracked.getZ());
        if(points.isEmpty()||points.getLast().squaredDistanceTo(q)>.001)points.add(q);
        else tracked=null;
    }
    static String play(MinecraftClient mc){
        if(active()){path=null;return "Повтор остановлен";}
        if(!Config.get("arrowfilm"))return "Включи Arrow Camera";
        if(points.size()<3||Cinema.running())return "Сначала заверши съёмку и выпусти стрелу";
        for(var q:points)if(mc.player.squaredDistanceTo(q)>128*128||!mc.world.isChunkLoaded((int)floor(q.x)>>4,(int)floor(q.z)>>4))return "Маршрут вне загруженного мира";
        path=points.toArray(Vec3d[]::new);start=System.nanoTime();
        return "Arrow Camera · Esc для остановки";
    }
    static boolean active(){return path!=null;}
    private static double frame(){return (System.nanoTime()-start)*1e-8;}
    private static int index(){return min(path.length-2,(int)frame());}
    static Vec3d eye(){
        double f=frame();int i=index();
        var a=path[i];var b=path[i+1];
        return a.lerp(b,clamp(f-i,0.,1.)).add(0,.12,0);
    }
    static float[] angle(){
        int i=index();var v=path[i+1].subtract(path[i]);
        return new float[]{(float)toDegrees(atan2(-v.x,v.z)),(float)-toDegrees(atan2(v.y,v.horizontalLength()))};
    }
}
