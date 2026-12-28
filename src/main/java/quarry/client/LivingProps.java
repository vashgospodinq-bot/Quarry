package quarry.client;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class LivingProps {
    private static final Map<BlockPos,Pendant> drops=new HashMap<>();
    private static Object owner;
    static void tick(MinecraftClient mc){
        if(owner!=mc.world||!Config.get("habitatfx")){drops.clear();owner=mc.world;}
        if(mc.player==null||mc.world==null)return;
        int age=mc.player.age;
        drops.values().removeIf(p->age-p.last>10||p.last>age);
        var velocity=mc.player.getVelocity();
        drops.forEach((b,p)->{
            double phase=age*.079+b.hashCode()*.29;
            double near=max(0,1-b.toCenterPos().distanceTo(mc.player.getEyePos())*.58);
            double wind=1.2+sin(phase*.76);
            p.advance(Rain.windX*wind+.38*sin(phase)+velocity.x*near*24,
                      Rain.windZ*wind+.21*cos(phase*1.36)+velocity.z*near*24);
        });
    }
    static void chain(MinecraftClient mc,BlockPos pos,double x,double y,double z,int color){
        if(x*x+y*y+z*z>90||!mc.world.getBlockState(pos.down()).isAir())return;
        if(drops.size()>=28&&!drops.containsKey(pos))return;
        var p=drops.computeIfAbsent(pos.toImmutable(),k->new Pendant());
        p.last=mc.player.age;
        float partial=Math.clamp(mc.getRenderTickCounter().getTickProgress(false),0f,1f);
        x+=p.x[7]*.34;y+=.105;z+=p.z[7]*.34;
        double X=x,Y=y,Z=z;
        for(int i=1;i<8;i++){
            double u=x+p.x[i]+(p.ox[i]-p.x[i])*(1-partial);
            double v=y+p.y[i]+(p.oy[i]-p.y[i])*(1-partial);
            double w=z+p.z[i]+(p.oz[i]-p.z[i])*(1-partial);
            double dx=i%2==0?.022:0,dz=.022-dx;
            for(int sign=-1;sign<=1;sign+=2){
                double a=(X+u)*.5+dx*sign,b=(Y+v)*.5,c=(Z+w)*.5+dz*sign;
                int metal=sign>0?0xe3d3b5:0x564d49;
                line(X,Y,Z,a,b,c,.008,.008,metal,.92F,.94F);
                line(a,b,c,u,v,w,.008,.008,metal,.94F,.92F);
            }
            X=u;Y=v;Z=w;
        }
        glow(X,Y,Z,.14,color,.51F);
        glow(X,Y,Z,.049,0xfffaf3,.96F);
    }
    static int lights(MinecraftClient mc,java.nio.ByteBuffer data){
        if(!Config.get("habitatfx")||drops.isEmpty())return 0;
        var camera=mc.gameRenderer.getCamera();
        var eye=camera.getCameraPos();
        var inv=camera.getRotation().conjugate(new org.joml.Quaternionf());
        int used=0;
        for(var e:drops.entrySet()){
            var b=e.getKey();var p=e.getValue();
            var delta=b.toCenterPos().subtract(eye);
            if(delta.lengthSquared()>81||mc.player.age-p.last>2)continue;
            var v=new org.joml.Vector3f((float)delta.x,(float)delta.y,(float)delta.z).rotate(inv);
            if(v.z>-.65F)continue;
            var motion=new org.joml.Vector3f((float)(p.x[7]*.34),0,(float)(p.z[7]*.34)).rotate(inv);
            data.putFloat(v.x).putFloat(v.y).putFloat(-v.z).putFloat(1);
            data.putFloat(motion.x).putFloat(motion.y).putFloat(-motion.z).putFloat(0);
            if(++used>=4)break;
        }
        return used;
    }
    static boolean hanging(){return !drops.isEmpty()&&Config.get("habitatfx");}
    static void trim(BlockState s,double x,double y,double z,double t,int seed,int color){
        double dx,dz,top;
        if(s.getBlock() instanceof WallBannerBlock){
            var side=s.get(WallBannerBlock.FACING);
            dx=side.getOffsetX();dz=side.getOffsetZ();
            x-=dx*.409;z-=dz*.409;top=y+.94;
        }else{
            double angle=s.get(BannerBlock.ROTATION)*PI/8;
            dx=-sin(angle);dz=cos(angle);top=y+1.99;
        }
        double gust=Rain.windX*dx+Rain.windZ*dz;
        for(int sign=-1;sign<=1;sign+=2){
            double X=x+dz*sign*.413,Z=z-dx*sign*.413,Y=top;
            for(int i=1;i<=12;i++){
                double u=i/12.,h=top-u*1.65;
                double f=.075+u*u*(.12+gust*.16+.11*sin(t*2.8-i*.47+seed+sign*.45));
                double a=x+dz*sign*.413+dx*f,b=z-dx*sign*.413+dz*f;
                line(X,Y,Z,a,h,b,.009,.009,Ui.lerp(color,0xfff1cb,.37F),.78F,.85F);
                X=a;Z=b;Y=h;
            }
        }
    }
    static void portal(World w,BlockPos pos,double x,double y,double z,boolean across,double t){
        // Reconstruct a continuous ridge in portal coordinates. Each block clips its own strip.
        if(x*x+y*y+z*z>180)return;
        boolean home=w.getRegistryKey()==World.NETHER;
        double horizontal=across?x:z,normal=across?z:x;
        double d=normal-copySign(.135,normal);
        if(GateMemory.draw(pos,horizontal,y,d,across))return;
        int row=0;
        while(row<12&&w.getBlockState(pos.down(row+1)).isOf(Blocks.NETHER_PORTAL))row++;
        int axis=across?pos.getX():pos.getZ();
        for(int layer=0;layer<3;layer++){
            int color=home?new int[]{0x86cfff,0x639691,0x223650}[layer]:new int[]{0xff8940,0x9e3651,0x270e35}[layer];
            double parallax=(.8-.28*layer)/max(.7,abs(normal));
            for(int i=0;i<6;i++){
                double left=horizontal-.5+i/6.,right=left+1./6;
                double u=axis+i/6.+left*parallax;
                double ridge=2.16-.63*layer+.32*sin(u*3+layer)+.25*cos(u*5)+.08*sin(u*11+t*.42);
                double a=y+clamp(ridge-row-y*parallax,0.,1.);
                if(a<=y)continue;
                double plane=d-copySign(.005*layer,d);
                double X=across?left:plane,Z=across?plane:left,U=across?right:plane,V=across?plane:right;
                quad(X,y,Z,color,.65F,U,y,V,color,.65F,U,a,V,color,.81F,X,a,Z,color,.81F);
            }
        }
    }
}
