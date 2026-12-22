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

/** Batched depth-tested overlays on exposed columns. No server weather or world changes. */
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
   // Each batch stays under the GL 3.3 minimum uniform block limit of 16 KiB.
   private static final int MAX=900, HEADER=176, STRIDE=30;
   private static final ByteBuffer data=ByteBuffer.allocateDirect(HEADER+MAX*16).order(ByteOrder.nativeOrder());
   private static final Matrix4f view=new Matrix4f();
   private static final String[] effects={"glasswater","sunpaths","waterlace","moonplankton","silksky","polarveil","dustlane","horizonfire","meadowwind","morningdew","wildflowers","canopywind","leaflight","leafdrift","cloudshade"};
   private static final int WATER=15, SKY=240, GRASS=1792, LEAVES=14336, SHADE=16384;
   private static final int SIDE=129, SIZE=SIDE*SIDE;
   private static final int[] xs=new int[SIZE],zs=new int[SIZE],type=new int[SIZE],height=new int[SIZE],visible=new int[SIZE];
   private static final long[] expiry=new long[SIZE];
   private static GpuBuffer uniform;
   private static Object world;
   private static int bx,bz,radius,mask,total;
   private static long last=Long.MIN_VALUE;
   private static boolean failed;

   private static void sample(MinecraftClient mc,int x,int z,int range,int enabled,long tick){
      if(world!=mc.world || tick<last){
         java.util.Arrays.fill(expiry,Long.MIN_VALUE);
         world=mc.world;
      }else if(bx==x && bz==z && radius==range && last==tick && mask==enabled)return;
      bx=x;bz=z;radius=range;last=tick;mask=enabled;total=0;
      var pos=new BlockPos.Mutable();
      for(int a=-range;a<=range;a++)for(int b=-range;b<=range;b++){
         int d=a*a+b*b;
         if(d>(range+1)*(range+1))continue;
         int wx=x+a,wz=z+b;
         int i=Math.floorMod(wx,SIDE)*SIDE+Math.floorMod(wz,SIDE);
         if(xs[i]!=wx || zs[i]!=wz || expiry[i]<=tick){
            xs[i]=wx;zs[i]=wz;
            expiry[i]=tick+(d<100?1:5+(i%12));
            type[i]=-1;
            if(!mc.world.isChunkLoaded(wx>>4,wz>>4))continue;
            int h=mc.world.getTopY(Heightmap.Type.WORLD_SURFACE,wx,wz);
            pos.set(wx,h-1,wz);
            var state=mc.world.getBlockState(pos);
            if(state.isOf(net.minecraft.block.Blocks.SHORT_GRASS) || state.isOf(net.minecraft.block.Blocks.TALL_GRASS)){
               do{
                  h--;
                  pos.set(wx,h-1,wz);
                  state=mc.world.getBlockState(pos);
               }while(state.isOf(net.minecraft.block.Blocks.TALL_GRASS));
            }
            height[i]=h;
            if(state.isOf(net.minecraft.block.Blocks.WATER) && state.getFluidState().isStill())type[i]=2;
            else if(state.isOf(net.minecraft.block.Blocks.GRASS_BLOCK))type[i]=3;
            else if(state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES))type[i]=4;
            else type[i]=state.getFluidState().isEmpty() && state.isSideSolidFullSquare(mc.world,pos,Direction.UP)?1:0;
         }
         int kind=type[i];
         if(kind<0)continue;
         int match=switch(kind){case 2->WATER;case 3->GRASS|SHADE;case 4->LEAVES;case 1->SHADE;default->0;};
         if((enabled&(match|32768))!=0)visible[total++]=i;
      }
   }

   static void draw(MinecraftClient mc,Vec3d cam,Matrix4f pose,float partial){
      boolean rain=Config.get("rain");
      int flags=rain?32768:0;
      for(int i=0;i<effects.length;i++)if(Config.get(effects[i]))flags|=1<<i;
      boolean clouds=Config.get("volclouds"),shore=Config.get("reflections"),wind=Config.get("dynamicwind");
      if(clouds)flags|=16;
      if(shore)flags|=1;
      if(wind)flags|=(1<<8)|(1<<11);
      if(flags==0){if(world!=null || uniform!=null)close();failed=false;return;}
      if(failed || mc.world==null || !mc.world.getDimension().hasSkyLight())return;
      var fb=mc.getFramebuffer();
      var color=fb.getColorAttachmentView();
      var depth=fb.getDepthAttachmentView();
      if(color==null || depth==null)return;
      int range=rain?Config.setting("rain","distance"):40;
      if(Config.get("optimize"))range=Math.min(range,32);
      long tick=mc.world.getTime();
      boolean terrain=(flags&~SKY)!=0;
      if(terrain)sample(mc,(int)Math.floor(cam.x),(int)Math.floor(cam.z),range,flags,tick);
      data.clear();
      view.set(RenderSystem.getModelViewMatrix()).mul(pose).get(0,data);
      data.position(64);
      data.putFloat((tick%40960+partial)*.05F).putFloat(rain?Config.setting("rain","density")*.01F:0)
         .putFloat(rain?Config.setting("rain","wet")*.01F*(Config.setting("rain","wide")==1?-1:1):0).putFloat(rain?Config.setting("rain","ripples")*.01F:0);
      data.putFloat((float)(cam.x%4096)).putFloat((float)(cam.z%4096)).putFloat(range)
         .putFloat((float)(.32+.68*Math.clamp(.5+2*Math.sin((mc.world.getTimeOfDay()%24000L+partial)*Math.PI/12000.),0.,1.)));
      for(int i=0;i<effects.length;i++){
         float weight=Config.get(effects[i])?Config.setting(effects[i],"strength")*.01F:0;
         if(wind && (i==8||i==11))weight=Math.max(weight,.93F);
         if(shore && i==0)weight=Math.max(weight,.82F);
         data.putFloat(weight);
      }
      // Skip four invisible quads per tile when only ground/water shaders are active.
      int stride=rain || (flags&((1<<8)|(1<<10)|(1<<11)|(1<<13)))!=0?STRIDE:6;
      data.putFloat(stride).putFloat(clouds?(Config.get("optimize")?4:8):0).putFloat(shore?1:0).putFloat(wind?1:0).putFloat(0);
      try{
         if((flags&SKY)!=0)submit(mc,MAX*STRIDE,3);
         if(!terrain)return;
         int count=0;
         for(int j=0;j<total;j++){
            int i=visible[j];
            float x=(float)(xs[i]-cam.x),z=(float)(zs[i]-cam.z),y=(float)(height[i]-cam.y);
            if(y>range || (!rain && y < -range))continue;
            int kind=type[i];
            if(kind==2){
               y-=.111F;
               if(shore && y<0){
                  double dist=Math.max(1,Math.hypot(x+.5,z+.5));
                  for(int k=1;k<=16;k++){
                     int ax=xs[i]+(int)Math.round((x+.5)*k/dist),az=zs[i]+(int)Math.round((z+.5)*k/dist);
                     int bankCell=Math.floorMod(ax,SIDE)*SIDE+Math.floorMod(az,SIDE);
                     if(xs[bankCell]!=ax || zs[bankCell]!=az || type[bankCell]<0 || type[bankCell]==2)continue;
                     if(height[bankCell]-height[i]>=(-y*k/dist)){
                        kind=type[bankCell]==3 || type[bankCell]==4?6:7;break;
                     }
                  }
               }
            }
            data.putFloat(x).putFloat(Math.max(y,-range)).putFloat(z).putFloat(y < -range?0:kind);
            if(++count==MAX){submit(mc,0,count*stride);count=0;}
         }
         if(count>0)submit(mc,0,count*stride);
      }catch(RuntimeException e){
         close();failed=true;
         LoggerFactory.getLogger("Quarry").warn("Weather and nature shader disabled until toggled",e);
      }
   }
   private static void submit(MinecraftClient mc,int first,int vertices){
      var fb=mc.getFramebuffer();
      var device=RenderSystem.getDevice();
      if(uniform==null)uniform=device.createBuffer(()->"Quarry landscape cells",GpuBuffer.USAGE_COPY_DST|GpuBuffer.USAGE_UNIFORM,data.capacity());
      var encoder=device.createCommandEncoder();
      data.rewind();
      encoder.writeToBuffer(uniform.slice(),data);
      data.clear().position(HEADER);
      try(var pass=encoder.createRenderPass(()->"Quarry landscape",fb.getColorAttachmentView(),OptionalInt.empty(),fb.getDepthAttachmentView(),OptionalDouble.empty())){
         pass.setPipeline(PIPE);
         RenderSystem.bindDefaultUniforms(pass);
         pass.setUniform("Storm",uniform);
         pass.draw(first,vertices);
      }
   }
   public static void close(){
      if(uniform!=null)uniform.close();
      uniform=null;world=null;
   }
}
