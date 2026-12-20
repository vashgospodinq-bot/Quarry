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
      double ratio=Math.min(390./w,218./h);
      int a=(int)(w*ratio),b=(int)(h*ratio);
      g.drawTexture(RenderPipelines.GUI_TEXTURED,PREVIEW,(420-a)/2,72+(218-b)/2,0F,0F,a,b,w,h,w,h);
   }
   boolean ready(){return loaded&&!files.isEmpty();}
   void select(Path path)throws IOException{
      int next=files.indexOf(path);if(next>=0)move(next-index);
   }
   java.util.concurrent.CompletableFuture<Path> edit(int mode){
      Path src=files.get(index);int width=w,height=h;
      return java.util.concurrent.CompletableFuture.supplyAsync(()->{
         Path temp=null;
         try{
            if(!Files.isRegularFile(src,LinkOption.NOFOLLOW_LINKS)||Files.size(src)>48000000)throw new IOException();
            java.awt.image.BufferedImage image;
            try(var in=javax.imageio.ImageIO.createImageInputStream(src.toFile())){
               var reader=javax.imageio.ImageIO.getImageReadersByFormatName("png").next();
               try{
                  reader.setInput(in);
                  if(reader.getWidth(0)!=width||reader.getHeight(0)!=height)throw new IOException();
                  image=reader.read(0);
               }finally{reader.dispose();}
            }
            int a=mode==0?Math.max(1,width*4/5):width,b=mode==0?Math.max(1,height*4/5):height;
            var out=new java.awt.image.BufferedImage(a,b,java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<b;y++)for(int x=0;x<a;x++){
               int pixel=image.getRGB(mode==1?a-1-x:x+(width-a)/2,y+(height-b)/2);
               if(mode==2){
                  int grey=(54*(pixel>>16&255)+183*(pixel>>8&255)+19*(pixel&255))>>8;
                  pixel=(pixel&0xff000000)|grey*0x010101;
               }
               out.setRGB(x,y,pixel);
            }
            temp=Files.createTempFile(src.getParent(),"quarry-",".tmp");
            if(!javax.imageio.ImageIO.write(out,"png",temp.toFile()))throw new IOException();
            return Files.move(temp,src.resolveSibling("Quarry-"+System.currentTimeMillis()+".png"));
         }catch(IOException e){throw new java.util.concurrent.CompletionException(e);}
         finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(IOException ignored){}}
      });
   }
   void release(){
      if(loaded)MinecraftClient.getInstance().getTextureManager().destroyTexture(PREVIEW);
      loaded=false;
   }
}
