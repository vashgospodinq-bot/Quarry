package quarry.client;

import static java.lang.Math.*;

/** Small articulated hanging ornament. Tick in world seconds, render interpolated segments. */
final class Pendant {
    static final double STEP=.078;
    final double[] x=new double[8],y=new double[8],z=new double[8];
    final double[] ox=x.clone(),oy=y.clone(),oz=z.clone();
    long last;
    Pendant(){
        for(int i=1;i<x.length;i++)oy[i]=y[i]=-i*STEP;
    }
    void advance(double wx,double wz){
        for(int j=0;j<3;j++){
            for(int i=1;i<x.length;i++){
                double a=x[i],b=y[i],c=z[i];
                x[i]+=(a-ox[i])*.965+.00032*wx;
                y[i]+=(b-oy[i])*.965-.00272;
                z[i]+=(c-oz[i])*.965+.00032*wz;
                ox[i]=a;oy[i]=b;oz[i]=c;
            }
            for(int round=0;round<9;round++)for(int i=1;i<x.length;i++){
                int k=i-1;
                double a=x[i]-x[k],b=y[i]-y[k],c=z[i]-z[k];
                double f=(1-STEP/max(1e-8,sqrt(a*a+b*b+c*c)))*(i==1?1:.5);
                x[i]-=a*f;y[i]-=b*f;z[i]-=c*f;
                if(i>1){x[k]+=a*f;y[k]+=b*f;z[k]+=c*f;}
            }
        }
    }
}
