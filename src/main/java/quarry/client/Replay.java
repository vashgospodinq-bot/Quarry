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
   private static int seconds=30;
   private long cursor,last=System.nanoTime();
   private boolean paused;
   private double rate=1;
   private Frame[] selected(){
      long from=frames.getLast().stamp-seconds*1_000_000_000L;
      Frame[] result=frames.stream().filter(f->f.stamp>=from).toArray(Frame[]::new);
      return result.length>=2?result:frames.toArray(Frame[]::new);
   }
   private final Frame[] clip=selected();
   private int index=-1,cutIn=0,cutOut=clip.length-1;
   private static volatile boolean exporting;
   private boolean fade=true;
   private String status="";
   private static boolean enabled(){return Config.get("replay")||Config.get("director");}
   private void export(){
      if(exporting||client==null||Config.get("streamer"))return;
      if(cutOut<=cutIn){status="Выбери отрезок";return;}
      var mc=client;
      var destination=mc.runDirectory.toPath().resolve("quarry-movies");
      var copied=new java.util.ArrayList<int[]>();
      int span=Math.max(1,Math.min(240,(int)Math.round((clip[cutOut].stamp-clip[cutIn].stamp)/125000000.)+1));
      int k=cutIn;
      for(int i=0;i<span;i++){
         long at=clip[cutIn].stamp+i*125000000L;
         while(k<cutOut&&clip[k+1].stamp<=at)k++;
         int[] pixels=new int[W*H];
         int alpha=fade?Math.min(4,Math.min(i+1,span-i)):4;
         for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            int v=clip[k].image.getColorArgb(x,y);
            pixels[y*W+x]=alpha==4?v:((v>>16&255)*alpha/4<<16)|((v>>8&255)*alpha/4<<8)|(v&255)*alpha/4;
         }
         copied.add(pixels);
      }
      exporting=true;status="Экспорт…";int fps=(int)Math.round(8*rate);
      java.util.concurrent.CompletableFuture.supplyAsync(()->{
         try{return "quarry-movies/"+MovieFile.write(destination,W,H,fps,copied).getFileName();}
         catch(Exception e){return "Ошибка экспорта · "+e.getClass().getSimpleName();}
      }).whenComplete((msg,error)->mc.execute(()->{
         exporting=false;status=error==null?msg:"Ошибка экспорта";Hud.notice(status);
      }));
   }
   private NativeImageBackedTexture texture;
   private Replay(){super(Text.literal("Quarry Replay"));}
   static void clear(){
      generation++;open=false;
      while(!frames.isEmpty())frames.removeFirst().image.close();
      world=null;
   }
   static String play(String[] args){
      try{seconds=args.length==0?30:Math.clamp(Integer.parseInt(args[0]),1,30);}
      catch(NumberFormatException invalid){return ".replay 1–30";}
      if(frames.size()<2)return "Включи Replay и подожди пару секунд";
      open=true;return "Replay · Esc для выхода";
   }
   static void tick(MinecraftClient mc){
      if(!enabled()||mc.world==null||mc.world!=world||Config.get("streamer")){
         if(mc.currentScreen instanceof Replay)mc.setScreen(null);
         if(world!=null)clear();
         if(!enabled())failed=false;
         if(mc.world==null||!enabled()||Config.get("streamer"))return;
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
   private long duration(){return clip[clip.length-1].stamp-clip[0].stamp+125_000_000L;}
   @Override public boolean keyPressed(net.minecraft.client.input.KeyInput key){
      if(Config.get("director"))switch(key.key()){
         case 73:cutIn=Math.clamp(index,0,clip.length-2);cutOut=Math.max(cutOut,cutIn+1);return true;
         case 79:cutOut=Math.clamp(index,1,clip.length-1);cutIn=Math.min(cutIn,cutOut-1);return true;
         case 70:fade=!fade;return true;
         case 69:export();return true;
      }
      switch(key.key()){
         case 32 -> paused=!paused;
         case 263,262 -> cursor=Math.max(0,Math.min(duration()-1,cursor+(key.key()==263?-1:1)*1_000_000_000L));
         case 264,265 -> rate=Math.max(.25,Math.min(2,rate*(key.key()==264?.5:2)));
         default -> {return super.keyPressed(key);}
      }
      last=System.nanoTime();return true;
   }
   @Override public boolean mouseClicked(net.minecraft.client.gui.Click click,boolean twice){
      if(click.y()<height-30||click.button()!=0)return false;
      cursor=(long)((duration()-1)*Math.clamp((click.x()-20)/Math.max(1,width-40),0.,1.));
      last=System.nanoTime();return true;
   }
   @Override public void render(DrawContext g,int mx,int my,float delta){
      long length=duration(),now=System.nanoTime();
      if(!paused)cursor=(cursor+(long)((now-last)*rate))%length;
      last=now;long t=cursor;
      int k=0;
      while(k+1<clip.length&&clip[k+1].stamp-clip[0].stamp<=t)k++;
      if(texture==null){
         texture=new NativeImageBackedTexture(()->"Quarry Replay",W,H,false);
         client.getTextureManager().registerTexture(ID,texture);
      }
      if(index!=k){texture.getImage().copyFrom(clip[k].image);texture.upload();index=k;}
      g.fill(0,0,width,height,0xff070813);
      g.drawTexture(RenderPipelines.GUI_TEXTURED,ID,0,0,0F,0F,width,height,W,H,W,H);
      if(Config.get("director")){
         String tools="I / O   "+(cutIn+1)+"–"+(cutOut+1)+"   ·   F Fade "+(fade?"ON":"OFF")+"   ·   E AVI";
         g.drawCenteredTextWithShadow(textRenderer,tools,width/2,height-43,-1);
         if(!status.isEmpty())g.drawCenteredTextWithShadow(textRenderer,Ui.trim(textRenderer,status,width-24),width/2,14,-1);
         g.fill(20+(int)((width-40)*(clip[cutIn].stamp-clip[0].stamp)/length),height-32,
                20+(int)((width-40)*(clip[cutOut].stamp-clip[0].stamp+125000000L)/length),height-30,0xff79e4c7);
      }
      Ui.rrect(g,12,height-29,width-24,23,9,0xd00a0a18);
      Ui.draw(g,textRenderer,"REPLAY   "+(t/1000000000)+" / "+Math.round(length*1e-9)+" s   "+(paused?"II":rate+"×")+"  ·  ← →  ↑ ↓  Space  Esc",20,height-24,-1,false);
      g.fill(20,height-12,20+(int)((width-40)*t/length),height-10,Config.uiAccent());
   }
}
