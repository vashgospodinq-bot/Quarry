package quarry.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import static java.lang.Math.*;
import static quarry.client.Supernova.*;

final class NovaDress {
    private static final Identifier WHITE=Identifier.of("quarry_client","textures/gui/cosmetic/white.png");
    private static final int N=18;
    private static final class Cloth {
        float stamp=-1;
        final float[] angles=new float[N+1],vel=new float[N+1];
        void move(float t,float speed,float rise,float flex){
            float dt=clamp(t-stamp,0f,.08f);stamp=t;
            float target=clamp(.12f+.95f*speed+.16f*rise,.04f,1.26f);
            if(dt==0)return;
            int n=max(1,(int)ceil(dt*120));dt/=n;
            for(int j=0;j<n;j++){
                angles[0]=target;
                for(int i=1;i<=N;i++){
                    float q=i/(float)N;
                    float aim=.7f*angles[i-1]+.3f*target+flex*q*.065f*(float)sin(t*5-i*.52);
                    vel[i]+=dt*((aim-angles[i])*198-vel[i]*(24-9*flex));
                    angles[i]=clamp(angles[i]+dt*vel[i],.04f,1.42f);
                }
            }
        }
    }
    private static final java.util.WeakHashMap<PlayerEntity,Cloth> states=new java.util.WeakHashMap<>();
    static void submit(MatrixStack ps,OrderedRenderCommandQueue q,PlayerEntity pl,PlayerEntityModel model,float t,float speed,float rise,int light){
        if(!on(5))return;
        var cloth=states.computeIfAbsent(pl,p->new Cloth());
        float flex=f(5,"wave"),hair=f(5,"hair"),length=f(5,"size"),shine=f(5,"shine");
        cloth.move(t,speed,rise,flex);
        float[] bends=cloth.angles.clone();
        int tint=hue(5),style=v(5,"fabric");
        if(length>0&&!pl.isGliding()){
            ps.push();model.body.applyTransform(ps);
            q.submitCustom(ps,RenderLayers.entityCutoutNoCull(WHITE),(e,v)->{
                Matrix4f m=e.getPositionMatrix();
                double y=.25,z=3.52;
                for(int i=1;i<=N;i++){
                    double len=length*19.5/N;
                    double u=y+len*cos(bends[i]),w=z+len*sin(bends[i]);
                    for(int k=0;k<24;k++){
                        vertex(m,v,k,i-1,y,z,t,style,tint,light,flex,shine);
                        vertex(m,v,k+1,i-1,y,z,t,style,tint,light,flex,shine);
                        vertex(m,v,k+1,i,u,w,t,style,tint,light,flex,shine);
                        vertex(m,v,k,i,u,w,t,style,tint,light,flex,shine);
                    }
                    y=u;z=w;
                }
            });ps.pop();
        }
        if(hair>0){
            ps.push();model.head.applyTransform(ps);
            q.submitCustom(ps,RenderLayers.entityCutoutNoCull(WHITE),(e,v)->{
                for(int i=0;i<15;i++){
                    float x=(i-7)*.54f;
                    Matrix4f m=BodyCosmetics.joint(e.getPositionMatrix(),x,-7.5f+(float)abs(x)*.38f,5.18f);
                    float len=(7+hair*(10-abs(x)))/N;
                    for(int j=1;j<=N;j++){
                        float width=.32f*(1-.68f*j/N);
                        int col=Ui.lerp(0x160f25,tint,(float)(.21+.39*j/N+.19*cos(i*.68-t*1.5)));
                        float a=j<6?0:bends[j]*.66f+.09f*(float)sin(i*.57+t*3-j*.42);
                        Matrix4f piece=new Matrix4f(m).rotateX(a).rotateZ(.045f*(float)cos(t*3+i*.3-j*.41));
                        HatLayer.box(piece,v,-width,-.04f,-.14f,width,len+.05f,.14f,col,light);
                        m=BodyCosmetics.joint(piece,0,len,0);
                    }
                }
            });ps.pop();
        }
    }
    private static void vertex(Matrix4f m,VertexConsumer v,int k,int j,double y,double z,float t,int style,int tint,int light,float flex,float shine){
        double u=k/24.,q=j/(double)N;
        double fold=sin(u*22+t*3.5-q*5);
        double p=switch(style){
            case 1->(k/3+j/3)%2==0?.2:.8;
            case 2->.5+.5*sin(u*12+q*7+t*1.73+2*fold);
            case 3->pow(max(0,sin(k*43+j*17+t*2)),9);
            case 4->(j%4==0||k%4==0)?.98:.14;
            default->.45+.35*fold+.14*sin(t+q*7.4);
        };
        int col=Ui.lerp(0x150e2b,tint,(float)(.23+.74*p));
        if(k==0||k==24||j==N)col=Ui.lerp(tint,-1,.56f);
        else col=Ui.lerp(col,-1,shine*(float)pow(max(0,fold),8)*.46f);
        HatLayer.vert(m,v,(float)((u-.5)*(10.1+q*1.75)+flex*q*sin(t*2-q*4))/16,(float)y/16,(float)(z+.38*fold*q+.3*abs(u-.5))/16,col,p>.85&&shine>.55?0xf000f0:light);
    }
}
