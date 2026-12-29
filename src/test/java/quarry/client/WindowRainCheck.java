package quarry.client;

final class WindowRainCheck {
    static void verify(){
        WindowRain pane=new WindowRain(2);
        java.util.Arrays.fill(pane.y,1.5);
        pane.x[0]=pane.x[1]=.3;pane.y[0]=pane.y[1]=.56;
        pane.mass[0]=.5;pane.mass[1]=.9;
        pane.advance(0);
        assert Math.abs(pane.mass[1]-1.4)<1e-8;
        for(int tick=0;tick<5000;tick++){
            pane.advance(Math.sin(.03*tick));
            for(int i=0;i<12;i++){
                assert pane.x[i]>=0&&pane.x[i]<=1&&Double.isFinite(pane.y[i])&&pane.v[i]>0;
            }
        }
        System.out.println("Rain collision and stability passed");
    }
}
