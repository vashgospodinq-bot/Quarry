package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;

/** Камера: Freelook, Cinematic, зум колёсиком, цвет воды. */
@Environment(EnvType.CLIENT)
public final class CamFx {
   public static boolean freelook;
   public static float yaw;
   public static float pitch;
   public static boolean cinematic;
   public static float zoomAdj;
   private static Perspective prevPersp;
   private static boolean changedPersp;
   private static final Smooth BOOST = new Smooth();
   private static final Smooth IDLE = new Smooth();

   static void tick(MinecraftClient mc, boolean freelookKey, boolean cinematicPressed, boolean zoomHeld) {
      boolean systemLook=SystemCore.on("free_look")&&SystemCore.held((int)SystemCore.num("free_look.look_key"));
      boolean want = systemLook || Config.get("freelook") && mc.currentScreen == null && mc.player != null && freelookKey;
      if (want && !freelook) {
         yaw = mc.player.getYaw();
         pitch = mc.player.getPitch();
         if ((systemLook?SystemCore.yes("free_look.auto_third_person"):Config.setting("freelook", "f5") == 1) && mc.options.getPerspective().isFirstPerson()) {
            prevPersp = mc.options.getPerspective();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            changedPersp = true;
         }
      }

      if (!want && freelook && changedPersp) {
         mc.options.setPerspective(prevPersp);
         changedPersp = false;
      }

      freelook = want;
      if (cinematicPressed && Config.get("cinematic") && mc.currentScreen == null) {
         cinematic = !cinematic;
         mc.options.smoothCameraEnabled = cinematic;
         Hud.notice("Cinematic  " + (cinematic ? "On" : "Off"));
      }

      if (cinematic && !Config.get("cinematic")) {
         cinematic = false;
         mc.options.smoothCameraEnabled = false;
      }

      if (!zoomHeld) {
         zoomAdj = 0.0F;
      }
   }

   public static void look(double dx, double dy) {
      yaw += (float)dx * 0.15F;
      pitch = Math.max(-90.0F, Math.min(90.0F, pitch + (float)dy * 0.15F));
   }

   private static final int[] TINTS = {0, 0xD9731A, 0xE8C547, 0xF28BC3, 0x9B5DE5, 0x4D8BE8, 0x3FD0E8, -1};

   /** Цвет травы или листвы по выбранному пресету; 0 = стандартный. */
   public static int tint(String feature) {
      int seasonal=Habitat.tint(feature);
      if(seasonal!=0 && !Config.get(feature))return seasonal;
      if (!Config.get(feature)) {
         return 0;
      }

      int v = TINTS[Math.max(0, Math.min(TINTS.length - 1, Config.setting(feature, "color")))];
      return v == -1 ? Config.uiAccent() & 0xFFFFFF : v;
   }

   public static float fovBoost() {
      MinecraftClient mc = MinecraftClient.getInstance();
      float target = Config.get("sprintfov") && mc.player != null && mc.player.isSprinting() ? (float)Config.setting("sprintfov", "amount") : 0.0F;
      return BOOST.to(target, 7.0F);
   }

   /** Смещение камеры: [рыскание, тангаж] от тряски при уроне и «дыхания». */
   public static float[] camOffsets() {
      MinecraftClient mc = MinecraftClient.getInstance();
      float yawOff = 0.0F;
      float pitchOff = 0.0F;
      if (mc.player != null && !mc.isPaused()) {
         double t = System.currentTimeMillis() / 1000.0;
         if (Config.get("camshake") && mc.player.hurtTime > 0) {
            float amp = mc.player.hurtTime / 10.0F * Config.setting("camshake", "strength") * 0.5F;
            yawOff += (float)Math.sin(t * 70.0) * amp;
            pitchOff += (float)Math.cos(t * 83.0) * amp;
         }

         boolean idle = mc.player.getVelocity().horizontalLengthSquared() < 0.0004;
         float k = IDLE.to(Config.get("cambreath") && idle ? 1.0F : 0.0F, 3.0F);
         if (k > 0.001F) {
            yawOff += (float)Math.sin(t * 0.7) * 0.25F * k;
            pitchOff += (float)Math.sin(t * 1.1) * 0.35F * k;
         }
      }

      return new float[]{yawOff, pitchOff};
   }

   public static int waterColor() {
      if (!Config.get("watertint")) {
         return 0;
      }

      switch (Config.setting("watertint", "color")) {
         case 1:
            return 0x3FD0E8;
         case 2:
            return 0x3F76E4;
         case 3:
            return 0x9B5DE5;
         case 4:
            return 0xF15BB5;
         case 5:
            return 0x3EDC81;
         case 6:
            return Config.uiAccent() & 0xFFFFFF;
         default:
            return 0;
      }
   }
}
