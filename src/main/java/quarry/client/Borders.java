package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Границы чанков вокруг игрока. */
@Environment(EnvType.CLIENT)
final class Borders {
   static void init() {
      WorldRenderEvents.AFTER_ENTITIES.register(Borders::render);
   }

   private static void render(WorldRenderContext ctx) {
      if (!Config.get("chunkborders")) {
         return;
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      VertexConsumerProvider consumers = ctx.consumers();
      MatrixStack ps = ctx.matrices();
      if (mc.world == null || mc.player == null || consumers == null || ps == null) {
         return;
      }

      Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
      int range = Config.setting("chunkborders", "range");
      int pcx = mc.player.getBlockX() >> 4;
      int pcz = mc.player.getBlockZ() >> 4;
      double y0 = Math.floor(mc.player.getY() / 16.0) * 16.0 - 32.0;
      double y1 = y0 + 80.0;
      int col = Config.uiAccent();
      float r = (float)(col >> 16 & 0xFF) / 255.0F;
      float g = (float)(col >> 8 & 0xFF) / 255.0F;
      float b = (float)(col & 0xFF) / 255.0F;
      VertexConsumer vc = consumers.getBuffer(RenderLayers.lines());
      ps.push();
      ps.translate(-cam.x, -cam.y, -cam.z);
      for (int cx = pcx - range; cx <= pcx + range + 1; cx++) {
         for (int cz = pcz - range; cz <= pcz + range + 1; cz++) {
            boolean near = (cx == pcx || cx == pcx + 1) && (cz == pcz || cz == pcz + 1);
            Lines.segment(ps, vc, cx * 16.0, y0, cz * 16.0, cx * 16.0, y1, cz * 16.0, r, g, b, near ? 1.0F : 0.4F);
         }
      }

      double x0 = pcx * 16.0;
      double z0 = pcz * 16.0;
      for (double y = y0; y <= y1; y += 16.0) {
         Lines.segment(ps, vc, x0, y, z0, x0 + 16.0, y, z0, r, g, b, 0.9F);
         Lines.segment(ps, vc, x0 + 16.0, y, z0, x0 + 16.0, y, z0 + 16.0, r, g, b, 0.9F);
         Lines.segment(ps, vc, x0 + 16.0, y, z0 + 16.0, x0, y, z0 + 16.0, r, g, b, 0.9F);
         Lines.segment(ps, vc, x0, y, z0 + 16.0, x0, y, z0, r, g, b, 0.9F);
      }

      ps.pop();
   }
}
