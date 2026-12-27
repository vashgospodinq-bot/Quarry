package quarry.client;

import java.time.LocalDate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.World;

/** Cinematic overlays with hand-drawn particles (no vanilla particles). */
final class Scenes {
   private static Object world;
   private static long joinedAt, biomeAt, waterAt, respawnAt, saluteAt, stillSince;
   static int air(){
      return Config.get("biomeair")?zone():0;
   }
   static boolean cold(){return frost>.44F;}
   static int zone(){
      if(biomeKey.matches(".*(snow|ice|frozen|peak|taiga).*"))return 1;
      if(biomeKey.matches(".*(desert|badlands|savanna|nether|basalt).*"))return 2;
      if(biomeKey.matches(".*(swamp|forest|jungle|grove).*"))return 3;
      if(biomeKey.matches(".*(ocean|beach|river).*"))return 4;
      return 5;
   }
   private static String biome = "", biomeKey = "";
   private static boolean wet, dead;
   private static int level = -1;
   private static double lx, ly, lz;
   private static float yaw, pitch, frost, hell, sleep;

   private Scenes() {}

   static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(Scenes::tick);
      ScreenEvents.AFTER_INIT.register((client, screen, initialWidth, initialHeight) -> {
         if(client.world==null||screen instanceof net.minecraft.client.gui.screen.DisconnectedScreen)
            ScreenEvents.afterRender(screen).register((s,g,mx,my,delta)->Ledger.recap(client,g,s.width,s.height));
         if(screen instanceof net.minecraft.client.gui.screen.DisconnectedScreen){
            ScreenEvents.afterRender(screen).register((s,g,mx,my,delta)->{
               if(!Config.get("disconnectui"))return;
               int w=s.width,h=s.height;
               g.fillGradient(0,0,w,Math.min(44,h/6),0xbe381854,0x00381854);
               OrbitScene.stars(g,0,0,w,Math.max(1,h/8),System.nanoTime()*1e-9,36);
               if(h>170)g.drawCenteredTextWithShadow(client.textRenderer,"QUARRY   /   Отключение",w/2,8,0xffe3cbff);
               Ui.themeBand(g,0,h-3,w,3,0,Config.theme(),.9F);
            });
         }else if (screen instanceof LevelLoadingScreen) {
            long start = System.nanoTime();
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> {
               if (Config.get("scene_loading")) loading(g, client.textRenderer, s.width, s.height, start);
            });
         } else if (screen instanceof DeathScreen) {
            long start = System.nanoTime();
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> {
               if (Config.get("scene_death")) death(g, s.width, s.height, start);
            });
         }
      });
   }

   private static void tick(MinecraftClient mc) {
      ClientPlayerEntity p = mc.player;
      if (mc.world == null || p == null) { world = null; level = -1; return; }
      long now = System.nanoTime();
      if (world != mc.world) {
         world = mc.world;
         joinedAt = now;
         biomeKey = "";
         wet = p.isSubmergedInWater();
         stillSince = now;
      }
      var key = mc.world.getBiome(p.getBlockPos()).getKey().orElse(null);
      String next = key == null ? "" : key.getValue().getPath();
      if (!next.equals(biomeKey) && !next.isEmpty()) {
         boolean first=biomeKey.isEmpty();
         biomeKey = next;
         Ledger.biome(first);
         biome = Text.translatable("biome." + key.getValue().getNamespace() + "." + next).getString();
         biomeAt = now;
      }
      boolean under = p.isSubmergedInWater();
      if (wet && !under) waterAt = now;
      wet = under;
      boolean down = p.getHealth() <= 0F;
      if (dead && !down) respawnAt = now;
      dead = down;
      if (level >= 0 && p.experienceLevel > level) saluteAt = now;
      level = p.experienceLevel;
      if (p.getX() != lx || p.getY() != ly || p.getZ() != lz || p.getYaw() != yaw || p.getPitch() != pitch || mc.currentScreen != null) stillSince = now;
      lx = p.getX(); ly = p.getY(); lz = p.getZ(); yaw = p.getYaw(); pitch = p.getPitch();
      boolean cold = biomeKey.contains("snow") || biomeKey.contains("frozen") || biomeKey.contains("ice");
      frost += ((cold ? 1F : 0F) - frost) * .05F;
      hell += ((mc.world.getRegistryKey() == World.NETHER ? 1F : 0F) - hell) * .05F;
      sleep += ((p.isSleeping() ? 1F : 0F) - sleep) * .06F;
   }

   static void hud(DrawContext g) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null) return;
      int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();
      long now = System.nanoTime();
      double t = (now % 600_000_000_000L) * 1e-9;
      int a = Config.accent() & 0xFFFFFF, b = Config.accent2() & 0xFFFFFF;

      if (frost > .02F && Config.get("scene_frost")) {
         edges(g, w, h, 0xBFE4FF, frost * .5F);
         for (int i = 0; i < 44; i++) {
            boolean left = i % 2 == 0;
            float x = left ? 0 : w, y = rnd(i) * h, len = (8 + rnd(i + 9) * 26) * frost;
            float dir = (left ? 0F : (float)Math.PI) + (rnd(i + 3) - .5F) * 1.4F;
            float ex = x + (float)Math.cos(dir) * len, ey = y + (float)Math.sin(dir) * len;
            line(g, x, y, ex, ey, argb(0xE6F6FF, .5F * frost));
            for (int s = -1; s <= 1; s += 2)
               line(g, (x + ex) / 2, (y + ey) / 2, (x + ex) / 2 + (float)Math.cos(dir + s * .8F) * len * .35F,
                  (y + ey) / 2 + (float)Math.sin(dir + s * .8F) * len * .35F, argb(0xD4EEFF, .4F * frost));
         }
      }
      if (hell > .02F && Config.get("scene_nether")) {
         edges(g, w, h, 0xFF4A12, hell * .28F);
         for (int i = 0; i < 46; i++) {
            float life = (float)((t * (.12 + rnd(i) * .2) + rnd(i + 5)) % 1.0);
            float side = rnd(i + 2) < .5F ? rnd(i + 7) * w * .18F : w - rnd(i + 7) * w * .18F;
            dot(g, side + (float)Math.sin(t * 2 + i) * 5, h - life * h * .8F, i % 3 == 0 ? 0xFFD36A : 0xFF6A22, hell * (1 - life));
         }
      }
      if (sleep > .02F && Config.get("scene_sleep")) {
         g.fill(0, 0, w, h, argb(0x060A24, sleep * .55F));
         for (int i = 0; i < 80; i++)
            star(g, rnd(i) * w, rnd(i + 31) * h * .75F, i % 11 == 0 ? 3 : 1, 0xEAF0FF, sleep * (.45F + .45F * (float)Math.sin(t * 1.7 + i)));
         float fall = (float)((t * .35) % 1.0);
         line(g, w * (.85F - fall * .6F), h * (.08F + fall * .3F), w * (.85F - fall * .6F) + 28, h * (.08F + fall * .3F) - 14, argb(a, sleep * (1 - fall)));
      }
      float water = age(now, waterAt, 2.2F);
      if (water < 1F && Config.get("scene_water")) {
         float fade = 1F - water;
         g.fill(0, 0, w, h, argb(0x3AA8FF, .16F * fade * fade));
         for (int i = 0; i < 34; i++) {
            float x = rnd(i + 40) * w, y = rnd(i + 80) * h * .8F + water * (30 + rnd(i) * 90);
            line(g, x, y - 4 - rnd(i + 2) * 14, x, y, argb(0x9FD8FF, .35F * fade));
            dot(g, x, y, 0xDDF3FF, fade);
         }
      }
      float wave = age(now, respawnAt, 1.6F);
      if (wave < 1F && Config.get("scene_respawn")) {
         float r = 10 + wave * Math.max(w, h) * .65F;
         g.fill(0, 0, w, h, argb(a, .22F * (1 - wave)));
         for (int i = 0; i < 96; i++) {
            double q = i / 96.0 * Math.PI * 2 + wave;
            float x = w / 2F + (float)Math.cos(q) * r, y = h / 2F + (float)Math.sin(q) * r * .65F;
            star(g, x, y, i % 4 == 0 ? 3 : 1, i % 2 == 0 ? a : b, 1 - wave);
         }
      }
      float up = age(now, saluteAt, 2.4F);
      if (up < 1F && Config.get("surprise_salute")) {
         for (int burst = 0; burst < 3; burst++) {
            float q = up * 1.35F - burst * .17F;
            if (q <= 0 || q >= 1) continue;
            float cx = w * (.28F + .22F * burst), cy = h * (burst == 1 ? .2F : .3F);
            for (int i = 0; i < 36; i++) {
               double dir = i / 36.0 * Math.PI * 2;
               float speed = (26 + rnd(i + burst * 50) * 34) * (1 - (1 - q) * (1 - q));
               float x = cx + (float)Math.cos(dir) * speed, y = cy + (float)Math.sin(dir) * speed + q * q * 26;
               line(g, x, y, x - (float)Math.cos(dir) * 5 * (1 - q), y - (float)Math.sin(dir) * 5 * (1 - q), argb(burst == 1 ? b : a, 1 - q));
               dot(g, x, y, 0xFFF4D0, 1 - q);
            }
         }
      }
      if (Config.get("surprise_constellation") && now - stillSince > 30_000_000_000L) {
         float in = Math.min(1F, (now - stillSince - 30_000_000_000L) * 4e-10F);
         g.fill(0, 0, w, h, argb(0x05060F, .4F * in));
         float[] xs = new float[40], ys = new float[40];
         for (int i = 0; i < 40; i++) {
            xs[i] = rnd(i + 200) * w + (float)Math.sin(t * .23 + i) * 18;
            ys[i] = rnd(i + 260) * h + (float)Math.cos(t * .19 + i * 1.7) * 14;
         }
         for (int i = 0; i < 40; i++) {
            for (int j = i + 1; j < 40; j++) {
               float d = (float)Math.hypot(xs[i] - xs[j], ys[i] - ys[j]);
               if (d < 80) line(g, xs[i], ys[i], xs[j], ys[j], argb(a, in * (1 - d / 80) * .7F));
            }
            star(g, xs[i], ys[i], i % 7 == 0 ? 3 : 1, 0xFFFFFF, in);
         }
      }
      LocalDate day = LocalDate.now();
      if (Config.get("surprise_garland") && (day.getMonthValue() == 12 || day.getMonthValue() == 1 && day.getDayOfMonth() <= 10)) {
         garland(g, w, t);
      }
      float title = age(now, biomeAt, 3.2F);
      if (title < 1F && Config.get("scene_biome") && mc.currentScreen == null) {
         float in = Math.min(1F, Math.min(title * 5F, (1F - title) * 4F));
         if (in > .05F) {
            TextRenderer font = mc.textRenderer;
            int y = h / 5;
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(w / 2F, y - (1 - in) * 8);
            g.getMatrices().scale(2F, 2F);
            g.drawCenteredTextWithShadow(font, biome, 0, 0, argb(0xFFFFFF, in));
            g.getMatrices().popMatrix();
            float half = (font.getWidth(biome) + 16) * in;
            line(g, w / 2F - half, y + 22, w / 2F, y + 22, argb(a, in));
            line(g, w / 2F, y + 22, w / 2F + half, y + 22, argb(b, in));
            star(g, w / 2F - half, y + 22, 3, a, in);
            star(g, w / 2F + half, y + 22, 3, b, in);
         }
      }
      float join = age(now, joinedAt, 1.8F);
      if (join < 1F && Config.get("scene_wake")) {
         float k = (1 - join) * (1 - join) * (1 - join);
         g.fill(0, 0, w, h, argb(0x05060C, k));
         g.fill(0, 0, w, (int)(h * .5F * k), 0xFF000000);
         g.fill(0, h - (int)(h * .5F * k), w, h, 0xFF000000);
      }
   }

   private static final Identifier BRANCH = tex("xmas_branch"), BULB = tex("xmas_bulb"), CAP = tex("xmas_cap"), GLOW = tex("xmas_glow");
   private static final int[] BULBS = {0xFF4655, 0xFFC33C, 0x3CDC78, 0x46B4FF, 0xC86EFF};

   private static Identifier tex(String name) {
      return Identifier.of("quarry_client", "textures/gui/" + name + ".png");
   }

   private static void image(DrawContext g, Identifier id, int x, int y, int w, int h, int tw, int th, int color) {
      g.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0F, 0F, w, h, tw, th, tw, th, color);
   }

   private static void garland(DrawContext g, int w, double t) {
      for (int x = 0; x < w; x += 96) image(g, BRANCH, x, 0, 96, 30, 288, 90, 0xFFFFFFFF);
      for (int x = 12, i = 0; x < w; x += 24, i++) {
         int y = 4 + (int)Math.round(7 * Math.sin(Math.PI * (x % 96) / 96.0));
         int c = BULBS[i % BULBS.length];
         float lit = .5F + .5F * (float)Math.sin(t * 2.2 - i * .9);
         g.getMatrices().pushMatrix();
         g.getMatrices().translate(x, y);
         g.getMatrices().rotate((float)Math.sin(t * 1.3 + i * 1.7) * .09F);
         image(g, GLOW, -13, -5, 26, 26, 64, 64, argb(c, .2F + lit * .5F));
         int r = (int)((c >> 16 & 255) * (.6F + .4F * lit)), gr = (int)((c >> 8 & 255) * (.6F + .4F * lit)), b = (int)((c & 255) * (.6F + .4F * lit));
         image(g, BULB, -4, 0, 9, 14, 27, 42, 0xFF000000 | r << 16 | gr << 8 | b);
         image(g, CAP, -4, 0, 9, 14, 27, 42, 0xFFFFFFFF);
         g.getMatrices().popMatrix();
      }
   }

   private static void loading(DrawContext g, TextRenderer font, int w, int h, long start) {
      long now = System.nanoTime();
      double t = (now % 600_000_000_000L) * 1e-9;
      int a = Config.accent() & 0xFFFFFF, b = Config.accent2() & 0xFFFFFF;
      g.fillGradient(0, 0, w, h, 0xFF070A18, 0xFF150B28);
      for (int i = 0; i < 110; i++)
         star(g, (float)((rnd(i) * w + t * (2 + i % 6)) % w), rnd(i + 17) * h, i % 13 == 0 ? 3 : 1, i % 3 == 0 ? a : 0xFFFFFF,
            .35F + .35F * (float)Math.sin(t * 2 + i));
      float cx = w / 2F, cy = h / 2F - 22;
      OrbitScene.draw(g,(int)cx,(int)cy,Math.min(210,h*2/3),t);
      g.getMatrices().pushMatrix();
      g.getMatrices().translate(cx, cy + 56);
      g.getMatrices().scale(2F, 2F);
      g.drawCenteredTextWithShadow(font, "QUARRY", 0, 0, 0xFFFFFFFF);
      g.getMatrices().popMatrix();
      int bw = Math.min(220, w - 40), bx = (w - bw) / 2, by = (int)cy + 84;
      g.fill(bx, by, bx + bw, by + 3, 0x40FFFFFF);
      int seg = bw / 3, at = (int)((t * .7 % 1.0) * (bw + seg)) - seg;
      g.fill(bx + Math.max(0, at), by, bx + Math.min(bw, at + seg), by + 3, 0xFF000000 | a);
      g.drawCenteredTextWithShadow(font, "Загружаем мир…", w / 2, by + 12, 0xFFB9C2E0);
   }

   private static void death(DrawContext g, int w, int h, long start) {
      long now = System.nanoTime();
      float in = age(now, start, 1.2F);
      double t = (now % 600_000_000_000L) * 1e-9;
      edges(g, w, h, 0x12040A, in * .85F);
      for (int i = 0; i < 70; i++) {
         float life = (float)((t * (.05 + rnd(i) * .09) + rnd(i + 11)) % 1.0);
         float x = rnd(i + 23) * w + (float)Math.sin(t + i) * 9;
         dot(g, x, life * h, i % 5 == 0 ? 0xFF5A4A : 0x9A93A8, in * (1 - life) * .8F);
      }
   }

   private static void edges(DrawContext g, int w, int h, int rgb, float alpha) {
      int depth = Math.max(16, h / 7);
      for (int i = 0; i < depth; i += 2) {
         float k = 1F - (float)i / depth;
         int c = argb(rgb, alpha * k * k);
         g.fill(i, i, w - i, i + 2, c);
         g.fill(i, h - i - 2, w - i, h - i, c);
         g.fill(i, i + 2, i + 2, h - i - 2, c);
         g.fill(w - i - 2, i + 2, w - i, h - i - 2, c);
      }
   }

   private static void dot(DrawContext g, float x, float y, int rgb, float alpha) {
      int ix = (int)x, iy = (int)y;
      g.fill(ix - 1, iy, ix + 2, iy + 1, argb(rgb, alpha * .35F));
      g.fill(ix, iy - 1, ix + 1, iy + 2, argb(rgb, alpha * .35F));
      g.fill(ix, iy, ix + 1, iy + 1, argb(rgb, alpha));
   }

   private static void star(DrawContext g, float x, float y, int r, int rgb, float alpha) {
      int ix = (int)x, iy = (int)y;
      if (r > 1) {
         g.fill(ix - r, iy, ix + r + 1, iy + 1, argb(rgb, alpha * .55F));
         g.fill(ix, iy - r, ix + 1, iy + r + 1, argb(rgb, alpha * .55F));
      }
      dot(g, x, y, rgb, alpha);
   }

   private static void line(DrawContext g, float x1, float y1, float x2, float y2, int color) {
      float len = (float)Math.hypot(x2 - x1, y2 - y1);
      if (len < .5F || (color >>> 24) == 0) return;
      g.getMatrices().pushMatrix();
      g.getMatrices().translate(x1, y1);
      g.getMatrices().rotate((float)Math.atan2(y2 - y1, x2 - x1));
      g.fill(0, 0, (int)Math.ceil(len), 1, color);
      g.getMatrices().popMatrix();
   }

   private static float age(long now, long since, float seconds) {
      return since == 0 ? 1F : Math.min(1F, (now - since) / (seconds * 1e9F));
   }

   private static float rnd(int n) {
      double v = Math.sin(n * 91.7 + 13.1) * 43758.5453;
      return (float)(v - Math.floor(v));
   }

   private static int argb(int rgb, float alpha) {
      return (int)(Math.max(0F, Math.min(1F, alpha)) * 255F) << 24 | rgb & 0xFFFFFF;
   }
}
