package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;

/** World-anchored bursts. No particle manager or entity mutations. */
final class AuroraEffects {
   private record Burst(String key,double x,double y,double z,int start,int duration) {}
   private static final ArrayDeque<Burst> queue=new ArrayDeque<>();
   private static Object world,player;
   private static boolean wet,ground;
   private static double lastX,lastY,lastZ,vy;
   private static int tick;

   static void tick(MinecraftClient mc) {
      var p=mc.player;
      if (mc.world!=world || p!=player) {
         queue.clear(); Spectacle.clear(); tick=0; world=mc.world; player=p;
      }
      if (p==null || world==null || mc.isPaused()) return;
      tick++;
      Spectacle.tick(p,tick);
      double x=p.getX(),y=p.getY(),z=p.getZ();
      boolean now=p.isTouchingWater();
      if (tick>1) {
         if (!p.hasVehicle() && p.squaredDistanceTo(lastX,lastY,lastZ)>49) {
            add("wormhole",lastX,lastY+1,lastZ,30);
            add("wormhole",x,y+.18,z,32);
         }
         if (now && !wet && vy<-.09) add("watersplash",x,y+.26,z,18);
         if (ground && !p.isOnGround() && !now && p.getVelocity().y>.2 && !p.hasVehicle())
            add("firejump",x,lastY+.08,z,22);
      }
      lastX=x;lastY=y;lastZ=z;vy=p.getVelocity().y;wet=now;ground=p.isOnGround();
      queue.removeIf(b->tick-b.start>=b.duration || !Config.get(b.key));
   }

   private static void add(String id,double x,double y,double z,int duration) {
      if (!Config.get(id)) return;
      while (queue.size()>=(Config.get("optimize")?4:10)) queue.removeFirst();
      queue.addLast(new Burst(id,x,y,z,tick,duration));
   }
   static void hit(LivingEntity e) { Spectacle.hit(e,tick); add("rift",e.getX(),e.getY()+e.getHeight()*.55,e.getZ(),14); }
   static void kill(LivingEntity e) {
      Spectacle.kill(e,tick);
      int mode=Config.setting("killfx","style");
      if (mode==7 || mode==8) add("killfx",e.getX(),e.getY()+.72,e.getZ(),mode==7?44:33);
   }
   static void draw(Vec3d cam,double x,double y,double z,float pt,boolean third) {
      if (player==null) return;
      double time=(tick+pt)*.05;
      Spectacle.draw(cam,x,y,z,tick+pt,third);
      if (Config.get("crystalrain")) rain(x,y,z,time);
      if (third && Config.get("spaceaura")) planets(x,y,z,time);
      if (third && Config.get("swordorbit")) swords(x,y,z,time);
      for (Burst b:queue) {
         double a=clamp((tick-b.start+pt)/b.duration,0,1);
         double dx=b.x-cam.x,dy=b.y-cam.y,dz=b.z-cam.z;
         switch (b.key) {
            case "wormhole" -> portal(dx,dy,dz,a);
            case "rift" -> rift(dx,dy,dz,a);
            case "killfx" -> { if(b.duration==44) phoenix(dx,dy,dz,a);else spray(dx,dy,dz,a,2); }
            default -> spray(dx,dy,dz,a,b.key.equals("watersplash")?0:1);
         }
      }
   }

   private static void rain(double x,double y,double z,double t) {
      for(int i=0;i<Config.budget(86);i++) {
         double dx=(Gfx.rnd(i,4)-.5)*24,dz=(Gfx.rnd(i,9)-.5)*24;
         if (dx*dx+dz*dz<2) continue;
         double f=(Gfx.rnd(i,5)+t*(.29+.2*Gfx.rnd(i,8)))%1;
         float alpha=(float)sin(PI*f);
         double px=x+dx,py=y+9-f*10,pz=z+dz;
         int c=Ui.lerp(0xFF55DEFF,0xFFBE81FF,(float)Gfx.rnd(i,7));
         Gfx.line(px,py-.17,pz,px,py,pz,.002,.061,c,alpha,alpha);
         Gfx.line(px,py,pz,px,py+.19,pz,.061,.001,-1,alpha,alpha);
         Gfx.line(px,py+.1,pz,px,py+.66,pz,.024,0,c,alpha*.6F,0);
      }
   }
   private static void planets(double x,double y,double z,double t) {
      int[] colors={0xFF6ACDFF,0xFFFEB363,0xFFAD86FF,0xFF87FFCB};
      for(int i=0;i<4;i++) {
         double a=t*(.86+i*.19)+i*1.57,d=1.12+.2*i;
         double px=x+cos(a)*d,py=y+1.12+.52*sin(a*2+i),pz=z+sin(a)*d;
         double radius=.095+.025*(i%3);
         for (int j=-3;j<=3;j++) {
            double k=j/3.5;
            Gfx.ring(px,py+k*radius,pz,radius*.5*sqrt(1-k*k),radius*.52*sqrt(1-k*k),
               Ui.lerp(colors[i],-1,(float)(.24+.23*k)),.94F);
         }
         if(i==1) Gfx.ring(px,py,pz,radius*1.65,.023,0xFFFFD9A3,.88F);
         Gfx.glow(px,py,pz,radius*2,colors[i],.35F);
      }
   }
   private static void swords(double x,double y,double z,double t) {
      for(int i=0;i<4;i++) {
         double a=t*1.42+i*PI*.5,px=x+1.18*cos(a),pz=z+1.18*sin(a),py=y+1+.2*sin(a*3);
         int c=Config.themeColor(Config.theme(),a);
         Gfx.line(px,py-.56,pz,px,py+.24,pz,.003,.073,c,.95F,1);
         Gfx.line(px,py-.52,pz,px,py+.24,pz,.001,.018,-1,1,1);
         Gfx.line(px-.18*sin(a),py+.24,pz+.18*cos(a),px+.18*sin(a),py+.24,pz-.18*cos(a),.036,.036,0xFFFFCD74,1,1);
         Gfx.line(px,py+.24,pz,px,py+.47,pz,.04,.03,0xFF492D59,1,1);
         Gfx.glow(px,py+.5,pz,.087,c,.98F);
      }
   }

