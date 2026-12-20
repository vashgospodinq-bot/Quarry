package quarry.client;

import org.joml.Matrix4fStack;
import static java.lang.Math.*;

/** Four-second local scenes. All transforms are relative to the captured origin. */
abstract class Finishers {
   final Matrix4fStack pose=new Matrix4fStack(8);
   float alpha;
   private static final int INK=0x17162c, GOLD=0xffbe48, PEARL=0xfff6eb;

   static double ease(double t,double a,double b){
      double k=clamp((t-a)/(b-a),0,1);
      return k*k*(3-2*k);
   }
   void at(double x,double y,double z){pose.pushMatrix();pose.translate((float)x,(float)y,(float)z);}
   void back(){pose.popMatrix();}
   void box(double x,double y,double z,double w,double h,double d,int color){
      double l=x-w/2,r=x+w/2,b=y-h/2,u=y+h/2,n=z-d/2,f=z+d/2;
      int side=Ui.lerp(color,0xff101623,.26F),top=Ui.lerp(color,-1,.15F);
      float a=alpha;
      Gfx.quad(l,b,f,color,a,r,b,f,color,a,r,u,f,color,a,l,u,f,color,a);
      Gfx.quad(l,b,n,side,a,r,b,n,side,a,r,u,n,side,a,l,u,n,side,a);
      Gfx.quad(l,b,n,side,a,l,b,f,side,a,l,u,f,side,a,l,u,n,side,a);
      Gfx.quad(r,b,n,side,a,r,b,f,side,a,r,u,f,side,a,r,u,n,side,a);
      Gfx.quad(l,u,n,top,a,r,u,n,top,a,r,u,f,top,a,l,u,f,top,a);
      Gfx.quad(l,b,n,side,a,r,b,n,side,a,r,b,f,side,a,l,b,f,side,a);
   }

