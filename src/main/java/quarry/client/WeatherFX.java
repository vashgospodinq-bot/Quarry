package quarry.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class WeatherFX {
   static int ground(MinecraftClient mc){
      var block=mc.world.getBlockState(mc.player.getBlockPos().down());
      if(block.isOf(net.minecraft.block.Blocks.SAND) || block.isOf(net.minecraft.block.Blocks.RED_SAND))return 0x9f7742;
      if(block.isOf(net.minecraft.block.Blocks.SNOW_BLOCK) || mc.world.getBlockState(mc.player.getBlockPos()).isOf(net.minecraft.block.Blocks.SNOW))return 0x889fcd;
      return 0x251f23;
   }
   static void print(double x,double y,double z,double c,double s,int tint,float fade){
      for(int j=0;j<4;j++){
         double p=j*.078-.135,q=p+.063;
         flat(x+c*p,z+s*p,x+c*q,z+s*q,y,j==0?.061:.08,tint,.58F*fade);
      }
   }
   static void draw(MinecraftClient mc,Vec3d cam,double t,double x,double y,double z,boolean third){
      if(Config.get("musicaura") && Media.playing() && !Config.get("streamer")){
         double beat=Media.elapsed()*Config.setting("musicaura","bpm")/60000.;
         for(int j=0;j<3;j++){
            double u=(beat/3+j/3.)%1;
            ring(x,y+.04+.25*u,z,.36+1.49*u,.048,Config.themeColor(Config.theme(),u*TAU),(float)(.86*(1-u)));
         }
      }
      if(!mc.world.getDimension().hasSkyLight())return;
      if(Config.get("godrays")){
         double day=(mc.world.getTimeOfDay()%24000)*PI/12000;
         if(sin(day)>.08)for(int k=0;k<Config.budget(28);k++){
            int bx=(int)floor(mc.player.getX()/4)*4+(int)(rnd(k,9)*24)-10;
            int bz=(int)floor(mc.player.getZ()/4)*4+(int)(rnd(k,4)*24)-10;
            int by=mc.player.getBlockY();
            if(!mc.world.isChunkLoaded(bx>>4,bz>>4) || !mc.world.isSkyVisible(new BlockPos(bx,by+1,bz)))continue;
            if(mc.world.isSkyVisible(new BlockPos(bx+1,by+1,bz)) && mc.world.isSkyVisible(new BlockPos(bx-1,by+1,bz)))continue;
            double px=bx+.5-cam.x,pz=bz+.5-cam.z;
            for(int j=0;j<5;j++){
               double a=(rnd(k,j+10)+t*.08)%1;
               glow(px+cos(day)*5*a+.38*sin(j+t),by-cam.y+10*a,pz+.35*cos(j+t*.51),.036,0xffe8a8,(float)(sin(a*PI)*.79));
            }
            line(px,by-cam.y,pz,px+cos(day)*5,by+10-cam.y,pz,.8,.15,0xffe5ab,.025F,(float)(.23*sin(day)));
         }
      }
      if(Config.get("crystalsnow"))for(int i=0;i<Config.budget(95);i++){
         double px=(rnd(i,2)*20-cam.x+sin(t*.84+i)+10),py=rnd(i,5)*14-t*(.68+rnd(i,3))-cam.y+3,pz=rnd(i,6)*20-cam.z+10;
         px-=floor(px/20)*20+10;py-=floor(py/14)*14+3;pz-=floor(pz/20)*20+10;
         if(!mc.world.isSkyVisible(BlockPos.ofFloored(px+cam.x,py+cam.y,pz+cam.z)))continue;
         double d=.034+.064*rnd(i,7);
         for(int j=0;j<3;j++){
            double b=t+i+j*PI/3,dx=d*(rx*cos(b)+ux*sin(b)),dy=d*uy*sin(b),dz=d*(rz*cos(b)+uz*sin(b));
            line(px-dx,py-dy,pz-dz,px+dx,py+dy,pz+dz,.018,.018,0xdffaff,.88F,.86F);
         }
         glow(px,py,pz,d*1.6,0x9feaff,(float)(.36+.34*cos(t*4+i)));
      }
   }
}
