package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

/** Лёгкие эффекты на частицах: свечение оружия, искры, спутник, пыльца, частицы шагов. */
@Environment(EnvType.CLIENT)
final class Vfx {
   private static Vec3d companion;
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
      if (p == null || mc.world == null || mc.isPaused()) {
         companion = null;
         return;
      }

      ticks++;
      if (Config.get("weaponglow")) {
         weaponGlow(mc, p);
      }

      if (Config.get("companion")) {
         companion(mc, p);
      } else {
         companion = null;
      }

      if (Config.get("pollen")) {
         pollen(mc, p);
      }

      if (Config.get("stepfx")) {
         steps(mc, p);
      }
   }

   private static int theme() {
      return Config.uiAccent() & 0xFFFFFF;
   }

   private static void weaponGlow(MinecraftClient mc, ClientPlayerEntity p) {
      ItemStack st = p.getMainHandStack();
      if (!st.isIn(ItemTags.SWORDS) && !st.isIn(ItemTags.AXES) && !st.isOf(net.minecraft.item.Items.TRIDENT) && !st.isOf(net.minecraft.item.Items.MACE)) {
         return;
      }

      double yaw = Math.toRadians(p.getYaw());
      double fx = -Math.sin(yaw);
      double fz = Math.cos(yaw);
      double rx = -Math.cos(yaw);
      double rz = -Math.sin(yaw);
      var rnd = mc.world.getRandom();
      for (int i = 0; i < 2; i++) {
         double k = 0.35 + rnd.nextDouble() * 0.7;
         double x = p.getX() + fx * k + rx * 0.35;
         double y = p.getEyeY() - 0.45 + (rnd.nextDouble() - 0.5) * 0.5;
         double z = p.getZ() + fz * k + rz * 0.35;
         ParticleEffect e;
         switch (Config.setting("weaponglow", "style")) {
            case 1:
               e = ParticleTypes.ELECTRIC_SPARK;
               break;
            case 2:
               e = ParticleTypes.FLAME;
               break;
            default:
               e = new DustParticleEffect(theme(), 0.7F);
         }

         mc.world.addParticleClient(e, x, y, z, 0.0, 0.01, 0.0);
      }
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
      double cx = target.getX();
      double cy = target.getY() + target.getHeight() * 0.6;
      double cz = target.getZ();
      for (int i = 0; i < 14; i++) {
         double dx = (rnd.nextDouble() - 0.5) * 0.9;
         double dy = (rnd.nextDouble() - 0.3) * 0.7;
         double dz = (rnd.nextDouble() - 0.5) * 0.9;
         mc.world.addParticleClient(new DustParticleEffect(col, 0.9F), cx + dx * 0.4, cy + dy * 0.4, cz + dz * 0.4, dx, dy, dz);
         if (electric && i % 2 == 0) {
            mc.world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, dx * 0.8, dy * 0.8, dz * 0.8);
         }
      }
   }

   private static void companion(MinecraftClient mc, ClientPlayerEntity p) {
      double t = ticks / 20.0;
      Vec3d goal = new Vec3d(p.getX() + Math.cos(t * 0.9) * 1.1, p.getY() + 2.0 + Math.sin(t * 1.7) * 0.18, p.getZ() + Math.sin(t * 0.9) * 1.1);
      companion = companion == null ? goal : companion.add(goal.subtract(companion).multiply(0.2));
      var rnd = mc.world.getRandom();
      int style = Config.setting("companion", "style");
      ParticleEffect core = style == 1 ? ParticleTypes.FLAME : style == 2 ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD;
      mc.world.addParticleClient(core, companion.x, companion.y, companion.z, 0.0, 0.0, 0.0);
      for (int i = 0; i < 2; i++) {
         mc.world.addParticleClient(new DustParticleEffect(theme(), 0.8F),
            companion.x + (rnd.nextDouble() - 0.5) * 0.25, companion.y + (rnd.nextDouble() - 0.5) * 0.25, companion.z + (rnd.nextDouble() - 0.5) * 0.25,
            0.0, 0.0, 0.0);
      }
   }

   private static void pollen(MinecraftClient mc, ClientPlayerEntity p) {
      if (!mc.world.isDay() || mc.world.isRaining()) {
         return;
      }

      var rnd = mc.world.getRandom();
      for (int i = 0; i < 2; i++) {
         double x = p.getX() + (rnd.nextDouble() - 0.5) * 24.0;
         double y = p.getY() + rnd.nextDouble() * 5.0 - 1.0;
         double z = p.getZ() + (rnd.nextDouble() - 0.5) * 24.0;
         mc.world.addParticleClient(ParticleTypes.WHITE_ASH, x, y, z, 0.0, 0.0, 0.0);
         if (i == 0) {
            mc.world.addParticleClient(new DustParticleEffect(0xFFE9A0, 0.5F), x, y, z, 0.0, 0.0, 0.0);
         }
      }
   }

   private static void steps(MinecraftClient mc, ClientPlayerEntity p) {
      if (!p.isOnGround() || p.isSneaking() || ticks % 3 != 0) {
         return;
      }

      Vec3d v = p.getVelocity();
      if (v.x * v.x + v.z * v.z < 0.002) {
         return;
      }

      ParticleEffect e;
      switch (Config.setting("stepfx", "style")) {
         case 1:
            e = ParticleTypes.NOTE;
            break;
         case 2:
            e = ParticleTypes.FLAME;
            break;
         case 3:
            e = ParticleTypes.SNOWFLAKE;
            break;
         case 4:
            e = ParticleTypes.END_ROD;
            break;
         default:
            e = ParticleTypes.HEART;
      }

      mc.world.addParticleClient(e, p.getX(), p.getY() + 0.1, p.getZ(), 0.0, 0.04, 0.0);
   }
}
