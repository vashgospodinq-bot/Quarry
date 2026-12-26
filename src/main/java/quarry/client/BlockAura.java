package quarry.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalInt;
import java.util.OptionalDouble;
import java.util.List;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import org.slf4j.LoggerFactory;

/** Raycast the selected voxel shape against the world depth buffer before hand rendering. */
public final class BlockAura {
   private static final Identifier SHADER = Identifier.of("quarry_client", "core/block_aura");
   private static final RenderPipeline PIPELINE = RenderPipeline.builder()
      .withLocation(Identifier.of("quarry_client", "pipeline/block_aura"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withUniform("AuraData", UniformType.UNIFORM_BUFFER)
      .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
      .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false)
      .withCull(false).withBlend(BlendFunction.TRANSLUCENT).build();
   private static final ByteBuffer DATA = ByteBuffer.allocateDirect(1136).order(ByteOrder.nativeOrder());
   private static GpuBuffer buffer;
   private static boolean failed;

   private BlockAura() {}

   private static BlockPos current,previous;
   private static Object world;
   private static long changed,clock;
   private static double seconds;
   private static int option(String key){return Config.setting("blockoutline",key);}
   static boolean visible(String key){
      int palette=option("color");
      boolean painted=option("fill")==1||option("mode")==1;
      return switch(key){
         case "red","green","blue" -> palette==2||palette==3;
         case "stops","r2","g2","b2" -> palette==3;
         case "power" -> option("glow")==1;
         case "fillcolor","full" -> painted;
         case "opacity" -> painted&&option("full")==0;
         case "fr","fg","fb" -> painted&&option("fillcolor")==1;
         default -> !key.matches("[rgb][3-7]")||palette==3&&key.charAt(1)-'0'<=option("stops");
      };
   }
   public static boolean fallback(){return failed;}
   public static void close(){
      if(buffer!=null)buffer.close();
      buffer=null;failed=false;world=null;current=previous=null;clock=0;
   }
   public static void render(){
      MinecraftClient mc=MinecraftClient.getInstance();
      if(world!=mc.world||!Config.get("blockoutline")){
         if(buffer!=null||world!=null||failed)close();
         if(!Config.get("blockoutline"))return;
         world=mc.world;
      }
      if(failed||world==null||mc.options.hudHidden)return;
      long now=System.nanoTime();
      if(clock!=0)seconds+=Math.min(.1,(now-clock)*1e-9)*option("speed")*.01;
      clock=now;
      BlockPos hit=mc.crosshairTarget instanceof BlockHitResult b&&b.getType()==HitResult.Type.BLOCK?b.getBlockPos():null;
      if(!java.util.Objects.equals(hit,current)){
         previous=current;current=hit;changed=now;
      }
      float fade=option("smooth")==0?1f:Math.min(1f,(now-changed)/135000000f);
      fade=fade*fade*(3-2*fade);
      if(fade>=1)previous=null;
      try{
         if(previous!=null)draw(mc,previous,1-fade);
         if(current!=null)draw(mc,current,fade);
      }catch(RuntimeException ex){
         failed=true;
         LoggerFactory.getLogger("Quarry").warn("Falling back to block lines",ex);
      }
   }

   private static void draw(MinecraftClient mc,BlockPos pos,float fade){
      var shape=mc.world.getBlockState(pos).getOutlineShape(mc.world,pos,net.minecraft.block.ShapeContext.of(mc.player));
      var target = mc.getFramebuffer();
      var color = target.getColorAttachmentView();
      var source = target.getColorAttachment();
      if (target.getDepthAttachmentView()==null || shape.isEmpty() || color == null || source == null) return;
      var box = shape.getBoundingBox().offset(pos).expand(0.004);
      var camera = mc.gameRenderer.getCamera();
      var cam = camera.getCameraPos();
      Matrix4f projection = new Matrix4f(mc.gameRenderer.getBasicProjectionMatrix(QuarryClient.worldFov));
      float pixel = 2F / (Math.abs(projection.m11()) * source.getHeight(0));
      Matrix4f forward = projection.rotate(camera.getRotation().conjugate(new Quaternionf()));
      Matrix4f inverse = forward.invert(new Matrix4f());
      // Only shade the screen rectangle around the block.
      int width = source.getWidth(0), height = source.getHeight(0);
      float minX = 1F, minY = 1F, maxX = -1F, maxY = -1F;
      var area = box.expand(0.3);
      for (int i = 0; i < 8; i++) {
         Vector4f v = forward.transform(new Vector4f((float)(((i & 1) == 0 ? area.minX : area.maxX) - cam.x),
            (float)(((i & 2) == 0 ? area.minY : area.maxY) - cam.y), (float)(((i & 4) == 0 ? area.minZ : area.maxZ) - cam.z), 1F));
         if (v.w <= 0.05F) { minX = minY = -1F; maxX = maxY = 1F; break; }
         minX = Math.min(minX, v.x / v.w); maxX = Math.max(maxX, v.x / v.w);
         minY = Math.min(minY, v.y / v.w); maxY = Math.max(maxY, v.y / v.w);
      }
      int sx = Math.max(0, (int)((minX + 1F) * 0.5F * width)), sy = Math.max(0, (int)((minY + 1F) * 0.5F * height));
      int sw = Math.min(width, (int)Math.ceil((maxX + 1F) * 0.5F * width)) - sx;
      int sh = Math.min(height, (int)Math.ceil((maxY + 1F) * 0.5F * height)) - sy;
      if (sw <= 0 || sh <= 0) return;
      List<Box> pieces=shape.getBoundingBoxes();
      if(pieces.size()>24)pieces=List.of(shape.getBoundingBox());
      DATA.clear();
      inverse.get(0,DATA);forward.get(64,DATA);DATA.position(128);
      int mode=option("mode"), palette=option("color"), count=palette==3?option("stops"):2;
      if(palette==4)count=4;
      int[] sunset={0xffffba4e,0xffff7491,0xfffc4889,0xffffce67};
      vec(width,height,pixel,(float)seconds);
      vec((float)(pos.getX()-cam.x),(float)(pos.getY()-cam.y),(float)(pos.getZ()-cam.z),pieces.size());
      vec(mode,palette,count,option("quality"));
      float opacity=option("fill")==0&&mode!=1?0:option("full")==1?1:option("opacity")*.01f;
      vec(opacity,option("edge")*.01f,option("width")*.1f,option("glow")==1?option("power")*.01f:0);
      vec(option("brightness")*.01f,option("scale")*.1f,option("detail"),fade);
      put((option("fr")<<16)|(option("fg")<<8)|option("fb"),option("fillcolor"));
      vec(0,0,0,0);vec(0,0,0,0);
      for(int i=0;i<7;i++){
         int c=switch(palette){
            case 2 -> Fx.outlineStop(0);
            case 3 -> Fx.outlineStop(i%count);
            case 4 -> sunset[i%4];
            default -> i==0?Config.accent():Config.accent2();
         };
         put(c,1);
      }
      for(Box b:pieces){
         vec((float)b.minX,(float)b.minY,(float)b.minZ,0);
         vec((float)b.maxX,(float)b.maxY,(float)b.maxZ,0);
      }
      DATA.position(DATA.capacity());DATA.flip();
      var device=RenderSystem.getDevice();
      if(buffer==null)buffer=device.createBuffer(()->"Quarry outline",GpuBuffer.USAGE_UNIFORM|GpuBuffer.USAGE_COPY_DST,DATA.capacity());
      var encoder=device.createCommandEncoder();
      encoder.writeToBuffer(buffer.slice(),DATA);
      try(var pass=encoder.createRenderPass(()->"Quarry outline",color,OptionalInt.empty(),target.getDepthAttachmentView(),OptionalDouble.empty())){
         pass.setPipeline(PIPELINE);pass.enableScissor(sx,sy,sw,sh);
         pass.setUniform("AuraData",buffer);pass.draw(0,3);
      }
   }
   private static void vec(float a,float b,float c,float d){DATA.putFloat(a).putFloat(b).putFloat(c).putFloat(d);}

   private static void put(int rgb, float w) {
      DATA.putFloat((rgb >> 16 & 255) / 255F).putFloat((rgb >> 8 & 255) / 255F).putFloat((rgb & 255) / 255F).putFloat(w);
   }
}
