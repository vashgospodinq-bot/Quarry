package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;

final class Prismatic {
    private record Motion(int dx,int dy,long start){}
    private static final Map<Slot,ItemStack> before=new IdentityHashMap<>();
    private static final Map<Slot,Motion> moves=new IdentityHashMap<>();
    private static java.lang.ref.WeakReference<Object> screen=new java.lang.ref.WeakReference<>(null);
    private static boolean sampled;
    private static void sample(HandledScreen<?> menu,long now){
        var slots=menu.getScreenHandler().slots;
        boolean fresh=screen.get()!=menu;
        if(fresh){screen=new java.lang.ref.WeakReference<>(menu);before.clear();moves.clear();}
        var used=new HashSet<Slot>();
        for(Slot s:slots){
            var next=s.getStack();
            var old=before.get(s);
            if(fresh||next.isEmpty()||ItemStack.areItemsAndComponentsEqual(old==null?ItemStack.EMPTY:old,next))continue;
            Slot origin=null;
            for(Slot other:slots){
                var prev=before.get(other);
                if(prev==null||used.contains(other)||!ItemStack.areItemsAndComponentsEqual(prev,next))continue;
                if(ItemStack.areItemsAndComponentsEqual(prev,other.getStack())&&prev.getCount()<=other.getStack().getCount())continue;
                origin=other;used.add(other);break;
            }
            moves.put(s,new Motion(origin==null?0:origin.x-s.x,origin==null?0:origin.y-s.y,now));
        }
        for(Slot s:slots){
            var old=before.get(s);
            if(old==null||!ItemStack.areEqual(old,s.getStack()))before.put(s,s.getStack().copy());
        }
    }
    static void frameEnd(){sampled=false;}
    static void begin(DrawContext g,Slot s,boolean hot){
        var m=g.getMatrices();
        m.pushMatrix();
        var stack=s.getStack();
        long now=System.nanoTime();
        if(Config.get("slotmotion")&&MinecraftClient.getInstance().currentScreen instanceof HandledScreen<?> menu){
            if(!sampled){sample(menu,now);sampled=true;}
            Motion move=moves.get(s);
            if(move!=null){
                float t=clamp((now-move.start)/(Config.setting("slotmotion","duration")*1e6f),0f,1f);
                if(t>=1||stack.isEmpty())moves.remove(s);
                else{
                    float u=1-t*t*(3-2*t);
                    float scale=1-.24f*u+.09f*(float)sin(t*PI);
                    m.translate(move.dx*u+(s.x+8)*(1-scale),move.dy*u-5*(float)sin(t*PI)+(s.y+8)*(1-scale));
                    m.scale(scale,scale);
                }
            }
        }else{moves.clear();before.clear();screen.clear();}
        if(stack.isEmpty())return;
        if(Config.get("slotshadow")){
            for(int i=0;i<4;i++)Ui.rrect(g,s.x+1+i,s.y+11+i,14-i*2,6-i,3-i/2,0x29040816);
        }
        if(Config.get("silkslots")&&stack.hasGlint()){
            double phase=now*2.5e-9+s.x*.052+s.y*.036;
            for(int i=0;i<16;i++){
                float wave=(float)(.5+.5*sin(phase+i*.25));
                int c=Ui.lerp(Config.uiAccent(),0xff9dfbff,wave);
                int x=s.x+i,dy=(int)(3*sin(phase+i*.23));
                Ui.gradV(g,x,s.y+3+dy,x+1,s.y+16,0x11000000|(c&0xffffff),((int)(40+100*wave)<<24)|(c&0xffffff));
            }
            Ui.ring(g,s.x,s.y,16,16,4,Ui.lerp(0x8e9484ff,0xcaffb7f9,(float)(.5+.5*cos(phase))));
        }
    }
    static void end(DrawContext g,Slot s){
        g.getMatrices().popMatrix();
        var stack=s.getStack();
        if(Config.get("stackfill")&&!stack.isEmpty()&&stack.getMaxCount()>1&&stack.getCount()<stack.getMaxCount()){
            float ratio=stack.getCount()/(float)stack.getMaxCount();
            int x=s.x,y=s.y+2;
            Ui.fill(g,x,y,x+2,y+12,0x94080c14);
            Ui.fill(g,x,y+12-max(1,round(12*ratio)),x+1,y+12,Ui.lerp(0xffff9466,0xff68ffe0,ratio));
        }
    }

