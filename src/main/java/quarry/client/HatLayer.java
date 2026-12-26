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
   private static final net.minecraft.util.Identifier WEAVE_TEXTURE =
      net.minecraft.util.Identifier.of("quarry_client", "textures/gui/cosmetic/weave.png");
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
         float rawSpeed = (float)Math.min(1, Math.hypot(pl.getX()-pl.lastX, pl.getZ()-pl.lastZ)*3);
         float rawLift = (float)Math.clamp(pl.getVelocity().y, -.65, .65);
         BodyCosmetics.Motion motion=BodyCosmetics.motion(pl);
         motion.update(time,rawSpeed,rawLift);
         float speed=motion.speed,lift=motion.lift;
         boolean sneak = pl.isInSneakingPose();
         Outfit look=self?Outfit.local():Presence.outfit(pl.getName().getString());
         boolean santa = look.hat()==0 && look.piece(0)==0 && Config.get("christmas") && Config.setting("christmas", self ? "hat_self" : "hat_others") == 1;
         boolean china = !santa && look.hat()==0 && look.piece(0)==0 && Config.get("chinahat") && Config.setting("chinahat", self ? "self" : "others") == 1;
         int hat=look.hat(),mask=look.mask();
         boolean cape=look.cape()>0;
         boolean helm = !pl.getEquippedStack(EquipmentSlot.HEAD).isEmpty();
         boolean chest = !pl.getEquippedStack(EquipmentSlot.CHEST).isEmpty();
         float reaction=Config.get("petreact")?(float)(sneak?.18:-Math.abs(lift)*.72-.21*Math.sin(Math.PI*pl.getHandSwingProgress(1F))):0;
         if(!BetaSystem.safe && look.mascot()==0 && look.collection()!=0)CollectionFX.draw(ps,queue,getContextModel(),time,light,speed>.1F,sneak,look,reaction);
         if(look.mascot()>0){
            Mascots.draw(ps,queue,this.getContextModel(),look,time,light,chest,helm);
            return;
         }
         // Attach Halo to the crown in body space. Looking up or down must not put it through the face.
         if(hat==3){
            ps.push();
            var head=this.getContextModel().head;
            ps.translate(head.originX/16F,head.originY/16F,head.originZ/16F);
            if(helm)ps.translate(0,-.048F,0);
            queue.submitCustom(ps,net.minecraft.client.render.RenderLayers.entityCutoutNoCull(WEAVE_TEXTURE),
               (entry,v)->Atelier.halo(entry.getPositionMatrix(),v,time,look.halo()));
            queue.submitCustom(ps,net.minecraft.client.render.RenderLayers.entityTranslucent(WEAVE_TEXTURE),
               (entry,v)->Atelier.bloom(entry.getPositionMatrix(),v,time,look.halo()));
            ps.pop();
         }
         boolean headStuff = santa || china || (hat>0 && hat!=3) || mask>0;
         boolean liquid=self && Config.get("auroraarmor") && !(Config.get("hitcolor") && Config.setting("hitcolor","fullbody")==1 && Fx.tintFor(pl)!=0);
         boolean shards=self && Config.get("crystalwings");
         if(look.wrist()>0 || self && Stage.festive())Yule.arms(ps,queue,getContextModel(),look,time,self&&Stage.festive());
         if(look.wear()>=5 || liquid)Runway.draw(ps,queue,this.getContextModel(),pl,look,light,time,chest,liquid);
         boolean buddy=self && Config.get("flightpet");
         if (buddy || shards || look.wings()>0 || look.pet()>0 || look.back()>0 || look.wear()>0) {
            ps.push();
            this.getContextModel().body.applyTransform(ps);
            queue.submitCustom(ps, net.minecraft.client.render.RenderLayers.entityCutoutNoCull(WEAVE_TEXTURE), (entry, vc) -> {
               Matrix4f body = entry.getPositionMatrix();
               if(look.wear()>0 && look.wear()<5) Atelier.wear(body,vc,light,time,speed,chest,look);
               if(look.back()>0) BodyCosmetics.back(body,vc,light,time,speed,look,motion);
               if(shards)BodyCosmetics.crystals(body,vc,time,speed,look);
               else if(look.wings()>0) BodyCosmetics.wings(body,vc,light,time,speed,sneak,look,motion);
               if(reaction!=0)body=new Matrix4f(body).translate(0,reaction,0).rotateZ(.24f*reaction);
               if(buddy)BodyCosmetics.pet(body,vc,1,light,time,look);
               else if(look.pet()>0) BodyCosmetics.pet(body,vc,look.pet(),light,time,look);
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
               queue.submitCustom(ps, net.minecraft.client.render.RenderLayers.entityCutoutNoCull(WEAVE_TEXTURE), (entry, vc) -> {
                  if (hatKind > 0 && hatKind!=3) {
                     hat(m, vc, hatKind, light, time, speed, lift,look);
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
                     Atelier.mask(base,vc,light,time,look);
                  }
               });

               ps.pop();
            }

            if (cape) {
               ps.push();
               ((PlayerEntityModel)this.getContextModel()).body.applyTransform(ps);
               ps.translate(0.0F, 0.01875F, chest ? 0.2525F : 0.20625F);
               Cape.render(ps, queue, pl, light, sneak,look);
               ps.pop();
            }
         }
      }
   }

   private static void hat(Matrix4f m, VertexConsumer vc, int kind, int light, float t, float speed, float lift,Outfit look) {
      if(kind>=17)Yule.hat(m,vc,t,look);
      else if(kind>=13)Solstice.hat(m,vc,t,look);
      else if(kind==11 || kind==12)Atelier.hat(m,vc,light,t,look);
      else Silk.hat(m,vc,kind,light,t,speed,lift,look);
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

   static void vert(Matrix4f m, VertexConsumer vc, float x, float y, float z, int rgb, int light) {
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
      vc.vertex(m, ax, ay, az).color(r, g, b, 255).texture(.03F,.03F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
      vc.vertex(m, bx, by, bz).color(r, g, b, 255).texture(.97F,.03F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
      vc.vertex(m, cx, cy, cz).color(r, g, b, 255).texture(.97F,.97F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
      vc.vertex(m, dx, dy, dz).color(r, g, b, 255).texture(.03F,.97F)
         .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(0.0F, 1.0F, 0.0F);
   }
}
