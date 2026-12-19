package quarry.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public class Nametags {
   private static final Matrix4f MV = new Matrix4f();
   private static final Matrix4f PRJ = new Matrix4f();
   private static Vec3d cam = Vec3d.ZERO;
   private static float partial = 0.0F;
   private static boolean ok = false;
   private static final Map<Integer, Smooth> HP = new HashMap<>();
   private static final Map<Integer, Float> LAST_HP = new HashMap<>();
   private static final List<Nametags.Floater> FLOATERS = new ArrayList<>();
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final ArrayDeque<double[]> DMG = new ArrayDeque<>();
   public static float dmgTotal = 0.0F;
   private static long dmgLast = 0L;

   private static void addDamage(float d) {
      long now = System.currentTimeMillis();
      if (now - dmgLast > 6000L) {
         dmgTotal = 0.0F;
         DMG.clear();
      }

      dmgLast = now;
      dmgTotal += d;
      DMG.addLast(new double[]{(double)now, (double)d});
   }

   public static float dps() {
      long now = System.currentTimeMillis();
      DMG.removeIf(e -> (double)now - e[0] > 3000.0);
      float sum = 0.0F;

      for (double[] e : DMG) {
         sum += (float)e[1];
      }

      return sum / 3.0F;
   }

   public static boolean damageActive() {
      return System.currentTimeMillis() - dmgLast < 6000L && dmgTotal > 0.0F;
   }

   public static void addFloater(String text, LivingEntity e, int color) {
      if (FLOATERS.size() < 30) {
         FLOATERS.add(
            new Nametags.Floater(
               text, e.getX(), e.getY() + (double)e.getHeight() * 1.05, e.getZ(), 0.0, System.currentTimeMillis(), color
            )
         );
      }
   }

   public static void init() {
      WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
         net.minecraft.client.render.Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
         MV.identity().rotate(camera.getRotation().conjugate(new org.joml.Quaternionf()));
         PRJ.set(MinecraftClient.getInstance().gameRenderer.getBasicProjectionMatrix(QuarryClient.worldFov));
         cam = net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
         partial = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
         ok = true;
      });
   }

   public static float[] project(double x, double y, double z, int guiW, int guiH) {
      if (!ok) {
         return null;
      } else {
         Vector4f v = new Vector4f((float)(x - cam.x), (float)(y - cam.y), (float)(z - cam.z), 1.0F);
         MV.transform(v);
         PRJ.transform(v);
         if (v.w <= 0.05F) {
            return null;
         } else {
            float nx = v.x / v.w;
            float ny = v.y / v.w;
            return !(Math.abs(nx) > 1.6F) && !(Math.abs(ny) > 1.6F)
               ? new float[]{(nx * 0.5F + 0.5F) * (float)guiW, (0.5F - ny * 0.5F) * (float)guiH, v.w}
               : null;
         }
      }
   }

   public static double[] pos(LivingEntity e) {
      return new double[]{
         MathHelper.lerp((double)partial, e.lastX, e.getX()),
         MathHelper.lerp((double)partial, e.lastY, e.getY()),
         MathHelper.lerp((double)partial, e.lastZ, e.getZ())
      };
   }

   public static void tick(MinecraftClient mc) {
      if (mc.world != null && mc.player != null) {
         boolean num = Config.get("dmgnum");
         boolean track = Config.get("dmgtracker");
         if (!num && !track) {
            LAST_HP.clear();
         } else {
            double range = num ? (double)Config.setting("dmgnum", "range") : 24.0;
            Set<Integer> seen = new HashSet<>();

            for (Entity en : mc.world.getEntities()) {
               if (en instanceof LivingEntity) {
                  LivingEntity le = (LivingEntity)en;
                  if (le != mc.player && le.isAlive() && !(le.squaredDistanceTo(mc.player) > range * range)) {
                     seen.add(le.getId());
                     float hp = le.getHealth();
                     Float prev = LAST_HP.put(le.getId(), hp);
                     if (prev != null && prev - hp >= 0.5F && track && le == Combat.target) {
                        addDamage(prev - hp);
                     }

                     if (prev != null && prev - hp >= 0.5F && num && FLOATERS.size() < 30) {
                        String t = (prev - hp) % 1.0F == 0.0F ? "-" + (int)(prev - hp) : String.format("-%.1f", prev - hp);
                        double r = mc.world.getRandom().nextDouble() - 0.5;
                        FLOATERS.add(
                           new Nametags.Floater(
                              t,
                              le.getX(),
                              le.getY() + (double)le.getHeight() * 0.85,
                              le.getZ(),
                              r * 0.8,
                              System.currentTimeMillis(),
                              -41892
                           )
                        );
                     }
                  }
               }
            }

            LAST_HP.keySet().retainAll(seen);
            HP.keySet().retainAll(seen);
         }
      } else {
         FLOATERS.clear();
         LAST_HP.clear();
      }
   }

   public static void render(DrawContext ctx, MinecraftClient mc) {
      if (mc.world != null && mc.player != null) {
         TextRenderer font = mc.textRenderer;
         int sw = ctx.getScaledWindowWidth();
         int sh = ctx.getScaledWindowHeight();
         if (Config.get("nametags")) {
            tags(ctx, mc, font, sw, sh);
         }

         if (Config.get("dmgnum") || Config.get("crit")) {
            floaters(ctx, font, sw, sh);
         }
      }
   }

   private static void tags(DrawContext ctx, MinecraftClient mc, TextRenderer font, int sw, int sh) {
      double range = (double)Config.setting("nametags", "range");
      boolean own = Config.setting("nametags", "self") == 1 && !mc.options.getPerspective().isFirstPerson();
      List<Nametags.Tag> list = new ArrayList<>();

      for (PlayerEntity p : mc.world.getPlayers()) {
         if ((p != mc.player || own) && !p.isSpectator() && !p.isInvisibleTo(mc.player)) {
            double d = Math.sqrt(p.squaredDistanceTo(mc.player));
            if (!(d > range)) {
               double[] q = pos(p);
               float[] s = project(q[0], q[1] + (double)p.getHeight() + 0.42, q[2], sw, sh);
               if (s != null) {
                  list.add(new Nametags.Tag(p, (double)s[0], (double)s[1], d));
               }
            }
         }
      }

      list.sort((a, b) -> Double.compare(b.dist(), a.dist()));

      for (Nametags.Tag t : list) {
         drawTag(ctx, font, t);
      }
   }

   private static void drawTag(DrawContext ctx, TextRenderer font, Nametags.Tag t) {
      PlayerEntity p = t.p();
      float size = (float)Config.setting("nametags", "size") / 100.0F;
      if (Config.setting("nametags", "scaling") == 1) {
         size *= Math.max(0.55F, Math.min(1.1F, 1.2F - (float)t.dist() * 0.011F));
      }

      boolean bar = Config.setting("nametags", "health") == 1;
      boolean items = Config.setting("nametags", "items") == 1;
      int acc = Config.accent();
      String name = Ui.trim(font, p.getDisplayName().getString(), 190);
      float hp = p.getHealth();
      float max = Math.max(1.0F, p.getMaxHealth());
      float frac = Math.max(0.0F, Math.min(1.0F, hp / max));
      float shown = HP.computeIfAbsent(p.getId(), k -> {
         Smooth s = new Smooth();
         s.snap(frac);
         return s;
      }).to(frac, 9.0F);
      String hs = hp % 1.0F == 0.0F ? String.valueOf((int)hp) : String.format("%.1f", hp);
      int hc = frac > 0.5F ? -8593270 : (frac > 0.25F ? -14249 : -38037);
      boolean quarry = Config.get("quarryusers") && Presence.isUser(p.getName().getString());
      int bw = quarry ? Ui.w(font, "\u25c6") + 5 : 0;
      int nw = Ui.width(font, name, true);
      int hw = Ui.w(font, hs);
      int w = Math.max(64, nw + hw + 30 + bw);
      int h = bar ? 25 : 18;
      ItemStack[] stacks = new ItemStack[6];
      int ni = 0;
      if (items) {
         stacks[ni++] = p.getMainHandStack();

         for (EquipmentSlot s : SLOTS) {
            stacks[ni++] = p.getEquippedStack(s);
         }

         stacks[ni++] = p.getOffHandStack();
      }

      float fade = p.isSneaky() ? 0.6F : 1.0F;
      Ui.GA = fade;
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate((float)t.sx(), (float)t.sy());
      ctx.getMatrices().scale(size, size);
      int x = -w / 2;
      int y = -h - (items ? 15 : 3);
      Ui.glass(ctx, x, y, w, h, 8);
      Ui.rrect(ctx, x + 6, y + 6, 2, 7, 1, acc);
      if (quarry) {
         Ui.draw(ctx, font, "\u25c6", x + 12, y + 5, acc, false);
      }

      Ui.text(ctx, font, name, x + 12 + bw, y + 5, Friends.is(p.getName().getString()) ? -8593270 : -1, 1.0F, true, false);
      Ui.draw(ctx, font, hs, x + w - 8 - hw, y + 5, hc, false);
      if (bar) {
         Ui.rrect(ctx, x + 8, y + 17, w - 16, 3, 1, 0x30FFFFFF);
         Ui.rrect(ctx, x + 8, y + 17, Math.max(2, Math.round((float)(w - 16) * shown)), 3, 1, hc);
      }

      if (items && ni > 0) {
         int rw = ni * 12 + 6;
         int rx = -rw / 2;
         int ry = y + h + 3;
         Ui.glass(ctx, rx, ry, rw, 13, 6);

         for (int i = 0; i < ni; i++) {
            if (!stacks[i].isEmpty()) {
               ctx.getMatrices().pushMatrix();
               ctx.getMatrices().translate((float)(rx + 4 + i * 12), (float)(ry + 2));
               ctx.getMatrices().scale(0.56F, 0.56F);
               ctx.drawItem(stacks[i], 0, 0);
               ctx.getMatrices().popMatrix();
            }
         }
      }

      ctx.getMatrices().popMatrix();
      Ui.GA = 1.0F;
   }

   private static void floaters(DrawContext ctx, TextRenderer font, int sw, int sh) {
      long now = System.currentTimeMillis();
      FLOATERS.removeIf(f -> now - f.at() > 1100L);
      float size = (float)Config.setting("dmgnum", "size") / 100.0F;

      for (Nametags.Floater f : FLOATERS) {
         float age = (float)(now - f.at()) / 1100.0F;
         float rise = 1.0F - (1.0F - age) * (1.0F - age);
         float[] s = project(f.x() + f.dx() * (double)rise, f.y() + 0.2 + (double)rise * 0.9, f.z(), sw, sh);
         if (s != null) {
            float pop = age < 0.12F ? 1.5F - age / 0.12F * 0.5F : 1.0F;
            Ui.GA = Math.max(0.0F, 1.0F - Math.max(0.0F, age - 0.55F) / 0.45F);
            Ui.text(
               ctx,
               font,
               f.text(),
               Math.round(s[0] - (float)Ui.width(font, f.text(), true) * size * pop / 2.0F),
               Math.round(s[1]),
               f.color(),
               size * pop,
               true,
               true
            );
            Ui.GA = 1.0F;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Floater(String text, double x, double y, double z, double dx, long at, int color) {
   }

   @Environment(EnvType.CLIENT)
   private static record Tag(PlayerEntity p, double sx, double sy, double dist) {
   }
}
