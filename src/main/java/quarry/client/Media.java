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
   private record Track(String title,String artist,boolean playing,int position,int duration,long stamp) {}
   private static final Track EMPTY = new Track("","",false,0,0,0);
   private static Track track = EMPTY;
   static boolean playing(){return track.playing && System.currentTimeMillis()-track.stamp<8000;}
   private static boolean cover;
   private static volatile Thread worker;
   private static volatile Process process;
   private static int mode;
   private static long retry,heartbeat;

   public static void tick(MinecraftClient mc) {
      if (!WINDOWS) return;
      int source=Config.setting("hud_media","source");
      boolean enabled=Config.get("hud_media") || Config.get("visualizer");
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
            && !next.title.isEmpty() && Config.get("island")) Hud.notice(next.title);
      track=next;
   }

   public static int[] render(DrawContext ctx,TextRenderer font,int sw,int sh,int acc,int acc2,Smooth fade) {
      long now=System.currentTimeMillis();
      boolean live=!track.title.isEmpty() && now-track.stamp<8000;
      boolean editing=Hud.editing();
      float p=fade.to(Config.get("hud_media") && (live || editing)?1:0,12);
      if (p<=.01F || (!live && !editing)) return null;
      int w=204,h=40;
      float sc=Math.min(Hud.scaleOf("media"),(sw-4F)/w);
      int width=Math.round(w*sc),height=Math.round(h*sc);
      double[] saved=Config.HUD_POS.get("media");
      int x=Math.clamp(saved==null?(sw-width)/2:Math.round(saved[0]),0,sw-width);
      int y=Math.clamp(saved==null?30+Math.round(Hud.shift()):Math.round(saved[1]),0,sh-height);
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate((float)x,(float)y);
      ctx.getMatrices().scale(sc,sc);
      try {
         Ui.GA=p;
         Hud.card(0,0,w,h,10);
         acc=Hud.tint("media",acc);
         Ui.rrect(ctx,3,10,2,20,1,acc);
         if (live && cover) {
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED,COVER,6,6,0F,0F,28,28,28,28,0xFFFFFF|(Math.round(255*p)<<24));
         } else {
            Ui.themeBand(ctx,5,5,30,30,7,Config.theme(),.48F);
            for (int i=0;i<5;i++) {
               int bar=live && track.playing ? 5+(int)(11*Math.abs(Math.sin(now*.005+i))) : 4;
               Ui.rrect(ctx,11+4*i,20-bar/2,2,bar,1,-1);
            }
         }
         String title=live ? track.title : "Spotify HUD";
         String artist=live ? track.artist : "Waiting for playback";
         Ui.draw(ctx,font,Ui.trim(font,title,146),42,6,-1,false);
         Ui.draw(ctx,font,Ui.trim(font,artist,146),42,18,0xFFB9C2DA,false);
         Ui.rrect(ctx,192,8,5,5,2,live && track.playing?0xFF58E3A7:0xFF84899A);
         if (Config.setting("hud_media","bar")==1 && live && track.duration>0) {
            float elapsed=track.position+(track.playing?(now-track.stamp)/1000F:0);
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
