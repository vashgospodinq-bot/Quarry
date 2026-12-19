package quarry.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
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
      .withSampler("HandDepth").withUniform("GlowSettings", UniformType.UNIFORM_BUFFER)
      .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false)
      .withCull(false).withBlend(BlendFunction.TRANSLUCENT).build();
   private static final ByteBuffer DATA = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder());
   private static GpuBuffer settings;
   private static boolean visible;
   private static boolean failed;

   private WeaponGlow() {}

   public static void beginFrame() {
      visible = false;
      if (failed && !Config.get("weaponglow")) failed = false;
   }

   public static void track(ItemStack s) {
      if (s.isEmpty() || !Config.get("weaponglow")) return;
      visible |= s.isIn(ItemTags.SWORDS) || s.isIn(ItemTags.AXES) || s.isIn(ItemTags.PICKAXES)
         || s.isIn(ItemTags.SHOVELS) || s.isIn(ItemTags.HOES) || s.isIn(ItemTags.SPEARS)
         || s.isOf(Items.MACE) || s.isOf(Items.TRIDENT) || s.isOf(Items.BOW) || s.isOf(Items.CROSSBOW);
   }

   public static void draw() {
      if (!visible || failed) return;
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
         default -> 0xFF9AF4;
      };
      DATA.clear();
      DATA.putFloat((rgb >> 16 & 255) / 255F).putFloat((rgb >> 8 & 255) / 255F)
         .putFloat((rgb & 255) / 255F).putFloat(Config.setting("weaponglow", "tint") / 100F);
      DATA.putFloat(Config.setting("weaponglow", "width"))
         .putFloat(Config.setting("weaponglow", "bloom") / 100F)
         .putFloat(style == 2 ? 1F + wave * 0.18F : 1F).putFloat(0F).flip();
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
            pass.draw(0, 3);
         }
      } catch (RuntimeException e) {
         failed = true;
         LoggerFactory.getLogger("Quarry").warn("Weapon Glow disabled until toggled", e);
      }
   }

   public static void close() {
      if (settings != null) settings.close();
      settings = null;
   }
}
