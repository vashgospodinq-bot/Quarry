package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Crosshair {
   private static String lastHp = "";
   private static int lastHpCol = -1;
   private static final Smooth HPV = new Smooth();
   private static final Smooth GAP = new Smooth();
   private static final Smooth RED = new Smooth();
   private static final Smooth ATK = new Smooth();

   public static void render(DrawContext ctx, MinecraftClient mc) {
      if(Config.get("reticlelab")){LabScreen.reticle(ctx,mc);return;}
      if ((Config.get("crosshair")||Config.get("adaptiveaim")) && mc.player != null && mc.currentScreen == null) {
         if (mc.options.getPerspective().isFirstPerson() && !mc.player.isSpectator()) {
            int k = (int)Math.max(1L, Math.round(mc.getWindow().getScaleFactor()));
            int cx = ctx.getScaledWindowWidth() * k / 2;
            int cy = ctx.getScaledWindowHeight() * k / 2;
            int style = Config.setting("crosshair", "style");
            int len = Config.setting("crosshair", "size") * k / 2 + 2;
            int gap = Config.setting("crosshair", "gap") * k / 2;
            if(Config.get("adaptiveaim")){
               var item=mc.player.getMainHandStack();
               if(item.isOf(net.minecraft.item.Items.BOW)||item.isOf(net.minecraft.item.Items.CROSSBOW)){
                  style=2;gap=k*(10-Math.min(8,mc.player.getItemUseTime()/2));
               }else if(item.isOf(net.minecraft.item.Items.TRIDENT)){style=3;len=6*k;gap=2*k;}
               else if(item.isIn(net.minecraft.registry.tag.ItemTags.SWORDS)){style=0;gap=3*k;}
               else {style=1;len=2*k;gap=k;}
            }
            int th = Config.setting("crosshair", "thickness");
            boolean outline = Config.setting("crosshair", "outline") == 1;
            float move = 0.0F;
            if (Config.setting("crosshair", "dynamic") == 1) {
               Vec3d v = mc.player.getVelocity();
               move = (float)Math.min(1.0, Math.sqrt(v.x * v.x + v.z * v.z) * 6.0);
            }

            if(Config.setting("crosshair","dynamic")==1)move=Math.max(move,1-mc.player.getAttackCooldownProgress(0F));
            gap += Math.round(GAP.to(move, 10.0F) * 3.0F * (float)k);
            int c = Config.setting("crosshair", "color");
            int col = c == 1
               ? -1
               : (c == 2 ? -41892 : (c == 3 ? Fx.hsv((float)((double)(System.currentTimeMillis() % 6000L) / 6000.0), 0.6F, 1.0F) : Config.accent()));
            boolean over = Config.setting("crosshair", "target") == 1 && mc.targetedEntity instanceof LivingEntity;
            col = Ui.lerp(col, -41892, RED.to(over ? 1.0F : 0.0F, 14.0F));
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().scale(1.0F / (float)k, 1.0F / (float)k);
            if (outline) {
               shape(ctx, cx, cy, style, len, gap, th, -1342177280, 1);
            }

            shape(ctx, cx, cy, style, len, gap, th, col, 0);
            ctx.getMatrices().popMatrix();
         }
      }
   }

   public static void targetHealth(DrawContext ctx, MinecraftClient mc) {
      LivingEntity var10000;
      label53: {
         if (mc.targetedEntity instanceof LivingEntity l && l.isAlive()) {
            var10000 = l;
            break label53;
         }

         var10000 = null;
      }

      LivingEntity le = var10000;
      boolean on = Config.get("crosshairhp") && le != null && mc.currentScreen == null && mc.options.getPerspective().isFirstPerson();
      if (on) {
         float hp = le.getHealth();
         float max = Math.max(1.0F, le.getMaxHealth());
         float fr = hp / max;
         lastHp = (hp % 1.0F == 0.0F ? String.valueOf((int)hp) : String.format("%.1f", hp)) + " / " + (int)max;
         lastHpCol = fr > 0.5F ? -8593270 : (fr > 0.25F ? -14249 : -38037);
      }

      float p = HPV.to(on ? 1.0F : 0.0F, 14.0F);
      if (!(p <= 0.01F) && !lastHp.isEmpty()) {
         Ui.GA = p;
         int w = Ui.width(mc.textRenderer, lastHp, true);
         Ui.text(
            ctx,
            mc.textRenderer,
            lastHp,
            ctx.getScaledWindowWidth() / 2 - w / 2,
            ctx.getScaledWindowHeight() / 2 + 12 + Math.round((1.0F - p) * 4.0F),
            lastHpCol,
            1.0F,
            true,
            true
         );
         Ui.GA = 1.0F;
      }
   }

   public static void attack(DrawContext ctx, MinecraftClient mc) {
      if (mc.player != null && mc.currentScreen == null && mc.options.getPerspective().isFirstPerson() && !mc.player.isSpectator()) {
         boolean on = Config.get("attackind");
         float f = Math.min(1.0F, mc.player.getAttackCooldownProgress(0.0F));
         float vis = ATK.to(on && f < 0.995F ? 1.0F : 0.0F, 12.0F);
         if (!(vis < 0.02F)) {
            int k = (int)Math.max(1L, Math.round(mc.getWindow().getScaleFactor()));
            int cx = ctx.getScaledWindowWidth() * k / 2;
            int cy = ctx.getScaledWindowHeight() * k / 2;
            int rad = Config.setting("attackind", "size") * k;
            int col = Config.accent();
            Ui.GA = vis;
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().scale(1.0F / (float)k, 1.0F / (float)k);
            int th = Math.max(2, k);
            if (Config.setting("attackind", "style") == 0) {
               int n = 72;

               for (int i = 0; i < n; i++) {
                  double a = (-Math.PI / 2) + (double)(i * 2) * Math.PI / (double)n;
                  int px = cx + (int)Math.round(Math.cos(a) * (double)rad);
                  int py = cy + (int)Math.round(Math.sin(a) * (double)rad);
                  Ui.fill(ctx, px, py, px + th, py + th, (float)i < f * (float)n ? col : 1090519039);
               }
            } else {
               int w = rad * 2;
               int y = cy + rad + 4 * k;
               Ui.fill(ctx, cx - rad, y, cx + rad, y + th, 1090519039);
               Ui.fill(ctx, cx - rad, y, cx - rad + Math.round((float)w * f), y + th, col);
            }

            ctx.getMatrices().popMatrix();
            Ui.GA = 1.0F;
         }
      }
   }

   private static void r(DrawContext g, int x1, int y1, int x2, int y2, int col, int pad) {
      Ui.fill(g, x1 - pad, y1 - pad, x2 + pad, y2 + pad, col);
   }

   private static void shape(DrawContext g, int cx, int cy, int style, int len, int gap, int t, int col, int pad) {
      int h = t / 2;
      int h2 = t - h;
      switch (style) {
         case 1:
            r(g, cx - len / 3 - h, cy - len / 3 - h, cx + len / 3 + h2, cy + len / 3 + h2, col, pad);
            break;
         case 2: {
            int rad = len + gap;

            for (int i = 0; i < 72; i++) {
               double a = (double)i * Math.PI / 36.0;
               int px = cx + (int)Math.round(Math.cos(a) * (double)rad);
               int py = cy + (int)Math.round(Math.sin(a) * (double)rad);
               r(g, px - h, py - h, px + h2, py + h2, col, pad);
            }
            break;
         }
         case 3: {
            int rad = len + gap;
            r(g, cx - rad, cy - rad - h, cx + rad + h2, cy - rad + h2, col, pad);
            r(g, cx - rad, cy + rad - h, cx + rad + h2, cy + rad + h2, col, pad);
            r(g, cx - rad - h, cy - rad, cx - rad + h2, cy + rad, col, pad);
            r(g, cx + rad - h, cy - rad, cx + rad + h2, cy + rad, col, pad);
            break;
         }
         case 4: {
            int rad = len + gap;

            for (int i = 0; i <= rad; i++) {
               r(g, cx + i - h, cy - rad + i - h, cx + i + h2, cy - rad + i + h2, col, pad);
               r(g, cx - i - h, cy - rad + i - h, cx - i + h2, cy - rad + i + h2, col, pad);
               r(g, cx + i - h, cy + rad - i - h, cx + i + h2, cy + rad - i + h2, col, pad);
               r(g, cx - i - h, cy + rad - i - h, cx - i + h2, cy + rad - i + h2, col, pad);
            }
            break;
         }
         default:
            r(g, cx - gap - len, cy - h, cx - gap, cy + h2, col, pad);
            r(g, cx + gap, cy - h, cx + gap + len, cy + h2, col, pad);
            r(g, cx - h, cy - gap - len, cx + h2, cy - gap, col, pad);
            r(g, cx - h, cy + gap, cx + h2, cy + gap + len, col, pad);
      }
   }
}
