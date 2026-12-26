package quarry.client;

import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;
import static quarry.client.HatLayer.box;

/** Model coordinates are in skin pixels. Positive Y points down, positive Z back. */
final class BodyCosmetics {
   static final int FULL = 0xF000F0;

   static Matrix4f joint(Matrix4f m, float x, float y, float z) {
      return new Matrix4f(m).translate(x / 16F, y / 16F, z / 16F);
   }

   private static float sin(double x) {
      return (float)Math.sin(x);
   }

   // Deferred draws capture a distinct physics state per entity.
   static final class Motion {
      float tuck,lastTime=-1,angle,velocity,previous,speed,lift,sample=-1;
      void update(float time,float s,float y){
         float dt=time-sample;
         float a=dt<0||dt>.4F?1F:1F-(float)Math.exp(-dt*10);
         speed+=(s-speed)*a;
         lift+=(y-lift)*a;
         sample=time;
      }
   }
   private static final java.util.WeakHashMap<net.minecraft.entity.player.PlayerEntity,Motion> poses=new java.util.WeakHashMap<>();
   static Motion motion(net.minecraft.entity.player.PlayerEntity player){return poses.computeIfAbsent(player,p->new Motion());}

   static void crystals(Matrix4f body,VertexConsumer v,float t,float speed,Outfit look){
      float size=look.wingSize()/100F;
      for(int sign:new int[]{-1,1}){
         Matrix4f root=joint(body,sign*2.8F,3,4).scale(size*sign,size,size)
               .rotateY(-.6F-.34F*sin(t*2.55)).rotateZ(-.15F-speed*.28F);
         for(int i=0;i<10;i++){
            float k=i/9F,flutter=sin(t*2.55-i*.26);
            Matrix4f shard=joint(root,2+13*k,-5*k+flutter*.82F,k*2)
               .rotateZ(.2F+.8F*k+.08F*flutter).rotateY(t*.7F+k);
            float len=3+5*sin(k*Math.PI);
            int color=look.color(3,Ui.lerp(look.wing(k),0x85eaff,.53F));
            for(int f=0;f<4;f++){
               Matrix4f edge=new Matrix4f(shard).rotateY(f*1.570796F);
               int shade=Ui.lerp(color,0xffffff,.42F+.30F*sin(t*2.2+i*.45+f*1.57));
               HatLayer.vert(edge,v,0,-len*.068F,0,0xffffff,FULL);
               HatLayer.vert(edge,v,.063F,0,0,shade,FULL);
               HatLayer.vert(edge,v,0,len*.09F,0,color,FULL);
               HatLayer.vert(edge,v,0,0,.063F,shade,FULL);
            }
         }
      }
   }

