package quarry.client;

final class SnowCheck {
    public static void main(String[] args){
        var random=new java.util.Random(46);
        var p=new SnowPatch();
        double[] total={0};
        SnowPatch.Face face=(x,z,n)->{
            boolean upper=false,lower=false;
            double area=0,meanX=0,meanZ=0,meanH=0;
            for(int i=0;i<n;i++){
                assert x[i]>=-1e-9&&z[i]>=-1e-9&&x[i]<=1.000000001&&z[i]<=1.000000001;
                upper|=x[i]-z[i]>1e-9;
                lower|=z[i]-x[i]>1e-9;
                int j=(i+1)%n;
                area+=x[i]*z[j]-z[i]*x[j];
                meanX+=x[i]/n;meanZ+=z[i]/n;
                meanH+=SnowPatch.lift(x[i],z[i],.01,.30,.07,.22)/n;
            }
            assert !(upper&&lower);
            assert Math.abs(meanH-SnowPatch.lift(meanX,meanZ,.01,.30,.07,.22))<1e-9;
            total[0]+=Math.abs(area)*.5;
        };
        for(int k=0;k<10000;k++){
            double a=k<4?k*Math.PI/4:random.nextDouble()*Math.PI*2;
            double x=k<4?0:random.nextDouble()*2-1,z=k<4?0:random.nextDouble()*2-1;
            for(int j=0;j<4;j++){
                double u=j==0||j==3?-.4:.4,v=j<2?-.31:.31;
                p.x[j]=x+u*Math.cos(a)-v*Math.sin(a);
                p.z[j]=z+u*Math.sin(a)+v*Math.cos(a);
            }
            total[0]=0;
            for(int i=-2;i<2;i++)for(int j=-2;j<2;j++)p.cut(i,j,face);
            assert Math.abs(total[0]-.8*.62)<1e-9;
        }
        System.out.println("Snow surface checks passed");
    }
}
