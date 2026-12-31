package quarry.client;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.lang.ref.WeakReference;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Single monotonic timeline for world geometry and depth-aware optical effects. */
final class Finale {
    static final int BYTES=16*16;
    // Impact cues in seconds, indexed by the saved Kill Animation style.
    private static final float[] CUE={
        .09f,.28f,.12f,1.54f,.14f,.49f,1.02f,.54f,.25f,.12f,.46f,.30f,.34f,
        1.85f,4.04f,1.12f,1.32f,1.49f,1.37f,1.65f,1.3f,1.4f,1.23f,1.72f,
        2.15f,1.22f,1.45f,1.12f,1.27f,1.55f,1.6f,2.18f,2.46f,1.4f,1.25f,
        .16f,.33f,.48f,.25f,.09f,.42f,.17f,.28f,.58f
    };
    private record Scene(Vec3d center,float height,int mode,long start,boolean preview) {}
    private static final ArrayDeque<Scene> scenes=new ArrayDeque<>();
    private static WeakReference<Object> level=new WeakReference<>(null);
    private static int id=-1;
    private static long start,stamp;
    private static float[] frame=new float[BYTES/4];
    private static double phase;
    private static void bind(MinecraftClient mc){
        if(level.get()==mc.world)return;
        scenes.clear();id=-1;stamp=0;phase=0;
        level=new WeakReference<>(mc.world);
    }
    static double time(){
        long now=System.nanoTime();
        if(stamp!=0)phase+=clamp((now-stamp)*1e-9,0.,.1)*Config.setting("target_esp","speed")/8.;
        stamp=now;return phase;
    }
    static float setting(String feature,String name){return Config.setting(feature,name)*.01f;}
    static float hit(LivingEntity e,float pt){
        float u=clamp((e.hurtTime-pt)/10f,0f,1f);
        return setting("target_esp","response")*(float)sin(PI*sqrt(u));
    }
    static void spawn(MinecraftClient mc,Vec3d origin,float height,int style,boolean preview){
        if(style<0||style>=CUE.length||mc.world==null)return;
        bind(mc);
        if(preview)scenes.removeIf(Scene::preview);
        while(scenes.size()>=4)scenes.removeFirst();
        scenes.addLast(new Scene(origin.add(0,height*.51,0),height,style,System.nanoTime(),preview));
    }
    private static void color(int slot,int tint,float value){
        frame[slot]=(tint>>16&255)/255f;
        frame[slot+1]=(tint>>8&255)/255f;
        frame[slot+2]=(tint&255)/255f;
        frame[slot+3]=value;
    }
    private static boolean locate(int slot,Vec3d p,float height,MinecraftClient mc){
        var camera=mc.gameRenderer.getCamera();
        var d=p.subtract(camera.getCameraPos());
        var v=new Vector3f((float)d.x,(float)d.y,(float)d.z).rotate(camera.getRotation().conjugate(new org.joml.Quaternionf()));
        if(v.z>-.26||v.z< -96)return false;
        frame[slot]=v.x;frame[slot+1]=v.y;frame[slot+2]=-v.z;frame[slot+3]=height;
        return true;
    }
    static boolean prepare(MinecraftClient mc){
        bind(mc);
        java.util.Arrays.fill(frame,0);
        long now=System.nanoTime();
        float pt=mc.getRenderTickCounter().getTickProgress(false);
        LivingEntity e=Combat.target;
        long gone=System.currentTimeMillis()-Combat.seenMs();
        if(Config.get("target_esp")&&e!=null&&e!=mc.player&&e.isAlive()&&!e.isInvisible()&&gone<1500&&mc.world.getEntityById(e.getId())==e){
            if(id!=e.getId()){id=e.getId();start=now;}
            float a=clamp((now-start)/210000000f,0f,1f)*clamp((1500-gone)/600f,0f,1f);
            float h=max(.28f,e.getHeight());
            if(locate(0,new Vec3d(e.lastX+(e.getX()-e.lastX)*pt,e.lastY+(e.getY()-e.lastY)*pt+h*.52,e.lastZ+(e.getZ()-e.lastZ)*pt),h,mc)){
                int choice=Config.setting("target_esp","color");
                int first=Hitbox.espColor(choice,0);
                int second=choice==0?Config.accent2():Hitbox.espColor(choice,.42);
                color(4,first,Config.setting("target_esp","style"));
                color(8,Ui.lerp(first,second,setting("target_esp","pearl")),a*a*(3-2*a));
                frame[12]=max(.16f,e.getWidth())*.5f;
                frame[13]=hit(e,pt);
                frame[14]=(float)time();
                frame[15]=setting("target_esp","radiance");
            }
        }else id=-1;
        int slot=16;
        for(var iter=scenes.iterator();iter.hasNext();){
            var scene=iter.next();
            int m=scene.mode();
            float t=(now-scene.start())*1e-9f;
            if(t>CUE[m]+1.6f||(!scene.preview()&&(!Config.get("killfx")||Config.setting("killfx","style")!=m))){
                iter.remove();continue;
            }
            if(!locate(slot,scene.center(),clamp(scene.height(),1f,2.6f),mc))continue;
            int tint=Gfx.color("killfx",.3+.26*sin(t*3));
            color(slot+4,tint,m);
            float power=setting("killfx","radiance");
            for(int i=4;i<7;i++)frame[slot+i]*=power;
            frame[slot+8]=t;frame[slot+9]=CUE[m];frame[slot+10]=setting("killfx","shock");frame[slot+11]=setting("killfx","embers");
            slot+=12;
        }
        return frame[3]>0||slot>16;
    }
    static void write(ByteBuffer buffer){for(float f:frame)buffer.putFloat(f);}
}
