package quarry.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;

/** Color-only pass over the first-person depth mask, before HUD rendering. */
public final class WeaponGlow {
   private static final Identifier SHADER = Identifier.of("quarry_client", "core/weapon_glow");
   static final RenderPipeline PIPELINE = RenderPipeline.builder()
      .withLocation(Identifier.of("quarry_client", "pipeline/weapon_glow"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withSampler("HandDepth").withSampler("Scene").withSampler("Atlas").withUniform("GlowSettings", UniformType.UNIFORM_BUFFER)
      .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false)
      .withCull(false).withBlend(BlendFunction.TRANSLUCENT).build();
   private static final ByteBuffer DATA = ByteBuffer.allocateDirect(544+24*24*4+64+Finale.BYTES+Vesper.BYTES+160).order(ByteOrder.nativeOrder());
   private static GpuBuffer settings;
   private static GpuTexture scene;
   private static GpuTextureView sceneView;
   private static boolean captured, held;
   private static boolean materials(){return Supernova.on(2)||Config.get("qmetal")||Config.get("qmaterial")||Config.get("qdrops");}
   private static boolean hand;
   private static boolean visible,enchanted;
   private static long impactAt;
   static void impact(){if(Config.get("impactlens"))impactAt=System.nanoTime();}
   private static boolean grade(){
      return Config.get("liquidworld") || Config.get("saturation") && Config.setting("saturation","amount")!=100 ||
         impactAt!=0 && System.nanoTime()-impactAt<530_000_000L;
   }
   private static boolean failed;

   private WeaponGlow() {}

   public static void beginFrame() {
      visible = enchanted = false;
      held = captured = hand = false;

      if (failed && !Config.get("saturation") && !Config.get("prismforge") && !Config.get("weaponglow") && !Config.get("galaxyhand")
         && !Config.get("liquidglass") && !Config.get("crystalweapons")) failed = false;
   }

   public static void worldFilters(){
      MinecraftClient mc=MinecraftClient.getInstance();
      if(!PostFX.active(mc,DATA)){
         if(!Config.get("liquidglass")&&!grade()&&!materials()&&!Config.get("dissolve"))releaseScene();
         return;
      }
      if(failed||mc.getFramebuffer().getDepthAttachmentView()==null)return;
      capture(true);
   }
   public static void captureBackground(){capture(false);}
   private static void capture(boolean post) {
      boolean grade=grade();
      if (failed || (!post && !grade && !Config.get("liquidglass")&&!materials()&&!Armory.dissolving())) return;
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!post && !grade && (mc.options.hudHidden || !mc.options.getPerspective().isFirstPerson())) return;
      var source = mc.getFramebuffer().getColorAttachment();
      if (source == null) return;
      int w = source.getWidth(0), h = source.getHeight(0);
      if (w < 1 || h < 1) return;
      try {
         var device = RenderSystem.getDevice();
         if (scene == null || scene.getWidth(0) != w || scene.getHeight(0) != h || scene.getFormat() != source.getFormat()) {
            releaseScene();
            scene = device.createTexture("Quarry glass background", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
               source.getFormat(), w, h, 1, 1);
            sceneView = device.createTextureView(scene);
         }
         device.createCommandEncoder().copyTextureToTexture(source, scene, 0, 0, 0, 0, 0, w, h);
         if(post){
            DATA.flip();
            var depth=mc.getFramebuffer().getDepthAttachmentView();
            var atlas=Observatory.active(mc)?mc.getTextureManager().getTexture(Observatory.atlas(Observatory.index(mc))).getGlTextureView():depth;
            renderPass(mc.getFramebuffer().getColorAttachmentView(),depth,sceneView,atlas);
            return;
         }
         captured=Config.get("liquidglass")||materials();
         if(grade){
            DATA.clear();
            DATA.putFloat(0).putFloat(0).putFloat(0).putFloat(0);
            DATA.putFloat(Config.get("liquidworld")?Config.setting("liquidworld","power")*.01F:0).putFloat((System.nanoTime()%62831853072L)*1e-9F).putFloat(0).putFloat(0);
            DATA.putFloat(-1F).putFloat(Config.get("saturation")?Config.setting("saturation","amount")*.01F:1F);
            DATA.putFloat(impactAt==0?1F:Math.clamp((System.nanoTime()-impactAt)/530000000F,0F,1F)).putFloat(0);
            for(int i=0;i<4;i++)DATA.putFloat(0);
            while(DATA.hasRemaining())DATA.putFloat(0);DATA.flip();
            submit(mc.getFramebuffer().getColorAttachmentView(),sceneView,true);
         }
      } catch (RuntimeException ex) {
         releaseScene();
         failed = true;
         LoggerFactory.getLogger("Quarry").warn("Cannot capture Liquid Glass background", ex);
      }
   }

