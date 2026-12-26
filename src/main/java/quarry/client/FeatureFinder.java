package quarry.client;

import java.util.*;
import java.util.function.Predicate;

/** Local search over the loaded feature catalogue, with common player descriptions. */
final class FeatureFinder {
    private static final Map<String,String> aliases=Map.ofEntries(
        Map.entry("rain","мокрый пол вода лужи рябь капли земле дождь"),
        Map.entry("yearcycle","снег сугробы метель хлопья весна осень зима зиму снежинки"),
        Map.entry("lensrain","капли стекло экран камера дождик"),
        Map.entry("jumpcircles","круги кольца прыгаю прыжке прыжка ногами"),
        Map.entry("target_esp","цель противник враг обводка кружится карты скан игрока ромб уголки маятник вращается pendulum"),
        Map.entry("hands","рука руки руке размер положение предметов"),
        Map.entry("weaponglow","меч светится светятся свечение контур оружие"),
        Map.entry("trail","след шлейф бегу спиной персонажем"),
        Map.entry("soultrail","копии двойники призраки бегу след игрока"),
        Map.entry("stepfx","частицы бегу ногами шаги сердечки"),
        Map.entry("christmas","снег снежинки гирлянда новый год шапка санты"),
        Map.entry("hud_graph","график фпс задержка пинг"),
        Map.entry("hud_watermark","логотип ватермарка надпись quarry"),
        Map.entry("scorestyle","таблица сбоку справа очки скорборд"),
        Map.entry("packstyle","фон слоты инвентарь инвентаря"),
        Map.entry("fulltab","список игроков таб"),
        Map.entry("nametags","ники головами броня надпись"));
    static String searchAliases(String key){ return aliases.getOrDefault(key, ""); }
    private static String norm(String s){
        return s.toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("[^а-яa-z0-9]+"," ").strip();
    }
    static List<String[]> find(String text,Predicate<String> enabled){
        String q=norm(text);
        Set<String> words=new HashSet<>();
        for(String w:q.split(" ")){
            if(w.length()<3 || w.matches("выкл.*|откл.*|вкл.*|убер.*|убра.*|най.*|помн.*|функц.*|скро.*|наз[ыв].*|показ.*|меша.*|меня|мне|как|это|что|где|когда|при|под|над|для|котор.*|эффект.*|пожалуйста|хочу|кфг|конфиг.*"))continue;
            words.add(w);
        }
        record Match(String[] feature,int score){}
        var matches=new ArrayList<Match>();
        for(var f:Config.FEATURES){
            if(!enabled.test(f[1]))continue;
            String title=norm(f[2]), desc=norm(f[3]), extra=aliases.getOrDefault(f[1],"");
            int score=(" "+q+" ").contains(" "+title+" ")?25:0;
            for(String w:words){
                String prefix=" "+w.substring(0,Math.min(5,w.length()));
                if((" "+title).contains(prefix))score+=6;
                if((" "+extra).contains(prefix))score+=5;
                if((" "+desc).contains(prefix))score+=3;
            }
            if(score>0)matches.add(new Match(f,score));
        }
        matches.sort(Comparator.comparingInt(Match::score).reversed());
        return matches.stream().limit(3).map(Match::feature).toList();
    }
}
