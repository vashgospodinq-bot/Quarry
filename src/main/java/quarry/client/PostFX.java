package quarry.client;

import java.nio.ByteBuffer;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.block.Blocks;
import static java.lang.Math.*;

final class PostFX extends Screen {
    private static final String[] KEYS={"bloomfx","motionblur","rgbshift","focusblur","screenreflect","ambientshade","lensstar","heatwave","exposure","filmgrade","underlens","shafts","wetworld","cloudshade"};
    private static final String[] NAMES={"Bloom","Motion Blur","RGB shift","Focus","Reflections","Occlusion","Flare","Heat","Exposure","Grading","Underwater","Rays","Wet World","Clouds"};
    private static final String[] LIGHTS={"qvemberhour","qvspire","qvsquall","qvbounce","qvpenumbra","qvstreak","qvgeode","qvkiln"};
    private static final float[] lightPower=new float[LIGHTS.length];
    private static final float[] values=new float[14];
    private static float yaw,pitch,heat;
    private static Object world;
    private static long stamp;
    static boolean request;
    static void tick(MinecraftClient mc){
        MirrorPool.update(mc);
        if(request){request=false;if(mc.world!=null)mc.setScreen(new PostFX(null));}
        if(!(Config.get("heatwave")||Config.get("fireform")||Config.get("habitatfx"))||mc.player==null||mc.world==null)return;
        if(mc.player.age%6!=0)return;
        var pos=mc.player.getBlockPos();
        heat=mc.player.isOnFire()?1:0;
        for(int i=-3;i<=3;i++)for(int j=-2;j<=2;j++)for(int k=-3;k<=3;k++){
            var st=mc.world.getBlockState(pos.add(i,j,k));
            if(st.getBlock() instanceof net.minecraft.block.CampfireBlock&&st.getLuminance()>0&&Config.get("habitatfx"))heat=max(heat,.76F-(float)sqrt(i*i+j*j+k*k)/5);
            if(st.isOf(Blocks.LAVA)||st.isOf(Blocks.FIRE)||st.isOf(Blocks.MAGMA_BLOCK)||st.isOf(Blocks.CAMPFIRE)&&st.getLuminance()>0)
                heat=max(heat,1-(float)sqrt(i*i+j*j+k*k)/5);
        }
    }
    static boolean active(MinecraftClient mc,ByteBuffer data){
        if(mc.world==null||mc.player==null)return false;
        boolean on=Supernova.post()|Finale.prepare(mc)|Vesper.active()|Observatory.active(mc);
        for(int i=0;i<LIGHTS.length;i++){
            String key=LIGHTS[i];
            lightPower[i]=Config.get(key)?Config.setting(key,"power")*.01f:0f;
            on|=lightPower[i]>0;
        }
        for(int i=0;i<13;i++){
            values[i]=Config.get(KEYS[i])?Config.setting(KEYS[i],"power")*.01F:0;
            if(Cinema.running()&&(i==3||i==9))
                values[i]=max(values[i],Config.setting("cinema",i==3?"lens":"grading")*.01F);
            if(i==7)values[i]=max(values[i],Config.get("fireform")||Config.get("habitatfx")?.44F:0)*heat;
            if(LivingYear.active()&&i==11&&Habitat.season()!=4)values[i]=max(values[i],.38F);
            if(i==10&&!mc.player.isSubmergedInWater())values[i]=0;
            if(i==12)values[i]*=Rain.film();
            on|=values[i]>0;
        }
        values[3]=max(values[3],Supernova.f(7,"focus"));values[0]=max(values[0],Supernova.f(7,"bloom"));
        float fog=Config.get("volfog")?Config.setting("volfog","power")*.01F:0;
        if(Config.get("caveair")&&FieldLife.inCave())fog=max(.22F,fog);
        if(Config.get("rain")&&(Habitat.season()!=4||Config.setting("yearcycle","replace")==0)&&Config.setting("rain","ssr")==1&&mc.world.getDimension().hasSkyLight()
            &&mc.world.isSkyVisible(mc.player.getBlockPos().up()))values[12]=max(values[12],Config.setting("rain","wet")*.008F);
        int cinematic=Living22.effects(mc);on|=cinematic!=0;
        int flags=Scenes.air();
        if(MirrorPool.active(mc))flags|=256;
        if(IrisWind.active(mc)||LivingProps.hanging())flags|=1024;
        float mist=0;
        if(Config.get("volclouds")&&mc.world.getDimension().hasSkyLight()){
            var eye=mc.gameRenderer.getCamera().getCameraPos();
            double h=2*(eye.y-Config.setting("volclouds","level"))/Config.setting("volclouds","depth");
            if(abs(h)<1&&mc.world.isSkyVisible(net.minecraft.util.math.BlockPos.ofFloored(eye))){
                double f=mc.world.getTime()*.003;
                double mass=.52+.22*sin(eye.x*.054+f)+.24*cos(eye.z*.07-f*.56)+.12*sin((eye.x+eye.z)*.13);
                mist=(float)(max(0,min(1,mass))*(1-h*h));
                if(mist>0)flags|=512;
            }
        }
        if(Atmosphere.light!=0&&mc.options.getPerspective().isFirstPerson())
            flags|=Atmosphere.light==0x49dcff?128:Atmosphere.light==0xff3530?192:64;
        if(Config.get("liquidfire")&&mc.player.isOnFire())flags|=8;
        if(Config.get("dynsun")&&mc.world.getDimension().hasSkyLight())flags|=16;
        if(Config.get("waterlace")&&mc.player.isSubmergedInWater())flags|=32;
        float pulse=Config.get("refracthit")?BeyondFx.pulse():0;
        if(!on&&fog==0&&values[12]==0&&flags==0&&pulse==0)return false;
        var camera=mc.gameRenderer.getCamera();
        float y=camera.getYaw(),p=camera.getPitch();
        long now=System.nanoTime();
        float dx=0,dy=0;
        if(world==mc.world&&now-stamp<200000000L){
            dx=clamp((float)IEEEremainder(y-yaw,360)*.005F,-.065F,.065F);
            dy=clamp((p-pitch)*.008F,-.08F,.08F);
        }
        stamp=now;world=mc.world;yaw=y;pitch=p;
        double sun=TAU*(mc.world.getTimeOfDay()%24000)/24000.;
        double sx=-cos(sun),sy=sin(sun),a=toRadians(y),b=toRadians(p);
        double depth=-sx*sin(a)*cos(b)-sy*sin(b);
        float sunX=-4,sunY=-4;
        if(sy>.025&&depth>.01&&mc.world.getDimension().hasSkyLight()){
            double f=.5/tan(toRadians(QuarryClient.worldFov)*.5)/depth;
            sunX=(float)(.5-sx*cos(a)*f*mc.getWindow().getFramebufferHeight()/max(1,mc.getWindow().getFramebufferWidth()));
            sunY=(float)(.5+(sy*cos(b)-sx*sin(a)*sin(b))*f);
        }
        data.clear();
        for(int i=0;i<8;i++)data.putFloat(values[i]);
        data.putFloat(-2-flags-pulse*.5F).putFloat((now%1000000000000L)*1e-9F).putFloat(dx).putFloat(dy);
        for(int i=8;i<13;i++)data.putFloat(values[i]);
        data.putFloat(sunX).putFloat(sunY).putFloat((float)(2*tan(toRadians(QuarryClient.worldFov)*.5)));
        data.putFloat(fog).putFloat((float)a).putFloat((float)b).putFloat((float)clamp(sy+.35,.18,1));
        MirrorPool.write(data,mc);
        data.putFloat(mist).putFloat(0).putFloat(0).putFloat(0);
        if((flags&1024)!=0)data.putFloat(212,IrisWind.write(mc,data,LivingProps.lights(mc,data)));
        while(data.position()<544)data.putFloat(0);
        MirrorPool.waves(data);
        // std140 tail shared with GlowSettings in weapon_glow.fsh
        for(float v:lightPower)data.putFloat(v);
        float partial=mc.getRenderTickCounter().getTickProgress(false);
        double angle=toRadians(camera.getEnvironmentAttributeInterpolator().get(
            net.minecraft.world.attribute.EnvironmentAttributes.SUN_ANGLE_VISUAL,partial));
        var eye=camera.getCameraPos();
        var pos=net.minecraft.util.math.BlockPos.ofFloored(eye);
        boolean sky=mc.world.getDimension().hasSkyLight()&&!mc.player.isSubmergedInWater();
        float rain=max(mc.world.getRainGradient(partial),Config.get("rain")&&Habitat.season()!=4?1f:0f);
        data.putFloat((float)-sin(angle)).putFloat((float)cos(angle)).putFloat(sky?1f:0f).putFloat(rain);
        data.putFloat((float)(eye.x%4096)).putFloat((float)eye.y).putFloat((float)(eye.z%4096))
            .putFloat(mc.world.getLightLevel(net.minecraft.world.LightType.SKY,pos)/15f);
        Finale.write(data);
        Vesper.write(data,mc);
        Living22.uniforms(data,mc,eye,partial,cinematic);
        Supernova.write(data,mc);
        Observatory.write(data,Observatory.active(mc)?Observatory.index(mc):-1,false);
        return true;
    }
    private final Screen parent;
    private final Map<String,Boolean> flags=new HashMap<>();
    private final int[] original=new int[14];
    private boolean saved;
    private int held=-1;
    private String param(int i){return i==13?"strength":"power";}
    PostFX(Screen parent){
        super(Text.literal("Shader Editor"));this.parent=parent;
        for(int i=0;i<KEYS.length;i++){
            original[i]=Config.setting(KEYS[i],param(i));flags.put(KEYS[i],Config.saved(KEYS[i]));
        }
        StudioScreen.preview=flags;
    }
    @Override public void close(){client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext g,int x,int y,float t){}
    @Override public void removed(){
        StudioScreen.preview=null;
        if(!saved)for(int i=0;i<14;i++)Config.setSettingQuiet(KEYS[i],param(i),original[i]);
    }
    private int step(){return clamp((height-58)/14,11,21);}
    private int left(){return width-198;}
    @Override public void render(DrawContext g,int mx,int my,float dt){
        int x=left(),h=step(),y=24;
        LiquidUI.panel(g,x-6,4,201,14*h+48,9,0xec0b1021);
        Ui.draw(g,textRenderer,"SHADER EDITOR",x+3,10,-1,false);
        for(int i=0;i<14;i++){
            int top=y+i*h,value=Config.setting(KEYS[i],param(i));
            boolean on=flags.get(KEYS[i]);
            Ui.draw(g,textRenderer,NAMES[i],x+3,top,on?-1:0xff8b8da6,false);
            Ui.rrect(g,x+86,top+2,80,5,2,0xff343a54);
            Ui.themeBand(g,x+86,top+2,80*value/100,5,2,Config.theme(),on?1:.32F);
            Ui.draw(g,textRenderer,""+value,x+169,top,0xffbebada,false);
        }
        int b=24+14*h;
        Ui.draw(g,textRenderer,"Отмена",x+6,b+6,-1,false);
        Ui.themeBand(g,x+92,b,96,19,6,Config.theme(),.94F);
        Ui.draw(g,textRenderer,"Сохранить",x+110,b+6,-1,false);
    }
    private void slide(double x){
        flags.put(KEYS[held],true);
        Config.setSettingQuiet(KEYS[held],param(held),clamp((int)round((x-left()-86)*1.25),held==13?10:0,100));
    }
    @Override public boolean mouseClicked(Click c,boolean twice){
        held=-1;
        int x=(int)c.x()-left(),y=(int)c.y()-24;
        if(x<0||x>190||y<0)return true;
        int row=y/step();
        if(row<14){
            if(x<85)flags.compute(KEYS[row],(k,v)->!v);
            else{held=row;slide(c.x());}
        }else if(y<step()*14+21){
            if(x>=92){saved=true;StudioScreen.preview=null;Config.applyLayers(flags);}
            close();
        }
        return true;
    }
    @Override public boolean mouseDragged(Click c,double x,double y){if(held>=0)slide(c.x());return true;}
}
