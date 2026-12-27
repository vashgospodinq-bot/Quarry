package quarry.client;

import java.util.*;
import java.io.IOException;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import static java.lang.Math.*;

final class Deck extends Screen {
    private static final Map<Item,Integer> inventory=new LinkedHashMap<>();
    private static final ArrayDeque<String> log=new ArrayDeque<>();
    private static Object owner;
    private static String request;
    private static final String[] worldRows={"yearcycle season 0 4 Сезон","rain density 10 100 Осадки","silksky strength 10 100 Небо","volfog power 5 100 Туман","glasswater strength 10 100 Вода","saturation amount 0 200 Насыщенность","customtime hour 0 23 Время","shafts power 0 100 Лучи","exposure power 0 100 Экспозиция","meadowwind strength 10 100 Трава"};
    private static final String[] craftRows={"fxforge shape 0 3 Форма","fxforge r 25 350 Радиус","fxforge speed 0 300 Скорость","fxforge count 1 8 Лучи","fxforge tone 0 3 Палитра","nova124 speed 25 200 Печать","nova127 speed 25 200 Орбита","nova128 speed 25 200 Сетка","nova130 speed 25 200 Волна","nova131 speed 25 200 Луна"};
    private static final String[] cosmeticRows={"stylelab size 60 160 Размер","stylelab up -40 40 Высота","stylelab hue 0 360 Оттенок"};
    private final String mode;
    private final String[][] rows;
    private final String[] letters={"1234567890","QWERTYUIOP","ASDFGHJKL","ZXCVBNM"};
    private int selected=-1,held=-1;
    private String message="ЛКМ · выбрать   ПКМ · снять";
    private Deck(String key){
        super(Text.literal("Quarry / "+key));mode=key;
        String[] list=switch(key){case "worldfx"->worldRows;case "workshop"->craftRows;case "style"->cosmeticRows;default->new String[0];};
        rows=Arrays.stream(list).map(v->v.split(" ",5)).toArray(String[][]::new);
    }
    static boolean near(String hay,String term){
        if(term.length()<4||term.length()>36)return false;
        for(String s:hay.split("[^\\p{L}\\p{N}]+")){
            String a=s.length()>=term.length()?s:term,b=a==s?term:s;
            if(a.length()-b.length()>1)continue;
            int i=0;
            while(i<b.length()&&a.charAt(i)==b.charAt(i))i++;
            if(i==b.length()||a.substring(i+1).equals(b.substring(i+(a.length()==b.length()?1:0))))return true;
            if(a.length()==b.length()&&i+1<b.length()&&a.charAt(i)==b.charAt(i+1)&&a.charAt(i+1)==b.charAt(i)&&a.substring(i+2).equals(b.substring(i+2)))return true;
        }
        return false;
    }
    static String command(String cmd,String[] a)throws IOException{
        String id=switch(cmd){case "keys"->"keymap";case "tint"->"livecolor";case "worldfx"->"realitylab";case "style"->"stylelab";case "diff"->"comparepro";case "baglog"->"historybag";default->cmd;};
        if(cmd.equals("workshop")&&a.length==1&&(a[0].equals("on")||a[0].equals("off"))){
            if(Config.get(id)!=a[0].equals("on"))Config.toggle(id);
            return "Workshop "+a[0];
        }
        if(!Config.get(id))return "Сначала включи ."+id+" on";
        if(cmd.equals("baglog"))return log.isEmpty()?"Изменений нет":String.join("\n",log);
        if(cmd.equals("diff")){
            if(a.length<1)return ".diff профиль [ID модуля] [apply]";
            var profile=BetaSystem.inspect(a[0]);var merged=Config.snapshot();
            String filter=a.length>1?a[1]:"";var names=new ArrayList<String>();
            for(String[] f:Config.FEATURES){
                String k=f[1];if(!filter.isEmpty()&&!k.equalsIgnoreCase(filter))continue;
                boolean changed=false;
                for(String prop:profile.keySet())if((prop.equals(k)||prop.startsWith("s_"+k+"."))&&merged.has(prop)&&!merged.get(prop).equals(profile.get(prop))){
                    merged.add(prop,profile.get(prop).deepCopy());changed=true;
                }
                if(changed)names.add(f[2]+"  ["+k+"]");
            }
            if(names.isEmpty())return "Нет отличий или неверный ID";
            if(a.length==3&&a[2].equalsIgnoreCase("apply")&&!filter.isBlank()&&names.size()==1){
                BetaSystem.replace(merged);return "Перенесён "+names.getFirst();
            }
            return "Отличий "+names.size()+" · .diff "+a[0]+" ID apply\n"+String.join("\n",names.subList(0,min(10,names.size())));
        }
        request=cmd;return "Quarry · "+cmd;
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(owner!=p){inventory.clear();log.clear();owner=p;}
        if(p==null){request=null;return;}
        if(request!=null){mc.setScreen(request.equals("tint")?new PaletteScreen(null):new Deck(request));request=null;}
        if(!Config.get("historybag")){inventory.clear();log.clear();return;}
        if(p.age%6!=0||mc.isPaused())return;
        Map<Item,Integer> counts=new LinkedHashMap<>();var inv=p.getInventory();
        for(int i=0;i<inv.size();i++){
            var v=inv.getStack(i);if(!v.isEmpty())counts.merge(v.getItem(),v.getCount(),Integer::sum);
        }
        if(inventory.containsKey(Items.AIR)){
            var keys=new LinkedHashSet<>(counts.keySet());keys.addAll(inventory.keySet());
            for(Item k:keys){
                int n=counts.getOrDefault(k,0)-inventory.getOrDefault(k,0);
                if(n==0||k==Items.AIR)continue;
                log.addFirst((n>0?"+":"")+n+"  "+k.getDefaultStack().getName().getString());
                while(log.size()>12)log.removeLast();
            }
        }
        inventory.clear();inventory.putAll(counts);inventory.put(Items.AIR,0);
    }
    private int gap(){return max(13,min(23,(height-58)/max(1,rows.length)));}
    private int left(){return width-208;}
    private int keyAt(double x,double y){
        int left=width/2-115;
        for(int j=0;j<4;j++){
            int u=left+j*5,v=height/2-50+j*24;
            if(y>=v&&y<v+21&&x>=u&&x<u+letters[j].length()*23)return letters[j].charAt((int)(x-u)/23);
        }
        return -1;
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext g,int x,int y,float pt){}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        int ink=Config.uiAccent();
        if(mode.equals("keys")){
            Petal.shell(g,width/2-132,height/2-81,264,162,17,ink,240);
            int hover=keyAt(mx,my);
            Ui.draw(g,textRenderer,"Quarry   /   "+Utility.binds.getOrDefault(hover,"Binds"),width/2-114,height/2-67,-1,false);
            for(int j=0;j<4;j++)for(int i=0;i<letters[j].length();i++){
                int x=width/2-115+j*5+i*23,y=height/2-50+j*24,k=letters[j].charAt(i);
                Ui.rrect(g,x,y,21,21,6,k==selected?0xff328f78:k==hover?0xff575976:Utility.binds.containsKey(k)?ink:0x22ffffff);
                Ui.draw(g,textRenderer,String.valueOf((char)k),x+7,y+6,-1,false);
            }
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,message,230),width/2-113,height/2+56,0xffd6cafa,false);
            return;
        }
        int x=left();
        Petal.shell(g,x,8,202,rows.length*gap()+40,13,ink,237);
        Ui.draw(g,textRenderer,"Quarry   /   "+mode,x+12,19,-1,false);
        for(int j=0;j<rows.length;j++){
            var row=rows[j];int v=Config.setting(row[0],row[1]),lo=Integer.parseInt(row[2]),hi=Integer.parseInt(row[3]),y=36+j*gap();
            Ui.rrect(g,x+7,y,9,9,4,Config.get(row[0])?ink:0x30ffffff);
            Ui.text(g,textRenderer,row[4],x+21,y+1,-1,.8F,true,false);
            Ui.rrect(g,x+93,y+3,70,4,2,0x39ffffff);
            Ui.rrect(g,x+93,y+3,clamp((v-lo)*70/(hi-lo),0,70),4,2,ink);
            Ui.text(g,textRenderer,""+v,x+170,y+1,-1,.84F,false,false);
        }
    }
    private void slide(double x){
        var r=rows[held];int lo=Integer.parseInt(r[2]),hi=Integer.parseInt(r[3]);
        int n=lo+(int)round((hi-lo)*clamp((x-left()-93)/70.,0.,1.));
        if(!Config.get(r[0]))Config.toggle(r[0]);
        Config.setSettingQuiet(r[0],r[1],n);
    }
    @Override public boolean mouseClicked(Click c,boolean twice){
        if(mode.equals("keys")){
            int k=keyAt(c.x(),c.y());if(k<0)return false;
            if(c.button()==1){Utility.binds.remove(k);Utility.save();selected=-1;message="Назначение снято";}
            else if(Utility.binds.containsKey(k)){selected=k;message="Нажми новую свободную клавишу";}
            else message="Назначь функцию СКМ в меню";
            return true;
        }
        if(c.y()<36||c.x()<left()||c.x()>left()+202)return false;
        int row=(int)((c.y()-36)/gap());if(row>=rows.length)return false;
        if(c.x()<left()+90)Config.toggle(rows[row][0]);
        else {held=row;slide(c.x());}
        return true;
    }
    @Override public boolean mouseDragged(Click c,double dx,double dy){if(held<0)return false;slide(c.x());return true;}
    @Override public boolean mouseReleased(Click c){held=-1;return true;}
    @Override public void removed(){if(rows.length>0)Config.save();}
    @Override public boolean keyPressed(KeyInput k){
        if(selected<0||k.key()==256)return super.keyPressed(k);
        if(k.key()<32||k.key()>=340||Utility.binds.containsKey(k.key())){message="Клавиша занята или недоступна";return true;}
        String id=Utility.binds.remove(selected);if(id!=null)Utility.binds.put(k.key(),id);
        selected=-1;Utility.save();message="Готово";return true;
    }
}
