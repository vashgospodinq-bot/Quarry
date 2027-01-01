package quarry.client;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.block.*;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class LivingYear {
    private record Puff(Vec3d p,double born,int season,boolean landing){}
    private static final ArrayDeque<Puff> puffs=new ArrayDeque<>();
    private static boolean grounded;
    private static int ticks;
    private static Object world;
    private static Vec3d last;
    static boolean active(){return Habitat.season()!=0&&Config.setting("yearcycle","immersive")==1;}
    private static float chill;
    static void frost(net.minecraft.client.gui.DrawContext g,int w,int h){
        if(chill<=0||!active()||Habitat.season()!=4||Config.setting("yearcycle","lens")==0)return;
        for(int i=0;i<36;i++){
            int x=(int)(w*((i*.618034)%1)),dir=i%2==0?1:-1;
            int n=(int)(chill*min(22,h*.076)*(.66+.33*sin(i*31.)));
            int ink=((int)(108*chill)<<24)|0xcdefff;
            for(int j=0;j<n;j++){
                int y=dir>0?j:h-1-j,u=x+(int)(j*.55*cos(i));
                g.fill(u,y,u+1,y+1,ink);
                if(j%5==1)for(int k=1;k<=min(3,n-j);k++)for(int d=-1;d<=1;d+=2)
                    g.fill(u+k*d,y+k*dir,u+k*d+1,y+k*dir+1,ink);
            }
        }
    }
    static void step(MinecraftClient mc){
        var p=mc.player;
        if(world!=mc.world){world=mc.world;last=null;chill=0;ticks=0;puffs.clear();grounded=p.isOnGround();}
        ticks++;
        boolean cold=active()&&Habitat.season()==4&&!p.isSubmergedInWater()&&mc.world.isSkyVisible(p.getBlockPos().up());
        chill=clamp(chill+(cold?(p.isSprinting()?.035F:.011F):-.04F),0F,1F);
        while(!puffs.isEmpty()&&ticks-puffs.peek().born>21)puffs.remove();
        if(!active()&&!Config.get("snowkick")){last=null;return;}
        var pos=p.getBlockPos();var here=new Vec3d(p.getX(),p.getY(),p.getZ());
        boolean land=p.isOnGround()&&!grounded;
        if(p.isOnGround()&&(land||last==null||last.squaredDistanceTo(here)>.42)){
            boolean snow=mc.world.getBlockState(pos).isOf(Blocks.SNOW)||mc.world.getBlockState(pos.down()).isOf(Blocks.SNOW_BLOCK);
            int s=snow?4:Habitat.season();
            if(last!=null&&s>0&&(active()||s==4)&&mc.world.isSkyVisible(pos.up())&&puffs.size()<10)
                puffs.add(new Puff(here,ticks,s,land));
            last=here;
        }
        grounded=p.isOnGround();
    }
    private static boolean ice(BlockState s){return s.isOf(Blocks.ICE)||s.isOf(Blocks.BLUE_ICE)||s.isOf(Blocks.PACKED_ICE);}
    static boolean source(BlockState s,int seed,World w,BlockPos b){
        return s.isIn(BlockTags.FLOWERS)&&(Config.get("flowerwings")||active()&&Habitat.season()<=2)
            ||s.isOf(Blocks.NETHER_PORTAL)&&Config.get("gatefx")
            ||ice(s)&&(Config.get("lakeice")||active()&&Habitat.season()==4)
            ||active()&&(seed&7)==0&&s.isSideSolidFullSquare(w,b,Direction.UP)&&w.getBlockState(b.up()).isAir()&&w.isSkyVisible(b.up());
    }
    static void sourceDraw(World w,BlockPos b,double x,double y,double z,double t,int seed){
        var s=w.getBlockState(b);
        if(s.isOf(Blocks.NETHER_PORTAL)){
            boolean along=s.get(NetherPortalBlock.AXIS)==Direction.Axis.X;
            if(Config.get("gatefx"))LivingProps.portal(w,b,x,y,z,along,t);
            for(int j=0;j<3;j++){
                double k=.48*sin(seed+t*1.8+j),u=(seed*.13+t*.52+j/3.)%1,d=.38*sin(u*PI*2);
                glow(x+(along?k:d),y+u,z+(along?d:k),.17+j*.07,j==1?0xff86fd:0x915aff,(float)(.52*sin(PI*u)));
            }
        }else if(s.isIn(BlockTags.FLOWERS)){
            double k=max(0,sin(t*.74+seed)),a=t*1.7+seed;
            double l=x+k*.85*cos(a),m=y+.72+k*(.76+.13*sin(4*a)),n=z+k*.8*sin(a);
            for(int j=-1;j<=1;j+=2){
                double f=.45+.52*sin(t*(k>0?21:5)+seed),dx=.15*j*cos(f),dy=.14*abs(sin(f));
                int c=seed%2==0?0xff9a42:0x63ddff;
                quad(l,m,n-.04,c,1,l+dx,m+dy,n-.12,c,.91F,l+dx*.88,m+dy,n+.09,c,1,l,m,n+.05,0x332448,1);
            }
            line(l,m,n-.09,l,m,n+.08,.016,.015,0x342235,1,1);
        }else if(ice(s)){
            for(int j=0;j<3;j++){
                double a=seed+j*2.09,dx=cos(a)*.4,dz=sin(a)*.4;
                flat(x,z,x+dx*.53,z+dz*.46,y+1.009,.009,0xc4f5ff,.82F);
                flat(x+dx*.53,z+dz*.46,x+dx,z+dz,y+1.009,.005,0xe8ffff,.56F);
            }
            glow(x,y+1.03,z,.18,0xa9ffff,(float)(.23+.22*sin(seed+t)));
        }else if(active()){
            int season=Habitat.season();
            if(season==2){
                double a=t*.83+seed;
                double h=.18+.15*sin(t*1.6+seed);
                int c=w.isDay()?0xffdda3:0xe8ff74;
                glow(x+sin(a)*.72,y+1.52+h,z+cos(a*.79),.065,c,.9F);
                glow(x+sin(a)*.72,y+1.52+h,z+cos(a*.79),.32,c,(float)h);
            }else if(season==4){
                glow(x,y+1.16,z,.078,0xf1ffff,(float)pow(.5+.5*sin(seed+t*2.2),15));
                if((seed&31)==0)glow(x+.43*sin(t+seed),y+1.15,z,.87,0xcceaff,.12F);
            }else{
                for(int j=0;j<4;j++){
                    double a=seed+j*4.,l=x+.37*cos(a),n=z+.38*sin(a),r=season==1?.047:.086,m=y+1.014+j*.002;
                    int c=season==1?0xffc5da:j%2==0?0xff8633:0xf3bc40;
                    quad(l-r,m,n,c,.9F,l,m+.012,n-r*.61,c,.94F,l+r,m,n,c,.8F,l,m,n+r*.61,c,.82F);
                }
            }
        }
    }
    static void flame(double x,double y,double z,double t,int seed){
        for(int j=0;j<6;j++){
            double a=j*2.4+seed,b=(t*1.2+j*.16)%1,r=.26*cos(a),s=.26*sin(a);
            double l=x+r+.11*sin(t*6+a),n=z+s+.1*cos(t*5+a);
            line(x+r,y+.08,z+s,l,y+.74+.24*sin(t*7+j),n,.18,.008,j%2==0?0xffbf38:0xff5821,.7F,.09F);
            glow(l+b*Rain.windX,y+.63+1.3*b,n+b*Rain.windZ,.041,0xffce76,(float)(1-b));
        }
    }
    static void cascade(double x,double y,double z,double t,boolean lit){
        if(lit&&x*x+z*z<115){
            for(int k=0;k<6;k++){
                int color=Fx.hsv(.74F*k/5,.67F,1);
                double radius=.61-k*.028;
                for(int j=0;j<15;j++){
                    double a=PI*j/15,b=PI*(j+1)/15;
                    line(x+rx*radius*cos(a),y+.91+radius*sin(a),z+rz*radius*cos(a),
                         x+rx*radius*cos(b),y+.91+radius*sin(b),z+rz*radius*cos(b),.019,.019,color,
                         (float)(.36*sin(a)),(float)(.36*sin(b)));
                }
            }
        }
        for(int j=0;j<10;j++){
            double u=(t*1.6+j*.184)%1,l=x+.45*sin(j*8),n=z+.45*cos(j*13);
            line(l,y+2.7-u*1.4,n,l,y+.84,n,.047,.026,0xa1e6ff,.06F,.53F);
            glow(l,y+.93+.17*sin(PI*u),n,.16,0xebffff,(float)(.74*sin(PI*u)));
        }
        ring(x,y+.94,z,.25+(t%1)*.75,.03,0xd1f8ff,(float)(1-t%1));
    }
    static void scene(MinecraftClient mc,Vec3d cam,double t){
        for(Puff p:puffs){
            double u=clamp((t*20-p.born)/21.,0.,1.);
            int c=switch(p.season){case 1->0xffb4dd;case 2->0xe4db8b;case 3->0xff9231;default->0xdeefff;};
            var q=p.p.subtract(cam);
            if(p.season==1&&p.landing){
                for(int j=0;j<7;j++){
                    double a=j*TAU/7,r=.56*sqrt(u);
                    for(int k=0;k<5;k++){
                        double b=TAU*k/5;
                        glow(q.x+r*cos(a)+.065*cos(b),q.y+.06,q.z+r*sin(a)+.065*sin(b),.065,0xff93cc,(float)sin(PI*u));
                    }
                }
            }
            if(p.season==3&&p.landing){
                for(int j=0;j<24;j++){
                    double a=j*2.4+u*7,r=.7+u*.64+.14*sin(j),x=q.x+r*cos(a),z=q.z+r*sin(a),y=q.y+.08+u*(1.3+.68*cos(j));
                    int hue=j%2==0?0xe06721:0xffbf36;
                    float f=(float)sin(PI*u);
                    quad(x-.08,y,z,hue,f,x,y+.05,z+.05,hue,f,x+.09,y+.06*sin(a),z,hue,f,x,y-.04,z-.05,hue,f);
                }
            }
            for(int i=0;i<(p.landing?26:10);i++){
                double a=i*2.4,r=(p.landing?1.2:.54)*sqrt(u)*(.73+.25*sin(i));
                double h=.07+(p.landing?.58:.24)*sin(PI*u)*(.71+.26*cos(i));
                glow(q.x+r*cos(a)+u*Rain.windX,q.y+h,q.z+r*sin(a)+u*Rain.windZ,.055+.029*cos(i),c,(float)(.87*(1-u)));
            }
        }
        if(!mc.world.getDimension().hasSkyLight())return;
        if(Config.get("solardisk")&&mc.world.isDay()){
            double phase=floorMod(mc.world.getTimeOfDay(),24000L)/24000.*TAU;
            double x=cos(phase)*56,y=sin(phase)*56,z=0;
            for(int i=0;i<72;i++){
                double a=TAU*i/72,r=4.6+.13*sin(a*9+t*3),u=x+sin(phase)*r*cos(a),v=y-cos(phase)*r*cos(a);
                glow(u,v,r*sin(a),1.1,0xffbb56,.62F);
                double k=1.1+.29*pow(sin(8*a+t),4);
                line(u,v,r*sin(a),x+(u-x)*k,y+(v-y)*k,r*sin(a)*k,.19,.03,0xff9546,.83F,0);
            }
            double shift=sin((((mc.world.getTime()+mc.getRenderTickCounter().getTickProgress(false))*.05)%4096)*.046)*4;
            for(int j=0;j<64;j++){
                double a=TAU*j/64,b=TAU*(j+1)/64;
                quad(x*.94,y*.94,shift,0x100d19,1,x*.94+sin(phase)*4.4*cos(a),y*.94-cos(phase)*4.4*cos(a),shift+4.4*sin(a),0x100d19,1,x*.94+sin(phase)*4.4*cos(b),y*.94-cos(phase)*4.4*cos(b),shift+4.4*sin(b),0x100d19,1,x*.94,y*.94,shift,0x100d19,1);
            }
        }
        if(Config.get("skycomets")&&!mc.world.isDay())for(int i=0;i<4;i++){
            double u=(t*.16+i*.263)%1;if(u>.39)continue;
            double a=floor(t*.16+i*.263)*2.4+i*1.5,b=u*2.1;
            double x=48*cos(a+b),z=48*sin(a+b),y=44-63*u;
            float f=(float)sin(PI*u/.39);
            glow(x,y,z,.78,-1,f);line(x,y,z,48*cos(a+b-.23),y+7,48*sin(a+b-.23),.22,.005,0xb9baff,f,0);
        }
    }
}
