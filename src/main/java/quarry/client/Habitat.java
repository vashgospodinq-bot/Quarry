package quarry.client;

import java.util.*;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** Client-only: observe actions, animate confirmed local transitions, never edit blocks. */
final class Habitat {
    private static final String[] EVENTS={"breakphysics","placefx","chestfx","waterwake","snowprints"};
    private static final int[] GRASS={0,0x98d975,0x67b43d,0xbda24f,0xb4cfd0};
    private static final int[] LEAVES={0,0x97df87,0x48954b,0xdb7437,0xb0cfdf};
    private static volatile int season;
    static int season(){return season;}
    private static boolean prints(){return season==4 && Config.setting("yearcycle","traces")==1;}
    private static volatile int blend;
    static int tint(String id){
        int[] colors=id.equals("grasstint")?GRASS:LEAVES;
        int current=season,step=blend;
        return current==0||step==0?colors[current]:Ui.lerp(colors[current],colors[current%4+1],step/8F)&0xffffff;
    }
    private record Watch(BlockPos pos,BlockState before,int kind,long until){}
    private record Pulse(int kind,double x,double y,double z,long born,int ink,double angle){}
    private static final List<Watch> watches=new ArrayList<>();
    private static final Deque<Pulse> pulses=new ArrayDeque<>();
    private static World level;
    private static long tick;
    private static boolean wet;
    private static double lastX,lastZ;
    private static int foot;
    private static float drops;

    static void init(){
        AttackBlockCallback.EVENT.register((player,world,hand,pos,side)->{
            if(player==MinecraftClient.getInstance().player && Config.get(EVENTS[0]))watch(world,pos,0);
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player,world,hand,hit)->{
            if(player==MinecraftClient.getInstance().player){
                BlockPos pos=hit.getBlockPos();
                BlockState state=world.getBlockState(pos);
                if(Config.get("stockbook")&&(state.getBlock() instanceof AbstractChestBlock<?>||state.isOf(Blocks.BARREL)))LocalDesk.touch(MinecraftClient.getInstance(),pos);
                if(Config.get(EVENTS[2]) && (state.isOf(Blocks.CHEST)||state.isOf(Blocks.TRAPPED_CHEST)||state.isOf(Blocks.ENDER_CHEST)))
                    watch(world,pos,2);
                if(Config.get(EVENTS[1]) && player.getStackInHand(hand).getItem() instanceof BlockItem){
                    watch(world,pos,1);
                    watch(world,pos.offset(hit.getSide()),1);
                }
            }
            return ActionResult.PASS;
        });
    }
    private static void watch(World world,BlockPos pos,int kind){
        if(world!=level)return;
        watches.removeIf(w->w.kind==kind && w.pos.equals(pos));
        if(watches.size()>=16)watches.remove(0);
        watches.add(new Watch(pos.toImmutable(),world.getBlockState(pos),kind,tick+(kind==0?80:12)));
    }
    private static void pulse(int kind,double x,double y,double z,int color,double angle){
        if(pulses.size()>=56)pulses.removeFirst();
        pulses.addLast(new Pulse(kind,x,y,z,tick,color,angle));
    }
    private static boolean sand(BlockState s){return s.isOf(Blocks.SAND)||s.isOf(Blocks.RED_SAND);}
    private static int material(BlockState s){
        if(sand(s))return 0xe3bd77;
        if(s.isIn(BlockTags.LOGS)||s.isIn(BlockTags.PLANKS))return 0xa67549;
        if(s.isIn(BlockTags.LEAVES)||s.isOf(Blocks.GRASS_BLOCK))return 0x81b44c;
        if(s.isOf(Blocks.DIRT))return 0x8e6144;
        if(s.isOf(Blocks.SNOW_BLOCK))return 0xd7f2ff;
        return 0x9697a2;
    }
    private static void actions(MinecraftClient mc){
        for(var it=watches.iterator();it.hasNext();){
            Watch w=it.next();BlockPos b=w.pos;
            if(tick>w.until||!Config.get(EVENTS[w.kind])||!level.isChunkLoaded(b.getX()>>4,b.getZ()>>4)){it.remove();continue;}
            BlockState now=level.getBlockState(b);
            if(w.kind==2){
                if(!(mc.currentScreen instanceof HandledScreen<?>))continue;
            }else{
                if(now.getBlock()==w.before.getBlock())continue;
                if(w.kind==0?(!now.isAir()&&now.getFluidState().isEmpty()):now.isAir()){it.remove();continue;}
            }
            pulse(w.kind,b.getX()+.5,b.getY()+.5,b.getZ()+.5,material(w.before),0);
            it.remove();
        }
        var p=mc.player;
        if(Config.get(EVENTS[0])&&mc.options.attackKey.isPressed()&&mc.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult b
                && b.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK)watch(level,b.getBlockPos(),0);
        double x=p.getX(),z=p.getZ(),dx=x-lastX,dz=z-lastZ;
        boolean water=p.isTouchingWater();
        if(water&&!p.isSubmergedInWater()&&Config.get(EVENTS[3])&&(!wet||dx*dx+dz*dz>.22)){
            BlockPos b=p.getBlockPos();
            if(!level.getBlockState(b).isOf(Blocks.WATER))b=b.down();
            if(level.getBlockState(b.up()).isOf(Blocks.WATER))b=b.up();
            if(level.getBlockState(b).isOf(Blocks.WATER)&&!level.getBlockState(b.up()).isOf(Blocks.WATER))
                pulse(3,x,b.getY()+level.getFluidState(b).getHeight(level,b)+.015,z,0xb4f5ff,0);
            lastX=x;lastZ=z;
        }else if(!water && dx*dx+dz*dz>.27){
            BlockPos b=p.getBlockPos();
            if(dx*dx+dz*dz<4&&!p.hasVehicle()&&p.isOnGround()&&((prints() && level.isSkyVisible(b))||Config.get(EVENTS[4])&&(level.getBlockState(b).isOf(Blocks.SNOW)||level.getBlockState(b.down()).isOf(Blocks.SNOW_BLOCK)||level.getBlockState(b.down()).isOf(Blocks.SNOW)))){
                double a=atan2(dz,dx),s=(foot++%2==0?1:-1)*.12;
                pulse(4,x-sin(a)*s,p.getY(),z+cos(a)*s,0x6382a6,a+copySign(.09,s));
            }
            lastX=x;lastZ=z;
        }
        wet=water;
    }

