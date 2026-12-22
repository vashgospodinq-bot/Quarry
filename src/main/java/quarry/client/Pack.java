package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.*;

final class Pack {
    private static String id(ItemStack stack){
        return stack.isEmpty()?"~":Registries.ITEM.getId(stack.getItem()).toString();
    }
    static int matches(ItemStack s,String q){
        if(s.isEmpty())return 0;
        int n=s.getName().getString().toLowerCase(Locale.ROOT).contains(q)||id(s).contains(q)?s.getCount():0;
        if(Config.get("finditem")){
            var box=s.get(DataComponentTypes.CONTAINER);
            if(box!=null)for(ItemStack item:box.iterateNonEmpty())
                if(id(item).contains(q)||item.getName().getString().toLowerCase(Locale.ROOT).contains(q))n+=item.getCount();
        }
        return n;
    }
    static String find(MinecraftClient mc,String q){
        if(q.isBlank())return ".find diamond";
        int n=0;
        var slots=new StringJoiner(", ");
        for(int i=0;i<36;i++){
            int k=matches(mc.player.getInventory().getStack(i),q.toLowerCase(Locale.ROOT));
            if(k>0){slots.add((i+1)+" ×"+k);n+=k;}
        }
        return n==0?"Не найдено":"Всего "+n+" · слоты "+slots;
    }
    private static double armor(ItemStack s){
        var mods=s.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if(mods==null)return 0;
        double sum=0;
        for(var e:mods.modifiers())if(e.attribute().equals(EntityAttributes.ARMOR))sum+=e.modifier().value();
        return sum;
    }
    static void tip(DrawContext g,Slot slot,int mx){
        if(slot==null||!slot.hasStack()||(!Config.get("tooltips")&&!Config.get("armorcompare")&&!Config.get("forecast")&&!Config.get("liquidtips")))return;
        var mc=MinecraftClient.getInstance();if(mc.player==null)return;
        var stack=slot.getStack();
        String detail="",comparison="";
        if(Config.get("tooltips")){
            detail=id(stack)+" ×"+stack.getCount()+"/"+stack.getMaxCount();
            if(stack.isDamageable())detail+=" · "+(stack.getMaxDamage()-stack.getDamage())+"/"+stack.getMaxDamage();
        }
        if(Config.get("liquidtips"))detail=stack.getName().getString()+"  ×"+stack.getCount();
        if(Config.get("forecast")&&stack.isDamageable()){
            int left=stack.getMaxDamage()-stack.getDamage();
            detail="≈ "+left+" исп. · 1 ед. за действие";
        }
        var gear=stack.get(DataComponentTypes.EQUIPPABLE);
        if(Config.get("armorcompare")&&gear!=null&&armor(stack)>0){
            var old=mc.player.getEquippedStack(gear.slot());
            comparison=String.format(Locale.ROOT,"Броня %+.1f · %s",armor(stack)-armor(old),old.isEmpty()?"пусто":old.getName().getString());
        }
        if(detail.isEmpty()&&comparison.isEmpty())return;
        int w=Math.min(232,g.getScaledWindowWidth()-12),x=mx>g.getScaledWindowWidth()/2?5:g.getScaledWindowWidth()-w-5;
        int h=detail.isEmpty()||comparison.isEmpty()?19:32,y=g.getScaledWindowHeight()-h-4;
        if(Config.get("liquidtips")){
            LiquidUI.lens(g,x,y,w,h,7,0xdc13152a);
            Ui.ring(g,x,y,w,h,7,0x78000000|(Config.uiAccent()&0xffffff));
            if(stack.isDamageable())Ui.themeBand(g,x+6,y+h-3,Math.max(1,(w-12)*(stack.getMaxDamage()-stack.getDamage())/stack.getMaxDamage()),1,0,Config.theme(),1);
        }else LiquidUI.panel(g,x,y,w,h,6,0xee11172c);
        for(String row:new String[]{detail,comparison})if(!row.isEmpty()){
            Ui.draw(g,mc.textRenderer,Ui.trim(mc.textRenderer,row,w-10),x+5,y+5,row==detail?-1:0xff99e8ff,false);y+=13;
        }
    }

