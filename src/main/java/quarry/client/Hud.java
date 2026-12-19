package quarry.client;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import org.lwjgl.glfw.GLFW;
import quarry.client.mixin.BossBarAccessor;

@Environment(EnvType.CLIENT)
public class Hud {
   private static final int BG = -1071967728;
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final Map<String, Smooth> SM = new HashMap<>();
   private static final Map<String, String[]> LAST = new HashMap<>();
   private static final Map<String, Boolean> PREV = new HashMap<>();
   private static final List<Hud.Toast> TOASTS = new ArrayList<>();
   private static List<Hud.Box> hits = new ArrayList<>();
   private static List<Hud.Box> prevHits = new ArrayList<>();
   private static boolean edit = false;
   private static boolean wasDown = false;
   private static boolean wasRight = false;
   private static String dragId = null;
   private static double lastMx;
   private static double lastMy;
   private static int SH;
   private static float shift = 0.0F;
   private static int handsMode = 0;
   private static float hx;
   private static float hy;
   private static float hs;
   private static String handsPre = "";
   private static DrawContext G;
   private static TextRenderer TR;
   private static int ACC;
   private static int ACC2;
   private static int SW;
   private static int tgtId = -1;
   private static String tgtName = "";
   private static double tgtDist = 0.0;
   private static float tgtHp = 0.0F;
   private static float tgtMax = 1.0F;
   private static String lastAlert = "";
   private static String noticeText = "";
   private static long noticeAt = 0L;
   private static double tgtX;
   private static double tgtY;
   private static double tgtZ;
   private static double tgtH = 1.8;
   private static List<String[]> potRows = new ArrayList<>();
   private static List<Integer> potCols = new ArrayList<>();

   public static float shift() {
      return shift;
   }

   public static float scaleOf(String id) {
      if (!Config.get("hudscale")) {
         return 1.0F;
      } else {
         Float e = Config.HUD_SCALE.get(id);
         return Math.max(0.5F, Math.min(2.2F, (float)Config.setting("hudscale", "global") / 100.0F * (e == null ? 1.0F : e)));
      }
   }

   private static void begin(int x, int y, float sc) {
      G.getMatrices().pushMatrix();
      G.getMatrices().translate((float)x, (float)y);
      G.getMatrices().scale(sc, sc);
      G.getMatrices().translate((float)(-x), (float)(-y));
   }

   private static void end() {
      G.getMatrices().popMatrix();
   }

   private static final java.util.Map<String, Integer> WIDTHS = new java.util.HashMap<>();

   /** Ширина, которая не прыгает: цифры считаются нулями, и плашка никогда не сжимается. */
   private static int stable(String key, String value, String template) {
      String norm = value.replaceAll("[0-9]", "0");
      return WIDTHS.merge(key, Math.max(Ui.width(TR, norm, true), Ui.width(TR, template, true)), Math::max);
   }

   private static String template(String id) {
      if (id.contains("coord")) {
         return "0000  000  0000  south";
      } else if (id.contains("speed")) {
         return "00.0 b/s";
      } else {
         return "000";
      }
   }

   static void card(int x, int y, int w, int h, int r) {
      Ui.glass(G, x, y, w, h, r);
   }

   public static boolean scaleAt(double mx, double my, int dir) {
      for (int i = prevHits.size() - 1; i >= 0; i--) {
         Hud.Box b = prevHits.get(i);
         if (mx >= (double)b.x() && mx < (double)(b.x() + b.w()) && my >= (double)b.y() && my < (double)(b.y() + b.h())) {
            Float e = Config.HUD_SCALE.get(b.id());
            float v = Math.max(0.5F, Math.min(2.2F, (e == null ? 1.0F : e) + (float)dir * 0.08F));
            Config.HUD_SCALE.put(b.id(), v);
            Config.save();
            notice("Size  " + Math.round(v * 100.0F) + "%");
            return true;
         }
      }

      return false;
   }

   private static int clamp(int v, int lo, int hi) {
      return Math.max(lo, Math.min(Math.max(lo, hi), v));
   }

   private static Hud.Box boxOf(String id) {
      for (Hud.Box b : prevHits) {
         if (b.id().equals(id)) {
            return b;
         }
      }

      return null;
   }