    // Probe one horizontal layer per tick. Cache only useful, loaded cells.
    private static final int FIRE=1,FALL=2,TREE=4,FLOOR=8,SEA=16,DUNE=32,ORE=64;
    private record Source(BlockPos pos,int type,long expires){}
    private static final LinkedHashMap<BlockPos,Source> sites=new LinkedHashMap<>();
    private static int enabled;
    private static void scan(MinecraftClient mc){
        int mask=0;
        if(Config.get("habitatfx"))mask|=256;
        if(Config.get("weatherscape"))mask|=512;
        if(Config.get("orelight"))mask|=ORE;
        if(Config.get("firetongues")||Config.get("smokeplume"))mask|=FIRE;
        if(Config.get("fallmist")||Config.get("falls3d"))mask|=FALL;
        if(Config.get("fireform"))mask|=FIRE;
        if(LivingYear.active()||Config.get("flowerwings")||Config.get("lakeice")||Config.get("gatefx"))mask|=128;
        if(Config.get("woodlights")||Config.get("gusts"))mask|=TREE;
        if(Config.get("groundveil"))mask|=FLOOR;
        if(Config.get("reef"))mask|=SEA;
        if(Config.get("sandgale"))mask|=DUNE;
        enabled=mask;
        if(mask==0){sites.clear();return;}
        BlockPos center=mc.player.getBlockPos();
        sites.values().removeIf(s->tick>=s.expires || (s.type&enabled)==0 || !s.pos.isWithinDistance(center,15));
        var pos=new BlockPos.Mutable();
        int y=center.getY()+(int)(tick%13)-6;
        for(int i=-9;i<=9;i++)for(int j=-9;j<=9;j++){
            int x=center.getX()+i,z=center.getZ()+j;
            if(i*i+j*j>89 || !level.isChunkLoaded(x>>4,z>>4))continue;
            pos.set(x,y,z);
            BlockState s=level.getBlockState(pos);
            if(s.isAir())continue;
            int type=0,seed=x*73471^z*91283^y*1217;
            if((mask&ORE)!=0 && ore(s)!=0)type|=ORE;
            if((mask&FIRE)!=0 && burning(s))type|=FIRE;
            if((mask&TREE)!=0 && (seed&3)==0 && s.isIn(BlockTags.LEAVES)&&level.getBlockState(pos.down()).isAir())type|=TREE;
            if(s.isOf(Blocks.WATER)){
                if((mask&FALL)!=0 && level.getBlockState(pos.up()).isOf(Blocks.WATER)
                   && !level.getFluidState(pos.up()).isStill() && (s.getFluidState().isStill()||level.getFluidState(pos.down()).isEmpty()))type|=FALL;
                if((mask&SEA)!=0&&(seed&15)==0&&s.getFluidState().isStill()&&level.getBlockState(pos.up()).isOf(Blocks.WATER)
                   &&level.getBlockState(pos.down()).isOf(Blocks.WATER))type|=SEA;
            }
            if((mask&(FLOOR|DUNE))!=0&&(seed&3)==0&&s.isSideSolidFullSquare(level,pos,Direction.UP)&&level.getBlockState(pos.up()).isAir()){
                if(sand(s)&&level.isSkyVisible(pos.up()))type|=DUNE;
                if((seed&7)==0)type|=FLOOR;
            }
            if((mask&128)!=0&&LivingYear.source(s,seed,level,pos))type|=128;
            if((mask&768)!=0)type|=DetailPass.classify(s,seed,mask);
            type&=mask;
            if(type!=0){
                BlockPos b=pos.toImmutable();
                sites.put(b,new Source(b,type,tick+15));
                if(sites.size()>240)sites.remove(sites.keySet().iterator().next());
            }else sites.remove(pos);
        }
    }
    private static int ore(BlockState s){
        if(s.isIn(BlockTags.DIAMOND_ORES))return 0x53edff;
        if(s.isIn(BlockTags.EMERALD_ORES))return 0x39ff91;
        if(s.isIn(BlockTags.GOLD_ORES))return 0xffcd58;
        if(s.isIn(BlockTags.REDSTONE_ORES))return 0xff3d51;
        if(s.isIn(BlockTags.LAPIS_ORES))return 0x528bff;
        return 0;
    }
    private static boolean burning(BlockState s){
        return s.isOf(Blocks.FIRE)||s.isOf(Blocks.SOUL_FIRE)||
            ((s.isOf(Blocks.CAMPFIRE)||s.isOf(Blocks.SOUL_CAMPFIRE))&&s.get(CampfireBlock.LIT));
    }
    static void tick(MinecraftClient mc){
        Tempest.tick(mc);Living22.tick(mc);NovaPhysics.tick(mc);
        if(!mc.isPaused()){LivingProps.tick(mc); FrostWorld.tick(mc); Dandelions.tick(mc);}
        if(!mc.isPaused())GateMemory.tick(mc);
        if(level!=mc.world || mc.player==null){
            watches.clear();pulses.clear();sites.clear();level=mc.world;
            tick=0;foot=0;drops=0;wet=false;season=0;
            if(mc.player==null||level==null)return;
            lastX=mc.player.getX();lastZ=mc.player.getZ();
        }
        if(level==null||mc.isPaused())return;
        tick++;
        int next=0;
        if(Config.get("yearcycle")&&level.getDimension().hasSkyLight()){
            next=Config.setting("yearcycle","season");
            if(next==0)next=1+floorMod(level.getTimeOfDay()/(24000L*max(1,Config.setting("yearcycle","days"))),4);
        }
        int step=0;
        if(next>0&&Config.setting("yearcycle","season")==0){
            long span=24000L*max(1,Config.setting("yearcycle","days"));
            step=(int)clamp(32*floorMod(level.getTimeOfDay(),span)/span-24,0,7);
        }
        if(season!=next||blend!=step){season=next;blend=step;mc.worldRenderer.reload();}
        pulses.removeIf(p->tick-p.born>(p.kind==4?360:35)||(!Config.get(EVENTS[p.kind]) && !(p.kind==4 && prints())));
        LivingYear.step(mc);actions(mc);scan(mc);
        boolean exposed=Config.get("lensrain")&&!mc.player.isSubmergedInWater()&&
            (season!=4||Config.setting("yearcycle","replace")==0)&&(Config.get("rain")||level.isRaining())&&level.isSkyVisible(mc.player.getBlockPos().up());
        drops=clamp(drops+(exposed?.08F:-.034F),0F,1F);
    }

