package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.util.hit.BlockHitResult;
import java.util.*;
import static java.lang.Math.*;
import static net.minecraft.entity.effect.StatusEffects.*;

final class KitCheck {
    private static boolean empty;
    private static Object owner;
    private static int ticks;
    private static float ready=1;
    private static boolean attack;
    private static long fight,alert,shieldAlert,fallAlert;
    private static int[] start;
    private static final ArrayDeque<String> keys=new ArrayDeque<>();
    private static String prev="";
    private static final Item[] supplies={Items.GOLDEN_APPLE,Items.ENCHANTED_GOLDEN_APPLE,Items.ENDER_PEARL,Items.TOTEM_OF_UNDYING,Items.EXPERIENCE_BOTTLE};
    private static int[] counts(MinecraftClient mc){
        int[] out=new int[supplies.length];
        var inv=mc.player.getInventory();
        for(int i=0;i<inv.size();i++){
            var stack=inv.getStack(i);
            for(int j=0;j<out.length;j++)if(stack.isOf(supplies[j]))out[j]+=stack.getCount();
        }
        return out;
    }
    static void tick(MinecraftClient mc){

        var p=mc.player;
        if(owner!=p){owner=p;empty=true;start=null;keys.clear();prev="";ready=1;fight=0;attack=false;}
        if(p==null||!Config.get("kitcheck"))return;
        ticks++;
        boolean click=mc.options.attackKey.isPressed();
        long now=System.currentTimeMillis();
        if(mc.currentScreen==null){
            String input=(mc.options.forwardKey.isPressed()?"W":"")+(mc.options.leftKey.isPressed()?"A":"")+
                (mc.options.backKey.isPressed()?"S":"")+(mc.options.rightKey.isPressed()?"D":"")+
                (mc.options.jumpKey.isPressed()?" ↑":"")+(click?" ЛКМ":"")+(mc.options.useKey.isPressed()?" ПКМ":"");
            if(!prev.equals(input)&&!input.isBlank()){
                if(keys.size()>=12)keys.removeFirst();
                keys.addLast(input.strip());
            }
            prev=input;
            if(click&&!attack&&mc.targetedEntity instanceof net.minecraft.entity.LivingEntity){
                if(now-fight>12000||start==null)start=counts(mc);
                fight=now;
                if(ready<.93&&now>alert){Hud.notice("Удар раньше времени · "+round(ready*100)+"%");alert=now+750;}
            }
        }
        attack=click;ready=p.getAttackCooldownProgress(1);
        var off=p.getOffHandStack();
        if(!empty&&off.isEmpty()&&mc.currentScreen==null)Hud.notice("Вторая рука пуста");
        empty=off.isEmpty();
        if(ticks%5!=0||mc.currentScreen!=null)return;
        var hand=p.getMainHandStack();
        for(var s:List.of(hand,off))if(s.isOf(Items.SHIELD)&&s.getMaxDamage()-s.getDamage()<=25&&now>shieldAlert){
            Hud.notice("Щит · осталось "+(s.getMaxDamage()-s.getDamage()));shieldAlert=now+12000;
        }
        if(p.fallDistance>2&&!p.isGliding()&&!p.isTouchingWater()&&p.getVelocity().y<-.3&&now>fallAlert
            &&!p.hasStatusEffect(SLOW_FALLING)&&!p.getAbilities().flying&&!p.isCreative()&&!p.isSpectator()){
            var pos=new net.minecraft.util.math.Vec3d(p.getX(),p.getY(),p.getZ());
            var hit=mc.world.raycast(new net.minecraft.world.RaycastContext(pos,pos.add(0,-52,0),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.ANY,p));
            if(hit.getType()!=net.minecraft.util.hit.HitResult.Type.MISS){
                var state=mc.world.getBlockState(hit.getBlockPos());
                var jump=p.getStatusEffect(JUMP_BOOST);
                double drop=p.fallDistance+pos.y-hit.getPos().y-3-(jump==null?0:1+jump.getAmplifier());
                if(!state.getFluidState().isEmpty()||state.isOf(net.minecraft.block.Blocks.SLIME_BLOCK)&&!p.isSneaking())drop=0;
                if(state.isOf(net.minecraft.block.Blocks.HAY_BLOCK)||state.isOf(net.minecraft.block.Blocks.HONEY_BLOCK))drop*=.2;
                if(drop>0){Hud.notice("Падение по вертикали ≈ "+(int)ceil(drop)+" HP до чар");fallAlert=now+850;}
            }
        }
        if(p.isUsingItem()&&now>alert){
            var item=p.getActiveItem();
            if(item.isOf(Items.BOW)){Hud.notice(ammo(mc));alert=now+1500;}
            var potion=item.get(DataComponentTypes.POTION_CONTENTS);
            if(potion!=null)for(var e:potion.getEffects()){
                if(opposite(p,e.getEffectType())){Hud.notice("Встречный эффект · "+e.getEffectType().value().getName().getString());alert=now+1500;break;}
                var old=p.getStatusEffect(e.getEffectType());
                if(old!=null){Hud.notice(e.getEffectType().value().getName().getString()+" · "+(old.getAmplifier()>e.getAmplifier()?"уже сильнее":old.getAmplifier()<e.getAmplifier()?"усиление до ур. "+(1+e.getAmplifier()):old.isInfinite()||(!e.isInfinite()&&old.getDuration()>=e.getDuration())?"не продлит":"продлит до "+(e.isInfinite()?"∞":e.getDuration()/20+" с")));alert=now+1500;break;}
            }
        }
    }
    private static boolean opposite(net.minecraft.entity.LivingEntity p,net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> effect){
        var other=effect.equals(SPEED)?SLOWNESS:effect.equals(SLOWNESS)?SPEED:
            effect.equals(STRENGTH)?WEAKNESS:effect.equals(WEAKNESS)?STRENGTH:
            effect.equals(REGENERATION)?POISON:effect.equals(POISON)?REGENERATION:
            effect.equals(HASTE)?MINING_FATIGUE:effect.equals(MINING_FATIGUE)?HASTE:null;
        return other!=null&&p.hasStatusEffect(other);
    }
    static String ammo(MinecraftClient mc){
        int[] n=new int[3];var inv=mc.player.getInventory();
        for(int i=0;i<inv.size();i++){
            var s=inv.getStack(i);
            int a=s.isOf(Items.ARROW)?0:s.isOf(Items.SPECTRAL_ARROW)?1:s.isOf(Items.TIPPED_ARROW)?2:-1;
            if(a>=0)n[a]+=s.getCount();
        }
        return "Стрелы "+n[0]+" · спектральные "+n[1]+" · с эффектом "+n[2];
    }
    static String report(MinecraftClient mc,String[] args){
        var p=mc.player;
        if(p==null)return "Зайди в мир";
        String mode=args.length==0?"help":args[0];
        var hand=p.getMainHandStack();
        var inv=p.getInventory();
        if(mode.equals("fight")){
            if(start==null)return "Включи Kit Check и начни бой";
            StringBuilder s=new StringBuilder("Изменение запасов с начала боя");
            int[] end=counts(mc);
            for(int j=0;j<end.length;j++)s.append("\n").append(supplies[j].getName().getString()).append(" ").append(end[j]-start[j]);
            return s+"\nПоследние действия · "+String.join(" → ",keys);
        }
        if(mode.equals("damage")){
            double hit=10;
            try{if(args.length>1)hit=Double.parseDouble(args[1]);}
            catch(NumberFormatException bad){return ".kit damage 10";}
            if(!Double.isFinite(hit)||hit<=0||hit>10000)return "Укажи урон от 0 до 10000 HP";
            double defense=p.getArmor(),tough=p.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.ARMOR_TOUGHNESS);
            double reduction=min(20.,max(defense*.2,defense-hit/(2+tough*.25)))/25.;
            return String.format(Locale.ROOT,"Обычный удар %.1f → %.2f HP · броня −%.1f%% до чар и эффектов",hit,hit*(1-reduction),100*reduction);
        }
        if(mode.equals("combine")){
            var main=hand.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS,hand.getEnchantments());
            var off=p.getOffHandStack();
            var second=off.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS,off.getEnchantments());
            if(main.getEnchantments().isEmpty()||second.getEnchantments().isEmpty())return "Возьми в обе руки зачарованные вещи или книги";
            List<String> pairs=new ArrayList<>();
            for(var a:main.getEnchantments())for(var b:second.getEnchantments())
                if(!a.equals(b)&&!net.minecraft.enchantment.Enchantment.canBeCombined(a,b))
                    pairs.add(a.value().description().getString()+" × "+b.value().description().getString());
            return pairs.isEmpty()?"Между чарами конфликтов нет · применимость к предмету не проверяется":String.join(", ",pairs);
        }
        if(mode.equals("gear")){
            StringBuilder s=new StringBuilder("Броня "+p.getArmor()+" · базовая защита до "+(p.getArmor()*4)+"% без учёта силы удара");
            for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)){
                var a=p.getEquippedStack(slot);
                if(a.isEmpty())continue;
                s.append("\n").append(a.getName().getString());
                for(var e:a.getEnchantments().getEnchantments())s.append(" · ").append(e.value().description().getString()).append(" ").append(a.getEnchantments().getLevel(e));
            }
            return s.toString();
        }
        if(mode.equals("ammo")){
            var out=new StringBuilder(ammo(mc));
            var projectiles=hand.get(DataComponentTypes.CHARGED_PROJECTILES);
            if(projectiles!=null){out.append("\nАрбалет · ").append(projectiles.isEmpty()?"пуст":"");for(var a:projectiles.getProjectiles())out.append(a.getName().getString()).append(" ");}
            return out.toString();
        }
        if(mode.equals("food")){
            var food=hand.get(DataComponentTypes.FOOD);
            if(food==null)return "Возьми еду в руку";
            var hunger=p.getHungerManager();
            int gain=min(20-hunger.getFoodLevel(),food.nutrition());
            float fill=min(food.saturation(),max(0,hunger.getFoodLevel()+gain-hunger.getSaturationLevel()));
            return String.format(Locale.ROOT,"Сейчас · еда +%d из %d · насыщение +%.1f из %.1f",gain,food.nutrition(),fill,food.saturation());
        }
        if(mode.equals("repair")){
            if(!hand.isDamageable())return "Возьми инструмент или броню";
            return "Износ "+hand.getDamage()+" · до "+(int)ceil(hand.getDamage()/2.)+" XP с Починкой · "+(int)ceil(hand.getDamage()/(double)max(1,hand.getMaxDamage()/4))+" ед. материала при стандартном ремонте";
        }
        if(mode.equals("tool")&&mc.crosshairTarget instanceof BlockHitResult b){
            var state=mc.world.getBlockState(b.getBlockPos());
            var rows=new TreeMap<Float,String>(Comparator.reverseOrder());
            for(int i=0;i<36;i++){
                var a=inv.getStack(i);if(!a.isEmpty())rows.putIfAbsent(a.getMiningSpeedMultiplier(state),a.getName().getString());
            }
            return "Базовая скорость · "+rows.entrySet().stream().limit(4).toList();
        }
        if(mode.equals("bag")){
            int free=0,room=0;
            List<ItemStack> types=new ArrayList<>();List<Integer> stacks=new ArrayList<>(),totals=new ArrayList<>();
            for(int i=0;i<36;i++){
                var s=inv.getStack(i);
                if(s.isEmpty()){free++;continue;}
                if(ItemStack.areItemsAndComponentsEqual(hand,s))room+=s.getMaxCount()-s.getCount();
                int j=0;while(j<types.size()&&!ItemStack.areItemsAndComponentsEqual(types.get(j),s))j++;
                if(j==types.size()){types.add(s);stacks.add(0);totals.add(0);}
                stacks.set(j,stacks.get(j)+1);totals.set(j,totals.get(j)+s.getCount());
            }
            StringBuilder out=new StringBuilder("Свободно "+free);
            if(!hand.isEmpty())out.append(" · ещё поместится в сумку ").append(room+free*hand.getMaxCount()).append(" × ").append(hand.getName().getString());
            for(int j=0;j<types.size();j++)if(stacks.get(j)>1){
                var s=types.get(j);
                out.append("\n").append(s.getName().getString()).append(" · стопок ").append(stacks.get(j)).append(" → ").append((int)ceil(totals.get(j)/(double)s.getMaxCount()));
            }
            return out.toString();
        }
        return ".kit bag / gear / damage / combine / ammo / fight / food / repair / tool";
    }
}
