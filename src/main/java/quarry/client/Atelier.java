package quarry.client;

import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;
import static quarry.client.BodyCosmetics.*;
import static quarry.client.HatLayer.box;
import static java.lang.Math.*;

/** Local player-model units are 1/16 block, positive Y points down. */
final class Atelier {
   private static final int N=40,M=12;
   private static final float[] X=new float[N*M],Y=new float[N*M],Z=new float[N*M];
   static {
      for(int i=0;i<N;i++)for(int j=0;j<M;j++){
         int index=i*M+j;
         double u=TAU*i/N,v=TAU*j/M,ring=.3+.05*cos(v);
         X[index]=(float)(cos(u)*ring);
         Z[index]=(float)(sin(u)*ring);
         Y[index]=(float)(-.05*sin(v));
      }
   }
   // The old Visuals torus, now rendered in the same layer in-world and in the dressing room.
   static void halo(Matrix4f m,VertexConsumer vc,float t,int color){
      Matrix4f ring=haloPose(m,t);
      int[] ink=new int[N*M];
      for(int i=0;i<N;i++){
         double beam=cos(TAU*i/N-t*1.5)*.45;
         for(int j=0;j<M;j++){
            double light=cos(TAU*j/M)*beam+sin(TAU*j/M)*.8;
            ink[i*M+j]=light>0?Ui.lerp(color,-1,(float)min(1,light*light*1.3)):Ui.lerp(color,0x4a3510,(float)min(.75,-light));
         }
      }
      for(int i=0;i<N;i++)for(int j=0;j<M;j++){
         int a=i*M,b=(i+1)%N*M,k=(j+1)%M;
         vertex(ring,vc,a+j,ink);vertex(ring,vc,b+j,ink);vertex(ring,vc,b+k,ink);vertex(ring,vc,a+k,ink);
      }
   }
   private static Matrix4f haloPose(Matrix4f m,float t){
      return joint(m,0,-11.95F-.48F*(float)sin(t*2),0)
         .rotateX(.18F+.12F*(float)cos(t*1.1)).rotateZ(-.12F*(float)sin(t*1.3));
   }
   // Soft outer and inner falloff, including the edge-on silhouette in the preview.
   static void bloom(Matrix4f m,VertexConsumer v,float t,int color){
      Matrix4f pose=haloPose(m,t);
      for(int i=0;i<N;i++){
         double a=TAU*i/N,b=TAU*(i+1)/N;
         int c=Ui.lerp(color,-1,.25F+.21F*(float)cos(a-t*1.5));
         for(int side=-1;side<=1;side+=2)for(int axis=0;axis<2;axis++){
            float r=.3F+(axis==0?.14F*side:0),y=axis==1?.115F*side:0;
            ray(pose,v,a,.3F,0,c,144);ray(pose,v,b,.3F,0,c,144);
            ray(pose,v,b,r,y,c,0);ray(pose,v,a,r,y,c,0);
         }
      }
   }
   private static void ray(Matrix4f pose,VertexConsumer v,double a,float r,float y,int c,int alpha){
      v.vertex(pose,r*(float)cos(a),y,r*(float)sin(a)).color(c>>16&255,c>>8&255,c&255,alpha)
       .texture(.5F,.5F).overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(FULL).normal(0,1,0);
   }
   private static void vertex(Matrix4f m,VertexConsumer vc,int i,int[] c){
      HatLayer.vert(m,vc,X[i],Y[i],Z[i],c[i],FULL);
   }
   private static void surface(Matrix4f m,VertexConsumer v,float x,float y,float z,int c,int light){
      float curve=.037F*x*x-(float)exp(-x*x*.54)*max(0,min(1,(y+4)*.6F))*.34F;
      HatLayer.vert(m,v,x/16,y/16,(z+curve)/16,c,light);
   }
   static void mask(Matrix4f m,VertexConsumer vc,int light,float t,Outfit look){
      int kind=look.mask();
      if(kind>=13){Yule.mask(m,vc,t,look);return;}
      if(kind>=9){Solstice.mask(m,vc,t,look);return;}
      String[] rows=MaskDesign.ROWS[kind];
      int accent=look.color(2,MaskDesign.ACCENT[kind]);
      float top=switch(kind){case 1->-6.05F;case 2,7->-5.1F;case 3,4->-9.6F;case 6->-8.7F;default->-8.1F;};
      float rowH=kind==1?.48F:(-top-.25F)/rows.length;
      float scan=7.5F+7.5F*(float)sin(2.7*t);
      for(int y=0;y<rows.length;y++){
         String row=rows[y];
         for(int x=0;x<16;){
            char mat=row.charAt(x);
            if(mat=='.'){x++;continue;}
            int end=x+1;
            while(end<16 && end/2==x/2 && row.charAt(end)==mat && mat!='A')end++;
            float depth=5.32F;

            float beam=(float)max(0,1-abs(x-scan)*.53);
            int c=MaskDesign.ink(kind,mat,Ui.lerp(accent,-1,.12F+.62F*beam));
            float yy=top+y*rowH;
            float left=(x-8)*.56F,right=(end-8)*.56F;
            int brightness=mat=='A'||mat=='G'?FULL:light;
            int bottom=Ui.lerp(c,0x130f28,.12F);
            surface(m,vc,left,yy,-depth,c,brightness);
            surface(m,vc,left,yy+rowH,-depth,bottom,brightness);
            surface(m,vc,right,yy+rowH,-depth,bottom,brightness);
            surface(m,vc,right,yy,-depth,c,brightness);
            x=end;
         }
      }
      for(int side:new int[]{-1,1}){
         Matrix4f s=new Matrix4f(m).scale(side,1,1);
         float y=kind==2||kind==7?-3.3F:-5.2F;
         box(s,vc,4.24F,y,-4.56F,4.59F,y+.78F,2.95F,0x201e30,light);
         box(s,vc,4.59F,y+.12F,-3.95F,4.7F,y+.6F,-2.8F,accent,FULL);
         if(kind==7){
            box(s,vc,2.4F,-3.4F,-5.69F,4.1F,-1.3F,-4.3F,0x171929,light);
            for(int i=0;i<3;i++)box(s,vc,2.65F,-3.13F+i*.58F,-5.76F,3.85F,-2.94F+i*.58F,-5.69F,accent,FULL);
         }
      }
   }
   static void hat(Matrix4f m,VertexConsumer v,int l,float t,Outfit look){
      int ink=look.color(1,look.hat()==11?0x69d7fe:0xf4ae51);
      if(look.hat()==11){
         box(m,v,-4.65F,-10,-4.65F,4.65F,-7.1F,4.65F,0x202342,l);
         box(m,v,-4,-10.56F,-4,4,-10,4,0x32395e,l);
         box(m,v,-4.15F,-7.7F,-7.55F,4.15F,-7.1F,-4.5F,0x363f6d,l);
         box(m,v,-3.6F,-7.44F,-7.63F,3.6F,-7.15F,-7.55F,ink,FULL);
         for(int i=-2;i<=2;i++){
            float size=.73F+.27F*(float)cos(t*3+i);
            box(m,v,i*.52F-.2F,-8.8F-size,-4.78F,i*.52F+.2F,-8.15F,-4.62F,ink,FULL);
         }
      }else{
         box(m,v,-6.5F,-8.9F,-6.5F,6.5F,-8.1F,6.5F,0x30234f,l);
         Matrix4f tip=joint(m,0,-8.9F,0);
         for(int i=0;i<6;i++){
            float r=4.35F-.68F*i;
            tip.rotateZ(.045F*i+.018F*(float)sin(t*3+i));
            box(tip,v,-r,-1.48F,-r,r,0,r,i==1?ink:0x563a85,l);
            tip=joint(tip,0,-1.35F,0);
         }
         box(tip,v,-.5F,-.92F,-.5F,.5F,0,.5F,ink,FULL);
      }
   }
   static void wear(Matrix4f body,VertexConsumer v,int l,float t,float speed,boolean armor,Outfit look){
      int kind=look.wear();
      int color=look.color(5,switch(kind){case 1->0xd73552;case 2->0x54fce4;case 3->0xffc857;default->0x9980ff;});
      Matrix4f m=new Matrix4f(body);
      if(armor)m.scale(1.19F,1,1.34F);
      if(kind==1 || kind==3){
         int fabric=kind==1?color:0x731635;
         box(m,v,-4.62F,-.75F,-2.94F,4.62F,1.74F,2.94F,fabric,l);
         box(m,v,-4.7F,1.32F,-3,4.7F,1.8F,3,kind==1?Ui.lerp(color,-1,.3F):color,l);
         if(kind==1){
            for(int k=0;k<2;k++){
               Matrix4f strip=joint(m,k==0?-2.9F:2.9F,1,2.85F).rotateX(.18F+speed*.93F);
               for(int i=0;i<5-k;i++){
                  strip.rotateX(.12F*(float)sin(t*4-i*.64+k)).rotateZ(.064F*(float)cos(t*4-i));
                  box(strip,v,-1,0,-.21F,1,1.84F,.21F,i==3?0xffe9d0:color,l);
                  strip=joint(strip,0,1.79F,0);
               }
            }
         }else{
            for(int side:new int[]{-1,1}){
               Matrix4f s=new Matrix4f(m).scale(side,1,1);
               box(s,v,3.1F,-.67F,-2.77F,6.28F,.6F,2.77F,color,l);
               for(int i=0;i<5;i++)box(s,v,5.8F,.6F,-2.5F+i,6.3F,1.85F+.21F*(float)sin(t*3+i),-1.98F+i,color,l);
            }
            box(m,v,-.8F,.15F,-3.34F,.8F,1.7F,-2.92F,color,FULL);
         }
      }else{
         boolean vest=kind==2;
         int cloth=vest?0x202433:Ui.lerp(color,0x151529,.56F);
         box(m,v,-4.24F,.1F,-2.43F,4.24F,11.6F,2.43F,cloth,l);
         box(m,v,-4.35F,10.73F,-2.57F,4.35F,11.79F,2.57F,color,l);
         if(!vest)box(m,v,-4.56F,-1.8F,1.65F,4.56F,3.7F,3.28F,color,l);
         for(int side:new int[]{-1,1}){
            Matrix4f s=new Matrix4f(m).scale(side,1,1);
            box(s,v,.34F,7,-2.89F,3.7F,10,-2.42F,vest?0x393f55:cloth,l);
            box(s,v,.6F,7.3F,-2.97F,3.44F,7.63F,-2.89F,color,l);
            if(vest){
               box(s,v,2.46F,0,-2.77F,3.64F,6.25F,-2.43F,0x495168,l);
               for(int i=0;i<3;i++)box(s,v,.28F+i*.62F,3,-2.6F,.73F+i*.62F,3.7F+.42F*(float)sin(t*5+i),-2.43F,color,FULL);
            }else{
               Matrix4f cord=joint(s,1,.4F,-2.7F).rotateZ(.084F*(float)sin(t*4));
               box(cord,v,-.17F,0,-.2F,.17F,4.6F,.2F,0xfff6ed,l);
               box(cord,v,-.24F,4.6F,-.25F,.24F,5.33F,.25F,color,FULL);
            }
         }
      }
   }
}
