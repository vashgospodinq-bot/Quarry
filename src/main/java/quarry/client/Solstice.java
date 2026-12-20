package quarry.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;
import static java.lang.Math.*;
import static quarry.client.BodyCosmetics.*;

/** Additive wardrobe collection. Legacy indices remain stable in local and shared outfits. */
final class Solstice {
   static final int[] FIRST={0,13,9,8,7};
   static final String[] HATS={"None","Crown","Top Hat","Halo","Horns","Cat Ears","Bunny Ears","Headphones","Star Halo","Crystal Crown","Orbit Halo","Night Cap","Astral Witch","Saturn","Blossom","Luna","Phoenix","Snow Antlers","Elf Cap","Ice Tiara","Bear Ears","Lantern Hat","Orbit Keys","Coral Crown","Moon Bunny","Star Beret","Cyber Cat","Frost Horns","Citrus Cap","Cloud Nine","Night Lily","Royal Bells"};
   static final String[] MASKS={"None","Visor","Ninja","Oni","Kitsune","Spectre","Sakura","Reactor","Frost","Owl","Pilot","Lynx","Luna Moth","Frost Fox","Solar Visor","Tengu","Manta","Polar Bear","Coral Veil","Cyber Wolf","Lace","Cobra","Neon Ski","Crane","Raccoon","Ruby Oni","Arctic Owl","Porcelain"};
   static final String[] WINGS={"None","Glow Wings","Angel","Demon","Dragon Wings","Fire Wings","Lightning","Butterfly","Aurora Plumes","Sun Rays","Ocean Fins","Star Atlas","Ice Swan","Solar Array","Fairy Veil","Raven Quill","Magma Rib","Rose Moth","Sky Blade","Glacier","Leaf Fan","Moon Sail","Void Talon","Honeycomb","Sea Angel","Thunder","Seraph"};
   static final String[] PETS={"None","Dragon","Ghost","Cat","Fox","Sky Dragon","Spellbook","Axolotl","Drone","Jelly","Honey Bee","Snow Owl","Seal","Penguin","Red Panda","Space Pup","Mini Ray","Moth","Narwhal","Slime King","Snowman"};
   static final String[] MODELS=java.util.Arrays.copyOfRange(WINGS,1,WINGS.length);
   private static final int[] colors={0xc393ff,0xff91bb,0xffd77d,0xff754c,0xffbc67,0x64e6ff,0xe796ff,0x7ceac0,
         0x9e88ff,0xffb64a,0x54dcff,0xcdbaff,0xff9bad,0x49ebff,0xb48bff,0xffc347};
   private static final int INK=0x14142a,PEARL=0xfff7ec;
   private static float wave(double a){return (float)sin(a);}
   private static float co(double a){return (float)cos(a);}
   private static int base(int cat,int k){return colors[(cat-1)*4+k];}

