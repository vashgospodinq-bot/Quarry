package quarry.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

final class BetaScreen extends Screen {
   private static final String[] TABS={"Welcome","Profiles","Monitor","Bug report","Changelog"};
   private static final String[] PRESETS={"Light","Combat","Cinema"};
   private static final String[] NOTES={"Fewer effects","Keys + trails","Sky + glass"};
   private static final int W=402,H=270;
   private final Screen parent;
   private final List<Hit> hits=new ArrayList<>();
   private record Hit(int x,int y,int w,int h,Action action) {
      boolean inside(double a,double b) {return a>=x && a<x+w && b>=y && b<y+h;}
   }
   @FunctionalInterface private interface Action { void run() throws IOException; }
   private List<String> profiles=List.of();
   private int page,offset;
   private String name="",description="",status="",confirm="";
   private boolean typing;
   private float fit=1;
   private int mx,my;

   BetaScreen(Screen parent,int tab) {
      this(parent);
      page=tab;
   }

   BetaScreen(Screen parent) {
      super(Text.literal("Quarry Beta"));
      this.parent=parent;
      if (BetaSystem.safe) status=BetaSystem.damaged ? "Invalid config. Safe Mode active." : "Safe Mode active. Basic HUD only.";
      try { profiles=BetaSystem.names(); }
      catch (IOException e) { status="Cannot access profile folder"; }
   }

   @Override public boolean shouldPause() {return false;}
   @Override public void renderBackground(DrawContext g,int x,int y,float d) {}
   @Override public void close() {
      if (BetaSystem.welcome) {
         BetaSystem.welcome=false;
         try { BetaSystem.dismiss(); } catch (IOException ignored) { /* Retry next launch. */ }
      }
      client.setScreen(parent);
   }
   private int local(int dim,int size,double point) {
      return (int)Math.floor((point-dim*.5)/fit+size*.5);
   }
   private void text(DrawContext g,String s,int x,int y,int limit,int color,boolean bold) {
      float sc=Math.min(1F,(float)limit/Math.max(1,Ui.width(textRenderer,s,bold)));
      Ui.text(g,textRenderer,s,x,y,color,sc,bold,false);
   }
   private void button(DrawContext g,int x,int y,int w,String label,boolean active,Action action) {
      Hit hit=new Hit(x,y,w,22,action);
      hits.add(hit);
      boolean over=hit.inside(mx,my);
      if (active) Ui.themeBand(g,x,y,w,22,7,Config.theme(),over?.72F:.53F);
      else LiquidUI.surface(g,x,y,w,22,7,over?0xFF36445F:0xFF242D42);
      Ui.ring(g,x,y,w,22,7,over?0xAAFFFFFF:0x29FFFFFF);
      int tw=Math.min(w-8,Ui.width(textRenderer,label,true));
      text(g,label,x+(w-tw)/2,y+7,w-8,-1,true);
   }
   private void input(DrawContext g,int x,int y,int w,String value,String hint) {
      LiquidUI.surface(g,x,y,w,22,7,0xFF101522);
      Ui.ring(g,x,y,w,22,7,typing?Config.uiAccent():0x44FFFFFF);
      String shown=value;
      while (!shown.isEmpty() && Ui.w(textRenderer,shown)>w-24) shown=shown.substring(1);
      if (typing && System.currentTimeMillis()/450%2==0) shown+="|";
      boolean empty=value.isEmpty() && !typing;
      text(g,empty?hint:shown,x+9,y+7,w-17,empty?0xFF95A2B8:-1,false);
      hits.add(new Hit(x,y,w,22,()->typing=true));
   }

