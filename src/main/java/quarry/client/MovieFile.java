package quarry.client;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Seekable Motion JPEG AVI. The header, chunk sizes and frame index are little endian. */
final class MovieFile {
    private final RandomAccessFile out;
    private MovieFile(RandomAccessFile file){out=file;}
    private void number(int v)throws IOException{out.writeInt(Integer.reverseBytes(v));}
    private void small(int v)throws IOException{out.writeShort(Short.reverseBytes((short)v));}
    private long chunk(String id)throws IOException{out.writeBytes(id);number(0);return out.getFilePointer();}
    private void close(long p)throws IOException{
        long n=out.getFilePointer();
        out.seek(p-4);number(Math.toIntExact(n-p));out.seek(n);
        if(((n-p)&1)!=0)out.write(0);
    }
    static Path write(Path directory,int w,int h,int fps,List<int[]> frames)throws IOException{
        if(frames.isEmpty()||w<1||h<1||fps<=0)throw new IOException("Invalid video");
        Files.createDirectories(directory);
        Path file=Files.createTempFile(directory,"Quarry-",".avi");
        try(var raf=new RandomAccessFile(file.toFile(),"rw")){
            new MovieFile(raf).encode(w,h,fps,frames);
        }catch(IOException|RuntimeException ex){Files.deleteIfExists(file);throw ex;}
        return file;
    }
    private void encode(int w,int h,int fps,List<int[]> frames)throws IOException{
        int count=frames.size(),max=w*h*3;
        long root=chunk("RIFF");out.writeBytes("AVI ");
        long head=chunk("LIST");out.writeBytes("hdrl");
        long main=chunk("avih");
        for(int v:new int[]{1000000/fps,max*fps,0,16,count,0,1,max,w,h,0,0,0,0})number(v);
        close(main);
        long stream=chunk("LIST");out.writeBytes("strl");
        long sh=chunk("strh");out.writeBytes("vidsMJPG");
        for(int v:new int[]{0,0,0,1,fps,0,count,max,-1,0})number(v);
        small(0);small(0);small(w);small(h);close(sh);
        long fmt=chunk("strf");number(40);number(w);number(h);small(1);small(24);
        out.writeBytes("MJPG");number(max);for(int i=0;i<4;i++)number(0);
        close(fmt);close(stream);close(head);
        long data=chunk("LIST");out.writeBytes("movi");
        int[] offsets=new int[count],lengths=new int[count];
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream enc=new ByteArrayOutputStream();
        for(int i=0;i<count;i++){
            int[] pix=frames.get(i);
            image.setRGB(0,0,w,h,pix,0,w);enc.reset();
            if(!ImageIO.write(image,"jpeg",enc))throw new IOException("JPEG writer unavailable");
            offsets[i]=Math.toIntExact(out.getFilePointer()-data);lengths[i]=enc.size();
            long frame=chunk("00dc");out.write(enc.toByteArray());close(frame);
        }
        close(data);
        long idx=chunk("idx1");
        for(int i=0;i<count;i++){out.writeBytes("00dc");number(16);number(offsets[i]);number(lengths[i]);}
        close(idx);close(root);
    }
}
