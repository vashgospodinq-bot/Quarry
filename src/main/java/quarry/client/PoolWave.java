package quarry.client;

import java.util.Arrays;

/** Damped finite-difference solution, one cell per water block. Dry cells have zero normal flux. */
final class PoolWave {
    static final int SIZE=24;
    float[] height=new float[576],speed=new float[576];
    private float[] scratch=new float[576];
    void clear(){Arrays.fill(height,0);Arrays.fill(speed,0);}
    void shift(int dx,int dz){
        if(dx==0&&dz==0)return;
        for(int field=0;field<2;field++){
            float[] src=field==0?height:speed;
            Arrays.fill(scratch,0);
            for(int z=0;z<SIZE;z++)for(int x=0;x<SIZE;x++){
                int u=x+dx,v=z+dz;
                if(u>=0&&u<SIZE&&v>=0&&v<SIZE)scratch[z*SIZE+x]=src[v*SIZE+u];
            }
            if(field==0)height=scratch;else speed=scratch;
            scratch=src;
        }
    }
    private float difference(int i,int j,int[] rows){
        if(j<0||j>=576||Math.abs(i%SIZE-j%SIZE)>1||(rows[j/SIZE]&(1<<(j%SIZE)))==0)return 0;
        return height[j]-height[i];
    }
    void step(int[] rows,int x,int z,float impulse){
        for(int i=0;i<576;i++){
            if((rows[i/SIZE]&(1<<(i%SIZE)))==0){speed[i]=0;continue;}
            float lap=difference(i,i-1,rows)+difference(i,i+1,rows)+difference(i,i-SIZE,rows)+difference(i,i+SIZE,rows);
            float push=(i%SIZE==x&&i/SIZE==z)?impulse:0;
            speed[i]=(speed[i]+.14f*lap+push-.029f*height[i])*.89f;
        }
        for(int i=0;i<576;i++)height[i]=(rows[i/SIZE]&(1<<(i%SIZE)))==0?0:Math.clamp(height[i]+speed[i],-.33f,.33f);
    }
}
