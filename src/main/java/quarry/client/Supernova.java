package quarry.client;

import java.nio.ByteBuffer;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.ScreenshotRecorder;
import static java.lang.Math.*;

final class Supernova {
    static final String[][] ITEMS={
      {"Visuals","snworld","Atmosphere Lab","Рассеяние света и облачные тени"},
      {"Visuals","sngrade","Film Lab","Кривые цвета и зерно · .nova"},
      {"Visuals","snblade","Forge Lab","Материал клинка и нагрев от ударов"},
      {"Visuals","snfight","Combat Dynamics","Искры и ударные волны"},
      {"Visuals","snfinish","Finale Lab","Анимация победы по ключевым кадрам"},
      {"Visuals","sncloth","Silk Studio","Динамическая накидка и пряди волос"},
      {"Interface","snhud","HUD Canvas","Свои строки с данными · .nova hud"},
      {"Visuals","snphoto","Photo Lens","Оптика и кадрирование · .nova photo"},
      {"Visuals","snparticles","Volume Dust","Плавающие пылинки с глубиной"},
      {"Visuals","snocean","Ocean Surface","Волны и пена над открытой водой"},
      {"Visuals","snmini","Tilt Shift","Миниатюра с наклоном плоскости фокуса"},
      {"Visuals","snink","Gouache","Живописные мазки по контурам мира"},
      {"Visuals","sndetail","Micro Contrast","Объём фактур без резких ореолов"},
      {"Visuals","snred","Film Halation","Рыжая кайма вокруг яркого света"},
      {"Visuals","snchroma","Color Key","Один цвет на монохромном фоне"},
      {"Visuals","snduo","Duotone","Раздельные оттенки света и теней"}
    };
    static final String[] names={"Атмосфера","Цветокор","Оружие","Бой","Победа","Ткань","Мой HUD","Объектив","Частицы","Океан","Миниатюра","Гуашь","Фактура","Плёнка","Акцент","Два тона"};
    static Config.Setting opt(String key,String label,int def){return new Config.Setting(key,label,null,0,100,def);}
    static Config.Setting pick(String key,String label,String... values){return new Config.Setting(key,label,values,0,values.length-1,0);}
    static void settings(Map<String,List<Config.Setting>> m){
        m.put("snmini",List.of(opt("power","Размытие",74),opt("level","Линия фокуса",50),opt("span","Ширина",32),opt("tilt","Наклон",50)));
        m.put("snink",List.of(opt("power","Краска",86),opt("size","Мазок",54),opt("edge","Контуры",67),opt("paper","Бумага",37)));
        m.put("sndetail",List.of(opt("power","Рельеф",52),opt("size","Радиус",44),opt("limit","Защита границ",74),opt("noise","Порог",27)));
        m.put("snred",List.of(opt("power","Сила",68),opt("size","Радиус",46),opt("limit","Порог света",58),opt("warm","Оттенок",41)));
        m.put("snchroma",List.of(opt("power","Обесцвечивание",100),opt("hue","Цвет",75),opt("span","Допуск",19),opt("boost","Усиление",42)));
        m.put("snduo",List.of(opt("power","Смешивание",74),opt("dark","Тени",69),opt("bright","Свет",9),opt("balance","Баланс",49)));
        m.put("snworld",List.of(opt("sky","Рассеяние",56),opt("haze","Воздух",23),opt("shadow","Облачные тени",54),opt("sun","Свет",62),opt("speed","Ветер",36)));
        m.put("sngrade",List.of(opt("white","Теплота",55),opt("tint","Тон теней",61),opt("sat","Насыщенность",57),opt("curve","Контраст",58),opt("fade","Матовый чёрный",9),opt("grain","Зерно",12)));
        m.put("snblade",List.of(pick("metal","Материал","Сталь","Дамаск","Обсидиан","Лёд","Расплав"),opt("amount","Покрытие",64),opt("heat","Накал",89),opt("trail","Лента",60),opt("chain","Цепочка",48),opt("glint","Чары",66)));
        m.put("snfight",List.of(opt("sparks","Искры",63),opt("shatter","Осколки",72),opt("shock","Импульс",42),opt("gust","Порыв",48),opt("weight","Гравитация",61)));
        m.put("snfinish",List.of(pick("form","Форма","Салют","Спираль","Корона","Водопад"),opt("duration","Длительность",44),opt("a","0%  ·  радиус",5),opt("b","33%  ·  радиус",86),opt("c","67%  ·  радиус",55),opt("d","100%  ·  радиус",94),opt("bend","Линза",55)));
        m.put("sncloth",List.of(pick("fabric","Материал","Атлас","Шахматы","Север","Искра","Сетка"),opt("hue","Цвет",72),opt("shine","Блеск",48),opt("size","Накидка",81),opt("hair","Пряди",0),opt("wave","Гибкость",65)));
        m.put("snhud",List.of(pick("slot","Строка","Первая","Вторая","Третья"),opt("x","По горизонтали",48),opt("y","По вертикали",7),opt("font","Масштаб",45),opt("alpha","Плотность",79)));
        m.put("snphoto",List.of(opt("edge","Виньетка",46),opt("focus","Фокус",27),opt("bars","Каше",32),opt("bloom","Ореол",28),pick("grid","Направляющие","Нет","Трети","Центр","Золотое сечение"),pick("timer","Таймер","Сразу","3 с","5 с","10 с")));
        m.put("snparticles",List.of(opt("count","Плотность",53),opt("size","Размер",34),opt("wind","Ветер",26),opt("hue","Цвет",12)));
        m.put("snocean",List.of(opt("wave","Волнение",55),opt("foam","Пена",46),opt("light","Отблеск",66)));
    }
    static int v(int i,String key){return Config.setting(ITEMS[i][1],key);}
    static boolean on(int i){return Config.get(ITEMS[i][1]);}
    static float f(int i,String key){return on(i)?v(i,key)*.01f:0;}
    static int hue(int i){return java.awt.Color.HSBtoRGB(v(i,"hue")*.01f,.62f,1);}
    static float curve(double q){
        double u=clamp(q,0,1)*3;int k=min(2,(int)u);
        float t=(float)(u-k);
        return (v(4,"abcd".substring(k,k+1))+(v(4,"abcd".substring(k+1,k+2))-v(4,"abcd".substring(k,k+1)))*t*t*(3-2*t))*.01f;
    }
    static boolean darkroom(){for(int i=10;i<16;i++)if(on(i))return true;return false;}
    static float mist25(){
        if(Habitat.season()==4)return Config.setting("yearcycle","whiteout")*.01f;
        return Config.get("rain")?-Config.setting("rain","downpour")*.01f:0;
    }
    static boolean post(){return mist25()!=0||darkroom()||on(0)||on(1)||on(7)||NovaPhysics.power()>0;}
    static void write(ByteBuffer b,MinecraftClient mc){
        for(int i=10;i<16;i++){
            boolean enabled=on(i);
            for(var s:Config.SETTINGS.get(ITEMS[i][1]))b.putFloat(enabled?v(i,s.key())*.01f:0);
        }
        float split=mc.currentScreen instanceof NovaLab lab&&lab.page>=10?lab.split:0;
        b.putFloat(split).putFloat(darkroom()?1:0).putFloat(mist25()).putFloat((float)Rain.windX);
        b.putFloat(f(0,"sky")).putFloat(f(0,"haze")).putFloat(f(0,"shadow")).putFloat(f(0,"sun"));
        b.putFloat(f(1,"white")-fifty(1)).putFloat(f(1,"tint")-fifty(1)).putFloat(f(1,"sat")-fifty(1)).putFloat(f(1,"curve")-fifty(1));
        b.putFloat(f(1,"fade")).putFloat(f(1,"grain")).putFloat(f(7,"edge")).putFloat(f(7,"bars"));
        b.putFloat(f(0,"speed")).putFloat(NovaPhysics.power()).putFloat(f(7,"bloom")).putFloat(f(7,"focus"));
    }
    static float fifty(int i){return on(i)?.5f:0;}
    private static int request=-1;
    private static long deadline;
    private static int clean;
    private static boolean hidden;
    private static Object photoWorld;
    static String command(String[] args){
        String op=args.length==0?"":args[0];
        if(op.equals("text")){
            if(args.length<3||!args[1].matches("[123]"))return ".nova text 1 {fps} FPS · {hp} HP";
            String line=String.join(" ",Arrays.copyOfRange(args,2,args.length));
            if(line.length()>100)return "До 100 символов";
            return FieldKit.store("canvas."+args[1],line)?"Строка сохранена":"Ошибка записи";
        }
        if(op.equals("shot")){photo();return "Снимок запланирован";}
        request=switch(op){case "film"->10;case "hud"->6;case "photo"->7;case "kill"->4;case "fabric"->5;default->0;};
        return "Supernova";
    }
    static void photo(){
        var mc=MinecraftClient.getInstance();if(mc.world==null||clean!=0)return;
        deadline=System.nanoTime()+new int[]{0,3,5,10}[v(7,"timer")]*1000000000L;
        photoWorld=mc.world;
    }
    static void tick(MinecraftClient mc){
        if(request>=0&&mc.player!=null&&mc.currentScreen==null){
            var lab=new NovaLab(null);lab.page=request;request=-1;mc.setScreen(lab);
        }
        if(deadline==0)return;
        if(mc.world!=photoWorld||mc.player==null||mc.player.isDead()||!mc.isWindowFocused()){
            if(clean!=0)mc.options.hudHidden=hidden;
            clean=0;deadline=0;photoWorld=null;return;
        }
        if(mc.currentScreen!=null){
            if(clean!=0){mc.options.hudHidden=hidden;clean=0;}
            if(!(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)){deadline=0;photoWorld=null;}
            return;
        }
        if(System.nanoTime()<deadline)return;
        if(clean==0){hidden=mc.options.hudHidden;mc.options.hudHidden=true;clean=1;return;}
        if(++clean<5)return;
        try{ScreenshotRecorder.saveScreenshot(mc.runDirectory,mc.getFramebuffer(),m->mc.execute(()->Hud.notice(m.getString())));}
        finally{mc.options.hudHidden=hidden;clean=0;deadline=0;photoWorld=null;}
    }
    static String line(MinecraftClient mc,int i){
        String text=FieldKit.read("canvas."+i);
        if(text.isBlank())text=i==1?"{fps} FPS  ·  {hp} HP":"-";
        return format(mc,text);
    }
    static String format(MinecraftClient mc,String text){
        if(text.equals("-")||mc.player==null||Config.get("streamer"))return "";
        var p=mc.player;
        return text.replace("{fps}",""+mc.getCurrentFps()).replace("{hp}",""+(int)ceil(p.getHealth()))
            .replace("{xyz}",p.getBlockX()+" "+p.getBlockY()+" "+p.getBlockZ()).replace("{combo}",""+Combat.combo)
            .replace("{name}",p.getName().getString()).replace("{speed}",String.format(Locale.ROOT,"%.1f",20*sqrt(p.getVelocity().horizontalLengthSquared())));
    }
    static void hud(DrawContext g,MinecraftClient mc,int w,int h){
        if(mc.currentScreen!=null||mc.player==null)return;
        if(on(7)&&v(7,"grid")>0){
            int grid=v(7,"grid");double part=grid==1?1./3:grid==2?.5:.382;
            for(double a:new double[]{part,1-part}){
                int x=(int)(w*a),y=(int)(h*a);g.fill(x,0,x+1,h,0x55ffffff);g.fill(0,y,w,y+1,0x55ffffff);
                if(grid==2)break;
            }
        }
        if(deadline!=0)g.drawCenteredTextWithShadow(mc.textRenderer,"•  "+max(0,(int)ceil((deadline-System.nanoTime())*1e-9)),w/2,16,-1);
        if(!on(6))return;
        float sc=.62f+f(6,"font")*.87f;
        int y=round(f(6,"y")*max(0,h-round(sc*60)));
        for(int j=1;j<=3;j++){
            String s=line(mc,j);if(s.isBlank())continue;
            s=Ui.trim(mc.textRenderer,s,max(8,(int)(w/sc)-24));
            int span=Ui.w(mc.textRenderer,s)+16,x=round(f(6,"x")*max(0,w-round(span*sc)));
            var m=g.getMatrices();m.pushMatrix();m.translate(x,y);m.scale(sc,sc);
            int a=round(255*f(6,"alpha"));
            if(Look.id()>=8)Look.panel(g,0,0,span,18,8,a,.56f);else Ui.rrect(g,0,0,span,18,7,(a<<24)|0x0d1120);
            Ui.draw(g,mc.textRenderer,s,8,5,-1,false);m.popMatrix();y+=round(20*sc);
        }
    }
}
