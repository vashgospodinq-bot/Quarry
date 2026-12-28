package quarry.client;

final class PoolWaveCheck {
    static void verify(){
        int[] water=new int[24];
        java.util.Arrays.fill(water,0xffffff^(1<<12));
        PoolWave wave=new PoolWave();
        wave.step(water,10,10,.12f);
        wave.step(water,10,10,0);
        assert wave.height[10*24+11]>0;
        float old=wave.height[10*24+10];
        wave.shift(0,2);
        assert wave.height[8*24+10]==old;
        for(int frame=0;frame<480;frame++){
            wave.step(water,10,8,frame<100?.1f:0);
            for(int i=0;i<576;i++){
                assert Float.isFinite(wave.height[i])&&Math.abs(wave.height[i])<=.33f;
                if(i%24>=12)assert wave.height[i]==0:"wave crossed dry bank";
                if(frame==479)assert Math.abs(wave.height[i])<1.e-5;
            }
        }
        System.out.println("PoolWave passed: propagation, shoreline, translation and damping");
    }
}
