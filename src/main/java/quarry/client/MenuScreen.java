package quarry.client;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.gui.Click;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public class MenuScreen extends Screen {
   private static final String[] HubLabel={"Assist","Configs","Friends"};
   private static final int[] HUB_ICONS={22,20,30};
   private static final String[] CATS = new String[]{"New", "Visuals", "Interface", "Helper", "Shaders"};
   private static final String[] CAT_NAMES = new String[]{"New", "Visuals", "Interface", "Helper", ShaderShelf.TITLE};
   private static final String[] CAT_ICONS = new String[]{"new", "visuals", "interface", "helper", "shaders"};
   private static final int W = 500;
   private static final int H = 396;
   private static final int SIDE_W = 136;
   private static final int CARD_W = 168;
   private static final int PANEL_TINT = 0xF30D0F1B;
   private static final int DROP_W = 108;
   private static final int DROP_ROW = 18;
   private String dropKey = null;
   private int dropX;
   private int dropY;
   private int dropScroll = 0;
   private long dropAt = 0L;
   private static int tab = MenuMemory.tab;
   private static int shelf=MenuMemory.shelf;
   private static boolean themes = MenuMemory.themes;
   private boolean cosmeticsTab = false;
   private int cosCat = MenuMemory.category;
   private boolean syncDialog,portrait=true;
   private boolean dragPreview = false;
   private int pvX;
   private int pvY;
   private int pvW;
   private int pvH;
   private int scroll = 0;
   private int maxScroll = 0;
   private int setScroll = 0;
   private int setMaxScroll = 0;
   private String query = MenuMemory.query;
   private boolean searching = false;
   private final int[] enabledCounts=new int[CATS.length];
   private boolean matches(String[] f,String[] terms){
      String haystack=(f[1]+" "+f[2]+" "+f[3]+" "+caption(f)+" "+ShaderShelf.keywords(f[1])+" "+FeatureFinder.searchAliases(f[1])).toLowerCase(java.util.Locale.ROOT).replace('ё','е');
      if(terms.length>0){
         StringBuilder more=new StringBuilder(haystack);
         for(var option:Config.SETTINGS.getOrDefault(f[1],List.of())){
            more.append(' ').append(option.key()).append(' ').append(option.label());
            if(option.choices()!=null)for(var choice:option.choices())more.append(' ').append(choice);
         }
         haystack=more.toString().toLowerCase(java.util.Locale.ROOT).replace('ё','е');
      }
      for(String word:terms)if(!haystack.contains(word.replace('ё','е'))&&!(Config.get("fuzzy")&&Deck.near(haystack,word)))return false;
      return true;
   }
   private String settingsFor = null;
   private int sx;
   private int sy;
   private int sw;
   private int sh;
   private float fit = 1.0F;
   private float lift;
   private boolean onlyActive=MenuMemory.active,stars=MenuMemory.stars,wardrobe;
   private int overwrite=-1;
   private int hoverX,hoverY;
   private long switchedAt;
   private String bindTarget,underCursor,notice="";
   private long changed;
   private void toast(String text){notice=text;changed=System.nanoTime();}
   private String hintId="";
   private long hintSince;
   private float desiredYaw=12,desiredPitch,zoomTarget=1.06F;
   private final Smooth tryOnZoom=new Smooth(1.06F);
   private final Smooth rotation=new Smooth(12),tilt=new Smooth(),faceFocus=new Smooth();
   private String tip = null;
   private MenuScreen.Row dragRow = null;
   private final long opened = System.currentTimeMillis();
   private boolean closing = false;
   private long closeStart = 0L;
   private final Smooth settingsAnim = new Smooth();
   private final Smooth scrollAnim = new Smooth();
   private final Smooth pageAnim = new Smooth();
   private final Smooth navAnim = new Smooth(-1.0F);
   private final Map<String, Smooth> smooths = new HashMap<>();
   private String page = "";
   private final List<MenuScreen.Hit> hits = new ArrayList<>();
   private final List<MenuScreen.Row> rows = new ArrayList<>();

   static MenuScreen wardrobe(String action){
      var m=new MenuScreen();m.cosmeticsTab=true;m.query="";
      m.wardrobe=action.equals("@outfits");m.syncDialog=action.equals("@sync");return m;
   }
   static MenuScreen edit(String id){MenuScreen m=new MenuScreen();home=false;themes=false;m.settingsFor=id;return m;}
   private final int originalLook=Look.menuId(),originalHud=Config.setting("hudscale","edition");
   public MenuScreen() {
      super(Text.literal("Quarry"));
      if(cosCat==0 || cosCat==3)desiredYaw=160;
      MenuAudio.play("open");
   }

   @Override public void removed(){
      Universe.emote=-1;
      MenuMemory.home=home;MenuMemory.tab=tab;MenuMemory.shelf=shelf;
      MenuMemory.themes=themes;
      MenuMemory.category=libraryMode?new int[]{1,4,5,3,8}[cosCat]:cosCat;
      MenuMemory.query=query;
      MenuMemory.active=onlyActive;
      MenuMemory.stars=stars;
      MenuMemory.save();
      super.removed();
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
   }

   public boolean isClosing() {
      return this.closing;
   }

   /** Мышь в координатах меню (меню уменьшается, если не помещается на экран). */
   private double localX(double mx) {
      return (mx - this.width / 2.0) / this.fit + this.width / 2.0;
   }

   private double localY(double my) {
      return (my - this.height / 2.0 - lift) / this.fit + this.height / 2.0;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      long now = System.currentTimeMillis();
      float rate=Config.get("menustyle")?Config.setting("menustyle","speed")/100F:1;
      float p;
      if (this.closing) {
         float c = Math.min(1.0F, (float)(now - this.closeStart)*rate / 190.0F);
         p = 1.0F - c * c;
      } else {
         float o = Math.min(1.0F, (float)(now - this.opened)*rate / 300.0F);
         p = 1.0F - (1.0F - o) * (1.0F - o) * (1.0F - o);
      }

      if (!this.closing && Look.menuId()<2 && !Config.get("liquidui") && !minimalStyle() && !minimalStyle()) {
         this.applyBlur(ctx);
      }

      if(Config.setting("menustyle","motion")==3)p=closing?0:1;
      Ui.GA = p;

      try {
         Ui.minimalMenu=false;
         Look.inMenu=true;
         boolean compare=Config.get("lookdiff")&&Beyond22.alt();
         if(compare)Look.compare=originalLook;
         this.renderMenu(ctx, mouseX, mouseY, delta, p);
         if(compare){
            Ui.rrect(ctx,6,6,154,20,8,0xf00b0c19);
            Ui.draw(ctx,textRenderer,"До  /  "+Look.NAMES[originalLook],14,12,-1,false);
         }
      } finally {
         Look.compare=-1;Look.inMenu=false;
         Ui.minimalMenu=false;
         Ui.GA = 1.0F;
      }
   }

   private float ease(String key, boolean on, float speed) {
      return this.smooths.computeIfAbsent(key, k -> new Smooth(on && k.startsWith("t_") ? 1.0F : 0.0F)).to(on ? 1.0F : 0.0F, speed);
   }

   static boolean minimalStyle(){return Look.menuId()>=2;}

   private boolean splitLayout(){return !cosmeticsTab && !home && settingsFor!=null && (!themes || !query.isEmpty());}

   private void renderMenu(DrawContext ctx, int mouseX, int mouseY, float delta, float prog) {
      this.hits.clear();
      this.rows.clear();
      if (this.settingsFor == null) {
         this.dropKey = null;
      }

      this.tip = null;underCursor=null;
      int acc = Look.accent(Config.uiAccent());
      if (cosmeticsTab) {
         this.fit = 1F;
         lift=0;
         this.cosmeticsPanel(ctx, mouseX, mouseY, acc | 0xFF000000);
         if (wardrobe) outfits(ctx);
         if (syncDialog) relayDialog(ctx);
         return;
      }
      if(Iris.on())Ui.gradV(ctx,0,0,width,height,0x93141230,0xa5080b19);
      else Ui.fill(ctx, 0, 0, this.width, this.height, minimalStyle()?0x42000000:0x60060A16);
      boolean xmas = Config.get("christmas");
      if (!minimalStyle() && xmas && Config.setting("christmas", "menu_snow") == 1) {
         Snow.render(ctx, this.width, this.height, Config.budget(Config.setting("christmas", "density")));
      }

      this.fit = Math.min(Config.setting("menustyle","scale")*.01F, Math.min((this.width - 8.0F) / (splitLayout()?700:W), (this.height - 8.0F) / H));
      int motion=Config.setting("menustyle","motion");
      this.fit *= 1-(1-prog)*(motion==2?.22F:motion==0?.04F:0);
      lift=(1-prog)*(motion==1?52:motion==0?9:0);
      int mx = (int)this.localX(mouseX);
      int my = (int)this.localY(mouseY);
      hoverX=mx; hoverY=my;
      float sc=this.fit;
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate((float)this.width / 2.0F, (float)this.height / 2.0F + lift);
      ctx.getMatrices().scale(sc, sc);
      ctx.getMatrices().translate((float)(-this.width) / 2.0F, (float)(-this.height) / 2.0F);
      int px = (this.width - (splitLayout()?700:W)) / 2;
      int py = (this.height - H) / 2;
      if(!minimalStyle() && Config.get("dynamicmenu") && motion!=3)Beyond.dust(ctx,width,height,mx,my);
      if(themes && !home && query.isEmpty())Petal.shell(ctx,px+SIDE_W+6,py+5,W-SIDE_W-7,H-10,21,acc,230);
      java.util.Arrays.fill(enabledCounts,0);
      for(String[] feature:Config.FEATURES)if(Config.get(feature[1])){
         for(int n=0;n<CATS.length;n++)if(CATS[n].equals(ShaderShelf.category(feature))){enabledCounts[n]++;break;}
      }
      if(!query.isEmpty())home=false;
      this.sidebar(ctx, px, py, acc);
      if (home && query.isEmpty()) dashboard(ctx,px+SIDE_W+12,py+12,acc);
      else if (themes && this.query.isEmpty()) {
         this.themeGrid(ctx, px + SIDE_W + 12, py + 14);
      } else {
         double u=Config.setting("menustyle","motion")==3?1:Math.clamp((System.nanoTime()-switchedAt)/180000000.,0.,1.);
         int slide=(int)Math.round(11*Math.pow(1-u,3));
         this.featureList(ctx, px + SIDE_W + 12, py + 12+slide, H - 24-slide, mx, my, delta, acc);
      }

      float sa = this.settingsAnim.to(this.settingsFor != null ? 1.0F : 0.0F, 16.0F);
      if (this.settingsFor != null) {
         float save = Ui.GA;
         Ui.GA = save * sa;
         this.drawSettings(ctx, px, py, acc);
         this.drawDrop(ctx, mx, my, acc);
         Ui.GA = save;
      }

      float age=(System.nanoTime()-changed)*1e-9F;
      if(bindTarget!=null || age<1.65F && !notice.isEmpty()){
         String info=bindTarget!=null?"Key for "+bindTarget+"    /    Del clear    Esc cancel":notice;
         float a=bindTarget!=null?1:Math.clamp(Math.min(age*9,(1.65F-age)*4),0F,1F);
         int w=Ui.w(textRenderer,info)+22,x=px+(W-w)/2,y=py+H-30+Math.round(8*(1-a));
         float previous=Ui.GA;Ui.GA*=a;
         Ui.panel(ctx,x,y,w,20,8,0xfa111526,Config.uiAccent());
         Ui.draw(ctx,textRenderer,info,x+11,y+6,-1,false);Ui.GA=previous;
      }else if (!stylesOpen && this.tip != null && this.settingsFor == null) {
         this.tip=Ui.trim(textRenderer,tip,W-25);
         int tw = Ui.w(this.textRenderer, this.tip) + 14;
         int tipX = Math.clamp(mx+10,px+5,px+W-tw-5);
         int tipY = my+36>py+H?my-25:my+13;
         miniature(ctx,Math.clamp(mx,px+60,px+W-60),tipY<py+56?tipY+45:tipY-28,acc);
         Ui.panel(ctx,tipX,tipY,tw,18,6,0xFF121929,0xFF53617D);
         Ui.draw(ctx, this.textRenderer, this.tip, tipX + 7, tipY + 5, -594716, false);
      }

      if(stylesOpen)drawStyles(ctx,mx,my);
      pointer(ctx,mx,my,acc);
      ctx.getMatrices().popMatrix();
      super.render(ctx, mouseX, mouseY, delta);
   }

   private final int[] trailX=new int[12],trailY=new int[12];
   private int trail;
   private long sampleTime;
   private void pointer(DrawContext g,int mx,int my,int color){
      if(!Config.get("cursorfx") || Config.setting("menustyle","motion")==3)return;
      long now=System.nanoTime();
      if(now-sampleTime>220_000_000L)trail=0;
      if(now-sampleTime>14_000_000L){
         trailX[trail%12]=mx;trailY[trail%12]=my;trail++;sampleTime=now;
      }
      for(int j=0;j<Math.min(12,trail);j++){
         int k=(trail-1-j)%12;
         if(trailX[k]==mx && trailY[k]==my)continue;
         int d=2+(12-j)/3;
         int prev=(k+1)%12;
         int px=j==0?mx:trailX[prev],py=j==0?my:trailY[prev];
         if(Math.hypot(px-trailX[k],py-trailY[k])<32)
            Ui.rrect(g,(px+trailX[k]-d)/2,(py+trailY[k]-d)/2,d,d,d/2,((12-j)*9<<24)|(color&0xffffff));
         LiquidUI.surface(g,trailX[k]-d/2,trailY[k]-d/2,d,d,d/2,((12-j)*14<<24)|(color&0xffffff));
      }
      double speed=trail>1?Math.hypot(mx-trailX[(trail-2)%12],my-trailY[(trail-2)%12]):0;
      int r=5+(int)Math.min(4,speed*.17);
      LiquidUI.surface(g,mx-r,my-r,r*2,r*2,r,0x46000000|(color&0xffffff));
      Ui.ring(g,mx-r,my-r,r*2,r*2,r,0x99000000|(color&0xffffff));
      Ui.rrect(g,mx-r/2,my-r/2,3,2,1,0xdfffffff);
   }
   private void miniature(DrawContext g,int x,int y,int acc){
      String key=settingsFor==null?underCursor:settingsFor;
      if("qmaterial".equals(key)){
         int col=new int[]{0xff80cbff,0xffb295ff,0xff38245e,0xffffa842}[Config.setting(key,"surface")];
         double t=(System.nanoTime()%62831853072L)*1e-11*Config.setting(key,"flow");
         for(int j=-20;j<=20;j++)for(int i=-52;i<=52;i++){
            double u=i/52.,v=j/20.,r=1-u*u-v*v;
            if(r<=0)continue;
            double a=u*6+v*2+t+Math.sin(4*v+t)*.024*Config.setting(key,"warp");
            float shine=(float)Math.pow(.5+.5*Math.cos(a),10)*Config.setting(key,"shine")*.01f;
            int c=Ui.lerp(0xff0b0a18,col,(float)(.52*Math.sqrt(r)+.22*Math.sin(a)+.0024*Config.setting(key,"emit")+.21));
            g.fill(x+i,y+j,x+i+1,y+j+1,Ui.lerp(c,0xffffffff,Math.min(1,shine+(float)Math.pow(1-r,6)*.6f)));
         }
         return;
      }
      if(key==null || !Config.get("menupreview"))return;
      if(key.equals("menustyle")){
         int r=Petal.radius();
         for(int i=0;i<2;i++){
            int left=x-57+i*59;
            LiquidUI.panel(g,left,y-18,55,37,r,Ui.lerp(0xff11131f,acc,i*.27F));
            Ui.ring(g,left,y-18,55,37,r,i==0?0x48ffffff:acc);
            Ui.rrect(g,left+6,y-10,20,20,10,i==0?0x2affffff:acc);
            Ui.rrect(g,left+30,y-4,17,3,1,0xd0ffffff);
            Ui.rrect(g,left+30,y+2,12,2,1,0x88ffffff);
         }
         return;
      }
      if(key.equals("yearcycle")||key.equals("impactcracks")||key.equals("voidslash")){
         LiquidUI.lens(g,x-57,y-24,114,48,10,0xee0a0d19);
         double t=System.nanoTime()*1e-9;
         for(int i=0;i<38;i++){
            double a=t+i*2.4;
            boolean winter=key.equals("yearcycle");
            double fall=winter?Config.setting(key,"snowfall")*.01:1;
            int xx=(int)(x+43*Math.sin(i*5.7)+8*Math.cos(a)*(winter?Config.setting(key,"wind")*.01:1)),yy=(int)(y-20+(i*7+t*(9+i%9)*fall)%40);
            if(!key.equals("yearcycle")){
               boolean slash=key.equals("voidslash");
               xx=slash?x+i*2-38:x+(int)((i%7)*6*Math.cos(i/7));
               yy=slash?y+13-(int)(i*.69+4*Math.sin(i*.09+t)):y+(int)((i%7)*3*Math.sin(i/7));
            }
            int d=winter?Math.max(1,Math.round((i%3==0?3:2)*Config.setting(key,"flakes")*.01F)):2;
            Ui.rrect(g,xx,yy,d,d,1,key.equals("yearcycle")?0xdde1efff:acc);
         }
         return;
      }
      boolean water=key.equals("rain") || key.equals("crystalsnow");
      boolean tag=key.equals("nametags");
      boolean kill=key.equals("killfx");
      if(!water && !tag && !kill && !key.equals("target_esp") && !key.equals("musicaura"))return;
      LiquidUI.lens(g,x-57,y-24,114,48,10,0xee0a0d19);
      double time=System.nanoTime()*1e-9;
      if(tag){
         if(client.player!=null)Nametags.sample(g,textRenderer,client.player,x,y+8);
         return;
      }
      int mode=Config.setting(key,"style");
      if(key.equals("target_esp")&&mode==42){
         BeyondFx.preview(g,x,y,time,acc);return;
      }
      if(water){
         boolean rain=key.equals("rain");
         double slope=rain?Math.clamp(Rain.windX+Rain.windZ*.6,-1.,1.):.22;
         if(rain)for(int i=0;i<3;i++){
            double age=(time*1.3+i*.37)%1;
            int r=2+(int)(age*10),cx=x-31+31*i;
            int color=(int)(180*(1-age))<<24|0x9adbff;
            Ui.ring(g,cx-r,y+14+i%2*3,2*r,4,2,color);
         }
         for(int i=0;i<20;i++){
            int dy=(int)((time*(key.equals("rain")?60:21)+i*81)%33);
            int u=x-40+(i*37)%80+(int)((dy-16)*slope*.6);
            if(rain)for(int j=0;j<6;j++){
               int xx=u+(int)Math.round(j*slope);
               g.fill(xx,y-20+dy+j,xx+1,y-19+dy+j,(65+j*35)<<24|0xbceaff);
            }else Ui.rrect(g,u,y-19+dy,3,3,1,0xffbceaff);
         }
      }else{
         if(key.equals("target_esp") && mode==ScanLayer.STYLE){
            float center=ScanLayer.position()*39;
            float radius=ScanLayer.radius()*39;
            int tint=Hitbox.espColor(Config.setting(key,"color"),0);
            for(int row=0;row<40;row++){
               float strength=ScanLayer.strength(Math.abs(row-center)/radius);
               int color=Ui.lerp(0xff525873,Ui.lerp(tint,0xffffffff,strength*.5F),strength);
               int half=row<10?5:row<25?10:5;
               g.fill(x-half,y-20+row,x+half,y-19+row,color);
               if(row>=25)g.fill(x-1,y-20+row,x+1,y-19+row,0xff101324);
            }
            return;
         }
         if(key.equals("target_esp") && mode==20){
            int count=Math.min(9,Config.setting(key,"cards"));
            for(int i=0;i<count;i++){
               double angle=i*Math.TAU/count+time*(.65+.034*i);
               int u=x+(int)(43*Math.cos(angle)),v=y+(int)(13*Math.sin(angle*2+i));
               boolean front=Math.cos(i+time*1.7)>0;
               Ui.rrect(g,u-6,v-8,12,16,2,front?0xfffcf6ec:0xff262040);
               Ui.ring(g,u-6,v-8,12,16,2,front?0xfff8dcbb:acc);
               String rank=front?String.valueOf("6KAJQ9".charAt(i%6)):"Q";
               Ui.draw(g,textRenderer,rank,u-Ui.w(textRenderer,rank)/2,v-4,front?(i%2==0?0xff241932:0xffcd2144):acc,false);
            }
            return;
         }
         int n=key.equals("target_esp") && mode==14?16:32;
         for(int i=0;i<n;i++){
            double a=i*Math.TAU/n+time*2;
            double r=kill?(.5+.5*Math.sin(time*3+i*.08)):1.;
            int u=x+(int)(35*Math.cos(a)*r),v=y+(int)(12*Math.sin(mode==12?a*2:a)*r);
            int ink=Ui.lerp(acc,-1,i/(float)n);
            if(mode==14 && !kill)Ui.ring(g,u-5,v-3,10,6,3,ink);
            else LiquidUI.surface(g,u-1,v-1,3,3,1,ink);
         }
         if(kill || key.equals("target_esp")){
            String label=Config.SETTINGS.get(key).get(0).choices()[mode];
            Ui.text(g,textRenderer,label,x-Math.round(Ui.w(textRenderer,label)*.4F),y-3,-1,.8F,false,false);
         }
      }
   }
   private static boolean home=MenuMemory.home;
   private final Smooth orbitX=new Smooth(),orbitY=new Smooth();
   private static final String[] scenes={"Cosmos","Kinetic","Phantom"};
   private static final String[] descriptions={"Небо и орбиты","Рывки и прыжки","Магия боя"};
   private static final int[] sceneInk={0xffa48cff,0xff55e7cf,0xffff779f};
   private static final int[][] bundles={{3,5,8,20,24},{10,36,48,56,60},{22,38,32,39,47}};
   private static Map<String,Boolean> backup;
   private static int chosen=-1;
   private void scene(int index){
      if(index<0&&backup==null)return;
      if(backup==null){
         backup=new HashMap<>();
         for(int[] group:bundles)for(int i:group){
            String id="nova"+(100+i);
            backup.put(id,Config.saved(id));
         }
      }
      Map<String,Boolean> values=new HashMap<>(backup);
      if(index>=0){
         values.replaceAll((id,value)->false);
         for(int i:bundles[index])values.put("nova"+(100+i),true);
      }
      Config.scene(values);chosen=index;
      if(index<0)backup=null;
      toast(index<0?"Эффекты восстановлены":scenes[index]+"   ·   5 эффектов");
   }
   private boolean stylesOpen;
   private long stylesSince;
   private int stylesX,stylesY,styleFirst;
   private static final int VISIBLE=12;
   private static final int STYLE_COL=134,STYLE_ROW=19;
   private void drawStyles(DrawContext g,int mx,int my){
      int x=stylesX,y=stylesY;
      float t=Config.setting("menustyle","motion")==3?1:Math.clamp((System.nanoTime()-stylesSince)/170000000f,0f,1f);
      float saved=Ui.GA;
      Ui.GA*=t;
      g.getMatrices().pushMatrix();
      g.getMatrices().translate(0,-9*(1-t)*(1-t));
      int h=72+STYLE_ROW*VISIBLE;
      int demoId=Look.compare>=0?originalHud:Config.setting("hudscale","edition");
      int hoveredRow=(my-y-25)/STYLE_ROW;
      if(mx>=x+6&&mx<x+135&&my>=y+25&&hoveredRow<VISIBLE&&styleFirst+hoveredRow<Look.NAMES.length)
         demoId=styleFirst+hoveredRow;
      Ui.rrect(g,x-3,y-1,282,h+7,15,0x62000000);
      Ui.rrect(g,x,y,276,h,12,0xff10111d);
      Ui.ring(g,x,y,276,h,12,0x586f739a);
      Ui.fill(g,x+137,y+12,x+138,y+h-50,0x24ffffff);
      for(int col=0;col<2;col++){
         int left=x+6+col*STYLE_COL;
         String[] names=col==0?Look.NAMES:Look.MENU;
         int selected=col==0?Config.setting("hudscale","edition"):Config.setting("menustyle","skin");
         if(Look.compare>=0)selected=col==0?originalHud:originalLook+1;
         Ui.draw(g,textRenderer,(col==0?"HUD":"Меню")+"   "+(styleFirst+1)+"–"+Math.min(names.length,styleFirst+VISIBLE)+" / "+names.length,left+8,y+9,0xffd9dafa,false);
         for(int n=styleFirst;n<Math.min(names.length,styleFirst+VISIBLE);n++){
            int i=col==0?n:n==0?Config.setting("hudscale","edition"):n-1;
            int top=y+25+(n-styleFirst)*STYLE_ROW;
            boolean on=selected==n,hot=mx>=left&&mx<left+129&&my>=top&&my<top+STYLE_ROW;
            int tint=Look.tone(i,.4);
            if(on||hot)Ui.rrect(g,left,top,129,18,6,on?Ui.lerp(0xff171929,tint,.24f):0xff272839);
            if(i>=14)LiveHud.paint(g,i,left+4,top+3,21,12,4,255,.84F);
            else Ui.rrect(g,left+7,top+5,15,8,4,Look.A[i]);
            if(i<14)Ui.rrect(g,left+13,top+5,9,8,4,Look.B[i]);
            Ui.draw(g,textRenderer,names[n],left+28,top+5,on?-1:0xffc5c6dc,false);
            if(on){
               Ui.ring(g,left,top,129,18,6,0x66000000|(tint&0xffffff));
               Ui.rrect(g,left+115,top+6,6,6,3,tint);
            }
         }
      }
      int foot=y+h-39;
      int colA=Look.A[demoId],colB=Look.B[demoId];
      Ui.fill(g,x+9,foot-6,x+267,foot-5,0x24ffffff);
      if(demoId>=14)LiveHud.paint(g,demoId,x+8,foot,152,30,8,248,.8f);
      else {
         Ui.rrect(g,x+8,foot,152,30,8,Ui.lerp(0xff101118,colA,.15f));
         Ui.ring(g,x+8,foot,152,30,8,0x76000000|(colB&0xffffff));
      }
      Ui.draw(g,textRenderer,"Quarry",x+17,foot+10,-1,false);
      Ui.draw(g,textRenderer,client.getCurrentFps()+" fps",x+76,foot+10,colA,false);
      Ui.draw(g,textRenderer,Look.NAMES[demoId],x+168,foot+3,colB,false);
      Ui.text(g,textRenderer,"Колесо • листать",x+168,foot+18,0xffb1b6cf,.76f,false,false);
      g.getMatrices().popMatrix();
      Ui.rrect(g,x+272,y+25+styleFirst*STYLE_ROW*VISIBLE/Look.MENU.length,2,VISIBLE*STYLE_ROW*VISIBLE/Look.MENU.length,1,0xb8c1acff);
      Ui.GA=saved;
   }
   private void chooseStyle(double mx,double my,int button){
      stylesOpen=false;
      if(button!=0||my<stylesY+25||mx<stylesX+6)return;
      int offset=(int)(mx-stylesX-6),col=offset/STYLE_COL,n=(int)(my-stylesY-25)/STYLE_ROW;
      if(col>1||offset%STYLE_COL>=129||n>=VISIBLE)return;
      n+=styleFirst;
      String[] names=col==0?Look.NAMES:Look.MENU;
      if(n>=names.length)return;
      Config.setSetting(col==0?"hudscale":"menustyle",col==0?"edition":"skin",n);
      toast((col==0?"HUD  /  ":"Меню  /  ")+names[n]);
   }
   private void homeButton(DrawContext g,int x,int y,int w,String label,boolean active,Runnable action){
      boolean over=hoverX>=x&&hoverX<x+w&&hoverY>=y&&hoverY<y+21;
      if(active)Ui.rrect(g,x,y,w,21,7,Ui.lerp(0xff7042cf,Config.accent(),.29F));
      else Ui.rrect(g,x,y,w,21,7,over?0x47ffffff:0x1bffffff);
      Ui.ring(g,x,y,w,21,7,over?0x80ffffff:0x20ffffff);
      float f=Math.min(.93F,(w-6F)/Math.max(1,Ui.w(textRenderer,label)));
      Ui.text(g,textRenderer,label,x+(w-Math.round(f*Ui.w(textRenderer,label)))/2,y+7,-1,f,false,false);
      hits.add(new Hit(x,y,w,21,action,null));
   }
   private void planet(DrawContext g,int x,int y,double t,int ink){
      boolean moving=Config.setting("menustyle","motion")!=3;
      int cx=x+247+(moving?Math.round(orbitX.to(Math.clamp((hoverX-x-180)*.045F,-7,7),6)):0);
      int cy=y+53+(moving?Math.round(orbitY.to(Math.clamp((hoverY-y-60)*.04F,-4,4),6)):0);
      OrbitScene.stars(g,x+7,y+4,326,98,t,80);
      OrbitScene.draw(g,cx,cy,170,t);
      hits.add(new Hit(x+170,y+4,166,100,OrbitScene::cycle,null));
   }
   private void dashboard(DrawContext g,int x,int y,int acc){
      maxScroll=0;page="";
      double t=Config.setting("menustyle","motion")==3?0:System.nanoTime()*1e-9;
      int active=0;
      for(int n:enabledCounts)active+=n;
      int ink=chosen<0?acc:sceneInk[chosen];
      Ui.rrect(g,x,y,342,108,15,0xf3090a1c);
      Ui.ring(g,x,y,342,108,15,0x67000000|(ink&0xffffff));
      planet(g,x,y,t,ink);
      Ui.text(g,textRenderer,"QUARRY    /    BEYOND   RC 1",x+14,y+13,Ui.lerp(ink,-1,.56F),.84F,true,false);
      Ui.text(g,textRenderer,OrbitScene.name(),x+13,y+27,-1,2.55F,true,false);
      Ui.draw(g,textRenderer,client.getCurrentFps()+" FPS   ·   "+active+" включено",x+14,y+57,0xffcdd0e6,false);
      homeButton(g,x+13,y+74,79,"Модули",true,()->{home=false;tab=1;onlyActive=false;stars=false;});
      homeButton(g,x+98,y+74,70,"Избранное",false,()->{home=false;stars=true;onlyActive=false;});
      int hy=y+116;
      LiquidUI.panel(g,x,hy,342,111,13,0xee101427);
      Ui.text(g,textRenderer,"Custom Hotbar",x+12,hy+12,-1,1.12F,true,false);
      boolean on=PrismBar.enabled();
      homeButton(g,x+207,hy+6,73,"Настроить",false,()->{settingsFor="hotbarplus";setScroll=0;dropKey=null;});
      homeButton(g,x+285,hy+6,46,on?"Вкл":"Выкл",on,()->Config.toggle("hotbarplus"));
      int selected=Config.setting("hotbarplus","style"),preview=selected;
      for(int i=0;i<5;i++){
         int ix=x+10+65*i,k=i;
         if(hoverX>=ix&&hoverX<ix+62&&hoverY>=hy+80&&hoverY<hy+101)preview=i;
         homeButton(g,ix,hy+80,62,PrismBar.STYLES[i],i==selected&&on,()->{
            Config.setSettingQuiet("hotbarplus","style",k);
            if(!Config.saved("hotbarplus"))Config.toggle("hotbarplus");else Config.save();
         });
      }
      Ui.rrect(g,x+10,hy+32,322,41,9,0x97060915);
      int slot=client.player==null?0:client.player.getInventory().getSelectedSlot();
      if(hoverX>=x+81&&hoverX<x+261&&hoverY>=hy+40&&hoverY<hy+64)slot=(hoverX-x-81)/20;
      PrismBar.paint(g,x+80,hy+41,preview,slot,slot);
      if(client.player!=null)for(int i=0;i<9;i++){
         var item=client.player.getInventory().getStack(i);
         if(!item.isEmpty()){
            g.drawItem(item,x+83+20*i,hy+44);
            g.drawStackOverlay(textRenderer,item,x+83+20*i,hy+44);
         }
      }
      int by=y+239;
      Ui.text(g,textRenderer,"Наборы эффектов",x+2,by+5,-1,1.1F,true,false);
      if(backup!=null)homeButton(g,x+252,by-2,88,"Отменить",false,()->scene(-1));
      for(int i=0;i<3;i++){
         int j=i,bx=x+i*116,top=by+25;
         boolean hot=hoverX>=bx&&hoverX<bx+110&&hoverY>=top&&hoverY<top+74;
         int color=sceneInk[i];
         int dy=top-Math.round(3*ease("scene"+i,hot,15));
         LiquidUI.panel(g,bx,dy,110,74,10,Ui.lerp(0xf20d1120,color,chosen==i?.46F:.16F));
         Ui.ring(g,bx,dy,110,74,10,chosen==i?color:hot?0x80ffffff:0x30ffffff);
         for(int p=0;p<43;p++){
            double f=p/42.,k=f*Math.PI*2;
            int u=bx+9+(int)(88*f),v=dy+20;
            if(i==0){u=bx+54+(int)(36*Math.cos(k));v+=(int)(9*Math.sin(k)-.12*(u-bx-54));}
            if(i==1)v+=(int)(8*Math.sin(k*2+t*3));
            if(i==2){u=bx+54+(int)(29*Math.cos(k)*Math.sin(k*3+t));v+=(int)(14*Math.sin(k)*Math.sin(k*3+t));}
            Ui.fill(g,u,v,u+2,v+2,Ui.lerp(color,-1,(float)(.5+.5*Math.sin(t*3+k))));
         }
         Ui.text(g,textRenderer,scenes[i],bx+9,dy+40,-1,1.07F,true,false);
         Ui.text(g,textRenderer,descriptions[i],bx+9,dy+56,Ui.lerp(color,-1,.6F),.87F,false,false);
         hits.add(new Hit(bx,top,110,74,()->scene(j),null));
      }
      Ui.text(g,textRenderer,"Набор меняет 15 эффектов Nova. Остальные сохраняются.",x+3,y+352,0xffbfc6dd,.85F,false,false);
   }

   private void sidebar(DrawContext ctx, int px, int py, int acc) {
      int x = px + 7;
      int w = SIDE_W - 6;
      int panelAlpha=Config.get("menustyle")?65+Config.setting("menustyle","opacity")*17/10:224;
      Petal.shell(ctx,x,py+4,w,42,21,acc,235);
      Petal.shell(ctx,x,py+50,w,208,18,acc,panelAlpha);
      Petal.shell(ctx,x,py+263,w,127,18,acc,panelAlpha);
      Ui.tex(ctx,"quarry_mark",x+11,py+9,32,32,128,-1);
      Ui.text(ctx,textRenderer,"Quarry",x+49,py+15,-1,1.38F,true,false);
      String ver=BetaSystem.safe?"SAFE":"1.16 RC11";
      Ui.text(ctx,textRenderer,ver,x+49,py+32,Ui.lerp(acc,-1,.65F),.79F,true,false);
      hits.add(new Hit(x+7,py+10,w-14,39,()->{if(hoverX<x+45&&home){client.setScreen(new Origins(this));return;}home=true;themes=stars=onlyActive=false;query="";settingsFor=null;},()->client.setScreen(new BetaScreen(this))));
      Ui.symbol(ctx,17,x+w-21,py+22,10,home?acc:0xffa2abc4);
      LiquidUI.surface(ctx,x+8,py+53,w-16,23,11,0xC40A0B13);
      Ui.ring(ctx,x+8,py+53,w-16,23,11,searching?acc:0x28FFFFFF);
      Ui.symbol(ctx,13,x+15,py+59,11,0xFFC0CADE);
      if (!query.isEmpty()) {
         Ui.symbol(ctx,15,x+w-24,py+59,10,-1);
         hits.add(new Hit(x+w-29,py+53,21,23,()->{query="";scroll=0;},null));
      } else if (!searching) Ui.text(ctx,textRenderer,"Ctrl F",x+w-37,py+61,0x99D1D9ED,.75F,false,false);
      boolean caret = this.searching && System.currentTimeMillis() / 500L % 2L == 0L;
      String shown = this.query.isEmpty() && !this.searching ? "Search" : this.query + (caret ? "|" : "");
      Ui.draw(ctx, this.textRenderer, Ui.trim(this.textRenderer, shown, w - 60), x + 30, py + 61, this.query.isEmpty() ? 0x90FFFFFF : -1, false);
      this.hits.add(new MenuScreen.Hit(x + 8, py + 52, w - 16, 22, () -> {searching=true;settingsFor=null;}, null));
      int y = py + 82;
      int selected = home || stars || !this.query.isEmpty() ? -1 : (cosmeticsTab ? CATS.length + 1 : (themes ? CATS.length : tab));
      if (selected >= 0) {
         float target = py + 82 + selected * 24 + (selected >= CATS.length ? 5 : 0);
         if (this.navAnim.v < 0.0F) {
            this.navAnim.snap(target);
         }

         int navY=Math.round(navAnim.to(target,18F));
         Ui.themeBand(ctx,x+7,navY,w-14,24,12,Config.theme(),.34F);
         Ui.ring(ctx,x+7,navY,w-14,24,12,0x58000000|(acc&0xffffff));
      }

      for (int i = 0; i < CATS.length; i++) {
         this.navItem(ctx, x + 7, y, w - 14, CAT_NAMES[i], CAT_ICONS[i], !home && !themes && !cosmeticsTab && !stars && this.query.isEmpty() && tab == i, acc);
         String number=Integer.toString(enabledCounts[i]);
         int activeInk=selected==i?-1:0xffa7acc4;
         if(!minimalStyle()) LiquidUI.surface(ctx,x+w-33,y+5,21,14,7,selected==i?0x24ffffff:0x0effffff);
         Ui.text(ctx,textRenderer,number,x+w-22-Math.round(.4F*Ui.w(textRenderer,number)),y+9,activeInk,.8F,false,false);
         int idx = i;
         this.hits.add(new MenuScreen.Hit(x + 7, y, w - 14, 24, () -> {
            stars=false;
            if(tab!=idx||home||themes)switchedAt=System.nanoTime();
            home=false;tab = idx;
            themes = false;
            cosmeticsTab = false;
            this.query = "";

            this.settingsFor = null;
         }, null));
         y += 24;
      }

      Ui.fill(ctx,x+14,y+1,x+w-14,y+2,0x16FFFFFF);
      y += 5;
      this.navItem(ctx, x + 7, y, w - 14, "Themes", "themes", themes && this.query.isEmpty(), acc);
      this.hits.add(new MenuScreen.Hit(x + 7, y, w - 14, 24, () -> {
         stars=false;
         home=false;themes = true;
         cosmeticsTab = false;
         this.query = "";
         this.settingsFor = null;
      }, null));
      y += 24;
      this.navItem(ctx, x + 7, y, w - 14, "Cosmetics", "cosmetics", cosmeticsTab && this.query.isEmpty(), acc);
      this.hits.add(new MenuScreen.Hit(x + 7, y, w - 14, 24, () -> {
         cosmeticsTab = true;
         this.hits.clear();
         this.searching = false;
         this.query = "";
         this.settingsFor = null;
      }, null));
      boolean dock=Config.get("glassdock");
      if(dock){
         LiquidUI.lens(ctx,x+5,py+264,w-10,89,12,0xd60b0e1d);
         for(int i=0;i<6;i++){
            int id=i,dx=x+10+i%3*37,dy=py+268+i/3*41;
            boolean hot=hoverX>=dx && hoverX<dx+36 && hoverY>=dy && hoverY<dy+39;
            float hover=ease("dock"+i,hot,17);
            int top=dy-Math.round(hover*2);
            LiquidUI.surface(ctx,dx,top,35,37,14,Math.round(31+65*hover)<<24|(acc&0xffffff));
            Ui.symbol(ctx,i<3?HUB_ICONS[i]:i==3?28:i==4?20:30,dx+10,top+4,15,Ui.lerp(acc,-1,.63F));
            String label=i<3?HubLabel[i]:i==3?"Chat":i==4?"Gallery":"Profile";
            float f=Math.min(.76F,32F/Math.max(1,Ui.w(textRenderer,label)));
            Ui.text(ctx,textRenderer,label,dx+17-Math.round(Ui.w(textRenderer,label)*f/2),top+24,-1,f,false,false);
            hits.add(new Hit(dx,dy,36,39,()->client.setScreen(new Hub(this,id)),null));
         }
      }
      for(int j=0;!dock && j<3;j++){
         int index=j,bx=x+7,by=py+266+j*29;
         int secondaryTab=j==0?5:j==1?4:3;
         String shortcut=j==0?"Profile":j==1?"Gallery":"Chat";
         boolean inRow=hoverY>=by && hoverY<by+25;
         float a=ease("hub"+j,inRow && hoverX>=bx && hoverX<bx+69,16);
         float b=ease("link"+j,inRow && hoverX>=bx+72 && hoverX<bx+116,16);
         LiquidUI.surface(ctx,bx,by,69,25,12,Ui.lerp(0x88192339,0xda374057,a));
         LiquidUI.surface(ctx,bx+72,by,44,25,12,Ui.lerp(0x63192339,0xda374057,b));
         Ui.symbol(ctx,HUB_ICONS[j],bx+5,by+6,13,Ui.lerp(acc,-1,.32F+.5F*a));
         Ui.text(ctx,textRenderer,HubLabel[j],bx+21,by+8,-1,Math.min(.95F,45F/Ui.width(textRenderer,HubLabel[j],true)),true,false);
         float scale=Math.min(.88F,39F/Ui.width(textRenderer,shortcut,false));
         Ui.text(ctx,textRenderer,shortcut,bx+94-Math.round(Ui.width(textRenderer,shortcut,false)*scale/2),by+9,0xffc7bfe6,scale,false,false);
         hits.add(new Hit(bx,by,69,25,()->client.setScreen(new Hub(this,index)),null));
         hits.add(new Hit(bx+72,by,44,25,()->client.setScreen(new Hub(this,secondaryTab)),null));
      }
      for (int i=0; i<2; i++) {
         int bx=x+7+i*60, by=py+H-36;
         boolean editor=i==0;
         String label=editor ? "HUD Editor" : "Preview";
         boolean hot=hoverX>=bx && hoverX<bx+56 && hoverY>=by && hoverY<by+22;
         LiquidUI.surface(ctx,bx,by,56,22,11,hot?0xFF384563:0xFF101728);
         if(editor)Ui.themeBand(ctx,bx,by,56,22,11,Config.theme(),hot?.86F:.56F);
         Ui.ring(ctx,bx,by,56,22,11,0x35FFFFFF);
         float size=Math.min(.9F,48F/Ui.width(textRenderer,label,true));
         Ui.text(ctx,textRenderer,label,bx+28-Math.round(Ui.width(textRenderer,label,true)*size/2),by+7,-1,size,true,false);
         hits.add(new Hit(bx,by,56,22,()->client.setScreen(Config.get(editor?"hudbuilder":"visualstudio")?new LabScreen(this,editor?"buildhud":"studio"):new StudioScreen(this,editor)),null));
      }
   }

   private void navItem(DrawContext ctx, int x, int y, int w, String name, String icon, boolean selected, int acc) {
      boolean hover=hoverX>=x && hoverX<x+w && hoverY>=y && hoverY<y+24;
      float f=ease("nav_"+icon,hover && !selected,18);
      if (f>.01F) LiquidUI.surface(ctx,x,y,w,24,12,0xFFFFFF | (int)(24*f)<<24);
      int ink=selected || hover ? -1 : 0xFFBDC8DE;
      if(icon.equals("shaders")){
         for(int i=0;i<3;i++){
            int col=Ui.lerp(acc,-1,.25F+i*.31F);
            int xx=x+8+i*4;
            Ui.rrect(ctx,xx,y+6+i,3,12-i*2,1,col);
            Ui.fill(ctx,xx,y+8+i,xx+3,y+9+i,-1);
         }
      }else Ui.tex(ctx,"cat_"+icon,x+9+f,y+6,12,12,64,ink);
      Ui.text(ctx,textRenderer,name,x+28+Math.round(f),y+8,ink,1F,selected,false);
   }

   private static final String[] COS_TABS = {"Capes", "Hats", "Masks", "Wings", "Pets", "Wear", "Models", "Hands", "Blades"};
   private static final String[] COS_CAPES = Yule.CAPES;
   private static final String[] COS_HATS = Solstice.HATS;
   private static final String[] COS_FACES = Solstice.MASKS;
   private static final String[] COS_WINGS = Solstice.WINGS;
   private static final String[] COS_PETS = Solstice.PETS;

   private static final String[] CLOTHES=Yule.CLOTHES;

   private void relayDialog(DrawContext g){
      hits.clear();
      int x=width/2-143,y=height/2-71;
      Ui.fill(g,0,0,width,height,0xbd070b14);
      Ui.panel(g,x,y,286,142,14,0xff131a2e,0xff536386);
      Ui.text(g,textRenderer,"Outfit Sync",x+15,y+14,-1,1.2F,true,false);
      String[] lines={"В сети образ и эмоции передаются через","публичный канал ntfy.sh без открытого ника.","Идентификатор меняется ежедневно.","Подлинность образа не гарантируется."};
      for(int i=0;i<lines.length;i++){
         float size=Math.min(1F,255F/Ui.w(textRenderer,lines[i]));
         Ui.text(g,textRenderer,lines[i],x+15,y+37+i*15,0xffdae3fe,size,false,false);
      }
      Ui.themeBand(g,x+81,y+106,124,23,7,Config.theme(),.8F);
      centered(g,"OK",x+143,y+113,-1);
      hits.add(new Hit(x+81,y+106,124,23,()->syncDialog=false,null));
   }

   private void leaveCosmetics() {
      syncDialog=false;
      cosmeticsTab = false;
      wardrobe=false;
      this.dragPreview = false;
      this.hits.clear();
   }

   private void centered(DrawContext ctx, String label, int cx, int y, int color) {
      Ui.draw(ctx, this.textRenderer, label, cx - Ui.w(this.textRenderer, label) / 2, y, color, false);
   }

   private void outfits(DrawContext ctx) {
      hits.clear();
      int x=width/2-131,y=height/2-83;
      Ui.fill(ctx,0,0,width,height,0xB3080B15);
      Ui.panel(ctx,x,y,262,166,14,0xFF161E31,0xFF495A7E);
      Ui.text(ctx,textRenderer,"Outfits",x+14,y+14,-1,1.12F,true,false);
      Ui.symbol(ctx,15,x+233,y+11,14,-1);
      hits.add(new Hit(x+226,y+5,30,26,()->wardrobe=false,null));
      for (int i=0;i<3;i++) {
         int slot=i,by=y+37+i*30;
         boolean exists=Config.hasOutfit(i);
         Ui.draw(ctx,textRenderer,"Set "+(i+1),x+16,by+7,exists?-1:0xFF93A4BA,false);
         LiquidUI.surface(ctx,x+91,by,71,22,7,0xFF29364F);
         centered(ctx,overwrite==slot?"Replace?":"Save",x+126,by+7,-1);
         hits.add(new Hit(x+91,by,71,22,()->{
            if (Config.hasOutfit(slot) && overwrite!=slot) {overwrite=slot;return;}
            Config.outfit(slot,true);overwrite=-1;
         },null));
         Ui.themeBand(ctx,x+170,by,77,22,7,Config.theme(),exists?.65F:.08F);
         centered(ctx,exists?"Wear":"Empty",x+208,by+7,exists?-1:0xFF97A5B7);
         if (exists) hits.add(new Hit(x+170,by,77,22,()->{Config.outfit(slot,false);wardrobe=false;},null));
      }
      int back=Config.setting("cosmetics","sword");
      LiquidUI.surface(ctx,x+14,y+130,233,23,7,back>0?0xFF46416C:0xFF26334B);
      centered(ctx,"Back   /   "+new String[]{"None","Floating Sword","Katana","Demon Tail"}[back],x+131,y+137,-1);
      hits.add(new Hit(x+14,y+130,233,23,()->{

         Config.setSetting("cosmetics","sword",(back+1)%4);
      },null));
   }

   private boolean libraryMode,diamondBlade;
   private String bladeKey(){return diamondBlade?"diamond":"sword";}
   private static final String[] LIBRARY_TABS={"Hats","Pets","Wear","Wings","Blades"};
   private void cosmeticsPanel(DrawContext ctx, int mx, int my, int acc) {
      int gap = Math.clamp(Math.min(width, height) / 34, 5, 16);
      int pad = gap * 2;
      int top = pad + 26;
      int h = height - top - pad;
      int pw = Math.min((width - pad * 2) * 46 / 100, Math.max(96, width - 2 * pad - gap - 174));
      int rx = pad + pw + gap;
      int rw = width - pad - rx;
      int tint = acc & 0xFFFFFF;
      if(Look.glass())Ui.gradV(ctx,0,0,width,height,0xb913142a,0xe3090b18);
      else Ui.gradV(ctx, 0, 0, width, height, 0xFA18192B, 0xFE0B0D18);
      if(CollectionFX.ids[0].length==1)Ui.tex(ctx,"cat_cosmetics",pad,pad+1,16,16,64,Ui.lerp(acc,-1,.45F));
      if(CollectionFX.ids[0].length>1){
         int w=Math.max(36,Math.min(90,width-2*pad-251));
         float pulse=.65f+.18f*(float)Math.sin(System.nanoTime()*3e-9);
         Ui.themeBand(ctx,pad-1,pad-1,w+2,23,8,Config.theme(),pulse);
         homeButton(ctx,pad,pad,Math.max(27,w),libraryMode?(w<60?"ALL":"‹ ALL"):(w<60?"NEW":"✦  NEW"),libraryMode,()->{
            cosCat=libraryMode?new int[]{1,4,5,3,8}[cosCat]:Math.max(0,extraSlot());
            libraryMode=!libraryMode;pageCategory=-1;portrait=false;desiredYaw=extraSlot()>=3?160:12;zoomTarget=1.06F;
         });
      }else if(width>=398)Ui.text(ctx,textRenderer,"Cosmetics",pad+21,pad+4,-1,1.2F,true,false);
      int closeX = width - pad - 20;
      boolean overClose = mx >= closeX && mx < closeX + 20 && my >= pad && my < pad + 20;
      LiquidUI.surface(ctx, closeX, pad, 20, 20, 7, overClose ? 0xFFB44867 : 0xFF31344A);
      Ui.tex(ctx, "cosmetic/close", closeX + 4, pad + 4, 12, 12, 64, -1);
      hits.add(new Hit(closeX, pad, 20, 20, this::leaveCosmetics, null));

      String key = CosmeticStyle.KEYS[Math.min(7,cosCat)];
      int shade = Config.setting("cosmetics", key);
      int buttonX = closeX - 94;
      int syncX=buttonX-131;
      LiquidUI.surface(ctx,syncX,pad,65,20,7,0xff245759);
      centered(ctx,Presence.status(),syncX+32,pad+6,-1);
      hits.add(new Hit(syncX,pad,65,20,()->syncDialog=true,null));
      Ui.themeBand(ctx,buttonX-60,pad,54,20,7,Config.theme(),.52F);
      centered(ctx,"Outfits",buttonX-33,pad+6,-1);
      hits.add(new Hit(buttonX-60,pad,54,20,()->{wardrobe=true;overwrite=-1;},null));
      if(extraSlot()==4){
         homeButton(ctx,buttonX,pad,88,diamondBlade?"◆ Алмазный ↔":"◆ Незерит ↔",true,()->{
            diamondBlade=!diamondBlade;pageCategory=-1;
         });
      }else if(libraryMode){
         centered(ctx,CollectionFX.ids[extraSlot()].length-1+"  ·  NEW",buttonX+44,pad+6,0xffffc4f4);
      }else{
      LiquidUI.surface(ctx, buttonX, pad, 88, 20, 8, 0xFF31344A);
      LiquidUI.surface(ctx, buttonX + 7, pad + 6, 8, 8, 4, CosmeticStyle.color(cosCat, acc) | 0xFF000000);
      centered(ctx, CosmeticStyle.COLORS[shade], buttonX + 51, pad + 6, -1);
      hits.add(new Hit(buttonX, pad, 88, 20,
         () -> Config.setSetting("cosmetics", key, (Config.setting("cosmetics", key) + 1) % CosmeticStyle.COLORS.length),
         () -> Config.setSetting("cosmetics", key, Math.floorMod(Config.setting("cosmetics", key) - 1, CosmeticStyle.COLORS.length))));

      }
      pvX = pad;
      pvY = top;
      pvW = pw;
      pvH = h-26;
      Ui.panel(ctx, pad, top, pw, h, 14, 0xFF202238, dragPreview ? acc : 0xFF393B53);
      int cx = pad + pw / 2;
      Universe.draw(ctx,pad,top,pw,h);
      double phase=System.nanoTime()*1e-9;
      if(!libraryMode && cosCat==2){
         LiquidUI.surface(ctx,cx-38,top+5,76,14,6,0x90080e1a);
         Ui.text(ctx,textRenderer,portrait?"RMB  /  Full":"RMB  /  Face",cx-28,top+8,-1,.84F,false,false);
      }
      CosmeticsPreview.draw(ctx, pad + 3, top + (cosCat==2?20:3), pad + pw - 3, top + h - 30, rotation.to(desiredYaw,dragPreview?30:11), tilt.to(desiredPitch,dragPreview?30:11),faceFocus.to(!libraryMode && cosCat==2 && portrait?1:0,11),tryOnZoom.to(zoomTarget,14));
      int half=(pw-15)/2,bar=top+h-25;
      homeButton(ctx,pad+5,bar,half,Universe.titles[Universe.scene],true,()->Universe.scene=(Universe.scene+1)%3);
      String dance=Universe.emote<0?"Emote":Stage.names[Universe.emote];
      homeButton(ctx,pad+10+half,bar,half,Ui.trim(textRenderer,dance,half-7),Universe.emote>=0,()->{
         if(++Universe.emote>=Stage.names.length)Universe.emote=-1;
      });
      hits.add(new Hit(pad,top,pw,h-26,()->{},()->{
         Universe.emote=-1;
         zoomTarget=1.06F;
         if(!libraryMode && cosCat==2)portrait=!portrait;
         desiredYaw=cosCat==0 || cosCat==3 ? 160 : 12;
         desiredYaw+=360*Math.round((rotation.v-desiredYaw)/360);
         desiredPitch=0;
      }));

      int tabH = Math.clamp(h / 9, 18, 30);
      int tabGap = Math.min(gap, 4);
      String[] tabs=libraryMode?LIBRARY_TABS:COS_TABS;
      int tabW = (rw - (tabs.length - 1) * tabGap) / tabs.length;
      for (int i = 0; i < tabs.length; i++) {
         int x = rx + i * (tabW + tabGap);
         boolean active = cosCat == i;
         boolean hover = mx >= x && mx < x + tabW && my >= top && my < top + tabH;
         if (active) Ui.themeBand(ctx,x,top,tabW,tabH,tabH/2,Config.theme(),.78F);
         else LiquidUI.surface(ctx,x,top,tabW,tabH,tabH/2,hover ? 0xFF383951 : 0xFF24263B);
         int labelW = Ui.w(textRenderer, tabs[i]);
         float factor = Math.min(1F, (tabW - 3F) / labelW);
         Ui.text(ctx, textRenderer, tabs[i], x + (tabW - Math.round(labelW * factor)) / 2,
            top + tabH / 2 - 4, active ? -1 : 0xFFD3D5EA, factor, false, false);
         int idx = i;
         hits.add(new Hit(x, top, tabW, tabH, () -> {
            if (cosCat != idx) {
               cosCat = idx;zoomTarget=1.06F;
               float target=libraryMode?(idx>=3?160:12):(idx==0 || idx==3 || idx==8 ? 160 : idx==2?0:12);
               desiredYaw=target+360*Math.round((rotation.v-target)/360);
               desiredPitch=0;
            }
         }, null));
      }

      String[] names = libraryMode?CollectionFX.settings.get(cosCat).choices():switch (cosCat) {
         case 0 -> COS_CAPES;
         case 1 -> COS_HATS;
         case 2 -> COS_FACES;
         case 3 -> COS_WINGS;
         case 5 -> CLOTHES;
         case 6 -> Mascots.names;
         case 7 -> Yule.WRISTS;
         case 8 -> new String[]{"None"};
         default -> COS_PETS;
      };
      originalCount=names.length;
      if(!libraryMode && extraSlot()>=0){
         String[] extra=CollectionFX.settings.get(extraSlot()).choices();
         names=java.util.Arrays.copyOf(names,originalCount+extra.length-1);
         System.arraycopy(extra,1,names,originalCount,extra.length-1);
      }
      int cols=Math.clamp((rw+gap)/(62+gap),3,5);
      int cw=(rw-(cols-1)*gap)/cols;
      int grid=h-tabH;
      int rows=Math.max(1,grid/(54+gap));
      boolean paging=names.length>cols*rows;
      if(paging){
         grid-=25;
         rows=Math.max(1,grid/(54+gap));
      }
      int capacity=rows*cols;
      lastPage=(names.length-1)/capacity;
      if(pageCategory!=cosCat || pageCapacity!=capacity){
         pageCategory=cosCat;pageCapacity=capacity;
         wardrobePage=0;
         for(int j=0;j<names.length;j++)if(cosSelected(displayIndex(j)))wardrobePage=j/capacity;
      }
      wardrobePage=Math.clamp(wardrobePage,0,lastPage);
      if(paging){
         int by=top+h-21;
         homeButton(ctx,rx,by,42,"<",false,()->wardrobePage=Math.floorMod(wardrobePage-1,lastPage+1));
         homeButton(ctx,rx+rw-42,by,42,">",false,()->wardrobePage=(wardrobePage+1)%(lastPage+1));
         centered(ctx,(wardrobePage+1)+" / "+(lastPage+1),rx+rw/2,by+6,0xffc4cce6);
      }
      int shown=Math.min(capacity,names.length-wardrobePage*capacity);
      int rowCount=Math.min(rows,Math.max(2,(names.length+cols-1)/cols));
      int ch=Math.min(grid/rowCount-gap,cw*3/2);
      for(int cell=0;cell<shown;cell++){
         int i=displayIndex(wardrobePage*capacity+cell);
         int x=rx+cell%cols*(cw+gap);
         int y=top+tabH+gap+cell/cols*(ch+gap);
         boolean selected = cosSelected(i);
         boolean hover = mx >= x && mx < x + cw && my >= y && my < y + ch;
         float rise=ease("cos_"+cosCat+"_"+i,hover,13);
         float active=ease("wear_"+cosCat+"_"+i,selected,14);
         int bg=Ui.lerp(Ui.lerp(0xff1f2135,0xff353b5c,rise),acc,.24F*active);
         Ui.panel(ctx,x,y,cw,ch,10,bg,Ui.lerp(Ui.lerp(0xff33364d,0xff818ab2,rise),acc,active));
         int size=Math.max(1,Math.min(cw-8,ch-17)-Math.round(3*(1-rise)));
         int mid = x + cw / 2;
         int iy = y + (ch - 13 - size) / 2;
         if(i>0){
            int halo=Math.min(ch-13,size+3);
            LiquidUI.surface(ctx,mid-halo/2,y+(ch-13-halo)/2,halo,halo,halo/2,((selected?46:hover?32:13)<<24)|tint);
            if(selected || hover)iy+=(int)Math.round(Math.sin(phase*3+i)*Math.min(2,size*.05));
         }
         if(libraryMode || i>=originalCount || cosCat==8){
            if(i==0)Ui.tex(ctx,"cosmetic/none",mid-size/2F,iy,size,size,64,-1);
            else ctx.drawTexture(RenderPipelines.GUI_TEXTURED,Identifier.of("quarry_client","textures/collection/icons/"+CollectionFX.ids[extraSlot()][extraIndex(i)]+".png"),
                mid-size/2,iy,0F,0F,size,size,128,128,128,128);
         }else if(Yule.fresh(cosCat,i))Yule.icon(ctx,cosCat,i,mid,iy,size);
         else if(cosCat>=1 && cosCat<=4 && i>=Solstice.FIRST[cosCat]){
            Solstice.icon(ctx,cosCat,i,mid,iy,size);
         }else if(cosCat==6 && i>0)Mascots.icon(ctx,i,mid,iy,size);
         else if (cosCat == 0 && i > 0) {
            Identifier id = Cape.TEXS[i - 1];
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(mid - size * 256F / 820, iy);
            ctx.getMatrices().scale(size / 820F, size / 820F);
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0F, 0F, 512, 820, 512, 820, -1);
            ctx.getMatrices().popMatrix();
         } else {
            String sprite = i == 0 ? "none" : cosCat + "_" + i;
            Ui.tex(ctx, "cosmetic/" + sprite, mid - size / 2F, iy, size, size, 64, -1);
         }
         if (selected) {
            LiquidUI.surface(ctx,x+cw-16,y+4,12,12,6,0xFF131929);
            Ui.symbol(ctx,14,x+cw-15,y+5,10,Ui.lerp(acc,-1,.4F));
         }
         if(extraSlot()==4 && i>0){
            int idx=extraIndex(i);
            if(Config.setting("collectionfx","sword")==idx)Ui.rrect(ctx,x+5,y+5,5,5,2,0xffbc9dcc);
            if(Config.setting("collectionfx","diamond")==idx)Ui.rrect(ctx,x+12,y+5,5,5,2,0xff67eade);
         }
         if(!libraryMode && i>0 && i<originalCount){
            int tier=Yule.rarity(cosCat,i);
            Ui.rrect(ctx,x+5,y+5,4,4,2,tier);
            if(hover){
               String rank=switch(tier){case 0xffffc254->"Legendary";case 0xffcf87ff->"Epic";case 0xff60cbff->"Rare";default->"Common";};
               Ui.text(ctx,textRenderer,rank,x+11,y+4,tier,.67F,false,false);
            }
         }
         String label = !libraryMode && cosCat==1 && i==3?"Halo FX":names[i];
         float scale = Math.min(1F, (cw - 6F) / Ui.w(textRenderer, label));
         Ui.text(ctx, textRenderer, label, mid - Math.round(Ui.w(textRenderer, label) * scale / 2),
            y + ch - 12, -1, scale, false, false);
         int idx = i;
         hits.add(new Hit(x, y, cw, ch, () -> cosPick(idx), null));
      }
   }

   private int originalCount;
   private int extraSlot(){
      if(libraryMode)return cosCat;
      return switch(cosCat){case 1->0;case 4->1;case 5->2;case 3->3;case 8->4;default->-1;};
   }
   private int extraIndex(int i){return libraryMode || i==0?i:i-originalCount+1;}
   private int wardrobePage,lastPage,pageCategory=-1,pageCapacity;
   private static final int[] MODEL_ORDER={0,6,7,8,9,1,2,3,4,5};
   private int displayIndex(int n){
      if(libraryMode)return n;
      if(cosCat==6)return MODEL_ORDER[n];
      return cosCat==1&&n>=1&&n<=3?(n==1?3:n-1):n;
   }

   private boolean cosSelected(int i) {
      int slot=extraSlot();
      if(slot>=0){
         int worn=Config.setting("collectionfx",slot==4?bladeKey():CollectionFX.keys[slot]);
         if(libraryMode || i>=originalCount || cosCat==8)return worn==extraIndex(i);
         if(worn>0)return false;
      }
      switch (cosCat) {
         case 0:
            return i == 0 ? Config.setting("cosmetics", "cape") == 0 : Config.setting("cosmetics", "cape") == 1 && Config.setting("cosmetics", "capestyle") == i - 1;
         case 1:
            return Config.setting("cosmetics", "hat") == i;
         case 2:
            return Config.setting("cosmetics", "mask") == i;
         case 3:
            return Config.get("wings") ? i == Config.setting("wings", "model") + 1 : i == 0;
         case 7: return Config.setting("cosmetics","wrist")==i;
         case 6: return Config.setting("cosmetics","mascot")==i;
         case 5: return Config.setting("cosmetics","wear")==i;
         default:
            return Config.setting("cosmetics", "pet") == i;
      }
   }

   private void cosPick(int i) {
      int slot=extraSlot();
      if(slot>=0 && (libraryMode || i>=originalCount || cosCat==8)){
         if(slot==4){
            Config.setSetting("collectionfx",bladeKey(),extraIndex(i));return;
         }
         if(i>0){
            Config.setSettingQuiet("cosmetics","mascot",0);
            if(slot==3 && Config.get("wings"))Config.toggle("wings");
            if(slot==1 && Config.get("flightpet"))Config.toggle("flightpet");
            if(slot!=3)Config.setSettingQuiet("cosmetics",new String[]{"hat","pet","wear"}[slot],0);
         }
         Config.setSetting("collectionfx",CollectionFX.keys[slot],extraIndex(i));return;
      }
      if(slot>=0)Config.setSettingQuiet("collectionfx",CollectionFX.keys[slot],0);
      if(cosCat==6){Config.setSetting("cosmetics","mascot",i);return;}
      if(Config.setting("cosmetics","mascot")!=0)Config.setSetting("cosmetics","mascot",0);

      switch (cosCat) {
         case 0:
            if (i == 0) {
               Config.setSetting("cosmetics", "cape", 0);
            } else {
               Config.setSetting("cosmetics", "cape", 1);
               Config.setSetting("cosmetics", "capestyle", i - 1);
            }
            break;
         case 1:
            Config.setSetting("cosmetics", "hat", i);
            break;
         case 2:
            Config.setSetting("cosmetics", "mask", i);
            break;
         case 7: Config.setSetting("cosmetics","wrist",i);return;
         case 4:
            if(Config.get("flightpet"))Config.toggle("flightpet");
            Config.setSetting("cosmetics","pet",i);return;
         case 3:
            if(Config.get("crystalwings"))Config.toggle("crystalwings");
            if (i > 0) Config.setSetting("wings", "model", i - 1);
            if (Config.get("wings") != (i > 0)) Config.toggle("wings");
            break;
         case 5:
            Config.setSetting("cosmetics","wear",i);
            break;
         default:
            Config.setSetting("cosmetics", "pet", i);
      }
   }

   private void themeGrid(DrawContext ctx, int x, int y) {
      Ui.text(ctx, this.textRenderer, "Themes", x, y, -1, 1.3F, true, true);
      int cardW = 80;

      for (int i = 0; i < Config.THEME_COLORS.length; i++) {
         int bx = x + i % 4 * (cardW + 6);
         int by = y + 24 + i / 4 * 96;
         boolean sel = i == Config.theme();
         int c1 = Config.themeColor(i, Config.themePhase());
         LiquidUI.panel(ctx, bx, by, cardW, 86, 14, sel ? 0x90404C66 : 0x55404C66);
         Ui.ring(ctx, bx, by, cardW, 86, 14, sel ? c1 : 0x33FFFFFF);
         Ui.themeBand(ctx, bx+6, by+6, cardW-12, 56, 10, i, 1F);
         if (sel) {
            LiquidUI.surface(ctx,bx+cardW-23,by+10,13,13,6,0xAD101320);
            LiquidUI.surface(ctx,bx+cardW-19,by+14,5,5,2,-1);
         }
         String nm = Config.THEME_NAMES[i];
         Ui.draw(ctx, this.textRenderer, nm, bx + cardW / 2 - Ui.w(this.textRenderer, nm) / 2, by + 69, -1, false);
         int idx = i;
         this.hits.add(new MenuScreen.Hit(bx, by, cardW, 86, () -> Config.setTheme(idx), null));
      }

      LiquidUI.surface(ctx,x,y+319,338,32,10,0x79141B30);
      Ui.themeBand(ctx,x+6,y+325,87,20,7,Config.CUSTOM,1F);
      Ui.text(ctx,textRenderer,"Custom gradient",x+104,y+331,-1,1F,true,false);
      Ui.draw(ctx,textRenderer,"Color Picker  >",x+244,y+331,0xFFE4ECFF,false);
      hits.add(new Hit(x,y+319,338,32,()->client.setScreen(new PaletteScreen(this)),null));
      this.maxScroll = 0;
   }

   /** Список по строкам: заголовок категории или пара карточек. Прокрутка по строкам. */
   private void featureList(DrawContext ctx, int x, int y, int h, int mx, int my, float delta, int acc) {
      String q=query.strip().toLowerCase(java.util.Locale.ROOT);
      String[] terms=q.split("\\s+");
      List<List<String[]>> lines=new ArrayList<>();
      List<String[]> found=new ArrayList<>();
      boolean shaders=q.isEmpty()&&!stars&&CATS[tab].equals("Shaders");
      int active=0,total=0;
      for (String[] f:Config.FEATURES) {
         if (stars && !Config.favorites.contains(f[1])) continue;
         if(shaders&&shelf>0&&ShaderShelf.group(f[1])!=shelf)continue;
         if (q.isEmpty() ? !stars && !ShaderShelf.category(f).equals(CATS[tab]) :
               !matches(f,terms)) continue;
         boolean on=Config.get(f[1]);
         total++;
         if (on) active++;
         if (on || !onlyActive) found.add(f);
      }
      String title=stars?"Favorites":q.isEmpty()?CAT_NAMES[tab]:"Search";
      Petal.shell(ctx,x-6,y-5,354,34,17,acc,236);
      Ui.text(ctx,textRenderer,title,x+2,y+7,-1,1.25F,true,false);
      int tx=x+12+Math.round(1.25F*Ui.width(textRenderer,title,true));
      String count=active+" / "+total;
      int badge=Ui.w(textRenderer,count)+14;
      if(title.equals("Visuals")){
         homeButton(ctx,x+80,y+2,76,"Eclipse · 41",true,()->client.setScreen(new EclipseScreen(this)));
      }else if(title.equals("Interface")){
         stylesX=x+13;stylesY=y+29;
         homeButton(ctx,x+75,y+2,84,"Стили",stylesOpen,()->{
            styleFirst=Math.clamp(Config.setting("hudscale","edition")-5,0,Look.MENU.length-VISIBLE);stylesOpen=true;stylesSince=System.nanoTime();dropKey=null;
         });
         for(int i=0;i<3;i++)Ui.fill(ctx,x+143+i,y+11+i,x+148-i,y+12+i,-1);
      }else{
      LiquidUI.surface(ctx,tx,y+4,badge,17,8,0x26000000|(acc&0xffffff));
      Ui.draw(ctx,textRenderer,count,tx+7,y+9,Ui.lerp(acc,-1,.71F),false);
      }
      LiquidUI.surface(ctx,x+22,y+27,298,1,1,0x20ffffff);
      if(total>0 && active>0)Ui.themeBand(ctx,x+22,y+27,Math.max(2,298*active/total),1,1,Config.theme(),.85F);
      boolean wide=Config.setting("menustyle","layout")==1;
      LiquidUI.surface(ctx,x+161,y+2,50,20,7,0x99080911);
      for(int n=0;n<2;n++){
         int mode=n,slot=x+162+n*24;
         boolean chosen=(mode==1)==wide;
         if(chosen)LiquidUI.surface(ctx,slot,y+3,24,18,6,0x46000000|(acc&0xffffff));
         int ink=chosen?-1:0xff9ba4bf;
         for(int j=0;j<2;j++){
            LiquidUI.surface(ctx,slot+6,y+7+j*6,mode==0?5:12,4,1,ink);
            if(mode==0)LiquidUI.surface(ctx,slot+13,y+7+j*6,5,4,1,ink);
         }
         hits.add(new Hit(slot,y+2,24,20,()->{Config.setSetting("menustyle","layout",mode);settingsFor=null;dropKey=null;},null));
      }
      LiquidUI.surface(ctx,x+214,y+2,22,20,7,stars?0xFF5B492C:0xFF242C40);
      Ui.symbol(ctx,22,x+218,y+5,14,stars?0xFFFFD36B:0xFFBFC9DE);
      hits.add(new Hit(x+214,y+2,22,20,()->{stars=!stars;onlyActive=false;settingsFor=null;},null));
      for (int i=0;i<2;i++) {
         boolean filter=i==1;
         int bx=x+239+i*52;
         boolean selected=onlyActive==filter;
         String label=filter?"Active":"All";
         if (selected) Ui.themeBand(ctx,bx,y+2,49,20,7,Config.theme(),.49F);
         else LiquidUI.surface(ctx,bx,y+2,49,20,7,0xFF242C40);
         Ui.draw(ctx,textRenderer,label,bx+(49-Ui.w(textRenderer,label))/2,y+8,-1,false);
         hits.add(new Hit(bx,y+2,49,20,()->{onlyActive=filter;settingsFor=null;},null));
      }
      if(shaders){
         found.sort(java.util.Comparator.comparingInt(ShaderShelf::order));
         int[] widths={31,48,65,40,41,37,42};
         int bx=x;
         for(int j=0;j<ShaderShelf.LABELS.length;j++){
            int k=j;
            homeButton(ctx,bx,y+32,widths[j],ShaderShelf.LABELS[j],shelf==j,()->{
               shelf=k;settingsFor=null;dropKey=null;
            });
            bx+=widths[j]+6;
         }
         y+=26;h-=26;
      }
      int columns=wide?1:2;
      for (int i=0;i<found.size();i+=columns)lines.add(found.subList(i,Math.min(i+columns,found.size())));
      y+=32;
      h-=32;
      if (lines.isEmpty()) {
         Ui.draw(ctx, this.textRenderer, onlyActive?"No active modules. Choose All to browse.":stars?"Click a module icon to save a favorite.":"Nothing found", x, y + 8, 0xB0FFFFFF, false);
         this.maxScroll = 0;
         page="";
         return;
      }

      final int rowHeight=42;
      maxScroll=Math.max(0,lines.size()-h/rowHeight);
      String now=(q.isEmpty()?"":"?"+q+"|")+(stars?"favorites":CATS[tab])+(shaders?"."+shelf:"")+(onlyActive?".active":".all")+(wide?".wide":"");
      if (!now.equals(page)) {
         page=now;
         pageAnim.snap(0);
         scroll=Math.clamp(MenuMemory.get(now),0,maxScroll);
         scrollAnim.snap(scroll*rowHeight);
      }
      scroll=Math.clamp(scroll,0,maxScroll);

      float in = this.pageAnim.to(1.0F, 11.0F);
      float off=scrollAnim.to(scroll*rowHeight,17F);
      float alpha=Ui.GA;
      boolean stagger=Config.setting("menustyle","motion")!=3;
      for (int row=0;row<lines.size();row++) {
         int ry=y+row*rowHeight-Math.round(off);
         int over=Math.max(y-ry,ry+37-y-h);
         if (over>=8 || minimalStyle() && over>0) continue;
         float delay=Math.clamp((ry-y)/(float)h,0F,1F)*.32F;
         float appear=stagger?Math.clamp((in-delay)/(1-delay),0F,1F):1F;
         int slide=Math.round((1-appear)*(1-appear)*14);
         Ui.GA=alpha*appear*(1-Math.max(0,over)/8F);
         List<String[]> pair=lines.get(row);
         for (int k=0;k<pair.size();k++)
            card(ctx,pair.get(k),x+slide+k*(CARD_W+6),ry,mx,my,delta,acc,wide);
      }
      Ui.GA=alpha;
      if (maxScroll>0) {
         int barH=Math.max(24,h*(h/rowHeight)/lines.size());
         int barY=Math.round((h-barH)*Math.clamp(off/(maxScroll*rowHeight),0F,1F));
         LiquidUI.surface(ctx,x+346,y,2,h,1,0x21FFFFFF);
         LiquidUI.surface(ctx,x+346,y+barY,2,barH,1,acc);
      }
   }

   private static String caption(String[] feature) {
      return switch (feature[1]) {
         case "menustyle" -> "Прозрачность меню";
         case "fireaura" -> "Огненная аура";
         case "blackhole" -> "Воронка над головой";
         case "ghostdash" -> "Двойники при беге";
         case "snowstorm" -> "Снежная буря";
         case "island" -> "Треки и уведомления";
         case "uisounds" -> "Звуки меню";
         case "freelook" -> "Свободный обзор по Alt";
         case "cinematic" -> "Плавная камера по V";
         case "camdist" -> "Дистанция камеры в F5";
         case "watertint" -> "Цвет воды";
         case "hud_inventory" -> "Инвентарь на экране";
         case "hud_minimap" -> "Карта вокруг вас";
         case "chatfx" -> "Время и подсветка ников";
         case "grasstint" -> "Цвет травы";
         case "foliagetint" -> "Цвет листвы";
         case "chunkborders" -> "Границы чанков";
         case "galaxyhand" -> "Звёзды на руках";
         case "crystalweapons" -> "Кристаллы на оружии";
         case "liquidglass" -> "Преломление света";
         case "dynamicsky" -> "От рассвета до ночи";
         case "weaponglow" -> "Свечение оружия";
         case "hitsparks" -> "Искры от оружия";
         case "camshake" -> "Тряска при уроне";
         case "cambreath" -> "Дыхание в покое";
         case "sprintfov" -> "Обзор при спринте";
         case "companion" -> "Дух-спутник";
         case "pollen" -> "Пыльца в воздухе";
         case "stepfx" -> "Эффекты шагов";
         case "orbs" -> "Сферы со шлейфами";
         case "saturn" -> "Кольца Сатурна";
         case "tornado" -> "Световой вихрь";
         case "bubbles" -> "Мыльные пузыри";
         case "constellation" -> "Созвездие вокруг вас";
         case "butterflies" -> "Бабочки вокруг вас";
         case "swordslash" -> "Световая дуга меча";
         case "jumpgalaxy" -> "Портал при прыжке";
         case "soultrail" -> "Призрачные копии";
         case "magicrunes" -> "Светящиеся руны";
         case "hitslash" -> "След клинка на цели";
         case "shockwave" -> "Волна при посадке";
         case "speedlines" -> "Линии при беге";
         case "vignette" -> "Свечение по краям";
         case "cinebars" -> "Киноформат";
         case "hitmarker" -> "Метка попадания";
         case "liquidui" -> "Жидкое стекло";
         case "skyfx" -> "Текстуры неба";
         case "rainbow" -> "Радуга днём";
         case "thunder" -> "Вспышки молний";
         case "lootbeams" -> "Лучи над предметами";
         case "shield" -> "Защитный купол";
         case "glitter" -> "Мерцающая пыль";
         case "dmgflash" -> "Вспышка при уроне";
         case "radar" -> "Кто рядом с вами";
         case "meteors" -> "Метеорный дождь";
         case "wings" -> "Крылья за спиной";
         case "magiccircle" -> "Печать под ногами";
         case "dragon" -> "Два дракона";
         case "fireflies" -> "Светлячки";
         case "footsteps" -> "Следы на земле";
         case "phantom" -> "Силуэты при беге";
         case "bladetrail" -> "Шлейф за оружием";
         case "projtrails" -> "Траектории снарядов";
         case "customfog" -> "Цвет и плотность тумана";
         case "swinganim" -> "Анимации удара";
         case "itemphysics" -> "Предметы на земле";
         case "hud_watermark" -> "Логотип и ник";
         case "hud_arraylist" -> "Активные функции";
         case "hud_notify" -> "Уведомления о модулях";
         case "quarryusers" -> "Метка Quarry в TAB";
         case "hudscale" -> "Размер и стиль HUD";
         case "combattimer" -> "Время до конца боя";
         case "accuracy" -> "Точность ударов";
         case "streak" -> "Серия побед";
         case "dmgtracker" -> "Урон и DPS";
         case "mainmenu" -> "Часы и главное меню";
         case "hud_media" -> "Музыка в Windows";
         case "hud_session" -> "Время игры и победы";
         case "hud_direction" -> "Направление взгляда";
         case "hud_worldinfo" -> "Биом и освещение";
         case "hud_server" -> "Адрес и онлайн";
         case "hud_fps" -> "Частота кадров";
         case "hud_coords" -> "Координаты и курс";
         case "hud_clock" -> "Местное время";
         case "hud_cps" -> "Кликов в секунду";
         case "hud_memory" -> "Память игры";
         case "hud_items" -> "Запас предметов";
         case "hud_warn" -> "Износ брони";
         case "hud_target" -> "Данные о цели";
         case "hud_combo" -> "Серия ударов";
         case "hud_reach" -> "Дальность удара";
         case "hud_cooldowns" -> "Зарядка предметов";
         case "christmas" -> "Снег и гирлянды";
         case "totempops" -> "Счётчик тотемов";
         case "crosshairhp" -> "Здоровье у прицела";
         case "seeinblocks" -> "Затемнение в блоках";
         case "attackind" -> "Готовность удара";
         case "killfx" -> "Эффект победы";
         case "waypoints" -> "Метки на карте";
         case "nametags" -> "Ники и здоровье";
         case "jumpcircles" -> "Круги при прыжке";
         case "chinahat" -> "Светящаяся шляпа";
         case "dmgnum" -> "Урон над целью";
         case "hitsound" -> "Звук попадания";
         case "blockoutline" -> "Контур блока";
         case "customtime" -> "Время суток";
         case "customweather" -> "Местная погода";
         case "crosshair" -> "Форма прицела";
         case "hands" -> "Положение рук";
         case "hitcolor" -> "Цвет при попадании";
         case "trail" -> "Ленты и искры";
         case "zoom" -> "Зажмите C для зума";
         case "ring" -> "Кольцо у прицела";
         case "edge_glow" -> "Свет по краям экрана";
         case "hitbox" -> "Контуры существ";
         case "target_esp" -> "Эффекты вокруг цели";
         case "hit_fx" -> "Эффекты попадания";
         case "autoswap" -> "Смена предмета";
         case "alts" -> "Выбор аккаунта";
         case "wheelbind" -> "Действия колёсиком";
         case "alerts" -> "Предупреждения";
         case "friends" -> "Метки друзей";
         case "pvpsafe" -> "Защита друзей";
         case "configs" -> "Профили и откат";
         case "sprint" -> "Бег без удержания";
         case "norender" -> "Скрытие эффектов";
         case "fullbright" -> "Яркость в темноте";
         case "lowhp" -> "Сигнал о низком HP";
         case "optimize" -> "Снижение нагрузки";
         default -> feature[3];
      };
   }

   private void card(DrawContext ctx, String[] f, int bx, int by, int mx, int my, float delta, int acc,boolean wide) {
      int cw=wide?342:168;
      boolean hov=Petal.inside(mx-bx,my-by,cw,37,Petal.radius()) && !inSettings(mx,my);
      boolean on=Config.get(f[1]);
      float a=ease("t_"+f[1],on,17);
      float hv=ease("h_"+f[1],hov,14);
      int tint=Ui.lerp(acc,Config.uiAccent2(),(float)(.5+.5*Math.cos(Config.themePhase()+by*.018+bx*.01)));
      int opacity=Config.get("menustyle")?Config.setting("menustyle","opacity"):100;
      if(Iris.on())tint=Iris.hue(bx*.006+by*.008);
      Petal.tile(ctx,bx,by,cw,tint,100+155*opacity/100,a,hv,f[1].equals(settingsFor));
      if(hov)underCursor=f[1];
      boolean favorite=Config.favorites.contains(f[1]);
      boolean pin=hov && mx<bx+25;
      Ui.symbol(ctx,pin || favorite?22:ModuleIcon.forId(f[1]),bx+9,by+12,13,
         pin || favorite?0xFFFFD36B:Ui.lerp(tint,-1,on?.49F:.72F));
      hits.add(new Hit(bx,by,24,37,()->Config.favorite(f[1]),null));
      boolean options=wide && !f[1].equals("configs");
      if(options){
         boolean hot=hov && mx>=bx+cw-63 && mx<bx+cw-37;
         int ox=bx+cw-62;
         LiquidUI.surface(ctx,ox,by+7,23,23,11,hot?0x3affffff:0x10ffffff);
         for(int line=0;line<3;line++){
            int y=by+14+line*4;
            Ui.fill(ctx,ox+5,y,ox+18,y+1,0xffc2c8db);
            LiquidUI.surface(ctx,ox+(line==1?12:7),y-1,3,3,1,hot?acc:-1);
         }
         Runnable settings=()->{settingsFor=f[1];setScroll=MenuMemory.get("settings."+f[1]);dropKey=null;};
         hits.add(new Hit(ox,by+7,23,23,settings,settings));
      }
      int textW=cw-(options?102:69);
      float font=Math.min(.98F,textW/(float)Math.max(1,Ui.width(textRenderer,f[2],true)));
      Ui.text(ctx,textRenderer,f[2],bx+34,by+8,-1,font,true,false);
      String desc=wide?f[3]:caption(f);
      if(!wide && ShaderShelf.group(f[1])!=0 && shelf==0 && !stars && query.isBlank()){
         int group=ShaderShelf.group(f[1]);
         desc=ShaderShelf.LABELS[group]+"  ·  "+desc;
      }
      desc=Ui.trim(textRenderer,desc,(int)(textW/.70F));
      float small=Math.min(.80F,textW/(float)Math.max(1,Ui.w(textRenderer,desc)));
      Ui.text(ctx,textRenderer,desc,bx+34,by+22,Ui.lerp(0xffa8aec6,0xffe3e5f2,a*.6F+hv*.4F),small,false,false);
      int tx = bx + cw - 32;
      int ty = by + 11;
      if (f[1].equals("configs")) {
         Ui.themeBand(ctx,tx,ty,26,14,7,Config.theme(),.75F);
         Ui.draw(ctx,textRenderer,">",tx+10,ty+3,-1,false);
         Runnable open=()->client.setScreen(new Hub(this,1));
         hits.add(new Hit(bx,by,cw,37,open,open));
         return;
      }
      LiquidUI.surface(ctx,tx,ty,26,14,7,minimalStyle()?0xff38383d:0xcc080a13);
      if(a>.01F){if(minimalStyle()) Ui.rrect(ctx,tx,ty,26,14,7,Ui.lerp(0xff38383d,Look.accent(Ui.lerp(0xff8654ff,acc,.42F)),a));else Ui.themeBand(ctx,tx,ty,26,14,7,Config.theme(),a*.9F);}
      Ui.ring(ctx,tx,ty,26,14,7,0x2cffffff);
      int knob=tx+2+Math.round(a*12);
      LiquidUI.surface(ctx,knob,ty+2,10,10,5,Ui.lerp(0xFFA6B4CA,-1,a));
      if (a>.92F) Ui.symbol(ctx,14,knob+1,ty+3,8,0xFF20263C);
      if (hov) {
         if (!hintId.equals(f[1])) {hintId=f[1];hintSince=System.nanoTime();}
         if (System.nanoTime()-hintSince>350_000_000L) this.tip=pin?(favorite?"Remove from favorites":"Add to favorites"):
            (Profiles.heavy.contains(f[1])?"GPU+   ":"")+f[3]+(Config.get("quickbind")?"   ·   СКМ — бинд":"");
      }

      this.hits.add(new MenuScreen.Hit(bx, by, cw, 37, () -> {Config.toggle(f[1]);if(f[1].equals("shaderdesk")&&Config.get(f[1])){client.setScreen(new PostFX(this));return;}if(f[1].equals("reactionlab")&&Config.get(f[1])){client.setScreen(new LabScreen(this,"react"));return;}toast(f[2]+(Config.get(f[1])?"   ON":"   OFF"));}, () -> {
         if(f[1].equals("shaderdesk")){client.setScreen(new PostFX(this));return;}
         String tool=switch(f[1]){
            case "reactionlab"->"react";case "reticlelab"->"aim";
            case "hudbuilder"->"buildhud";case "visualstudio"->"studio";default->null;
         };
         if(tool!=null&&(!tool.equals("aim")||!Config.get("reticlelab"))){client.setScreen(new LabScreen(this,tool));return;}
         this.settingsFor = f[1].equals(this.settingsFor) ? null : f[1];
         this.setScroll = MenuMemory.get("settings."+f[1]);
      }));
   }

   private static boolean binary(Config.Setting s){
      String[] choices=s.choices();
      return choices!=null && choices.length==2 && "Off".equals(choices[0]) && "On".equals(choices[1]);
   }
   private void drawSettings(DrawContext ctx, int px, int py, int acc) {
      String[] feat = null;

      for (String[] f : Config.FEATURES) {
         if (f[1].equals(this.settingsFor)) {
            feat = f;
         }
      }

      if (feat == null) {
         this.settingsFor = null;
         return;
      }

      List<Config.Setting> list = Config.SETTINGS.getOrDefault(this.settingsFor, List.of());
      if("blockoutline".equals(settingsFor))list=list.stream().filter(o->BlockAura.visible(o.key())).toList();
      boolean pend="target_esp".equals(settingsFor)&&Config.setting(settingsFor,"style")==42;
      if("target_esp".equals(settingsFor))list=list.stream().filter(o->{
         int mode=Config.setting("target_esp","style");
         return switch(o.key()){
            case "thickness","bloom","arc" -> mode==42;
            case "scanwidth" -> mode==21||mode==32;
            case "cards" -> mode==20;
            case "dust" -> mode!=42;
            case "dash" -> mode==5;
            default -> true;
         };
      }).toList();
      boolean demo="qmaterial".equals(settingsFor)||Config.get("menupreview")&&(pend||"menustyle".equals(settingsFor)||"yearcycle".equals(settingsFor)||"rain".equals(settingsFor));
      int full = 46 + 40+(demo?52:0);

      for (Config.Setting s : list) {
         full += s.choices() != null ? 30 : 44;
      }

      int maxH = H - 20;
      this.sw = 190;
      this.sh = splitLayout()?maxH:Math.min(maxH, full);
      // справа от меню, а если не помещается, то поверх его правой части
      int screenRight = (int)this.localX(this.width);
      this.sx = splitLayout()?px+W+8: px + W + 8 + this.sw <= screenRight - 4 ? px + W + 8 : px + W - this.sw - 8;
      this.sy = splitLayout()?py+10:py + (H - this.sh) / 2;
      Petal.shell(ctx,sx,sy,sw,sh,20,acc,246);
      LiquidUI.surface(ctx,sx+sw-27,sy+7,21,21,8,0x15ffffff);
      Ui.text(ctx, this.textRenderer, Ui.trim(this.textRenderer, feat[2], this.sw - 40), this.sx + 14, this.sy + 13, -1, 1.1F, true, true);
      Ui.symbol(ctx,15,sx+sw-23,sy+11,13,-1);
      this.hits.add(0, new MenuScreen.Hit(this.sx + this.sw - 28, this.sy + 6, 24, 22, () -> this.settingsFor = null, null));
      int ry = this.sy + 34;
      this.toggleRow(ctx, ry, acc);
      ry += 28;
      if(demo){miniature(ctx,sx+sw/2,ry+25,acc);ry+=52;}
      this.setScroll = Math.max(0, Math.min(this.setScroll, list.size()));
      int i = this.setScroll;

      for (; i < list.size(); i++) {
         Config.Setting s = list.get(i);
         int rh = s.choices() != null ? 30 : 44;
         if (ry + rh > this.sy + this.sh - 6) {
            break;
         }

         int v = Config.setting(this.settingsFor, s.key());
         boolean hotRow=hoverX>=sx+6 && hoverX<sx+sw-6 && hoverY>=ry && hoverY<ry+rh;
         LiquidUI.surface(ctx,sx+6,ry,sw-12,rh-2,13,hotRow?0x15ffffff:0x08ffffff);
         Ui.draw(ctx, this.textRenderer, Ui.trim(textRenderer,s.label(),binary(s)?129:s.choices()!=null?69:121), this.sx + 14, ry + (s.choices() != null ? 9 : 4), -1, false);
         if(binary(s)){
            int rail=sx+sw-40;
            float amount=ease("t_opt."+settingsFor+"."+s.key(),v==1,19);
            LiquidUI.surface(ctx,rail,ry+6,26,14,7,0xff080b13);
            if(amount>.01F)Ui.themeBand(ctx,rail,ry+6,26,14,7,Config.theme(),amount*.90F);
            LiquidUI.surface(ctx,rail+2+Math.round(12*amount),ry+8,10,10,5,Ui.lerp(0xff8997b5,-1,amount));
            rows.add(new Row(s,sx+6,ry,sw-12,rh,0,0));
         } else if (s.choices() != null) {
            int pw = 92;
            int pxx = this.sx + this.sw - 12 - pw;
            LiquidUI.surface(ctx, pxx, ry + 3, pw, 20, 9, 0xCD0C1322);
            String val = Ui.trim(this.textRenderer, s.choices()[v], pw - 30);
            int sc = swatch(s.choices()[v]);
            if (sc != 0) {
               LiquidUI.surface(ctx, pxx + 7, ry + 9, 8, 8, 4, sc);
            }

            Ui.draw(ctx, this.textRenderer, val, pxx + (sc != 0 ? 20 : 9), ry + 9, -1, false);
            Ui.symbol(ctx,16,pxx+pw-14,ry+8,10,0xFFB8C6E3);
            this.rows.add(new MenuScreen.Row(s, this.sx + 6, ry, this.sw - 12, rh, 0, 0));
         } else {
            String val = String.valueOf(v);
            Ui.draw(ctx, this.textRenderer, val, this.sx + this.sw - 14 - Ui.w(this.textRenderer, val), ry + 4, 0xC0FFFFFF, false);
            int trackX = this.sx + 14;
            int trackW = this.sw - 28;
            LiquidUI.surface(ctx, trackX, ry + 26, trackW, 4, 2, 0xCD0C1322);
            float frac = (float)(v - s.min()) / (float)Math.max(1, s.max() - s.min());
            int fw = Math.round((float)trackW * frac);
            Ui.themeBand(ctx, trackX, ry + 26, Math.max(4, fw), 4, 2, Config.theme(), 1F);
            LiquidUI.surface(ctx,trackX+fw-7,ry+21,14,14,7,0x58000000|(acc&0xffffff));
            LiquidUI.surface(ctx,trackX+fw-4,ry+24,8,8,4,-1);
            this.rows.add(new MenuScreen.Row(s, this.sx + 6, ry, this.sw - 12, rh, trackX, trackW));
         }

         ry += rh;
      }

      this.setMaxScroll = i < list.size() ? this.setScroll + 1 : this.setScroll;
   }

   /** Цвет кружка возле названия цвета; 0, если это не цвет. */
   private static int swatch(String name) {
      return switch (name) {
         case "Theme" -> Config.accent() | 0xFF000000;
         case "Rainbow" -> Fx.hsv(System.currentTimeMillis() % 3000L / 3000.0F, 0.7F, 1.0F) | 0xFF000000;
         case "White" -> 0xFFFFFFFF;
         case "Red" -> 0xFFFF3B4E;
         case "Gold" -> 0xFFFFC23D;
         case "Cyan", "Ice" -> 0xFF4FE3FF;
         case "Black" -> 0xFF000000;
         case "Purple", "Violet" -> 0xFF8B4DFF;
         case "Pink", "Rose" -> 0xFFFF6FB5;
         case "Blue" -> 0xFF4D8BFF;
         case "Green" -> 0xFF3FD07A;
         case "Ember", "Orange" -> 0xFFFF8A4B;
         default -> 0;
      };
   }

   private Config.Setting dropSetting() {
      if (this.dropKey != null && this.settingsFor != null) {
         for (Config.Setting s : Config.SETTINGS.getOrDefault(this.settingsFor, List.of())) {
            if (s.key().equals(this.dropKey) && s.choices() != null) {
               return s;
            }
         }
      }

      return null;
   }

   private int dropRows(Config.Setting s) {
      return Math.min(s.choices().length, (H - 40) / DROP_ROW);
   }

   /** Выпадающий список вариантов поверх окна настроек. */
   private void drawDrop(DrawContext ctx, int mx, int my, int acc) {
      Config.Setting s = this.dropSetting();
      if (s == null) {
         return;
      }

      int n = this.dropRows(s);
      this.dropScroll = Math.max(0, Math.min(s.choices().length - n, this.dropScroll));
      float lin = Math.min(1.0F, (System.currentTimeMillis() - this.dropAt) / 220.0F);
      float open = 1.0F - (1.0F - lin) * (1.0F - lin) * (1.0F - lin);
      int h = Math.round((n * DROP_ROW + 8) * (0.4F + 0.6F * open));
      LiquidUI.surface(ctx, this.dropX - 2, this.dropY + 2, DROP_W + 4, h + 2, 12, 0x50000000);
      LiquidUI.panel(ctx, this.dropX, this.dropY, DROP_W, h, 11, 0xFF16192A);
      Ui.ring(ctx, this.dropX, this.dropY, DROP_W, h, 11, 0x80FFFFFF);
      int cur = Config.setting(this.settingsFor, s.key());

      for (int k = 0; k < n; k++) {
         int i = k + this.dropScroll;
         int ry = this.dropY + 4 + k * DROP_ROW;
         if (ry + DROP_ROW > this.dropY + h) {
            break;
         }

         boolean hov = mx >= this.dropX && mx < this.dropX + DROP_W && my >= ry && my < ry + DROP_ROW;
         if (i == cur || hov) {
            LiquidUI.surface(ctx, this.dropX + 4, ry + 1, DROP_W - 8, DROP_ROW - 2, 7, i == cur ? acc & 0xFFFFFF | 0xD0000000 : 0x40FFFFFF);
         }

         int sc = swatch(s.choices()[i]);
         if (sc != 0) {
            LiquidUI.surface(ctx, this.dropX + 10, ry + 5, 8, 8, 4, sc);
         }

         Ui.draw(ctx, this.textRenderer, Ui.trim(this.textRenderer, s.choices()[i], DROP_W - 30), this.dropX + (sc != 0 ? 23 : 11), ry + 5, -1, false);
      }
   }

   private void toggleRow(DrawContext ctx, int ry, int acc) {
      String id = this.settingsFor;
      boolean on = Config.get(id);
      Ui.draw(ctx, this.textRenderer, "Enabled", this.sx + 14, ry + 8, -1, false);
      int tx = this.sx + this.sw - 40;
      if (on) Ui.themeBand(ctx, tx, ry+5, 26,14,7,Config.theme(),1F);
      else LiquidUI.surface(ctx, tx, ry+5,26,14,7,0xC0141A28);
      LiquidUI.surface(ctx, tx + (on ? 14 : 2), ry + 7, 10, 10, 5, -1);
      this.hits.add(0, new MenuScreen.Hit(tx - 4, ry + 2, 34, 20, () -> Config.toggle(id), null));
   }

   private void setSlider(MenuScreen.Row r, double mx) {
      double f = Math.max(0.0, Math.min(1.0, (mx - (double)r.trackX()) / (double)Math.max(1, r.trackW())));
      int v = r.s().min() + (int)Math.round(f * (double)(r.s().max() - r.s().min()));
      Config.setSettingQuiet(this.settingsFor, r.s().key(), v);
   }

   private boolean inSettings(double mx, double my) {
      return this.settingsFor != null && mx >= this.sx && mx < this.sx + this.sw && my >= this.sy && my < this.sy + this.sh;
   }

   public boolean mouseClicked(Click click, boolean doubled) {
      double mouseX = click.x();
      double mouseY = click.y();
      int button = click.button();
      if (this.closing) {
         return true;
      }

      double mx = this.localX(mouseX);
      double my = this.localY(mouseY);
      if(stylesOpen){chooseStyle(mx,my,button);return true;}
      this.searching = false;
      if(bindTarget!=null){bindTarget=null;return true;}
      if(button==2 && !cosmeticsTab && settingsFor==null && underCursor!=null && !underCursor.equals("configs") && Config.get("quickbind")){
         bindTarget=underCursor;return true;
      }
      if (cosmeticsTab && !syncDialog && !wardrobe && this.query.isEmpty() && button == 0 && mx >= this.pvX && mx < this.pvX + this.pvW && my >= this.pvY && my < this.pvY + this.pvH) {
         this.dragPreview = true;
         return true;
      }

      Config.Setting drop = this.dropSetting();
      if (drop != null) {
         int k = (int)Math.floor((my - this.dropY - 4) / DROP_ROW);
         if (mx >= this.dropX && mx < this.dropX + DROP_W && k >= 0 && k < this.dropRows(drop)) {
            Config.setSetting(this.settingsFor, drop.key(), Math.min(drop.choices().length - 1, k + this.dropScroll));
            toast(drop.label()+"  ·  "+drop.choices()[Config.setting(settingsFor,drop.key())]);
         }

         this.dropKey = null;
         return true;
      }

      if (this.inSettings(mx, my)) {
         for (MenuScreen.Row r : this.rows) {
            if (mx >= r.x() && mx < r.x() + r.w() && my >= r.y() && my < r.y() + r.h()) {
               if(binary(r.s())){
                  Config.setSetting(settingsFor,r.s().key(),1-Config.setting(settingsFor,r.s().key()));
                  MenuAudio.play("tap");
               } else if (r.s().choices() != null) {
                  this.dropKey = r.s().key();
                  this.dropAt = System.currentTimeMillis();
                  this.dropScroll = Math.clamp(Config.setting(settingsFor,r.s().key())-dropRows(r.s())/2,0,Math.max(0,r.s().choices().length-dropRows(r.s())));
                  int height = this.dropRows(r.s()) * DROP_ROW + 8;
                  int bottom = (int)this.localY(this.height) - 4;
                  this.dropX = r.x() + r.w() - DROP_W;
                  this.dropY = Math.clamp(r.y()+24,(int)localY(0)+4,bottom-height);
               } else if (button == 0) {
                  this.setSlider(r, mx);
                  this.dragRow = r;
               }

               return true;
            }
         }
      }

      boolean panelClick=inSettings(mx,my);
      for (MenuScreen.Hit h : this.hits) {
         // карточки под окном настроек не нажимаются
         boolean underPanel=panelClick && !(inSettings(h.x(),h.y()) && (h.w()==34 || h.w()==24 && h.h()==22));
         if (!underPanel && h.in(mx, my)) {
            if (button == 0) {
               h.action().run();
               MenuAudio.play("tap");
               return true;
            }

            if (button == 1 && h.alt() != null) {
               MenuAudio.play("tap");
               h.alt().run();
               return true;
            }
         }
      }

      return true;
   }

   public boolean mouseDragged(Click click, double dx, double dy) {
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      if (this.dragPreview) {
         desiredYaw+=(float)dx*.9F;
         desiredPitch = Math.clamp(desiredPitch - (float)dy * 0.75F, -85F, 85F);
         return true;
      } else if (this.dragRow != null) {
         this.setSlider(this.dragRow, this.localX(mx));
         return true;
      } else {
         return super.mouseDragged(click, dx, dy);
      }
   }

   public boolean mouseReleased(Click click) {
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      if (this.dragPreview) {
         this.dragPreview = false;
         return true;
      } else if (this.dragRow != null) {
         toast(dragRow.s().label()+"   "+Config.setting(settingsFor,dragRow.s().key()));
         this.dragRow = null;
         Config.save();
         return true;
      } else {
         return super.mouseReleased(click);
      }
   }

   public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
      if(stylesOpen){styleFirst=Math.clamp(styleFirst-(int)Math.signum(scrollY)*2,0,Look.MENU.length-VISIBLE);return true;}
      if (cosmeticsTab){
         if(!syncDialog && !wardrobe && mx>=pvX && mx<pvX+pvW && my>=pvY && my<pvY+pvH)
            zoomTarget=Math.clamp(zoomTarget+(float)scrollY*.12F,.65F,2.4F);
         else if(!syncDialog&&!wardrobe&&mx>=pvX+pvW&&my>=pvY)
            wardrobePage=Math.clamp(wardrobePage-(int)Math.signum(scrollY),0,lastPage);
         return true;
      }
      int step = (int)Math.signum(scrollY);
      if (this.dropSetting() != null) {
         this.dropScroll -= step;
      } else if (this.inSettings(this.localX(mx), this.localY(my))) {
         this.setScroll = Math.max(0, Math.min(this.setMaxScroll, this.setScroll - step));
         MenuMemory.put("settings."+settingsFor,setScroll);
      } else {
         this.scroll = Math.max(0, Math.min(this.maxScroll, this.scroll - step));
         if((!themes || !query.isEmpty()) && maxScroll>0)MenuMemory.put(page,scroll);
      }

      return true;
   }

   public boolean charTyped(CharInput input) {

      if (this.searching && !Character.isISOControl(input.codepoint()) && this.query.codePointCount(0,this.query.length()) < 64) {
         this.query += Character.toString(input.codepoint());
         this.scroll=0;

         return true;
      } else {
         return super.charTyped(input);
      }
   }

   public boolean keyPressed(KeyInput input) {
      if(stylesOpen){if(input.key()==256)stylesOpen=false;return true;}
      int keyCode = input.key();
      int modifiers = input.modifiers();
      if(bindTarget!=null){
         if(keyCode==256){bindTarget=null;return true;}
         if(keyCode<32 || keyCode>=340)return true;
         Utility.binds.values().removeIf(bindTarget::equals);
         if(keyCode!=261)Utility.binds.put(keyCode,bindTarget);
         Utility.save();toast(bindTarget+(keyCode==261?"  ·  Unbound":"  ·  Key "+keyCode));bindTarget=null;return true;
      }
      if(Config.get("spotlight") && keyCode==75 && (modifiers&2)!=0){client.setScreen(new AuroraScreen(this));return true;}
      if (this.closing) {
         return true;
      } else if (keyCode==344) {
         this.close();
         return true;
      } else if (keyCode==70 && (modifiers & 2)!=0 && !cosmeticsTab) {
         searching=true;settingsFor=null;dropKey=null;themes=false;
         return true;
      } else if (keyCode==256 && dropKey!=null) {
         dropKey=null;
         return true;
      } else if (cosmeticsTab && keyCode == 256) {
         if(syncDialog)syncDialog=false; else if (wardrobe) wardrobe=false; else leaveCosmetics();
         return true;
      } else if (!this.searching) {
         if (keyCode == 256 && this.settingsFor != null) {
            this.settingsFor = null;
            return true;

         } else {
            return super.keyPressed(input);
         }
      } else {
         if (keyCode == 259 && (modifiers & 2)!=0) {
            this.query="";
            this.scroll=0;
         } else if (keyCode == 259 && !this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.offsetByCodePoints(this.query.length(),-1));
            this.scroll=0;

         } else if (keyCode == 256 || keyCode == 257) {
            this.searching = false;
         }

         return true;
      }
   }

   public void close() {
      if (!this.closing) {
         MenuAudio.play("close");
         if(Config.setting("menustyle","motion")==3){Config.save();super.close();return;}
         this.closing = true;
         this.closeStart = System.currentTimeMillis();
         Config.save();
      }
   }

   public void tick() {
      super.tick();
      if (this.closing && System.currentTimeMillis() - this.closeStart >= (Config.get("menustyle")?19000/Config.setting("menustyle","speed"):190)) {
         super.close();
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Hit(int x, int y, int w, int h, Runnable action, Runnable alt) {
      boolean in(double mx, double my) {
         if(h==37&&(w==342||w==168||w==24))return mx<x+w && Petal.inside(mx-x,my-y,w==24?168:w,h,Petal.radius());
         return mx >= (double)this.x && mx < (double)(this.x + this.w) && my >= (double)this.y && my < (double)(this.y + this.h);
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Row(Config.Setting s, int x, int y, int w, int h, int trackX, int trackW) {
   }
}
