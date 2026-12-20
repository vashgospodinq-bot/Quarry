package quarry.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Waypoints {
   private static final List<Waypoints.Wp> LIST = new ArrayList<>();
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("quarry_waypoints.txt");
   private static final java.util.Map<Wp,Long> groupMarkers=new java.util.HashMap<>();
   static void marker(MinecraftClient mc,String nick,int x,int y,int z){
      load();
      groupMarkers.keySet().removeIf(p->{
         if(!p.name().equalsIgnoreCase("Party-"+nick))return false;
         LIST.removeIf(v->v==p);return true;
      });
      Wp point=new Wp(world(mc),"Party-"+nick,x,y,z);
      groupMarkers.put(point,System.nanoTime()+120_000_000_000L);
      LIST.add(point);
   }
   private static boolean loaded = false;
   private static boolean wasDead = false;
   private static double lx;
   private static double ly;
   private static double lz;

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            if (Files.exists(FILE)) {
               for (String l : Files.readAllLines(FILE)) {
                  String[] p = l.split(";");
                  if (p.length == 5) {
                     LIST.add(new Waypoints.Wp(p[0], p[1], Double.parseDouble(p[2]), Double.parseDouble(p[3]), Double.parseDouble(p[4])));
                  }
               }
            }
         } catch (Exception var3) {
         }
      }
   }

   private static void save() {
      try {
         List<String> out = new ArrayList<>();

         for (Waypoints.Wp w : LIST) {
            if(groupMarkers.containsKey(w))continue;
            out.add(w.world() + ";" + w.name() + ";" + w.x() + ";" + w.y() + ";" + w.z());
         }

         Files.write(FILE, out);
      } catch (Exception var3) {
      }
   }

   private static String world(MinecraftClient mc) {
      return mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address.replace(";", "") : "local";
   }

   public static void add(MinecraftClient mc, String name, double x, double y, double z) {
      load();
      String w = world(mc);
      LIST.removeIf(p -> p.world().equals(w) && p.name().equalsIgnoreCase(name));
      LIST.add(new Waypoints.Wp(w, name.replace(";", ""), x, y, z));
      save();
   }

   public static boolean remove(MinecraftClient mc, String name) {
      load();
      String w = world(mc);
      boolean r = LIST.removeIf(p -> p.world().equals(w) && p.name().equalsIgnoreCase(name));
      save();
      return r;
   }

   public static void clear(MinecraftClient mc) {
      load();
      String w = world(mc);
      LIST.removeIf(p -> p.world().equals(w));
      save();
   }

   public static List<String> names(MinecraftClient mc) {
      load();
      List<String> r = new ArrayList<>();
      String w = world(mc);

      for (Waypoints.Wp p : LIST) {
         if (p.world().equals(w) && visible(mc,p)) {
            r.add(p.name() + "  " + Math.round(p.x()) + " " + Math.round(p.y()) + " " + Math.round(p.z()));
         }
      }

      return r;
   }

   private static final java.util.ArrayDeque<Wp> path=new java.util.ArrayDeque<>();
   private static Object routeWorld;
   static String route(MinecraftClient mc,String[] args){
      load();
      if(args.length==0)return ".route дом шахта · .route stop";
      if(args[0].equalsIgnoreCase("stop")){path.clear();routeWorld=null;return "Маршрут остановлен";}
      var plan=new ArrayList<Wp>();
      for(String name:args){
         var match=LIST.stream().filter(w->w.world().equals(world(mc))&&w.name().equalsIgnoreCase(name)).findFirst();
         if(match.isEmpty())return "Нет метки "+name+" · .way list";
         plan.add(match.get());
      }
      path.clear();path.addAll(plan);routeWorld=mc.world;
      return "Маршрут · "+String.join(" → ",args);
   }
   public static void tick(MinecraftClient mc) {
      if(mc.world!=routeWorld||!Config.get("routes")||mc.player==null){path.clear();routeWorld=null;}
      if(!path.isEmpty()){
         Wp next=path.peek();
         if(!LIST.contains(next)||mc.player.squaredDistanceTo(next.x,next.y,next.z)<9){
            path.remove();
            Hud.notice(path.isEmpty()?"Маршрут завершён":"Осталось точек · "+path.size());
         }
      }
      if(!groupMarkers.isEmpty()){
         long now=System.nanoTime();
         groupMarkers.entrySet().removeIf(entry->{
            Wp point=entry.getKey();
            if(mc.world!=null && Config.get("party") && Quick.member(point.name().substring(6)) && now<entry.getValue())return false;
            LIST.removeIf(v->v==point);return true;
         });
      }
      if (mc.player != null && mc.world != null) {
         boolean dead = mc.player.isDead();
         if (dead && !wasDead && Config.get("deathmarker")) {
            add(mc, "Death@"+mc.world.getRegistryKey().toString(), lx, ly, lz);
         }

         if (!dead) {
            lx = mc.player.getX();
            ly = mc.player.getY();
            lz = mc.player.getZ();
         }

         wasDead = dead;
      }
   }

   public static void render(DrawContext ctx, MinecraftClient mc, TextRenderer font) {
      if (!Config.get("streamer") && (!path.isEmpty() || Config.get("waypoints") || Config.get("deathmarker") || Config.get("party")) && mc.player != null && mc.world != null) {
         load();
         String w = world(mc);
         float size = (float)Config.setting("waypoints", "size") / 100.0F;
         boolean dist = Config.setting("waypoints", "dist") == 1;
         int acc = Config.accent();

         for (Waypoints.Wp p : LIST) {
            if (p.world().equals(w) && visible(mc,p)) {
               float[] s = Nametags.project(p.x() + 0.5, p.y() + 1.4, p.z() + 0.5, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
               if (s != null) {
                  double d = Math.sqrt(mc.player.squaredDistanceTo(p.x(), p.y(), p.z()));
                  String name=p==path.peek()?"→ "+p.name()+" ["+path.size()+"]":p.name().startsWith("Death@")?"Death":p.name();
                  String label = dist ? name + "  " + Math.round(d) + "m" : name;
                  int tw = Ui.w(font, label);
                  ctx.getMatrices().pushMatrix();
                  ctx.getMatrices().translate(s[0], s[1]);
                  ctx.getMatrices().scale(size, size);
                  LiquidUI.panel(ctx, -tw / 2 - 7, -22, tw + 14, 17, 8, -1071967728);
                  Ui.draw(ctx, font, label, -tw / 2, -17, -1, false);
                  Ui.draw(ctx, font, "\u25c6", -Ui.w(font, "\u25c6") / 2, -5, acc, false);
                  ctx.getMatrices().popMatrix();
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static void compass(DrawContext g,MinecraftClient mc,int width,int top){
      if(!Config.get("compassplus"))return;
      load();
      int cx=width/2,half=Math.min(104,cx-8);
      Ui.rrect(g,cx-half,top,half*2,22,7,0x9a0a1020);
      float yaw=mc.player.getYaw();
      for(int a=0;a<360;a+=15){
         float diff=net.minecraft.util.math.MathHelper.wrapDegrees(a-yaw);
         if(Math.abs(diff)>85)continue;
         int x=cx+Math.round(diff*(half-8)/90);
         if(a%90==0)Ui.draw(g,mc.textRenderer,"SWNE".substring(a/90,a/90+1),x-3,top+4,-1,false);
         else g.fill(x,top+6,x+1,top+10,0x91ffffff);
      }
      if(!Config.get("streamer"))for(Wp p:LIST)if(p.world().equals(world(mc)) && visible(mc,p)){
         double angle=Math.toDegrees(Math.atan2(mc.player.getZ()-p.z(),mc.player.getX()-p.x()))+90;
         double d=net.minecraft.util.math.MathHelper.wrapDegrees(angle-yaw);
         if(Math.abs(d)<90)Ui.symbol(g,22,cx+(int)(d*(half-8)/90)-4,top+12,8,Config.uiAccent());
      }
      g.fill(cx-1,top,cx+1,top+4,Config.uiAccent());
   }

   private static boolean visible(MinecraftClient mc,Wp p){
      if(!path.isEmpty() && !p.name().startsWith("Death@") && !groupMarkers.containsKey(p))return p==path.peek();
      return p.name().startsWith("Death@") ? mc.world!=null && Config.get("deathmarker") && p.name().equals("Death@"+mc.world.getRegistryKey().toString()) : groupMarkers.containsKey(p) ? Config.get("party") && Quick.member(p.name().substring(6)) : Config.get("waypoints");
   }
   private static record Wp(String world, String name, double x, double y, double z) {
   }
}
