package quarry.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

final class StudioScreen extends Screen {
   private static final String[] EFFECTS = {"galaxyhand","liquidglass","dynamicsky","skyfx","customfog","butterflies","edge_glow"};
   private static final String[] NAMES = {"Galaxy Hand","Liquid Glass","Dynamic Sky","Sky Shaders","Custom Fog","Butterflies","Edge Glow"};
   static volatile Map<String,Boolean> preview;
   final boolean editor;
   private final java.util.Map<String,Integer> originalInk=new java.util.HashMap<>(Config.inks);
   private final Screen parent;
   private final Map<String,double[]> positions = new HashMap<>();
   private final Map<String,Float> scales = new HashMap<>();
   private final Map<String,Integer> originalOptions=HudMenu.snapshot();
   private boolean committed, enabled = true;
   private int effect;
   private Map<String,Boolean> staged=Map.of();
   void stage(Map<String,Boolean> layers){
      staged=Map.copyOf(layers);
      preview=staged;
   }

   StudioScreen(Screen parent, boolean editor) {
      super(Text.literal(editor ? "HUD Editor" : "Live Preview"));
      this.parent = parent;
      this.editor = editor;
      if (editor) {
         Config.HUD_POS.forEach((id,p)->positions.put(id,p.clone()));
         scales.putAll(Config.HUD_SCALE);
      } else updatePreview();
   }

   private void updatePreview() {
      Map<String,Boolean> changes = new HashMap<>();
      changes.put(EFFECTS[effect],enabled);
      if (enabled && effect < 4) changes.put(EFFECTS[effect ^ 1],false);
      preview = Map.copyOf(changes);
   }

   @Override public boolean shouldPause() { return false; }
   @Override public void renderBackground(DrawContext ctx,int mx,int my,float delta) {}
   @Override public void close() { client.setScreen(parent); }
   @Override public void removed() {
      preview = null;HudMenu.close();
      if (editor && !committed) {
         HudMenu.restore(originalOptions);
         Config.HUD_POS.clear();
         Config.HUD_POS.putAll(positions);
         Config.HUD_SCALE.clear();
         Config.HUD_SCALE.putAll(scales);Config.inks.clear();Config.inks.putAll(originalInk);
      }
   }

   private int left() { return (width-300)/2; }
   boolean toolbar(double x,double y) {
      return y>=height-45 && x>=left()-4 && x<left()+304;
   }
   private int button(double x,double y) {
      if (!toolbar(x,y) || y<height-27 || y>=height-5 || x<left() || x>=left()+300) return -1;
      return (int)(x-left())/60;
   }
   @Override public void render(DrawContext ctx,int mx,int my,float delta) {
      if (editor) {
         if (grid>=4) {
            int step=grid==4?8:grid;
            for (int gx=0;gx<width;gx+=step) ctx.fill(gx,0,gx+1,height,0x0DFFFFFF);
            for (int gy=0;gy<height;gy+=step) ctx.fill(0,gy,width,gy+1,0x0DFFFFFF);
         }
         ctx.fill(width/2,0,width/2+1,height,0x34FFFFFF);
         ctx.fill(0,height/2,width,height/2+1,0x34FFFFFF);
      }
      int x=left(), y=height-45;
      LiquidUI.panel(ctx,x-4,y,308,44,10,0xED101525);
      String hint=editor ? "Drag   /   Wheel scale   /   MMB color   /   RMB settings   /   Grid "+grid : "Live Preview    /    "+NAMES[effect];
      if(editor)hint=System.nanoTime()<until?feedback:"Ctrl+Z / Y   ·   Ctrl+C / V   ·   Ctrl+рамка  ×"+selected.size()+"   ·   Grid "+grid;
      float size=Math.min(.95F,290F/Ui.width(textRenderer,hint,true));
      Ui.text(ctx,textRenderer,hint,width/2-Math.round(Ui.width(textRenderer,hint,true)*size/2),y+5,-1,size,true,false);
      String[] labels=editor ? new String[]{"Cancel","Reset","Grid -","Grid +","Save"} :
         new String[]{"Cancel","<",enabled?"On":"Off",">","Apply"};
      for (int i=0;i<5;i++) {
         int bx=x+60*i;
         if (i==4) Ui.themeBand(ctx,bx,y+18,58,22,7,Config.theme(),.68F);
         else LiquidUI.surface(ctx,bx,y+18,58,22,7,i==button(mx,my)?0x634F709F:0x392E537B);
         Ui.draw(ctx,textRenderer,labels[i],bx+29-Ui.w(textRenderer,labels[i])/2,y+25,-1,false);
      }
   }

