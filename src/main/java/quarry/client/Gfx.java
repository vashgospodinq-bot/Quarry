package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/**
 * Примитивы свечения для мира. Все координаты относительно камеры.
 * Слой аддитивный (RenderLayer.getLightning), поэтому порядок отрисовки не важен.
 */
@Environment(EnvType.CLIENT)
final class Gfx {
   private static VertexConsumer vc;
   private static Matrix4f m;
   static Matrix4f swapMatrix(Matrix4f next){Matrix4f old=m;m=next;return old;}
   /** Оси камеры: вправо, вверх, вперёд. */
   // Like the camera axes these scratch arrays belong to the render thread.
   private static final double[] gx=new double[9],gy=new double[9],gz=new double[9];
   static double rx, ry, rz, ux, uy, uz, fx, fy, fz;

   static void begin(VertexConsumer consumer, Matrix4f matrix, double yawDeg, double pitchDeg) {
      vc = consumer;
      m = matrix;
      double yaw = Math.toRadians(yawDeg);
      double pitch = Math.toRadians(pitchDeg);
      fx = -Math.sin(yaw) * Math.cos(pitch);
      fy = -Math.sin(pitch);
      fz = Math.cos(yaw) * Math.cos(pitch);
      rx = -Math.cos(yaw);
      ry = 0.0;
      rz = -Math.sin(yaw);
      ux = -rz * fy;
      uy = rz * fx - rx * fz;
      uz = rx * fy;
   }

   /** Всё рисуется чёрным (нужен обычный, не аддитивный слой). */
   static float decoration=1;
   static boolean dark = false;

   static void layer(VertexConsumer consumer) {
      vc = consumer;
   }

