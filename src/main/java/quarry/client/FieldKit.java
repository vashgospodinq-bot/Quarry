package quarry.client;

import com.google.gson.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

final class FieldKit {
    private static final Path FILE=Config.file().resolveSibling("quarry_personal.json");
    private static final Map<String,String> data=new TreeMap<>();
    private static boolean writable=true;
    private static final List<String> blocked=new ArrayList<>();
    private static Object session,disconnect;
    private static ServerInfo last;
    private static long deadline,started;
    private static boolean dead;
    static boolean openGallery;
    private static double distance;
    private static Vec3d previous;
    private static int quality=100,low,high;
    static void init(){
        try{
            if(Files.exists(FILE)){
                if(Files.size(FILE)>1048576)throw new IllegalStateException();
                JsonParser.parseString(Files.readString(FILE)).getAsJsonObject().entrySet().forEach(e->data.put(e.getKey(),e.getValue().getAsString()));
                read("filter").lines().filter(s->!s.isBlank()).limit(64).forEach(blocked::add);
            }
        }catch(Exception e){writable=false;Hud.notice("Проверь quarry_personal.json");}
        ClientReceiveMessageEvents.ALLOW_CHAT.register((msg,signed,sender,bound,time)->allow(msg));
        ClientReceiveMessageEvents.ALLOW_GAME.register((msg,overlay)->overlay||allow(msg));
    }
    static String read(String k){return data.getOrDefault(k,"");}
    static boolean store(String k,String v){
        if(!writable){Hud.notice("Проверь quarry_personal.json");return false;}
        String old=data.get(k);
        if(v.isBlank())data.remove(k);else data.put(k,v);
        try{
            String json=new Gson().toJson(data);
            if(json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>1048576)throw new IllegalStateException();
            BetaSystem.write(FILE,json);return true;
        }catch(Exception e){
            if(old==null)data.remove(k);else data.put(k,old);
            Hud.notice("Не удалось сохранить Helper");return false;
        }
    }
    private static boolean allow(Text msg){
        if(!Config.get("wordfilter")||blocked.isEmpty())return true;
        String text=msg.getString().toLowerCase(Locale.ROOT);
        return blocked.stream().noneMatch(text::contains);
    }
    private static String server(MinecraftClient mc){
        if(!Utility.server(mc).isBlank())return Utility.server(mc);
        return mc.getServer()==null?"local":"local/"+mc.getServer().getSaveProperties().getLevelName();
    }
    static void tick(MinecraftClient mc){
        if(openGallery){openGallery=false;if(mc.player!=null)mc.setScreen(new Hub(null,4));}
        if(mc.player==null||mc.world==null){
            session=null;previous=null;quality=100;low=high=0;
            if(mc.currentScreen instanceof DisconnectedScreen screen && last!=null && Config.get("rejoin")){
                if(disconnect!=screen){disconnect=screen;deadline=System.nanoTime()+10_000_000_000L;}
                if(System.nanoTime()>=deadline){
                    ServerInfo info=last;last=null;disconnect=null;
                    ConnectScreen.connect(screen,mc,ServerAddress.parse(info.address),info,false,null);
                }
            }else if(mc.currentScreen!=null){last=null;disconnect=null;}
            return;
        }
        if(session!=mc.getNetworkHandler()){
            session=mc.getNetworkHandler();started=System.nanoTime();distance=0;previous=null;
            dead=false;disconnect=null;
        }
        last=Config.get("rejoin")?mc.getCurrentServerEntry():null;
        var p=mc.player;
        Vec3d pos=new Vec3d(p.getX(),p.getY(),p.getZ());
        if(previous!=null && !p.isDead()&&!dead){
            double step=pos.distanceTo(previous);
            if(step<8)distance+=step;
        }
        previous=pos;
        if(!dead&&p.isDead()&&Config.get("deathlog")&&!Config.get("streamer")){
            String k="death/"+server(mc);
            String row=LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))+" · "+mc.world.getRegistryKey().getValue().getPath()+" · "+p.getBlockX()+" "+p.getBlockY()+" "+p.getBlockZ();
            store(k,String.join("\n",(row+"\n"+read(k)).lines().limit(10).toList()));
        }
        dead=p.isDead();
        if(!Config.get("adaptivegfx")){quality=100;high=low=0;}
        else if(mc.isWindowFocused()&&!mc.isPaused()&&mc.currentScreen==null&&mc.getCurrentFps()>0){
            int goal=Config.setting("adaptivegfx","target"),fps=mc.getCurrentFps();
            low=fps<goal*.87?low+1:0;high=fps>goal*1.08?high+1:0;
            if(low>=40){quality=Math.max(35,quality-15);low=0;}
            if(high>=100){quality=Math.min(100,quality+5);high=0;}
        }
    }
    static int quality(){return quality;}
    static int budget(int n){return Math.min(n,Math.max(4,n*quality/100));}
    private static String perf(){
        int n=BetaMonitor.count;
        if(n==0)return "Сбор данных FPS…";
        int[] samples=Arrays.copyOf(BetaMonitor.fps,n);Arrays.sort(samples);
        return "FPS · "+n+" замеров · мин "+samples[0]+" · P10 "+samples[n/10]+" · медиана "+samples[n/2]+" · макс "+samples[n-1]+
            "\nПамять "+BetaMonitor.heap()+" · "+BetaMonitor.latency()+" · эффекты "+quality+"%\n"+ReleaseTools.doctor();
    }
    private static String stats(){
        long seconds=(System.nanoTime()-started)/1_000_000_000L;
        return String.format(Locale.ROOT,"%d мин %02d с · %.0f м · %d ударов · %d побед · серия %d · −%.1f HP",
            seconds/60,seconds%60,distance,Report.hits,Report.kills,Report.combo,Report.lost);
    }
    private static final String[][] phrases={
        {"good game","хорошая игра"},{"well played","хорошо сыграно"},{"follow me","за мной"},{"come here","иди сюда"},
        {"watch out","осторожно"},{"behind you","сзади"},{"need help","нужна помощь"},{"thank you","спасибо"},
        {"good luck","удачи"},{"let's go","погнали"},{"where are you","ты где"},{"low hp","мало здоровья"},
        {"hello","привет"},{"bye","пока"},{"yes","да"},{"no","нет"},{"ready","готов"},{"wait","жди"},{"help","помоги"},
        {"attack","атакуй"},{"run","беги"},{"stop","стой"},{"left","слева"},{"right","справа"},{"base","база"},
        {"spawn","спавн"},{"diamond","алмаз"},{"sword","меч"},{"shield","щит"},{"armor","броня"},{"bow","лук"},
        {"arrows","стрелы"},{"food","еда"},{"potion","зелье"},{"chest","сундук"},{"team","команда"},{"enemy","враг"},
        {"trade","обмен"},{"water","вода"},{"home","дом"},{"thanks","спс"},{"sorry","извини"},{"friend","друг"}
    };
    private static final Pattern[][] patterns=new Pattern[2][phrases.length];
    static {
        for(int d=0;d<2;d++)for(int i=0;i<phrases.length;i++)
            patterns[d][i]=Pattern.compile("(?iuU)\\b"+Pattern.quote(phrases[i][d])+"\\b");
    }
    private static String convert(String text,int dir){
        for(int i=0;i<phrases.length;i++)text=patterns[dir][i].matcher(text).replaceAll(phrases[i][1-dir]);
        return text;
    }
    static Text translate(Text msg){
        if(!Config.get("translate")||Config.get("streamer"))return msg;
        String s=msg.getString();
        if(s.startsWith("[Quarry]")||s.length()>512)return msg;
        int split=s.startsWith("<")?s.indexOf('>')+1:0;
        String body=s.substring(split).strip(),out=convert(body,Config.setting("translate","lang"));
        return out.equals(body)?msg:msg.copy().append(Text.literal("  ↳ "+out).formatted(net.minecraft.util.Formatting.GRAY));
    }
    static boolean tab(int index,String text){
        String lower=text.toLowerCase(Locale.ROOT);
        return switch(index){
            case 1 -> lower.contains("whispers")||lower.contains("шепчет")||lower.contains("→")||lower.contains(" -> ");
            case 2 -> Friends.all().stream().anyMatch(n->lower.contains(n.toLowerCase(Locale.ROOT)));
            case 3 -> lower.contains(MinecraftClient.getInstance().getSession().getUsername().toLowerCase(Locale.ROOT));
            default -> true;
        };
    }
    private static String fav(MinecraftClient mc,String[] args){
        String op=args.length==0?"list":args[0],ip=Utility.server(mc);
        var list=new ArrayList<>(read("favorites").lines().toList());
        if(op.equals("add")||op.equals("del")){
            if(ip.isEmpty())return "Зайди на сервер";
            list.remove(ip);
            if(op.equals("add"))list.addFirst(ip);
            if(!store("favorites",String.join("\n",list)))return "Ошибка сохранения";
        }else if(op.equals("copy")&&args.length==2){
            int i=Integer.parseInt(args[1])-1;
            if(i<0||i>=list.size())return "Нет такого номера";
            mc.keyboard.setClipboard(list.get(i));return "Адрес скопирован";
        }
        var out=new StringJoiner("\n");
        for(int i=0;i<list.size();i++)out.add((i+1)+". "+list.get(i));
        return out.length()==0?".fav add / del / list / copy 1":out.toString();
    }
    private static String filter(String[] args){
        if(args.length>=2){
            String term=String.join(" ",Arrays.copyOfRange(args,1,args.length)).strip().toLowerCase(Locale.ROOT);
            if(!term.isBlank()&&args[0].equals("add")&&blocked.size()<64&&!blocked.contains(term))blocked.add(term);
            if(args[0].equals("del"))blocked.remove(term);
            if(!store("filter",String.join("\n",blocked)))return "Фильтр изменён только до перезапуска";
        }
        return blocked.isEmpty()?".filter add фраза / del фраза / list":String.join(" · ",blocked);
    }
    private static String calc(boolean brew,String[] args){
        if(args.length==0)return brew?".brew speed|strength|heal|night|fire|water|jump|regen|slowfall|invis 6":".craft torch|chest|rail|piston|tnt|bookshelf|ladder|hopper|arrow|bread|paper|rocket 64";
        int count=args.length>1?Integer.parseInt(args[1]):1;
        if(count<1||count>9999)return "Количество от 1 до 9999";
        if(brew){
            String item=switch(args[0]){
                case "speed"->"сахар";case "strength"->"огненный порошок";case "heal"->"сверкающий ломтик арбуза";
                case "night"->"золотая морковь";case "fire"->"лавовый крем";case "water"->"иглобрюх";
                case "jump"->"кроличья лапка";case "regen"->"слеза гаста";case "slowfall"->"мембрана фантома";
                case "invis"->"золотая морковь → маринованный паучий глаз";default->null;};
            if(item==null)return calc(true,new String[0]);
            int batches=(count+2)/3;
            return "Колбы с водой ×"+count+" · "+batches+" партий по ≤3 · на партию адский нарост → "+item+
                " · топливо ×"+((batches*(args[0].equals("invis")?3:2)+19)/20);
        }
        String recipe=switch(args[0]){
            case "torch"->"4 уголь:1 палка:1";case "chest"->"1 доски:8";case "rail"->"16 железо:6 палка:1";
            case "piston"->"1 доски:3 булыжник:4 железо:1 редстоун:1";case "tnt"->"1 порох:5 песок:4";
            case "bookshelf"->"1 доски:6 книги:3";case "ladder"->"3 палки:7";case "hopper"->"1 железо:5 сундук:1";
            case "arrow"->"4 кремень:1 палка:1 перо:1";case "bread"->"1 пшеница:3";case "paper"->"3 тростник:3";
            case "rocket"->"3 бумага:1 порох:1";default->null;};
        if(recipe==null)return calc(false,new String[0]);
        String[] parts=recipe.split(" ");int yield=Integer.parseInt(parts[0]),batches=(count+yield-1)/yield;
        StringJoiner out=new StringJoiner(" · ");out.add("Выход ×"+(yield*batches));
        for(int i=1;i<parts.length;i++){var pair=parts[i].split(":");out.add(pair[0]+" ×"+(Integer.parseInt(pair[1])*batches));}
        return out.toString();
    }
    static String command(MinecraftClient mc,String head,String[] args){
        String module=switch(head){
            case "find"->"finditem";case "craft"->"craftcalc";case "brew"->"brewcalc";case "tr"->"translate";
            case "fav"->"favservers";case "filter"->"wordfilter";case "route"->"routes";case "deaths"->"deathlog";
            case "note"->"srvnotes";case "stats"->"analytics";case "perf"->"profiler";default->null;};
        if(head.equals("kit"))return "Helper · Ctrl+S рюкзак / Ctrl+Shift+S сундук / Ctrl+Shift+1–3 сохранить / Ctrl+1–3 применить\n.photos · .find · .craft · .brew · .tr · .fav · .filter · .route · .deaths · .note · .stats · .perf";
        if(module==null)return null;
        if(!Config.get(module))return "Включи в Helper или введи ."+module+" on";
        if(Config.get("streamer")&&Set.of("fav","note","deaths","filter","tr").contains(head))return "Скрыто в Streamer Mode";
        String text=String.join(" ",args);
        try{
            return switch(head){
                case "find"->Pack.find(mc,text);case "craft","brew"->calc(head.equals("brew"),args);
                case "tr"->text.isBlank()?".tr follow me":convert(text,Config.setting("translate","lang"));
                case "fav"->fav(mc,args);case "filter"->filter(args);case "route"->Waypoints.route(mc,args);
                case "deaths"->read("death/"+server(mc)).isBlank()?"Нет записей":read("death/"+server(mc));
                case "note"->{
                    String key="note/"+server(mc);
                    if(!text.isBlank()&&!store(key,text.equals("clear")?"":text))yield "Ошибка сохранения";
                    yield read(key).isBlank()?".note текст · .note clear":read(key);
                }
                case "stats"->stats();default->perf();
            };
        }catch(NumberFormatException e){return "Укажи целое число";}
    }
}
