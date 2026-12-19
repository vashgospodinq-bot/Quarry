package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.RotationAxis;
import static java.lang.Math.*;

/** Render-only vortex. Entity position, hitbox and server state are never changed. */
public final class Singularity {
   private record Event(double x,double y,double z,long born,int id,float yaw,boolean player,boolean nova) {
      double age(long now) { return max(0,(now-born)*1e-9); }
   }
   private static final ArrayDeque<Event> events=new ArrayDeque<>();
   private static Object world;
   private static int lastRendered=-1;
   private static long lastDraw;

   static void tick(MinecraftClient mc) {
      if (world!=mc.world || !Config.get("killfx")) {
         world=mc.world;
         events.clear();
         lastRendered=-1;
      }
      long now=System.nanoTime();
      events.removeIf(e->e.age(now)>2.2);
   }

   static void spawn(LivingEntity target) {
      int style=Config.setting("killfx","style");
      if (target==null || !Config.get("killfx") || (style!=3 && style!=6)) return;
      int max=Config.get("optimize")?1:4;
      while (events.size()>=max) events.removeFirst();
      events.addLast(new Event(target.getX(),target.getY()+target.getHeight()*.5,target.getZ(),System.nanoTime(),
         target.getId(),target.bodyYaw,target instanceof PlayerEntity,style==6));
   }

   // The vanilla death pose normally lasts about one second. Collapse towards the raised core.
   public static void pull(int id,MatrixStack matrices) {
      for (Event e:events) if (!e.nova && e.player && e.id==id) {
         long now=System.nanoTime();
         float t=(float)min(1,e.age(now)/.88);
         float k=t*t*(3-2*t);
         lastRendered=id;
         lastDraw=now;
         matrices.translate(0,1.45F*k,0);
         matrices.multiply(RotationAxis.POSITIVE_Y.rotation(k*8.4F));
         matrices.multiply(RotationAxis.POSITIVE_Z.rotation(k*1.4F));
         float size=max(.001F,1-k);
         matrices.scale(size,size,size);
         break;
      }
   }

   static void draw(Vec3d cam,double px,double py,double pz,double time,boolean third) {
      if (third && Config.get("blackhole"))
         vortex(px,py+2.65,pz,.35,time,0);
      long now=System.nanoTime();
      for (Event e:events) {
         double age=e.age(now),x=e.x-cam.x,y=e.y-cam.y,z=e.z-cam.z;
         if (age>=2.2) continue;
         if (e.nova) { nova(x,y,z,age/2.2); continue; }
         double spread=Config.setting("killfx","radius")*.01;
         double grow=min(1,age/.35), collapse=min(1,max(0,(age-1.28)/.44));
         double r=spread*(1-pow(1-grow,3))*(1-collapse*collapse);
         double cy=y+.55*grow;
         if (r>.005) vortex(x,cy,z,r,age,1);
         // Servers may remove the skin/model immediately. Continue with an articulated echo.
         if (e.player && age<.88 && (lastRendered!=e.id || now-lastDraw>90_000_000L))
            MotionEffects.consumed(x,y,z,e.yaw,age/.88);
         int count=Config.budget(60);
         for (int i=0;i<count && age<1.67;i++) {
            double f=(age*1.22+Gfx.rnd(i,3))%1;
            double a=Gfx.rnd(i,7)*TAU+f*f*7+age*2;
            double d=r+(1-f)*spread*2.6;
            double h=(Gfx.rnd(i,9)-.5)*2.7*(1-f);
            int col=Ui.lerp(Gfx.color("killfx",Gfx.rnd(i,2)),-1,(float)(.64*f));
            Gfx.line(x+cos(a)*d,cy+h,z+sin(a)*d,x+cos(a-.22)*(d+.17),cy+h*1.13,z+sin(a-.22)*(d+.17),
               .047,.005,col,(float)(sin(PI*f)*(1-collapse)),0);
         }
         if (age>1.67) {
            double t=(age-1.67)/.53;
            Gfx.ring(x,cy,z,.1+spread*3.5*sqrt(t),.11,Config.uiAccent(),(float)(1-t));
            Gfx.glow(x,cy,z,1.3*(1-t),-1,(float)(1-t)*.45F);
         }
      }
   }

   private static void vortex(double x,double y,double z,double r,double time,int kill) {
      int steps=Config.budget(64);
      for (int i=0;i<steps;i++) {
         double a=TAU*i/steps,b=TAU*(i+1)/steps;
         double ax=Gfx.rx*cos(a)+Gfx.ux*sin(a),ay=Gfx.uy*sin(a),az=Gfx.rz*cos(a)+Gfx.uz*sin(a);
         double bx=Gfx.rx*cos(b)+Gfx.ux*sin(b),by=Gfx.uy*sin(b),bz=Gfx.rz*cos(b)+Gfx.uz*sin(b);
         Gfx.quad(x,y,z,0,1,x+ax*r,y+ay*r,z+az*r,0,1,x+bx*r,y+by*r,z+bz*r,0,1,x,y,z,0,1);
         double u=.5+.5*sin(a*3-time*8);
         int base=kill==1?Gfx.color("killfx",u):Ui.lerp(Config.accent(),Config.accent2(),(float)u);
         int col=Ui.lerp(base,-1,(float)(.14+.62*u*u));
         Gfx.line(x+ax*r,y+ay*r,z+az*r,x+bx*r,y+by*r,z+bz*r,.067*r,.067*r,col,1,1);
         double d=r*(1.22+.15*sin(a*2-time*5));
         double d2=r*(1.22+.15*sin(b*2-time*5));
         Gfx.line(x+ax*d,y+ay*d,z+az*d,x+bx*d2,y+by*d2,z+bz*d2,.025*r,.025*r,col,.65F,.65F);
         double f=a-time*3,g=b-time*3;
         Gfx.line(x+cos(f)*r*1.96,y+cos(f)*r*.48,z+sin(f)*r*1.96,
            x+cos(g)*r*1.96,y+cos(g)*r*.48,z+sin(g)*r*1.96,.09*r,.09*r,col,.75F,.75F);
      }
   }

   private static void nova(double x,double y,double z,double t) {
      int n=Config.budget(80);
      double radius=4*(1-pow(1-t,4));
      float fade=(float)pow(1-t,2);
      for (int i=0;i<n;i++) {
         double k=2*(i+.5)/n-1,a=i*2.399963,rad=sqrt(1-k*k);
         double dx=rad*cos(a),dz=rad*sin(a),r=radius*(.45+.55*Gfx.rnd(i,5));
         int c=Ui.lerp(Gfx.color("killfx",i/(double)n),-1,(float)(1-t));
         Gfx.line(x+r*dx,y+r*k,z+r*dz,x+.68*r*dx,y+.68*r*k,z+.68*r*dz,.04,.008,c,fade,0);
      }
      Gfx.ring(x,y,z,radius,.08,Config.uiAccent(),fade);
      Gfx.glow(x,y,z,.4+radius*.45,-1,fade*.55F);
   }
}
