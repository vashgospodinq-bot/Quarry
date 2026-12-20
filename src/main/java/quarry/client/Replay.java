package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Local, silent ring buffer. Only one GPU readback may be pending. */
final class Replay extends Screen {
   private static final Identifier ID=Identifier.of("quarry_client","runtime/replay");
   private static final int W=320,H=180;
   private record Frame(long stamp,NativeImage image){}
   private static final ArrayDeque<Frame> frames=new ArrayDeque<>();
   private static long next;
   private static int generation;
   private static boolean busy,open,failed;
   private static Object world;
   private final long start=System.nanoTime();
   private final Frame[] clip=frames.toArray(Frame[]::new);
   private int index=-1;
   private NativeImageBackedTexture texture;
   private Replay(){super(Text.literal("Quarry Replay"));}
   static void clear(){
      generation++;open=false;
      while(!frames.isEmpty())frames.removeFirst().image.close();
      world=null;
   }
   static String play(){
      if(frames.size()<2)return "Включи Replay и подожди пару секунд";
      open=true;return "Replay · Esc для выхода";
   }
   static void tick(MinecraftClient mc){
      if(!Config.get("replay")||mc.world==null||mc.world!=world||Config.get("streamer")){
         if(mc.currentScreen instanceof Replay)mc.setScreen(null);
         if(world!=null)clear();
         if(!Config.get("replay"))failed=false;
         if(mc.world==null||!Config.get("replay")||Config.get("streamer"))return;
         world=mc.world;
      }
      if(mc.currentScreen instanceof Replay)return;
      long stamp=System.nanoTime();
      while(!frames.isEmpty()&&stamp-frames.getFirst().stamp>30_000_000_000L)frames.removeFirst().image.close();
      if(open&&mc.currentScreen==null){open=false;if(frames.size()>1)mc.setScreen(new Replay());return;}
      if(mc.currentScreen!=null||!mc.isWindowFocused()){next=stamp+150_000_000L;return;}
      if(busy||stamp<next||failed)return;
      next=stamp+125_000_000L;
      int token=generation;
      busy=true;
      try{
         ScreenshotRecorder.takeScreenshot(mc.getFramebuffer(),source->mc.execute(()->{
            try(source){
               if(token!=generation||mc.currentScreen!=null||mc.world!=world||Config.get("streamer"))return;
               NativeImage img=new NativeImage(W,H,false);
               try{
                  source.resizeSubRectTo(0,0,source.getWidth(),source.getHeight(),img);
                  if(frames.size()>=240)frames.removeFirst().image.close();
                  frames.addLast(new Frame(stamp,img));
               }catch(RuntimeException e){img.close();failed=true;Hud.notice("Replay · ошибка кадра");}
            }finally{busy=false;}
         }));
      }catch(RuntimeException e){busy=false;failed=true;Hud.notice("Replay недоступен");}
   }
   @Override public boolean shouldPause(){return false;}
   @Override public void removed(){
      if(texture!=null)client.getTextureManager().destroyTexture(ID);
      texture=null;
   }
   @Override public void render(DrawContext g,int mx,int my,float delta){
      long length=clip[clip.length-1].stamp-clip[0].stamp+125_000_000;
      long t=(System.nanoTime()-start)%length;
      int k=0;
      while(k+1<clip.length&&clip[k+1].stamp-clip[0].stamp<=t)k++;
      if(texture==null){
         texture=new NativeImageBackedTexture(()->"Quarry Replay",W,H,false);
         client.getTextureManager().registerTexture(ID,texture);
      }
      if(index!=k){texture.getImage().copyFrom(clip[k].image);texture.upload();index=k;}
      g.fill(0,0,width,height,0xff070813);
      g.drawTexture(RenderPipelines.GUI_TEXTURED,ID,0,0,0F,0F,width,height,W,H,W,H);
      Ui.rrect(g,12,height-29,width-24,23,9,0xd00a0a18);
      Ui.draw(g,textRenderer,"REPLAY   "+(t/1000000000)+" / "+Math.round(length*1e-9)+" s    ·    Esc",20,height-24,-1,false);
      g.fill(20,height-12,20+(int)((width-40)*t/length),height-10,Config.uiAccent());
   }
}
