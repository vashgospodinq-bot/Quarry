package quarry.client;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Media {
   private static final String SCRIPT = "WwBDAG8AbgBzAG8AbABlAF0AOgA6AE8AdQB0AHAAdQB0AEUAbgBjAG8AZABpAG4AZwAgAD0AIABbAFMAeQBzAHQAZQBtAC4AVABlAHgAdAAuAEUAbgBjAG8AZABpAG4AZwBdADoAOgBVAFQARgA4AAoAQQBkAGQALQBUAHkAcABlACAALQBBAHMAcwBlAG0AYgBsAHkATgBhAG0AZQAgAFMAeQBzAHQAZQBtAC4AUgB1AG4AdABpAG0AZQAuAFcAaQBuAGQAbwB3AHMAUgB1AG4AdABpAG0AZQAKACQAYQBzAFQAYQBzAGsAIAA9ACAAKABbAFMAeQBzAHQAZQBtAC4AVwBpAG4AZABvAHcAcwBSAHUAbgB0AGkAbQBlAFMAeQBzAHQAZQBtAEUAeAB0AGUAbgBzAGkAbwBuAHMAXQAuAEcAZQB0AE0AZQB0AGgAbwBkAHMAKAApACAAfAAgAD8AIAB7ACAAJABfAC4ATgBhAG0AZQAgAC0AZQBxACAAJwBBAHMAVABhAHMAawAnACAALQBhAG4AZAAgACQAXwAuAEcAZQB0AFAAYQByAGEAbQBlAHQAZQByAHMAKAApAC4AQwBvAHUAbgB0ACAALQBlAHEAIAAxACAALQBhAG4AZAAgACQAXwAuAEcAZQB0AFAAYQByAGEAbQBlAHQAZQByAHMAKAApAFsAMABdAC4AUABhAHIAYQBtAGUAdABlAHIAVAB5AHAAZQAuAE4AYQBtAGUAIAAtAGUAcQAgACcASQBBAHMAeQBuAGMATwBwAGUAcgBhAHQAaQBvAG4AYAAxACcAIAB9ACkAWwAwAF0ACgBmAHUAbgBjAHQAaQBvAG4AIABBAHcAYQBpAHQAKAAkAG8AcAAsACAAJAB0ACkAIAB7ACAAJABtACAAPQAgACQAYQBzAFQAYQBzAGsALgBNAGEAawBlAEcAZQBuAGUAcgBpAGMATQBlAHQAaABvAGQAKAAkAHQAKQA7ACAAJAB0AGEAcwBrACAAPQAgACQAbQAuAEkAbgB2AG8AawBlACgAJABuAHUAbABsACwAIABAACgAJABvAHAAKQApADsAIAAkAHQAYQBzAGsALgBXAGEAaQB0ACgALQAxACkAIAB8ACAATwB1AHQALQBOAHUAbABsADsAIAAkAHQAYQBzAGsALgBSAGUAcwB1AGwAdAAgAH0ACgBbAHYAbwBpAGQAXQBbAFcAaQBuAGQAbwB3AHMALgBNAGUAZABpAGEALgBDAG8AbgB0AHIAbwBsAC4ARwBsAG8AYgBhAGwAUwB5AHMAdABlAG0ATQBlAGQAaQBhAFQAcgBhAG4AcwBwAG8AcgB0AEMAbwBuAHQAcgBvAGwAcwBTAGUAcwBzAGkAbwBuAE0AYQBuAGEAZwBlAHIALABXAGkAbgBkAG8AdwBzAC4ATQBlAGQAaQBhAC4AQwBvAG4AdAByAG8AbAAsAEMAbwBuAHQAZQBuAHQAVAB5AHAAZQA9AFcAaQBuAGQAbwB3AHMAUgB1AG4AdABpAG0AZQBdAAoAJABtAGcAcgAgAD0AIABBAHcAYQBpAHQAIAAoAFsAVwBpAG4AZABvAHcAcwAuAE0AZQBkAGkAYQAuAEMAbwBuAHQAcgBvAGwALgBHAGwAbwBiAGEAbABTAHkAcwB0AGUAbQBNAGUAZABpAGEAVAByAGEAbgBzAHAAbwByAHQAQwBvAG4AdAByAG8AbABzAFMAZQBzAHMAaQBvAG4ATQBhAG4AYQBnAGUAcgBdADoAOgBSAGUAcQB1AGUAcwB0AEEAcwB5AG4AYwAoACkAKQAgACgAWwBXAGkAbgBkAG8AdwBzAC4ATQBlAGQAaQBhAC4AQwBvAG4AdAByAG8AbAAuAEcAbABvAGIAYQBsAFMAeQBzAHQAZQBtAE0AZQBkAGkAYQBUAHIAYQBuAHMAcABvAHIAdABDAG8AbgB0AHIAbwBsAHMAUwBlAHMAcwBpAG8AbgBNAGEAbgBhAGcAZQByAF0AKQAKAHcAaABpAGwAZQAgACgAJAB0AHIAdQBlACkAIAB7AAoAIAAgAHQAcgB5ACAAewAKACAAIAAgACAAJABzACAAPQAgACQAbQBnAHIALgBHAGUAdABDAHUAcgByAGUAbgB0AFMAZQBzAHMAaQBvAG4AKAApAAoAIAAgACAAIABpAGYAIAAoACQAcwApACAAewAKACAAIAAgACAAIAAgACQAcAAgAD0AIABBAHcAYQBpAHQAIAAoACQAcwAuAFQAcgB5AEcAZQB0AE0AZQBkAGkAYQBQAHIAbwBwAGUAcgB0AGkAZQBzAEEAcwB5AG4AYwAoACkAKQAgACgAWwBXAGkAbgBkAG8AdwBzAC4ATQBlAGQAaQBhAC4AQwBvAG4AdAByAG8AbAAuAEcAbABvAGIAYQBsAFMAeQBzAHQAZQBtAE0AZQBkAGkAYQBUAHIAYQBuAHMAcABvAHIAdABDAG8AbgB0AHIAbwBsAHMAUwBlAHMAcwBpAG8AbgBNAGUAZABpAGEAUAByAG8AcABlAHIAdABpAGUAcwBdACkACgAgACAAIAAgACAAIAAkAGkAIAA9ACAAJABzAC4ARwBlAHQAUABsAGEAeQBiAGEAYwBrAEkAbgBmAG8AKAApADsAIAAkAHQAIAA9ACAAJABzAC4ARwBlAHQAVABpAG0AZQBsAGkAbgBlAFAAcgBvAHAAZQByAHQAaQBlAHMAKAApAAoAIAAgACAAIAAgACAAWwBDAG8AbgBzAG8AbABlAF0AOgA6AFcAcgBpAHQAZQBMAGkAbgBlACgAKAAkAHAALgBUAGkAdABsAGUAIAAtAHIAZQBwAGwAYQBjAGUAIAAnAFwAfAAnACwAJwAgACcAKQAgACsAIAAnAHwAJwAgACsAIAAoACQAcAAuAEEAcgB0AGkAcwB0ACAALQByAGUAcABsAGEAYwBlACAAJwBcAHwAJwAsACcAIAAnACkAIAArACAAJwB8ACcAIAArACAAJABpAC4AUABsAGEAeQBiAGEAYwBrAFMAdABhAHQAdQBzACAAKwAgACcAfAAnACAAKwAgAFsAaQBuAHQAXQAkAHQALgBQAG8AcwBpAHQAaQBvAG4ALgBUAG8AdABhAGwAUwBlAGMAbwBuAGQAcwAgACsAIAAnAHwAJwAgACsAIABbAGkAbgB0AF0AJAB0AC4ARQBuAGQAVABpAG0AZQAuAFQAbwB0AGEAbABTAGUAYwBvAG4AZABzACkACgAgACAAIAAgAH0AIABlAGwAcwBlACAAewAgAFsAQwBvAG4AcwBvAGwAZQBdADoAOgBXAHIAaQB0AGUATABpAG4AZQAoACcAfAB8AE4AbwBuAGUAfAAwAHwAMAAnACkAIAB9AAoAIAAgAH0AIABjAGEAdABjAGgAIAB7ACAAWwBDAG8AbgBzAG8AbABlAF0AOgA6AFcAcgBpAHQAZQBMAGkAbgBlACgAJwB8AHwATgBvAG4AZQB8ADAAfAAwACcAKQAgAH0ACgAgACAAUwB0AGEAcgB0AC0AUwBsAGUAZQBwACAALQBTAGUAYwBvAG4AZABzACAAMgAKAH0ACgA=";
   private static volatile String title = "";
   private static volatile String artist = "";
   private static volatile boolean playing = false;
   private static volatile int pos = 0;
   private static volatile int dur = 0;
   private static volatile long stamp = 0L;
   private static boolean started = false;

   public static void tick(MinecraftClient mc) {
      if (!started && Config.get("hud_media")) {
         if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            started = true;
            Thread t = new Thread(
               () -> {
                  try {
                     Process p = new ProcessBuilder(
                           "powershell.exe",
                           "-NoProfile",
                           "-NonInteractive",
                           "-WindowStyle",
                           "Hidden",
                           "-ExecutionPolicy",
                           "Bypass",
                           "-EncodedCommand",
                           "WwBDAG8AbgBzAG8AbABlAF0AOgA6AE8AdQB0AHAAdQB0AEUAbgBjAG8AZABpAG4AZwAgAD0AIABbAFMAeQBzAHQAZQBtAC4AVABlAHgAdAAuAEUAbgBjAG8AZABpAG4AZwBdADoAOgBVAFQARgA4AAoAQQBkAGQALQBUAHkAcABlACAALQBBAHMAcwBlAG0AYgBsAHkATgBhAG0AZQAgAFMAeQBzAHQAZQBtAC4AUgB1AG4AdABpAG0AZQAuAFcAaQBuAGQAbwB3AHMAUgB1AG4AdABpAG0AZQAKACQAYQBzAFQAYQBzAGsAIAA9ACAAKABbAFMAeQBzAHQAZQBtAC4AVwBpAG4AZABvAHcAcwBSAHUAbgB0AGkAbQBlAFMAeQBzAHQAZQBtAEUAeAB0AGUAbgBzAGkAbwBuAHMAXQAuAEcAZQB0AE0AZQB0AGgAbwBkAHMAKAApACAAfAAgAD8AIAB7ACAAJABfAC4ATgBhAG0AZQAgAC0AZQBxACAAJwBBAHMAVABhAHMAawAnACAALQBhAG4AZAAgACQAXwAuAEcAZQB0AFAAYQByAGEAbQBlAHQAZQByAHMAKAApAC4AQwBvAHUAbgB0ACAALQBlAHEAIAAxACAALQBhAG4AZAAgACQAXwAuAEcAZQB0AFAAYQByAGEAbQBlAHQAZQByAHMAKAApAFsAMABdAC4AUABhAHIAYQBtAGUAdABlAHIAVAB5AHAAZQAuAE4AYQBtAGUAIAAtAGUAcQAgACcASQBBAHMAeQBuAGMATwBwAGUAcgBhAHQAaQBvAG4AYAAxACcAIAB9ACkAWwAwAF0ACgBmAHUAbgBjAHQAaQBvAG4AIABBAHcAYQBpAHQAKAAkAG8AcAAsACAAJAB0ACkAIAB7ACAAJABtACAAPQAgACQAYQBzAFQAYQBzAGsALgBNAGEAawBlAEcAZQBuAGUAcgBpAGMATQBlAHQAaABvAGQAKAAkAHQAKQA7ACAAJAB0AGEAcwBrACAAPQAgACQAbQAuAEkAbgB2AG8AawBlACgAJABuAHUAbABsACwAIABAACgAJABvAHAAKQApADsAIAAkAHQAYQBzAGsALgBXAGEAaQB0ACgALQAxACkAIAB8ACAATwB1AHQALQBOAHUAbABsADsAIAAkAHQAYQBzAGsALgBSAGUAcwB1AGwAdAAgAH0ACgBbAHYAbwBpAGQAXQBbAFcAaQBuAGQAbwB3AHMALgBNAGUAZABpAGEALgBDAG8AbgB0AHIAbwBsAC4ARwBsAG8AYgBhAGwAUwB5AHMAdABlAG0ATQBlAGQAaQBhAFQAcgBhAG4AcwBwAG8AcgB0AEMAbwBuAHQAcgBvAGwAcwBTAGUAcwBzAGkAbwBuAE0AYQBuAGEAZwBlAHIALABXAGkAbgBkAG8AdwBzAC4ATQBlAGQAaQBhAC4AQwBvAG4AdAByAG8AbAAsAEMAbwBuAHQAZQBuAHQAVAB5AHAAZQA9AFcAaQBuAGQAbwB3AHMAUgB1AG4AdABpAG0AZQBdAAoAJABtAGcAcgAgAD0AIABBAHcAYQBpAHQAIAAoAFsAVwBpAG4AZABvAHcAcwAuAE0AZQBkAGkAYQAuAEMAbwBuAHQAcgBvAGwALgBHAGwAbwBiAGEAbABTAHkAcwB0AGUAbQBNAGUAZABpAGEAVAByAGEAbgBzAHAAbwByAHQAQwBvAG4AdAByAG8AbABzAFMAZQBzAHMAaQBvAG4ATQBhAG4AYQBnAGUAcgBdADoAOgBSAGUAcQB1AGUAcwB0AEEAcwB5AG4AYwAoACkAKQAgACgAWwBXAGkAbgBkAG8AdwBzAC4ATQBlAGQAaQBhAC4AQwBvAG4AdAByAG8AbAAuAEcAbABvAGIAYQBsAFMAeQBzAHQAZQBtAE0AZQBkAGkAYQBUAHIAYQBuAHMAcABvAHIAdABDAG8AbgB0AHIAbwBsAHMAUwBlAHMAcwBpAG8AbgBNAGEAbgBhAGcAZQByAF0AKQAKAHcAaABpAGwAZQAgACgAJAB0AHIAdQBlACkAIAB7AAoAIAAgAHQAcgB5ACAAewAKACAAIAAgACAAJABzACAAPQAgACQAbQBnAHIALgBHAGUAdABDAHUAcgByAGUAbgB0AFMAZQBzAHMAaQBvAG4AKAApAAoAIAAgACAAIABpAGYAIAAoACQAcwApACAAewAKACAAIAAgACAAIAAgACQAcAAgAD0AIABBAHcAYQBpAHQAIAAoACQAcwAuAFQAcgB5AEcAZQB0AE0AZQBkAGkAYQBQAHIAbwBwAGUAcgB0AGkAZQBzAEEAcwB5AG4AYwAoACkAKQAgACgAWwBXAGkAbgBkAG8AdwBzAC4ATQBlAGQAaQBhAC4AQwBvAG4AdAByAG8AbAAuAEcAbABvAGIAYQBsAFMAeQBzAHQAZQBtAE0AZQBkAGkAYQBUAHIAYQBuAHMAcABvAHIAdABDAG8AbgB0AHIAbwBsAHMAUwBlAHMAcwBpAG8AbgBNAGUAZABpAGEAUAByAG8AcABlAHIAdABpAGUAcwBdACkACgAgACAAIAAgACAAIAAkAGkAIAA9ACAAJABzAC4ARwBlAHQAUABsAGEAeQBiAGEAYwBrAEkAbgBmAG8AKAApADsAIAAkAHQAIAA9ACAAJABzAC4ARwBlAHQAVABpAG0AZQBsAGkAbgBlAFAAcgBvAHAAZQByAHQAaQBlAHMAKAApAAoAIAAgACAAIAAgACAAWwBDAG8AbgBzAG8AbABlAF0AOgA6AFcAcgBpAHQAZQBMAGkAbgBlACgAKAAkAHAALgBUAGkAdABsAGUAIAAtAHIAZQBwAGwAYQBjAGUAIAAnAFwAfAAnACwAJwAgACcAKQAgACsAIAAnAHwAJwAgACsAIAAoACQAcAAuAEEAcgB0AGkAcwB0ACAALQByAGUAcABsAGEAYwBlACAAJwBcAHwAJwAsACcAIAAnACkAIAArACAAJwB8ACcAIAArACAAJABpAC4AUABsAGEAeQBiAGEAYwBrAFMAdABhAHQAdQBzACAAKwAgACcAfAAnACAAKwAgAFsAaQBuAHQAXQAkAHQALgBQAG8AcwBpAHQAaQBvAG4ALgBUAG8AdABhAGwAUwBlAGMAbwBuAGQAcwAgACsAIAAnAHwAJwAgACsAIABbAGkAbgB0AF0AJAB0AC4ARQBuAGQAVABpAG0AZQAuAFQAbwB0AGEAbABTAGUAYwBvAG4AZABzACkACgAgACAAIAAgAH0AIABlAGwAcwBlACAAewAgAFsAQwBvAG4AcwBvAGwAZQBdADoAOgBXAHIAaQB0AGUATABpAG4AZQAoACcAfAB8AE4AbwBuAGUAfAAwAHwAMAAnACkAIAB9AAoAIAAgAH0AIABjAGEAdABjAGgAIAB7ACAAWwBDAG8AbgBzAG8AbABlAF0AOgA6AFcAcgBpAHQAZQBMAGkAbgBlACgAJwB8AHwATgBvAG4AZQB8ADAAfAAwACcAKQAgAH0ACgAgACAAUwB0AGEAcgB0AC0AUwBsAGUAZQBwACAALQBTAGUAYwBvAG4AZABzACAAMgAKAH0ACgA="
                        )
                        .redirectErrorStream(true)
                        .start();
                     Runtime.getRuntime().addShutdownHook(new Thread(p::destroy));

                     String line;
                     try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                        while ((line = r.readLine()) != null) {
                           String[] a = line.split("\\|", -1);
                           if (a.length >= 5) {
                              title = a[0].trim();
                              artist = a[1].trim();
                              playing = a[2].trim().equalsIgnoreCase("Playing");
                              pos = parse(a[3]);
                              dur = parse(a[4]);
                              stamp = System.currentTimeMillis();
                           }
                        }
                     }
                  } catch (Exception var6) {
                  }
               },
               "quarry-media"
            );
            t.setDaemon(true);
            t.start();
         }
      }
   }

   private static int parse(String s) {
      try {
         return Integer.parseInt(s.trim());
      } catch (Exception var2) {
         return 0;
      }
   }

   public static int[] render(DrawContext ctx, TextRenderer font, int sw, int sh, int acc, int acc2, Smooth fade) {
      boolean show = Config.get("hud_media") && !title.isEmpty() && System.currentTimeMillis() - stamp < 8000L;
      float p = fade.to(show ? 1.0F : 0.0F, 12.0F);
      if (p <= 0.01F) {
         return null;
      } else {
         String t = Ui.trim(font, title, 150);
         String a = Ui.trim(font, artist.isEmpty() ? "-" : artist, 150);
         int w = Math.max(Ui.width(font, t, true), Ui.w(font, a)) + 54;
         int h = 34;
         double[] f = Config.HUD_POS.get("media");
         int x = f != null ? (int)Math.round(f[0]) : sw / 2 - w / 2;
         int y = f != null ? (int)Math.round(f[1]) : 26 + Math.round(Hud.shift()) - Math.round((1.0F - p) * 10.0F);
         float sc = Hud.scaleOf("media");
         x = Math.max(0, Math.min(sw - Math.round((float)w * sc), x));
         y = Math.max(0, Math.min(sh - Math.round((float)h * sc), y));
         ctx.getMatrices().push();
         ctx.getMatrices().translate((float)x, (float)y, 0.0F);
         ctx.getMatrices().scale(sc, sc, 1.0F);
         ctx.getMatrices().translate((float)(-x), (float)(-y), 0.0F);
         Ui.GA = p;
         Hud.card(x, y, w, h, 10);
         Ui.rrect(ctx, x + 6, y + 6, 22, 22, 11, acc & 16777215 | 1073741824);
         if (playing) {
            Ui.rrect(ctx, x + 14, y + 12, 2, 10, 1, acc);
            Ui.rrect(ctx, x + 19, y + 12, 2, 10, 1, acc);
         } else {
            for (int i = 0; i < 9; i++) {
               Ui.fill(ctx, x + 15 + i / 2, y + 12 + i, x + 16 + i / 2 + 1, y + 13 + i, acc);
            }
         }

         Ui.text(ctx, font, t, x + 34, y + 5, -1, 1.0F, true, false);
         Ui.draw(ctx, font, a, x + 34, y + 17, -5202544, false);
         if (Config.setting("hud_media", "bar") == 1 && dur > 0) {
            float cur = (float)pos + (playing ? (float)(System.currentTimeMillis() - stamp) / 1000.0F : 0.0F);
            float fr = Math.max(0.0F, Math.min(1.0F, cur / (float)dur));
            Ui.rrect(ctx, x + 34, y + 28, w - 44, 2, 1, 1090519039);
            Ui.rrect(ctx, x + 34, y + 28, Math.max(2, Math.round((float)(w - 44) * fr)), 2, 1, Ui.lerp(acc, acc2, fr));
         }

         Ui.GA = 1.0F;
         ctx.getMatrices().pop();
         return new int[]{x, y, Math.round((float)w * sc), Math.round((float)h * sc)};
      }
   }
}
