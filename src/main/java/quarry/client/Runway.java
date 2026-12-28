package quarry.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import static java.lang.Math.*;

final class Runway {
   private static final Identifier CLOTH=Identifier.of("quarry_client","textures/gui/cosmetic/runway.png");
   private static final Identifier WHITE=Identifier.of("quarry_client","textures/gui/cosmetic/white.png");

   private static final int[] skyBand=new int[12],groundBand=new int[12];
   private static int stamp=-1;
   private static double bearing;
   private static Object source;
   private static void probe(PlayerEntity player){
      var mc=net.minecraft.client.MinecraftClient.getInstance();
      bearing=toRadians(player.bodyYaw-mc.gameRenderer.getCamera().getYaw());
      if(source==mc.world&&player.age-stamp>=0&&player.age-stamp<5)return;
      source=mc.world;stamp=player.age;
      var eye=player.getEyePos();
      for(int i=0;i<12;i++)for(int layer=0;layer<2;layer++){
         double a=i*PI/6;
         var target=eye.add(-sin(a)*8,layer==0?4:-5,cos(a)*8);
         var ray=mc.world.raycast(new net.minecraft.world.RaycastContext(eye,target,
            net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.ANY,player));
         int color=mc.world.isDay()?(mc.world.isRaining()?0x8794a5:0x91cdff):0x202451;
         if(ray.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK){
            var pos=ray.getBlockPos();
            int albedo=mc.world.getBlockState(pos).getMapColor(mc.world,pos).color;
            if(albedo!=0)color=Ui.lerp(0x050613,albedo,.21F+.79F*mc.world.getLightLevel(pos.offset(ray.getSide()))/15F);
         }
         (layer==0?skyBand:groundBand)[i]=color;
      }
   }
   private static int reflected(int[] band,double angle){
      double q=angle*6/PI;
      int i=Math.floorMod((int)floor(q),12);
      return Ui.lerp(band[i],band[(i+1)%12],(float)(q-floor(q)));
   }
   static void draw(MatrixStack stack,OrderedRenderCommandQueue q,PlayerEntityModel model,PlayerEntity player,
                    Outfit look,int light,float time,boolean chest,boolean liquid){
      if(look.wear()>=15)Yule.suit(stack,q,model,look,time,chest);
      else if(look.wear()>=5){
         int k=look.wear()-5;
         int tint=Ui.lerp(0xffffff,look.color(5,0xffffff),.51F);
         float width=chest?5.18F:4.39F,depth=chest?3.18F:2.42F;
         garment(stack,q,model.body,0,width,depth,-.14F,12.1F,k,false,tint,light);
         for(int side:new int[]{-1,1}){
            garment(stack,q,side==1?model.leftArm:model.rightArm,side,chest?3.16F:2.43F,depth,-2.2F,
               k==4?4.8F:k==6?6.7F:9.4F,k,true,tint,light);
         }
      }
      if(!liquid)return;
      if(Config.setting("auroraarmor","style")==7)probe(player);
      time*=Config.setting("auroraarmor","speed")*.01F;
      if(Config.setting("auroraarmor","head")==1 && !player.getEquippedStack(EquipmentSlot.HEAD).isEmpty())
         film(stack,q,model.head,0,5.07F,5.07F,-9.08F,.5F,time);
      if(chest && Config.setting("auroraarmor","chest")==1){
         film(stack,q,model.body,0,5.08F,3.08F,-.95F,12.86F,time);
         film(stack,q,model.leftArm,1,3.08F,3.08F,-3.05F,4.65F,time);
         film(stack,q,model.rightArm,-1,3.08F,3.08F,-3.05F,4.65F,time);
      }
      boolean pants=Config.setting("auroraarmor","legs")==1 && !player.getEquippedStack(EquipmentSlot.LEGS).isEmpty();
      boolean boots=Config.setting("auroraarmor","feet")==1 && !player.getEquippedStack(EquipmentSlot.FEET).isEmpty();
      for(ModelPart leg:new ModelPart[]{model.leftLeg,model.rightLeg}){
         if(pants)film(stack,q,leg,0,2.58F,2.58F,0,boots?6:10,time);
         if(boots)film(stack,q,leg,0,3.08F,3.08F,6,12.8F,time);
      }
   }

