package quarry.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import net.minecraft.util.Uuids;
import quarry.client.mixin.UserAccessor;

@Environment(EnvType.CLIENT)
public class Alts {
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("quarry_alts.txt");
   private static final Path STARS=FILE.resolveSibling("quarry_alt_stars.txt");
   private static final List<String> names=new ArrayList<>(),stars=new ArrayList<>();
   private static Session original;
   private static boolean loaded,failed;

   static boolean valid(String name){return name.matches("[a-zA-Z0-9_]{3,16}");}
   static boolean contains(String name){return names.stream().anyMatch(name::equalsIgnoreCase);}
   static boolean pinned(String name){return stars.contains(name);}
   static boolean offline(){return original!=null;}
   static String launcherName(MinecraftClient mc){return (original==null?mc.getSession():original).getUsername();}
   static boolean failed(){return failed;}
   static List<String> list(){
      if(!loaded){
         loaded=true;
         try{
            if(Files.exists(FILE))for(String line:Files.readAllLines(FILE)){
               String n=line.strip();
               if(!n.isEmpty()&&!contains(n))names.add(n);
            }
            if(Files.exists(STARS))for(String n:Files.readAllLines(STARS))
               if(names.contains(n)&&!pinned(n))stars.add(n);
         }catch(java.io.IOException e){failed=true;}
      }
      return List.copyOf(names);
   }
   private static boolean change(List<String> data,Path file,String name,boolean add){
      if(failed)return false;
      var next=new ArrayList<>(data);
      if(add)next.add(name);else next.remove(name);
      try{BetaSystem.write(file,String.join("\n",next));}
      catch(java.io.IOException e){return false;}
      data.clear();data.addAll(next);return true;
   }
   static boolean add(String name){
      list();
      return valid(name)&&!contains(name)&&change(names,FILE,name,true);
   }
   static boolean pin(String name){
      return names.contains(name)&&change(stars,STARS,name,!pinned(name));
   }
   static boolean remove(String name){
      if(!names.contains(name)||!change(names,FILE,name,false))return false;
      if(pinned(name))change(stars,STARS,name,false);
      return true;
   }

   public static String random() {
      String[] a = new String[]{"Nova", "Frost", "Ember", "Pixel", "Ghost", "Storm", "Lunar", "Vortex", "Blaze", "Shadow"};
      String[] b = new String[]{"Fox", "Wolf", "Hawk", "Rider", "Knight", "Spirit", "Hunter", "Raven", "Tiger", "Drift"};
      return a[(int)(Math.random() * (double)a.length)] + b[(int)(Math.random() * (double)b.length)] + (int)(Math.random() * 100.0);
   }

   static boolean use(MinecraftClient mc,String name){
      if(mc.world!=null||mc.getNetworkHandler()!=null)return false;
      if(name==null?original==null:!valid(name)||!names.contains(name))return false;
      try{
         Session before=mc.getSession();
         Session next=name==null?original:new Session(name,Uuids.getOfflinePlayerUuid(name),"0",Optional.empty(),Optional.empty());
         ((UserAccessor)mc).quarry$setUser(next);
         if(mc.getSession()!=next)return false;
         if(name==null)original=null;
         else if(original==null)original=before;
         return true;
      }catch(RuntimeException | LinkageError e){return false;}
   }
}
