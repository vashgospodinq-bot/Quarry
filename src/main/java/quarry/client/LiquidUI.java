package quarry.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/** One immutable scene copy per frame. The GUI draws lenses before drawing text. */
public final class LiquidUI {
   private static final Identifier SHADER=Identifier.of("quarry_client","core/lens");
   private static final Identifier WORLD=Identifier.of("quarry_client","runtime/lens");
   private static final Identifier TITLE=Identifier.of("quarry_client","textures/gui/menu_bg.png");
   private static final RenderPipeline LENS=RenderPipeline.builder()
      .withLocation(Identifier.of("quarry_client","pipeline/lens"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withUniform("DynamicTransforms",UniformType.UNIFORM_BUFFER)
      .withUniform("Projection",UniformType.UNIFORM_BUFFER)
      .withSampler("Sampler0").withBlend(BlendFunction.TRANSLUCENT)
      .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR,VertexFormat.DrawMode.QUADS)
      .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withCull(false).build();
   private static NativeImageBackedTexture scene;
   private static boolean ready,failed;
   private static int width,height;

   public static void capture() {
      ready=false;
      if (!Config.get("liquidtips") && !Config.get("liquidui") && !Config.get("liquidlife") && !(Config.get("liquidchat") && MinecraftClient.getInstance().currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen) && !((Config.get("invglass")||Config.get("packstyle")) && MinecraftClient.getInstance().currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen) && !Config.get("nametags") && !Config.get("cinema") && !(WorldLyrics.enabled() && Media.playing()) && !HudMenu.needsLens()) { close();failed=false;return; }
      if (failed) return;
      MinecraftClient mc=MinecraftClient.getInstance();
      if (mc.options.hudHidden && mc.currentScreen==null) return;
      var source=mc.getFramebuffer().getColorAttachment();
      if (source==null) return;
      int w=source.getWidth(0),h=source.getHeight(0);
      if (w<1 || h<1) return;
      try {
         if (scene==null || w!=width || h!=height) {
            close();
            scene=new NativeImageBackedTexture(()->"Quarry scene",w,h,false);
            mc.getTextureManager().registerTexture(WORLD,scene);
            width=w;height=h;
         }
         var target=scene.getGlTexture();
         if (source.getFormat()!=target.getFormat()) throw new IllegalStateException("Unsupported scene format");
         RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(source,target,0,0,0,0,0,w,h);
         ready=true;
      } catch (RuntimeException failure) {
         close();failed=true;
         org.slf4j.LoggerFactory.getLogger("Quarry").warn("Liquid UI unavailable for this framebuffer",failure);
      }
   }

   public static void close() {
      if (scene!=null) MinecraftClient.getInstance().getTextureManager().destroyTexture(WORLD);
      scene=null;ready=false;
   }

   static void surface(DrawContext c,int x,int y,int w,int h,int r,int tint){
      if(Ui.minimalMenu){Ui.rrect(c,x,y,w,h,r,tint);return;}
      if(w>=18 && h>=14 && r>=4 && (tint>>>24)>=70 && Config.get("liquidui"))lens(c,x,y,w,h,r,tint);
      else Ui.rrect(c,x,y,w,h,r,tint);
   }
   static void panel(DrawContext c,int x,int y,int w,int h,int r,int tint) {
      if (Ui.minimalMenu || !Config.get("liquidui")){Ui.rrect(c,x,y,w,h,r,tint);return;}
      lens(c,x,y,w,h,r,tint);
   }
   static void lens(DrawContext c,int x,int y,int w,int h,int r,int tint) {
      lens(c,x,y,w,h,r,tint,false);
   }
   static void lens(DrawContext c,int x,int y,int w,int h,int r,int tint,boolean still) {
      if (w<1 || h<1) return;
      boolean title=MinecraftClient.getInstance().world==null;
      if ((!title && !ready) || w<6 || h<6) {
         Ui.rrect(c,x,y,w,h,r,tint);
         return;
      }
      int strength=Config.setting("liquidui","bend");
      int radius=Math.round(Math.clamp(2F*r/Math.min(w,h),0F,1F)*255);
      int phase=still || Config.setting("menustyle","motion")==3?0:(int)((System.nanoTime()/32_000_000L)&255);
      int alpha=Math.round((tint>>>24)*Ui.GA);
      if (alpha<2) return;
      int data=(alpha<<24)|(radius<<16)|((strength+(title?128:0))<<8)|phase;
      c.drawTexture(LENS,title?TITLE:WORLD,x,y,0F,0F,w,h,w,h,data);
      int opacity=(tint>>>24)*Config.setting("liquidui","shade")/100;
      Ui.rrect(c,x,y,w,h,r,(tint&0xFFFFFF)|(opacity<<24));
      Ui.ring(c,x,y,w,h,r,((tint>>>24)*67/255<<24)|0xD4EDFF);
   }
}
