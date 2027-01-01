package quarry.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import java.util.Locale;

/** Observed client events only. Timeouts use the monotonic clock. */
final class FightStats {
   private static Object owner;
   private static long lastHit,interval,lastDamage;
   private static float previousHealth,lost;
   private static boolean shieldCooling;
   private static int best,apples,totems,pearls,sample;
   private static final long[] times=new long[32];
   private static final float[] losses=new float[32];
   private static int cursor;
   static void reset(){
      owner=null;lastHit=interval=lastDamage=0;cursor=sample=best=apples=totems=pearls=0;
      shieldCooling=false;lost=0;java.util.Arrays.fill(times,0);
   }
   static void strike(int combo){
      long now=System.nanoTime();
      interval=combo>1 && lastHit!=0?now-lastHit:0;
      best=Math.max(best,combo);lastHit=now;
   }
   static void tick(MinecraftClient mc){
      var p=mc.player;
      if(p==null){if(owner!=null)reset();return;}
      float health=p.getHealth()+p.getAbsorptionAmount();
      if(owner!=p){reset();owner=p;previousHealth=health;}
      long now=System.nanoTime();
      if(health<previousHealth && p.hurtTime>0){
         times[cursor]=lastDamage=now;losses[cursor]=previousHealth-health;
         cursor=(cursor+1)%times.length;
      }
      previousHealth=health;
      lost=0;
      for(int i=0;i<times.length;i++)if(times[i]!=0 && now-times[i]<3_000_000_000L)lost+=losses[i];
      if(sample++%5==0 && Config.get("pvpsupply")){
         var inv=p.getInventory();
         apples=inv.count(Items.GOLDEN_APPLE)+inv.count(Items.ENCHANTED_GOLDEN_APPLE);
         pearls=inv.count(Items.ENDER_PEARL);totems=inv.count(Items.TOTEM_OF_UNDYING);
      }
      if(Config.get("pvpshield")||Config.get("shieldfall")){
         var held=p.getOffHandStack().isOf(Items.SHIELD)?p.getOffHandStack():p.getMainHandStack();
         boolean equipped=held.isOf(Items.SHIELD);
         boolean cooling=equipped && p.getItemCooldownManager().getCooldownProgress(held,0F)>0;
         if(cooling&&!shieldCooling)Living22.shield(p);
         if(Config.get("pvpshield")&&equipped && shieldCooling!=cooling)Hud.notice(cooling?"Щит на перезарядке":"Щит готов");
         shieldCooling=cooling;
      }else shieldCooling=false;
   }
   static boolean hitRecent(){return interval>0 && System.nanoTime()-lastHit<3_000_000_000L;}
   static String pace(){return (interval==0?450:interval/1_000_000L)+" ms";}
   static String best(){return "×"+best;}
   static String window(){
      return String.format(Locale.ROOT,"%.1f s",Combat.combo==0?3:Math.max(0,3-(System.nanoTime()-lastHit)*1e-9));
   }
   static String supply(){return "Gap "+apples+"   Pearl "+pearls+"   Totem "+totems;}
   static boolean underFire(){return lastDamage!=0 && System.nanoTime()-lastDamage<3_000_000_000L;}
   static String loss(){return String.format(Locale.ROOT,"−%.1f HP",lost);}
}
