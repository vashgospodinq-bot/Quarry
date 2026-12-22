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
   private static final RenderPipeline PIPELINE = RenderPipeline.builder()
      .withLocation(Identifier.of("quarry_client", "pipeline/weapon_glow"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withSampler("HandDepth").withSampler("Scene").withUniform("GlowSettings", UniformType.UNIFORM_BUFFER)
      .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false)
      .withCull(false).withBlend(BlendFunction.TRANSLUCENT).build();
   private static final ByteBuffer DATA = ByteBuffer.allocateDirect(96).order(ByteOrder.nativeOrder());
   private static GpuBuffer settings;
   private static GpuTexture scene;
   private static GpuTextureView sceneView;
   private static boolean captured;
   private static boolean hand;
   private static boolean visible,enchanted;
   private static long impactAt;
   static void impact(){if(Config.get("impactlens"))impactAt=System.nanoTime();}
   private static boolean grade(){
      return SystemCore.on("saturation")||SystemCore.on("bloom")||SystemCore.on("full_bright")||Config.get("liquidworld") || Config.get("saturation") && Config.setting("saturation","amount")!=100 ||
         Atmosphere.light!=0 || impactAt!=0 && System.nanoTime()-impactAt<530_000_000L;
   }
   private static boolean failed;

   private WeaponGlow() {}

   public static void beginFrame() {
      visible = enchanted = false;
      captured = hand = false;

      if (failed && !Config.get("saturation") && !Config.get("prismforge") && !Config.get("weaponglow") && !Config.get("galaxyhand")
         && !Config.get("liquidglass") && !Config.get("crystalweapons")) failed = false;
   }

   public static void worldFilters(){
      MinecraftClient mc=MinecraftClient.getInstance();
      if(!PostFX.active(mc,DATA)){
         if(!Config.get("liquidglass")&&!grade()&&!Config.get("dissolve"))releaseScene();
         return;
      }
      if(failed||mc.getFramebuffer().getDepthAttachmentView()==null)return;
      capture(true);
   }
   public static void captureBackground(){capture(false);}
   private static void capture(boolean post) {
      boolean grade=grade();
      if (failed || (!post && !grade && !Config.get("liquidglass")&&!Armory.dissolving())) return;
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
            DATA.putFloat(0).putFloat(0).putFloat(0).putFloat(0).flip();
            submit(mc.getFramebuffer().getColorAttachmentView(),mc.getFramebuffer().getDepthAttachmentView(),true);
            return;
         }
         captured=Config.get("liquidglass");
         if(grade){
            DATA.clear();
            int lamp=Atmosphere.light;
            DATA.putFloat((lamp>>16&255)/255F).putFloat((lamp>>8&255)/255F).putFloat((lamp&255)/255F).putFloat(0);
            DATA.putFloat(Config.get("liquidworld")?Config.setting("liquidworld","power")*.01F:0).putFloat((System.nanoTime()%62831853072L)*1e-9F).putFloat(0).putFloat(0);
            DATA.putFloat(-1F).putFloat(SystemCore.on("saturation")?(float)SystemCore.num("saturation.saturation"):Config.get("saturation")?Config.setting("saturation","amount")*.01F:1F);
            DATA.putFloat(impactAt==0?1F:Math.clamp((System.nanoTime()-impactAt)/530000000F,0F,1F)).putFloat(0);
            DATA.putFloat(SystemCore.on("full_bright")?(float)SystemCore.num("full_bright.gamma"):0)
                .putFloat(SystemCore.on("bloom")?(float)SystemCore.num("bloom.intensity"):0)
                .putFloat((float)SystemCore.num("bloom.threshold")).putFloat(0);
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
      visible |= s.isIn(ItemTags.SWORDS) || s.isIn(ItemTags.AXES) || s.isIn(ItemTags.PICKAXES)
         || s.isIn(ItemTags.SHOVELS) || s.isIn(ItemTags.HOES) || s.isIn(ItemTags.SPEARS)
         || s.isOf(Items.MACE) || s.isOf(Items.TRIDENT) || s.isOf(Items.BOW) || s.isOf(Items.CROSSBOW);
   }

   public static void draw() {
      HandPicker.sample(hand);
      if (!hand || failed) return;
      boolean outline = SystemCore.on("hand_glow")||visible && Config.get("weaponglow");
      int mode = Config.get("portalhands")? 19 : enchanted ? 20 : Config.get("prismforge") ? 4+Config.setting("prismforge","style") : visible && Config.get("crystalweapons") ? 2 : captured ? 3 : Config.get("galaxyhand") ? 1 : 0;
      int extra=Armory.flags(visible);
      if (mode == 0 && !outline && extra==0) return;
      String feature = mode==19?"portalhands":mode==20?"glintfx":mode >= 4 ? "prismforge" : mode == 2 ? "crystalweapons" : mode == 3 ? "liquidglass" : "galaxyhand";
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
      if(SystemCore.on("hand_glow")){
         rgb=Ui.lerp(SystemCore.ink("hand_glow.color"),-1,.17F+.16F*(float)Math.sin(System.nanoTime()*4e-9*SystemCore.num("hand_glow.gradient_speed")));
      }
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
      DATA.putFloat(mode).putFloat(time).putFloat(Config.setting(feature,"strength")/100F).putFloat(style == 5 ? 1F : 0F);
      DATA.putFloat((palette >> 16 & 255)/255F).putFloat((palette >> 8 & 255)/255F)
         .putFloat((palette & 255)/255F).putFloat(1F);
      Armory.write(DATA,extra);
      DATA.flip();
      submit(color,depth,captured||(extra&16)!=0);
   }

   private static void submit(GpuTextureView color,GpuTextureView depth,boolean useScene){
      try {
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
            pass.bindTexture("Scene", useScene ? sceneView : depth,
               RenderSystem.getSamplerCache().get(useScene ? FilterMode.LINEAR : FilterMode.NEAREST));
            pass.draw(0, 3);
         }
      } catch (RuntimeException e) {
         failed = true;
         LoggerFactory.getLogger("Quarry").warn("Weapon Glow disabled until toggled", e);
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
