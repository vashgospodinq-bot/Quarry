package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** The index is a persistent config id. Append new families after the existing ones. */
final class Nova {
   static final String[] titles={
      "Binary Suns","Crescent Arc","Sky Ladder","Comet Parade","Sky Prism","Star Vortex","Solar Spires","Orbital Map",
      "Rain Pearls","Paper Birds","Drifting Embers","Floating Glass","Dandelions","Electric Mist","Wind Threads","Frost Crosses",
      "Atom Heart","Crown Blades","Spirit Fans","Double DNA","Starlit Cloak","Magic Dice","Orbit Lanterns","Spine Sparks",
      "Lotus Seal","Time Dial","Neon Grid","Compass Rose","Ripple Maze","Bass Circle","Thorn Ring","Moon Phases",
      "Reality Crack","Impact X","Flash Iris","Shock Cubes","Hit Pulse","Ion Spray","Slash Fan","Impact Star",
      "Soul Gate","Crystal Tomb","Star Funeral","Reverse Rain","Void Cage","Final Bell","Sky Lantern","Solar Collapse",
      "Jump Blossom","Launch Pad","Spring Coil","Jump Wings","Jump Compass","Dust Crown","Jump Prism","Lift Jets",
      "Ribbon Run","Speed Arrows","Spark Boots","Prism Track","Pulse Wake","Neon Skates","Wind Tunnel","Pulse Steps"
   };
   private static final String[] family={"Небо","Воздух","Аура · F5","Под ногами","Попадание","Победа","Прыжок","Спринт"};
   private static final String[] ids=new String[titles.length];
   static {
      for(int i=0;i<ids.length;i++)ids[i]="nova"+(100+i);
   }
   static String[][] modules(String[][] old){
      String[][] out=new String[old.length+titles.length][];
      for(int i=0;i<titles.length;i++)out[i]=new String[]{"Visuals",ids[i],titles[i],"Nova · "+family[i/8]};
      System.arraycopy(old,0,out,titles.length,old.length);
      return out;
   }
   static Map<String,List<Config.Setting>> settings(Map<String,List<Config.Setting>> old){
      var map=new HashMap<>(old);
      var options=List.of(new Config.Setting("color","Palette",new String[]{"Theme","Rainbow","White","Rose","Gold","Ice"},0,0,0),
          new Config.Setting("power","Opacity %",null,10,100,85),
          new Config.Setting("speed","Speed %",null,25,200,100));
      for(String id:ids)map.put(id,options);
      return Map.copyOf(map);
   }
   private record Event(Vec3d center,long born){}
   private static final Event[] events=new Event[3];
   private static Object owner;
   private static boolean grounded;
   private static final Deque<Vec3d> path=new ArrayDeque<>();
   static void strike(LivingEntity target,boolean kill){
      events[kill?1:0]=new Event(new Vec3d(target.getX(),target.getY()+target.getHeight()*.5,target.getZ()),System.nanoTime());
   }
   static void tick(MinecraftClient mc){
      var p=mc.player;
      if(owner!=p){
         owner=p;path.clear();Arrays.fill(events,null);grounded=p!=null&&p.isOnGround();
      }
      if(p==null)return;
      var pos=new Vec3d(p.getX(),p.getY(),p.getZ());
      if(grounded&&!p.isOnGround()&&p.getVelocity().y>.05)events[2]=new Event(pos,System.nanoTime());
      grounded=p.isOnGround();
      if(!path.isEmpty()&&path.peekFirst().squaredDistanceTo(pos)>9)path.clear();
      if(p.isSprinting())path.addFirst(pos);
      else if(!path.isEmpty())path.removeLast();
      if(path.size()>15)path.removeLast();
   }
   static void draw(Vec3d cam,double x,double y,double z,boolean third,double time){
      long now=System.nanoTime();
      int active=0;
      for(int i=0;i<ids.length;i++)if(Config.get(ids[i]))active++;
      if(active==0)return;
      int samples=max(8,min(Config.budget(40),480/active));
      for(int id=0;id<ids.length;id++){
         String key=ids[id];
         if(!Config.get(key))continue;
         int group=id/8;
         if(group==2&&!third || group==7&&path.size()<2)continue;
         double X=x,Y=y,Z=z,rate=Config.setting(key,"speed")*.01,u=0;
         if(group>=4&&group<=6){
            Event e=events[group-4];
            if(e==null)continue;
            u=(now-e.born)*1e-9*rate/(group==4?.58:group==5?2.25:1.15);
            if(u>=1||e.center.squaredDistanceTo(cam)>4096)continue;
            X=e.center.x-cam.x;Y=e.center.y-cam.y;Z=e.center.z-cam.z;
         }
         float a=Config.setting(key,"power")*.01F;
         if(group>=4&&group<=6)a*=(float)min(1,(1-u)*2);
         int color=Gfx.color(key,0),end=Gfx.color(key,.86);
         if(group==7)trail(id,cam,color,end,a,time*rate);
         else paint(id,X,Y,Z,time*rate,u,color,end,a,samples);
      }
   }
   private static void trail(int id,Vec3d cam,int c,int end,float a,double t){
      Vec3d prev=null;
      int i=0;
      for(Vec3d p:path){
         if(prev!=null){
            Vec3d v=prev.subtract(p);
            double length=hypot(v.x,v.z);
            if(length>.002){
               double dx=v.z/length,dz=-v.x/length,x=p.x-cam.x,y=p.y-cam.y+.075,z=p.z-cam.z;
               int ink=Ui.lerp(c,end,i/15F);
               float f=a*(1-i/15F);
               for(int s=-1;s<=1;s+=2){
                  double d=s*.27,X=x+d*dx,Z=z+d*dz;
                  switch(id){
                     case 56 -> line(X,y+.7+.3*sin(t*4-i*.6),Z,X+v.x,y+v.y+.7+.3*sin(t*4-(i-1)*.6),Z+v.z,.09,.09,ink,f,f);
                     case 57 -> {if(i%3==0)line(X,y,Z,x+v.x,y,z+v.z,.035,.015,ink,f,f);}
                     case 58 -> glow(X+dx*d*rnd(i,s),y+i*.045*rnd(i,7),Z+dz*d*rnd(i,s),.09,ink,f);
                     case 59 -> {if(s>0)line(X,y,Z,x-d*dx,y,z-d*dz,.07,.07,ink,f,f);}
                     case 60 -> {if(i%5==0&&s>0)ring(x,y,z,.06*i,.024,ink,f);}
                     case 61 -> line(X,y,Z,X+v.x,y+v.y,Z+v.z,.033,.033,ink,f,f);
                     case 62 -> line(X+d*dx,y+1+.4*sin(i+t),Z+d*dz,X+d*dx+v.x*2,y+1+.4*sin(i+t),Z+d*dz+v.z*2,.03,.001,ink,f,0);
                     case 63 -> {if(i%4==(s>0?0:2))flat(X,Z,X+v.x,Z+v.z,y,.09,ink,f);}
                  }
               }
            }
         }
         prev=p;i++;
      }
   }
   private static void paint(int id,double x,double y,double z,double t,double u,int col,int end,float a,int count){
      int n=switch(id){
         case 0,38,41,46,51,55 -> 2;
         case 6,17,21,22,27,32,35,39,42,44,52,54 -> 8;
         case 16,25,26,31,37,49 -> 12;
         default -> count;
      };
      for(int i=0;i<n;i++){
         double q=i*TAU/n,b=q+TAU/n,h=q+t,cs=cos(q),sn=sin(q),r=rnd(i,3),s=rnd(i,8);
         double X=x+cs,Z=z+sn,Y=y+.045,k=sqrt(u),w=1-u;
         int c=Ui.lerp(col,end,(float)(.5+.5*sin(h*2)));
         int bright=Ui.lerp(c,-1,.68F);
         if(id<8){
            double v=t*.025+q,R=46,L=22+8*sin(3*q),A=R*cos(v),B=R*sin(v);
            switch(id){
               case 0 -> {double j=q+t*.22;glow(32+5*cos(j),25+5*sin(j),21,10,c,a);glow(32+5*cos(j),25+5*sin(j),21,4,bright,a);}
               case 1 -> glow(-36+8*cos(q*.78-2.4),27+8*sin(q*.78-2.4),15,2.4*pow(sin(q*.5),2),bright,a);
               case 2 -> line(A,L,B,A,L+3,B,.11,.11,c,a,a);
               case 3 -> line(A,18+25*r,B,A+7*sin(v),22+25*r,B-7*cos(v),.6,.01,bright,a,0);
               case 4 -> line(A,29,B,A*.73,35+6*sin(q*4+t),B*.73,1.9,.05,c,a*.45F,0);
               case 5 -> glow(28+q*2*cos(4*q+t*.2),33+q*2*sin(4*q+t*.2),-24,1.3,c,a);
               case 6 -> line(A,5,B,A,20+24*r,B,.8,.15,c,0,a);
               case 7 -> {line(A,L,B,R*cos(v+TAU/n),22+8*sin(3*b),R*sin(v+TAU/n),.055,.055,c,a,a);if(i%4==0)glow(A,L,B,.86,bright,a);}
            }
            continue;
         }
         if(id<16){
            double D=3+r*9,ang=q+.14*sin(t*.6+i),px=x+D*cos(ang),pz=z+D*sin(ang),py=y-1+6*s;
            double fall=y+5-(6*s+t*1.5)%6;
            switch(id){
               case 8 -> {glow(px,fall,pz,.098,c,a);glow(px,fall+.025,pz,.035,-1,a);}
               case 9 -> {for(int side=-1;side<=1;side+=2)line(px,py+3,pz,px+side*.33,py+3+.25*sin(i+t*6),pz+.1,.09,.002,bright,a,a);}
               case 10 -> line(px,2*y+4-fall,pz,px-.05,2*y+3.7-fall,pz,.04,.001,0xff9934,a,0);
               case 11 -> line(px,fall,pz,px+.16*sin(h),fall+.22,pz+.1*cos(h),.12,.005,bright,a*.65F,a);
               case 12 -> {glow(px,py,pz,.14,bright,a);line(px,py,pz,px+.07,py-.21,pz,.015,.001,c,a,0);}
               case 13 -> {double f=pow(abs(sin(t*2+i)),20);glow(px,py,pz,1.3,c,(float)(a*.35*f));line(px,py,pz,px+.43,py+.31,pz-.2,.03,.01,bright,(float)(a*f),0);}
               case 14 -> line(px,py,pz,px+1.5,py+.12*sin(h),pz,.016,.001,c,a,0);
               case 15 -> {line(px-.08,fall,pz,px+.08,fall,pz,.012,.012,bright,a,a);line(px,fall-.08,pz,px,fall+.08,pz,.012,.012,c,a,a);}
            }
            continue;
         }
         switch(id){
            case 16 -> {double f=sin(t*2+i);glow(x+.75*cos(h),y+1+.64*f,z+.75*sin(h)*cos(i),.096,c,a);}
            case 17 -> line(x+.38*cos(h),y+2,z+.38*sin(h),x+.46*cos(h),y+2.17+.14*(i%2),z+.46*sin(h),.085,.001,c,a,a);
            case 18 -> line(x,y+1,z,x+cs*1.4,y+1+.9*abs(sn),z+.42+.22*sin(h),.03,.003,c,0,a);
            case 19 -> {double j=h*2-t;glow(x+.55*cos(j),y+q*.31,z+.55*sin(j),.058,c,a);if(i%3==0)line(x+.55*cos(j),y+q*.31,z+.55*sin(j),x-.55*cos(j),y+q*.31,z-.55*sin(j),.018,.018,c,a,a);}
            case 20 -> line(x+cs*.32,y+1.5,z+.24,x+cs*.59,y+.1+.18*sin(h),z+.92+.2*sin(q*3+t),.025,.001,c,a*.65F,0);
            case 21 -> {double j=t*.6;double p=x+.68*cos(j)+.12*(i%2*2-1),d=z+.68*sin(j)+.12*(i/2%2*2-1),l=y+1.5+.24*(i/4);for(int bit=1;bit<=4;bit*=2)if((i&bit)==0)line(p,l,d,p+(bit==1?.24:0),l+(bit==4?.24:0),d+(bit==2?.24:0),.024,.024,c,a,a);}
            case 22 -> {double p=x+.92*cos(h),d=z+.92*sin(h),l=y+1+.45*sin(h*3);glow(p,l,d,.19,0xffc56b,a);line(p,l,d,p,l-.27,d,.04,.001,c,a,0);}
            case 23 -> glow(x+.1*sin(q*3+t),y+.2+q*.23,z+.36,.06+.05*sin(h*4),c,a);
            case 24 -> {double d=.74+.29*cos(6*q+t);flat(x,z,x+d*cs,z+d*sn,Y,.025,c,a);}
            case 25 -> {flat(x+.83*cs,z+.83*sn,X,Z,Y,.023,c,a);if(i<2)flat(x,z,x+.7*cos(t*(i+1)),z+.7*sin(t*(i+1)),Y,.018,bright,a);}
            case 26 -> {double d=(i-5.5)*.23;flat(x+d,z-1.3,x+d,z+1.3,Y,.009,c,a*.56F);flat(x-1.3,z+d,x+1.3,z+d,Y,.009,c,a*.56F);}
            case 27 -> flat(x,z,x+cs*(i%2==0?1.2:.66),z+sn*(i%2==0?1.2:.66),Y,.05,bright,a);
            case 28 -> {double d=.1+.17*q;flat(x+d*cos(3*q+t),z+d*sin(3*q+t),x+d*cos(3*b+t),z+d*sin(3*b+t),Y,.024,c,a);}
            case 29 -> line(X,Y,Z,X,Y+.04+.4*pow(sin(t*4+q*3),4),Z,.035,.025,c,a,a*.4F);
            case 30 -> line(X,Y,Z,x+1.15*cos(q+.14),Y+.27*r,z+1.15*sin(q+.14),.052,.001,c,a,a);
            case 31 -> glow(X,Y,Z,.04+.13*(1+sin(h)),bright,a);
            case 32 -> {double p=x,l=y,d=z;for(int j=1;j<=5;j++){
               double len=j*k*.34,f=q+.37*(rnd(j,i)-.5);
               double xx=x+rx*cos(f)*len,yy=y+sin(f)*len,zz=z+rz*cos(f)*len;
               line(p,l,d,xx,yy,zz,.038,.012,bright,a,a);p=xx;l=yy;d=zz;
            }}
            case 33 -> line(x-rx*k,y-cs*k,z-rz*k,x+rx*k,y+cs*k,z+rz*k,.064,.016,bright,a,a);
            case 34 -> line(x+rx*k*cs,y+k*sn,z+rz*k*cs,x+rx*k*cos(b),y+k*sin(b),z+rz*k*cos(b),.04,.04,c,a,a);
            case 35 -> line(x+cs*k,y+k*(r-.5),z+sn*k,x+cs*k,y+k*(r-.5)+.13,z+sn*k,.13,.13,c,a,a);
            case 36 -> {if(i<3)ring(x,y+(i-1)*.45*k,z,.2+k,.023,c,a*.73F);}
            case 37 -> line(x+cs*k,y+4*u*w,z+sn*k,x+cs*k*.6,y+3*u*w,z+sn*k*.6,.045,.001,bright,a,0);
            case 38 -> line(x,y,z,x+rx*cs*k*1.5,y+k*(r+.4),z+rz*cs*k*1.5,.14,.01,c,a,0);
            case 39 -> line(x,y,z,x+rx*cs*k*(1+i%2),y+sn*k*(1+i%2),z+rz*cs*k*(1+i%2),.09,.001,bright,a,0);
            case 40 -> line(x+rx*cs*w,y+1.6*sn*w,z+rz*cs*w,x+rx*cs*w*1.3,y+2*sn*w,z+rz*cs*w*1.3,.016,.16,c,a,0);
            case 41 -> line(x,y,z,x,y+cs*2.4*sin(PI*u),z,.92,.001,c,a,a);
            case 42 -> {double d=3*u;glow(x+cs*d,y+6*u*w,z+sn*d,.31,c,a);line(x+cs*d,y+6*u*w,z+sn*d,x+cs*d*.8,y+5*u*w,z+sn*d*.8,.065,.002,bright,a,0);}
            case 43 -> line(X,y-1+u*(2+5*r),Z,X,y-1+u*(2+5*r)+.75,Z,.001,.04,bright,0,a);
            case 44 -> line(x+cs*w,y-1,z+sn*w,x+w*cos(q+t),y+2,z+w*sin(q+t),.054,.054,c,a,a);
            case 45 -> {double d=(.32+.1*q)*w;glow(x+d*cs,y+q*.32,z+d*sn,.16,c,a);if(i%8==0)ring(x,y-1+q*.1,z,u*4,.03,c,a);}
            case 46 -> {glow(x+cs*.4,y+4*u,z,.57,0xffbb63,a);line(x+cs*.4,y+4*u,z,x+cs*.4,y+3*u,z,.12,.01,c,a,0);}
            case 47 -> glow(x+cs*3*w,y+sin(5*q)*w,z+sn*3*w,.16+u*.23,bright,a);
            case 48 -> {double d=k*(1+.37*cos(5*q));glow(x+cs*d,Y+u*.3,z+sn*d,.087,c,a);}
            case 49 -> flat(x+cs*k,z+sn*k,x+cs*(k+.43),z+sn*(k+.43),Y,.083,bright,a);
            case 50 -> glow(x+cos(q*3+t)*w,Y+q*.33*k,z+sin(q*3+t)*w,.071,c,a);
            case 51 -> line(x,Y,z,x+rx*cs*k*2,Y+u*1.6,z+rz*cs*k*2,.18,.001,bright,a,0);
            case 52 -> line(x+cs*k,Y,z+sn*k,x+cs*k,Y+w*(i%2==0?.7:.35),z+sn*k,.09,.001,c,a,a);
            case 53 -> glow(x+cs*r*k,Y+u*w*3*s,z+sn*r*k,.055,0xffcf99,a);
            case 54 -> line(x+cs*w,Y,z+sn*w,x,Y+1.9*k,z,.034,.01,c,a,a);
            case 55 -> line(x+.18*cs,Y,z,x+.18*cs,Y+1.4*sin(PI*u),z,.02,.12,bright,0,a);
         }
      }
   }
}
