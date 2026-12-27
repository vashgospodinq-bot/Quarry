package quarry.client;

/** Clip a sole polygon to the two planes of a snow cell, in cell-local coordinates.
 * Render thread only. The input and scratch arrays are reused across steps. */
final class SnowPatch {
    final double[] x=new double[4],z=new double[4];
    private final double[] a=new double[12],b=new double[12],c=new double[12],d=new double[12];
    private static double distance(double x,double z,int edge){
        return switch(edge){case 0->x;case 1->1-x;case 2->z;case 3->1-z;case 4->x-z;default->z-x;};
    }
    private static int clip(double[] x,double[] z,int n,double[] u,double[] v,int edge){
        if(n<3)return 0;
        int count=0;
        double l=x[n-1],m=z[n-1],p=distance(l,m,edge);
        for(int k=0;k<n;k++){
            double r=x[k],s=z[k],q=distance(r,s,edge);
            if((p<0&&q>0)||(p>0&&q<0)){
                double t=p/(p-q);
                u[count]=l+t*(r-l);v[count++]=m+t*(s-m);
            }
            if(q>=0){u[count]=r;v[count++]=s;}
            l=r;m=s;p=q;
        }
        return count;
    }
    interface Face {void draw(double[] u,double[] v,int count);}
    void cut(int cellX,int cellZ,Face face){
        for(int k=0;k<4;k++){a[k]=x[k]-cellX;b[k]=z[k]-cellZ;}
        int n=clip(a,b,4,c,d,0);
        n=clip(c,d,n,a,b,1);
        n=clip(a,b,n,c,d,2);
        n=clip(c,d,n,a,b,3);
        if(n<3)return;
        for(int side=4;side<=5;side++){
            int count=clip(a,b,n,c,d,side);
            if(count>=3)face.draw(c,d,count);
        }
    }
    static double lift(double u,double v,double h00,double h10,double h11,double h01){
        return h00*(1-Math.max(u,v))+h11*Math.min(u,v)+h10*Math.max(0,u-v)+h01*Math.max(0,v-u);
    }
}
