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
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public class QuarryClient implements ClientModInitializer {
   public static float worldFov = 70.0F;
   private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(net.minecraft.util.Identifier.of("quarry_client", "main"));
   private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
   private static boolean pendingMenu;
   static void cancelPendingMenu(){pendingMenu=false;}
   private static KeyBinding barKey,menuKey;
   private static KeyBinding zoomKey;
   private static KeyBinding freelookKey;
   private static KeyBinding cinematicKey;
   private static float zoomK = 0.0F;
   private static boolean prevAttack = false;
   private static boolean fbOn = false;

   private static float zoomPrev = 0.0F;
   /** Ставится в true из ZoomMixin: значит, FOV подменяется там и запасной способ не нужен. */
   public static boolean zoomMixinHit = false;
   private static int worldTicks = 0;
   private static int fovBackup = -1;

   /** Прогресс зума 0..1, плавный между тиками. */
   public static float zoomProgress(float pt) {
      float k = zoomPrev + (zoomK - zoomPrev) * pt;
      k = Math.max(0.0F, Math.min(1.0F, k));
      return k * k * (3.0F - 2.0F * k);
   }

   private static void restoreFov(MinecraftClient mc) {
      if (fovBackup > 0) {
         mc.options.getFov().setValue(fovBackup);
         fovBackup = -1;
      }
   }

   public static float zoomFov() {
      return Math.max(5.0F, Math.min(80.0F, (float)Config.setting("zoom", "fov") + CamFx.zoomAdj));
   }

   public static boolean zoomScrollActive() {
      return zoomK > 0.3F && Config.get("zoom") && Config.setting("zoom", "scroll") == 1;
   }

   public static int cps() {
      return CLICKS.size();
   }

   public void onInitializeClient() {
      SystemCore.init();
      SystemPort.install();
      net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player,world,hand,hit)->
         player==MinecraftClient.getInstance().player&&SystemCore.on("nointeract")&&!player.isSneaking()&&world.getBlockState(hit.getBlockPos()).hasBlockEntity()
            ?net.minecraft.util.ActionResult.FAIL:net.minecraft.util.ActionResult.PASS);
      Config.load();ConfigHistory.remember(Config.snapshot());
      LocalActions.load();
      barKey=KeyBindingHelper.registerKeyBinding(new KeyBinding("Quarry · Hotbar",Type.KEYSYM,66,CATEGORY));
      menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.quarry.menu", Type.KEYSYM, 344, CATEGORY));
      zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.quarry.zoom", Type.KEYSYM, 67, CATEGORY));
      freelookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.quarry.freelook", Type.KEYSYM, 342, CATEGORY));
      cinematicKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.quarry.cinematic", Type.KEYSYM, 86, CATEGORY));
      ClientTickEvents.END_CLIENT_TICK.register(QuarryClient::tick);
      ClientLifecycleEvents.CLIENT_STOPPING.register(Media::stop);
      ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {Rain.close();Replay.clear();});
      ClientLifecycleEvents.CLIENT_STOPPING.register(Optimizer::restore);
      ClientLifecycleEvents.CLIENT_STOPPING.register(QuarryClient::restoreFov);
      HudRenderCallback.EVENT.register(Hud::render);
      HudRenderCallback.EVENT.register(SystemVisuals::hud);
      ClientLifecycleEvents.CLIENT_STOPPING.register(NoRender::restore);
      Scenes.init();
      Hitbox.init();
      Borders.init();
      Vfx.init();
      Utility.init();
      FieldKit.init();
      Extras.init();
      Friends.init();
      Commands.init();
      Fx.init();
      Nametags.init();
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(type, renderer, helper, ctx) -> {
         helper.register(new ScanLayer(renderer));
         if (renderer instanceof PlayerEntityRenderer pr) {
            helper.register(new HatLayer(pr));
         }
      });
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, w, h) -> {
         if (screen instanceof HandledScreen) {
            ScreenEvents.afterRender(screen).register((AfterRender)(s, ctx, mx, my, delta) -> {
               Utility.inventory(ctx,mx,my);
            });
         }
      });
   }

   private static void tick(MinecraftClient mc) {
      SystemCore.tick(mc);
      if (mc.currentScreen == null) QPauseScreen.vanilla = false;
      else if (!QPauseScreen.vanilla && mc.currentScreen instanceof net.minecraft.client.gui.screen.GameMenuScreen g && g.children().size() > 2) mc.setScreen(new QPauseScreen());
      PrismBar.tick(mc,barKey);
      Utility.tick(mc);
      Near.tick(mc);
      FieldVisuals.tick(mc);
      LocalActions.tick(mc);
      FieldKit.tick(mc);
      LabScreen.tick(mc);
      PostFX.tick(mc);
      Armory.tick(mc);
      Pack.tick(mc);
      Quick.tick(mc);Replay.tick(mc);Atmosphere.tick(mc);
      BetaMonitor.tick(mc);
      AuroraHud.tick(mc);
      if (mc.currentScreen instanceof TitleScreen title) {
         if (BetaSystem.welcome) mc.setScreen(new BetaScreen(title));
         else if (Config.get("mainmenu")) mc.setScreen(new QTitleScreen());
      }

      Info.tick(mc);
      Wheel.tick(mc);
      Media.tick(mc);
      Cinema.tick(mc);
      WorldLyrics.tick(mc);

      while(menuKey.wasPressed()) {
         if(mc.currentScreen==null){
            if(SystemScreen.shift(mc))pendingMenu=true;
            else mc.setScreen(new MenuScreen());
         }
      }
      if(pendingMenu){
         if(mc.currentScreen!=null||!mc.isWindowFocused())pendingMenu=false;
         else if(!SystemScreen.shift(mc)){pendingMenu=false;mc.setScreen(new MenuScreen());}
      }

      Optimizer.tick(mc);
      Pvp.tick(mc);
      FightStats.tick(mc);
      Combat.tick(mc);
      Report.tick(mc);
      PulseHud.tick(mc);
      Fx.killTick(mc);
      Waypoints.tick(mc);
      Fx.tick(mc);
      Extras.tick(mc);
      Vfx.tick(mc);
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
      boolean cinePressed = false;
      while (cinematicKey.wasPressed()) {
         cinePressed = true;
      }

      cinePressed=Stage.tick(mc,KeyBindingHelper.getBoundKeyOf(cinematicKey).getCode(),cinePressed);
      CamFx.tick(mc, freelookKey.isPressed(), cinePressed, wantZoom);
      zoomPrev = zoomK;
      zoomK += ((wantZoom ? 1.0F : 0.0F) - zoomK) * 0.35F;
      if (zoomK < 0.002F) {
         zoomK = 0.0F;
      }

      worldTicks = mc.world != null ? worldTicks + 1 : 0;
      if (zoomK > 0.01F && worldTicks > 60 && !zoomMixinHit) {
         // запасной способ: миксин не подцепился, меняем настройку FOV напрямую (минимум у игры 30)
         int cur = mc.options.getFov().getValue();
         if (fovBackup < 0) {
            fovBackup = cur;
         }

         float e = zoomK * zoomK * (3.0F - 2.0F * zoomK);
         int goal = Math.max(30, Math.min(fovBackup, Math.round(zoomFov())));
         int target = Math.round(fovBackup + (goal - fovBackup) * e);
         if (target != cur) {
            mc.options.getFov().setValue(target);
         }
      } else if (fovBackup > 0 && zoomK <= 0.01F) {
         restoreFov(mc);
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

         if(SystemCore.on("ambient")){mc.world.setTime(mc.world.getTime(),(long)SystemCore.num("ambient.time"),false);}
         else if(SystemCore.on("customtime")){
            mc.world.setTime(mc.world.getTime(), ((long)SystemCore.num("customtime.hour")+18)%24*1000L,false);
         }else if (Config.get("customtime")) {
            long ticks = (long)((Config.setting("customtime", "hour") - 6 + 24) % 24) * 1000L;
            mc.world.setTime(mc.world.getTime(), ticks, false);
         }

         if (Config.get("customweather")) {
            int w = Config.setting("customweather", "type");
            mc.world.setRainGradient(w == 0 ? 0.0F : 1.0F);
            mc.world.setThunderGradient(w == 2 ? 1.0F : 0.0F);
         }
      }
   }
}