    // Connected height samples in block space. Tracks compress the mesh locally.
    private static final int GRID=49;
    private static final float[] depths=new float[GRID*GRID];
    private static final float[] coverage=new float[GRID*GRID];
    private static final int[] shades=new int[GRID*GRID];
    private static boolean snowMesh;
    private static int meshX,meshZ;
    private static final double BASE=.0019;
    private static final int[] tops=new int[144];
    private static int roof(int x,int z){
        return !snowMesh||x<0||z<0||x>=12||z>=12?Integer.MIN_VALUE:tops[12*x+z];
    }
    private static final class Sole implements SnowPatch.Face {
        final SnowPatch polygon=new SnowPatch();
        final double[] heights=new double[12];
        final double[] bases=new double[4];
        final int[] planes=new int[4];
        int bx,bz,index,color;
        double x,y,z;
        float alpha;
        // Cache support once per footprint, including when straddling a ledge.
        void support(Pulse step){
            bx=(int)floor(step.x-.25);bz=(int)floor(step.z-.25);
            int h=(int)floor(step.y+.0001);
            var pos=new BlockPos.Mutable();
            for(int j=0;j<4;j++){
                int wx=bx+j/2,wz=bz+j%2;
                bases[j]=Double.NaN;planes[j]=-1;
                if(!level.isChunkLoaded(wx>>4,wz>>4))continue;
                pos.set(wx,h,wz);
                BlockState state=level.getBlockState(pos);
                if(state.isOf(Blocks.SNOW)){
                    double top=h+state.get(SnowBlock.LAYERS)*.125;
                    if(abs(top-.125-step.y)<.001)bases[j]=top;
                    continue;
                }
                if(abs(h-step.y)>.001)continue;
                pos.set(wx,h-1,wz);
                if(!level.getBlockState(pos).isSideSolidFullSquare(level,pos,Direction.UP))continue;
                bases[j]=h;
                if(roof(wx-meshX,wz-meshZ)==h){
                    bases[j]+=BASE;
                    planes[j]=(wx-meshX)*4*GRID+(wz-meshZ)*4;
                }
            }
        }
        @Override public void draw(double[] u,double[] v,int n){
            for(int k=0;k<n;k++)heights[k]=y+(index<0?0:SnowPatch.lift(u[k],v[k],
                depths[index],depths[index+GRID],depths[index+GRID+1],depths[index+1]));
            for(int k=1;k<n-1;k++){
                double a=x+u[0]*.25,b=z+v[0]*.25;
                quad(a,heights[0],b,color,alpha,x+u[k]*.25,heights[k],z+v[k]*.25,color,alpha,
                    x+u[k+1]*.25,heights[k+1],z+v[k+1]*.25,color,alpha,a,heights[0],b,color,alpha);
            }
        }
    }
    private static final Sole sole=new Sole();
    private static void tread(Pulse p,Vec3d cam,double from,double to,double w,double end,int color,float alpha,boolean raised){
        double c=cos(p.angle),s=sin(p.angle);
        double ax=p.x+c*from,az=p.z+s*from,bx=p.x+c*to,bz=p.z+s*to;
        double[] u=sole.polygon.x,v=sole.polygon.z;
        u[0]=(ax-s*w)*4;v[0]=(az+c*w)*4;
        u[1]=(bx-s*end)*4;v[1]=(bz+c*end)*4;
        u[2]=(bx+s*end)*4;v[2]=(bz-c*end)*4;
        u[3]=(ax+s*w)*4;v[3]=(az-c*w)*4;
        sole.color=Ui.lerp(0x172944,color,Rain.snowLight);sole.alpha=alpha;
        int x0=(int)floor(min(min(u[0],u[1]),min(u[2],u[3]))),x1=(int)floor(max(max(u[0],u[1]),max(u[2],u[3])));
        int z0=(int)floor(min(min(v[0],v[1]),min(v[2],v[3]))),z1=(int)floor(max(max(v[0],v[1]),max(v[2],v[3])));
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){
            int j=((x>>2)-sole.bx)*2+((z>>2)-sole.bz);
            if(j<0||j>=4||Double.isNaN(sole.bases[j]))continue;
            sole.index=sole.planes[j]<0?-1:sole.planes[j]+(x&3)*GRID+(z&3);
            sole.x=x*.25-cam.x;sole.z=z*.25-cam.z;
            sole.y=sole.bases[j]-cam.y+(raised?.0026:.0013);
            sole.polygon.cut(x,z,sole);
        }
    }
    private static void rim(boolean textured,int i,int j,double x,double y,double z,double dx,double dz){
        if(coverage[i]+coverage[j]<.001)return;
        if(textured){
            Rain.iceWall(x,y,z,dx!=0,depths,coverage,i,j);
            return;
        }
        double base=y-BASE-.0005;
        int a=Ui.lerp(shades[i],0x8194bc,.36F),b=Ui.lerp(shades[j],0x8194bc,.36F);
        quad(x,base,z,a,coverage[i],x,y+depths[i],z,shades[i],coverage[i],
            x+dx,y+depths[j],z+dz,shades[j],coverage[j],x+dx,base,z+dz,b,coverage[j]);
    }
    private static void boot(Pulse p,Vec3d cam,double age){
        float f=(float)min(1,(1-age)*1.9);
        if(f<=0||cam.squaredDistanceTo(p.x,p.y,p.z)>400)return;
        sole.support(p);
        tread(p,cam,-.191,-.081,.059,.082,0x809abd,.85F*f,false);
        tread(p,cam,-.081,.011,.082,.068,0x93aaca,.73F*f,false);
        tread(p,cam,.011,.142,.088,.092,0x819abd,.89F*f,false);
        tread(p,cam,.142,.197,.092,.055,0x849ebb,.88F*f,false);
        if(cam.squaredDistanceTo(p.x,p.y,p.z)>56)return;
        tread(p,cam,-.204,-.19,.047,.067,0xbcd0e3,.55F*f,true);
        tread(p,cam,.196,.207,.057,.038,0xc2d7ed,.51F*f,true);
        for(int i=0;i<7;i++){
            double start=-.175+i*.051;
            if(i==2)continue;
            double width=i<2?.055:i==6?.06:.073;
            tread(p,cam,start,start+.017,width,width*.85,0x4b6591,.67F*f*f,true);
            tread(p,cam,start+.017,start+.024,width*.85,width*.79,0xdceaff,.48F*f,true);
        }
    }
    static double powderLift(Vec3d pos){
        if(!snowMesh)return 0;
        double x=(pos.x-meshX)*4,z=(pos.z-meshZ)*4;
        int a=(int)floor(x),b=(int)floor(z);
        int h=roof(a>>2,b>>2);
        if(h==Integer.MIN_VALUE||abs(pos.y-h)>.2)return 0;
        int i=a*GRID+b;
        return max(0,h+.009+BASE+SnowPatch.lift(x-a,z-b,depths[i],depths[i+GRID],depths[i+GRID+1],depths[i+1])-pos.y);
    }
    private static void drifts(Vec3d eye){
        double depth=Rain.snow()*Config.setting("yearcycle","drifts")*.01;
        int ox=(int)round(eye.x)-6,oz=(int)round(eye.z)-6;
        meshX=ox;meshZ=oz;
        var pos=new BlockPos.Mutable();
        boolean textured=Rain.beginPowder();
        Arrays.fill(tops,Integer.MIN_VALUE);
        for(int x=0;x<12;x++)for(int z=0;z<12;z++){
            if(!level.isChunkLoaded((ox+x)>>4,(oz+z)>>4))continue;
            int h=Rain.roofY(level,ox+x,oz+z,pos);
            if(abs(h-eye.y)>7||hypot(ox+x+.5-eye.x,oz+z+.5-eye.z)>6.7)continue;
            pos.set(ox+x,h-1,oz+z);
            if(!level.getBlockState(pos).isSideSolidFullSquare(level,pos,Direction.UP))continue;
            tops[x*12+z]=h;
        }
        for(int x=0;x<GRID;x++)for(int z=0;z<GRID;z++){
            double a=ox+x*.25,b=oz+z*.25;
            double ridge=sin(.71*a+.26*b+1.35*cos(.68*b));
            double wave=.52+.14*ridge+.09*cos(b*1.32-a*.44)+.045*sin(a*4.2+b*2);
            int blockX=x/4,blockZ=z/4,here=roof(blockX,blockZ);
            if(here!=Integer.MIN_VALUE){
                double bank=0,lee=0;
                for(int k=-1;k<=1;k++)for(int l=-1;l<=1;l++)
                    if(roof(blockX+k,blockZ+l)>here){
                        double dx=x*.25-blockX-.5-k,dz=z*.25-blockZ-.5-l;
                        if(Tempest.gain(5)>0)lee=max(lee,Tempest.drift(Rain.windX,Rain.windZ,-dx,-dz));
                        bank=max(bank,exp(-1.55*(dx*dx+dz*dz)));
                    }
                wave+=.39*bank+.78*lee*Tempest.gain(5);
            }
            int i=x*GRID+z;
            double edge=clamp((5.5-hypot(a-eye.x,b-eye.z))*.5,0.,1.);
            coverage[i]=(float)(edge*edge*(3-2*edge)*min(1.,Rain.snow()*2));
            depths[i]=(float)(depth*wave*coverage[i]);
            shades[i]=Ui.lerp(0xa4bde1,0xf4fcff,(float)wave);
        }
        var viewer=net.minecraft.client.MinecraftClient.getInstance().player;
        if(viewer!=null)for(var body:level.getEntitiesByClass(net.minecraft.entity.LivingEntity.class,
                viewer.getBoundingBox().expand(7),e->e!=viewer&&e.isOnGround()&&!e.isSpectator()&&!e.isInvisibleTo(viewer))){
            double r=clamp(body.getWidth()*.63,.28,1.05);
            int cx=(int)round((body.getX()-ox)*4),cz=(int)round((body.getZ()-oz)*4),span=(int)ceil(4*r);
            for(int a=max(0,cx-span);a<=min(GRID-1,cx+span);a++)for(int b=max(0,cz-span);b<=min(GRID-1,cz+span);b++){
                if(abs(roof(a/4,b/4)-body.getY())>.22)continue;
                double dx=(ox+a*.25-body.getX())/r,dz=(oz+b*.25-body.getZ())/r;
                float k=(float)max(0,1-dx*dx-dz*dz);
                int i=a*GRID+b;
                depths[i]*=1-.68f*k*k;
                shades[i]=Ui.lerp(shades[i],0x849ab9,.46f*k);
            }
        }
        if(prints())for(Pulse p:pulses)if(p.kind==4&&abs(p.y-eye.y)<5){
            if(roof((int)floor(p.x)-ox,(int)floor(p.z)-oz)!=p.y)continue;
            int x=(int)round((p.x-ox)*4),z=(int)round((p.z-oz)*4);
            float pressure=clamp((360-tick+p.born)/215F,0F,1F);
            double c=cos(p.angle),s=sin(p.angle);
            for(int a=max(0,x-2);a<=min(48,x+2);a++)for(int b=max(0,z-2);b<=min(48,z+2);b++){
                int i=a*GRID+b;
                double dx=ox+.25*a-p.x,dz=oz+.25*b-p.z;
                double f=(c*dx+s*dz)/.333,l=(s*dx-c*dz)/.226;
                double edgeDist=f*f+l*l;
                if(edgeDist>1.&&edgeDist<2.35){
                    float lip=(float)sin(PI*(edgeDist-1.)/1.35);
                    depths[i]+=Math.min(.016f*coverage[i],depths[i]*.16f)*pressure*lip;
                }
                float k=pressure*(float)max(0,1-f*f-l*l);
                depths[i]*=1-.95F*k*(2-k);
                shades[i]=Ui.lerp(shades[i],0x7489af,.57F*k);
            }
        }
        for(int x=0;x<12;x++)for(int z=0;z<12;z++){
            int h=roof(x,z);
            if(h==Integer.MIN_VALUE)continue;
            double y=h-eye.y+BASE;
            double left=ox+x-eye.x,near=oz+z-eye.z;
            for(int k=0;k<4;k++){
                int a=x*4*GRID+z*4+k,b=(x*4+k)*GRID+z*4;
                if(left>0&&roof(x-1,z)<h)rim(textured,a,a+1,left,y,near+k*.25,0,.25);
                if(left+1<0&&roof(x+1,z)<h)rim(textured,a+4*GRID,a+4*GRID+1,left+1,y,near+k*.25,0,.25);
                if(near>0&&roof(x,z-1)<h)rim(textured,b,b+GRID,left+k*.25,y,near,.25,0);
                if(near+1<0&&roof(x,z+1)<h)rim(textured,b+4,b+4+GRID,left+k*.25,y,near+1,.25,0);
            }
            if(LivingYear.active()&&((ox+x)*31+(oz+z)*17)%5==0){
                double t=tick*.05,seed=(ox+x)*4.73+(oz+z)*3.21;
                double wind=hypot(Rain.windX,Rain.windZ);
                double breeze=wind*max(0,sin(t*1.52+seed*.17));
                double px=ox+x+.5-eye.x,pz=oz+z+.5-eye.z;
                double top=y+depths[(x*4+2)*GRID+z*4+2];
                float edge=coverage[(x*4+2)*GRID+z*4+2];
                if(breeze>.025)for(int j=0;j<5;j++){
                    double u=cycle(t*(.61+wind)+seed+j*.19);
                    double dx=px+.22*sin(seed+j)+(u-.5)*Rain.windX*3;
                    double dz=pz+.22*cos(seed+j)+(u-.5)*Rain.windZ*3;
                    double dy=top+.038+(.06+.28*breeze)*sin(PI*u);
                    line(dx,dy,dz,dx-Rain.windX*.59,dy-.016,dz-Rain.windZ*.59,.013,.004,0xe8f6ff,edge*(float)(sin(PI*u)*breeze),0);
                }
            }
            for(int u=0;u<4;u++)for(int v=0;v<4;v++){
                int i=(x*4+u)*GRID+z*4+v,j=i+GRID;
                double a=ox+x+u*.25-eye.x,b=oz+z+v*.25-eye.z;
                if(textured)Rain.powderCell(a,y,b,depths,coverage,i,j);
                else Gfx.snowFace(a,y+depths[i],b,shades[i],coverage[i],a+.25,y+depths[j],b,shades[j],coverage[j],
                     a+.25,y+depths[j+1],b+.25,shades[j+1],coverage[j+1],a,y+depths[i+1],b+.25,shades[i+1],coverage[i+1]);
            }
        }
        if(textured)Rain.flushPowder();
    }
    private static void event(Pulse p,Vec3d cam,double time){
        double x=p.x-cam.x,y=p.y-cam.y,z=p.z-cam.z,u=(time-p.born)/(p.kind==4?360.:p.kind==3?26.:20.);
        if(u<0||u>=1)return;
        float fade=(float)(1-u);
        switch(p.kind){
            case 0 -> {
                for(int i=0;i<Config.budget(16);i++){
                    double a=i*2.4,r=(.11+u*(.28+rnd(i,9)*.49)),xx=x+r*cos(a),zz=z+r*sin(a);
                    double b=u<.58?u/.58:(u-.58)/.42;
                    double yy=y-.46+(u<.58?.46*(1-b):0)+4*b*(1-b)*(u<.58?.24+.44*rnd(i,5):.14);
                    double w=.045+.055*rnd(i,4),q=a+u*11,dx=w*cos(q),dy=w*sin(q);
                    int c=Ui.lerp(p.ink,0x35271e,(float)rnd(i,7)*.52F);
                    double tip=zz+w*(1.2+.6*cos(q));
                    quad(xx-dx,yy-dy,zz,c,fade,xx-dy,yy+dx,zz,p.ink,fade,xx,yy,tip,c,fade,xx-dx,yy-dy,zz,c,fade);
                    quad(xx-dy,yy+dx,zz,p.ink,fade,xx+dx,yy+dy,zz,c,fade,xx,yy,tip,c,fade,xx-dy,yy+dx,zz,p.ink,fade);
                    quad(xx-dx,yy-dy,zz,c,fade,xx-dy,yy+dx,zz,p.ink,fade,xx+dx,yy+dy,zz,c,fade,xx+dy,yy-dx,zz+.08,p.ink,fade);
                }
            }
            case 1 -> {
                double r=.505+.068*sin(PI*u),h=y-.501+u;
                int c=Config.accent();
                for(int s=-1;s<=1;s+=2){
                    line(x-r,h,z+r*s,x+r,h,z+r*s,.035,.035,c,fade,fade);
                    line(x+r*s,h,z-r,x+r*s,h,z+r,.035,.035,c,fade,fade);
                    for(int j=-1;j<=1;j+=2)glow(x+r*s,h,z+r*j,.088,0xffffff,fade);
                }
            }
            case 2 -> {
                for(int i=0;i<Config.budget(18);i++){
                    double a=i*2.4+u*1.4,b=.28+u*.43,xx=x+cos(a)*b,zz=z+sin(a)*b,yy=y+.31+u*(.56+rnd(i,9));
                    glow(xx,yy,zz,.12,0xffbe31,fade);
                    line(xx,yy-.067,zz,xx,yy+.067,zz,.012,.012,0xfff8c6,fade,fade);
                    line(xx-.045,yy,zz,xx+.045,yy,zz,.01,.01,0xffffff,fade,fade);
                }
            }
            case 3 -> {
                for(int j=0;j<2;j++){
                    double v=u-j*.21;
                    if(v>0)ring(x,y,z,(.09+sqrt(v))*Config.setting("waterwake","radius")*.01,.023*fade,p.ink,fade*.78F);
                }
            }
            case 4 -> {
                boot(p,cam,u);
                if(u<.032)for(int i=0;i<5;i++){
                    double v=u/.032;
                    glow(x+sin(i)*v*.23+Rain.windX*v,y+.13+v*(1-v)*.57,z+cos(i)*v*.23+Rain.windZ*v,.042,0xeaffff,(float)(1-v));
                }
            }
        }
    }
    private static double cycle(double a){return a-floor(a);}
    private static void plume(double x,double y,double z,double time,double wind,boolean blue,boolean flame,boolean smoke){
        int hot=blue?0x38caff:0xff5414,light=blue?0xc2feff:0xffd56c;
        for(int i=0;i<6;i++){
            double a=i*2.4,px=x+.23*cos(a),pz=z+.23*sin(a),v=cycle(time*.67+i*.167);
            if(flame){
                double h=.57+.29*sin(time*6+i)+.13*cos(time*9-i);
                double tip=px+wind*.21+.09*sin(time*5+i);
                line(px,y,pz,tip,y+h,pz,.24,.007,hot,.86F,.16F);
                line(px,y,pz,tip,y+h*.75,pz,.105,.009,light,1,.39F);
                glow(px+wind*v*v,y+v*1.9,pz,.052,light,(float)(1-v));
            }
            if(smoke){
                double p=cycle(time*.31+i/6.);
                glow(px+wind*p*p*1.6+.17*sin(a+time),y+.52+p*2.7,pz+.19*cos(time+a),.35+.73*p,0x888591,(float)(.42*sin(p*PI)));
            }
        }
    }
    private static void school(Vec3d eye,double x,double y,double z,double t,int seed){
        for(int i=0;i<3;i++){
            double a=t*.84+i*.41+seed,u=x+.92*cos(a),v=y+.19*sin(2*a)+i*.18,w=z+.72*sin(a);
            if(!level.isChunkLoaded((int)floor(u)>>4,(int)floor(w)>>4)||!level.getBlockState(BlockPos.ofFloored(u,v,w)).isOf(Blocks.WATER))continue;
            double dx=-sin(a)*.19,dz=cos(a)*.19;
            u-=eye.x;v-=eye.y;w-=eye.z;
            int c=i==0?0xff9f52:0x58e1d7;
            line(u-dx,v,w-dz,u,v,w,.024,.115,c,.94F,1);
            line(u,v,w,u+dx,v,w+dz,.115,.016,c,1,.92F);
            double sw=.68*sin(t*10+i);
            line(u-dx,v,w-dz,u-1.5*dx+dz*sw,v,w-1.5*dz-dx*sw,.015,.089,c,.84F,.82F);
            glow(u+.72*dx,v+.03,w+.72*dz,.037,0x17273f,1);
        }
    }
    static void draw(MinecraftClient mc,Vec3d cam,float partial){
        if(mc.world!=level||level==null)return;
        double time=tick+partial,t=time*.05;
        Living22.draw(mc,cam,partial);NovaPhysics.draw(mc,cam,partial);
        FrostWorld.draw(mc,cam,t,season==4 && Rain.snow()>.01f && Config.setting("yearcycle","cover")==1);
        snowMesh=season==4&&Rain.snow()>.01F&&Config.setting("yearcycle","cover")==1&&Config.setting("yearcycle","drifts")>0;
        if(snowMesh)drifts(cam);
        Dandelions.render(cam,partial);
        for(Pulse p:pulses)event(p,cam,time);
        LivingYear.scene(mc,cam,t);DetailPass.dimension(mc,cam,t);Echoes.world(mc,cam,t);PulseGear.render(mc,cam,t);
        if(enabled==0)return;
        boolean gust=Config.get("gusts"),night=!mc.world.isDay(),flame=Config.get("firetongues")||Config.get("fireform"),smoke=Config.get("smokeplume");
        double wind=gust?Config.setting("gusts","force")*.01*(.68+.53*sin(t*.79)+.3*sin(t*1.7)):0;
        int budget=Config.budget(110),schools=0;
        for(Source s:sites.values()){
            BlockPos b=s.pos;
            if(!level.isChunkLoaded(b.getX()>>4,b.getZ()>>4))continue;
            double x=b.getX()+.5-cam.x,y=b.getY()-cam.y,z=b.getZ()+.5-cam.z;
            int seed=b.hashCode()&65535,mask=s.type&enabled;
            if(Config.get("fpsbudget")&&x*x+y*y+z*z>pow(Config.setting("fpsbudget","range"),2))continue;
            if((mask&768)!=0)DetailPass.draw(mc,b,x,y,z,t,seed,mask);
            if((mask&ORE)!=0){
                int color=ore(level.getBlockState(b));
                if(color!=0)for(Direction side:Direction.values()){
                    int dx=side.getOffsetX(),dy=side.getOffsetY(),dz=side.getOffsetZ();
                    if(x*dx+y*dy+z*dz>=-.5||!level.getBlockState(b.offset(side)).isAir())continue;
                    glow(x+.516*dx,y+.516*dy,z+.516*dz,.43,color,(float)(.21+.08*sin(seed+t*2)));
                }
            }
            if((mask&128)!=0)LivingYear.sourceDraw(level,b,x,y,z,t,seed);
            if((mask&FALL)!=0&&Config.get("falls3d"))LivingYear.cascade(x,y,z,t,level.isDay()&&level.isSkyVisible(b.up())&&!level.isRaining());
            if((mask&FIRE)!=0){
                if(Config.get("fireform"))LivingYear.flame(x,y,z,t,seed);
                BlockState block=level.getBlockState(b);
                if(burning(block))plume(x,y+(block.getBlock() instanceof CampfireBlock?.43:.03),z,t+seed,wind,block.isOf(Blocks.SOUL_FIRE)||block.isOf(Blocks.SOUL_CAMPFIRE),flame,smoke);
            }
            if((mask&FALL)!=0)for(int j=0;j<5;j++){
                double u=cycle(t*.61+seed*.31+j*.2),a=j*2.4+seed;
                glow(x+cos(a)*u,y+.73+u*.69,z+sin(a)*u,.36+u*.42,0xddfaff,(float)(.45*sin(PI*u)));
            }
            if((mask&TREE)!=0){
                if(night&&Config.get("woodlights")){
                    double u=x+sin(t*.73+seed),v=y-1.1+.68*sin(t+seed),w=z+cos(t*.56+seed);
                    float a=(float)(.54+.44*sin(t*2+seed));
                    for(int k=1;k<=4;k++){
                        double q=t-.065*k;
                        glow(x+sin(q*.73+seed),y-1.1+.68*sin(q+seed),z+cos(q*.56+seed),.054,0xeaff64,a*(5-k)*.12F);
                    }
                    glow(u,v,w,.29,0xd1ff4c,a*.48F);glow(u,v,w,.061,0xfffcc3,a);
                }
                if(gust){
                    double f=cycle(t*.29+seed*.13),u=x+Rain.windX*wind*f*6,v=y-2.7*f,w=z+Rain.windZ*wind*f*6+.28*sin(f*7+seed);
                    float a=(float)sin(f*PI);
                    line(u,v,w,u+.13*cos(t*4+seed),v+.08,w+.1,.06,.01,season==3?0xffab42:0xa9dc68,a,a);
                }
            }
            if((mask&FLOOR)!=0){
                float a=Config.setting("groundveil","density")*.0027F;
                double u=x+.59*sin(t*.49+seed),v=y+1.14+.09*sin(t*.81+seed);
                line(u-1.6,v,z,u+1.6,v+.08,z,.36,.61,0xc1d4e6,a,a*.23F);
                glow(u,v,z,.86,0xdbe9fb,a*.56F);
            }
            if((mask&DUNE)!=0)for(int j=0;j<4;j++){
                double f=cycle(t*.83+seed*.27+j*.25),u=x+(f-.5)*6,v=y+1.14+rnd(seed,j)*1.52;
                float a=(float)sin(f*PI);
                glow(u,v,z,.89,0xdb9c48,a*.18F);
                line(u,v,z,u+.36,v+.045,z,.021,.006,0xffd790,a*.65F,0);
            }
            if((mask&SEA)!=0 && schools++<8)school(cam,x+cam.x,y+.31+cam.y,z+cam.z,t,seed);
            if(--budget<=0)break;
        }
    }
    static void lens(DrawContext g,MinecraftClient mc,int w,int h){
        LivingYear.frost(g,w,h);
        if(season==4 && Config.setting("yearcycle","lens")==1 && mc.world!=null && mc.player!=null && mc.world.isSkyVisible(mc.player.getBlockPos().up())){
            int size=Math.max(8,h/12);
            g.fillGradient(0,0,w,size,0x4db4eaff,0x00d4faff);
            g.fillGradient(0,h-size,w,h,0x00d4faff,0x55b4eaff);
        }
        if(drops<=0||!Config.get("lensrain")||mc.world!=level)return;
        double t=(tick+mc.getRenderTickCounter().getTickProgress(false))*.05;
        for(int i=0;i<Config.setting("lensrain","amount");i++){
            double f=cycle(t*(.079+.13*rnd(i,7))+rnd(i,2));
            int x=(int)(rnd(i,5)*w+3*sin(i+t)+(Config.get("rain")?Rain.windX*58*(f-.5):0)),y=(int)((.12*f+.88*f*f)*(h+24))-12;
            int d=3+(int)(rnd(i,3)*6),a=(int)(drops*104*sin(f*PI));
            if(abs(x-w/2)<24 && abs(y-h/2)<24)continue;
            if(d>5)g.fillGradient(x+d/2-1,y-d*3,x+d/2+1,y,0x00d4faff,(a/2<<24)|0xd4faff);
            Ui.rrect(g,x,y-d,d,d*2,d/2,(a/4<<24)|0xcdeaff);
            Ui.ring(g,x,y,d,d,d/2,(a<<24)|0xd5efff);
            g.fill(x+1,y+1,x+3,y+2,(a*2<<24)|0xffffff);
        }
    }
}
