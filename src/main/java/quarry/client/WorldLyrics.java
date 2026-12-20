package quarry.client;

import com.google.gson.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;

final class WorldLyrics {
   private record Song(String artist,String title,int seconds,boolean online){}
   private static Song song;
   private static List<Lrc.Line> lines=List.of();
   private static volatile int generation;
   private static long retry,previous;
   private static boolean loading;
   private static Vec3d anchor,side;
   private static int index=-2;
   private static final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
   private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"quarry-lyrics");t.setDaemon(true);return t;});
   static boolean enabled(){return Config.get("worldlyrics") && !Config.get("streamer");}
   private static String encode(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
   private static List<Lrc.Line> load(Song s,int token)throws Exception{
      Path root=Config.file().resolveSibling("quarry_lyrics");
      Files.createDirectories(root);
      for(String raw:List.of(s.artist+" - "+s.title,s.title)){
         String name=raw.replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]","_");
         if(name.length()>180)continue;
         Path path=root.resolve(name+".lrc");
         if(Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)&&Files.size(path)<524288){
            var local=Lrc.parse(Files.readString(path));
            if(!local.isEmpty())return local;
         }
      }
      if(token!=generation || !s.online || s.artist.isBlank())return List.of();
      String url="https://lrclib.net/api/search?track_name="+encode(s.title)+"&artist_name="+encode(s.artist);
      var req=HttpRequest.newBuilder(URI.create(url)).header("User-Agent","Quarry-Visuals/"+Config.VERSION)
         .timeout(Duration.ofSeconds(8)).build();
      var resp=http.send(req,HttpResponse.BodyHandlers.ofInputStream());
      try(var stream=resp.body()){
         if(resp.statusCode()!=200)return List.of();
         byte[] data=stream.readNBytes(1048577);
         if(data.length>1048576)return List.of();
         var results=JsonParser.parseString(new String(data,StandardCharsets.UTF_8)).getAsJsonArray();
         double best=4.01;
         List<Lrc.Line> match=List.of();
         for(var item:results){
            var o=item.getAsJsonObject();
            if(!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull() ||
               !s.title.equalsIgnoreCase(o.get("trackName").getAsString().strip()) ||
               !s.artist.equalsIgnoreCase(o.get("artistName").getAsString().strip()))continue;
            double diff=s.seconds>0?Math.abs(o.get("duration").getAsDouble()-s.seconds):0;
            if(diff>=best)continue;
            var found=Lrc.parse(o.get("syncedLyrics").getAsString());
            if(!found.isEmpty()){best=diff;match=found;}
         }
         return match;
      }
   }
   static void tick(MinecraftClient mc){
      var m=Media.track();
      if(mc.player==null || !enabled() || m.title().isBlank()){
         if(song!=null){song=null;generation++;lines=List.of();anchor=null;}
         return;
      }
      if(!Media.playing())return;
      Song current=new Song(m.artist(),m.title(),m.duration()/1000,Config.setting("worldlyrics","online")==1);
      if(!current.equals(song)){
         song=current;lines=List.of();index=-2;anchor=null;generation++;retry=0;loading=false;
      }
      long now=System.nanoTime();
      if(loading || !lines.isEmpty() || retry!=0 && now<retry)return;
      loading=true;int token=generation;
      worker.execute(()->{
         List<Lrc.Line> result;
         if(token!=generation)return;
         try{result=load(current,token);}catch(Exception e){result=List.of();}
         var captured=result;
         mc.execute(()->{
            if(token!=generation)return;
            lines=captured;loading=false;retry=System.nanoTime()+90_000_000_000L;
         });
      });
   }
   static void draw(DrawContext g,MinecraftClient mc,int w,int h){
      if(!enabled() || song==null || !Media.playing() || mc.world==null || mc.currentScreen!=null)return;
      var camera=mc.gameRenderer.getCamera();
      Vec3d eye=camera.getCameraPos();
      long ms=Media.elapsed()+Config.setting("worldlyrics","offset");
      int at=Lrc.current(lines,ms);
      boolean title=lines.isEmpty();
      if(!title && (at<0 || lines.get(at).text().isEmpty()))return;
      long start=title?ms-ms%6000:lines.get(at).ms();
      long end=title?start+6000:at+1<lines.size()?lines.get(at+1).ms():start+6500;
      if(ms>=end)return;
      double t=(ms-start)*.001;
      float alpha=(float)Math.clamp(Math.min(t*5,(end-ms)*.004),0,1);
      int distance=Config.setting("worldlyrics","distance");
      boolean follow=Config.setting("worldlyrics","mode")==1;
      if(anchor==null || at!=index || ms<previous || ms-previous>1500 || follow ||
         title && previous/6000!=ms/6000 || eye.squaredDistanceTo(anchor)>distance*distance*3){
         var right=camera.getRotation().transform(new org.joml.Vector3f(1,0,0));
         var forward=camera.getRotation().transform(new org.joml.Vector3f(0,.19F,-1));
         side=new Vec3d(right.x,right.y,right.z);
         anchor=eye.add(new Vec3d(forward.x,forward.y,forward.z).multiply(distance));
         index=at;
      }
      previous=ms;
      Vec3d pos=anchor.add(side.multiply(Math.sin(t*.92)*.41)).add(0,.16*Math.sin(t*1.38)+Math.min(.52,t*.09),0);
      float[] screen=Nametags.project(pos.x,pos.y,pos.z,w,h);
      if(screen==null || screen[2]<1 || eye.squaredDistanceTo(pos)>625)return;
      if(mc.world.raycast(new RaycastContext(eye,pos,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,mc.player)).getType()!=HitResult.Type.MISS)return;
      String line=title?song.title:lines.get(at).text();
      var font=mc.textRenderer;
      int max=Math.min(300,w-48);
      float scale=Math.clamp(distance/screen[2],.55F,1.22F)*Config.setting("worldlyrics","size")/100F;
      int split=0;
      if(Ui.w(font,line)>max){
         int mid=line.length()/2;
         int before=line.lastIndexOf(' ',mid),after=line.indexOf(' ',mid);
         split=before<0?after:after<0||mid-before<after-mid?before:after;
      }
      String first=Ui.trim(font,split>0?line.substring(0,split):line,max);
      String second=split>0?Ui.trim(font,line.substring(split+1),max):"";
      int width=Math.max(Ui.w(font,first),Ui.w(font,second))+28,height=second.isEmpty()?27:40;
      scale=Math.min(scale,(w-12F)/width);
      var mat=g.getMatrices();mat.pushMatrix();float old=Ui.GA;
      try{
         Ui.GA=old*alpha;
         mat.translate(screen[0],screen[1]+(1-alpha)*6);mat.scale(scale,scale);
         mat.translate(-width*.5F,-height*.5F);
         if(Config.setting("worldlyrics","style")==0)LiquidUI.lens(g,0,0,width,height,11,0xb715142c);
         else Ui.rrect(g,0,0,width,height,11,0xbd101224);
         Ui.ring(g,0,0,width,height,11,0x64dbceff);
         Ui.draw(g,font,first,(width-Ui.w(font,first))/2,9,-1,false);
         if(!second.isEmpty())Ui.draw(g,font,second,(width-Ui.w(font,second))/2,22,-1,false);
         int len=(int)((width-24)*(ms-start)/(double)(end-start));
         if(!title && len>0)Ui.themeBand(g,12,height-4,len,2,1,Config.theme(),.96F);
      }finally{Ui.GA=old;mat.popMatrix();}
   }
}
