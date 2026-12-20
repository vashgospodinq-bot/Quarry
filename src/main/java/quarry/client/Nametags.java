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

   static void sample(DrawContext ctx,TextRenderer font,PlayerEntity player,int x,int y){
      var m=ctx.getMatrices();m.pushMatrix();
      try{m.translate(x,y);m.scale(.65F,.65F);drawTag(ctx,font,new Tag(player,0,0,3));}
      finally{m.popMatrix();}
   }
   private static void drawTag(DrawContext ctx, TextRenderer font, Nametags.Tag t) {
      PlayerEntity p = t.p();
      float size = (float)Config.setting("nametags", "size") / 100.0F;
      if (Config.setting("nametags", "scaling") == 1) {
         size *= Math.max(0.55F, Math.min(1.1F, 1.2F - (float)t.dist() * 0.011F));
      }

      boolean bar = Config.setting("nametags", "health") == 1;
      boolean items = Config.setting("nametags", "items") == 1;
      String nick=p.getName().getString();
      boolean friend=Friends.is(nick),quarry=Config.get("quarryusers") && Presence.isUser(nick);
      int accent=friend?0xff70efcb:Config.uiAccent();
      String name=Config.get("streamer")?"Player":Ui.trim(font,nick,112);
      float hp=Math.max(0,p.getHealth()),ratio=Math.min(1,hp/Math.max(1,p.getMaxHealth()));
      float shown=HP.computeIfAbsent(p.getId(),k->new Smooth(ratio)).to(ratio,12);
      String health=bar?Integer.toString((int)Math.ceil(hp)):"";
      int hc=Ui.lerp(0xffff738e,0xff84f3cd,ratio);
      boolean right=p.getMainArm()==net.minecraft.util.Arm.RIGHT;
      ItemStack left=right?p.getOffHandStack():p.getMainHandStack();
      ItemStack main=right?p.getMainHandStack():p.getOffHandStack();
      int armor=0;
      if(items)for(EquipmentSlot slot:SLOTS)if(!p.getEquippedStack(slot).isEmpty())armor++;
      boolean gear=items && (armor>0 || !left.isEmpty() || !main.isEmpty());
      int icon=quarry?12:friend?7:0;
      int textW=Ui.width(font,name,true)+icon+(bar?Ui.w(font,health)+9:0);
      int w=Math.max(textW+14,gear?82:38),h=(gear?31:16)+(bar?3:0);
      size*=.82F;
      var m=ctx.getMatrices();float old=Ui.GA;
      m.pushMatrix();
      try{
         Ui.GA=old*(p.isSneaky()?.68F:1F);
         m.translate((float)t.sx(),(float)t.sy()-2);m.scale(size,size);m.translate(-w*.5F,-h);
         LiquidUI.lens(ctx,0,0,w,h,8,0xe80b0d19,true);
         Ui.ring(ctx,0,0,w,h,8,0x48000000|(accent&0xffffff));
         int x=(w-textW)/2;
         if(quarry)Ui.tex(ctx,"quarry_mark",x,3,10,10,128,-1);
         else if(friend)Ui.rrect(ctx,x,6,4,4,2,accent);
         Ui.text(ctx,font,name,x+icon,4,friend?accent:-1,1F,true,false);
         if(bar){
            Ui.draw(ctx,font,health,x+textW-Ui.w(font,health),4,hc,false);
            Ui.rrect(ctx,7,14,w-14,2,1,0x36ffffff);
            int fill=Math.round((w-14)*shown);
            if(fill>0)Ui.rrect(ctx,7,14,fill,2,1,hc);
         }
         if(gear){
            int y=h-14;
            gearIcon(ctx,left,4,y,true,accent);
            int cx=(w-armor*11)/2;
            for(EquipmentSlot slot:SLOTS){
               ItemStack piece=p.getEquippedStack(slot);
               if(!piece.isEmpty()){gearIcon(ctx,piece,cx,y,false,accent);cx+=11;}
            }
            gearIcon(ctx,main,w-16,y,true,accent);
         }
      }finally{m.popMatrix();Ui.GA=old;}
   }
   private static void gearIcon(DrawContext g,ItemStack stack,int x,int y,boolean hand,int accent){
      if(hand)Ui.rrect(g,x,y,12,12,4,0x35000000|(accent&0xffffff));
      if(stack.isEmpty())return;
      var mat=g.getMatrices();mat.pushMatrix();
      try{mat.translate(x+1,y+1);mat.scale(.625F,.625F);g.drawItem(stack,0,0);}
      finally{mat.popMatrix();}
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
