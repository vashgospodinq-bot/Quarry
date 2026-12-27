package quarry.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;

final class TargetStrip {
    private static final EquipmentSlot[] PIECES={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static java.util.UUID observed;
    private static int totems;
    private static long flashL,flashR,seen;
    private static boolean gear(LivingEntity p){
        if(p==null||Config.setting("hud_target","gear")==0)return false;
        if(!p.getMainHandStack().isEmpty()||!p.getOffHandStack().isEmpty())return true;
        for(var slot:PIECES)if(!p.getEquippedStack(slot).isEmpty())return true;
        return false;
    }
    private static boolean activity(LivingEntity p){
        return p!=null&&Config.setting("hud_target","activity")==1&&
            (p.isUsingItem()||p.isGliding()||p.isBlocking()||p.isSwimming()||p.getHandSwingProgress(1F)>.01F);
    }
    static int height(LivingEntity p){return 42+(gear(p)?21:0)+(activity(p)?14:0);}
    static boolean activeLeft(boolean rightMain,boolean off){return rightMain==off;}
    static String action(LivingEntity p){
        if(p.isUsingItem()){
            ItemStack v=p.getActiveItem();
            if(v.isOf(Items.ENCHANTED_GOLDEN_APPLE))return "Ест зачарованное яблоко";
            if(v.isOf(Items.GOLDEN_APPLE))return "Ест золотое яблоко";
            if(v.isOf(Items.BOW))return p.getItemUseTime()>=20?"Лук натянут":"Натягивает лук";
            if(v.isOf(Items.CROSSBOW))return "Заряжает арбалет";
            if(v.isOf(Items.SHIELD))return p.isBlocking()?"Блокирует щитом":"Поднимает щит";
            if(v.isOf(Items.TRIDENT))return "Готовит бросок трезубца";
            if(v.isOf(Items.POTION))return "Пьёт зелье";
            if(v.isOf(Items.MILK_BUCKET))return "Пьёт молоко";
            if(v.isOf(Items.HONEY_BOTTLE))return "Пьёт мёд";
            if(v.contains(DataComponentTypes.FOOD))return "Ест · "+v.getName().getString();
            return "Использует "+v.getName().getString();
        }
        if(p.isGliding())return "Летит на элитрах";
        if(p.isSwimming())return "Плывёт";
        if(p.getHandSwingProgress(1F)>.01F)return "Взмах рукой";
        if(p.isSneaking())return "Крадётся";
        if(p.isSprinting())return "Бежит";
        return p.getVelocity().horizontalLengthSquared()>.003?"Идёт":"В покое";
    }
    static void draw(DrawContext g,TextRenderer tr,LivingEntity p,int x,int y,int ink){
        int top=y+42;
        boolean right=p.getMainArm()==Arm.RIGHT;
        boolean left=activeLeft(right,p.getActiveHand()==Hand.OFF_HAND);
        long now=System.nanoTime()/1000000L;
        boolean ready=p.isUsingItem()&&p.getActiveItem().isOf(Items.BOW)&&p.getItemUseTime()>=20;
        if(gear(p)){
            ItemStack l=right?p.getOffHandStack():p.getMainHandStack(),r=right?p.getMainHandStack():p.getOffHandStack();
            int mask=(l.isOf(Items.TOTEM_OF_UNDYING)?1:0)|(r.isOf(Items.TOTEM_OF_UNDYING)?2:0);
            if(!p.getUuid().equals(observed)||now-seen>500){observed=p.getUuid();totems=mask;flashL=flashR=now;}
            if((mask&~totems&1)!=0)flashL=now+950;
            if((mask&~totems&2)!=0)flashR=now+950;
            seen=now;totems=mask;
            slot(g,x+7,top,l,p.isUsingItem()&&left||now<flashL,now<flashL?0xffffcf47:ink);
            for(int i=0;i<4;i++)slot(g,x+35+i*20,top,p.getEquippedStack(PIECES[i]),false,ink);
            slot(g,x+124,top,r,p.isUsingItem()&&!left||now<flashR,now<flashR?0xffffcf47:ink);
            top+=21;
        }
        if(!activity(p))return;
        ItemStack active=p.getActiveItem();
        int color=ready?Ui.lerp(0xffff715e,-1,(float)(.35+.3*Math.sin(now*.012))):p.isUsingItem()?active.isOf(Items.ENCHANTED_GOLDEN_APPLE)?0xffdf8bff:active.isOf(Items.GOLDEN_APPLE)?0xffffd462:Ui.lerp(ink,-1,.42F):0xffadb7ca;
        Ui.rrect(g,x+8,top+3,5,5,2,color);
        int duration=p.isUsingItem()?active.isOf(Items.BOW)?20:active.isOf(Items.SHIELD)?0:active.getMaxUseTime(p):0;
        boolean timed=duration>0&&duration<=100;
        Ui.text(g,tr,Ui.trim(tr,action(p),timed?115:151),x+18,top+2,color,.81F,true,false);
        if(timed){
            float u=Math.clamp(p.getItemUseTime()/(float)duration,0F,1F);
            Ui.rrect(g,x+111,top+4,32,3,1,0x44ffffff);
            Ui.rrect(g,x+111,top+4,Math.round(32*u),3,1,color);
        }
    }
    private static void slot(DrawContext g,int x,int y,ItemStack item,boolean active,int ink){
        if(item.isEmpty())return;
        if(active){
            Ui.rrect(g,x,y,18,18,5,0x46000000|(ink&0xffffff));
            Ui.ring(g,x,y,18,18,5,Ui.lerp(ink,-1,.4F));
        }
        g.drawItem(item,x+1,y);
        if(item.isDamageable()){
            float f=1-item.getDamage()/(float)Math.max(1,item.getMaxDamage());
            Ui.rrect(g,x+2,y+16,15,2,1,0x58000000);
            Ui.rrect(g,x+2,y+16,Math.round(15*f),2,1,Ui.lerp(0xffff617d,0xff65e9bc,f));
        }
    }
}
