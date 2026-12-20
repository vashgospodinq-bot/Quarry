package quarry.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.*;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import static java.lang.Math.*;
import static quarry.client.Solstice.gem;
import static quarry.client.BodyCosmetics.*;

final class Yule {
    static final Identifier WHITE=Identifier.of("quarry_client","textures/gui/cosmetic/white.png");
    static final String[] CAPES={"None","Quarry","Galaxy","Flame","Ocean","Aurora","Rose","Beta Tester","Frost","Ember","Holly","Orbit","Velvet","Circuit","Snowfall","Eclipse","Tidal","Ribbon"};
    static final String[] WRISTS={"None","Ice Band","Gold Watch","Vines","Astrolabe","Rose Beads","Neon Cuff","Polar Mitts","Void Rings","Fin Blade","Sleigh Bells"};
    static final String[] CLOTHES={"None","Silk Scarf","Tech Vest","Royal Mantle","Street Hoodie","Koi Kimono","Varsity","Star Robe","Arctic Parka","Samurai","Racer","Sun Poncho","Raven Coat","Sakura Knit","Prism Tech","Polar Guard","Velvet Gala","Winter Knit","Star Pilot","Rose Silk","Arcade Pro","Frost Guard","Midnight","Snow Fox","Volt Racer","Jade Monk","Solar King","Tide Suit","Candy Cane","Yule Coat"};
    static final int[] START={8,17,13,12,11,15,99,1};
    static final int[] DYE={0x8ae4ff,0xfd9e39,0x4ddfb7,0x8370fc,0xff78ba,0x31c9fe,0xabcaff,0x5547aa,0x55efda,0xed466d,0x54d199,0xffce55,0x319af6,0xff6671,0xdb2946};
    static final int NIGHT=0x18182e,MILK=0xfff6e9,GOLD=0xffc456;
    private static float w(double v){return (float)sin(v);}
    private static float c(double v){return (float)cos(v);}
    static boolean fresh(int cat,int index){return index>=START[cat];}
    static int rarity(int cat,int i){return switch((cat*3+i)%7){case 0->0xffffc254;case 1,2->0xffcf87ff;case 3,4->0xff60cbff;default->0xff83efb8;};}
    static int fabric(int k,double u,double y,double t){
        double x=u-.5,v=y-.5,r=hypot(x,v),a=atan2(v,x);
        double f=switch(k){
            case 0->cos(a*6)*cos(14*r+t);
            case 1->sin(12*y+2*sin(9*u+t)+t*3);
            case 2->cos(u*25)*cos(y*22+t);
            case 3->cos(a*2+18*r-t*2);
            case 4->cos(abs(x)*10+9*y+t);
            case 5->cos(22*max(abs(x),abs(v))+t*2);
            case 6->sin(81*u+43*y+t*3)*cos(24*y+t);
            case 7->cos(18*r+.7*sin(t));
            case 8->sin(19*y+2*cos(8*u+t));
            default->cos(16*u+18*y-t*2);
        };
        int color=Ui.lerp(NIGHT,DYE[k],(float)(.49+.47*f));
        return u==0||u==1||y>.96?Ui.lerp(DYE[k],MILK,.54F):f>.84?Ui.lerp(color,MILK,.58F):color;
    }
    static void icon(DrawContext g,int cat,int id,int x,int y,int size){
        int k=id-START[cat],ink=0xff000000|DYE[k],m=y+size/2;
        float t=(System.nanoTime()%6000000000L)*1e-9F;
        int b=max(1,size/14);
        if(cat==0){
            for(int i=0;i<9;i++)for(int j=0;j<14;j++)
                g.fill(x-4*b+i*b,y+j*b,x-3*b+i*b,y+j*b+b,0xff000000|fabric(k,i/8.,j/13.,t));
            return;
        }
        for(int s=-1;s<=1;s+=2){
            if(cat==3)for(int n=0;n<6;n++){
                int len=6-n/2;
                for(int j=0;j<len;j++)Ui.rrect(g,x+s*(j+1)*b-b/2,m+(n-3)*b+(n-3)*j*b/5,b+1,b+1,1,Ui.lerp(ink,-1,j*.09F));
            }
            if(cat==1||cat==2||cat==4){
                Ui.rrect(g,x-5*b,m-3*b,10*b,6*b,3*b,ink);
                if(cat!=1)Ui.rrect(g,x+s*2*b-b,m-b,2*b,2*b,b,0xff121329);
                Ui.rrect(g,x+s*3*b-b,m-(4+k%3)*b,2*b,4*b,b,ink);
                if(cat==1)Ui.rrect(g,x-6*b,m+b,12*b,2*b,b,-1);
            }
            if(cat==5){Ui.rrect(g,x-3*b,m-5*b,6*b,10*b,b,ink);Ui.rrect(g,x+s*4*b-b,m-5*b,2*b,7*b,b,ink);}
            if(cat==7)Ui.ring(g,x-4*b,m-4*b,8*b,8*b,4*b,ink);
        }
        for(int n=0;n<3+k%5;n++){
            double a=n*TAU/(3+k%5)+t;
            int u=x+(int)(cos(a)*4*b),v=m+(int)(sin(a)*4*b);
            Ui.rrect(g,u-b/2,v-b/2,b+1,b+1,b/2,0xffffe5a9);
        }
    }
    static void hat(Matrix4f m,VertexConsumer v,float t,Outfit o){
        int k=o.hat()-17,col=o.color(1,DYE[k]);
        gem(m,v,k%3==0?NIGHT:col,0,-8.4F,0,4.99F,.8F,4.99F);
        switch(k){
            case 0,10 -> {
                for(int s=-1;s<=1;s+=2)for(int j=0;j<7;j++){
                    float x=s*(3+j*.48F),y=-9-j*.85F;
                    gem(m,v,col,x,y,0,.56F,.93F,.55F);
                    if(j%2==1)gem(m,v,k==0?MILK:GOLD,x-s*.66F,y-.82F,0,.38F,1.21F,.37F);
                }
            }
            case 1,8,11 -> {
                for(int j=0;j<6;j++){
                    float a=4.5F-j*.61F;
                    gem(m,v,col,j*.45F,-9-j*(k==1?.91F:.38F),0,a,1.07F,a);
                }
                gem(m,v,k==11?0x55bb77:MILK,3,-(k==1?14:11),0,1.3F,1.25F,1.3F);
            }
            case 3,7,9 -> {
                for(int s=-1;s<=1;s+=2){
                    float h=k==7?4.4F:k==3?1.7F:2.3F;
                    var ear=joint(m,s*3,-9,0).rotateZ(s*(.33F+.09F*w(t*3)));
                    gem(ear,v,col,0,-h*.65F,0,1.61F,h,.88F);
                    gem(ear,v,0xffabcc,0,-h*.65F,-.52F,1,h*.76F,.43F);
                }
            }
            default -> {
                int n=4+k%6;
                for(int i=0;i<n;i++){
                    float a=(float)(TAU*i/n)+(k==5?t*.55F:0),r=k==12?3:4;
                    var p=joint(m,c(a)*r,-9.56F+.31F*w(t*3+i),w(a)*r).rotateY(-a);
                    gem(p,v,col,0,0,0,k==12?2.3F:.84F,k==13?2.7F:1.34F,1);
                    gem(p,v,k==14?GOLD:MILK,.4F,-1.41F,0,.63F,.73F,.64F);
                    if(k==4||k==14)gem(p,v,GOLD,.83F,1.7F,0,.83F,1.2F,.8F);
                }
            }
        }
    }
    static void mask(Matrix4f m,VertexConsumer v,float t,Outfit o){
        int k=o.mask()-13,col=o.color(2,DYE[k]);
        float height=1.04F+.37F*(k%5);
        gem(m,v,k%2==0?col:NIGHT,0,-3.14F,-4.16F,4.44F,height,.67F);
        for(int s=-1;s<=1;s+=2){
            var eye=joint(m,s*1.95F,-3.32F,-4.73F).rotateZ(s*(k%3-1)*.31F);
            gem(eye,v,k%2==0?NIGHT:col,0,0,0,1.66F,.78F,.34F);
            gem(eye,v,MILK,.26F*w(t*2),0,-.28F,k%2==0?.21F:1.28F,.16F,.1F);
            if(k%3==0)gem(eye,v,col,s*1.3F,-1.27F,0,.65F,1.84F,.5F);
            for(int j=0;j<1+k%4;j++)gem(eye,v,k%2==0?GOLD:col,s*(.7F+j*.35F),1+j*.3F,0,.21F,.51F,.21F);
        }
        if(k%3==2)gem(m,v,k==2?0xfa4656:GOLD,0,-2.44F,-5,.68F,.68F,1.55F);
    }
    static void wing(Matrix4f m,VertexConsumer v,int k,float t,Outfit o){
        int col=o.color(3,DYE[k]),n=5+k%5;
        for(int i=0;i<n;i++){
            float f=i/(float)(n-1),len=5+(8+k%4)*c(f*1.43);
            var p=new Matrix4f(m).rotateZ(-.92F+f*(1.38F+.18F*(k%4))+.09F*w(t*3-i*.43));
            int dye=Ui.lerp(col,k<5?MILK:k<10?NIGHT:GOLD,f*.86F);
            gem(p,v,dye,len*.56F,0,.22F*i,len*.54F,.54F+k%3*.45F,.29F);
            if(k%3==0)gem(p,v,MILK,len*.72F,.04F,.22F*i-.23F,len*.33F,.13F,.1F);
            if(k%3==1)gem(p,v,GOLD,len*1.13F,0,.22F*i,.65F,.39F,.37F);
            if(k%3==2)gem(p,v,dye,len*.78F,1.1F,.22F*i,len*.24F,1.24F,.22F);
        }
    }
    static void pet(Matrix4f m,VertexConsumer v,int k,float t,Outfit o){
        int col=o.color(4,DYE[k]);
        var p=joint(m,10+w(t),-4+w(t*2),-1+c(t)).rotateY(-.42F+.27F*w(t*2));
        gem(p,v,k==9?MILK:col,0,0,0,2.54F,k==5?.87F:2.31F,2.26F);
        for(int s=-1;s<=1;s+=2){
            gem(p,v,NIGHT,s*.95F,-.24F,-2.04F,.37F,.44F,.24F);
            gem(p,v,MILK,s*.95F,-.44F,-2.23F,.1F,.1F,.1F);
            if(k==3||k==4||k==0)gem(p,v,col,s*1.77F,-1.91F,0,.85F,k==4?1.62F:1,.77F);
            if(k==1||k==2||k==5||k==6){
                var fin=joint(p,s*2,0,0).rotateZ(s*(.44F*w(6*t)+(k==2?.8F:0)));
                gem(fin,v,k==2?NIGHT:col,s*1.25F,0,0,k==5?2.9F:1.8F,.41F,k==6?2.34F:1.03F);
            }
        }
        if(k==7)gem(p,v,MILK,0,-2.3F,-.76F,.45F,2.3F,.45F);
        if(k==8)for(int i=-1;i<=1;i++)gem(p,v,GOLD,i,-2.24F,-.58F,.45F,.95F,.45F);
        if(k==9)gem(p,v,MILK,0,3,0,2.9F,2.7F,2.9F);
        if(k==2||k==9||k==0)gem(p,v,GOLD,0,.44F,-2.26F,.38F,.37F,.68F);
        if(k==3||k==4||k==1)gem(p,v,0x44232f,0,.47F,-2.13F,.5F,.36F,.3F);
    }
    private static void band(Matrix4f m,VertexConsumer v,float a,float b,float width,float depth,int col){
        HatLayer.box(m,v,-width,a,-depth,width,b,depth,col,FULL);
    }
    static void suit(MatrixStack ps,OrderedRenderCommandQueue q,PlayerEntityModel model,Outfit o,float t,boolean armor){
        int k=o.wear()-15,col=o.color(5,DYE[k]);
        for(int side=-1;side<=1;side++){
            boolean body=side==0;
            ps.push();(body?model.body:side==1?model.leftArm:model.rightArm).applyTransform(ps);
            ps.translate(side/16F,0,0);
            float width=(body?4:2)+(armor?1.24F:.49F),depth=width-(body?2:0);
            q.submitCustom(ps,RenderLayers.entityCutoutNoCull(WHITE),(entry,v)->{
                var m=entry.getPositionMatrix();
                float end=body?12+k%3:6+k%4;
                band(m,v,body?-.26F:-2.32F,end,width,depth,k%2==0?col:NIGHT);
                for(int i=0;i<2+k%3;i++){
                    float y=end-.52F-i*.68F;
                    band(m,v,y-.25F,y,width+.09F,depth+.09F,i==0?MILK:k%2==0?NIGHT:col);
                }
                if(body){
                    int trim=k%3==0?GOLD:MILK;
                    band(m,v,-.64F,1.57F,width+.17F,depth+.17F,k%2==0?NIGHT:col);
                    for(int j=0;j<4;j++)gem(m,v,trim,0,2+j*1.8F,-depth-.1F,.24F,.24F,.23F);
                    for(int a=-1;a<=1;a+=2){
                        var lapel=joint(m,a*1.9F,3,-depth-.15F).rotateZ(a*.48F);
                        gem(lapel,v,k%2==0?NIGHT:col,0,0,0,.68F,3.41F,.22F);
                        if(k%5==0)gem(m,v,trim,a*3.7F,1,0,1.94F,1.1F,3.09F);
                    }
                }
            });ps.pop();
        }
    }
    static void arms(MatrixStack ps,OrderedRenderCommandQueue q,PlayerEntityModel model,Outfit o,float t,boolean bells){
        for(int side=-1;side<=1;side+=2){
            ps.push();(side==1?model.leftArm:model.rightArm).applyTransform(ps);ps.translate(side/16F,0,0);
            q.submitCustom(ps,RenderLayers.entityCutoutNoCull(WHITE),(entry,v)->{
                int k=bells?9:o.wrist()-1,col=bells?0xd52039:o.color(7,DYE[k]);
                var m=entry.getPositionMatrix();
                band(m,v,k==6?6:7.21F,k==6?10.4F:8.34F,2.42F,2.42F,col);
                if(k==0||k==5||k==7)band(m,v,6.3F,6.79F,2.47F,2.47F,k==7?NIGHT:MILK);
                if(k==1||k==3)gem(m,v,k==1?GOLD:NIGHT,0,7.7F,-2.56F,1.36F,1.36F,.53F);
                if(k==8)gem(m,v,col,0,6.4F,-2.47F,.38F,3.2F,.37F);
                if(k==9||k==2||k==4)for(int j=0;j<5;j++)
                    gem(m,v,k==9?GOLD:k==2?0x80c346:0xff6f9a,(j-2)*.99F,8+.32F*w(t*6+j),-2.52F,.54F,k==2?.94F:.53F,.57F);
            });ps.pop();
        }
    }
}
