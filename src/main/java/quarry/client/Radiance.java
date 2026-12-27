package quarry.client;

import net.minecraft.client.MinecraftClient;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

/** Camera-relative geometry. No entities or particles are spawned. */
final class Radiance {
    private static float wet,snow;
    static void clear(){wet=snow=0;}
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(!Config.get("frostcoat")&&!Config.get("wetcoat")){clear();return;}
        boolean sky=mc.world.isSkyVisible(p.getBlockPos().up()),winter=Habitat.season()==4;
        boolean water=p.isTouchingWater(),rain=sky&&!winter&&(Config.get("rain")||mc.world.isRaining());
        wet=Config.get("wetcoat")?(water||rain?1:max(0,wet-.009F)):0;
        snow=Config.get("frostcoat")&&!water?clamp(snow+(winter&&sky?.008F:-.023F),0F,1F):0;
    }
    static void wear(MinecraftClient mc,double t,double x,double y,double z,int c,int d){
        var p=mc.player;
        if(p.isGliding()||p.isSwimming()||p.isSleeping())return;
        double a=toRadians(p.bodyYaw),dx=cos(a),dz=sin(a),head=y+p.getHeight()+.08;
        if(Config.get("holodiadem")){
            double h=head+.13+.033*sin(3*t)+.11*Ledger.growth();
            if(Ledger.growth()>0)ring(x,h-.08,z,.36+.12*Ledger.growth(),.018,0xffdb74,(float)Ledger.growth());
            for(int i=0;i<16;i++){
                double b=i*PI/8+t*.7,e=b+PI/8;
                double l=x+.34*cos(b),m=z+.34*sin(b),n=x+.34*cos(e),o=z+.34*sin(e);
                int ink=Ui.lerp(c,d,(float)(.5+.5*sin(b)));
                line(l,h,m,n,h,o,.012,.012,ink,.9F,.9F);
                line(l,h+(i%2)*.15,m,n,h+(1-i%2)*.15,o,.012,.006,ink,1,1);
                if(i%2==1)glow(l,h+.15,m,.063,-1,.8F);
            }
        }
        if(Config.get("orbitpet")){
            double h=head-(p.isSneaking()?.09:.32)+.05*sin(4*t)+(p.isOnGround()?0:.21);
            double l=x+.52*dx+.1*dz,n=z+.52*dz-.1*dx;
            glow(l,h,n,.22,c,.85F);glow(l,h,n,.087,-1,1);
            for(int i=0;i<22;i++){
                double b=4*t-i*.16;
                glow(l+.17*cos(b),h+.08*sin(b),n+.13*sin(b),.034,d,1-i/22F);
            }
        }
        if(Config.get("runearms")&&p.isOnGround()&&!p.isSneaking()&&!p.isUsingItem()&&p.getVelocity().horizontalLengthSquared()<.001){
            for(int side=-1;side<=1;side+=2)for(int i=0;i<24;i++){
                double b=i*PI/6+t*2,r=.39*side+.16*cos(b),s=.16*sin(b);
                glow(x+dx*r-dz*s,head-.66-i*.024,z+dz*r+dx*s,.035,i%4==0?-1:c,(float)(.55+.42*sin(t*4+i*.3)));
            }
        }
        if(wet>0)for(int i=0;i<16;i++){
            double k=t*1.6+i*.618,u=k-floor(k),r=(i%2==0?1:-1)*(.33+.19*sin(i*17)),s=.19*cos(i*13);
            double l=x+r*dx-s*dz,n=z+r*dz+s*dx,m=head-.56-u*u*.95;
            line(l,m,n,l,m-.085*u,n,.004,.012,0xbbeaff,.02F,wet*(float)sin(PI*u));
        }
        if(snow>0)for(int i=0;i<60*snow;i++){
            double r=i%3==0?.23*sin(i*71):(i%3==1?1:-1)*(.37+.1*sin(i*13)),s=.135*cos(i*37);
            double l=x+dx*r-dz*s,n=z+dz*r+dx*s,h=head-(i%3==0?.065:.55)+.012*cos(i);
            line(l-.035,h,n,l+.035,h,n,.024,.019,0xe0f5ff,snow,snow);
        }
    }

    static void burst(int type,double x,double y,double z,double u,double height,double combo,int c,int d){
        float f=(float)(1-u*u),peak=(float)sin(PI*u);
        double h=y+height*.52;
        if(type==3||type==39){
            boolean flash=type==39;
            if(!flash)h=y;
            double size=flash?1.6:.84,r=size*pow(1-u,2);
            for(int i=0;i<32;i++){
                double a=i*2.4+u*3,b=i*41.,s=r+.34*size*f;
                double l=cos(a)*sin(b),m=cos(b),n=sin(a)*sin(b);
                line(x+r*l,h+r*m,z+r*n,x+s*l,h+s*m,z+s*n,.017,.002,flash?0xff164c:c,peak,.03F);
            }
            if(flash)glow(x,h,z,1.6,0xff1047,peak);
            ring(x,h,z,r,.026,flash?0xff2942:d,f);
            glow(x,h,z,.58,flash?0x0a0011:-1,peak);
        }else if(type==4){
            int count=1+(int)combo/2;
            for(int j=0;j<count;j++)for(int i=0;i<12;i++){
                double a=j*TAU/count+i*.075+u*4,r=.31+.59*u,l=a+.075;
                int ink=Ui.lerp(c,0xffbc4d,(float)combo/8);
                line(x+r*cos(a),y+.4*sin(a),z+r*sin(a),x+r*cos(l),y+.4*sin(l),z+r*sin(l),.018,.018,ink,i*f/12,(i+1)*f/12);
            }
        }else if(type==5||type==38){
            if(type==5)h=y;
            for(int i=0;i<46;i++){
                double a=i*2.4,r=(.2+sqrt(u))*(.9+.6*sin(i*23)),l=x+r*cos(a),n=z+r*sin(a);
                double m=h+u*(2+sin(i*13)*1.7)-3*u*u,s=.14*f*cos(a+u*8);
                quad(l,m,n,d,.09F*f,l+s,m+.21*f,n+.07,c,.75F*f,l-s,m+.08*f,n-.1,-1,.56F*f,l,m,n,c,0);
                line(l,m,n,l+s,m+.21*f,n+.07,.009,.002,-1,f,.2F*f);
            }
        }else if(type==6||type==40){
            int petals=type==6?2:11;
            for(int j=0;j<petals;j++)for(int i=0;i<24;i++){
                double a=j*TAU/petals,b=i*TAU/24,r=(1-cos(b))*.69*sqrt(u),s=.29*sin(b)*peak;
                double m=y+(type==6?1.35*r+s:.19+r*(1.65-u)+s);
                glow(x+cos(a)*r-sin(a)*s,m,z+sin(a)*r+cos(a)*s,.105,type==6?0xffd04c:Ui.lerp(c,0xff7cae,i/24F),f);
            }
        }else if(type==37){
            double a=min(1,u*3)*TAU;
            for(int i=0;i<60;i++){
                double b=i*TAU/60,r=.94*min(1,u*6),s=r*(i%5==0?.78:.94);
                line(x+rx*r*cos(b),h+r*sin(b),z+rz*r*cos(b),x+rx*s*cos(b),h+s*sin(b),z+rz*s*cos(b),.013,.013,i%5==0?-1:c,f,f);
            }
            for(int j=1;j<=2;j++){
                double b=a*j*.75,r=j*.36;
                line(x,h,z,x+rx*r*cos(b),h+r*sin(b),z+rz*r*cos(b),.024,.012,-1,f,f);
            }
        }else if(type==41){
            for(int i=0;i<96;i++){
                double a=i*2.4+u*7,r=(.15+.85*u)*(.7+.3*sin(i)),l=x+r*cos(a),m=y+(i%16)*height/16+u*u*2,n=z+r*sin(a);
                double s=.046*f;
                quad(l-s,m-s,n,c,f,l+s,m-s,n,d,f,l+s,m+s,n,d,f,l-s,m+s,n,c,f);
                quad(l,m-s,n-s,d,f,l,m-s,n+s,c,f,l,m+s,n+s,c,f,l,m+s,n-s,d,f);
            }
        }else if(type==43){
            double r=2.25*pow(1-u,1.4),spin=u*u*11;
            for(int i=0;i<58;i++){
                double a=i*2.4+spin,b=i*13.,l=x+r*cos(a)*sin(b),n=z+r*sin(a)*sin(b),m=h+r*cos(b);
                double s=.19*f,dx=cos(a)*s,dz=sin(a)*s;
                quad(l-dx,m-s,n-dz,c,.14F*f,l+dx,m-.6*s,n+dz,d,.77F*f,l+dz,m+s,n-dx,-1,.6F*f,l-dx,m-s,n-dz,c,0);
                line(l,m,n,x+.78*(l-x),h+.78*(m-h),z+.78*(n-z),.014,.002,c,f,.06F);
            }
            ring(x,h,z,r,.032,d,f);
            glow(x,h,z,.15+1.7*exp(-pow((u-.83)*13,2)),-1,peak);
        }else if(type==42){
            double m=y+max(0,1-6*u*u)*5;
            line(x,m,z,x,m+2.2,z,.005,.13,c,f,f);
            line(x,m,z,x,m+2.7,z,.012,.029,-1,f,f);
            line(x-rx*.48,m+2.2,z-rz*.48,x+rx*.48,m+2.2,z+rz*.48,.052,.052,d,f,f);
            if(u>.41){ring(x,y+.08,z,sqrt(u-.41)*3,.039,c,f);glow(x,y+.14,z,1.4,-1,f);}
        }
    }
}
