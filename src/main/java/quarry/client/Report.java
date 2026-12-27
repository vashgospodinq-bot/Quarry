package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

final class Report {
   static final int[] ping=new int[32];
   static final Deque<String> losses=new ArrayDeque<>();
   static int time,hits,kills,pops,combo,free,items,estimate,rounds;
   static float lost,roundLoss;
   static String lastFight="Пока нет завершённых боёв";
   private static int start,swingsAtStart;
   private static int last,count,best,death,peakPing;
   private static float hp,pearl,dealt,previous;
   private static LivingEntity observed;
   private static Object player;
   private static final ItemStack orb=new ItemStack(Items.ENDER_PEARL);
   private static final EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
   private static final ItemStack[] armor=new ItemStack[4];
   private static final int[] damage=new int[4],wear=new int[4],samples=new int[4];
   static void reset(){
      time=hits=kills=pops=combo=rounds=last=count=best=death=peakPing=0;
      dealt=0;observed=null;hp=lost=roundLoss=pearl=0;player=null;losses.clear();
      Arrays.fill(ping,0);Arrays.fill(armor,null);
      lastFight="Пока нет завершённых боёв";
   }
   static void hit(LivingEntity e){
      if(e==observed)dealt+=Math.max(0,previous-e.getHealth());
      if(count==0){start=time;swingsAtStart=Pvp.swings-1;}
      Ledger.event(0);hits++;count++;last=time;
      combo=Math.max(combo,Combat.combo);best=Math.max(best,Combat.combo);
   }
   static void tick(MinecraftClient mc){
      var p=mc.player;
      if(p==null||mc.isPaused())return;
      observed=mc.targetedEntity instanceof LivingEntity e?e:null;
      if(observed!=null)previous=observed.getHealth();
      time++;
      float now=p.getHealth();
      if(player!=p){hp=now;player=p;}
      if(now<hp){
         Ledger.event(1);float delta=hp-now;lost+=delta;
         if(count>0)roundLoss+=delta;
         if(losses.size()==6)losses.removeLast();
         losses.addFirst(String.format(Locale.ROOT,"%02d:%02d   −%.1f HP   ·   %.1f HP осталось",time/1200,time/20%60,delta,now));
         if(now==0)death++;
      }
      hp=now;
      if(count>0 && (time-last>=160 || now==0)){
         lastFight=String.format(Locale.ROOT,"%.1fs · %d hits · ×%d · ~%d%% · +%.1f / −%.1f HP",(last-start)/20F,count,best,Math.round(100F*count/Math.max(count,Pvp.swings-swingsAtStart)),dealt,roundLoss);
         PulseHud.record(lastFight);
         if(Config.get("fightsummary"))Hud.notice(lastFight);
         count=best=0;dealt=roundLoss=0;rounds++;
      }
      if(Config.get("potionalert"))for(var e:p.getStatusEffects())if(e.getDuration()==200)
         Hud.notice(e.getEffectType().value().getName().getString()+"  ·  10 с");
      pearl=p.getItemCooldownManager().getCooldownProgress(orb,0F);
      if(time%10==0){
         System.arraycopy(ping,1,ping,0,31);
         ping[31]=Math.max(0,Info.ping(mc));peakPing=Math.max(peakPing,ping[31]);
         free=items=0;
         for(int i=0;i<36;i++){
            var stack=p.getInventory().getStack(i);
            if(stack.isEmpty())free++;else items+=stack.getCount();
         }
         if(free==0)AuroraHud.award(6);
         if(combo>=10)AuroraHud.award(7);
         if(kills>=10)AuroraHud.award(8);
         if(pops>=1)AuroraHud.award(9);
      }
      if(!Config.get("armorest"))return;
      estimate=Integer.MAX_VALUE;
      for(int i=0;i<4;i++){
         var stack=p.getEquippedStack(slots[i]);
         int d=stack.getDamage();
         if(armor[i]!=stack || d<damage[i]){
            armor[i]=stack;samples[i]=wear[i]=0;
         }else if(d>damage[i]){
            samples[i]++;wear[i]+=d-damage[i];
         }
         damage[i]=d;
         if(samples[i]>0 && stack.isDamageable())
            estimate=Math.min(estimate,(int)Math.ceil((stack.getMaxDamage()-d)*(double)samples[i]/wear[i]));
      }
   }
   static String[] rows(){
      return new String[]{"Время   "+time/1200+" мин "+time/20%60+" с     ·     Смертей  "+death,
            "Ударов  "+hits+"     ·     Убийств  "+kills+"     ·     Комбо  ×"+combo,
            "Потеря HP  "+Math.round(lost)+"     ·     Тотемов  "+pops+"     ·     Бои  "+rounds,
            "Пинг  "+ping[31]+" ms     ·     Пик  "+peakPing+" ms     ·     Свободно  "+free+"/36",lastFight};
   }
   static void draw(DrawContext g,MinecraftClient mc,int w,int h){
      int a=Config.uiAccent(),x=7,y=h/3;
      if(Config.get("armorest"))AuroraHud.list(g,"armorest",x,y,"Armor",32,a,estimate==Integer.MAX_VALUE?"Жду износ":"≈ "+estimate+" ударов");
      if(Config.get("selftotems"))AuroraHud.list(g,"selftotems",x,y+38,"Totems",32,a,pops+" за сессию");
      if(Config.get("invstats"))AuroraHud.list(g,"invstats",x,y+76,"Inventory",2,a,"Свободно "+free+"/36","Предметов "+items);
      if(Config.get("pearltimer") && (pearl>0 || Hud.editing()))
         AuroraHud.list(g,"pearltimer",w/2-59,h-100,"Ender Pearl",2,a,"Готово "+Math.round((1-pearl)*100)+"%");
      if(Config.get("servergraph")){
         int left=w-126,top=h/3;
         Hud.widget("servergraph",left,top,118,48,()->{
            Hud.card(left,top,118,48,9);
            int max=1,jitter=0;
            for(int i=1;i<32;i++){max=Math.max(max,ping[i]);jitter+=Math.abs(ping[i]-ping[i-1]);}
            Ui.draw(g,mc.textRenderer,ping[31]+" ms   Δ "+jitter/Math.max(1,Math.min(31,time/10))+" ms",left+8,top+6,-1,false);
            for(int i=0;i<32;i++)g.fill(left+10+3*i,top+41-Math.min(23,(int)(23.*ping[i]/max)),left+12+3*i,top+42,ping[i]>150?0xffff9381:a);
         });
      }
   }
}
