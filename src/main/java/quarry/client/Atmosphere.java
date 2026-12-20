package quarry.client;

import static java.lang.Math.*;
import static quarry.client.Gfx.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;

final class Atmosphere {
   private static Object owner;
   private static Vec3d landing;
   private static long born;
   private static boolean grounded;
   static int light;
   private static int light(ItemStack s){
      if(s.isOf(Items.SOUL_TORCH)||s.isOf(Items.SOUL_LANTERN))return 0x49dcff;
      if(s.isOf(Items.REDSTONE_TORCH))return 0xff3530;
      if(s.isOf(Items.TORCH)||s.isOf(Items.LANTERN)||s.isOf(Items.LAVA_BUCKET)||s.isOf(Items.GLOWSTONE))return 0xffab4b;
      return 0;
   }
   static void tick(MinecraftClient mc){
      var p=mc.player;
      light=0;
      if(p!=owner){owner=p;landing=null;grounded=true;}
      if(p==null)return;
      if(Config.get("torchlight")){
         light=light(p.getMainHandStack());
         if(light==0)light=light(p.getOffHandStack());
      }
      if(!grounded&&p.isOnGround()&&Config.get("landingfx")){
         landing=new Vec3d(p.getX(),p.getY()+.035,p.getZ());born=System.nanoTime();
      }
      grounded=p.isOnGround();
   }
   static void draw(Vec3d cam,double t){
      if(landing!=null&&Config.get("landingfx")){
         double age=(System.nanoTime()-born)*1e-9;
         Vec3d p=landing.subtract(cam);
         if(age>1)landing=null;
         else for(int i=0;i<3;i++){
            double u=age-i*.12;
            if(u>0)ring(p.x,p.y+i*.012,p.z,.1+sqrt(u)*1.53,.033*(1-u),Ui.lerp(Config.uiAccent(),-1,i*.23F),(float)(1-u));
         }
      }
      if(!Config.get("nebula"))return;
      int n=Config.budget(180);
      for(int i=0;i<n;i++){
         double b=TAU*i/n+t*.007,k=42+10*rnd(i,2),y=28+16*sin(b*2)+12*rnd(i,4);
         glow(k*cos(b),y,k*sin(b),6+rnd(i,6)*9,i%3==0?0x438eff:0xac49fb,.054F);
         glow(k*cos(b),y,k*sin(b),.13+rnd(i,7)*.16,-1,(float)(.7+.29*sin(t*1.7+i)));
      }
      double x=35*cos(t*.013),z=35*sin(t*.013);
      glow(x,29,z,11,0xff8ade,.44F);
      for(int j=0;j<60;j++){
         double a=j*TAU/60,b=(j+1)*TAU/60;
         line(x,29,z,x+rx*5*cos(a)+ux*5*sin(a),29+uy*5*sin(a),z+rz*5*cos(a)+uz*5*sin(a),.05,.65,Ui.lerp(0x241654,0xeb87fe,(float)(.5+.5*sin(a))),.94F,.98F);
         line(x+8*cos(a),29+2*cos(a),z+8*sin(a),x+8*cos(b),29+2*cos(b),z+8*sin(b),.24,.24,0xffacf1,.8F,.8F);
      }
   }
   static void step(int mode,double x,double y,double z,float a){
      double t=1-a;
      if(mode==2)ring(x,y,z,.17+.2*t,.015,Config.uiAccent(),a);
      for(int j=0;j<6;j++){
         double b=j*TAU/6+t*2,c=cos(b),s=sin(b);
         switch(mode){
            case 1 -> line(x,y,z,x+c*.18,y+.04,z+s*.18,.034,.002,0x8cf7ff,a,a);
            case 2 -> flat(x+c*.12,z+s*.12,x+c*.21,z+s*.21,y,.016,Config.uiAccent2(),a);
            case 3 -> glow(x+c*.08,y+.05+.35*t*rnd(j,12),z+s*.08,.12*a,j%2==0?0xff4321:0xffb528,a);
            case 4 -> line(x+c*.1,y+t*.21,z+s*.1,x+c*.19,y+t*.3,z+s*.19,.067,.016,0xff90c4,a,a);
         }
      }
   }
}
