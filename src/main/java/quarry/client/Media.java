package quarry.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class Media {
   private static final Identifier COVER = Identifier.of("quarry_client","runtime/cover");
   private static final boolean WINDOWS = System.getProperty("os.name","").startsWith("Windows");
   record Track(String title,String artist,boolean playing,int position,int duration,long stamp) {}
   private static final Track EMPTY = new Track("","",false,0,0,0);
   private static Track track = EMPTY;
   static Track track(){return track;}
   static boolean integrated(){return Config.get("hud_watermark") && Config.setting("hud_watermark","music")==1;}
   static boolean showInMark(){return integrated() && !Config.get("streamer") && (Hud.editing() || playing() && !track.title.isEmpty());}
   static long elapsed(){
      long ms=track.position+(track.playing?Math.max(0,System.currentTimeMillis()-track.stamp):0);
      return Math.max(0,track.duration>0?Math.min(track.duration,ms):ms);
   }
   private static void equalizer(DrawContext g,int x,int y,int accent,boolean playing){
      boolean moving=playing && Config.setting("menustyle","motion")!=3;
      double phase=moving?System.nanoTime()*6e-9:0;
      for(int i=0;i<5;i++){
         int h=playing?3+(int)(10*Math.abs(Math.sin(phase+i*.8)*Math.cos(phase*.45-i*.3))):2;
         Ui.rrect(g,x+i*3,y-h/2,2,h,1,Ui.lerp(accent,-1,.23F+i*.13F));
      }
   }
   static void row(DrawContext g,TextRenderer font,int x,int y,int w,int accent){
      boolean live=playing() && !track.title.isBlank();
      if(cover && live)g.drawTexture(RenderPipelines.GUI_TEXTURED,COVER,x+6,y+3,0F,0F,22,22,22,22,-1);
      else{
         Ui.rrect(g,x+6,y+3,22,22,6,0x45000000|(accent&0xffffff));
         for(int i=0;i<4;i++){
            int bar=4+(int)(10*Math.abs(Math.sin(System.nanoTime()*5e-9+i)));
            Ui.rrect(g,x+10+4*i,y+14-bar/2,2,bar,1,-1);
         }
      }
      Ui.draw(g,font,Ui.trim(font,live?track.title:"Music HUD",w-62),x+34,y+4,-1,false);
      equalizer(g,x+w-22,y+12,accent,live);
      String artist=live?track.artist:"Ожидание музыки";
      Ui.text(g,font,Ui.trim(font,artist,(int)((w-62)/.82F)),x+34,y+15,Ui.lerp(accent,-1,.66F),.82F,false,false);
      if(Config.setting("hud_media","bar")==1 && live && track.duration>0){
         int n=(int)((w-16)*elapsed()/track.duration);
         Ui.rrect(g,x+8,y+27,w-16,2,1,0x32ffffff);
         if(n>0)Ui.rrect(g,x+8,y+27,n,2,1,accent);
      }
   }
   static boolean playing(){return track.playing && System.currentTimeMillis()-track.stamp<8000;}
   private static boolean cover;
   private static volatile Thread worker;
   private static volatile Process process;
   private static int mode;
   private static long retry,heartbeat;

   public static void tick(MinecraftClient mc) {
      if (!WINDOWS) return;
      int source=Config.setting("hud_media","source");
      boolean enabled=Config.get("hud_media") || integrated() || Config.get("visualizer") || Config.get("musicaura") || Config.get("musicworld") || WorldLyrics.enabled();
      long now=System.currentTimeMillis();
      if (!enabled || mode!=source || (worker!=null && (!worker.isAlive() || now-heartbeat>20000))) {
         if (worker!=null) {
            stop(mc);
            retry=enabled && mode==source ? now+30000 : 0;
         }
         if (!enabled) return;
      }
      if (worker!=null || now<retry) return;
      mode=source;
      heartbeat=now;
      worker=new Thread(()->read(mc,source),"quarry-media");
      worker.setDaemon(true);
      worker.start();
   }

   static synchronized void stop(MinecraftClient mc) {
      worker=null;
      Process old=process;
      if (old!=null) old.destroy();
      clearCover(mc);
      track=EMPTY;
   }

   private static void read(MinecraftClient mc,int source) {
      Thread owner=Thread.currentThread();
      Process child=null;
      try (InputStream script=Media.class.getResourceAsStream("/assets/quarry_client/media.ps1")) {
         if (script==null || owner!=worker) return;
         String command="$mode="+source+"\n"+new String(script.readAllBytes(),StandardCharsets.UTF_8);
         child=new ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-Command",command)
            .redirectError(ProcessBuilder.Redirect.DISCARD).start();
         synchronized (Media.class) {
            if (owner!=worker) return;
            process=child;
         }
         try (BufferedReader input=child.inputReader(StandardCharsets.UTF_8)) {
            String line;
            while (owner==worker && (line=input.readLine())!=null) {
               if (line.length()>40000) continue;
               String[] fields=line.split("[|]",-1);
               if (fields.length!=6 || fields[0].length()>512 || fields[1].length()>512) continue;
               mc.execute(()->{
                  if (owner==worker) accept(mc,fields);
               });
            }
         }
      } catch (IOException ignored) {
         // Windows media controls are optional. Retry with backoff on the client thread.
      } finally {
         if (child!=null) child.destroy();
      }
   }

   private static void clearCover(MinecraftClient mc) {
      if (cover) mc.getTextureManager().destroyTexture(COVER);
      cover=false;
   }

   private static void accept(MinecraftClient mc,String[] f) {
      heartbeat=System.currentTimeMillis();
      Track next;
      try {
         next=new Track(f[0].strip(),f[1].strip(),"Playing".equals(f[2]),
            Integer.parseInt(f[3]),Integer.parseInt(f[4]),heartbeat);
      } catch (NumberFormatException invalid) { return; }
      if (!"-".equals(f[5])) {
         clearCover(mc);
         if (!f[5].isBlank()) {
            try {
               NativeImage image=NativeImage.read(Base64.getDecoder().decode(f[5]));
               mc.getTextureManager().registerTexture(COVER,new NativeImageBackedTexture(()->"Quarry album",image));
               cover=true;
            } catch (IOException | IllegalArgumentException ignored) { /* Equalizer fallback */ }
         }
      }
      if (next.playing && (!track.playing || !next.title.equals(track.title) || !next.artist.equals(track.artist))
            && !next.title.isEmpty() && !Config.get("streamer") && !integrated() && Config.get("island")) Hud.notice(next.title);
      track=next;
   }

   private static long lastControl;
   static boolean control(double x,double y,int width){
      if(Look.id()!=2||width<=0||!WINDOWS||integrated()||Config.get("streamer")||!Config.get("hud_media"))return false;
      double u=x*204/width-143,v=y*204/width;
      if(u<0||u>=57||v<4||v>=25)return false;
      Process session=process;
      long now=System.nanoTime();
      if(session==null||!session.isAlive()||track.title.isBlank()||now-lastControl<250000000L)return true;
      lastControl=now;
      try{
         var out=session.getOutputStream();
         out.write('0'+(int)(u/19));out.write(10);out.flush();
      }catch(IOException e){Hud.notice("Нет связи с плеером");}
      return true;
   }
   public static int[] render(DrawContext ctx,TextRenderer font,int sw,int sh,int acc,int acc2,Smooth fade) {
      long now=System.currentTimeMillis();
      if(integrated() || Config.get("streamer"))return null;
      boolean live=!track.title.isEmpty() && now-track.stamp<8000;
      boolean editing=Hud.editing();
      float p=fade.to(Config.get("hud_media") && (live || editing)?1:0,12);
      if (p<=.01F || (!live && !editing)) return null;
      boolean quiet=Look.id()==2;
      int w=204,h=40;
      float sc=Math.min(Hud.scaleOf("media"),(sw-4F)/w);
      int width=Math.round(w*sc),height=Math.round(h*sc);
      double[] saved=Config.HUD_POS.get("media");
      int x=Math.clamp(saved==null?(quiet?sw-width-6:(sw-width)/2):Math.round(saved[0]),0,sw-width);
      int y=Math.clamp(saved==null?(quiet&&sw>680?6:30+Math.round(Hud.shift())):Math.round(saved[1]),0,sh-height);
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate((float)x,(float)y);
      ctx.getMatrices().scale(sc,sc);
      try {
         Ui.GA=p;
         if(quiet)Ui.rrect(ctx,0,0,w,h,9,0xd5111115);else Hud.mediaCard(w,h);
         acc=Hud.tint("media",acc);
         if(!quiet)Ui.rrect(ctx,3,10,2,20,1,acc);
         if (live && cover) {
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED,COVER,6,6,0F,0F,28,28,28,28,0xFFFFFF|(Math.round(255*p)<<24));
         } else {
            Ui.themeBand(ctx,5,5,30,30,7,Config.theme(),.48F);
            for (int i=0;i<5;i++) {
               int bar=live && track.playing ? 5+(int)(11*Math.abs(Math.sin(now*.005+i))) : 4;
               Ui.rrect(ctx,11+4*i,20-bar/2,2,bar,1,-1);
            }
         }
         String title=live ? track.title : "Music HUD";
         String artist=live ? track.artist : "Waiting for playback";
         Ui.draw(ctx,font,Ui.trim(font,title,quiet?97:134),42,6,-1,false);
         Ui.draw(ctx,font,Ui.trim(font,artist,quiet?97:134),42,18,0xFFB9C2DA,false);
         if(quiet){
            String[] controls={"◀",track.playing?"Ⅱ":"▶","▶"};
            for(int i=0;i<3;i++){
               int bx=143+i*19;
               Ui.rrect(ctx,bx,6,17,18,6,0x22ffffff);
               ctx.drawCenteredTextWithShadow(font,controls[i],bx+8,11,-1);
               if(i!=1)Ui.fill(ctx,bx+(i==0?2:14),11,bx+(i==0?3:15),19,-1);
            }
         }else equalizer(ctx,182,16,acc,live && track.playing);
         if (Config.setting("hud_media","bar")==1 && live && track.duration>0) {
            float elapsed=elapsed();
            float fraction=Math.clamp(elapsed/track.duration,0F,1F);
            Ui.rrect(ctx,42,32,154,2,1,0x40FFFFFF);
            Ui.rrect(ctx,42,32,Math.round(154*fraction),2,1,Ui.lerp(acc,acc2,fraction));
         }
      } finally {
         Ui.GA=1;
         ctx.getMatrices().popMatrix();
      }
      return new int[]{x,y,width,height};
   }
}
