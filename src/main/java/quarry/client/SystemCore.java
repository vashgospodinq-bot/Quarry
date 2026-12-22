package quarry.client;

import java.util.*;
import java.nio.file.Files;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Independent System module registry. Never writes Quarry profiles or feature flags. */
public final class SystemCore implements SystemSource.Game,SystemSource.Port {
    private static SystemSource source;
    static final Map<String,Module> all=new LinkedHashMap<>();
    static final class Module {
        final String id,label,group;
        final Map<String,Option> options=new LinkedHashMap<>();
        boolean enabled, favourite;
        int bind;
        Module(String id,String label,String group){this.id=id;this.label=label;this.group=group;}
        boolean live(){return supported.containsKey(id);}
    }
    record Option(String id,String key,String kind,double initial,double low,double high,double step,String[] labels){
        String path(){return id+"."+key;}
        double normalize(double v){
            if(!Double.isFinite(v))return initial;
            return switch(kind){
                case "BOOLEAN"->v==1?1:0;
                case "NUMBER"->Math.clamp(v,low,high);
                case "MODE"->Math.clamp((int)v,0,Math.max(0,labels.length-1));
                case "KEYBIND"->Math.clamp((int)v,0,348);
                default->(int)v;
            };
        }
        void put(double v){
            v=normalize(v);values.put(path(),v);source.set(id,key,v);
        }
        double get(){return values.getOrDefault(path(),initial);}
        String display(){
            int v=(int)get();
            return switch(kind){
                case "BOOLEAN"->v==1?"ON":"OFF";
                case "KEYBIND"->keyLabel(v);
                case "COLOR","GRADIENT"->String.format("#%06X",v&0xffffff);
                case "MODE"->labels.length==0?"—":labels[v];
                default->String.format(Locale.ROOT,"%.2f",get());
            };
        }
    }
    static String keyLabel(int k){
        if(k<32)return "—";
        String name=GLFW.glfwGetKeyName(k,0);
        return name==null?"Key "+k:name.toUpperCase(Locale.ROOT);
    }
    static final Set<String> friends=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    static String description(String id){return source.description(id);}
    static float animation(Module m){return source.animation(m.id,m.enabled);}
    static float hover(String id,boolean over){return source.hover(id,over);}
    public static boolean tabFriend(String name){return on("tabtweaks")&&friends.contains(name);}
    static final Map<String,Set<String>> supported=new LinkedHashMap<>();
    private static final Map<String,Double> values=new HashMap<>();
    static {
        for(String spec:List.of(
          "aspectratio stretch","playeroutlines","nopush","keypearl action_key","windcharge action_key","elytraswap action_key","autoswap action_key","blockesp radius color","ambient time","hitboxtweaks color","speed multiplier","spider","tabtweaks color","chattweaks","playerchams color","clickgui dim","customtime hour","worldtint color opacity","blockoutline color","headorbs color radius","playerscaler scale","hitcolor color","handtweaks tilt","swinganimation angle","swordblock angle","kill_effect color","particles color","trails color","jump_particles color","pearl_particles color","hit_particles color","itemradius radius color","mcf","nofrienddamage","noarmorstand","cleanhud health food","emergencystop stop_key change_y","hud","sound master_volume","panic","theme gui_dim accent","waypoints render_in_world render_in_hud max_distance","pulse_tag login logout","sound_reducer volume",
          "sprint","autorespawn show_coordinates","fastuse delay only_experience","nojumpdelay delay","invmove in_inventory in_gui","nointeract","no_render fire in_wall scoreboard",
          "autotool prevent_break","cheststealer delay auto_close","itemscroller delay","lockslot slots","fastsearch off_hand trigger","protect hide_nick",
          "zoom zoom_key zoom_fov speed scroll_control scroll_step","full_bright gamma","camera_tweaks distance","free_look look_key auto_third_person","saturation saturation",
          "view_model mirror right_x right_y right_scale left_x left_y left_scale","hand_glow color gradient_speed","bloom intensity threshold","atmosphere density dawn_color","ambience world_group",
          "attack_effect flash colors","jump_circles lifetime radius color","target_esp radius point_size speed hold color","tracers max_distance enemy_color labels",
          "player_esp shape_colors show_friends","nametags max_distance hearts","item_esp scale only_valuable","show_invisible show_hitbox","tnt_timer plate_scale","pearl_tracer",
          "trajectories show_line line_color show_landing","item_color ender_eye fire_charge sugar","shulker_preview bind_only preview_bind","itemtracker radius include_self",
          "aimassist strength distance fov speed","triggerbot weapon_only reach custom_cooldown custom_cooldown_percent","shieldbreaker range hold_time","wtap delay_min delay_max in_air",
          "jumpreset use_chance chance","autoshifttap","autototem health absorption no_swap_while_eating swap_back","backtrack window show_box box_color")){
            var fields=spec.split(" ");
            supported.put(fields[0],Set.of(Arrays.copyOfRange(fields,1,fields.length)));
        }
    }
    public void add(String id,String label,String category){
        all.put(id,new Module(id,label,category));
    }
    public void option(String id,String key,String kind,double initial,double low,double high,double step,String[] modes){
        if(!supported.getOrDefault(id,Set.of()).contains(key))return;
        if(id.equals("zoom")&&key.equals("zoom_key"))initial=88;
        if(id.equals("free_look")&&key.equals("look_key"))initial=90;
        if(id.equals("fastsearch")&&key.equals("trigger"))initial=70;
        if(kind.equals("MODE")&&modes.length==0)return;
        all.get(id).options.put(key,new Option(id,key,kind,initial,low,high,step,modes));
    }
    private static java.nio.file.Path file(){return FabricLoader.getInstance().getConfigDir().resolve("system-1.21.11.json");}
    static void init(){
        try{
            var core=new SystemCore();
            source=(SystemSource)Class.forName("quarry.system.origin.Source").getConstructor().newInstance();
            source.register(core,core);
            if(all.size()<110||!all.keySet().containsAll(supported.keySet()))throw new IllegalStateException("Incomplete System registry");
            JsonObject saved=new JsonObject();
            try{
                if(Files.exists(file())&&Files.size(file())<=262144)saved=JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            }catch(Exception ignored){}
            for(int slot=0;slot<4;slot++)if(saved.get("profile"+slot) instanceof JsonObject data)profiles.put(slot,data);
            if(saved.get("friends") instanceof JsonArray entries)for(var e:entries)
                if(e.isJsonPrimitive()&&e.getAsString().matches("[A-Za-z0-9_]{1,16}"))friends.add(e.getAsString());
            for(var m:all.values())if(m.live()){
                m.favourite=read(saved,"star."+m.id,0)==1;
                for(Option option:m.options.values())option.put(read(saved,option.path(),option.initial));
                m.bind=Math.clamp((int)read(saved,"bind."+m.id,0),0,348);
                if(!m.id.equals("panic")&&read(saved,m.id,0)==1)enable(m,true);
            }
        }catch(ReflectiveOperationException|LinkageError|RuntimeException e){
            all.clear();source=null;
            org.slf4j.LoggerFactory.getLogger("System").warn("System package not available",e);
        }
    }
    private static double read(JsonObject o,String k,double fallback){
        try{return o.has(k)?o.get(k).getAsDouble():fallback;}catch(RuntimeException e){return fallback;}
    }
    static final Map<Integer,JsonObject> profiles=new TreeMap<>();
    static JsonObject snapshot(){
        var out=new JsonObject();
        for(var m:all.values())if(m.live()){
            out.addProperty("star."+m.id,m.favourite?1:0);
            out.addProperty(m.id,m.enabled?1:0);
            out.addProperty("bind."+m.id,m.bind);
            for(var o:m.options.values())out.addProperty(o.path(),o.get());
        }
        return out;
    }
    static void loadSlot(int slot){
        JsonObject data=profiles.get(slot);
        if(data==null)return;
        SystemActions.release(MinecraftClient.getInstance());
        for(var m:all.values())if(m.live()){
            m.favourite=read(data,"star."+m.id,0)==1;
            for(var o:m.options.values())o.put(read(data,o.path(),o.initial));
            m.bind=Math.clamp((int)read(data,"bind."+m.id,0),0,348);
            enable(m,!m.id.equals("panic")&&read(data,m.id,0)==1);
        }
        save();
    }
    static void save(){
        if(source==null)return;
        var out=snapshot();out.add("friends",new Gson().toJsonTree(friends));
        profiles.forEach((slot,data)->out.add("profile"+slot,data));
        try{BetaSystem.write(file(),out.toString());}catch(java.io.IOException e){notice("Ошибка записи System");}
    }
    private static void enable(Module module,boolean on){
        if(!module.live())return;
        module.enabled=on;source.enable(module.id,on);
    }
    static void toggle(Module m){
        if(m.id.equals("panic")){
            for(var other:all.values())if(other.enabled)enable(other,false);
            SystemActions.release(MinecraftClient.getInstance());notice("System отключён");
        }else enable(m,!m.enabled);
        if(on("sound")){
            var sound=net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("quarry_client","ui.tap"));
            MinecraftClient.getInstance().getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(sound,1F,(float)num("sound.master_volume")*.01F));
        }
        save();
    }
    static boolean bind(int key){
        if(key<32||key==344)return false;
        for(var m:all.values())if(m.bind==key){toggle(m);return true;}
        return false;
    }
    static void notice(String text){
        var p=MinecraftClient.getInstance().player;
        if(p!=null)p.sendMessage(Text.literal("[System] "+text),false);
    }
    public static boolean on(String id){var m=all.get(id);return m!=null&&m.enabled;}
    public static double num(String key){return values.getOrDefault(key,0d);}
    public static boolean yes(String key){return num(key)!=0;}
    public static int ink(String key){return (int)num(key)|0xff000000;}
    public static boolean hide(String key){return on("no_render")&&yes("no_render."+key);}
    static boolean held(int key){
        var mc=MinecraftClient.getInstance();
        return key>=32&&key<=348&&mc.currentScreen==null&&mc.isWindowFocused()&&GLFW.glfwGetKey(mc.getWindow().getHandle(),key)==1;
    }
    public boolean key(int key){return held(key);}
    public boolean flag(String name){
        var mc=MinecraftClient.getInstance();var p=mc.player;
        if(p==null)return false;
        return switch(name){
            case "game"->mc.world!=null;
            case "canSprint"->!p.horizontalCollision&&(p.getHungerManager().getFoodLevel()>6||p.getAbilities().allowFlying);
            case "pause"->mc.isPaused();
            case "forward"->mc.options.forwardKey.isPressed()&&mc.currentScreen==null&&!p.isSneaking()&&!p.isUsingItem();
            case "wet"->p.isTouchingWater();
            case "water"->p.isSubmergedInWater();
            case "death"->mc.currentScreen instanceof DeathScreen;
            case "xp"->p.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE)||p.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE);
            default->false;
        };
    }
    public double value(String name){
        var mc=MinecraftClient.getInstance();var p=mc.player;
        if(p==null)return 0;
        return switch(name){
            case "x"->p.getX();case "y"->p.getY();case "z"->p.getZ();case "hp"->p.getHealth();
            case "jump"->p instanceof quarry.client.mixin.SystemJumpAccess a?a.system$getJump():0;
            case "use"->(Object)mc instanceof quarry.client.mixin.SystemUseAccess a?a.system$getUse():0;
            default->0;
        };
    }
    public void message(String text){notice(text);}
    public void act(String action,double number){
        var mc=MinecraftClient.getInstance();var p=mc.player;
        if(p==null)return;
        switch(action){
            case "sprint"->p.setSprinting(number==1);
            case "swim"->p.setSwimming(number==1);
            case "respawn"->p.requestRespawn();
            case "close"->{if(mc.currentScreen instanceof DeathScreen)mc.setScreen(null);}
            case "use"->{if((Object)mc instanceof quarry.client.mixin.SystemUseAccess a)a.system$setUse((int)number);}
            case "jump"->{if(p instanceof quarry.client.mixin.SystemJumpAccess a)a.system$setJump((int)number);}
        }
    }
    private static double zoomDelta;

    public static boolean scroll(double amount){
        if(source==null||!on("zoom")||source.zoom()<=0||!yes("zoom.scroll_control"))return false;
        zoomDelta=Math.clamp(zoomDelta-amount*num("zoom.scroll_step"),1-source.zoom(),110-source.zoom());
        return true;
    }
    public static float fov(float base){
        if(source==null||!on("zoom"))return base;
        double target=source.zoom();
        if(target<=0)zoomDelta=0;
        float k=source.progress(target>0);
        return base+((float)(num("zoom.zoom_fov")+zoomDelta)-base)*k;
    }
    static void tick(MinecraftClient mc){
        if(source==null)return;
        source.tick();SystemActions.tick(mc);
    }
}
