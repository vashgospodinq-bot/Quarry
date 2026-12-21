package quarry.client;

import java.util.*;
import java.nio.file.*;
import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Local, server-scoped command shortcuts. Never deserialise commands from shared profiles. */
final class LocalActions {
    private static final Path file=Config.file().resolveSibling("quarry_local_actions.json");
    private static final Map<String,Map<String,String>> actions=new HashMap<>();
    private static Object connection;
    private static long heal,fix;
    private static boolean entered;
    static void load(){
        if(!Files.exists(file))return;
        try{
            for(var server:Legacy.read(file).entrySet()){
                var slots=new TreeMap<String,String>();
                for(var item:server.getValue().getAsJsonObject().entrySet()){
                    String cmd=item.getValue().getAsString();
                    if(valid(cmd))slots.put(item.getKey(),cmd);
                }
                actions.put(server.getKey(),slots);
            }
        }catch(Exception e){Hud.notice("Не удалось прочитать локальные команды");}
    }
    private static boolean valid(String cmd){
        if(cmd.isBlank() || cmd.length()>200 || cmd.startsWith("/") || cmd.codePoints().anyMatch(Character::isISOControl))return false;
        return !cmd.toLowerCase(Locale.ROOT).matches("(?:login|l|register|reg|changepassword|password|auth)(?: .*)?");
    }
    static String configure(MinecraftClient mc,String[] args){
        String server=Utility.server(mc);
        if(server.isBlank())return "Подключись к серверу";
        if(args.length==0)return ".localcmd join|heal|fix|A-Z /команда   ·   off снимает привязку";
        String slot=args[0].toLowerCase(Locale.ROOT);
        if(!slot.matches("join|heal|fix|[a-z]"))return "Доступны join, heal, fix и A-Z";
        var slots=new TreeMap<>(actions.getOrDefault(server,Map.of()));
        if(args.length==1)return slots.containsKey(slot)?"Настроено для этого сервера":"Нет команды";
        String cmd=String.join(" ",Arrays.copyOfRange(args,1,args.length)).replaceFirst("^/","");
        if(cmd.equalsIgnoreCase("off"))slots.remove(slot);
        else if(valid(cmd))slots.put(slot,cmd);
        else return "Команда не сохранена";
        var next=new HashMap<>(actions);next.put(server,slots);
        try{BetaSystem.write(file,new Gson().toJson(next));}catch(Exception ex){return "Ошибка сохранения";}
        actions.put(server,slots);
        String feature=switch(slot){case "join"->"Auto Command";case "heal"->"Auto Heal";case "fix"->"Auto Fix";default->"Key Command";};
        return "Сохранено локально  ·  "+feature;
    }
    private static boolean execute(MinecraftClient mc,String slot){
        if(mc.getNetworkHandler()==null)return false;
        var cmd=actions.getOrDefault(Utility.server(mc),Map.of()).get(slot);
        if(cmd==null)return false;
        mc.getNetworkHandler().sendChatCommand(cmd);return true;
    }
    static boolean key(MinecraftClient mc,int key){
        if(key==77 && Config.get("commandmarkers") && mc.crosshairTarget instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK){
            var p=hit.getBlockPos();
            Waypoints.add(mc,"Focus",p.getX(),p.getY(),p.getZ());
            if(!Config.get("waypoints"))Config.toggle("waypoints");
            Hud.notice("Focus · "+p.toShortString());return true;
        }
        if(key==75 && Config.get("corddropper") && !Config.get("streamer")){
            mc.keyboard.setClipboard(mc.player.getBlockPos().toShortString());
            Hud.notice("XYZ скопированы");return true;
        }
        return key>=65 && key<=90 && Config.get("keycommand") && execute(mc,Character.toString((char)(key+32)));
    }
    static void tick(MinecraftClient mc){
        if(connection!=mc.getNetworkHandler()){
            connection=mc.getNetworkHandler();entered=false;heal=fix=0;
        }
        if(mc.player==null || connection==null || mc.player.age<40 || !mc.player.isAlive())return;
        if(!entered){entered=true;if(Config.get("autocommand"))execute(mc,"join");}
        if(mc.player.age%20!=0 || mc.currentScreen!=null)return;
        long t=System.nanoTime();
        if(Config.get("autoheal") && t>=heal && mc.player.getHealth()<=Config.setting("autoheal","hp")){
            if(execute(mc,"heal"))heal=t+Config.setting("autoheal","delay")*1000000000L;
        }
        var stack=mc.player.getMainHandStack();
        if(Config.get("autofix") && t>=fix && stack.isDamageable() && 100L*(stack.getMaxDamage()-stack.getDamage())<=Config.setting("autofix","percent")*(long)stack.getMaxDamage()){
            if(execute(mc,"fix"))fix=t+Config.setting("autofix","delay")*1000000000L;
        }
    }
}
