package quarry.client;

import java.util.*;
import java.util.regex.*;
import com.google.gson.JsonObject;

/** Only return a proposal for a single unambiguous setting. */
final class AssistSettings {
    private static final Pattern VALUE=Pattern.compile("(?<![\\p{L}\\d])(-?\\d{1,4})(?![\\p{L}\\d])");
    private static String translate(String q){
        return q.replaceAll("красн[а-я]*","red").replaceAll("голуб[а-я]*|бирюз[а-я]*","cyan")
            .replaceAll("бел[а-я]*","white").replaceAll("черн[а-я]*","black").replaceAll("радужн[а-я]*|радуг[а-я]*","rainbow")
            .replaceAll("золот[а-я]*","gold").replaceAll("голограмм[а-я]*","hologram").replace("кракен","kraken")
            .replace("цепи","chains").replace("змея","serpent").replace("затмение","eclipse").replace("скан","scan");
    }
    static JsonObject propose(String q){
        if(!q.matches(".*(сделай|поставь|установи|поменяй|измени|выбери|задай|режим|стиль|цвет|яркость|дальность|плотность|размер|ширина|скорость).*"))return null;
        String id=null;
        int longest=0;
        for(var f:Config.FEATURES){
            String title=f[2].toLowerCase(Locale.ROOT);
            if(title.length()>longest && q.contains(title)){id=f[1];longest=title.length();}
        }
        if(id==null){
            if(q.contains("дожд"))id="rain";
            else if(q.contains("таргет"))id="target_esp";
            else if(q.contains("убийств")||q.contains("килл"))id="killfx";
            else if(q.contains("свечен")&&q.contains("меч"))id="weaponglow";
            else if(q.contains("снег"))id="christmas";
        }
        if(id==null||!Config.SETTINGS.containsKey(id)||!visual(id))return null;
        String words=" "+translate(q).replaceAll("[^a-zа-я0-9]+"," ")+" ";
        Matcher m=VALUE.matcher(q);
        String result=null;
        int value=0;
        for(var s:Config.SETTINGS.get(id)){
            Integer n=null;
            if(s.choices()!=null){
                for(int j=0;j<s.choices().length;j++){
                    String option=s.choices()[j].toLowerCase(Locale.ROOT);
                    if(option.equals("on")||option.equals("off")||option.isBlank())continue;
                    if(words.contains(" "+option+" ")){
                        if(n!=null)return null;
                        n=j;
                    }
                }
            }else{
                boolean match=words.contains(" "+s.key().toLowerCase(Locale.ROOT)+" ")||switch(s.key()){
                    case "distance"->q.contains("дальн");
                    case "density"->q.contains("плотн")||q.contains("густот");
                    case "wet"->q.contains("мокр")||q.contains("луж");
                    case "ripples"->q.contains("ряб")||q.contains("волн");
                    case "size"->q.contains("размер");
                    case "speed"->q.contains("скорост");
                    case "strength","power"->q.contains("сил")||q.contains("интенсив");
                    case "width"->q.contains("ширин")||q.contains("толщин");
                    default->false;
                };
                if(match&&m.reset().find()){
                    n=Integer.parseInt(m.group(1));
                    if(n<s.min()||n>s.max()||m.find())return null;
                }
            }
            if(n!=null){
                if(result!=null)return null;
                result="s_"+id+"."+s.key();value=n;
            }
        }
        if(result==null)return null;
        var plan=Config.snapshot();
        plan.addProperty(result,value);
        return plan;
    }
    private static boolean visual(String id){
        for(var f:Config.FEATURES)if(f[1].equals(id))return f[0].equals("Visuals")||f[0].equals("New")||f[0].equals("Interface");
        return false;
    }
}
