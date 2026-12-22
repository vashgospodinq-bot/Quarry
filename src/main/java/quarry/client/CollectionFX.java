package quarry.client;

import com.google.gson.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** Asset-only collection. Source code and dependencies from the donor are never loaded. */
final class CollectionFX {
    private static final String ROOT="/assets/quarry_client/collection/";
    static final String[] keys={"hat","pet","body","wings","sword"};
    static final String[] groups={"HATS","PETS","BODYWEAR","WINGS","SWORDS"};
    static final String[][] ids=new String[5][];
    static final List<Config.Setting> settings=new ArrayList<>();
    static {
        var names=new ArrayList<String>();
        try(var in=CollectionFX.class.getResourceAsStream(ROOT+"list.txt")){
            if(in!=null)new BufferedReader(new InputStreamReader(in)).lines().filter(n->n.matches("[a-z0-9_]+")).forEach(names::add);
        }catch(IOException ignored){}
        for(int i=0;i<5;i++){
            String prefix=keys[i]+"_";
            var list=new ArrayList<String>();list.add("None");
            names.stream().filter(n->n.startsWith(prefix)).forEach(list::add);
            ids[i]=list.toArray(String[]::new);
            String[] labels=list.stream().map(n->n.replace("sword_collection_","").replace(prefix,"").replace('_',' ')).toArray(String[]::new);
            settings.add(new Config.Setting(keys[i],groups[i],labels,0,0,0));
        }
        settings.add(new Config.Setting("diamond","Diamond sword",settings.get(4).choices(),0,0,0));
    }
    static int importLook(JsonObject o,JsonObject out){
        int matched=0;
        for(int i=0;i<5;i++){
            var v=o.get(groups[i]);if(v==null || !v.isJsonPrimitive())continue;
            String name=v.getAsString().toLowerCase(Locale.ROOT);
            for(int j=1;j<ids[i].length;j++){
                String id=ids[i][j];
                if(name.equals(id) || name.equals(id.substring(keys[i].length()+1)) || name.equals(id.replace("sword_collection_",""))){
                    out.addProperty("s_collectionfx."+keys[i],j);matched++;break;
                }
            }
        }
        if(matched>0)out.addProperty("collectionfx",(!o.has("renderEnabled")||o.get("renderEnabled").getAsBoolean()) && (!o.has("showSelf")||o.get("showSelf").getAsBoolean()));
        return matched;
    }
    private record Bone(String name,String parent,float[] pivot,float[] rot,float[][] quads){}
    private record Track(float[] rt,float[][] rr,float[] pt,float[][] pp){}
    private record Clip(float length,Map<String,Track> bones){}
    private record Display(float[] rotation,float[] translation,float[] scale){}
    private record Model(Bone[] bones,Map<String,Clip> anims,Map<String,Display> display){}
    private record Mesh(Model model,Identifier texture){}
    private static final Map<String,Optional<Mesh>> cache=new LinkedHashMap<>(16,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<String,Optional<Mesh>> e){return size()>12;}
    };
    private static Optional<Mesh> load(String id){
        try(var in=CollectionFX.class.getResourceAsStream(ROOT+id+".json")){
            if(in==null)return Optional.empty();
            var model=new Gson().fromJson(new InputStreamReader(in),Model.class);
            return Optional.of(new Mesh(model,Identifier.of("quarry_client","textures/collection/"+id+".png")));
        }catch(Exception error){return Optional.empty();}
    }
    private static float channel(float[] times,float[][] values,float t,int axis){
        if(times==null || values==null || times.length==0 || values.length!=times.length)return 0;
        int i=0;while(i+1<times.length && times[i+1]<=t)i++;
        float start=values[i][axis];
        if(i+1==times.length)return start;
        float k=Math.clamp((t-times[i])/Math.max(.0001f,times[i+1]-times[i]),0f,1f);
        return start+(values[i+1][axis]-start)*k;
    }
    private static float value(float[] v,int a){return v==null?0:v[a];}
    private static void pose(Matrix4f m,Bone b,Clip clip,float time){
        Track tr=clip==null || clip.bones==null?null:clip.bones.get(b.name);
        float t=clip==null || clip.length<=0?0:time%clip.length;
        m.translate(value(b.pivot,0),value(b.pivot,1),value(b.pivot,2));
        if(tr!=null)m.translate(channel(tr.pt,tr.pp,t,0),channel(tr.pt,tr.pp,t,1),channel(tr.pt,tr.pp,t,2));
        for(int a=2;a>=0;a--){
            float v=value(b.rot,a)+(tr==null?0:channel(tr.rt,tr.rr,t,a));
            if(a==2)m.rotateZ(v);else if(a==1)m.rotateY(v);else m.rotateX(v);
        }
    }
    private static org.joml.Quaternionf rotation(Display pose,float side){
        float r=(float)(Math.PI/180);
        return new org.joml.Quaternionf().rotationXYZ(value(pose.rotation,0)*r,side*value(pose.rotation,1)*r,side*value(pose.rotation,2)*r);
    }
    static boolean blade(MatrixStack ps,OrderedRenderCommandQueue queue,int index,boolean first,boolean left,int light,int overlay){
        if(index<=0 || index>=ids[4].length || BetaSystem.safe)return false;
        var mesh=cache.computeIfAbsent(ids[4][index],CollectionFX::load).orElse(null);
        if(mesh==null || mesh.model.display==null)return false;
        Display hand=mesh.model.display.get((first?"firstperson_":"thirdperson_")+(left?"lefthand":"righthand"));
        Display preview=mesh.model.display.get("gui");
        if(hand==null || preview==null)return false;
        float side=left?-1:1;
        ps.push();
        try{
            ps.translate(side*value(hand.translation,0)/16f,value(hand.translation,1)/16f,value(hand.translation,2)/16f);
            ps.multiply(rotation(hand,side));
            if(hand.scale!=null)ps.scale(hand.scale[0],hand.scale[1],hand.scale[2]);
            // The collection vertices are pre-rotated for their inventory thumbnails.
            ps.multiply(rotation(preview,1).invert());
            ps.scale(1,-1,-1);
            queue.submitCustom(ps,RenderLayers.entityCutoutNoCull(mesh.texture),(entry,v)->{
                var normal=new org.joml.Vector3f();
                for(Bone b:mesh.model.bones)for(float[] q:b.quads){
                    normal.set(q[20],q[21],q[22]).mul(entry.getNormalMatrix());
                    if(normal.lengthSquared()>0)normal.normalize();
                    for(int a=0;a<20;a+=5)
                        v.vertex(entry.getPositionMatrix(),q[a],q[a+1],q[a+2]).color(255,255,255,255)
                            .texture(q[a+3],q[a+4]).overlay(overlay).light(light).normal(normal.x,normal.y,normal.z);
                }
            });
            return true;
        }finally{ps.pop();}
    }
    static void draw(MatrixStack ps,OrderedRenderCommandQueue queue,PlayerEntityModel player,float time,int light,boolean moving,boolean sneak,Outfit outfit,float reaction){
        for(int slot=0;slot<4;slot++){
            int index=outfit.piece(slot);
            if(index<=0 || index>=ids[slot].length)continue;
            var mesh=cache.computeIfAbsent(ids[slot][index],CollectionFX::load).orElse(null);
            if(mesh==null)continue;
            ps.push();
            if(slot==0)player.head.applyTransform(ps);else player.body.applyTransform(ps);
            if(slot==1)ps.translate(.98f,reaction+.04f+.055f*(float)Math.sin(3*time),.18f);
            if(slot==3)ps.translate(0,0,.06f);
            var anim=mesh.model.anims;
            Clip clip=anim==null?null:anim.getOrDefault(sneak?"sneak":moving?"moving":"idle",anim.get("idle"));
            queue.submitCustom(ps,RenderLayers.entityCutoutNoCull(mesh.texture),(entry,v)->{
                var transforms=new HashMap<String,Matrix4f>();
                for(Bone b:mesh.model.bones){
                    var m=new Matrix4f(transforms.getOrDefault(b.parent,entry.getPositionMatrix()));
                    pose(m,b,clip,time);transforms.put(b.name,m);
                    for(float[] q:b.quads)for(int a=0;a<20;a+=5){
                        v.vertex(m,q[a],q[a+1],q[a+2]).color(255,255,255,255).texture(q[a+3],q[a+4])
                            .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(q[20],q[21],q[22]);
                    }
                }
            });
            ps.pop();
        }
    }
}
