package quarry.client;

import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

final class DetailPass {
    private static final java.util.Map<Long,WindowRain> panes=new java.util.LinkedHashMap<>(80,.75F,true);
    private static Object scene;
    private static boolean ice(BlockState s){return s.isOf(Blocks.ICE)||s.isOf(Blocks.BLUE_ICE)||s.isOf(Blocks.PACKED_ICE);}
    private static boolean light(BlockState s){
        return s.getLuminance()>0&&(s.getBlock() instanceof TorchBlock||s.getBlock() instanceof LanternBlock||s.getBlock() instanceof CampfireBlock);
    }
    static int classify(BlockState s,int seed,int flags){
        var block=s.getBlock();
        int result=0;
        if((flags&256)!=0&&(light(s)||IrisWind.chain(s)||block instanceof StainedGlassBlock||s.isOf(Blocks.COBWEB)||block instanceof AbstractBannerBlock
            ||s.isOf(Blocks.LECTERN)||s.isOf(Blocks.ENCHANTING_TABLE)||s.isOf(Blocks.BEACON)||block instanceof AbstractChestBlock<?>))result=256;
        if((flags&512)!=0&&(block instanceof StainedGlassBlock||s.isOf(Blocks.GLASS)||ice(s)||s.isOf(Blocks.SHORT_GRASS)
            ||s.isIn(BlockTags.FLOWERS)||s.isIn(BlockTags.LEAVES)&&(seed&3)==0||s.isOf(Blocks.SNOW_BLOCK)))result|=512;
        return result;
    }
    private static void pane(World w,BlockPos b,double x,double y,double z,double t,int seed,int color,boolean drops){
        for(Direction side:Direction.Type.HORIZONTAL){
            int dx=side.getOffsetX(),dz=side.getOffsetZ();
            if(x*dx+z*dz>=-.5||!w.getBlockState(b.offset(side)).isAir())continue;
            double u=x+dx*.504,v=z+dz*.504;
            if(color!=0&&w.isDay()&&w.isSkyVisible(b.up())){
                for(int k=0;k<3;k++){
                    double d=k*.23;
                    quad(u-dz*.42,y+.94,v+dx*.42,color,.038F,u+dz*.42,y+.94,v-dx*.42,color,.038F,
                         u+dx*(1.1+d)+dz*.54,y-.5,v+dz*(1.1+d)-dx*.54,color,.004F,
                         u+dx*(1.1+d)-dz*.54,y-.5,v+dz*(1.1+d)+dx*.54,color,.004F);
                }
                double sun=TAU*floorMod(w.getTimeOfDay(),24000)/24000.;
                double drop=cos(sun)/max(.16,sin(sun));
                // Clip the projection on each receiver, stop at solid obstacles.
                if(dx!=0&&drop*dx>0&&abs(drop)>.18){
                    for(int step=1;step<=5;step++){
                        var receiver=b.offset(side,step);
                        if(!w.getBlockState(receiver).isAir())break;
                        if(!w.getBlockState(receiver.down()).isSideSolidFullSquare(w,receiver.down(),Direction.UP))continue;
                        double start=max(step-1,abs(drop)*.04),end=min(step,abs(drop)*.98);
                        if(end<=start)continue;
                        flat(u+start*dx,v,u+end*dx,v,y+.005,.48,color,(float)(.46/(1+.12*step)));
                    }
                }
            }
            if(drops&&w.isSkyVisible(b.offset(side).up())){
                if(scene!=w){scene=w;panes.clear();}
                long id=b.asLong()*31+side.ordinal(),tick=w.getTime();
                WindowRain pane=panes.computeIfAbsent(id,k->new WindowRain(seed+side.ordinal()));
                if(panes.size()>80)panes.remove(panes.keySet().iterator().next());
                for(int n=0;n<min(4,tick-pane.stamp);n++)pane.advance(Rain.windX*dz-Rain.windZ*dx);
                pane.stamp=tick;
                for(int k=0;k<12;k++){
                    double q=pane.x[k]-.5,f=pane.y[k];
                    if(f<.01||f>.99)continue;
                    double px=u+dz*q,pz=v-dx*q,h=y+f,r=.016*sqrt(pane.mass[k]);
                    float fade=(float)min(1,min(1-f,f)*9);
                    line(px,h,pz,px,h+min(1-f,.04+pane.v[k]*.12),pz,r*.7,.002,0xb2dcff,.72F*fade,.04F);
                    glow(px,h,pz,r*1.5,0xf4fdff,fade);
                }
            }
        }
    }
    static void draw(MinecraftClient mc,BlockPos b,double x,double y,double z,double t,int seed,int mask){
        var w=mc.world;var state=w.getBlockState(b);var block=state.getBlock();
        boolean details=(mask&256)!=0,weather=(mask&512)!=0;
        boolean rain=w.isRaining()||Config.get("rain");
        var p=mc.player;
        double dx=b.getX()+.5-p.getX(),dz=b.getZ()+.5-p.getZ();
        double touch=max(0,1-hypot(dx,dz))*max(0,1-abs(b.getY()-p.getY())*.65);
        IrisWind.observe(mc,b,state,dx,dz,touch,weather,details);
        if(state.isOf(Blocks.GLASS)||block instanceof StainedGlassBlock){
            int tint=details&&block instanceof StainedGlassBlock glass?glass.getColor().getEntityColor():0;
            pane(w,b,x,y,z,t,seed,tint,weather&&rain);
        }
        if(details&&light(state)){
            boolean blue=state.isOf(Blocks.SOUL_LANTERN)||state.isOf(Blocks.SOUL_TORCH)||state.isOf(Blocks.SOUL_CAMPFIRE);
            int warm=blue?0x60deff:0xffad4d;
            double flicker=.85+.09*sin(seed+t*9.7)+.055*cos(t*14.3+seed);
            boolean lamp=block instanceof LanternBlock;
            double swing=lamp&&state.get(LanternBlock.HANGING)?.085*sin(t*2.12+seed):0;
            double h=y+(block instanceof CampfireBlock?.36:lamp?.53:.73);
            if(lamp&&state.get(LanternBlock.HANGING))LivingProps.chain(mc,b,x,y+.15,z,warm);
            glow(x+swing,h,z,.94*flicker,warm,.22F);
            glow(x+swing,h,z,.24,warm,(float)(.42*flicker));
            for(int k=0;k<5;k++){
                double theta=k*2.4+t*.05;
                line(x+swing,h,z,x+.6*cos(theta),h-1.35,z+.6*sin(theta),.025,.27,warm,.063F,0);
            }
            if(block instanceof CampfireBlock)for(int j=0;j<9;j++)
                glow(x+.3*cos(j*2.4),y+.33,z+.23*sin(j*2.4),.089,blue?0x96ffff:0xff6421,(float)(.51+.41*sin(t*3+j)));
        }
        if(details&&state.isOf(Blocks.COBWEB)&&touch>.01){
            for(int j=0;j<8;j++){
                double a=TAU*j/8;
                line(x+.45*cos(a),y+.5+.45*sin(a),z,x-dx*.72,y+.5,z-dz*.72,.009,.004,0xddebff,(float)touch,.3F);
            }
        }
        if(details&&state.isOf(Blocks.LECTERN)&&state.get(LecternBlock.HAS_BOOK)){
            double q=t*.32+seed,a=PI*pow(q-floor(q),4),u=x+.27*cos(a),h=y+1.04+.27*sin(a);
            quad(x,y+1.04,z-.14,0xfff9de,.87F,u,h,z-.14,0xffe2ae,.72F,u,h,z+.14,0xffefd8,.85F,x,y+1.04,z+.14,0xfff9de,.87F);
        }
        if(details&&state.isOf(Blocks.ENCHANTING_TABLE))for(int i=0;i<12;i++){
            double a=TAU*i/12,u=(t*.57+i*.37)%1,r=1.7*(1-u);
            var shelf=b.add((int)round(2*cos(a)),i%2,(int)round(2*sin(a)));
            if(!w.getBlockState(shelf).isOf(Blocks.BOOKSHELF))continue;
            double X=x+r*cos(a),Z=z+r*sin(a),Y=y+1+.34*sin(PI*u);
            for(int k=0;k<3;k++)line(X-.04,Y+.033*k,Z,X+.035,Y+.033*k+.025,Z,.01,.008,0xaff8ff,(float)sin(PI*u),.45F);
        }
        if(details&&state.isOf(Blocks.BEACON)&&w.isSkyVisible(b.up())){
            for(int k=0;k<30;k++){
                double a=k*.6+t*2,h=y+1+(k+t*3)%30*.36;
                glow(x+.112*cos(a),h,z+.112*sin(a),.075,k%2==0?0xc4baff:0x74ffff,.78F);
            }
        }
        if(details&&block instanceof AbstractChestBlock<?> && mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.GenericContainerScreen&&mc.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult hit&&b.equals(hit.getBlockPos()))
            glow(x,y+.9,z,.75,0xffca63,.5F);
        if(details&&block instanceof AbstractBannerBlock banner){
            LivingProps.trim(state,x,y,z,t,seed,banner.getColor().getEntityColor());
        }
        if(!weather)return;
        if(ice(state)&&w.getBlockState(b.up()).isAir()){
            double force=max(0,1.6-hypot(dx,dz));
            for(int i=0;i<6;i++){
                double a=i*2.4+seed,xx=x+.33*cos(a),zz=z+.31*sin(a);
                glow(xx,y+1.006,zz,.018+.018*rnd(seed,i),0xc4eaff,.61F);
                if(force>.1&&abs(p.getY()-b.getY()-1)<.25){
                    double radius=min(.49,force*.34),u=x+radius*.54*cos(a+.31),v=z+radius*.54*sin(a+.31);
                    line(x,y+1.01,z,u,y+1.01,v,.009,.006,0x537caa,.7F,.6F);
                    line(u,y+1.01,v,x+radius*cos(a),y+1.01,z+radius*sin(a),.006,.002,0xe3faff,.8F,.3F);
                }
            }
        }
        if(state.isIn(BlockTags.LEAVES)&&w.getBlockState(b.down()).isAir()){
            if(rain||Habitat.season()==4){
                double f=(seed*.13+t*.65)%1;
                glow(x+.17*sin(seed)+Rain.windX*f,y-f*f*1.84,z+Rain.windZ*f,Habitat.season()==4?.084:.034,0xd4f2ff,(float)sin(PI*f));
            }
            if(Habitat.season()==3)for(int i=1;i<6;i++){
                var floor=b.down(i);
                if(!w.getBlockState(floor).isSideSolidFullSquare(w,floor,Direction.UP))continue;
                double phase=t*.31+seed*.18,fall=phase-Math.floor(phase);
                double a=fall*8+seed,X=x+.28*sin(a)+Rain.windX*fall,Z=z+.31*cos(a)+Rain.windZ*fall;
                double Y=y-.04-(i-1-.08)*fall;
                if(i>1&&w.getBlockState(BlockPos.ofFloored(X-x+b.getX()+.5,Y-y+b.getY(),Z-z+b.getZ()+.5)).isAir()){
                    float fade=(float)min(1,min(fall,1-fall)*10);
                    double vx=.093*cos(a),vz=.093*sin(a),tilt=.054*sin(a*1.7);
                    quad(X-vx,Y-tilt,Z-vz,0x9e4219,fade,X-vz*.56,Y,Z+vx*.56,0xff8530,fade,
                         X+vx,Y+tilt,Z+vz,0xffcf68,fade,X+vz*.56,Y,Z-vx*.56,0xc94c17,fade);
                }
                for(int j=0;j<5;j++){
                    double u=x+.31*cos(j*2.4+seed),v=z+.34*sin(j*2.4+seed);
                    flat(u,v,u+.114*cos(j),v+.114*sin(j),y-i+1.012,.041,j%2==0?0xc76229:0xf4ae4b,.8F);
                }
                break;
            }
        }
        if(state.isOf(Blocks.SNOW_BLOCK)&&Habitat.season()==1&&w.isSkyVisible(b.up()))
            flat(x-.37,z-.12,x+.37,z+.19,y+1.01,.14+.024*sin(t+seed),0x95cfff,.49F);
        if(touch>0&&(state.isOf(Blocks.SHORT_GRASS)||state.isIn(BlockTags.FLOWERS))){
            for(int j=0;j<6;j++){
                double X=x+.19*sin(j*2.4),Z=z+.19*cos(j*2.4);
                line(X,y,Z,X+dx*touch,Ytip(y,touch),Z+dz*touch,.019,.004,0x85be48,.82F,.76F);
                if(j==0&&state.isIn(BlockTags.FLOWERS))glow(X+dx*touch,Ytip(y,touch),Z+dz*touch,.07,0xffb9e6,.85F);
            }
        }
    }
    private static double Ytip(double y,double touch){return y+.69-.43*touch;}
    static void dimension(MinecraftClient mc,Vec3d eye,double time){
        if(!Config.get("dimensionart"))return;
        boolean end=mc.world.getRegistryKey()==World.END;
        if(!end&&mc.world.getRegistryKey()!=World.NETHER)return;
        for(int j=0;j<Config.budget(96);j++){
            double x=32*rnd(j,31)-16,z=32*rnd(j,23)-16;
            double y=(32*rnd(j,47)+(end?time*.33:time*1.03))%32-16;
            double f=sin(PI*(y+16)/32);
            if(end){
                double a=j*2.4+time*.08;
                double X=x+.84*cos(a),Z=z+.84*sin(a);
                glow(X,y,Z,.22,0x9771ff,(float)(.52*f));
                line(X,y-.14,Z,X,y+.14,Z,.003,.014,0xb5ffeb,0,(float)f);
            }else{
                double phase=sin(time+j);
                glow(x+phase,y,z,.58,0xd23818,(float)(.18*f));
                line(x+phase,y,z,x+phase-.18,y-.41,z,.025,.002,0xffc14d,(float)(.86*f),0);
            }
        }
    }
}
