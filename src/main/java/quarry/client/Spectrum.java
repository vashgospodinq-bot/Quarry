package quarry.client;

import com.google.gson.JsonObject;
import java.util.Arrays;

final class Spectrum {
    static int[] active={0xff9768ff,0xff4addec};
    static final int[][] slots=new int[3][];
    static int sample(int[] colors,float blend){
        float at=Math.clamp(blend,0f,1f)*(colors.length-1);
        int lower=Math.min((int)at,colors.length-2);
        return Ui.lerp(colors[lower],colors[lower+1],at-lower);
    }
    static void apply(int[] colors){
        active=colors.clone();
        Config.customA=active[0];Config.customB=active[active.length-1];
        Config.customMid=active.length>2?sample(active,.5f):0;
    }
    static int[] read(JsonObject o,String prefix,int[] fallback){
        int[] values=new int[7];
        int n=0;
        for(;n<7;n++){
            var item=o.get(prefix+n);
            if(item==null || !item.isJsonPrimitive() || !item.getAsJsonPrimitive().isNumber())break;
            values[n]=item.getAsInt()|0xff000000;
        }
        return n<2?fallback:Arrays.copyOf(values,n);
    }
    static void write(JsonObject o,String prefix,int[] colors){
        if(colors!=null)for(int i=0;i<colors.length;i++)o.addProperty(prefix+i,colors[i]);
    }
}
