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

/** Full block outline with shader patterns, visible through walls. */
public final class BlockAura {
   private static final Identifier SHADER = Identifier.of("quarry_client", "core/block_aura");
   private static final RenderPipeline PIPELINE = RenderPipeline.builder()
      .withLocation(Identifier.of("quarry_client", "pipeline/block_aura"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withUniform("AuraData", UniformType.UNIFORM_BUFFER)
      .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false)
      .withCull(false).withBlend(BlendFunction.TRANSLUCENT).build();
   private static final ByteBuffer DATA = ByteBuffer.allocateDirect(144).order(ByteOrder.nativeOrder());
   private static GpuBuffer buffer;
   private static boolean failed;

   private BlockAura() {}

   public static void render() {
      boolean on = Config.get("blockoutline") || SystemCore.on("blockoutline");
      if (!on) { failed = false; return; }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (failed || mc.world == null || mc.options.hudHidden
         || !(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
      var pos = hit.getBlockPos();
      var shape = mc.world.getBlockState(pos).getOutlineShape(mc.world, pos);
      var target = mc.getFramebuffer();
      var color = target.getColorAttachmentView();
      var source = target.getColorAttachment();
      if (shape.isEmpty() || color == null || source == null) return;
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
      DATA.clear();
      inverse.get(0, DATA);
      DATA.position(64);
      DATA.putFloat((float)(box.minX - cam.x)).putFloat((float)(box.minY - cam.y)).putFloat((float)(box.minZ - cam.z))
         .putFloat((System.nanoTime() % 600_000_000_000L) * 1e-9F);
      DATA.putFloat((float)(box.maxX - cam.x)).putFloat((float)(box.maxY - cam.y)).putFloat((float)(box.maxZ - cam.z))
         .putFloat(Config.setting("blockoutline", "pattern"));
      put(Config.accent(), Config.setting("blockoutline", "color") == 1 ? 1F : 0F);
      put(Config.accent2(), Config.setting("blockoutline", "fill"));
      DATA.putFloat(source.getWidth(0)).putFloat(source.getHeight(0)).putFloat(pixel).putFloat(0F);
      DATA.flip();
      try {
         var device = RenderSystem.getDevice();
         if (buffer == null) buffer = device.createBuffer(() -> "Quarry block aura",
            GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, DATA.capacity());
         var encoder = device.createCommandEncoder();
         encoder.writeToBuffer(buffer.slice(), DATA);
         try (var pass = encoder.createRenderPass(() -> "Quarry block aura", color, OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.enableScissor(sx, sy, sw, sh);
            pass.setUniform("AuraData", buffer);
            pass.draw(0, 3);
         }
      } catch (RuntimeException e) {
         failed = true;
         LoggerFactory.getLogger("Quarry").warn("Block outline disabled until toggled", e);
      }
   }

   private static void put(int rgb, float w) {
      DATA.putFloat((rgb >> 16 & 255) / 255F).putFloat((rgb >> 8 & 255) / 255F).putFloat((rgb & 255) / 255F).putFloat(w);
   }
}