   static void wings(Matrix4f body, VertexConsumer v, int light, float t, float speed, boolean sneak,Outfit look,Motion motion) {
      int model = look.wings()-1;
      float size = look.wingSize() / 100F;
      float beat = sin(t * 3.1);
      float target = sneak ? 1F : 0F;
      if(Config.get("reactwings") && !sneak){
         target=.72F-Math.min(1F,Math.abs(motion.lift)*5F+speed*.3F);
         beat=sin(t*(3.1+Math.abs(motion.lift)*6));
      }
      float dt = t - motion.lastTime;
      motion.tuck = dt < 0 || dt > .5F ? target : motion.tuck + (target-motion.tuck)*(1F-(float)Math.exp(-dt*9));
      motion.lastTime = t;
      float fold = .46F + beat * (.24F + speed * .16F) * (1-.8F*motion.tuck) + .64F*motion.tuck;
      for (int side = -1; side <= 1; side += 2) {
         Matrix4f root = joint(body, side * 2.5F, 3, 3.9F).scale(side * size, size, size)
            .rotateY(-fold).rotateZ(-.16F + .12F * beat);
         int accent = look.color(3, model == 2 ? 0xF84B77 : look.wing(.4));
         if(model>=11){Yule.wing(root,v,model-11,t,look);continue;}
         if(model>=7){Solstice.wing(root,v,model-7,t,look);continue;}
         if(model==5){
            for(int row=0;row<4;row++){
               Matrix4f bolt=new Matrix4f(root).rotateZ(-.52F+row*.34F);
               for(int i=0;i<15-row*2;i++){
                  float y=.55F*sin(i*1.65+t*9+row)+.035F*i*i;
                  int col=Ui.lerp(accent,0xedffff,.52F+.47F*sin(i-t*9));
                  box(bolt,v,i,y-.7F,-.32F,i+1.18F,y+.7F,.32F,accent,FULL);
                  box(bolt,v,i,y-.3F,-.42F,i+1.17F,y+.3F,.42F,col,FULL);
                  if(i%5==3)box(bolt,v,i,y,-.19F,i+.38F,y+2,.19F,col,FULL);
               }
            }
            continue;
         }
         if(model==6){
            for(int k=0;k<2;k++){
               Matrix4f lobe=new Matrix4f(root).rotateZ(k==0?-.51F:.79F);
               int length=k==0?16:12;
               for(int j=0;j<length;j++){
                  float half=(float)Math.sqrt(Math.max(0,1-Math.pow((j+.5)/length*2-1,2)))*(k==0?5:4);
                  box(lobe,v,j,-half,-.24F,j+1,half,.24F,0x24172f,light);
                  if(half>1 && j%6!=0){
                     int col=Ui.lerp(accent,0xff91db,.48F+.42F*sin(t*2+j*.4));
                     box(lobe,v,j,.75F-half,-.31F,j+1,half-.75F,.31F,col,FULL);
                  }
                  if(j%3==1)box(lobe,v,j,.14F-half,-.35F,j+.72F,.86F-half,.35F,0xfff6ee,FULL);
               }
            }
            continue;
         }
         if (model==3) accent=look.color(3,0x55E5D2);
         if (model==4) accent=look.color(3,0xFF6129);
         int edge = model==3 ? 0x18213D : model==4 ? 0xFFD274 : model == 2 ? 0x281934 : model == 1 ? 0xE9E8FF : accent;
         Matrix4f arm = new Matrix4f(root).rotateZ(-.4F);
         box(arm,v, 0,-.8F,-.55F, 9,.8F,.55F, edge,light);
         Matrix4f tip = joint(arm,8.5F,0,0).rotateZ(.55F+.19F*sin(t*3.1-.7)).rotateY(-fold*.48F);
         box(tip,v, 0,-.65F,-.5F, 11,.65F,.5F, edge,light);
         if (model == 2) {
            box(tip,v, -.5F,-3,-.5F, .5F,0,.5F, 0xFFE5C8,light);
            box(tip,v, 0,-.24F,.51F, 10,.24F,.63F,accent,FULL);
         }
         for (int i = 0; i < 12; i++) {
            float k = i / 11F;
            Matrix4f base = i < 5 ? arm : tip;
            Matrix4f feather = joint(base, i < 5 ? i*1.68F : (i-5)*1.64F, .35F, i*.035F);
            float length = 7 + 6*sin(k*3.14) - k*3;
            float sway = .09F*sin(t*3.1 - k*2.8F)+.025F*sin(t*5.2-k*4);
            feather.rotateZ((i < 5 ? .26F : -.27F) - k*.16F + sway);
            if (model==3) {
               boolean rib=i%3==0 || i==11;
               float len=length*(1.12F+.12F*sin(t*3-k*3))+(rib?2.2F:-1);
               feather.rotateZ(-.33F*k);
               int membrane=Ui.lerp(0x122744,accent,.28F+.22F*sin(t*3-k*4));
               box(feather,v,-1.14F,0,-.22F,1.14F,len,.22F,membrane,light);
               if (rib) {
                  box(feather,v,-.49F,-.55F,-.5F,.49F,len,.5F,edge,light);
                  box(feather,v,-.32F,len,-.3F,.32F,len+1.5F,.3F,accent,FULL);
                  box(feather,v,-.32F,-2.6F,-.3F,.32F,0,.3F,0xFFE7B5,light);
               }
               box(feather,v,-.88F,len-1,-.26F,.88F,len,.26F,accent,FULL);
            } else if (model==4) {
               float flame=length+1.8F*sin(t*8+i*2)+sin(t*13-i);
               int hot=Ui.lerp(accent,0xFFFFDB,.64F);
               box(feather,v,-.94F,0,-.4F,.94F,flame*.44F,.4F,hot,FULL);
               box(feather,v,-.79F,flame*.44F,-.34F,.79F,flame*.81F,.34F,accent,FULL);
               box(feather,v,-.42F,flame*.81F,-.27F,.42F,flame,.27F,Ui.lerp(accent,0xB51C13,.52F),FULL);
               float ember=flame+1.5F+sin(t*6-i);
               box(feather,v,-.2F,ember,-.2F,.2F,ember+.5F,.2F,hot,FULL);
            } else if (model == 2) {
               // Scalloped membrane with three raised ribs.
               boolean rib = i % 4 == 0 || i == 11;
               float len = length + (rib ? 2 : -sin(i*Math.PI/4 % Math.PI)*2);
               int leather = Ui.lerp(0x281831,accent,.32F+.15F*sin(k*5+t*2));
               box(feather,v,-1,0,-.2F,1,len,.2F,leather,light);
               if (rib) {
                  box(feather,v,-.42F,-.3F,-.45F,.42F,len,.45F,edge,light);
                  box(feather,v,-.26F,len,-.26F,.26F,len+1.4F,.26F,accent,FULL);
               }
            } else if (model == 1) {
               int pearl = Ui.lerp(0xFFFAFF,accent,.10F+.22F*k+.04F*sin(t*2-k*3));
               box(feather,v,-1,0,-.42F,1,length-1,.42F,pearl,light);
               box(feather,v,-.62F,length-1,-.31F,.62F,length,.31F,pearl,light);
               box(feather,v,-.38F,length,-.25F,.38F,length+1,.25F,accent,FULL);
               box(feather,v,-.14F,.2F,.43F,.14F,length*.64F,.51F,Ui.lerp(0xffffff,accent,.12F+.10F*sin(t*2-k*4)),FULL);
            } else {
               int glow = look.color(3, look.wing(k));
               box(feather,v,-.35F,0,-.32F,.35F,length,.32F,glow,FULL);
               box(feather,v,-.13F,0,.33F,.13F,length,.42F,0xFFFFFF,FULL);
               float end = length + .9F + .34F*sin(t*4-i);
               box(feather,v,-.38F,end,-.38F,.38F,end+.76F,.38F,glow,FULL);
            }
         }
      }
   }


