package quarry.client;

import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class Eclipse {
   private static final String[][] RANK={
      {"111","100","111","101","111"},{"101","110","100","110","101"},
      {"010","101","111","101","101"},{"111","010","010","010","110"},
      {"010","101","101","111","011"},{"111","101","111","001","111"}};
   private static final String[][] SUIT={
      {"0001000","0011100","0111110","1111111","1101011","0001000","0011100"},
      {"0110110","1111111","1111111","0111110","0011100","0001000"},
      {"0011100","0011100","0101010","1111111","1101011","0001000","0011100"},
      {"0001000","0011100","0111110","1111111","0111110","0011100","0001000"}};
   private static final class Face {
      double x,y,z,a,b,c,d,e,g;
      float alpha;
      void orient(double x,double y,double z,double roll,double width,double scale,float fade){
         this.x=x;this.y=y;this.z=z;alpha=fade;
         double co=cos(roll)*scale,si=sin(roll)*scale;
         a=(rx*co+ux*si)*width;b=uy*si*width;c=(rz*co+uz*si)*width;
         d=rx*si-ux*co;e=-uy*co;g=rz*si-uz*co;
      }
      void rect(double u,double v,double w,double h,int ink){
         double X=x+a*u+d*v,Y=y+b*u+e*v,Z=z+c*u+g*v;
         quad(X,Y,Z,ink,alpha,X+a*w,Y+b*w,Z+c*w,ink,alpha,
            X+a*w+d*h,Y+b*w+e*h,Z+c*w+g*h,ink,alpha,X+d*h,Y+e*h,Z+g*h,ink,alpha);
      }
      void glyph(String[] rows,double u,double v,double s,int ink){
         for(String row:rows){
            for(int i=0;i<row.length();){
               if(row.charAt(i++)=='0')continue;
               int start=i-1;
               while(i<row.length()&&row.charAt(i)=='1')i++;
               rect(u+s*start,v,s*(i-start),s,ink);
            }
            v+=s;
         }
      }
   }
   static void orbit(int mode,double x,double y,double z,double r,double h,double t,float fade,int col,int edge){
      Face face=new Face();
      int n=switch(mode){case 15,17,19->64;case 20->Config.setting("target_esp","cards");default->12;};
      for(int i=0;i<n;i++){
         double u=i/(double)n,q=TAU*u+t,l=q+TAU/n;
         int ink=Ui.lerp(col,edge,(float)(.5+.5*sin(q*2)));
         if(mode==20){
            double seed=rnd(i,18)*TAU;
            q+=sin(t*1.7+seed)*.51+t*(rnd(i,3)-.45)*.63;
            double rad=r*(1.12+.23*sin(t*2+seed)),X=x+cos(q)*rad,Y=y+h*.52*sin(q*1.8+seed+t*.41),Z=z+sin(q)*rad;
            double turn=cos(seed+t*1.72);
            glow(X,Y,Z,r*.29,ink,fade*.26F);
            face.orient(X,Y,Z,.62*sin(t*2.1+seed)+.2*cos(q),.15+.85*abs(turn),r*.018,fade);
            face.rect(-6,-8,12,16,turn>0?0xfff8ec:0x251346);
            face.x-=fx*.002;face.y-=fy*.002;face.z-=fz*.002;
            face.rect(-5,-9,10,1,ink);face.rect(-5,8,10,1,ink);
            int suit=i%4,c=suit%2==0?0x211936:0xe32954;
            if(turn>0){
               face.glyph(RANK[i%6],-5,-7,1,c);
               face.glyph(SUIT[suit],-3.5,-1,1,c);
            }else{
               face.rect(-5,-7,10,1,ink);face.rect(-5,6,10,1,ink);
               face.rect(-5,-6,1,12,ink);face.rect(4,-6,1,12,ink);
               face.glyph(SUIT[3],-3.5,-3.5,1,-1);
            }
         }else if(mode==15 || mode==19){
            double tilt=mode==15?.45:.18;
            for(int j=0;j<3;j++){
               double k=r*(.88+.12*j);
               double dy=tilt*k*sin(q+t*.23),end=tilt*k*sin(l+t*.23);
               line(x+k*cos(q),y+dy,z+k*sin(q),x+k*cos(l),y+end,z+k*sin(l),.022,.022,mode==19&&j==0?0x090317:ink,fade,fade);
            }
            if(mode==19){
               double k=r*(1.28-((u*4+t*.45)%1)*.64);
               glow(x+k*cos(q),y+k*sin(q+t*.23)*tilt,z+k*sin(q),.074,ink,fade);
            }else if(i==0)glow(x+r*cos(q),y+tilt*r*sin(q+t*.23),z+r*sin(q),.21,-1,fade);
         }else if(mode==17){
            q=t*2-u*4.8;
            double k=r*(.035+.104*(1-u)),X=x+r*cos(q),Y=y+h*.39*sin(q*2+t),Z=z+r*sin(q);
            glow(X,Y,Z,k*1.6,ink,fade);
            if(i%3==0)line(X,Y,Z,X+.15*cos(q),Y+k*2,Z+.15*sin(q),k,.001,edge,fade,0);
            if(i==0)for(int s:new int[]{-1,1}){
               glow(X+cos(q)*s*k,Y+.05,Z+sin(q)*s*k,k*.45,-1,fade);
               line(X,Y,Z,X+cos(q)*s*.63,Y+.55,Z+sin(q)*s*.63,.22,.001,col,fade,.1F);
            }
         }else{
            double X=x+r*cos(q),Y=y+.42*h*sin(3*q+i+t),Z=z+r*sin(q);
            if(mode==16){
               double wing=.13*r*(1+.73*sin(t*13+i));
               for(int s:new int[]{-1,1})for(int j:new int[]{-1,1})
                  line(X,Y,Z,X+rx*s*wing,Y+j*.091,Z+rz*s*wing,.013,j==1?.106:.068,ink,fade,fade*.45F);
               glow(X,Y,Z,.045,-1,fade);
            }else{
               double d=.11*cos(t*3+i);
               for(int s:new int[]{-1,1})line(X,Y,Z,X+s*rx*d,Y+s*.21,Z+s*rz*d,.12,.001,s==1?-1:ink,fade,fade*.5F);
            }
         }
      }
   }
}
