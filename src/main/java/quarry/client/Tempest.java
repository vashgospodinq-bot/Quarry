package quarry.client;

import java.nio.ByteBuffer;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.*;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;

final class Tempest {
    static final String[][] ITEMS={
        {"Visuals","tswake","Contact Waves","Волны от шагов и падения предметов"},
        {"Visuals","tsgrass","Meadow Touch","Трава приминается и поднимается за игроком"},
        {"Visuals","tsfront","Storm Front","Грозовой фронт на горизонте во время Rain"},
        {"Visuals","tsdrain","Soil Drainage","Разная влажность травы и камня после дождя"},
        {"Visuals","tsthaw","Spring Thaw","Постепенное таяние и лужи после Winter"},
        {"Visuals","tslee","Snow Banks","Снег накапливается за препятствиями по ветру"},
        {"Visuals","tsspray","Crown Splash","Брызги в точках падения дождя"},
        {"Visuals","tsgust","Snow Swirl","Закрученные порывы метели у земли"}
    };
    static final int SLOTS=24,BYTES=48+SLOTS*32;
    private static final float[] amount=new float[8];
    static void settings(Map<String,List<Config.Setting>> map){
        int[] defaults={84,86,69,77,72,81,78,67};
        for(int i=0;i<ITEMS.length;i++)map.put(ITEMS[i][1],List.of(new Config.Setting("power","Сила эффекта %",null,0,100,defaults[i])));
    }
    static String command(String[] args){
        if(args.length!=1||!Set.of("on","off").contains(args[0]))return ".tempest on / off  ·  погода настраивается отдельно";
        boolean on=args[0].equals("on");
        var changes=new LinkedHashMap<String,Boolean>();
        for(var row:ITEMS)changes.put(row[1],on);
        Config.applyLayers(changes);
        return on?"Tempest включён  ·  погода — Rain или Cinematic Seasons":"Tempest выключен";
    }
    private record Contact(double x,double y,double z,float age0,float strength,float radius,float water){}
    private record Sample(double x,double y,double z,boolean water,boolean ground,float last){}
    private static final Deque<Contact> contacts=new ArrayDeque<>();
    private static final Map<UUID,Sample> last=new HashMap<>();
    private static Object level;
    private static int ticks;
    static boolean hasWaves(){return !contacts.isEmpty();}
    static float gain(int i){return amount[i];}
    static void refresh(){
        for(int i=0;i<ITEMS.length;i++){
            String key=ITEMS[i][1];amount[i]=Config.get(key)?Config.setting(key,"power")*.01f:0;
        }
    }
    static void tick(MinecraftClient mc){
        if(level!=mc.world||mc.player==null){
            contacts.clear();last.clear();ticks=0;level=mc.world;
        }
        if(mc.world==null||mc.player==null||mc.isPaused())return;
        refresh();ticks++;
        if((amount[0]+amount[1])<=0||!mc.world.getDimension().hasSkyLight()){
            contacts.clear();last.clear();return;
        }
        contacts.removeIf(c->ticks-c.age0>=36);
        var seen=new HashSet<UUID>();
        var box=mc.player.getBoundingBox().expand(19,9,19);
        for(Entity e:mc.world.getEntitiesByClass(Entity.class,box,a->(a instanceof LivingEntity||a instanceof ItemEntity)&&!a.isSpectator()&&!a.isInvisibleTo(mc.player))){
            UUID id=e.getUuid();seen.add(id);
            var prev=last.get(id);
            boolean water=e.isTouchingWater(),ground=e.isOnGround();
            double x=e.getX(),y=e.getY(),z=e.getZ();
            float stamp=prev==null?ticks-6:prev.last;
            if(prev!=null&&(water||ground)){
                double dx=x-prev.x,dz=z-prev.z,drop=prev.y-y;
                double speed=hypot(dx,dz);
                boolean land=water?!prev.water:!prev.ground&&!prev.water;
                if(speed<2&&abs(drop)<4&&(land||(speed>.022&&ticks-stamp>=(water?5:3)))){
                    float power=(float)clamp(.19+speed*2.7+max(0,drop)*1.5+(land?.42:0),.14,1.5);
                    float radius=(float)clamp(e.getWidth()*.85,.28,1.15);
                    contacts.addFirst(new Contact(x,y,z,ticks,power,radius,water?1:0));
                    stamp=ticks;
                }
            }
            last.put(id,new Sample(x,y,z,water,ground,stamp));
        }
        last.keySet().retainAll(seen);
        while(contacts.size()>SLOTS)contacts.removeLast();
    }
    static void write(ByteBuffer target,int offset,Vec3d eye,float partial,float runoff,boolean rain){
        var b=target.duplicate().order(target.order());b.position(offset);
        for(float a:amount)b.putFloat(a);
        int count=amount[0]+amount[1]>0?contacts.size():0;
        b.putFloat(count).putFloat(runoff).putFloat(rain?1:0).putFloat(0);
        if(count==0)return;
        for(var c:contacts){
            b.putFloat((float)(c.x-eye.x)).putFloat((float)(c.y-eye.y)).putFloat((float)(c.z-eye.z))
             .putFloat(clamp((ticks-c.age0+partial)/36f,0,1));
            b.putFloat(c.strength).putFloat(c.radius).putFloat(c.water).putFloat(0);
        }
    }
    static double drift(double windX,double windZ,double offsetX,double offsetZ){
        double magnitude=hypot(windX,windZ);
        if(magnitude<.001)return 0;
        double behind=-(windX*offsetX+windZ*offsetZ)/magnitude;
        double cross=(windX*offsetZ-windZ*offsetX)/magnitude;
        return min(1,magnitude*3)*max(0,behind)*exp(-behind*behind*.68-cross*cross*2.3);
    }
}