   static void back(Matrix4f body,VertexConsumer v,int light,float t,float speed,Outfit look,Motion motion){
      int kind=look.back();
      if(kind==1){sword(body,v,light,t,look);return;}
      int ink=look.color(0,look.accent());
      if(kind==2){
         Matrix4f blade=joint(body,0,5,5.3F).rotateZ(.66F);
         box(blade,v,-.64F,-13,-.6F,.64F,-6,.6F,0x221f36,light);
         for(int i=0;i<6;i++)box(blade,v,-.67F,i-12.8F,-.66F,.67F,i-12.38F,.66F,ink,FULL);
         box(blade,v,-2,-6.5F,-1.1F,2,-5.6F,1.1F,0xf8ba5b,light);
         for(int i=0;i<9;i++){
            Matrix4f m=joint(blade,0,2*i-5.6F,0);
            box(m,v,-.87F,0,-.56F,.87F,2.1F,.56F,0x231d34,light);
            box(m,v,-.7F,0,.56F,-.44F,2.05F,.62F,Ui.lerp(ink,-1,.5F+.5F*sin(t*3-i)),FULL);
            if(i==8)box(m,v,-.93F,1.6F,-.62F,.93F,2.41F,.62F,0xf8ba5b,light);
            blade.rotateZ(.006F);
         }
      }else if(kind==3){
         float dt=Math.clamp(t-motion.previous,0F,.05F);motion.previous=t;
         motion.velocity+=(55*(Math.min(1,speed*2)-motion.angle)-11*motion.velocity)*dt;
         motion.angle+=dt*motion.velocity;
         Matrix4f tail=joint(body,0,10,3).rotateX(-.65F+.6F*motion.angle);
         for(int i=0;i<12;i++){
            tail.rotateY(.13F*sin(t*3-i*.37)).rotateX(.105F+.032F*sin(t*4-i*.4));
            float r=.85F-.035F*i;
            box(tail,v,-r,-r,0,r,r,1.53F,0x371933,light);
            tail=joint(tail,0,0,1.38F);
         }
         for(int i=0;i<4;i++){
            float r=2-i*.47F;
            box(tail,v,-r,-.38F,i*.73F,r,.38F,i*.73F+.8F,ink,FULL);
         }
      }
   }