   private static void garment(MatrixStack s,OrderedRenderCommandQueue q,ModelPart part,float offset,float w,float d,
                               float y,float end,int k,boolean sleeve,int tint,int light){
      s.push();
      part.applyTransform(s);
      s.translate(offset/16F,0,0);
      q.submitCustom(s,RenderLayers.entityCutoutNoCull(CLOTH),(entry,v)->{
         Matrix4f m=entry.getPositionMatrix();
         for(int side=0;side<4;side++){
            int u=sleeve?64:side==0?0:side==2?32:80;
            int span=!sleeve && side%2==0?32:16;
            strip(m,v,side,w,d,y,end,tint,255,255,light,u,span,48*k);
         }
         float u=(sleeve?72:7)/96F,f=(k*48+3)/480F;
         point(m,v,-w,y,-d,u,f,tint,255,light);
         point(m,v,w,y,-d,u,f,tint,255,light);
         point(m,v,w,y,d,u,f,tint,255,light);
         point(m,v,-w,y,d,u,f,tint,255,light);
      });
      q.submitCustom(s,RenderLayers.entityCutoutNoCull(WHITE),(entry,v)->{
         Matrix4f m=entry.getPositionMatrix();
         int trim=Ui.lerp(tint,k==3?0xecffff:k%3==0?0xffca78:0x7166bc,.65F);
         int seam=Ui.lerp(tint,0x17162e,.78F);
         if(sleeve){
            HatLayer.box(m,v,-w-.14F,end-.95F,-d-.14F,w+.14F,end+.05F,d+.14F,seam,light);
            HatLayer.box(m,v,-w-.21F,end-.48F,-d-.21F,w+.21F,end-.15F,d+.21F,trim,light);
            if(k==4 || k==9)for(int j=0;j<3;j++){
               float r=.61F-.16F*j,top=y+1.16F*j;
               HatLayer.box(m,v,-w-r,top,-d-r,w+r,top+1.03F,d+r,j==1?trim:seam,light);
            }
         }else{
            float belt=k==0?6.3F:k==6?8F:9.45F;
            HatLayer.box(m,v,-w-.15F,belt,-d-.16F,w+.15F,belt+1.18F,d+.16F,seam,light);
            HatLayer.box(m,v,-.81F,belt-.13F,-d-.45F,.81F,belt+1.29F,-d-.13F,trim,light);
            HatLayer.box(m,v,-.45F,belt+.19F,-d-.52F,.45F,belt+.97F,-d-.44F,seam,light);
            for(int sign:new int[]{-1,1}){
               Matrix4f lapel=new Matrix4f(m).translate(sign*2.13F/16F,0,0).rotateZ(sign*.5F);
               HatLayer.box(lapel,v,-.55F,-.14F,-d-.39F,.55F,3.95F,-d+.02F,trim,light);
               if(k==3 || k==8 || k==9){
                  float x=sign*(w-1.23F);
                  HatLayer.box(m,v,x-.93F,belt+.3F,-d-.87F,x+.93F,belt+2.36F,-d,seam,light);
                  HatLayer.box(m,v,x-1,belt+.16F,-d-.96F,x+1,belt+.72F,-d-.86F,trim,light);
               }
            }
         }
      });
      s.pop();
   }

