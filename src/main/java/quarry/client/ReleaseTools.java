package quarry.client;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class ReleaseTools {
    private static final String[] groups={"Осадки и поверхности","Ближняя погода","Шторм и бой","Ландшафт"};
    private static final double[] costs=new double[groups.length];
    static long sample(){return Config.get("profiler")?System.nanoTime():0;}
    static void finish(int i,long start){
        if(start!=0)costs[i]+=.06*((System.nanoTime()-start)*1e-6-costs[i]);
    }
    static String doctor(){
        if(!Config.get("profiler"))return "Включи FPS Doctor и повтори .perf";
        int peak=0;
        for(int i=1;i<costs.length;i++)if(costs[i]>costs[peak])peak=i;
        return String.format(Locale.ROOT,"CPU за кадр · погода %.2f мс, хлопья %.2f, бой %.2f, ландшафт %.2f. Больше всего — %s.",
            costs[0],costs[1],costs[2],costs[3],groups[peak])+" "+switch(peak){
                case 0->"Уменьши дальность Rain и отключи отражения.";
                case 1->"Снизь Quality в Cinematic Seasons.";
                case 2->"Проверь Lightning Storm и объёмные косметические эффекты.";
                default->"Снизь плотность тумана и число эффектов окружения.";
            };
    }
    static List<String> diff(JsonObject a,JsonObject b){
        var changes=new ArrayList<String>();
        var keys=new TreeSet<>(a.keySet());keys.addAll(b.keySet());
        Map<String,String> modules=new HashMap<>();
        for(String[] f:Config.FEATURES)modules.put(f[1],f[2]);
        for(String key:keys){
            if(Objects.equals(a.get(key),b.get(key)))continue;
            if(modules.containsKey(key))changes.add(modules.get(key));
            else if(key.startsWith("s_")&&key.contains(".")){
                int dot=key.indexOf('.');
                String id=key.substring(2,dot);
                if(modules.containsKey(id))changes.add(modules.get(id)+" · "+key.substring(dot+1));
            }else if(key.equals("theme")||key.startsWith("stop")||key.startsWith("hud_"))changes.add(key);
        }
        return changes;
    }
    static String compare(String[] args)throws IOException{
        if(args.length<1||args.length>3)return ".compare профиль [второй_профиль] [страница]";
        var a=BetaSystem.inspect(args[0]);
        var b=args.length>1?BetaSystem.inspect(args[1]):Config.snapshot();
        var d=diff(a,b);
        if(d.isEmpty())return "Проверенные модули, параметры и тема совпадают.";
        int pages=(d.size()+7)/8;
        int page=args.length==3?Math.clamp(Integer.parseInt(args[2]),1,pages):1;
        return "Config Compare · "+d.size()+" отличий · "+page+"/"+pages+"\n"+String.join("\n",d.subList(8*(page-1),Math.min(d.size(),8*page)));
    }
    private static Path path(String key){return Config.file().getParent().resolve("quarry_beta").resolve(key+".json");}
    private static boolean pending,started;
    static void startup(){
        try{
            var active=path("session-start");
            if(Files.isRegularFile(active)){
                BetaSystem.write(path("recovery"),Config.read(active).toString());
                pending=true;
            }
            BetaSystem.write(active,Config.snapshot().toString());started=true;
        }catch(IOException|RuntimeException ignored){}
    }
    static void notifyRecovery(){
        if(pending){pending=false;Hud.notice("Прошлый сеанс прерван · .recover для просмотра");}
    }
    static void clean(){
        if(started)try{Files.deleteIfExists(path("session-start"));}catch(IOException ignored){}
    }
    static String recover(String[] args)throws IOException{
        if(!Files.isRegularFile(path("recovery")))return "Нет снимка прерванного сеанса.";
        var a=Config.read(path("recovery"));
        if(args.length!=1||!args[0].equals("apply"))return "Снимок начала прерванного сеанса · "+diff(a,Config.snapshot()).size()+" отличий. Восстановить — .recover apply";
        BetaSystem.replace(a);
        return "Настройки восстановлены. Откат доступен в Configs.";
    }
}
