package quarry.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.MinecraftClient;

final class EclipseIndex {
    // Labels are shortcuts to the real module or mode, never duplicate feature flags.
    static final String[][] all={
        {"Reality Rift","rift"},{"Liquid World","liquidworld"},{"Black Sun","blacksun"},
        {"Ocean FX","glasswater"},{"Wind Physics","dynamicwind"},{"Crystal Steps","crystalsteps"},
        {"Portal Hands","portalhands"},{"Lightning Sky","thunder"},{"Dynamic Shadows","softshadows"},
        {"Fireflies","fireflies"},{"Snow Accumulation","snowphysics"},{"Rain Pro","rain"},
        {"Blood Moon","bloodmoon"},{"Dimension Shift","dimensionshift"},{"Butterfly Burst","butterburst"},
        {"Chains","target_esp","14"},{"Serpent","target_esp","12"},{"Eclipse","target_esp","9"},{"Hologram","target_esp","32"},
        {"Judgement","killfx","33"},{"Infinity Mirror","killfx","34"},{"Kraken","killfx","31"},{"Cinema","killfx","32"},
        {"HUD Presets","@layout"},{"Dynamic Island Pro","island"},{"Liquid Tooltips","liquidtips"},
        {"Smart Hotbar","hotbarplus"},{"Animated Background","livingmenu"},{"Command Palette","spotlight"},
        {"HUD Snap","@snap"},{"Cosmetic Presets","@outfits"},{"Cape Designer","capedesign"},{"Pet Interaction","petreact"},
        {"Emote Sync","@sync"},{"Weapon Inspector","inspectitem"},{"Inventory Search","invsearch"},
        {"Durability Forecast","forecast"},{"Screenshot Studio","@photo"},{"Assist Pro","@assist"},{"Config History","@history"},
        {"Quarry Universe","@cosmetics"}
    };
    static String hint(int i){
        String[] item=all[i];
        if(item.length==3)return item[1].equals("killfx")?"Kill Animation":"Target ESP";
        return switch(item[1]){
            case "@layout"->"Minimal / Premium / PvP";
            case "@snap"->"HUD Editor · Shift без привязки";
            case "@outfits"->"Сохранённые образы";
            case "@sync"->Presence.status()+" · ntfy.sh";
            case "@photo"->"Галерея и редактор";
            case "@assist"->"Цвет, режим, значение";
            case "@history"->"Откат · "+ConfigHistory.size()+" / 20";
            case "@cosmetics"->"Orbit / Frost / Sakura";
            default->{
                for(var f:Config.FEATURES)if(f[1].equals(item[1]))yield f[3];
                yield "";
            }
        };
    }
    static boolean active(int i){
        var item=all[i];
        return !item[1].startsWith("@")&&Config.get(item[1])&&(item.length<3||Config.setting(item[1],"style")==Integer.parseInt(item[2]));
    }
    static void open(int i,boolean right,Screen parent){
        var mc=MinecraftClient.getInstance();
        String[] item=all[i];String id=item[1];
        switch(id){
            case "@layout","@history"->mc.setScreen(new Recall(parent,id.equals("@history")));
            case "@snap"->mc.setScreen(new StudioScreen(parent,true));
            case "@cosmetics","@outfits","@sync"->mc.setScreen(MenuScreen.wardrobe(id));
            case "@photo","@assist"->mc.setScreen(new Hub(parent,id.equals("@photo")?4:0));
            default->{
                if(right){mc.setScreen(MenuScreen.edit(id));return;}
                boolean on=active(i);
                if(item.length==3 && !on)Config.setSettingQuiet(id,"style",Integer.parseInt(item[2]));
                if(id.equals("rain")&&!on)Config.setSettingQuiet("rain","wide",1);
                if(id.equals("island")&&!on){
                    if(!Config.saved("hud_watermark"))Config.toggle("hud_watermark");
                    Config.setSettingQuiet("hud_watermark","music",1);
                }
                if(on || !Config.saved(id))Config.toggle(id);else Config.save();
            }
        }
    }
}