   @Override public void render(DrawContext g,int mouseX,int mouseY,float delta) {
      hits.clear();
      fit=Math.min(1F,Math.min((width-8F)/W,(height-8F)/H));
      mx=local(width,W,mouseX);
      my=local(height,H,mouseY);
      g.fillGradient(0,0,width,height,0xD5101221,0xEF0B1020);
      var m=g.getMatrices();
      m.pushMatrix();
      m.translate(width*.5F,height*.5F);
      m.scale(fit,fit);
      m.translate(-W*.5F,-H*.5F);
      LiquidUI.panel(g,0,0,W,H,18,0xFB121827);
      Ui.ring(g,0,0,W,H,18,0x5969789C);
      Ui.tex(g,"quarry_mark",14,9,28,28,128,-1);
      Ui.text(g,textRenderer,"Quarry",49,17,-1,1.3F,true,false);
      Ui.themeBand(g,106,13,44,18,7,Config.theme(),.6F);
      text(g,"BETA",114,18,28,-1,true);
      button(g,263,11,124,BetaSystem.safe?"Safe Mode   ON":"Safe Mode   OFF",BetaSystem.safe,()->{
         BetaSystem.toggleSafe();
         status=BetaSystem.safe?"Basic HUD only. Preferences kept.":"Module preferences restored";
      });
      for (int i=0;i<TABS.length;i++) {
         int idx=i;
         button(g,15+i*75,46,72,TABS[i],page==i,()->{page=idx;status="";confirm="";});
      }
      LiquidUI.panel(g,15,77,372,148,12,0xFF192134);
      switch(page) {
         case 0 -> home(g);
         case 1 -> profiles(g);
         case 2 -> monitor(g);
         case 3 -> report(g);
         case 4 -> changes(g);
      }
      text(g,status.isEmpty()?"Quarry "+Config.VERSION+"    /    Fabric 1.21.11":status,18,243,260,0xFFB9CBE8,false);
      button(g,290,235,97,BetaSystem.welcome?"Start":"Back",true,this::close);
      m.popMatrix();
   }

   private void home(DrawContext g) {
      text(g,"Welcome to Quarry Beta",28,90,330,-1,true);
      text(g,"Right Shift opens Quarry in game. Click BETA to come back.",28,107,344,0xFFC1CCE3,false);
      for (int i=0;i<3;i++) {
         int x=28+117*i,idx=i;
         Ui.themeBand(g,x,128,110,5,2,new int[]{8,4,6}[i],1);
         button(g,x,139,110,PRESETS[i],false,()->{
            BetaSystem.preset(idx);
            status=PRESETS[idx]+" applied"+(BetaSystem.safe?"  /  Safe Mode still on":"");
         });
         text(g,NOTES[i],x+5,168,100,0xFFC1CCE3,false);
      }
      undo(g,28,191);
      text(g,"Presets keep your HUD layout and cosmetics.",114,198,259,0xFFB4BFD6,false);
   }
   private void undo(DrawContext g,int x,int y) {
      button(g,x,y,78,"Undo",false,()->{
         if (!BetaSystem.hasUndo()) { status="No previous configuration"; return; }
         BetaSystem.undo();
         status="Restored previous configuration";
      });
   }
   private void profiles(DrawContext g) {
      input(g,26,86,179,name,"Profile name");
      button(g,210,86,80,confirm.isEmpty()?"Save":"Replace?",true,()->{
         if (name.isBlank()) {status="Enter a profile name";return;}
         if (!name.equals(confirm) && profiles.stream().anyMatch(name::equalsIgnoreCase)) {
            confirm=name;status="Press Replace again to overwrite";return;
         }
         BetaSystem.saveProfile(name);
         confirm="";
         profiles=BetaSystem.names();
         offset=Math.max(0,profiles.indexOf(name)-2);
         status="Profile saved";
      });
      undo(g,297,86);
      if (profiles.isEmpty()) text(g,"Save a profile to keep your current settings and HUD.",30,144,338,0xFFBECAE2,false);
      for (int i=0;i<3 && offset+i<profiles.size();i++) {
         String n=profiles.get(offset+i);
         int y=114+i*26;
         button(g,26,y,260,Ui.trim(textRenderer,n,220),false,()->{name=n;confirm="";typing=true;});
         button(g,297,y,78,"Load",false,()->{
            BetaSystem.loadProfile(n);
            name=n;confirm="";status="Loaded "+n;
         });
      }
      text(g,profiles.size()+" profiles    /    Scroll to browse",27,201,218,0xFFBECAE2,false);
      button(g,297,195,36,"<",false,()->scroll(-3));
      button(g,339,195,36,">",false,()->scroll(3));
   }
   private void scroll(int amount) {offset=Math.clamp(offset+amount,0,Math.max(0,profiles.size()-3));}

