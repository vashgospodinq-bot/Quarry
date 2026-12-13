package quarry.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class Presence {
   private static final String TOPIC = "quarry-visuals-presence-7f3a9c";
   private static final Set<String> USERS = ConcurrentHashMap.newKeySet();
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
   private static long lastPost = 0L;
   private static long lastPoll = 0L;
   private static String lastName = "";
   private static volatile boolean busy = false;
   private static volatile String me = "";

   public static boolean isUser(String name) {
      if (name == null) {
         return false;
      } else {
         String n = name.toLowerCase(Locale.ROOT);
         return n.equals(me) || USERS.contains(n);
      }
   }

   public static void tick(MinecraftClient mc) {
      if (Config.get("quarryusers") && mc.player != null && mc.world != null) {
         String nick = mc.player.getName().getString();
         me = nick.toLowerCase(Locale.ROOT);
         if (!busy) {
            long now = System.currentTimeMillis();
            boolean post = now - lastPost > 300000L || !nick.equals(lastName);
            boolean poll = now - lastPoll > 60000L;
            if (post || poll) {
               busy = true;
               if (post) {
                  lastPost = now;
                  lastName = nick;
               }

               if (poll) {
                  lastPoll = now;
               }

               Thread t = new Thread(() -> {
                  try {
                     if (post) {
                        post(nick);
                     }

                     if (poll) {
                        poll();
                     }
                  } catch (Exception var7) {
                  } finally {
                     busy = false;
                  }
               }, "quarry-presence");
               t.setDaemon(true);
               t.start();
            }
         }
      }
   }

   private static void post(String nick) throws Exception {
      HttpRequest r = HttpRequest.newBuilder(URI.create("https://ntfy.sh/quarry-visuals-presence-7f3a9c"))
         .timeout(Duration.ofSeconds(6L))
         .POST(BodyPublishers.ofString(nick))
         .build();
      HTTP.send(r, BodyHandlers.discarding());
   }

   private static void poll() throws Exception {
      HttpRequest r = HttpRequest.newBuilder(URI.create("https://ntfy.sh/quarry-visuals-presence-7f3a9c/json?poll=1&since=7m"))
         .timeout(Duration.ofSeconds(6L))
         .GET()
         .build();
      HttpResponse<String> resp = HTTP.send(r, BodyHandlers.ofString());
      Set<String> found = new HashSet<>();

      for (String line : resp.body().split("\n")) {
         line = line.trim();
         if (!line.isEmpty()) {
            try {
               JsonObject o = JsonParser.parseString(line).getAsJsonObject();
               if (o.has("message")) {
                  String n = o.get("message").getAsString().trim();
                  if (n.matches("[A-Za-z0-9_]{3,16}")) {
                     found.add(n.toLowerCase(Locale.ROOT));
                  }
               }
            } catch (Exception var9) {
            }
         }
      }

      USERS.clear();
      USERS.addAll(found);
   }
}