   private static void portal(double x,double y,double z,double a) {
      double size=pow(sin(PI*a),.45);
      for(int i=0;i<Config.budget(64);i++) {
         double k=Gfx.rnd(i,4),angle=TAU*k+9*a,r=size*(.74+.28*Gfx.rnd(i,1));
         int c=Ui.lerp(0xFF874BFF,0xFF6DF3FF,(float)k);
         Gfx.line(x+cos(angle)*r,y+sin(angle)*r*.45,z+sin(angle)*r,
            x+cos(angle+.6)*r*.9,y+sin(angle+.6)*r*.45,z+sin(angle+.6)*r*.9,.046,.007,c,(float)size,0);
      }
      Gfx.ring(x,y,z,size*.88,.04,0xFF9478FF,(float)size);
   }

   private static void rift(double x,double y,double z,double a) {
      double spread=sin(a*PI);
      for(int i=0;i<12;i++) {
         double u=i/12.,v=(i+1)/12.;
         double d=(u-.5)*.92+Gfx.rnd(i,1)*.2,e=(v-.5)*.92+Gfx.rnd(i+1,1)*.2;
         for(int side=-1;side<=1;side+=2) {
            double b=d+side*spread*sin(PI*u)*.15,c=e+side*spread*sin(PI*v)*.15;
            Gfx.line(x+Gfx.rx*b,y+u*2-1,z+Gfx.rz*b,x+Gfx.rx*c,y+v*2-1,z+Gfx.rz*c,
               .043,.04,side==1?0xFF88EAFF:0xFFBD69FF,(float)spread,(float)spread);
         }
      }
   }

   private static void spray(double x,double y,double z,double a,int kind) {
      int n=Config.budget(kind==2?58:36);
      float fade=(float)(1-a*a);
      for(int i=0;i<n;i++) {
         double angle=TAU*i/n+(kind==2?a*1.6:0),reach=(kind==0?1.4:2.4)*(.4+.6*Gfx.rnd(i,2))*a;
         double dx=x+reach*cos(angle),dz=z+reach*sin(angle);
         double dy=y+a*((kind==0?4:7)*(.54+.46*Gfx.rnd(i,3))-(kind==0?4:5)*a);
         if(kind==2) {
            double sx=.115*cos(angle+a*10),sz=.115*sin(angle+a*10);
            Gfx.quad(dx-sx,dy,dz-sz,0xFFFF497E,fade,dx,dy+.13,dz,0xFFFFB2CC,fade,
               dx+sx,dy,dz+sz,0xFFFF5787,fade,dx,dy-.08,dz,0xFFA60745,fade);
         } else {
            int col=kind==0?0xFF71DBFF:Fx.hsv(i/(float)n,.7F,1);
            Gfx.line(dx,dy,dz,dx-.17*cos(angle),dy-.26*(1-a*2),dz-.17*sin(angle),.041,.005,col,fade,0);
            Gfx.glow(dx,dy,dz,.066,col,fade);
         }
      }
      if(kind==0) Gfx.ring(x,y,z,1.6*a,.034,0xFF91EEFF,fade);
   }

   private static void phoenix(double x,double y,double z,double a) {
      y+=a*(2.7+a);
      float fade=(float)min(1,sin(PI*a)*2);
      double beat=sin(a*PI*7);
      Gfx.glow(x,y,z,.47,0xFFFF8026,fade);
      Gfx.line(x,y-.34,z,x,y+.37,z,.19,.074,0xFFFFBE43,fade,fade);
      Gfx.glow(x,y+.38,z,.135,0xFFFFEE92,fade);
      for(int side=-1;side<=1;side+=2) for(int j=0;j<15;j++) {
         double k=j/14.,d=side*(.1+1.7*k),h=.4*sin(PI*k)+k*.72*beat;
         double end=d*(1.15+.12*k);
         int color=Ui.lerp(0xFFFFCD43,0xFFFF3720,(float)k);
         Gfx.line(x+Gfx.rx*d,y+h,z+Gfx.rz*d,x+Gfx.rx*end,y+h-.22-.56*sin(PI*k),z+Gfx.rz*end,
            .105,.003,color,fade,fade*.3F);
         if(j<5) Gfx.line(x,y,z,x+Gfx.rx*d,y-1.1-.15*j,z+Gfx.rz*d,.077,.01,color,fade,0);
      }
   }
}