   private void monitor(DrawContext g) {
      text(g,BetaMonitor.current+" FPS",28,90,82,-1,true);
      text(g,"AVG  "+BetaMonitor.average+"     MIN  "+BetaMonitor.minimum,122,90,148,0xFFBFD6F2,true);
      text(g,BetaMonitor.latency(),288,90,86,-1,false);
      LiquidUI.surface(g,28,109,346,68,8,0xFF101625);
      int peak=60;
      for (int value:BetaMonitor.fps) peak=Math.max(peak,value);
      for (int i=0;i<BetaMonitor.count;i++) {
         int index=(BetaMonitor.cursor-1-i+120)%120;
         int h=Math.round(56F*BetaMonitor.fps[index]/peak);
         int x=366-i*332/119;
         g.fill(x,171-h,x+2,171,Config.themeColor(Config.theme(),i*.04));
      }
      text(g,"FPS   /   last 60 seconds",29,187,156,0xFFBECAE2,false);
      text(g,"Heap   "+BetaMonitor.heap(),195,187,178,-1,false);
      LiquidUI.surface(g,28,205,346,5,2,0xFF39425A);
      Ui.themeBand(g,28,205,(int)(346*BetaMonitor.used/Math.max(1,BetaMonitor.maximum)),5,2,Config.theme(),1);
   }
   private void report(DrawContext g) {
      text(g,"Create a bug report",28,90,340,-1,true);
      input(g,28,109,346,description,"Describe what went wrong...");
      text(g,"Includes your text, versions, OS, Safe Mode, FPS, heap and ping.",28,144,345,0xFFBECAE2,false);
      text(g,"No automatic upload. Check your text before sharing.",28,160,344,0xFFBECAE2,false);
      button(g,28,188,157,"Copy report",true,()->{
         client.keyboard.setClipboard(BetaMonitor.report(description));
         status="Copied. Add steps and send to the developer.";
      });
   }
   private void changes(DrawContext g) {
      String[] lines={"HUD previews, favorites, outfits and vortex effects","Beta tools, presets, safe startup and recovery","Vertical armor, HUD editor, Spotify and custom colors",
         "New motion effects, logo and stable cosmetics preview","Weapon materials, sky, fog and unified armor panel",
         "Animated accessories, pets and cosmetic tints"};
      for (int i=0;i<lines.length;i++) {
         int y=89+i*22;
         LiquidUI.surface(g,28,y+2,5,5,2,Config.themeColor(Config.theme(),i*.75));
         text(g,"0"+(6-i),42,y,23,0xFFBDD3FF,true);
         text(g,lines[i],72,y,300,-1,false);
      }
   }

   @Override public boolean mouseClicked(Click click,boolean twice) {
      typing=false;
      if (click.button()!=0) return true;
      for (Hit hit:hits) if (hit.inside(local(width,W,click.x()),local(height,H,click.y()))) {
         try {
            hit.action.run();
            MenuAudio.play("tap");
         } catch (IOException | RuntimeException invalid) {
            status="Action failed. Check file access and profile format.";
         }
         break;
      }
      return true;
   }
   @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
      if (page==1 && dy!=0) scroll(dy<0?1:-1);
      return true;
   }
   @Override public boolean charTyped(CharInput input) {
      if (!typing) return false;
      int cp=input.codepoint();
      if (page==1 && name.length()<32 && cp<128 && (Character.isLetterOrDigit(cp)||cp=='-'||cp=='_')) {
         name+=(char)cp;confirm="";
      } else if (page==3 && description.length()<300 && !Character.isISOControl(cp)) {
         description+=Character.toString(cp);
      }
      return true;
   }
   @Override public boolean keyPressed(KeyInput key) {
      if (typing && key.key()==259) {
         if (page==1 && !name.isEmpty()) {name=name.substring(0,name.length()-1);confirm="";}
         if (page==3 && !description.isEmpty()) description=description.substring(0,description.offsetByCodePoints(description.length(),-1));
         return true;
      }
      return super.keyPressed(key);
   }
}
