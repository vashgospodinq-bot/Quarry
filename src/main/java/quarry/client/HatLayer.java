package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import static quarry.client.BodyCosmetics.joint;
import static quarry.client.BodyCosmetics.FULL;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class HatLayer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
   private static final net.minecraft.util.Identifier WHITE_TEXTURE =
      net.minecraft.util.Identifier.of("quarry_client", "textures/gui/cosmetic/white.png");
   private static final int WHITE = 16119285;

   public HatLayer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> parent) {
      super(parent);
   }

   public void render(MatrixStack ps, net.minecraft.client.render.command.OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float yRot, float xRot) {
      if (!state.invisible) {
         MinecraftClient mc = MinecraftClient.getInstance();
         boolean self = mc.player != null && mc.player.getId() == state.id;
         PlayerEntity pl = mc.player;
         if (!self) {
            if (mc.world == null || !(mc.world.getEntityById(state.id) instanceof PlayerEntity other)) return;
            pl = other;
         }
         if (pl == null || state.spectator) return;
         float time = state.age * .05F;
         float speed = (float)Math.min(1, Math.hypot(pl.getX()-pl.lastX, pl.getZ()-pl.lastZ)*3);
         float lift = (float)Math.clamp(pl.getVelocity().y, -.65, .65);
         boolean sneak = pl.isInSneakingPose();
         boolean wings = self && Config.get("wings");
         int pet = 0;
         boolean santa = Config.get("christmas") && Config.setting("christmas", self ? "hat_self" : "hat_others") == 1;
         boolean china = !santa && Config.get("chinahat") && Config.setting("chinahat", self ? "self" : "others") == 1;
         int hat = 0;
         int mask = 0;
         boolean cape = false;
         if (Config.get("cosmetics")
            && (self ? Config.setting("cosmetics", "self") == 1 : Config.setting("cosmetics", "others") == 1 && Presence.isUser(pl.getName().getString()))) {
            pet = Config.setting("cosmetics", "pet");
            hat = Config.setting("cosmetics", "hat");
            mask = Config.setting("cosmetics", "mask");
            cape = Config.setting("cosmetics", "cape") == 1;
         }

         boolean helm = !pl.getEquippedStack(EquipmentSlot.HEAD).isEmpty();
         boolean chest = !pl.getEquippedStack(EquipmentSlot.CHEST).isEmpty();
         boolean headStuff = santa || china || hat > 0 || mask > 0;
         boolean sword=self && Config.get("cosmetics") && Config.setting("cosmetics","self")==1
            && Config.setting("cosmetics","sword")>0;
         if (wings || pet != 0 || sword) {
            ps.push();
            this.getContextModel().body.applyTransform(ps);
            int petKind = pet;
            queue.submitCustom(ps, net.minecraft.client.render.RenderLayers.entityCutoutNoCull(WHITE_TEXTURE), (entry, vc) -> {
               Matrix4f body = entry.getPositionMatrix();
               if (sword) BodyCosmetics.back(body,vc,light,time,speed);
               if (wings) BodyCosmetics.wings(body, vc, light, time, speed, sneak);
               if (petKind != 0) BodyCosmetics.pet(body, vc, petKind, light, time);
            });
            ps.pop();
         }
         if (headStuff || cape) {
            if (headStuff) {
               ps.push();
               ((PlayerEntityModel)this.getContextModel()).head.applyTransform(ps);
               if (helm) {
                  ps.scale(1.14F, 1.14F, 1.14F);
               }
               Matrix4f base = new Matrix4f(ps.peek().getPositionMatrix());
               // Seat the base just inside the outer skin layer.
               if (hat == 0) ps.translate(0.0F, -0.06875F, 0.0F);
               Matrix4f m = new Matrix4f(ps.peek().getPositionMatrix());
               final int hatKind = hat;
               final int maskKind = mask;
               queue.submitCustom(ps, net.minecraft.client.render.RenderLayers.entityCutoutNoCull(WHITE_TEXTURE), (entry, vc) -> {
                  if (hatKind > 0) {
                     hat(m, vc, hatKind, light, time, speed, lift);
                  } else if (santa) {
                     box(m, vc, -4.7F, -9.3F, -4.7F, 4.7F, -7.9F, 4.7F, 16119285, light);
                     box(m, vc, -3.9F, -12.3F, -3.9F, 3.9F, -9.3F, 3.9F, 13115947, light);
                     box(m, vc, -2.9F, -14.6F, -3.0F, 2.9F, -12.3F, 3.3F, 13115947, light);
                     box(m, vc, -2.0F, -16.2F, -1.0F, 2.0F, -14.6F, 4.6F, 13115947, light);
                     box(m, vc, -1.5F, -16.0F, 4.2F, 1.5F, -13.2F, 7.2F, 16119285, light);
                  } else if (china) {
                     cone(m, vc);
                  }
                  if (maskKind > 0) {
                     mask(base, vc, maskKind, light, time);
                  }
               });

               ps.pop();
            }

            if (cape) {
               ps.push();
               ((PlayerEntityModel)this.getContextModel()).body.applyTransform(ps);
               ps.translate(0.0F, 0.01875F, chest ? 0.2525F : 0.20625F);
               Cape.render(ps, queue, pl, light, sneak);
               ps.pop();
            }
         }
      }
   }

   private static void hat(Matrix4f m, VertexConsumer vc, int kind, int light, float t, float speed, float lift) {
      int acc = CosmeticStyle.color(1, Config.accent());
      float pulse = .5F + .5F * (float)Math.sin(t * 3.6);
      int gem = Ui.lerp(acc, 0xFFFFFF, pulse * .68F);
      int gold = 15909198;
      int dark = 1381658;
      int pink = 16751304;
      switch (kind) {
         case 10:
            for(int i=0;i<36;i++){
               Matrix4f orbit=new Matrix4f(m).rotateZ(.18F).rotateY(t*.9F+i*.174533F);
               float r=i%12==0?.85F:i%6==0?.45F:.12F;
               int color=i%12==0?new int[]{0xffbe65,0x8adfff,0xff8cac}[i/12]:gem;
               box(orbit,vc,5.8F-r,-11.4F-r,-r,5.8F+r,-11.4F+r,r,color,FULL);
            }
            break;
         case 9:
            for (int i=0;i<10;i++) {
               Matrix4f orbit=new Matrix4f(m).rotateY(t*.63F+i*.628319F);
               Matrix4f crystal=joint(orbit,0,-11.7F+.5F*(float)Math.sin(t*2.6+i*.63),5.2F).rotateZ(.7854F);
               float size=i%2==0?1.35F:.85F;
               box(crystal,vc,-size,-size,-.46F,size,size,.46F,acc,FULL);
               box(crystal,vc,-size,-size,.47F,0,size,.51F,gem,FULL);
               box(crystal,vc,-.22F,-.22F,.51F,.22F,.22F,.6F,-1,FULL);
               box(orbit,vc,-1.8F,-10.6F,4.92F,1.8F,-10.25F,5.25F,0xFFF1AB,FULL);
            }
            break;
         case 1:
            box(m, vc, -4.5F, -10.4F, -4.5F, 4.5F, -8.2F, 4.5F, gold, light);

            for (int i = 0; i < 4; i++) {
               float x = i < 2 ? -4.5F : 3.3F;
               float z = i % 2 == 0 ? -4.5F : 3.3F;
               box(m, vc, x, -13.0F, z, x + 1.2F, -10.4F, z + 1.2F, gold, light);
            }

            box(m, vc, -0.6F, -12.4F, -4.7F, 0.6F, -10.6F, -4.4F, gem, FULL);
            break;
         case 2:
            box(m, vc, -5.2F, -8.9F, -5.2F, 5.2F, -8.0F, 5.2F, dark, light);
            box(m, vc, -3.4F, -14.6F, -3.4F, 3.4F, -8.9F, 3.4F, dark, light);
            box(m, vc, -3.5F, -10.4F, -3.5F, 3.5F, -9.3F, 3.5F, gem, FULL);
            break;
         case 3:
         case 8:
            m = joint(m,0,.58F*(float)Math.sin(t*2),0).rotateY(t*.82F);
            int rim = CosmeticStyle.color(1, kind == 3 ? gold : 0xB197FF);
            if (kind == 8) {
               for (int i=0; i<4; i++) {
                  Matrix4f star = new Matrix4f(m).rotateY(i*1.5707964F);
                  star = joint(star,6.1F,-13+.7F*(float)Math.sin(i+t*3),0).rotateZ(t*1.4F);
                  box(star,vc,-.2F,-1,-.2F,.2F,1,.2F,0xFFF3AD,FULL);
                  box(star,vc,-.8F,-.2F,-.2F,.8F,.2F,.2F,0xFFF3AD,FULL);
               }
            }
            for (int i = 0; i < 16; i++) {
               float cx = (float)Math.cos((double)i * Math.PI / 8.0) * 4.8F;
               float cz = (float)Math.sin((double)i * Math.PI / 8.0) * 4.8F;
               box(m, vc, cx - 0.7F, -13.6F, cz - 0.7F, cx + 0.7F, -12.8F, cz + 0.7F, i % 4 == 0 ? 0xFFF8DF : rim, FULL);
            }
            break;
         case 4:
            for (int s = -1; s <= 1; s += 2) {
               box(m, vc, (float)s * 3.0F - 0.8F, -10.5F, -0.8F, (float)s * 3.0F + 0.8F, -8.0F, 0.8F, CosmeticStyle.color(1, 13115947), light);
               box(m, vc, (float)s * 3.8F - 0.7F, -12.6F, -0.7F, (float)s * 3.8F + 0.7F, -10.5F, 0.7F, CosmeticStyle.color(1, 13115947), light);
               box(m, vc, (float)s * 4.6F - 0.6F, -14.2F, -0.6F, (float)s * 4.6F + 0.6F, -12.6F, 0.6F, gem, FULL);
            }
            break;
         case 5:
            for (int side=-1; side<=1; side+=2) {
               float twitch = (float)Math.pow(Math.max(0, Math.sin(t*2.4+side*.64)), 18);
               Matrix4f ear = joint(m, side*2.55F,-8.1F,0)
                  .rotateZ(side*(.31F*twitch + .07F*speed*(float)Math.sin(t*11)))
                  .rotateX(-.33F*speed).translate(-side*2.55F/16,8.1F/16,0);
               // Stepped silhouette with a pink inset on the front only.
               for (int row = 0; row < 5; row++) {
                  float center = side * (2.55F + row * 0.23F);
                  float half = 1.65F - row * 0.30F;
                  float y = -8.1F - row * 0.85F;
                  box(ear, vc, center - half, y - 0.85F, -1.25F, center + half, y, 0.65F, acc, light);
                  if (row < 3) {
                     float inner = half - 0.56F;
                     box(ear, vc, center - inner, y - 0.85F, -1.31F, center + inner, y, -1.25F, pink, light);
                  }
               }
            }
            break;
         case 6:
            for (int side=-1;side<=1;side+=2) {
               float bounce = (.06F + speed*.15F)*(float)Math.sin(t*9+side*.4) + lift*.62F;
               Matrix4f ear = joint(m,side*2.15F,-8,0).rotateX(bounce-.16F).rotateZ(side*(.1F+.13F*bounce));
               box(ear,vc,-.95F,-6.9F,-.62F,.95F,.1F,.62F,WHITE,light);
               box(ear,vc,-.62F,-7.55F,-.54F,.62F,-6.9F,.54F,WHITE,light);
               box(ear,vc,-.45F,-6.44F,-.68F,.45F,-.82F,-.62F,CosmeticStyle.color(1,pink),light);
            }
            break;
         case 7:
            box(m,vc,-4.9F,-9.25F,-.95F,4.9F,-8.5F,.95F,dark,light);
            for (int side=-1;side<=1;side+=2) {
               Matrix4f cup = new Matrix4f(m).scale(side,1,1);
               int led = CosmeticStyle.color(1,Fx.hsv((t*.22F+side*.12F)%1F,.74F,1));
               box(cup,vc,4.46F,-8.6F,-.8F,5.12F,-4.1F,.8F,dark,light);
               box(cup,vc,4.43F,-5.83F,-2,6.15F,-1.65F,2,0x28243B,light);
               box(cup,vc,6.15F,-5.4F,-1.55F,6.38F,-2.08F,1.55F,led,FULL);
               box(cup,vc,6.38F,-4.9F,-1.1F,6.5F,-2.58F,1.1F,dark,light);
               for(int k=-1;k<=1;k++){
                  float height=.4F+(Media.playing()?1.36F:.72F)*(.5F+.5F*(float)Math.sin(8*t+k*2));
                  box(cup,vc,6.5F,-2.89F-height,k*.56F-.14F,6.6F,-2.89F,k*.56F+.14F,led,FULL);
               }
               box(cup,vc,4.9F,-5.52F,-2.1F,5.6F,-2.05F,-2,led,FULL);
            }
            break;
      }
   }

   private static void mask(Matrix4f m, VertexConsumer vc, int kind, int light, float t) {
      int acc = CosmeticStyle.color(2, Config.accent());
      int shine = Ui.lerp(acc,0xFFFFFF,.32F+.3F*(float)Math.sin(t*4));
      int dark = 1776418;
      switch (kind) {
         case 1:
            box(m, vc, -5.3F, -5.8F, -5.5F, 5.3F, -3.2F, -4.9F, 1052696, light);
            box(m, vc, -5.3F, -4.9F, -5.6F, 5.3F, -4.2F, -5.45F, acc, FULL);
            float scan = 4.6F*(float)Math.sin(t*2.5);
            box(m,vc,scan-.45F,-4.92F,-5.66F,scan+.45F,-4.18F,-5.6F,0xFFFFFF,FULL);
            break;
         case 2:
            box(m, vc, -5.3F, -7.6F, -5.3F, 5.3F, -5.7F, 5.3F, dark, light);
            box(m, vc, -1.0F, -7.2F, 5.3F, 1.0F, -6.0F, 8.0F, dark, light);
            box(m,vc,-1.4F,-7.12F,-5.4F,1.4F,-6.2F,-5.3F,shine,FULL);
            box(m, vc, -5.2F, -2.8F, -5.2F, 5.2F, 0.4F, 5.2F, dark, light);
            break;
         case 4:
            for(int sign:new int[]{-1,1}){
               Matrix4f face=new Matrix4f(m).scale(sign,1,1);
               int red=CosmeticStyle.color(2,0xe63257);
               box(face,vc,0,-7.6F,-5.3F,4.3F,-2,-4.6F,0xfff6df,light);
               box(face,vc,0,-2,-5.3F,2.6F,-.5F,-4.65F,0xfff6df,light);
               for(int i=0;i<3;i++){
                  box(face,vc,1.65F+i*.54F,-8.4F-i,-5.22F,4.3F-i*.21F,-7.55F,-4.7F,0xfff6df,light);
                  box(face,vc,1.1F+i*.8F,-4.45F-i*.44F,-5.52F,2+i*.8F,-3.85F-i*.44F,-5.29F,dark,light);
                  box(face,vc,2.1F+i*.55F,-3.2F-i*.37F,-5.48F,2.8F+i*.55F,-2.8F-i*.37F,-5.3F,red,FULL);
               }
               box(face,vc,3,-9.05F,-5.36F,3.73F,-7.1F,-5.22F,red,FULL);
               box(face,vc,0,-6.88F,-5.4F,.51F,-5.21F,-5.28F,red,FULL);
               box(face,vc,0,-2.5F,-5.6F,.7F,-1.9F,-5.3F,dark,light);
            }
            break;
         default:
            box(m, vc, -4.6F, -7.8F, -5.6F, 4.6F, -0.6F, -4.9F, 13115947, light);
            box(m, vc, -3.4F, -5.4F, -5.7F, -1.4F, -4.4F, -5.6F, shine, FULL);
            box(m, vc, 1.4F, -5.4F, -5.7F, 3.4F, -4.4F, -5.6F, shine, FULL);
            box(m, vc, -3.4F, -2.8F, -5.8F, 3.4F, -1.6F, -5.7F, 16119285, light);
            box(m, vc, -3.4F, -9.6F, -5.2F, -2.2F, -7.8F, -4.0F, 13115947, light);
            box(m, vc, 2.2F, -9.6F, -5.2F, 3.4F, -7.8F, -4.0F, 13115947, light);
      }
   }

   private static void cone(Matrix4f m, VertexConsumer vc) {
      int mode = Config.setting("chinahat", "color");
      float sc = (float)Config.setting("chinahat", "size") / 10.0F;
      double time = (double)(System.currentTimeMillis() % 1000000L) / 1000.0;
      int n = 28;
      float rad = 0.575F * sc;
      float yb = -0.53125F;
      float ya = yb - 0.3625F * sc;
      int full = 15728880;
      int top = Ui.lerp(Config.accent(), -1, 0.55F);

      for (int k = 0; k < n; k++) {
         double u0 = (double)k / (double)n;
         double u1 = (double)(k + 1) / (double)n;
         int c0 = hat(mode, u0, time);
         int c1 = hat(mode, u1, time);
         float x0 = (float)Math.cos(u0 * 2.0 * Math.PI) * rad;
         float z0 = (float)Math.sin(u0 * 2.0 * Math.PI) * rad;
         float x1 = (float)Math.cos(u1 * 2.0 * Math.PI) * rad;
         float z1 = (float)Math.sin(u1 * 2.0 * Math.PI) * rad;
         vert(m, vc, 0.0F, ya, 0.0F, top, full);
         vert(m, vc, x0, yb, z0, c0, full);
         vert(m, vc, x1, yb, z1, c1, full);
         vert(m, vc, x1, yb, z1, c1, full);
      }
   }

   private static int hat(int mode, double u, double time) {
      return mode == 1
         ? Fx.hsv((float)(u + time * 0.15), 0.55F, 1.0F)
         : Ui.lerp(Config.accent(), Config.accent2(), (float)(0.5 + 0.5 * Math.sin(u * 12.566 + time * 2.0)));
   }

   private static void vert(Matrix4f m, VertexConsumer vc, float x, float y, float z, int rgb, int light) {
      vc.vertex(m, x, y, z).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255).texture(0.5F, 0.5F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
   }

   static void box(Matrix4f m, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int light) {
      x0 /= 16.0F;
      y0 /= 16.0F;
      z0 /= 16.0F;
      x1 /= 16.0F;
      y1 /= 16.0F;
      z1 /= 16.0F;
      face(m, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, rgb, 1.0F, light);
      face(m, vc, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, rgb, 0.55F, light);
      face(m, vc, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, rgb, 0.85F, light);
      face(m, vc, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, rgb, 0.8F, light);
      face(m, vc, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, rgb, 0.7F, light);
      face(m, vc, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, rgb, 0.7F, light);
   }

   private static void face(
      Matrix4f m,
      VertexConsumer vc,
      float ax,
      float ay,
      float az,
      float bx,
      float by,
      float bz,
      float cx,
      float cy,
      float cz,
      float dx,
      float dy,
      float dz,
      int rgb,
      float shade,
      int light
   ) {
      int r = (int)((float)(rgb >> 16 & 0xFF) * shade);
      int g = (int)((float)(rgb >> 8 & 0xFF) * shade);
      int b = (int)((float)(rgb & 0xFF) * shade);
      vc.vertex(m, ax, ay, az).color(r, g, b, 255).texture(0.5F, 0.5F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
      vc.vertex(m, bx, by, bz).color(r, g, b, 255).texture(0.5F, 0.5F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
      vc.vertex(m, cx, cy, cz).color(r, g, b, 255).texture(0.5F, 0.5F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
      vc.vertex(m, dx, dy, dz).color(r, g, b, 255).texture(0.5F, 0.5F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
   }
}
