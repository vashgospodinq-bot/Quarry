package quarry.client;

import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** Target styles 22–31. Coordinates use target radii, with vertical reach adjusted for the mob. */
final class Arcana {
    private final double x,y,z,r,h,t;
    private final float alpha;
    private final int color,edge;
    private static final int GOLD=0xffbe48, IVORY=0xfff3d6;
    Arcana(double x,double y,double z,double r,double height,double t,float alpha,int color,int edge){
        this.x=x;this.y=y;this.z=z;this.r=r;this.h=height/r;
        this.t=t;this.alpha=alpha;this.color=color;this.edge=edge;
    }
    void draw(int mode){
        switch(mode){
            case 22 -> casino();
            case 23 -> clock();
            case 24 -> tails();
            case 25 -> storm(false);
            case 26 -> seal();
            case 27 -> snake();
            case 28 -> wings();
            case 29 -> roses();
            case 30 -> chains();
            case 31 -> storm(true);
        }
    }
    // Horizontal axes point right and away from the viewer. Keep height aligned with the world.
    private double X(double u,double d){return x+r*(rx*u+rz*d);}
    private double Z(double u,double d){return z+r*(rz*u-rx*d);}
    private void stroke(double u,double v,double d,double U,double V,double D,double w,double end,int c){
        line(X(u,d),y+r*v,Z(u,d),X(U,D),y+r*V,Z(U,D),w*r,end*r,c,alpha,alpha);
    }
    private void dot(double u,double v,double d,double radius,int c){
        glow(X(u,d),y+r*v,Z(u,d),radius*r,c,alpha);
    }
    private void loop(double u,double v,double d,double a,double b,double angle,int n,double w,int c){
        double co=cos(angle),si=sin(angle),pu=u+a*co,pv=v+a*si;
        for(int i=1;i<=n;i++){
            double q=TAU*i/n,du=a*cos(q),dv=b*sin(q);
            double U=u+co*du-si*dv,V=v+si*du+co*dv;
            stroke(pu,pv,d,U,V,d,w,w,c);
            pu=U;pv=V;
        }
    }
    private void casino(){
        // Red and black chips with an ivory inlay and numbered dice between them.
        for(int i=0;i<8;i++){
            double q=i*TAU/8+t,u=cos(q),v=.28*sin(2*q+t),d=sin(q);
            int ink=i%4==0?0xf52650:0x423965;
            if(i%2==0){
                loop(u,v,d,.132,.132,q,16,.048,ink);
                loop(u,v,d,.086,.086,q,16,.013,GOLD);
                for(int j=0;j<6;j++){
                    double b=q*2+j*TAU/6;
                    stroke(u+.11*cos(b),v+.11*sin(b),d,u+.163*cos(b),v+.163*sin(b),d,.021,.021,IVORY);
                }
            }else{
                loop(u,v,d,.167,.167,q,4,.029,color);
                for(int k=-1;k<=1;k++){
                    dot(u+k*.074*cos(q),v+k*.074*sin(q),d,.038,IVORY);
                    if(i%4==3&&k!=0)dot(u-k*.074*sin(q),v+k*.074*cos(q),d,.038,IVORY);
                }
            }
        }
    }
    private void clock(){
        loop(0,0,.48,1.1,1.1,0,48,.023,color);
        loop(0,0,.48,1.18,1.18,0,48,.012,GOLD);
        for(int i=0;i<60;i++){
            double q=i*TAU/60,L=i%5==0?.89:1.02;
            stroke(L*cos(q),L*sin(q),.46,1.1*cos(q),1.1*sin(q),.46,.014,.018,i%5==0?IVORY:edge);
        }
        for(int i=0;i<2;i++){
            double q=PI/2-t*(i==0?1.6:.134),len=i==0?.97:.57;
            stroke(-.16*cos(q),-.16*sin(q),-.72,len*cos(q),len*sin(q),-.72,.044,.009,i==0?IVORY:GOLD);
        }
        dot(0,0,-.73,.11,color);
        for(int s=-1;s<=1;s+=2){
            double u=s*.86,v=-.72;
            loop(u,v,.41,.195,.195,t,16,.029,GOLD);
            for(int j=0;j<8;j++){
                double q=t*s+j*TAU/8;
                stroke(u+.18*cos(q),v+.18*sin(q),.41,u+.25*cos(q),v+.25*sin(q),.41,.04,.034,GOLD);
            }
        }
    }
    private void tails(){
        int n=max(8,Config.budget(18));
        for(int i=-4;i<=4;i++){
            double b=i*.342+.105*sin(t*2+i),pu=0,pv=-.4*h,pd=.38;
            for(int j=1;j<=n;j++){
                double f=(double)j/n,l=f*1.64,sw=.17*sin(f*6-3*t+i)*f;
                double u=l*sin(b)+sw*cos(b),v=-.4*h+l*cos(b)-sw*sin(b),d=.38+f*.24*cos(b*2+t);
                double w=.13*pow(sin(f*PI),.68);
                int ink=Ui.lerp(color,f>.74?IVORY:edge,(float)f);
                stroke(pu,pv,pd,u,v,d,w+.015,w,ink);
                stroke(pu,pv,pd,u,v,d,w*.32,w*.22,IVORY);
                pu=u;pv=v;pd=d;
            }
            dot(pu,pv,pd,.08,IVORY);
        }
    }
    private void storm(boolean mirror){
        int n=Config.budget(mirror?22:36);
        for(int i=0;i<n;i++){
            double seed=rnd(i,7),phase=t*.36+seed,f=phase-floor(phase);
            double q=t*(.8+seed)+TAU*rnd(i,2),radius=.77+.42*rnd(i,19);
            double u=radius*cos(q),v=h*(mirror?.49*sin(q+seed*8):f-.5),d=radius*sin(q);
            double a=t*2+i,sz=(mirror?.21:.115)*(mirror?1:sin(f*PI)),w=sz*(.14+.48*abs(cos(a)));
            double du=w*cos(a),dv=w*sin(a),lu=-sz*sin(a),lv=sz*cos(a);
            int ink=mirror?Ui.lerp(0x6093cf,IVORY,(float)pow(abs(cos(a)),12)):i%3==0?color:IVORY;
            double m=mirror?0:1;
            quad(X(u-lu-du*m,d),y+r*(v-lv-dv*m),Z(u-lu-du*m,d),ink,alpha,
                 X(u+du-lu*m,d),y+r*(v+dv-lv*m),Z(u+du-lu*m,d),IVORY,alpha,
                 X(u+lu+du*m,d),y+r*(v+lv+dv*m),Z(u+lu+du*m,d),mirror?edge:ink,alpha,
                 X(u-du+lu*m,d),y+r*(v-dv+lv*m),Z(u-du+lu*m,d),ink,alpha);
            if(mirror){
                stroke(u-lu,v-lv,d,u+du,v+dv,d,.012,.004,IVORY);
                if(abs(cos(a))>.94)dot(u+du,v+dv,d,.105,IVORY);
            }else stroke(u-lu*.6,v-lv*.6,d,u+lu*.6,v+lv*.6,d,.008,.004,edge);
        }
    }
    private void seal(){
        double base=y-.55*h*r+.045;
        ring(x,base,z,r,.017*r,color,alpha);
        ring(x,base,z,r*.82,.012*r,IVORY,alpha);
        for(int i=0;i<6;i++){
            double q=t*.57+i*TAU/6,b=q+TAU/3;
            flat(x+r*.82*cos(q),z+r*.82*sin(q),x+r*.82*cos(b),z+r*.82*sin(b),base,.014*r,edge,alpha);
            glow(x+r*cos(q),base,z+r*sin(q),.095*r,IVORY,alpha);
        }
        // Two curved blades cross behind the target, with guards and wrapped hilts.
        for(int s=-1;s<=1;s+=2){
            double lift=.065*sin(t*2),d=.5+s*.024;
            stroke(-.87*s,-.87+lift,d,-.54*s,-.54+lift,d,.058,.058,0x341e46);
            for(int j=0;j<5;j++){
                double p=-.84+j*.064;
                stroke((p-.038)*s,p+lift+.038,d,(p+.038)*s,p+lift-.038,d,.012,.012,GOLD);
            }
            stroke(-.71*s,-.37+lift,d,-.37*s,-.71+lift,d,.035,.035,GOLD);
            for(int j=0;j<12;j++){
                double f=j/12.,g=(j+1)/12.,p=-.54+1.51*f,q=-.54+1.51*g;
                stroke(s*p,p+lift+.21*f*f,d,s*q,q+lift+.21*g*g,d,.057,j==11?0:.057,IVORY);
                stroke(s*p,p+lift+.21*f*f-.04,d,s*q,q+lift+.21*g*g-.04,d,.022,.017,color);
            }
        }
    }
    private void snake(){
        int n=Config.budget(38);
        for(int i=0;i<n;i++){
            double f=i/(double)n,b=t*2.4-TAU*1.48*f,q=b-.76*TAU*1.48/n;
            double u=cos(b),v=h*(.5-f)+.09*sin(b*3),d=sin(b),w=.108*(1-f)+.021;
            double V=h*(.5-f-.76/n)+.09*sin(q*3);
            stroke(u,v,d,cos(q),V,sin(q),w,w*.93,0x1a213c);
            stroke(u,v,d,cos(q),V,sin(q),w*.49,w*.33,i%4==0?IVORY:edge);
            if(i==0){
                loop(u,v,d,.16,.116,t,6,.039,color);
                for(int s=-1;s<=1;s+=2)dot(u+.065*s,v+.012,d,.056,0x7cfff5);
                stroke(u,v-.06,d,u,v-.21,d,.016,.008,0xff5483);
                for(int s=-1;s<=1;s+=2)stroke(u,v-.21,d,u+s*.04,v-.24,d,.008,.001,0xff5483);
            }
        }
    }
    private void wings(){
        double beat=.5+.5*sin(t*3);
        ring(x,y+h*r*.61,z,.36*r,.025*r,GOLD,alpha);
        for(int s=-1;s<=1;s+=2){
            for(int i=0;i<14;i++){
                double f=i/13.,u=s*(.16+f*(1+.28*beat)),v=.05+.68*f+.17*beat,d=.49+.25*f*beat;
                double U=u+s*(.18+.29*f),V=v-.85+.76*f*f;
                stroke(.14*s,.05,.47,u,v,d,.043,.056,0x2f2349);
                stroke(u,v,d,U,V,d+.07,.138,0,0x211c3b);
                stroke(u,v,d,U,V,d+.07,.05,0,Ui.lerp(color,IVORY,(float)(f*f)));
            }
            for(int i=0;i<5;i++){
                double f=t*.53+i*.2;f-=floor(f);
                double u=s*(.71+.41*sin(i+f*3)),v=-f*h*.6;
                stroke(u,v,.38,u+s*.09,v+.17,.38,.002,.046,edge);
            }
        }
    }
    private void roses(){
        int n=Config.budget(12);
        for(int i=0;i<n;i++){
            double q=i*TAU/n+t*.32,u=cos(q),d=sin(q),base=-h*.55;
            double v=base+.36+.24*sin(i*2+t),a=q+t*.4;
            stroke(.86*u,base,.86*d,u,v,d,.023,.012,0x45bc85);
            stroke(.93*u,(base+v)/2,.93*d,.93*u+.16*cos(q*3),v-.03,.93*d,.049,0,0x88e899);
            for(int j=0;j<8;j++){
                double b=a+2.4*j,l=.038+.011*j;
                stroke(u,v,d,u+l*cos(b),v+l*sin(b),d,.02,.053,Ui.lerp(0xff3168,color,j/9F));
            }
            dot(u,v,d,.054,0xffecd2);
            double f=t*.32+i*.37;f-=floor(f);
            double w=.045*sin(f*PI);
            stroke(u,v+f*h,d,u+w*cos(a),v+f*h+w*sin(a),d,w,0,0xff80ad);
        }
    }
    private void chains(){
        int n=Config.budget(24);
        for(int s=-1;s<=1;s+=2){
            for(int i=0;i<n;i++){
                double q=TAU*i/n+t*s*.55,du=cos(q),dv=.25*h*s*cos(q+.53),dd=sin(q);
                double a=TAU/n*.61,b=a*(i%2==0?.54:.23),pu=0,pv=0,pd=0;
                for(int j=0;j<=10;j++){
                    double k=TAU*j/10,l=a*cos(k),m=b*sin(k);
                    double u=du-l*dd,v=dv-l*.25*h*s*sin(q+.53)+m,d=dd+l*du;
                    if(j>0)stroke(pu,pv,pd,u,v,d,.024,.024,j<=4?IVORY:j<=7?GOLD:0xbe7029);
                    pu=u;pv=v;pd=d;
                }
                if(i%6==0){dot(du,dv,dd,.139,color);dot(du,dv,dd,.067,IVORY);}
            }
        }
    }
}
