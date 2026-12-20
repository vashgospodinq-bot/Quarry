package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** World coordinates are captured once. All animation uses interpolated game ticks. */
final class Spectacle {
   private record Event(String id,double x,double y,double z,int birth,int life,double yaw){}
   private static final ArrayDeque<Event> events=new ArrayDeque<>();
   private static boolean grounded;
   private static double px,py,pz,stride,velocity;
   private static float swing;
   static void clear(){events.clear();swing=0;stride=0;velocity=0;}
   private static boolean active(String id){
      int style=switch(id){
         case "realitybreak" -> 9;
         case "timefracture" -> 10;
         case "soulstealer" -> 11;
         case "origami" -> 12;
         case "portalend" -> 13;
         default -> -1;
      };
      if(style<0)return Config.get(id);
      return Config.get("killfx") && (Config.setting("killfx","style")==style || Config.setting("killfx",id)==1);
   }
   private static void emit(String id,double x,double y,double z,int tick,int life,double yaw){
      if(!active(id))return;
      while(events.size()>=Config.budget(32))events.removeFirst();
      events.addLast(new Event(id,x,y,z,tick,life,yaw));
   }
   static void kill(LivingEntity e,int tick){
      double x=e.getX(),y=e.getY()+e.getHeight()*.5,z=e.getZ();
      emit("realitybreak",x,y,z,tick,26,0);
      emit("timefracture",x,y,z,tick,34,0);
      emit("soulstealer",x,y,z,tick,26,0);
      emit("portalend",x,y,z,tick,48,0);
      emit("origami",x,y,z,tick,42,0);
   }
   static void hit(LivingEntity e,int tick){
      emit("crystalhit",e.getX(),e.getY()+e.getHeight()*.6,e.getZ(),tick,17,0);
      emit("icebloom",e.getX(),e.getY(),e.getZ(),tick,16,0);
      emit("stormcage",e.getX(),e.getY(),e.getZ(),tick,12,0);
   }
   static void tick(ClientPlayerEntity p,int tick){
      events.removeIf(e->tick-e.birth>=e.life || !active(e.id));
      double x=p.getX(),y=p.getY(),z=p.getZ(),yaw=toRadians(p.getYaw());
      double dx=x-px,dz=z-pz,dist=hypot(dx,dz);
      boolean ground=p.isOnGround(),walking=!p.hasVehicle()&&!p.isTouchingWater();
      float arm=p.getHandSwingProgress(1);
      if(tick>1 && walking){
         if(dist>7 || abs(y-py)>7){
            emit("moonarch",px,py,pz,tick,40,yaw);
            emit("moonarch",x,y,z,tick,40,yaw);
            stride=0;
         }else{
            if(ground && !grounded && velocity<-.16)emit("lotusland",x,y+.045,z,tick,31,yaw);
            if(grounded && !ground && p.getVelocity().y>.18)emit("superjump",px,py+.05,pz,tick,22,yaw);
            if(ground && dist>.01 && (stride+=dist)>.76){
               emit("voidsteps",x,y+.035,z,tick,20,yaw);
               stride=0;
            }
            if(p.isSprinting() && dist>.05)emit("cometwake",x,y+.84,z,tick,12,yaw);
         }
      }
      if(arm>0 && (swing<=0 || swing>arm)){
         double pitch=toRadians(p.getPitch());
         emit("animeslash",x-sin(yaw)*cos(pitch)*1.5,p.getEyeY()-sin(pitch)*1.5,z+cos(yaw)*cos(pitch)*1.5,tick,9,yaw);
      }
      px=x;py=y;pz=z;grounded=ground;swing=arm;velocity=p.getVelocity().y;
   }
   static void draw(Vec3d cam,double x,double y,double z,double time,boolean third){
      double t=time*.05;
      Beyond.draw(cam,t);
      Stage.effects(x,y,z);
      if(third && Config.get("celestialdragon"))dragon(x,y,z,t);
      if(third && Config.get("astralkoi"))koi(x,y,z,t);
      if(third && Config.get("runebelt"))runes(x,y,z,t);
      if(Config.get("blacksun"))sun(t);
      if(Config.get("oceansky"))ocean(t);
      if(Config.get("starmap"))constellations(t);
      if(Config.get("neonrain"))rain(x,y,z,t);
      if(Config.get("jellyfish"))jellies(x,y,z,t);
      if(Config.get("skylanterns"))lanterns(x,y,z,t);
      if(Config.get("fireflygrove"))flies(x,y,z,t);
      for(Event e:events){
         double a=clamp((time-e.birth)/e.life,0,1);
         double u=e.x-cam.x,v=e.y-cam.y,w=e.z-cam.z;
         float f=(float)sin(PI*a);
         switch(e.id){
            case "portalend" -> Beyond.portal(u,v,w,a,f);
            case "crystalhit" -> Beyond.crystal(u,v,w,a,f);
            case "realitybreak" -> cracks(u,v,w,a,f);
            case "timefracture" -> clock(u,v,w,a,f);
            case "soulstealer" -> soul(u,v,w,a,x,y+1,z);
            case "origami" -> birds(u,v,w,a,f);
            case "icebloom" -> ice(u,v,w,a,f);
            case "stormcage" -> cage(u,v,w,a,f);
            case "moonarch" -> gate(u,v,w,a,f,e.yaw);
            case "animeslash" -> slash(u,v,w,a,f,e.yaw);
            case "voidsteps" -> portal(u,v,w,a,f);
            case "lotusland" -> lotus(u,v,w,a,f);
            case "superjump" -> nova(u,v,w,a,f);
            case "cometwake" -> {
               if(third)for(int i=-1;i<=1;i++){
                  double s=.3*i+.14*sin(6*a+i);
                  glow(u+s*cos(e.yaw),v+.24*cos(a*5+i),w+s*sin(e.yaw),.14*(1-a),i==0?-1:Config.uiAccent(),.84F*(1-(float)a));
               }
            }
         }
      }
   }
   private static void beam(double x,double y,double z,double u,double v,double w,double r,int c,float f){
      line(x,y,z,u,v,w,r,r*.72,c,f,f*.8F);
   }
   private static void screen(double x,double y,double z,double a,double b,double c,double d,double thick,int col,float f){
      beam(x+rx*a+ux*b,y+ry*a+uy*b,z+rz*a+uz*b,x+rx*c+ux*d,y+ry*c+uy*d,z+rz*c+uz*d,thick,col,f);
   }
   private static void cracks(double x,double y,double z,double a,float f){
      double radius=min(1,a*5)*1.75;
      for(int i=0;i<Config.budget(14);i++){
         double angle=i*2.4,u=0,v=0;
         for(int j=1;j<=6;j++){
            double h=angle+.31*(rnd(i,j)-.5),r=radius*j/6;
            double p=r*cos(h),q=r*sin(h);
            screen(x,y,z,u,v,p,q,.058,0x6c4cff,f*.8F);
            screen(x,y,z,u,v,p,q,.016,-1,f);
            if(j==3)screen(x,y,z,p,q,p+.38*sin(h),q-.38*cos(h),.022,0xbdefff,f);
            u=p;v=q;
         }
      }
   }
   private static void clock(double x,double y,double z,double a,float f){
      double split=pow(max(0,a*2-1),2);
      for(int i=0;i<60;i++){
         double angle=i*TAU/60+split*sin(i*7.4),r=.86+1.6*split*rnd(i,5);
         double d=r-(i%5==0?.2:.07),offset=-split*rnd(i,2);
         screen(x,y,z,r*cos(angle),offset+r*sin(angle),d*cos(angle),offset+d*sin(angle),.032,i%5==0?-1:0xffb951,f);
      }
      for(int i=1;i<=2;i++)screen(x,y,z,0,0,.36*i*cos(i*9*a),.36*i*sin(i*9*a),.05,0xffd78e,f);
      glow(x,y,z,.115,-1,f);
   }
   private static void soul(double x,double y,double z,double a,double tx,double ty,double tz){
      for(int i=0;i<15;i++){
         double p=max(0,a-i*.013),k=p*p*(3-2*p),r=sin(PI*p),size=1-i/15.;
         glow(x+(tx-x)*k+.62*r*cos(p*7),y+(ty-y)*k+1.65*r,z+(tz-z)*k+.62*r*sin(p*7),
            (.07+.19*size)*r,i==0?-1:0x4dffed,(float)(size*min(1,(1-a)*6)));
      }
   }
   private static void birds(double x,double y,double z,double a,float f){
      for(int i=0;i<Config.budget(13);i++){
         double s=i*2.4,r=a*(2+2*rnd(i,4)),dx=x+r*cos(s),dy=y+a*(1+3*rnd(i,3)),dz=z+r*sin(s);
         for(int side:new int[]{-1,1}){
            double w=side*.32,h=.23*sin(a*26+i);
            quad(dx,dy,dz,-1,f,dx+w*sin(s),dy+h,dz-w*cos(s),0xff8dbb,f,
               dx-.15*cos(s),dy+.04,dz-.15*sin(s),0xffcaec,f,dx-.24*cos(s),dy-.09,dz-.24*sin(s),0xa373ff,f);
         }
      }
   }
   private static void ice(double x,double y,double z,double a,float f){
      for(int i=0;i<10;i++){
         double s=i*TAU/10,r=.48+.32*a,h=(.6+1.25*rnd(i,8))*f;
         double u=x+r*cos(s),w=z+r*sin(s);
         line(u,y,w,u+.18*cos(s),y+h,w+.18*sin(s),.21,.002,0x58cfff,f,f);
         line(u,y,w,u+.18*cos(s),y+h,w+.18*sin(s),.07,.001,-1,f,f);
      }
   }
   private static void cage(double x,double y,double z,double a,float f){
      for(int i=0;i<6;i++){
         double s=i*TAU/6+a,px=x,py=y,pz=z;
         for(int j=1;j<=12;j++){
            double k=j/12.,r=sin(k*PI)*(.68+.13*cos(27*a+i+17*j));
            double u=x+r*cos(s),v=y+2.35*k,w=z+r*sin(s);
            beam(px,py,pz,u,v,w,.077,0x995fff,f);
            beam(px,py,pz,u,v,w,.018,-1,f);
            px=u;py=v;pz=w;
         }
      }
   }
   private static void gate(double x,double y,double z,double a,float f,double yaw){
      for(int i=0;i<48;i++){
         double s=i*TAU/48+a*2,r=1.14*min(1,5*a),u=cos(s)*r,v=cos(s+.125)*r;
         beam(x+cos(yaw)*u,y+1.14+r*sin(s),z+sin(yaw)*u,x+cos(yaw)*v,y+1.14+r*sin(s+.125),z+sin(yaw)*v,.13,0x85aaff,f);
         if(i%4==0)glow(x+cos(yaw)*u,y+1.14+r*sin(s),z+sin(yaw)*u,.135,-1,f);
      }
   }
   private static void slash(double x,double y,double z,double a,float f,double yaw){
      for(int side:new int[]{-1,1})for(int i=0;i<24;i++){
         double k=i/24.,l=k+1./24,u=(k-.5)*3+a-.5,v=(l-.5)*3+a-.5;
         double p=.43*sin(PI*k),q=.43*sin(PI*l);
         double x0=x+cos(yaw)*u-sin(yaw)*p,z0=z+sin(yaw)*u+cos(yaw)*p;
         double x1=x+cos(yaw)*v-sin(yaw)*q,z1=z+sin(yaw)*v+cos(yaw)*q;
         beam(x0,y+u*.44*side,z0,x1,y+v*.44*side,z1,p*.36,side<0?0xff5684:0x9c6cff,f);
         beam(x0,y+u*.44*side,z0,x1,y+v*.44*side,z1,p*.09,-1,f);
      }
   }
   private static void portal(double x,double y,double z,double a,float f){
      ring(x,y,z,.18*f,.18*f,0x110821,f);
      ring(x,y+.01,z,.36*f,.042,0xac62ff,f);
      for(int i=0;i<6;i++)glow(x+.29*f*cos(i+5*a),y+.03,z+.29*f*sin(i+5*a),.065,-1,f);
   }
   private static void lotus(double x,double y,double z,double a,float f){
      for(int i=0;i<14;i++){
         double s=i*TAU/14,r=(i%2==0?1.4:1)*sqrt(a),u=r*cos(s),w=r*sin(s),b=.24*f,h=.6*(1-a);
         quad(x,y,z,0xffef9e,f,x+u*.6-b*sin(s),y+.16,z+w*.6+b*cos(s),0xed5fbb,f,
            x+u,y+h,z+w,0xffeffa,f,x+u*.6+b*sin(s),y+.16,z+w*.6-b*cos(s),0xf582b7,f);
      }
   }
   private static void nova(double x,double y,double z,double a,float f){
      ring(x,y,z,2.9*sqrt(a),.18*(1-a),0xffb666,f);
      glow(x,y+.2,z,.84*(1-a),0xffedc4,f);
      for(int i=0;i<18;i++){
         double s=i*TAU/18,r=2.8*a;
         line(x+r*cos(s),y+.4*f,z+r*sin(s),x+1.38*r*cos(s),y+.8*f,z+1.38*r*sin(s),.084,.001,0xff8862,f,0);
      }
   }
   private static void dragon(double x,double y,double z,double t){
      double head=t*.94,dx=x+2.35*cos(head),dy=y+1.8+.56*sin(3*head),dz=z+2.35*sin(head);
      int n=Config.budget(70);
      for(int i=1;i<=n;i++){
         double k=i/(double)n,s=head-4.9*k,r=2.35+.42*sin(k*9),u=x+r*cos(s),v=y+1.8+.56*sin(s*3),w=z+r*sin(s);
         double width=.21*(1-k)+.018;
         int c=Ui.lerp(0x51ffeb,0x7958ff,(float)k);
         beam(dx,dy,dz,u,v,w,width*1.6,c,.9F);
         beam(dx,dy+.05,dz,u,v+.05,w,width*.46,0xeafffc,.93F);
         if(i%3==1)line(dx,dy,dz,u,v+width*2,w,width*.62,0,0xffdf7a,.94F,.72F);
         if(i==1){
            glow(dx,dy,dz,.36,c,.97F);
            beam(dx,dy,dz,dx-.42*sin(s),dy-.09,dz+.42*cos(s),.18,0x81fafa,1);
            for(int side=-1;side<=1;side+=2){
               double a=dx+.16*side*cos(s),b=dz+.16*side*sin(s);
               glow(a-.15*sin(s),dy+.06,b+.15*cos(s),.095,0xffc833,1);
               line(a,dy,b,a+.5*sin(s),dy+.48,b-.5*cos(s),.095,.005,0xffc565,1,1);
               for(int j=1;j<=8;j++){
                  double p=j/8.,m=(j-1)/8.;
                  beam(a+m*side*cos(s),dy+.23*sin(t*4+5*m),b+m*side*sin(s),a+p*side*cos(s),dy+.23*sin(t*4+5*p),b+p*side*sin(s),.028,0xffc863,.9F);
               }
            }
         }
         dx=u;dy=v;dz=w;
      }
   }
   private static void koi(double x,double y,double z,double t){
      for(int side=0;side<2;side++){
         double s=t*1.32+side*PI,dx=x+1.28*cos(s),dy=y+.89+.39*sin(2*s+side*3),dz=z+1.28*sin(s);
         for(int j=1;j<=14;j++){
            double k=j/14.,a=s-k*.58,r=1.28+.155*k*sin(t*7-k*6);
            double u=x+r*cos(a),v=y+.89+.39*sin(2*a+side*3),w=z+r*sin(a);
            int c=j%5<2?-1:side==0?0xff6644:0x46eaff;
            beam(dx,dy,dz,u,v,w,.035+.125*sin(PI*k),c,1);
            if(j==14 || j==5)for(int sign=-1;sign<=1;sign+=2)
               line(u,v,w,u+.24*sin(a)+sign*.15*cos(a),v+.11*sign,w-.24*cos(a)+sign*.15*sin(a),.086,.01,c,.94F,.23F);
            dx=u;dy=v;dz=w;
         }
      }
   }
   private static void runes(double x,double y,double z,double t){
      for(int i=0;i<12;i++){
         double a=i*TAU/12+t*.72,u=x+cos(a),v=y+1+.21*sin(a*2),w=z+sin(a);
         double dx=.11*sin(a),dz=-.11*cos(a);
         int ink=Config.themeColor(Config.theme(),a);
         beam(u,v-.14,w,u,v+.14,w,.027,ink,1);
         for(int j=0;j<3;j++){
            double h=.12*(j-1),side=(i&(1<<j))==0?-1:1;
            beam(u,v+h,w,u+dx*side,v+h+(j==2?-.09:.09),w+dz*side,.025,ink,.96F);
         }
      }
   }
   private static void sun(double t){
      double x=22,y=31,z=-33,r=5;
      // Fixed celestial disc, perpendicular to its world-space direction.
      for(int i=0;i<72;i++){
         double a=TAU*i/72,b=TAU*(i+1)/72;
         double u=.832*cos(a)-.342*sin(a),v=.788*sin(a),w=.555*cos(a)+.512*sin(a);
         double p=.832*cos(b)-.342*sin(b),q=.788*sin(b),s=.555*cos(b)+.512*sin(b);
         double size=6.5+.45*sin(6*a+t)+.63*cos(13*a-t*2);
         quad(x,y,z,0x01010c,1,x+r*u,y+r*v,z+r*w,0x19091c,1,x+r*p,y+r*q,z+r*s,0x19091c,1,x,y,z,0x01010c,1);
         quad(x+r*u,y+r*v,z+r*w,0xffe185,1,x+r*p,y+r*q,z+r*s,0xffa13d,1,
            x+p*size,y+q*size,z+s*size,0xf73a13,0,x+u*size,y+v*size,z+w*size,0xf73a13,0);
         beam(x+r*u,y+r*v,z+r*w,x+r*p,y+r*q,z+r*s,.24,0xffedaa,1);
      }
   }
   private static void ocean(double t){
      int n=Config.budget(24);
      for(int i=0;i<n;i++)for(int j=0;j<8;j++){
         double a=i*TAU/n,b=(i+1)*TAU/n,r=j*5,s=r+5;
         float f=(float)(.32+.15*cos(t+a*3+j));
         int c=Ui.lerp(0x18f3e9,0x163fb6,j/8F);
         quad(r*cos(a),24,r*sin(a),c,f,r*cos(b),24,r*sin(b),c,f,
            s*cos(b),24,s*sin(b),c,f*.77F,s*cos(a),24,s*sin(a),c,f*.77F);
         double h=23+.64*cos(t+a*3+j),k=23+.64*cos(t+b*3+j);
         if(j>0)beam(r*cos(a),h,r*sin(a),r*cos(b),k,r*sin(b),.16,0x9dfff6,f);
         if(j==3)quad(r*cos(a),h,r*sin(a),0xb6fffa,f,r*cos(a+.09),h,r*sin(a+.09),0x46bfff,f,
            s*cos(a+.15),3,s*sin(a+.15),0x5adbff,0,s*cos(a),3,s*sin(a),0x43eeff,0);
      }
   }
   private static void constellations(double t){
      for(int i=0;i<Config.budget(14);i++){
         double a=i*2.4+t*.017,u=33*cos(a),w=33*sin(a),v=10+25*rnd(i,1);
         for(int j=0;j<6;j++){
            double p=u+6*(rnd(i,10+j)-.5),q=v+3*(rnd(i,20+j)-.42),s=w+6*(rnd(i,30+j)-.5);
            beam(u,v,w,p,q,s,.065,0x98bdff,.48F);
            glow(u,v,w,.33+.13*sin(t*3+i+j),-1,.94F);
            u=p;v=q;w=s;
         }
      }
   }
   private static void rain(double x,double y,double z,double t){
      for(int i=0;i<Config.budget(108);i++){
         double u=x+22*(rnd(i,1)-.5),w=z+22*(rnd(i,2)-.5);
         double k=(rnd(i,3)+t*(.65+.43*rnd(i,4)))%1;
         if(hypot(u-x,w-z)<1.6)continue;
         double v=y+(1-k)*12;
         int c=i%2==0?0x47eaff:0xff51d8;
         line(u,v,w,u+.14,v+1.4,w,.041,.003,c,.89F,0);
         if(k>.9)glow(u,y+.05,w,.24,c,(float)((k-.9)*7));
      }
   }
   private static void jellies(double x,double y,double z,double t){
      for(int i=0;i<4;i++){
         double a=t*.17+i*1.57,u=x+5*cos(a),w=z+5*sin(a),v=y+3+sin(t+i),r=.42+.083*sin(3*t+i);
         int c=i%2==0?0xef8eff:0x71e0ff;
         glow(u,v,w,r*1.65,c,.65F);
         for(int j=0;j<12;j++){
            double b=TAU*j/12,p=u+r*cos(b),q=w+r*sin(b);
            beam(p,v,q,u,v+.34,w,.14,c,.69F);
            if(j%2==0)for(int k=0;k<6;k++){
               double s=p+.14*sin(t*3+k*.66+i),d=p+.14*sin(t*3+(k+1)*.66+i);
               beam(s,v-k*.19,q,d,v-(k+1)*.19,q,.029,c,.79F-k*.11F);
            }
         }
      }
   }
   private static void lanterns(double x,double y,double z,double t){
      for(int i=0;i<Config.budget(18);i++){
         double a=i*2.4,r=6+12*rnd(i,6),k=(t*.044+rnd(i,8))%1;
         double u=x+r*cos(a)+sin(t+i),v=y+18*k,w=z+r*sin(a);
         float f=(float)sin(k*PI);
         glow(u,v,w,.95,0xff8b18,.71F*f);
         for(int j=0;j<4;j++){
            double p=j*PI*.5,b=p+PI*.5;
            quad(u+.29*cos(p),v,w+.29*sin(p),0xffc342,f,u+.29*cos(b),v,w+.29*sin(b),0xffc342,f,
               u+.36*cos(b),v+.74,w+.36*sin(b),0xf44117,f,u+.36*cos(p),v+.74,w+.36*sin(p),0xf44117,f);
         }
      }
   }
   private static void flies(double x,double y,double z,double t){
      for(int i=0;i<Config.budget(55);i++){
         double u=x+17*(rnd(i,5)-.5)+cos(t+i),w=z+17*(rnd(i,4)-.5)+sin(t*1.2+i);
         double v=y+1+.84*sin(t*1.6+i*3);
         float f=(float)(.5+.48*sin(i+t*3));
         glow(u,v,w,.17,0xbcff3b,f*.42F);
         glow(u,v,w,.042,0xfffc98,f);
      }
   }
}