   static void sword(Matrix4f body,VertexConsumer v,int light,float t,Outfit look) {
      Matrix4f m=joint(body,0,5+.85F*sin(t*2),6.6F+.6F*sin(t*1.3)).rotateZ(.62F+.05F*sin(t*2));
      int c=look.color(0,look.accent());
      box(m,v,-.6F,-11,-.55F,.6F,-6,.55F,0x30243F,light);
      box(m,v,-1,-12,-.8F,1,-10.5F,.8F,c,FULL);
      box(m,v,-3.8F,-6,-.7F,3.8F,-5,.7F,0xEFB761,light);
      box(m,v,-1.5F,-5,-.42F,1.5F,9,.42F,c,FULL);
      int core=Ui.lerp(0xEFFAFF,c,.10F+.09F*sin(t*2.4));
      box(m,v,-.44F,-5,-.5F,.44F,10,.5F,core,FULL);
      for(int i=0;i<7;i++){
         float y=-4.6F+i*1.9F;
         int facet=Ui.lerp(c,0xffffff,.30F+.24F*sin(t*3-i*.65F));
         box(m,v,-1.32F,y,-.48F,-1.04F,y+1.3F,.48F,facet,FULL);
         box(m,v,1.04F,y,-.48F,1.32F,y+1.3F,.48F,facet,FULL);
      }
      box(m,v,-.87F,9,-.38F,.87F,11,.38F,c,FULL);
      box(m,v,-.42F,11,-.32F,.42F,12,.32F,-1,FULL);
   }

