package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.*;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import static quarry.client.Gfx.line;
import static quarry.client.SystemCore.*;

final class SystemTools {
    private static final Map<String,Boolean> down=new HashMap<>();
    private static final List<BlockPos> deposits=new ArrayList<>();
    private static final String[] actions={"keypearl","windcharge","elytraswap","autoswap"};
    private static BlockPos last;
    private static int oldRadius;
    static void reset(){down.clear();deposits.clear();last=null;}
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(on("blockesp")){
            BlockPos here=p.getBlockPos();
            int r=(int)num("blockesp.radius");
            if(last==null||oldRadius!=r||p.age%20==0||last.getSquaredDistance(here)>9){
                deposits.clear();last=here;oldRadius=r;
                for(BlockPos b:BlockPos.iterate(here.add(-r,-r,-r),here.add(r,r,r))){
                    var state=mc.world.getBlockState(b);
                    if(state.isAir())continue;
                    String id=Registries.BLOCK.getId(state.getBlock()).getPath();
                    if(id.endsWith("_diamond_ore")||id.equals("diamond_ore")||id.equals("ancient_debris")||id.endsWith("emerald_ore")){
                        deposits.add(b.toImmutable());if(deposits.size()>=96)break;
                    }
                }
            }
        }else if(last!=null){deposits.clear();last=null;}
        if(mc.currentScreen!=null||!mc.isWindowFocused()||!p.isAlive()||p.isSpectator()||p.hasVehicle())return;
        if(on("spider")&&p.horizontalCollision&&!p.isSneaking()&&!p.isTouchingWater()&&mc.options.forwardKey.isPressed()){
            var v=p.getVelocity();p.setVelocity(v.x,.19,v.z);
        }
        if(on("speed")&&p.isOnGround()&&!p.isUsingItem()&&!p.isSneaking()&&!p.isTouchingWater()&&mc.options.forwardKey.isPressed()){
            var v=p.getVelocity();double speed=v.horizontalLength();
            if(speed>.02&&speed<.38){
                double mult=Math.min(num("speed.multiplier"),.38/speed);
                p.setVelocity(v.x*mult,v.y,v.z*mult);
            }
        }
        if(p.currentScreenHandler!=p.playerScreenHandler||!p.currentScreenHandler.getCursorStack().isEmpty()||p.isUsingItem())return;
        for(String id:actions){
            boolean pressed=on(id)&&held((int)num(id+".action_key"));
            if(Boolean.TRUE.equals(down.put(id,pressed))||!pressed)continue;
            if(id.equals("keypearl")||id.equals("windcharge"))use(mc,id.equals("keypearl")?Items.ENDER_PEARL:Items.WIND_CHARGE);
            else swap(mc,id.equals("elytraswap"));
            break;
        }
    }
    private static void use(MinecraftClient mc,Item item){
        var p=mc.player;var inv=p.getInventory();int old=inv.getSelectedSlot();
        if(p.getOffHandStack().isOf(item)){mc.interactionManager.interactItem(p,Hand.OFF_HAND);return;}
        for(int i=0;i<9;i++)if(inv.getStack(i).isOf(item)){
            try{inv.setSelectedSlot(i);mc.interactionManager.interactItem(p,Hand.MAIN_HAND);}
            finally{inv.setSelectedSlot(old);}
            return;
        }
        notice("Предмет нужен в хотбаре или второй руке");
    }
    private static void swap(MinecraftClient mc,boolean gear){
        var p=mc.player;var inv=p.getInventory();
        boolean flight=p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        boolean totem=p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
        for(int i=0;i<(gear?9:36);i++){
            var s=inv.getStack(i);
            if(gear){
                if(!(flight?Registries.ITEM.getId(s.getItem()).getPath().endsWith("_chestplate"):s.isOf(Items.ELYTRA)))continue;
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId,6,i,SlotActionType.SWAP,p);
            }else{
                if(!s.isOf(totem?Items.SHIELD:Items.TOTEM_OF_UNDYING))continue;
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId,i<9?i+36:i,40,SlotActionType.SWAP,p);
            }
            return;
        }
        notice(gear?"Помести элитры или нагрудник в хотбар":"Нужен щит или тотем");
    }
    static void draw(Vec3d cam){
        if(on("blockesp"))for(var b:deposits)wire(new Box(b).expand(.006).offset(cam.negate()),ink("blockesp.color"));
        if(on("hitboxtweaks")){
            var mc=MinecraftClient.getInstance();
            for(var p:mc.world.getPlayers())if(p!=mc.player&&!p.isSpectator()&&!p.isInvisible()&&p.squaredDistanceTo(mc.player)<2304)
                wire(p.getBoundingBox().offset(cam.negate()),ink("hitboxtweaks.color"));
        }
    }
    private static void wire(Box b,int color){
        for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit*=2)if((i&bit)==0){
            double x=(i&1)==0?b.minX:b.maxX,y=(i&2)==0?b.minY:b.maxY,z=(i&4)==0?b.minZ:b.maxZ;
            line(x,y,z,bit==1?b.maxX:x,bit==2?b.maxY:y,bit==4?b.maxZ:z,.009,.009,color,.83f,.83f);
        }
    }
}
