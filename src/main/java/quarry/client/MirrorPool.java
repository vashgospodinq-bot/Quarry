package quarry.client;

import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** A 24x24 bit mask of the largest nearby water plane. Empty cells never receive SSR. */
final class MirrorPool {
    private static final int[] rows=new int[24];
    private static final int[][] masks=new int[8][24];
    private static final int[] count=new int[8];
    private static int x,z,age,level;
    private static float height;
    private static Object world;
    private static boolean found;
    private static final PoolWave field=new PoolWave();
    static void update(MinecraftClient mc){
        int oldX=x,oldZ=z;
        float prev=height;
        Object before=world;
        scan(mc);
        if(!found||world!=before||Math.abs(prev-height)>.1)field.clear();
        if(!found)return;
        field.shift(x-oldX,z-oldZ);
        var p=mc.player.hasVehicle()?mc.player.getVehicle():mc.player;
        double rate=Math.sqrt(p.getVelocity().horizontalLengthSquared());
        float push=p.isTouchingWater()&&Math.abs(p.getY()-height)<1.9?(float)Math.min(.14,rate*.51):0;
        field.step(rows,p.getBlockX()-x,p.getBlockZ()-z,push);
    }
    static void waves(ByteBuffer data){
        for(float h:field.height)data.putFloat(h);
    }
    private static void scan(MinecraftClient mc){
        if(mc.world==null||mc.player==null||!Config.get("surfacefx")){
            found=false;world=null;return;
        }
        var p=mc.player.getBlockPos();
        if(world==mc.world&&mc.player.age-age<8&&Math.abs(p.getX()-x-12)<3&&Math.abs(p.getZ()-z-12)<3&&level==p.getY())return;
        age=mc.player.age;world=mc.world;x=p.getX()-12;z=p.getZ()-12;level=p.getY();
        Arrays.fill(count,0);for(int[] m:masks)Arrays.fill(m,0);
        var cursor=new BlockPos.Mutable();
        int best=0;
        for(int j=0;j<24;j++)for(int i=0;i<24;i++){
            if(!mc.world.isChunkLoaded((x+i)>>4,(z+j)>>4))continue;
            for(int k=0;k<8;k++){
                cursor.set(x+i,level+1-k,z+j);
                var state=mc.world.getBlockState(cursor);
                if(state.isAir())continue;
                if(state.isOf(net.minecraft.block.Blocks.WATER)&&state.getFluidState().isStill()&&mc.world.getBlockState(cursor.up()).isAir()){
                    masks[k][j]|=1<<i;
                    if(++count[k]>count[best])best=k;
                }
                break;
            }
        }
        height=level+1-best+8/9f;found=count[best]>0;
        System.arraycopy(masks[best],0,rows,0,24);
    }
    static boolean active(MinecraftClient mc){return found&&world==mc.world&&!mc.player.isSubmergedInWater()&&Config.get("surfacefx");}
    static void write(ByteBuffer data,MinecraftClient mc){
        Vec3d eye=mc.gameRenderer.getCamera().getCameraPos();
        data.putFloat((float)(eye.x-x)).putFloat((float)(eye.y-height)).putFloat((float)(eye.z-z))
            .putFloat(active(mc)?Config.setting("surfacefx","mirror")*.01f:0);
        for(int row:rows)data.putInt(row);
    }
}
