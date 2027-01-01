package quarry.client;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.*;
import net.minecraft.util.Identifier;

final class WinterVillage {
    private static final Identifier ID=Identifier.of("quarry_client","runtime/solstice");
    private static CompletableFuture<byte[]> pending;
    private static boolean ready,failed;
    static boolean active(){return Config.setting("mainmenu","wall")==0&&Config.setting("mainmenu","winter")==1;}
    static boolean draw(DrawContext g,int w,int h){
        if(failed)return false;
        if(!ready){
            if(pending==null)pending=CompletableFuture.supplyAsync(()->{
                try(var out=new ByteArrayOutputStream()){
                    javax.imageio.ImageIO.write(new WinterArt().render(),"png",out);
                    return out.toByteArray();
                }catch(Exception e){throw new IllegalStateException(e);}
            });
            if(!pending.isDone()){
                g.fillGradient(0,0,w,h,0xff121a39,0xff64547e);return true;
            }
            try{
                var img=NativeImage.read(pending.join());
                MinecraftClient.getInstance().getTextureManager().registerTexture(ID,new NativeImageBackedTexture(()->"Quarry winter",img));
                ready=true;
            }catch(Exception|LinkageError e){failed=true;return false;}
            finally{pending=null;}
        }
        double k=Math.max(w/2160.,h/1215.);
        int rw=(int)Math.round(w/k),rh=(int)Math.round(h/k);
        g.drawTexture(RenderPipelines.GUI_TEXTURED,ID,0,0,(2160-rw)*.5f,(1215-rh)*.5f,w,h,rw,rh,2160,1215);
        if(Config.setting("menustyle","motion")!=3){
            double t=System.nanoTime()*1e-9;
            for(int i=0;i<157;i++){
                int size=1+i%3;
                int x=(int)((i*.618034*w+12*Math.sin(t*.7+i)+t*size*3)%(w+12))-6;
                int y=(int)((i*113+t*(7+size*6))%(h+6))-3;
                Ui.rrect(g,x,y,size,size,1,((54+i%95)<<24)|0xf5faff);
            }
        }
        return true;
    }
}
