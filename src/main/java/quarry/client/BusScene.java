package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import static java.lang.Math.*;

/** One bounded, camera-facing miniature set. No entity references or world writes. */
final class BusScene extends Finishers {
   private static final int STYLE=14;
   private static final double LENGTH=5.6;
   private static BusScene active;
   private final Object world;
   private final Vec3d origin;
   private final float yaw;
   private final boolean preview;
   private final int style;
   private final long born=System.nanoTime();


   private final Identifier texture;
   private VertexConsumer skin;
   private boolean slim;

   private BusScene(MinecraftClient mc,Vec3d pos,boolean preview,AbstractClientPlayerEntity player,int style){
      this.style=style;
      texture=player==null?null:player.getSkin().body().texturePath();
      slim=player!=null && player.getSkin().model().name().equals("SLIM");
      world=mc.world;origin=pos;this.preview=preview;
      Vec3d eye=mc.gameRenderer.getCamera().getCameraPos();
      yaw=(float)atan2(eye.x-pos.x,eye.z-pos.z);
   }
   static void spawn(MinecraftClient mc,net.minecraft.entity.LivingEntity target){
      Vec3d pos=new Vec3d(target.getX(),target.getY(),target.getZ());
      int mode=Config.setting("killfx","style");
      if(mode==13 || mode>=STYLE && mode<=34)active=new BusScene(mc,pos,false,target instanceof AbstractClientPlayerEntity p?p:null,mode);
   }
   static void preview(MinecraftClient mc){preview(mc,STYLE);}
   static void preview(MinecraftClient mc,int mode){
      if(mc.world==null || mc.player==null)return;
      double a=toRadians(mc.player.getYaw());
      active=new BusScene(mc,new Vec3d(mc.player.getX()-sin(a)*5,mc.player.getY(),mc.player.getZ()+cos(a)*5),true,mc.player,mode);
      Finale.spawn(mc,active.origin,1.8f,mode,true);
   }
   static void tick(MinecraftClient mc){
      if(active!=null && (mc.world!=active.world || mc.player==null || active.age()>=(active.style==STYLE?LENGTH:4) ||
         !active.preview && (!Config.get("killfx") || Config.setting("killfx","style")!=active.style)))active=null;
   }
   private double age(){return (System.nanoTime()-born)*1e-9;}
   static void draw(Vec3d cam,Matrix4f base,VertexConsumerProvider buffers){
      BusScene s=active;
      if(s==null || s.world!=MinecraftClient.getInstance().world || cam.squaredDistanceTo(s.origin)>64*64)return;
      Vec3d p=s.origin.subtract(cam);
      s.pose.set(base).translate((float)p.x,(float)p.y,(float)p.z).rotateY(s.yaw);
      Matrix4f previous=Gfx.swapMatrix(s.pose);
      try{if(s.style==STYLE)s.frame(s.age(),buffers);else s.finale(s.age(),buffers);}finally{s.skin=null;Gfx.swapMatrix(previous);}
   }
   private void finale(double t,VertexConsumerProvider buffers){
      double u=t/4;
      alpha=(float)(ease(t,0,.3)*(1-ease(t,3.33,4)));
      int tint=Gfx.color("killfx",u),white=0xfff4ed;
      double up=0,turn=0,tilt=0,scale=1,side=0;
      switch(style){
         case 31 -> {
            double dive=ease(t,1.12,2.88),rise=ease(t,0,1.04)*(1-ease(t,2.2,3.52));
            up=-1.9*dive;tilt=.55*dive;scale=1-dive;
            Gfx.ring(0,.034,0,1.3*rise,.07,tint,alpha);
            for(int i=0;i<7;i++){
               at(0,0,0);pose.rotateY((float)(i*TAU/7+.37*t));
               for(int j=0;j<15;j++){
                  double f=j/14.,r=1.27-f*f*(.98+.21*sin(t*4+i))+.19*sin(6*f+i+t*3);
                  double w=.28-.22*f;
                  box(r,f*rise*(1.9+.35*sin(i)),0,w,.18,w,Ui.lerp(0x261435,tint,(float)f));
                  if(j%2==1)box(r-w*.48,f*rise*(1.9+.35*sin(i)),0,.05,.07,.07,0xff95cb);
               }
               back();
            }
         }
         case 32 -> {
            double slow=ease(t,0,3.24);turn=slow*8;tilt=-1.55*slow;up=.74*sin(PI*slow);scale=1-ease(t,2.6,3.45);
            for(int i=0;i<3;i++)Gfx.ring(0,.08+i*.12,0,(i+1)*slow,.018,tint,alpha*(float)(1-slow));
         }
         case 33 -> {scale=sword(t,tint);for(int i=0;i<5;i++)Gfx.ring(0,3+.2*i,0,.65+i*.16,.024,0xffce78,alpha);}
         case 34 -> {
            scale=glass(t,tint);turn=3*(1-scale);
            for(int i=0;i<9;i++){
               at(0,0,0);pose.rotateY((float)(i*TAU/9+t));
               double q=ease(t,1.12,2.9);
               box(.94+2*q,1+.2*sin(t*3+i)+q*sin(i)*2,0,.045,1.47*(1-q),.42,Ui.lerp(tint,0x9ceaff,i/9F));
               back();
            }
         }
         case 21 -> scale=sword(t,tint);
         case 22 -> scale=glass(t,tint);
         case 23 -> {scale=chess(t,tint);tilt=-1.55*ease(t,1.6,2.13);}
         case 24 -> {scale=slots(t,tint);up=1.37*(1-scale);}
         case 25 -> scale=blast(t,tint);
         case 26 -> {scale=express(t,tint);side=1.3*(1-scale);}
         case 27 -> {scale=butterflies(t,tint);up=1.21*(1-scale);turn=t*2;}
         case 28 -> {scale=sand(t,tint);up=-.38*(1-scale);}
         case 29 -> {scale=coffin(t,tint);up=1.5*(1-scale);tilt=1.57*(1-scale);}
         case 30 -> {scale=quarry(t,tint);turn=8*(1-scale);up=1-scale;}
         case 13 -> {
            double pull=ease(t,.65,2.42);
            up=.95*pull;turn=9*pull;tilt=-1.2*pull;scale=1-pull;
         }
         case 15 -> {
            double dy=3.55+5*(1-ease(t,0,.86))+8*ease(t,2.75,4);
            up=2.72*ease(t,1,2.7);
            scale=1-.999*ease(t,1.95,2.75);turn=t*6;
            at(0,dy,0);
            pose.rotateY((float)t*2);
            for(int i=0;i<24;i++){
               pose.rotateY((float)(TAU/24));
               box(0,0,1.19,.36,.22,.56,0x42455c);
               box(0,-.02,1.48,.19,.09,.06,i%3==0?white:tint);
               box(0,.18,.7,.23,.23,.65,0x737f9f);
               box(0,.42,.44,.16,.38,.32,0x8bede7);
               float a=alpha*(float)(.21*ease(t,.6,1)*(1-ease(t,2.54,2.9)));
               Gfx.quad(-.054,-.14,.38,tint,a,.054,-.14,.38,tint,a,.20,-dy,1.39,tint,a*.24F,-.20,-dy,1.39,tint,a*.24F);
            }
            box(0,.14,0,.92,.92,.92,0xb6fffa);
            back();
         }
         case 16 -> {
            double drop=ease(t,.36,1.32);
            double bounce=max(0,t-1.32);
            double y=7*(1-drop)+.42*abs(sin(bounce*10))*exp(-bounce*3);
            scale=1-.999*ease(t,1.01,1.34);
            at(0,y,0);pose.rotateZ((float)((1-drop)*.21));
            box(0,.98,0,2.64,1.64,.92,0x231929);
            box(0,1.83,0,2.74,.13,1,0x463050);
            box(0,.86,.58,2.65,.21,.62,0x150f21);
            box(0,1.3,.47,2.6,.045,.05,0xeac15d);
            for(int j=0;j<21;j++){
               double x=(j-10)*.12;
               box(x,1,.68,.113,.07,.44,white);
               if(j<20 && j%7!=2 && j%7!=6)box(x+.06,1.06,.61,.059,.06,.26,0x17101c);
            }
            for(int s=-1;s<=1;s+=2)box(s*1.18,.48,.63,.15,.95,.18,0x3a283e);
            back();
            if(bounce>0)for(int i=0;i<9;i++){
               at(sin(i*3.7)*bounce*1.54,1.41+bounce*(.9+i*.13),.79);
               pose.rotateZ((float)sin(t*3+i)*.45F);
               box(0,0,0,.16,.115,.1,tint);box(.07,.14,0,.03,.3,.04,white);box(.13,.27,0,.13,.04,.03,white);
               back();
            }
         }
         case 17 -> {
            double travel=t*6.7-10;
            side=max(0,travel+.2);tilt=-ease(t,1.43,1.94)*2;scale=1-.999*ease(t,1.52,2.18);
            for(int j=-1;j<=1;j+=2)box(0,.04,.56*j,22,.08,.105,0x686675);
            for(int car=0;car<3;car++){
               at(travel-car*3.89-1.95,0,0);
               box(0,1.05,0,3.75,1.28,1.67,car==0?0x9f2844:0x233052);
               box(0,1.72,0,3.79,.15,1.72,0x12142a);
               box(0,.92,.85,3.73,.09,.05,tint);
               for(int j=0;j<4;j++){
                  box(j*.86-1.3,1.34,.85,.66,.43,.06,0xffd38e);
                  at(j*.88-1.32,.32,.76);pose.rotateZ((float)(-travel/.3));
                  for(int n=0;n<3;n++){box(0,0,0,.57,.33,.22,0x1c1a27);pose.rotateZ(1.0472F);}
                  box(0,0,.13,.23,.23,.05,0xa39681);back();
               }
               if(car==0){box(1.15,2,0,.42,.66,.42,0x1c1a27);box(1.91,1,0,.1,.43,.43,white);}
               back();
            }
         }
         case 18 -> {
            up=5*ease(t,.41,3.94);
            double spread=ease(t,0,.83);
            at(0,up,0);
            for(int j=-1;j<=1;j+=2){
               at(0,1.26,-.26);pose.scale(j,1,1);
               pose.rotateY((float)(.44+.42*sin(5*t)));
               for(int i=0;i<15;i++){
                  at(.19+i*.059,.032*i,0);
                  pose.rotateZ((float)(-.96+i*.119)* (float)spread);
                  double d=(.44+i*.045)*spread;
                  box(d*.5,0,0,d,.135,.1,Ui.lerp(white,tint,i/22F));
                  back();
               }
               back();
            }
            Gfx.ring(0,2.15,0,.41,.048,0xffdd7c,alpha);
            back();
         }
         case 19 -> {
            double thrust=pow(max(0,t-2.28),2)*5;
            up=thrust+.85*ease(t,0,.93);scale=1-.55*ease(t,.1,.88);
            box(0,.1,0,2.58,.2,2.3,0x394258);
            at(0,thrust,0);
            box(0,1.42,-.37,1.04,2.15,.46,white);
            for(int j=-1;j<=1;j+=2){
               box(j*.51,1.39,0,.29,2.2,.93,white);
               box(j*.72,.58,0,.27,.74,.66,0xe14156);
               box(j*.55,1.99,.48,.19,.15,.04,tint);
            }
            box(0,.65,0,1.14,.55,.93,0xec3852);
            for(int j=0;j<9;j++)box(0,2.52+j*.1,0,1.27-j*.135,.11,1-j*.10,0xef4352);
            for(int j=0;j<3;j++)box((j-1)*.29,2.29,.5,.20,.1,.08,t<.76*(j+1)?0xffe15d:0x303044);
            if(t>2.28)for(int j=0;j<12;j++)box(0,.39-j*.134,0,.77-j*.05,.16,.51,j<5?white:0xff861a);
            back();
         }
         case 20 -> {
            double collapse=ease(t,1.26,2.19),blast=ease(t,2.19,3.96);
            up=collapse;turn=t*t*2;scale=1-.999*collapse;
            at(0,1.28,0);
            for(int i=0;i<6;i++){
               at(0,0,0);pose.rotateY((float)(t+i*PI/3));pose.rotateX((float)(i*.49+t*.51));
               Gfx.ring(0,0,0,(1.65-i*.16)*(1-collapse)+.08+blast*(2+i*.38),.033,i%2==0?tint:white,alpha);
               back();
            }
            for(int i=0;i<72;i++){
               double r=(1-collapse)*2+blast*(1.2+i%9*.4);
               at(cos(i*2.4+t)*r,sin(i*9.4+t)*r,sin(i*2.4+t)*r);
               pose.rotateZ((float)t+i);
               box(0,0,0,.07,.07+.23*blast,.07,i%3==0?white:tint);
               back();
            }
            back();
         }
      }
      if(scale<.01)return;
      alpha*=(float)ease(t,.35,.72);
      at(side,up,0);pose.rotateY((float)turn);pose.rotateZ((float)tilt);pose.scale((float)scale);
      if(texture!=null){skin=buffers.getBuffer(RenderLayers.entityTranslucent(texture));passenger(0,0,t);}
      else person(false,0,0,1);
      back();
   }
   private void frame(double t,VertexConsumerProvider buffers){
      if(t>=LENGTH)return;
      double park=1-pow(1-min(1,t/1.15),2),depart=pow(max(0,(t-4.35)/(LENGTH-4.35)),2);
      double door=ease(t,.99,1.49)-ease(t,3.98,4.38);
      alpha=(float)(ease(t,0,.24)*(1-ease(t,5.2,LENGTH)));
      double travel=-9*(1-park)+10*depart;
      at(travel,0,-2.95);
      light(t,door);
      double brake=max(0,t-.86);
      pose.rotateZ((float)(-.032*sin(brake*17)*exp(-brake*5)+.018*depart));
      van(t,door,travel);
      back();
      double walkOut=ease(t,1.36,2.38),lift=ease(t,2.4,2.94),load=ease(t,2.95,4.06);
      double walk=sin(PI*walkOut)+sin(PI*load);
      double bob=.047*abs(sin(t*12))*walk;
      double crouch=ease(t,2.12,2.43)-ease(t,2.46,2.92);
      double step=ease(load,.5,.91);
      if(t>1.36 && t<4.06){
         alpha=(float)(ease(t,1.36,1.61)*(1-ease(t,3.78,4.06)));
         double spread=.36+.30*walkOut-.31*load;
         for(int sign:new int[]{-1,1}){
            at(sign*spread,bob+.40*step-.155*crouch,-2.93*(1-walkOut+load));
            pose.rotateY((float)(-sign*ease(t,2.02,2.43)*PI/2));
            pose.rotateX((float)(.18*crouch));
            pose.rotateX((float)(.26*step));
            person(true,sin(t*12+sign)*walk,ease(t,2.14,2.55),sign);
            back();
         }
      }
      if(t<4.04){
         alpha=(float)(ease(t,.56,.92)*(1-ease(load,.88,1)));
         at(0,.90+.25*lift+.25*step+bob,-2.95*load+.10*lift);
         pose.rotateZ((float)(lift*(1.45+.035*sin(t*13))-.40*step));
         pose.translate(0,-.9F,0);
         if(texture!=null){
            skin=buffers.getBuffer(RenderLayers.entityTranslucent(texture));
            passenger(lift,step,t);
         }else person(false,sin(t*14)*lift*.5,0,1);
         back();
      }
   }
   private void light(double t,double door){
      for(int sign=-1;sign<=1;sign+=2){
         double z=sign*.68;
         float a=.38F*alpha;
         Gfx.quad(2.4,.025,z-.15,0xffecae,a,2.4,.025,z+.15,0xffecae,a,
            6,.025,z+.92,0xffecae,0,6,.025,z-.92,0xffecae,0);
         int color=sign>0?0x598dff:0xff4152;
         float pulse=(float)(.17+.13*sin(t*13)*sign)*alpha;
         Gfx.quad(.1,.028,sign,color,pulse,2.3,.028,sign,color,pulse,
            3,.028,sign*2.8,color,0,-.7,.028,sign*2.8,color,0);
      }
      float a=(float)(.45*alpha*door);
      Gfx.quad(-.8,.03,1,0xffdea1,a,.8,.03,1,0xffdea1,a,1.36,.03,2.6,0xffdea1,0,-1.36,.03,2.6,0xffdea1,0);
   }
   private void passenger(double lift,double step,double t){
      at(0,1.35,0);
      pose.rotateZ((float)(.21*lift));pose.rotateY((float)(.19*sin(t*4)));
      part(0,.25F,8,8,8,0,0,0,32,0);
      back();
      part(0,.975F,8,12,4,16,16,16,32,0);
      for(int i=-1;i<=1;i+=2){
         boolean left=i>0;
         at(i*.125,.6,0);
         pose.rotateX((float)(-.36*lift-.88*step+.13*i*sin(t*9)*lift));
         part(0,-.1875F,4,6,4,left?16:0,left?48:16,0,left?48:32,0);
         pose.translate(0,-.375F,0);pose.rotateX((float)(lift*.65+step*.59));
         part(0,-.1875F,4,6,4,left?16:0,left?48:16,0,left?48:32,6);
         back();
         int w=slim?3:4;
         at(i*(.25+w/32.),1.34,0);
         pose.rotateZ((float)(i*.11-lift*.66));pose.rotateX((float)(-.28*lift));
         part(0,-.1875F,w,6,4,left?32:40,left?48:16,left?48:40,left?48:32,0);
         pose.translate(0,-.375F,0);pose.rotateX((float)(-.85*lift));
         part(0,-.1875F,w,6,4,left?32:40,left?48:16,left?48:40,left?48:32,6);
         back();
      }
   }
   private void part(float x,float y,int w,int h,int d,int u,int v,int ou,int ov,int offset){
      at(x,y,0);
      for(int layer=0;layer<2;layer++){
         float pad=layer*(h==8?.027F:.014F);
         int a=layer==0?u:ou,b=layer==0?v:ov;
         float rx=w/32F+pad,ry=h/32F+pad,rz=d/32F+pad;
         for(int side=0;side<4;side++){
            int width=side%2==0?w:d;
            float r=side%2==0?rx:rz,z=side%2==0?rz:rx;
            int s=a+switch(side){case 0->d;case 1->d+w;case 2->2*d+w;default->0;};
            at(0,0,0);pose.rotateY((float)(side*PI/2));
            face(r,ry,z,s,b+d+offset,width,h);back();
         }
         {at(0,0,0);pose.rotateX((float)(-PI/2));face(rx,rz,ry,a+d,b,w,d);back();}
         {at(0,0,0);pose.rotateX((float)(PI/2));face(rx,rz,ry,a+d+w,b,w,d);back();}
      }
      back();
   }
   private void face(float x,float y,float z,int u,int v,int w,int h){
      vertex(-x,y,z,u,v);vertex(-x,-y,z,u,v+h);vertex(x,-y,z,u+w,v+h);vertex(x,y,z,u+w,v);
   }
   private void vertex(float x,float y,float z,int u,int v){
      skin.vertex(pose,x,y,z).color(255,255,255,round(alpha*255))
         .texture(u/64F,v/64F).overlay(OverlayTexture.DEFAULT_UV).light(0xf000f0).normal(0,1,0);
   }
   private void person(boolean uniform,double step,double hold,int sign){
      int jacket=uniform?0x536348:Config.accent(),pants=uniform?0x354631:0x393657;
      int skin=0xe4aa7a;
      box(0,.99,0,.49,.65,.29,jacket);
      box(0,.73,0,.51,.09,.31,0x232832);
      box(0,1.55,0,.45,.46,.45,skin);
      box(0,1.75,0,.47,.16,.47,uniform?0x4a573a:0x4a3028);
      if(uniform){
         box(0,1.68,.22,.5,.05,.19,0x303d27);
         box(0,1.07,.15,.39,.39,.09,0x303b2d);
         box(0,1.15,.205,.22,.055,.02,0xd3ca93);
         box(0,1.45,.217,.46,.19,.04,0x242832);
      }
      for(int i=-1;i<=1;i+=2){
         box(.11*i,1.58,.229,.065,.05,.02,0x211e24);
         at(i*.13,.69,0);pose.rotateX((float)(i*step*.74));
         box(0,-.29,0,.216,.58,.23,pants);
         box(0,-.6,.03,.23,.17,.31,0x1d222a);
         back();
         at(i*.338,1.28,0);
         pose.rotateX((float)(i*step*.59*(1-hold)-hold*1.29));
         pose.rotateZ((float)(hold*sign*.19));
         box(0,-.14,0,.18,.30,.24,jacket);
         pose.translate(0,-.28F,0);pose.rotateX((float)(-.65*hold));pose.translate(0,.28F,0);
         box(0,-.40,0,.17,.25,.22,jacket);
         box(0,-.57,0,.17,.16,.2,uniform?0x252930:skin);
         back();
      }
   }
   private void van(double t,double door,double travel){
      int paint=0xbfc3b0,trim=0x242832,glass=0x2b4057;
      box(0,2.205,.84,1.66,.055,.22,0xffe2a3);
      box(0,.74,-.46,1.53,.28,.68,0x474652);
      box(0,1.09,-.78,1.53,.54,.13,0x333442);
      for(int j=0;j<4;j++)box(2.44,.79+j*.088,0,.055,.047,.77,trim);
      for(int j=-1;j<=1;j+=2){
         box(1.78,1.56,j*1.09,.09,.06,.25,trim);
         box(1.75,1.65,j*1.22,.12,.26,.15,trim);
         box(-.28,2.39,j*.79,2.95,.08,.075,trim);
         box(1.39,.79,j*.996,1.17,.13,.035,0x58694c);
         box(-1.6,.79,j*.996,1.56,.13,.035,0x58694c);
      }
      box(0,.46,0,4.8,.23,2,trim);
      box(-.2,2.29,0,4.36,.16,2,paint);
      box(-.2,1.38,-.95,4.36,1.75,.11,trim);
      box(-1.605,1.38,0,1.55,1.76,1.96,paint);
      box(1.41,1.38,0,1.2,1.76,1.96,paint);
      box(2.19,.93,0,.48,.87,1.96,paint);
      box(2.025,1.79,0,.07,.81,1.85,glass);
      box(0,.58,0,1.75,.1,2.18,0x525960);
      for(int i=-1;i<=1;i+=2){
         box(1.4,1.8,i*.99,.97,.71,.06,glass);
         box(1.23,1.8,i*1.025,.05,.72,.02,trim);
         box(-1.62,1.78,i*.99,1.22,.65,.06,glass);
         box(1.11,1.28,i*.99,.24,.06,.06,trim);
         box(2.44,1.1,i*.68,.06,.22,.46,0xffefbc);
         box(-2.39,1,i*.88,.065,.41,.17,0xff3739);
         box(i*2.38,.54,0,.19,.19,2.05,trim);
         int lamp=i==1?0x3f95ff:0xff4545;
         box(1.27,2.445,i*.34,.32,.15,.65,sin(t*16)*i>0?lamp:0x33404b);
         for(int j=-1;j<=1;j+=2){
            at(j*1.56,.41,i*1.01);
            pose.rotateZ((float)(-travel/.41));
            for(int n=0;n<3;n++){
               box(0,0,0,.8,.47,.24,0x191d24);
               pose.rotateZ((float)(PI/3));
            }
            box(0,0,.13*i,.4,.4,.08,0x808b90);
            box(0,0,.18*i,.18,.18,.05,trim);
            back();
         }
      }
      at(-1.67*door,0,1.06);
      box(0,1.39,0,1.67,1.74,.1,paint);
      box(0,1.81,.055,1.4,.63,.03,glass);
      box(.64,1.34,.08,.19,.05,.054,trim);
      box(0,.78,.06,1.66,.12,.03,0x566b48);
      // Block lettering ТЦК on the sliding door.
      box(-.37,1.24,.065,.29,.056,.03,trim);
      box(-.37,1.11,.065,.055,.28,.03,trim);
      for(int i=-1;i<=1;i+=2)box(.11*i,1.11,.065,.055,.28,.03,trim);
      box(0,.98,.065,.27,.05,.03,trim);
      box(.14,.95,.065,.045,.1,.03,trim);
      box(.27,1.11,.065,.055,.31,.03,trim);
      for(int i=-1;i<=1;i+=2){
         at(.39,1.11+i*.07,.065);pose.rotateZ(i*.63F);box(0,0,0,.23,.055,.03,trim);back();
      }
      back();
   }
}