   static void pet(Matrix4f body, VertexConsumer v, int kind, int light, float t,Outfit look) {
      if(kind>=11){Yule.pet(body,v,kind-11,t,look);return;}
      if(kind>=7){Solstice.pet(body,v,kind-7,t,look);return;}
      boolean blink = sin(t*1.93) > .994F;
      if(kind==6){
         Matrix4f book=joint(body,12,-4+sin(t*2),-4).rotateY(-.5F+.24F*sin(t)).rotateX(.75F);
         for(int s:new int[]{-1,1}){
            Matrix4f page=new Matrix4f(book).scale(s,1,1).rotateY(-.35F);
            box(page,v,0,-3,.2F,4.2F,3,.73F,look.color(4,0x643590),light);
            box(page,v,0,-2.7F,-.24F,3.84F,2.7F,.24F,0xffe6aa,light);
            for(int i=0;i<5;i++)box(page,v,.45F,i-2,-.34F,3.2F,i-1.78F,-.24F,0x996546,light);
         }
         float phase=(float)(t-Math.floor(t));
         float turn=phase*phase*(3F-2F*phase);
         Matrix4f leaf=new Matrix4f(book).rotateY(.4F+(float)Math.PI*.73F*turn);
         box(leaf,v,0,-2.65F,-.08F,3.7F,2.65F,.08F,0xfff6d6,FULL);
         return;
      }
      if (kind==3 || kind==4) {
         int fur=look.color(4,kind==4?0xf07c2d:0x57486F);
         Matrix4f cat=joint(body,6.2F,-.4F,0).rotateZ(.04F*sin(t*2));
         box(cat,v,-1.8F,-3,-1.7F,1.8F,0,2.2F,fur,light);
         Matrix4f head=joint(cat,0,-4,-1).rotateY(.4F*sin(t*1.5)).rotateZ(.1F*sin(t*1.9));
         box(head,v,-2,-1.7F,-1.55F,2,1.6F,1.6F,fur,light);
         for (int side:new int[]{-1,1}) {
            Matrix4f ear=joint(head,1.34F*side,-1.4F,0).rotateZ(side*.16F);
            box(ear,v,-.6F,-1.5F,-.55F,.6F,.12F,.5F,fur,light);
            box(ear,v,-.28F,-1.1F,-.61F,.28F,-.1F,-.56F,0xFFAAC9,light);
            float eye=side*.95F;
            box(head,v,eye-.26F,blink?.14F:-.52F,-1.65F,eye+.26F,.28F,-1.56F,0x90FFE2,FULL);
            box(cat,v,eye-.46F,-.63F,-2.15F,eye+.46F,0,-1.55F,0xFFF0DF,light);
         }
         box(head,v,-.25F,.52F,-1.67F,.25F,.88F,-1.55F,0xFFAACA,light);
         if(kind==4){
            box(head,v,-1.32F,.34F,-2.36F,1.32F,1.52F,-1.6F,0xfff4d5,light);
            box(head,v,-.44F,.31F,-2.66F,.44F,.85F,-2.33F,0x1a1720,light);
         }
         Matrix4f tail=joint(cat,0,-1,2);
         for(int i=0;i<6;i++) {
            tail.rotateX(.33F).rotateY(.26F*sin(t*3-i*.38));
            float r=kind==4?.68F+.46F*sin(i*.6):.37F;
            box(tail,v,-r,-r,0,r,r,1,i<(kind==4?4:5)?fur:0xFFEEE0,light);
            tail=joint(tail,0,0,.83F);
         }
         return;
      }
      if (kind == 2) {
         float angle = t*.92F;
         Matrix4f ghost = joint(body, 15*sin(angle), -3+1.5F*sin(2.3*t), 15*sin(angle+Math.PI/2))
            .rotateY(angle+.45F).rotateZ(.11F*sin(t*2));
         int c = look.color(4,0xBBE8FF);
         box(ghost,v,-2.5F,-2,-2,2.5F,2,2,c,FULL);
         box(ghost,v,-1.9F,-2.7F,-1.6F,1.9F,-2,1.6F,c,FULL);
         for (int i=-2; i<=2; i++) {
            box(ghost,v,i-.5F,2,-2,i+.5F,2.85F+.45F*sin(4*t+i),2,c,FULL);
         }
         for (int s=-1; s<=1; s+=2) {
            box(ghost,v,s-.34F,-.6F,-2.1F,s+.34F,blink ? -.44F : .55F,-2,0x231D46,FULL);
            box(ghost,v,s*1.65F-.4F,.7F,-2.1F,s*1.65F+.4F,1,-2,0xFF94BF,FULL);
         }
         return;
      }
      int c = look.color(4,0x885CE4);
      int dark = Ui.lerp(c,0x160D36,.56F);
      float breath = .15F*sin(3.3*t);
      Matrix4f dragon = kind==5?joint(body,16*sin(t),-4+2*sin(t*2),16*sin(t+Math.PI/2)).rotateY(t-1.5708F):joint(body,6.9F,-.3F,0);
      if(kind==1 && Config.get("flightpet")){
         float flight=(float)Math.clamp(.85-1.32*Math.cos(t*.49),0,1);
         flight*=flight*(3-2*flight);
         dragon=joint(body,6.9F+flight*(16*sin(t)-6.9F),-.3F+flight*(-6+2*sin(t*2)),flight*16*sin(t+1.57)).rotateY(flight*sin(t)*1.6F);
      }
      Silk.oval(dragon,v,light,c,0,-1.5F+breath,.15F,1.8F,1.6F,2.1F);
      Matrix4f head = joint(dragon,0,-3.7F+breath,-1.2F).rotateY(.35F*sin(1.7*t));
      box(head,v,-1.9F,-1.6F,-1.8F,1.9F,1.6F,1.6F,c,light);
      box(head,v,-1.35F,.15F,-2.7F,1.35F,1.35F,-1.8F,dark,light);
      for (int s=-1;s<=1;s+=2) {
         float x=s*1.14F;
         box(head,v,x-.4F,-.8F,-1.9F,x+.4F,blink ? -.66F : .1F,-1.8F,0x80FFF0,FULL);
         box(head,v,x-.34F,-2.7F,.32F,x+.34F,-1.55F,1,0xFFE4A9,light);
         Matrix4f wing = joint(dragon,s*1.4F,-2,.55F).scale(s,1,1).rotateZ(-.72F+.3F*sin(5*t));
         box(wing,v,0,-.35F,-.6F,2.5F,.35F,1.8F,dark,light);
         box(wing,v,1.7F,-.27F,1.8F,3,.27F,2.55F,c,light);
      }
      Matrix4f tail = joint(dragon,0,-1,2);
      for (int i=0;i<5;i++) {
         float w=.75F-i*.105F;
         tail.rotateY(.23F*sin(t*3-i*.6)).rotateX(-.18F);
         box(tail,v,-w,-w,0,w,w,1.35F,i==4 ? 0x80FFF0 : dark,light);
         tail.translate(0,0,1.35F/16);
      }
   }
}
