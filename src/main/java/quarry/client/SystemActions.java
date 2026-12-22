package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.*;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.*;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.MathHelper;
import static java.lang.Math.*;
import static quarry.client.SystemCore.*;

final class SystemActions {
    private static Object session;
    private static int previousTool=-1,tool=-1,shieldSlot=-1,axe=-1,totem=-1,hurt;
    private static ItemStack displaced=ItemStack.EMPTY;
    private static long nextClick,returnAxe,untap,unshift;
    private static boolean attack,search,walking;
    private static Slot lastSlot;
    private static final Set<String> names=new HashSet<>();
    private static boolean stopped;
    private static final Set<KeyBinding> simulated=new HashSet<>();
    private static int code(KeyBinding key){
        return net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(key).getCode();
    }
    private static void restore(MinecraftClient mc,KeyBinding key){
        int k=code(key);
        key.setPressed(k>=32&&k<=348&&mc.isWindowFocused()&&org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),k)==1);
        simulated.remove(key);
    }
    private static void press(KeyBinding key,boolean v){key.setPressed(v);simulated.add(key);}
    static void release(MinecraftClient mc){
        for(var k:List.copyOf(simulated))restore(mc,k);
        walking=false;untap=unshift=0;
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(p!=session){
            release(mc);session=p;previousTool=tool=shieldSlot=axe=totem=-1;
            displaced=ItemStack.EMPTY;hurt=0;nextClick=0;lastSlot=null;names.clear();
            SystemVisuals.reset();SystemPort.reset();SystemTools.reset();
        }
        if(p==null||mc.world==null||mc.interactionManager==null)return;
        SystemPort.tick(mc);SystemTools.tick(mc);
        SystemVisuals.tick(mc);
        if(on("pulse_tag")&&mc.getNetworkHandler()!=null&&p.age%20==0){
            var current=new HashSet<String>();
            for(var entry:mc.getNetworkHandler().getPlayerList())current.add(entry.getProfile().name());
            if(!names.isEmpty()&&Math.abs(names.size()-current.size())<10){
                if(yes("pulse_tag.login"))for(var n:current)if(!names.contains(n))notice("+ "+n);
                if(yes("pulse_tag.logout"))for(var n:names)if(!current.contains(n))notice("− "+n);
            }
            names.clear();names.addAll(current);
        }else if(!on("pulse_tag"))names.clear();
        long now=System.currentTimeMillis();
        var keys=mc.options;
        boolean stopping=on("emergencystop")&&held((int)num("emergencystop.stop_key"));
        if(stopping&&!stopped)p.setVelocity(0,num("emergencystop.change_y"),0);
        stopped=stopping;
        if(simulated.contains(keys.jumpKey))restore(mc,keys.jumpKey);
        if(untap!=0&&(now>=untap||!on("wtap"))){restore(mc,keys.forwardKey);untap=0;}
        if(unshift!=0&&(now>=unshift||!on("autoshifttap"))){restore(mc,keys.sneakKey);unshift=0;}
        boolean move=on("invmove")&&mc.isWindowFocused()&&((mc.currentScreen instanceof InventoryScreen&&yes("invmove.in_inventory"))||
                (mc.currentScreen instanceof GenericContainerScreen&&yes("invmove.in_gui")));
        if(move){
            for(var k:List.of(keys.forwardKey,keys.backKey,keys.leftKey,keys.rightKey,keys.jumpKey)){
                int key=code(k);
                if(key>=32&&key<=348)press(k,org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),key)==1);
            }
            walking=true;
        }else if(walking)release(mc);
        var inv=p.getInventory();
        if(shieldSlot>=0&&(now>=returnAxe||!on("shieldbreaker"))){
            if(inv.getSelectedSlot()==axe)inv.setSelectedSlot(shieldSlot);
            shieldSlot=axe=-1;
        }
        if(previousTool>=0&&(!on("autotool")||!keys.attackKey.isPressed()||!(mc.crosshairTarget instanceof BlockHitResult hit)||hit.getType()!=net.minecraft.util.hit.HitResult.Type.BLOCK)){
            if(inv.getSelectedSlot()==tool)inv.setSelectedSlot(previousTool);
            previousTool=tool=-1;
        }
        if(mc.currentScreen!=null||!mc.isWindowFocused()||p.isDead()||p.isSpectator()){
            if(!move)release(mc);
            if(mc.isWindowFocused()&&mc.currentScreen instanceof HandledScreen<?> screen&&screen.getScreenHandler()==p.currentScreenHandler&&p.currentScreenHandler.getCursorStack().isEmpty()){
                var container=p.currentScreenHandler;
                if(now>=nextClick&&on("cheststealer")&&container instanceof GenericContainerScreenHandler chest){
                    for(int i=0;i<chest.getRows()*9;i++){
                        if(!chest.getSlot(i).hasStack())continue;
                        var stack=chest.getSlot(i).getStack();
                        if(inv.getEmptySlot()<0&&inv.getOccupiedSlotWithRoomForStack(stack)<0)return;
                        mc.interactionManager.clickSlot(chest.syncId,i,0,SlotActionType.QUICK_MOVE,p);
                        nextClick=now+(long)num("cheststealer.delay");return;
                    }
                    if(yes("cheststealer.auto_close"))p.closeHandledScreen();
                }else if(on("itemscroller")&&now>=nextClick){
                    var s=Utility.systemFocus();
                    if(org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),340)!=1)lastSlot=null;
                    else if(s!=null&&s!=lastSlot&&s.hasStack()&&container.slots.contains(s)&&s.canTakeItems(p)){
                        lastSlot=s;mc.interactionManager.clickSlot(container.syncId,s.id,0,SlotActionType.QUICK_MOVE,p);
                        nextClick=now+(long)num("itemscroller.delay");
                    }
                }
            }
            return;
        }
        boolean use=keys.attackKey.isPressed(),hit=use&&!attack;
        attack=use;
        boolean pressed=on("fastsearch")&&held((int)num("fastsearch.trigger"));
        if(pressed&&!search){
            var hand=yes("fastsearch.off_hand")?p.getOffHandStack():p.getMainHandStack();
            if(!hand.isEmpty()){
                String name=hand.getName().getString();mc.keyboard.setClipboard(name);notice("Скопировано · "+name);
            }
        }
        search=pressed;
        if(on("autotool")&&use&&mc.crosshairTarget instanceof BlockHitResult block&&block.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK){
            var state=mc.world.getBlockState(block.getBlockPos());
            float speed=1;
            int best=-1;
            for(int i=0;i<9;i++){
                var item=inv.getStack(i);
                if(yes("autotool.prevent_break")&&item.isDamageable()&&item.getMaxDamage()-item.getDamage()<3)continue;
                float v=item.getMiningSpeedMultiplier(state);
                if(v>speed){best=i;speed=v;}
            }
            if(best>=0&&best!=inv.getSelectedSlot()){
                if(previousTool<0)previousTool=inv.getSelectedSlot();
                inv.setSelectedSlot(tool=best);
            }
        }
        if((on("autototem")||totem>=0)&&p.currentScreenHandler==p.playerScreenHandler&&p.currentScreenHandler.getCursorStack().isEmpty()){
            boolean danger=on("autototem")&&p.getHealth()+(yes("autototem.absorption")?p.getAbsorptionAmount():0)<=num("autototem.health");
            var off=p.getOffHandStack();
            if(totem>=0&&(!danger||!off.isOf(Items.TOTEM_OF_UNDYING))){
                if(yes("autototem.swap_back")&&(off.isEmpty()||off.isOf(Items.TOTEM_OF_UNDYING))&&ItemStack.areEqual(inv.getStack(totem),displaced))
                    swap(mc,totem);
                totem=-1;displaced=ItemStack.EMPTY;
            }else if(danger&&!off.isOf(Items.TOTEM_OF_UNDYING)&&(!yes("autototem.no_swap_while_eating")||!p.isUsingItem())){
                for(int i=0;i<36;i++)if(inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)){
                    displaced=off.copy();totem=i;swap(mc,i);break;
                }
            }
        }
        if(on("jumpreset")&&p.hurtTime>hurt&&p.isOnGround()&&p.isSprinting()&&!p.isTouchingWater()&&!p.hasVehicle()
            &&(!yes("jumpreset.use_chance")||Math.random()*100<num("jumpreset.chance")))press(keys.jumpKey,true);
        hurt=p.hurtTime;
        if(on("aimassist")&&use){
            double least=num("aimassist.fov")*.5,dy=0,dp=0;
            for(var e:mc.world.getPlayers()){
                if(e==p||SystemPort.protectedPlayer(e)||!e.isAlive()||e.isSpectator()||e.isInvisibleTo(p)||e.distanceTo(p)>num("aimassist.distance")||!p.canSee(e))continue;
                var v=e.getEyePos().subtract(p.getEyePos());
                double a=MathHelper.wrapDegrees(toDegrees(atan2(v.z,v.x))-90-p.getYaw()),b=-toDegrees(atan2(v.y,v.horizontalLength()))-p.getPitch();
                double score=hypot(a,b);
                if(score<least){least=score;dy=a;dp=b;}
            }
            double speed=num("aimassist.speed"),k=num("aimassist.strength")*.01;
            p.setYaw((float)(p.getYaw()+clamp(dy,-speed,speed)*k));
            p.setPitch((float)clamp(p.getPitch()+clamp(dp,-speed,speed)*k,-90,90));
        }
        if(!(mc.targetedEntity instanceof LivingEntity e)||SystemPort.protectedPlayer(e)||!e.isAlive()||e.isSpectator()||!p.canSee(e))return;
        if(on("shieldbreaker")&&use&&shieldSlot<0&&e.isBlocking()&&p.distanceTo(e)<=num("shieldbreaker.range")){
            for(int i=0;i<9;i++)if(inv.getStack(i).getItem() instanceof AxeItem){
                shieldSlot=inv.getSelectedSlot();axe=i;returnAxe=now+(long)num("shieldbreaker.hold_time");inv.setSelectedSlot(i);break;
            }
        }
        if(on("triggerbot")&&!use&&!p.isUsingItem()&&e instanceof net.minecraft.entity.player.PlayerEntity&&!e.isInvisibleTo(p)&&p.distanceTo(e)<=num("triggerbot.reach")){
            String id=Registries.ITEM.getId(p.getMainHandStack().getItem()).getPath();
            double threshold=yes("triggerbot.custom_cooldown")?num("triggerbot.custom_cooldown_percent")*.01:1;
            if(p.getAttackCooldownProgress(0)>=threshold&&(!yes("triggerbot.weapon_only")||id.endsWith("_sword")||id.endsWith("_axe"))){
                mc.interactionManager.attackEntity(p,e);p.swingHand(Hand.MAIN_HAND);hit=true;
            }
        }
        if(hit){

            if(on("wtap")&&keys.forwardKey.isPressed()&&(p.isOnGround()||yes("wtap.in_air"))){
                press(keys.forwardKey,false);
                untap=now+(long)(num("wtap.delay_min")+Math.random()*(num("wtap.delay_max")-num("wtap.delay_min")));
            }
            if(on("autoshifttap")&&!p.isSneaking()){press(keys.sneakKey,true);unshift=now+90;}
        }
    }
    private static void swap(MinecraftClient mc,int slot){
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,slot<9?slot+36:slot,40,SlotActionType.SWAP,mc.player);
    }
}
