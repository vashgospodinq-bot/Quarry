package quarry.client;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

public final class Utility {
   private static final Path file=Config.file().resolveSibling("quarry_helper.json");
   static final Map<Integer,String> binds=new HashMap<>();
   static final Map<String,String> servers=new HashMap<>();
   private static final Set<Integer> locks=new HashSet<>();
   static final List<String> messages=new ArrayList<>();
   static final Map<String,Integer> unread=new HashMap<>();
   static final Map<String,List<String>> conversations=new HashMap<>();
   private static final Pattern whisper=Pattern.compile("^\\[?([a-zA-Z0-9_]{1,16}) (?:whispers to you:|шепчет вам:|(?:->|→) (?:you|me|я|мне)\\]?:?) (.+)$",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
   private static Slot hovered;
   private static Object container,session;
   private static String search="",lastTool="";
   private static boolean typing,full;
   private static long active=System.nanoTime();
   private static double lastX,lastY,lastZ;
   private static float yaw,pitch;
   private static int count;
   private static String item="—";
   static void init(){
      if(!Files.exists(file))return;
      try{
         if(Files.size(file)>131072)return;
         JsonObject o=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
         for(var v:o.getAsJsonArray("locks"))locks.add(v.getAsInt());
         for(var e:o.getAsJsonObject("binds").entrySet())binds.put(Integer.parseInt(e.getKey()),e.getValue().getAsString());
         for(var e:o.getAsJsonObject("servers").entrySet())servers.put(e.getKey(),e.getValue().getAsString());
      }catch(Exception e){Hud.notice("Check quarry_helper.json");}
   }
   static void save(){
      try{BetaSystem.write(file,new Gson().toJson(Map.of("binds",binds,"servers",servers,"locks",locks)));}
      catch(Exception e){Hud.notice("Cannot save Helper");}
   }
   static String server(MinecraftClient mc){
      var entry=mc.getCurrentServerEntry();
      return entry==null?"":entry.address.toLowerCase(Locale.ROOT);
   }
   static void tick(MinecraftClient mc){
      if(container!=mc.currentScreen){hovered=null;typing=false;search="";container=mc.currentScreen;}
      var p=mc.player;
      Object now=p==null?null:mc.getNetworkHandler();
      if(now!=session){
         if(session!=null&&now==null)Ledger.leaving();
         Report.reset();Combat.reset();Pvp.reset();FightStats.reset();Beyond.reset();Roster.reset();Assist.clear();
         session=now;messages.clear();conversations.clear();unread.clear();active=System.nanoTime();full=false;lastTool="";
         FrostDesk.connected(mc,now!=null);
         String profile=servers.get(server(mc));
         if(now!=null && profile!=null && Config.get("smartprofiles")){
            try{BetaSystem.loadProfile(profile);Hud.notice("Profile  /  "+profile);}
            catch(Exception e){Hud.notice("Profile unavailable");}
         }
         if(now!=null)FrostDesk.applyTheme(mc);
      }
      FrostDesk.tick(mc);
      OrbitReview.sample(mc);Supernova.tick(mc);
      if(p==null)return;
      if(p.getX()!=lastX || p.getY()!=lastY || p.getZ()!=lastZ || p.getYaw()!=yaw || p.getPitch()!=pitch ||
            GLFW.glfwGetMouseButton(mc.getWindow().getHandle(),0)==1)active=System.nanoTime();
      lastX=p.getX();lastY=p.getY();lastZ=p.getZ();yaw=p.getYaw();pitch=p.getPitch();
      if(++count%5!=0)return;
      Roster.update(mc);
      var inv=p.getInventory();
      var stack=p.getMainHandStack();
      int total=0;boolean packed=true;
      for(int i=0;i<36;i++){
         var st=inv.getStack(i);
         if(st.isEmpty())packed=false;

      }
      if(!stack.isEmpty())total=inv.count(stack.getItem());
      item=stack.isEmpty()?"—":Ui.trim(mc.textRenderer,stack.getName().getString(),76)+" ×"+total;
      if(packed && !full && Config.get("invfull"))Hud.notice("Инвентарь заполнен");
      full=packed;
      int left=stack.getMaxDamage()-stack.getDamage();
      String warn=Config.get("toolsaver") && stack.isDamageable() && left*100<=stack.getMaxDamage()*Config.setting("toolsaver","limit")?stack.getName().getString():"";
      if(!warn.isEmpty() && !warn.equals(lastTool))Hud.notice(warn+"  ·  Осталось "+left);
      lastTool=warn;
   }
   static String counter(MinecraftClient mc){return item;}
   static String idle(){
      long t=(System.nanoTime()-active)/1000000000L;
      return t/60+":"+(t%60<10?"0":"")+t%60;
   }
   static String portal(MinecraftClient mc,String[] a){
      if(!Config.get("portalcalc"))return "Portal Calculator disabled";
      if(Config.get("streamer"))return "Streamer Mode";
      if(a.length!=0 && a.length!=2)return ".portal [x z]";
      boolean nether=mc.world.getRegistryKey().equals(World.NETHER);
      if(!nether && !mc.world.getRegistryKey().equals(World.OVERWORLD))return "Только для обычного мира и Ада";
      double f=nether?8:.125,x=a.length==2?Double.parseDouble(a[0]):mc.player.getX(),z=a.length==2?Double.parseDouble(a[1]):mc.player.getZ();
      if(!Double.isFinite(x+z))return ".portal [x z]";
      return (nether?"Overworld":"Nether")+"  X "+(long)Math.floor(x*f)+"   Z "+(long)Math.floor(z*f);
   }
   public static void focus(Slot s){Prismatic.frameEnd();hovered=s;}
   private static net.minecraft.item.ItemStack confirming=net.minecraft.item.ItemStack.EMPTY;
   private static long until;
   public static boolean preventDrop(net.minecraft.item.ItemStack s){
      if(!Config.get("droplock")||s.isEmpty())return false;
      if(!s.isOf(net.minecraft.item.Items.DIAMOND)&&!s.isOf(net.minecraft.item.Items.NETHERITE_INGOT)&&!s.hasEnchantments()&&!s.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)&&!s.contains(DataComponentTypes.GLIDER)&&s.getRarity()==net.minecraft.util.Rarity.COMMON)return false;
      long now=System.nanoTime();
      if(now<until&&net.minecraft.item.ItemStack.areItemsAndComponentsEqual(s,confirming)){until=0;return false;}
      confirming=s.copy();until=now+1250000000L;Hud.notice("Нажми Q ещё раз · "+s.getName().getString());return true;
   }
   public static boolean locked(int n){return Config.get("slotlock") && locks.contains(n);}
   private static boolean own(Slot s){
      var p=MinecraftClient.getInstance().player;
      return p!=null && s!=null && s.inventory==p.getInventory();
   }
   public static boolean protectedSlot(Slot s){return own(s) && locked(s.getIndex());}
   static void lock(int n){
      if(!Config.get("slotlock"))return;
      if(!locks.add(n))locks.remove(n);
      save();Hud.notice("Slot "+(n+1)+(locked(n)?" locked":" unlocked"));
   }
   public static boolean character(int cp){
      var mc=MinecraftClient.getInstance();
      if(!typing || !(mc.currentScreen instanceof HandledScreen) || container!=mc.currentScreen)return false;
      if(search.length()<42 && !Character.isISOControl(cp))search+=Character.toString(cp);
      return true;
   }
   public static void release21(int key){ FrostDesk.release(key); }
   public static boolean key(KeyInput k,boolean first){
      active=System.nanoTime();
      var mc=MinecraftClient.getInstance();
      if(first&&mc.options.screenshotKey.matchesKey(k)&&LocalDesk.cleanShot(mc))return true;
      int key=k.key();boolean ctrl=(k.modifiers()&2)!=0;
      if(mc.currentScreen instanceof HandledScreen){
         if(!typing && first && ctrl && Pack.key(mc,key,(k.modifiers()&1)!=0))return true;
         if(first && ctrl && key==70 && (Config.get("invsearch")||Config.get("finditem"))){
            typing=true;container=mc.currentScreen;search="";return true;
         }
         if(typing && container==mc.currentScreen){
            if(key==256){typing=false;search="";}
            if(key==257 || key==335)typing=false;
            if(key==259 && !search.isEmpty())search=search.substring(0,search.offsetByCodePoints(search.length(),-1));
            if(ctrl && key==86 && first)search=mc.keyboard.getClipboard().lines().findFirst().orElse("").codePoints().limit(42).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();
            return true;
         }
         if(key==76 && own(hovered) && Config.get("slotlock")){if(first)lock(hovered.getIndex());return true;}
      }
      if(first && mc.currentScreen instanceof ChatScreen && ctrl && key==70 && (Config.get("chatsearch")||Config.get("chatcopy")||Config.get("chattabs"))){
         mc.setScreen(new Hub(mc.currentScreen,3));return true;
      }
      if(mc.player!=null&&mc.currentScreen==null&&k.modifiers()==0&&FrostDesk.press(key,first))return true;
      if(first && mc.player!=null && mc.currentScreen==null && k.modifiers()==0 && LocalActions.key(mc,key))return true;
      if(first && mc.player!=null && mc.currentScreen==null && k.modifiers()==0 && (Config.get("quickbind")||Config.get("keymap")) && binds.containsKey(key)){
         Config.toggle(binds.get(key));return true;
      }
      return false;
   }
   private static final java.util.WeakHashMap<Slot,Long> highlights=new java.util.WeakHashMap<>();
   public static void back(DrawContext g,Slot s,boolean hot){
      background(g,s,hot);
      Prismatic.begin(g,s,hot);
      if(Config.get("qitems")&&hot&&!s.getStack().isEmpty()){
         float tick=(float)((System.nanoTime()%62831853072L)*1e-9);
         float f=1.10f+.05f*(float)Math.sin(tick*3);
         var matrix=g.getMatrices();matrix.translate(s.x+8f,s.y+6f);matrix.rotate((float)Math.sin(tick*2)*.08f);
         matrix.scale(f,f);matrix.translate(-s.x-8f,-s.y-8f);
      }
   }
   private static void background(DrawContext g,Slot s,boolean hot){
      boolean styled=Config.get("packstyle") && MinecraftClient.getInstance().currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen;
      if(styled){
         boolean bar=own(s)&&s.getIndex()<9;
         int tint=Config.uiAccent()&0xffffff;
         Ui.rrect(g,s.x,s.y,16,16,3,hot?0x99000000|tint:bar?0x50000000|tint:s.hasStack()?0x23ffffff:0x10ffffff);
         if(hot)Ui.ring(g,s.x-1,s.y-1,18,18,4,0xff000000|tint);
      }
      if(Config.get("itemcolor") && !s.getStack().isEmpty()){
         int rgb=switch(s.getStack().getRarity().ordinal()){case 1->0xfbd260;case 2->0x60cdff;case 3->0xe17eff;default->0x99a5bb;};
         int a=Config.setting("itemcolor","glowalpha")*255/100;
         Ui.rrect(g,s.x,s.y,16,16,4,(a/3<<24)|rgb);
         Ui.ring(g,s.x-1,s.y-1,18,18,4,(a<<24)|rgb);
      }
      if(styled)return;
      if(!Config.get("invglass")&&!Config.get("liquidui"))return;
      LiquidUI.lens(g,s.x-1,s.y-1,18,18,4,0xda101425,true);
      if(!Config.get("invglass"))return;
      long now=System.nanoTime();
      if(hot)highlights.put(s,now);
      long age=now-highlights.getOrDefault(s,now-200000000L);
      if(age<180000000L){
         int alpha=(int)((145+65*Math.sin(now*5e-9))*(1-age/180000000.));
         Ui.ring(g,s.x-1,s.y-1,18,18,4,alpha<<24|(Config.uiAccent()&0xffffff));
      }
   }
   public static void slot(DrawContext g,Slot s){
      Prismatic.end(g,s);
      Ledger.slot(g,s);
      if(!search.isBlank() && (Config.get("invsearch")||Config.get("finditem"))){
         boolean match=Pack.matches(s.getStack(),search.toLowerCase(Locale.ROOT))>0;
         if(match)Ui.ring(g,s.x-1,s.y-1,18,18,3,Config.uiAccent());
         else g.fill(s.x,s.y,s.x+16,s.y+16,0x93060915);
      }
      if(protectedSlot(s))Ui.symbol(g,22,s.x+8,s.y,8,0xffffc460);
   }
   static void inventory(DrawContext g,int mx,int my){
      var mc=MinecraftClient.getInstance();
      int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
      if(typing || !search.isEmpty()){
         LiquidUI.panel(g,w/2-91,2,182,16,5,0xf4141425);
         Ui.draw(g,mc.textRenderer,Ui.trim(mc.textRenderer,"Ctrl+F   "+search+(typing?"_":""),169),w/2-84,6,-1,false);
      }
      if(!typing)Pack.tip(g,hovered,mx);
      if(!typing&&hovered!=null&&Beyond22.alt())Ledger.inspect(g,hovered.getStack(),mx<w/2?w-110:6,Math.max(4,h/2-50));
      if(!Config.get("shulkerpeek") || hovered==null || typing)return;
      long win=mc.getWindow().getHandle();
      if(Config.setting("shulkerpeek","trigger")==1 && GLFW.glfwGetKey(win,340)!=1 && GLFW.glfwGetKey(win,344)!=1)return;
      var box=hovered.getStack().get(DataComponentTypes.CONTAINER);
      if(box==null)return;
      var items=DefaultedList.ofSize(27,ItemStack.EMPTY);box.copyTo(items);
      int x=mx>w/2?4:w-176,y=Math.clamp(my-32,20,h-66);
      Ui.panel(g,x,y,172,64,8,0xff141429,Config.uiAccent());
      for(int i=0;i<27;i++){
         int u=x+6+i%9*18,v=y+6+i/9*18;
         g.fill(u,v,u+16,v+16,0x202d385b);
         if(!items.get(i).isEmpty()){g.drawItem(items.get(i),u,v);g.drawStackOverlay(mc.textRenderer,items.get(i),u,v);}
      }
   }
   static String mask(String text){
      var mc=MinecraftClient.getInstance();
      String name=mc.getSession().getUsername(),ip=server(mc);
      if(!name.isBlank())text=text.replaceAll("(?i)"+Pattern.quote(name),"Player");
      if(!ip.isBlank())text=text.replaceAll("(?i)"+Pattern.quote(ip.split(":")[0]),"Server");
      return text.replaceAll("(?<![0-9])[-+]?\\d{1,8}(?:\\.\\d+)?(?:[, ]+[-+]?\\d{1,8}(?:\\.\\d+)?){2}(?![0-9])","[XYZ]");
   }
   static void line(String name,String value){
      var log=conversations.computeIfAbsent(name.toLowerCase(Locale.ROOT),k->new ArrayList<>());
      if(!value.startsWith("Я  ·  "))unread.compute(name.toLowerCase(Locale.ROOT),(k,v)->v==null?1:Math.min(99,v+1));
      log.add(0,value);if(log.size()>64)log.removeLast();
   }
   static void chat(Text msg){
      String text=msg.getString();
      if(Config.get("streamer"))return;
      if(Config.get("chatcopy")||Config.get("chatsearch")||Config.get("chattabs")){
         messages.add(0,text);if(messages.size()>256)messages.removeLast();
      }
      if(!Config.get("friends")&&!Config.get("party"))return;
      if(msg.getContent() instanceof TranslatableTextContent t && t.getKey().equals("commands.message.display.incoming") && t.getArgs().length>=2){
         String from=plain(t.getArgs()[0]);
         Quick.receive(from,plain(t.getArgs()[1]));
         if(Config.get("friends")&&Friends.is(from))line(from,from+"  ·  "+plain(t.getArgs()[1]));
      }else{
         var match=whisper.matcher(text);
         if(Config.get("friends") && match.matches() && Friends.is(match.group(1)))line(match.group(1),text);
      }
   }
   private static String plain(Object o){return o instanceof Text t?t.getString():String.valueOf(o);}
}
