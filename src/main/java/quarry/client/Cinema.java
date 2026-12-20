package quarry.client;

import java.util.ArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.gui.DrawContext;
import static java.lang.Math.*;

public final class Cinema {
   private record Key(float yaw,float pitch,float distance){}
   private static final ArrayList<Key> path=new ArrayList<>();
   private static Perspective previous;
   private static Object world;
   private static long start;
   private static float yaw;
   private static boolean custom;
   private static void stop(MinecraftClient mc){
      if(previous!=null && mc.options.getPerspective()==Perspective.THIRD_PERSON_BACK)mc.options.setPerspective(previous);
      previous=null;
   }
   static String command(MinecraftClient mc,String[] args){
      tick(mc);
      String op=args.length==0?"orbit":args[0];
      if(op.equals("stop")){stop(mc);return "Cinema · стоп";}
      if(op.equals("clear")){stop(mc);path.clear();return "Точки удалены";}
      if(op.equals("mark")){
         if(previous!=null || path.size()>=16)return "Останови съёмку или очисти точки";
         var c=mc.gameRenderer.getCamera();
         float d=args.length>1?Integer.parseInt(args[1]):Config.setting("cinema","radius");
         path.add(new Key(c.getYaw(),c.getPitch(),clamp(d,1.5F,12F)));
         return "Точка "+path.size()+" · "+d+" м";
      }
      if(!op.equals("play") && !op.equals("orbit"))return ".cine mark [2–12] / play / orbit / stop / clear";
      if(op.equals("play") && path.size()<2)return "Сохрани два ракурса через .cine mark";
      if(!Config.get("cinema"))return "Включи Quarry Cinema";
      stop(mc);
      previous=mc.options.getPerspective();mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
      start=System.nanoTime();yaw=mc.player.getYaw();custom=op.equals("play");return "Cinema · "+op;
   }
   private static double progress(){return clamp((System.nanoTime()-start)*1e-9/max(1,Config.setting("cinema","duration")),0,1);}
   static void tick(MinecraftClient mc){
      if(world!=mc.world){stop(mc);world=mc.world;path.clear();}
      if(previous!=null && (mc.player==null || !Config.get("cinema") || progress()>=1 || mc.player.hurtTime>0 ||
         mc.options.attackKey.isPressed() || mc.options.getPerspective()!=Perspective.THIRD_PERSON_BACK))stop(mc);
   }
   private static Key sample(){
      double u=progress();
      if(!custom)return new Key(yaw+(float)(360*u),(float)(12-15*sin(TAU*u)),Config.setting("cinema","radius")*(float)(.85+.15*cos(TAU*u)));
      double x=u*(path.size()-1);int i=min(path.size()-2,(int)x);
      Key a=path.get(i),b=path.get(i+1);
      float f=(float)(x-i);f=f*f*(3-2*f);
      return new Key(a.yaw+(float)IEEEremainder(b.yaw-a.yaw,360)*f,a.pitch+(b.pitch-a.pitch)*f,a.distance+(b.distance-a.distance)*f);
   }
   public static float[] angles(){if(previous==null)return null;Key k=sample();return new float[]{k.yaw,k.pitch};}
   public static float distance(float fallback){return previous==null?fallback:sample().distance;}
   static void draw(DrawContext g,int w,int h){
      if(Config.get("cinelight")){
         Ui.gradV(g,0,0,w,h,0x22ffae71,0x25163b77);
         Ui.gradV(g,0,h*2/3,w,h,0,0x48050819);
      }
      if(previous==null)return;
      if(Config.setting("cinema","focus")==1){
         int pad=w/7;
         for(int i=0;i<2;i++)LiquidUI.lens(g,i==0?0:w-pad,0,pad,h,0,0x26050512,true);
      }
      if(Config.setting("cinema","bars")==1){
         int size=(int)(h*.09*min(1,min(progress(),1-progress())*15));
         g.fill(0,0,w,size,0xff000000);g.fill(0,h-size,w,h,0xff000000);
      }
   }
}
