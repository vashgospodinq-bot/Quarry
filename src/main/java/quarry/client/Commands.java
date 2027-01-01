package quarry.client;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Команды через точку прямо в чате (на сервер не уходят):
 * .help, .way, .friend, .quarry, .toggle, .set, .sky, .zoom, .modules, а также .<функция> [on|off|значение].
 */
@Environment(EnvType.CLIENT)
public class Commands {
   /** Короткие имена: что набрал игрок -> id функции. */
   private static final Map<String, String> ALIAS = Map.ofEntries(
      Map.entry("killanimation", "killfx"),
      Map.entry("killeffect", "killfx"),
      Map.entry("landingwave", "shockwave"),
      Map.entry("sky", "skyfx"),
      Map.entry("shaders", "skyfx"),
      Map.entry("fb", "fullbright"),
      Map.entry("bright", "fullbright"),
      Map.entry("wp", "waypoints"),
      Map.entry("esp", "target_esp"),
      Map.entry("tags", "nametags"),
      Map.entry("hp", "crosshairhp"),
      Map.entry("fog", "customfog"),
      Map.entry("time", "customtime"),
      Map.entry("weather", "customweather"),
      Map.entry("loot", "lootbeams"),
      Map.entry("storm", "thunder"),
      Map.entry("dust", "glitter"),
      Map.entry("flash", "dmgflash"),
      Map.entry("hitboxes", "hitbox")
   );

   public static void init() {
      ClientSendMessageEvents.ALLOW_CHAT.register(message -> !run(message));
   }

