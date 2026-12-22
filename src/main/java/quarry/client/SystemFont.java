package quarry.client;

import java.io.*;
import java.util.*;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

final class SystemFont {
    static final String ROOT="/assets/quarry_client/textures/system/";
    private record Glyph(float advance,float left,float top,int u,int v,int w,int h){}
    private record Face(Identifier texture,int width,int height,Map<Character,Glyph> glyphs){}
    private static final List<Face> faces=load();
    private static List<Face> load(){
        List<Face> result=new ArrayList<>();
        try(var in=new DataInputStream(new BufferedInputStream(Objects.requireNonNull(SystemFont.class.getResourceAsStream(ROOT+"metrics.bin"))))){
            for(int i=0;i<3;i++){
                int w=in.readInt(),h=in.readInt(),count=in.readInt();
                Map<Character,Glyph> glyphs=new HashMap<>();
                for(int n=0;n<count;n++)glyphs.put(in.readChar(),new Glyph(in.readFloat(),in.readFloat(),in.readFloat(),in.readInt(),in.readInt(),in.readInt(),in.readInt()));
                result.add(new Face(Identifier.of("quarry_client","textures/system/"+i+".png"),w,h,glyphs));
            }
            return result;
        }catch(IOException|NullPointerException ex){return List.of();}
    }
    static boolean available(){return !faces.isEmpty();}
    static float write(DrawContext g,int font,String text,int x,int y,int size,int width,int color){
        if(!available())return 0;
        var f=faces.get(font);
        float dx=0;
        for(int i=0;i<text.length();i++){
            char ch=text.charAt(i);
            var a=f.glyphs.get(ch);
            if(a==null){dx+=size*.32f;continue;}
            if(dx+size*a.advance>width)break;
            if(g!=null&&a.w>0&&a.h>0){
                int left=x+Math.round(dx+a.left*size),top=y+Math.round(size*((font==2?.80f:.84f)-a.top));
                float k=size/(font==2?64f:32f);
                g.drawTexture(RenderPipelines.GUI_TEXTURED,f.texture,left,top,(float)a.u,(float)a.v,
                    Math.max(1,Math.round(k*a.w)),Math.max(1,Math.round(k*a.h)),a.w,a.h,f.width,f.height,color);
            }
            dx+=size*a.advance;
        }
        return dx;
    }
}
