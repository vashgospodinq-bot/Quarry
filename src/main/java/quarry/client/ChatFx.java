package quarry.client;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Чат: время у сообщений, подсветка упоминаний ника и друзей. */
@Environment(EnvType.CLIENT)
public final class ChatFx {
   private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm");

   public static Text decorate(Text msg) {
      if(msg!=null){
         Utility.chat(msg);
         msg=FieldKit.translate(msg);
         if(Config.get("streamer"))return Text.literal(Utility.mask(msg.getString()));
      }
      if (!Config.get("chatfx") || msg == null) {
         return msg;
      }

      MutableText out = Text.empty();
      if (Config.setting("chatfx", "time") == 1) {
         out.append(Text.literal("[" + LocalTime.now().format(FMT) + "] ").formatted(Formatting.GRAY));
      }

      String plain = msg.getString();
      String low = plain.toLowerCase();
      String me = MinecraftClient.getInstance().getSession().getUsername();
      if (Config.setting("chatfx", "mention") == 1 && me != null && !me.isEmpty()
            && low.contains(me.toLowerCase()) && !low.startsWith("<" + me.toLowerCase() + ">")) {
         out.append(Text.literal("\u25B6 ").setStyle(Style.EMPTY.withColor(Config.uiAccent() & 0xFFFFFF)));
      } else if (Config.setting("chatfx", "friends") == 1) {
         for (String f : Friends.all()) {
            if (low.contains(f.toLowerCase())) {
               out.append(Text.literal("\u2605 ").formatted(Formatting.GREEN));
               break;
            }
         }
      }

      return out.append(msg);
   }
}
