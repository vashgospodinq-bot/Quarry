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
         if (Config.get("nametags") || Config.get("selfname") || Config.get("friendmarkers")) {
            tags(ctx, mc, font, sw, sh);
         }

         if (Config.get("dmgnum")) {
            floaters(ctx, font, sw, sh);
         }
      }
   }

   private static void tags(DrawContext ctx, MinecraftClient mc, TextRenderer font, int sw, int sh) {
      double range = (double)Config.setting("nametags", "range");
      boolean own = (Config.get("selfname") || Config.get("nametags") && Config.setting("nametags","self")==1) && !mc.options.getPerspective().isFirstPerson();
      List<Nametags.Tag> list = new ArrayList<>();

      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof LivingEntity p) || !p.isAlive()) continue;
         boolean player = p instanceof PlayerEntity;
         boolean animal = p instanceof net.minecraft.entity.passive.AnimalEntity;
         boolean mob = p instanceof net.minecraft.entity.mob.HostileEntity;
         boolean selected = Config.get("nametags") && (player && Config.setting("nametags","players")==1 || animal && Config.setting("nametags","animals")==1 || mob && Config.setting("nametags","mobs")==1);
         boolean mark=player && Config.get("friendmarkers") && Friends.is(p.getName().getString()) && !Config.get("streamer");
         if(!selected && !mark && !(p==mc.player && own))continue;
         if ((p != mc.player || own) && !(p instanceof PlayerEntity pp && pp.isSpectator()) && !p.isInvisibleTo(mc.player)) {
            double d = Math.sqrt(p.squaredDistanceTo(mc.player));
            if (!(d > range)) {
               double[] q = pos(p);
               float[] s = project(q[0], q[1] + (double)p.getHeight() + 0.42, q[2], sw, sh);
               if (s != null) {
                  if(mark){
                     String note=FriendBook.get(p.getName().getString()).label();
                     String txt="◆ "+(note.isEmpty()?p.getName().getString():note)+" · "+Math.round(d)+" м";
                     int w=Ui.w(font,txt)+12,x=(int)s[0]-w/2,y=(int)s[1]-(Config.get("nametags")?46:14);
                     LiquidUI.surface(ctx,x,y,w,15,6,0xdd10242c);
                     Ui.draw(ctx,font,txt,x+6,y+4,0xff88ffcb,false);
                     if(!Config.get("nametags"))continue;
                  }
                  if (selected && p != mc.player) drawBox(ctx,p,q,sw,sh);
                  if ((p==mc.player && own) || (selected && Config.setting("nametags","tags")==1)) list.add(new Nametags.Tag(p, (double)s[0], (double)s[1], d));
               }
            }
         }
      }

      list.sort((a, b) -> Double.compare(b.dist(), a.dist()));

      for (Nametags.Tag t : list) {
         drawTag(ctx, font, t);
      }
   }

   private static void drawBox(DrawContext ctx, LivingEntity p, double[] q, int sw, int sh) {
      int mode=Config.setting("nametags","box");
      if(mode==0)return;
      double r=p.getWidth()/2.0;
      float l=Float.POSITIVE_INFINITY,t=l,rr=Float.NEGATIVE_INFINITY,b=rr;
      for(int x=-1;x<=1;x+=2) for(int z=-1;z<=1;z+=2) for(int y=0;y<=1;y++) {
         float[] a=project(q[0]+x*r,q[1]+y*p.getHeight(),q[2]+z*r,sw,sh);
         if(a==null)return;
         l=Math.min(l,a[0]); rr=Math.max(rr,a[0]); t=Math.min(t,a[1]); b=Math.max(b,a[1]);
      }
      int x=0,y=0,w=Math.round(rr-l),h=Math.round(b-t);
      if(w<4||h<4)return;
      var matrices=ctx.getMatrices();
      matrices.pushMatrix();
      try {
         matrices.translate(l,t);
         matrices.scale((rr-l)/w,(b-t)/h);
         int c=switch(Config.setting("nametags","espcolor")){
            case 1 -> 0xff000000 | (Config.setting("nametags","espred")<<16) | (Config.setting("nametags","espgreen")<<8) | Config.setting("nametags","espblue");
            case 2 -> java.awt.Color.HSBtoRGB((System.currentTimeMillis()%5000L)/5000F,0.85F,1F);
            default -> Config.uiAccent()|0xff000000;
         };
         int n=Math.min(Config.setting("nametags","line"),Math.min(w,h)/2);
         int a=Config.setting("nametags","fill")*255/100;
         if(a>0)Ui.fill(ctx,x,y,x+w,y+h,(a<<24)|(c&0xffffff));
         int dx=mode==1?w:Math.max(n,w/4),dy=mode==1?h:Math.max(n,h/4);
         for(int xx:new int[]{x,x+w-dx})for(int yy:new int[]{y,y+h-n})Ui.fill(ctx,xx,yy,xx+dx,yy+n,c);
         for(int xx:new int[]{x,x+w-n})for(int yy:new int[]{y,y+h-dy})Ui.fill(ctx,xx,yy,xx+n,yy+dy,c);
         if(Config.setting("nametags","bar")==1){
            float hp=Math.max(0,Math.min(1,p.getHealth()/Math.max(1,p.getMaxHealth())));
            Ui.fill(ctx,x-5,y,x-3,y+h,0xcc141414);
            Ui.fill(ctx,x-5,y+h-Math.round(h*hp),x-3,y+h,c);
         }
      } finally {
         matrices.popMatrix();
      }
   }

   static void sample(DrawContext ctx,TextRenderer font,PlayerEntity player,int x,int y){
      var m=ctx.getMatrices();m.pushMatrix();
      try{m.translate(x,y);m.scale(.65F,.65F);drawTag(ctx,font,new Tag(player,0,0,3));}
      finally{m.popMatrix();}
   }
   private static void drawTag(DrawContext ctx, TextRenderer font, Nametags.Tag t) {
      LivingEntity p = t.p();
      float size = (float)Config.setting("nametags", "size") / 100.0F;
      if (Config.setting("nametags", "scaling") == 1) {
         size *= Math.max(0.55F, Math.min(1.1F, 1.2F - (float)t.dist() * 0.011F));
      }

      boolean showHealth = Config.setting("nametags", "health") == 1;
      boolean items = Config.setting("nametags", "items") == 1;
      String nick = p.getName().getString();
      String name = Config.get("streamer") && p instanceof PlayerEntity ? "Player" : Ui.trim(font, nick, 112);
      if (Config.setting("nametags","distance")==1) name += " · " + Math.round(t.dist()) + "m";
      int ink = 0xfff6f6fc;
      if (Friends.is(nick)) ink = 0xff83e9ca;
      else if (Config.get("quarryusers") && Presence.isUser(nick)) ink = Ui.lerp(ink, Config.uiAccent(), .35F);

      float hp = Math.max(0, p.getHealth());
      String health = showHealth ? Integer.toString((int)Math.ceil(hp)) : "";
      int nameWidth = Ui.w(font, name);
      int width = 12 + nameWidth + (showHealth ? 6 + Ui.w(font, health) : 0);
      size *= .80F;
      var m = ctx.getMatrices();
      float old = Ui.GA;
      m.pushMatrix();
      try {
         Ui.GA = old * (p.isSneaky() ? .68F : 1F);
         m.translate((float)t.sx(), (float)t.sy() - 2);
         m.scale(size, size);
         m.translate(-width * .5F, -14);
         if (Config.setting("hudscale","edition")==2) Ui.panel(ctx,0,0,width,16,5,0xe6141414,0x22666666);
         else LiquidUI.lens(ctx, 0, 0, width, 14, 7, 0xbf090b14, true);
         Ui.draw(ctx, font, name, 5, 3, ink, false);
         if (showHealth) {
            float ratio = Math.min(1, hp / Math.max(1, p.getMaxHealth()));
            Ui.draw(ctx, font, health, nameWidth + 10, 3, Ui.lerp(0xffff738e, 0xff84f3cd, ratio), false);
            if (Config.setting("hudscale","edition")==2) Ui.fill(ctx,5,13,5+Math.round((width-10)*ratio),14,Config.uiAccent());
         }
         if (items) equipment(ctx, p, width);
      } finally {
         m.popMatrix();
         Ui.GA = old;
      }
   }

   private static void equipment(DrawContext ctx, LivingEntity p, int width) {
      boolean right = p.getMainArm() == net.minecraft.util.Arm.RIGHT;
      ItemStack leftHand = right ? p.getOffHandStack() : p.getMainHandStack();
      ItemStack rightHand = right ? p.getMainHandStack() : p.getOffHandStack();
      int count = (leftHand.isEmpty() ? 0 : 1) + (rightHand.isEmpty() ? 0 : 1);
      for (EquipmentSlot slot : SLOTS) {
         if (!p.getEquippedStack(slot).isEmpty()) count++;
      }
      if (count == 0) return;
      // Center the occupied slots independently of the nickname.
      int x = Math.floorDiv(width - (count * 10 - 1), 2);
      if (!leftHand.isEmpty()) {
         gearIcon(ctx, leftHand, x);
         x += 10;
      }
      for (EquipmentSlot slot : SLOTS) {
         ItemStack piece = p.getEquippedStack(slot);
         if (!piece.isEmpty()) {
            gearIcon(ctx, piece, x);
            x += 10;
         }
      }
      if (!rightHand.isEmpty()) gearIcon(ctx, rightHand, x);
   }

   private static void gearIcon(DrawContext ctx, ItemStack stack, int x) {
      var m = ctx.getMatrices();
      m.pushMatrix();
      try {
         m.translate(x, -11);
         m.scale(9F / 16, 9F / 16);
         ctx.drawItem(stack, 0, 0);
      } finally {
         m.popMatrix();
      }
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
   private static record Tag(LivingEntity p, double sx, double sy, double dist) {
   }
}
