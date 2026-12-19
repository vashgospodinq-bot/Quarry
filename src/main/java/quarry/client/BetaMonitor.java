package quarry.client;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;

final class BetaMonitor {
   static final int[] fps=new int[120];
   static int count, cursor, current, average, minimum, ping=-1;
   static long used, maximum, next;
   static void tick(MinecraftClient mc) {
      long time=System.nanoTime();
      if (time<next) return;
      next=time+500_000_000L;
      Runtime runtime=Runtime.getRuntime();
      used=(runtime.totalMemory()-runtime.freeMemory())>>20;
      maximum=runtime.maxMemory()>>20;
      ping=mc.player==null || mc.isInSingleplayer() ? -1 : Info.ping(mc);
      current=mc.getCurrentFps();
      if (current<=0) return;
      fps[cursor]=current;
      cursor=(cursor+1)%fps.length;
      count=Math.min(count+1,fps.length);
      minimum=Integer.MAX_VALUE;
      int sum=0;
      for (int i=0;i<count;i++) {
         minimum=Math.min(minimum,fps[i]);
         sum+=fps[i];
      }
      average=sum/count;
   }
   static String latency() { return ping<0 ? "Local / offline" : ping+" ms"; }
   static String heap() { return used+" / "+maximum+" MiB"; }
   static String report(String description) {
      return String.format(Locale.ROOT,
         "Quarry %s Beta / Minecraft 1.21.11 / Fabric%n%s / Java %s%nSafe mode: %s%nFPS: %d (avg %d, min %d) / Heap: %s / Ping: %s%nProblem: %s%nSteps to reproduce: %nExpected: %nActual: %n",
         Config.VERSION,System.getProperty("os.name"),Runtime.version().feature(),BetaSystem.safe,
         current,average,minimum,heap(),latency(),description);
   }
}