   static void say(String text) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null) {
         for (String line : text.split("\n")) {
            mc.player.sendMessage(Text.literal("[Quarry] ").formatted(Formatting.AQUA).append(Text.literal(line).formatted(Formatting.WHITE)), false);
         }
      }
   }

   /** true, если это наша команда: тогда сообщение не уходит на сервер. */
   private static boolean run(String message) {
      if (message.length() < 2 || message.charAt(0) != '.' || !Character.isLetter(message.charAt(1))) {
         return false;
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null) {
         return false;
      }

      String[] parts = message.substring(1).trim().split(" +");
      String head = parts[0].toLowerCase(Locale.ROOT);
      String[] args = new String[parts.length - 1];
      System.arraycopy(parts, 1, args, 0, args.length);

      try {
         if(java.util.Set.of("accountcfg","altgroup","servertheme","fusion","bind21","layout21","timeline","bagview","frost").contains(head)){
            say(FrostDesk.command(mc,parts));return true;
         }
         if(head.equals("tempest")){say(Tempest.command(args));return true;}
         if(head.equals("nova")){say(Supernova.command(args));return true;}
         if(head.equals("orbitreview")){say(OrbitReview.open());return true;}
         if(head.equals("localcmd")){say(LocalActions.configure(mc,args));return true;}
         String answer=head.equals("kit")&&args.length>0?null:FieldKit.command(mc,head,args);
         if(answer!=null){say(answer);return true;}
         switch (head) {
            case "aim","react","buildhud","studio" -> LabScreen.request(head);
            case "fights" -> say(PulseHud.history());
            case "jingle" -> {if(Config.get("emotes"))Stage.jingle=true;else say("Включи Emote Wheel · .emotes on");}
            case "shader" -> PostFX.request=true;
            case "photos" -> FieldKit.openGallery=true;
            case "party" -> say(Quick.party(mc,args));
            case "quick" -> say(Quick.configure(args));
            case "replay" -> say(Replay.play(args));
            case "photo" -> AuroraScreen.requestPhoto=true;
            case "beat" -> say(BeatClock.command(args));
            case "keys","worldfx","workshop","style","tint","diff","baglog" -> say(Deck.command(head,args));
            case "arrow" -> say(ArrowTake.play(mc));
            case "cine" -> say(Cinema.command(mc,args));
            case "compare" -> say(ReleaseTools.compare(args));
            case "recover" -> say(ReleaseTools.recover(args));
            case "bench" -> say(FrameTest.command(args));
            case "vibe" -> say(LabScreen.vibe(args));
            case "boxes","audit","stock","undo" -> say(LocalDesk.command(mc,head,args));
            case "origins" -> Origins.pending=true;
            case "maneuver" -> say(Echoes.review());
            case "kit" -> say(KitCheck.report(mc,args));
            case "crashinfo" -> say(SessionHealth.diagnose(mc));
            case "layer" -> say(SessionTools.layer(args));
            case "warmup" -> {SessionTools.warm();say("Прогрев трёх шейдеров Quarry");}
            case "recent" -> say(SessionTools.recent(args));
            case "try" -> say(SessionTools.test(mc,args));
            case "patch" -> say("Quarry "+Config.VERSION+" · Дождь на стекле · ветер и ткань · .audit · .try · .warmup");
            case "servercopy" -> {
               var server=mc.getCurrentServerEntry();
               if(server==null)say("Нет адреса сервера");
               else{mc.keyboard.setClipboard(server.address);say("Адрес скопирован");}
            }
            case "memo" -> {
               if(mc.player!=null&&mc.world!=null){
                  var pos=mc.player.getBlockPos();
                  if(Config.get("streamer")){say("Скрыто");return true;}
                  String key="memo."+FieldKit.server(mc)+"."+mc.world.getRegistryKey().getValue()+"."+pos.asLong();
                  if(args.length==0)say(FieldKit.read(key).isBlank()?"Здесь нет заметок":FieldKit.read(key));
                  else if(FieldKit.store(key,args[0].equals("-")?"":String.join(" ",args)))say("Заметка · "+pos.toShortString());
               }
            }
            case "iris" -> {Config.setSetting("hudscale","edition",7);say("Quarry · Iris");}
            case "history" -> say(ConfigHistory.command(args));
            case "layout" -> {
               if(args.length==1 && java.util.Set.of("minimal","premium","pvp","streamer","undo").contains(args[0])){
                  Config.preset(args[0]);say("HUD · "+args[0]);
               }else if(args.length==1&&java.util.Set.of("save","load").contains(args[0]))say(LocalDesk.command(mc,head,args));
               else say(".layout minimal / premium / pvp / streamer / undo / save / load");
            }
            case "show" -> {
               int index=java.util.List.of("bus","ufo","piano","train","angel","rocket","supercell","sword","glass","chess","slots","nuke","express","butterfly","sand","coffin","quarry","kraken","cinema","judgement","mirror").indexOf(args.length==0?"supercell":args[0].toLowerCase(Locale.ROOT));
               if(index<0)say(".show bus / ufo / piano / train / angel / rocket / supercell / sword / glass / chess / slots / nuke / express / butterfly / sand / coffin / quarry / kraken / cinema / judgement / mirror");
               else BusScene.preview(mc,14+index);
            }
            case "bus" -> BusScene.preview(mc);
            case "calc" -> say(Config.get("calculator") ? Calculator.compute(String.join(" ",args)):"Chat Calculator disabled");
            case "portal" -> say(Utility.portal(mc,args));
            case "lock" -> Utility.lock(mc.player.getInventory().getSelectedSlot());
            case "help", "h", "commands" -> help();
            case "way", "waypoint", "waypoints" -> way(mc, args);
            case "friend", "friends", "f" -> friend(args);
            case "quarry", "cfg", "config", "profile" -> profile(args);
            case "modules", "list", "m" -> modules(args);
            case "toggle", "t" -> {
               if (args.length == 0) {
                  say("Использование: .toggle <функция>");
               } else {
                  toggleFeature(args[0], null);
               }
            }
            case "set" -> {
               if (args.length < 3) {
                  say("Использование: .set <функция> <настройка> <значение>");
               } else {
                  setting(args[0], args[1], args[2]);
               }
            }
            default -> feature(head, args);
         }
      } catch (Exception e) {
         say("Ошибка команды. Напишите .help");
      }

      return true;
   }

   private static void help() {
      say("Команды (через точку):\n"
         + ".compare · .recover · .bench · .vibe · .jingle · .shader · .react · .aim · .fights · .buildhud · .studio\n"
         + ".keys · .worldfx · .workshop · .style · .tint · .diff · .baglog · .arrow\n"
         + ".iris · .patch · .try Deep Space · .recent · .warmup · .audit · .crashinfo · .layer A armor · .boxes · .stock\n"
         + ".kit bag / gear / combine / damage / fight / food / tool / repair / ammo\n"
         + ".beat on/off · .photo · .replay [1–30]  ·  .quick 1 /spawn  ·  .party add/remove Ник / mark / clear\n"
         + ".cine free / orbit / mark / play / stop / save / load   ·   .layout minimal / premium / pvp / streamer / undo\n"
         + ".show bus / ufo / piano / train / angel / rocket / supercell / sword / glass / chess / slots / nuke / express / butterfly / sand / coffin / quarry\n"
         + ".calc (32+16)*2  /  .portal [x z]  /  .lock\n"
         + ".<функция> [on|off]  включить/выключить, например .sky или .zoom\n"
         + ".<функция> <настройка> <значение>  например .sky style sunset\n"
         + ".sky <overcast|sunset|clouds|aurora|1-4>  выбрать небо\n"
         + ".zoom <10-60>  угол зума\n"
         + ".toggle <функция>  |  .set <функция> <настройка> <значение>\n"
         + ".modules [visuals|new|interface|helper]  список функций\n"
         + ".way [add <имя> | del <имя> | list | clear]\n"
         + ".friend add|del|list <ник>   .quarry save|load|list <имя>");
   }

   // ---------------------------------------------------------------- метки

   private static void way(MinecraftClient mc, String[] a) {
      if (a.length == 0 || a[0].equalsIgnoreCase("list")) {
         List<String> l = Waypoints.names(mc);
         say(l.isEmpty() ? "Меток нет. Поставить: .way add <имя>" : "Метки:\n" + String.join("\n", l));
      } else if (a[0].equalsIgnoreCase("clear")) {
         Waypoints.clear(mc);
         say("Все метки удалены");
      } else if (a[0].equalsIgnoreCase("del") || a[0].equalsIgnoreCase("remove")) {
         if (a.length < 2) {
            say("Использование: .way del <имя>");
         } else {
            say(Waypoints.remove(mc, a[1]) ? "Метка удалена: " + a[1] : "Нет такой метки");
         }
      } else {
         String name = a[0].equalsIgnoreCase("add") ? (a.length > 1 ? a[1] : "") : a[0];
         if (name.isEmpty()) {
            say("Использование: .way add <имя>");
         } else {
            Waypoints.add(mc, name, mc.player.getX(), mc.player.getY(), mc.player.getZ());
            say("Метка добавлена: " + name);
         }
      }
   }

   private static void friend(String[] a) {
      if (a.length == 0 || a[0].equalsIgnoreCase("list")) {
         say(Friends.all().isEmpty() ? "Друзей нет" : "Друзья: " + String.join(", ", Friends.all()));
      } else if (a.length < 2) {
         say("Использование: .friend add|del <ник>");
      } else if (a[0].equalsIgnoreCase("add")) {
         Friends.add(a[1]);
         say("Друг добавлен: " + a[1]);
      } else if (a[0].equalsIgnoreCase("del") || a[0].equalsIgnoreCase("remove")) {
         say(Friends.remove(a[1]) ? "Друг удалён: " + a[1] : "Такого друга нет");
      } else {
         say("Использование: .friend add|del|list <ник>");
      }
   }

   // ---------------------------------------------------------------- профили

   private static void profile(String[] a) {
      if (a.length == 0) {
         say("Использование: .quarry save|load|list <имя>");
      } else if (a[0].equalsIgnoreCase("list")) {
         List<String> names = new ArrayList<>();

         try (Stream<Path> s = Files.exists(dir()) ? Files.list(dir()) : Stream.<Path>empty()) {
            s.forEach(p -> {
               String f = p.getFileName().toString();
               if (f.endsWith(".json")) {
                  names.add(f.substring(0, f.length() - 5));
               }
            });
         } catch (Exception e) {
            // пусто
         }

         say(names.isEmpty() ? "Профилей нет" : "Профили: " + String.join(", ", names));
      } else if (a.length < 2) {
         say("Использование: .quarry " + a[0] + " <имя>");
      } else if (a[0].equalsIgnoreCase("save")) {
         String n = safe(a[1]);

         try {
            BetaSystem.saveProfile(n);
            say("Профиль сохранён: " + n);
         } catch (Exception e) {
            say("Не удалось сохранить профиль");
         }
      } else if (a[0].equalsIgnoreCase("load")) {
         String n = safe(a[1]);

         try {
            Path f = dir().resolve(n + ".json");
            if (!Files.exists(f)) {
               say("Нет такого профиля");
               return;
            }

            BetaSystem.loadProfile(n);
            say("Профиль загружен: " + n);
         } catch (Exception e) {
            say("Не удалось загрузить профиль");
         }
      }
   }

   private static Path dir() {
      return BetaSystem.profiles();
   }

   private static String safe(String s) {
      return s.replaceAll("[^A-Za-z0-9_-]", "_");
   }

   // ---------------------------------------------------------------- функции

   private static String norm(String s) {
      return s.toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "").replace("-", "").replace("+", "");
   }

   /** Ищет функцию по id, названию или короткому имени. */
   private static String[] find(String key) {
      String k = ALIAS.getOrDefault(key.toLowerCase(Locale.ROOT), key);
      String n = norm(k);

      for (String[] f : Config.FEATURES) {
         if (norm(f[1]).equals(n) || norm(f[2]).equals(n)) {
            return f;
         }
      }

      return null;
   }

   private static void feature(String head, String[] a) {
      String[] f = find(head);
      if (f == null) {
         say("Неизвестная команда или функция: ." + head + "  (список: .help, .modules)");
         return;
      }

      if (a.length == 0) {
         toggleFeature(head, null);
      } else if (a[0].equalsIgnoreCase("on") || a[0].equalsIgnoreCase("off")) {
         toggleFeature(head, a[0].equalsIgnoreCase("on"));
      } else if (a.length >= 2) {
         setting(f[1], a[0], a[1]);
      } else {
         // одно значение: считаем его первой настройкой (например .sky sunset или .zoom 20)
         List<Config.Setting> list = Config.SETTINGS.get(f[1]);
         if (list == null || list.isEmpty()) {
            say(f[2] + " не имеет настроек. Включить/выключить: ." + head);
         } else {
            if (!Config.get(f[1])) {
               Config.toggle(f[1]);
            }

            setting(f[1], list.get(0).key(), a[0]);
         }
      }
   }

   private static void toggleFeature(String key, Boolean want) {
      String[] f = find(key);
      if (f == null) {
         say("Нет такой функции: " + key);
         return;
      }

      if (want == null || Config.get(f[1]) != want) {
         Config.toggle(f[1]);
      }

      say(f[2] + ": " + (Config.get(f[1]) ? "ON" : "OFF"));
   }

   private static void setting(String featureKey, String settingKey, String value) {
      String[] f = find(featureKey);
      if (f == null) {
         say("Нет такой функции: " + featureKey);
         return;
      }

      List<Config.Setting> list = Config.SETTINGS.get(f[1]);
      if (list == null) {
         say(f[2] + " не имеет настроек");
         return;
      }

      Config.Setting target = null;
      for (Config.Setting s : list) {
         if (norm(s.key()).equals(norm(settingKey)) || norm(s.label()).equals(norm(settingKey))) {
            target = s;
            break;
         }
      }

      if (target == null) {
         StringBuilder names = new StringBuilder();
         for (Config.Setting s : list) {
            names.append(names.length() == 0 ? "" : ", ").append(s.key());
         }

         say("У " + f[2] + " есть настройки: " + names);
         return;
      }

      int v;
      if (target.choices() != null) {
         v = -1;
         String nv = norm(value);

         for (int i = 0; i < target.choices().length; i++) {
            if (norm(target.choices()[i]).equals(nv)) {
               v = i;
               break;
            }
         }

         if (v < 0) {
            try {
               v = Integer.parseInt(value) - 1;
            } catch (NumberFormatException e) {
               v = -1;
            }
         }

         if (v < 0 || v >= target.choices().length) {
            say(target.label() + ": " + String.join(", ", target.choices()) + " (или номер 1-" + target.choices().length + ")");
            return;
         }
      } else {
         try {
            v = Math.max(target.min(), Math.min(target.max(), Integer.parseInt(value)));
         } catch (NumberFormatException e) {
            say(target.label() + ": число от " + target.min() + " до " + target.max());
            return;
         }
      }

      Config.setSetting(f[1], target.key(), v);
      say(f[2] + " / " + target.label() + " = " + (target.choices() != null ? target.choices()[v] : String.valueOf(v)));
   }

   private static void modules(String[] a) {
      String cat = a.length > 0 ? norm(a[0]) : "visuals";
      StringBuilder sb = new StringBuilder();

      for (String[] f : Config.FEATURES) {
         if (norm(f[0]).equals(cat) || cat.equals("all")) {
            sb.append(sb.length() == 0 ? "" : ", ").append(Config.get(f[1]) ? "+" : "-").append(norm(f[2]));
         }
      }

      say(sb.length() == 0 ? "Категории: visuals, new, interface, helper, all" : "(+ вкл, - выкл)\n" + sb);
   }
}
