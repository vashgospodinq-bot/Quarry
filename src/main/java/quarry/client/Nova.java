package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** The index is a persistent config id. Append new families after the existing ones. */
final class Nova {
   private static final int[] slots={3,5,8,10,12,20,22,24,31,32,36,38,39,41,44,47,48,53,56,60};
   private static final String[] titles={"Comet Parade","Star Vortex","Rain Pearls","Drifting Embers","Dandelions","Starlit Cloak","Orbit Lanterns","Lotus Seal","Moon Phases","Reality Crack","Hit Pulse","Slash Fan","Impact Star","Crystal Tomb","Void Cage","Solar Collapse","Jump Blossom","Dust Crown","Ribbon Run","Pulse Wake"};
   private static final String[] family={"Небо","Воздух","Аура · F5","Под ногами","Попадание","Победа","Прыжок","Спринт"};
   private static final String[] ids=new String[titles.length];
   static {
      for(int i=0;i<ids.length;i++)ids[i]="nova"+(100+slots[i]);
   }
   static String[][] modules(String[][] old){
      String[][] out=new String[old.length+titles.length+Vesper.ITEMS.length+1+FrostDesk.ITEMS.length+Beyond22.MODULES.length][];
      for(int i=0;i<titles.length;i++)out[i]=new String[]{"Visuals",ids[i],titles[i],"Nova · "+family[slots[i]/8]};
      System.arraycopy(old,0,out,titles.length,old.length);
      for(int j=0;j<Vesper.ITEMS.length;j++)out[titles.length+old.length+j]=Arrays.copyOf(Vesper.ITEMS[j],4);
      System.arraycopy(Beyond22.MODULES,0,out,old.length+titles.length+Vesper.ITEMS.length,Beyond22.MODULES.length);
      System.arraycopy(FrostDesk.ITEMS,0,out,out.length-FrostDesk.ITEMS.length,FrostDesk.ITEMS.length);
      out[out.length-1-FrostDesk.ITEMS.length]=new String[]{"Visuals","infinity","Infinity","Обсерватория · четыре живых неба на 360°"};
      String[][] added=Arrays.copyOf(out,out.length+Supernova.ITEMS.length+Tempest.ITEMS.length);
      System.arraycopy(Supernova.ITEMS,0,added,out.length,Supernova.ITEMS.length);
      System.arraycopy(Tempest.ITEMS,0,added,out.length+Supernova.ITEMS.length,Tempest.ITEMS.length);
      return added;
   }
   static Map<String,List<Config.Setting>> settings(Map<String,List<Config.Setting>> old){
      var map=new HashMap<>(old);
      var options=List.of(new Config.Setting("color","Palette",new String[]{"Theme","Rainbow","White","Rose","Gold","Ice"},0,0,0),
          new Config.Setting("power","Opacity %",null,10,100,85),
          new Config.Setting("speed","Speed %",null,25,200,100));
      for(String id:ids)map.put(id,options);
      Vesper.add(map);FrostDesk.settings(map);Supernova.settings(map);Tempest.settings(map);
      for(var mod:Beyond22.MODULES)map.put(mod[1],List.of());
      map.put("infinity",List.of(
         new Config.Setting("scene","Вселенная",new String[]{"Singularity","Meridian","Inferno","Binary"},0,3,0),
         new Config.Setting("light","Яркость %",null,0,100,95),
         new Config.Setting("speed","Скорость %",null,0,200,100),
         new Config.Setting("size","Масштаб %",null,45,170,100),
         new Config.Setting("azimuth","Направление °",null,0,359,0),
         new Config.Setting("height","Высота °",null,15,75,33),
         new Config.Setting("cycle","Время",new String[]{"Всегда","Только ночью"},0,1,0),
         new Config.Setting("auto","Смена сцен",new String[]{"Вручную","Каждый игровой день"},0,1,0)));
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
      int samples=64;
      for(int i=0;i<ids.length;i++){
         int id=slots[i];
         if(id==12)continue;
         String key=ids[i];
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
                     case 56 -> {
                        double l=y+.71+.21*sin(t*4-i*.47+s),r=y+v.y+.71+.21*sin(t*4-(i-1)*.47+s);
                        line(X,l,Z,X+v.x,r,Z+v.z,.125,.125,ink,f*.54f,f*.54f);
                        line(X,l,Z,X+v.x,r,Z+v.z,.027,.027,Ui.lerp(ink,-1,.57f),f,f);
                     }
                     case 57 -> {if(i%3==0)line(X,y,Z,x+v.x,y,z+v.z,.035,.015,ink,f,f);}
                     case 58 -> glow(X+dx*d*rnd(i,s),y+i*.045*rnd(i,7),Z+dz*d*rnd(i,s),.09,ink,f);
                     case 59 -> {if(s>0)line(X,y,Z,x-d*dx,y,z-d*dz,.07,.07,ink,f,f);}
                     case 60 -> {if(i%4==0&&s>0){
                        for(int j=0;j<26;j++){
                           double q=(j-13)*.08,r=q+.08,distance=.16+i*.046;
                           double u=distance*sin(q),v1=distance*cos(q),u2=distance*sin(r),v2=distance*cos(r);
                           float fade=f*(float)sin(PI*(j+.5)/26);
                           line(x+dx*u+dz*v1,y,z+dz*u-dx*v1,x+dx*u2+dz*v2,y,z+dz*u2-dx*v2,.035,.035,ink,fade,fade);
                        }
                     }}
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
   private static void sky(int id,double t,int col,int end,float alpha){
      var mc=MinecraftClient.getInstance();
      if(mc.world==null||!mc.world.getDimension().hasSkyLight())return;
      double dusk=clamp(.48-sin(TAU*(mc.world.getTimeOfDay()%24000L)/24000.)*1.6,0,1);
      alpha*=.2f+.8f*(float)dusk;
      if(id==3){
         for(int i=0;i<7;i++){
            double cycle=t/(6.+i*.39)+i*.618;
            double phase=cycle-floor(cycle);
            double az=i*2.4+floor(cycle)*.87;
            float fade=alpha*(float)pow(sin(PI*phase),1.35);
            int c=Ui.lerp(col,end,(float)rnd(i,4));
            double head=az+phase*1.84,alt=.93-.61*phase+.16*rnd(i,2);
            for(int tail=-1;tail<=1;tail++){
               double px=0,py=0,pz=0;
               for(int j=0;j<=46;j++){
                  double v=j/46.,ang=head-v*(.37+.07*tail);
                  double el=alt+.12*v+v*v*(.052*tail+.009*sin(7*v+i));
                  double x=66*cos(ang)*cos(el),y=66*sin(el),z=66*sin(ang)*cos(el);
                  float f=fade*(float)pow(1-v,2.25);
                  if(j>0){
                     double width=(tail==0?.36:.19)*(.53+v*2);
                     line(px,py,pz,x,y,z,width,width,c,f*.47f,f*.42f);
                     if(tail==0)line(px,py,pz,x,y,z,.088,.069,Ui.lerp(c,-1,.72f),f,f);
                     if(j%3==0)glow(x,y+v*rnd(i,j),z,.084,c,f);
                  }else if(tail==0){
                     glow(x,y,z,1.74,c,.58f*fade);glow(x,y,z,.55,c,fade);glow(x,y,z,.23,-1,fade);
                  }
                  px=x;py=y;pz=z;
               }
            }
         }
      }else{
         for(int i=0;i<460;i++){
            double r=pow(rnd(i,1),.62),a=t*.049+r*7+i%3*TAU/3+.6*(rnd(i,9)-.5);
            double u=23*r*cos(a),v=8*r*sin(a)+2.6*(rnd(i,5)-.5);
            double x=-28+u,y=35+.39*u+v,z=-47-.57*u+v;
            int c=Ui.lerp(end,col,(float)r);
            float f=alpha*(float)((1-r*.8)*(.65+.32*sin(t*1.9+i)));
            glow(x,y,z,.055+.29*rnd(i,4),Ui.lerp(c,-1,.61f),f);
            if(i%4==0)glow(x,y,z,2.5,c,f*.11f);
         }
         glow(-28,35,-47,5,end,alpha*.42f);glow(-28,35,-47,1.2,-1,alpha*.69f);
      }
   }

   private static void paint(int id,double x,double y,double z,double t,double u,int col,int end,float a,int count){
      if(id<8){sky(id,t,col,end,a);return;}
      var mc=MinecraftClient.getInstance();
      if(id==8&&!Config.get("rain")&&!mc.world.isRaining())return;
      if(id==20&&mc.player!=null){
         double facing=toRadians(mc.player.getYaw());
         double dx=cos(facing),dz=sin(facing);
         for(int i=0;i<17;i++){
            double side=(i-8)*.04;
            double X=x+side*dx+.18*dz,Y=y+1.45,Z=z+side*dz-.18*dx;
            for(int j=1;j<=20;j++){
               double l=j*.05,b=.18+l*(.33+.08*cos(4*l-t*2+side*3));
               double p=x+side*dx*(1+l*.65)+dz*b,q=z+side*dz*(1+l*.65)-dx*b;
               float f=a*(float)((1-l*l)*(.45+.35*sin(i+t*2-l*6)));
               int c=Ui.lerp(col,end,(float)l);
               line(X,Y,Z,p,y+1.45-l*1.18,q,.032,.032,c,f,f);
               X=p;Y=y+1.45-l*1.18;Z=q;
               if((i*13+j*31)%19==0)glow(X,Y,Z,.037,-1,a*.87f);
            }
         }
         return;
      }
      int n=switch(id){case 22,31,39,44->8;case 32->9;case 38->4;case 41->11;case 24,48->144;default->count;};
      for(int i=0;i<n;i++){
         double q=i*TAU/n,b=q+TAU/n,cs=cos(q),sn=sin(q),r=rnd(i,3),s=rnd(i,8);
         double k=sqrt(u),w=1-u;
         int c=Ui.lerp(col,end,(float)(.5+.5*sin(q*2+t*.73)));
         int bright=Ui.lerp(c,-1,.72F);
         if(id<16){
            double age=t*(id==8?1.43:id==10?.34:.158)+r;
            age-=floor(age);
            double dist=1.4+6*s,drift=sin(t*.72+i)*.39;
            double p=x+cs*dist+drift,l=y+(id==10?age:1-age)*4.6-.42,d=z+sn*dist+.39*cos(t*.65+i);
            float f=(float)sin(PI*age)*a;
            if(id==8){
               line(p,l,d,p-Rain.windX*.19,l+.19,d-Rain.windZ*.19,.019,.002,0xa8e7ff,f,0);
               glow(p,l,d,.046,0xc5efff,f);glow(p,l+.009,d,.016,-1,f);
            }else if(id==10){
               glow(p,l,d,.111,0xff6724,.52f*f);
               line(p,l,d,p+.021*sin(i+t),l-.077,d,.014,.004,0xffce65,f,0);
            }else{
               double e=.057*cos(t+q);
               line(p,l,d,p+e,l-.081,d,.009,.004,0xdfcfac,f,f);
               for(int j=-3;j<=3;j++)line(p,l,d,p+rx*j*.016,l+.04-.002*j*j,d+rz*j*.016,.007,.005,0xfff9e2,f,f*.6f);
            }
            continue;
         }
         switch(id){
            case 22 -> {
               double h=q+t*.53,p=x+.97*cos(h),d=z+.97*sin(h),l=y+1.13+.35*sin(q*3+t);
               glow(p,l,d,.32,0xff8436,a*.5f);glow(p,l,d,.117,0xffefaf,a);
               for(int j=0;j<6;j++){
                  double e=j*TAU/6+h;
                  line(p+.069*cos(e),l-.107,d+.069*sin(e),p+.069*cos(e),l+.107,d+.069*sin(e),.018,.018,0xffb054,a,a);
               }
               for(int j:new int[]{-1,1})ring(p,l+j*.107,d,.071,.014,0xffbc6e,a);
               line(p,l-.1,d,p+.035*sin(h),l-.23,d,.016,.004,c,a,a);
            }
            case 24,48 -> {
               double scale=id==24?.85+.04*sin(t*2):1.23*k;
               float f=id==24?a:a*(float)sin(PI*u);
               for(int j=0;j<2;j++){
                  double step=j*PI/6+t*.21,R=scale*(.69+.24*cos(q*6+step*6))*(1-.29*j);
                  double R2=scale*(.69+.24*cos(b*6+step*6))*(1-.29*j);
                  double y1=y+.046+(id==48?u*.55:0)+.05*R;
                  line(x+cs*R,y1,z+sn*R,x+cos(b)*R2,y1,z+sin(b)*R2,.021,.021,j==0?c:bright,f,f);
                  if(i%12==0)glow(x+cs*R,y1,z+sn*R,.064,bright,f);
               }
            }
            case 31 -> {
               double h=q+t*.23,p=x+cos(h)*.91,d=z+sin(h)*.91;
               for(int j=0;j<16;j++){
                  double v=j/8.-1,half=.105*sqrt(1-v*v),left=half*cos(q);
                  if(i>=4){double temp=left;left=-half;half=-temp;}
                  line(p+rx*left,y+.19+.11*v,d+rz*left,p+rx*half,y+.19+.11*v,d+rz*half,.012,.012,bright,a,a);
               }
               glow(p,y+.19,d,.17,c,a*.26f);
            }
            case 32 -> {
               double p=x,l=y,d=z;
               for(int j=1;j<=9;j++){
                  double len=j*k*.17,h=q+.26*(rnd(j,i)-.5);
                  double X=x+rx*cos(h)*len,Y=y+sin(h)*len,Z=z+rz*cos(h)*len;
                  line(p,l,d,X,Y,Z,.039,.026,c,a,a);line(p,l,d,X,Y,Z,.011,.007,bright,a,a);
                  if(j%3==0)line(X,Y,Z,X+.2*rx*sin(h),Y-.22*cos(h),Z+.2*rz*sin(h),.018,.001,c,a,0);
                  p=X;l=Y;d=Z;
               }
            }
            case 36 -> {
               double h=1.12*k,r1=h*(1+.05*sin(6*q+t*3)),r2=h*(1+.05*sin(6*b+t*3));
               line(x+rx*r1*cs,y+r1*sn,z+rz*r1*cs,x+rx*r2*cos(b),y+r2*sin(b),z+rz*r2*cos(b),.058*w,.054*w,c,a,a);
               if(i%4==0)glow(x+rx*r1*cs,y+r1*sn,z+rz*r1*cs,.087*w,bright,a);
            }
            case 38 -> {
               for(int j=0;j<24;j++){
                  double h=j/24.,g=h+1./24.,u1=(h-.5)*2.38+i*.72+u*1.4,u2=(g-.5)*2.38+i*.72+u*1.4;
                  double l=(.66+i*.13)*k;
                  line(x+rx*l*cos(u1),y+l*sin(u1),z+rz*l*cos(u1),x+rx*l*cos(u2),y+l*sin(u2),z+rz*l*cos(u2),.07*sin(PI*h),.07*sin(PI*g),c,a,a);
               }
            }
            case 39 -> {
               double l=k*(i%2==0?1.35:.66);
               line(x,y,z,x+rx*cs*l,y+sn*l,z+rz*cs*l,.09,.001,c,a,0);
               glow(x,y,z,.27*w,bright,a*.29f);
            }
            case 41 -> {
               double r1=.62*w+.24,p=x+cs*r1,d=z+sn*r1,h=sin(PI*u)*(.68+r*1.69);
               for(int j=-1;j<=1;j++){
                  double l=j*.105;
                  line(p+rx*l,y-.8,d+rz*l,p-.32*cs,y-.8+h,d-.32*sn,.083,.003,j==0?bright:c,a*.92f,a);
               }
            }
            case 44 -> {
               double h=q+t*.61,p=x+w*cos(h),d=z+w*sin(h);
               line(p,y-.85,d,p,y+1.1,d,.054,.054,c,a,a);
               for(int j=0;j<5;j++)glow(p,y-.85+.47*j,d,.074,bright,a);
               if(i==0)for(double v:new double[]{-.85,1.1})ring(x,y+v,z,w,.026,bright,a);
            }
            case 47 -> {
               double h=q+u*4,p=x+cos(h)*w*w*2.75,d=z+sin(h)*w*w*2.75;
               glow(p,y+sn*w,d,.092+u*.12,bright,a);
               if(i==0){glow(x,y,z,.65+u,c,a*.33f);ring(x,y,z,.12+1.76*u,.037*w,c,a);}
            }
            case 53 -> {
               double l=y+.01+u*w*2.3*s,p=x+cs*r*k,d=z+sn*r*k;
               glow(p,l,d,.081*w,0xffcf99,a*.58f);
               line(p,l,d,p-.08*cs,l+.08*w,d-.08*sn,.016,.001,bright,a,0);
            }
         }
      }
   }
}