   // Small closed ellipsoids use a shared sphere, including tapered feathers and lenses.
   private static final int N=12;
   private static final float[][][] sphere=new float[7][N+1][3];
   static{
      for(int j=0;j<=6;j++)for(int i=0;i<=N;i++){
         double a=i*TAU/N,b=(j-3)*PI/6;
         float[] p=sphere[j][i];p[0]=co(a)*co(b);p[1]=wave(b);p[2]=wave(a)*co(b);
      }
   }
   private static void vertex(Matrix4f m,VertexConsumer v,int i,int j,int color){
      float[] p=sphere[j][i];
      HatLayer.vert(m,v,p[0]/16,p[1]/16,p[2]/16,color,FULL);
   }
   static void gem(Matrix4f m,VertexConsumer v,int c,float x,float y,float z,float w,float h,float d){
      Matrix4f p=joint(m,x,y,z).scale(w,h,d);
      for(int j=0;j<6;j++){
         int ink=Ui.lerp(c,j<2?0xffffff:0x0d0623,j<2?.12F*(2-j):.11F*(j-2));
         for(int i=0;i<N;i++){
            vertex(p,v,i,j,ink);vertex(p,v,i,j+1,ink);
            vertex(p,v,i+1,j+1,ink);vertex(p,v,i+1,j,ink);
         }
      }
   }
   static void hat(Matrix4f m,VertexConsumer v,float t,Outfit look){
      int k=look.hat()-13,c=look.color(1,base(1,k));
      float y=-10+.28F*wave(t*2);
      if(k==0){
         gem(m,v,c,0,y-1,0,2.6F,2.6F,2.6F);
         Silk.rim(joint(m,0,y-1,0).rotateZ(.35F).rotateX(.25F*wave(t)),v,Ui.lerp(c,-1,.62F),0,5,.18F);
         gem(m,v,PEARL,5*co(t),y-1+1.8F*co(t),5*wave(t),.52F,.52F,.52F);
      }else if(k==1){
         Silk.rim(m,v,0x588e75,-8.45F,4.6F,.23F);
         for(int i=0;i<8;i++){
            Matrix4f flower=joint(new Matrix4f(m).rotateY(i*.7854F),0,-8.7F,-4.6F);
            for(int j=0;j<5;j++)gem(new Matrix4f(flower).rotateZ(j*1.257F+.14F*wave(t+i)),v,c,0,-.66F,0,.42F,.65F,.33F);
            gem(flower,v,0xffd77f,0,0,-.25F,.45F,.45F,.28F);
         }
      }else if(k==2){
         Matrix4f moon=joint(m,0,y-1.7F,0).rotateY(.42F*wave(t));
         for(int i=0;i<=14;i++){
            float a=i*.316F+.93F,r=.12F+.67F*wave(i*PI/14);
            gem(moon,v,c,2.6F*co(a),2.6F*wave(a),0,r,r+.22F,r);
         }
         gem(moon,v,PEARL,1,.48F*wave(t*3),0,.46F,.98F,.46F);
      }else{
         for(int s=-1;s<=1;s+=2)for(int i=0;i<5;i++){
            Matrix4f p=joint(m,s*(1.7F+i*.68F),-8,-2.9F+i).rotateZ(s*(.18F+i*.17F+.06F*wave(t*4)));
            gem(p,v,Ui.lerp(c,0xffdf75,i*.19F),0,-1.6F,0,.54F,2.4F-i*.19F,.48F);
         }
      }
   }
   static void mask(Matrix4f m,VertexConsumer v,float t,Outfit look){
      int k=look.mask()-9,c=look.color(2,base(2,k));
      float pulse=wave(t*3)*.1F;
      for(int s=-1;s<=1;s+=2){
         Matrix4f eye=joint(m,2*s,-4.65F,-5.3F).rotateZ(-s*(k==1?0:.22F));
         gem(eye,v,INK,0,0,0,2.35F,k==1?1.68F:1.45F,.52F);
         gem(eye,v,c,0,0,-.41F,1.75F,k==1?1.35F:.8F,.34F);
         gem(eye,v,k==1?PEARL:INK,.18F,0,-.73F,k==2?.17F:.58F,.61F+pulse,.09F);
         if(k==0)gem(eye,v,PEARL,s*.55F,-1.34F,0,2.05F,.48F,.37F);
         if(k==1)gem(eye,v,0x637294,s*2.3F,0,1.5F,.4F,.63F,2.8F);
         if(k==2)for(int i=-1;i<=1;i++)gem(new Matrix4f(eye).rotateZ(i*.24F),v,c,s*2.25F,1.53F,0,1.65F,.1F,.12F);
         if(k==3)for(int i=-1;i<=1;i+=2)gem(new Matrix4f(eye).rotateZ(i*s*.66F),v,Ui.lerp(c,PEARL,.28F),s*3,0,0,2.55F,.79F,.3F);
      }
      if(k!=1)gem(m,v,k==0?0xffc061:c,0,-3.27F,-5.65F,.6F,k==2?.36F:1.32F,.56F);
   }
   static void wing(Matrix4f m,VertexConsumer v,int k,float t,Outfit look){
      int c=look.color(3,base(3,k));
      for(int i=0;i<8;i++){
         Matrix4f ray=new Matrix4f(m).rotateZ(-.98F+i*.234F+.044F*wave(t*3+i*.4));
         float length=6+7*wave((i+1)*PI/10);
         int col=Ui.lerp(c,PEARL,.48F*i/7);
         if(k==0){
            gem(ray,v,col,length*.55F,0,.21F*i,length*.56F,1.15F,.29F);
            gem(ray,v,c,length*.54F,0,.21F*i-.3F,length*.5F,.16F,.14F);
         }else if(k==1){
            gem(ray,v,col,length*.6F,0,0,length*.54F,.31F,.31F);
            gem(ray,v,PEARL,length*1.23F,0,0,.38F,.38F,.38F);
         }else if(k==2){
            gem(ray,v,Ui.lerp(c,0x0b3966,i*.09F),length*.48F,0,0,length*.51F,1.4F,.31F);
            gem(ray,v,PEARL,length*.53F,0,-.23F,length*.52F,.12F,.16F);
         }else{
            float r=length*(.88F+.13F*wave(i*5));
            gem(ray,v,c,r*.5F,0,0,r*.5F,.105F,.105F);
            float size=.46F+.21F*wave(t*3+i);
            gem(ray,v,col,r,0,0,size,size,size);
         }
      }
   }
   static void pet(Matrix4f m,VertexConsumer v,int k,float t,Outfit look){
      int c=look.color(4,base(4,k));
      Matrix4f p=joint(m,10+wave(t),-4+wave(t*2),-2+co(t)).rotateY(-.4F+.32F*wave(t));
      gem(p,v,k==1?INK:c,0,0,0,3,2.15F,2.2F);
      for(int s=-1;s<=1;s+=2){
         gem(p,v,k==1?c:INK,s*1.1F,0,-2,.35F,.48F,.26F);
         if(k==0)for(int i=-1;i<=1;i++)gem(new Matrix4f(p).rotateZ(s*i*.43F),v,0xff587c,s*3.48F,0,0,1.12F,.34F,.4F);
         if(k==1){
            gem(p,v,0x8592a8,s*3.24F,0,0,.64F,1,.9F);
            gem(joint(p,s*3.24F,-1,0).rotateY(20*t),v,c,0,0,0,2.4F,.1F,.35F);
         }
         if(k==2)for(int i=0;i<3;i++)gem(joint(p,s*(i+.25F),1,0).rotateZ(.24F*wave(t*3+i)),v,Ui.lerp(c,-1,i*.24F),0,1.55F,0,.22F,1.9F,.22F);
         if(k==3){
            gem(joint(p,s*1.24F,-1,0).rotateZ(s*(.83F+.55F*wave(t*17))),v,0xe2f4ff,0,-1.6F,0,1,2.2F,.4F);
            gem(p,v,INK,s*1.84F,0,0,.43F,1.82F,1.85F);
         }
      }
   }

