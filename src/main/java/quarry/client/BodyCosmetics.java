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

   // Wings are local-player only. Ease between open and folded poses.
   private static float tuck;
   private static float lastTime = -1;

   static void wings(Matrix4f body, VertexConsumer v, int light, float t, float speed, boolean sneak) {
      int model = Config.setting("wings", "model");
      float size = Config.setting("wings", "size") / 100F;
      float beat = sin(t * 3.1);
      float target = sneak ? 1F : 0F;
      float dt = t - lastTime;
      tuck = dt < 0 || dt > .5F ? target : tuck + (target-tuck)*(1F-(float)Math.exp(-dt*9));
      lastTime = t;
      float fold = .46F + beat * (.24F + speed * .16F) * (1-.8F*tuck) + .64F*tuck;
      for (int side = -1; side <= 1; side += 2) {
         Matrix4f root = joint(body, side * 2.5F, 3, 3.9F).scale(side * size, size, size)
            .rotateY(-fold).rotateZ(-.16F + .12F * beat);
         int accent = CosmeticStyle.color(3, model == 2 ? 0xF84B77 : Gfx.color("wings", .4));
         int edge = model == 2 ? 0x281934 : model == 1 ? 0xE9E8FF : accent;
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
            float sway = .065F*sin(t*3.1 - k*2);
            feather.rotateZ((i < 5 ? .26F : -.27F) - k*.16F + sway);
            if (model == 2) {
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
               int pearl = Ui.lerp(0xFFFAFF,accent,.12F+.16F*k);
               box(feather,v,-1,0,-.42F,1,length-1,.42F,pearl,light);
               box(feather,v,-.62F,length-1,-.31F,.62F,length,.31F,pearl,light);
               box(feather,v,-.38F,length,-.25F,.38F,length+1,.25F,accent,FULL);
               box(feather,v,-.14F,.2F,.43F,.14F,length*.64F,.51F,0xFFFFFF,FULL);
            } else {
               int glow = CosmeticStyle.color(3, Gfx.color("wings", k));
               box(feather,v,-.35F,0,-.32F,.35F,length,.32F,glow,FULL);
               box(feather,v,-.13F,0,.33F,.13F,length,.42F,0xFFFFFF,FULL);
               float end = length + .9F + .34F*sin(t*4-i);
               box(feather,v,-.38F,end,-.38F,.38F,end+.76F,.38F,glow,FULL);
            }
         }
      }
   }

   static void pet(Matrix4f body, VertexConsumer v, int kind, int light, float t) {
      boolean blink = sin(t*1.93) > .994F;
      if (kind == 2) {
         float angle = t*.92F;
         Matrix4f ghost = joint(body, 15*sin(angle), -3+1.5F*sin(2.3*t), 15*sin(angle+Math.PI/2))
            .rotateY(angle+.45F).rotateZ(.11F*sin(t*2));
         int c = CosmeticStyle.color(4,0xBBE8FF);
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
      int c = CosmeticStyle.color(4,0x885CE4);
      int dark = Ui.lerp(c,0x160D36,.56F);
      float breath = .15F*sin(3.3*t);
      Matrix4f dragon = joint(body,6.9F,-.3F,0);
      box(dragon,v,-1.7F,-3+breath,-1.8F,1.7F,0,2.1F,c,light);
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
