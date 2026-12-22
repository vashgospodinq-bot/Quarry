package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.*;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import static java.lang.Math.*;
import static quarry.client.SystemCore.*;
import static quarry.client.Gfx.*;

final class SystemVisuals {
    static final int ACC=0xff57d9be;
    private static LivingEntity target;
    private static long last,land;
    private static Vec3d jump,mark;
    private static boolean ground,markKey;
    private record Sample(Vec3d point,long at){}
    private static final Deque<Sample> history=new ArrayDeque<>();
    private static final Map<Integer,String> used=new HashMap<>();
    private static final List<List<Vec3d>> paths=new ArrayList<>();
    static void reset(){target=null;mark=jump=null;history.clear();used.clear();paths.clear();ground=false;}
    static void hit(LivingEntity victim){
        if(target!=victim)history.clear();
        target=victim;last=System.currentTimeMillis();
    }
    private static Vec3d pos(Entity e){return new Vec3d(e.getX(),e.getY(),e.getZ());}
    static void tick(MinecraftClient mc){
        var p=mc.player;long now=System.currentTimeMillis();
        if(ground&&!p.isOnGround()&&p.getVelocity().y>0&&on("jump_circles")){land=now;jump=pos(p);}
        ground=p.isOnGround();
        if(target!=null&&(!target.isAlive()||target.isRemoved()||now-last>max(3000,num("target_esp.hold")*1000))){target=null;history.clear();}
        if(on("backtrack")&&target!=null){
            history.addLast(new Sample(pos(target),now));
            while(!history.isEmpty()&&now-history.peek().at>num("backtrack.window"))history.removeFirst();
        }else history.clear();
        boolean markDown=on("waypoints")&&held(77);
        if(markDown&&!markKey){
            mark=mc.crosshairTarget!=null&&mc.crosshairTarget.getType()==HitResult.Type.BLOCK?mc.crosshairTarget.getPos():pos(p);
            notice("M · "+(int)mark.x+" "+(int)mark.y+" "+(int)mark.z);
        }
        markKey=markDown;
        if(on("itemtracker")){
            for(var e:mc.world.getPlayers()){
                int id=e.getId();
                if(!e.isUsingItem()){used.remove(id);continue;}
                if((e==p&&!yes("itemtracker.include_self"))||e.distanceTo(p)>num("itemtracker.radius")||!p.canSee(e))continue;
                String name=e.getActiveItem().getName().getString();
                if(!name.equals(used.put(id,name)))notice(e.getName().getString()+" · "+name);
            }
        }
        paths.clear();
        if(on("trajectories")||on("pearl_tracer")){
            var held=p.getMainHandStack();
            boolean pearl=held.isOf(Items.ENDER_PEARL),bow=held.isOf(Items.BOW)&&p.isUsingItem();
            if(pearl||on("trajectories")&&(bow||held.isOf(Items.SNOWBALL)||held.isOf(Items.EGG))){
                double f=min(1,p.getItemUseTime()/20.);
                trace(mc,p.getEyePos(),p.getRotationVec(1).multiply(bow?f*(2+f):1.5),bow?.05:.03);
            }
            for(var entity:mc.world.getEntities()){
                if(paths.size()>=6)break;
                if(entity instanceof ProjectileEntity && entity.squaredDistanceTo(p)<2304&&entity.getVelocity().lengthSquared()>.015&&
                    (on("trajectories")||entity.getType()==EntityType.ENDER_PEARL))trace(mc,pos(entity),entity.getVelocity(),.03);
            }
        }
    }
    private static void trace(MinecraftClient mc,Vec3d p,Vec3d v,double gravity){
        var list=new ArrayList<Vec3d>();list.add(p);
        for(int j=0;j<64;j++){
            var end=p.add(v);
            var hit=mc.world.raycast(new RaycastContext(p,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,mc.player));
            if(hit.getType()!=HitResult.Type.MISS){list.add(hit.getPos());break;}
            list.add(end);p=end;v=v.multiply(.99).add(0,-gravity,0);
        }
        paths.add(list);
    }
    static void draw(Vec3d cam){
        SystemPort.draw(cam);SystemTools.draw(cam);
        long now=System.currentTimeMillis();
        if(on("waypoints")&&yes("waypoints.render_in_world")&&mark!=null&&mark.distanceTo(cam)<num("waypoints.max_distance")){
            var v=mark.subtract(cam);line(v.x,v.y,v.z,v.x,v.y+6,v.z,.05,.01,ACC,1,0);
            ring(v.x,v.y+.05,v.z,.44,.02,ACC,.9f);
        }
        if(on("jump_circles")&&jump!=null){
            double f=(now-land)/(1000*num("jump_circles.lifetime"));
            if(f>=0&&f<1){
                var v=jump.subtract(cam);int color=ink("jump_circles.color");
                for(int i=0;i<3;i++)ring(v.x,v.y+.02+i*.008,v.z,max(.01,sqrt(f)*num("jump_circles.radius")-.06*i),.02,color,(float)((1-f)/(i+1)));
            }
        }
        if(target!=null&&on("target_esp")&&now-last<num("target_esp.hold")*1000){
            var v=pos(target).subtract(cam);
            double t=now*.003*num("target_esp.speed"),r=num("target_esp.radius");
            for(int j=0;j<30;j++){
                double a=t+j*TAU/30;
                glow(v.x+r*cos(a),v.y+target.getHeight()*(.52+.42*sin(a*2+t)),v.z+r*sin(a),num("target_esp.point_size"),ink("target_esp.color"),.77f);
            }
        }
        if(on("backtrack")&&yes("backtrack.show_box")&&!history.isEmpty()){
            var v=history.peek().point.subtract(cam);
            for(int i=0;i<4;i++){
                double a=PI*.5*i+PI*.25;
                line(v.x+.43*cos(a),v.y,v.z+.43*sin(a),v.x+.43*cos(a),v.y+1.8,v.z+.43*sin(a),.012,.012,ink("backtrack.box_color"),.68f,.68f);
            }
        }
        for(var path:paths){
            int c=on("trajectories")?ink("trajectories.line_color"):ACC;
            if(!on("trajectories")||yes("trajectories.show_line"))for(int i=1;i<path.size();i++){
                var a=path.get(i-1).subtract(cam);var b=path.get(i).subtract(cam);
                line(a.x,a.y,a.z,b.x,b.y,b.z,.014,.014,c,.85f,.85f);
            }
            if(!on("trajectories")||yes("trajectories.show_landing")){
                var end=path.getLast().subtract(cam);ring(end.x,end.y+.02,end.z,.26,.016,c,.9f);
            }
        }
    }
    private static void text(DrawContext g,MinecraftClient mc,String s,int x,int y,int c){
        int w=mc.textRenderer.getWidth(s);
        Ui.rrect(g,x-w/2-4,y-3,w+8,14,4,0xd910171e);
        g.drawTextWithShadow(mc.textRenderer,s,x-w/2,y,c);
    }
    static void hud(DrawContext g,RenderTickCounter tick){
        var mc=MinecraftClient.getInstance();var p=mc.player;
        if(p==null||mc.world==null||mc.options.hudHidden||mc.options.playerListKey.isPressed())return;
        int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight();
        if(on("worldtint"))g.fill(0,0,w,h,((int)(2.55*num("worldtint.opacity"))<<24)|(ink("worldtint.color")&0xffffff));
        if(on("ambience"))g.fillGradient(0,0,w,h,0x25234182,((int)(68*num("ambience.world_group"))<<24)|0xff9655);
        if(on("attack_effect")&&yes("attack_effect.flash")){
            double life=1-(System.currentTimeMillis()-last)/340.;
            if(life>0)g.fillGradient(0,0,w,h/2,((int)(94*life)<<24)|(ink("attack_effect.colors")&0xffffff),0);
        }
        if(on("hud")){
            int count=(int)all.values().stream().filter(m->m.enabled).count();
            String s="SYSTEM   /   "+mc.getCurrentFps()+" FPS   /   "+count;
            text(g,mc,s,w-10-mc.textRenderer.getWidth(s)/2,10,ACC);
            int y=29;
            for(var m:all.values())if(m.enabled&&m.bind>0&&y<h/2){
                String row=m.label+" · "+keyLabel(m.bind);
                text(g,mc,row,w-10-mc.textRenderer.getWidth(row)/2,y,-1);y+=16;
            }
        }
        if(mark!=null&&on("waypoints")&&yes("waypoints.render_in_hud")&&mark.distanceTo(pos(p))<num("waypoints.max_distance")){
            var v=Nametags.project(mark.x,mark.y+1,mark.z,w,h);
            if(v!=null)text(g,mc,"◆ "+(int)mark.distanceTo(pos(p))+" m",(int)v[0],(int)v[1],ACC);
        }
        if(!(on("player_esp")||on("nametags")||on("tracers")||on("show_invisible")||on("item_esp")||on("tnt_timer")))return;
        int drawn=0;
        for(var e:mc.world.getEntities()){
            if(e==p||e.isSpectator()||e.squaredDistanceTo(p)>65536)continue;
            boolean player=e instanceof net.minecraft.entity.player.PlayerEntity;
            if(!player&&!(e instanceof ItemEntity&&on("item_esp"))&&!(e instanceof TntEntity&&on("tnt_timer")))continue;
            if(e.isInvisibleTo(p)&&!on("show_invisible"))continue;
            var a=Nametags.project(e.getX(),e.getY()+e.getHeight(),e.getZ(),w,h);
            var b=Nametags.project(e.getX(),e.getY(),e.getZ(),w,h);
            if(a==null||b==null)continue;
            if(++drawn>96)break;
            int x=(int)a[0],y=(int)a[1],height=max(6,(int)b[1]-y),r=max(3,height/5);
            if(e instanceof TntEntity t){
                text(g,mc,String.format(Locale.ROOT,"TNT  %.1f",t.getFuse()/20.),x,y-(int)(15*num("tnt_timer.plate_scale")),0xffff977c);
            }else if(e instanceof ItemEntity item){
                if(yes("item_esp.only_valuable")&&item.getStack().getRarity().ordinal()==0&&!item.getStack().hasEnchantments())continue;
                text(g,mc,item.getStack().getName().getString()+" ×"+item.getStack().getCount(),x,y-(int)(9*num("item_esp.scale")),ACC);
            }else if(e instanceof LivingEntity living){
                boolean invis=e.isInvisibleTo(p);
                if(on("player_esp")&&(!(p.isTeammate(e)||friends.contains(e.getName().getString()))||yes("player_esp.show_friends"))||invis&&yes("show_invisible.show_hitbox"))
                    Ui.ring(g,x-r,y,r*2,height,2,invis?0xffdfadff:ink("player_esp.shape_colors"));
                if(on("nametags")&&p.distanceTo(e)<num("nametags.max_distance")||invis){
                    String name=on("protect")&&yes("protect.hide_nick")?"Player":e.getName().getString();
                    text(g,mc,name+"  "+(yes("nametags.hearts")?"♥ ":"")+(int)ceil(living.getHealth()),x,y-15,-1);
                }
                if(on("tracers")&&p.distanceTo(e)<num("tracers.max_distance")){
                    int c=ink("tracers.enemy_color");
                    for(int i=0;i<=60;i++){
                        int u=w/2+(x-w/2)*i/60,v=h/2+((int)b[1]-h/2)*i/60;
                        g.fill(u,v,u+1,v+1,c);
                    }
                    if(yes("tracers.labels"))text(g,mc,(int)e.distanceTo(p)+"m",x,(int)b[1]+3,c);
                }
            }
        }
    }
}
