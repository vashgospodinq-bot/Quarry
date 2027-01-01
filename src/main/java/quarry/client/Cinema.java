package quarry.client;

import java.util.ArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.gui.DrawContext;
import static java.lang.Math.*;

public final class Cinema {
   private record Key(float yaw,float pitch,float distance,boolean fixed,double x,double y,double z){
      Key(float yaw,float pitch,float distance){this(yaw,pitch,distance,false,0,0,0);}
      boolean valid(){
         return Float.isFinite(yaw)&&Float.isFinite(pitch)&&Float.isFinite(distance)&&abs(pitch)<=90&&distance>=1.5&&distance<=12
            &&abs(x)<=30000000&&abs(y)<=4096&&abs(z)<=30000000;
      }
   }
   private static final ArrayList<Key> path=new ArrayList<>();
   private static Perspective previous;
   private static Object world;
   private static long start;
   private static float yaw;
   private static boolean custom,manual,guides;
   private static float tilt,range;
   private static void stop(MinecraftClient mc){
      if(previous!=null && mc.options.getPerspective()==Perspective.THIRD_PERSON_BACK)mc.options.setPerspective(previous);
      previous=null;manual=false;
   }
   private static String route(MinecraftClient mc,String op,String[] args){
      String name=args.length>1?args[1]:"orbit";
      if(!name.matches("[a-zA-Z0-9_-]{1,32}"))return "Название маршрута: A–Z, 0–9, _ или -";
      var dir=Config.file().resolveSibling("quarry-routes");
      var file=dir.resolve(name+".json");
      try{
         if(op.equals("save")){
            if(path.size()<2)return "Нужны две точки .cine mark";
            java.nio.file.Files.createDirectories(dir);
            var tmp=java.nio.file.Files.createTempFile(dir,"route-",".tmp");
            try{
               java.nio.file.Files.writeString(tmp,new com.google.gson.Gson().toJson(path));
               java.nio.file.Files.move(tmp,file,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }finally{java.nio.file.Files.deleteIfExists(tmp);}
            return "Маршрут сохранён · "+name;
         }
         if(!java.nio.file.Files.isRegularFile(file)||java.nio.file.Files.size(file)>8192)return "Проверь файл маршрута";
         var keys=new com.google.gson.Gson().fromJson(java.nio.file.Files.readString(file),Key[].class);
         if(keys==null||keys.length<2||keys.length>16)return "Маршрут должен содержать от 2 до 16 точек";
         for(Key k:keys)if(k==null||!k.valid()||k.fixed!=keys[0].fixed)return "Некорректный ракурс";
         stop(mc);path.clear();java.util.Collections.addAll(path,keys);
         return "Маршрут загружен · "+name+" · .cine play";
      }catch(java.io.IOException | com.google.gson.JsonParseException e){return "Не удалось обработать маршрут";}
   }
   static String command(MinecraftClient mc,String[] args){
      tick(mc);
      String op=args.length==0?"orbit":args[0];
      if(op.equals("grid")){guides=!guides;return guides?"Сетка включена":"Сетка выключена";}
      if(op.equals("undo")||op.equals("reverse")){
         if(path.isEmpty())return "Маршрут пуст";
         stop(mc);
         if(op.equals("undo")){path.removeLast();return "Осталось точек · "+path.size();}
         java.util.Collections.reverse(path);return "Маршрут развёрнут";
      }
      if(op.equals("save")||op.equals("load"))return route(mc,op,args);
      if(op.equals("stop")){stop(mc);return "Cinema · стоп";}
      if(op.equals("clear")){stop(mc);path.clear();return "Точки удалены";}
      if(op.equals("mark")||op.equals("point")){
         boolean fixed=op.equals("point");
         if(!path.isEmpty()&&path.getFirst().fixed!=fixed)return "Для другого типа маршрута сначала .cine clear";
         if(previous!=null && !manual || path.size()>=16)return "Останови съёмку или очисти точки";
         var c=mc.gameRenderer.getCamera();
         if(fixed){
            var v=c.getCameraPos();
            Key key=new Key(c.getYaw(),c.getPitch(),4,true,v.x,v.y,v.z);
            if(!key.valid())return "Проверь позицию камеры";
            path.add(key);return "Кадр XYZ · "+path.size();
         }
         float d=manual?range:Config.setting("cinema","radius");
         if(args.length>1)try{d=Integer.parseInt(args[1]);}catch(NumberFormatException e){return ".cine mark 2–12";}
         d=clamp(d,1.5F,12F);path.add(new Key(manual?yaw:c.getYaw(),manual?tilt:c.getPitch(),d));
         return "Точка "+path.size()+" · "+d+" м";
      }
      if(!op.equals("play") && !op.equals("orbit") && !op.equals("free"))return ".cine free / point / mark [2–12] / play / orbit / stop / clear / save / load";
      if(op.equals("play") && path.size()<2)return "Нужно два кадра .cine mark или .cine point";
      if(!Config.get("cinema"))return "Включи Quarry Cinema";
      if(op.equals("play")&&path.getFirst().fixed){
         for(Key k:path)if(mc.player.squaredDistanceTo(k.x,k.y,k.z)>128*128)return "Подойди на расстояние до 128 м от точек";
      }
      stop(mc);
      previous=mc.options.getPerspective();mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
      manual=op.equals("free");tilt=mc.player.getPitch();range=Config.setting("cinema","radius");
      start=System.nanoTime();yaw=mc.player.getYaw();custom=op.equals("play");return "Cinema · "+op;
   }
   static boolean running(){return previous!=null;}
   private static double progress(){return clamp((System.nanoTime()-start)*1e-9/max(1,Config.setting("cinema","duration")),0,1);}
   static void tick(MinecraftClient mc){
      if(world!=mc.world){stop(mc);world=mc.world;path.clear();}
      if(previous!=null && (mc.player==null || !Config.get("cinema") || !manual && progress()>=1 || mc.player.isDead() || mc.player.hurtTime>0 ||
         mc.options.attackKey.isPressed() || mc.options.getPerspective()!=Perspective.THIRD_PERSON_BACK))stop(mc);
   }
   public static boolean look(double x,double y){
      if(!manual)return false;
      yaw+=(float)x*.15F;tilt=clamp(tilt+(float)y*.15F,-88F,88F);
      return true;
   }
   static boolean scroll(int dir){
      if(!manual)return false;
      range=clamp(range-dir*.4F,1.5F,12F);
      return true;
   }
   private static double smooth(double a,double b,double c,double d,double t){
      double v=c-b;
      double m=(b-a)*v<=0?0:2*(b-a)*v/(c-a);
      double n=(d-c)*v<=0?0:2*(d-c)*v/(d-b);
      return b+t*(m+t*(3*v-2*m-n+t*(m+n-2*v)));
   }
   private static Key sample(){
      if(manual)return new Key(yaw,tilt,range);
      double u=progress();
      if(!custom)return new Key(yaw+(float)(360*u),(float)(12-15*sin(TAU*u)),Config.setting("cinema","radius")*(float)(.85+.15*cos(TAU*u)));
      double x=u*u*(3-2*u)*(path.size()-1);int i=min(path.size()-2,(int)x);
      Key a=path.get(i),b=path.get(i+1);
      double f=x-i;
      Key p=path.get(max(0,i-1)),q=path.get(min(path.size()-1,i+2));
      double end=a.yaw+IEEEremainder(b.yaw-a.yaw,360);
      return new Key((float)smooth(a.yaw+IEEEremainder(p.yaw-a.yaw,360),a.yaw,end,end+IEEEremainder(q.yaw-b.yaw,360),f),
         (float)smooth(p.pitch,a.pitch,b.pitch,q.pitch,f),(float)smooth(p.distance,a.distance,b.distance,q.distance,f),a.fixed,
         smooth(p.x,a.x,b.x,q.x,f),smooth(p.y,a.y,b.y,q.y,f),smooth(p.z,a.z,b.z,q.z,f));
   }
   public static net.minecraft.util.math.Vec3d position(){
      if(ArrowTake.active())return ArrowTake.eye();
      if(previous==null||!custom||path.isEmpty()||!path.getFirst().fixed)return null;
      Key k=sample();
      return new net.minecraft.util.math.Vec3d(k.x,k.y,k.z);
   }
   public static float[] angles(){if(ArrowTake.active())return ArrowTake.angle();if(previous==null)return null;Key k=sample();return new float[]{k.yaw,k.pitch};}
   public static float distance(float fallback){return previous==null?fallback:sample().distance;}
   static void draw(DrawContext g,int w,int h){
      if(Config.get("cinelight")){
         Ui.gradV(g,0,0,w,h,0x22ffae71,0x25163b77);
         Ui.gradV(g,0,h*2/3,w,h,0,0x48050819);
      }
      if(previous==null)return;
      if(guides)for(int i=1;i<3;i++){g.fill(w*i/3,0,w*i/3+1,h,0x56ffffff);g.fill(0,h*i/3,w,h*i/3+1,0x56ffffff);}
      if(Config.setting("cinema","focus")==1){
         int pad=w/7;
         for(int i=0;i<2;i++)LiquidUI.lens(g,i==0?0:w-pad,0,pad,h,0,0x26050512,true);
      }
      if(Config.setting("cinema","bars")==1){
         int size=manual?h/12:(int)(h*.09*min(1,min(progress(),1-progress())*15));
         g.fill(0,0,w,size,0xff000000);g.fill(0,h-size,w,h,0xff000000);
      }
   }
}
