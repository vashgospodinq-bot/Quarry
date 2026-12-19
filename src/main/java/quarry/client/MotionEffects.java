package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Client-only geometry. Event origins stay in world space as the camera moves. */
final class MotionEffects {
   private static final double TURN = 2 * PI;
   private record Burst(double x,double y,double z,int born) {}
   private record Pose(double x,double y,double z,int born,float yaw,float gait,float pitch,boolean crouch) {}
   private static final ArrayDeque<Burst> jumps = new ArrayDeque<>();
   private static final ArrayDeque<Burst> kills = new ArrayDeque<>();
   private static final ArrayDeque<Pose> poses = new ArrayDeque<>();
   private static ClientWorld world;
   private static ClientPlayerEntity player;
   private static int tick;
   private static boolean grounded;
   private static double floor;

   static void tick(MinecraftClient mc) {
      ClientPlayerEntity p=mc.player;
      if (world!=mc.world || p!=player) {
         world=mc.world;
         player=p;
         jumps.clear();
         kills.clear();
         poses.clear();
         grounded=false;
         tick=0;
      }
      if (p==null || world==null || mc.isPaused()) return;
      tick++;
      if (!Config.get("jumpgalaxy")) jumps.clear();
      else {
         while (!jumps.isEmpty() && tick-jumps.getFirst().born>=22) jumps.removeFirst();
         if (grounded && !p.isOnGround() && p.getVelocity().y>.2 && !p.isTouchingWater()
               && !p.hasVehicle() && abs(floor-p.getY())<1.5) {
            if (jumps.size()>=4) jumps.removeFirst();
            jumps.addLast(new Burst(p.getX(),floor+.055,p.getZ(),tick));
         }
      }
      grounded=p.isOnGround();
      floor=p.getY();
      if (!Config.get("killfx") || Config.setting("killfx","style")!=5) kills.clear();
      while (!kills.isEmpty() && tick-kills.getFirst().born>=30) kills.removeFirst();
      if (!Config.get("soultrail") || mc.options.getPerspective().isFirstPerson() || p.hasVehicle() || p.isInvisible()) {
         poses.clear();
         return;
      }
      int count=Config.setting("soultrail","count");
      while (!poses.isEmpty() && tick-poses.getFirst().born>=3*(count+1)) poses.removeFirst();
      if (!poses.isEmpty()) {
         Pose last=poses.getLast();
         if (p.squaredDistanceTo(last.x,last.y,last.z)>64) poses.clear();
      }
      if (tick%3==0 && hypot(p.getX()-p.lastX,p.getZ()-p.lastZ)>.045) {
         float gait=(float)cos(p.limbAnimator.getAnimationProgress(1F)*.6662)*p.limbAnimator.getAmplitude(1F);
         poses.addLast(new Pose(p.getX(),p.getY(),p.getZ(),tick,(float)-toRadians(p.bodyYaw),
            gait,(float)toRadians(p.getPitch()),p.isInSneakingPose()));
      }
      while (poses.size()>count) poses.removeFirst();
   }

   static void ascend(double x,double y,double z) {
      if (kills.size()>=4) kills.removeFirst();
      kills.addLast(new Burst(x,y,z,tick));
   }

   static void render(ClientPlayerEntity p,Vec3d cam,double x,double y,double z,float pt,boolean third) {
      if (p!=player || world==null) return;
      double t=(tick+pt)*.05;
      if (Config.get("butterflies")) butterflies(x,y,z,t,third);
      if (Config.get("magicrunes")) runes(x,y,z,t);
      if (Config.get("swordslash") && p.getMainHandStack().isIn(ItemTags.SWORDS)) slash(p,x,y,z,pt,third);
      for (Burst b:jumps) galaxy(b.x-cam.x,b.y-cam.y,b.z-cam.z,(tick-b.born+pt)/22.0);
      for (Burst b:kills) crystals(b.x-cam.x,b.y-cam.y,b.z-cam.z,(tick-b.born+pt)/30.0);
      if (third && !poses.isEmpty()) {
         double life=3*(Config.setting("soultrail","count")+1);
         for (Pose pose:poses) echo(pose,cam,(tick-pose.born+pt)/life);
      }
   }

   static void landing(double x,double y,double z,double age,double power) {
      float a=(float)(1-age);
      double e=1-a*a;
      double r=.3+e*2.4*power;
      int c=Gfx.color("shockwave",age);
      Gfx.ring(x,y,z,r,.3*a+.05,c,a);
      Gfx.ring(x,y,z,.2+e*1.5*power,.06,-1,a*.8F);
      if (Config.setting("shockwave","style")==1) return;
      for (int i=0;i<16;i++) {
         double angle=i*TURN/16;
         double reach=r*(.68+Gfx.rnd(i,8)*.32);
         double dx=cos(angle), dz=sin(angle);
         double bx=x+dx*reach*.69+dz*.09, bz=z+dz*reach*.69-dx*.09;
         Gfx.flat(x+dx*reach*.3,z+dz*reach*.3,bx,bz,y+.006,.046,c,a);
         Gfx.flat(bx,bz,x+dx*reach,z+dz*reach,y+.006,.024,c,a);
         double h=.46*sin(PI*age)*power*Gfx.rnd(i,2);
         Gfx.line(x+dx*r,y+h,z+dz*r,x+dx*(r+.075),y+h+.16*a,z+dz*(r+.075),.048*a,0,c,a,a);
      }
   }