   private static void editMouse(MinecraftClient mc, DrawContext ctx) {
      edit = mc.currentScreen instanceof ChatScreen;
      if (!edit) {
         if (dragId != null) {
            dragId = null;
            Config.save();
         }

         if (handsMode != 0) {
            handsMode = 0;
            Config.save();
         }

         wasDown = false;
         wasRight = false;
      } else {
         double mx = mc.mouse.getX() * (double)ctx.getScaledWindowWidth() / (double)mc.getWindow().getWidth();
         double my = mc.mouse.getY() * (double)ctx.getScaledWindowHeight() / (double)mc.getWindow().getHeight();
         long win = mc.getWindow().getHandle();
         boolean down = GLFW.glfwGetMouseButton(win, 0) == 1;
         boolean rdown = GLFW.glfwGetMouseButton(win, 1) == 1;
         Hud.Box over = null;

         for (int i = prevHits.size() - 1; i >= 0; i--) {
            Hud.Box b = prevHits.get(i);
            if (mx >= (double)b.x() && mx < (double)(b.x() + b.w()) && my >= (double)b.y() && my < (double)(b.y() + b.h())) {
               over = b;
               break;
            }
         }

         if (down && !wasDown && over != null) {
            dragId = over.id();
            if (!Config.HUD_POS.containsKey(dragId)) {
               Config.HUD_POS.put(dragId, new double[]{dragId.equals("al") ? (double)(over.x() + over.w()) : (double)over.x(), (double)over.y()});
            }
         }

         if (down && dragId != null) {
            double[] f = Config.HUD_POS.get(dragId);
            Hud.Box b = boxOf(dragId);
            if (f != null) {
               f[0] += mx - lastMx;
               f[1] += my - lastMy;
               if (b != null) {
                  boolean al = dragId.equals("al");
                  f[0] = Math.max(al ? (double)b.w() : 0.0, Math.min(al ? (double)ctx.getScaledWindowWidth() : (double)(ctx.getScaledWindowWidth() - b.w()), f[0]));
                  f[1] = Math.max(0.0, Math.min((double)(ctx.getScaledWindowHeight() - b.h()), f[1]));
               }
            }
         }

         if (!down && wasDown && dragId != null) {
            dragId = null;
            Config.save();
         }

         if (Config.get("hands") && over == null && dragId == null && handsMode == 0) {
            boolean offH = GLFW.glfwGetKey(win, 340) == 1 || GLFW.glfwGetKey(win, 344) == 1;
            if (down && !wasDown) {
               handsMode = 1;
               handsPre = offH ? "o" : "";
               hx = (float)Config.setting("hands", handsPre + "x");
               hy = (float)Config.setting("hands", handsPre + "y");
            } else if (rdown && !wasRight) {
               handsMode = 2;
               handsPre = offH ? "o" : "";
               hs = (float)Config.setting("hands", handsPre + "scale");
            }
         }

         if (handsMode == 1 && down) {
            hx = hx + (float)(mx - lastMx) * 0.35F;
            hy = hy - (float)(my - lastMy) * 0.35F;
            Config.setSettingQuiet("hands", handsPre + "x", clamp(Math.round(hx), -50, 50));
            Config.setSettingQuiet("hands", handsPre + "y", clamp(Math.round(hy), -50, 50));
         } else if (handsMode == 2 && rdown) {
            hs = hs - (float)(my - lastMy) * 0.5F;
            Config.setSettingQuiet("hands", handsPre + "scale", clamp(Math.round(hs), 50, 150));
         }

         if (handsMode == 1 && !down || handsMode == 2 && !rdown) {
            handsMode = 0;
            Config.save();
         }

         if (rdown && !wasRight && over != null) {
            boolean r1 = Config.HUD_POS.remove(over.id()) != null;
            boolean r2 = Config.HUD_SCALE.remove(over.id()) != null;
            if (r1 || r2) {
               Config.save();
            }
         }

         lastMx = mx;
         lastMy = my;
         wasDown = down;
         wasRight = rdown;
      }
   }

