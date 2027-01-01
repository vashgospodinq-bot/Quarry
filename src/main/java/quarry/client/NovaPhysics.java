package quarry.client;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.*;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;
import static quarry.client.Supernova.*;

final class NovaPhysics {
    private static final ArrayDeque<Spark> sparks=new ArrayDeque<>();
    private static final ArrayDeque<Vec3d> path=new ArrayDeque<>();
    private static final class Spark{
        Vec3d prev,p,v;int age,life,color;boolean chunk;
    }
    private static Object world;
    private static int ticks,seed;
    private static Vec3d victory;
    private static double start=-999,hit=-999,fire=-999;
    private static float velocity,stretch;
    private static double time(){return ticks*.05;}
    static float heat(){return f(2,"heat")*(float)exp(-max(0,time()-fire)*1.4);}
    static float power(){
        double a=time()-hit,b=time()-start;
        return (float)(f(3,"shock")*exp(-a*7)*sin(12*a)+f(4,"bend")*exp(-b*4.5)*sin(9*b));
    }
    static void finish(Vec3d p){if(on(4)){victory=p;start=time();}}
    static void strike(Entity target){
        fire=time();
        if(!on(3))return;
        hit=time();burst(Living22.at(target).add(0,target.getHeight()*.59,0),false);
    }
    static void burst(Vec3d p,boolean chunk){
        if(!on(3))return;
        int count=(int)(f(3,chunk?"shatter":"sparks")*(chunk?42:62));
        for(int i=0;i<count;i++){
            if(sparks.size()>=384)sparks.removeFirst();
            Spark s=new Spark();s.prev=s.p=p;s.chunk=chunk;
            double a=rnd(++seed,2)*TAU,r=.04+.165*rnd(seed,3);
            s.v=new Vec3d(cos(a)*r,.01+.21*rnd(seed,4),sin(a)*r);
            s.life=(int)(13+19*rnd(seed,6));
            s.color=chunk?Ui.lerp(0x56738f,0xeaffff,(float)rnd(seed,8)):Ui.lerp(0xff4915,0xfffac0,(float)rnd(seed,19));
            sparks.add(s);
        }
    }
    static void tick(MinecraftClient mc){
        if(world!=mc.world||mc.player==null){
            world=mc.world;sparks.clear();path.clear();ticks=seed=0;victory=null;hit=fire=start=-999;velocity=stretch=0;
        }
        if(mc.world==null||mc.player==null||mc.isPaused())return;
        ticks++;
        var player=mc.player;
        if(!on(3)){sparks.clear();path.clear();}
        double g=.009+.018*f(3,"weight");
        for(var iter=sparks.iterator();iter.hasNext();){
            var s=iter.next();
            if(++s.age>=s.life){iter.remove();continue;}
            s.prev=s.p;s.v=s.v.multiply(.97).add(0,-g,0);
            var next=s.p.add(s.v);
            var h=mc.world.raycast(new RaycastContext(s.p,next,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,player));
            if(h.getType()==HitResult.Type.MISS)s.p=next;
            else{
                var n=Vec3d.of(h.getSide().getVector());
                s.p=h.getPos().add(n.multiply(.009));
                s.v=s.v.subtract(n.multiply(1.5*s.v.dotProduct(n))).multiply(.68);
            }
        }
        Vec3d pos=Living22.at(player);
        if(!path.isEmpty()&&path.getLast().squaredDistanceTo(pos)>16)path.clear();
        if(on(3)&&player.getVelocity().horizontalLengthSquared()>.05)path.addLast(pos);
        else if(!path.isEmpty())path.removeFirst();
        if(path.size()>12)path.removeFirst();
        float target=player.getHandSwingProgress(.5f)*.88f+min(.4f,(float)player.getVelocity().horizontalLengthSquared());
        velocity=(velocity+.19f*(target-stretch))*.82f;stretch+=velocity;
    }
    static void draw(MinecraftClient mc,Vec3d cam,float pt){
        if(world!=mc.world||mc.player==null)return;
        double t=(ticks+pt)*.05;
        for(Spark s:sparks){
            var a=s.prev.subtract(cam);var b=a.lerp(s.p.subtract(cam),pt);
            float f=(float)min(1.,(s.life-s.age-pt)/7.);
            if(s.chunk){
                double v=t*14+s.life,u=.054*cos(v),w=.054*sin(v);
                quad(b.x-u,b.y-.045,b.z-w,s.color,f,b.x+u,b.y-.025,b.z+w,0x37445a,f,b.x+u,b.y+.044,b.z+w,s.color,f,b.x-u,b.y+.014,b.z-w,0xc9e7ff,f);
            }else{
                glow(b.x,b.y,b.z,.094,s.color,f*.52f);
                line(a.x,a.y,a.z,b.x,b.y,b.z,.004,.017,s.color,0,f);
            }
        }
        float gust=f(3,"gust");
        if(gust>0&&path.size()>1)for(int side=-1;side<=1;side+=2){
            Vec3d prev=null;int k=0;
            for(Vec3d p:path){
                double yaw=toRadians(mc.player.getYaw()),q=k++/(double)path.size();
                var v=p.subtract(cam).add(side*cos(yaw)*(.4+.24*(1-q)),.52+.62*q+.12*sin(q*6+t*4),side*sin(yaw)*(.4+.24*(1-q)));
                if(prev!=null)line(prev.x,prev.y,prev.z,v.x,v.y,v.z,.006,.021,0xdaf5ff,(float)q*gust*.52f,(float)q*gust*.56f);
                prev=v;
            }
        }
        double u=(t-start)/(.56+2.7*f(4,"duration"));
        if(victory!=null&&on(4)&&u>=0&&u<1){
            Vec3d p=victory.subtract(cam);int form=v(4,"form");
            double size=curve(u)*2.6;
            for(int i=0;i<165;i++){
                double r=rnd(i,2),a=i*2.4+u*(form==1?9:1),h=rnd(i,33),radius=size*(.52+.48*r);
                double y=switch(form){case 0->u*(3+4*h)-4*u*u;case 1->h*3.1+u*.34;case 2->.72+pow(cos(a*4),4)*1.17;default->(1-u)*(3+1.4*h);};
                if(form==1){a=h*TAU*2+t*3+(i%3)*TAU/3;radius*=.6;}
                if(form==3)radius*=.38;
                int c=Ui.lerp(Config.accent(),-1,(float)h);
                double x=p.x+cos(a)*radius,z=p.z+sin(a)*radius;
                float fade=(float)pow(max(.0,sin(PI*u)),.54);
                glow(x,p.y+y,z,.108,c,.53f*fade);
                line(x,p.y+y,z,x-.024*cos(a),p.y+y-(form==3?.31:.057),z-.024*sin(a),.019,.003,c,fade,.02f);
            }
        }
        if(on(8)){
            int count=v(8,"count")*6,color=hue(8);
            BlockPos.Mutable cell=new BlockPos.Mutable();
            for(int i=0;i<count;i++){
                double x=32*rnd(i,137)+t*f(8,"wind"),y=32*rnd(i,235)+.48*sin(t+i),z=32*rnd(i,87)+.36*sin(.61*t+i);
                x-=cam.x;y-=cam.y;z-=cam.z;
                x-=32*floor((x+16)/32);y-=32*floor((y+16)/32);z-=32*floor((z+16)/32);
                double d=sqrt(x*x+y*y+z*z);if(d<.45||d>15)continue;
                cell.set(cam.x+x,cam.y+y,cam.z+z);
                if(!mc.world.isAir(cell))continue;
                float a=(float)((1-d/15)*(.33+.29*sin(i+t)));
                glow(x,y,z,.018+.07*f(8,"size"),color,a);glow(x,y,z,.014,-1,a);
            }
        }
    }
    static void chain(MinecraftClient mc,boolean third){
        if(third||!on(2)||v(2,"chain")==0||!mc.player.getMainHandStack().isIn(net.minecraft.registry.tag.ItemTags.SWORDS))return;
        double side=mc.player.getMainArm()==net.minecraft.util.Arm.RIGHT?1:-1;
        double x=.32*side,y=-.17;
        for(int i=0;i<10;i++){
            double a=stretch*(1-i*.057)+.09*sin(time()*4-i*.36);
            x-=side*sin(a)*.018;y-=cos(a)*.018;
            for(int k=0;k<8;k++){
                double q=k*TAU/8,b=q+TAU/8,r=i%2==1?.003:.007;
                double u=x+r*cos(q),v=y+.012*sin(q),j=x+r*cos(b),l=y+.012*sin(b);
                line(fx*.7+rx*u+ux*v,fy*.7+ry*u+uy*v,fz*.7+rz*u+uz*v,fx*.7+rx*j+ux*l,fy*.7+ry*j+uy*l,fz*.7+rz*j+uz*l,.002,.002,k<4?0xffe5aa:0x95602a,f(2,"chain"),f(2,"chain"));
            }
        }
    }
}
