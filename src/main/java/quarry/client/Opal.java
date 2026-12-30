package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Items;
import static java.lang.Math.*;

/** Indicators are driven by client observations only. No input or inventory changes. */
final class Opal {
    private static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final Map<Object,Integer> durations=new HashMap<>();
    private static UUID owner;
    private static int age;
    private static long readyAt;
    private static boolean swinging;
    private static final Smooth danger=new Smooth();
    private static void card(DrawContext g,int x,int y,int w,int h,int color){
        if(Look.id()>=8)Look.panel(g,x,y,w,h,min(7,Look.radius()),224,.38f);
        else {
            Ui.rrect(g,x,y,w,h,6,Look.surface(0xe4101221));
            Ui.ring(g,x,y,w,h,6,0x46000000|(color&0xffffff));
        }
    }
    private static void liquid(DrawContext g,int x,int y,int w,float amount,int color){
        Ui.rrect(g,x,y,w,3,1,0x40ffffff);
        int pixels=round(w*clamp(amount,0f,1f));
        if(pixels<1)return;
        Ui.rrect(g,x,y,pixels,3,1,color);
        Ui.fill(g,x+pixels-1,y,x+pixels,y+3,-1);
        if(pixels>5){
            int u=(int)((System.nanoTime()%1700000000L)/1700000000.0*(pixels-3));
            Ui.fill(g,x+u+1,y+1,x+u+3,y+2,0xafffffff);
        }
    }
    static void render(DrawContext g,MinecraftClient mc){
        var p=mc.player;
        if(p==null||mc.currentScreen!=null||!p.isAlive()||p.isSpectator())return;
        if(!p.getUuid().equals(owner)||age>p.age){
            durations.clear();danger.snap(0);owner=p.getUuid();swinging=false;readyAt=0;
        }
        age=p.age;
        int w=g.getScaledWindowWidth(),h=g.getScaledWindowHeight(),cx=w/2,cy=h/2;
        int accent=Look.accent(Config.uiAccent());
        var tr=mc.textRenderer;
        var main=p.getMainHandStack();
        var off=p.getOffHandStack();
        if(Config.get("opalattack")&&mc.options.getPerspective().isFirstPerson()){
            float progress=clamp(p.getAttackCooldownProgress(0),0f,1f);
            long now=System.nanoTime();
            if(progress<.995f)swinging=true;
            else if(swinging){readyAt=now;swinging=false;}
            float opacity=progress<.995f?1:clamp(1-(now-readyAt)/220000000f,0f,1f);
            if(opacity>0){
                int d=8+round(10*(1-progress)*(1-progress));
                int color=((int)(255*opacity)<<24)|(Ui.lerp(accent,-1,progress*progress)&0xffffff);
                for(int sign:new int[]{-1,1})for(int i=-2;i<=2;i++){
                    int x=cx+sign*(d+abs(i));
                    Ui.fill(g,x-1,cy+i,x+2,cy+i+1,((int)(72*opacity)<<24)|(accent&0xffffff));
                    Ui.fill(g,x,cy+i,x+1,cy+i+1,color);
                }
            }
        }
        if(Config.get("opalshield")&&(main.isOf(Items.SHIELD)||off.isOf(Items.SHIELD))){
            float left=p.getItemCooldownManager().getCooldownProgress(main.isOf(Items.SHIELD)?main:off,0);
            if(left>0||p.isBlocking()){
                Ui.rrect(g,cx-19,cy+21,38,7,3,0xcf080e19);
                liquid(g,cx-17,cy+23,34,1-left,left==0?0xff76f4c4:Ui.lerp(accent,0xffff8577,left));
            }
        }
        if(Config.get("opaltotem")){
            boolean risk=p.getHealth()+p.getAbsorptionAmount()<=p.getMaxHealth()*.4f
                &&!main.isOf(Items.TOTEM_OF_UNDYING)&&!off.isOf(Items.TOTEM_OF_UNDYING)&&!p.isCreative();
            float a=danger.to(risk?1:0,13);
            if(a>.02f){
                int y=cy-48+round((1-a)*6);
                String label=p.getInventory().count(Items.TOTEM_OF_UNDYING)>0?"тотем в рюкзаке":"нет тотема";
                int width=Ui.w(tr,label)+20;
                float prev=Ui.GA;Ui.GA*=a;
                card(g,cx-width/2,y,width,17,0xffff886d);
                Ui.draw(g,tr,label,cx-width/2+10,y+5,Ui.lerp(0xffff897c,0xffffe9b1,(float)(.5+.5*sin(System.nanoTime()*7e-9))),false);
                Ui.GA=prev;
            }
        }
        int bottom=h-64;
        if(Config.get("opalfood")){
            var food=main.get(DataComponentTypes.FOOD);
            if(food==null)food=off.get(DataComponentTypes.FOOD);
            if(food!=null){
                var hunger=p.getHungerManager();
                int gain=min(20-hunger.getFoodLevel(),food.nutrition());
                float sat=min(food.saturation(),max(0,hunger.getFoodLevel()+gain-hunger.getSaturationLevel()));
                String label=String.format(Locale.ROOT,"еда +%d   насыщение +%.1f",gain,sat);
                int width=Ui.w(tr,label)+16,x=cx-width/2;
                card(g,x,bottom,width,19,0xffffbc77);
                Ui.draw(g,tr,label,x+8,bottom+4,0xffffe3b7,false);
                liquid(g,x+8,bottom+14,width-16,gain/(float)max(1,food.nutrition()),0xffffb867);
                bottom-=32;
            }else bottom-=12;
        }else bottom-=12;
        if(Config.get("opalarmor")){
            int n=0;
            for(var slot:SLOTS){
                var stack=p.getEquippedStack(slot);
                if(!stack.isDamageable())continue;
                float health=1-stack.getDamage()/(float)stack.getMaxDamage();
                if(health>.15f)continue;
                int x=w-33-n++*30;
                int dangerColor=health<=.05f?0xffff6166:0xffffbe70;
                card(g,x,bottom,28,30,dangerColor);
                g.drawItem(stack,x+6,bottom+2);
                for(int i=0;i<11;i++){
                    int u=x+20-i/2+(i%5<2?1:-1);
                    Ui.fill(g,u,bottom+4+i,u+2,bottom+5+i,dangerColor);
                }
                String label=max(1,round(health*100))+"%";
                Ui.draw(g,tr,label,x+(28-Ui.w(tr,label))/2,bottom+19,dangerColor,false);
            }
        }
        if(Config.get("opalbrew"))timeline(g,mc,w,h,bottom);
        else durations.clear();
    }
    private static void timeline(DrawContext g,MinecraftClient mc,int w,int h,int bottom){
        var effects=new ArrayList<>(mc.player.getStatusEffects());
        effects.removeIf(e->e.isInfinite()||e.getDuration()<=0||!e.shouldShowIcon());
        effects.sort(Comparator.comparingInt(StatusEffectInstance::getDuration));
        Set<Object> active=new HashSet<>();
        int count=0;
        for(var effect:effects){
            var type=effect.getEffectType();
            int ticks=effect.getDuration();
            active.add(type);
            int total=durations.merge(type,ticks,Math::max);
            if(count>=5||bottom-24-20*count<max(34,h/4))continue;
            int y=bottom-24-20*count++,x=w-114;
            int color=Ui.lerp(0xff000000|type.value().getColor(),-1,.32f);
            int seconds=(ticks+19)/20;
            String time=String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
            var tr=mc.textRenderer;
            int right=x+102-Ui.w(tr,time);
            card(g,x,y,108,19,color);
            Ui.draw(g,tr,Ui.trim(tr,type.value().getName().getString(),right-x-10),x+6,y+3,-1,false);
            Ui.draw(g,tr,time,right,y+3,seconds<=5?0xffff8877:color,false);
            liquid(g,x+6,y+13,96,ticks/(float)total,color);
        }
        durations.keySet().retainAll(active);
    }
}
