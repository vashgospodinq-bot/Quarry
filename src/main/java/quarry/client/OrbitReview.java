package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** A local stage reconstruction, independent of the framebuffer replay. */
final class OrbitReview extends Screen {
    private record Actor(int id,Vec3d position,float height,EntityRenderState model,float health){}
    private record Take(List<Actor> actors,boolean hit){}
    private static final ArrayDeque<Take> rolling=new ArrayDeque<>();
    private static Object world;
    private static boolean requested,hit;
    private static int opponent=-1;
    private final Take[] clip;
    private double time,yaw=.5,elevation=.33,zoom=1;
    private float rate=1;
    private long previous;
    private boolean paused,scrub;
    private OrbitReview(){
        super(Text.literal("Quarry • Cinematic Replay"));
        clip=rolling.toArray(Take[]::new);
    }
    static void mark(LivingEntity e){if(Config.get("orbitreview")){opponent=e.getId();hit=true;}}
    static String open(){
        if(!Config.get("orbitreview")||Config.get("streamer"))return "Включи Cinematic Replay и отключи режим стримера";
        if(rolling.size()<3)return "Пока мало кадров";
        requested=true;return "Повтор · 3D сцена";
    }
    private static Actor capture(MinecraftClient mc,LivingEntity e){
        var model=mc.getEntityRenderDispatcher().getRenderer(e).getAndUpdateRenderState(e,1f);
        model.light=0xf000f0;
        return new Actor(e.getId(),Living22.at(e),e.getHeight(),model,e.getHealth());
    }
    static void sample(MinecraftClient mc){
        if(world!=mc.world||mc.player==null||!Config.get("orbitreview")||Config.get("streamer")){
            world=mc.world;rolling.clear();hit=requested=false;opponent=-1;
            if(mc.currentScreen instanceof OrbitReview)mc.setScreen(null);
            return;
        }
        if(mc.currentScreen instanceof OrbitReview||mc.isPaused())return;
        if(requested&&mc.currentScreen==null){
            requested=false;if(rolling.size()>=3)mc.setScreen(new OrbitReview());return;
        }
        var actors=new ArrayList<Actor>();
        actors.add(capture(mc,mc.player));
        mc.world.getEntitiesByClass(LivingEntity.class,mc.player.getBoundingBox().expand(9),e->
            e!=mc.player&&!e.isInvisibleTo(mc.player)&&e.isAlive()&&mc.player.canSee(e))
            .stream().sorted(Comparator.comparingDouble(e->e.getId()==opponent?-1:e.squaredDistanceTo(mc.player)))
            .limit(3).forEach(e->actors.add(capture(mc,e)));
        rolling.addLast(new Take(actors,hit));hit=false;
        if(rolling.size()>240)rolling.removeFirst();
    }
    private void seek(double x){time=clamp((x-18)/max(1,width-36),0.,1.)*(clip.length-1);paused=true;}
    @Override public boolean mouseClicked(Click c,boolean twice){
        if(c.button()!=0)return false;
        scrub=c.y()>height-38;
        if(scrub)seek(c.x());
        return true;
    }
    @Override public boolean mouseDragged(Click c,double dx,double dy){
        if(scrub)seek(c.x());
        else {yaw+=dx*.012;elevation=clamp(elevation+dy*.008,.08,.87);}
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        zoom=clamp(zoom*pow(1.1,dy),.5,2.8);return true;
    }
    @Override public boolean keyPressed(KeyInput input){
        switch(input.key()){
            case 32 -> paused=!paused;
            case 263,262 -> {paused=true;time=clamp(floor(time)+(input.key()==262?1:-1),0.,clip.length-1.);}
            case 265 -> rate=min(2,rate*2);
            case 264 -> rate=max(.125f,rate*.5f);
            case 82 -> {time=0;paused=false;}
            default -> {return super.keyPressed(input);}
        }
        return true;
    }
    @Override public void renderBackground(DrawContext g,int x,int y,float dt){}
    private static void segment(DrawContext g,double x,double y,double u,double v,int color){
        var m=g.getMatrices();m.pushMatrix();m.translate((float)x,(float)y);m.rotate((float)atan2(v-y,u-x));
        m.scale((float)hypot(u-x,v-y),1);g.fill(0,0,1,1,color);m.popMatrix();
    }
    @Override public void render(DrawContext g,int mx,int my,float dt){
        long now=System.nanoTime();
        if(!paused&&previous!=0)time=(time+min(.2,(now-previous)*1e-9)*20*rate)%clip.length;
        previous=now;
        int k=min(clip.length-1,(int)time);
        var current=clip[k];var next=clip[min(clip.length-1,k+1)];
        double f=time-k,c=cos(yaw),s=sin(yaw),tilt=sin(elevation),unit=min(width/10.,height/6.5)*zoom;
        Vec3d center=current.actors.getFirst().position.lerp(next.actors.getFirst().position,f);
        int cx=width/2,cy=height*55/100;
        g.fillGradient(0,0,width,height,0xff090c19,0xff221731);
        int accent=Config.uiAccent();
        for(int i=-12;i<=12;i++){
            double u=i*unit,v=12*unit;
            segment(g,cx+c*u-s*v,cy+tilt*(s*u+c*v),cx+c*u+s*v,cy+tilt*(s*u-c*v),0x193cbdff);
            segment(g,cx+s*u-c*v,cy+tilt*(c*u+s*v),cx+s*u+c*v,cy+tilt*(c*u-s*v),0x1ca388ff);
        }
        for(int j=max(0,k-40);j<k;j++){
            Vec3d q=clip[j].actors.getFirst().position.subtract(center);
            int u=cx+(int)(unit*(q.x*c+q.z*s)),v=cy+(int)(tilt*unit*(q.x*s-q.z*c));
            Ui.rrect(g,u-2,v-1,4,3,1,((int)(175*(1.-(k-j)/41.))<<24)|(accent&0xffffff));
        }
        var list=new ArrayList<>(current.actors);
        list.sort(Comparator.comparingDouble(a->a.position.x*s-a.position.z*c));
        for(var a:list){
            Vec3d p=a.position;
            for(var b:next.actors)if(b.id==a.id){p=p.lerp(b.position,f);break;}
            p=p.subtract(center);
            int x=cx+(int)((p.x*c+p.z*s)*unit),y=cy+(int)(((p.x*s-p.z*c)*tilt-p.y*cos(elevation))*unit);
            int r=(int)(unit*max(1.2,a.height*.94)),mid=y-(int)(unit*a.height*.48);
            if(x+r<0||x-r>width||mid+r<0||mid-r>height)continue;
            int color=a.id==current.actors.getFirst().id?accent:0xffff9871;
            int rad=max(5,(int)(unit*.48));
            Ui.rrect(g,x-rad,y-rad/4,rad*2,max(3,rad/2),rad/4,0x77000000|(color&0xffffff));
            var rot=new Quaternionf().rotateZ((float)PI).rotateX((float)elevation).rotateY((float)(PI-yaw));
            g.addEntity(a.model,(float)unit,new Vector3f(0,a.height*.5f,0),rot,null,x-r,mid-r,x+r,mid+r);
            if(a.id!=current.actors.getFirst().id){
                int v=y-(int)(unit*a.height)-12;
                g.drawCenteredTextWithShadow(textRenderer,(int)ceil(a.health)+" HP",x,v,color);
            }
        }
        g.fillGradient(0,0,width,40,0xc3090a15,0);
        Ui.draw(g,textRenderer,"QUARRY   /   3D REPLAY",16,13,-1,false);
        String state=String.format(Locale.ROOT,"%s   %.1f s   /   %.1f s   ·   %s×",paused?"II":"▶",time/20,clip.length/20.,rate);
        Ui.draw(g,textRenderer,state,width-15-Ui.w(textRenderer,state),13,0xffc5bcff,false);
        g.fillGradient(0,height-57,width,height,0,0xf80a0915);
        int b=height-28,px=18+(int)(min(1,time/(clip.length-1))*(width-36));
        g.fill(18,b,width-18,b+2,0xff554a73);g.fill(18,b,px,b+2,accent);
        for(int j=0;j<clip.length;j++)if(clip[j].hit){
            int u=18+j*(width-36)/(clip.length-1);g.fill(u,b-4,u+1,b+4,0xffffbe81);
        }
        Ui.rrect(g,px-3,b-3,7,7,3,-1);
        g.drawCenteredTextWithShadow(textRenderer,Ui.trim(textRenderer,"ЛКМ  ракурс     Колесо  зум     Пробел  пауза     ← →  кадры     ↑ ↓  скорость     R  повтор",width-18),cx,height-15,0xffd7d2e6);
    }
}
