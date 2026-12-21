package quarry.client;

import java.io.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class Gestures {
    static final int[] ids={114,115,116,117,118,119,120,121,156,157,158,159,160,162};
    static final String[] names={"Hype","L Dance","67","Crying","Gangnam Style","Orange Justice","Squat Kick","Twerk","Get Griddy","Floss","Scuba","Action","Nowkie","I'll Mog You"};
    static final boolean available=Gestures.class.getResource("/assets/quarry_client/gestures/114.bin")!=null;
    private static final Clip[] clips=new Clip[ids.length];
    private static PositionedSoundInstance sound;
    record Clip(int frames,boolean loop,float[] data){
        double seconds(){return (frames-1)/60.;}
    }
    static Clip load(int id){
        if(id<0 || id>=ids.length || !available)return null;
        if(clips[id]!=null)return clips[id];
        try(var in=new DataInputStream(new BufferedInputStream(Gestures.class.getResourceAsStream("/assets/quarry_client/gestures/"+ids[id]+".bin")))){
            int frames=in.readInt();boolean loop=in.readBoolean();
            if(frames<2 || frames>3600)throw new IOException();
            float[] data=new float[frames*42];
            for(int i=0;i<data.length;i++)data[i]=in.readFloat();
            return clips[id]=new Clip(frames,loop,data);
        }catch(Exception error){Hud.notice("Нет данных эмоции");return null;}
    }
    static void audio(MinecraftClient mc,int id){
        if(sound!=null){mc.getSoundManager().stop(sound);sound=null;}
        if(!available || id<0 || id>=ids.length || (id!=5 && id!=12 && id!=13))return;
        float level=Config.setting("emotes","volume")*.01f;
        if(level>0){
            sound=PositionedSoundInstance.ui(SoundEvent.of(Identifier.of("quarry_client","emote."+ids[id])),1f,level);
            mc.getSoundManager().play(sound);
        }
    }
    static void pose(PlayerEntityModel m,Clip clip,double age,float k){
        double t=clip.loop?age%clip.seconds():Math.min(age,clip.seconds());
        float frame=(float)(t*60);
        int a=Math.min((int)frame,clip.frames-2);
        boolean mirror=Config.get("dancemirror");
        ModelPart[] parts={m.head,m.body,m.leftArm,m.rightArm,m.rightLeg,m.leftLeg};
        float[] d=clip.data;
        for(int i=0;i<6;i++){
            ModelPart p=parts[i];
            int j=a*42+(mirror && i>=2?i^1:i)*7;
            float f=frame-a,side=mirror?-1:1;
            p.originX+=(side*(d[j]+(d[j+42]-d[j])*f)-p.originX)*k;
            p.originY+=(d[j+1]+(d[j+43]-d[j+1])*f-p.originY)*k;
            p.originZ+=(d[j+2]+(d[j+44]-d[j+2])*f-p.originZ)*k;
            Quaternionf q=new Quaternionf(d[j+3],side*d[j+4],side*d[j+5],d[j+6]);
            q.slerp(new Quaternionf(d[j+45],side*d[j+46],side*d[j+47],d[j+48]),f);
            var angles=new Quaternionf().rotationZYX(p.roll,p.yaw,p.pitch).slerp(q,k).getEulerAnglesZYX(new Vector3f());
            p.pitch=angles.x;p.yaw=angles.y;p.roll=angles.z;
        }
    }
}
