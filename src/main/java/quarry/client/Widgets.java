package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** Inventory HUD, график FPS/Ping, мини-карта. */
@Environment(EnvType.CLIENT)
final class Widgets {
   private static final int N = 60;
   private static final int[] FPS = new int[N];
   private static final int[] PING = new int[N];
   private static long lastSample;

   private static final int CELLS = 32;
   private static final int[] MAP = new int[CELLS * CELLS];
   private static int mapFrame;

   static void render(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
      if (Config.get("hud_graph")) sample(mc);
      if (Config.get("hud_inventory")) {
         inventory(ctx, mc, sw, sh);
      }

      if (Config.get("hud_graph")) {
         graph(ctx, mc, sw, sh);
      }

      if (Config.get("hud_minimap")) {
         minimap(ctx, mc, sw, sh);
      }
   }

   private static int px(String id, int sw, int w) {
      int c = Config.setting(id, "pos");
      return c % 2 == 0 ? 8 : sw - w - 8;
   }

   private static int py(String id, int sh, int h) {
      int c = Config.setting(id, "pos");
      return c < 2 ? 46 : sh - h - 30;
   }

   private static void sample(MinecraftClient mc) {
      long now = System.currentTimeMillis();
      if (now - lastSample >= 250L) {
         lastSample = now;
         System.arraycopy(FPS, 1, FPS, 0, N - 1);
         System.arraycopy(PING, 1, PING, 0, N - 1);
         FPS[N - 1] = mc.getCurrentFps();
         PING[N - 1] = Info.ping(mc);
      }
   }

   private static void inventory(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
      int w = 9 * 18 + 8;
      int h = 3 * 18 + 8;
      int x = px("hud_inventory", sw, w);
      int y = py("hud_inventory", sh, h);
      Hud.widget("hud_inventory",x,y,w,h,()->{
         Hud.card(x, y, w, h, 10);
         for (int i = 0; i < 27; i++) {
            Ui.rrect(ctx,x+5+i%9*18,y+5+i/9*18,16,16,3,0x16FFFFFF);
            ItemStack st = mc.player.getInventory().getStack(9 + i);
            if (!st.isEmpty()) {
               int ix = x + 4 + i % 9 * 18 + 1;
               int iy = y + 4 + i / 9 * 18 + 1;
               ctx.drawItem(st, ix, iy);
               ctx.drawStackOverlay(mc.textRenderer, st, ix, iy);
            }
         }
      });
   }

   private static void graph(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
      boolean ping = Config.setting("hud_graph", "mode") == 1;
      int[] data = ping ? PING : FPS;
      int w = N * 2 + 12;
      int h = 46;
      int x = px("hud_graph", sw, w);
      int y = py("hud_graph", sh, h);
      Hud.widget("hud_graph",x,y,w,h,()->{
         Hud.card(x, y, w, h, 10);
         int max = 1;
         for (int v : data) {
            max = Math.max(max, v);
         }

         max = ping ? Math.max(max, 100) : Math.max(max, 60);
         int acc = Config.uiAccent() & 0xFFFFFF;
         for (int i = 0; i < N; i++) {
            int bh = Math.round((float)data[i] / max * (h - 18));
            if (bh > 0) {
               int a = 90 + 150 * i / N;
               ctx.fill(x + 6 + i * 2, y + h - 6 - bh, x + 8 + i * 2, y + h - 6, a << 24 | acc);
            }
         }

         String t = (ping ? "Ping " : "FPS ") + data[N - 1];
         ctx.drawText(mc.textRenderer, t, x + 7, y + 5, -1, false);
      });
   }

   private static void minimap(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
      int cell = 3 + Config.setting("hud_minimap", "size");
      int bpc = 1 + Config.setting("hud_minimap", "zoom");
      int size = CELLS * cell;
      int x = px("hud_minimap", sw, size + 8);
      int y = py("hud_minimap", sh, size + 8);
      if (mapFrame++ % 10 == 0) {
         refresh(mc, bpc);
      }

      Hud.widget("hud_minimap",x,y,size+8,size+8,()->{
         Hud.card(x, y, size + 8, size + 8, 10);
         int ox = x + 4;
         int oy = y + 4;
         for (int gz = 0; gz < CELLS; gz++) {
            int gx = 0;
            while (gx < CELLS) {
               int col = MAP[gz * CELLS + gx];
               int end = gx + 1;
               while (end < CELLS && MAP[gz * CELLS + end] == col) {
                  end++;
               }

               if (col != 0) {
                  ctx.fill(ox + gx * cell, oy + gz * cell, ox + end * cell, oy + (gz + 1) * cell, 0xFF000000 | col);
               }

               gx = end;
            }
         }

         int cx = ox + size / 2;
         int cy = oy + size / 2;
         ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFFFFFFF);
         double yaw = Math.toRadians(mc.player.getYaw());
         int dx = (int)Math.round(-Math.sin(yaw) * 7.0);
         int dy = (int)Math.round(Math.cos(yaw) * 7.0);
         ctx.fill(cx + dx - 1, cy + dy - 1, cx + dx + 1, cy + dy + 1, 0xFFFF4040);
      });
   }

   private static void refresh(MinecraftClient mc, int bpc) {
      if (mc.world == null || mc.player == null) {
         return;
      }

      int pxw = mc.player.getBlockX();
      int pzw = mc.player.getBlockZ();
      int py = mc.player.getBlockY();
      for (int gz = 0; gz < CELLS; gz++) {
         for (int gx = 0; gx < CELLS; gx++) {
            int wx = pxw + (gx - CELLS / 2) * bpc;
            int wz = pzw + (gz - CELLS / 2) * bpc;
            int color = 0;
            if (mc.world.isChunkLoaded(wx >> 4, wz >> 4)) {
               int y = mc.world.getTopY(Heightmap.Type.WORLD_SURFACE, wx, wz) - 1;
               BlockPos pos = new BlockPos(wx, y, wz);
               int c = mc.world.getBlockState(pos).getMapColor(mc.world, pos).color;
               if (c != 0) {
                  float f = Math.max(0.65F, Math.min(1.15F, 0.9F + (y - py) * 0.015F));
                  int r = Math.min(255, Math.round((c >> 16 & 0xFF) * f));
                  int g = Math.min(255, Math.round((c >> 8 & 0xFF) * f));
                  int b = Math.min(255, Math.round((c & 0xFF) * f));
                  color = r << 16 | g << 8 | b;
               }
            }

            MAP[gz * CELLS + gx] = color;
         }
      }
   }
}
