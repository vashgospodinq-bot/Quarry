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
   private final float[][] colors={hsv(Config.customA),hsv(Config.customB),hsv(Config.customMid==0?Ui.lerp(Config.customA,Config.customB,.5F):Config.customMid)};
   private boolean middle=Config.customMid!=0;
   private int selected,drag;
   private boolean registered;

   PaletteScreen(Screen parent) {
      super(Text.literal("Color Picker"));
      this.parent=parent;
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
      if (registered) client.getTextureManager().destroyTexture(WHEEL);
      registered=false;
   }
   @Override public boolean shouldPause() { return false; }
   @Override public void close() { client.setScreen(parent); }

   @Override public void render(DrawContext ctx,int mx,int my,float delta) {
      int x=width/2-150,y=height/2-108;
      ctx.fill(0,0,width,height,0xA2080B18);
      LiquidUI.panel(ctx,x,y,300,216,16,0xF3161B2D);
      Ui.ring(ctx,x,y,300,216,16,0x52CCDBFF);
      Ui.text(ctx,textRenderer,"Custom gradient",x+16,y+13,-1,1.15F,true,false);
      for(int i=0;i<3;i++){
         int left=x+156+44*i;
         for(int k=0;k<10;k++)ctx.fill(left+k*4,y+10,left+k*4+4,y+24,Ui.lerp(Config.gradients[2*i],Config.gradients[2*i+1],k/9F));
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
      for (int i=0;i<3;i++) {
         int by=y+34+i*23;
         LiquidUI.surface(ctx,x+156,by,128,21,7,0x66404D70);
         Ui.ring(ctx,x+156,by,128,21,7,selected==i?-1:0x36FFFFFF);
         LiquidUI.surface(ctx,x+162,by+3,15,15,6,rgb(i));
         Ui.draw(ctx,textRenderer,String.format("%s    #%06X",i==0?"A":i==1?"B":middle?"Mid":"Off",rgb(i)&0xFFFFFF),x+186,by+7,-1,false);
      }
      Ui.draw(ctx,textRenderer,"Brightness   "+Math.round(c[2]*100)+"%",x+156,y+107,0xFFE3EAFF,false);
      for (int i=0;i<128;i++) ctx.fill(x+156+i,y+122,x+157+i,y+131,Color.HSBtoRGB(c[0],c[1],i/127F));
      int thumb=x+156+Math.round(127*c[2]);
      LiquidUI.surface(ctx,thumb-2,y+119,5,15,2,-1);
      double phase=Config.themePhase();
      for (int i=0;i<128;i++) {
         int col=Config.gradient(rgb(0),middle?rgb(2):0,rgb(1),.5F+.5F*(float)Math.sin(phase+4.6*i/128));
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
      if(x>=156&&x<284&&y>=7&&y<29){
         int index=(int)((x-156)/44)*2;
         if(click.button()==1){
            Config.gradients[index]=rgb(0);Config.gradients[index+1]=rgb(1);Config.save();
         }else if(click.button()==0){
            colors[0]=hsv(Config.gradients[index]);colors[1]=hsv(Config.gradients[index+1]);
         }
         MenuAudio.play("tap");
         return true;
      }
      if(x>=156 && x<284 && y>=80 && y<102){
         middle=click.button()==0;selected=middle?2:0;return true;
      }
      if (click.button()!=0) return false;
      if (Math.hypot(x-78,y-98)<=65) drag=1;
      else if (x>=152 && x<=288 && y>=116 && y<=136) drag=2;
      else if (x>=156 && x<284 && y>=34 && y<80) selected=y<57?0:1;
      else if (y>=176 && y<202 && (x>=14 && x<142 || x>=156 && x<284)) {
         if (x>=156) {
            Config.customA=rgb(0);
            Config.customB=rgb(1);Config.customMid=middle?rgb(2):0;
            Config.setTheme(Config.CUSTOM);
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
