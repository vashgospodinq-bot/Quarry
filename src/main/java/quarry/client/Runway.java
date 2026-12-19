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

   static void draw(MatrixStack stack,OrderedRenderCommandQueue q,PlayerEntityModel model,PlayerEntity player,
                    Outfit look,int light,float time,boolean chest,boolean liquid){
      if(look.wear()>=5){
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
      if(!player.getEquippedStack(EquipmentSlot.HEAD).isEmpty())
         film(stack,q,model.head,0,5.07F,5.07F,-9.08F,.5F,time);
      if(chest){
         film(stack,q,model.body,0,5.08F,3.08F,-.95F,12.86F,time);
         film(stack,q,model.leftArm,1,3.08F,3.08F,-3.05F,4.65F,time);
         film(stack,q,model.rightArm,-1,3.08F,3.08F,-3.05F,4.65F,time);
      }
      boolean pants=!player.getEquippedStack(EquipmentSlot.LEGS).isEmpty();
      boolean boots=!player.getEquippedStack(EquipmentSlot.FEET).isEmpty();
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
      s.pop();
   }

   private static void film(MatrixStack s,OrderedRenderCommandQueue q,ModelPart part,int offset,float w,float d,float top,float bottom,float t){
      s.push();
      part.applyTransform(s);
      s.translate(offset/16F,0,0);
      int a=Config.uiAccent(),b=Config.uiAccent2();
      q.submitCustom(s,RenderLayers.entityTranslucent(WHITE),(entry,v)->{
         Matrix4f m=entry.getPositionMatrix();
         for(int side=0;side<4;side++){
            int previous=0;
            for(int j=0;j<=14;j++){
               double phase=t*3.1+j*.52+sin(t*2+side*1.57)+offset;
               double ripple=.5+.5*sin(phase);
               int alpha=26+(int)(154*pow(ripple,5));
               if(j>0){
                  int col=Ui.lerp(Ui.lerp(a,b,(float)ripple),-1,(float)(.74*pow(ripple,8)));
                  strip(m,v,side,w,d,top+(bottom-top)*(j-1)/14,top+(bottom-top)*j/14,col,previous,alpha,BodyCosmetics.FULL,0,16,0);
               }
               previous=alpha;
            }
         }
      });
      s.pop();
   }

   private static void strip(Matrix4f m,VertexConsumer v,int side,float w,float d,float y,float end,int color,int a,int b,int light,int u,int span,int row){
      float x0=side==0||side==3?-w:w,x1=side==0||side==1?w:-w;
      float z0=side<2?-d:d,z1=side==1||side==2?d:-d;
      float lo=(u+.5F)/96,hi=(u+span-.5F)/96,top=(row+.5F)/480,bottom=(row+47.5F)/480;
      point(m,v,x0,y,z0,lo,top,color,a,light);point(m,v,x1,y,z1,hi,top,color,a,light);
      point(m,v,x1,end,z1,hi,bottom,color,b,light);point(m,v,x0,end,z0,lo,bottom,color,b,light);
   }
   private static void point(Matrix4f m,VertexConsumer v,float x,float y,float z,float u,float f,int c,int a,int light){
      v.vertex(m,x/16,y/16,z/16).color(c>>16&255,c>>8&255,c&255,a).texture(u,f)
         .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0,1,0);
   }
}
