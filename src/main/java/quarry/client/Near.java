package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

final class Near {
    static String contact="",binds="",loot="",tnt="",near="",object="";
    static int stock;
    static void tick(MinecraftClient mc){
        if(mc.world==null || mc.player==null){contact=binds=loot=tnt=near=object="";return;}
        var me=mc.player;
        if(Config.get("hud_totems"))stock=me.getInventory().count(net.minecraft.item.Items.TOTEM_OF_UNDYING);
        if(Config.get("objectinfo")){
            object="";
            if(mc.targetedEntity!=null)object=mc.targetedEntity.getName().getString()+" · "+Math.round(me.distanceTo(mc.targetedEntity))+" м";
            else if(mc.crosshairTarget instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK)
                object=mc.world.getBlockState(hit.getBlockPos()).getBlock().getName().getString()+" · "+hit.getBlockPos().toShortString();
        }
        if(Config.get("tnttimer") || Config.get("itemradius")){
            int items=0,fuse=Integer.MAX_VALUE;
            double radius=Config.setting("itemradius","radius");
            for(var e:mc.world.getEntities()){
                if(e instanceof TntEntity bomb && e.squaredDistanceTo(me)<1024)fuse=Math.min(fuse,bomb.getFuse());
                if(e instanceof ItemEntity item && e.squaredDistanceTo(me)<=radius*radius)items+=item.getStack().getCount();
            }
            loot=items+" / "+(int)radius+" м";
            tnt=fuse==Integer.MAX_VALUE?"":String.format(Locale.ROOT,"%.2f с",fuse*.05);
        }
        if(me.age%5!=0)return;
        if(Config.get("betternear")){
            var players=mc.world.getPlayers().stream().filter(p->p!=me && !p.isSpectator() && !p.isInvisibleTo(me)
                && p.squaredDistanceTo(me)<4096 && me.canSee(p)).sorted(Comparator.comparingDouble(p->p.squaredDistanceTo(me))).toList();
            near=players.isEmpty()?"":players.size()+" · "+players.getFirst().getName().getString()+" "+Math.round(players.getFirst().distanceTo(me))+" м";
        }
        if(Config.get("hud_friends")){
            var online=Friends.all().stream().filter(n->Roster.get(n).online()).sorted(Comparator.comparing(n->!CollectionsIndex.pinned(n))).toList();
            contact=online.size()+"/"+Friends.all().size();
            if(!online.isEmpty())contact+=" · "+String.join(", ",online.stream().limit(2).map(Friends::display).toList());
        }
        if(Config.get("hud_binds")){
            var rows=new ArrayList<String>();
            for(var e:Utility.binds.entrySet()){
                if(!Config.get(e.getValue()))continue;
                for(String[] f:Config.FEATURES)if(f[1].equals(e.getValue())){
                    String key=org.lwjgl.glfw.GLFW.glfwGetKeyName(e.getKey(),0);
                    rows.add((key==null?e.getKey():key.toUpperCase(Locale.ROOT))+" "+f[2]);break;
                }
                if(rows.size()==2)break;
            }
            binds=String.join(" · ",rows);
        }
    }
}
