package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Превью скина игрока для вкладки Cosmetics: вращается по двум осям, пока зажата ЛКМ. */
@Environment(EnvType.CLIENT)
final class CosmeticsPreview {
   static void draw(DrawContext ctx, int x1, int y1, int x2, int y2, float yawDeg, float pitchDeg) {
      ClientPlayerEntity p = MinecraftClient.getInstance().player;
      if (p == null) {
         return;
      }

      float bodyYaw = p.bodyYaw;
      float headYaw = p.headYaw;
      float lastBody = p.lastBodyYaw;
      float lastHead = p.lastHeadYaw;
      float yaw = p.getYaw();
      float pitch = p.getPitch();
      p.bodyYaw = 180.0F;
      p.lastBodyYaw = 180.0F;
      p.headYaw = 180.0F;
      p.lastHeadYaw = 180.0F;
      p.setYaw(180.0F);
      p.setPitch(0.0F);
      // Allow for the tallest ears and helmet at either tilt extreme.
      float scale = Math.min((y2 - y1) / 2.76F, (x2 - x1) / 1.32F);
      Vector3f translation = new Vector3f(0.0F, 1.21F, 0.0F);
      Quaternionf rot = new Quaternionf().rotateZ((float)Math.PI)
         .rotateX((float)Math.toRadians(pitchDeg)).rotateY((float)Math.toRadians(yawDeg));
      try {
         var renderer = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(p);
         var state = renderer.getAndUpdateRenderState(p, 1.0F);
         ctx.addEntity(state, scale, translation, rot, null, x1, y1, x2, y2);
      } finally {
         p.bodyYaw = bodyYaw;
         p.headYaw = headYaw;
         p.lastBodyYaw = lastBody;
         p.lastHeadYaw = lastHead;
         p.setYaw(yaw);
         p.setPitch(pitch);
      }
   }
}
