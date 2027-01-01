package quarry.client;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.gui.widget.PlayerSkinWidget;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;
import net.minecraft.util.Uuids;

public final class AltScreen extends Screen {
   private static final int W=558,H=338,ROWS=5;
   private static final int MUTED=0xffb6bdd3,GREEN=0xff88f3ca;
   private static final String RU="йцукенгшщзфывапролдячсмить",EN="qwertyuiopasdfghjklzxcvbnm";
   private record Profile(String name,boolean launcher){
      boolean favorite(){return !launcher&&Alts.pinned(name);}
   }
   private record Hit(int x,int y,int w,int h,Runnable action){
      boolean inside(double a,double b){return a>=x&&b>=y&&a<x+w&&b<y+h;}
   }
   private final Screen parent;
   private final Smooth intro=new Smooth(),turn=new Smooth(28),tilt=new Smooth(-6);
   private final Map<Profile,Smooth> hover=new HashMap<>();
   private final List<Hit> hits=new ArrayList<>();
   private final Map<String,SkinTextures> faces=new HashMap<>();
   private Supplier<SkinTextures> launcherSkin;
   private Preview doll;
   private final class Preview extends PlayerSkinWidget {
      private float previousYaw=30,previousPitch=-5;
      Preview(int w,int h,LoadedEntityModels models,Supplier<SkinTextures> supplier){
         super(w,h,models,supplier);
      }
      void paint(DrawContext g,float y,float p){
         // 1.21.11 converts drag deltas to degrees and only consumes the deltas.
         super.onDrag(null,(y-previousYaw)/2.5,(previousPitch-p)/2.5);
         previousYaw=y;previousPitch=p;
         super.renderWidget(g,0,0,0);
      }
   }
   private Profile launcher,selected;
   private String query="",nick="",notice="",confirm="";
   private boolean adding,stars,dragging,scrolling,motion;
   private int offset,limit,mx,my;
   private long expires,confirmUntil;
   private float scale=1,left,top,yaw=28,pitch=-6;
   private double time;

