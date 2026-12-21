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

   private static final int[][] LIGHTS={
      {0xff526b,0xffd277,0x66efae,0xfff2bf},
      {0x8bcbff,0xe5ffff,0xae96ff,0x66ecff},
      {0xff83bf,0xffefd9,0xf25068,0xdbaaff}
   };
   static int light(int i){
      return LIGHTS[Config.setting("christmas","lights")][i&3];
   }
   private static void garland(DrawContext g,int w,double t){
      int span=Math.max(90,w/Math.max(1,w/132));
      int lastY=0;
      for(int x=0;x<w;x+=2){
         double u=(x%span)/(double)span;
         int y=(int)(1+36*u*(1-u)+Math.sin(t*.85+x*.024));
         Ui.fill(g,x,Math.min(y,lastY),x+2,Math.max(y,lastY)+2,0xff214942);
         lastY=y;
         if(x%16!=8)continue;
         int i=x/16,col=light(i);
         double pulse=.5+.5*Math.cos(t*2.2-i*.82);
         int a=(int)(30+48*pulse);
         int by=y+(i%5==2?9:4);
         Ui.fill(g,x,y+1,x+1,by,0xffba9362);
         Ui.rrect(g,x-7,by-6,15,15,7,(a/3<<24)|col);
         Ui.rrect(g,x-4,by-3,9,9,4,(a<<24)|col);
         if(i%5==2){
            Ui.rrect(g,x-3,by-2,7,7,3,0xff000000|col);
            Ui.fill(g,x-3,by+1,x+4,by+2,0x98fff5ce);
            Ui.fill(g,x-1,by-1,x+1,by,0xeeffffff);
         }else{
            Ui.rrect(g,x-1,by-1,3,5,1,0xff000000|col);
            Ui.fill(g,x,by,x+1,by+2,0xeaffffff);
         }
      }
   }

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
      if(Config.setting("christmas","garland")==1)garland(ctx,w,t);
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
         if(size==3){
            int ice=((int)(a*(.72+.25*Math.sin(t*2+D[i])))<<24)|0xdaf5ff;
            Ui.fill(ctx,px-2,py,px+3,py+1,ice);
            Ui.fill(ctx,px,py-2,px+1,py+3,ice);
            Ui.rrect(ctx,px-3,py-3,7,7,3,0x22b9ddff);
         }else Ui.fill(ctx,px,py,px+size,py+size,a<<24|0xf0f7ff);
      }
   }
}
