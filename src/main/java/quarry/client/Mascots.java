package quarry.client;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import static quarry.client.HatLayer.box;

final class Mascots {
   static final String[] names={"None","Axie","Ember","Pulsar","Sprout","Honey","Patrick","Homer","SpongeBob","Plankton"};
   private static final int[] colors={0,0xff89bb,0xf57938,0x9a82ff,0x60d992,0xffbf32};
   private static final Identifier WHITE=Identifier.of("quarry_client","textures/gui/cosmetic/white.png");
   static void icon(DrawContext g,int id,int x,int y,int size){
      if(id>=6){
         g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,
            Identifier.of("quarry_client","textures/cast/icon"+id+".png"),x-size/2,y,0F,0F,size,size,128,128,128,128);
         return;
      }
      var m=g.getMatrices();m.pushMatrix();m.translate(x-size*.5F,y);m.scale(size/24F,size/24F);
      int c=0xff000000|colors[id],ink=0xff201d38;
      Ui.rrect(g,4,7,16,15,4,Ui.lerp(c,ink,.48F));
      Ui.rrect(g,4,6,16,14,4,c);
      for(int i:new int[]{0,1}){
         int a=5+i*9;
         switch(id){
            case 1->{for(int j=0;j<3;j++)Ui.rrect(g,1+i*18,6+j*4,4,3,1,0xffff4367);}
            case 2->{g.fill(a,2,a+5,8,c);g.fill(a+1,3,a+4,7,ink);}
            case 3->{Ui.rrect(g,a-2+i*4,9,4,7,2,ink);g.fill(11,2,13,7,ink);g.fill(10,1,14,4,0xff80faff);}
            case 4->Ui.rrect(g,a-1,3,7,8,3,c);
            case 5->{g.fill(a+1,3,a+3,7,ink);g.fill(a,2,a+4,4,ink);}
         }
         int eye=id==4?5:10;
         Ui.rrect(g,a+2,eye,3,4,1,ink);
         g.fill(a+2,eye,a+3,eye+1,-1);
      }
      Ui.rrect(g,10,15,4,2,1,ink);m.popMatrix();
   }
   static void draw(MatrixStack ps,OrderedRenderCommandQueue q,PlayerEntityModel model,Outfit look,float time,int light,boolean chest,boolean helm){
      int id=look.mascot();
      if(id>=6)return;
      int base=look.color(6,colors[id]),ink=0x231d36,cream=0xffefd9;
      int dark=Ui.lerp(base,ink,.48F);
      ModelPart[] parts={model.head,model.body,model.leftArm,model.rightArm,model.leftLeg,model.rightLeg};
      for(int i=0;i<parts.length;i++){
         int part=i;
         ps.push();parts[i].applyTransform(ps);
         if(i==0 && helm)ps.scale(1.13F,1.13F,1.13F);
         if(i==1 && chest)ps.scale(1.15F,1.04F,1.33F);
         q.submitCustom(ps,RenderLayers.entityCutoutNoCull(WHITE),(entry,v)->{
            Matrix4f m=entry.getPositionMatrix();
            if(part>=2){
               boolean arm=part<4;
               float off=arm?(part==2?1:-1):0,b=arm?10.3F:12.3F,w=arm&&chest?3.13F:2.49F;
               box(m,v,off-w,arm?-2.4F:-.1F,-w,off+w,b,w,arm?base:dark,light);
               box(m,v,off-w-.09F,b-2,-w-.17F,off+w+.09F,b+.08F,w+.08F,id==3?ink:cream,light);
            }else if(part==1){
               box(m,v,-4.66F,-.2F,-2.69F,4.66F,12.14F,2.69F,base,light);
               if(id==5)for(int k=0;k<3;k++)box(m,v,-4.72F,1+k*4,-2.75F,4.72F,3+k*4,2.75F,ink,light);
               else box(m,v,-3,2,-2.83F,3,10,0,id==3?ink:cream,light);
               if(id==3)for(int k=0;k<3;k++)box(m,v,-2,3+k*2,-3,2,4+k*2,-2.8F,k==1?0x86faff:base,BodyCosmetics.FULL);
               if(id==2 || id==1){
                  Matrix4f tail=new Matrix4f(m).translate(0,.58F,.15F).rotateY(.46F*(float)Math.sin(time*3)).rotateX(.6F);
                  box(tail,v,-1.52F,-1,0,1.52F,1.6F,7,base,light);
                  box(tail,v,-1.4F,-1,7,1.4F,1.5F,10,cream,light);
               }
               if(id==5)for(int s:new int[]{-1,1}){
                  Matrix4f wing=new Matrix4f(m).translate(0,.25F,.2F).rotateY(s*(.5F+.4F*(float)Math.sin(time*19))).rotateZ(s*.66F);
                  box(wing,v,-1.6F,-7,0,1.6F,1,.55F,0xcafaff,light);
               }
            }else{
               box(m,v,-5.4F,-9.4F,-5.3F,5.4F,.28F,5.3F,base,light);
               if(id==3)box(m,v,-4.9F,-7.8F,-5.65F,4.9F,-1.7F,-5.28F,ink,light);
               if(id==2)box(m,v,-2.5F,-3.8F,-6.3F,2.5F,-.4F,-5.2F,cream,light);
               box(m,v,-.9F,-3.1F,id==2?-6.5F:-5.58F,.9F,-2.48F,-5.28F,id==3?0x83efff:ink,light);
               for(int s:new int[]{-1,1}){
                  float x=s*3,eye=id==4?-9.94F:-6.34F;
                  if(id==4)box(m,v,x-1.8F,-11,-5.35F,x+1.8F,-8,0,base,light);
                  if(id==2){
                     box(m,v,x-1.6F,-12.6F,-3,x+1.6F,-9,1,base,light);
                     box(m,v,x-.82F,-11.9F,-3.1F,x+.82F,-9.5F,-3,ink,light);
                  }
                  if(id==1)for(int k=0;k<3;k++){
                     float y=-8+k*3+.32F*(float)Math.sin(time*5+k);
                     box(m,v,s*6.8F-1.6F,y,-1.4F,s*6.8F+1.6F,y+1.4F,1,0xff406e,light);
                  }
                  if(id==5 || id==3){
                     box(m,v,x-.22F,-12,0,x+.22F,-9,.6F,ink,light);
                     box(m,v,x-.69F,-12.65F,-.4F,x+.69F,-11.3F,1,id==5?ink:0x75faff,light);
                  }
                  boolean blink=Math.sin(time*2.4)>.992;
                  box(m,v,x-.74F,eye,-5.85F,x+.74F,eye+(blink?.28F:2),-5.32F,id==3?0x70feff:ink,BodyCosmetics.FULL);
                  if(!blink)box(m,v,x-.54F,eye+.2F,-5.93F,x+.02F,eye+.76F,-5.8F,0xffffff,BodyCosmetics.FULL);
               }
            }
         });
         ps.pop();
      }
   }
}
