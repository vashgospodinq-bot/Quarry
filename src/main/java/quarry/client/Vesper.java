package quarry.client;
import java.util.*;
import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.World;

final class Vesper {
    static final int BYTES=96;
    static final String[][] ITEMS={
        {"Visuals","qvhorizon","Stratus","Слой слоистых облаков у горизонта","73"},
        {"Visuals","qvcrepuscle","Canopy Rays","Лучи в просветах между кронами","65"},
        {"Visuals","qvsunwash","Sun Bleach","Мягкое ослепление при взгляде прямо на солнце","61"},
        {"Visuals","qvbluehour","Blue Hour","Сине-сиреневые сумерки в дальней дымке","84"},
        {"Visuals","qvmoonsea","Moon Track","Серебристая лунная дорожка на синих поверхностях","74"},
        {"Visuals","qvnightwaves","Airglow","Зелёные волны ночного свечения в верхних слоях неба","71"},
        {"Visuals","qvorion","Star Trails","Дуги звёзд вокруг небесного полюса","66"},
        {"Visuals","qvnightfalls","Night Falls","Мелкие метеоры с распадающимися хвостами","76"},
        {"Visuals","qvemberveil","Volcanic Sky","Светящиеся облака пепла в Нижнем мире","82"},
        {"Visuals","qvvoid","End Rift","Фиолетовые разломы в небе Края","90"},
        {"Visuals","qvwetroad","Rain Lacquer","Глянцевые блики на мокрых каменных дорожках","69"},
        {"Visuals","qvpines","Pine Dew","Капли росы на зелёных поверхностях утром","62"},
        {"Visuals","qvrime","Hoarfrost","Иней по краям снежных поверхностей","60"},
        {"Visuals","qvtidelight","Tidal Focus","Солнечные блики на гребнях синей воды","76"},
        {"Visuals","qvtorch","Lantern Silk","Мягкие янтарные ореолы вокруг тёплых огней","67"},
        {"Visuals","qvdives","Deep Blue","Поглощение красного света на глубине под водой","81"},
        {"Visuals","qvsubrays","Sun Columns","Подводные световые столбы с мягкими краями","69"},
        {"Visuals","qvdivesparks","Marine Snow","Взвесь в толще воды с параллаксом","70"},
        {"Visuals","qvnightfocus","Night Vision Film","Холодные тени и сохранение цвета огней ночью","63"},
        {"Visuals","qvpearlglass","Pearl Lens","Цветные оптические кольца на ярких источниках","64"},
    };
    private static final float[] strengths=new float[20];
    static void add(Map<String,List<Config.Setting>> map){
        for(var row:ITEMS)map.put(row[1],List.of(new Config.Setting("power","Сила эффекта %",null,0,100,Integer.parseInt(row[4]))));
    }
    static boolean active(){
        boolean any=false;
        for(int i=0;i<ITEMS.length;i++){
            String id=ITEMS[i][1];
            strengths[i]=Config.get(id)?Config.setting(id,"power")*.01f:0;
            any|=strengths[i]>0;
        }
        return any;
    }
    static void write(ByteBuffer data,MinecraftClient mc){
        for(float f:strengths)data.putFloat(f);
        var dim=mc.world.getRegistryKey();
        data.putFloat(dim==World.NETHER?-1:dim==World.END?1:0).putFloat(mc.player.isSubmergedInWater()?1:0)
            .putFloat(Rain.snow()).putFloat(Rain.film());
    }
}
