package quarry.client;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import net.minecraft.client.render.*;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;

/** Slice the posed mesh in model space, retaining UV cutouts and the renderer's depth test. */
@SuppressWarnings({"rawtypes","unchecked"})
public final class ScanLayer extends FeatureRenderer<LivingEntityRenderState,EntityModel<LivingEntityRenderState>> {
    static final int STYLE=21;
    static boolean on(int s){return s==STYLE||s==32;}
    private final LivingEntityRenderer renderer;
    private static WeakReference<LivingEntityRenderState> selected=new WeakReference<>(null);
    private static int targetId=-1;
    private static long acquired;

    ScanLayer(LivingEntityRenderer renderer) {
        super(renderer);
        this.renderer=renderer;
    }

    public static void track(LivingEntity entity, LivingEntityRenderState state) {
        if (entity!=Combat.target || !entity.isAlive() || entity.isInvisible()
                || !Config.get("target_esp") || !on(Config.setting("target_esp","style"))) {
            if (selected.get()==state) selected.clear();
            return;
        }
        long now=System.currentTimeMillis();
        if (targetId!=entity.getId()) {
            acquired=now;
            targetId=entity.getId();
        }
        selected=new WeakReference<>(state);
    }

    static float position() {
        return .5F+.5F*(float)Math.sin(Finale.time()*2.56);
    }
    static float radius() { return Config.setting("target_esp","scanwidth")*.007F; }
    static float strength(float distance) {
        float edge=Math.max(0,1-distance*distance);
        return Math.min(1F,.86F*edge*edge+.62F*Math.max(0,1-distance*4));
    }

    @Override public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                                  LivingEntityRenderState state,float yaw,float pitch) {
        if (state!=selected.get() || state.invisible || Combat.target==null || Combat.target.getId()!=targetId) return;
        long now=System.currentTimeMillis();
        float fade=Math.clamp((now-acquired)/190F,0F,1F)*Math.clamp((1500L-now+Combat.seenMs())/600F,0F,1F);
        if (fade<=0) return;
        EntityModel<LivingEntityRenderState> model=getContextModel();
        model.setAngles(state);
        Mesh mesh=new Mesh();
        model.render(new MatrixStack(),mesh,0xf000f0,OverlayTexture.DEFAULT_UV);
        if (!(mesh.max>mesh.min)) return;
        float center=mesh.min+(mesh.max-mesh.min)*position(), width=(mesh.max-mesh.min)*radius();
        int tint=Hitbox.espColor(Config.setting("target_esp","color"),0);
        if(Config.setting("target_esp","style")==32){
            float drift=(float)(Finale.time()*.625%1);
            queue.submitCustom(matrices,RenderLayers.entityTranslucentEmissive(Config.setting("target_esp","style")==STYLE ? net.minecraft.util.Identifier.of("quarry_client","textures/gui/cosmetic/white.png") : renderer.getTexture(state)),(entry,out)->{
                for(int i=0;i<7;i++)mesh.draw(entry,out,mesh.min+(mesh.max-mesh.min)*(i+drift)/7,(mesh.max-mesh.min)*.021F,Ui.lerp(tint,0xff54eeff,.48f),fade*.73F);
            });
        }
        queue.submitCustom(matrices,RenderLayers.entityTranslucentEmissive(Config.setting("target_esp","style")==STYLE ? net.minecraft.util.Identifier.of("quarry_client","textures/gui/cosmetic/white.png") : renderer.getTexture(state)),
            (entry,out)->{
                mesh.draw(entry,out,center,width*1.65f,tint,fade*.36f);
                mesh.draw(entry,out,center,width,tint,fade);
                mesh.draw(entry,out,center,width*.17f,Ui.lerp(tint,-1,.76f),fade);
                for(int i=-1;i<=1;i+=2)mesh.draw(entry,out,center+width*i*.87f,width*.062f,tint,fade*.78f);
            });
    }

    private record Point(float x,float y,float z,float u,float v) {
        Point at(Point b,float h) {
            float t=(h-y)/(b.y-y);
            return new Point(x+(b.x-x)*t,h,z+(b.z-z)*t,u+(b.u-u)*t,v+(b.v-v)*t);
        }
    }

    // Clip to a half-space. A convex quad clipped by two parallel planes has at most six corners.
    private static int clip(Point[] input,int size,Point[] output,float h,boolean above) {
        if(size==0)return 0;
        Point prev=input[size-1];
        int count=0;
        for(int i=0;i<size;i++){
            Point p=input[i];
            if((prev.y<h && p.y>h)||(prev.y>h && p.y<h))output[count++]=prev.at(p,h);
            if(above?p.y>=h:p.y<=h)output[count++]=p;
            prev=p;
        }
        return count;
    }

    private static final class Mesh implements VertexConsumer {
        private final ArrayList<Point> vertices=new ArrayList<>(320);
        private float x,y,z,u,v;
        float min=Float.POSITIVE_INFINITY,max=Float.NEGATIVE_INFINITY;
        public VertexConsumer vertex(float x,float y,float z){
            this.x=x;this.y=y;this.z=z;
            min=Math.min(min,y);max=Math.max(max,y);
            return this;
        }
        public VertexConsumer texture(float u,float v){this.u=u;this.v=v;return this;}
        public VertexConsumer color(int argb){return this;}
        public VertexConsumer color(int r,int g,int b,int a){return this;}
        public VertexConsumer light(int u,int v){return this;}
        public VertexConsumer overlay(int u,int v){return this;}
        public VertexConsumer normal(float nx,float ny,float nz){
            // Subpixel normal bias keeps coplanar triangles from flickering.
            vertices.add(new Point(x+nx*.0008F,y+ny*.0008F,z+nz*.0008F,u,v));
            return this;
        }
        public VertexConsumer lineWidth(float width){return this;}

        private static final float[] CUTS={-1,-.5F,-1F/6,0,1F/6,.5F,1};
        void draw(MatrixStack.Entry entry,VertexConsumer out,float center,float width,int tint,float fade) {
            Point[] face=new Point[4],tmp=new Point[6],poly=new Point[6];
            for(int i=0;i+3<vertices.size();i+=4){
                float lo=Float.POSITIVE_INFINITY,hi=Float.NEGATIVE_INFINITY;
                for(int k=0;k<4;k++){
                    Point p=face[k]=vertices.get(i+k);
                    lo=Math.min(lo,p.y);hi=Math.max(hi,p.y);
                }
                if(hi<center-width || lo>center+width)continue;
                for(int k=1;k<CUTS.length;k++){
                    float a=center+width*CUTS[k-1],b=center+width*CUTS[k];
                    if(hi<a || lo>=b)continue;
                    int n=clip(face,4,tmp,a,true);
                    n=clip(tmp,n,poly,b,false);
                    for(int j=1;j+1<n;j++){
                        for(int corner=0;corner<4;corner++){
                            Point p=poly[corner==0?0:corner==1?j:j+1];
                            float s=strength(Math.abs(p.y-center)/width);
                            int rgb=Ui.lerp(tint,0xffffffff,.56F*s);
                            out.vertex(entry.getPositionMatrix(),p.x,p.y,p.z)
                               .color(rgb>>16&255,rgb>>8&255,rgb&255,Math.round(255*fade*s))
                               .texture(p.u,p.v).overlay(OverlayTexture.DEFAULT_UV).light(0xf000f0).normal(0,1,0);
                        }
                    }
                }
            }
        }
    }
}