   private static void film(MatrixStack s,OrderedRenderCommandQueue q,ModelPart part,int offset,float w,float d,float top,float bottom,float t){
      s.push();
      part.applyTransform(s);
      s.translate(offset/16F,0,0);
      int a=Gfx.color("auroraarmor",0),b=Config.setting("auroraarmor","color")==0?Config.uiAccent2():Ui.lerp(a,-1,.55F);
      int mode=Config.setting("auroraarmor","style");
      int detail=Math.max(4,Math.min(14,Config.setting("auroraarmor","detail")));
      boolean custom=Config.setting("auroraarmor","color")!=0;
      float opacity=Config.setting("auroraarmor","alpha")*.01F;
      float strength=Config.setting("auroraarmor","strength")*.01F;
      q.submitCustom(s,RenderLayers.entityTranslucent(WHITE),(entry,v)->{
         Matrix4f m=entry.getPositionMatrix();
         for(int side=0;side<4;side++){
            if(top < -8 && side==0){
               int cap=mode==7?reflected(skyBand,bearing):Ui.lerp(a,b,(float)(.5+.5*sin(t*2)));
               int opacityByte=round(255*opacity);
               point(m,v,-w,top,-d,0,0,cap,opacityByte,BodyCosmetics.FULL);
               point(m,v,w,top,-d,0,0,cap,opacityByte,BodyCosmetics.FULL);
               point(m,v,w,top,d,0,0,cap,opacityByte,BodyCosmetics.FULL);
               point(m,v,-w,top,d,0,0,cap,opacityByte,BodyCosmetics.FULL);
            }
            double angle=bearing*2+side*PI/2+toRadians(net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getYaw());
            int upper=mode==7?reflected(skyBand,angle):a,lower=mode==7?reflected(groundBand,angle):b;
            int previous=round(255*opacity),previousColor=a;
            for(int j=0;j<=detail;j++){
               double phase=t*3.1+j*.52+sin(t*2+side*1.57)+offset;
               double ripple=.5+.5*sin(phase);
               double shine=switch(mode){
                  case 1 -> .45+.22*sin(t*2)+.28*pow(abs(2.0*j/detail-1),4);
                  case 2 -> .75+.19*sin(phase*.63);
                  case 3 -> abs(sin(floor(j/3.)*1.7+side+t));
                  case 4 -> pow(ripple,4);
                  case 5 -> pow(1-ripple,7);
                  case 7 -> .53+.46*pow(.5+.5*cos(bearing*2+side*1.57+5.*j/detail),7);
                  case 6 -> .08+.92*pow(.5+.5*cos(2*PI*j/detail-t*3.5+offset),9);
                  default -> .13+.76*pow(ripple,5);
               };
               // Preserve body coverage even at a trough in the animated highlight.
               int alpha=round(255*opacity*(float)(.25+.75*shine));

               {
                  int col=Ui.lerp(Ui.lerp(a,b,(float)ripple),-1,(float)(.74*pow(ripple,8)));
                  col=switch(mode){
                     case 2 -> Ui.lerp(0x130738,Ui.lerp(0x435bfb,0xe658fa,(float)ripple),(float)pow(ripple,2));
                     case 3 -> Ui.lerp(a,0xd9ffff,(float)shine);
                     case 4 -> Ui.lerp(0xe52501,0xffee70,(float)shine);
                     case 5 -> Ui.lerp(0x080416,0xc391ff,(float)shine);
                     case 6 -> Ui.lerp(a,0x75ffff,(float)shine);
                     case 7 -> Ui.lerp(Ui.lerp(upper,lower,(float)max(0,min(1,((double)j/detail-.4)*6))),0xfaffff,(float)pow(shine,7));
                     default -> col;
                  };
                  float highlight=(float)min(1,shine*strength);
                  if(mode==1)col=Ui.lerp(a,-1,highlight*.76F);
                  else if(mode==6)col=Ui.lerp(0x091631,col,.26F+.74F*highlight);
                  else col=Ui.lerp(Ui.lerp(0x080715,col,.69F),col,highlight);
                  if(mode==0)col=Ui.lerp(col,-1,highlight*highlight*.43F);
                  if(mode>=2 && mode<=5 && custom)col=Ui.lerp(col,a,.42F);
                  if(j>0)gradient(m,v,side,w,d,top+(bottom-top)*(j-1)/detail,top+(bottom-top)*j/detail,previousColor,col,previous,alpha,BodyCosmetics.FULL,0,16,0);
                  previousColor=col;
               }
               if(mode==2 && j%3==1){
                  float px=(float)((Gfx.rnd(j,side)*1.8-.9)*w),py=top+(bottom-top)*(j+.4F)/(detail+1);

                  Matrix4f star=new Matrix4f(m).rotateY((float)(side*PI/2));
                  float radius=.045F+.075F*(float)(.5+.5*sin(phase*2));
                  float depth=-(side%2==0?d:w)-.025F;
                  float dx=side%2==0?px:px*d/w;
                  int lum=(int)(255*opacity);
                  point(star,v,dx-radius,py,depth,0,0,-1,lum,BodyCosmetics.FULL);
                  point(star,v,dx,py-radius*1.7F,depth,0,0,-1,lum,BodyCosmetics.FULL);
                  point(star,v,dx+radius,py,depth,0,0,-1,lum,BodyCosmetics.FULL);
                  point(star,v,dx,py+radius*1.7F,depth,0,0,-1,lum,BodyCosmetics.FULL);
               }
               previous=alpha;
            }
         }
      });
      s.pop();
   }

   private static void strip(Matrix4f m,VertexConsumer v,int side,float w,float d,float y,float end,int color,int a,int b,int light,int u,int span,int row){
      gradient(m,v,side,w,d,y,end,color,color,a,b,light,u,span,row);
   }
   private static void gradient(Matrix4f m,VertexConsumer v,int side,float w,float d,float y,float end,int color,int lower,int a,int b,int light,int u,int span,int row){
      float x0=side==0||side==3?-w:w,x1=side==0||side==1?w:-w;
      float z0=side<2?-d:d,z1=side==1||side==2?d:-d;
      float lo=(u+.5F)/96,hi=(u+span-.5F)/96,top=(row+.5F)/480,bottom=(row+47.5F)/480;
      point(m,v,x0,y,z0,lo,top,color,a,light);point(m,v,x1,y,z1,hi,top,color,a,light);
      point(m,v,x1,end,z1,hi,bottom,lower,b,light);point(m,v,x0,end,z0,lo,bottom,lower,b,light);
   }
   private static void point(Matrix4f m,VertexConsumer v,float x,float y,float z,float u,float f,int c,int a,int light){
      v.vertex(m,x/16,y/16,z/16).color(c>>16&255,c>>8&255,c&255,a).texture(u,f)
         .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0,1,0);
   }
}
