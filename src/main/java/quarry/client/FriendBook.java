package quarry.client;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;

/** Contact metadata stays local, even when sharing a Quarry profile. */
final class FriendBook {
    record Detail(String label,long addedAt) {
        String date(){
            if(addedAt<=0)return "Дата неизвестна";
            return java.time.Instant.ofEpochMilli(addedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
        }
    }
    private static Path path(){return Config.file().resolveSibling("quarry_contacts.json");}
    private static final Map<String,Detail> data=new TreeMap<>();
    static Detail get(String name){return data.getOrDefault(name.toLowerCase(Locale.ROOT),new Detail("",0));}
    static String clean(String s){
        String v=s.replaceAll("[\\p{C}§]","").strip();
        return v.substring(0,v.offsetByCodePoints(0,Math.min(32,v.codePointCount(0,v.length()))));
    }
    static Map<String,Detail> parse(JsonObject src){
        Map<String,Detail> result=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if(src.has("friends") && src.get("friends").isJsonArray())
            for(var el:src.getAsJsonArray("friends"))
                if(el.isJsonPrimitive() && el.getAsJsonPrimitive().isString() && el.getAsString().matches("[a-zA-Z0-9_]{1,16}"))
                    result.put(el.getAsString(),new Detail("",0));
        if(src.has("friendDetails") && src.get("friendDetails").isJsonObject()){
            for(var e:src.getAsJsonObject("friendDetails").entrySet()){
                if(!e.getKey().matches("[a-zA-Z0-9_]{1,16}") || !e.getValue().isJsonObject())continue;
                if(src.has("friends") && !result.containsKey(e.getKey()))continue;
                var o=e.getValue().getAsJsonObject();
                String label=o.has("label") && o.get("label").isJsonPrimitive()?clean(o.get("label").getAsString()):"";
                long added=0;
                try{added=o.get("addedAt").getAsLong();}catch(RuntimeException ignored){}
                result.put(e.getKey(),new Detail(label,added>0 && added<=System.currentTimeMillis()?added:0));
            }
        }
        if(result.size()>4096)throw new IllegalArgumentException();
        return result;
    }
    static void load(){
        if(Files.exists(path()))try{
            parse(Legacy.read(path())).forEach((n,d)->{if(Friends.all().contains(n))data.put(n,d);});
        }catch(Exception ex){Hud.notice("Не удалось прочитать метки друзей");}
    }
    static void update(String key,Detail detail)throws IOException{
        var next=new TreeMap<>(data);
        if(detail==null)next.remove(key);else next.put(key,detail);
        write(next);
    }
    private static void write(Map<String,Detail> next)throws IOException{
        BetaSystem.write(path(),new Gson().toJson(Map.of("friendDetails",next)));
        data.clear();data.putAll(next);
    }
    static void merge(Map<String,Detail> batch)throws IOException{
        var next=new TreeMap<>(data);
        var names=new TreeMap<String,String>();
        for(var e:batch.entrySet()){
            String key=e.getKey().toLowerCase(Locale.ROOT);
            var old=get(key);var in=e.getValue();
            next.put(key,new Detail(old.label.isEmpty()?in.label:old.label,old.addedAt>0?old.addedAt:in.addedAt));
            names.put(key,e.getKey());
        }
        if(next.size()>4096)throw new IOException();
        write(next);
        Friends.merge(names);
    }
}
