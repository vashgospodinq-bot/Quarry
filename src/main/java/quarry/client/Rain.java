package quarry.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

/** One depth-tested draw for a camera-local patch. No server weather or world changes. */
public final class Rain {
   private static final Identifier ID=Identifier.of("quarry_client","core/rain");
   private static final RenderPipeline PIPE=RenderPipeline.builder()
      .withLocation(Identifier.of("quarry_client","pipeline/rain"))
      .withVertexShader(ID).withFragmentShader(ID)
      .withUniform("Projection",UniformType.UNIFORM_BUFFER)
      .withUniform("Storm",UniformType.UNIFORM_BUFFER)
      .withVertexFormat(VertexFormats.EMPTY,VertexFormat.DrawMode.TRIANGLES)
      .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false)
      .withBlend(BlendFunction.TRANSLUCENT).withCull(false).build();
   private static final int MAX=625;
   private static final ByteBuffer data=ByteBuffer.allocateDirect(96+MAX*16).order(ByteOrder.nativeOrder());
   private static final int[] heights=new int[MAX];
   private static final boolean[] surfaces=new boolean[MAX];
   private static final Matrix4f view=new Matrix4f();
   private static GpuBuffer uniform;
   private static Object world;
   private static int bx,bz,radius;
   private static long last=Long.MIN_VALUE;
   private static boolean failed;

   private static void sample(MinecraftClient mc,int x,int z,int range,long tick){
      if(world==mc.world && bx==x && bz==z && radius==range && last==tick)return;
      world=mc.world;bx=x;bz=z;radius=range;last=tick;
      int i=0;
      var pos=new BlockPos.Mutable();
      for(int a=-range;a<=range;a++)for(int b=-range;b<=range;b++){
         int h=mc.world.getTopY(Heightmap.Type.WORLD_SURFACE,x+a,z+b);
         heights[i]=h;
         pos.set(x+a,h-1,z+b);
         var state=mc.world.getBlockState(pos);
         surfaces[i++]=state.getFluidState().isEmpty() && state.isSideSolidFullSquare(mc.world,pos,Direction.UP);
      }
   }

   static void draw(MinecraftClient mc,Vec3d cam,Matrix4f pose,float partial){
      if(!Config.get("rain")){if(uniform!=null)close();failed=false;return;}
      if(failed || mc.world==null || !mc.world.getDimension().hasSkyLight())return;
      var fb=mc.getFramebuffer();
      var color=fb.getColorAttachmentView();
      var depth=fb.getDepthAttachmentView();
      if(color==null || depth==null)return;
      int range=Config.get("optimize")?7:12;
      long tick=mc.world.getTime();
      sample(mc,(int)Math.floor(cam.x),(int)Math.floor(cam.z),range,tick);
      data.clear();
      view.set(RenderSystem.getModelViewMatrix()).mul(pose).get(0,data);
      data.position(64);
      data.putFloat((tick%40960+partial)*.05F).putFloat(Config.setting("rain","density")*.01F)
         .putFloat(Config.setting("rain","wet")*.01F).putFloat(Config.setting("rain","ripples")*.01F);
      data.putFloat((float)(cam.x%4096)).putFloat((float)(cam.z%4096)).putFloat(range)
         .putFloat(mc.world.isDay()?1F:.32F);
      int i=0,count=0;
      for(int a=-range;a<=range;a++)for(int b=-range;b<=range;b++){
         int idx=i++;
         float x=(float)(bx+a-cam.x),z=(float)(bz+b-cam.z),y=(float)(heights[idx]-cam.y);
         if(y>12 || (x+.5F)*(x+.5F)+(z+.5F)*(z+.5F)>range*range)continue;
         data.putFloat(x).putFloat(Math.max(y,-10)).putFloat(z)
             .putFloat(surfaces[idx] && y<0 && y>=-10?1:0);
         count++;
      }
      if(count==0)return;
      data.rewind();
      try{
         var device=RenderSystem.getDevice();
         if(uniform==null)uniform=device.createBuffer(()->"Quarry rain cells",GpuBuffer.USAGE_COPY_DST|GpuBuffer.USAGE_UNIFORM,data.capacity());
         var encoder=device.createCommandEncoder();
         encoder.writeToBuffer(uniform.slice(),data);
         try(var pass=encoder.createRenderPass(()->"Quarry rain",color,OptionalInt.empty(),depth,OptionalDouble.empty())){
            pass.setPipeline(PIPE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Storm",uniform);
            pass.draw(0,count*18);
         }
      }catch(RuntimeException e){
         close();failed=true;
         LoggerFactory.getLogger("Quarry").warn("Rain disabled until toggled",e);
      }
   }
   public static void close(){
      if(uniform!=null)uniform.close();
      uniform=null;world=null;
   }
}
