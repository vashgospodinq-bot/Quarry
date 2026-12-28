package quarry.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.client.network.ClientPlayerEntity;

@Environment(EnvType.CLIENT)
public class Combat {
   private static boolean charged,criticalAtSwing;
   private static float previousReady;
   public static int combo = 0;
   public static double reach = 0.0;
   public static int hits = 0;
   public static int crits = 0;
   public static LivingEntity target = null;
   private static long lastHitMs = 0L;
   private static long lastAttackMs = 0L;
   private static long targetSeen = 0L;
   private static boolean prevAttack = false;
   private static int prevSelfHurt = 0;
   private static final Map<Integer, Integer> PREV = new HashMap<>();

   static void reset(){
      combo=hits=crits=prevSelfHurt=0;lastHitMs=lastAttackMs=targetSeen=0;
      prevAttack=false;target=null;reach=0;PREV.clear();
   }
   public static long hitMs() {
      return lastHitMs;
   }

   public static long seenMs() {
      return targetSeen;
   }

   public static void tick(MinecraftClient mc) {
      ClientPlayerEntity p = mc.player;
      if (p != null && mc.world != null) {
         long now = System.currentTimeMillis();
         boolean attack = mc.options.attackKey.isPressed();
         if (attack && !prevAttack) {
            charged=previousReady>=.97F;
            criticalAtSwing=previousReady>.9F&&p.fallDistance>0&&!p.isOnGround()&&!p.isClimbing()&&!p.isTouchingWater()
               &&!p.isSprinting()&&!p.hasStatusEffect(StatusEffects.BLINDNESS)&&!p.hasVehicle()&&!p.isGliding();
            lastAttackMs = now;
         }

         previousReady=p.getAttackCooldownProgress(1);
         label43: {
            prevAttack = attack;
            if (mc.targetedEntity instanceof LivingEntity le && le != p) {
               target = le;
               targetSeen = now;
               int prev = PREV.getOrDefault(le.getId(), 0);
               if (le.hurtTime > 0 && prev == 0 && now - lastAttackMs < 400L) {
                  onHit(mc, p, le, now);
               }

               PREV.put(le.getId(), le.hurtTime);
               if (PREV.size() > 64) {
                  PREV.clear();
               }
               break label43;
            }

            if (now - targetSeen > 1500L) {
               target = null;
            }
         }

         if (p.hurtTime > 0 && prevSelfHurt == 0) {
            combo = 0;
         }

         prevSelfHurt = p.hurtTime;
         if (now - lastHitMs > 3000L) {
            combo = 0;
         }
      } else {
         combo = 0;
         target = null;
      }
   }

   private static void onHit(MinecraftClient mc, ClientPlayerEntity p, LivingEntity e, long now) {
      combo++;Report.hit(e);FightStats.strike(combo);
      lastHitMs = now;
      Fx.trackHit(e);
      AuroraEffects.hit(e);
      Fx.hitFlash(e);BeyondFx.hit(e);PulseGear.contact(p,e);
      hits++;
      boolean crit=criticalAtSwing;criticalAtSwing=false;
      OrbitFX.hit(mc.world,e,crit||charged);charged=false;WeaponGlow.impact();Nova.strike(e,false);
      if (crit) {
         crits++;if(Config.get("kitcheck"))Hud.notice("Крит · по движению");
      }

      Vec3d eye = p.getEyePos();
      Box b = e.getBoundingBox();
      double dx = Math.max(Math.max(b.minX - eye.x, 0.0), eye.x - b.maxX);
      double dy = Math.max(Math.max(b.minY - eye.y, 0.0), eye.y - b.maxY);
      double dz = Math.max(Math.max(b.minZ - eye.z, 0.0), eye.z - b.maxZ);
      reach = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (Config.get("hitsound")) {
         SoundEvent[] sounds = new SoundEvent[]{
            net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("minecraft", "entity.experience_orb.pickup")), net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("minecraft", "entity.arrow.hit_player")), net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("minecraft", "block.amethyst_block.chime")), net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("minecraft", "entity.player.levelup")), net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("minecraft", "entity.item.pickup"))
         };
         float vol = (float)Config.setting("hitsound", "volume") / 5.0F;
         float pitch = (float)Config.setting("hitsound", "pitch") / 10.0F;
         mc.getSoundManager().play(PositionedSoundInstance.ui(sounds[Config.setting("hitsound", "type")], pitch, vol));
      }

      if (Config.get("hit_fx")) {
         Fx.hitBurst(e);
      }
   }
}