   private static void vtx(double x, double y, double z, int rgb, float a) {
      if (dark) {
         rgb = 0;
      }

      int al = Math.max(0, Math.min(255, Math.round(a * 255.0F * decoration)));
      vc.vertex(m, (float)x, (float)y, (float)z).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, al);
   }

   /** Двусторонний квад. */
   static void snowFace(
         double x0, double y0, double z0, int c0, float a0,
         double x1, double y1, double z1, int c1, float a1,
         double x2, double y2, double z2, int c2, float a2,
         double x3, double y3, double z3, int c3, float a3) {
      vtx(x0, y0, z0, c0, a0);
      vtx(x1, y1, z1, c1, a1);
      vtx(x2, y2, z2, c2, a2);
      vtx(x3, y3, z3, c3, a3);
      // Keep the same 0–2 diagonal on both sides of a non-planar snow cell.
      vtx(x0, y0, z0, c0, a0);
      vtx(x3, y3, z3, c3, a3);
      vtx(x2, y2, z2, c2, a2);
      vtx(x1, y1, z1, c1, a1);
   }

   // debugQuads is already two-sided. Reversed copies blend twice.
   static boolean targetPass;
   static void quad(
         double x0, double y0, double z0, int c0, float a0,
         double x1, double y1, double z1, int c1, float a1,
         double x2, double y2, double z2, int c2, float a2,
         double x3, double y3, double z3, int c3, float a3) {
      vtx(x0, y0, z0, c0, a0);
      vtx(x1, y1, z1, c1, a1);
      vtx(x2, y2, z2, c2, a2);
      vtx(x3, y3, z3, c3, a3);
      if(targetPass)return;
      vtx(x3, y3, z3, c3, a3);
      vtx(x2, y2, z2, c2, a2);
      vtx(x1, y1, z1, c1, a1);
      vtx(x0, y0, z0, c0, a0);
   }

   /** Мягкая светящаяся точка, всегда лицом к камере. */
   static void glow(double x, double y, double z, double rad, int rgb, float a) {
      if (a < 0.004F || rad <= 0.0) {
         return;
      }

      if(targetPass){
         double ax=x+rx*rad,ay=y+ry*rad,az=z+rz*rad;
         for(int i=1;i<=24;i++){
            double angle=i*Math.PI/12,c=rad*Math.cos(angle),s=rad*Math.sin(angle);
            double bx=x+rx*c+ux*s,by=y+ry*c+uy*s,bz=z+rz*c+uz*s;
            quad(x,y,z,rgb,a,ax,ay,az,rgb,0,bx,by,bz,rgb,0,x,y,z,rgb,a);
            ax=bx;ay=by;az=bz;
         }
         return;
      }
      double[] px=gx,py=gy,pz=gz;

      for (int k = 0; k <= 8; k++) {
         double ang = k * Math.PI / 4.0;
         double c = Math.cos(ang) * rad;
         double s = Math.sin(ang) * rad;
         px[k] = x + rx * c + ux * s;
         py[k] = y + ry * c + uy * s;
         pz[k] = z + rz * c + uz * s;
      }

      for (int i = 0; i < 8; i += 2) {
         quad(x, y, z, rgb, a, px[i], py[i], pz[i], rgb, 0.0F, px[i + 1], py[i + 1], pz[i + 1], rgb, 0.0F,
               px[i + 2], py[i + 2], pz[i + 2], rgb, 0.0F);
      }
   }

   /** Светящийся отрезок: яркая середина, мягкие края, повёрнут к камере. */
   static void line(double x0, double y0, double z0, double x1, double y1, double z1,
         double w0, double w1, int rgb, float a0, float a1) {
      double dx = x1 - x0;
      double dy = y1 - y0;
      double dz = z1 - z0;
      double mx = (x0 + x1) / 2.0;
      double my = (y0 + y1) / 2.0;
      double mz = (z0 + z1) / 2.0;
      double sx = dy * mz - dz * my;
      double sy = dz * mx - dx * mz;
      double sz = dx * my - dy * mx;
      double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (len < 1.0E-7) {
         return;
      }

      sx /= len;
      sy /= len;
      sz /= len;
      quad(x0, y0, z0, rgb, a0, x0 + sx * w0, y0 + sy * w0, z0 + sz * w0, rgb, 0.0F,
            x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, rgb, 0.0F, x1, y1, z1, rgb, a1);
      quad(x0, y0, z0, rgb, a0, x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, rgb, 0.0F,
            x1 - sx * w1, y1 - sy * w1, z1 - sz * w1, rgb, 0.0F, x1, y1, z1, rgb, a1);
   }

   /** Горизонтальное светящееся кольцо. */
   static void ring(double x, double y, double z, double rad, double half, int rgb, float a) {
      int n = 48;

      for (int k = 0; k < n; k++) {
         double a0 = Math.PI * 2.0 * k / n;
         double a1 = Math.PI * 2.0 * (k + 1) / n;
         double c0 = Math.cos(a0);
         double s0 = Math.sin(a0);
         double c1 = Math.cos(a1);
         double s1 = Math.sin(a1);
         double ri = rad - half;
         double ro = rad + half;
         quad(x + c0 * ri, y, z + s0 * ri, rgb, 0.0F, x + c0 * rad, y, z + s0 * rad, rgb, a,
               x + c1 * rad, y, z + s1 * rad, rgb, a, x + c1 * ri, y, z + s1 * ri, rgb, 0.0F);
         quad(x + c0 * rad, y, z + s0 * rad, rgb, a, x + c0 * ro, y, z + s0 * ro, rgb, 0.0F,
               x + c1 * ro, y, z + s1 * ro, rgb, 0.0F, x + c1 * rad, y, z + s1 * rad, rgb, a);
      }
   }

   /** Плоский луч на земле (для печатей и трещин). */
   static void flat(double x0, double z0, double x1, double z1, double y, double half, int rgb, float a) {
      double dx = x1 - x0;
      double dz = z1 - z0;
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 1.0E-6) {
         return;
      }

      double sx = -dz / len * half;
      double sz = dx / len * half;
      quad(x0, y, z0, rgb, a, x0 + sx, y, z0 + sz, rgb, 0.0F, x1 + sx, y, z1 + sz, rgb, 0.0F, x1, y, z1, rgb, a);
      quad(x0, y, z0, rgb, a, x0 - sx, y, z0 - sz, rgb, 0.0F, x1 - sx, y, z1 - sz, rgb, 0.0F, x1, y, z1, rgb, a);
   }

   static double rnd(int i, int k) {
      double s = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
      return s - Math.floor(s);
   }

   /** Цвет по настройке: Theme, Rainbow, White, Red, Gold, Cyan. u: позиция в градиенте 0..1. */
   static int color(String feature, double u) {
      return palette(Config.setting(feature,"color"),u,Config.accent(),Config.accent2());
   }

   static int palette(int color,double u,int first,int second){
      switch (color) {
         case 1:
            return Fx.hsv((float)(u + System.currentTimeMillis() % 6000L / 6000.0), 0.65F, 1.0F);
         case 6:
            return 0xFF000000;
         case 2:
            return 0xFFFFFFFF;
         case 3:
            return 0xFFFF3B4E;
         case 4:
            return Ui.lerp(0xFFFF9A1F, 0xFFFFE27A, (float)u);
         case 5:
            return Ui.lerp(0xFF2FD8FF, 0xFF8FFFF0, (float)u);
         default:
            return Ui.lerp(first,second,(float)u);
      }
   }
}
