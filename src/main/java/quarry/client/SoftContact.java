package quarry.client;

final class SoftContact {
    static void draw(double x,double y,double z,double w,double d,float alpha){
        // Adjacent annuli share edges and alpha instead of stacking translucent bands.
        for(int i=0;i<12;i++){
            double a=i/12.,b=(i+1)/12.;
            float inner=alpha*(float)Math.pow(1-a*a,3),outer=alpha*(float)Math.pow(1-b*b,3);
            int ink=0x090c1c;
            for(int j=0;j<48;j++){
                double u=j*Math.TAU/48,v=(j+1)*Math.TAU/48;
                double ax=w*Math.cos(u),az=d*Math.sin(u),bx=w*Math.cos(v),bz=d*Math.sin(v);
                Gfx.quad(x+a*ax,y,z+a*az,ink,inner,x+b*ax,y,z+b*az,ink,outer,
                         x+b*bx,y,z+b*bz,ink,outer,x+a*bx,y,z+a*bz,ink,inner);
            }
        }
    }
}
