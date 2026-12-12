package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Smooth {
   public float v;
   private long t = 0L;

   public Smooth() {
   }

   public Smooth(float start) {
      this.v = start;
   }

   public float to(float target, float speed) {
      long n = System.nanoTime();
      float dt = this.t == 0L ? 0.016666668F : Math.min(0.1F, (float)(n - this.t) / 1.0E9F);
      this.t = n;
      this.v = this.v + (target - this.v) * (1.0F - (float)Math.exp((double)(-speed * dt)));
      if (Math.abs(target - this.v) < 0.003F) {
         this.v = target;
      }

      return this.v;
   }

   public void snap(float x) {
      this.v = x;
      this.t = 0L;
   }
}