    static void model(DrawContext g,ItemStack stack,int x,int y){
        var mc=MinecraftClient.getInstance();
        if(mc.player==null)return;
        var state=new ItemEntityRenderState();
        state.entityType=EntityType.ITEM;
        state.light=0xf000f0;
        state.update(mc.player,stack,mc.getItemModelManager());
        state.renderedAmount=1;
        if(state.itemRenderState.isEmpty()){g.drawItem(stack,x+44,y+25);return;}
        var box=state.itemRenderState.getModelBoundingBox();
        float height=(float)(box.maxY-box.minY);
        float span=max(height,(float)hypot(box.maxX-box.minX,box.maxZ-box.minZ));
        float scale=39/max(.15f,span);
        double seconds=System.nanoTime()*1e-9;
        double angle=seconds*Config.setting("itemstage","speed")*.031;
        float tilt=(float)toRadians(Config.setting("itemstage","tilt"));
        for(int i=0;i<4;i++)Ui.rrect(g,x+30+i*3,y+52+i,44-i*6,7-i,3,0x26000000|(Config.uiAccent()&0xffffff));
        var rotation=new Quaternionf().rotateZ((float)PI).rotateX(tilt).rotateY((float)(angle%(2*PI)));
        g.addEntity(state,scale,new Vector3f(0,.1625f+height*.5f,0),rotation,null,x+20,y+1,x+84,y+65);
    }

    private static final class Flight {
        final long start=System.nanoTime();
        final ItemStack stack;
        final int[] counts=new int[36];
        int dest=-1;
        Flight(ItemStack stack){
            this.stack=stack.copy();
            for(int i=0;i<36;i++)counts[i]=count(i);
        }
        int count(int i){
            var s=MinecraftClient.getInstance().player.getInventory().getStack(i);
            return ItemStack.areItemsAndComponentsEqual(stack,s)?s.getCount():0;
        }
        void resolve(){
            if(dest>=0)return;
            for(int i=0;i<36;i++)if(count(i)>counts[i]){dest=i;return;}
        }
    }
    private static final Deque<Flight> flights=new ArrayDeque<>();
    private static UUID collector;
    static void pickup(ItemStack stack){
        if(!Config.get("flightloot")||stack.isEmpty())return;
        var id=MinecraftClient.getInstance().player.getUuid();
        if(!id.equals(collector))flights.clear();
        collector=id;
        if(flights.size()>=16)flights.removeFirst();
        flights.addLast(new Flight(stack));
    }
    static void render(DrawContext g,MinecraftClient mc,int w,int h){
        if(!Config.get("flightloot")||!mc.player.getUuid().equals(collector)||mc.currentScreen!=null){flights.clear();return;}
        long now=System.nanoTime();
        for(var it=flights.iterator();it.hasNext();){
            var f=it.next();
            float t=(now-f.start)/(Config.setting("flightloot","duration")*1e6f);
            if(t>=1){it.remove();continue;}
            f.resolve();
            boolean bag=f.dest<0||f.dest>8;
            int x0=w/2,y0=h/2+20,x1=bag?min(w-12,w/2+108):x0+(f.dest-4)*20,y1=h-11;
            float u=t*t*(3-2*t);
            float lift=(float)sin(PI*u);
            float x=x0+(x1-x0)*u+(x1<x0?-28:28)*lift,y=y0+(y1-y0)*u-24*lift;
            int color=Config.uiAccent()&0xffffff;
            if(bag)Ui.symbol(g,22,x1-4,y1-4,8,0xff000000|color);
            for(int k=1;k<=10;k++){
                double v=max(0,u-k*.014);
                int px=(int)(x0+(x1-x0)*v+(x1<x0?-28:28)*sin(PI*v)),py=(int)(y0+(y1-y0)*v-24*sin(PI*v));
                Ui.rrect(g,px-2,py-2,4,4,2,((11-k)*11<<24)|color);
            }
            float scale=.45f+.62f*lift;
            var m=g.getMatrices();m.pushMatrix();m.translate(x,y);m.scale(scale,scale);
            Ui.rrect(g,-10,-10,20,20,10,0xce121124);
            Ui.ring(g,-10,-10,20,20,10,0xc0000000|color);
            g.drawItem(f.stack,-8,-8);m.popMatrix();
        }
    }
}
