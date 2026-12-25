package quarry.client;

import java.util.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;

final class HudMenu {
   private record Option(String feature,String key,String title,String[] labels){
      int read(String id){return feature==null?value(id,key):Config.setting(feature,key);}
      void next(String id,int step){
         int n=Math.floorMod(read(id)+step,labels.length);
         if(feature==null)Config.inks.put(key+"."+id,n);
         else Config.setSettingQuiet(feature,key,n);
      }
   }
   private static final Option[] basic={
      new Option(null,"style","Стиль",new String[]{"Тема","Liquid","Матовый","Контур","Графит","Minimalism"}),
      new Option(null,"motion","Анимация",new String[]{"Обычная","Парение","Пульс","Статика"}),
      new Option(null,"alpha","Фон",new String[]{"По теме","25%","50%","75%","100%"}),
      new Option(null,"shape","Углы",new String[]{"По теме","Прямые","Мягкие","Капсула"}),
      new Option(null,"locked","Позиция",new String[]{"Свободно","Закреплено"})
   };
   private static final Map<String,Option> special=Map.ofEntries(
      Map.entry("armor",new Option("hud_armor","orientation","Раскладка",new String[]{"Горизонт.","Вертикально"})),
      Map.entry("wm",new Option("hud_watermark","music","Музыка",new String[]{"Выкл","В логотипе"})),
      Map.entry("media",new Option("hud_watermark","music","В логотипе",new String[]{"Нет","Да"})),
      Map.entry("tgt",new Option("hud_target","mode","Позиция",new String[]{"Фикс.","За целью"})),
      Map.entry("al",new Option("hud_arraylist","bg","Подложка",new String[]{"Выкл","Вкл"})),
      Map.entry("clock",new Option("hud_clock","fmt","Время",new String[]{"24 ч","12 ч"})),
      Map.entry("speed",new Option("hud_speed","unit","Скорость",new String[]{"блок/с","км/ч"})),
      Map.entry("hud_graph",new Option("hud_graph","mode","График",new String[]{"FPS","Пинг"}))
   );
   static Map<String,Integer> snapshot(){
      var result=new HashMap<String,Integer>();
      for(var o:special.values())result.put(o.feature+"/"+o.key,Config.setting(o.feature,o.key));
      return result;
   }
   static void restore(Map<String,Integer> snapshot){
      for(var o:special.values())Config.setSettingQuiet(o.feature,o.key,snapshot.get(o.feature+"/"+o.key));
   }
   static boolean needsLens(){
      for(var e:Config.inks.entrySet())if(e.getValue()==1 && e.getKey().startsWith("style."))return true;
      return false;
   }
   static int value(String id,String key){
      return Config.inks.getOrDefault(key+"."+id,0);
   }
   static boolean locked(String id){return value(id,"locked")!=0;}
   private static final int W=184;
   private static int x,y,mx,my;
   private static String widget;
   private static Object parent;
   private static final Smooth intro=new Smooth();
   static void close(){widget=null;parent=null;}
   static boolean open(){return widget!=null;}
   private static final Option group=new Option(null,"group","Группа",new String[]{"Нет","A","B","C","D","E","F"});
   private static int count(){return basic.length+(Config.get("hudgroups")?1:0);}
   private static Option option(int i){return i<basic.length?basic[i]:i<count()?group:i==count()?special.get(widget):null;}
   private static int height(){return (special.containsKey(widget)?169:148)+(count()-4)*21;}
   static boolean input(Object screen,String over,double mouseX,double mouseY,boolean left,boolean right,int w,int h,boolean editor){
      mx=(int)mouseX;my=(int)mouseY;
      if(screen!=parent)close();
      if(widget!=null){
         boolean inside=mx>=x&&mx<x+W&&my>=y&&my<y+height();
         if(inside && (left||right)){
            int dx=mx-x,dy=my-y;
            if(dy<25 && dx>W-30){close();return true;}
            boolean changed=false;
            if(dy>=26 && dy<48 && dx>=8 && dx<176){
               Config.inks.put(widget,(dx-8)/24);changed=true;
            }else if(dy>=51){
               int row=(dy-51)/21;
               Option opt=option(row);
               if(opt!=null){opt.next(widget,right?-1:1);changed=true;}
            }
            if(changed){MenuAudio.play("tap");if(!editor)Config.save();}
         }else if(!inside && (left||right)){
            close();
            if(right && over!=null)return input(screen,over,mx,my,false,true,w,h,editor);
         }
         return true;
      }
      if(!right || over==null)return false;
      parent=screen;widget=over;intro.snap(0);
      x=Math.clamp(mx+W+10<w?mx+6:mx-W-6,4,Math.max(4,w-W-4));
      y=Math.clamp(my-20,4,Math.max(4,h-height()-(editor?49:33)));
      MenuAudio.play("tap");return true;
   }
   static void draw(DrawContext g,TextRenderer font,int[] colors){
      if(widget==null)return;
      int h=height(),accent=Hud.tint(widget,Config.uiAccent());
      float a=Config.setting("menustyle","motion")==3?1:intro.to(1,19);
      LiquidUI.panel(g,x,y,W,h,12,0xfe0d0f1e);
      LiquidUI.surface(g,x+5,y+4,W-10,20,8,0x38000000|(accent&0xffffff));
      Ui.themeBand(g,x+15,y,W-30,1,0,Config.theme(),.84F);
      Ui.ring(g,x,y,W,h,12,Ui.lerp(0x34ffffff,accent,a*.5F));
      String name=switch(widget){case "wm"->"Watermark";case "media"->"Music HUD";case "armor"->"Armor";case "al"->"ArrayList";case "tgt"->"Target";case "hud_inventory"->"Inventory";case "hud_minimap"->"Minimap";case "hud_graph"->"Performance";default->widget;};
      Ui.text(g,font,Ui.trim(font,name,138),x+12,y+10,-1,1F,true,false);
      Ui.draw(g,font,"×",x+W-17,y+10,0xffbfc8e7,false);
      for(int i=0;i<colors.length;i++){
         int u=x+13+i*24;
         if(i==0)Ui.themeBand(g,u,y+30,14,14,7,Config.theme(),1);
         else LiquidUI.surface(g,u,y+30,14,14,7,colors[i]);
         if(Config.inks.getOrDefault(widget,0)==i){
            Ui.ring(g,u-3,y+27,20,20,10,-1);
            Ui.symbol(g,14,u+3,y+33,8,0xff131628);
         }
      }
      for(int i=0;i<=count();i++){
         Option o=option(i);
         if(o==null)continue;
         int top=y+51+i*21;
         boolean hot=mx>=x&&mx<x+W&&my>=top&&my<top+21;
         LiquidUI.surface(g,x+7,top,W-14,19,6,hot?0xff333655:0xff1a2036);
         Ui.draw(g,font,o.title,x+13,top+6,0xffc9cfe5,false);
         String text=o.labels[Math.floorMod(o.read(widget),o.labels.length)];
         Ui.draw(g,font,text,x+W-14-Ui.w(font,text),top+6,Ui.lerp(accent,-1,.63F),false);
      }
   }
}
