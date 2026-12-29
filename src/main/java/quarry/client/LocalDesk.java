package quarry.client;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import com.google.gson.JsonObject;

public final class LocalDesk {
    private static Object requestedIn;
    public static boolean capturing(){return capture>0;}
    public static void finishWorld(){
        if(capture<=0)return;
        var mc=MinecraftClient.getInstance();
        if(mc.world!=requestedIn||mc.currentScreen!=null||mc.player==null){cancel(mc);return;}
        if(capture!=2)return;
        capture=1;
        net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(mc.runDirectory,mc.getFramebuffer(),msg->mc.execute(()->mc.inGameHud.getChatHud().addMessage(msg)));

    }
    private static void cancel(MinecraftClient mc){
        mc.options.hudHidden=prior;capture=0;requestedIn=null;
    }
    private static final Map<String,String> chests=new LinkedHashMap<>();
    private static Object connection;
    private static int ticks,capture;
    private static boolean prior;
    private static long pending;
    private static String location;
    static void touch(MinecraftClient mc,net.minecraft.util.math.BlockPos pos){
        pending=System.nanoTime()+1800000000L;
        location=mc.world.getRegistryKey().getValue().getPath()+" "+pos.toShortString();
    }
    static void tick(MinecraftClient mc){
        if(capture==1)cancel(mc);
        if(capture>0&&(mc.currentScreen!=null||mc.world!=requestedIn||mc.player==null))cancel(mc);
        if(connection!=mc.getNetworkHandler()){connection=mc.getNetworkHandler();chests.clear();location=null;}
        if(mc.player==null||!Config.get("stockbook")||Config.get("streamer"))return;
        if(!(mc.player.currentScreenHandler instanceof GenericContainerScreenHandler h)){
            if(System.nanoTime()>pending)location=null;
            return;
        }
        if(location==null||++ticks%6!=0)return;
        var counts=new TreeMap<String,Integer>();
        for(int j=0;j<h.getRows()*9;j++)add(counts,h.getSlot(j).getStack());
        chests.put(location,counts.toString());
        if(chests.size()>32)chests.remove(chests.keySet().iterator().next());
    }
    static boolean cleanShot(MinecraftClient mc){
        if(mc.currentScreen!=null||mc.player==null||!Config.get("cleanshot"))return false;
        if(capture==0){prior=mc.options.hudHidden;mc.options.hudHidden=true;requestedIn=mc.world;capture=2;}
        return true;
    }
    private static void add(Map<String,Integer> m,ItemStack s){
        if(!s.isEmpty())m.merge(s.getName().getString(),s.getCount(),Integer::sum);
    }
    private static void countBox(List<ItemStack> keys,List<Integer> amounts,ItemStack box,int sign){
        for(var item:box.get(DataComponentTypes.CONTAINER).iterateNonEmpty()){
            int i=0;while(i<keys.size()&&!ItemStack.areItemsAndComponentsEqual(item,keys.get(i)))i++;
            if(i==keys.size()){keys.add(item);amounts.add(0);}
            amounts.set(i,amounts.get(i)+sign*item.getCount());
        }
    }
    private static boolean layoutKey(String key){
        return key.startsWith("ink.")||key.startsWith("scale.")||key.startsWith("pos.")||key.startsWith("s_hudscale.");
    }
    static String command(MinecraftClient mc,String head,String[] args)throws IOException{
        switch(head){
            case "layout":{
                var win=mc.getWindow();
                var path=Config.file().resolveSibling("quarry-layout-"+win.getScaledWidth()+"x"+win.getScaledHeight()+".json");
                if(args.length!=1)return ".layout save / load";
                var current=Config.snapshot();
                if(args[0].equals("save")){
                    current.keySet().removeIf(k->!layoutKey(k));
                    current.addProperty("theme",Config.theme());
                    BetaSystem.write(path,current.toString());return "Сохранено · "+path.getFileName();
                }
                if(!args[0].equals("load")||!Files.isRegularFile(path))return "Нет сохранённой раскладки этого разрешения";
                var src=Config.read(path);current.keySet().removeIf(LocalDesk::layoutKey);
                for(var k:src.keySet())if(layoutKey(k))current.add(k,src.get(k));
                BetaSystem.replace(current);return "Раскладка восстановлена";
            }
            case "boxes":{
                if(mc.player==null)return "Зайди в мир";
                var a=mc.player.getMainHandStack();var b=mc.player.getOffHandStack();
                if(!a.contains(DataComponentTypes.CONTAINER)||!b.contains(DataComponentTypes.CONTAINER))return "Возьми по шалкеру в каждую руку";
                List<ItemStack> keys=new ArrayList<>();List<Integer> counts=new ArrayList<>();
                countBox(keys,counts,a,1);countBox(keys,counts,b,-1);
                var diff=new ArrayList<String>();
                for(int i=0;i<keys.size();i++)if(counts.get(i)!=0){
                    var item=keys.get(i);
                    String detail=item.isDamageable()?" (износ "+item.getDamage()+")":"";
                    for(var e:item.getEnchantments().getEnchantments())detail+=" · "+e.value().description().getString()+" "+item.getEnchantments().getLevel(e);
                    diff.add(item.getName().getString()+detail+" "+(counts.get(i)>0?"+":"")+counts.get(i));
                }
                return diff.isEmpty()?"Содержимое совпадает с учётом свойств":"Основная минус вторая · "+String.join(", ",diff);
            }
            case "stock":{
                if(Config.get("streamer"))return "Скрыто";
                String term=String.join(" ",args).toLowerCase(Locale.ROOT);
                return chests.entrySet().stream().filter(e->e.getValue().toLowerCase(Locale.ROOT).contains(term)).limit(6)
                    .map(e->e.getKey()+" · "+e.getValue()).reduce((a,b)->a+"\n"+b).orElse("Включи Storage Journal и открой сундук");
            }
            case "audit":{
                var loader=net.fabricmc.loader.api.FabricLoader.getInstance();
                List<String> issues=new ArrayList<>();
                if(loader.isModLoaded("iris"))issues.add("Обнаружен Iris Shaders · при проблемах с глубиной сравни картинку без внешнего шейдерпака");
                if(loader.isModLoaded("sodium")&&Config.get("habitatfx"))issues.add("Sodium · для проверки шейдеров Quarry запусти .warmup");
                if(Config.get("surfacefx")&&Config.get("screenreflect"))issues.add("Двойные отражения на воде · оставь Water Studio");
                for(var bind:Utility.binds.entrySet())for(var key:mc.options.allKeys)
                    if(key.matchesKey(new net.minecraft.client.input.KeyInput(bind.getKey(),0,0)))issues.add(bind.getValue()+" ↔ "+key.getBoundKeyLocalizedText().getString());
                for(String s:List.of("prismforge","glintfx","portalhands","liquidglass","crystalweapons","galaxyhand"))
                    if(Config.get("bladecraft")&&Config.get(s))issues.add("Blade Temper перекрывает "+s+" на оружии");
                if(Config.get("weatherscape")&&!Config.get("rain"))issues.add("Капли на окнах зависят от погоды мира");
                if(Config.get("fpsbudget")&&Config.get("optimize"))issues.add("Действуют два лимита эффектов");
                return issues.isEmpty()?"Известных пересечений нет":String.join("\n",issues);
            }
            case "undo":return ConfigHistory.command(new String[]{"1"});
            default:return ".layout · .audit · .undo · .boxes · .stock";
        }
    }
}
