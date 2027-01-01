package quarry.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.nio.ByteBuffer;

final class Observatory extends Screen {
    private static final Identifier VIEW=Identifier.of("quarry_client","runtime/infinity");
    private static final String[] NAMES={"Singularity","Meridian","Inferno","Binary"};
    private static final String[] DESCRIPTIONS={"Чёрная дыра","Ледяной гигант","Затмение","Двойная звезда"};
    private static final int[] COLORS={0xfff2a5ff,0xff78edde,0xffffae65,0xffa2b2ff};
    private static final long EPOCH=System.nanoTime();
    private final Screen parent;
    private int scene=option("scene");
    private float yaw,pitch,zoom;
    private boolean hidden,broken;
    private Canvas canvas;

    private static final class Canvas extends AbstractTexture {
        final int w,h;
        Canvas(int w,int h){
            this.w=w;this.h=h;
            var device=RenderSystem.getDevice();
            glTexture=device.createTexture("Quarry observatory",GpuTexture.USAGE_TEXTURE_BINDING|GpuTexture.USAGE_RENDER_ATTACHMENT,TextureFormat.RGBA8,w,h,1,1);
            try{
                glTextureView=device.createTextureView(glTexture);
                sampler=RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
            }catch(RuntimeException e){close();throw e;}
        }
    }
    Observatory(Screen parent){
        super(Text.literal("Quarry Infinity"));
        this.parent=parent;
        reset();
    }
    private static int option(String id){return Config.setting("infinity",id);}
    static boolean active(MinecraftClient mc){
        return Config.get("infinity")&&mc.world!=null&&mc.world.getDimension().hasSkyLight()
            &&mc.player!=null&&!mc.player.isSubmergedInWater()&&option("light")>0;
    }
    static int index(MinecraftClient mc){
        return (option("scene")+(option("auto")==1?Math.floorMod(mc.world.getTimeOfDay()/24000L,4):0))%4;
    }
    static Identifier atlas(int i){return Identifier.of("quarry_client","textures/infinity/atlas"+i+".png");}
    static void write(ByteBuffer data,int id,boolean preview){
        float time=(System.nanoTime()-EPOCH)*1e-9F*option("speed")*.01F;
        if(preview&&Config.setting("menustyle","motion")==3)time=0;
        data.putFloat(time).putFloat((float)Math.toRadians(option("azimuth")))
            .putFloat((float)Math.toRadians(option("height"))).putFloat(Math.max(0,id));
        data.putFloat(option("size")*.01F).putFloat(id<0?0:option("light")*.01F).putFloat(option("cycle")).putFloat(Config.get("qweather")?2:1);
    }
    private void reset(){yaw=option("azimuth");pitch=-option("height");zoom=1.36f;}
    private void choose(int next){scene=Math.floorMod(next,4);reset();MenuAudio.play("tap");}
    private void apply(){
        Config.setSettingQuiet("infinity","auto",0);
        Config.setSettingQuiet("infinity","scene",scene);
        if(option("light")==0)Config.setSettingQuiet("infinity","light",95);
        Config.applyLayers(java.util.Map.of("infinity",true));
        close();
    }
    @Override public void removed(){
        if(canvas!=null){client.getTextureManager().destroyTexture(VIEW);canvas=null;}
        super.removed();
    }
    @Override public void close(){client.setScreen(parent);}
    @Override public void renderBackground(DrawContext g,int x,int y,float d){}
    private void text(DrawContext g,String s,int y,int c){
        Ui.draw(g,textRenderer,s,(width-Ui.w(textRenderer,s))/2,y,c,false);
    }
    private boolean over(double x,double y,int left,int top,int w,int h){return x>=left&&x<left+w&&y>=top&&y<top+h;}
    private void button(DrawContext g,int x,int y,int w,String name,boolean active,boolean hover){
        Ui.rrect(g,x,y,w,22,8,active?COLORS[scene]:hover?0xed34284e:0xcd100f22);
        Ui.ring(g,x,y,w,22,8,hover?-1:0x66ffffff);
        Ui.draw(g,textRenderer,name,x+(w-Ui.w(textRenderer,name))/2,y+7,active?0xff100c1b:-1,false);
    }
    @Override public void render(DrawContext g,int mx,int my,float dt){
        if(!broken)try{
            int w=Math.clamp(client.getWindow().getFramebufferWidth(),320,2560);
            int h=Math.clamp((int)(w*(double)height/Math.max(1,width)),180,2160);
            if(canvas==null||canvas.w!=w||canvas.h!=h){
                Canvas next=new Canvas(w,h);
                client.getTextureManager().registerTexture(VIEW,next);canvas=next;
            }
            WeaponGlow.preview(canvas.getGlTextureView(),scene,w,h,yaw,pitch,zoom);
            g.drawTexture(RenderPipelines.GUI_TEXTURED,VIEW,0,0,0f,0f,width,height,w,h,w,h);
        }catch(RuntimeException e){
            broken=true;org.slf4j.LoggerFactory.getLogger("Quarry").warn("Infinity preview unavailable",e);
        }
        if(broken){g.fill(0,0,width,height,0xff120e20);text(g,"Не удалось открыть предпросмотр",height/2,-1);}
        if(hidden)return;
        int mid=width/2;
        g.fillGradient(0,0,width,70,0xde050413,0x00050413);
        g.fillGradient(0,height-92,width,height,0x00050413,0xf0050413);
        text(g,"Q U A R R Y    /    I N F I N I T Y",14,COLORS[scene]);
        text(g,DESCRIPTIONS[scene],30,-1);
        button(g,width-34,9,24,"×",false,over(mx,my,width-34,9,24,22));
        for(int i=0;i<4;i++){
            int x=mid-150+76*i;
            button(g,x,height-63,72,NAMES[i],scene==i,over(mx,my,x,height-63,72,22));
        }
        if(height>210)text(g,"ЛКМ  обзор     Колесо  зум     F1  скрыть     R  центр",height-81,0xffe9e5ff);
        button(g,mid-115,height-34,133,"Применить в мире",true,over(mx,my,mid-115,height-34,133,22));
        button(g,mid+24,height-34,91,"Отключить",false,over(mx,my,mid+24,height-34,91,22));
    }
    @Override public boolean mouseClicked(Click c,boolean twice){
        if(c.button()!=0||hidden)return false;
        double x=c.x(),y=c.y();int mid=width/2;
        if(over(x,y,width-34,9,24,22)){close();return true;}
        for(int i=0;i<4;i++)if(over(x,y,mid-150+76*i,height-63,72,22)){choose(i);return true;}
        if(over(x,y,mid-115,height-34,133,22)){apply();return true;}
        if(over(x,y,mid+24,height-34,91,22)){Config.applyLayers(java.util.Map.of("infinity",false));close();return true;}
        return true;
    }
    @Override public boolean mouseDragged(Click c,double dx,double dy){
        if(c.button()!=0)return false;
        yaw-=dx*zoom*56/height;pitch=Math.clamp(pitch-(float)dy*zoom*56/height,-89f,0f);return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double sx,double sy){
        zoom=Math.clamp(zoom*(float)Math.exp(-sy*.13),.37f,2.1f);return true;
    }
    @Override public boolean keyPressed(KeyInput k){
        switch(k.key()){
            case 290->hidden=!hidden;
            case 82->reset();
            case 263->choose(scene-1);
            case 262->choose(scene+1);
            case 257->apply();
            default->{return super.keyPressed(k);}
        }
        return true;
    }
}
