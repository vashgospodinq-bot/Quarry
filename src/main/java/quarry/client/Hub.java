package quarry.client;

import com.google.gson.JsonObject;
import java.util.*;
import java.io.IOException;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.text.Text;

final class Hub extends Screen {
   private static final String[] tabs={"Assistant","Configs","Friends","Chat","Gallery"};
   private static final int W=420,H=276;
   private final Screen parent;
   private int tab,offset,limit;
   private float fit=1;
   private String input="",status="",peer="",overwrite="";
   private JsonObject draft;
   private List<String> changes=List.of(),profiles=List.of();
   private final Gallery photos=new Gallery();
   private final List<Hit> hits=new ArrayList<>();
   private record Hit(int x,int y,int w,int h,Action fn){}
   @FunctionalInterface private interface Action {void run() throws Exception;}
   private DrawContext g;
   private int mx,my;
   Hub(Screen parent,int tab){
      super(Text.literal("Quarry"));
      this.parent=parent;
      select(tab);
   }
   private void select(int i){
      tab=i;input=status=peer=overwrite="";offset=0;draft=null;
      try{if(i==1)profiles=BetaSystem.names();if(i==4 && Config.get("gallery"))photos.scan();}
      catch(IOException e){status="Не удалось открыть папку";}
   }
   private void run(Action task){
      try{task.run();MenuAudio.play("tap");}
      catch(Exception e){status="Не удалось выполнить действие. Проверь данные.";}
   }
   @Override public boolean shouldPause(){return false;}
   @Override public void close(){client.setScreen(parent);}
   @Override public void removed(){photos.release();super.removed();}
   @Override public void renderBackground(DrawContext g,int x,int y,float t){}
   private int point(double v,int dim,int span){return (int)Math.floor((v-dim*.5)/fit+span*.5);}
   private void label(String s,int x,int y,int w,int ink){
      Ui.draw(g,textRenderer,Ui.trim(textRenderer,s,w),x,y,ink,false);
   }
   private void button(int x,int y,int w,String s,boolean on,Action fn){
      boolean hot=mx>=x && mx<x+w && my>=y && my<y+21;
      if(on)Ui.themeBand(g,x,y,w,21,7,Config.theme(),.83F);
      else Ui.rrect(g,x,y,w,21,7,hot?0xff394465:0xff222b41);
      if(hot)Ui.ring(g,x,y,w,21,7,0x84ffffff);
      String show=Ui.trim(textRenderer,s,w-7);
      label(show,x+(w-Ui.w(textRenderer,show))/2,y+7,w-4,-1);
      hits.add(new Hit(x,y,w,21,fn));
   }
   private void field(String hint,int w){
      Ui.rrect(g,14,72,w,24,8,0xff0b1020);Ui.ring(g,14,72,w,24,8,0x779e8be8);
      String value=input;
      while(!value.isEmpty() && Ui.w(textRenderer,value)>w-20)value=value.substring(value.offsetByCodePoints(0,1));
      label(input.isBlank()?hint:value+(System.currentTimeMillis()%1000<500?"|":""),21,80,w-12,input.isBlank()?0xffaab4cb:-1);
   }
   private void range(int total,int rows){
      limit=Math.max(0,total-rows);offset=Math.clamp(offset,0,limit);
      if(limit>0)label((offset+1)+"–"+Math.min(total,offset+rows)+" / "+total,326,251,84,0xffbfcbe5);
   }
   @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
      g=ctx;hits.clear();limit=0;
      fit=Math.min(1F,Math.min((width-8F)/W,(height-8F)/H));
      mx=point(mouseX,width,W);my=point(mouseY,height,H);
      ctx.fill(0,0,width,height,0x90050913);
      var m=ctx.getMatrices();m.pushMatrix();m.translate(width*.5F,height*.5F);m.scale(fit,fit);m.translate(-W*.5F,-H*.5F);
      LiquidUI.panel(g,0,0,W,H,16,0xf0121729);Ui.ring(g,0,0,W,H,16,0x48c7cef9);
      for(int i=0;i<tabs.length;i++){int j=i;button(14+i*73,12,69,tabs[i],tab==i,()->select(j));}
      button(381,12,25,"×",false,this::close);
      if(draft!=null)preview();
      else switch(tab){
         case 0->assistant();
         case 1->configs();
         case 2->friends();
         case 3->chat();
         case 4->gallery();
      }
      label(status.isEmpty()?"Esc  /  Назад     ·     Колесо  /  Прокрутка":status,15,251,307,status.isEmpty()?0xff8592af:0xffcbbeff);
      m.popMatrix();g=null;
   }
   private void draft(JsonObject plan){
      changes=Profiles.diff(plan);draft=plan;offset=0;status="До подтверждения настройки не изменятся";
   }
   private void preview(){
      label("Изменения    /    "+changes.size(),15,49,360,-1);
      range(changes.size(),8);
      for(int i=0;i<8 && i+offset<changes.size();i++){
         String row=changes.get(i+offset);
         label(row,19,71+i*17,380,row.startsWith("+")?0xff88f4ce:row.startsWith("−")?0xffffa8bc:0xffcedaf8);
      }
      button(14,217,190,"Применить",true,()->{
         BetaSystem.replace(draft);draft=null;offset=0;status="Готово. Откат доступен в Configs";
      });
      button(212,217,194,"Отмена",false,()->{draft=null;status="";offset=0;});
   }
   private void plan(){
      try{draft(Profiles.plan(input));}catch(IllegalArgumentException e){status=e.getMessage();}
   }
   private void assistant(){
      label("Quarry Assist    /    Локальный подбор по запросу",15,49,388,-1);
      field("Собери мне кфг для PvP на слабом ПК",294);
      button(314,73,92,"Подобрать",true,this::plan);
      for(int i=0;i<4;i++){int j=i;button(14+i*99,108,95,Profiles.prompts[i],false,()->{input=Profiles.prompts[j];plan();});}
      Ui.rrect(g,14,144,392,89,10,0x63101a2b);
      label("Можно сочетать режимы и уточнять пожелания",24,155,366,-1);
      label("«Хочу ПвЕ с координатами и без дождя»",24,174,366,0xffd8caff);
      label("«Комфорт, розовая тема, облака и трава»",24,191,366,0xffd8caff);
      label("Работает офлайн. Запрос остаётся на компьютере.",24,213,370,0xffa5b6d2);
   }
   private void save() throws IOException{
      String name=input.strip();
      if(!name.matches("[A-Za-z0-9_-]{1,48}")){status="Имя профиля — латиница, цифры, _ и -";return;}
      if(profiles.stream().anyMatch(name::equalsIgnoreCase) && !overwrite.equals(name)){overwrite=name;status="Нажми ещё раз для перезаписи";return;}
      BetaSystem.saveProfile(name);profiles=BetaSystem.names();overwrite="";status="Сохранено  ·  "+name;
   }
   private void configs(){
      label("Профили    /    Код передаёт текущие настройки без переписки",14,49,395,-1);
      field("Имя профиля",194);
      button(214,73,92,"Сохранить",true,this::save);
      button(312,73,94,"Откат",false,()->{if(BetaSystem.hasUndo()){BetaSystem.undo();status="Восстановлено";}else status="Нет резервной копии";});
      button(14,102,130,"Копировать код",false,()->{client.keyboard.setClipboard(Profiles.exportCode());status="Код QV7 скопирован. Отправь его другу файлом или в ЛС вне игры.";});
      button(150,102,135,"Вставить код",false,()->draft(Profiles.readCode(client.keyboard.getClipboard().strip())));
      button(291,102,115,"Управление",false,()->client.setScreen(new BetaScreen(this,1)));
      range(profiles.size(),4);
      if(profiles.isEmpty())label("Сохрани текущую сборку или вставь код друга.",16,147,380,0xffbdc7de);
      String server=Utility.server(client);
      for(int i=0;i<4 && offset+i<profiles.size();i++){
         String name=profiles.get(offset+i);int y=135+i*26;
         label(name,18,y+6,170,-1);
         button(194,y,82,"Загрузить",false,()->{BetaSystem.loadProfile(name);status="Загружен "+name;});
         boolean linked=name.equals(Utility.servers.get(server));
         button(282,y,124,linked?"Отвязать":"Для сервера",linked,()->{
            if(server.isBlank()){status="Сначала подключись к серверу";return;}
            if(linked)Utility.servers.remove(server);else Utility.servers.put(server,name);
            Utility.save();status=linked?"Привязка снята":"Smart Profiles  ·  При следующем входе";
         });
      }
   }
   private void add(){
      String n=input.strip();
      if(!n.matches("[a-zA-Z0-9_]{1,16}")){status="Проверь ник игрока";return;}
      Friends.add(n);peer=n.toLowerCase(Locale.ROOT);input="";offset=0;status="Добавлен в локальный список";
   }
   private void send(){
      String text=input.strip();
      if(text.isEmpty() || !peer.matches("[a-zA-Z0-9_]{1,16}") || !Friends.all().contains(peer))return;
      var net=client.getNetworkHandler();
      String recipient=net==null?null:net.getPlayerList().stream().map(e->e.getProfile().name()).filter(peer::equalsIgnoreCase).findFirst().orElse(null);
      if(recipient==null){
         status="Друг не в списке игроков сервера";return;
      }
      if(text.codePoints().anyMatch(c->Character.isISOControl(c)||c==167)){status="Недопустимый символ";return;}
      net.sendChatCommand("msg "+recipient+" "+text);
      Utility.line(peer,"Я  ·  "+text);input="";offset=0;status="Команда /msg отправлена. Доставку подтверждает сервер.";
   }
   private void friends(){
      if(Config.get("streamer")){label("Личные сообщения скрыты в Streamer Mode",15,50,382,-1);return;}
      if(peer.isEmpty()){
         label("Друзья   /   Список хранится только у тебя",15,49,380,-1);
         field("Ник игрока",288);button(309,73,97,"Добавить",true,this::add);
         var people=Friends.all().stream().sorted().toList();range(people.size(),5);
         for(int i=0;i<5 && offset+i<people.size();i++){
            String n=people.get(offset+i);int y=108+i*26;
            label(n,18,y+6,184,-1);
            button(210,y,95,"ЛС",false,()->{peer=n;offset=0;input="";status="";});
            button(312,y,94,"Убрать",false,()->Friends.remove(n));
         }
      }else{
         label(peer,15,48,167,-1);
         button(191,42,215,"К списку друзей",false,()->select(2));
         field("Сообщение через /msg",292);button(312,73,94,"Отправить",true,this::send);
         label("На одном сервере с /msg. Администрация может читать ЛС.",14,105,396,0xffffd499);
         var rows=Utility.conversations.getOrDefault(peer,List.of());
         history(rows,124,6);
      }
   }
   private void chat(){
      label("История чата    /    Нажми на сообщение для копирования",15,49,391,-1);
      if(Config.get("streamer")){status="История скрыта в Streamer Mode";return;}
      if(Config.get("chatsearch"))field("Поиск по чату",392);
      history(Utility.messages.stream().filter(s->s.toLowerCase(Locale.ROOT).contains(input.toLowerCase(Locale.ROOT))).toList(),105,7);
   }
   private void history(List<String> rows,int y,int n){
      range(rows.size(),n);
      for(int i=0;i<n && offset+i<rows.size();i++){
         String s=rows.get(offset+i);int top=y+i*19;
         if(my>=top && my<top+18)Ui.rrect(g,14,top,392,18,4,0x354e6999);
         label(s,18,top+5,383,0xffe5ebfc);
         hits.add(new Hit(14,top,392,18,()->{if(Config.get("chatcopy")){client.keyboard.setClipboard(s);status="Скопировано";}}));
      }
   }
   private void gallery(){
      if(!Config.get("gallery")){label("Включи Screenshot Manager в Helper",15,50,390,-1);return;}
      photos.draw(g);
      button(14,216,80,"←",false,()->photos.move(-1));
      button(325,216,81,"→",false,()->photos.move(1));
      label(photos.title(),102,223,215,-1);
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      int x=point(c.x(),width,W),y=point(c.y(),height,H);
      if(c.button()==0)for(Hit h:hits)if(x>=h.x && x<h.x+h.w && y>=h.y && y<h.y+h.h){run(h.fn);break;}
      return true;
   }
   @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
      int step=-(int)Math.signum(dy);
      if(tab==4)run(()->photos.move(step));else offset=Math.clamp(offset+step,0,limit);
      return true;
   }
   private void append(String text){
      if(draft!=null || tab==4 || tab==3 && !Config.get("chatsearch"))return;
      int max=tab==1?48:tab==2 && peer.isEmpty()?16:220;
      text.codePoints().filter(c->!Character.isISOControl(c)).limit(max).forEach(c->{if(input.length()+Character.charCount(c)<=max)input+=Character.toString(c);});
      offset=0;overwrite="";
   }
   @Override public boolean charTyped(CharInput c){append(Character.toString(c.codepoint()));return true;}
   @Override public boolean keyPressed(KeyInput k){
      int code=k.key();
      if(code==256){if(draft!=null){draft=null;offset=0;status="";}else if(!peer.isEmpty())select(2);else close();return true;}
      if(draft!=null)return true;
      if(code==259 && !input.isEmpty()){input=input.substring(0,input.offsetByCodePoints(input.length(),-1));offset=0;}
      if((k.modifiers()&2)!=0 && code==86)append(client.keyboard.getClipboard());
      if((k.modifiers()&2)!=0 && code==65)input="";
      if(code==257 || code==335)run(()->{if(tab==0)plan();if(tab==1)save();if(tab==2 && !Config.get("streamer")){if(peer.isEmpty())add();else send();}});
      return true;
   }
}
