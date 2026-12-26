package quarry.client;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.LivingEntity;

final class OrbitFX {
   private static Vec3d point;
   private static long hitTime;
   private static boolean perfect,slash;
   private static Object world;
   static void hit(Object level,LivingEntity e,boolean critical){
      perfect=critical && Config.get("perfecthit");
      slash=Config.get("swordimpact");
      if(!perfect&&!slash)return;
      world=level;hitTime=System.nanoTime();
      point=new Vec3d(e.getX(),e.getY()+e.getHeight()*.57,e.getZ());
   }
   static void impacts(Vec3d cam,Object level){
      if(point==null)return;
      double u=(System.nanoTime()-hitTime)*1e-9/.56;
      if(world!=level || u>=1){point=null;world=null;return;}
      Vec3d p=point.subtract(cam);
      int c=Config.uiAccent();
      float a=(float)((1-u)*(1-u));
      if(slash){
         double k=.34+u;
         line(p.x-rx*k,p.y-k*.68,p.z-rz*k,p.x,p.y,p.z,.002,.13,c,a,a);
         line(p.x,p.y,p.z,p.x+rx*k,p.y+k*.68,p.z+rz*k,.13,.002,-1,a,a);
      }
      if(perfect){
         ring(p.x,p.y,p.z,.15+sqrt(u),.08,c,a);
         for(int j=0;j<14;j++){
            double angle=j*TAU/14,d=.08+sqrt(u)*.84;
            double x=rx*cos(angle),y=sin(angle),z=rz*cos(angle);
            line(p.x+x*d,p.y+y*d,p.z+z*d,p.x+x*d*1.6,p.y+y*d*1.6,p.z+z*d*1.6,.058,.001,0xffdb75,a,0);
         }
      }
   }
   static void healthRing(double x,double y,double z,double w,double size,float a,float health,int color){
      double r=(w*.6+.48)*size;
      int n=64;
      for(int i=0;i<n;i++){
         double q=TAU*i/n,l=TAU*(i+1)/n;
         boolean active=i/(float)n<Math.max(0,Math.min(1,health));
         line(x+r*cos(q),y+.06,z+r*sin(q),x+r*cos(l),y+.06,z+r*sin(l),.035,.035,active?color:0x444444,a,a);
      }
   }
   static void render(int mode,double x,double y,double z,double w,double h,double t,float a,double size,int color,int edge){
      double r=(w*.6+.48)*size,mid=y+.55*h;
      if(mode==36){
         for(int j=0;j<6;j++){
            double q=t+j*TAU/6, X=x+r*cos(q), Z=z+r*sin(q), Y=mid+h*.22*sin(q*2);
            double d=.12*size;
            for(int i=0;i<4;i++){
               double b=q+i*TAU/4,e=b+TAU/4;
               double X1=X+d*cos(b),Z1=Z+d*sin(b),X2=X+d*cos(e),Z2=Z+d*sin(e);
               line(X1,Y,Z1,X2,Y,Z2,.014,.014,color,a,a);
               line(X1,Y,Z1,X,Y+d*2,Z,.014,.008,edge,a,a);
               line(X1,Y,Z1,X,Y-d*2,Z,.014,.008,edge,a,a);
            }
         }
         return;
      }
      if(mode>=33 && mode<=35){
         int n=Math.max(12,Config.budget(64));
         for(int i=0;i<n;i++){
            double q=TAU*i/n,l=TAU*(i+1)/n;
            for(int j=0;j<3;j++){
               double k=r*(.85+j*.15), b=q+t*(j%2==0?1:-1),e=l+t*(j%2==0?1:-1);
               double Y=mode==34?y+.035*j:mid+h*(mode==33?.36*sin(b*3+j):.22*sin(b*5+t+j));
               double Z=mode==34?y+.035*j:mid+h*(mode==33?.36*sin(e*3+j):.22*sin(e*5+t+j));
               int ink=Ui.lerp(color,edge,(float)(.5+.5*sin(b*2+t+j)));
               line(x+k*cos(b),Y,z+k*sin(b),x+k*cos(e),Z,z+k*sin(e),.018,.018,ink,a*.8F,a*.8F);
            }
         }
         return;
      }
      if(mode>ScanLayer.STYLE){new Arcana(x,mid,z,r,h,t,a,color,edge).draw(mode);return;}
      int bright=Ui.lerp(color,-1,.7F);
      if(mode>=15){Eclipse.orbit(mode,x,mid,z,r,h,t,a,color,edge);return;}
      if(mode==12){
         int n=Config.budget(46);
         for(int i=0;i<=n;i++){
            double u=i/(double)n,b=t*2.5-u*5.1,rad=r*(1+.09*sin(4*b+t));
            double px=x+cos(b)*rad,py=mid+.37*h*sin(b*1.5+t*.25),pz=z+sin(b)*rad;
            double d=size*(.026+.127*(1-u));
            glow(px,py,pz,d*2.1,Ui.lerp(color,edge,(float)u),a*.72F);
            glow(px,py,pz,d,bright,a);
            if(i%3==0)line(px,py,pz,px+cos(b)*d,py+d*2,pz+sin(b)*d,d*.58,.001,edge,a,0);
            if(i==0)for(int s=-1;s<=1;s+=2){
               double ox=px+s*cos(b)*d*.65,oz=pz+s*sin(b)*d*.65;
               glow(ox-sin(b)*d*.72,py+.05,oz+cos(b)*d*.72,d*.38,-1,a);
               line(ox,py,oz,ox+sin(b)*d*2,py+2*d,oz-cos(b)*d*2,.07,.004,bright,a,a);
            }
         }
      }else if(mode==13){
         double cy=y+h+.42*size,rad=.32*size;
         int n=Config.budget(60);
         for(int j=0;j<n;j++){
            double b=j*TAU/n+t*.68,c=b+TAU/n;
            double dx=(rx*cos(b)+ux*sin(b))*rad,dy=uy*sin(b)*rad,dz=(rz*cos(b)+uz*sin(b))*rad;
            double ex=(rx*cos(c)+ux*sin(c))*rad,ey=uy*sin(c)*rad,ez=(rz*cos(c)+uz*sin(c))*rad;
            quad(x,cy,z,0x0c0922,a,x+dx,cy+dy,z+dz,0x160f22,a,x+ex,cy+ey,z+ez,0x160f22,a,x,cy,z,0x0c0922,a);
            double flare=1.2+.53*pow(.5+.5*sin(b*9-t*3),4);
            line(x+dx,cy+dy,z+dz,x+dx*flare,cy+dy*flare,z+dz*flare,.057,.002,edge,a,0);
            line(x+dx,cy+dy,z+dz,x+ex,cy+ey,z+ez,.046,.046,bright,a,a);
         }
      }else{
         int links=18;
         for(int j=0;j<links;j++){
            double b=t*1.4+j*TAU/links;
            for(int k=0;k<10;k++){
               double u=k*TAU/10,v=(k+1)*TAU/10;
               double b0=b+.208*cos(u),b1=b+.208*cos(v);
               double f=j%2==0?0:.85,d0=r*(1+f*.10*sin(u)),d1=r*(1+f*.10*sin(v));
               int ink=k<4?bright:color;
               line(x+cos(b0)*d0,mid+r*(.33*sin(2*b0)+.11*sin(u)*(1-f)),z+sin(b0)*d0,
                    x+cos(b1)*d1,mid+r*(.33*sin(2*b1)+.11*sin(v)*(1-f)),z+sin(b1)*d1,.032*size,.032*size,ink,a,a);
            }
         }
      }
   }
}
