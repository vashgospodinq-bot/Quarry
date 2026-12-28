package quarry.client;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import static java.lang.Math.*;

/** A coarse, connection-local view sampled at the last exit. Never queries unloaded dimensions. */
final class GateMemory {
    private record Gate(Object dimension,BlockPos base,boolean alongX,int width,int height){}
    private static final int W=24,H=24;
    private static final Map<Gate,int[]> pictures=new LinkedHashMap<>();
    private static Object connection,dimension;
    private static Gate entry,pending;
    private static Vec3d eye,forward,side;
    private static int wait,index;
    private static long touched;
    private static int[] image;

    static void tick(MinecraftClient mc){
        if(connection!=mc.getNetworkHandler()||!Config.get("gatefx")){
            connection=mc.getNetworkHandler();dimension=null;pictures.clear();entry=pending=null;
            if(!Config.get("gatefx"))return;
        }
        var world=mc.world;var player=mc.player;
        if(world==null||player==null)return;
        long now=System.nanoTime();
        if(dimension!=world.getRegistryKey()){
            pending=entry!=null&&now-touched<15000000000L?entry:null;
            dimension=world.getRegistryKey();entry=null;wait=6;index=0;
        }
        var pos=player.getBlockPos();
        var state=world.getBlockState(pos);
        if(state.isOf(Blocks.NETHER_PORTAL)){
            boolean along=state.get(NetherPortalBlock.AXIS)==Direction.Axis.X;
            var step=along?Direction.EAST:Direction.SOUTH;
            int i=0;
            while(i++<21&&world.getBlockState(pos.down()).isOf(Blocks.NETHER_PORTAL))pos=pos.down();
            i=0;while(i++<21&&world.getBlockState(pos.offset(step.getOpposite())).isOf(Blocks.NETHER_PORTAL))pos=pos.offset(step.getOpposite());
            int width=1,height=1;
            while(width<21&&world.getBlockState(pos.offset(step,width)).isOf(Blocks.NETHER_PORTAL))width++;
            while(height<21&&world.getBlockState(pos.up(height)).isOf(Blocks.NETHER_PORTAL))height++;
            entry=new Gate(dimension,pos,along,width,height);touched=now;
        }
        if(pending==null||wait-->0)return;
        if(index==0){
            eye=player.getEyePos();double angle=toRadians(player.getYaw());
            forward=new Vec3d(-sin(angle),0,cos(angle));
            side=new Vec3d(-cos(angle),0,-sin(angle));image=new int[W*H];
        }
        for(int k=0;k<48&&index<image.length;k++,index++){
            double u=((index%W+.5)/W-.5)*1.65,v=((index/W+.5)/H-.5)*2.;
            var end=eye.add(forward.add(side.multiply(u)).add(0,v,0).normalize().multiply(30));
            var hit=world.raycast(new RaycastContext(eye,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.ANY,player));
            int sky=dimension==World.NETHER?0x852832:world.isDay()?0x83b9ed:0x171936;
            int color=sky;
            if(hit.getType()==HitResult.Type.BLOCK){
                var b=hit.getBlockPos();
                int c=world.getBlockState(b).getMapColor(world,b).color;
                int light=world.getLightLevel(b.offset(hit.getSide()));
                double facing=hit.getSide()==Direction.UP?1:hit.getSide().getAxis()==Direction.Axis.Z?.85:.72;
                int lit=Ui.lerp(0x080616,c,(float)(facing*(.28+.72*light/15.)));
                color=Ui.lerp(lit,sky,(float)(hit.getPos().distanceTo(eye)/80));
            }
            image[index]=color;
        }
        if(index==image.length){
            pictures.put(pending,image);pending=null;
            if(pictures.size()>8)pictures.remove(pictures.keySet().iterator().next());
        }
    }
    static boolean draw(BlockPos b,double horizontal,double y,double plane,boolean along){
        for(var pair:pictures.entrySet()){
            var g=pair.getKey();
            if(g.dimension!=dimension||g.alongX!=along)continue;
            var offset=b.subtract(g.base);
            int col=along?offset.getX():offset.getZ(),row=offset.getY();
            if((along?offset.getZ():offset.getX())!=0||col<0||col>=g.width||row<0||row>=g.height)continue;
            int nx=max(1,W/g.width),ny=max(1,H/g.height);
            for(int j=0;j<ny;j++)for(int i=0;i<nx;i++){
                double l=horizontal-.5+i/(double)nx,r=l+1./nx,lo=y+j/(double)ny,hi=lo+1./ny;
                int sx=(int)(W*(col+(i+.5)/nx)/g.width),sy=(int)(H*(row+(j+.5)/ny)/g.height);
                if(plane<0)sx=W-1-sx;
                int c=pair.getValue()[sy*W+sx];
                double x=along?l:plane,z=along?plane:l,X=along?r:plane,Z=along?plane:r;
                Gfx.quad(x,lo,z,c,.86F,X,lo,Z,c,.86F,X,hi,Z,c,.86F,x,hi,z,c,.86F);
            }
            return true;
        }
        return false;
    }
}
