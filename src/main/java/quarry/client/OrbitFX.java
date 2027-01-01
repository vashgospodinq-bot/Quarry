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
      OrbitReview.mark(e);NovaPhysics.strike(e);
      if(critical)Living22.critical(e);
      perfect=critical && Config.get("perfecthit");
      slash=Config.get("swordimpact")||Config.get("freezehit");
      if(!perfect&&!slash)return;
      world=level;hitTime=System.nanoTime();
      point=new Vec3d(e.getX(),e.getY()+e.getHeight()*.57,e.getZ());
   }
   static void impacts(Vec3d cam,Object level){
      if(point==null)return;
      double u=(System.nanoTime()-hitTime)*1e-9/.56;
      if(Config.get("freezehit"))u=max(0,u-.13);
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
   private static int healthId;
   private static long lastHealth;
   private static double shown;
   static void healthRing(int id,double x,double y,double z,double w,double size,float a,float health,int color){
      long now=System.nanoTime();
      double delta=(now-lastHealth)*1e-9;
      double target=max(0,min(1,health));
      if(id!=healthId || delta>.35)shown=target;
      else shown+=(target-shown)*(1-exp(-delta*12));
      healthId=id;lastHealth=now;
      double r=(w*.6+.48)*size;
      int n=max(32,Config.budget(80));
      int ink=Ui.lerp(0xff343d,color,(float)min(1,shown*2));
      for(int i=0;i<n;i++){
         double q=TAU*i/n,l=TAU*(i+1)/n;
         float active=(float)max(0,min(1,shown*n-i));
         float alpha=a*(.38F+.62F*active);
         line(x+r*cos(q),y+.06,z+r*sin(q),x+r*cos(l),y+.06,z+r*sin(l),.032,.032,Ui.lerp(0x444455,ink,active),alpha,alpha);
      }
      glow(x+r*cos(TAU*shown),y+.06,z+r*sin(TAU*shown),.09*size,ink,a);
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
      if(mode==38 || mode==39){
         boolean electric=mode==39;
         int n=electric?5:8;
         for(int j=0;j<n;j++){
            double b=j*TAU/n+t*.48, X=x+cos(b)*r,Z=z+sin(b)*r;
            double px=X,py=y+.04,pz=Z;
            int steps=electric?12:1;
            for(int i=1;i<=steps;i++){
               double u=(double)i/steps,k=electric?.18*r*sin(PI*u):0;
               double nx=X+k*sin(t*35+i*41+j),ny=y+.04+u*h,nz=Z+k*cos(t*28+j*13+i*7);
               line(px,py,pz,nx,ny,nz,.017,.017,Ui.lerp(color,edge,(float)u),a*.86F,a*.86F);
               px=nx;py=ny;pz=nz;
            }
            glow(X,y+.04,Z,.075*size,color,a);
         }
         ring(x,y+.04,z,r,.018,color,a);
         ring(x,y+h+.04,z,r,.018,edge,a);
         return;
      }
      if(mode==34||mode==41){
         boolean rune=mode==41;
         ring(x,y+.045,z,r,.018,color,a);
         ring(x,y+.05,z,r*.72,.011,edge,a*.85F);
         int count=rune?12:8;
         for(int i=0;i<count;i++){
            double b=i*TAU/count+t*(rune?.32:-.65);
            if(rune){
               // Rotating glyphs, kept in the plane of the seal.
               for(int j=0;j<3;j++){
                  double u=b+(j-1)*.095,v=b+(j==0?0:j==1?.095:-.095);
                  double d=r*(j==1?.95:.78),e=r*(j==0?.95:.78);
                  if(j==2 && i%2==0)continue;
                  flat(x+d*cos(u),z+d*sin(u),x+e*cos(v),z+e*sin(v),y+.055,.011,edge,a);
               }
            }else{
               double k=(t*.5+i*.125)%1;
               glow(x+r*.86*cos(b),y+.05+k*h*.65,z+r*.86*sin(b),.096*size,edge,a*(float)(1-k));
               flat(x+r*.78*cos(b),z+r*.78*sin(b),x+r*.96*cos(b),z+r*.96*sin(b),y+.055,.022,edge,a);
            }
         }
         return;
      }
      if(mode==33||mode==35||mode==40){
         int n=max(18,Config.budget(56));
         for(int j=0;j<(mode==40?2:3);j++){
            for(int i=0;i<n;i++){
               double u=(double)i/n,v=(double)(i+1)/n;
               double b=TAU*u*(mode==40?1.5:1)+t*(j==1&&mode!=40?-1:1)+j*(mode==40?PI:TAU/3);
               double e=b+TAU*(mode==40?1.5:1)/n;
               double k=r*(mode==40?.78:.86+j*.13);
               double Y=mode==40?y+u*h:mid+h*(mode==33?.31*sin(b*3+j+t):.3*sin(b+j*2+t*.6));
               double Y2=mode==40?y+v*h:mid+h*(mode==33?.31*sin(e*3+j+t):.3*sin(e+j*2+t*.6));
               int ink=Ui.lerp(color,edge,(float)(.5+.5*sin(b*2+t+j)));
               double X=x+k*cos(b),Z=z+k*sin(b);
               if(mode==40 && j==0 && i%4==0)line(X,Y,Z,2*x-X,Y,2*z-Z,.009,.009,ink,a*.5F,a*.5F);
               if(mode==33)line(X,Y,Z,X,Y-.28*h,Z,.036,.025,ink,a*.59F,0);
               if(mode==35 && i==n-1)glow(X,Y,Z,.16*size,ink,a);
               float alpha=mode==35?a*(float)(u*u):a*.84F;
               line(X,Y,Z,x+k*cos(e),Y2,z+k*sin(e),.021,.021,ink,alpha,alpha);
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
