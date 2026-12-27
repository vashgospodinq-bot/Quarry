package quarry.client;

import com.google.gson.JsonParser;
import java.util.*;

final class LegacyCheck {
    static void check(){
        SnowCheck.main(new String[0]);
        assert !TargetStrip.activeLeft(true,false);
        assert TargetStrip.activeLeft(true,true);
        assert TargetStrip.activeLeft(false,false);
        assert !TargetStrip.activeLeft(false,true);
        assert TargetStrip.height(null)==42;
        assert !Config.SETTINGS.containsKey("nova101")&&!Config.SETTINGS.containsKey("nova102");
        assert Config.SETTINGS.containsKey("nova124");
        assert Arrays.stream(Config.FEATURES).filter(row->row[1].startsWith("nova")).count()==20;
        for(int w:new int[]{168,342})for(int r:new int[]{10,15,18}){
            assert !Petal.inside(1,1,w,37,r)&&!Petal.inside(w-1,36,w,37,r);
            assert Petal.inside(1,18,w,37,r)&&Petal.inside(w-4,18,w,37,r);
            assert !Petal.inside(w,18,w,37,r)&&!Petal.inside(18,37,w,37,r);
        }
        assert Config.SETTINGS.get("killfx").stream().anyMatch(v->v.key().equals("style")&&v.choices()[42].equals("Orbital Blade"));
        assert ColorInput.parseColor("#8030FF")==0x8030ff;
        assert ColorInput.parseColor("128, 48, 255")==0x8030ff;
        assert ColorInput.parseColor("299 80 12")==-1;
        assert ColorInput.parseColor("not a color")==-1;
        assert FrameTest.summary(new long[]{10000000,10000000,10000000}).contains("100.0 FPS · 1% low 100.0 FPS");
        for(int width:new int[]{240,320,399,400,480,640,960,1920})
            for(int height:new int[]{135,180,240,270,360,540,1080}){
                var layout=PauseLayout.fit(width,height);
                for(int i:PauseLayout.ORDER){
                    double x=layout.x()+layout.left(i)*layout.scale();
                    double y=layout.y()+layout.top(i)*layout.scale();
                    double w=layout.width(i)*layout.scale(),h=layout.height(i)*layout.scale();
                    assert x>=0&&y>=0&&x+w<=width&&y+h<=height;
                    assert layout.hit(x+w/2,y+h/2)==i;
                    assert layout.hit(x+.01,y+.01)==-1;
                }
            }
        var before=Config.snapshot();
        var ids=new HashSet<String>();
        assert Config.SETTINGS.get("target_esp").getFirst().choices()[42].equals("Pendulum");
        assert Config.SETTINGS.get("killfx").stream().anyMatch(v->v.key().equals("style")&&v.choices()[36].equals("Soul Extraction"));
        assert Math.abs(BeyondFx.angle(0,74)-Math.PI/4)<1e-8;
        assert BeyondFx.angle(.4,74)>BeyondFx.angle(0,74)&&BeyondFx.angle(2,74)<BeyondFx.angle(0,74);
        assert Config.setting("yearcycle","replace")==1;
        var changed=before.deepCopy();
        changed.addProperty("s_yearcycle.flakes",145);
        assert ReleaseTools.diff(before,changed).size()==1;
        assert ReleaseTools.diff(before,before).isEmpty();
        for(String[] module:Config.FEATURES)assert ids.add(module[1]):module[1];
        for(String id:List.of("rain","yearcycle","windtrail","hud_flight","planetary","meteorfall","orelight"))assert ids.contains(id);
        for(String id:List.of("branchstorm","fxforge","volfog","hudmorph"))assert ids.contains(id);
        for(String key:List.of("anatomy","shieldvision","pearlland","fightline","armorfracture","sanctuary","battlecalm","impactmemory","dynprints","roofdrips","caveair","flightpad","livingwater","frostbreath","biomefade","contactshade","stormrange","airbubbles","liquidnotice","invheat","contextbar","potionaura","itemstage","exitstats","adaptiveaim","qmemories","musicworld","evooutfit")){
            assert ids.contains(key):key;
            assert !Config.saved(key):key;
        }
        assert Config.setting("cinema","lens")==28;
        assert Config.SETTINGS.get("killfx").stream().anyMatch(v->v.key().equals("style")&&v.choices()[43].equals("Reality Collapse"));
        assert Config.setting("rain","ssr")==0;
        Config.setSettingQuiet("mainmenu","wall",100);
        assert Config.setting("mainmenu","wall")==6;
        Config.setSettingQuiet("yearcycle","drifts",-1);
        assert Config.setting("yearcycle","drifts")==0;
        assert BeatClock.supported("Stereo Mix (Realtek)")&&!BeatClock.supported("Microphone Array");
        for(int step:new int[]{400,500,750}){
            BeatClock.Tempo tempo=new BeatClock.Tempo();
            double bpm=0;
            for(int t=0;t<step*10;t+=10){
                double v=tempo.accept(t%step==0?.25:0,t);
                if(v>0)bpm=v;
            }
            assert Math.abs(bpm-60000./step)<.1;
        }
        for(int i=0;i<Look.NAMES.length;i++){
            Config.setSettingQuiet("hudscale","edition",i);
            assert Look.id()==i && Look.compact()==(i>=2);
        }
        Config.apply(before);
        var storm=before.deepCopy();
        storm.addProperty("s_rain.bearing",520);
        storm.addProperty("s_rain.wind",-1);
        Config.apply(storm);
        assert Config.setting("rain","wind")==0 && Config.setting("rain","bearing")==359;
        Config.apply(before);
        assert Config.setting("rain","wind")==42;
        int[] image=new int[PlanetKernel.W*PlanetKernel.H];
        var planet=new PlanetKernel();
        planet.frame(image,0);
        int hash=Arrays.hashCode(image);
        planet.frame(image,45);
        assert Arrays.hashCode(image)!=hash;
        assert (image[image.length/2+PlanetKernel.W/2]>>>24)==255;
        System.out.println(ids.size()+" module IDs, orbit, UI presets and wind checks passed");
        assert EclipseIndex.all.length==41;
        for(String[] f:EclipseIndex.all){
            if(f[1].startsWith("@"))continue;
            assert before.has(f[1]):f[1];
            if(f.length==3){
                var choices=Config.SETTINGS.get(f[1]).stream().filter(a->a.key().equals("style")).findFirst().orElseThrow().choices();
                assert choices[Integer.parseInt(f[2])].equals(f[0]):f[0];
            }
        }
        var peopleOnline=new HashMap<String,Presence.Seen>();
        String key="a".repeat(32);
        long now=500000;
        String message=key+" "+Outfit.EMPTY.encode()+" 7 "+now;
        Presence.accept(peopleOnline,message,now-300000,now);
        Presence.accept(peopleOnline,message.replace(" 7 "," 999 "),now,now);
        assert peopleOnline.isEmpty();
        Presence.accept(peopleOnline,message+" 4",now,now);
        assert peopleOnline.isEmpty();
        Presence.accept(peopleOnline,message+" 3",now,now);
        assert peopleOnline.get(key).pattern()==3;
        assert peopleOnline.get(key).move()==7;
        Presence.accept(peopleOnline,key+" "+Outfit.EMPTY.encode()+" -1 0",now+1000,now+1000);
        assert peopleOnline.get(key).move()==-1;
        System.out.println("41 Eclipse bindings and offline sync checks passed");
        int[] seven={0xff2266ff,0xff22ff44,0xff77aacc,0xffffcc88,0xffaa7744,0xff11ee99,0xfffe1234};
        var multi=before.deepCopy();
        Spectrum.write(multi,"stop",seven);
        Spectrum.write(multi,"slot2_",seven);
        multi.addProperty("stop7",1234);
        assert Arrays.equals(seven,Spectrum.read(multi,"stop",null));
        try{
            var restored=Profiles.readCode(Profiles.exportCode(multi));
            assert Arrays.equals(seven,Spectrum.read(restored,"slot2_",null));
            assert Arrays.equals(seven,Spectrum.read(restored,"stop",null));
            assert !restored.has("stop7");
        }catch(Exception error){throw new AssertionError(error);}
        var fog=AssistSettings.propose("поставь дальность дождя 60");
        assert fog!=null && fog.get("s_rain.distance").getAsInt()==60;
        assert AssistSettings.propose("поставь дальность дождя 99")==null;
        assert AssistSettings.propose("поставь таргет голограмма").get("s_target_esp.style").getAsInt()==32;
        assert AssistSettings.propose("сделай килл кракен").get("s_killfx.style").getAsInt()==31;
        for(int i=0;i<=23;i++){
            var step=new com.google.gson.JsonObject();step.addProperty("n",i);ConfigHistory.remember(step);
        }
        assert ConfigHistory.size()==20 && ConfigHistory.get(20).get("n").getAsInt()==3;
        assert ConfigHistory.get(0)==null&&ConfigHistory.get(21)==null;
        System.out.println("Beta 13 palette, Assist and history checks passed");
        assert FeatureFinder.find("убери круги при прыжке",id->true).getFirst()[1].equals("jumpcircles");
        assert FeatureFinder.find("выключи мокрый пол и лужи",id->true).getFirst()[1].equals("rain");
        assert FeatureFinder.find("отключи свечение меча",id->true).getFirst()[1].equals("weaponglow");
        assert FeatureFinder.find("убери график фпс",id->id.equals("hud_graph")).size()==1;
        assert FeatureFinder.find("отключи дождь",id->false).isEmpty();
        assert FeatureFinder.find("выключи",id->true).isEmpty();
        String old=Outfit.EMPTY.encode();
        assert Outfit.EMPTY.equals(Outfit.decode(old));
        String extended=old+","+Long.toString((119L<<35)|(51L<<28)|1,36);
        assert Outfit.decode(extended).encode().equals(extended);
        assert Outfit.decode(old+","+Long.toString(1L<<42,36))==null;
        assert Outfit.decode(old+",-1")==null;
        System.out.println("Assist and outfit wire checks passed");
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
