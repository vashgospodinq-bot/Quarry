package quarry.client;

import java.awt.Color;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class PaletteScreen extends Screen {
   private static final Identifier WHEEL=Identifier.of("quarry_client","runtime/wheel");
   private final Screen parent;
   private final float[][] colors=new float[7][];
   private int count;
   private int[] stops(){
      int[] result=new int[count];
      for(int i=0;i<count;i++)result[i]=rgb(i);
      return result;
   }
   private void load(int[] values){
      count=values.length;selected=0;
      for(int i=0;i<count;i++)colors[i]=hsv(values[i]);
   }
   private int selected,drag;
   private final java.util.ArrayDeque<Integer> undo=new java.util.ArrayDeque<>();
   private String status="";
   private void remember(){
      int v=rgb(selected);
      if(undo.isEmpty()||undo.peek()!=v)undo.push(v);
      if(undo.size()>16)undo.removeLast();
   }
   private boolean registered,committed;
   private final int oldTheme=Config.theme();
   private final int[] oldStops=Spectrum.active.clone();
   private boolean live(){return parent==null&&Config.get("livecolor");}
   @Override public void renderBackground(DrawContext g,int x,int y,float d){}

   PaletteScreen(Screen parent) {
      super(Text.literal("Color Picker"));
      this.parent=parent;load(Spectrum.active);
   }

   private static float[] hsv(int rgb) {
      return Color.RGBtoHSB(rgb>>16&255,rgb>>8&255,rgb&255,null);
   }
   private int rgb(int i) {
      float[] c=colors[i];
      return Color.HSBtoRGB(c[0],c[1],c[2]);
   }
   private static float hue(double x,double y) {
      return (float)(Math.atan2(y,x)/Math.TAU);
   }

   @Override protected void init() {
      if (registered) return;
      NativeImage wheel=new NativeImage(256,256,false);
      for (int y=0;y<256;y++) for (int x=0;x<256;x++) {
         double dx=x-127.5, dy=y-127.5, d=Math.hypot(dx,dy);
         int alpha=(int)(255*Math.clamp(128-d,0,1));
         wheel.setColorArgb(x,y,(alpha<<24)|(Color.HSBtoRGB(hue(dx,dy),(float)(d/128),1)&0xFFFFFF));
      }
      client.getTextureManager().registerTexture(WHEEL,new NativeImageBackedTexture(()->"Quarry color wheel",wheel));
      registered=true;
   }
   @Override public void removed() {
      if(parent==null&&!committed){Spectrum.apply(oldStops);Config.previewTheme(oldTheme);}
      if (registered) client.getTextureManager().destroyTexture(WHEEL);
      registered=false;
   }
   @Override public boolean shouldPause() { return false; }
   @Override public void close() { client.setScreen(parent); }

   @Override public void render(DrawContext ctx,int mx,int my,float delta) {
      int x=width/2-150,y=height/2-108;
      if(live()){Spectrum.apply(stops());Config.previewTheme(Config.CUSTOM);}
      else ctx.fill(0,0,width,height,0xA2080B18);
      LiquidUI.panel(ctx,x,y,300,216,16,0xF3161B2D);
      Ui.ring(ctx,x,y,300,216,16,0x52CCDBFF);
      Ui.text(ctx,textRenderer,"Custom gradient",x+16,y+13,-1,1.15F,true,false);
      for(int i=0;i<3;i++){
         int left=x+156+44*i;
         int[] slot=Spectrum.slots[i];
         for(int k=0;k<10;k++)ctx.fill(left+k*4,y+10,left+k*4+4,y+24,slot!=null?Spectrum.sample(slot,k/9F):Ui.lerp(Config.gradients[2*i],Config.gradients[2*i+1],k/9F));
         Ui.ring(ctx,left,y+10,40,14,1,0x55ffffff);
      }
      if(mx>=x+156&&mx<x+284&&my>=y+7&&my<y+29)
         Ui.text(ctx,textRenderer,"LMB load  /  RMB save",x+156,y+25,-1,.75F,false,false);
      float[] c=colors[selected];
      int level=Math.round(255*c[2]);
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED,WHEEL,x+14,y+34,0F,0F,128,128,128,128,0xFF000000|level*0x10101);
      int px=x+78+(int)Math.round(63*c[1]*Math.cos(c[0]*Math.TAU));
      int py=y+98+(int)Math.round(63*c[1]*Math.sin(c[0]*Math.TAU));
      Ui.ring(ctx,px-5,py-5,11,11,5,0xFF111421);
      Ui.ring(ctx,px-4,py-4,9,9,4,-1);
      for(int i=0;i<Math.min(7,count+1);i++){
         int left=x+156+i%4*33,by=y+35+i/4*23;
         Ui.rrect(ctx,left,by,28,19,6,i==count?0x45445380:rgb(i));
         Ui.ring(ctx,left,by,28,19,6,selected==i?-1:0x44ffffff);
         if(i==count)Ui.draw(ctx,textRenderer,"+",left+11,by+5,-1,false);
      }
      Ui.draw(ctx,textRenderer,String.format("#%06X   %d/7",rgb(selected)&0xffffff,count),x+156,y+84,-1,false);
      Ui.text(ctx,textRenderer,status.isEmpty()?"ЛКМ копия · ПКМ вставка · СКМ ↶":status,x+156,y+95,0xffb8bad9,.64F,false,false);
      Ui.draw(ctx,textRenderer,"Brightness   "+Math.round(c[2]*100)+"%",x+156,y+107,0xFFE3EAFF,false);
      for (int i=0;i<128;i++) ctx.fill(x+156+i,y+122,x+157+i,y+131,Color.HSBtoRGB(c[0],c[1],i/127F));
      int thumb=x+156+Math.round(127*c[2]);
      LiquidUI.surface(ctx,thumb-2,y+119,5,15,2,-1);
      int[] preview=stops();
      double phase=Config.themePhase();
      for (int i=0;i<128;i++) {
         int col=Spectrum.sample(preview,.5F+.5F*(float)Math.sin(phase+4.6*i/128));
         ctx.fill(x+156+i,y+144,x+157+i,y+161,col);
      }
      LiquidUI.surface(ctx,x+161,y+146,54,13,4,0xbe101227);
      Ui.draw(ctx,textRenderer,"Quarry",x+166,y+149,-1,false);
      LiquidUI.surface(ctx,x+265,y+146,13,13,6,-1);
      for (int i=0;i<2;i++) {
         int bx=x+14+i*142;
         LiquidUI.surface(ctx,bx,y+176,128,26,8,i==0?0x553D5177:0xFF5265B2);
         String label=i==0?"Cancel":"Apply gradient";
         Ui.draw(ctx,textRenderer,label,bx+64-Ui.w(textRenderer,label)/2,y+185,-1,false);
      }
   }

   private void change(double x,double y) {
      float[] c=colors[selected];
      if (drag==1) {
         c[0]=hue(x-78,y-98);
         c[1]=(float)Math.min(1,Math.hypot(x-78,y-98)/63);
      } else if (drag==2) c[2]=(float)Math.clamp((x-156)/127,0,1);
   }
   @Override public boolean mouseClicked(Click click,boolean twice) {
      double x=click.x()-width/2+150,y=click.y()-height/2+108;
      status="";
      if(x>=156&&x<284&&y>=80&&y<104){
         if(click.button()==0){
            client.keyboard.setClipboard(String.format("#%06X",rgb(selected)&0xffffff));
            status="HEX скопирован";
         }else if(click.button()==1){
            int value=ColorInput.parseColor(client.keyboard.getClipboard());
            if(value<0)status="Нужен #RRGGBB или R,G,B";
            else{remember();colors[selected]=hsv(value);status="Цвет вставлен";}
         }else if(click.button()==2){
            if(!undo.isEmpty())colors[selected]=hsv(undo.pop());
            else status="История пуста";
         }
         return true;
      }
      if(x>=156&&x<284&&y>=7&&y<29){
         int index=(int)((x-156)/44)*2;
         if(click.button()==1){
            Spectrum.slots[index/2]=stops();Config.gradients[index]=rgb(0);Config.gradients[index+1]=rgb(count-1);Config.save();
         }else if(click.button()==0){
            int[] saved=Spectrum.slots[index/2];load(saved!=null?saved:new int[]{Config.gradients[index],Config.gradients[index+1]});
         }
         MenuAudio.play("tap");
         return true;
      }
      if(x>=156 && x<284 && y>=35 && y<78){
         int i=(int)((x-156)/33)+4*(int)((y-35)/23);
         if(i==count && count<7 && click.button()==0){
            float[] last=colors[count-1];
            colors[count]=new float[]{(last[0]+.13F)%1,Math.max(.5F,last[1]),Math.max(.65F,last[2])};
            selected=count++;
         }else if(i<count && click.button()==1 && count>2){
            System.arraycopy(colors,i+1,colors,i,count-i-1);
            count--;selected=Math.min(i,count-1);
         }else if(i<count)selected=i;
         return true;
      }
      if (click.button()!=0) return false;
      if (Math.hypot(x-78,y-98)<=65){remember();drag=1;}
      else if (x>=152 && x<=288 && y>=116 && y<=136){remember();drag=2;}

      else if (y>=176 && y<202 && (x>=14 && x<142 || x>=156 && x<284)) {
         if (x>=156) {
            Spectrum.apply(stops());
            committed=true;Config.setTheme(Config.CUSTOM);
         }
         MenuAudio.play("tap");
         close();
      }
      change(x,y);
      return true;
   }
   @Override public boolean mouseDragged(Click click,double dx,double dy) {
      change(click.x()-width/2+150,click.y()-height/2+108);
      return true;
   }
   @Override public boolean mouseReleased(Click click) { drag=0; return true; }
}