   int grid=1;
   final java.util.Set<String> selected=new java.util.HashSet<>();
   private final java.util.Deque<State> undo=new java.util.ArrayDeque<>(),redo=new java.util.ArrayDeque<>();
   private record State(Map<String,double[]> xy,Map<String,Float> sizes,Map<String,Integer> styles,Map<String,Integer> options){
      static State take(){
         Map<String,double[]> xy=new HashMap<>();
         Config.HUD_POS.forEach((k,v)->xy.put(k,v.clone()));
         return new State(xy,new HashMap<>(Config.HUD_SCALE),new HashMap<>(Config.inks),HudMenu.snapshot());
      }
      void restore(){
         Config.HUD_POS.clear();xy.forEach((k,v)->Config.HUD_POS.put(k,v.clone()));
         Config.HUD_SCALE.clear();Config.HUD_SCALE.putAll(sizes);
         Config.inks.clear();Config.inks.putAll(styles);HudMenu.restore(options);
      }
   }
   void mark(){
      if(undo.size()>=32)undo.removeLast();
      undo.push(State.take());redo.clear();
   }
   private State mirror;
   @Override public boolean keyReleased(net.minecraft.client.input.KeyInput key){
      if(key.key()==77&&mirror!=null){mirror.restore();mirror=null;return true;}
      return super.keyReleased(key);
   }
   private String hovered,feedback;
   private long until;
   private final int[] clipboard=new int[5];
   private boolean copied;
   private static final String[] fields={"","style.","alpha.","motion.","shape."};
   void hover(String id){hovered=id;}
   void feedback(String text){feedback=text;until=System.nanoTime()+1600000000L;}
   @Override public boolean keyPressed(net.minecraft.client.input.KeyInput key){
      if(editor&&key.key()==77){
         if(mirror==null){
            mirror=State.take();new State(positions,scales,originalInk,originalOptions).restore();
            feedback("Исходный HUD · отпусти M");
         }
         return true;
      }
      if(mirror!=null)return true;
      if(!editor||(key.modifiers()&2)==0)return super.keyPressed(key);
      int k=key.key();
      if(k==90||k==89){
         boolean back=k==90&&(key.modifiers()&1)==0;
         var from=back?undo:redo;
         if(!from.isEmpty()){
            (back?redo:undo).push(State.take());from.pop().restore();HudMenu.close();
            feedback(back?"Отменено":"Возвращено");
         }
         return true;
      }
      if(hovered!=null&&(k==67||k==86)){
         if(k==86&&!copied)return true;
         if(k==86)mark();
         for(int i=0;i<fields.length;i++){
            String field=fields[i]+hovered;
            if(k==67)clipboard[i]=Config.inks.getOrDefault(field,0);
            else Config.inks.put(field,clipboard[i]);
         }
         copied=true;feedback(k==67?"Стиль скопирован":"Стиль применён");return true;
      }
      return super.keyPressed(key);
   }
   @Override public boolean mouseClicked(Click click,boolean twice) {
      if(mirror!=null)return true;
      int i=button(click.x(),click.y());
      if (i<0 || click.button()!=0) return true;
      MenuAudio.play("tap");
      if (i==0) close();
      else if (i==4) {
         preview=null;
         committed=true;
         if (editor) Config.applyLayers(staged);
         else if (Config.saved(EFFECTS[effect])!=enabled) Config.toggle(EFFECTS[effect]);
         close();
      } else if (editor) {
         if (i==1) { mark();Config.HUD_POS.clear(); Config.HUD_SCALE.clear(); Config.inks.keySet().removeIf(k->!k.startsWith("aim_")); }
         else grid=Math.clamp(i==2 ? grid/2 : grid*2,1,16);
      } else {
         if (i==2) enabled=!enabled;
         else { effect=Math.floorMod(effect+i-2,EFFECTS.length); enabled=true; }
         updatePreview();
      }
      return true;
   }

   @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
      if (mirror==null && editor && !toolbar(x,y) && dy!=0 && hovered!=null) {mark();Hud.scaleAt(x,y,dy>0?1:-1);}
      return true;
   }
}
