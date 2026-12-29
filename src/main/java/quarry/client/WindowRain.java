package quarry.client;

import java.util.*;
import static java.lang.Math.*;

/** Fixed-step droplets. Inelastic collisions conserve water and momentum. */
final class WindowRain {
    final double[] x=new double[12],y=new double[12],v=new double[12],mass=new double[12];
    final Random rng;
    long stamp=-1;
    WindowRain(int seed){
        rng=new Random(seed);
        for(int i=0;i<12;i++){reset(i);y[i]=rng.nextDouble();}
    }
    void reset(int i){
        x[i]=.055+.89*rng.nextDouble();y[i]=1+.22*rng.nextDouble();mass[i]=.4+.65*rng.nextDouble();v[i]=.04;
    }
    void advance(double wind){
        for(int i=0;i<12;i++){
            if(y[i]<.014){reset(i);continue;}
            v[i]+=min(3.,mass[i])*.025-v[i]*.078;
            y[i]-=v[i]*.05;
            x[i]=clamp(x[i]+wind*v[i]*.013,.04,.96);
            if(y[i]>1)continue;
            for(int j=0;j<i;j++)if(y[j]>.015&&y[j]<1&&hypot(x[j]-x[i],y[j]-y[i])<.023*(sqrt(mass[j])+sqrt(mass[i]))){
                double combined=mass[i]+mass[j];
                x[i]=(x[i]*mass[i]+x[j]*mass[j])/combined;
                v[i]=(v[i]*mass[i]+v[j]*mass[j])/combined;
                mass[i]=combined;reset(j);
            }
        }
    }
}
