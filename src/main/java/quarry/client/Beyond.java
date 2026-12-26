package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class Beyond {
   private static long birth;
   private static double yaw;
   static void reset(){birth=0;}
   static void launch(){
      var mc=MinecraftClient.getInstance();
      if(mc.player==null)return;
      yaw=toRadians(mc.gameRenderer.getCamera().getYaw());
      birth=System.nanoTime();
   }
   static void dust(DrawContext g,int w,int h,int mx,int my){
      double t=System.nanoTime()*1e-9;
      for(int i=0;i<54;i++){
         double k=.01+.03*rnd(i,34);
         int x=(int)(rnd(i,18)*w+(w*.5-mx)*k+sin(t*.4+i)*6);
         int y=(int)(rnd(i,51)*h+(h*.5-my)*k+cos(t*.6+i)*8);
         int a=(int)(100+85*sin(t+i));
         g.fill(x,y,x+2,y+2,a<<24|0xcab4ff);
         if(i%5==0)Ui.rrect(g,x-3,y-3,8,8,4,(a/6)<<24|0xb886ff);
      }
   }
   static void intro(DrawContext g,int w,int h,float t){
      float f=min(1,(1.6F-t)*2);
      int x=w/2,y=h/2,r=(int)(36+18*exp(-4*t));
      g.fill(0,0,w,h,((int)(255*f)<<24)|0x090616);
      for(int i=9;i>0;i--){
         int s=r+i*6;
         Ui.rrect(g,x-s,y-s,s*2,s*2,s,((int)(13*f)<<24)|0x963fff);
      }
      for(int i=0;i<46;i++){
         double a=i*2.4+t*1.7,d=55+120*exp(-t*4)*rnd(i,7);
         int u=x+(int)(cos(a)*d),v=y+(int)(sin(a)*d);
         g.fill(u,v,u+2,v+2,(int)(180*f)<<24|0xdccaff);
      }
      if(f>.01)Ui.tex(g,"quarry_mark",x-r,y-r,2*r,2*r,128,(int)(255*f)<<24|0xffffff);
   }
   // A rotating nebula converges into the Quarry monogram, then bursts outward.
   private static void show(double t){
      double form=clamp((t-.6)/1.6,0,1),out=max(0,t-3.6);
      form=form*form*(3-2*form);
      float alpha=(float)min(1,min(t*3,(5.4-t)*.65));
      double c=cos(yaw),s=sin(yaw);
      int n=Config.budget(310);
      for(int i=0;i<n;i++){
         double p=i/(double)n,b=p*7.5,r=6+24*rnd(i,4),a=t*2+r*.22+i%4*PI/2;
         double u=b<2*PI?cos(b):.24+(b-2*PI)*.84;
         double v=b<2*PI?sin(b):-.24-(b-2*PI)*.84;
         double d=7*form+out*out*r*.45;
         double x=cos(a)*r*(1-form)+d*u,y=sin(a)*r*(1-form)+d*v;
         double z=32+sin(a+i)*6*(1-form);
         int col=Ui.lerp(0xff8542ff,0xff70faff,(float)(.5+.5*cos(3*b+t)));
         glow(-s*z-c*x,y+14,c*z-s*x,.58,col,alpha*.77F);
         glow(-s*z-c*x,y+14,c*z-s*x,.18,0xffffff,alpha);
      }
   }
   static void draw(Vec3d cam,double t){
      var mc=MinecraftClient.getInstance();
      if(mc.world==null || mc.player==null)return;
      if(birth!=0){
         double age=(System.nanoTime()-birth)*1e-9;
         if(age<5.4)show(age);else reset();
      }
      double sun=(mc.world.getTimeOfDay()%24000)*PI/12000;
      float night=(float)clamp(-sin(sun)*3,0,1);
      if(Config.get("blackholesky")){
         glow(0,37,70,24,0x692aff,.62F);
         for(int i=0;i<96;i++){
            double a=i*PI/48,b=a+PI/48;
            for(int j=0;j<3;j++){
               double r=j==0?9:17+4*j,k=j==0?9:2+j;
               float f=(float)(.73+.26*cos(4*a-2*t+j));
               line(cos(a)*r,37+k*sin(a)+cos(a)*2,70-j,cos(b)*r,37+k*sin(b)+cos(b)*2,70-j,.55,.55,j==0?0xffddff:0xac6aff,f,f);
            }
            double x=cos(a)*8.7,y=37+sin(a)*8.7+cos(a)*2;
            line(0,37,68,x,y,68,.55,.52,0x050313,1,1);
         }
      }
      if(Config.get("shootingstars") && night>0)for(int i=0;i<8;i++){
         double p=(t*.19+rnd(i,45))%1;
         if(p>.38)continue;
         double x=75-330*p,y=58-99*p,z=(i%2==0?1:-1)*(38+42*rnd(i,6));
         float f=night*(float)sin(p*PI/.38);
         line(x,y,z,x+26,y+7.8,z,.13,0,0x93afff,f,0);glow(x,y,z,.75,0xe0ffff,f);
      }
      if(Config.get("sunflare") && sin(sun)>0 && mc.world.isSkyVisible(mc.player.getBlockPos())){
         double dot=fx*cos(sun)+fy*sin(sun);
         if(dot>.76)for(int i=0;i<6;i++){
            double k=1-i*.34;
            glow(18*(fx+k*(cos(sun)-fx)),18*(fy+k*(sin(sun)-fy)),18*fz*(1-k),i==0?4:.3+i*.27,
               i%2==0?0xffc57a:0x9a8fff,(float)((dot-.76)*(i==0?1.4:.48)));
         }
      }
      if(Config.get("oceandepth") && mc.player.isSubmergedInWater()){
         int surface=mc.world.getTopY(Heightmap.Type.WORLD_SURFACE,(int)floor(cam.x),(int)floor(cam.z));
         float depth=(float)clamp((surface-cam.y)/18,0,1);
         glow(fx*1.5,fy*1.5,fz*1.5,4,0x001c52,.42F*depth);
         for(int i=0;i<18;i++){
            double x=9*sin(i*7+t*.11),z=8*cos(i*5+t*.09);
            line(x,6,z,x+3,-4,z,.25,.98,0x79faff,.16F*(1-depth),0);
         }
      }
      if(Config.get("softshadows")){
         int count=0;
         for(var p:mc.world.getPlayers()){
            if(!p.isOnGround() || p.isInvisible() || p.squaredDistanceTo(mc.player)>576)continue;
            if(++count>24)break;
            double x=p.getX()-cam.x,y=p.getY()-cam.y+.015,z=p.getZ()-cam.z;
            for(int j=0;j<5;j++)ring(x-.12*cos(sun),y,z,.06+j*.105,.064,0x0a0820,.28F-j*.05F);
         }
      }
      if(Config.get("softshadows")){
         int remaining=Config.budget(28);
         var bounds=mc.player.getBoundingBox().expand(12);
         for(var item:mc.world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,bounds,e->e.isOnGround())){
            if(remaining--<=0)break;
            double x=item.getX()-cam.x,y=item.getY()-cam.y+.012,z=item.getZ()-cam.z;
            for(int i=0;i<3;i++)ring(x,y,z,.032+i*.061,.034,0x060515,.23F-i*.056F);
         }
      }
      boolean fog=Config.get("mistbanks"),snow=Config.get("snowphysics");
      if(!snow&&!fog)return;
      More.cells(cam,0,0,snow?3.4:5.8,19,snow?Config.budget(150)/100+1:1,91,(wx,wz,i,fade)->{
         double a=(rnd(i,24)+t*.27)%1;
         double wind=sin(.49*t+i)*1.7*min(1.,max(0.,(1-a)*7-1));
         double x=wx-cam.x,z=wz-cam.z;
         int h=mc.world.getTopY(Heightmap.Type.WORLD_SURFACE,(int)floor(wx),(int)floor(wz));
         double y=h-cam.y;
         if(abs(y)>17)return;
         if(fog && (!snow || (i&3)==0))glow(x+sin(t*.15+i),y+.8,z,6+sin(t*.3+i),0xc4d8f7,(float)(fade*.105));
         if(snow){
            float snowpack=EclipseWorld.snowCover();
            double r=.11+.75*snowpack*rnd(i,82);
            int col=0xd6ebff;
            float opacity=(float)(fade*snowpack*.68);
            double u=Math.floor(wx)-cam.x+.5,v=Math.floor(wz)-cam.z+.5,d=Math.min(.499,r);
            if(abs(u)+abs(v)>1.2)quad(u-d,y+.009,v-d,col,opacity,u-d,y+.009,v+d,col,opacity,u+d,y+.009,v+d,col,opacity,u+d,y+.009,v-d,col,opacity);
         }
         if(snow)glow(x+wind,y+max(.04,12-14*a),z,.062,0xe6f6ff,(float)(fade*min(.94,(1-a)*7)));
      });
   }
   static void portal(double x,double y,double z,double p,float f){
      double k=min(1,f*2),angle=atan2(-x,z),c=cos(angle),s=sin(angle);
      for(int i=0;i<60;i++){
         double a=i*PI/30+p*5,b=a+PI/30;
         double u=x+c*cos(a)*k,v=y+1.6*sin(a)*k,w=z+s*cos(a)*k;
         line(x,y,z,u,v,w,.09,.09,0x10052b,f,f);
         line(u,v,w,x+c*cos(b)*k,y+1.6*sin(b)*k,z+s*cos(b)*k,.06,.04,0xbe82ff,f,f);
         double r=k+2*(1-p)*rnd(i,14);
         glow(x+r*cos(a),y+1.6*r*sin(a),z+sin(i+p*8)*(1-p),.125,0x89faff,f);
      }
   }
   static void crystal(double x,double y,double z,double p,float f){
      for(int i=0;i<15;i++){
         double a=i*2.4+p,u=x+cos(a)*p*1.4,v=y+p*(.8+2*rnd(i,4))-2*p*p,w=z+sin(a)*p*1.4;
         line(u,v,w,u+.09*cos(a),v+.18,w+.09*sin(a),.049,0,0x75f6ff,f,f);
         line(u,v,w,u-.05*cos(a),v-.08,w-.05*sin(a),.049,0,0xa596ff,f,f);
      }
   }
}
