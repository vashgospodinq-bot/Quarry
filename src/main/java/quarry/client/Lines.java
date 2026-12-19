package quarry.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;

final class Lines {
   static void box(MatrixStack ps, VertexConsumer vc, Box b, float r, float g, float bl, float a) {
      double[] x = {b.minX, b.maxX};
      double[] y = {b.minY, b.maxY};
      double[] z = {b.minZ, b.maxZ};
      MatrixStack.Entry e = ps.peek();
      for (int i = 0; i < 2; i++) {
         for (int j = 0; j < 2; j++) {
            line(e, vc, x[0], y[i], z[j], x[1], y[i], z[j], r, g, bl, a);
            line(e, vc, x[i], y[0], z[j], x[i], y[1], z[j], r, g, bl, a);
            line(e, vc, x[i], y[j], z[0], x[i], y[j], z[1], r, g, bl, a);
         }
      }
   }

   static void segment(MatrixStack ps, VertexConsumer vc, double x1, double y1, double z1, double x2, double y2, double z2,
         float r, float g, float b, float a) {
      line(ps.peek(), vc, x1, y1, z1, x2, y2, z2, r, g, b, a);
   }

   private static void line(MatrixStack.Entry e, VertexConsumer vc, double x1, double y1, double z1,
         double x2, double y2, double z2, float r, float g, float b, float a) {
      float dx = (float)(x2 - x1), dy = (float)(y2 - y1), dz = (float)(z2 - z1);
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len <= 0.0F) {
         return;
      }
      vc.vertex(e, (float)x1, (float)y1, (float)z1).color(r, g, b, a).normal(e, dx / len, dy / len, dz / len).lineWidth(2.0F);
      vc.vertex(e, (float)x2, (float)y2, (float)z2).color(r, g, b, a).normal(e, dx / len, dy / len, dz / len).lineWidth(2.0F);
   }
}
