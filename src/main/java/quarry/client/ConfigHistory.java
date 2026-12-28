package quarry.client;

import java.util.ArrayDeque;
import com.google.gson.JsonObject;

/** Local, bounded snapshots. No network state or external account data. */
final class ConfigHistory {
    private static final ArrayDeque<JsonObject> past=new ArrayDeque<>();
    private static JsonObject current;
    static void remember(JsonObject next){
        if(current!=null && current.equals(next))return;
        if(current!=null){
            if(past.size()==20)past.removeLast();
            past.addFirst(current);
        }
        SessionTools.changed(current,next);current=next.deepCopy();
    }
    static int size(){return past.size();}
    static JsonObject get(int number){
        if(number<1||number>past.size())return null;
        return past.stream().skip(number-1).findFirst().orElseThrow().deepCopy();
    }
    static String command(String[] args)throws java.io.IOException{
        if(args.length==0){
            if(past.isEmpty())return "За эту сессию ещё нет изменений.";
            StringBuilder result=new StringBuilder(".history N для отката");
            int i=0;
            for(var entry:past){
                var diff=Profiles.diff(entry);
                result.append("\n").append(++i).append("  ").append(diff.isEmpty()?"Палитра или набор":diff.getFirst());
            }
            return result.toString();
        }
        var plan=get(Integer.parseInt(args[0]));
        if(plan==null)return "Выбери номер от 1 до "+size();
        BetaSystem.replace(plan);
        return "Настройки восстановлены. Предыдущее состояние доступно в Configs.";
    }
}
