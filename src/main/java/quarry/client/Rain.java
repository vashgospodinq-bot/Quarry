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
   static final RenderPipeline PIPE=RenderPipeline.builder()
      .withLocation(Identifier.of("quarry_client","pipeline/rain"))
      .withVertexShader(ID).withFragmentShader(ID)
      .withUniform("Storm",UniformType.UNIFORM_BUFFER)
      .withVertexFormat(VertexFormats.EMPTY,VertexFormat.DrawMode.TRIANGLES)
      .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false)
      .withBlend(BlendFunction.TRANSLUCENT).withCull(false).build();
   // Each batch stays under the GL 3.3 minimum uniform block limit of 16 KiB.
   private static final int MAX=900, HEADER=256, STRIDE=30;
   private static final ByteBuffer data=ByteBuffer.allocateDirect(HEADER+MAX*16+48+Tempest.BYTES).order(ByteOrder.nativeOrder());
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
   private static long retryAt;
   private static double wetness,snow,stormTime;
   private static float film,runoff;
   static float snowLight=1;
   static float film(){return film;}
   private static long frameTime;
   private static Object climate;
   static double windX,windZ;
   static boolean fallback(){return retryAt!=0;}
   private static float clampFilm(float f){return Math.clamp(f,0F,1F);}
   static float snow(){return (float)snow;}
   private static void update(MinecraftClient mc,boolean rain){
      long now=System.nanoTime();
      if(climate!=mc.world){
         runoff=film=0;wetness=0;snow=0;climate=mc.world;retryAt=frameTime=0;
      }
      double dt=frameTime==0||mc.isPaused()?0:Math.clamp((now-frameTime)*1e-9,0.,.12);
      frameTime=now;
      stormTime+=dt;
      double angle=Math.toRadians(Config.setting("rain","bearing"));
      double force=Config.setting("rain","wind")*.0055;
      if(Config.setting("rain","gust")==1){
         force*=.82+.24*Math.sin(stormTime*1.45)+.12*Math.sin(stormTime*3.26);
         angle+=.23*Math.sin(stormTime*.75);
      }
      if(Config.get("windcloth")||LivingYear.active()){
         force=(Habitat.season()>0?Config.setting("yearcycle","wind"):Config.setting("rain","wind"))*.0055;
         force*=.81+.31*Math.sin(stormTime*.77)+.13*Math.cos(stormTime*2.35);
         angle+=.32*Math.sin(stormTime*.51);
      }
      windX=force*Math.cos(angle);windZ=force*Math.sin(angle);
      boolean soak=rain||(Habitat.season()!=4&&mc.world!=null&&mc.world.isRaining());
      film=clampFilm(film+(float)(soak?dt/4:-dt/14));
      wetness=Habitat.season()==4&&!rain?0:rain?Math.min(1,Math.max(.28,wetness)+dt*.18)
          :Config.setting("rain","dry")==1?Math.max(0,wetness-dt/17):0;
      boolean winter=Habitat.season()==4 && Config.setting("yearcycle","cover")==1;
      double prior=snow;
      float thaw=Tempest.gain(4);
      snow=winter?Math.min(1,Math.max(.72,snow)+dt/8):Math.max(0,snow-dt/(5+27*thaw));
      runoff=winter||thaw==0?0:clampFilm((float)(runoff*Math.exp(-dt/20)+Math.max(0,prior-snow)*thaw*1.75));
   }

   private static final float[] sink=new float[SIZE];
   static int roofY(net.minecraft.world.World level,int x,int z,BlockPos.Mutable pos){
      int h=level.getTopY(Heightmap.Type.MOTION_BLOCKING,x,z);
      for(int k=0;k<4;k++){
         pos.set(x,h-1,z);
         var st=level.getBlockState(pos);
         if(!st.getFluidState().isEmpty() || st.isIn(net.minecraft.registry.tag.BlockTags.LEAVES)
               || !st.getCollisionShape(level,pos).isEmpty() || st.isOf(net.minecraft.block.Blocks.SNOW))break;
         --h;
      }
      return h;
   }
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
            if(!mc.world.isChunkLoaded(wx>>4,wz>>4)){expiry[i]=tick+1;continue;}
            int h=roofY(mc.world,wx,wz,pos);
            pos.set(wx,h-1,wz);
            var state=mc.world.getBlockState(pos);
            sink[i]=0;
            height[i]=h;
            if(state.isOf(net.minecraft.block.Blocks.LAVA)&&state.getFluidState().isStill())type[i]=5;
            else if(state.isOf(net.minecraft.block.Blocks.WATER) && state.getFluidState().isStill())type[i]=2;
            else if(state.isOf(net.minecraft.block.Blocks.GRASS_BLOCK))type[i]=3;
            else if(state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES))type[i]=4;
            else type[i]=state.getFluidState().isEmpty() && state.isSideSolidFullSquare(mc.world,pos,Direction.UP)?1:0;
            if(type[i]==0 && state.getFluidState().isEmpty()){
               var shape=state.getOutlineShape(mc.world,pos);
               if(!shape.isEmpty() && shape.getBoundingBoxes().size()==1){
                  var box=shape.getBoundingBox();
                  if(box.minX==0&&box.minZ==0&&box.maxX==1&&box.maxZ==1&&box.maxY<=1){
                     sink[i]=(float)(1-box.maxY);type[i]=1;
                  }
               }
            }
         }
         int kind=type[i];
         if(kind<0)continue;
         int match=switch(kind){case 5->65536;case 2->WATER;case 3->GRASS|SHADE;case 4->LEAVES;case 1->SHADE;default->0;};
         if((enabled&(match|32768))!=0)visible[total++]=i;
      }
   }

   // Bits in the last vec4 are exactly representable as floats even on GL 3.3.
   private static final String[][] EXTRAS={
      {"qvwindflutes","qvsoftbanks","qvfirn","qvdiamonddust","qvrimeferns","qvbluecavities","qvspindrift","qvalpenglow","qvicelenses","qvsuncups","qvfrostseams","qvsnowrosettes"},
      {"qvsundogs","qvmoonhalo","qvlightpillar","qvvenusbelt","qvnoctilucent","qvpearlclouds","qvmaretails","qvzodiaclight","qvtwincomet","qvrainbowarch"},
      {"qvkoipond","qvlilypads","qvpinklotus","qvmaplecurrent","qvbubblerafts","qvmoonjellies","qvribbonkelp","qvtidalfoam","qvinkestuary"},
      {"qvbasaltrafts","qvgoldveins","qvmagmablisters","qvcaldera","qvcarbonflakes","qvobsidianbloom","qvsulfurclouds"}
   };
   private static int effectsMask(int group){
      int bits=0;
      for(int i=0;i<EXTRAS[group].length;i++)if(Config.get(EXTRAS[group][i]))bits|=1<<i;
      data.putFloat(HEADER+MAX*16+group*4,bits);
      return bits;
   }
   static void iceWall(double x,double y,double z,boolean alongX,float[] depth,float[] cover,int i,int j){
      data.putFloat((float)x).putFloat((float)y).putFloat((float)z).putFloat(alongX?1:2);
      data.putFloat(-.0015F).putFloat(-.0015F).putFloat(depth[j]).putFloat(depth[i]);
      data.putFloat(cover[i]).putFloat(cover[j]).putFloat(cover[j]).putFloat(cover[i]);
      if(++powderCells==MAX/3)flushPowder();
   }
   private static boolean powderReady;
   private static int powderCells;
   static boolean beginPowder(){
      if(!powderReady)return false;
      powderCells=0;
      // Tree.w is the vertex stride selector. Negative means 3 vec4s per snow cell.
      data.putFloat(9*16+12,-1F);
      data.position(HEADER);
      return true;
   }
   private static void cell(float[] values,int i,int j){
      data.putFloat(values[i]).putFloat(values[j]).putFloat(values[j+1]).putFloat(values[i+1]);
   }
   static void powderCell(double x,double y,double z,float[] depth,float[] coverage,int i,int j){
      if(!powderReady||coverage[i]+coverage[j]+coverage[i+1]+coverage[j+1]<.001F)return;
      data.putFloat((float)x).putFloat((float)y).putFloat((float)z).putFloat(0);
      cell(depth,i,j);
      cell(coverage,i,j);
      if(++powderCells==MAX/3)flushPowder();
   }
   static void flushPowder(){
      if(!powderReady||powderCells==0)return;
      try{
         submit(MinecraftClient.getInstance(),0,powderCells*6);
      }catch(RuntimeException ex){
         powderReady=false;
         data.clear().position(HEADER);
         LoggerFactory.getLogger("Quarry").warn("Snow material fallback",ex);
      }
      powderCells=0;
   }
   static void draw(MinecraftClient mc,Vec3d cam,Matrix4f pose,float partial){
      powderReady=false;
      boolean winter=Habitat.season()==4;
      boolean rain=Config.get("rain")&&(!winter||Config.setting("yearcycle","replace")==0);
      float flurry=winter&&!rain?Config.setting("yearcycle","power")*.01F:0;
      Tempest.refresh();update(mc,rain);
      boolean surface=runoff>.003||wetness>0||snow>0||flurry>0;
      int flags=surface?32768:0;
      for(int i=0;i<effects.length;i++)if(Config.get(effects[i]))flags|=1<<i;
      boolean studio=Config.get("surfacefx"),stars=Config.get("nightscape"),hole=Config.get("accretion");
      boolean weatherArt=Config.get("weatherscape");
      if(stars||hole||weatherArt)flags|=16;
      if(studio||Supernova.on(9))flags|=1;
      if(weatherArt)flags|=(1<<8)|(1<<10)|(1<<11);
      boolean clouds=Config.get("volclouds"),shore=Config.get("reflections"),wind=Config.get("dynamicwind")||Config.get("gusts")||Config.get("windcloth")||LivingYear.active();
      if(Config.get("cloudplus")||LivingYear.active())flags|=SHADE;
      if(LivingYear.active())flags|=switch(Habitat.season()){case 1->(1<<9)|(1<<10);case 2->(1<<12)|(1<<1);case 3->(1<<13);default->0;};
      if(Config.get("qgrass"))flags|=1<<8;
      if(Config.get("qgrass"))wind=true;
      boolean onlyWakes=(flags&WATER)==0&&!shore&&effectsMask(2)==0;
      if(Tempest.gain(0)>0&&Tempest.hasWaves())flags|=1;
      if(Tempest.gain(1)>0)flags|=1<<8;
      if(Tempest.gain(2)>0&&rain)flags|=16;
      Tempest.write(data,HEADER+MAX*16+48,cam,partial,runoff,rain);
      data.putFloat(HEADER+MAX*16+48+44,onlyWakes?1:0);
      effectsMask(0);
      data.putFloat(HEADER+MAX*16+16,Config.setting("yearcycle","relief")*.01f)
          .putFloat(HEADER+MAX*16+20,Config.setting("yearcycle","twinkle")*.01f)
          .putFloat(HEADER+MAX*16+24,Config.get("qgrass")?1:0)
          .putFloat(HEADER+MAX*16+28,0)
          .putFloat(HEADER+MAX*16+32,Supernova.f(9,"wave"))
          .putFloat(HEADER+MAX*16+36,Supernova.f(9,"foam"))
          .putFloat(HEADER+MAX*16+40,Supernova.f(9,"light"))
          .putFloat(HEADER+MAX*16+44,Supernova.on(9)?1:0);
      if(effectsMask(1)!=0)flags|=16;
      if(effectsMask(2)!=0)flags|=1;
      boolean lava=effectsMask(3)!=0||Config.get("lavashader");
      if(lava)flags|=65536;
      if(clouds)flags|=16;
      if(shore)flags|=1;
      if(wind)flags|=(1<<8)|(1<<11);
      if(flags==0){if(world!=null || uniform!=null)close();retryAt=0;return;}
      if(mc.world==null || !mc.world.getDimension().hasSkyLight())return;
      if(retryAt!=0 && System.nanoTime()<retryAt)return;
      var fb=mc.getFramebuffer();
      var color=fb.getColorAttachmentView();
      var depth=fb.getDepthAttachmentView();
      if(color==null || depth==null)return;
      int range=surface?Config.setting("rain","distance"):40;
      if(winter)range=Config.setting("yearcycle","snowrange");
      if(!surface && FieldKit.quality()<65)range=Math.min(range,25);
      if(!surface && Config.get("optimize"))range=Math.min(range,32);
      long tick=mc.world.getTime();
      boolean terrain=(flags&~SKY)!=0;
      if(terrain)sample(mc,(int)Math.floor(cam.x),(int)Math.floor(cam.z),range,flags,tick);
      data.clear();
      var camera=mc.gameRenderer.getCamera();
      view.rotation(camera.getRotation().conjugate(new org.joml.Quaternionf())).get(0,data);
      data.position(64);
      data.putFloat((float)(stormTime%4096)).putFloat(rain?Config.setting("rain","density")*.01F:0)
         .putFloat((float)wetness*Config.setting("rain","wet")*.01F*(Config.setting("rain","wide")==1?-1:1)).putFloat(rain?Config.setting("rain","ripples")*.01F:0);
      data.putFloat((float)(cam.x%4096)).putFloat((float)(cam.z%4096)).putFloat(range)
         .putFloat((float)(.32+.68*Math.clamp(.5+2*Math.sin((mc.world.getTimeOfDay()%24000L+partial)*Math.PI/12000.),0.,1.)));
      snowLight=data.getFloat(92);
      for(int i=0;i<effects.length;i++){
         float weight=Config.get(effects[i])?Config.setting(effects[i],"strength")*.01F:0;
         if(weatherArt&&(i==8||i==10||i==11))weight=Math.max(weight,.82F);
         if(wind && (i==8||i==11))weight=Math.max(weight,.93F);
         if(i==14&&Config.get("cloudplus"))weight=.78F+.21F*(float)Math.sin(stormTime*.31);
         if(LivingYear.active()&&(flags&(1<<i))!=0&&(i==14||i==9||i==10||i==12||i==13||i==1))weight=Math.max(weight,.62F);
         if(shore && i==0)weight=Math.max(weight,.82F);
         if(Supernova.on(9)&&i==0)weight=Math.max(weight,.45f);
         if(i==8)weight=Math.max(weight,.87F*Tempest.gain(1));
         if(studio && i==0)weight=Math.max(weight,.57F);
         data.putFloat(weight);
      }
      // Skip four invisible quads per tile when only ground/water shaders are active.
      int stride=flurry>0 || rain || (flags&((1<<8)|(1<<10)|(1<<11)|(1<<13)))!=0?STRIDE:6;
      data.putFloat(stride).putFloat(clouds?32:0).putFloat(shore?1:0).putFloat(weatherArt?2:wind?1:0).putFloat(flurry);
      mc.gameRenderer.getBasicProjectionMatrix(QuarryClient.worldFov).get(176,data);
      data.position(240);
      data.putFloat((float)windX).putFloat((float)windZ).putFloat(flurry>0?Config.setting("yearcycle","snowfall")*.01F:Config.setting("rain","fall")*.01F).putFloat((float)snow);
      if(data.position()!=HEADER)throw new IllegalStateException("Storm layout");
      try{
         retryAt=0;
         if((flags&SKY)!=0){
            data.putFloat(stars?1:0).putFloat(hole?1:0).putFloat(weatherArt?1:0).putFloat(947);
            data.putFloat((float)((mc.world.getTimeOfDay()%24000L+partial)*Math.PI/12000.))
                .putFloat(rain?1:mc.world.getRainGradient(partial)).putFloat(mc.world.isThundering()?1:0).putFloat(clouds?Config.setting("volclouds","level"):190);
            data.putFloat((float)(cam.x%4096)).putFloat((float)cam.y).putFloat((float)(cam.z%4096)).putFloat(clouds?Config.setting("volclouds","depth"):34);
            submit(mc,MAX*STRIDE,3);
         }
         if(!terrain)return;
         int count=0;
         for(int j=0;j<total;j++){
            int i=visible[j];
            float x=(float)(xs[i]-cam.x),z=(float)(zs[i]-cam.z),y=(float)(height[i]-sink[i]-cam.y);
            if(y>range || (!rain && flurry==0 && y < -range))continue;
            int kind=type[i];
            if(kind==5){if(!lava){if(!rain && flurry==0)continue;kind=0;}y-=.111F;}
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
            float code=kind;
            if(studio&&type[i]==2){
               int bank=0;
               for(int side=0;side<4;side++){
                  int wx=xs[i]+(side==0?-1:side==1?1:0),wz=zs[i]+(side==2?-1:side==3?1:0);
                  int near=Math.floorMod(wx,SIDE)*SIDE+Math.floorMod(wz,SIDE);
                  if(xs[near]==wx&&zs[near]==wz&&height[near]>=height[i]&&type[near]>0&&type[near]!=2)bank|=1<<side;
               }
               code+=(1+bank)/32F;
            }
            data.putFloat(x).putFloat(Math.max(y,-range)).putFloat(z).putFloat(y < -range?0:code);
            if(++count==MAX){submit(mc,0,count*stride);count=0;}
         }
         if(count>0)submit(mc,0,count*stride);
         powderReady=winter;
      }catch(RuntimeException e){
         close();retryAt=System.nanoTime()+10_000_000_000L;
         LoggerFactory.getLogger("Quarry").warn("Weather and nature shader using geometry fallback for 10 seconds",e);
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

         pass.setUniform("Storm",uniform);
         pass.draw(first,vertices);
      }
   }
   public static void close(){
      if(uniform!=null)uniform.close();
      uniform=null;world=null;total=0;last=Long.MIN_VALUE;
   }
}
