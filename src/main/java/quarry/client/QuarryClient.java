package quarry.client;

import java.util.ArrayDeque;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public class QuarryClient implements ClientModInitializer {
   private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
   private static KeyBinding menuKey;
   private static KeyBinding zoomKey;
   private static float zoomK = 0.0F;
   private static boolean prevAttack = false;
   private static boolean fbOn = false;

   public static float zoomProgress() {
      return zoomK;
   }

   public static float zoomFov() {
      return (float)Config.setting("zoom", "fov");
   }

   public static int cps() {
      return CLICKS.size();
   }

   public void onInitializeClient() {
      Config.load();
      menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.quarry.menu", Type.KEYSYM, 344, "category.quarry"));
      zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.quarry.zoom", Type.KEYSYM, 67, "category.quarry"));
      ClientTickEvents.END_CLIENT_TICK.register(QuarryClient::tick);
      ClientLifecycleEvents.CLIENT_STOPPING.register(Optimizer::restore);
      HudRenderCallback.EVENT.register(Hud::render);
      ClientLifecycleEvents.CLIENT_STOPPING.register(NoRender::restore);
      Hitbox.init();
      Aurora.init();
      Friends.init();
      Commands.init();
      Fx.init();
      Nametags.init();
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(type, renderer, helper, ctx) -> {
         if (renderer instanceof PlayerEntityRenderer pr) {
            helper.register(new HatLayer(pr));
         }
      });
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, w, h) -> {
         if (screen instanceof HandledScreen) {
            ScreenEvents.afterRender(screen).register((AfterRender)(s, ctx, mx, my, delta) -> {
               if (Config.get("christmas") && Config.setting("christmas", "inv_snow") == 1) {
                  Snow.render(ctx, s.width, s.height, Config.setting("christmas", "density"));
               }
            });
         }
      });
   }

   private static void tick(MinecraftClient mc) {
      if (Config.get("mainmenu") && mc.currentScreen instanceof TitleScreen) {
         mc.setScreen(new QTitleScreen());
      }

      Info.tick(mc);
      Wheel.tick(mc);
      Media.tick(mc);

      while (menuKey.wasPressed()) {
         if (mc.currentScreen == null) {
            mc.setScreen(new MenuScreen());
         }
      }

      Optimizer.tick(mc);
      Combat.tick(mc);
      Fx.killTick(mc);
      Waypoints.tick(mc);
      Fx.tick(mc);
      Nametags.tick(mc);
      Presence.tick(mc);
      NoRender.tick(mc);
      long now = System.currentTimeMillis();
      boolean attack = mc.options.attackKey.isPressed();
      if (attack && !prevAttack && mc.currentScreen == null) {
         CLICKS.addLast(now);
      }

      prevAttack = attack;

      while (!CLICKS.isEmpty() && now - CLICKS.peekFirst() > 1000L) {
         CLICKS.pollFirst();
      }

      boolean wantZoom = Config.get("zoom") && mc.currentScreen == null && zoomKey.isPressed();
      zoomK += ((wantZoom ? 1.0F : 0.0F) - zoomK) * 0.35F;
      if (zoomK < 0.002F) {
         zoomK = 0.0F;
      }

      ClientPlayerEntity p = mc.player;
      if (p != null && mc.world != null) {
         if (Config.get("fullbright")) {
            StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 600) {
               p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 2400, 0, false, false));
            }

            fbOn = true;
         } else if (fbOn) {
            p.removeStatusEffectInternal(StatusEffects.NIGHT_VISION);
            fbOn = false;
         }

         if (Config.get("sprint")
            && mc.currentScreen == null
            && mc.options.forwardKey.isPressed()
            && !p.isSneaking()
            && !p.isUsingItem()
            && !p.horizontalCollision
            && p.getHungerManager().getFoodLevel() > 6
            && (Config.setting("sprint", "water") == 1 || !p.isTouchingWater())) {
            p.setSprinting(true);
         }

         if (Config.get("customtime")) {
            long ticks = (long)((Config.setting("customtime", "hour") - 6 + 24) % 24) * 1000L;
            mc.world.setTime(mc.world.getTime(), ticks, false);
         }

         if (Config.get("customweather")) {
            int w = Config.setting("customweather", "type");
            mc.world.setRainGradient(w == 0 ? 0.0F : 1.0F);
            mc.world.setThunderGradient(w == 2 ? 1.0F : 0.0F);
         }

         if (Config.get("christmas") && Config.setting("christmas", "world_snow") == 1 && !mc.isPaused()) {
            int flakes = Math.max(1, Config.setting("christmas", "density") / 9);

            for (int i = 0; i < flakes; i++) {
               double sx = p.getX() + (mc.world.getRandom().nextDouble() - 0.5) * 36.0;
               double sz = p.getZ() + (mc.world.getRandom().nextDouble() - 0.5) * 36.0;
               double sy = p.getY() - 2.0 + mc.world.getRandom().nextDouble() * 10.0;
               if (mc.world.isSkyVisible(BlockPos.ofFloored(sx, sy, sz))) {
                  mc.worldRenderer.addParticle(ParticleTypes.SNOWFLAKE, true, sx, sy, sz, 0.0, 0.0, 0.0);
               }
            }
         }
      }
   }
}
