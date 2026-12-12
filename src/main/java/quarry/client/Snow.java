package quarry.client;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Snow {
   private static final int MAX = 220;
   private static final float[] X = new float[220];
   private static final float[] Y = new float[220];
   private static final float[] S = new float[220];
   private static final float[] Z = new float[220];
   private static final float[] D = new float[220];
   private static boolean init = false;
   private static long last = System.nanoTime();

   public static void render(DrawContext ctx, int w, int h, int count) {
      if (!init) {
         Random r = new Random(7L);

         for (int i = 0; i < 220; i++) {
            X[i] = r.nextFloat();
            Y[i] = r.nextFloat();
            S[i] = r.nextFloat();
            Z[i] = r.nextFloat();
            D[i] = r.nextFloat() * 6.28F;
         }

         init = true;
      }

      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - last) / 1.0E9F);
      last = now;
      double t = (double)System.currentTimeMillis() / 1000.0;
      int n = Math.max(0, Math.min(220, count));

      for (int i = 0; i < n; i++) {
         Y[i] = Y[i] + dt * (0.05F + S[i] * 0.09F);
         X[i] = X[i] + (float)Math.sin(t * 0.9 + (double)D[i]) * dt * 0.018F;
         if (Y[i] > 1.02F) {
            Y[i] = -0.02F;
            X[i] = (float)Math.random();
         }

         if (X[i] < 0.0F) {
            X[i]++;
         }

         if (X[i] > 1.0F) {
            X[i]--;
         }

         int size = 1 + (int)(Z[i] * 2.6F);
         int a = 110 + (int)(Z[i] * 120.0F);
         int px = (int)(X[i] * (float)w);
         int py = (int)(Y[i] * (float)h);
         Ui.fill(ctx, px, py, px + size, py + size, a << 24 | 16777215);
      }
   }
}
