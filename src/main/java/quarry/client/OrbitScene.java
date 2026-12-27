package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import static java.lang.Math.*;

final class OrbitScene {
    private static final Identifier ID=Identifier.of("quarry_client","runtime/orbit");
    private static NativeImageBackedTexture texture;
    private static PlanetKernel planet;
    private static final int[] pixels=new int[PlanetKernel.W*PlanetKernel.H];
    private static final String[] names={"Orbit","Glacier","Solstice","Eclipse"};
    private static int last=Integer.MIN_VALUE,preset;
    private static long changed;
    static String name(){return names[preset];}
    static void cycle(){
        preset=(preset+1)%names.length;
        last=Integer.MIN_VALUE;changed=System.nanoTime();
        MenuAudio.play("tap");
    }
    static void release(){
        if(texture!=null)MinecraftClient.getInstance().getTextureManager().destroyTexture(ID);
        texture=null;planet=null;last=Integer.MIN_VALUE;
    }
    private static void prepare(double t){
        if(texture==null){
            planet=new PlanetKernel();
            texture=new NativeImageBackedTexture(()->"Quarry orbit",PlanetKernel.W,PlanetKernel.H,false);
            MinecraftClient.getInstance().getTextureManager().registerTexture(ID,texture);
        }
        int frame=(int)floor(t*14);
        if(last==frame)return;
        last=frame;
        planet.frame(pixels,frame);
        var img=texture.getImage();
        for(int i=0;i<pixels.length;i++){
            int col=pixels[i];
            if(preset!=0){
                int r=col>>16&255,g=col>>8&255,b=col&255;
                int rgb=switch(preset){
                    case 1 -> (g<<16)|((b+r)/2<<8)|b;
                    case 2 -> b<<16|r<<8|g;
                    default -> {
                        double x=(i%512-256)/104.,y=(i/512-144)/104.;
                        double glow=max(.045,min(1,(x*x+y*y-.72)*3.6));
                        yield ((int)(b*glow)<<16)|((int)(g*glow)<<8)|(int)(r*glow);
                    }
                };
                col=(col&0xff000000)|rgb;
            }
            img.setColorArgb(i%512,i/512,col);
        }
        texture.upload();
    }
    static void stars(DrawContext g,int x,int y,int w,int h,double t,int n){
        float energy=BeatClock.energy();
        for(int i=0;i<n;i++){
            int u=x+Math.floorMod(i*35479+i*i*17,w),v=y+Math.floorMod(i*9377+i*i*7,h);
            int a=min(255,(int)(110+90*sin(t*(1+i%3)+i)+80*energy));
            g.fill(u,v,u+1,v+1,(a<<24)|0xe4dbff);
            if(i%14==0){
                g.fill(u-1,v,u+2,v+1,(a/2<<24)|0xe9deff);
                g.fill(u,v-1,u+1,v+2,(a/2<<24)|0xa5eaff);
            }
        }
    }
    static void draw(DrawContext g,int cx,int cy,int width,double t){
        boolean motion=Config.setting("menustyle","motion")!=3;
        if(!motion)t=0;
        width=Math.round(width*(1+.067F*BeatClock.energy()));
        prepare(t);
        int h=width*9/16;
        for(int pass=0;pass<2;pass++){
            if(pass==1)g.drawTexture(RenderPipelines.GUI_TEXTURED,ID,cx-width/2,cy-h/2,0F,0F,width,h,width,h,-1);
            for(int i=0;i<2;i++){
                double a=t*(.58-i*.23)+i*2.67;
                if((sin(a)>0?1:0)!=pass)continue;
                int x=cx+(int)(width*.39*cos(a)),y=cy+(int)(width*(.136*sin(a)+.078*cos(a)));
                int r=max(2,width/(i==0?39:67));
                Ui.rrect(g,x-r,y-r,r*2,r*2,r,0xff6b58ad);
                Ui.rrect(g,x-r,y-r,r*2-1,r*2-1,r,0xffdedaff);
            }
        }
        double age=(System.nanoTime()-changed)*1e-9;
        if(motion && age<1)for(int i=0;i<34;i++){
            double a=i*2.39996,r=width*(.08+.36*age);
            int x=cx+(int)(r*cos(a)),y=cy+(int)(.52*r*sin(a));
            g.fill(x,y,x+2,y+1,((int)(240*(1-age))<<24)|0xffdcff);
        }
    }
}
