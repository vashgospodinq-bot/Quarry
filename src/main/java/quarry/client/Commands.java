package quarry.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class Commands {
   public static void init() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, registry) -> {
               dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal("wp")
                              .then(
                                 ClientCommandManager.literal("add")
                                    .then(
                                       ClientCommandManager.argument("name", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                MinecraftClient mc = MinecraftClient.getInstance();
                                                if (mc.player == null || mc.world == null) {
                                                   ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Join a world before adding a waypoint"));
                                                   return 0;
                                                }
                                                Waypoints.add(
                                                   mc,
                                                   StringArgumentType.getString(c, "name"),
                                                   mc.player.getX(),
                                                   mc.player.getY(),
                                                   mc.player.getZ()
                                                );
                                                ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Waypoint added"));
                                                return 1;
                                             }
                                          )
                                    )
                              ))
                           .then(ClientCommandManager.literal("del").then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                              boolean ok = Waypoints.remove(MinecraftClient.getInstance(), StringArgumentType.getString(c, "name"));
                              ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal(ok ? "Waypoint removed" : "No such waypoint"));
                              return 1;
                           }))))
                        .then(ClientCommandManager.literal("list").executes(c -> {
                           List<String> l = Waypoints.names(MinecraftClient.getInstance());
                           ((FabricClientCommandSource)c.getSource())
                              .sendFeedback(Text.literal(l.isEmpty() ? "No waypoints" : String.join("\n", l)));
                           return 1;
                        })))
                     .then(ClientCommandManager.literal("clear").executes(c -> {
                        Waypoints.clear(MinecraftClient.getInstance());
                        ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Waypoints cleared"));
                        return 1;
                     }))
               );
               dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal("friend")
                           .then(ClientCommandManager.literal("add").then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                              Friends.add(StringArgumentType.getString(c, "name"));
                              ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Friend added"));
                              return 1;
                           }))))
                        .then(ClientCommandManager.literal("del").then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                           boolean ok = Friends.remove(StringArgumentType.getString(c, "name"));
                           ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal(ok ? "Friend removed" : "No such friend"));
                           return 1;
                        }))))
                     .then(
                        ClientCommandManager.literal("list")
                           .executes(
                              c -> {
                                 ((FabricClientCommandSource)c.getSource())
                                    .sendFeedback(Text.literal(Friends.all().isEmpty() ? "No friends" : String.join(", ", Friends.all())));
                                 return 1;
                              }
                           )
                     )
               );
               dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal("quarry")
                           .then(ClientCommandManager.literal("save").then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                              String n = safe(StringArgumentType.getString(c, "name"));

                              try {
                                 Config.save();
                                 Path dir = dir();
                                 Files.createDirectories(dir);
                                 Files.copy(Config.file(), dir.resolve(n + ".json"), StandardCopyOption.REPLACE_EXISTING);
                                 ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Profile saved: " + n));
                              } catch (Exception var3) {
                                 ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Could not save profile"));
                              }

                              return 1;
                           }))))
                        .then(ClientCommandManager.literal("load").then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                           String n = safe(StringArgumentType.getString(c, "name"));

                           try {
                              Path f = dir().resolve(n + ".json");
                              if (!Files.exists(f)) {
                                 ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("No such profile"));
                                 return 1;
                              }

                              Files.copy(f, Config.file(), StandardCopyOption.REPLACE_EXISTING);
                              Config.load();
                              ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Profile loaded: " + n));
                           } catch (Exception var3) {
                              ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal("Could not load profile"));
                           }

                           return 1;
                        }))))
                     .then(ClientCommandManager.literal("list").executes(c -> {
                        List<String> names = new ArrayList<>();

                        try (Stream<java.nio.file.Path> s = Files.exists(dir()) ? Files.list(dir()) : Stream.<java.nio.file.Path>empty()) {
                           s.forEach(p -> {
                              String f = p.getFileName().toString();
                              if (f.endsWith(".json")) {
                                 names.add(f.substring(0, f.length() - 5));
                              }
                           });
                        } catch (Exception var7) {
                        }

                        ((FabricClientCommandSource)c.getSource())
                           .sendFeedback(Text.literal(names.isEmpty() ? "No profiles" : String.join(", ", names)));
                        return 1;
                     }))
               );
            }
         );
   }

   private static Path dir() {
      return Config.file().getParent().resolve("quarry_profiles");
   }

   private static String safe(String s) {
      return s.replaceAll("[^A-Za-z0-9_-]", "_");
   }
}
