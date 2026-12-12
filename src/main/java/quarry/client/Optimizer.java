package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.client.option.GraphicsMode;

@Environment(EnvType.CLIENT)
public class Optimizer {
   private static boolean applied = false;
   private static int sig = 0;
   private static int oRd;
   private static int oSim;
   private static int oBlend;
   private static int oFps;
   private static boolean oShadows;
   private static boolean oVsync;
   private static ParticlesMode oParticles;
   private static CloudRenderMode oClouds;
   private static GraphicsMode oGfx;

   private static int signature() {
      int h = 7;

      for (String k : new String[]{"rd", "sim", "particles", "clouds", "shadows", "blend", "gfx", "fps", "vsync"}) {
         h = h * 31 + Config.setting("optimize", k);
      }

      return h;
   }

   public static void tick(MinecraftClient mc) {
      if (mc.options != null) {
         if (Config.get("optimize")) {
            int s = signature();
            if (!applied) {
               save(mc.options);
               applied = true;
               apply(mc.options);
               sig = s;
            } else if (s != sig) {
               apply(mc.options);
               sig = s;
            }
         } else if (applied) {
            restore(mc);
         }
      }
   }

   public static void restore(MinecraftClient mc) {
      if (applied && mc.options != null) {
         GameOptions o = mc.options;
         o.getViewDistance().setValue(oRd);
         o.getSimulationDistance().setValue(oSim);
         o.getBiomeBlendRadius().setValue(oBlend);
         o.getMaxFps().setValue(oFps);
         o.getEntityShadows().setValue(oShadows);
         o.getEnableVsync().setValue(oVsync);
         o.getParticles().setValue(oParticles);
         o.getCloudRenderMode().setValue(oClouds);
         o.getGraphicsMode().setValue(oGfx);
         applied = false;
      }
   }

   private static void save(GameOptions o) {
      oRd = (Integer)o.getViewDistance().getValue();
      oSim = (Integer)o.getSimulationDistance().getValue();
      oBlend = (Integer)o.getBiomeBlendRadius().getValue();
      oFps = (Integer)o.getMaxFps().getValue();
      oShadows = (Boolean)o.getEntityShadows().getValue();
      oVsync = (Boolean)o.getEnableVsync().getValue();
      oParticles = (ParticlesMode)o.getParticles().getValue();
      oClouds = (CloudRenderMode)o.getCloudRenderMode().getValue();
      oGfx = (GraphicsMode)o.getGraphicsMode().getValue();
   }

   private static void apply(GameOptions o) {
      o.getViewDistance().setValue(Config.setting("optimize", "rd"));
      o.getSimulationDistance().setValue(Config.setting("optimize", "sim"));
      int p = Config.setting("optimize", "particles");
      if (p == 1) {
         o.getParticles().setValue(ParticlesMode.DECREASED);
      }

      if (p == 2) {
         o.getParticles().setValue(ParticlesMode.MINIMAL);
      }

      if (Config.setting("optimize", "clouds") == 0) {
         o.getCloudRenderMode().setValue(CloudRenderMode.OFF);
      }

      if (Config.setting("optimize", "shadows") == 0) {
         o.getEntityShadows().setValue(false);
      }

      if (Config.setting("optimize", "blend") == 0) {
         o.getBiomeBlendRadius().setValue(0);
      }

      if (Config.setting("optimize", "gfx") == 0) {
         o.getGraphicsMode().setValue(GraphicsMode.FAST);
      }

      if (Config.setting("optimize", "fps") == 0) {
         o.getMaxFps().setValue(260);
      }

      if (Config.setting("optimize", "vsync") == 0) {
         o.getEnableVsync().setValue(false);
      }
   }
}
