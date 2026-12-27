package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import net.minecraft.sound.SoundEvent;
import static java.lang.Math.*;

final class Ledger {
    private static Object world;
    private static int clock,damageAt=-200,last=-300,end=-300,flash=-300,thunder=-1,distance,seed=-1,shots,capture,ready,kills;
    private static double direction;
    private static float focus;
    private static int tint,nextTint,blend;
    private static final int[] COLORS={0x9baed8,0x9fcfff,0xffab65,0x6aca94,0x4ca8f1,0xbb9ce8};
    private record Event(int at,int kind){}
    private static final Deque<Event> history=new ArrayDeque<>();
    private static final ItemStack[] old=new ItemStack[41];
    private static final int[] heat=new int[41];
    private static String summary="";
    private static long summaryAt;
    static void leaving(){
        if(!Config.get("exitstats")||Report.time<20)return;
        summaryAt=System.nanoTime();
        summary=Report.time/1200+" мин  ·  Удары "+Report.hits+"  ·  Победы "+Report.kills+"  ·  Комбо ×"+Report.combo+"  ·  Тотемы "+Report.pops;
    }
    static void recap(MinecraftClient mc,DrawContext g,int width,int height){
        if(summary.isEmpty()||!Config.get("exitstats")||mc.world!=null||height<135)return;
        double age=(System.nanoTime()-summaryAt)*1e-9;
        if(age>9){summary="";return;}
        int w=Math.min(width-12,284),y=6-(int)(Math.max(0,age-8.65)*110);
        Petal.shell(g,(width-w)/2,y,w,30,12,Config.uiAccent(),238);
        g.drawCenteredTextWithShadow(mc.textRenderer,"Quarry  /  Итоги сессии",width/2,y+5,0xffd5c7ff);
        g.drawCenteredTextWithShadow(mc.textRenderer,Ui.trim(mc.textRenderer,summary,w-16),width/2,y+17,-1);
    }
    static boolean fighting(){return clock-last<160;}
    static float decor(){return 1-.76F*focus;}
    static double growth(){return Config.get("evooutfit")&&fighting()?min(1,Combat.combo*.15+.16):0;}
    static void event(int kind){
        if(!fighting())history.clear();
        if(history.size()>=32)history.removeFirst();
        history.add(new Event(clock,kind));last=clock;
    }
    static void hit(double a){direction=a;damageAt=clock;}
    static void lightning(int id,double x,double y,double z){
        if(!Config.get("stormrange")||id==seed)return;
        seed=id;distance=(int)round(sqrt(x*x+y*y+z*z));flash=clock;
        thunder=clock+max(1,(int)round(distance*20/343.));
    }
    static void biome(boolean first){
        tint=blend==0?nextTint:Ui.lerp(nextTint,tint,blend/80F);
        nextTint=COLORS[Scenes.zone()];blend=first?0:80;
        if(!first)memory();
    }
    private static void memory(){
        if(Config.get("qmemories")&&!Config.get("streamer")&&clock>=ready&&shots<12)capture=clock+12;
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(mc.world!=world||p==null&&world!=null){
            world=mc.world;clock=shots=blend=capture=0;last=end=flash=damageAt=-300;thunder=seed=-1;
            history.clear();focus=0;ready=80;kills=Report.kills;
            Arrays.fill(old,null);Arrays.fill(heat,-100);
            if(p==null||world==null)return;
        }
        if(mc.isPaused()||p==null||world==null)return;
        clock++;
        if(clock-last==160){end=clock;FieldLife.finish();}
        focus+=((Config.get("battlecalm")&&fighting()?1:0)-focus)*.17F;
        if(blend>0)blend--;
        if(clock==thunder&&Config.get("stormrange")&&Config.get("branchstorm")){
            mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvent.of(Identifier.of("minecraft","entity.lightning_bolt.thunder")),.94F,.32F));
        }
        if(kills<Report.kills)memory();
        kills=Report.kills;
        if(capture>0&&(!Config.get("qmemories")||Config.get("streamer")||mc.currentScreen!=null))capture=0;
        if(clock==capture&&mc.currentScreen==null&&Config.get("qmemories")&&!Config.get("streamer")){
            shots++;ready=clock+900;
            ScreenshotRecorder.saveScreenshot(mc.runDirectory,mc.getFramebuffer(),msg->mc.execute(()->{
                if(mc.world==world)Hud.notice(msg.getString());
            }));
        }
        if(Config.get("stormrange")&&mc.world.isThundering()&&clock%3==0){
            for(var e:mc.world.getEntities())if(e instanceof net.minecraft.entity.LightningEntity){
                if(e.age<6&&mc.world.isSkyVisible(e.getBlockPos().up())){
                    int id=-e.getId()-2;
                    if(id!=seed){
                        lightning(id,e.getX()-p.getX(),e.getY()-p.getY(),e.getZ()-p.getZ());
                        thunder=-1;
                    }
                }
                break;
            }
        }
        if(Config.get("invheat")){
            var inv=p.getInventory();
            for(int i=0;i<min(old.length,inv.size());i++){
                var v=inv.getStack(i);
                if(old[i]!=null&&ItemStack.areEqual(v,old[i]))continue;
                if(old[i]!=null)heat[i]=clock;
                old[i]=v.copy();
            }
        }else if(old[0]!=null)Arrays.fill(old,null);
    }
    static void slot(DrawContext g,Slot s){
        int i=s.getIndex();
        if(!Config.get("invheat")||i<0||i>=heat.length||s.inventory!=MinecraftClient.getInstance().player.getInventory())return;
        int age=clock-heat[i];
        if(age<75){
            int c=Ui.lerp(0xffff9951,0xff9976ff,age/75F);
            Ui.ring(g,s.x-1,s.y-1,18,18,4,(int)(240*(1-age/75F))<<24|(c&0xffffff));
        }
    }
    static void inspect(DrawContext g,ItemStack stack,int x,int y){
        if(stack==null||stack.isEmpty()||!Config.get("itemstage"))return;
        var tr=MinecraftClient.getInstance().textRenderer;
        int c=Config.uiAccent();
        Petal.shell(g,x,y,104,96,13,c,245);
        Ui.ring(g,x+26,y+7,52,52,26,0x44ffffff);
        var mat=g.getMatrices();mat.pushMatrix();
        double a=System.nanoTime()*1.7e-9;
        mat.translate(x+52F,y+33F+(float)sin(a)*2);
        mat.scale(2.35F*(float)(.7+.3*cos(a)),2.35F);
        g.drawItem(stack,-8,-8);mat.popMatrix();
        Ui.text(g,tr,Ui.trim(tr,stack.getName().getString(),108),x+7,y+65,-1,.81F,true,false);
        String data=stack.isDamageable()? (stack.getMaxDamage()-stack.getDamage())+" / "+stack.getMaxDamage():"×"+stack.getCount()+" / "+stack.getMaxCount();
        Ui.text(g,tr,data,x+7,y+80,Ui.lerp(c,-1,.65F),.83F,false,false);
    }
    static void hud(DrawContext g,MinecraftClient mc,int w,int h){
        if(mc.currentScreen!=null)return;
        var p=mc.player;var tr=mc.textRenderer;
        int x=w/2,y=h/2,ink=Config.uiAccent();
        if(Config.get("biomefade")&&nextTint!=0){
            int c=Ui.lerp(nextTint,tint,blend/80F)&0xffffff;
            int haze=(int)(26*sin(PI*blend/80.));
            if(haze>0)g.fillGradient(0,h/4,w,h,(haze<<24)|c,c);
            g.fillGradient(0,0,w,h,0x16000000|c,0x03000000|c);
            g.fillGradient(0,h*2/3,w,h,c,0x1b000000|c);
        }
        if(Config.get("stormrange")&&clock-flash<66)
            g.drawCenteredTextWithShadow(tr,"⚡ "+distance+" м   ·   "+(thunder<0?"~"+round(distance*1000/343.)+" мс":thunder>clock?"~"+(thunder-clock)*50+" мс":"Гром"),x,51,0xffd7eaff);
        if(Config.get("anatomy")&&clock-damageAt<45){
            int cx=x-58,cy=y-6;
            Ui.rrect(g,cx-4,cy-10,8,8,2,0xe0ffe4ee);
            Ui.rrect(g,cx-5,cy,10,11,2,0xdebab9d3);
            for(int s=-1;s<=1;s+=2){
                Ui.rrect(g,cx+s*7-1,cy,3,10,1,0xdab8bbdc);
                Ui.rrect(g,cx+s*3-2,cy+11,4,9,1,0xdab8bbdc);
            }
            double a=direction-toRadians(p.getYaw());
            for(int i=-5;i<=5;i++){
                double u=a+i*.073;
                int l=cx-(int)round(18*sin(u)),m=cy+4-(int)round(19*cos(u));
                Ui.rrect(g,l-1,m-1,3,3,1,0xffff597c);
            }
        }
        if(Config.get("shieldvision")){
            var shield=p.getMainHandStack().isOf(Items.SHIELD)?p.getMainHandStack():p.getOffHandStack();
            if(shield.isOf(Items.SHIELD)&&shield.isDamageable()){
                int l=x+48,m=y-7;
                float wear=shield.getDamage()/(float)shield.getMaxDamage();
                int color=Ui.lerp(0xff85fbd8,0xffff5876,wear);
                for(int i=0;i<17;i++){int r=min(7,17-i);g.fill(l-r,m+i,l+r,m+i+1,color);}
                for(int i=0;i<wear*16;i++){int u=l+(int)(sin(i*1.4)*2);g.fill(u-1,m+i,u+2,m+i+1,0xff282334);}
                Ui.text(g,tr,round(100*(1-wear))+"%",l-8,m+20,color,.72F,true,false);
            }
        }
        if(Config.get("fightline")&&clock-end<115&&!history.isEmpty()){
            int v=h-78;Petal.shell(g,x-84,v,168,27,12,ink,235);
            int first=history.getFirst().at;
            g.fill(x-72,v+13,x+73,v+14,0x67ffffff);
            for(var e:history){
                int dx=x-72+144*(e.at-first)/max(1,last-first);
                if(dx>x-72+(clock-end)*12)break;
                int top=e.kind==0?v+5:v+12;
                Ui.rrect(g,dx-1,top,3,10,1,e.kind==0?0xff68e5bc:e.kind==1?0xffff6789:0xffffd375);
            }
        }
        if(Config.get("contextbar")){
            String line=p.isGliding()?"ПОЛЁТ   "+round(p.getVelocity().length()*20)+" м/с"+(Config.get("streamer")?"":"    Y "+p.getBlockY()):
              fighting()?"БОЙ    ×"+Combat.combo+"    "+Report.hits+" ударов":Info.biome(mc)+"    ·    "+Info.direction(mc);
            line=Ui.trim(tr,line,min(w/2,158));int len=Ui.w(tr,line);
            int l=x-len/2-8,v=h-57;
            Ui.rrect(g,l,v,len+16,15,7,0xcd0c0d17);Ui.draw(g,tr,line,l+8,v+4,-1,false);
        }
        if(Config.get("airbubbles")&&p.isSubmergedInWater()){
            double left=clamp(p.getAir()/(double)max(1,p.getMaxAir()),0.,1.);
            double t=System.nanoTime()*1e-9;
            for(int j=0;j<8+(1-left)*22;j++){
                int v=(int)((j*67+t*(14+3*(j%6)))%h),r=2+j%4;
                int l=(int)(10+j*37%(max(1,w/7))+6*sin(t+j));
                Ui.ring(g,j%2==0?l:w-l-2*r,h-v,2*r,2*r,r,0x88c5edff);
            }
            Ui.text(g,tr,"O₂ "+round(100*left)+"%",x+48,y+38,left<.25?0xffff7d87:0xffacf2ff,.86F,true,false);
        }
        if(Config.get("itemstage")&&org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),73)==1)
            inspect(g,p.getMainHandStack(),w-112,max(2,y-48));
    }
}
