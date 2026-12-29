package quarry.client;

public class PendantCheck {
    public static void main(String[] args){
        PoolWaveCheck.verify();
        WindowRainCheck.verify();
        Pendant p=new Pendant();
        double peak=0,maxError=0;
        for(int tick=0;tick<900;tick++){
            p.advance(tick<300?Math.sin(tick*.15)*2:0,tick<300?Math.cos(.1*tick):0);
            assert p.x[0]==0&&p.y[0]==0&&p.z[0]==0;
            peak=Math.max(peak,Math.hypot(p.x[7],p.z[7]));
            for(int i=1;i<8;i++){
                double length=Math.hypot(Math.hypot(p.x[i]-p.x[i-1],p.y[i]-p.y[i-1]),p.z[i]-p.z[i-1]);
                maxError=Math.max(maxError,Math.abs(length-Pendant.STEP));
            }
        }
        assert peak>.04 && maxError<.004 && Math.hypot(p.x[7],p.z[7])<.0001;
        System.out.println("Pendant passed. Peak "+peak+" error "+maxError);
    }
}
