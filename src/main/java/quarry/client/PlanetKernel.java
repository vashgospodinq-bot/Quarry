package quarry.client;

import static java.lang.Math.*;

/** Orthographic sphere and inclined annulus. Static lighting is baked once, clouds advect in longitude. */
final class PlanetKernel {
    static final int W=512,H=288;
    final int[] base=new int[W*H], surface=new int[W*H], clouds=new int[512*256];
    final int[] glow=new int[W*H];
    static double clamp01(double f){return max(0,min(1,f));}
    static int rgb(double r,double g,double b){
        return 0xff000000 | (int)(255*clamp01(r))<<16 | (int)(255*clamp01(g))<<8 | (int)(255*clamp01(b));
    }
    static int blend(int a,int b,double t){
        int k=(int)(256*clamp01(t)),n=256-k;
        return 0xff000000|((((a&0xff00ff)*n+(b&0xff00ff)*k)>>>8)&0xff00ff)|((((a&65280)*n+(b&65280)*k)>>>8)&65280);
    }
    static double bands(double r){
        if(r<1.21||r>2.30||r>1.83&&r<1.90||r>2.09&&r<2.12)return 0;
        double f=r<1.52?.28:r<1.83?.95:r<2.09?.7:.21;
        return f*(.78+.12*sin(124*r)+.07*cos(340*r)+.03*sin(490*r));
    }
    PlanetKernel(){
        java.util.Arrays.fill(surface,-1);
        for(int j=0;j<256;j++)for(int i=0;i<512;i++){
            double x=i*PI/256,y=(j-128)/128.;
            double a=y+.024*sin(7*x+7*y)+.012*sin(13*x+30*y)+.009*sin(31*x-48*y)+.004*cos(53*x+92*y);
            double k=.5+.17*sin(21*a)+.13*sin(a*43+x)+.1*sin(a*81)+.055*sin(a*143+3*x)+.035*cos(281*a);
            clouds[(j<<9)+i]=(int)(256*clamp01(k));
        }
        for(int j=0;j<H;j++)for(int i=0;i<W;i++){
            int index=j*W+i;
            double u=(i+.5-W*.5)/104.,v=(j+.5-H*.5)/104.;
            double x=.947*u-.321*v,y=.321*u+.947*v;
            double r=hypot(x,y),rz=y/.257,ring=hypot(x,rz);
            double amount=bands(ring),zring=rz*.966;
            double aura=exp(-max(0,r-1)*5.6);
            int color=rgb(.33*aura,.13*aura,.91*aura);
            int alpha=(int)(200*clamp01(aura+amount));
            if(r<1){
                double z=sqrt(1-r*r),ny=.966*y-.257*z;
                double sun=-.66*x-.64*y+.39*z;
                double day=pow(clamp01((sun+.12)*.9),.65);
                double ray=ny/(.966*.64+.257*.39);
                double shadow=ray>0?bands(hypot(x-.66*ray,(z+.39*ray)/.966)):0;
                day*=1-.68*shadow;
                double rim=pow(1-z,2.15)*(.54+.46*clamp01(sun+.5));
                color=rgb(.032+.47*day+.58*rim,.018+.18*day+.51*rim,.12+.86*day+rim);
                glow[index]=rgb(.093+1.04*day+rim,.06+.80*day+.72*rim,.28+.86*day+rim);
                surface[index]=((int)(127.5+127.5*ny)<<9)+((int)(atan2(x,z*.966+y*.257)*256/PI+512)&511);
                alpha=255;
            }
            if(amount>0&&(r>=1||zring>0)){
                double dot=.66*x+.64*y-.39*zring;
                double shadow=dot>0?clamp01((ring*ring-dot*dot-.87)*6):1;
                double flash=pow(max(0,1-abs(ring-1.78)*3.4),3);
                int tint=blend(0xff382065,blend(0xffa698ff,0xffffdcfb,flash+.3),shadow);
                color=blend(color,tint,r>=1?.97:amount);
                if(r>=1)alpha=(int)(255*clamp01(amount*1.42+.12*aura));
                if(r<1)glow[index]=blend(glow[index],tint,amount);
            }
            base[index]=alpha<<24|color&0xffffff;
        }
    }
    void frame(int[] dst,int shift){
        for(int n=0;n<dst.length;n++){
            int idx=surface[n];
            if(idx<0){dst[n]=base[n];continue;}
            int k=clouds[(idx&~511)|((idx+shift)&511)];
            dst[n]=blend(base[n],glow[n],k/256.);
        }
    }
}