   private static void editOverlay() {
      if (edit) {
         for (Hud.Box b : hits) {
            boolean d = b.id().equals(dragId);
            int c = d ? ACC : ACC & 16777215 | -1728053248;
            if (d) {
               Ui.fill(G, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), ACC & 16777215 | 805306368);
            }

            Ui.fill(G, b.x() - 1, b.y() - 1, b.x() + b.w() + 1, b.y(), c);
            Ui.fill(G, b.x() - 1, b.y() + b.h(), b.x() + b.w() + 1, b.y() + b.h() + 1, c);
            Ui.fill(G, b.x() - 1, b.y(), b.x(), b.y() + b.h(), c);
            Ui.fill(G, b.x() + b.w(), b.y(), b.x() + b.w() + 1, b.y() + b.h(), c);
         }

         String hint = "Drag to move   \u00b7   Right click to reset";
         int w = Ui.w(TR, hint) + 22;
         Ui.glass(G, SW / 2 - w / 2, 28 + Math.round(shift), w, 19, 9);
         Ui.draw(G, TR, hint, SW / 2 - w / 2 + 11, 34 + Math.round(shift), -1, false);
         String sh2 = "Wheel over an element = its size";
         int sw2 = Ui.w(TR, sh2) + 22;
         card(SW / 2 - sw2 / 2, SH - 74, sw2, 19, 9);
         Ui.draw(G, TR, sh2, SW / 2 - sw2 / 2 + 11, SH - 68, -1, false);
         if (Config.get("hands")) {
            String hh = "Hands: LMB drag = main hand, Shift + LMB = off hand   \u00b7   RMB drag or wheel = size";
            int hw = Ui.w(TR, hh) + 22;
            Ui.glass(G, SW / 2 - hw / 2, SH - 48, hw, 19, 9);
            Ui.draw(G, TR, hh, SW / 2 - hw / 2 + 11, SH - 42, handsMode != 0 ? ACC : -1, false);
         }
      }
   }

   public static void notice(String text) {
      noticeText = text;
      noticeAt = System.currentTimeMillis();
   }

   private static Smooth sm(String k) {
      return SM.computeIfAbsent(k, x -> new Smooth());
   }

   public static void render(DrawContext ctx, RenderTickCounter tick) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null && !mc.options.hudHidden) {
         TextRenderer tr = mc.textRenderer;
         G = ctx;
         TR = tr;
         int acc = Config.uiAccent();
         ACC = acc;
         ACC2 = Config.uiAccent2();
         int accDim = acc & 16777215;
         int sw = ctx.getScaledWindowWidth();
         int sh = ctx.getScaledWindowHeight();
         SW = sw;
         SH = sh;
         List<Hud.Box> tmp = prevHits;
         prevHits = hits;
         hits = tmp;
         hits.clear();
         editMouse(mc, ctx);
         pollToggles();
         if (mc.currentScreen instanceof MenuScreen menu && !menu.isClosing()) {
            toasts();
            return;
         }

         if (Config.get("edge_glow")) {
            int al = Math.min(255, Config.setting("edge_glow", "power") * 2) << 24;
            ctx.fillGradient(0, 0, sw, 30, accDim | al, accDim);
            ctx.fillGradient(0, sh - 30, sw, sh, accDim, accDim | al);
         }

         if (Config.get("lowhp") && mc.player.getHealth() <= 6.0F) {
            int pulse = 40 + (int)(30.0 * Math.sin((double)System.currentTimeMillis() / 220.0));
            ctx.fillGradient(0, 0, sw, 50, pulse << 24 | 16719904, 16719904);
            ctx.fillGradient(0, sh - 50, sw, sh, 16719904, pulse << 24 | 16719904);
         }

         if (Config.get("ring")) {
            int rad = Config.setting("ring", "radius");

            for (int a = 0; a < 360; a += 5) {
               double r = Math.toRadians((double)a);
               int px = sw / 2 + (int)Math.round(Math.cos(r) * (double)rad);
               int py = sh / 2 + (int)Math.round(Math.sin(r) * (double)rad);
               ctx.fill(px, py, px + 1, py + 1, acc);
            }
         }

         Nametags.render(ctx, mc);
         Waypoints.render(ctx, mc, tr);
         Crosshair.render(ctx, mc);
         Crosshair.attack(ctx, mc);
         Crosshair.targetHealth(ctx, mc);
         More.hud(ctx, mc, sw, sh);
         int bars = 0;

         try {
            bars = ((BossBarAccessor)mc.inGameHud.getBossBarHud()).quarry$events().size();
         } catch (Throwable var45) {
         }

         float islandY = sm("island_y").to(4.0F + (float)bars * 19.0F, 12.0F);
         shift = islandY - 4.0F;
         boolean showFps = Config.get("hud_fps");
         boolean showName = Config.get("hud_watermark");
         float pf = sm("fps").to(!showFps && !showName ? 0.0F : 1.0F, 13.0F);
         if (pf > 0.01F) {
            String brand = "Quarry";
            String user = mc.player.getName().getString();
            String fps = String.valueOf(mc.getCurrentFps());
            int bw = Ui.width(tr, brand, true);
            int uw = Ui.w(tr, user);
            int fw = stable("fps", fps, "0000");
            int lw = Ui.w(tr, "FPS");
            int w = 24 + (showName ? bw + uw + 14 : 0) + (showFps ? fw + lw + 3 + (showName ? 14 : 0) : 0) + 9;
            int ox = sw / 2 - w / 2;
            int oy = Math.round(islandY) - Math.round((1.0F - pf) * 10.0F);
            Ui.GA = pf;
            card(ox, oy, w, 21, 10);
            // точка-индикатор с мягким ореолом
            Ui.rrect(ctx, ox + 7, oy + 6, 9, 9, 4, accDim | 0x50000000);
            Ui.rrect(ctx, ox + 9, oy + 8, 5, 5, 2, acc);
            int cx = ox + 22;
            if (showName) {
               Ui.text(ctx, tr, brand, cx, oy + 7, -1, 1.0F, true, false);
               cx += bw + 5;
               Ui.rrect(ctx, cx, oy + 9, 3, 3, 1, 0x80FFFFFF);
               cx += 9;
               Ui.draw(ctx, tr, user, cx, oy + 7, -1, false);
               cx += uw + 5;
            }

            if (showFps) {
               if (showName) {
                  Ui.rrect(ctx, cx, oy + 9, 3, 3, 1, 0x80FFFFFF);
                  cx += 9;
               }

               Ui.text(ctx, tr, fps, cx, oy + 7, -1, 1.0F, true, false);
               Ui.draw(ctx, tr, "FPS", cx + fw + 3, oy + 7, 0xB0FFFFFF, false);
            }

            Ui.GA = 1.0F;
         }

         Hud.Stack left = new Hud.Stack(6.0F, false);
         boolean on = Config.get("hud_coords");
         left.pill(
            "coords",
            on,
            "XYZ",
            !on
               ? ""
               : (int)Math.floor(mc.player.getX())
                  + "  "
                  + (int)Math.floor(mc.player.getY())
                  + "  "
                  + (int)Math.floor(mc.player.getZ())
                  + "  "
                  + mc.player.getHorizontalFacing().asString()
         );
         on = Config.get("hud_speed");
         String spv = "";
         if (on) {
            Vec3d v = mc.player.getVelocity();
            double sp = Math.sqrt(v.x * v.x + v.z * v.z) * 20.0;
            spv = Config.setting("hud_speed", "unit") == 1 ? String.format("%.0f km/h", sp * 3.6) : String.format("%.1f b/s", sp);
         }

         left.pill("speed", on, "Speed", spv);
         on = Config.get("hud_ping");
         String ping = "\u2014";
         if (on) {
            ClientPlayNetworkHandler conn = mc.getNetworkHandler();
            if (conn != null) {
               PlayerListEntry info = conn.getPlayerListEntry(mc.player.getUuid());
               if (info != null) {
                  ping = info.getLatency() + " ms";
               }
            }
         }

         left.pill("ping", on, "Ping", ping);
         on = Config.get("hud_clock");
         left.pill(
            "clock", on, "Time", !on ? "" : LocalTime.now().format(DateTimeFormatter.ofPattern(Config.setting("hud_clock", "fmt") == 1 ? "hh:mm a" : "HH:mm"))
         );
         on = Config.get("hud_world") && mc.world != null;
         String wt = "";
         if (on) {
            long dt = mc.world.getTimeOfDay() % 24000L;
            wt = String.format("%02d:%02d", (dt / 1000L + 6L) % 24L, dt % 1000L * 60L / 1000L);
         }

         left.pill("world", on, "World", wt);
         on = Config.get("hud_memory");
         String mem = "";
         if (on) {
            Runtime rt = Runtime.getRuntime();
            long used = rt.totalMemory() - rt.freeMemory() >> 20;
            mem = used + " / " + (rt.maxMemory() >> 20) + " MB";
         }

         left.pill("memory", on, "RAM", mem);
         on = Config.get("hud_session");
         left.pill("session", on, "Session", on ? Info.session() : "");
         on = Config.get("hud_direction");
         left.pill("dir", on, "Dir", on ? Info.direction(mc) : "");
         on = Config.get("hud_worldinfo");
         left.pill("biome", on, "Biome", on ? Info.biome(mc) : "");
         left.pill("light", on, "Light", on ? Info.light(mc) : "");
         on = Config.get("hud_server");
         left.pill("server", on, "Server", on ? Info.server(mc) : "");
         boolean dt = Config.get("dmgtracker") && Nametags.damageActive();
         left.pill("dmg", dt, "Damage", String.format("%.1f", Nametags.dmgTotal));
         left.pill("dps", dt, "DPS", String.format("%.1f", Nametags.dps()));
         left.pill("crits", Config.get("crit") && Combat.hits > 0, "Crits", Combat.crits + " / " + Combat.hits);
         left.pill("combat", Config.get("combattimer") && Pvp.combatLeft() > 0.0F, "Combat", String.format("%.0fs", Pvp.combatLeft()));
         left.pill("acc", Config.get("accuracy") && Pvp.swings > 0, "Accuracy", Math.min(100, Combat.hits * 100 / Math.max(1, Pvp.swings)) + "%");
         left.pill("streak", Config.get("streak"), "Streak", String.valueOf(Fx.streak));
         Hud.Stack right = new Hud.Stack(6.0F, true);
         on = Config.get("hud_cps");
         right.pill("cps", on, "CPS", String.valueOf(QuarryClient.cps()));
         on = Config.get("hud_combo");
         right.pill("combo", on, "Combo", "x" + Combat.combo);
         on = Config.get("hud_reach");
         right.pill("reach", on, "Reach", Combat.reach > 0.0 ? String.format("%.2f", Combat.reach) : "\u2014");
         boolean cdOn = Config.get("hud_cooldowns");
         Item[] its = new Item[]{
            Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.CHORUS_FRUIT, Items.SHIELD, Items.WIND_CHARGE
         };
         String[] nms = new String[]{"Pearls", "Apple", "G-Apple", "Chorus", "Shield", "Wind"};

         for (int i = 0; i < its.length; i++) {
            float cd = cdOn ? mc.player.getItemCooldownManager().getCooldownProgress(new ItemStack(its[i]), 0.0F) : 0.0F;
            right.pill("cd_" + nms[i], cdOn && cd > 0.0F, nms[i], Math.round(cd * 100.0F) + "%");
         }

         boolean itOn = Config.get("hud_items");
         int[] counts = new int[4];
         String[] names = new String[]{"Totems", "Apples", "Pearls", "Arrows"};
         if (itOn) {
            PlayerInventory inv = mc.player.getInventory();
            int apples = inv.count(Items.GOLDEN_APPLE) + inv.count(Items.ENCHANTED_GOLDEN_APPLE);
            counts = new int[]{
               inv.count(Items.TOTEM_OF_UNDYING), apples, inv.count(Items.ENDER_PEARL), inv.count(Items.ARROW)
            };
         }

         for (int i = 0; i < counts.length; i++) {
            right.pill("it_" + names[i], itOn && counts[i] > 0, names[i], "x" + counts[i]);
         }

         arrayList(right.y + 4.0F);
         LivingEntity t = Combat.target;
         boolean showT = Config.get("hud_target") && t != null && t.isAlive();
         float pt = sm("tgt").to(showT ? 1.0F : 0.0F, 12.0F);
         if (showT) {
            if (t.getId() != tgtId) {
               tgtId = t.getId();
               sm("hp").snap(Math.min(1.0F, t.getHealth() / Math.max(1.0F, t.getMaxHealth())));
            }

            tgtName = t.getName().getString();
            tgtDist = Math.sqrt(mc.player.squaredDistanceTo(t));
            tgtHp = t.getHealth();
            tgtMax = Math.max(1.0F, t.getMaxHealth());
            double[] tp = Nametags.pos(t);
            tgtX = tp[0];
            tgtY = tp[1];
            tgtZ = tp[2];
            tgtH = (double)t.getHeight();
         }

         if (pt > 0.01F) {
            String hs = String.format("%.1f / %.0f", tgtHp, tgtMax);
            String ds = String.format("%.1f m", tgtDist);
            int wx = 172;
            double[] tf = Config.HUD_POS.get("tgt");
            int tx = tf != null ? (int)Math.round(tf[0]) : sw / 2 + 28 + Math.round((1.0F - pt) * 14.0F);
            int ty = tf != null ? (int)Math.round(tf[1]) : sh / 2 + 20;
            if (tf == null && Config.setting("hud_target", "mode") == 1) {
               float[] sp = Nametags.project(tgtX, tgtY + tgtH * 0.55, tgtZ, sw, sh);
               if (sp != null) {
                  Smooth fx = sm("tgt_x");
                  Smooth fy = sm("tgt_y");
                  if (pt < 0.2F) {
                     fx.snap(sp[0] + 38.0F);
                     fy.snap(sp[1] - 19.0F);
                  }

                  tx = Math.round(fx.to(sp[0] + 38.0F, 24.0F));
                  ty = Math.round(fy.to(sp[1] - 19.0F, 24.0F));
               }
            }

            float tsc = scaleOf("tgt");
            tx = clamp(tx, 0, sw - Math.round((float)wx * tsc));
            ty = clamp(ty, 0, sh - Math.round(42.0F * tsc));
            hits.add(new Hud.Box("tgt", tx, ty, Math.round((float)wx * tsc), Math.round(42.0F * tsc)));
            begin(tx, ty, tsc);
            float frac = sm("hp").to(Math.min(1.0F, tgtHp / tgtMax), 9.0F);
            int hc = frac > 0.5F ? -8593270 : (frac > 0.25F ? -14249 : -38037);
            Ui.GA = pt;
            card(tx, ty, wx, 42, 12);
            LivingEntity te = Combat.target;
            if (te instanceof AbstractClientPlayerEntity pl && tgtName.equals(pl.getName().getString())) {
               if (pt > 0.5F) {
                  PlayerSkinDrawer.draw(ctx, pl.getSkin(), tx + 7, ty + 7, 28);
               }
            } else {
               Ui.rrect(ctx, tx + 7, ty + 7, 28, 28, 8, 0x70202A40);
               String letter = tgtName.isEmpty() ? "?" : tgtName.substring(0, 1);
               Ui.text(ctx, tr, letter, tx + 21 - (int)(Ui.width(tr, letter, true) * 0.8F), ty + 15, -1, 1.6F, true, false);
            }

            Ui.text(ctx, tr, Ui.trim(tr, tgtName, wx - 92), tx + 41, ty + 8, -1, 1.0F, true, false);
            Ui.draw(ctx, tr, ds, tx + wx - 9 - Ui.w(tr, ds), ty + 8, 0xB0FFFFFF, false);
            Ui.draw(ctx, tr, hs, tx + 41, ty + 20, 0xC8FFFFFF, false);
            Ui.rrect(ctx, tx + 41, ty + 32, wx - 50, 5, 2, 0x70202A40);
            Ui.rrect(ctx, tx + 41, ty + 32, Math.max(3, Math.round((float)(wx - 50) * frac)), 5, 2, hc);
            Ui.GA = 1.0F;
            end();
         }

         potions(ctx, mc, sh);
         int minPct = 100;
         double[] af = Config.HUD_POS.get("armor");
         int agx = af != null ? (int)Math.round(af[0]) : sw - 72;
         int agy = af != null ? (int)Math.round(af[1]) : sh - 114;
         float asc = scaleOf("armor");
         agx = clamp(agx, 0, sw - Math.round(66.0F * asc));
         agy = clamp(agy, 0, sh - Math.round(20.0F * asc));
         begin(agx, agy, asc);
         int slots = 0;

         for (EquipmentSlot slot : ARMOR) {
            ItemStack st = mc.player.getEquippedStack(slot);
            if (!st.isEmpty() && st.isDamageable()) {
               int pct = (st.getMaxDamage() - st.getDamage()) * 100 / Math.max(1, st.getMaxDamage());
               minPct = Math.min(minPct, pct);
               if (Config.get("hud_armor")) {
                  int sy = agy + 22 * slots;
                  card(agx, sy, 66, 20, 8);
                  ctx.drawItem(st, agx + 3, sy + 2);
                  int col = pct > 50 ? -8593270 : (pct > 20 ? -14249 : -38037);
                  Ui.draw(ctx, tr, pct + "%", agx + 25, sy + 3, col, false);
                  if (Config.setting("hud_armor", "bars") == 1) {
                     Ui.rrect(ctx, agx + 25, sy + 13, 34, 3, 1, 1090519039);
                     Ui.rrect(ctx, agx + 25, sy + 13, Math.max(2, 34 * pct / 100), 3, 1, col);
                  }

                  slots++;
               }
            }
         }

         end();
         if (slots > 0) {
            hits.add(new Hud.Box("armor", agx, agy, Math.round(66.0F * asc), Math.round((float)(22 * slots - 2) * asc)));
         }

         float pw = sm("warn").to(Config.get("hud_warn") && minPct < 10 ? 1.0F : 0.0F, 12.0F);
         if (pw > 0.01F) {
            String s = "Armor is breaking!";
            int wx = Ui.w(tr, s) + 18;
            int wy = 26 + Math.round(shift) - Math.round((1.0F - pw) * 8.0F);
            Ui.GA = pw;
            Ui.glass(ctx, sw / 2 - wx / 2, wy, wx, 17, 8);
            Ui.draw(ctx, tr, s, sw / 2 - wx / 2 + 9, wy + 5, -30070, false);
            Ui.GA = 1.0F;
         }

         int[] mb = Media.render(ctx, tr, sw, sh, acc, ACC2, sm("media"));
         if (mb != null) {
            hits.add(new Hud.Box("media", mb[0], mb[1], mb[2], mb[3]));
         }

         alerts(mc, ctx, sh);
         notice(ctx, sh);
         keystrokes(mc, sh);
         Widgets.render(ctx, mc, sw, sh);
         editOverlay();
         toasts();
      }
   }

   private static void potions(DrawContext ctx, MinecraftClient mc, int sh) {
      List<String[]> rows = new ArrayList<>();
      List<Integer> cols = new ArrayList<>();
      if (Config.get("hud_effects")) {
         for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            if (!Config.get("fullbright") || !e.getEffectType().equals(StatusEffects.NIGHT_VISION)) {
               int secs = e.getDuration() / 20;
               String time = e.isInfinite() ? "\u221e" : String.format("%d:%02d", secs / 60, secs % 60);
               rows.add(
                  new String[]{
                     ((StatusEffect)e.getEffectType().value()).getName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : ""),
                     time,
                     !e.isInfinite() && secs < 10 ? "1" : "0"
                  }
               );
               cols.add(0xFF000000 | ((StatusEffect)e.getEffectType().value()).getColor());
            }
         }
      }

      float p = sm("potions").to(!rows.isEmpty() ? 1.0F : 0.0F, 12.0F);
      if (!rows.isEmpty()) {
         potRows = rows;
         potCols = cols;
      }

      if (!(p <= 0.01F) && !potRows.isEmpty()) {
         int w = 70;

         for (String[] r : potRows) {
            w = Math.max(w, Ui.w(TR, r[0]) + Ui.w(TR, r[1]) + 44);
         }

         w = WIDTHS.merge("potions", Math.max(w, 110), Math::max);
         int h = 24 + potRows.size() * 15;
         double[] f = Config.HUD_POS.get("potions");
         int x = f != null ? (int)Math.round(f[0]) : 6 - Math.round((1.0F - p) * 16.0F);
         int y = f != null ? (int)Math.round(f[1]) : sh / 2 - 30;
         float psc = scaleOf("potions");
         int pw = Math.round((float)w * psc);
         int ph = Math.round((float)h * psc);
         x = clamp(x, 0, SW - pw);
         y = clamp(y, 0, SH - ph);
         hits.add(new Hud.Box("potions", x, y, pw, ph));
         begin(x, y, psc);
         Ui.GA = p;
         card(x, y, w, h, 10);
         Ui.rrect(G, x + 8, y + 7, 2, 8, 1, ACC);
         Ui.text(G, TR, "Potions", x + 15, y + 6, ACC, 1.0F, true, false);

         for (int i = 0; i < potRows.size(); i++) {
            String[] r = potRows.get(i);
            int ry = y + 22 + i * 15;
            Ui.rrect(G, x + 9, ry + 3, 6, 6, 3, potCols.get(i));
            Ui.draw(G, TR, r[0], x + 20, ry + 1, -1, false);
            Ui.draw(G, TR, r[1], x + w - 9 - Ui.w(TR, r[1]), ry + 1, r[2].equals("1") ? -30070 : -5202544, false);
         }

         Ui.GA = 1.0F;
         end();
      }
   }

   private static void notice(DrawContext ctx, int sh) {
      long age = System.currentTimeMillis() - noticeAt;
      float p = age < 1300L ? Math.min(1.0F, (float)age / 120.0F) * (age > 1000L ? 1.0F - (float)(age - 1000L) / 300.0F : 1.0F) : 0.0F;
      if (!(p <= 0.01F) && !noticeText.isEmpty()) {
         int w = Ui.w(TR, noticeText) + 22;
         Ui.GA = p;
         card(SW / 2 - w / 2, sh / 2 + 26, w, 19, 9);
         Ui.draw(ctx, TR, noticeText, SW / 2 - w / 2 + 11, sh / 2 + 32, -1, false);
         Ui.GA = 1.0F;
      }
   }

   private static void alerts(MinecraftClient mc, DrawContext ctx, int sh) {
      String a = null;
      if (Config.get("alerts")) {
         ItemStack hand = mc.player.getMainHandStack();
         if (Config.setting("alerts", "tool") == 1
            && !hand.isEmpty()
            && hand.isDamageable()
            && (hand.getMaxDamage() - hand.getDamage()) * 100 / Math.max(1, hand.getMaxDamage()) < 8) {
            a = "Tool is about to break";
         } else if (Config.setting("alerts", "totem") == 1
            && mc.player.getHealth() <= 8.0F
            && mc.player.getInventory().count(Items.TOTEM_OF_UNDYING) == 0) {
            a = "No totem!";
         } else if (Config.setting("alerts", "food") == 1 && mc.player.getHungerManager().getFoodLevel() <= 6) {
            a = "Low food";
         } else if (Config.setting("alerts", "ping") == 1 && Info.ping(mc) > 250) {
            a = "High ping  " + Info.ping(mc) + " ms";
         }
      }

      if (a != null) {
         lastAlert = a;
      }

      float p = sm("alert").to(a != null ? 1.0F : 0.0F, 10.0F);
      if (!(p <= 0.01F) && !lastAlert.isEmpty()) {
         float pulse = 0.75F + 0.25F * (float)Math.sin((double)System.currentTimeMillis() / 180.0);
         int w = Ui.w(TR, lastAlert) + 26;
         int x = SW / 2 - w / 2;
         int y = 52 + Math.round(shift) - Math.round((1.0F - p) * 10.0F);
         Ui.GA = p;
         Ui.glass(ctx, x, y, w, 19, 9);
         Ui.rrect(ctx, x + 8, y + 7, 5, 5, 2, Ui.lerp(-38037, -20304, pulse));
         Ui.draw(ctx, TR, lastAlert, x + 18, y + 6, -25958, false);
         Ui.GA = 1.0F;
      }
   }

   private static void keystrokes(MinecraftClient mc, int sh) {
      float p = sm("keys").to(Config.get("hud_keys") ? 1.0F : 0.0F, 12.0F);
      if (!(p <= 0.01F)) {
         boolean extra = Config.setting("hud_keys", "extra") == 1;
         int kh = extra ? 86 : 46;
         double[] kf = Config.HUD_POS.get("keys");
         int bx = kf != null ? (int)Math.round(kf[0]) : 8 - Math.round((1.0F - p) * 24.0F);
         int by = kf != null ? (int)Math.round(kf[1]) : sh - 24 - kh;
         float ksc = scaleOf("keys");
         bx = clamp(bx, 0, SW - Math.round(70.0F * ksc));
         by = clamp(by, 0, sh - Math.round((float)kh * ksc));
         hits.add(new Hud.Box("keys", bx, by, Math.round(70.0F * ksc), Math.round((float)kh * ksc)));
         begin(bx, by, ksc);
         Ui.GA = p;
         key("W", "W", bx + 24, by, 22, 22, mc.options.forwardKey.isPressed());
         key("A", "A", bx, by + 24, 22, 22, mc.options.leftKey.isPressed());
         key("S", "S", bx + 24, by + 24, 22, 22, mc.options.backKey.isPressed());
         key("D", "D", bx + 48, by + 24, 22, 22, mc.options.rightKey.isPressed());
         if (extra) {
            key("LMB", "LMB", bx, by + 48, 34, 22, mc.options.attackKey.isPressed());
            key("RMB", "RMB", bx + 36, by + 48, 34, 22, mc.options.useKey.isPressed());
            key("SPC", "", bx, by + 72, 70, 14, mc.options.jumpKey.isPressed());
         }

         Ui.GA = 1.0F;
         end();
      }
   }

   private static void key(String id, String s, int x, int y, int w, int h, boolean down) {
      float p = sm("k_" + id).to(down ? 1.0F : 0.0F, 26.0F);
      Ui.glass(G, x, y, w, h, 9, ACC & 16777215 | (int)(p * 110.0F) << 24);
      int tc = Ui.lerp(-1, -16506069, p);
      if (s.isEmpty()) {
         Ui.rrect(G, x + w / 2 - 12, y + h / 2 - 1, 24, 2, 1, tc);
      } else {
         Ui.draw(G, TR, s, x + w / 2 - Ui.w(TR, s) / 2, y + h / 2 - 4, tc, false);
      }
   }

   private static void arrayList(float startY) {
      boolean master = Config.get("hud_arraylist");
      boolean grad = Config.setting("hud_arraylist", "gradient") == 1;
      boolean bg = Config.setting("hud_arraylist", "bg") == 1;
      List<String[]> mods = new ArrayList<>();

      for (String[] f : Config.FEATURES) {
         if (!f[0].equals("Interface")) {
            mods.add(f);
         }
      }

      mods.sort((a, b) -> Ui.w(TR, b[2]) - Ui.w(TR, a[2]));
      double[] lf = Config.HUD_POS.get("al");
      int rightEdge = lf != null ? clamp((int)Math.round(lf[0]), 40, SW) : SW - 4;
      float y = lf != null ? (float)clamp((int)Math.round(lf[1]), 0, SH - 16) : startY;
      float topY = y;
      int minX = rightEdge;
      int i = 0;
      double time = (double)System.currentTimeMillis() / 1000.0;

      for (String[] fx : mods) {
         float p = sm("al_" + fx[1]).to(master && Config.get(fx[1]) ? 1.0F : 0.0F, 12.0F);
         if (!(p <= 0.01F)) {
            int tw = Ui.w(TR, fx[2]);
            int w = tw + 16;
            int px = rightEdge - w + Math.round((1.0F - p) * (float)(w + 6));
            int py = Math.round(y);
            minX = Math.min(minX, rightEdge - w);
            float u = grad ? (float)(0.5 + 0.5 * Math.sin(time * 1.3 + (double)i * 0.55)) : 0.0F;
            int col = Ui.lerp(ACC, ACC2, u);
            Ui.GA = p;
            if (bg) {
               Ui.glass(G, px, py, w, 14, 6);
            }

            Ui.draw(G, TR, fx[2], px + 7, py + 3, col, false);
            Ui.rrect(G, px + w - 4, py + 3, 2, 8, 1, col);
            Ui.GA = 1.0F;
            y += 16.0F * p;
            i++;
         }
      }

      if (i > 0) {
         hits.add(new Hud.Box("al", minX, Math.round(topY), rightEdge - minX, Math.max(14, Math.round(y - topY) - 2)));
      }
   }

   private static void pollToggles() {
      boolean first = PREV.isEmpty();
      boolean notify = Config.get("hud_notify");

      for (String[] f : Config.FEATURES) {
         boolean now = Config.get(f[1]);
         Boolean was = PREV.put(f[1], now);
         if (!first && was != null && was != now && notify && !f[1].equals("hud_notify")) {
            TOASTS.add(new Hud.Toast(f[2], now, System.currentTimeMillis()));
         }
      }

      while (TOASTS.size() > 4) {
         TOASTS.remove(0);
      }
   }

   private static void toasts() {
      long now = System.currentTimeMillis();
      TOASTS.removeIf(t -> now - t.at() > 2300L);
      float y = 28.0F + shift;

      for (Hud.Toast t : TOASTS) {
         long age = now - t.at();
         float in = Math.min(1.0F, (float)age / 220.0F);
         float out = age > 1900L ? Math.max(0.0F, 1.0F - (float)(age - 1900L) / 400.0F) : 1.0F;
         float p = (1.0F - (1.0F - in) * (1.0F - in)) * out;
         String val = t.on() ? "Enabled" : "Disabled";
         int vcol = t.on() ? -8593270 : -30070;
         int w = Ui.w(TR, t.name()) + Ui.w(TR, val) + 38;
         int px = SW / 2 - w / 2;
         int py = Math.round(y) - Math.round((1.0F - in) * 8.0F);
         Ui.GA = p;
         card(px, py, w, 19, 9);
         Ui.rrect(G, px + 7, py + 7, 5, 5, 2, vcol);
         Ui.draw(G, TR, t.name(), px + 18, py + 6, -1, false);
         Ui.draw(G, TR, val, px + 18 + Ui.w(TR, t.name()) + 8, py + 6, vcol, false);
         Ui.GA = 1.0F;
         y += 23.0F * p;
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Box(String id, int x, int y, int w, int h) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Stack {
      float y;
      final boolean right;

      Stack(float y, boolean right) {
         this.y = y;
         this.right = right;
      }

      void pill(String id, boolean show, String label, String value) {
         float p = Hud.sm("p_" + id).to(show ? 1.0F : 0.0F, 13.0F);
         if (show) {
            Hud.LAST.put(id, new String[]{label, value});
         }

         if (!(p <= 0.01F)) {
            String[] t = Hud.LAST.get(id);
            if (t != null) {
               float sc = Hud.scaleOf(id);
               int w = Ui.w(Hud.TR, t[0]) + (t[1].isEmpty() ? 0 : Hud.stable("p_" + id, t[1], Hud.template(id)) + 7) + 26;
               int ws = Math.round((float)w * sc);
               int hs = Math.round(19.0F * sc);
               double[] f = Config.HUD_POS.get(id);
               int px;
               int py;
               if (f != null) {
                  px = (int)Math.round(f[0]);
                  py = (int)Math.round(f[1]);
               } else {
                  int slide = Math.round((1.0F - p) * 16.0F);
                  px = this.right ? Hud.SW - ws - 6 + slide : 6 - slide;
                  py = Math.round(this.y);
               }

               px = Hud.clamp(px, 0, Hud.SW - ws);
               py = Hud.clamp(py, 0, Hud.SH - hs);
               Hud.hits.add(new Hud.Box(id, px, py, ws, hs));
               Hud.begin(px, py, sc);
               Ui.GA = p;
               Hud.card(px, py, w, 19, 9);
               Ui.rrect(Hud.G, px + 8, py + 7, 5, 5, 2, Hud.ACC);
               Ui.draw(Hud.G, Hud.TR, t[0], px + 18, py + 6, 0xC8FFFFFF, false);
               if (!t[1].isEmpty()) {
                  Ui.text(Hud.G, Hud.TR, t[1], px + 18 + Ui.w(Hud.TR, t[0]) + 7, py + 6, -1, 1.0F, true, false);
               }

               Ui.GA = 1.0F;
               Hud.end();
               if (f == null) {
                  this.y += 22.0F * p * sc;
               }
            }
         }
      }

      void watermark(MinecraftClient mc) {
         float p = Hud.sm("p_wm").to(Config.get("hud_watermark") ? 1.0F : 0.0F, 13.0F);
         if (!(p <= 0.01F)) {
            String name = "Quarry";
            String user = mc.player.getName().getString();
            boolean showName = Config.setting("hud_watermark", "name") == 1;
            int nw = Ui.w(Hud.TR, name);
            int w = nw + (showName ? Ui.w(Hud.TR, user) + 14 : 0) + 22;
            double[] f = Config.HUD_POS.get("wm");
            int px = f != null ? (int)Math.round(f[0]) : 6 - Math.round((1.0F - p) * 16.0F);
            int py = f != null ? (int)Math.round(f[1]) : Math.round(this.y);
            px = Hud.clamp(px, 0, Hud.SW - w);
            py = Hud.clamp(py, 0, Hud.SH - 19);
            Hud.hits.add(new Hud.Box("wm", px, py, w, 19));
            Ui.GA = p;
            Hud.card(px, py, w, 19, 9);

            for (int i = 0; i < name.length(); i++) {
               float u = (float)i / (float)Math.max(1, name.length() - 1);
               Ui.draw(Hud.G, Hud.TR, name.substring(i, i + 1), px + 11 + Ui.w(Hud.TR, name.substring(0, i)), py + 6, Ui.lerp(Hud.ACC, Hud.ACC2, u), false);
            }

            if (showName) {
               Ui.rrect(Hud.G, px + 11 + nw + 6, py + 5, 1, 9, 0, 1358954495);
               Ui.draw(Hud.G, Hud.TR, user, px + 11 + nw + 13, py + 6, -1, false);
            }

            Ui.GA = 1.0F;
            if (f == null) {
               this.y += 23.0F * p;
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Toast(String name, boolean on, long at) {
   }
}
