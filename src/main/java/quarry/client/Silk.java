package quarry.client;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;
import static java.lang.Math.*;
import static quarry.client.BodyCosmetics.*;
/** Rings in skin pixels. Shared angular samples close every seam. */
final class Silk {
   private static final int N=24;
   private static final float[] C=new float[N+1],S=new float[N+1];
   static {for(int i=0;i<=N;i++){C[i]=(float)cos(TAU*i/N);S[i]=(float)sin(TAU*i/N);}}
   private static void ring(Matrix4f m,VertexConsumer v,int light,int color,float y,float r,float shift,float ny,int i){
      float dot=.42F+.25F*C[i]-.24F*S[i]-.19F*ny;
      int ink=Ui.lerp(Ui.lerp(color,0x120b28,.34F),color,min(1,dot*1.34F));
      HatLayer.vert(m,v,(shift+r*C[i])/16,y/16,r*S[i]/16,Ui.lerp(ink,-1,max(0,dot-.58F)*.75F),light);
   }
   private static void band(Matrix4f m,VertexConsumer v,int l,int c,float y,float r,float x,float top,float width,float dx,float ny){
      for(int i=0;i<N;i++){
         ring(m,v,l,c,y,r,x,ny,i);ring(m,v,l,c,top,width,dx,ny,i);
         ring(m,v,l,c,top,width,dx,ny,i+1);ring(m,v,l,c,y,r,x,ny,i+1);
      }
   }
   static void oval(Matrix4f m,VertexConsumer v,int l,int c,float x,float y,float z,float w,float h,float d){
      var p=joint(m,x,y,z).scale(w,h,d);
      for(int i=0;i<8;i++){
         double a=PI*(.5-i/8.),b=a-PI/8;
         band(p,v,l,c,(float)sin(a),(float)cos(a),0,(float)sin(b),(float)cos(b),0,(float)sin(a));
      }
   }
   private static void rim(Matrix4f m,VertexConsumer v,int c,float y,float r,float thick){
      for(int k=0;k<6;k++){
         double a=TAU*k/6,b=a+TAU/6;
         band(m,v,FULL,c,y+thick*(float)sin(a),r+thick*(float)cos(a),0,y+thick*(float)sin(b),r+thick*(float)cos(b),0,0);
      }
   }
   static void hat(Matrix4f m,VertexConsumer v,int kind,int l,float t,float speed,float lift,Outfit look){
      int ink=look.color(1,look.accent()),shine=Ui.lerp(ink,-1,.56F);
      if(kind==1 || kind==9){
         int metal=kind==1?0xffd576:ink;
         var crown=joint(m,0,kind==1?-9.32F:-10.52F,0).rotateY(kind==1?0:t*.58F);
         rim(crown,v,metal,0,5,.22F);
         rim(crown,v,metal,-.67F,5,.115F);
         for(int j=0;j<10;j++){
            float height=j%2==0?2.68F:1.53F;
            if(kind==9)height+=.38F*(float)sin(t*3+j);
            Matrix4f spike=joint(crown,0,-.37F,-5);
            band(spike,v,l,metal,0,.65F,0,-height,.05F,0,-.45F);
            oval(spike,v,FULL,shine,0,-height,0,.22F,.32F,.22F);
            crown.rotateY((float)(TAU/10));
         }
         return;
      }
      if(kind==2){
         oval(m,v,l,0x22213c,0,-8.55F,0,6.45F,.43F,6.45F);
         band(m,v,l,0x2e2947,-8.5F,4.75F,0,-14,5,0,0);
         oval(m,v,l,0x37304e,0,-14,0,5,.24F,5);
         rim(m,v,ink,-9.6F,4.81F,.35F);return;
      }
      if(kind==8 || kind==10){
         Matrix4f p=new Matrix4f(m).rotateZ(kind==10?.15F:0).rotateY(.64F*t);
         float y=-12+.36F*(float)sin(t*2);
         rim(p,v,ink,y,5.45F,.15F);
         for(int i=0;i<5;i++){
            float h=kind==8?1.1F:.65F;
            oval(p,v,FULL,i%2==0?shine:0xffdf9d,5.45F,y,0,.48F,h,.48F);
            if(kind==8)oval(p,v,FULL,shine,5.45F,y,0,.34F,.29F,.98F);
            p.rotateY((float)(TAU/5));
         }
         return;
      }
      if(kind==7){
         for(int j=0;j<6;j++){
            double a=TAU*j/6,b=a+TAU/6;
            var arc=joint(m,0,-4,0).rotateX(1.570796F);
            for(int i=0;i<N/2;i++){
               float r=5+.38F*(float)cos(a),q=5+.38F*(float)cos(b);
               float y=.82F*(float)sin(a),z=.82F*(float)sin(b);
               ring(arc,v,l,0x332f48,y,r,0,0,i);ring(arc,v,l,0x332f48,z,q,0,0,i);
               ring(arc,v,l,0x332f48,z,q,0,0,i+1);ring(arc,v,l,0x332f48,y,r,0,0,i+1);
            }
         }
      }
      for(int side=-1;side<=1;side+=2){
         Matrix4f p=new Matrix4f(m).scale(side,1,1);
         if(kind==7){
            oval(p,v,l,0x252437,5.18F,-4,0,1.18F,2.48F,2.15F);
            rim(joint(p,6.08F,-4,0).rotateZ(-1.5708F),v,ink,0,1.48F,.18F);
            for(int n=-1;n<=1;n++)oval(p,v,FULL,shine,6.38F,-4,n*.54F,.09F,.44F+.35F*(float)sin(t*6+n),.12F);
            continue;
         }
         p=joint(p,2.58F,-8.23F,0).rotateZ(.13F+.055F*(float)sin(t*3+side)).rotateX(.22F*lift+speed*.07F);
         if(kind==6){
            oval(p,v,l,0xfff2ff,0,-3,0,1.14F,4,.72F);
            oval(p,v,l,Ui.lerp(ink,0xff8aba,.6F),0,-3.14F,-.42F,.70F,3,.38F);
         }else{
            boolean horn=kind==4;
            p.scale(1,1,horn?1:.53F);
            for(int j=0;j<8;j++){
               float a=j/8F,b=(j+1)/8F;
               float ra=(horn?1.16F:2)*(1-a*a),rb=(horn?1.16F:2)*(1-b*b);
               float h=horn?5.8F:4.2F;
               float xa=horn?3*a-2.6F*a*a:a*.55F,xb=horn?3*b-2.6F*b*b:b*.55F;
               band(p,v,l,Ui.lerp(ink,shine,a),-h*a,ra,xa,-h*b,rb,xb,-a);
               if(!horn && j>0 && j<7){
                  Matrix4f inner=joint(p,0,-.14F,-.53F);
                  band(inner,v,l,0xffabc9,-h*a,ra*.74F,xa,-h*b,rb*.74F,xb,-a);
               }
            }
         }
      }
   }
}