   private void sparks(double p,double y,int tint){
      if(p<=0 || p>=1)return;
      for(int i=0;i<Config.budget(32);i++){
         double a=i*2.4,r=p*(.8+2*Gfx.rnd(i,3)),k=.06*(1-p);
         at(r*cos(a),y+4*p*(1-p)*(.4+Gfx.rnd(i,8)),r*sin(a));
         pose.rotateZ((float)(a+8*p));
         box(0,0,0,k,3*k,k,i%3==0?PEARL:tint);
         back();
      }
   }
   double sword(double t,int c){
      double f=ease(t,.46,1.18),p=ease(t,1.14,2.34);
      at(0,4.7*(1-f*f)-.34*f+.06*sin(30*t)*p*(1-p),0);
      pose.rotateY((float)((1-f)*4+.28));
      box(0,1.67,0,.44,2.47,.13,PEARL);
      box(0,1.73,.075,.14,2.35,.04,c);
      for(int i=0;i<6;i++)box(0,.04+.074*i,0,.073*(i+1),.08,.12,PEARL);
      box(0,2.97,0,1.46,.16,.29,GOLD);
      for(int j=-1;j<=1;j+=2)box(j*.68,3.09,0,.13,.26,.28,c);
      box(0,3.46,0,.19,.81,.2,INK);
      for(int i=0;i<5;i++)box(0,3.17+i*.145,0,.21,.034,.22,GOLD);
      box(0,3.94,0,.3,.25,.28,c);
      back();
      if(p>0 && p<1)Gfx.ring(0,.07,0,2.6*sqrt(p),.1*(1-p),c,alpha*(float)(1-p));
      sparks(p,.06,GOLD);
      return 1-ease(t,.91,1.18);
   }
   double glass(double t,int c){
      double p=min(1.6,max(0,t-1.13));
      for(int i=0;i<12;i++){
         double a=i*TAU/12,b=a+TAU/12;
         for(int j=0;j<3;j++){
            double lo=j*.45,hi=lo+.45,k=Gfx.rnd(i,j);
            double r=p*(.65+1.6*k),drop=2*p*p-p*(1+k);
            at(r*cos(a),1.23+r*sin(a)-drop,r*(k-.5));
            pose.rotateY((float)(p*(k-.5)*6));pose.rotateZ((float)(p*.6*sin(i)));
            double ax=lo*cos(a),ay=lo*sin(a),bx=hi*cos(a),by=hi*sin(a);
            double dx=lo*cos(b),dy=lo*sin(b),ex=hi*cos(b),ey=hi*sin(b);
            float opacity=alpha*(float)(.26+.31*k);
            Gfx.quad(ax,ay,0,c,opacity,bx,by,0,PEARL,opacity,ex,ey,0,0x8feaff,opacity,dx,dy,0,c,opacity);
            if(t>.44+j*.15+k*.2){
               Gfx.quad(ax,ay,0,PEARL,alpha,bx,by,0,PEARL,alpha,bx+.013,by+.018,0,c,alpha,ax+.009,ay+.012,0,c,alpha);
            }
            back();
         }
      }
      sparks(ease(t,1.13,2.13),1.23,c);
      return 1-ease(t,1.09,1.31);
   }
   double chess(double t,int c){
      for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++)
         box(i*.55,.04-.6*(1-ease(t,0,.55)),j*.55,.548,.08,.548,((i+j)&1)==0?INK:PEARL);
      double x=1.65*(1-ease(t,.86,1.6));
      at(x,.1+.56*sin(PI*ease(t,.86,1.6)),-.27);
      for(int j=0;j<10;j++){
         pose.rotateY((float)(PI/10));
         box(0,.14,0,.76,.27,.14,GOLD);
         box(0,.77,0,.41,1.06,.12,c);
         box(0,1.29,0,.62,.18,.12,GOLD);
         box(0,1.51,0,.51,.26,.12,c);
      }
      box(0,1.84,0,.115,.49,.115,GOLD);box(0,1.89,0,.4,.11,.12,GOLD);back();
      sparks(ease(t,1.6,2.55),.1,GOLD);
      return 1-ease(t,1.99,2.72);
   }
   double slots(double t,int c){
      at(0,1.48+3*(1-ease(t,0,.91)),-.34);
      box(0,0,0,2.48,1.64,.66,INK);
      box(0,.72,0,2.48,.14,.72,GOLD);
      box(0,-.72,0,2.48,.14,.72,GOLD);
      for(int i=-1;i<=1;i++){
         double spin=ease(t,.72,2.42+i*.36)*TAU*(5+i);
         at(i*.76,0,.35);
         box(0,0,0,.69,1.11,.07,PEARL);
         pose.rotateX((float)spin);
         box(0,.31,.08,.43,.115,.08,0xf12753);
         pose.rotateZ(-.43F);box(.055,-.045,.08,.115,.71,.08,0xf12753);
         back();
      }
      at(1.33,-.42,0);pose.rotateX((float)(1.35*sin(PI*ease(t,.3,1.4))));
      box(0,.45,0,.08,.9,.08,PEARL);box(0,.96,0,.22,.22,.22,c);back();
      for(int i=0;i<11;i++)box((i-5)*.21,.72,.37,.085,.085,.05,sin(t*13+i)>0?PEARL:c);
      back();
      sparks(ease(t,2.78,3.94),1.37,GOLD);
      return 1-ease(t,.46,.95);
   }
   double blast(double t,int c){
      double f=ease(t,.8,2.9),p=ease(t,.8,1.9);
      if(t<.8)Gfx.ring(0,.06,0,1.4*(1-ease(t,.1,.8)),.06,c,alpha);
      if(t>.8){
         Gfx.ring(0,.13,0,5*sqrt(p),.22*(1-p),0xff922f,alpha*(float)(1-p));
         sparks(p,.3,GOLD);
         for(int i=0;i<Config.budget(52);i++){
            double a=i*2.4+t*.39,k=Gfx.rnd(i,3),q=i%3==0?k:1;
            double r=(q<1?.28:1.8*sqrt(k))*sqrt(f),w=(.45+k*.6)*sqrt(p);
            at(r*cos(a),.21+q*(.45+3.26*f)+(q==1?.55*sin(i):0),r*sin(a));
            pose.rotateY((float)a);pose.rotateZ((float)(i+t*.4));
            box(0,0,0,w,w,w,Ui.lerp(i%2==0?GOLD:0xff5426,0x51435c,(float)(f*k)));
            back();
         }
      }
      return 1-ease(t,.68,.89);
   }
   double express(double t,int c){
      // A maglev arriving from the distance, banking across the scene.
      at(0,0,0);pose.rotateY(-.66F);
      for(int s=-1;s<=1;s+=2)box(0,.14,.61*s,16,.06,.06,c);
      double travel=(t-1.35)*8.3;
      for(int i=0;i<4;i++){
         double pos=travel-i*3.37-1.61;
         if(abs(pos)>10)continue;
         at(pos,.26+.035*sin(t*9+i),0);
         pose.rotateX(.12F);
         box(0,.73,0,3.24,1.06,1.49,PEARL);
         box(0,1.28,0,3.2,.13,1.31,INK);
         for(int s=-1;s<=1;s+=2){
            box(0,.88,s*.748,3.24,.48,.05,INK);
            for(int j=0;j<5;j++)box(j*.61-1.22,.89,s*.78,.52,.32,.04,0x9befff);
            box(0,.41,s*.76,3.27,.13,.055,c);
            box(-1.93,.09,s*.62,4.2,.065,.075,0x76faff);
         }
         if(i==0)for(int j=0;j<9;j++){
            double k=1-j*.092;
            box(1.67+j*.125,.2+.5*k,.0,.14,k,1.43*k,j<4?INK:PEARL);
            if(j==6)box(1.68+j*.125,.42,0,.15,.11,.67,c);
         }
         back();
      }
      back();
      sparks(ease(t,1.21,1.94),.3,c);
      return 1-ease(t,1.17,1.39);
   }
   double butterflies(double t,int c){
      for(int i=0;i<Config.budget(21);i++){
         double p=ease(t,.37+.61*Gfx.rnd(i,9),3.95),a=i*2.4+p*4,r=.23+1.17*sin(p*PI*.72);
         at(r*cos(a),.57+Gfx.rnd(i,7)+p*(2+2*Gfx.rnd(i,1)),r*sin(a));
         pose.rotateZ((float)(.51*sin(a)));
         pose.scale((float)((.43+.73*Gfx.rnd(i,5))*ease(t,0,.62)));
         for(int s=-1;s<=1;s+=2){
            at(0,0,0);pose.rotateY((float)(s*(.8+.68*sin(13*t+i))));
            Gfx.quad(0,0,0,PEARL,alpha,s*.11,.16,0,c,alpha,s*.21,.14,0,PEARL,alpha,s*.14,-.01,0,c,alpha);
            Gfx.quad(0,0,0,c,alpha,s*.14,-.01,0,c,alpha,s*.09,-.13,0,0xffa2e4,alpha,0,-.06,0,PEARL,alpha);
            back();
         }
         box(0,0,0,.026,.16,.028,PEARL);back();
      }
      return 1-ease(t,.57,1.67);
   }
   double sand(double t,int c){
      for(int i=0;i<Config.budget(135);i++){
         double k=Gfx.rnd(i,6),y=1.85*k,dx=Gfx.rnd(i,2)-.5,dz=Gfx.rnd(i,4)-.5;
         double fall=ease(t,.52+(1-k)*.86,1.85+(1-k)*.65),wind=ease(t,2.22,4);
         double x=dx*(.76+1.62*fall)+wind*(1+3*k),z=dz*(.37+fall);
         double w=(.09+.08*Gfx.rnd(i,5))*(1-.65*wind);
         at(x,y*(1-fall*fall)+.09+.22*fall*(1-abs(dx)*2)+wind*(1+sin(i+5*t)),z);
         pose.rotateZ((float)(fall*i+wind*7));
         box(0,0,0,w,w,w,i%11==0?c:Ui.lerp(0xdb9142,0xffedb3,(float)Gfx.rnd(i,3)));
         back();
      }
      return 1-ease(t,.45,1.29);
   }
   double coffin(double t,int c){
      double f=ease(t,.48,1.51),beat=t*9,travel=4*ease(t,2.32,4);
      at(travel+.16*sin(beat),.105*abs(sin(beat)),0);
      pose.rotateZ((float)(.052*sin(beat)));
      at(0,1.63+2.8*(1-f),0);
      box(0,0,0,2.51,.51,.87,0x42243a);
      box(0,.29,0,2.62,.11,.99,GOLD);
      box(0,.39,0,2.43,.11,.84,0x663449);
      box(0,0,.45,.52,.07,.03,GOLD);box(0,.05,.45,.07,.35,.03,GOLD);
      back();
      for(int j=-1;j<=1;j+=2)for(int s=-1;s<=1;s+=2){
         at(s*.86,0,j*.59);
         double step=sin(beat+s*.35);
         box(0,.94,0,.44,.64,.29,INK);
         box(0,1.44,0,.41,.41,.41,0x9d6143);
         box(0,1.49,.215,.45,.095,.04,INK);
         box(0,1.71,0,.46,.16,.46,INK);box(0,1.63,0,.57,.04,.55,PEARL);
         box(0,1.12,.16,.09,.25,.02,c);
         for(int k=-1;k<=1;k+=2){
            at(k*.12,.63,0);pose.rotateX((float)(step*k*.67));
            box(0,-.31,0,.19,.62,.2,INK);box(0,-.59,.05,.2,.11,.31,PEARL);back();
            at(k*.29,1.2,0);pose.rotateZ((float)(-k*.5+.23*step));
            box(0,.18,0,.16,.47,.19,INK);box(0,.45,0,.17,.16,.17,PEARL);back();
         }
         back();
      }
      back();
      return 1-f;
   }
   double quarry(double t,int c){
      double f=ease(t,.3,1.73),p=ease(t,1.91,3.43);
      at(0,1.37+.09*sin(t*3),0);
      pose.rotateY((float)((1-f)*4+.21*sin(3*t)));
      for(int i=0;i<32;i++){
         double a=TAU*i/32,r=.86+(1-f)*(1.2+Gfx.rnd(i,7));
         at(r*cos(a),r*sin(a),(1-f)*sin(i)*1.75);
         pose.rotateZ((float)(a+(1-f)*i));
         box(0,0,0,.32,.18,.22,Ui.lerp(c,PEARL,(float)(f*(.68+.31*sin(a-t*4)))));
         back();
      }
      at(.75,-.74,0);pose.rotateZ(-.7854F);
      box(0,0,0,1.18*f,.28,.29,PEARL);back();back();
      if(p>0 && p<1)Gfx.ring(0,.13,0,3*sqrt(p),.11*(1-p),c,alpha*(float)(1-p));
      sparks(p,1.4,c);
      return 1-ease(t,.37,1.42);
   }
}
