package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import java.util.ArrayList;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

/** Tick-based motion and camera-facing geometry, independent of the vanilla particle engine. */
@Environment(EnvType.CLIENT)
final class Vfx {
   private enum Shape { STREAK, DUST, FLAKE, HEART, NOTE, FIRE, STAR, ORB }
   private record Mote(String feature, Shape shape, Vec3d origin, Vec3d velocity,
                       int birth, int lifetime, int color, float radius) {}

   private static final ArrayList<Mote> motes = new ArrayList<>();
   private static ClientWorld world;
   private static Vec3d companion;
   private static Vec3d previous;
   private static int ticks;

   static void init() {
      AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (world.isClient() && player == mc.player && Config.get("hitsparks")) {
            sparks(mc, entity, player.getMainHandStack());
         }

         return ActionResult.PASS;
      });
   }

   static void tick(MinecraftClient mc) {
      ClientPlayerEntity p = mc.player;
      if (world != mc.world || p == null) {
         motes.clear();
         previous = companion = null;
         world = mc.world;
      }
      if (p == null || world == null || mc.isPaused()) return;
      ticks++;
      boolean snow = Config.get("christmas") && Config.setting("christmas", "world_snow") == 1;
      motes.removeIf(m -> ticks - m.birth >= m.lifetime ||
         !(m.feature.equals("christmas") ? snow : Config.get(m.feature)));
      var rnd = world.getRandom();
      if (snow) {
         int count = Math.max(1, Config.budget(Config.setting("christmas", "density")) / 9);
         for (int i = 0; i < count; i++) {
            double x = p.getX() + (rnd.nextDouble() - .5) * 32;
            double y = p.getY() + rnd.nextDouble() * 9;
            double z = p.getZ() + (rnd.nextDouble() - .5) * 32;
            if (world.isSkyVisible(BlockPos.ofFloored(x, y, z))) {
               boolean spark=rnd.nextInt(12)==0;
               emit("christmas", spark?Shape.STAR:Shape.FLAKE, x,y,z, .009,-.055-rnd.nextDouble()*.04,0,
                  72, spark?Snow.light(rnd.nextInt(4)):0xE2F4FF, .025F + rnd.nextFloat() * .033F);
            }
         }
      }
      if (Config.get("companion")) {
         double a = ticks * .045;
         Vec3d goal = new Vec3d(p.getX()+Math.cos(a)*1.1, p.getY()+2+Math.sin(a*1.9)*.18, p.getZ()+Math.sin(a)*1.1);
         previous = companion == null || companion.squaredDistanceTo(goal) > 36 ? goal : companion;
         companion = previous.lerp(goal, .2);
         emit("companion", Shape.DUST, companion.x,companion.y,companion.z, 0,.006,0, 14, spiritColor(), .044F);
      } else {
         previous = companion = null;
      }
      if (Config.get("pollen") && world.isDay() && !world.isRaining()) {
         for (int i = 0; i < 2; i++) {
            emit("pollen", Shape.DUST, p.getX()+(rnd.nextDouble()-.5)*24,
               p.getY()+rnd.nextDouble()*5-1, p.getZ()+(rnd.nextDouble()-.5)*24,
               .012,.003,.004, 70, i==0 ? 0xFFE596 : 0xFFF9D5, .034F);
         }
      }
      Vec3d v = p.getVelocity();
      if (Config.get("stepfx") && p.isOnGround() && !p.isSneaking() && ticks % 3 == 0 && v.x*v.x+v.z*v.z >= .002) {
         Shape shape = switch (Config.setting("stepfx", "style")) {
            case 1 -> Shape.NOTE;
            case 2 -> Shape.FIRE;
            case 3 -> Shape.FLAKE;
            case 4 -> Shape.STAR;
            default -> Shape.HEART;
         };
         int color = switch (shape) {
            case HEART -> 0xFF628F;
            case FIRE -> 0xFF9942;
            case FLAKE -> 0xB9EEFF;
            default -> Config.uiAccent();
         };
         emit("stepfx", shape, p.getX(),p.getY()+.1,p.getZ(), 0,.025,0, 22, color, .105F);
      }
   }

   private static int spiritColor() {
      return switch (Config.setting("companion", "style")) {
         case 1 -> 0xFF904D;
         case 2 -> 0x89EDFF;
         default -> Config.uiAccent();
      };
   }

   private static void emit(String feature, Shape shape, double x,double y,double z,
                            double vx,double vy,double vz, int life,int color,float size) {
      // Keep a reserve for short bursts even in a dense snowstorm.
      if (motes.size() >= Config.budget(feature.equals("christmas") ? 640 : 896)) return;
      motes.add(new Mote(feature, shape, new Vec3d(x,y,z), new Vec3d(vx,vy,vz), ticks, life, color, size));
   }

   private static void sparks(MinecraftClient mc, Entity target, ItemStack weapon) {
      String id = Registries.ITEM.getId(weapon.getItem()).getPath();
      int col = 0xFFD060;
      boolean electric = false;
      if (id.startsWith("wooden")) {
         col = 0x9C6B3A;
      } else if (id.startsWith("stone")) {
         col = 0x9A9A9A;
      } else if (id.startsWith("iron")) {
         col = 0xE8E8EE;
         electric = true;
      } else if (id.startsWith("golden")) {
         col = 0xFFD83A;
      } else if (id.startsWith("diamond")) {
         col = 0x3FE8E0;
         electric = true;
      } else if (id.startsWith("netherite")) {
         col = 0x6A3A8A;
         electric = true;
      }

      var rnd = mc.world.getRandom();
      for (int i = 0; i < 14; i++) {
         double dx = (rnd.nextDouble() - .5) * .32;
         double dy = (rnd.nextDouble() - .3) * .28;
         double dz = (rnd.nextDouble() - .5) * .32;
         emit("hitsparks", Shape.STREAK, target.getX(),target.getY()+target.getHeight()*.6,target.getZ(),
            dx,dy,dz, 8+rnd.nextInt(6), electric && i%3==0 ? 0xECFCFF : col, .023F);
      }
   }

   static void render(Vec3d camera, float partial) {
      if (world == null || world != MinecraftClient.getInstance().world) return;
      if (companion != null) {
         Vec3d pos = previous.lerp(companion, partial).subtract(camera);
         Gfx.glow(pos.x,pos.y,pos.z, .24, spiritColor(), .48F);
         glyph(Shape.ORB, pos.x,pos.y,pos.z, .084, spiritColor(), 1F);
      }
      for (Mote m : motes) {
         double age = ticks - m.birth + partial;
         double phase = age / m.lifetime;
         double x = m.origin.x + m.velocity.x * age - camera.x;
         double y = m.origin.y + m.velocity.y * age - camera.y;
         double z = m.origin.z + m.velocity.z * age - camera.z;
         if (m.shape == Shape.STREAK) {
            y -= .009 * age * age;
         } else if (m.shape == Shape.DUST || m.shape == Shape.FLAKE) {
            x += .085 * Math.sin(age * .14 + m.origin.z);
         }
         if(m.feature.equals("christmas")){
            x+=.34*Math.sin(age*.06+m.origin.z);
            z+=.2*Math.cos(age*.08+m.origin.x);
         }
         double depth = Gfx.fx*x + Gfx.fy*y + Gfx.fz*z;
         if (depth < .2 || depth > 32) continue;
         float alpha = (float)Math.min(1, (1-phase)*2);
         if (m.shape == Shape.STREAK) {
            Gfx.line(x,y,z, x-m.velocity.x*1.5,y-(m.velocity.y-.018*age)*1.5,z-m.velocity.z*1.5,
               m.radius, .001, m.color, alpha, 0F);
         } else {
            alpha *= (float)Math.min(1, age*.35);
            if(m.shape==Shape.STAR && m.feature.equals("christmas")){
               alpha*=.72F+.28F*(float)Math.sin(age*.24);
               Gfx.glow(x,y,z,m.radius*3,m.color,alpha*.45F);
            }
            glyph(m.shape,x,y,z,m.radius*(1-.38*phase),m.color,alpha);
         }
      }
   }

   private static void glyph(Shape shape, double x,double y,double z,double r,int color,float alpha) {
      if (alpha <= .01F) return;
      switch (shape) {
         case HEART -> {
            stroke(x,y,z,r, -.38,.32,.38,.32,.43,color,alpha);
            stroke(x,y,z,r, -.6,.22,0,-.52,.34,color,alpha);
            stroke(x,y,z,r, .6,.22,0,-.52,.34,color,alpha);
            stroke(x,y,z,r, -.65,.47,-.4,.47,.09,0xFFF0F4,alpha);
         }
         case NOTE -> {
            stroke(x,y,z,r, -.22,-.48,-.22,.85,.13,color,alpha);
            stroke(x,y,z,r, -.22,.76,.56,.44,.16,color,alpha);
            stroke(x,y,z,r, -.79,-.47,-.12,-.47,.32,color,alpha);
         }
         case FIRE -> {
            stroke(x,y,z,r, -.16,-.62,.22,.92,.34,color,alpha);
            stroke(x,y,z,r, .25,-.58,-.43,.32,.26,color,alpha);
            stroke(x,y,z,r, 0,-.65,0,.2,.17,0xFFF1A0,alpha);
         }
         case FLAKE -> {
            stroke(x,y,z,r, 0,-1,0,1,.12,color,alpha);
            stroke(x,y,z,r, -.86,-.5,.86,.5,.12,color,alpha);
            stroke(x,y,z,r, -.86,.5,.86,-.5,.12,color,alpha);
         }
         case STAR, ORB -> {
            stroke(x,y,z,r, 0,-1,0,1,.16,color,alpha);
            stroke(x,y,z,r, -.82,0,.82,0,.16,color,alpha);
            stroke(x,y,z,r, -.28,0,.28,0,.28,0xFFFFFF,alpha);
         }
         case DUST -> stroke(x,y,z,r, -.42,-.42,.42,.42,.58,color,alpha);
         default -> {}
      }
   }

   // A flat, camera-facing brush stroke. No sprite sheet or particle atlas.
   private static void stroke(double x,double y,double z,double r,double ax,double ay,double bx,double by,
                              double half,int c,float a) {
      double dx = bx-ax, dy = by-ay;
      double w = half*r/Math.sqrt(dx*dx+dy*dy);
      double wx = (Gfx.ux*dx-Gfx.rx*dy)*w;
      double wy = (Gfx.uy*dx-Gfx.ry*dy)*w;
      double wz = (Gfx.uz*dx-Gfx.rz*dy)*w;
      double x0=x+r*(Gfx.rx*ax+Gfx.ux*ay), x1=x+r*(Gfx.rx*bx+Gfx.ux*by);
      double y0=y+r*(Gfx.ry*ax+Gfx.uy*ay), y1=y+r*(Gfx.ry*bx+Gfx.uy*by);
      double z0=z+r*(Gfx.rz*ax+Gfx.uz*ay), z1=z+r*(Gfx.rz*bx+Gfx.uz*by);
      Gfx.quad(x0+wx,y0+wy,z0+wz,c,a, x0-wx,y0-wy,z0-wz,c,a,
               x1-wx,y1-wy,z1-wz,c,a, x1+wx,y1+wy,z1+wz,c,a);
   }
}