   private static void galaxy(double x,double y,double z,double age) {
      float a=(float)min(1,(1-age)*2);
      double radius=Config.setting("jumpgalaxy","size")*.1*(1-pow(1-age,5));
      if (radius<.04) return;
      Gfx.ring(x,y,z,radius,.08,Gfx.color("jumpgalaxy",age),a);
      Gfx.glow(x,y+.03,z,.43*radius,0xCFB1FF,a*.65F);
      for (int arm=0;arm<3;arm++) {
         double lx=x,lz=z;
         for (int i=1;i<=32;i++) {
            double f=i/32.0, angle=age*5+arm*TURN/3-f*5.4;
            double xx=x+radius*f*cos(angle),zz=z+radius*f*sin(angle);
            int col=Gfx.color("jumpgalaxy",f);
            Gfx.flat(lx,lz,xx,zz,y+.01,.11*(1-f)+.012,col,a*.9F);
            if (i%4==0) Gfx.glow(xx,y+.02+age*f*.52,zz,.065,-1,a);
            lx=xx; lz=zz;
         }
      }
   }

   private static void crystals(double x,double y,double z,double age) {
      float a=(float)sin(age*PI);
      double r=.28+.74*sin(PI*sqrt(age));
      for (int i=0;i<12;i++) {
         double angle=i*TURN/12+age*4;
         double cx=x+r*cos(angle),cz=z+r*sin(angle);
         double cy=y-.75+age*(2.7+Gfx.rnd(i,7)*1.6);
         int c=Gfx.color("killfx",i/11.0);
         Gfx.line(cx,cy,cz,cx,cy+.38*a,cz,.135*a,0,c,a,a);
         Gfx.line(cx,cy,cz,cx,cy-.36*a,cz,.135*a,0,c,a,.1F);
         Gfx.glow(cx,cy,cz,.095,-1,a);
      }
      Gfx.ring(x,y-.53+age*2.9,z,r,.055,Gfx.color("killfx",age),a);
      Gfx.line(x,y-.75,z,x,y+3*age,z,.17*a,.04,-1,a*.72F,0);
   }

   private static void slash(ClientPlayerEntity p,double x,double y,double z,float pt,boolean third) {
      double swing=p.getHandSwingProgress(pt);
      if (swing<=.001 || swing>=1) return;
      double size=Config.setting("swordslash","size")*.01;
      double yaw=toRadians(p.getYaw(pt)),pitch=toRadians(p.getPitch(pt));
      double side=p.getMainArm()==Arm.RIGHT ? 1 : -1;
      double length=third ? 1.48 : .95;
      float fade=(float)sin(swing*PI);
      double lx=0,ly=0,lz=0;
      for(int i=0;i<=36;i++) {
         double f=i/36.0;
         double angle=(f-.5)*2.25+(swing-.5)*1.45;
         double u=cos(angle)*length, right=side*sin(angle)*size*length*.93;
         double up=right*side*.36+.16*cos(angle)-.28;
         double forward=u*cos(pitch)+up*sin(pitch);
         double xx=(third?x:0)-sin(yaw)*forward-cos(yaw)*right;
         double yy=(third?y+1.34:0)+up*cos(pitch)-u*sin(pitch);
         double zz=(third?z:0)+cos(yaw)*forward-sin(yaw)*right;
         if(i>0) {
            double w=.115*size*fade*sin((i-.5)*PI/36);
            Gfx.line(lx,ly,lz,xx,yy,zz,w,w,Gfx.color("swordslash",f),fade,fade);
            Gfx.line(lx,ly,lz,xx,yy,zz,w*.19,w*.19,-1,fade,fade);
         }
         lx=xx; ly=yy; lz=zz;
      }
   }

   // Segments between points on a 3 x 3 grid. Each pair is a separate stroke.
   private static final String[] GLYPHS={"174246","061238","170428","081726","061528","042648","172436","062834"};
   private static void runes(double x,double y,double z,double t) {
      double radius=Config.setting("magicrunes","size")*.1;
      double phase=t*Config.setting("magicrunes","speed")*.01;
      for(int i=0;i<GLYPHS.length;i++) {
         double theta=i*TURN/GLYPHS.length+phase;
         double dx=cos(theta),dz=sin(theta);
         double cx=x+dx*radius,cz=z+dz*radius,cy=y+.85+.19*sin(2*theta+t);
         int c=Gfx.color("magicrunes",.5+.5*cos(theta));
         String strokes=GLYPHS[i];
         for(int j=0;j<strokes.length();j+=2) {
            int a=strokes.charAt(j)-'0',b=strokes.charAt(j+1)-'0';
            double l=(a%3-1)*.11,r=(b%3-1)*.11;
            double h=cy+(1-a/3)*.17,k=cy+(1-b/3)*.17;
            Gfx.line(cx-dz*l,h,cz+dx*l,cx-dz*r,k,cz+dx*r,.036,.036,c,.94F,.94F);
         }
         Gfx.glow(cx,cy-.25,cz,.049,c,.83F);
      }
   }

