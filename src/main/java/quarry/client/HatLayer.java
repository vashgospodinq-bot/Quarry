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
import net.minecraft.util.math.RotationAxis;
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
         boolean self = mc.player != null && mc.player.squaredDistanceTo(state.x, state.y, state.z) < 0.3;
         boolean santa = Config.get("christmas") && Config.setting("christmas", self ? "hat_self" : "hat_others") == 1;
         boolean china = !santa && Config.get("chinahat") && Config.setting("chinahat", self ? "self" : "others") == 1;
         int hat = 0;
         int mask = 0;
         boolean cape = false;
         if (Config.get("cosmetics")
            && (self ? Config.setting("cosmetics", "self") == 1 : Config.setting("cosmetics", "others") == 1 && Presence.isUser(nameAt(mc, state)))) {
            hat = Config.setting("cosmetics", "hat");
            mask = Config.setting("cosmetics", "mask");
            cape = Config.setting("cosmetics", "cape") == 1;
         }

         PlayerEntity pl = findPlayer(mc, state);
         boolean helm = pl != null && !pl.getEquippedStack(EquipmentSlot.HEAD).isEmpty();
         boolean chest = pl != null && !pl.getEquippedStack(EquipmentSlot.CHEST).isEmpty();
         boolean headStuff = santa || china || hat > 0 || mask > 0;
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
                     hat(m, vc, hatKind, light);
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
                     mask(base, vc, maskKind, light);
                  }
               });

               ps.pop();
            }

            if (cape) {
               ps.push();
               ((PlayerEntityModel)this.getContextModel()).body.applyTransform(ps);
               ps.translate(0.0F, 0.01875F, chest ? 0.2525F : 0.20625F);
               if (pl != null) {
                  Cape.render(ps, queue, pl, light, pl.isInSneakingPose());
               }
               ps.pop();
            }
         }
      }
   }

   private static PlayerEntity findPlayer(MinecraftClient mc, PlayerEntityRenderState state) {
      if (mc.world == null) {
         return null;
      } else {
         for (PlayerEntity p : mc.world.getPlayers()) {
            if (p.squaredDistanceTo(state.x, state.y, state.z) < 0.4) {
               return p;
            }
         }

         return null;
      }
   }

   private static String nameAt(MinecraftClient mc, PlayerEntityRenderState state) {
      if (mc.world == null) {
         return "";
      } else {
         for (PlayerEntity p : mc.world.getPlayers()) {
            if (p.squaredDistanceTo(state.x, state.y, state.z) < 0.4) {
               return p.getName().getString();
            }
         }

         return "";
      }
   }

   private static void hat(Matrix4f m, VertexConsumer vc, int kind, int light) {
      int acc = Config.accent() & 16777215;
      int gold = 15909198;
      int dark = 1381658;
      int pink = 16751304;
      switch (kind) {
         case 1:
            box(m, vc, -4.5F, -10.4F, -4.5F, 4.5F, -8.2F, 4.5F, gold, light);

            for (int i = 0; i < 4; i++) {
               float x = i < 2 ? -4.5F : 3.3F;
               float z = i % 2 == 0 ? -4.5F : 3.3F;
               box(m, vc, x, -13.0F, z, x + 1.2F, -10.4F, z + 1.2F, gold, light);
            }

            box(m, vc, -0.6F, -12.4F, -4.7F, 0.6F, -10.6F, -4.4F, acc, light);
            break;
         case 2:
            box(m, vc, -5.2F, -8.9F, -5.2F, 5.2F, -8.0F, 5.2F, dark, light);
            box(m, vc, -3.4F, -14.6F, -3.4F, 3.4F, -8.9F, 3.4F, dark, light);
            box(m, vc, -3.5F, -10.4F, -3.5F, 3.5F, -9.3F, 3.5F, acc, light);
            break;
         case 3:
            for (int i = 0; i < 16; i++) {
               float cx = (float)Math.cos((double)i * Math.PI / 8.0) * 4.8F;
               float cz = (float)Math.sin((double)i * Math.PI / 8.0) * 4.8F;
               box(m, vc, cx - 0.7F, -13.6F, cz - 0.7F, cx + 0.7F, -12.8F, cz + 0.7F, gold, light);
            }
            break;
         case 4:
            for (int s = -1; s <= 1; s += 2) {
               box(m, vc, (float)s * 3.0F - 0.8F, -10.5F, -0.8F, (float)s * 3.0F + 0.8F, -8.0F, 0.8F, 13115947, light);
               box(m, vc, (float)s * 3.8F - 0.7F, -12.6F, -0.7F, (float)s * 3.8F + 0.7F, -10.5F, 0.7F, 13115947, light);
               box(m, vc, (float)s * 4.6F - 0.6F, -14.2F, -0.6F, (float)s * 4.6F + 0.6F, -12.6F, 0.6F, 16119285, light);
            }
            break;
         case 5:
            for (int side : new int[]{-1, 1}) {
               // Stepped silhouette with a pink inset on the front only.
               for (int row = 0; row < 5; row++) {
                  float center = side * (2.55F + row * 0.23F);
                  float half = 1.65F - row * 0.30F;
                  float y = -8.1F - row * 0.85F;
                  box(m, vc, center - half, y - 0.85F, -1.25F, center + half, y, 0.65F, acc, light);
                  if (row < 3) {
                     float inner = half - 0.56F;
                     box(m, vc, center - inner, y - 0.85F, -1.31F, center + inner, y, -1.25F, pink, light);
                  }
               }
            }
            break;
         default:
            for (int s = -1; s <= 1; s += 2) {
               box(m, vc, (float)s * 2.2F - 0.9F, -15.5F, -0.6F, (float)s * 2.2F + 0.9F, -8.0F, 0.6F, 16119285, light);
               box(m, vc, (float)s * 2.2F - 0.4F, -14.5F, -0.7F, (float)s * 2.2F + 0.4F, -9.0F, -0.5F, pink, light);
            }
      }
   }

   private static void mask(Matrix4f m, VertexConsumer vc, int kind, int light) {
      int acc = Config.accent() & 16777215;
      int dark = 1776418;
      switch (kind) {
         case 1:
            box(m, vc, -5.3F, -5.8F, -5.5F, 5.3F, -3.2F, -4.9F, 1052696, light);
            box(m, vc, -5.3F, -4.9F, -5.6F, 5.3F, -4.2F, -5.45F, acc, light);
            break;
         case 2:
            box(m, vc, -5.3F, -7.6F, -5.3F, 5.3F, -5.7F, 5.3F, dark, light);
            box(m, vc, -1.0F, -7.2F, 5.3F, 1.0F, -6.0F, 8.0F, dark, light);
            box(m, vc, -5.2F, -2.8F, -5.2F, 5.2F, 0.4F, 5.2F, dark, light);
            break;
         default:
            box(m, vc, -4.6F, -7.8F, -5.6F, 4.6F, -0.6F, -4.9F, 13115947, light);
            box(m, vc, -3.4F, -5.4F, -5.7F, -1.4F, -4.4F, -5.6F, 1381658, light);
            box(m, vc, 1.4F, -5.4F, -5.7F, 3.4F, -4.4F, -5.6F, 1381658, light);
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

   private static void box(Matrix4f m, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int light) {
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