    private record Task(ScreenHandler handler,List<Slot> slots,List<String> wanted,List<ItemStack> expected,String module){}
    private static Task task;
    private static int cooldown;
    static boolean key(MinecraftClient mc,int key,boolean shift){
        if(mc.player==null || mc.interactionManager==null)return false;
        boolean profile=key>=49&&key<=51,chest=!profile&&shift;
        String module=profile?"invprofiles":chest?"chestsort":"invsort";
        if((key!=83&&!profile)||!Config.get(module))return false;
        task=null;
        var h=mc.player.currentScreenHandler;
        if(!h.getCursorStack().isEmpty()){Hud.notice("Освободи курсор");return true;}
        if(chest?!(h instanceof GenericContainerScreenHandler):!(mc.currentScreen instanceof InventoryScreen||h instanceof GenericContainerScreenHandler)){
            Hud.notice(chest?"Открой обычный сундук":"Открой инвентарь");return true;
        }
        List<Slot> slots=new ArrayList<>();
        for(Slot s:h.slots){
            if(chest?s.inventory==mc.player.getInventory():s.inventory!=mc.player.getInventory()||s.getIndex()>=36||(!profile&&s.getIndex()<9))continue;
            if(!Utility.protectedSlot(s))slots.add(s);
        }
        slots.sort(Comparator.comparingInt(Slot::getIndex));
        var wanted=new ArrayList<>(slots.stream().map(s->id(s.getStack())).toList());
        if(profile){
            String name="pack"+(key-48);
            if(shift){
                String[] items=new String[36];Arrays.fill(items,"~");
                for(Slot s:slots)items[s.getIndex()]=id(s.getStack());
                if(FieldKit.store(name,String.join(" ",items)))Hud.notice("Профиль "+(key-48)+" сохранён");return true;
            }
            String[] items=FieldKit.read(name).split(" ");
            if(items.length!=36){Hud.notice("Сначала сохрани раскладку");return true;}
            wanted.clear();for(Slot s:slots)wanted.add(items[s.getIndex()]);
        }else Collections.sort(wanted);
        List<ItemStack> expected=new ArrayList<>();
        for(Slot s:slots)expected.add(s.getStack().copy());
        task=new Task(h,slots,wanted,expected,module);cooldown=0;
        return true;
    }
    private static void click(MinecraftClient mc,Slot s){
        mc.interactionManager.clickSlot(task.handler.syncId,s.id,0,SlotActionType.PICKUP,mc.player);
    }
    static void tick(MinecraftClient mc){
        Task job=task;if(job==null)return;
        if(mc.player==null||mc.interactionManager==null||!(mc.currentScreen instanceof HandledScreen<?>)
                ||job.handler!=mc.player.currentScreenHandler||!Config.get(job.module)||!job.handler.getCursorStack().isEmpty()){
            task=null;return;
        }
        if(cooldown-->0)return;
        for(int k=0;k<job.slots.size();k++){
            Slot s=job.slots.get(k);
            if(!ItemStack.areEqual(job.expected.get(k),s.getStack())||Utility.protectedSlot(s)){
                task=null;Hud.notice("Раскладка остановлена · слоты изменились");return;
            }
        }
        for(int i=0;i<job.slots.size();i++){
            Slot a=job.slots.get(i);
            String need=job.wanted.get(i);
            if(need.equals("~")||need.equals(id(a.getStack())))continue;
            for(int j=0;j<job.slots.size();j++){
                Slot b=job.slots.get(j);
                if(need.equals(job.wanted.get(j))||!need.equals(id(b.getStack())))continue;
                if(!b.canTakeItems(mc.player)||!a.canTakeItems(mc.player)||!a.canInsert(b.getStack())||
                    (a.hasStack()&&!b.canInsert(a.getStack()))||b.getStack().getCount()>a.getMaxItemCount(b.getStack())||
                    (a.hasStack()&&a.getStack().getCount()>b.getMaxItemCount(a.getStack()))){task=null;return;}
                click(mc,b);
                if(!job.handler.getCursorStack().isEmpty())click(mc,a);
                if(!job.handler.getCursorStack().isEmpty()&&!b.hasStack())click(mc,b);
                Collections.swap(job.expected,i,j);cooldown=2;return;
            }
        }
        task=null;
        long missing=0;
        for(int i=0;i<job.slots.size();i++)if(!job.wanted.get(i).equals("~")&&!job.wanted.get(i).equals(id(job.slots.get(i).getStack())))missing++;
        Hud.notice(missing==0?"Раскладка готова":"Не хватает предметов для "+missing+" слотов");
    }
}