   private static void butterflies(double x,double y,double z,double t,boolean third) {
      int count=Config.setting("butterflies","count");
      float size=Config.setting("butterflies","size")*.01F;
      for(int i=0;i<count;i++) {
         double angle=i*TURN/count+t*(.52+.35*Gfx.rnd(i,6));
         double r=(third?1.24:1.85)+.36*sin(t*1.6+i*3);
         float cx=(float)(x+r*cos(angle)),cz=(float)(z+r*sin(angle));
         float cy=(float)(y+1.15+.48*sin(t*1.9+i*4)+.12*sin(t*3.7+i));
         float flap=(float)(.57+.68*sin(t*(14+i%4)+i*2));
         Matrix4f body=new Matrix4f().translation(cx,cy,cz).rotateY((float)-angle)
            .rotateX((float)(.24*sin(t*1.8+i))).scale(size);
         int c=Gfx.color("butterflies",.5+.5*cos(i+t*.53));
         int highlight=Ui.lerp(c,-1,.53F);
         Vector3f head=point(body,0,0,.095F),tail=point(body,0,0,-.09F);
         Gfx.line(head.x,head.y,head.z,tail.x,tail.y,tail.z,.022,.012,0x31214C,1,1);
         for(int s=-1;s<=1;s+=2) {
            Matrix4f wing=new Matrix4f(body).scale(s,1,1).rotateZ(flap);
            Vector3f root=point(wing,.005F,0,0),mid=point(wing,.113F,0,.012F);
            Vector3f tip=point(wing,.19F,.01F,.145F);
            face(root,head,tip,mid,c,highlight,.95F);
            face(root,mid,point(wing,.135F,.018F,-.11F),tail,highlight,c,.88F);
            Vector3f spot=point(wing,.135F,.004F,.089F);
            Gfx.glow(spot.x,spot.y,spot.z,.035*size,-1,.95F);
            Gfx.line(head.x,head.y,head.z,tip.x,tip.y,tip.z,.01,.006,highlight,1,1);
         }
      }
   }

   private static Vector3f point(Matrix4f transform,float x,float y,float z) {
      return transform.transformPosition(new Vector3f(x,y,z));
   }

   private static void face(Vector3f a,Vector3f b,Vector3f c,Vector3f d,int from,int to,float alpha) {
      Gfx.quad(a.x,a.y,a.z,from,alpha, b.x,b.y,b.z,from,alpha,
         c.x,c.y,c.z,to,alpha, d.x,d.y,d.z,to,alpha);
   }

   private static void echo(Pose pose,Vec3d camera,double age) {
      float opacity=(float)(.34*sin(PI*age));
      if (opacity<.01F) return;
      int color=Gfx.color("soultrail",age);
      Matrix4f root=new Matrix4f().translation((float)(pose.x-camera.x),(float)(pose.y-camera.y+.13*age),
         (float)(pose.z-camera.z)).rotateY(pose.yaw).scale(.0625F);
      Matrix4f spine=new Matrix4f(root).translate(0,pose.crouch?10:12,0).rotateX(pose.crouch?.45F:0);
      block(spine,4,12,2,color,opacity);
      block(new Matrix4f(spine).translate(0,12,0).rotateX(pose.pitch),4,8,4,Ui.lerp(color,-1,.25F),opacity);
      for (int s=-1;s<=1;s+=2) {
         Matrix4f arm=new Matrix4f(spine).translate(s*6,12,0).rotateX(s*pose.gait);
         block(arm,2,-12,2,color,opacity);
         Matrix4f leg=new Matrix4f(root).translate(s*2,pose.crouch?10:12,0).rotateX(-s*pose.gait);
         block(leg,2,-12,2,color,opacity*.74F);
      }
   }

   private static void block(Matrix4f m,float w,float h,float d,int color,float alpha) {
      Vector3f a=point(m,-w,0,-d),b=point(m,w,0,-d),c=point(m,w,0,d),e=point(m,-w,0,d);
      Vector3f f=point(m,-w,h,-d),g=point(m,w,h,-d),j=point(m,w,h,d),k=point(m,-w,h,d);
      int top=Ui.lerp(color,-1,.31F);
      face(a,b,c,e,color,color,alpha);
      face(f,g,j,k,top,top,alpha);
      face(a,b,g,f,color,top,alpha);
      face(b,c,j,g,color,top,alpha);
      face(c,e,k,j,color,top,alpha);
      face(e,a,f,k,color,top,alpha);
   }
}
