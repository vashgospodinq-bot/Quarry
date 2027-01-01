package quarry.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.hit.HitResult.Type;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class Fx {
   private static final List<Fx.Flash> FLASHES = new ArrayList<>();
   private static final List<double[]> KILLS = new ArrayList<>();
   private static final List<double[]> SPARKS = new ArrayList<>();
   private static final List<double[]> HITS = new ArrayList<>();
   public static int streak = 0;
   private static LivingEntity tracked;
   static void trackHit(LivingEntity entity) {
      tracked=entity;
   }
   public static int kills = 0;
   private static final List<Fx.Item> ITEMS = new ArrayList<>();
   private static final ArrayDeque<double[]> TRAIL = new ArrayDeque<>();
   private static final List<double[]> CIRCLES = new ArrayList<>();
   private static double RX;
   private static double RZ;
   private static double UX;
   private static double UY;
   private static double UZ;
   private static boolean wasGround = true;

   public static void init() {
      WorldRenderEvents.AFTER_ENTITIES.register(Fx::render);
   }

   private static int trailType() {
      return Config.setting("trail", "type") % 3;
   }

   static int outlineStop(int index) {
      String r = index == 0 ? "red" : "r" + (index+1);
      String g = index == 0 ? "green" : "g" + (index+1);
      String b = index == 0 ? "blue" : "b" + (index+1);
      return 0xFF000000 | (Config.setting("blockoutline",r)<<16) | (Config.setting("blockoutline",g)<<8) | Config.setting("blockoutline",b);
   }

   private static final java.util.Map<net.minecraft.client.render.entity.state.LivingEntityRenderState, java.lang.ref.WeakReference<LivingEntity>> HIT_STATES = new java.util.WeakHashMap<>();

   public static void trackHitState(LivingEntity entity, net.minecraft.client.render.entity.state.LivingEntityRenderState state) {
      if (FLASHES.isEmpty() || !Config.get("hitcolor")) return;
      HIT_STATES.put(state, new java.lang.ref.WeakReference<>(entity));
   }

   public static int fullBodyTint(Object state) {
      if (!Config.get("hitcolor") || Config.setting("hitcolor", "fullbody") == 0
            || !(state instanceof net.minecraft.client.render.entity.state.LivingEntityRenderState living) || living.invisible) return 0;
      return stateTint(living);
   }

   public static int stateTint(net.minecraft.client.render.entity.state.LivingEntityRenderState living) {
      var ref = HIT_STATES.get(living);
      return tintFor(ref == null ? null : ref.get());
   }

   public static int tintFor(LivingEntity target) {
      if (target == null || FLASHES.isEmpty()) {
         return 0;
      } else {
         long now = System.currentTimeMillis();
         int dur = Config.setting("hitcolor", "duration");

         for (int i = FLASHES.size() - 1; i >= 0; i--) {
            Fx.Flash f = FLASHES.get(i);
            if (f.e() == target) {
               float age = (float)(now - f.at()) / (float)dur;
               if (!(age >= 1.0F)) {
                  float progress=Math.clamp((age-.22F)/.78F,0F,1F);
                  float fade=Config.setting("hitcolor","fade")==1 ? 1-progress*progress*(3-2*progress) : 1;
                  float s=fade*Config.setting("hitcolor","strength")/100F;
                  int cm = Config.setting("hitcolor", "color");
                  int c = cm == 0 ? -53200 : (cm == 1 ? Config.accent() : (cm == 2 ? -1 : hsv((float)((double)(now % 2000L) / 2000.0), 0.7F, 1.0F)));
                  if (cm == 4) c = (Config.setting("hitcolor","red") << 16) | (Config.setting("hitcolor","green") << 8) | Config.setting("hitcolor","blue");
                  if (cm == 5) c = Ui.lerp(Config.accent(), Config.accent2(), age);
                  if(Config.setting("hitcolor","fullbody")==1){
                     int alpha=Math.round(255*Math.clamp(s,0f,1f));
                     return alpha==0?0:(alpha<<24)|(c&0xffffff);
                  }
                  return Ui.lerp(-1, 0xFF000000 | c & 16777215, Math.min(1.0F, s));
               }
            }
         }

         return 0;
      }
   }

   public static int hsv(float h, float s, float v) {
      float hh = (h - (float)Math.floor((double)h)) * 6.0F;
      int i = (int)Math.floor((double)hh);
      float f = hh - (float)i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - f * s);
      float t = v * (1.0F - (1.0F - f) * s);
      float r;
      float g;
      float b;
      switch (i % 6) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return 0xFF000000 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
   }

   public static void killTick(MinecraftClient mc) {
      if (mc.world != null && mc.player != null) {
         if (tracked!=null) {
            if (System.currentTimeMillis()-Combat.hitMs()>=3500L) tracked=null;
            else if (tracked.isDead()) {
               kill(mc);
               tracked=null;
            }
         }

         long nowT = System.currentTimeMillis();
         int durT = Config.setting("hitcolor", "duration") + 100;
         FLASHES.removeIf(fl -> nowT - fl.at() > (long)durT || !fl.e().isAlive());
      } else {
         tracked = null;
      }
   }

   private static void kill(MinecraftClient mc) {
      kills++;
      Report.kills++;NovaPhysics.finish(Living22.at(tracked));MotionPack.win(tracked);Stage.win();Nova.strike(tracked,true);
      if(Config.get("beyond"))Beyond.launch();
      streak++;
      if(!Config.get("killfx"))return;
      Finale.spawn(mc,new Vec3d(tracked.getX(),tracked.getY(),tracked.getZ()),tracked.getHeight(),Config.setting("killfx","style"),false);
      BeyondFx.kill(tracked);
      Singularity.spawn(tracked);
      BusScene.spawn(mc,tracked);
      AuroraEffects.kill(tracked);
      Extras.onKill(tracked.getX(),tracked.getY()+tracked.getHeight()*.5,tracked.getZ());
      if (Config.setting("killfx", "style") < 3) {
         KILLS.add(new double[]{tracked.getX(), tracked.getY()+tracked.getHeight()*.5, tracked.getZ(), (double)System.currentTimeMillis(), (double)Config.setting("killfx", "style")});
      }

      if (KILLS.size() > 4) {
         KILLS.remove(0);
      }

      if (Config.setting("killfx", "sound") == 1) {
         mc.getSoundManager().play(PositionedSoundInstance.ui(net.minecraft.sound.SoundEvent.of(net.minecraft.util.Identifier.of("minecraft", "entity.player.attack.crit")), 1.7F, 0.5F));
      }
   }

   public static void hitBurst(LivingEntity e) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (Config.get("hit_fx") && mc.world != null) {
         double r1 = mc.world.getRandom().nextDouble() - 0.5;
         double r2 = mc.world.getRandom().nextDouble();
         double r3 = mc.world.getRandom().nextDouble() - 0.5;
         HITS.add(
            new double[]{
               e.getX() + r1 * (double)e.getWidth() * 0.6,
               e.getY() + (double)e.getHeight() * (0.45 + 0.25 * r2),
               e.getZ() + r3 * (double)e.getWidth() * 0.6,
               (double)System.currentTimeMillis(),
               (double)Config.setting("hit_fx", "type"),
               (double)Config.setting("hit_fx", "count"),
               r2
            }
         );
         if (HITS.size() > 10) {
            HITS.remove(0);
         }
      }
   }

   private static int hitCol(int mode, double u, double time) {
      if (mode == 1) {
         return hsv((float)(u + time * 0.2), 0.6F, 1.0F);
      } else if (mode == 2) {
         return -1;
      } else {
         return mode == 3 ? -46261 : Ui.lerp(Config.accent(), Config.accent2(), (float)u);
      }
   }

   public static void hitFlash(LivingEntity e) {
      if (Config.get("hitcolor")) {
         FLASHES.removeIf(f -> f.e() == e);
         FLASHES.add(new Fx.Flash(e, System.currentTimeMillis()));
         if (FLASHES.size() > 6) {
            FLASHES.remove(0);
         }
      }
   }

   private static int forced = -1;

   private static int mix(int mode, double u, double time) {
      if (forced >= 0) {
         return forced;
      }

      return mode == 1
         ? hsv((float)(u + time * 0.15), 0.6F, 1.0F)
         : Ui.lerp(Config.accent(), Config.accent2(), (float)(0.5 + 0.5 * Math.sin(u * 12.566 + time * 2.0)));
   }

   public static void tick(MinecraftClient mc) {
      ClientPlayerEntity p = mc.player;
      if (p != null && mc.world != null) {
         boolean ground = p.isOnGround();
         if (Config.get("jumpcircles") && wasGround && !ground && p.getVelocity().y > 0.2 && !p.isTouchingWater()) {
            CIRCLES.add(new double[]{p.getX(), p.getY() + 0.03, p.getZ(), (double)System.currentTimeMillis()});
            if (CIRCLES.size() > 8) {
               CIRCLES.remove(0);
            }
         }

         wasGround = ground;
         if (Config.get("trail") && trailType() < 2) {
            double[] last = TRAIL.peekLast();
            boolean moved = last == null
               || (p.getX() - last[0]) * (p.getX() - last[0])
                     + (p.getY() - last[1]) * (p.getY() - last[1])
                     + (p.getZ() - last[2]) * (p.getZ() - last[2])
                  > 4.0E-4;
            if (moved) {
               TRAIL.addLast(new double[]{p.getX(), p.getY(), p.getZ()});
            } else if (!TRAIL.isEmpty()) {
               TRAIL.pollFirst();
            }

            int max = Config.setting("trail", "length");

            while (TRAIL.size() > max) {
               TRAIL.pollFirst();
            }
         } else {
            TRAIL.clear();
         }

         if (Config.get("trail") && trailType() == 2 && !mc.options.getPerspective().isFirstPerson() && p.getVelocity().horizontalLengthSquared() > 4.0E-4) {
            int n = Config.setting("trail", "density");
            long now = System.currentTimeMillis();

            for (int i = 0; i < n; i++) {
               double r1 = mc.world.getRandom().nextDouble();
               double r2 = mc.world.getRandom().nextDouble();
               double r3 = mc.world.getRandom().nextDouble();
               double r4 = mc.world.getRandom().nextDouble();
               double r5 = mc.world.getRandom().nextDouble();
               SPARKS.add(
                  new double[]{
                     p.getX() + (r1 - 0.5) * 0.7,
                     p.getY() + 0.05 + r2 * 1.7,
                     p.getZ() + (r3 - 0.5) * 0.7,
                     (r4 - 0.5) * 0.4,
                     0.25 + r5 * 0.5,
                     (r1 - 0.5) * 0.4,
                     (double)now,
                     r3
                  }
               );
            }

            while (SPARKS.size() > 220) {
               SPARKS.remove(0);
            }
         } else if (!SPARKS.isEmpty() && !Config.get("trail")) {
            SPARKS.clear();
         }
      } else {
         TRAIL.clear();
         CIRCLES.clear();
      }
   }

   private static void render(WorldRenderContext ctx) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world != null && mc.player != null) {
         VertexConsumerProvider consumers = ctx.consumers();
         MatrixStack ps = ctx.matrices();
         if (consumers != null && ps != null) {
            BlockAura.render();
            boolean circles;
            boolean ribbon;
            boolean sparks;
            BlockHitResult var10000;
            label253: {
               circles = !CIRCLES.isEmpty() && Config.get("jumpcircles");
               boolean thirdPerson = !mc.options.getPerspective().isFirstPerson();
               ribbon = Config.get("trail") && trailType() < 2 && !TRAIL.isEmpty() && thirdPerson;
               sparks = Config.get("trail") && trailType() == 2 && !SPARKS.isEmpty() && thirdPerson;
               if (mc.crosshairTarget instanceof BlockHitResult b && b.getType() == Type.BLOCK) {
                  var10000 = b;
                  break label253;
               }

               var10000 = null;
            }

            BlockHitResult bhr = var10000;
            boolean outline = bhr != null && Config.get("blockoutline") && BlockAura.fallback();
            boolean bursts = !KILLS.isEmpty() && Config.get("killfx");
            boolean hitsOn = !HITS.isEmpty() && Config.get("hit_fx");
            if (circles || ribbon || sparks || outline || bursts || hitsOn) {
               Vec3d cam = net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
               float pt = mc.getRenderTickCounter().getTickProgress(false);
               double time = (double)(System.currentTimeMillis() % 1000000L) / 1000.0;
               double yaw = Math.toRadians((double)net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getYaw());
               double pitch = Math.toRadians((double)net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getPitch());
               double lx = -Math.sin(yaw) * Math.cos(pitch);
               double ly = -Math.sin(pitch);
               double lz = Math.cos(yaw) * Math.cos(pitch);
               RX = -Math.cos(yaw);
               RZ = -Math.sin(yaw);
               UX = -RZ * ly;
               UY = RZ * lx - RX * lz;
               UZ = RX * ly;
               ITEMS.clear();
               if (circles) {
                  int mode = Config.setting("jumpcircles", "color");
                  double size = (double)Config.setting("jumpcircles", "size") / 10.0;
                  long now = System.currentTimeMillis();
                  Iterator<double[]> it = CIRCLES.iterator();

                  while (it.hasNext()) {
                     double[] c = it.next();
                     float age = (float)(now - (long)c[3]) / 1000.0F;
                     if (age > 1.0F) {
                        it.remove();
                     } else {
                        float e = 1.0F - (1.0F - age) * (1.0F - age) * (1.0F - age);
                        float alpha = (float)Math.pow((double)(1.0F - age), 1.4) * 0.9F;
                        double rad = 0.3 + size * 0.75 * (double)e;
                        circle(c[0] - cam.x, c[1] - cam.y, c[2] - cam.z, rad, 0.06 + 0.05 * (double)(1.0F - age), alpha, mode, time);
                        circle(c[0] - cam.x, c[1] - cam.y, c[2] - cam.z, rad * 0.62, 0.04, alpha * 0.6F, mode, time + 0.5);
                     }
                  }
               }

               if (ribbon) {
                  ribbon(mc, cam, pt, time);
               }

               if (sparks) {
                  long nowS = System.currentTimeMillis();
                  Iterator<double[]> si = SPARKS.iterator();

                  while (si.hasNext()) {
                     double[] sp = si.next();
                     float age = (float)(nowS - (long)sp[6]) / 900.0F;
                     if (age >= 1.0F) {
                        si.remove();
                     } else {
                        double t = (double)age * 0.9;
                        float tw = 0.65F + 0.35F * (float)Math.sin(time * 14.0 + sp[7] * 40.0);
                        int col = Ui.lerp(Config.accent(), Config.accent2(), (float)sp[7]);
                        disc(
                           sp[0] + sp[3] * t - cam.x,
                           sp[1] + sp[4] * t - cam.y,
                           sp[2] + sp[5] * t - cam.z,
                           0.05 * (double)(1.0F - age * 0.5F),
                           col,
                           (float)Math.sin(Math.PI * (double)age) * 0.95F * tw
                        );
                     }
                  }
               }

               if (bursts) {
                  int bc = Config.setting("killfx", "color");
                  int bm = bc == 1 ? 1 : 0;
                  forced = bc >= 2 && bc <= 5 ? Gfx.color("killfx", 0.0) & 0xFFFFFF : -1;
                  long nowK = System.currentTimeMillis();
                  Iterator<double[]> ki = KILLS.iterator();

                  while (ki.hasNext()) {
                     double[] k = ki.next();
                     float age = (float)(nowK - (long)k[3]) / 1000.0F;
                     if (age >= 1.0F || (int)k[4]!=Config.setting("killfx","style")) {
                        ki.remove();
                     } else {
                        float fade = 1.0F - age;
                        double bx = k[0] - cam.x;
                        double by = k[1] - cam.y;
                        double bz = k[2] - cam.z;
                        int style = (int)k[4];
                        if (style == 1) {
                           for (int i = 0; i < 14; i++) {
                              double ang = (double)i * 0.449 + (double)age * 3.2;
                              double rad = 0.25 + 0.4 * (double)age;

                              for (int j = 0; j < 4; j++) {
                                 double a2 = (double)age - (double)j * 0.035;
                                 if (!(a2 < 0.0)) {
                                    disc(
                                       bx + Math.cos(ang - (double)j * 0.2) * rad,
                                       by - 0.4 + a2 * 2.4 + (double)(i % 4) * 0.12,
                                       bz + Math.sin(ang - (double)j * 0.2) * rad,
                                       (0.07 - (double)j * 0.013) * (double)fade + 0.02,
                                       mix(bm, (double)i / 14.0, time),
                                       fade * (0.9F - (float)j * 0.2F)
                                    );
                                 }
                              }
                           }

                           disc(bx, by, bz, 0.4 * (double)fade + 0.1, mix(bm, 0.0, time), fade * 0.5F);
                        } else if (style != 2) {
                           disc(bx, by, bz, 0.25 + 0.5 * (double)fade, mix(bm, 0.0, time), fade * 0.8F);
                           circle(bx, by - 0.9, bz, 0.3 + 1.6 * (double)age, 0.07, fade * 0.9F, bm, time);

                           for (int i = 0; i < 22; i++) {
                              double ang = (double)i * 2.399963;
                              double sp = 1.1 + (double)(i % 5) * 0.35;
                              double vy = 1.5 + (double)(i % 3) * 0.5;
                              disc(
                                 bx + Math.cos(ang) * sp * (double)age * 0.9,
                                 by + vy * (double)age - 2.2 * (double)age * (double)age,
                                 bz + Math.sin(ang) * sp * (double)age * 0.9,
                                 0.05 * (double)fade + 0.02,
                                 mix(bm, (double)i / 22.0, time),
                                 fade * 0.9F
                              );
                           }
                        } else {
                           for (int r = 0; r < 3; r++) {
                              double a2 = (double)age - (double)r * 0.16;
                              if (a2 > 0.0) {
                                 circle(bx, by - 0.9, bz, 0.3 + 2.2 * a2, 0.07, (float)((1.0 - a2) * 0.9F), bm, time + (double)r * 0.3);
                              }
                           }

                           for (int i = 0; i < 16; i++) {
                              disc(bx, by - 0.9 + (double)i * 0.2, bz, 0.2 * (double)fade + 0.04, mix(bm, (double)i / 16.0, time), fade * 0.3F);
                           }
                        }
                     }
                  }
               }

               forced = -1;

               if (hitsOn) {
                  int hm = Config.setting("hit_fx", "color");
                  long nowH = System.currentTimeMillis();
                  Iterator<double[]> hi = HITS.iterator();

                  while (hi.hasNext()) {
                     double[] h = hi.next();
                     float age = (float)(nowH - (long)h[3]) / 650.0F;
                     if (age >= 1.0F) {
                        hi.remove();
                     } else {
                        float fade = 1.0F - age;
                        int n = (int)h[5] * 2;
                        int style = (int)h[4];
                        double hx = h[0] - cam.x;
                        double hy = h[1] - cam.y;
                        double hz = h[2] - cam.z;
                        disc(hx, hy, hz, 0.16 * (double)fade + 0.03, hitCol(hm, 0.5, time), fade * 0.7F);
                        if(style>=7){
                           impact(style,hx,hy,hz,age,h[6],n,hm,time);
                        } else if(style==3){
                           for(int j=0;j<3;j++){
                              double r=.12+age*(.65+j*.27);
                              for(int i=0;i<32;i++){
                                 double q=i*Math.PI*2/32;
                                 disc(hx+Math.cos(q)*r,hy-.3+j*.12,hz+Math.sin(q)*r,.035,hitCol(hm,i/32.0,time),fade*(1-j*.2F));
                              }
                           }
                        } else if(style==4){
                           for(int i=0;i<3;i++){
                              double q=h[6]*6.283+i*2.094;
                              for(int j=0;j<20;j++){
                                 double u=j/19.0, k=.08*Math.sin(j*2.7+i);
                                 disc(hx+Math.cos(q)*u*.65+k,hy+u*.85,hz+Math.sin(q)*u*.65-k,.035,hitCol(hm,u,time),fade);
                              }
                           }
                        } else if (style == 5 || style == 6) {
                           int arcs = style == 6 ? 2 : 1;
                           int segments = Math.max(12, Math.min(48, n * 2));
                           double radius = .28 + age * .85;
                           for (int j = 0; j < arcs; j++) {
                              double tilt = h[6] * Math.PI + j * Math.PI / 2;
                              for (int i = 0; i <= segments; i++) {
                                 double u = i / (double)segments;
                                 double q = (u - .5) * Math.PI * 1.35;
                                 double dx = Math.cos(q) * radius;
                                 double dy = Math.sin(q) * radius;
                                 double bx = dx * Math.cos(tilt) - dy * Math.sin(tilt);
                                 double by = dx * Math.sin(tilt) + dy * Math.cos(tilt);
                                 float opacity = fade * (float)Math.sin(Math.PI * u);
                                 disc(hx + RX * bx + UX * by, hy + UY * by,
                                      hz + RZ * bx + UZ * by, .018 + .065 * Math.sin(Math.PI * u) * fade,
                                      hitCol(hm, u, time), opacity);
                              }
                           }
                        } else if (style == 0) {
                           for (int i = 0; i < n; i++) {
                              double ang = (double)i * 2.399963 + h[6] * 6.283;
                              double el = ((double)i * 0.618 % 1.0 - 0.3) * 1.6;
                              double sp = 0.9 + (double)(i % 4) * 0.3;
                              double dx = Math.cos(ang) * Math.cos(el) * sp * (double)age;
                              double dy = Math.sin(el) * sp * (double)age - 1.4 * (double)age * (double)age;
                              double dz = Math.sin(ang) * Math.cos(el) * sp * (double)age;
                              disc(hx + dx, hy + dy, hz + dz, 0.03 * (double)fade + 0.01, hitCol(hm, (double)i / (double)n, time), fade * 0.95F);
                           }
                        } else if (style == 1) {
                           double rad = 0.12 + 0.9 * (double)age;

                           for (int i = 0; i < 18; i++) {
                              double a = (double)i * Math.PI * 2.0 / 18.0;
                              disc(
                                 hx + (RX * Math.cos(a) + UX * Math.sin(a)) * rad,
                                 hy + UY * Math.sin(a) * rad,
                                 hz + (RZ * Math.cos(a) + UZ * Math.sin(a)) * rad,
                                 0.035 * (double)fade + 0.01,
                                 hitCol(hm, (double)i / 18.0, time),
                                 fade * 0.9F
                              );
                           }
                        } else {
                           for (int i = 0; i < n; i++) {
                              double a = h[6] * 6.283 + (double)i * 1.7;
                              double rx = 0.1 + 0.35 * ((double)i * 0.37 % 1.0);
                              double rise = (double)age * (0.6 + 0.5 * ((double)i * 0.53 % 1.0));
                              disc(
                                 hx + Math.cos(a) * rx * (double)age * 1.5,
                                 hy + rise,
                                 hz + Math.sin(a) * rx * (double)age * 1.5,
                                 0.035 * (double)fade + 0.01,
                                 hitCol(hm, (double)i / (double)n, time),
                                 fade * 0.9F
                              );
                           }
                        }
                     }
                  }
               }

               if (outline) {
                  BlockPos pos = bhr.getBlockPos();
                  BlockState st = mc.world.getBlockState(pos);
                  VoxelShape shape = st.getOutlineShape(mc.world, pos);
                  if (!shape.isEmpty()) {
                     Box box = shape.getBoundingBox().offset(pos).expand(0.004);
                     int mode=Config.setting("blockoutline","mode"), palette=Config.setting("blockoutline","color");
                     double phase=time*Config.setting("blockoutline","speed")/100.0;
                     int col=palette>=2 ? (Config.setting("blockoutline","red")<<16)|(Config.setting("blockoutline","green")<<8)|Config.setting("blockoutline","blue") : mix(mode==5?1:palette,0,phase);
                     if(mode==5) col=mix(1,0,phase);
                     if(palette==3 && mode!=5) {
                        int count = Math.max(2, Math.min(7, Config.setting("blockoutline","stops")));
                        double position = (phase - Math.floor(phase)) * count;
                        int index = (int)position;
                        col = Ui.lerp(outlineStop(index), outlineStop((index+1)%count), (float)(position-index));
                     }
                     if(mode==4 && palette<2) col=Ui.lerp(0x39e6ad,0x9674ff,(float)(.5+.5*Math.sin(phase*2)));
                     float rx = (float)(col >> 16 & 0xFF) / 255.0F;
                     float g = (float)(col >> 8 & 0xFF) / 255.0F;
                     float bl = (float)(col & 0xFF) / 255.0F;
                     VertexConsumer lv = consumers.getBuffer(net.minecraft.client.render.RenderLayers.lines());
                     ps.push();
                     ps.translate(-cam.x, -cam.y, -cam.z);
                     Lines.box(ps, lv, box, rx, g, bl, 1.0F);
                     Lines.box(ps, lv, box.expand(0.003), rx, g, bl, 0.5F);
                     ps.pop();
                     if (Config.setting("blockoutline", "fill") == 1 || mode==1) {
                        int a=Config.setting("blockoutline","opacity")*255/100;
                        int fc=Config.setting("blockoutline","fillcolor")==1?(Config.setting("blockoutline","fr")<<16)|(Config.setting("blockoutline","fg")<<8)|Config.setting("blockoutline","fb"):col;
                        fillBox(box.offset(-cam.x, -cam.y, -cam.z), fc, a);
                     }
                  }
               }

               if (!ITEMS.isEmpty()) {
                  ITEMS.sort((x, y) -> Double.compare(y.dist(), x.dist()));
                  ps.push();
                  Matrix4f m = ps.peek().getPositionMatrix();
                  VertexConsumer gv = consumers.getBuffer(net.minecraft.client.render.RenderLayers.debugQuads());

                  for (Fx.Item it : ITEMS) {
                     it.e().run(gv, m);
                  }

                  ps.pop();
                  ITEMS.clear();
               }
            }
         }
      }
   }

   private static void ribbon(MinecraftClient mc, Vec3d cam, float pt, double time) {
      int mode = trailType() == 1 ? 1 : 0;
      List<double[]> pts = new ArrayList<>(TRAIL);
      pts.add(
         new double[]{
            MathHelper.lerp((double)pt, mc.player.lastX, mc.player.getX()),
            MathHelper.lerp((double)pt, mc.player.lastY, mc.player.getY()),
            MathHelper.lerp((double)pt, mc.player.lastZ, mc.player.getZ())
         }
      );
      int n = pts.size() - 1;
      if (n >= 1) {
         int steps = 3;

         for (int i = 0; i < n; i++) {
            double[] a = pts.get(i);
            double[] b = pts.get(i + 1);

            for (int s = 0; s < steps; s++) {
               double u = (double)s / (double)steps;
               double f = 1.0 - ((double)i + u + 1.0) / (double)n;
               f = Math.max(0.0, Math.min(1.0, f));
               double x = a[0] + (b[0] - a[0]) * u - cam.x;
               double y = a[1] + (b[1] - a[1]) * u + 0.12 - cam.y;
               double z = a[2] + (b[2] - a[2]) * u - cam.z;
               int col = mode == 1 ? hsv((float)(f * 0.8 + time * 0.12), 0.62F, 1.0F) : Ui.lerp(Config.accent(), Config.accent2(), (float)f);
               disc(x, y, z, 0.17 - 0.14 * f, col, (float)(Math.pow(1.0 - f, 1.1) * 0.8));
            }
         }
      }
   }

   private static void v(VertexConsumer vc, Matrix4f m, double x, double y, double z, int rgb, int a) {
      vc.vertex(m, (float)x, (float)y, (float)z).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, a);
   }

   private static void quad(
      VertexConsumer vc,
      Matrix4f m,
      double x0,
      double y0,
      double z0,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      int c0,
      int c1,
      int c2,
      int c3,
      int a0,
      int a1,
      int a2,
      int a3
   ) {
      v(vc, m, x0, y0, z0, c0, a0);
      v(vc, m, x1, y1, z1, c1, a1);
      v(vc, m, x2, y2, z2, c2, a2);
      v(vc, m, x3, y3, z3, c3, a3);
      v(vc, m, x3, y3, z3, c3, a3);
      v(vc, m, x2, y2, z2, c2, a2);
      v(vc, m, x1, y1, z1, c1, a1);
      v(vc, m, x0, y0, z0, c0, a0);
   }

   // Billboards share the sorted world pass and respect its depth test.
   private static void spark(double x,double y,double z,double dx,double dy,double angle,double length,double width,int ink,float opacity){
      if(opacity<.004F)return;
      double X=x+RX*dx+UX*dy,Y=y+UY*dy,Z=z+RZ*dx+UZ*dy;
      double c=Math.cos(angle),s=Math.sin(angle);
      double lx=(RX*c+UX*s)*length,ly=UY*s*length,lz=(RZ*c+UZ*s)*length;
      double wx=(UX*c-RX*s)*width,wy=UY*c*width,wz=(UZ*c-RZ*s)*width;
      int a=Math.round(255*Math.min(1,opacity)),light=Ui.lerp(ink,-1,.64F);
      ITEMS.add(new Item(X*X+Y*Y+Z*Z,(vc,m)->quad(vc,m,
         X-lx,Y-ly,Z-lz,X-wx,Y-wy,Z-wz,X+lx,Y+ly,Z+lz,X+wx,Y+wy,Z+wz,
         ink,ink,light,light,a/2,a,a,a)));
   }

   private static void impact(int type,double x,double y,double z,float age,double seed,int amount,int palette,double time){
      float fade=1-age;
      int count=Math.max(4,Config.budget(amount+5));
      double travel=1-fade*fade*fade;
      for(int i=0;i<count;i++){
         double u=i/(double)count,q=6.2831853*(u+seed);
         double noise=.5+.5*Math.sin(i*97+seed*79),r=(.45+.55*noise)*travel;
         double dx=r*Math.cos(q),dy=r*Math.sin(q);
         int c=hitCol(palette,u,time);
         switch(type){
            case 7,14 -> {
               boolean crystal=type==14;
               double k=q+age*(noise-.5)*11;
               if(crystal)c=Ui.lerp(c,0x99faff,.45F);
               spark(x,y,z,dx,dy-.54*age*age,k,(.05+.12*noise)*fade,(crystal?.056:.021)*fade,c,fade);
               if(crystal)spark(x,y,z,dx,dy-.54*age*age,k,.08*fade,.009*fade,-1,fade);
            }
            case 8 -> {
               double px=0,py=0;
               for(int j=1;j<=5;j++){
                  double offset=.085*Math.sin(i*13+j*8+Math.floor(age*13));
                  double bx=dx*j/5-offset*Math.sin(q),by=dy*j/5+offset*Math.cos(q);
                  spark(x,y,z,(px+bx)/2,(py+by)/2,Math.atan2(by-py,bx-px),.6*Math.hypot(by-py,bx-px),.019*fade,c,fade);
                  px=bx;py=by;
               }
            }
            case 9 -> {
               spark(x,y,z,dx,dy,q,.26*fade,.04*fade,c,fade);
               disc(x+RX*dx+UX*dy,y+UY*dy,z+RZ*dx+UZ*dy,.15*fade,c,fade*.76F);
            }
            case 10 -> {
               double bx=(u-.5)*1.9,by=.32*Math.sin(4*bx)+.55*bx+age*(noise-.5);
               spark(x,y,z,bx,by,age*6+q,.08*fade,.043*fade,Ui.lerp(c,0xff85bd,.68F),fade);
               spark(x,y,z,bx,.32*Math.sin(4*bx)+.55*bx,.65,.15,.021*fade,-1,fade);
            }
            case 11 -> {
               double b=q+age,rad=.63*travel;
               for(int j=-1;j<=1;j++){
                  double angle=b+j*.09;
                  spark(x,y,z,rad*Math.cos(angle),rad*Math.sin(angle),angle+j*.84,.082*travel,.012,c,fade);
               }
            }
            case 12,13 -> {
               boolean inward=type==12;
               double b=q+(inward?5:-3)*age,rad=inward?(.8+.2*noise)*fade:(.58+.15*Math.sin(4*q+7*age))*travel;
               double bx=rad*Math.cos(b),by=rad*Math.sin(b)*(inward?.5:1);
               spark(x,y,z,bx,by,b+Math.PI/2,.155*fade,.044*fade,c,fade);
               disc(x+RX*bx+UX*by,y+UY*by,z+RZ*bx+UZ*by,.21*fade,c,fade*.7F);
            }
            case 15 -> {
               for(int j=0;j<2;j++)spark(x,y,z,dx,dy,q+age+j*Math.PI/2,.11*fade,.024*fade,c,fade);
            }
            case 16 -> spark(x,y,z,(i%5-2)*.14,Math.floor(i/5.)*.13-.32+age*(.5+noise),Math.PI/4,.085*fade,.085*fade,c,fade);
         }
      }
      if(type==12)disc(x,y,z,.47*fade,0x01000b,1);
   }

   private static void disc(double x, double y, double z, double rad, int rgb, float alpha) {
      if (!(alpha < 0.004F) && !(rad <= 0.0)) {
         int a = Math.round(Math.min(1.0F, alpha) * 255.0F);
         ITEMS.add(new Fx.Item(x * x + y * y + z * z, (vc, m) -> {
            double[] px = new double[8];
            double[] py = new double[8];
            double[] pz = new double[8];

            for (int k = 0; k < 8; k++) {
               double ang = (double)k * Math.PI / 4.0;
               double cs = Math.cos(ang) * rad;
               double sn = Math.sin(ang) * rad;
               px[k] = x + RX * cs + UX * sn;
               py[k] = y + UY * sn;
               pz[k] = z + RZ * cs + UZ * sn;
            }

            for (int i = 0; i < 4; i++) {
               int i0 = 2 * i;
               int i1 = 2 * i + 1;
               int i2 = (2 * i + 2) % 8;
               quad(vc, m, x, y, z, px[i0], py[i0], pz[i0], px[i1], py[i1], pz[i1], px[i2], py[i2], pz[i2], rgb, rgb, rgb, rgb, a, 0, 0, 0);
            }
         }));
      }
   }

   private static void circle(double x, double y, double z, double rad, double half, float alpha, int mode, double time) {
      if (!(alpha < 0.004F)) {
         int a = Math.round(Math.min(1.0F, alpha) * 255.0F);
         ITEMS.add(
            new Fx.Item(
               x * x + y * y + z * z,
               (vc, m) -> {
                  int n = 56;

                  for (int k = 0; k < n; k++) {
                     double u0 = (double)k / (double)n;
                     double u1 = (double)(k + 1) / (double)n;
                     double a0 = u0 * 2.0 * Math.PI;
                     double a1 = u1 * 2.0 * Math.PI;
                     double c0 = Math.cos(a0);
                     double s0 = Math.sin(a0);
                     double c1 = Math.cos(a1);
                     double s1 = Math.sin(a1);
                     int k0 = mix(mode, u0, time);
                     int k1 = mix(mode, u1, time);
                     double ri = rad - half;
                     double ro = rad + half;
                     quad(
                        vc,
                        m,
                        x + c0 * ri,
                        y,
                        z + s0 * ri,
                        x + c0 * rad,
                        y,
                        z + s0 * rad,
                        x + c1 * rad,
                        y,
                        z + s1 * rad,
                        x + c1 * ri,
                        y,
                        z + s1 * ri,
                        k0,
                        k0,
                        k1,
                        k1,
                        0,
                        a,
                        a,
                        0
                     );
                     quad(
                        vc,
                        m,
                        x + c0 * rad,
                        y,
                        z + s0 * rad,
                        x + c0 * ro,
                        y,
                        z + s0 * ro,
                        x + c1 * ro,
                        y,
                        z + s1 * ro,
                        x + c1 * rad,
                        y,
                        z + s1 * rad,
                        k0,
                        k0,
                        k1,
                        k1,
                        a,
                        0,
                        0,
                        a
                     );
                     double vh = half * 1.4;
                     quad(
                        vc,
                        m,
                        x + c0 * rad,
                        y,
                        z + s0 * rad,
                        x + c0 * rad,
                        y + vh,
                        z + s0 * rad,
                        x + c1 * rad,
                        y + vh,
                        z + s1 * rad,
                        x + c1 * rad,
                        y,
                        z + s1 * rad,
                        k0,
                        k0,
                        k1,
                        k1,
                        a,
                        0,
                        0,
                        a
                     );
                  }
               }
            )
         );
      }
   }

   private static void fillBox(Box b, int rgb, int a) {
      double cx = (b.minX + b.maxX) / 2.0;
      double cy = (b.minY + b.maxY) / 2.0;
      double cz = (b.minZ + b.maxZ) / 2.0;
      ITEMS.add(new Fx.Item(cx * cx + cy * cy + cz * cz, (vc, m) -> {
         double x0 = b.minX;
         double y0 = b.minY;
         double z0 = b.minZ;
         double x1 = b.maxX;
         double y1 = b.maxY;
         double z1 = b.maxZ;
         quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, rgb, rgb, rgb, rgb, a, a, a, a);
         quad(vc, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, rgb, rgb, rgb, rgb, a, a, a, a);
         quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, rgb, rgb, rgb, rgb, a, a, a, a);
         quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, rgb, rgb, rgb, rgb, a, a, a, a);
         quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, rgb, rgb, rgb, rgb, a, a, a, a);
         quad(vc, m, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, rgb, rgb, rgb, rgb, a, a, a, a);
      }));
   }

   @Environment(EnvType.CLIENT)
   private interface Emit {
      void run(VertexConsumer var1, Matrix4f var2);
   }

   @Environment(EnvType.CLIENT)
   private static record Flash(LivingEntity e, long at) {
   }

   @Environment(EnvType.CLIENT)
   private static record Item(double dist, Fx.Emit e) {
   }
   private static double plasmaHeight(double u,double t,int band,int face){
      return (band+.5)/4.0+.085*Math.sin(u*12-t*3+face)+.035*Math.sin(u*27+t*4+band);
   }
}
