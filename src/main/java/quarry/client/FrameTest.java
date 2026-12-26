package quarry.client;

import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;

/** Samples consecutive world frames, excluding menus and paused time. */
final class FrameTest {
    private static final long[] ns=new long[32768];
    private static long previous,elapsed;
    private static int count;
    private static Object world;
    private static String last="Нет замера. Запусти .bench";
    static String command(String[] args){
        if(args.length>0){
            if(args[0].equalsIgnoreCase("last"))return last;
            if(!args[0].equalsIgnoreCase("stop"))return ".bench / .bench stop / .bench last";
            world=null;return "Замер остановлен";
        }
        world=MinecraftClient.getInstance().world;
        previous=elapsed=count=0;
        return "Замер · 15 секунд в игре. Меню ставит замер на паузу.";
    }
    static void frame(MinecraftClient mc){
        if(world==null||count==ns.length||elapsed>=15000000000L)return;
        if(mc.currentScreen!=null||mc.world!=world||mc.isPaused()){previous=0;return;}
        long now=System.nanoTime();
        if(previous!=0&&now>previous)elapsed+=ns[count++]=now-previous;
        previous=now;
    }
    static void tick(MinecraftClient mc){
        if(world==null)return;
        if(mc.world!=world){world=null;return;}
        if(mc.currentScreen!=null||mc.isPaused())previous=0;
        if(count==ns.length||elapsed>=15000000000L){
            world=null;last=summary(Arrays.copyOf(ns,count));Commands.say(last);
        }
    }
    static String summary(long[] times){
        Arrays.sort(times);
        int n=times.length;
        double total=0,slow=0;
        int tail=(n+99)/100;
        for(int i=0;i<n;i++){
            total+=times[i];
            if(i>=n-tail)slow+=times[i];
        }
        return String.format(Locale.ROOT,"%.1f s · %.1f FPS · 1%% low %.1f FPS · p95 %.2f ms",total/1e9,n*1e9/total,tail*1e9/slow,times[(int)Math.ceil(n*.95)-1]/1e6);
    }
}
