package quarry.client;

import com.google.gson.JsonParser;
import java.util.*;

final class LegacyCheck {
    static void check(){
        var before=Config.snapshot();
        for(String pair:Legacy.pairs.strip().split("\\s+")){
            String id=pair.split(":")[1];
            assert before.has(id):id;
        }
        var result=Legacy.convert(JsonParser.parseString("""
            {"modules":[
            {"name":"TNTTimer","enabled":true},
            {"name":"ViewModel","enabled":true,"settings":{"modules.settings.view_model.main_translate_y":-0.24,"off_rotate_x":900}},
            {"name":"Zoom","enabled":true,"settings":{"modules.settings.zoom.distance":5}},
            {"name":"UnknownMod","enabled":true}],
            "hudElements":[{"name":"hud.armor","showing":true,"x":9,"y":73}],
            "friends":["Secret"],"token":"private"}
            """).getAsJsonObject());
        assert result.matched()==4;
        assert result.skipped().equals(List.of("UnknownMod"));
        var plan=result.plan();
        assert plan.get("s_zoom.fov").getAsInt()==14;
        assert plan.get("s_viewmodel.maintranslatey").getAsInt()==-24;
        assert plan.get("s_viewmodel.offrotatex").getAsInt()==180;
        assert !plan.has("token") && !plan.has("friends_data") && !plan.toString().contains("Secret");
        assert Config.snapshot().equals(before);
        Config.apply(plan);
        assert Config.HUD_POS.get("armor")[1]==73;
        assert Config.saved("tnttimer");
        Config.apply(before);
        var people=FriendBook.parse(JsonParser.parseString("""
            {"friends":["Aria","aria","bad name","Ren"],"friendDetails":{
            "ARIA":{"label":"  Raid  ","addedAt":42},"Unknown":{"label":"miss"}}}
            """).getAsJsonObject());
        assert people.size()==2;
        assert people.get("aria").addedAt()==42 && people.get("Aria").label().equals("Raid");
        assert people.get("ren").label().isEmpty();
        System.out.println("Legacy migration checks passed");
    }
}
