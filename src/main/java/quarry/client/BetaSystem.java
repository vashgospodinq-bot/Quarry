package quarry.client;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;

final class BetaSystem {
   private static final Path ROOT=Config.file().getParent().resolve("quarry_beta");
   private static final Path SAFE=ROOT.resolve("safe-mode");
   private static final Path WELCOME=ROOT.resolve("welcome-v1");
   private static final Path UNDO=ROOT.resolve("previous.json");
   private static final Path LAST_GOOD=ROOT.resolve("last-good.json");
   private static final Set<String> BASIC=Set.of("hud_watermark","hud_fps","hud_armor","hud_coords","hudscale","configs","pvpsafe");
   static boolean safe=Boolean.getBoolean("quarry.safe") || Files.exists(SAFE);
   static boolean welcome=safe || !Files.exists(WELCOME);
   static boolean damaged;
   static boolean allowed(String id) { return BASIC.contains(id); }

   static void recover() {
      damaged=true;
      safe=true;
      welcome=true;
      try {
         Files.createDirectories(ROOT);
         Files.copy(Config.file(),ROOT.resolve("invalid-"+System.currentTimeMillis()+".json"));
      } catch (IOException ignored) { /* Keep the original intact if no backup can be made. */
         locked=true;
         return;
      }
      try {
         JsonObject restored=Config.read(LAST_GOOD);
         Config.apply(restored);
         write(Config.file(),Config.snapshot().toString());
         damaged=false;
      } catch (IOException | RuntimeException ignored) { /* Stay in safe mode. */ }
   }

   static void checkpoint(JsonObject data) throws IOException {
      write(LAST_GOOD,data.toString());
   }

   private static boolean locked;
   static void write(Path target,String data) throws IOException {
      if (locked && target.equals(Config.file())) throw new IOException("Backup unavailable");
      Files.createDirectories(target.getParent());
      Path tmp=Files.createTempFile(target.getParent(),"quarry-",".tmp");
      try {
         Files.writeString(tmp,data);
         try {
            Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
         } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING);
         }
      } finally { Files.deleteIfExists(tmp); }
   }

   static void dismiss() throws IOException {
      write(WELCOME,"1");
      welcome=false;
   }
   static void toggleSafe() throws IOException {
      if (safe) Files.deleteIfExists(SAFE);
      else write(SAFE,"1");
      safe=!safe;
   }

   static Path profiles() { return Config.file().getParent().resolve("quarry_profiles"); }
   static Path file(String name) {
      if (!name.matches("[A-Za-z0-9_-]{1,96}")) throw new IllegalArgumentException("Invalid name");
      return profiles().resolve(name+".json");
   }
   static void rename(String old,String next)throws IOException{
      Path src=file(old);
      if(!Files.isRegularFile(src,java.nio.file.LinkOption.NOFOLLOW_LINKS))throw new IOException();
      Path dest;
      if(next==null){
         Path archive=Files.createDirectories(profiles().resolve("archive"));
         dest=archive.resolve(old+"-"+System.currentTimeMillis()+".json");
      }else dest=file(next);
      Files.move(src,dest);
      if(next==null)Utility.servers.values().removeIf(old::equals);
      else Utility.servers.replaceAll((server,name)->old.equals(name)?next:name);
      Utility.save();
      for(String prefix:List.of("","*","#")){
         int value=CollectionsIndex.get(prefix+old);
         if(next!=null)CollectionsIndex.set(prefix+next,value);
         CollectionsIndex.set(prefix+old,0);
      }
   }
   static List<String> names() throws IOException {
      if (!Files.exists(profiles())) return List.of();
      try (var files=Files.list(profiles())) {
         return files.filter(Files::isRegularFile).map(p->p.getFileName().toString())
            .filter(n->n.matches("[A-Za-z0-9_-]{1,96}[.]json"))
            .map(n->n.substring(0,n.length()-5)).sorted(String.CASE_INSENSITIVE_ORDER).toList();
      }
   }
   static String saveCopy(JsonObject data)throws IOException{
      Files.createDirectories(profiles());
      for(int i=1;i<=10000;i++){
         String name="Friend-"+i;
         try{
            Files.writeString(file(name),data.toString(),java.nio.file.StandardOpenOption.CREATE_NEW);
            return name;
         }catch(java.nio.file.FileAlreadyExistsException occupied){ /* use next free slot */ }
      }
      throw new IOException("No free profile slot");
   }
   static void saveProfile(String name) throws IOException { write(file(name),Config.snapshot().toString()); }
   static JsonObject inspect(String name) throws IOException {return Config.read(file(name));}
   static void loadProfile(String name) throws IOException { replace(Config.read(file(name))); }
   static boolean hasUndo() { return Files.exists(UNDO); }
   static void undo() throws IOException { replace(Config.read(UNDO)); }

   static void replace(JsonObject next) throws IOException {
      JsonObject previous=Config.snapshot();
      Config.apply(next);
      try {
         write(UNDO,previous.toString());
         var saved=Config.snapshot();write(Config.file(),saved.toString());ConfigHistory.remember(saved);
         try { checkpoint(saved); } catch (IOException ignored) { /* Primary config already committed. */ }
      } catch (IOException | RuntimeException failure) {
         Config.apply(previous);
         throw failure;
      }
   }

   // Presets touch presentation only. Keep key bindings, helpers, cosmetics and HUD geometry.
   private static final Set<String> CONTROLLED=Set.of("galaxyhand","liquidglass","weaponglow","crystalweapons",
      "customfog","skyfx","dynamicsky","butterflies","soultrail","bladetrail","projtrails",
      "jumpcircles","killfx","hud_keys","hud_graph","hud_ping","edge_glow","liquidui","hud_armor","hud_fps");
   static void preset(int index) throws IOException {
      Set<String> active=switch(index) {
         case 0 -> Set.of("hud_fps","hud_armor","hud_ping");
         case 1 -> Set.of("hud_fps","hud_armor","hud_keys","hud_ping","weaponglow","projtrails","jumpcircles");
         case 2 -> Set.of("dynamicsky","customfog","butterflies","galaxyhand","liquidui","edge_glow","hud_armor","hud_fps");
         default -> throw new IllegalArgumentException();
      };
      JsonObject o=Config.snapshot();
      for (String key:CONTROLLED) o.addProperty(key,active.contains(key));
      replace(o);
   }
}
