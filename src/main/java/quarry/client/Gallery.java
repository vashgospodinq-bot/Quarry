package quarry.client;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

final class Gallery {
   private static final Identifier PREVIEW=Identifier.of("quarry_client","runtime/gallery");
   private List<Path> files=List.of();
   private int index,w,h;
   private boolean loaded;
   void scan() throws IOException{
      release();index=0;
      Path dir=MinecraftClient.getInstance().runDirectory.toPath().resolve("screenshots");
      if(!Files.isDirectory(dir)){files=List.of();return;}
      try(var entries=Files.list(dir)){
         files=entries.filter(f->Files.isRegularFile(f,LinkOption.NOFOLLOW_LINKS)&&f.toString().toLowerCase(Locale.ROOT).endsWith(".png"))
            .sorted(Comparator.reverseOrder()).toList();
      }
      move(0);
   }
   void move(int d)throws IOException{
      if(files.isEmpty())return;
      index=Math.floorMod(index+d,files.size());
      release();
      Path file=files.get(index);
      if(Files.size(file)>48000000)throw new IOException();
      try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))){
         if(in.readLong()!=0x89504e470d0a1a0aL)throw new IOException();
         in.skipNBytes(8);w=in.readInt();h=in.readInt();
         if(w<=0 || h<=0 || (long)w*h>24000000)throw new IOException();
      }
      try(var in=Files.newInputStream(file)){
         var image=NativeImage.read(in);
         var texture=new NativeImageBackedTexture(()->"Quarry screenshot",image);
         MinecraftClient.getInstance().getTextureManager().registerTexture(PREVIEW,texture);
         loaded=true;
      }
   }
   String title(){return files.isEmpty()?"Нет снимков":(index+1)+" / "+files.size()+"   "+files.get(index).getFileName();}
   void draw(DrawContext g){
      if(!loaded)return;
      double ratio=Math.min(390./w,168./h);
      int a=(int)(w*ratio),b=(int)(h*ratio);
      g.drawTexture(RenderPipelines.GUI_TEXTURED,PREVIEW,(420-a)/2,41+(168-b)/2,0F,0F,a,b,w,h,w,h);
   }
   void release(){
      if(loaded)MinecraftClient.getInstance().getTextureManager().destroyTexture(PREVIEW);
      loaded=false;
   }
}
