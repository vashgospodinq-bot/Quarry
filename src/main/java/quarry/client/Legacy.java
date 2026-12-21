package quarry.client;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;

/** Reads plain HappyVisual 2.1.1 JSON. Only mapped options are copied. */
final class Legacy {
    static JsonObject read(Path path)throws IOException{
        if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))throw new IOException();
        try(var stream=Files.newInputStream(path)){
            byte[] bytes=stream.readNBytes(2097153);
            if(bytes.length>2097152)throw new IOException();
            return JsonParser.parseString(new String(bytes,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }catch(StackOverflowError|RuntimeException bad){throw new IOException("Invalid JSON",bad);}
    }
    static final String pairs="""
        Prediction:prediction Blink:blinkfx CartFinderRW:cartfinder RGHelperRW:rghelper
        PlayerUtils:playerutils ChatHelper:chathelper FullTabList:fulltab SmoothButtons:smoothbuttons Interface:liquidui
        Ambience:skyfx KeyCommand:keycommand AutoCommand:autocommand AutoHeal:autoheal AutoFix:autofix
        CordDropper:corddropper CommandMarkers:commandmarkers ViewModel:viewmodel Hands3D:hands3d
        ItemColor:itemcolor SmoothContainers:smoothcontainers SmoothTabList:smoothtab
        AutoSprint:sprint BlockOverlay:blockoutline ChinaHat:chinahat Config:configs
        CustomCrosshair:crosshair CustomFog:customfog CustomHand:hands CustomHitbox:hitbox
        DamageNumbers:dmgnum DeathCords:deathmarker Emotes:emotes FPSBoost:optimize
        FreeLook:freelook FriendManager:friends FriendMarkers:friendmarkers Gamma:fullbright
        HUDArmor:hud_armor HUDCooldowns:hud_cooldowns HUDCoordinates:hud_coords HUDEffects:hud_effects
        HUDFriends:hud_friends HUDInventory:hud_inventory HUDIsland:island HUDKeyStrokes:hud_keys
        HUDScoreboard:scorestyle HUDTarget:hud_target HUDTotems:hud_totems
        HandHighlight:weaponglow HitBubbles:bubbles HitParticles:hit_fx HitSounds:hitsound
        ItemPhysics:itemphysics ItemPickup:pickup ItemRadius:itemradius JumpCircle:jumpcircles
        KillEffects:killfx MotionBlur:motionblur NameProtect:streamer ObjectInfo:objectinfo
        PearlParticles:projtrails PvPSave:pvpsafe Removals:norender Saturation:foodmeter
        ShulkerPreview:shulkerpeek SlotLock:slotlock SmoothChat:liquidchat SmoothExpBar:xpflow
        SmoothHotbar:hotbarplus SmoothMenus:dynamicmenu Sounds:uisounds SwingAnimation:swinganim
        TNTTimer:tnttimer TargetESP:target_esp TimeChanger:customtime TotemParticle:totemedit
        Trails:trail Vibrance:saturation WorldLyrics:worldlyrics WorldParticles:pollen Zoom:zoom
        BetterNear:betternear HUDKeyBinds:hud_binds GPSArrow:waypoints CustomParticles:hitsparks
        AutoJoin:rejoin CustomFOV:fixedfov SeeOwnName:selfname
        """;
    private static final Map<String,String> modules=new HashMap<>();
    private static final Map<String,String> anchors=Map.ofEntries(
        Map.entry("hud_armor","armor"),Map.entry("hud_coords","coords"),Map.entry("hud_target","tgt"),
        Map.entry("hud_effects","potions"),Map.entry("hud_keys","keys"),Map.entry("hud_inventory","hud_inventory"),
        Map.entry("hud_friends","contacts"),Map.entry("hud_totems","totemstock"),Map.entry("hud_binds","activebinds"));
    static {
        for(String pair:pairs.strip().split("\\s+")){
            String[] bits=pair.split(":");modules.put(norm(bits[0]),bits[1]);
        }
    }
    static String norm(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
    record Result(JsonObject plan,int matched,List<String> skipped){}
    static Result convert(JsonObject src){
        var out=Config.snapshot();
        List<String> skipped=new ArrayList<>();
        int count=0;
        for(String section:List.of("modules","hudElements")){
            if(!src.has(section))continue;
            boolean hud=section.equals("hudElements");
            var list=src.getAsJsonArray(section);
            if(list.size()>1024)throw new IllegalArgumentException();
            for(var item:list){
                var row=item.getAsJsonObject();
                String name=row.get("name").getAsString();
                String key=norm(name),id=modules.get(key);
                if(key.equals("hudtargethud"))id="hud_target";
                if(key.equals("hudbetternear"))id="betternear";
                if(key.equals("hudgpsarrow"))id="waypoints";
                if(hud && modules.containsKey("hud"+key))id=modules.get("hud"+key);
                var flag=row.get(hud?"showing":"enabled");
                if(flag==null || !flag.isJsonPrimitive() || !flag.getAsJsonPrimitive().isBoolean())continue;
                boolean on=flag.getAsBoolean();
                if(key.equals("cosmetics")){
                    out.addProperty("collectionfx",on);count++;continue;
                }
                if(name.equalsIgnoreCase("Плащ")){
                    out.addProperty("s_cosmetics.cape",on?1:0);count++;continue;
                }
                if(key.equals("nimb")){
                        if(on || out.get("s_cosmetics.hat").getAsInt()==3)out.addProperty("s_cosmetics.hat",on?3:0);
                        count++;continue;
                }
                if(key.equals("chattime") || key.equals("namementionalert")){
                    if(on)out.addProperty("chatfx",true);
                    out.addProperty("s_chatfx."+(key.equals("chattime")?"time":"mention"),on?1:0);count++;continue;
                }
                if(id==null || !out.has(id)){skipped.add(name);continue;}
                if(id.equals("playerutils") && row.has("settings") && row.get("settings").isJsonObject()){
                    var respawn=row.getAsJsonObject("settings").get("Auto Respawn");
                    on=on && respawn!=null && respawn.isJsonPrimitive() && respawn.getAsBoolean();
                }
                out.addProperty(id,on);count++;
                if(hud && anchors.containsKey(id))for(String axis:List.of("x","y")){
                    if(!row.has(axis))continue;
                    double x=row.get(axis).getAsDouble();
                    if(Double.isFinite(x) && x>=0 && x<16384)out.addProperty("pos."+anchors.get(id)+"."+axis,x);
                }
                if(row.has("settings") && row.get("settings").isJsonObject())
                    options(id,row.getAsJsonObject("settings"),out);
            }
        }
        if(src.has("cosmetics") && src.get("cosmetics").isJsonObject())
            count+=CollectionFX.importLook(src.getAsJsonObject("cosmetics"),out);
        if(count==0)throw new IllegalArgumentException();
        return new Result(out,count,skipped);
    }
    private static void options(String id,JsonObject settings,JsonObject out){
        for(var entry:settings.entrySet()){
            String name=entry.getKey();name=norm(name.substring(name.lastIndexOf('.')+1));
            var v=entry.getValue();
            if(v.isJsonObject())v=v.getAsJsonObject().get("value");
            if(v==null || !v.isJsonPrimitive())continue;
            var p=v.getAsJsonPrimitive();
            if(id.equals("zoom") && name.equals("distance") && p.isNumber()){
                double d=p.getAsDouble();if(d>=2 && d<=15)out.addProperty("s_zoom.fov",Math.clamp(Math.round(70/d),10,60));
            }
            for(var s:Config.SETTINGS.getOrDefault(id,List.of())){
                if(!name.equals(norm(s.key())) && !name.equals(norm(s.label())))continue;
                String dest="s_"+id+"."+s.key();
                if(s.choices()==null && p.isNumber() && Double.isFinite(p.getAsDouble()))
                    out.addProperty(dest,Math.clamp(Math.round(p.getAsDouble()*(id.equals("viewmodel") && name.contains("translate")?100:1)),s.min(),s.max()));
                else if(s.choices()!=null){
                    if(p.isBoolean() && s.choices().length==2)out.addProperty(dest,p.getAsBoolean()?1:0);
                    if(p.isString()){
                        String choice=p.getAsString();
                        String slug=norm(choice.substring(choice.lastIndexOf('.')+1));
                        for(int i=0;i<s.choices().length;i++)
                            if(!slug.isEmpty() && norm(s.choices()[i]).equals(slug))out.addProperty(dest,i);
                    }
                }
            }
        }
    }
}