   static void icon(DrawContext g,int cat,int index,int mid,int y,int size){
      int k=index-FIRST[cat];
      int ink=0xff000000|CosmeticStyle.color(cat,base(cat,k));
      int pale=Ui.lerp(ink,-1,.64F),dark=0xff19162e;
      var m=g.getMatrices();m.pushMatrix();
      try{
         m.translate(mid,y+size*.5F);m.scale(size/36F,size/36F);
         if(cat==1){
            switch(k){
               case 0 -> {
                  Ui.rrect(g,-9,-9,18,18,9,ink);
                  for(int j=-15;j<=15;j++)Ui.fill(g,j,1-j/3,j+1,3-j/3,pale);
                  Ui.rrect(g,9,-12,4,4,2,-1);
               }
               case 1 -> {
                  Ui.ring(g,-13,-7,26,14,7,0xff7dc4a4);
                  for(int j=0;j<6;j++){
                     int x=round(11*co(j*TAU/6)),v=round(6*wave(j*TAU/6));
                     Ui.rrect(g,x-4,v-4,8,8,4,ink);Ui.rrect(g,x-2,v-2,4,4,2,0xffffdc84);
                  }
               }
               case 2 -> {
                  for(int j=0;j<17;j++){
                     float a=.9F+j*.28F;
                     int r=1+round(3*wave(j*PI/16));
                     Ui.rrect(g,round(10*co(a))-r,round(10*wave(a))-r,2*r,2*r,r,ink);
                  }
                  Ui.symbol(g,22,1,-4,9,pale);
               }
               case 3 -> {
                  for(int s=-1;s<=1;s+=2)for(int j=0;j<4;j++)
                     Ui.rrect(g,s*(3+3*j)-2,-12+j*3,4,20-j*3,2,Ui.lerp(ink,0xffffd786,j/3F));
               }
            }
         }else if(cat==2){
            for(int s=-1;s<=1;s+=2){
               int x=7*s;
               if(k==0)Ui.rrect(g,x-7,-8,14,4,2,pale);
               if(k==3)Ui.rrect(g,12*s-4,-10,8,20,4,pale);
               Ui.rrect(g,x-7,-6,14,12,5,dark);
               Ui.rrect(g,x-5,-4,10,8,4,ink);
               Ui.rrect(g,x-1,-2,k==2?1:3,5,1,k==1?-1:dark);
               if(k==2)for(int i=0;i<3;i++)Ui.fill(g,10*s-4,6+i*2,10*s+4,7+i*2,ink);
            }
            if(k==0)Ui.rrect(g,-2,2,4,7,2,0xffffae57);
         }else if(cat==3){
            for(int s=-1;s<=1;s+=2)for(int j=0;j<6;j++){
               int d=14-j;
               for(int z=1;z<=d;z++){
                  int h=round(z*(j*.37F-1));
                  if(k!=3||z==d||z%3==0)Ui.rrect(g,s*z-1,h-1,k==1?2:3,3,1,Ui.lerp(ink,pale,j/5F));
               }
            }
         }else{
            for(int s=-1;s<=1;s+=2){
               if(k==0)for(int j=-1;j<=1;j++)Ui.rrect(g,12*s-4,j*4-2,8,3,1,0xffff6c91);
               if(k==1)Ui.rrect(g,s*11-6,-6,12,3,1,ink);
               if(k==2)for(int j=0;j<3;j++)Ui.rrect(g,s*(2+3*j)-1,3,2,10-j*2,1,pale);
               if(k==3)Ui.rrect(g,s*8-5,-13,10,12,5,0xffecfcff);
            }
            Ui.rrect(g,-11,-7,22,15,7,k==1?dark:ink);
            for(int s=-1;s<=1;s+=2){
               Ui.rrect(g,4*s-1,-2,3,4,1,k==1?ink:dark);
               if(k==3)Ui.rrect(g,8*s-1,-5,2,10,1,dark);
            }
         }
      }finally{m.popMatrix();}
   }
}
