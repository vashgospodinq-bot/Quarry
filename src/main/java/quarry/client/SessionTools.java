package quarry.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import com.google.gson.JsonObject;

final class SessionTools {
    private static final Deque<String> changes=new ArrayDeque<>();
    private static final Map<String,String> layerIds=new HashMap<>();
    static boolean hidden(String id){
        int n=Config.inks.getOrDefault(layerIds.computeIfAbsent(id,k->"layer."+k),0);
        return n>0&&Config.inks.getOrDefault("hide."+n,0)==1;
    }
    static String layer(String[] args){
        if(args.length<1||args[0].length()!=1)return ".layer A armor · .layer A off / on · .layer 0 armor";
        int n="0ABCDEF".indexOf(args[0].toUpperCase(Locale.ROOT));
        if(n<0)return "Слои A–F, 0 снимает назначение";
        String group="hide."+n;
        if(args.length==2&&n!=0&&Set.of("on","off").contains(args[1])){
            Config.inks.put(group,args[1].equals("off")?1:0);Config.save();
        }else if(args.length>1){
            var keys=new ArrayList<String>();
            for(int i=1;i<args.length;i++){
                String id=args[i].startsWith("hud_")?args[i]:"hud_"+args[i];
                if(Arrays.stream(Config.FEATURES).noneMatch(f->f[1].equals(id)))return "Не найден "+id;
                keys.add("layer."+id);
            }
            for(String key:keys)Config.inks.put(key,n);
            Config.save();
            if(n==0)return "Назначение снято";
        }
        var names=new ArrayList<String>();
        for(String[] f:Config.FEATURES)if(f[1].startsWith("hud_")&&Config.inks.getOrDefault("layer."+f[1],0)==n)names.add(f[2]);
        return args[0]+(Config.inks.getOrDefault(group,0)==1?" · скрыт · ":" · виден · ")+String.join(", ",names);
    }
    static void changed(JsonObject before,JsonObject after){
        if(before==null)return;
        for(String[] f:Config.FEATURES){
            String k=f[1];
            if(!Objects.equals(before.get(k),after.get(k)))record(f[2],k,before,after);
            var options=Config.SETTINGS.get(k);
            if(options!=null)for(var option:options){
                String name="s_"+k+"."+option.key();
                if(!Objects.equals(before.get(name),after.get(name)))record(f[2]+" · "+option.label(),name,before,after);
            }
        }
    }
    private static void record(String name,String key,JsonObject a,JsonObject b){
        if(!a.has(key)||!b.has(key))return;
        String value=name+"   "+a.get(key)+" → "+b.get(key);
        if(changes.size()>=24)changes.removeLast();
        changes.addFirst(value.replace("true","вкл").replace("false","выкл"));
    }
    static String recent(String[] args){
        String filter=String.join(" ",args).toLowerCase(Locale.ROOT);
        String rows=String.join("\n",changes.stream().filter(v->v.toLowerCase(Locale.ROOT).contains(filter)).limit(8).toList());
        return rows.isBlank()?"Нет изменений по этому запросу за сеанс":rows;
    }
    private static String preview;
    private static boolean temporary;
    private static long until;
    private static Object world;
    static boolean trying(String id){return id.equals(preview)&&System.nanoTime()<until;}
    static boolean value(){return temporary;}
    static void cancel(){preview=null;world=null;}
    static String test(MinecraftClient mc,String[] args){
        String term=String.join(" ",args);
        if(term.equalsIgnoreCase("stop")){cancel();return "Просмотр завершён";}
        for(String[] f:Config.FEATURES)if(f[1].equalsIgnoreCase(term)||f[2].equalsIgnoreCase(term)){
            if(!Set.of("Visuals","Shaders").contains(f[0])||BetaSystem.safe)return "Просмотр доступен для визуальных модулей вне безопасного режима";
            preview=f[1];temporary=!Config.saved(preview);world=mc.world;until=System.nanoTime()+15000000000L;
            return f[2]+(temporary?" включён":" выключен")+" на 15 с · .try stop";
        }
        return ".try Deep Space · укажи точное имя эффекта";
    }
    private static int warm=-1,errors;
    static void warm(){warm=0;errors=0;}
    static void tick(MinecraftClient mc){
        if(preview!=null&&(mc.world!=world||mc.currentScreen!=null&&!(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)||System.nanoTime()>=until)){
            cancel();if(mc.player!=null)Hud.notice("Предпросмотр завершён");
        }
        if(warm<0||mc.world==null||!RenderSystem.isOnRenderThread())return;
        var pipeline=switch(warm++){
            case 0->Rain.PIPE;
            case 1->WeaponGlow.PIPELINE;
            default->BlockAura.PIPELINE;
        };
        try{
            if(!RenderSystem.getDevice().precompilePipeline(pipeline).isValid())errors++;
        }catch(RuntimeException e){
            errors++;org.slf4j.LoggerFactory.getLogger("Quarry").warn("Shader warmup failed",e);
        }
        if(warm==3){warm=-1;Hud.notice("Шейдеры · готово "+(3-errors)+" из 3");}
    }
}
