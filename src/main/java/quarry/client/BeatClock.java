package quarry.client;

import java.util.Arrays;
import java.util.Locale;
import javax.sound.sampled.*;
import net.minecraft.client.MinecraftClient;

/** Session-only opt-in. Never open a default capture device or retain audio. */
final class BeatClock {
    private static volatile Thread worker;
    private static volatile Pulse pulse;
    private record Pulse(double bpm,double beat,long at){}
    static final class Tempo {
        private final double[] gaps=new double[7];
        private int n;
        private double prior,mean=.001;
        private long last=-200;
        double accept(double power,long millis){
            double rise=power-prior;
            prior=power;
            mean+=.045*(power-mean);
            if(rise<Math.max(.00008,mean*.83)||power<mean*1.55||millis-last<280)return 0;
            long gap=millis-last;
            last=millis;
            if(gap>1040){n=0;return 0;}
            gaps[n++%7]=gap;
            if(n<4)return 0;
            double[] history=Arrays.copyOf(gaps,Math.min(7,n));
            Arrays.sort(history);
            return 60000./history[history.length/2];
        }
    }
    static float energy(){
        if(!Config.get("musicworld")||Config.get("streamer")||Config.setting("menustyle","motion")==3)return 0;
        if(!Media.playing()&&pulse==null)return 0;
        double a=phase();
        return (float)Math.exp(-6*(a-Math.floor(a)));
    }
    static double phase(){
        Pulse p=pulse;
        if(worker!=null&&p!=null){
            double age=(System.nanoTime()-p.at)*1e-9;
            if(age<3)return p.beat+age*p.bpm/60;
        }
        return Media.elapsed()*Config.setting("musicaura","bpm")/60000.;
    }
    static void stop(){worker=null;pulse=null;}
    static String command(String[] args){
        if(args.length==1&&args[0].equals("off")){stop();return "Music Aura · ручной BPM";}
        if(args.length!=1||!args[0].equals("on"))return ".beat on — анализ Stereo Mix до выхода из мира · .beat off";
        if((!Config.get("musicaura")&&!Config.get("musicworld"))||Config.get("streamer"))return "Включи Music Aura и выключи режим стримера";
        if(worker!=null)return pulse==null?"Ищу ритм…":Math.round(pulse.bpm)+" BPM";
        Thread t=new Thread(BeatClock::run,"Quarry Stereo Mix");
        t.setDaemon(true);worker=t;t.start();
        return "Music Aura · поиск Stereo Mix";
    }
    static boolean supported(String name){
        String s=name.toLowerCase(Locale.ROOT);
        return s.startsWith("stereo mix")||s.startsWith("стерео микшер")||s.startsWith("стереомикшер")
            ||s.startsWith("стерео мікшер")||s.startsWith("what u hear")||s.endsWith(".monitor");
    }
    private static void run(){
        Thread self=Thread.currentThread();
        try{
            for(Mixer.Info info:AudioSystem.getMixerInfo()){
                if(worker!=self)return;
                if(!supported(info.getName()))continue;
                Mixer device=AudioSystem.getMixer(info);
                for(int hz:new int[]{48000,44100}){
                    AudioFormat f=new AudioFormat(hz,16,2,true,false);
                    DataLine.Info spec=new DataLine.Info(TargetDataLine.class,f);
                    if(!device.isLineSupported(spec))continue;
                    try(TargetDataLine input=(TargetDataLine)device.getLine(spec)){
                        int bytes=hz/100*4;
                        byte[] frame=new byte[bytes];
                        input.open(f,bytes*12);input.start();
                        Tempo tempo=new Tempo();
                        long ms=0;
                        long idle=System.nanoTime();
                        while(worker==self){
                            if(input.available()<bytes){
                                if(System.nanoTime()-idle>3_000_000_000L)return;
                                Thread.sleep(6);continue;
                            }
                            idle=System.nanoTime();
                            if(input.read(frame,0,bytes)!=bytes)break;
                            double energy=0;
                            for(int i=0;i<bytes;i+=2){
                                double amplitude=((frame[i]&255)+(frame[i+1]<<8))/32768.;
                                energy+=amplitude*amplitude;
                            }
                            double bpm=tempo.accept(energy*2/bytes,ms);
                            ms+=10;
                            if(bpm>0&&worker==self){
                                Pulse old=pulse;long at=System.nanoTime();
                                double beat=old==null?0:Math.rint(old.beat+(at-old.at)*1e-9*old.bpm/60);
                                pulse=new Pulse(bpm,beat,at);
                            }
                        }
                        return;
                    }catch(LineUnavailableException|IllegalArgumentException ignored){}
                }
            }
        }catch(Exception ignored){}
        finally{
            MinecraftClient.getInstance().execute(()->{
                if(worker==self){stop();Hud.notice("Stereo Mix недоступен · ручной BPM");}
            });
        }
    }
}