   public static void track(ItemStack s) {
      hand = true;
      enchanted |= s.hasEnchantments() && Config.get("glintfx");
      if (s.isEmpty()) return;
      held=true;
      visible |= s.isIn(ItemTags.SWORDS) || s.isIn(ItemTags.AXES) || s.isIn(ItemTags.PICKAXES)
         || s.isIn(ItemTags.SHOVELS) || s.isIn(ItemTags.HOES) || s.isIn(ItemTags.SPEARS)
         || s.isOf(Items.MACE) || s.isOf(Items.TRIDENT) || s.isOf(Items.BOW) || s.isOf(Items.CROSSBOW);
   }

   public static void draw() {
      HandPicker.sample(hand);
      if (!hand || failed) return;
      boolean evolution=Config.get("swordlevel")&&Combat.combo>0;
      boolean outline = visible && (Config.get("weaponglow")||evolution);
      int mode = visible&&Config.get("bladecraft")?21+Config.setting("bladecraft","style"):Config.get("portalhands")? 19 : enchanted ? 20 : Config.get("prismforge") ? 4+Config.setting("prismforge","style") : visible && Config.get("crystalweapons") ? 2 : captured && Config.get("liquidglass") ? 3 : Config.get("galaxyhand") ? 1 : 0;
      int extra=Armory.flags(visible);
      var archer=MinecraftClient.getInstance().player;
      if(archer!=null&&Config.get("bowheat")&&archer.isUsingItem()&&archer.getActiveItem().isOf(Items.BOW))extra|=1024;
      if(captured&&held){
         if(visible&&Supernova.on(2))extra|=2048;
         if(visible&&Config.get("qmetal"))extra|=128;
         if(Config.get("qmaterial"))extra|=256;
         if(Config.get("qdrops")&&FrostWorld.wet>0)extra|=512;
      }
      if (mode == 0 && !outline && extra==0) return;
      String feature = mode>=21?"bladecraft":mode==19?"portalhands":mode==20?"glintfx":mode >= 4 ? "prismforge" : mode == 2 ? "crystalweapons" : mode == 3 ? "liquidglass" : "galaxyhand";
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!mc.options.getPerspective().isFirstPerson() || mc.options.hudHidden) return;
      var target = mc.getFramebuffer();
      var depth = target.getDepthAttachmentView();
      var color = target.getColorAttachmentView();
      if (depth == null || color == null) return;
      int style = Config.setting("weaponglow", "style");
      float wave = (float)Math.sin((System.nanoTime() % 2400000000L) * (Math.PI / 1200000000.0));
      int rgb = switch (style) {
         case 1 -> Config.uiAccent();
         case 2 -> Ui.lerp(Config.accent(), Config.accent2(), 0.5F + wave * 0.5F);
         case 3 -> 0x84EEFF;
         case 4 -> 0xFF8054;
         case 5 -> Fx.hsv((System.nanoTime() % 6000000000L) / 6000000000F, .58F, 1F);
         default -> 0xFF9AF4;
      };
      if(evolution)rgb=Ui.lerp(Config.uiAccent(),0xffffb137,Math.min(1,Combat.combo/7F));
      int palette = switch (Config.setting(feature, "color")) {
         case 1 -> Config.uiAccent();
         case 2 -> 0x61DAFF;
         case 3 -> 0xFF77BC;
         case 4 -> 0xFF9E44;
         default -> 0x9767FF;
      };
      float time = mc.world == null ? 0 : (mc.world.getTime()%120000L + mc.getRenderTickCounter().getTickProgress(false)) *
         (Config.setting(feature,"speed") / 1000F);
      DATA.clear();
      DATA.putFloat((rgb >> 16 & 255) / 255F).putFloat((rgb >> 8 & 255) / 255F)
         .putFloat((rgb & 255) / 255F).putFloat(Config.setting("weaponglow", "tint") / 100F);
      DATA.putFloat(Config.setting("weaponglow", "width"))
         .putFloat(Config.setting("weaponglow", "bloom") / 100F)
         .putFloat(style == 2 ? 1F + wave * 0.18F : 1F).putFloat(outline ? 1F : 0F);
      DATA.putFloat(mode).putFloat(time).putFloat(Config.setting(feature,"strength")/100F).putFloat(mode>=21?Math.min(1,Combat.combo/6F):style == 5 ? 1F : 0F);
      DATA.putFloat((palette >> 16 & 255)/255F).putFloat((palette >> 8 & 255)/255F)
         .putFloat((palette & 255)/255F).putFloat(mode==20?Config.setting("glintfx","weave"):1F);
      Armory.write(DATA,extra);
      while(DATA.hasRemaining())DATA.putFloat(0);
      DATA.position(DATA.capacity()-96);
      DATA.putFloat(Supernova.v(2,"metal")).putFloat(Supernova.f(2,"amount")).putFloat(NovaPhysics.heat())
          .putFloat(archer!=null&&(archer.getMainHandStack().hasGlint()||archer.getOffHandStack().hasGlint())?Supernova.f(2,"glint"):0);
      DATA.putFloat(archer==null?1:MinecraftClient.getInstance().world.getLightLevel(archer.getBlockPos())/15f);
      DATA.position(DATA.capacity()-32);
      float tension=(extra&1024)==0?0:Math.min(1f,archer.getItemUseTime()/20f);
      DATA.putFloat(Config.setting("qmaterial","surface")).putFloat(Config.setting("qmaterial","shine")*.01f)
          .putFloat(Config.setting("qmaterial","warp")*.01f).putFloat(Config.setting("qmaterial","emit")*.01f)
          .putFloat(Config.setting("qmaterial","flow")*.01f).putFloat(FrostWorld.wet).putFloat(tension).putFloat(0);
      DATA.flip();
      submit(color,depth,captured||(extra&16)!=0);
   }

   private static void submit(GpuTextureView color,GpuTextureView depth,boolean useScene){
      try {renderPass(color,depth,useScene?sceneView:depth,depth);}
      catch(RuntimeException e){
         failed=true;LoggerFactory.getLogger("Quarry").warn("Weapon Glow disabled until toggled",e);
      }
   }

   static void preview(GpuTextureView color,int id,int w,int h,float yaw,float pitch,float zoom){
      var atlas=MinecraftClient.getInstance().getTextureManager().getTexture(Observatory.atlas(id)).getGlTextureView();
      DATA.clear();
      while(DATA.hasRemaining())DATA.putFloat(0);
      DATA.putFloat(16,w).putFloat(20,h).putFloat(24,zoom).putFloat(32,-65536);
      DATA.putFloat(84,(float)Math.toRadians(yaw)).putFloat(88,(float)Math.toRadians(pitch));
      DATA.position(DATA.capacity()-32);
      Observatory.write(DATA,id,true);DATA.flip();
      renderPass(color,atlas,atlas,atlas);
   }

   private static void renderPass(GpuTextureView color,GpuTextureView depth,GpuTextureView source,GpuTextureView atlas){
         var device = RenderSystem.getDevice();
         if (settings == null) {
            settings = device.createBuffer(() -> "Quarry glow settings",
               GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, DATA.capacity());
         }
         var encoder = device.createCommandEncoder();
         encoder.writeToBuffer(settings.slice(), DATA);
         // Do not attach the sampled depth texture as a render target.
         try (var pass = encoder.createRenderPass(() -> "Quarry weapon glow", color, OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.setUniform("GlowSettings", settings);
            pass.bindTexture("HandDepth", depth, RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            pass.bindTexture("Scene",source,RenderSystem.getSamplerCache().get(source==depth?FilterMode.NEAREST:FilterMode.LINEAR));
            pass.bindTexture("Atlas",atlas,RenderSystem.getSamplerCache().get(atlas==depth&&source!=atlas?FilterMode.NEAREST:FilterMode.LINEAR));
            pass.draw(0, 3);
         }
   }

   private static void releaseScene() {
      if (sceneView != null) sceneView.close();
      if (scene != null) scene.close();
      sceneView = null;
      scene = null;
   }

   public static void close() {
      HandPicker.close();
      releaseScene();
      if (settings != null) settings.close();
      settings = null;
   }
}
