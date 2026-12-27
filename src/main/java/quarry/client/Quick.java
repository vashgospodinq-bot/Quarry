package quarry.client;

import java.util.*;
import java.nio.file.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

final class Quick extends Screen {
   private static final Path file=Config.file().resolveSibling("quarry-wheel.txt");
   private static final String[] commands={"spawn","home","help","list","","","",""};
   private static final Set<String> group=new LinkedHashSet<>();
   private static Object server;
   private static boolean loaded,held;
   private static long last;
   private int selected=-1;
   private boolean settings;
   private final List<String[]> favorites=new ArrayList<>();
   private String label(int i){
      if(settings)return i<favorites.size()?favorites.get(i)[2]:"·";
      return commands[i].isEmpty()?Integer.toString(i+1):"/"+commands[i];
   }
   private Quick(){super(Text.literal("Quick Commands"));}
   @Override public boolean shouldPause(){return false;}
   private static boolean valid(String s){return s.length()<=220 && s.matches("[a-zA-Z0-9_:.-]+( [^\\p{Cntrl}]+)?");}
   static String configure(String[] args)throws java.io.IOException{
      if(args.length<2)return ".quick 1 /spawn  ·  .quick 1 clear";
      int k=Integer.parseInt(args[0])-1;
      String cmd=String.join(" ",Arrays.copyOfRange(args,1,args.length)).replaceFirst("^/","");
      if(k<0||k>=8||!valid(cmd))return "Выбери слот 1–8 и команду";
      commands[k]=cmd.equals("clear")?"":cmd;
      BetaSystem.write(file,String.join("\n",commands)+"\n");
      return "G · "+(k+1)+"  "+commands[k];
   }
   static void tick(MinecraftClient mc){
      if(!loaded){
         loaded=true;
         try{
            if(Files.isRegularFile(file)&&Files.size(file)<8192){
               var lines=Files.readAllLines(file);
               for(int i=0;i<Math.min(8,lines.size());i++)commands[i]=valid(lines.get(i))?lines.get(i):"";
            }
         }catch(Exception e){Hud.notice("Не удалось прочитать quarry-wheel.txt");}
      }
      if(server!=mc.world||!Config.get("party")){server=mc.world;group.clear();}
      boolean h=GLFW.glfwGetKey(mc.getWindow().getHandle(),GLFW.GLFW_KEY_H)==1;
      boolean settings=mc.currentScreen instanceof Quick q?q.settings:h&&Config.get("favwheel");
      boolean down=settings?h:GLFW.glfwGetKey(mc.getWindow().getHandle(),GLFW.GLFW_KEY_G)==1;
      boolean ok=mc.player!=null && mc.isWindowFocused() && Config.get(settings?"favwheel":"quickwheel") && !mc.player.isDead();
      if(mc.currentScreen instanceof Quick q){
         if(!down||!ok){
            mc.setScreen(null);
            if(q.settings){
               if(ok&&q.selected>=0&&q.selected<q.favorites.size())Config.toggle(q.favorites.get(q.selected)[1]);
            }else if(ok&&q.selected>=0&&mc.getNetworkHandler()!=null&&!commands[q.selected].isBlank())
               mc.getNetworkHandler().sendChatCommand(commands[q.selected]);
         }
      }else if(ok&&down&&!held&&mc.currentScreen==null){
         Quick wheel=new Quick();wheel.settings=settings;
         if(settings)for(String[] row:Config.FEATURES){
            if(Config.favorites.contains(row[1]))wheel.favorites.add(row);
            if(wheel.favorites.size()==8)break;
         }
         mc.setScreen(wheel);
      }
      held=down;
   }
   @Override public void render(DrawContext g,int mx,int my,float delta){
      int x=width/2,y=height/2,r=Math.min(127,Math.min(width,height)/3);
      selected=Stage.sector(mx-x,my-y,r);
      g.fill(0,0,width,height,0x77080a15);
      for(int i=0;i<8;i++){
         int cx=x+(int)(r*Math.sin(i*Math.PI/4)),cy=y-(int)(r*Math.cos(i*Math.PI/4));
         int w=Math.min(84,r*2/3);
         LiquidUI.panel(g,cx-w/2,cy-11,w,22,9,selected==i?Config.uiAccent():0xef10172a);
         String label=Ui.trim(textRenderer,label(i),w-6);
         Ui.draw(g,textRenderer,label,cx-Ui.w(textRenderer,label)/2,cy-4,-1,false);
      }
      String label=settings&&favorites.isEmpty()?"Добавь ★ в меню":selected<0?(settings?"H":"G")+"  ·  отмена":Ui.trim(textRenderer,label(selected),r);
      Ui.draw(g,textRenderer,label,x-Ui.w(textRenderer,label)/2,y-4,-1,false);
   }
   static boolean member(String name){return Friends.is(name) && group.contains(name.toLowerCase(Locale.ROOT));}
   static String party(MinecraftClient mc,String[] a){
      if(!Config.get("party"))return "Включи Party в Helper";
      group.removeIf(n->!Friends.is(n));
      if(a.length==2 && a[1].matches("[a-zA-Z0-9_]{1,16}")){
         String n=a[1].toLowerCase(Locale.ROOT);
         if(a[0].equals("add")&&Friends.is(n)&&group.size()<6)group.add(n);
         else if(a[0].equals("remove"))group.remove(n);
         else return "Добавь друга в Friends · до 6 участников";
      }else if(a.length==1&&a[0].equals("clear"))group.clear();
      else if(a.length==1&&a[0].equals("mark")&&!group.isEmpty()){
         long now=System.nanoTime();
         if(now-last<5_000_000_000L)return "Подожди 5 секунд";
         last=now;
         var pos=mc.player.getBlockPos();
         String marker=" QMARK "+mc.world.getRegistryKey().getValue()+" "+pos.getX()+" "+pos.getY()+" "+pos.getZ();
         for(String n:group)mc.getNetworkHandler().sendChatCommand("msg "+n+marker);
         return "Отправлено через /msg · "+group.size();
      }
      return "Party · "+String.join(", ",group)+"  |  .party add/remove Ник · mark · clear";
   }
   static void receive(String name,String msg){
      var mc=MinecraftClient.getInstance();
      if(!Config.get("party")||mc.world==null||!Friends.is(name)||!group.contains(name.toLowerCase(Locale.ROOT)))return;
      String[] a=msg.split(" ");
      if(a.length!=5||!a[0].equals("QMARK")||!a[1].equals(mc.world.getRegistryKey().getValue().toString()))return;
      try{
         int x=Integer.parseInt(a[2]),y=Integer.parseInt(a[3]),z=Integer.parseInt(a[4]);
         if(Math.abs((long)x)>30000000||Math.abs((long)z)>30000000||y< -2048||y>2048)return;
         Waypoints.marker(mc,name,x,y,z);Hud.notice("Метка · "+name);
      }catch(NumberFormatException ignored){}
   }
}
