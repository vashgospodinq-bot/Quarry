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
   private static boolean nova,modern;
   private static float shift = 0.0F;
   private static int handsMode = 0;
   private static float hx;
   private static float hy;
   private static String hoveredHand;
   private static String handsPre = "";
   private static DrawContext G;
   private static TextRenderer TR;
   private static int ACC;
   private static int ACC2;
   private static int plate,edge,corner;
   private static boolean icons;
   private static final List<String[]> modules=new ArrayList<>();
   private static final java.util.regex.Pattern DIGITS=java.util.regex.Pattern.compile("[0-9]");
   private static int SW;
   private static int tgtId = -1;
   private static String tgtName = "";
   private static double tgtDist = 0.0;
   private static float absorption;
   private static float tgtHp = 0.0F;
   private static float tgtMax = 1.0F;
   private static String lastAlert = "";
   private static String lastNotice="";
   private static int duplicates;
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

   private static boolean middle;
   private static int base,secondary;
   private static String currentWidget="";
   static void mediaCard(int width,int height){
      currentWidget="media";
      ACC=tint("media",base);ACC2=ACC==base?secondary:Ui.lerp(ACC,-1,.45F);
      animate("media");
      card(0,0,width,height,10);
      currentWidget="";ACC=base;ACC2=secondary;
   }
   private static void animate(String id){
      if(Config.setting("menustyle","motion")==3)return;
      double phase=System.nanoTime()*2.5e-9+id.hashCode()%17;
      int mode=HudMenu.value(id,"motion");
      if(mode==1)G.getMatrices().translate(0F,(float)(1.7*Math.sin(phase)));
      if(mode==2){
         float t=(float)(.31+.29*Math.sin(phase*1.9));
         ACC=Ui.lerp(ACC,-1,t);ACC2=Ui.lerp(ACC2,ACC,t);
         G.getMatrices().scale(1+t*.025F,1+t*.025F);
      }
   }
   private static final int[] inks={0,0xff87aeff,0xff68f2db,0xffff95bc,0xffffbd66,0xffbc93ff,0xff94ee75};
   static int tint(String id,int fallback){
      int n=Config.inks.getOrDefault(id,0);
      return n==0?fallback:inks[n];
   }
   private static void begin(int x,int y,float sc){begin(x,y,sc,hits.getLast().id());}
   private static void begin(int x,int y,float sc,String id){
      currentWidget=id;ACC=tint(id,base);
      ACC2=ACC==base?secondary:Ui.lerp(ACC,-1,.45F);
      G.getMatrices().pushMatrix();
      G.getMatrices().translate((float)x, (float)y);
      G.getMatrices().scale(sc, sc);
      animate(id);
      G.getMatrices().translate((float)(-x), (float)(-y));
   }

   private static void end() {
      currentWidget="";
      G.getMatrices().popMatrix();
      ACC=base;ACC2=secondary;
   }

   private static final java.util.Map<String, Integer> WIDTHS = new java.util.HashMap<>();

   /** Ширина, которая не прыгает: цифры считаются нулями, и плашка никогда не сжимается. */
   private static int stable(String key, String value, String template) {
      String norm = DIGITS.matcher(value).replaceAll("0");
      return WIDTHS.merge(key, Math.max(Ui.width(TR, value, true), Math.max(Ui.width(TR, norm, true), Ui.width(TR, template, true))), Math::max);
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

   private static Object pingSession;
   private static double averagePing;
   private static long pingSample,spikeUntil;
   private static int spikeValue;
   private static boolean pingSpike(MinecraftClient mc){
      long now=System.nanoTime();
      if(mc.getNetworkHandler()!=pingSession){
         pingSession=mc.getNetworkHandler();averagePing=0;spikeUntil=0;pingSample=0;
      }
      if(now>=pingSample){
         int n=Info.ping(mc);
         pingSample=now+500_000_000L;
         if(n>0){
            if(averagePing>0 && n-averagePing>=Config.setting("alerts","spike")){
               spikeValue=n;spikeUntil=now+2400_000_000L;
            }
            averagePing=averagePing==0?n:averagePing*.82+n*.18;
         }
      }
      return now<spikeUntil;
   }
   private static boolean minimal(){return Look.compact();}

   static void card(int x, int y, int w, int h, int r) {
      cardBase(x,y,w,h,r);
      if(!minimal())Polish.edge(G,x,y,w,h,Math.max(1,Math.min(Math.min(r,corner),Math.min(w,h)/2)));
   }
   private static void cardBase(int x,int y,int w,int h,int r){
      int style=HudMenu.value(currentWidget,"style");
      int radius=switch(HudMenu.value(currentWidget,"shape")){
         case 1->1;case 2->6;case 3->Math.min(18,h/2);default->Math.min(r,corner);
      };
      radius=Math.min(radius,Math.min(w,h)/2);
      int opacity=HudMenu.value(currentWidget,"alpha");
      int alpha=opacity>0?Math.min(255,opacity*64):plate>>>24;
      int bg=alpha<<24|(Ui.lerp(0xff080914,ACC,.073F)&0xffffff);
      if(minimal() || style==5){
         int minimalAlpha=opacity>0?alpha:218;
         int minimalRadius=HudMenu.value(currentWidget,"shape")==0?Math.min(radius,5):radius;
         int tint=Look.surface(Ui.lerp(0xff0d0c1d,ACC,.085F));
         if(opacity==0 && Look.id()>2)minimalAlpha=tint>>>24;
         if(Config.get("musicaura") && Media.playing() && !Config.get("streamer") && Config.setting("musicaura","pulse")==1){
            double phase=BeatClock.phase();
            tint=Ui.lerp(tint,ACC,(float)(.22*Math.exp(-6*(phase-Math.floor(phase)))));
         }
         if(Look.id()==6)minimalRadius=1;
         if("tgt".equals(currentWidget))minimalRadius=7;
         if(Look.id()>=8&&style==0){
            Look.panel(G,x,y,w,h,HudMenu.value(currentWidget,"shape")==0?Look.radius():radius,minimalAlpha,.54f);
            return;
         }
         if(Iris.on()&&style==0){
            Iris.panel(G,x,y,w,h,HudMenu.value(currentWidget,"shape")==0?Math.min(9,h/2):radius,minimalAlpha,.58F);
            return;
         }
         if(Look.glass())LiquidUI.panel(G,x,y,w,h,minimalRadius,(minimalAlpha<<24)|(tint&0xffffff));
         else Ui.rrect(G,x,y,w,h,minimalRadius,(minimalAlpha<<24)|(tint&0xffffff));
         Ui.ring(G,x,y,w,h,minimalRadius,((minimalAlpha/5)<<24)|(Ui.lerp(Look.accent(ACC),-1,.5F)&0xffffff));
         if(w>32 && h>10)Ui.rrect(G,x+5,y,Math.min(24,w/3),1,0,((minimalAlpha/2)<<24)|(ACC&0xffffff));
         return;
      }
      if(modern && style==0){Modern.panel(G,x,y,w,h,ACC,alpha);return;}
      if(style==0 && Config.get("liquidui"))style=1;
      if(style==4){
         Ui.rrect(G,x,y,w,h,radius,alpha<<24|0x080910);
         Ui.ring(G,x,y,w,h,radius,alpha/5<<24|0xffffff);
         return;
      }
      if(style==1){
         LiquidUI.lens(G,x,y,w,h,radius,bg,HudMenu.value(currentWidget,"motion")==3);
         Ui.rrect(G,x+1,y+1,w-2,h-2,Math.max(0,radius-1),(alpha/4<<24)|0x050716);
      }
      else if(style==2)Ui.rrect(G,x,y,w,h,radius,bg);
      else if(style==3)Ui.rrect(G,x,y,w,h,radius,(alpha/5<<24)|0x090b12);
      else LiquidUI.panel(G,x,y,w,h,radius,bg);
      if(style!=1)Ui.ring(G,x,y,w,h,radius,((style==3?alpha:alpha/4)<<24)|(Ui.lerp(ACC,-1,.58F)&0xffffff));
      if(w>30 && h>=18 && alpha>0) {
         int len=w-radius*2;
         if(style!=3 && style!=1){
            int rim=Ui.lerp(ACC,-1,.45F)&0xffffff;
            Ui.ring(G,x+1,y+1,w-2,h-2,Math.max(0,radius-1),(alpha/12<<24)|rim);
            if(radius>=5 && w>44)Ui.rrect(G,x+radius,y+h-2,w-2*radius,1,0,(alpha/7<<24)|(ACC2&0xffffff));
         }
         Ui.rrect(G,x+1,y+1,w-2,h-2,Math.max(0,radius-1),(alpha/24<<24)|0xffffff);
         double phase=HudMenu.value(currentWidget,"motion")==3?0:Config.themePhase()+x*.013+y*.02;
         for(int i=0;i<12;i++){
            double t=(i+.5)/12;
            float glow=(float)(Math.sin(t*Math.PI)*(.56+.44*Math.cos(phase-5*t)));
            int ink=Ui.lerp(Ui.lerp(ACC,ACC2,(float)t),-1,glow*.48F);
            Ui.fill(G,x+radius+i*len/12,y,x+radius+(i+1)*len/12,y+1,(int)(alpha*.69F*glow)<<24|(ink&0xffffff));
         }
      }
   }

   // Paint only the occupied length. Keep highlights inside the rounded ends.
   private static void rail(int x,int y,int width,int height,int from,int to){
      if(width<1)return;
      Ui.rrect(G,x,y,width,height,height/2,from);
      int inset=Math.min(width/2,height/2),span=width-2*inset;
      for(int i=0;i<Math.min(14,span);i++){
         int n=Math.min(14,span);
         int a=x+inset+span*i/n,b=x+inset+span*(i+1)/n;
         int color=Ui.lerp(from,to,(i+.5F)/n);
         Ui.fill(G,a,y,b,y+height,color);
      }
      if(width>2*height){
         Ui.rrect(G,x+width-height,y,height,height,height/2,to);
         Ui.fill(G,x+inset,y,x+width-inset,y+1,0x55ffffff);
      }
   }

   public static boolean scaleAt(double mx, double my, int dir) {
      if(HudMenu.open())return true;
      for (int i = prevHits.size() - 1; i >= 0; i--) {
         Hud.Box b = prevHits.get(i);
         if (mx >= (double)b.x() && mx < (double)(b.x() + b.w()) && my >= (double)b.y() && my < (double)(b.y() + b.h())) {
            if(HudMenu.locked(b.id()))return true;
            Float e = Config.HUD_SCALE.get(b.id());
            float v = Math.max(0.5F, Math.min(2.2F, (e == null ? 1.0F : e) + (float)dir * 0.08F));
            Config.HUD_SCALE.put(b.id(), v);
            if (!inEditor()) Config.save();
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

   private static int lastFont = -1;
   private static boolean inEditor() {
      return MinecraftClient.getInstance().currentScreen instanceof StudioScreen studio && studio.editor;
   }

   static boolean editing() { return edit; }

   // Prefer the configured corner. During editing find a free slot for unsaved previews.
   private static Box place(String id,int x,int y,int w,int h) {
      double[] saved=Config.HUD_POS.get(id);
      int px=clamp(saved==null?x:(int)Math.round(saved[0]),0,SW-w);
      int py=clamp(saved==null?y:(int)Math.round(saved[1]),0,SH-h);
      boolean guard=Config.get("hudguard")&&!edit;
      int inset=guard?Math.max(0,Math.min(Config.setting("hudguard","safe"),Math.min(SW-w,SH-h)/2)):0;
      int bottom=guard?Math.max(inset,Config.setting("hudguard","bottom")):28;
      if(guard){
         px=clamp(px,inset,SW-w-inset);
         py=clamp(py,inset,SH-h-bottom);
      }
      if (((edit || AuroraHud.autoArrange(id)) && saved==null || guard) && occupied(px,py,w,h)) {
         int best=Integer.MAX_VALUE,bx=px,by=py;
         for (int i=guard?inset:4;i+w<=SW-inset;i+=Math.max(8,w/3)) {
            for (int j=guard?inset:4;j+h<=SH-bottom;j+=10) {
               int score=Math.abs(px-i)+Math.abs(py-j);
               if (score<best && !occupied(i,j,w,h)) {best=score;bx=i;by=j;}
            }
         }
         px=bx;py=by;
      }
      Box result=new Box(id,px,py,w,h);
      hits.add(result);
      return result;
   }

   private static boolean occupied(int x,int y,int w,int h) {
      for (Box b:hits) if (x<b.x+b.w+2 && x+w+2>b.x && y<b.y+b.h+2 && y+h+2>b.y) return true;
      return false;
   }

   static void widget(String id,int x,int y,int w,int h,Runnable paint) {
      float sc=Math.min(scaleOf(id),Math.min((SW-4F)/w,(SH-4F)/h));
      Box box=place(id,x,y,Math.round(w*sc),Math.round(h*sc));
      begin(box.x,box.y,sc);
      try {
         G.getMatrices().translate((float)(box.x-x),(float)(box.y-y));
         paint.run();
      } finally { end(); }
   }

   // Entity previews use absolute GUI bounds, ignoring the 2D widget transform.
   static void armorDoll(){
      float sc=Math.min(scaleOf("doll"),Math.min((SW-4F)/60,(SH-4F)/82));
      Box b=place("doll",7,62,Math.round(60*sc),Math.round(82*sc));
      int pad=Math.max(1,Math.round(2*sc));
      begin(b.x,b.y,1,"doll");
      try{card(b.x,b.y,b.w,b.h,Math.round(10*sc));}
      finally{end();}
      CosmeticsPreview.draw(G,b.x+pad,b.y+pad,b.x+b.w-pad,b.y+b.h-pad,18,0);
   }

   private static void align(String id) {
      Box moving=boxOf(id);
      double[] pos=Config.HUD_POS.get(id);
      if (moving==null || pos==null) return;
      for (int axis=0;axis<2;axis++) {
         int length=axis==0?moving.w:moving.h;
         int limit=axis==0?SW:SH;
         int anchor=axis==0 && id.equals("al")?length:0;
         double origin=pos[axis]-anchor;
         double nearest=origin;
         int gap=Config.setting("hudscale","gap");
         double threshold=Config.setting("hudscale","snap")+.1;
         if(Config.get("magnet")){
            for(int guide:new int[]{gap,limit-gap-length,(limit-length)/2}){
               double delta=Math.abs(origin-guide);
               if(delta<threshold){threshold=delta;nearest=guide;}
            }
         }
         for (Box b:prevHits) {
            if (b.id.equals(id)) continue;
            int start=axis==0?b.x:b.y, size=axis==0?b.w:b.h;
            for (int target:new int[]{start,start+size-length,start-length-gap,start+size+gap,start+(size-length)/2,(limit-length)/2}) {
               double delta=Math.abs(origin-target);
               if (delta<threshold) {threshold=delta;nearest=target;}
            }
         }
         pos[axis]=Math.clamp(nearest,0,Math.max(0,limit-length))+anchor;
      }
   }

   private static boolean selected(String id){
      return MinecraftClient.getInstance().currentScreen instanceof StudioScreen s && s.editor && s.selected.contains(id);
   }
   private static boolean inGroup(String id,int group){
      return selected(dragId)?selected(id):HudMenu.value(id,"group")==group;
   }
   private static boolean grouped(){
      if(selected(dragId))return true;
      return Config.get("hudgroups")&&HudMenu.value(dragId,"group")>0;
   }
   private static void dragGroup(double dx,double dy){
      int group=HudMenu.value(dragId,"group");
      for(Box b:prevHits)if(!HudMenu.locked(b.id()) && inGroup(b.id(),group)){
         dx=Math.max(-b.x,Math.min(SW-b.x-b.w,dx));
         dy=Math.max(-b.y,Math.min(SH-b.y-b.h,dy));
      }
      for(Box b:prevHits)if(!HudMenu.locked(b.id()) && inGroup(b.id(),group)){
         double[] pos=Config.HUD_POS.computeIfAbsent(b.id(),id->new double[]{b.x+(id.equals("al")?b.w:0),b.y});
         pos[0]+=dx;pos[1]+=dy;
      }
   }
   private static int mx0,my0,mx1,my1;
   private static boolean marquee;
   private static void editMouse(MinecraftClient mc, DrawContext ctx) {
      boolean previous=edit;
      edit = mc.currentScreen instanceof ChatScreen || inEditor();
      if (edit!=previous) {
         marquee=false;
         for (var entry:SM.entrySet()) {
            String key=entry.getKey();
            if (key.startsWith("p_") || java.util.Set.of("warn","alert","potions","tgt","media").contains(key)) entry.getValue().snap(0);
         }
         if (!edit) {
            potRows=List.of();
            potCols=List.of();
            tgtId=-1;
            lastAlert="";
            sm("island_expand").snap(0);
         }
      }
      if (!edit) {
         HudMenu.close();
         if (dragId != null) {
            dragId = null;
            if (!inEditor()) Config.save();
         }

         if (handsMode != 0) {
            handsMode = 0;
            if (!inEditor()) Config.save();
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

         if (mc.currentScreen instanceof StudioScreen studio && studio.toolbar(mx,my)) over=null;
         if(down&&!wasDown&&!HudMenu.open()&&over!=null&&over.id().equals("media")&&mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen
            &&Media.control(mx-over.x(),my-over.y(),over.w())){
            wasDown=true;return;
         }
         if(mc.currentScreen instanceof StudioScreen studio && studio.editor){
            studio.hover(over==null?null:over.id());
            if(marquee){
               mx1=(int)mx;my1=(int)my;
               int left=Math.min(mx0,mx1),top=Math.min(my0,my1);
               studio.selected.clear();
               if(Math.abs(mx1-mx0)>3&&Math.abs(my1-my0)>3)
                  for(Box b:prevHits)if(!HudMenu.locked(b.id())&&b.x()+b.w()>left&&b.y()+b.h()>top
                     &&b.x()<Math.max(mx0,mx1)&&b.y()<Math.max(my0,my1))studio.selected.add(b.id());
               marquee=down;wasDown=down;lastMx=mx;lastMy=my;return;
            }
            if(down&&!wasDown&&!HudMenu.open()&&(GLFW.glfwGetKey(win,341)==1||GLFW.glfwGetKey(win,345)==1)){
               if(over==null){
                  studio.selected.clear();
                  if(!studio.toolbar(mx,my)){marquee=true;mx0=mx1=(int)mx;my0=my1=(int)my;}
               }
               else if(!HudMenu.locked(over.id())&&!studio.selected.add(over.id()))studio.selected.remove(over.id());
               wasDown=true;return;
            }
            if(down&&!wasDown&&(over!=null||HudMenu.open()))studio.mark();
         }
         if(HudMenu.input(mc.currentScreen,over==null?null:over.id(),mx,my,down&&!wasDown,
               rdown&&!wasRight&&!down&&dragId==null&&handsMode==0,SW,SH,inEditor())){
            hoveredHand=null;lastMx=mx;lastMy=my;wasDown=down;wasRight=rdown;
            return;
         }
         boolean pressed=GLFW.glfwGetMouseButton(win,2)==1;
         if(pressed && !middle && over!=null) {
            if(mc.currentScreen instanceof StudioScreen st&&st.editor)st.mark();
            Config.inks.compute(over.id(),(k,n)->n==null?1:(n+1)%inks.length);
            if(!inEditor()) Config.save();
         }
         middle=pressed;
         if (down && !wasDown && over != null && !HudMenu.locked(over.id())) {
            dragId = over.id();
            if (!Config.HUD_POS.containsKey(dragId)) {
               Config.HUD_POS.put(dragId, new double[]{dragId.equals("al") ? (double)(over.x() + over.w()) : (double)over.x(), (double)over.y()});
            }
         }

         if (down && wasDown && dragId != null && grouped())dragGroup(mx-lastMx,my-lastMy);
         else if (down && wasDown && dragId != null) {
            double[] f = Config.HUD_POS.get(dragId);
            Hud.Box b = boxOf(dragId);
            if (f != null) {
               f[0] += mx - lastMx;
               f[1] += my - lastMy;
               if (b != null) {
                  if(GLFW.glfwGetKey(win,340)!=1 && GLFW.glfwGetKey(win,344)!=1){
                     double a=f[0],v=f[1];align(dragId);
                     int ink=0xb0000000|(Config.uiAccent()&0xffffff);
                     if(f[0]!=a)Ui.fill(ctx,(int)f[0],0,(int)f[0]+1,SH,ink);
                     if(f[1]!=v)Ui.fill(ctx,0,(int)f[1],SW,(int)f[1]+1,ink);
                     if(!Config.get("magnet")){f[0]=a;f[1]=v;}
                     else if(a!=f[0]||v!=f[1]){
                        int lx=(int)f[0]-(dragId.equals("al")?b.w:0),ly=(int)f[1];
                        Ui.ring(ctx,lx-2,ly-2,b.w+4,b.h+4,6,ink);
                        Ui.draw(ctx,TR,lx+" × "+ly,lx,Math.max(1,ly-12),-1,false);
                     }
                  }
                  boolean al = dragId.equals("al");
                  f[0] = Math.max(al ? (double)b.w() : 0.0, Math.min(al ? (double)ctx.getScaledWindowWidth() : (double)(ctx.getScaledWindowWidth() - b.w()), f[0]));
                  f[1] = Math.max(0.0, Math.min((double)(ctx.getScaledWindowHeight() - b.h()), f[1]));
               }
            }
         }

         if (!down && wasDown && dragId != null) {
            if (!grouped() && GLFW.glfwGetKey(win,340)!=1 && GLFW.glfwGetKey(win,344)!=1) align(dragId);
            if (!grouped() && mc.currentScreen instanceof StudioScreen studio && studio.grid>1) {
               double[] pos=Config.HUD_POS.get(dragId);
               if (pos!=null) {
                  for (int i=0;i<2;i++) pos[i]=Math.round(pos[i]/studio.grid)*studio.grid;
                  Box b=boxOf(dragId);
                  if(b!=null){
                     int anchor=dragId.equals("al")?b.w():0;
                     pos[0]=Math.clamp(pos[0],anchor,anchor+Math.max(0,SW-b.w()));
                     pos[1]=Math.clamp(pos[1],0,Math.max(0,SH-b.h()));
                  }
               }
            }
            dragId = null;
            if (!inEditor()) Config.save();
         }

         hoveredHand=over==null && dragId==null ? HandPicker.hover(mc,mx,my) : null;
         if(handsMode!=0 && (!down || inEditor() || !Config.get("hands"))){
            handsMode=0;
            Config.save();
         }
         if(down && !wasDown && hoveredHand!=null){
            handsMode=1;
            handsPre=hoveredHand;
            hx=Config.setting("hands",handsPre+"x");
            hy=Config.setting("hands",handsPre+"y");
         }else if(handsMode==1 && down){
            float sensitivity=(72F-Config.setting("hands",handsPre+"z"))/(.714F*Math.max(1,ctx.getScaledWindowHeight()));
            hx=Math.clamp(hx+(float)(mx-lastMx)*sensitivity,-50F,50F);
            hy=Math.clamp(hy-(float)(my-lastMy)*sensitivity,-50F,50F);
            Config.setSettingQuiet("hands",handsPre+"x",Math.round(hx));
            Config.setSettingQuiet("hands",handsPre+"y",Math.round(hy));
         }

         lastMx = mx;
         lastMy = my;
         wasDown = down;
         wasRight = rdown;
      }
   }

   static String grabbedHand(){return handsMode==1?handsPre:null;}

   static boolean handWheel(MinecraftClient mc,double mx,double my,int dir){
      if(!Config.get("hands") || dragId!=null)return false;
      String hand=handsMode==1?handsPre:HandPicker.hover(mc,mx,my);
      if(hand==null)return false;
      String key=hand+"scale";
      int old=Config.setting("hands",key),size=Math.clamp(old+5*dir,50,150);
      if(size!=old)Config.setSetting("hands",key,size);
      return true;
   }

   private static void editOverlay() {
      if (edit) {
         if(marquee&&inEditor()){
            int x=Math.min(mx0,mx1),y=Math.min(my0,my1),w=Math.abs(mx0-mx1),h=Math.abs(my0-my1);
            if(w>3&&h>3){
               Ui.fill(G,x,y,x+w,y+h,0x28000000|(ACC&0xffffff));
               Ui.ring(G,x,y,w,h,2,0xcc000000|(ACC&0xffffff));
            }
         }
         for (Hud.Box b : hits) {
            boolean d = b.id().equals(dragId);
            int color=tint(b.id(),ACC);
            boolean focus=d || selected(b.id()) || !HudMenu.open() && lastMx>=b.x() && lastMx<b.x()+b.w() && lastMy>=b.y() && lastMy<b.y()+b.h();
            int ink=(focus?0xed000000:0x40000000)|(color&0xffffff);
            int x=b.x()-1,y=b.y()-1,w=b.w()+2,h=b.h()+2;
            Ui.ring(G,x,y,w,h,Math.min(9,h/2),ink);
            if(focus && HudMenu.locked(b.id())){
               Ui.draw(G,TR,"LOCK",x+3,y+3,-1,false);
            } else if(focus){
               if(d)Ui.rrect(G,x,y,w,h,8,0x24000000|(color&0xffffff));
               for(int i=0;i<4;i++){
                  int ax=x+((i&1)==0?1:w-5),ay=y+(i<2?1:h-5);
                  Ui.rrect(G,ax,ay,4,4,2,-1);
               }
            }
         }

         String target=handsMode==1?handsPre:hoveredHand;
         if(target!=null && !inEditor()){
            String info=(target.isEmpty()?"Main":"Off")+"  ·  "+Config.setting("hands",target+"scale")+"%  ·  Scroll";
            int w=Ui.w(TR,info)+14,x=clamp((int)lastMx-w/2,1,SW-w-1),y=clamp((int)lastMy-25,2,SH-35);
            card(x,y,w,17,6);
            Ui.ring(G,x,y,w,17,6,ACC);
            Ui.draw(G,TR,info,x+7,y+4,-1,false);
         }
         if (dragId!=null) {
            Box drag=boxOf(dragId);
            if (drag!=null) {
               String info=dragId+"   "+drag.x+", "+drag.y+"   "+Math.round(scaleOf(dragId)*100)+"%";
               int w=Ui.w(TR,info)+12;
               int x=clamp(drag.x,0,SW-w),y=drag.y<20?drag.y+drag.h+3:drag.y-19;
               card(x,y,w,16,5);
               Ui.draw(G,TR,info,x+6,y+4,-1,false);
            }
         }
      }
   }

   public static void notice(String text) {
      long now=System.currentTimeMillis();
      duplicates=Config.get("smartnotice") && text.equals(lastNotice) && now-noticeAt<1900 ? duplicates+1 : 1;
      lastNotice=text;
      noticeText=duplicates>1?text+"  ×"+duplicates:text;
      noticeAt = System.currentTimeMillis();
   }

   private static Smooth sm(String k) {
      return SM.computeIfAbsent(k, x -> new Smooth());
   }

   public static void render(DrawContext ctx, RenderTickCounter tick) {
      LiveHud.sample(MinecraftClient.getInstance());
      FrostDesk.drawHud(MinecraftClient.getInstance(),()->frame21(ctx,tick));
   }
   private static void frame21(DrawContext ctx,RenderTickCounter tick){
      if(PlayerBoard.covers(ctx))return;
      EclipseWorld.transition(ctx);
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null && !mc.options.hudHidden) {
         TextRenderer tr = mc.textRenderer;
         G = ctx;
         TR = tr;
         Opal.render(ctx,mc);
         Scenes.hud(ctx);Echoes.hud(ctx,mc);
         if (lastFont != Ui.face()) {
            lastFont = Ui.face();
            WIDTHS.clear();
            modules.clear();
            for (String[] f:Config.FEATURES)
               if (!f[0].equals("Interface") && !f[1].equals("configs")) modules.add(f);
            modules.sort((a,b)->Integer.compare(Ui.w(TR,b[2]),Ui.w(TR,a[2])));
         }
         int acc = Look.accent(Config.uiAccent());
         base=ACC = acc;
         secondary=ACC2 = Config.uiAccent2();
         int opacity=Config.setting("hudscale","opacity");
         modern=Config.setting("hudscale","edition")==1;
         nova=!modern && Config.setting("hudscale","layout")==0;
         corner=Config.setting("hudscale","radius");
         icons=Config.setting("hudscale","icons")==1;
         plate=(Ui.lerp(0xFF0B1120,ACC,.055F)&0xFFFFFF) | (opacity*255/100)<<24;
         edge=(Ui.lerp(ACC,-1,.56F)&0xFFFFFF) | (opacity*62/100)<<24;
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
         if (StudioScreen.preview == null) pollToggles();
         if (mc.currentScreen instanceof MenuScreen menu && !menu.isClosing()) {
            toasts();
            return;
         }

         Ledger.hud(ctx,mc,sw,sh);Supernova.hud(ctx,mc,sw,sh);
         Cinema.draw(ctx,sw,sh);
         Habitat.lens(ctx,mc,sw,sh);
         WorldLyrics.draw(ctx,mc,sw,sh);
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

         float islandY = sm("island_y").to(4.0F + (float)bars * (Config.get("bossplus")?23F:19F), 12.0F);
         shift = islandY - 4.0F;
         statusBar(mc, islandY);

         float stackTop=sw<500 && !Config.HUD_POS.containsKey("wm") && (Config.get("hud_watermark")||Config.get("hud_fps")) ? 30+shift : 6;
         Hud.Stack left = new Hud.Stack(stackTop, false);
         boolean privacy=Config.get("streamer");
         left.pill("contacts",!privacy && Config.get("hud_friends"),"Friends",Near.contact);
         left.pill("activebinds",Config.get("hud_binds") && (edit || !Near.binds.isEmpty()),"Keys",Near.binds.isEmpty()?"Z Zoom":Near.binds);
         left.pill("totemstock",Config.get("hud_totems"),"Totems",String.valueOf(Near.stock));
         left.pill("tnttimer",Config.get("tnttimer") && (edit || !Near.tnt.isEmpty()),"TNT",Near.tnt.isEmpty()?"3.50 с":Near.tnt);
         left.pill("objectinfo",!privacy && Config.get("objectinfo") && (edit || !Near.object.isEmpty()),"Focus",Near.object.isEmpty()?"Stone":Near.object);
         left.pill("itemradius",Config.get("itemradius"),"Loot",Near.loot);
         left.pill("betternear",!privacy && Config.get("betternear") && (edit || !Near.near.isEmpty()),"Near",Near.near.isEmpty()?"24 м":Near.near);
         Waypoints.compass(ctx,mc,sw,29+4+Math.round(shift));
         left.pill("itemcounter",Config.get("itemcounter"),"Items",Utility.counter(mc));
         left.pill("afktimer",Config.get("afktimer"),"AFK",Utility.idle());
         boolean adaptive=Config.get("adaptivehud")&&!edit;
         boolean fighting=Pvp.combatLeft()>0;
         boolean on = !privacy && Config.get("hud_coords") && (!adaptive||!fighting);
         if(Look.id()==2){
            if(on){
               String xyz="X "+mc.player.getBlockX()+"   Y "+mc.player.getBlockY()+"   Z "+mc.player.getBlockZ();
               int span=Ui.w(TR,xyz)+18;float scale=Math.min(scaleOf("coords"),(SW-6f)/span);
               int ww=Math.round(scale*span),hh=Math.round(18*scale);
               Box b=place("coords",SW-ww-5,SH-hh-6,ww,hh);
               begin(b.x,b.y,scale);
               Ui.rrect(G,b.x,b.y,span,18,7,0xd4111115);
               Ui.draw(G,TR,xyz,b.x+9,b.y+5,-1,false);end();
            }
         }else left.pill(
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
         boolean flying=Config.get("hud_flight") && (edit||mc.player.isGliding());
         String flight="";
         if(flying){
            var wings=mc.player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST);
            int hp=wings.getMaxDamage()==0?100:(wings.getMaxDamage()-wings.getDamage())*100/wings.getMaxDamage();
            flight=(privacy?"":"Y "+mc.player.getBlockY()+"  ·  ")+Math.round(mc.player.getVelocity().length()*72)+" км/ч  ·  "+hp+"%";
         }
         left.pill("flight",flying,"Elytra",flight);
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
         on = !privacy && Config.get("hud_server");
         left.pill("server", on, "Server", on ? Info.server(mc) : "");
         boolean dt = Config.get("dmgtracker") && (edit || Nametags.damageActive());
         left.pill("dmg", dt, "Damage", String.format("%.1f", Nametags.dmgTotal));
         left.pill("dps", dt, "DPS", String.format("%.1f", Nametags.dps()));
         left.pill("combat", Config.get("combattimer") && (edit || Pvp.combatLeft() > 0.0F), "Combat", String.format("%.0fs", Pvp.combatLeft()));
         left.pill("acc", Config.get("accuracy") && (edit || Pvp.swings > 0), "Accuracy", Math.min(100, Combat.hits * 100 / Math.max(1, Pvp.swings)) + "%");
         left.pill("streak", Config.get("streak"), "Streak", String.valueOf(Fx.streak));
         Hud.Stack right = new Hud.Stack(stackTop, true);
         on = Config.get("hud_cps") && (!adaptive||fighting);
         right.pill("cps", on, "CPS", String.valueOf(QuarryClient.cps()));
         on = Config.get("hud_combo") && (!adaptive||fighting);
         right.pill("combo", on, "Combo", "x" + Combat.combo);
         on = Config.get("hud_reach") && (!adaptive||fighting);
         right.pill("reach", on, "Reach", Combat.reach > 0.0 ? String.format("%.2f", Combat.reach) : "\u2014");
         if(Config.get("pvppace"))right.pill("pace",edit || FightStats.hitRecent(),"Hit gap",FightStats.pace());
         if(Config.get("pvpwindow"))right.pill("window",edit || Combat.combo>0,"Combo left",FightStats.window());
         if(Config.get("pvpbest"))right.pill("bestcombo",edit || Combat.hits>0,"Best",FightStats.best());
         if(Config.get("pvpburst"))right.pill("burst",edit || FightStats.underFire(),"Taken · 3s",FightStats.loss());
         if(Config.get("pvpsupply"))right.pill("supply",true,"Kit",FightStats.supply());
         if(Config.get("pvpguard"))right.pill("guard",edit || mc.targetedEntity instanceof LivingEntity foe && foe.isUsingItem() && foe.getActiveItem().isOf(Items.SHIELD),"Target","Shield up");
         if(Config.get("pvpfriend"))right.pill("ally",edit || mc.targetedEntity instanceof net.minecraft.entity.player.PlayerEntity ally && Friends.is(ally.getName().getString()),"Friend",Config.get("pvpsafe")?"Protected":"Check aim");
         int popped=Combat.target instanceof net.minecraft.entity.player.PlayerEntity foe ? Pvp.pops(foe):0;
         right.pill("enemy_pops",Config.get("totempops") && (edit || popped>0 && fighting),"Totem pops","×"+(edit?2:popped));
         boolean cdOn = Config.get("hud_cooldowns");
         Item[] its = new Item[]{
            Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.CHORUS_FRUIT, Items.SHIELD, Items.WIND_CHARGE
         };
         String[] nms = new String[]{"Pearls", "Apple", "G-Apple", "Chorus", "Shield", "Wind"};

         for (int i = 0; i < its.length; i++) {
            float cd = cdOn ? mc.player.getItemCooldownManager().getCooldownProgress(new ItemStack(its[i]), 0.0F) : 0.0F;
            right.pill("cd_" + nms[i], cdOn && (edit || cd > 0.0F), nms[i], Math.round(cd * 100.0F) + "%");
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
            right.pill("it_" + names[i], itOn && (edit || counts[i] > 0), names[i], "x" + counts[i]);
         }


         LivingEntity t = edit ? mc.player : Combat.target;
         boolean showT = Config.get("hud_target") && t != null && t.isAlive();
         float pt = sm("tgt").to(showT ? 1.0F : 0.0F, 12.0F);
         if (showT) {
            if (t.getId() != tgtId) {
               tgtId = t.getId();
               sm("loss").snap(Math.min(1F,t.getHealth()/Math.max(1F,t.getMaxHealth())));
               sm("hp").snap(Math.min(1.0F, t.getHealth() / Math.max(1.0F, t.getMaxHealth())));
            }

            tgtName = t.getName().getString();
            tgtDist = Math.sqrt(mc.player.squaredDistanceTo(t));
            tgtHp = t.getHealth();
            absorption=t.getAbsorptionAmount();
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
            int wx = 150;
            double[] tf = Config.HUD_POS.get("tgt");
            int tx = tf != null ? (int)Math.round(tf[0]) : sw / 2 + 28 + Math.round((1.0F - pt) * 14.0F);
            int ty = tf != null ? (int)Math.round(tf[1]) : sh / 2 + 20;
            if (!edit && tf == null && Config.setting("hud_target", "mode") == 1) {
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

            LivingEntity shown=t!=null&&t.getId()==tgtId?t:null;
            int targetHeight=TargetStrip.height(shown);
            float tsc = Math.min(.9F*scaleOf("tgt"),Math.min((sh-4F)/targetHeight,(sw-4F)/wx));
            tx = clamp(tx, 0, sw - Math.round((float)wx * tsc));
            ty = clamp(ty, 0, sh - Math.round(targetHeight * tsc));
            Box box=place("tgt",tx,ty,Math.round(wx*tsc),Math.round(targetHeight*tsc));
            tx=box.x;ty=box.y;
            begin(tx, ty, tsc);
            float frac = sm("hp").to(Math.min(1.0F, tgtHp / tgtMax), 9.0F);
            int hc=frac<.5F?Ui.lerp(0xffff466c,0xffffc063,frac*2):Ui.lerp(0xffffc063,0xff65f4cd,frac*2-1);
            Ui.GA = pt;
            card(tx, ty, wx, targetHeight, 12);
            Ui.rrect(ctx,tx+4,ty+4,34,34,9,0x32000000|(hc&0xffffff));
            Ui.ring(ctx,tx+4,ty+4,34,34,9,0x90000000|(hc&0xffffff));
            LivingEntity te = t;
            if(Config.get("targetmodel") && te!=null && te.getId()==tgtId && pt>.5F){
               CosmeticsPreview.target(ctx,te,tx+5,ty+5,32);
            }else if (te instanceof AbstractClientPlayerEntity pl && tgtName.equals(pl.getName().getString())) {
               if (pt > 0.5F) {
                  PlayerSkinDrawer.draw(ctx, pl.getSkin(), tx + 7, ty + 7, 28);
               }
            } else {
               Ui.rrect(ctx, tx + 7, ty + 7, 28, 28, 8, 0x70202A40);
               Ui.symbol(ctx,28,tx+12,ty+12,18,ACC);
            }

            if(Config.setting("hud_target","layout")==1){
               int rightX=tx+wx-8;
               String pct=Math.round(frac*100)+"%";
               int pctWidth=Ui.w(tr,pct);
               Ui.text(ctx,tr,Ui.trim(tr,tgtName,wx-58-pctWidth),tx+44,ty+5,-1,1F,true,false);
               Ui.draw(ctx,tr,pct,rightX-pctWidth,ty+6,hc,false);
               Ui.text(ctx,tr,Ui.trim(tr,hs+" HP   ·   "+ds,wx-51),tx+44,ty+18,0xffd9d7ec,.82F,false,false);
               float trailing=sm("loss").to(frac,3.2F);
               for(int i=0;i<12;i++){
                  int xx=tx+44+8*i;
                  Ui.rrect(ctx,xx,ty+31,7,3,1,0x40ffffff);
                  int ghost=Math.round(7*Math.clamp(12*trailing-i,0F,1F));
                  int solid=Math.round(7*Math.clamp(12*frac-i,0F,1F));
                  if(ghost>solid)Ui.rrect(ctx,xx,ty+31,ghost,3,1,0xc5ffbb92);
                  if(solid>0)Ui.rrect(ctx,xx,ty+31,solid,3,1,Ui.lerp(frac<.3F?0xffff415e:ACC,hc,i/11F));
               }
               if(absorption>0)Ui.rrect(ctx,tx+44,ty+38,Math.max(1,Math.round(96*Math.min(1,absorption/tgtMax))),2,1,0xffffd873);
            }else if(modern){
               Ui.text(ctx,tr,Ui.trim(tr,tgtName,wx-80),tx+43,ty+7,-1,.98F,true,false);
               Modern.icon(ctx,"hud/heart",tx+43,ty+19,9,0xffff7595,28);
               Ui.text(ctx,tr,Ui.trim(tr,hs,wx-69),tx+56,ty+20,0xfff9d6e3,.87F,true,false);
               Ui.draw(ctx,tr,ds,tx+wx-8-Ui.w(tr,ds),ty+7,0xffdddbeb,false);
               int bar=wx-51;
               Ui.rrect(ctx,tx+43,ty+32,bar,4,2,0x48ffffff);
               int filled=Math.round(bar*Math.clamp(frac,0F,1F));
               if(filled>0)rail(tx+43,ty+32,filled,4,ACC,ACC2);
               if(absorption>0)Ui.rrect(ctx,tx+43,ty+37,Math.max(1,Math.round(bar*Math.min(1,absorption/tgtMax))),2,1,0xffffd873);
            }else{
            Ui.text(ctx, tr, Ui.trim(tr, tgtName, wx - 92), tx + 41, ty + 8, -1, 1.0F, true, false);
            Ui.rrect(ctx,tx+wx-13-Ui.w(tr,ds),ty+5,Ui.w(tr,ds)+8,14,6,0x6023273b);
            Ui.draw(ctx, tr, ds, tx + wx - 9 - Ui.w(tr, ds), ty + 8, 0xffe4e6f3, false);
            String extra=absorption>.01F?"+"+Math.round(absorption):"";
            int space=wx-57-Ui.w(tr,extra);
            Ui.draw(ctx,tr,Ui.trim(tr,hs,space),tx+41,ty+20,Ui.lerp(hc,-1,.65F),false);
            if(!extra.isEmpty())Ui.draw(ctx,tr,extra,tx+wx-9-Ui.w(tr,extra),ty+20,0xffffd873,false);
            Ui.rrect(ctx, tx + 41, ty + 32, wx - 50, 5, 2, 0x70202A40);
            int filled = Math.round((wx - 50) * Math.clamp(frac, 0F, 1F));
            int trailing=Math.round((wx-50)*sm("loss").to(frac,3.5F));
            if (trailing>filled) Ui.rrect(ctx,tx+41,ty+32,trailing,5,2,0xB5FFF0CC);
            int startInk=frac<.3F?0xffed335c:Ui.lerp(ACC,hc,.24F);
            rail(tx+41,ty+32,filled,5,startInk,hc);
            for(int i=1;i<=3;i++){
               int notch=tx+41+(wx-50)*i/4;
               Ui.fill(ctx,notch,ty+32,notch+1,ty+37,0x63070812);
            }
            if(absorption>0)Ui.rrect(ctx,tx+41,ty+38,Math.max(1,Math.round((wx-50)*Math.min(1,absorption/tgtMax))),2,1,0xffffd873);
            }
            if(te!=null&&te.getId()==tgtId&&pt>.23F)TargetStrip.draw(ctx,tr,te,tx,ty,ACC);
            Ui.GA = 1.0F;
            end();
         }

         potions(ctx, mc, sh);
         int minPct = armor(mc);
         Box armorBox=!hits.isEmpty() && hits.getLast().id().equals("armor")?hits.getLast():null;
         arrayList(right.y+4F,armorBox);
         float pw = sm("warn").to(Config.get("hud_warn") && (edit || minPct < Config.setting("hud_warn","threshold")) ? 1.0F : 0.0F, 12.0F);
         if (pw > 0.01F) {
            String s = edit?"Armor warning":"Armor is breaking!";
            int wx = Ui.w(tr, s) + 18;
            int wy = 26 + Math.round(shift) - Math.round((1.0F - pw) * 8.0F);
            Ui.GA=pw;
            widget("warn",sw/2-wx/2,wy,wx,17,()->{
               card(sw/2-wx/2,wy,wx,17,8);
               Ui.draw(ctx,tr,s,sw/2-wx/2+9,wy+5,-30070,false);
            });
            Ui.GA = 1.0F;
         }

         if (pw>.01F) shift+=pw*20;
         int[] mb = Media.render(ctx, tr, sw, sh, acc, ACC2, sm("media"));
         if (mb != null) {
            hits.add(new Hud.Box("media", mb[0], mb[1], mb[2], mb[3]));
         }

         alerts(mc, ctx, sh);
         if (!island()) notice(ctx, sh);
         keystrokes(mc, sh);
         Report.draw(ctx,mc,sw,sh);Stage.hud(ctx,mc,sw,sh);
         AuroraHud.render(ctx,mc,sw,sh);
         Widgets.render(ctx, mc, sw, sh);
         PulseHud.draw(ctx,mc,sw,sh);
         Armory.hud(ctx,mc,sw,sh);
         if (!island()) toasts();
         editOverlay();
         if(edit)HudMenu.draw(ctx,tr,inks);
      }
   }

   private static boolean island() {
      return !Config.get("liquidnotice")&&Config.get("island") && (Config.get("hud_watermark") || Config.get("hud_fps"));
   }

   private static String islandLine = "";
   private static int islandColor;
   private static final int[] fpsSamples=new int[8];
   private static long nextSample;
   private static void statusBar(MinecraftClient mc, float y) {
      boolean brand = Config.get("hud_watermark");
      boolean fps = Config.get("hud_fps");
      if (!brand && !fps) return;
      String user = !Config.get("streamer") && brand && Config.setting("hud_watermark", "name") == 1 ? mc.player.getName().getString() : "";
      String number = Integer.toString(mc.getCurrentFps());
      boolean portrait=false;
      boolean logo=brand && Config.setting("hud_watermark","logo")==1;
      int logoSpace=logo?20:0;
      int nameWidth = user.isEmpty() ? 0 : Ui.w(TR, user) + (portrait?22:9);
      boolean quiet=Look.id()==2;
      int brandWidth = quiet&&!user.isEmpty()?nameWidth:brand ? Ui.width(TR, "Quarry", true) + nameWidth : 0;
      int digits = stable("fps", number, "000");
      int fpsWidth = fps ? digits + Ui.w(TR, "FPS") + (modern?24:4) : 0;
      boolean ping=brand && Config.setting("hud_watermark","ping")==1;
      int latency=ping?Info.ping(mc):0;
      String ms=latency+" ms";
      int pingWidth=ping?stable("wmLatency",ms,"000 ms")+26:0;
      int width = pingWidth + 13 + logoSpace + brandWidth + fpsWidth + (brand && fps ? 15 : 0);
      long now=System.currentTimeMillis();
      TOASTS.removeIf(t -> now-t.at()>2300L);
      Toast toast=TOASTS.isEmpty()?null:TOASTS.getLast();
      boolean message=now-noticeAt<1900 && !noticeText.isBlank();
      boolean sample=edit && Config.get("hud_notify");
      boolean stats=Config.get("islandstats") && (Combat.combo>0 || edit);
      boolean expanded=island() && (sample || message || toast!=null || stats);
      if(expanded && stats && !message && toast==null){
         islandLine="Combo ×"+Combat.combo+"    ·    "+QuarryClient.cps()+" CPS    ·    "+Report.kills+" Kills";
         islandColor=Config.uiAccent();
      }else if (expanded && sample && !message && toast==null) {
         islandLine="Notifications";
         islandColor=ACC;
      } else if (expanded) {
         boolean recent=message && (toast==null || noticeAt>=toast.at());
         islandLine=Ui.trim(TR,recent ? noticeText : toast.name()+(toast.on()?"   ON":"   OFF"),Math.min(213,SW-36));
         islandColor=recent ? Ui.lerp(ACC,-1,.3F) : toast.on()?0xFF71EACC:0xFFFF8396;
      }
      if (sample && expanded) sm("island_expand").snap(1);
      float progress=sm("island_expand").to(expanded?1:0,14);
      int baseWidth=width;
      boolean music=Media.showInMark();
      float song=sm("wm_song").to(music?1:0,15);
      boolean morph=Config.get("hudmorph")&&Config.setting("menustyle","motion")!=3;
      int songHeight=music||morph?Math.round(34*song):0;

      int extra=Math.round(17*progress)+songHeight;
      if(music)width=Math.max(width,Math.round(204*song));
      width+=Math.round(Math.max(0,Ui.w(TR,islandLine)+32-width)*progress);
      if(morph){
         Smooth size=sm("morph_width");
         if(size.v<width||edit)size.snap(width);
         width=Math.max(width,Math.round(size.to(width,10)));
      }
      float sc = Math.min(scaleOf("wm"), (SW - 4F) / width);
      int w = Math.round(width * sc), h = Math.round((22+extra) * sc);
      double[] saved = Config.HUD_POS.get("wm");
      int x = clamp(saved == null ? (SW-w)/2 : (int)Math.round(saved[0]), 0, SW-w);
      int top = clamp(saved == null ? Math.round(y) : (int)Math.round(saved[1]), 0, SH-h);
      hits.add(new Box("wm", x, top, w, h));
      begin(x, top, sc);
      if(quiet)Ui.rrect(G,x,top,width,22+extra,8,0xd4111115);else card(x, top, width, 22+extra, morph?11-Math.round(5*Math.max(progress,song)):10);

      if(progress>.1F || music) Ui.rrect(G,x+10,top+21,width-20,1,0,0x33000000|(ACC&0xffffff));
      if (saved==null) shift+=h-22;
      if (progress>.85F) {
         Ui.GA=Math.min(1,(progress-.85F)/.15F);
         Ui.rrect(G,x+9,top+27,4,4,2,islandColor);
         float size=Math.min(1F,(width-28F)/Math.max(1,Ui.w(TR,islandLine)));
         Ui.text(G,TR,islandLine,x+18,top+25,-1,size,false,false);
         Ui.GA=1;
      }
      if(music && song>.91F){
         Media.row(G,TR,x,top+22+Math.round(17*progress),width,ACC);
      }
      x+=(width-baseWidth)/2;
      if(ping){
         int left=x+baseWidth-pingWidth-2;
         int ink=latency<80?0xff78eac4:latency<160?0xffffd080:0xffff879a;
         Ui.fill(G,left,top+6,left+1,top+16,0x38ffffff);
         for(int i=0;i<3;i++)Ui.fill(G,left+6+i*3,top+12-i*2,left+8+i*3,top+15,ink);
         Ui.draw(G,TR,ms,left+18,top+7,-1,false);
      }
      if(logo) Ui.tex(G,"minimal/mark",x+5,top+4,14,14,64,ACC);
      int cursor = x + 6 + logoSpace;
      if (brand) {
         double phase = Config.themePhase();
         String brandText = quiet&&!user.isEmpty()?"":"Quarry";
         int offset = 0;
         for (int i=0; i<brandText.length(); i++) {
            String letter = brandText.substring(i,i+1);
            int ink = minimal() ? -1 : Ui.lerp(tint("wm",Config.themeColor(Config.theme(),phase+i*.75)),-1,.29F);
            Ui.text(G,TR,letter,cursor+offset,top+7,ink,1F,true,false);
            offset += Ui.width(TR,letter,true);
         }
         cursor += Ui.width(TR, brandText, true);
         if (!user.isEmpty()) {
            if(portrait){
               PlayerSkinDrawer.draw(G,mc.player.getSkin(),cursor+4,top+4,14);
            }
            Ui.draw(G, TR, user, cursor+(portrait?22:9), top+7, 0xFFE0E4F3, false);
            cursor += nameWidth;
         }
         if (fps) {
            Ui.fill(G, cursor+7, top+6, cursor+8, top+16, 0x38FFFFFF);
            cursor += 15;
         }
      }
      if (fps) {
         if(modern){
            if(now>=nextSample){
               if(nextSample==0)java.util.Arrays.fill(fpsSamples,mc.getCurrentFps());
               System.arraycopy(fpsSamples,1,fpsSamples,0,7);
               fpsSamples[7]=mc.getCurrentFps();
               nextSample=now+250;
            }
            int peak=1,low=Integer.MAX_VALUE;
            for(int f:fpsSamples){peak=Math.max(peak,f);low=Math.min(low,f);}
            int pad=Math.max(8,peak/8);
            int lastY=0;
            for(int i=0;i<15;i++){
               float rate=(fpsSamples[i/2]+fpsSamples[(i+1)/2])*.5F;
               int cy=top+16-Math.round(10F*(rate-low+pad)/(peak-low+2F*pad));
               int ink=rate<30?0xffff879a:Ui.lerp(ACC,0xff95f3da,i/14F);
               if(i==0)lastY=cy;
               Ui.fill(G,cursor+i,cy,cursor+i+1,top+17,0x32000000|(ink&0xffffff));
               Ui.fill(G,cursor+i,Math.min(cy,lastY),cursor+i+1,Math.max(cy,lastY)+1,ink);
               if(i==14)Ui.rrect(G,cursor+13,cy-1,3,3,1,ink);
               lastY=cy;
            }
            cursor+=20;
         }
         Ui.text(G, TR, number, cursor+digits-Ui.width(TR,number,true), top+7, -1, 1F, true, false);
         Ui.draw(G, TR, "FPS", cursor+digits+4, top+7, Ui.lerp(ACC,-1,.4F), false);
      }
      end();
   }

   /** A single drag target for all four slots. Durability warnings work even when hidden. */
   private static int armor(MinecraftClient mc) {
      int min = 100;
      boolean vertical = Config.setting("hud_armor","orientation") == 1;
      boolean bars = Config.setting("hud_armor","bars") == 1;
      boolean show = Config.get("hud_armor");
      boolean equipped = false;
      for (EquipmentSlot slot : ARMOR) {
         ItemStack stack = mc.player.getEquippedStack(slot);
         equipped |= !stack.isEmpty();
         if (stack.isDamageable()) min = Math.min(min, durability(stack));
      }
      if (!show || (!equipped && !edit)) return min;
      if(Look.id()==2){
         int wide=vertical?22:88,tall=vertical?88:22;
         float size=Math.min(scaleOf("armor"),Math.min((SW-4f)/wide,(SH-4f)/tall));
         int aw=Math.round(wide*size),ah=Math.round(tall*size);
         boolean beside=!vertical&&SW/2+100+aw+6<=SW;
         Box b=place("armor",beside?SW/2+100:SW-aw-6,beside?SH-ah-2:SH-ah-33,aw,ah);
         begin(b.x,b.y,size);
         for(int i=0;i<4;i++){
            int xx=b.x+(vertical?0:i*22),yy=b.y+(vertical?i*22:0);
            ItemStack item=mc.player.getEquippedStack(ARMOR[i]);
            Ui.rrect(G,xx,yy,21,21,5,0xd4111115);
            if(!item.isEmpty()){
               G.drawItem(item,xx+2,yy+1);
               if(bars&&item.isDamageable()){
                  int d=durability(item);
                  Ui.rrect(G,xx+3,yy+18,15,1,0,0x55ffffff);
                  Ui.rrect(G,xx+3,yy+18,Math.round(d*.15f),1,0,d<20?0xffff8396:0xffb2f5d2);
               }
            }
         }
         end();return min;
      }
      int width = vertical ? 67 : (minimal()?142:126);
      int header=(nova||minimal())?15:0;
      int height = header+(vertical ? 92 : bars ? 40 : 35);
      float sc = Math.min(scaleOf("armor"), Math.min((SW-4F)/width, (SH-4F)/height));
      int w = Math.round(width*sc), h = Math.round(height*sc);
      double[] saved = Config.HUD_POS.get("armor");
      int x = clamp(saved == null ? SW-w-6 : (int)Math.round(saved[0]), 0, SW-w);
      int y = clamp(saved == null ? SH-h-54 : (int)Math.round(saved[1]), 0, SH-h);
      Box box=place("armor",x,y,w,h);x=box.x;y=box.y;
      begin(x,y,sc);
      try {
         card(x,y,width,height,10);
         if(nova||minimal()){
            if(!minimal()) Ui.rrect(G,x+4,y+3,width-8,13,5,0x68070b18);
            Ui.text(G,TR,"ARMOR",x+8,y+6,Ui.lerp(ACC,-1,.64F),.78F,true,false);
            String points=String.valueOf(mc.player.getArmor());
            Ui.text(G,TR,points,x+width-9-Ui.width(TR,points,true),y+5,-1,1F,true,false);
            if(!vertical)rail(x+46,y+8,Math.min(50,Math.round(2.5F*mc.player.getArmor())),3,ACC,ACC2);
         }
         for (int i=0; i<ARMOR.length; i++) {
            ItemStack stack = mc.player.getEquippedStack(ARMOR[i]);
            int cx = x + (vertical ? 14 : (minimal()?20+34*i:18+30*i));
            int top = y+header+(vertical ? 5+22*i : 4);
            if (i>0) {
               if (vertical) Ui.fill(G,x+7,top-3,x+width-7,top-2,0x25FFFFFF);
               else Ui.fill(G,cx-15,y+header+7,cx-14,y+height-7,0x25FFFFFF);
            }
            if(!minimal()) Ui.rrect(G,cx-9,top-1,18,18,6,0x30000000|(Ui.lerp(ACC,ACC2,i/3F)&0xffffff));
            if (stack.isEmpty()) {
               Ui.rrect(G,cx-4,top+7,8,2,1,0x50FFFFFF);
               continue;
            }
            G.drawItem(stack,cx-8,top);
            if(Config.get("wearcrack")&&stack.isDamageable()){
               float damage=(float)stack.getDamage()/stack.getMaxDamage();
               for(int j=0;j<(int)(damage*15);j++){
                  int dx=cx-5+j%7+(int)Math.round(1.4*Math.sin(j*1.5)),dy=top+1+j;
                  G.fill(dx,dy,dx+2,dy+1,0xee160f24);
                  G.fill(dx+1,dy,dx+2,dy+1,damage>.75f?0xfffe7062:0xffdfbf98);
               }
            }
            boolean damageable = stack.isDamageable();
            int pct = damageable ? durability(stack) : 100;
            int col = pct <= 10 ? 0xFFFF617D : pct <= 30 ? 0xFFFFC46B : Ui.lerp(ACC,0xffa2ffde,.66F);
            if(!minimal() && pct<Config.setting("hud_warn","threshold")){
               int pulse=HudMenu.value("armor","motion")==3?160:155+(int)(75*Math.sin(System.nanoTime()*5e-9));
               Ui.ring(G,cx-10,top-2,20,20,6,pulse<<24|0xff6480);
            }
            String label = damageable ? pct + "%" : "∞";
            int mid = vertical ? x+43 : cx;
            int ty = vertical ? top+(bars ? 1 : 4) : top+18;
            float font = Math.min(.9F, 25F / Math.max(1,Ui.width(TR,label,true)));
            Ui.text(G,TR,label,mid-Math.round(Ui.width(TR,label,true)*font/2),ty,col,font,true,false);
            if (bars && damageable) {
               int barW = vertical ? 32 : (minimal()?26:22);
               int left = mid-barW/2;
               Ui.rrect(G,left,ty+10,barW,3,1,0x38FFFFFF);
               if(pct>0){
                  int filled=Math.max(1,Math.round(pct*barW*.01F));
                  rail(left,ty+10,filled,3,Ui.lerp(ACC,col,.55F),col);
               }
            }
         }
      } finally {
         end();
      }
      return min;
   }

   private static int durability(ItemStack stack) {
      int max = Math.max(1, stack.getMaxDamage());
      return Math.clamp(100L * (max - stack.getDamage()) / max, 0, 100);
   }

   private static String potionIcon(String key){
      String id=key.substring(key.lastIndexOf('.')+1);
      return switch(id){
         case "speed", "slowness", "haste", "mining_fatigue", "strength", "instant_health", "instant_damage", "jump_boost", "nausea", "regeneration", "resistance", "fire_resistance", "water_breathing", "invisibility", "blindness", "night_vision", "hunger", "weakness", "poison", "wither", "health_boost", "absorption", "saturation", "glowing", "levitation", "luck", "unluck", "slow_falling", "conduit_power", "dolphins_grace", "bad_omen", "hero_of_the_village", "darkness", "trial_omen", "raid_omen", "wind_charged", "weaving", "oozing", "infested" -> id;
         default -> "spark";
      };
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
                     !e.isInfinite() && secs < 10 ? "1" : "0", ((StatusEffect)e.getEffectType().value()).getTranslationKey()
                  }
               );
               cols.add(0xFF000000 | ((StatusEffect)e.getEffectType().value()).getColor());
            }
         }
      }

      if (edit && Config.get("hud_effects") && rows.isEmpty()) {
         rows.add(new String[]{"Speed II","1:30","0","effect.minecraft.speed"});
         rows.add(new String[]{"Strength","0:45","0","effect.minecraft.strength"});
         cols.add(0xFF76C9FF);cols.add(0xFFFF847A);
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
         float psc=Math.min(scaleOf("potions"), Math.min((SW-4F)/w,(SH-4F)/h));
         int pw = Math.round((float)w * psc);
         int ph = Math.round((float)h * psc);
         x = clamp(x, 0, SW - pw);
         y = clamp(y, 0, SH - ph);
         Box box=place("potions",x,y,pw,ph);x=box.x;y=box.y;
         begin(x, y, psc);
         Ui.GA = p;
         card(x, y, w, h, 10);
         if(modern)Modern.icon(G,"hud/potion",x+7,y+5,11,ACC,33);else Ui.symbol(G,33,x+7,y+5,11,ACC);
         Ui.text(G,TR,"Potions",x+22,y+6,-1,1F,true,false);
         if(!minimal()) Ui.rrect(G,x+w-23,y+4,17,12,5,0x42000000|(ACC&0xffffff));
         String count=minimal()?"":Integer.toString(potRows.size());
         Ui.draw(G,TR,count,x+w-8-Ui.w(TR,count),y+6,Ui.lerp(ACC,-1,.63F),false);
         Ui.fill(G,x+8,y+18,x+w-8,y+19,0x26ffffff);

         for (int i = 0; i < potRows.size(); i++) {
            String[] r = potRows.get(i);
            int ry = y + 22 + i * 15;
            Ui.tex(G,"minimal/"+potionIcon(r[3]),x+7,ry,11,11,64,ACC);
            Ui.draw(G, TR, r[0], x + 20, ry + 1, -1, false);
            Ui.draw(G, TR, r[1], x + w - 9 - Ui.w(TR, r[1]), ry + 1, r[2].equals("1") ? -30070 : ACC, false);
         }

         Ui.GA = 1.0F;
         end();
      }
   }

   private static void notice(DrawContext ctx, int sh) {
      if(Config.get("liquidnotice"))return;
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
         } else if(Config.setting("alerts","ping")==1 && pingSpike(mc)){
            a="Скачок пинга  "+spikeValue+" мс";
         } else if (Config.setting("alerts", "ping") == 1 && Info.ping(mc) > 250) {
            a = "High ping  " + Info.ping(mc) + " ms";
         }
      }

      if (edit && Config.get("alerts") && a==null) a="Alerts";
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
         widget("alert",x,y,w,19,()->{
         card(x, y, w, 19, 9);
         Ui.rrect(ctx, x + 8, y + 7, 5, 5, 2, Ui.lerp(-38037, -20304, pulse));
         Ui.draw(ctx, TR, lastAlert, x + 18, y + 6, -25958, false);
         });
         Ui.GA = 1.0F;
      }
   }

   private static void keystrokes(MinecraftClient mc, int sh) {
      float p=sm("keys").to(Config.get("hud_keys")?1F:0F,12F);
      if(p<=.01F)return;
      int kw=88,kh=90;
      float sc=Math.min(scaleOf("keys"),Math.min((SW-4F)/kw,(SH-4F)/kh));
      double[] pos=Config.HUD_POS.get("keys");
      int bx=clamp(pos!=null?(int)Math.round(pos[0]):8,0,Math.max(0,SW-Math.round(kw*sc)));
      int by=clamp(pos!=null?(int)Math.round(pos[1]):(Look.id()==2?(sh-Math.round(kh*sc))/2:sh-24-Math.round(kh*sc)),0,Math.max(0,sh-Math.round(kh*sc)));
      Box box=place("keys",bx,by,Math.round(kw*sc),Math.round(kh*sc));
      bx=box.x;by=box.y;
      begin(bx,by,sc);
      Ui.GA=p;
      key("W","W",bx+30,by,28,28,mc.options.forwardKey.isPressed());
      key("A","A",bx,by+30,28,28,mc.options.leftKey.isPressed());
      key("S","S",bx+30,by+30,28,28,mc.options.backKey.isPressed());
      key("D","D",bx+60,by+30,28,28,mc.options.rightKey.isPressed());
      if(Look.id()==2){
         key("LMB","LMB",bx,by+60,43,18,mc.options.attackKey.isPressed());
         key("RMB","RMB",bx+45,by+60,43,18,mc.options.useKey.isPressed());
         key("SPC","",bx,by+80,88,10,mc.options.jumpKey.isPressed());
      }else{
      key("SPC","",bx,by+60,88,10,mc.options.jumpKey.isPressed());
      key("LMB","LMB",bx,by+72,43,18,mc.options.attackKey.isPressed());
      key("RMB","RMB",bx+45,by+72,43,18,mc.options.useKey.isPressed());
      }
      Ui.GA=1F;
      end();
   }

   private static void key(String id,String label,int x,int y,int w,int h,boolean down){
      float p=sm("k_"+id).to(down?1F:0F,26F);
      int opacity=HudMenu.value("keys","alpha");
      int alpha=opacity>0?Math.min(255,opacity*64):224;
      int fill=Ui.lerp(0xff141414,Ui.lerp(0xff141414,ACC,.48F),p);
      if(Look.id()==2){
         Ui.rrect(G,x,y,w,h,7,Ui.lerp(0xce111115,0xf3e5ddff,p));
         int text=Ui.lerp(0xfffcfbff,0xff1b1723,p);
         if(label.isEmpty())Ui.rrect(G,x+7,y+4,w-14,2,1,text);
         else Ui.draw(G,TR,label,x+w/2-Ui.w(TR,label)/2,y+h/2-4,text,false);
         return;
      }
      Ui.rrect(G,x,y,w,h,3,(alpha<<24)|(fill&0xffffff));
      Ui.ring(G,x,y,w,h,3,Ui.lerp(0x22ffffff,0x99000000|(ACC&0xffffff),p));
      int tc=Ui.lerp(0xffeeeeee,0xffffffff,p);
      if(label.isEmpty()){
         for(int i=-1;i<=1;i++)Ui.rrect(G,x+w/2+i*6-2,y+h/2-1,4,2,1,tc);
      }else{
         Ui.draw(G,TR,label,x+w/2-Ui.w(TR,label)/2,y+h/2-4,tc,false);
      }
   }

   private static void arrayList(float startY,Box armor) {
      boolean master = Config.get("hud_arraylist");
      boolean grad = Config.setting("hud_arraylist", "gradient") == 1;
      boolean bg = Config.setting("hud_arraylist", "bg") == 1;
      double[] lf = Config.HUD_POS.get("al");
      int rightEdge = lf != null ? clamp((int)Math.round(lf[0]), 40, SW) : SW - 4;
      float y = lf != null ? (float)clamp((int)Math.round(lf[1]), 0, SH - 16) : startY;
      float topY = y;
      int minX = rightEdge;
      int i = 0;
      double time = (double)System.currentTimeMillis() / 1000.0;

      float scale=scaleOf("al");
      int bottom=SH-4;
      if (lf==null && armor!=null && armor.x()+armor.w()>rightEdge-115*scale && armor.y()>=topY-14)
         bottom=Math.min(bottom,armor.y()-4);
      begin(rightEdge,Math.round(topY),scale,"al");
      int more=0;
      for (String[] fx : modules) {
         float p = sm("al_" + fx[1]).to(master && Config.get(fx[1]) ? 1.0F : 0.0F, 12.0F);
         if (!(p <= 0.01F)) {
            if (topY+(y-topY+30)*scale>bottom) {
               more++;
               continue;
            }
            int tw = Ui.w(TR, fx[2]);
            int w = tw + 16;
            int px = rightEdge - w + Math.round((1.0F - p) * (float)(w + 6));
            int py = Math.round(y);
            minX = Math.min(minX, rightEdge - w);
            float u = grad ? (float)(0.5 + 0.5 * Math.sin(time * 1.3 + (double)i * 0.55)) : 0.0F;
            int col = Ui.lerp(ACC, ACC2, u);
            Ui.GA = p;
            if (bg) {
               card(px, py, w, 14, 6);
            }

            Ui.draw(G,TR,fx[2],px+7,py+3,Ui.lerp(col,-1,.46F),false);
            Ui.rrect(G, px + w - 4, py + 3, 2, 8, 1, col);
            Ui.GA = 1.0F;
            y += 16.0F * p;
            i++;
         }
      }

      if (more>0 && topY+(y-topY+14)*scale<=bottom) {
         String label="+"+more+" more";
         int w=Ui.w(TR,label)+16;
         if (bg) card(rightEdge-w,Math.round(y),w,14,6);
         Ui.draw(G,TR,label,rightEdge-w+8,Math.round(y)+3,0xFFD4DFF4,false);
         minX=Math.min(minX,rightEdge-w);
         y+=16;
      }
      end();
      if (minX<rightEdge) {
         int width=Math.round((rightEdge-minX)*scale);
         hits.add(new Box("al",rightEdge-width,Math.round(topY),width,Math.max(1,Math.round((y-topY-2)*scale))));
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
      if(Config.get("liquidnotice")&&!edit){
         var latest=TOASTS.isEmpty()?null:TOASTS.getLast();
         long at=latest==null?noticeAt:Math.max(noticeAt,latest.at());
         if(now-at>=2300)return;
         String line=latest==null||noticeAt>=latest.at()?noticeText:latest.name()+(latest.on()?"   ON":"   OFF");
         if(line.isBlank())return;
         if(TOASTS.size()>1)line+="   +"+(TOASTS.size()-1);
         line=Ui.trim(TR,line,Math.min(226,SW-58));
         int w=Ui.w(TR,line)+32,x=(SW-w)/2;
         float a=Math.clamp(Math.min((now-at)/140F,(2300-now+at)/240F),0F,1F);
         int v=33-Math.round((1-a)*15);
         float save=Ui.GA;Ui.GA*=a;
         LiquidUI.panel(G,x,v,w,23,11,0xe9101122);
         Ui.ring(G,x,v,w,23,11,0x50d3caff);
         Ui.rrect(G,x+8,v+9,5,5,2,ACC);
         Ui.draw(G,TR,line,x+19,v+8,-1,false);
         Ui.GA=save;return;
      }
      if (!Config.get("hud_notify")) return;
      List<Toast> visible=edit?List.of(new Toast("Notifications",true,now-500)):TOASTS;
      if (visible.isEmpty()) return;
      int measured=0;
      for (Toast t:visible) measured=Math.max(measured,Ui.w(TR,t.name())+Ui.w(TR,t.on()?"Enabled":"Disabled")+38);
      final int width=measured;
      int x=(SW-width)/2,top=Math.round(30+shift);
      widget("notifications",x,top,width,visible.size()*23-4,()->{
         int row=0;
         for (Toast t:visible) {
            long age=now-t.at();
            float in=Math.clamp(age/220F,0F,1F);
            float out=Math.clamp((2300-age)/400F,0F,1F);
            float p=(1-(1-in)*(1-in))*out;
            int py=top+row++*23-Math.round((1-p)*6);
            int ink=t.on()?0xFF7CEFD1:0xFFFF8A9C;
            String val=t.on()?"Enabled":"Disabled";
            Ui.GA=p;
            card(x,py,width,19,7);
            Ui.symbol(G,t.on()?14:15,x+5,py+4,11,ink);
            Ui.draw(G,TR,t.name(),x+19,py+6,-1,false);
            Ui.draw(G,TR,val,x+width-9-Ui.w(TR,val),py+6,ink,false);
            if (!edit) Ui.rrect(G,x+7,py+17,Math.round((width-14)*Math.clamp(1-age/2300F,0F,1F)),1,0,ink);
            Ui.GA=1;
         }
      });
   }

   @Environment(EnvType.CLIENT)
   private static record Box(String id, int x, int y, int w, int h) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Stack {
      private static int icon(String key) {
         return switch(key) {
            case "coords" -> 0;
            case "speed" -> 1;
            case "ping" -> 2;
            case "clock","session" -> 3;
            case "world" -> 4;
            case "memory" -> 5;
            case "dir" -> 6;
            case "biome" -> 7;
            case "light" -> 8;
            case "cps" -> 9;
            case "combat","dmg","dps","combo","pace","window","bestcombo","burst" -> 10;
            case "server" -> 21;
            default -> key.startsWith("it_")?11:12;
         };
      }
      float y;
      final boolean right;

      Stack(float y, boolean right) {
         this.y = y;
         this.right = right;
      }

      void pill(String id, boolean show, String label, String value) {
         if (edit && show) Hud.sm("p_"+id).snap(1);
         float p = Hud.sm("p_" + id).to(show ? 1.0F : 0.0F, 13.0F);
         if (show) {
            Hud.LAST.put(id, new String[]{label, value});
         }

         if (!(p <= 0.01F)) {
            String[] t = Hud.LAST.get(id);
            if (t != null) {
               float sc;
               int w = Ui.w(Hud.TR, t[0]) + (t[1].isEmpty() ? 0 : Hud.stable("p_" + id, t[1], Hud.template(id)) + 14) + (icons?30:17);
               w=Math.max(w,Ui.w(TR,t[0])+Ui.width(TR,t[1],true)+(icons?43:30));
               int ws;
               boolean tile=nova && !minimal() && !t[1].isEmpty() && !id.startsWith("cd_");
               if(tile)w=Math.max(67,Math.max(Math.round(.79F*Ui.w(TR,t[0])),Hud.stable("p_"+id,t[1],Hud.template(id)))+(icons?34:16));
               sc=Math.min(Hud.scaleOf(id),(SW-4F)/w);
               ws=Math.round(w*sc);
               int hs = Math.round((tile?26F:19F) * sc);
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
               Box box=place(id,px,py,ws,hs);px=box.x;py=box.y;
               Hud.begin(px, py, sc);
               Ui.GA = p;
               if(modern){
                  Hud.card(px,py,w,19,6);
                  int color=Ui.lerp(ACC,-1,.35F);
                  if(icons && !Modern.glyph(G,id,px+5,py+4,color))Ui.symbol(G,icon(id),px+5,py+4,10,color);
                  Ui.text(G,TR,t[0],px+(icons?19:7),py+6,-1,.9F,true,false);
                  if(!t[1].isEmpty()){
                     int width=Ui.width(TR,t[1],true)+8;
                     Ui.rrect(G,px+w-width-3,py+3,width,13,4,0x31000000|(ACC&0xffffff));
                     Ui.text(G,TR,t[1],px+w-width+1,py+6,color,.92F,true,false);
                  }
               }else if(tile && !minimal()){
                  Hud.card(px,py,w,26,9);
                  int start=px+(icons?26:8);
                  if(icons){
                     Ui.rrect(G,px+4,py+4,18,18,6,0x56000000|(ACC&0xffffff));
                     Ui.symbol(G,icon(id),px+7,py+7,12,Ui.lerp(ACC,-1,.64F));
                  }
                  Ui.text(G,TR,t[0],start,py+4,Ui.lerp(ACC,-1,.65F),.79F,false,false);
                  Ui.text(G,TR,t[1],start,py+14,-1,1F,true,false);
                  Ui.rrect(G,px+w-5,py+8,2,10,1,ACC2);
               }else{
               Hud.card(px, py, w, 19, 9);
               if (icons) {
                  if(!minimal()) Ui.rrect(G,px+3,py+2,15,15,6,0x38000000|(ACC&0xffffff));
                  if(!minimal()) Ui.ring(G,px+3,py+2,15,15,6,0x32ffffff);
                  if(id.startsWith("cd_") && value.endsWith("%")){
                     int pct=Integer.parseInt(value.substring(0,value.length()-1));
                     for(int j=0;j<32;j++){
                        double angle=j*Math.PI/16;
                        int dx=px+10+(int)Math.round(5*Math.sin(angle)),dy=py+9-(int)Math.round(5*Math.cos(angle));
                        Ui.rrect(G,dx,dy,2,2,1,j*100<pct*32?Ui.lerp(ACC,ACC2,j/32F):0x44ffffff);
                     }
                  }else Ui.symbol(G,icon(id),px+6,py+5,9,minimal()?ACC:Ui.lerp(ACC,-1,.4F));
               }
               Ui.draw(G,TR,t[0],px+(icons?21:8),py+6,Ui.lerp(ACC,-1,.62F),false);
               if (!t[1].isEmpty()) {
                  int badge=Hud.stable("p_"+id,t[1],Hud.template(id))+8;
                  int divider=px+w-badge-4;
                  Ui.fill(G,divider,py+5,divider+1,py+14,0x38ffffff);
                  Ui.text(Hud.G, Hud.TR, t[1], px + w - 8 - Ui.width(Hud.TR, t[1], true), py + 6, -1, 1.0F, true, false);
               }

               }
               Ui.GA = 1.0F;
               Hud.end();
               if (f == null) {
                  this.y += (tile?29F:22F) * p * sc;
               }
            }
         }
      }

   }

   @Environment(EnvType.CLIENT)
   private static record Toast(String name, boolean on, long at) {
   }
}
