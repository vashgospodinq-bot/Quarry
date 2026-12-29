package quarry.client;

import java.nio.ByteBuffer;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import static java.lang.Math.*;

/** Project only nearby visible surfaces. Anchor bending to block coordinates. */
final class IrisWind {
    private static final Map<BlockPos,Stem> stems=new LinkedHashMap<>();
    private static Object world;
    private static class Stem {
        int age,kind;
        double x,z,vx,vz;
    }
    static boolean chain(BlockState s){
        return s.contains(net.minecraft.state.property.Properties.AXIS)&&s.get(net.minecraft.state.property.Properties.AXIS)==net.minecraft.util.math.Direction.Axis.Y && net.minecraft.registry.Registries.BLOCK.getId(s.getBlock()).getPath().endsWith("chain");
    }
    static void observe(MinecraftClient mc,BlockPos b,BlockState s,double dx,double dz,double touch,boolean natural,boolean props){
        if(dx*dx+dz*dz>49)return;
        int kind=props&&chain(s)?1:props&&s.getBlock() instanceof AbstractBannerBlock?2:
            natural&&s.isIn(BlockTags.LEAVES)?3:natural&&(s.isOf(Blocks.SHORT_GRASS)||s.isIn(BlockTags.FLOWERS))?4:0;
        if(kind==0||stems.size()>=96&&!stems.containsKey(b))return;
        Stem p=stems.computeIfAbsent(b,k->new Stem());
        if(p.age==mc.player.age)return;
        p.age=mc.player.age;p.kind=kind;
        double t=p.age*.095+b.getX()*.41+b.getZ()*.25;
        double breeze=.4+.55*sin(t)+.2*cos(t*.33);
        double k=kind==3?.014:kind==1?.018:kind==2?.055:.035;
        double pressure=kind==4?touch*.38:0;
        p.vx=.71*p.vx+.23*(k*(breeze+Rain.windX*1.6)+dx*pressure-p.x);
        p.vz=.71*p.vz+.23*(k*(cos(t*.7)+Rain.windZ*1.6)+dz*pressure-p.z);
        p.x+=p.vx;p.z+=p.vz;
    }
    static boolean active(MinecraftClient mc){
        if(world!=mc.world){world=mc.world;stems.clear();}
        if(stems.isEmpty())return false;
        boolean props=Config.get("habitatfx"),weather=Config.get("weatherscape");
        stems.values().removeIf(p->mc.player.age-p.age>3||mc.player.age<p.age||!(p.kind<3?props:weather));
        return !stems.isEmpty();
    }
    static int write(MinecraftClient mc,ByteBuffer data,int n){
        var c=mc.gameRenderer.getCamera();
        var inv=c.getRotation().conjugate(new org.joml.Quaternionf());
        for(int pass=0;pass<2;pass++)for(var e:stems.entrySet()){
            if(n>=10)return n;
            var p=e.getValue();
            if((p.kind==3)!=(pass==1))continue;
            var delta=e.getKey().toCenterPos().subtract(c.getCameraPos());
            var pos=new org.joml.Vector3f((float)delta.x,(float)delta.y,(float)delta.z).rotate(inv);
            if(pos.z>-.45||abs(pos.x)>-pos.z*1.7+1||abs(pos.y)>-pos.z+1)continue;
            var motion=new org.joml.Vector3f((float)p.x,0,(float)p.z).rotate(inv);
            data.putFloat(pos.x).putFloat(pos.y).putFloat(-pos.z).putFloat(p.kind+1);
            data.putFloat(motion.x).putFloat(motion.y).putFloat(-motion.z).putFloat(0);n++;
        }
        return n;
    }
}