   public AltScreen(Screen parent){super(Text.literal("Аккаунты Quarry"));this.parent=parent;}
   @Override protected void init(){
      launcher=new Profile(Alts.launcherName(client),true);
      launcherSkin=client.getSkinProvider().supplySkinTextures(client.getGameProfile(),true);
      doll=null;
      dragging=scrolling=false;hits.clear();
      if(selected==null){
         selected=active();
         reveal(filtered());
      }
   }
   private Profile active(){
      return Alts.offline()?new Profile(client.getSession().getUsername(),false):launcher;
   }
   private SkinTextures skin(Profile p){
      if(p.launcher&&launcherSkin!=null)return launcherSkin.get();
      return faces.computeIfAbsent(p.name,n->DefaultSkinHelper.getSkinTextures(Uuids.getOfflinePlayerUuid(n)));
   }
   private List<Profile> filtered(){
      List<Profile> result=new ArrayList<>();
      String q=query.toLowerCase(Locale.ROOT);

      Alts.list().stream().filter(n->!stars||Alts.pinned(n)).filter(n->n.toLowerCase(Locale.ROOT).contains(q)||FrostDesk.group(n).toLowerCase(Locale.ROOT).contains(q))
         .sorted(Comparator.comparing((String n)->!Alts.pinned(n)).thenComparing(n->FrostDesk.group(n),String.CASE_INSENSITIVE_ORDER).thenComparing(String.CASE_INSENSITIVE_ORDER))
         .forEach(n->result.add(new Profile(n,false)));
      if(!stars&&launcher.name.toLowerCase(Locale.ROOT).contains(q))result.add((int)result.stream().filter(Profile::favorite).count(),launcher);
      return result;
   }
   private void reveal(List<Profile> rows){
      int i=rows.indexOf(selected);
      if(grid){offset=Math.clamp(i/2-1,0,Math.max(0,(rows.size()+1)/2-4));return;}
      if(i<offset)offset=Math.max(0,i);
      if(i>=offset+ROWS)offset=i-ROWS+1;
      offset=Math.clamp(offset,0,Math.max(0,rows.size()-ROWS));
   }
   private void choose(Profile p){
      selected=p;confirm="";notice="";yaw=28;pitch=-6;dragging=false;
   }
   private void refresh(){
      var rows=filtered();
      if(!rows.contains(selected))choose(rows.isEmpty()?null:rows.getFirst());
      reveal(rows);
   }
   private void step(int direction){
      var rows=filtered();if(rows.isEmpty())return;
      choose(rows.get(Math.clamp(rows.indexOf(selected)+direction,0,rows.size()-1)));reveal(rows);
   }
   private void tell(String s){notice=s;expires=System.nanoTime()+3_000_000_000L;}
   private void use(){
      if(selected==null||selected.equals(active()))return;
      if(!Alts.use(client,selected.launcher?null:selected.name)){tell("Не удалось сменить профиль");return;}
      MenuAudio.play("tap");confirm="";
      tell(selected.launcher?"Сессия лаунчера восстановлена":"Выбран локальный профиль "+selected.name);
   }
   private void add(){
      if(!Alts.valid(nick)){tell("Нужно от 3 до 16 символов  ·  A–Z  0–9  _");return;}
      if(Alts.contains(nick)){tell("Такой ник уже есть");return;}
      if(!Alts.add(nick)){tell("Не удалось сохранить ник");return;}
      FieldKit.store("altDate."+nick,java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")));
      adding=stars=false;query="";choose(new Profile(nick,false));nick="";
      reveal(filtered());tell("Профиль добавлен");
   }
   private void pin(Profile p){
      if(p.launcher)return;
      if(!Alts.pin(p.name)){tell("Ошибка записи");return;}
      refresh();
   }
   private boolean confirming(){return selected!=null&&confirm.equals(selected.name)&&System.nanoTime()<confirmUntil;}
   private void remove(){
      if(selected==null||selected.launcher||selected.equals(active()))return;
      if(!confirming()){confirm=selected.name;confirmUntil=System.nanoTime()+3_000_000_000L;return;}
      if(!Alts.remove(selected.name)){tell("Ошибка записи");return;}
      hover.remove(selected);faces.remove(selected.name);confirm="";refresh();tell("Профиль удалён");
   }
   @Override public void close(){client.setScreen(parent);}
   @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
   private void label(DrawContext g,String s,int x,int y,int w,int color){
      Ui.draw(g,textRenderer,Ui.trim(textRenderer,s,w),x,y,color,false);
   }
   private void center(DrawContext g,String s,int x,int y,int w,int color){
      String value=Ui.trim(textRenderer,s,w-6);
      label(g,value,x+(w-Ui.w(textRenderer,value))/2,y,w,color);
   }
   private void button(DrawContext g,int x,int y,int w,String s,boolean accent,Runnable action){
      var hit=new Hit(x,y,w,24,action);boolean hot=hit.inside(mx,my);
      if(accent)Ui.themeBand(g,x,y,w,24,9,Config.theme(),hot?1:.84f);
      else Ui.rrect(g,x,y,w,24,9,hot?0x39ffffff:0x14ffffff);
      Ui.ring(g,x,y,w,24,9,hot?0x88ffffff:0x24ffffff);
      center(g,s,x,y+8,w,s.startsWith("Удалить")?0xffffa9ba:-1);
      hits.add(hit);
   }
   private void toggleAdd(){adding=!adding;confirm=notice="";dragging=false;}
   private void field(DrawContext g){
      String value=adding?nick:query;
      String hint=adding?"Новый локальный ник":"Ник или группа";
      Ui.rrect(g,18,54,208,26,10,0x90070a19);
      Ui.ring(g,18,54,208,26,10,adding||!value.isEmpty()?Config.uiAccent():0x34ffffff);
      boolean caret=System.currentTimeMillis()%1000<510;
      label(g,value.isEmpty()?hint:value+(caret?"|":""),29,63,159,value.isEmpty()?MUTED:-1);
      if(!value.isEmpty()){
         center(g,"×",199,63,25,-1);
         hits.add(new Hit(199,54,27,26,()->edit("")));
      }else if(!adding)label(g,"Ctrl F",186,63,38,MUTED);
      if(adding)button(g,233,55,77,"Случайный",false,()->edit(Alts.random()));
      else button(g,233,55,77,stars?"★  Избранное":"☆  Все",stars,()->{stars=!stars;offset=0;refresh();});
   }
   private void list(DrawContext g){
      field(g);
      if(adding){
         label(g,"Локальный профиль",24,111,270,-1);
         label(g,"Используй латиницу и цифры или _",24,135,270,MUTED);
         label(g,"Длина ника от 3 до 16 символов",24,150,270,MUTED);
         label(g,"Вход Microsoft остаётся в лаунчере",24,180,270,MUTED);
         button(g,18,232,292,"Добавить профиль",true,this::add);
         button(g,18,263,292,"Отмена",false,this::toggleAdd);
         return;
      }
      var rows=filtered();var current=active();
      limit=Math.max(0,rows.size()-ROWS);offset=Math.clamp(offset,0,limit);
      if(rows.isEmpty()){
         center(g,stars?"Нет избранных профилей":"Ничего не найдено",18,173,292,MUTED);
         button(g,94,194,140,"Показать все",false,()->{stars=false;edit("");refresh();});
      }
      int width=limit>0?284:292;
      for(int i=0;i<ROWS&&i+offset<rows.size();i++){
         Profile p=rows.get(offset+i);
         int y=89+i*41;
         boolean chosen=p.equals(selected),live=p.equals(current);
         Hit row=new Hit(18,y,width,36,()->choose(p));
         float target=row.inside(mx,my)?1:0;
         float k=motion?hover.computeIfAbsent(p,v->new Smooth()).to(target,18):target;
         if(chosen){
            Ui.rrect(g,18,y,width,36,11,Ui.lerp(0xff1e2239,Config.uiAccent(),.32f));
            Ui.ring(g,18,y,width,36,11,Ui.lerp(Config.uiAccent(),-1,.30f));
         }else Ui.rrect(g,18,y,width,36,11,((int)(11+27*k)<<24)|0xffffff);
         Ui.rrect(g,24,y+4,28,28,8,0x20ffffff);
         PlayerSkinDrawer.draw(g,skin(p),28,y+8,20);
         label(g,p.name,61,y+7,143,-1);
         label(g,p.launcher?"Лаунчер":FrostDesk.group(p.name).isEmpty()?"Локальный":FrostDesk.group(p.name),61,y+21,129,MUTED);
         if(live){
            Ui.rrect(g,18+width-91,y+15,6,6,3,GREEN);
            label(g,"Сейчас",18+width-80,y+14,47,GREEN);
         }
         if(!p.launcher){
            int x=18+width-32;
            center(g,p.favorite()?"★":"☆",x,y+14,26,p.favorite()?0xffffd689:MUTED);
            hits.add(new Hit(x,y+3,30,30,()->pin(p)));
         }
         hits.add(row);
      }
      if(limit>0){
         int h=Math.max(12,200*ROWS/rows.size());
         Ui.rrect(g,307,89,3,200,1,0x20ffffff);
         Ui.rrect(g,307,89+(200-h)*offset/limit,3,h,1,0xffb7a9f7);
      }
   }
   private Profile preview(){
      return !adding?selected:nick.isEmpty()?null:new Profile(nick,false);
   }
   private void stage(DrawContext g){
      int color=Ui.lerp(Config.uiAccent(),0xffb5a7ff,.38f);
      Ui.rrect(g,326,54,214,235,16,0x60080618);
      Ui.ring(g,326,54,214,235,16,0x2cffffff);
      for(int i=0;i<32;i++){
         int r=97-i*2;
         Ui.rrect(g,433-r,163-r,r*2,r*2,r,0x04000000|(color&0xffffff));
      }
      for(int i=0;i<42;i++){
         double phase=i*2.39996+time*.09;
         double radius=64+31*Math.sin(i*53.4)*Math.sin(i*53.4);
         int x=433+(int)(Math.cos(phase)*radius),y=159+(int)(Math.sin(phase)*radius*.86);
         g.fill(x,y,x+1,y+1,((int)(64+50*Math.sin(time*1.7+i))<<24)|0xebe6ff);
      }
      var p=preview();
      if(p==null){center(g,adding?"Введи ник":"Выбери профиль",326,162,214,MUTED);return;}
      Ui.rrect(g,384,225,98,7,3,0x65050211);
      Ui.rrect(g,397,226,72,3,1,0x44c1acff);
      String name=Ui.trim(textRenderer,p.name,174);
      Ui.text(g,textRenderer,name,433-Math.round(Ui.width(textRenderer,name,true)*.56f),66,-1,1.12f,true,false);
      boolean current=p.equals(active());
      if(adding)center(g,"Стандартный скин",326,255,214,MUTED);
      else if(current)button(g,338,247,190,"Копировать ник",false,()->{client.keyboard.setClipboard(p.name);tell("Ник скопирован");});
      else button(g,338,247,190,p.launcher?"Вернуть сессию":"Выбрать профиль",true,this::use);
   }
   private void model(DrawContext g){
      Profile p=preview();if(p==null)return;

      int x0=Math.round(left+338*scale),y0=Math.round(top+82*scale);
      int x1=Math.round(left+528*scale),y1=Math.round(top+235*scale);
      float turnY=motion?turn.to(yaw,21)+(float)Math.sin(time*.85)*3:yaw;
      float turnX=motion?tilt.to(pitch,21):pitch;
      if(doll==null||doll.getWidth()!=x1-x0||doll.getHeight()!=y1-y0){
         doll=new Preview(x1-x0,y1-y0,client.getLoadedEntityModels(),()->skin(preview()));
      }
      doll.setPosition(x0,y0);
      doll.paint(g,turnY,turnX);
   }
   private boolean grid=true;
   private void grid(DrawContext g,int mouseX,int mouseY){
      int h=254;
      scale=Math.min(width*.91f/W,height*.71f/h);
      left=(width-W*scale)/2;top=(height-h*scale)*.69f;
      mx=(int)Math.floor((mouseX-left)/scale);my=(int)Math.floor((mouseY-top)/scale);
      var m=g.getMatrices();hits.clear();
      m.pushMatrix();m.translate(left,top);m.scale(scale,scale);
      Ui.tex(g,"quarry_mark",255,-69,48,48,128,-1);
      center(g,"Quarry Visuals",0,-16,W,-1);
      Ui.shadow(g,0,0,W,h,17);
      LiquidUI.lens(g,0,0,W,h,17,0xdd0b0c17);
      Ui.rrect(g,0,0,W,h,17,0xbc10111b);
      Ui.ring(g,0,0,W,h,17,0x35ffffff);
      Ui.fill(g,167,12,168,h-12,0x18ffffff);
      center(g,"Менеджер аккаунтов",8,19,152,-1);
      center(g,"Локальные профили",8,34,152,MUTED);
      button(g,13,58,141,adding?(nick.isEmpty()?"Никнейм  |":nick+" |"):"Новый ник",adding,()->{adding=true;confirm="";});
      button(g,13,87,141,"Добавить",false,()->{if(adding)add();else adding=true;});
      button(g,13,116,141,"Случайный ник",false,()->{adding=true;edit(Alts.random());});
      button(g,13,157,141,"Аккаунт лаунчера",false,()->{adding=stars=false;query="";choose(launcher);reveal(filtered());use();});
      button(g,13,186,141,"3D просмотр",false,()->{grid=false;adding=false;reveal(filtered());});
      button(g,181,12,204,(query.isEmpty()?"Поиск":query)+(adding?"":"  |"),false,()->{adding=false;confirm="";});
      button(g,391,12,113,stars?"Показать все":"Избранные",stars,()->{stars=!stars;offset=0;refresh();});
      button(g,515,12,28,"×",false,this::close);
      var rows=filtered();
      limit=Math.max(0,(rows.size()+1)/2-4);offset=Math.clamp(offset,0,limit);
      label(g,"Профили   /   "+rows.size(),183,45,168,MUTED);
      if(selected!=null&&!selected.launcher&&!selected.equals(active())){
         button(g,398,216,145,confirming()?"Удалить навсегда?":"Удалить",false,this::remove);
      }
      if(rows.isEmpty())center(g,"Нет совпадений",179,124,365,MUTED);
      for(int j=0;j<8&&offset*2+j<rows.size();j++){
         Profile p=rows.get(offset*2+j);
         int x=181+j%2*184,y=60+j/2*38;
         boolean live=p.equals(active()),chosen=p.equals(selected);
         Hit card=new Hit(x,y,177,33,()->{adding=false;choose(p);});
         float k=hover.computeIfAbsent(p,v->new Smooth()).to(card.inside(mx,my)?1:0,16);
         Ui.rrect(g,x,y,177,33,9,Ui.lerp(0xff23232e,0xff514965,k*.62f));
         if(chosen)Ui.ring(g,x,y,177,33,9,0xffcbb8ff);
         PlayerSkinDrawer.draw(g,skin(p),x+7,y+7,19);
         label(g,p.name,x+33,y+6,116,-1);
         String tag=p.launcher?"Лаунчер":FieldKit.read("altDate."+p.name);
         label(g,live?"В игре":tag.isBlank()?"Локальный":tag,x+33,y+19,119,live?GREEN:MUTED);
         if(!p.launcher){
            center(g,p.favorite()?"★":"☆",x+150,y+12,24,p.favorite()?0xffffd286:MUTED);
            hits.add(new Hit(x+150,y,27,33,()->pin(p)));
         }
         hits.add(card);
      }
      if(limit>0)Ui.rrect(g,548,60+offset*116/limit,3,31,1,0xffcbbaff);
      if(selected!=null)button(g,181,216,209,selected.equals(active())?"Активный профиль":"Войти  /  "+selected.name,true,this::use);
      String msg=Alts.failed()?"Ошибка чтения":System.nanoTime()<expires?notice:"Enter  /  выбрать";
      label(g,msg,13,224,145,MUTED);
      m.popMatrix();
   }
   @Override public void render(DrawContext g,int mouseX,int mouseY,float delta){
      Wallpaper.draw(g,width,height);
      if(grid){g.fill(0,0,width,height,0x59080819);grid(g,mouseX,mouseY);return;}
      g.fillGradient(0,0,width,height,0x9208081b,0xcf090817);
      motion=Config.setting("menustyle","motion")!=3;
      time=motion?System.nanoTime()*1e-9:0;
      float a=motion?intro.to(1,16):1;
      scale=Math.min(width*.93f/W,height*.92f/H);
      left=(width-W*scale)/2;top=(height-H*scale)/2+9*(1-a);
      mx=(int)Math.floor((mouseX-left)/scale);my=(int)Math.floor((mouseY-top)/scale);
      hits.clear();var m=g.getMatrices();m.pushMatrix();
      try{
         m.translate(left,top);m.scale(scale,scale);
         Ui.shadow(g,0,0,W,H,22);
         LiquidUI.lens(g,0,0,W,H,22,0xc20c1021);
         Ui.rrect(g,0,0,W,H,22,0x97080919);
         Ui.ring(g,0,0,W,H,22,0x55ebecff);
         Ui.tex(g,"quarry_mark",18,15,20,20,128,-1);
         Ui.text(g,textRenderer,"Аккаунты",46,19,-1,1.26f,true,false);
         label(g,Integer.toString(Alts.list().size()+1),141,21,45,MUTED);
         button(g,274,13,104,"Сетка",false,()->{grid=true;reveal(filtered());});
         button(g,389,13,116,adding?"К списку":"+  Добавить",false,this::toggleAdd);
         button(g,515,13,25,"×",false,this::close);
         list(g);stage(g);
         if(!adding&&selected!=null&&!selected.launcher&&!selected.equals(active()))
            button(g,355,299,156,confirming()?"Удалить навсегда?":"Удалить из списка",false,this::remove);
         else center(g,"Потяни для поворота",326,307,214,MUTED);
         String message=Alts.failed()?"Ошибка чтения списка":System.nanoTime()<expires?notice:"";
         if(message.isEmpty())message=adding?"Enter  добавить     Esc  назад":"↑ ↓  выбор      Enter  войти      Esc  назад";
         label(g,message,21,307,293,System.nanoTime()<expires?GREEN:MUTED);
      }finally{m.popMatrix();}
      model(g);
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      if(c.button()!=0)return false;
      double x=(c.x()-left)/scale,y=(c.y()-top)/scale;
      dragging=!grid&&x>=330&&x<539&&y>=80&&y<241;
      scrolling=!grid&&!adding&&limit>0&&x>=303&&x<316&&y>=89&&y<289;
      if(scrolling){scroll(y);return true;}
      if(dragging)return true;
      for(Hit hit:hits)if(hit.inside(x,y)){hit.action.run();hits.clear();return true;}
      return false;
   }
   private void scroll(double y){offset=Math.clamp((int)Math.round((y-89)*limit/200),0,limit);}
   @Override public boolean mouseDragged(Click c,double dx,double dy){
      if(c.button()!=0)return false;
      if(scrolling){scroll((c.y()-top)/scale);return true;}
      if(!dragging)return false;
      yaw+=(float)dx*1.45f/scale;pitch=Math.clamp(pitch-(float)dy/scale,-28f,28f);return true;
   }
   @Override public boolean mouseReleased(Click c){dragging=scrolling=false;return true;}
   @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
      if(adding)return false;
      offset=Math.clamp(offset-(int)Math.signum(dy),0,limit);return true;
   }
   private void edit(String s){
      confirm=notice="";
      if(adding)nick=s;else{query=s;offset=0;refresh();}
   }
   @Override public boolean charTyped(CharInput c){
      if(c.codepoint()>65535)return false;
      char ch=(char)c.codepoint();int i=RU.indexOf(Character.toLowerCase(ch));
      if(i>=0&&i<EN.length())ch=Character.isUpperCase(ch)?Character.toUpperCase(EN.charAt(i)):EN.charAt(i);
      String old=adding?nick:query;
      if(old.length()<16&&ch<128&&(Character.isLetterOrDigit(ch)||ch=='_'))edit(old+ch);
      return true;
   }
   @Override public boolean keyPressed(KeyInput e){
      int k=e.key();boolean ctrl=(e.modifiers()&2)!=0;
      String old=adding?nick:query;
      if(k==256){if(adding)toggleAdd();else if(!query.isEmpty())edit("");else close();}
      else if(k==258||ctrl&&k==78)toggleAdd();
      else if(ctrl&&k==70){adding=false;edit("");}
      else if(ctrl&&k==86){
         String s=client.keyboard.getClipboard().strip();
         if(s.matches("[A-Za-z0-9_]{1,16}"))edit(s);else tell("Вставь только ник");
      }else if(k==259&&!old.isEmpty())edit(ctrl?"":old.substring(0,old.length()-1));
      else if(k==257||k==335){if(adding)add();else use();}
      else if(!adding&&(k==264||k==265))step((k==264?1:-1)*(grid?2:1));
      else if(grid&&!adding&&(k==262||k==263))step(k==262?1:-1);
      else return super.keyPressed(e);
      return true;
   }
}
