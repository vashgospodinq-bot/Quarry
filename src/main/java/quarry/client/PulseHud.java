package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.scoreboard.*;
import net.minecraft.text.Text;
import static java.lang.Math.*;

public final class PulseHud {
    private static final ArrayDeque<String> fights=new ArrayDeque<>();
    private static final int[] graph=new int[32];
    private static Object session;
    private static long hitTime;
    private static double bearing;
    private static int samples;
    private static DrawContext hearts,food,xp;
    private static ScoreboardObjective sidebar;
    private static DrawContext board;
    static void record(String summary){
        if(!Config.get("fightlog"))return;
        fights.addFirst("#"+(Report.rounds+1)+"  "+summary);
        if(fights.size()>12)fights.removeLast();
    }
    static String history(){
        if(!Config.get("fightlog"))return "Включи Fight History · .fightlog on";
        return fights.isEmpty()?"Нет завершённых боёв за сессию":String.join("\n",fights);
    }
    static void tick(MinecraftClient mc){
        if(session!=mc.getNetworkHandler()){
            session=mc.getNetworkHandler();hitTime=0;samples=0;Arrays.fill(graph,0);fights.clear();
            hearts=food=xp=board=null;sidebar=null;
        }
        if(mc.player!=null&&!mc.isPaused()&&++samples%5==0){
            System.arraycopy(graph,1,graph,0,31);
            graph[31]=Combat.combo;
        }
    }
    public static void damage(EntityDamageS2CPacket packet){
        var mc=MinecraftClient.getInstance();var p=mc.player;
        if(p==null||mc.world==null||(!Config.get("hitbearing")&&!Config.get("anatomy"))||packet.entityId()!=p.getId())return;
        var e=mc.world.getEntityById(packet.sourceCauseId());
        if(e==null)e=mc.world.getEntityById(packet.sourceDirectId());
        var pos=packet.sourcePosition().orElse(null);
        if(pos==null&&(e==null||e==p))return;
        double dx=(pos==null?e.getX():pos.x)-p.getX(),dz=(pos==null?e.getZ():pos.z)-p.getZ();
        if(dx*dx+dz*dz<.001)return;
        bearing=atan2(-dx,dz);Ledger.hit(bearing);hitTime=System.nanoTime();
    }
    public static boolean life(DrawContext g){if(!Config.get("liquidlife"))return false;hearts=g;return true;}
    public static boolean hunger(DrawContext g){if(!Config.get("foodmeter"))return false;food=g;return true;}
    public static boolean progress(DrawContext g){if(!Config.get("xpflow"))return false;xp=g;return true;}
    public static boolean score(DrawContext g,ScoreboardObjective o){
        if(!Config.get("scorestyle")||o==null)return false;
        board=g;sidebar=o;return true;
    }
    public static void chat(DrawContext g,int width,int lines,double scale){
        var mc=MinecraftClient.getInstance();
        if(!Config.get("liquidchat")||!(mc.currentScreen instanceof ChatScreen))return;
        int h=g.getScaledWindowHeight(),w=min(g.getScaledWindowWidth()-8,width+10);
        int height=min(h-53,(int)ceil(lines*9*scale)+10);
        if(height>8){
            LiquidUI.lens(g,2,h-36-height,w,height,8,0xc8151a2d);
            Ui.themeBand(g,8,h-38,w-12,1,0,Config.theme(),.8F);
        }
        LiquidUI.lens(g,2,h-17,g.getScaledWindowWidth()-4,16,6,0xdf131828);
    }
    public static void inventory(DrawContext g,int x,int y,int w,int h,int mx,int my){
        int tint=Config.uiAccent()&0xffffff;
        Ui.rrect(g,x,y,w,h,10,0xf8111422);
        LiquidUI.lens(g,x,y,w,h,10,0xd716192b);
        Ui.ring(g,x,y,w,h,10,0x98000000|tint);
        Ui.rrect(g,x+26,y+7,50,70,7,0x60000000|tint);
        Ui.ring(g,x+26,y+7,50,70,7,0x33ffffff);
        Ui.themeBand(g,x+34,y+74,34,1,0,Config.theme(),.8F);
        CosmeticsPreview.draw(g,x+26,y+7,x+76,y+76,
            (float)atan((x+51-mx)/65.0)*25,(float)atan((my-y-34)/70.0)*12);
        var font=MinecraftClient.getInstance().textRenderer;
        String label=Text.translatable("container.crafting").getString();
        Ui.draw(g,font,Ui.trim(font,label,66),x+98,y+7,0xffe5e6fc,false);
        Ui.rrect(g,x+96,y+16,40,40,5,0x32000000|tint);
        for(int i=0;i<4;i++)Ui.fill(g,x+139+i,y+32+i,x+140+i,y+40-i,0xff000000|tint);
        Ui.ring(g,x+151,y+25,22,22,5,0xb0000000|tint);
        Ui.themeBand(g,x+9,y+80,w-18,1,0,Config.theme(),.65F);
        Ui.rrect(g,x+5,y+139,w-10,23,6,0x44000000|tint);
    }
    private static void compass(DrawContext g,MinecraftClient mc,int w,int h){
        if(!Config.get("hitbearing")||hitTime==0)return;
        double age=(System.nanoTime()-hitTime)*1e-9;
        if(age>1.35)return;
        double a=bearing-toRadians(mc.player.getYaw());
        int radius=min(Config.setting("hitbearing","radius"),min(w,h)/2-10);
        for(int i=-14;i<=14;i++){
            double q=a+i*.031;
            int x=w/2+(int)round(sin(q)*radius),y=h/2-(int)round(cos(q)*radius);
            int k=(int)(255*(1-age/1.35)*(1-abs(i)/16.));
            Ui.rrect(g,x-2,y-2,4,4,2,k<<24|0xff506d);
        }
        for(int i=0;i<6;i++){
            int x=w/2+(int)round(sin(a)*(radius+3+i)),y=h/2-(int)round(cos(a)*(radius+3+i));
            g.fill(x-1,y-1,x+1,y+1,(int)(255*(1-age/1.35))<<24|0xffc4c4);
        }
    }
    static void draw(DrawContext g,MinecraftClient mc,int w,int h){
        compass(g,mc,w,h);
        var p=mc.player;
        int mid=w/2,y=h-40;
        boolean editing=Hud.editing();
        if(hearts==g||editing&&Config.get("liquidlife")){
            int x=mid-91;
            Hud.widget("hearts",x,y,81,10,()->{
                LiquidUI.lens(g,x,y,81,10,5,0xe3231025);
                float fraction=clamp(p.getHealth()/max(1F,p.getMaxHealth()),0F,1F);
                double phase=System.nanoTime()*1e-9*(fraction<.3?9:4);
                int ink=Ui.lerp(0xffff315b,0xffff93ae,(float)(.27+.26*sin(phase)));
                for(int i=0;i<10;i++){
                    int u=x+2+i*8;
                    g.fill(u,y+2,u+6,y+8,0x44ffffff);
                    float fill=clamp(fraction*10-i,0F,1F);
                    if(fill>0){
                        int len=max(1,round(fill*6));
                        g.fill(u,y+3,u+len,y+6,ink);
                        if(len>1)g.fill(u+1,y+6,u+min(5,len),y+7,ink);
                        if(len>2)g.fill(u+2,y+7,u+min(4,len),y+8,ink);
                        g.fill(u,y+2,u+min(2,len),y+3,0xffffced9);
                        if(len>3)g.fill(u+3,y+2,u+len,y+3,ink);
                    }
                }
                if(p.getAbsorptionAmount()>0)g.fill(x+1,y,x+1+min(79,round(p.getAbsorptionAmount()*4)),y+2,0xffffd06e);
            });
        }
        if(food==g||editing&&Config.get("foodmeter")){
            int x=mid+10;
            Hud.widget("hunger",x,y,81,10,()->{
                var hunger=p.getHungerManager();
                LiquidUI.panel(g,x,y,81,10,5,0xe4231421);
                for(int i=0;i<10;i++){
                    int u=x+74-8*i,n=clamp(hunger.getFoodLevel()-i*2,0,2);
                    Ui.rrect(g,u,y+2,6,6,2,0x43ffffff);
                    if(n>0)Ui.rrect(g,u,y+2,n*3,6,2,Ui.lerp(0xffff934d,0xffffd88a,i/10F));
                }
                int sat=round(hunger.getSaturationLevel()*3.95F);
                if(sat>0)g.fill(x+80-sat,y+8,x+80,y+9,0xffb6ff8b);
            });
        }
        if(xp==g||editing&&Config.get("xpflow")){
            int x=mid-91,top=h-29;
            Hud.widget("xpwave",x,top,182,5,()->{
                Ui.rrect(g,x,top,182,5,2,0xcd0c1123);
                int len=clamp(round(180*p.experienceProgress),0,180);
                double phase=System.nanoTime()*5e-9;
                for(int i=0;i<len;i++){
                    int rise=(int)round(1+sin(phase-i*.14));
                    g.fill(x+1+i,top+2-rise,x+2+i,top+5,Ui.lerp(Config.uiAccent(),0xff89ffdb,i/180F));
                }
            });
        }
        if(Config.get("hud_chainplot")&&(editing||Arrays.stream(graph).anyMatch(v->v>0))){
            int x=w-115,top=h/2+39;
            Hud.widget("chainplot",x,top,108,42,()->{
                Hud.card(x,top,108,42,8);
                Ui.draw(g,mc.textRenderer,"Combo  ×"+Combat.combo,x+6,top+5,-1,false);
                int peak=max(4,Arrays.stream(graph).max().orElse(0));
                for(int i=0;i<32;i++){
                    int n=editing&&peak==4&&graph[i]==0?(i/4)%5:graph[i];
                    int u=x+6+i*3;
                    g.fill(u,top+36-18*n/peak,u+2,top+37,Ui.lerp(Config.uiAccent(),Config.uiAccent2(),i/31F));
                }
            });
        }
        if(board==g&&sidebar!=null)sidebar(g,mc,w,h,sidebar);
        hearts=food=xp=board=null;sidebar=null;
    }
    private static void sidebar(DrawContext g,MinecraftClient mc,int w,int h,ScoreboardObjective o){
        var scoreboard=o.getScoreboard();
        var rows=scoreboard.getScoreboardEntries(o).stream().filter(e->!e.hidden())
            .sorted(Comparator.comparingInt(ScoreboardEntry::value).reversed().thenComparing(ScoreboardEntry::owner,String.CASE_INSENSITIVE_ORDER))
            .limit(15).toList();
        int mode=Config.setting("scorestyle","mode"),step=mode==1?10:12;
        boolean scores=Config.setting("scorestyle","scores")==1;
        int width=min(Config.setting("scorestyle","width"),w/2),height=24+rows.size()*step,x=w-width-5,y=(h-height)/2;
        Hud.widget("scoreboard",x,y,width,height,()->{
            if(mode==0)LiquidUI.lens(g,x,y,width,height,9,0xcb131729);
            else Hud.card(x,y,width,height,mode==1?5:9);
            if(mode==2)Ui.themeBand(g,x+2,y+6,2,height-12,1,Config.theme(),.9F);
            Ui.themeBand(g,x+6,y+17,width-12,1,0,Config.theme(),.9F);
            var font=mc.textRenderer;
            var title=net.minecraft.util.Language.getInstance().reorder(font.trimToWidth(o.getDisplayName(),width-12));
            g.drawTextWithShadow(font,title,x+(width-font.getWidth(title))/2,y+5,-1);
            int v=y+21;
            for(var row:rows){
                var team=scoreboard.getScoreHolderTeam(row.owner());
                var name=Team.decorateName(team,row.name());
                if(mode==2 && ((v-y-21)/step)%2==0)Ui.rrect(g,x+5,v-1,width-10,10,3,0x12ffffff);
                String score=scores?Integer.toString(row.value()):"";
                int right=x+width-6-font.getWidth(score);
                g.drawTextWithShadow(font,net.minecraft.util.Language.getInstance().reorder(font.trimToWidth(name,max(1,right-x-10))),x+6,v,-1);
                Ui.draw(g,font,score,right,v,Config.uiAccent(),false);
                v+=step;
            }
        });
    }
}
