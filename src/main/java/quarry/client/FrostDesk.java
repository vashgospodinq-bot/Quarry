package quarry.client;

import com.google.gson.*;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.Click;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Local data only. Links contain profile names and never session credentials. */
final class FrostDesk {
    static final String[][] ITEMS={
      {"Visuals","qmetal","Liquid Metal","Хром и отражение окружения на клинках"},
      {"Visuals","qflame","Real Fire","Языки пламени над огнём и кострами"},
      {"Visuals","qdrops","Water Droplets","Капли на предметах после выхода из воды"},
      {"Visuals","qgrass","Dynamic Grass","Расступается шейдерная трава рядом с игроком"},
      {"Visuals","qblast","Volumetric Explosions","Облако раскалённого газа и дыма по звуку взрыва"},
      {"Visuals","qshade","Enchanted Shadows","Цветная тень зачарованного дропа"},
      {"Visuals","qglass","Glass Caustics","Цветной свет под витражами"},
      {"Visuals","qweather","Infinity Weather","Атмосфера выбранной вселенной Infinity"},
      {"Visuals","qportal","Portal Vision","Глубина и звёзды в порталах Нижнего мира"},
      {"Interface","qitems","Living Inventory","Предметы плавно приподнимаются при наведении"},
      {"Interface","qbag","Inventory Snapshots","Последний инвентарь до смерти · .bagview"},
      {"Interface","qhud","HUD Profiles","Расстановка HUD для боя и полёта · .layout21"},
      {"Visuals","qmaterial","Quarry Workshop","Материал предметов · выбери отражение и преломление"}
    };
    static void settings(Map<String,List<Config.Setting>> map){
        map.put("qmaterial",List.of(
          new Config.Setting("surface","Материал",new String[]{"Кварц","Опал","Обсидиан","Золото"},0,3,1),
          new Config.Setting("shine","Отражение %",null,0,100,64),
          new Config.Setting("warp","Преломление %",null,0,100,46),
          new Config.Setting("emit","Свечение %",null,0,100,34),
          new Config.Setting("flow","Скорость %",null,0,200,70)));
    }
    private static String account(MinecraftClient mc){return mc.getSession().getUsername().toLowerCase(Locale.ROOT);}
    static String group(String n){return FieldKit.read("group21."+n.toLowerCase(Locale.ROOT));}
    private static String themeKey(MinecraftClient mc){return "theme21."+FieldKit.server(mc);}
    private static int baseTheme=-1,serverTheme=-1;
    static void connected(MinecraftClient mc,boolean joining){
        if(baseTheme>=0&&Config.theme()==serverTheme)Config.previewTheme(baseTheme);
        baseTheme=serverTheme=-1;held.clear();live=null;last=null;dead=false;
        if(!joining||BetaSystem.safe)return;
        String profile=FieldKit.read("cfg21."+account(mc));
        if(!profile.isEmpty())try{
            if(BetaSystem.names().contains(profile))BetaSystem.loadProfile(profile);
            else Hud.notice("Нет профиля "+profile);
        }catch(Exception e){Hud.notice("Не удалось загрузить "+profile);}
    }
    static void applyTheme(MinecraftClient mc){
        if(BetaSystem.safe)return;
        try{
            int id=Integer.parseInt(FieldKit.read(themeKey(mc)));
            if(id>=0&&id<=Config.CUSTOM){baseTheme=Config.theme();serverTheme=id;Config.previewTheme(id);}
        }catch(NumberFormatException ignored){}
    }
    static int globalTheme(int t){return baseTheme>=0&&t==serverTheme?baseTheme:t;}
    private static String save(String k,String v){return FieldKit.store(k,v)?v.isBlank()?"Привязка снята":"Сохранено":"Ошибка записи";}
    private static final class Stroke {long pressed,release;boolean down,used;}
    private static final Map<Integer,Stroke> held=new HashMap<>();
    private static String bindKey(int code){return "bind21."+code;}
    private static void action(int key,int slot){
        String[] ids=FieldKit.read(bindKey(key)).split(" ");
        if(ids.length!=3||ids[slot].equals("-"))return;
        for(var f:Config.FEATURES)if(f[1].equals(ids[slot])){
            Config.toggle(f[1]);Hud.notice(f[2]+(Config.saved(f[1])?"  +":"  −"));return;
        }
    }
    static boolean press(int key,boolean first){
        if(key<65||key>90||FieldKit.read(bindKey(key)).isEmpty()||BetaSystem.safe)return false;
        if(!first)return true;
        var s=held.computeIfAbsent(key,k->new Stroke());
        long now=System.nanoTime();
        if(s.release>0&&now-s.release>260000000L){action(key,0);s.release=0;}
        s.used=s.release!=0;s.pressed=now;s.down=true;s.release=0;
        if(s.used)action(key,2);
        return true;
    }
    static void release(int key){
        Stroke s=held.get(key);
        if(s==null||!s.down)return;
        s.down=false;
        if(!s.used){
            long now=System.nanoTime();
            if(now-s.pressed>=420000000L){action(key,1);s.used=true;}else s.release=now;
        }
    }
    private static ItemStack[] live,last;
    private static boolean dead;
    private static Screen requested;
    static void tick(MinecraftClient mc){
        if(mc.player==null){requested=null;held.clear();return;}
        if(requested!=null){Screen next=requested;requested=null;mc.setScreen(next);}
        if(mc.currentScreen!=null||!mc.isWindowFocused())held.clear();
        long now=System.nanoTime();
        for(var e:held.entrySet()){
            var s=e.getValue();int k=e.getKey();
            if(s.down&&GLFW.glfwGetKey(mc.getWindow().getHandle(),k)==0)release(k);
            if(s.down&&!s.used&&now-s.pressed>=420000000L){s.used=true;action(k,1);}
            if(s.release!=0&&now-s.release>260000000L){action(k,0);s.release=0;}
        }
        if(!Config.get("qbag")){live=null;last=null;return;}
        var p=mc.player;
        if(!p.isAlive()){
            if(!dead&&live!=null){last=live;live=null;Hud.notice("Инвентарь сохранён · .bagview");}
            dead=true;
        }else{
            dead=false;
            var inv=p.getInventory();if(live==null)live=new ItemStack[inv.size()];
            for(int k=0;k<live.length;k++)live[k]=inv.getStack(k).copy();
        }
    }
    static String command(MinecraftClient mc,String[] words)throws Exception{
        String cmd=words[0].toLowerCase(Locale.ROOT);
        String a=words.length>1?words[1]:"",b=words.length>2?words[2]:"";
        String val=a.equals("-")?"":a;
        switch(cmd){
          case "accountcfg":
            if(a.isEmpty())return ".accountcfg имя_профиля или -";
            if(!val.isBlank()&&!BetaSystem.names().contains(val))return "Сначала сохрани профиль в Configs";
            return save("cfg21."+account(mc),val);
          case "altgroup":
            Alts.list();if(!Alts.contains(a)||!b.matches("[a-zA-Zа-яА-ЯёЁ0-9_-]{1,18}"))return ".altgroup Ник Группа   /   - для снятия";
            return save("group21."+a.toLowerCase(Locale.ROOT),b.equals("-")?"":b);
          case "servertheme":
            if(a.equals("-")){String msg=save(themeKey(mc),"");if(baseTheme>=0)Config.previewTheme(baseTheme);baseTheme=serverTheme=-1;return msg;}
            return save(themeKey(mc),Integer.toString(Config.theme()));
          case "fusion":
            if(words.length!=4)return ".fusion основа HUD палитра";
            for(int i=1;i<4;i++)if(!BetaSystem.names().contains(words[i]))return "Не найден профиль "+words[i];
            var combo=SilkDesk.blend(SilkDesk.blend(BetaSystem.inspect(a),BetaSystem.inspect(b),1),BetaSystem.inspect(words[3]),2);
            requested=Hub.composite(combo);return "Сравни изменения перед применением";
          case "bind21":
            if(!a.matches("[A-Za-z]"))return ".bind21 G rain zoom infinity  /  .bind21 G -";
            int key=Character.toUpperCase(a.charAt(0));
            if(words.length==3&&b.equals("-"))return save(bindKey(key),"");
            if(words.length!=5)return "Укажи три ID для клика удержания и двойного клика";
            for(int j=2;j<5;j++){
               String id=words[j];
               if(!id.equals("-")&&Arrays.stream(Config.FEATURES).noneMatch(f->f[1].equals(id)))return "Нет модуля "+id;
            }
            return save(bindKey(key),String.join(" ",Arrays.copyOfRange(words,2,5)));
          case "layout21":
            if(!Set.of("combat","flight","normal").contains(a))return ".layout21 combat / flight / normal  ·  сохраняет текущую расстановку";
            layouts.remove(a);
            var layout=Config.snapshot();layout.keySet().removeIf(k->!k.startsWith("pos.")&&!k.startsWith("scale."));
            return save("layout21."+a,b.equals("-")?"":layout.toString());
          case "timeline":
            if(ConfigHistory.size()==0)return "За эту сессию изменений пока нет";
            requested=new Review(false);return "История настроек";
          case "bagview":
            if(last==null)return "Включи Inventory Snapshots до боя · снимки хранятся до выхода";
            requested=new Review(true);return "Снимок до смерти";
          default:return ".accountcfg  .altgroup  .servertheme  .fusion  .bind21  .layout21  .timeline  .bagview";
        }
    }
    private static final Map<String,JsonObject> layouts=new HashMap<>();
    static void drawHud(MinecraftClient mc,Runnable draw){
        if(!Config.get("qhud")||mc.player==null||mc.currentScreen!=null){draw.run();return;}
        String id=mc.player.isGliding()?"flight":Pvp.combatLeft()>0?"combat":"normal";
        JsonObject layout=layouts.computeIfAbsent(id,k->{
            try{return JsonParser.parseString(FieldKit.read("layout21."+k)).getAsJsonObject();}
            catch(Exception ignored){return new JsonObject();}
        });
        if(layout.size()==0){draw.run();return;}
        var pos=new HashMap<>(Config.HUD_POS);var scales=new HashMap<>(Config.HUD_SCALE);
        try{
            Config.HUD_POS.clear();Config.HUD_SCALE.clear();
            for(String k:layout.keySet()){
                if(k.startsWith("scale."))Config.HUD_SCALE.put(k.substring(6),Math.clamp(layout.get(k).getAsFloat(),.25f,4f));
                if(k.startsWith("pos.")&&k.endsWith(".x")){
                    String n=k.substring(4,k.length()-2);
                    if(layout.has("pos."+n+".y"))Config.HUD_POS.put(n,new double[]{layout.get(k).getAsDouble(),layout.get("pos."+n+".y").getAsDouble()});
                }
            }
            draw.run();
        }finally{
            Config.HUD_POS.clear();Config.HUD_POS.putAll(pos);Config.HUD_SCALE.clear();Config.HUD_SCALE.putAll(scales);
        }
    }
    private static final class Review extends Screen {
    private final ItemStack[] bag;
    private final List<JsonObject> history=new ArrayList<>();
    private final List<String> titles=new ArrayList<>();
    private int offset;
    private Review(boolean inventory){
        super(Text.literal(inventory?"Перед смертью":"История изменений"));
        bag=inventory?last:null;
        if(!inventory){
           var next=Config.snapshot();
           for(int i=1;i<=ConfigHistory.size();i++){
              var prev=ConfigHistory.get(i);history.add(prev);
              var diff=SilkDesk.compare(prev,next);
              titles.add(diff.isEmpty()?"Изменение профиля":diff.getFirst()+(diff.size()>1?"  +"+(diff.size()-1):""));
              next=prev;
           }
        }
    }
    private int x(){return width/2-137;}
    private int y(){return height/2-103;}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xb3070a18);
        int x=x(),y=y();
        LiquidUI.panel(g,x,y,274,206,15,0xee14172b);
        Ui.text(g,textRenderer,getTitle().getString(),x+14,y+14,-1,1.14f,true,false);
        if(bag!=null){
            for(int i=0;i<bag.length&&i<45;i++){
                int a=x+17+i%9*27,b=y+41+i/9*27;
                Ui.rrect(g,a,b,23,23,6,0x18ffffff);
                g.drawItem(bag[i],a+4,b+3);g.drawStackOverlay(textRenderer,bag[i],a+4,b+3);
                if(mx>=a&&mx<a+23&&my>=b&&my<b+23&&!bag[i].isEmpty())g.drawTooltip(textRenderer,bag[i].getName(),mx,my);
            }
        }else for(int i=0;i<6&&i+offset<history.size();i++){
            int a=y+35+i*24;
            Ui.rrect(g,x+10,a,254,21,6,my>=a&&my<a+21?0x559f78ee:0x16ffffff);
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,(i+offset+1)+"   "+titles.get(i+offset),236),x+18,a+7,-1,false);
        }
        Ui.draw(g,textRenderer,bag!=null?"Только просмотр  ·  Esc":"Нажми на строку для просмотра отката",x+14,y+185,0xffc5bcec,false);
    }
    @Override public boolean mouseClicked(Click click,boolean twice){
        int row=(int)click.y()-y()-35;
        if(bag==null&&click.button()==0&&click.x()>=x()+10&&click.x()<x()+264&&row>=0&&row<144&&row/24+offset<history.size()){
            client.setScreen(Hub.composite(history.get(row/24+offset)));return true;
        }
        return false;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        offset=Math.clamp(offset-(int)Math.signum(dy),0,Math.max(0,history.size()-6));return true;
    }
}
}
