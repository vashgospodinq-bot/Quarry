package quarry.client;

import java.io.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.*;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Mesh coordinates are in Blender axes, in units of character height. */
public final class Cast {
   private static final Surface[][] cache=new Surface[4][];
   private static final Identifier white=Identifier.of("quarry_client","textures/gui/cosmetic/white.png");
   private static final float[] shoulder={.49F,.62F,.405F,.36F};
   private static final float[] width={.178F,.164F,.277F,.115F};
   private static final float[] hip={.156F,.406F,.265F,.17F};
   private static final float[] angle={1.28F,.57F,1.12F,.48F};
   private static final float[] height={1.78F,1.87F,1.72F,1.79F};
   private static final ThreadLocal<float[]> work=ThreadLocal.withInitial(()->new float[0]);
   private static float ramp(float x){x=clamp(x,0F,1F);return x*x*(3-2*x);}

   private record Point(float x,float y,float z,float u,float v,int color,int bone,float strength){
      static Point read(DataInputStream in,int k)throws IOException{
         float x=in.readShort()/30000F,z=in.readShort()/30000F,y=in.readShort()/30000F;
         if(k==3)x+=.052F;
         float u=in.readUnsignedShort()/65535F,v=in.readUnsignedShort()/65535F;
         int rgb=in.readUnsignedByte()<<16|in.readUnsignedByte()<<8|in.readUnsignedByte();
         int part=in.readUnsignedByte(),bone=0;
         float s=0,dx=abs(x);
         boolean arm=k==2?part==5||part==6||part==8||part==13:
            k==3?y<.39F && y>.24F && dx>.115F:
            k==1?part==0 && dx>.17F && abs(y-shoulder[k])<.42F:abs(y-shoulder[k])<.134F;
         if(arm){
            bone=x>0?1:2;
            s=ramp((dx-width[k]+.026F)/.083F);
            if(k==1)s*=ramp((dx-.171F)/.065F);
         }else if(y<hip[k] && (k!=0 || part==0)){
            bone=x>0?3:4;
            s=ramp((hip[k]-y)/.09F);
         }else if(k!=2 && y>.54F){
            bone=5;s=ramp((y-(k==1?.68F:.54F))/.14F);
         }
         return new Point(x,y,z,u,v,rgb,bone,s);
      }
   }
   private record Surface(Identifier texture,Point[] vertices,int[] indices){
      void submit(MatrixStack ps,OrderedRenderCommandQueue queue,Matrix4f[] bones,int light,int tint){
         queue.submitCustom(ps,RenderLayers.entityCutoutNoCull(texture),(entry,v)->{
            float[] coords=work.get();
            if(coords.length<vertices.length*3){coords=new float[vertices.length*3];work.set(coords);}
            Vector3f p=new Vector3f();
            int at=0;
            for(Point a:vertices){
               bones[a.bone].transformPosition(a.x,a.y,a.z,p);
               coords[at++]=a.x+(p.x-a.x)*a.strength;
               coords[at++]=a.y+(p.y-a.y)*a.strength;
               coords[at++]=a.z+(p.z-a.z)*a.strength;
            }
            Matrix4f m=entry.getPositionMatrix();
            for(int i=0;i<indices.length;i+=3){
               for(int j=0;j<4;j++){
                  int n=indices[i+min(j,2)],o=n*3;
                  Point a=vertices[n];
                  int c=tint==0?a.color:Ui.lerp(a.color,tint,.22F);
                  v.vertex(m,coords[o],coords[o+1],coords[o+2]).color(c>>16&255,c>>8&255,c&255,255)
                     .texture(a.u,a.v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0,1,0);
               }
            }
         });
      }
   }
   private static Surface[] load(int k){
      if(cache[k]!=null)return cache[k];
      int id=k+6;
      try(var input=Cast.class.getResourceAsStream("/assets/quarry_client/cast/"+id+".qmesh")){
         if(input==null)throw new IOException("Missing model "+id);
         var in=new DataInputStream(new BufferedInputStream(input));
         if(in.readInt()!=0x51563130)throw new IOException("Invalid mesh");
         Surface[] surfaces=new Surface[in.readUnsignedByte()];
         if(surfaces.length>3)throw new IOException("Materials");
         for(int s=0;s<surfaces.length;s++){
            int tex=in.readByte(),count=in.readUnsignedShort(),length=in.readInt();
            if(length<3||length>90000||length%3!=0)throw new IOException("Indices");
            Point[] points=new Point[count];
            for(int i=0;i<count;i++)points[i]=Point.read(in,k);
            int[] indices=new int[length];
            for(int i=0;i<length;i++)if((indices[i]=in.readUnsignedShort())>=count)throw new IOException("Vertex");
            surfaces[s]=new Surface(tex<0?white:Identifier.of("quarry_client","textures/cast/"+id+"_"+tex+".png"),points,indices);
         }
         return cache[k]=surfaces;
      }catch(IOException e){
         org.slf4j.LoggerFactory.getLogger("Quarry").warn("Could not load model",e);
         return cache[k]=new Surface[0];
      }
   }
   private static Matrix4f joint(float x,float y,ModelPart part,float roll){
      // Keep raised hands clear of the wide sponge silhouette.
      float clearance=abs(x)==width[2]?copySign(.64F*ramp((-part.pitch-1.25F)/1.25F),x):0F;
      return new Matrix4f().translation(x,y,0).rotateZ(-clearance).rotateY(part.yaw).rotateX(-part.pitch)
         .rotateZ(roll-part.roll).translate(-x,-y,0);
   }
   public static boolean render(PlayerEntityRenderState state,PlayerEntityModel model,MatrixStack ps,OrderedRenderCommandQueue queue){
      var mc=MinecraftClient.getInstance();
      if(mc.player==null||state.invisible||state.spectator||BetaSystem.safe||state.deathTime>0)return false;
      boolean self=state.id==mc.player.getId();
      int id,tint;
      if(self){
         id=Config.setting("cosmetics","mascot");
         if(id<6)return false;
         tint=CosmeticStyle.color(6,0);
      }else{
         if(mc.world==null || !Config.get("quarryusers") || !(mc.world.getEntityById(state.id) instanceof PlayerEntity other))return false;
         var look=Presence.outfit(other.getName().getString());id=look.mascot();tint=look.color(6,0);
      }
      if(id<6 || id>9)return false;
      int k=id-6;
      Surface[] mesh=load(k);
      if(mesh.length==0)return false;
      model.setAngles(state);
      Matrix4f[] bones={new Matrix4f(),
         joint(width[k],shoulder[k],model.leftArm,-angle[k]),
         joint(-width[k],shoulder[k],model.rightArm,angle[k]),
         joint(.091F,hip[k],model.leftLeg,0),joint(-.091F,hip[k],model.rightLeg,0),
         joint(0,k==1?.71F:.59F,model.head,0)};
      ps.push();
      try{
         ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-state.bodyYaw));
         float size=height[k];
         ps.scale(-size,size,size);
         ps.translate(0,Math.max(0,-model.body.originY/32F),0);
         ps.translate(0,.42F,0);
         ps.multiply(RotationAxis.POSITIVE_Z.rotation(-model.body.roll));
         ps.multiply(RotationAxis.POSITIVE_X.rotation(-model.body.pitch*.67F));
         ps.translate(0,-.42F,0);
         if(state.sneaking)ps.scale(1,.87F,1);
         for(var surface:mesh)surface.submit(ps,queue,bones,state.light,tint);
      }finally{ps.pop();}
      return true;
   }
}
