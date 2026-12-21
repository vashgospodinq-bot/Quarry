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
   private static final String[] tabs={"Assist","Configs","Friends","Chat","Gallery","Profile"};
   private static final int W=420,H=360;
   private long entered;
   private boolean motion;
   private final Map<Integer,Smooth> hover=new HashMap<>();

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
      if(tab==4 && i!=4)photos.release();
      entered=System.nanoTime();hover.clear();
      pending=null;editingLabel=false;tab=i;input=status=peer=overwrite="";offset=0;draft=null;
      try{if(i==1)profiles=BetaSystem.names();if(i==4 && (Config.get("gallery")||Config.get("photoedit")))photos.scan();}
      catch(IOException e){status="Не удалось открыть папку";}
   }
   private void run(Action task){
      try{task.run();MenuAudio.play("tap");}
      catch(Exception e){status="Не удалось выполнить действие. Проверь данные.";}
   }
   @Override public boolean shouldPause(){return false;}
   @Override public void close(){client.setScreen(parent);}
   @Override public void removed(){dismiss();photos.release();super.removed();}
   @Override public void renderBackground(DrawContext g,int x,int y,float t){}
   private int point(double v,int dim,int span){return (int)Math.floor((v-dim*.5)/fit+span*.5);}
   private void label(String s,int x,int y,int w,int ink){
      Ui.draw(g,textRenderer,Ui.trim(textRenderer,s,w),x,y,ink,false);
   }
   private void button(int x,int y,int w,String s,boolean on,Action fn){
      boolean hot=mx>=x && mx<x+w && my>=y && my<y+21;
      float glow=motion?hover.computeIfAbsent(x+4096*y,k->new Smooth()).to(hot?1:0,17):hot?1:0;
      if(on)Ui.themeBand(g,x,y,w,21,7,Config.theme(),.83F);
      else LiquidUI.surface(g,x,y,w,21,7,Ui.lerp(0xff222b41,0xff435079,glow));
      if(glow>0)Ui.ring(g,x,y,w,21,7,((int)(132*glow)<<24)|0xffffff);
      String show=Ui.trim(textRenderer,s,w-7);
      label(show,x+(w-Ui.w(textRenderer,show))/2,y+7,w-4,-1);
      hits.add(new Hit(x,y,w,21,fn));
   }
   private void field(String hint,int w){
      int y=tab==0 || tab==2&&!peer.isEmpty()?296:72;
      LiquidUI.surface(g,14,y,w,24,8,0xff0b1020);Ui.ring(g,14,y,w,24,8,0x779e8be8);
      String value=input;
      while(!value.isEmpty() && Ui.w(textRenderer,value)>w-20)value=value.substring(value.offsetByCodePoints(0,1));
      label(input.isBlank()?hint:value+(System.currentTimeMillis()%1000<500?"|":""),21,y+8,w-12,input.isBlank()?0xffaab4cb:-1);
   }
   private void range(int total,int rows){
      limit=Math.max(0,total-rows);offset=Math.clamp(offset,0,limit);
      if(limit>0)label((offset+1)+"–"+Math.min(total,offset+rows)+" / "+total,326,337,84,0xffbfcbe5);
   }
   @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
      motion=Config.setting("menustyle","motion")!=3;g=ctx;hits.clear();limit=0;
      secondary.clear();
      fit=Math.min(width/(float)W,height/(float)H);
      span=tab==1 && draft==null?Math.max(W,(int)(width/fit)):W;
      mx=point(mouseX,width,span);my=point(mouseY,height,H);
      if(Config.get("liquidui"))Ui.gradV(ctx,0,0,width,height,0xc00c1024,0xe6070915);
      else Ui.gradV(ctx,0,0,width,height,0xff15172b,0xff090c18);
      if(motion && Config.get("dynamicmenu"))Beyond.dust(ctx,width,height,mouseX,mouseY);
      var m=ctx.getMatrices();m.pushMatrix();m.translate(width*.5F,height*.5F);m.scale(fit,fit);m.translate(-span*.5F,-H*.5F);
      int edge=Math.round(width/fit-span)/2,margin=Math.round(height/fit-H)/2;
      Ui.tex(g,"quarry_mark",14-edge,10-margin,24,24,128,-1);
      Ui.text(g,textRenderer,tabs[tab],45-edge,16-margin,-1,1.32F,true,false);
      button(span+edge-39,12-margin,25,"×",false,this::close);
      Ui.themeBand(g,14-edge,37-margin,span+2*edge-28,1,0,Config.theme(),.65F);
      if(draft!=null)preview();
      else switch(tab){
         case 0->assistant();
         case 1->configs();
         case 2->friends();
         case 3->chat();
         case 4->gallery();
         case 5->profile();
      }
      label(status.isEmpty()?"Esc  /  Назад     ·     Колесо  /  Прокрутка":status,15,337,307,status.isEmpty()?0xff8592af:0xffcbbeff);
      m.popMatrix();g=null;
   }
   private void draft(JsonObject plan){
      imported=false;entered=System.nanoTime();changes=Profiles.diff(plan);draft=plan;offset=0;status="До подтверждения настройки не изменятся";
   }
   private boolean medals;
   private int folder;
   private void profile(){
      if(client.player==null)return;
      LiquidUI.surface(g,14,45,392,68,12,0xff1a223b);
      if(!Config.get("streamer"))
         net.minecraft.client.gui.PlayerSkinDrawer.draw(g,client.player.getSkin(),25,56,45);
      else Ui.tex(g,"quarry_mark",25,56,45,45,128,-1);
      label(Config.get("streamer")?"Player":client.player.getName().getString(),82,59,178,-1);
      int count=Integer.bitCount(AuroraHud.medals);
      label("Достижения   "+count+" / "+AuroraHud.awards.length,82,78,177,0xffcebfff);
      LiquidUI.surface(g,82,95,151,4,2,0xff3c4763);
      if(count>0)Ui.themeBand(g,82,95,151*count/AuroraHud.awards.length,4,2,Config.theme(),1);
      button(270,54,123,medals?"Отчёт":"Достижения",medals,()->medals=!medals);
      button(270,82,123,"Starfall  ✦",true,()->{Beyond.launch();client.setScreen(null);});
      if(medals){
         for(int i=0;i<AuroraHud.awards.length;i++){
            boolean done=(AuroraHud.medals&(1<<i))!=0;
            int x=14+199*(i%2),y=123+40*(i/2)+rise(i/2);
            LiquidUI.surface(g,x,y,193,36,8,done?0xff343055:0xff1b2236);
            Ui.symbol(g,22,x+9,y+10,15,done?0xffffcf81:0xff627193);
            label(AuroraHud.awards[i],x+32,y+14,152,done?-1:0xffa9b7cc);
         }
      }else{
         label("Сессия    /    "+client.getCurrentFps()+" FPS",18,124,380,0xffbfa5ff);
         int y=144;
         for(String s:Report.rows()){label(s,18,y,381,-1);y+=16;}
         label("История потерь здоровья",18,229,380,0xffffaac5);
         if(Report.losses.isEmpty())label("Пока без потерь",18,247,380,0xffafbddd);
         y=247;
         for(String s:Report.losses){label(s,18,y,380,0xffecdcff);y+=14;}
      }
   }
   private boolean flag(String id){
      return draft.has(id)?draft.get(id).getAsBoolean():Config.get(id);
   }
   private void sample(){
      int t=draft.has("theme")?Math.clamp(draft.get("theme").getAsInt(),0,Config.CUSTOM):Config.theme();
      LiquidUI.surface(g,224,70,182,181,11,0xff0f1628);
      if(t==Config.CUSTOM && draft.has("customA") && draft.has("customB")){
         for(int i=0;i<160;i++)g.fill(235+i,81,236+i,95,Ui.lerp(draft.get("customA").getAsInt(),draft.get("customB").getAsInt(),i/159F));
      }else Ui.themeBand(g,235,81,160,14,5,t,1);
      label("HUD  ·  "+(t==Config.CUSTOM?"Custom":Config.THEME_NAMES[t]),235,105,156,-1);
      if(flag("hud_watermark"))Ui.tex(g,"quarry_mark",236,123,22,22,128,-1);
      if(flag("hud_fps"))label(client.getCurrentFps()+" FPS",266,130,110,0xffdfd6ff);
      if(flag("hud_coords"))label("XYZ   120   68   −42",235,154,160,0xffbfc9e2);
      if(flag("hud_armor")){
         boolean vertical=draft.has("s_hud_armor.orientation")&&draft.get("s_hud_armor.orientation").getAsInt()==1;
         for(int i=0;i<4;i++)Ui.symbol(g,32,vertical?377:238+i*22,vertical?154+20*i:219,15,Config.themeColor(t,i*.7));
      }
      if(flag("hud_target")){
         LiquidUI.surface(g,239,178,114,28,7,0xff2b3351);
         label("Target",245,182,90,-1);Ui.themeBand(g,245,195,82,5,2,t,1);
      }
   }
   private void preview(){
      sample();
      label("Изменения    /    "+changes.size(),15,49,360,-1);
      range(changes.size(),13);
      for(int i=0;i<13 && i+offset<changes.size();i++){
         String row=changes.get(i+offset);
         label(row,19,71+i*17+rise(i),196,row.startsWith("+")?0xff88f4ce:row.startsWith("−")?0xffffa8bc:0xffcedaf8);
      }
      button(14,302,imported?124:190,"Применить",true,()->{
         BetaSystem.replace(draft);if(tab==0)Assist.reply("Готово! Конфиг применён. В Configs есть кнопка отката.");draft=null;offset=0;status="Готово. Откат доступен в Configs";
      });
      if(imported)button(144,302,145,"Сохранить копию",false,this::keepCopy);
      button(imported?295:212,302,imported?111:194,"Отмена",false,()->{draft=null;status="";offset=0;});
   }
   private void plan(){
      if(input.isBlank())return;
      Assist.ask(input);input=status="";offset=0;
   }
   private int rise(int index){
      if(!motion)return 0;
      double t=Math.clamp((System.nanoTime()-entered)/210000000.0-index*.12,0,1);
      return (int)Math.round(9*Math.pow(1-t,3));
   }
   private List<String> wrap(String message){
      List<String> lines=new ArrayList<>();
      String row="";
      for(String word:message.split(" ")){
         String joined=row.isEmpty()?word:row+" "+word;
         if(Ui.w(textRenderer,joined)<=308){row=joined;continue;}
         if(!row.isEmpty())lines.add(row);
         row="";
         for(int i=0;i<word.length();){
            int end=word.offsetByCodePoints(i,1);
            String ch=word.substring(i,end);i=end;
            if(Ui.w(textRenderer,row+ch)>308){lines.add(row);row="";}
            row+=ch;
         }
      }
      lines.add(row);
      return lines;
   }
   private void bubbles(List<String> rows,boolean bot,int top,int bottom){
      int size=bot?Assist.history.size():rows.size();
      limit=Math.max(0,size-1);offset=Math.clamp(offset,0,limit);
      if(size==0)label("Начни разговор первым",24,top+12,340,0xffbecbee);
      for(int i=offset;i<size && bottom-top>=24;i++){
         var line=bot?Assist.history.get(size-i-1):null;
         String s=bot?Assist.visible(line,motion):rows.get(i);
         boolean mine=bot?line.mine():s.startsWith("Я  ·  ");
         if(!bot && mine)s=s.substring(6);
         var lines=wrap(s);
         int h=12+lines.size()*12;
         if(bottom-h<top){
            if(i!=offset)break;
            int capacity=(bottom-top-12)/12;
            lines=lines.subList(0,capacity);
            lines.set(capacity-1,Ui.trim(textRenderer,lines.getLast(),290)+"…");
            h=12+12*capacity;
         }
         int w=24;
         for(String part:lines)w=Math.max(w,Ui.w(textRenderer,part)+20);
         int x=mine?405-w:42,y=bottom-h;
         if(!mine){
            if(bot)Ui.tex(g,"quarry_mark",14,y+2,21,21,128,-1);
            else avatar(Roster.get(peer),14,y+2,20);
         }
         if(mine)Ui.themeBand(g,x,y,w,h,9,Config.theme(),.73F);
         else LiquidUI.surface(g,x,y,w,h,9,0xff242f47);
         Ui.ring(g,x,y,w,h,9,0x24cfcaff);
         for(int k=0;k<lines.size();k++)label(lines.get(k),x+10,y+7+k*12,w-16,-1);
         if(!bot && !mine && s.matches(".*Quarry [0-9]{6}$")){
            String code=s.substring(s.length()-6);
            hits.add(new Hit(x,y,w,h,()->{select(1);dismiss();importing=true;shortInput=code;status="Проверь код и нажми «Посмотреть»";}));
            if(mx>=x && mx<x+w && my>=y && my<y+h)Ui.ring(g,x,y,w,h,9,Config.uiAccent());
         }
         bottom=y-6;
      }
      if(offset>0)button(326,330,80,"К новым",false,()->offset=0);
   }
   private void assistant(){
      Assist.hello();
      label("Quarry Assist   ·   Локально",15,49,195,0xffcbbcff);
      if(!Assist.request.isEmpty())button(212,43,102,"Изменения",true,()->draft(Profiles.plan(Assist.request)));
      button(319,43,87,"Новый чат",false,()->{Assist.clear();Assist.hello();offset=0;input=status="";});
      bubbles(List.of(),true,70,248);
      for(int i=0;i<4;i++){int j=i;button(14+i*99,259+rise(i),95,Profiles.prompts[i],false,()->{input=Profiles.prompts[j];plan();});}
      field("Напиши сообщение или попроси собрать конфиг…",292);
      button(312,297,94,"Отправить",true,this::plan);
   }
   private void save() throws IOException{
      String name=input.strip();
      if(!name.matches("[A-Za-z0-9_-]{1,48}")){status="Имя профиля — латиница, цифры, _ и -";return;}
      if(profiles.stream().anyMatch(name::equalsIgnoreCase) && !overwrite.equals(name)){overwrite=name;status="Нажми ещё раз для перезаписи";return;}
      BetaSystem.saveProfile(name);latest=name;if(folder!=0)CollectionsIndex.set(name,folder);entered=System.nanoTime();offset=0;profiles=BetaSystem.names();overwrite="";input="";status="Сохранено  ·  Нажми «Получить код» рядом с "+name;
   }
   private int span=W;
   private boolean waiting,importing;
   private String shortInput="",sharing="",latest="";
   private Share.Ticket ticket;
   private static Share.Ticket recentTicket;
   private static String recentProfile="",recentPayload="";
   private boolean imported;
   private void loadCode(String received)throws Exception{
      var plan=Profiles.readCode(received);
      dismiss();draft(plan);imported=true;
   }
   private void keepCopy()throws IOException{
      String name=BetaSystem.saveCopy(draft);
      draft=null;imported=false;offset=folder=0;latest=name;
      profiles=BetaSystem.names();status="Сохранено без применения  ·  "+name;
   }
   private int job;

   private void dismiss(){
      job++;waiting=importing=false;ticket=null;sharing=shortInput=status="";
   }
   private void transfer(String name,String raw)throws Exception{
      if(waiting)return;
      if(BetaSystem.safe){status="Обмен отключён в безопасном режиме";return;}
      boolean publish=name!=null;
      String data=publish?Profiles.exportCode(BetaSystem.inspect(name)):Share.normalize(raw);
      sharing=publish?name:"";status="";
      if(publish && recentTicket!=null && recentTicket.until()>System.nanoTime()
         && recentProfile.equals(name) && data.equals(recentPayload)){ticket=recentTicket;return;}
      waiting=true;
      int token=++job;
      var mc=client;
      Thread worker=new Thread(()->{
         try{
            var result=publish?Share.send(data,Share::relay):null;
            String received=publish?null:Share.receive(data,Share::relay);
            mc.execute(()->{
               if(job!=token || mc.currentScreen!=this)return;
               waiting=false;
               if(publish){ticket=recentTicket=result;recentProfile=name;recentPayload=data;return;}
               try{loadCode(received);}
               catch(Exception invalid){status="Не удалось прочитать конфиг";}
            });
         }catch(Exception ex){
            mc.execute(()->{
               if(job!=token || mc.currentScreen!=this)return;
               waiting=false;sharing="";
               status=ex instanceof java.io.EOFException?"Код не найден или истёк":"Ошибка обмена. Проверь сеть или используй длинный код";
            });
         }
      },"quarry-config");
      worker.setDaemon(true);worker.start();
   }
   private void receive()throws Exception{
      if(waiting)return;
      if(shortInput.startsWith("QV7-")){
         loadCode(shortInput);return;
      }
      try{transfer(null,shortInput);}
      catch(IllegalArgumentException e){status="Нужны 6 цифр, например 042731";}
   }
   private void digits(int x,String raw){
      String value=raw.replace("-","").replace(" ","");
      if(value.startsWith("QV7")){
         label("Длинный код QV7",x+21,139,296,-1);return;
      }
      for(int i=0;i<6;i++){
         int cell=x+23+49*i+(i>=3?6:0);
         boolean next=importing && value.length()==i;
         LiquidUI.surface(g,cell,122,42,43,10,0xcf0b0d1d);
         Ui.ring(g,cell,122,42,43,10,next?Config.uiAccent():0x43c7cdfe);
         String digit=i<value.length()?value.substring(i,i+1):next?"|":"·";
         float size=1.95F;
         Ui.text(g,textRenderer,digit,cell+21-Math.round(Ui.width(textRenderer,digit,true)*size/2),135,i<value.length()?-1:0xff8686a8,size,true,false);
      }
   }
   private void sharePanel(){
      int x=(span-340)/2;
      LiquidUI.surface(g,x,79,340,195,16,0xfa141728);
      Ui.themeBand(g,x+20,79,300,2,1,Config.theme(),.9F);
      Ui.ring(g,x,79,340,195,16,0x505f70be);
      label(importing?"Вписать код друга":"Код профиля   /   "+sharing,x+20,98,300,-1);
      if(waiting){
         label(importing?"Проверяю код…":"Создаю код и проверяю загрузку…",x+20,152,300,0xffcfbaff);
      }else if(importing){
         digits(x,shortInput);
         label("Перед применением покажу изменения",x+20,176,300,0xffb3bdda);
         button(x+20,201,145,"Вставить",false,()->{shortInput="";append(client.keyboard.getClipboard());});
         button(x+175,201,145,"Посмотреть",true,this::receive);
      }else if(ticket!=null){
         long seconds=Math.max(0,(ticket.until()-System.nanoTime())/1000000000L);
         if(seconds>0)digits(x,ticket.code());
         else label("Код истёк",x+20,137,300,0xffffb58d);
         LiquidUI.surface(g,x+20,190,300,2,1,0x31ffffff);
         if(seconds>0)Ui.themeBand(g,x+20,190,Math.max(1,Math.round(300*seconds/3600F)),2,1,Config.theme(),1);
         label(String.format(Locale.ROOT,"%02d:%02d  ·  Доступ у всех, кто знает код",seconds/60,seconds%60),x+20,176,300,0xffcabfff);
         if(seconds>0)button(x+20,201,300,"Скопировать код",true,()->{client.keyboard.setClipboard(ticket.code());status="Код скопирован";});
      }
      button(x+20,236,300,"Назад",false,this::dismiss);
   }
   private Map<String,FriendBook.Detail> pending;
   private boolean editingLabel;
   private String savedDraft="";
   @Override public void onFilesDropped(List<java.nio.file.Path> paths){
      if(paths.size()!=1 || draft!=null || importing || !sharing.isEmpty() || waiting || tab!=1 && tab!=2)return;
      if(tab==2 && (Config.get("streamer") || !peer.isEmpty()))return;
      try{
         var src=Legacy.read(paths.getFirst());
         if(tab==2){
            var batch=FriendBook.parse(src);
            if(batch.isEmpty())throw new IOException();
            pending=batch;offset=0;status="Существующие метки сохранятся";
         }else{
            var r=Legacy.convert(src);
            draft(r.plan());imported=true;
            status="HappyVisual  ·  распознано "+r.matched()+"  ·  пропущено "+r.skipped().size();
            changes=new ArrayList<>(changes);
            for(String n:r.skipped())changes.add("Пропуск  /  "+n);
         }
      }catch(Exception ex){status="Проверь раздел и формат файла HappyVisual";}
   }
   private void confirmFriends(){
      var names=new ArrayList<>(pending.keySet());
      range(names.size(),9);
      label("HappyVisual  /  "+names.size()+" контактов",16,52,380,-1);
      for(int i=0;i<9 && offset+i<names.size();i++){
         String n=names.get(i+offset);
         var d=pending.get(n);
         label(n,18,80+i*23,108,-1);
         label(d.label(),130,80+i*23,164,0xffcab6ff);
         label(d.date(),300,80+i*23,104,0xffafc0d5);
      }
      button(14,298,188,"Объединить",true,()->{
         FriendBook.merge(pending);pending=null;offset=0;input="";Roster.update(client);status="Список обновлён";
      });
      button(210,298,194,"Отмена",false,()->{pending=null;offset=0;status="";});
   }
   private void configs(){
      if(importing || !sharing.isEmpty()){sharePanel();return;}
      int extra=span-W,side=extra>=184?184:0,left=14+side,right=span-14;
      int top=side>0?86:140,rows=side>0?6:5,pitch=side>0?40:38;
      int fw=(right-left-16)/5;
      for(int i=0;i<CollectionsIndex.folders.length;i++){
         int j=i;button(left+i*(fw+4),43,fw,CollectionsIndex.folders[i],folder==i,()->{folder=j;offset=0;entered=System.nanoTime();});
      }
      var visible=profiles.stream().filter(n->folder==0 || CollectionsIndex.get(n)==folder)
         .sorted(Comparator.comparing((String n)->CollectionsIndex.get("*"+n)==0).thenComparing(n->!n.equals(latest))).toList();
      if(side>0){
         LiquidUI.surface(g,14,43,171,275,12,0xe1191c33);
         label("Новый профиль",24,55,148,-1);
         field("Имя профиля",171);
         button(23,103,153,"Сохранить",true,this::save);
         button(23,130,153,"Вписать код",false,()->{dismiss();importing=true;});
         button(23,157,153,"Управление",false,()->client.setScreen(new BetaScreen(this,1)));
         button(23,184,153,"Откат",false,this::undo);
         label("Обмен через ntfy.sh",24,227,149,0xffcbb7ff);
         label("Код действует 1 час",24,245,149,0xffaebbd9);
         label("Перетащи конфиг",24,273,149,0xffaebbd9);
         label("HappyVisual сюда",24,290,149,0xffaebbd9);
      }else{
         field("Имя профиля",194);
         button(214,73,92,"Сохранить",true,this::save);
         button(312,73,94,"Откат",false,this::undo);
         button(14,102,130,"Вписать код",false,()->{dismiss();importing=true;});
         button(150,102,110,"Управление",false,()->client.setScreen(new BetaScreen(this,1)));
         label("Перетащи файл HV",270,109,137,0xffcbb7ff);
      }
      range(visible.size(),rows);
      if(visible.isEmpty())label("Сохрани профиль или открой код друга",left,top+10,right-left,0xffbdc7de);
      String server=Utility.server(client);
      for(int i=0;i<rows && offset+i<visible.size();i++){
         String name=visible.get(offset+i);int y=top+i*pitch+rise(i);
         LiquidUI.surface(g,left,y-6,right-left,33,9,0xff1a2338);
         if(name.equals(latest))Ui.ring(g,left,y-6,right-left,33,9,Config.uiAccent());
         boolean star=CollectionsIndex.get("*"+name)>0;
         int color=CollectionsIndex.get("#"+name);
         int theme=color==0?Config.theme():new int[]{0,6,4,7,8}[color];
         Ui.themeBand(g,left+4,y+1,4,19,2,theme,.95F);
         button(left+11,y,20,star?"★":"☆",star,()->{CollectionsIndex.set("*"+name,star?0:1);offset=0;});
         label(name,left+34,y+6,right-left-316,-1);
         secondary.add(new Hit(left,y,right-left-280,22,()->CollectionsIndex.set("#"+name,(color+1)%5)));
         if(mx>=left && mx<right-280 && my>=y && my<y+22)
            label("ПКМ  ·  цвет профиля",right-126,top-16,126,0xffead6ff);
         int group=CollectionsIndex.get(name);
         button(right-278,y,49,group==0?"Папка":CollectionsIndex.folders[group],false,()->{
            CollectionsIndex.set(name,(group+1)%CollectionsIndex.folders.length);
            status="Папка   /   "+CollectionsIndex.folders[CollectionsIndex.get(name)];
         });
         button(right-225,y,67,"Просмотр",false,()->draft(BetaSystem.inspect(name)));
         boolean linked=name.equals(Utility.servers.get(server));
         button(right-154,y,61,linked?"Отвязать":"Сервер",linked,()->{
            if(server.isBlank()){status="Сначала подключись к серверу";return;}
            if(linked)Utility.servers.remove(server);else Utility.servers.put(server,name);
            Utility.save();status=linked?"Привязка снята":"Smart Profiles  ·  При следующем входе";
         });
         button(right-89,y,84,"Получить код",true,()->transfer(name,null));
         secondary.add(new Hit(right-89,y,84,21,()->{
            client.keyboard.setClipboard(Profiles.exportCode(BetaSystem.inspect(name)));status="Длинный код профиля скопирован";
         }));
      }
   }
   private final List<Hit> secondary=new ArrayList<>();
   private void undo()throws IOException{
      if(BetaSystem.hasUndo()){BetaSystem.undo();status="Восстановлено";}else status="Нет резервной копии";
   }
   private int friendFilter;
   private String removeName="";
   private long removeUntil;
   private void add(){
      String n=input.strip();
      if(!n.matches("[a-zA-Z0-9_]{1,16}")){status="Проверь ник игрока";return;}
      if(client.player!=null && client.player.getName().getString().equalsIgnoreCase(n)){status="Это твой ник";return;}
      if(!Friends.all().contains(n.toLowerCase(Locale.ROOT)))Friends.add(n);
      Roster.update(client);peer=n.toLowerCase(Locale.ROOT);input="";offset=0;status=Config.get("friends")?"В списке друзей":"Включи Friends для записи входящих ЛС";
   }
   private void saveLabel()throws IOException{
      FriendBook.update(peer,new FriendBook.Detail(FriendBook.clean(input),FriendBook.get(peer).addedAt()));
      editingLabel=false;input=savedDraft;status="Метка сохранена локально";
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
   private void avatar(Roster.Contact c,int x,int y,int size){
      if(c.face!=null)net.minecraft.client.gui.PlayerSkinDrawer.draw(g,c.face,x,y,size);
      else{
         Ui.themeBand(g,x,y,size,size,6,Config.theme(),.7F);
         String initial=c.name.substring(0,1).toUpperCase(Locale.ROOT);
         label(initial,x+(size-Ui.w(textRenderer,initial))/2,y+size/2-4,size,-1);
      }
      LiquidUI.surface(g,x+size-7,y+size-7,10,10,5,0xff11192a);
      LiquidUI.surface(g,x+size-5,y+size-5,6,6,3,c.online()?0xff65efbb:0xff949fb8);
   }
   private void friends(){
      if(Config.get("streamer")){label("Личные сообщения скрыты в Streamer Mode",15,50,382,-1);return;}
      if(pending!=null){confirmFriends();return;}
      if(peer.isEmpty()){
         var all=Friends.all();
         long count=all.stream().filter(n->Roster.get(n).online()).count();
         label(count+" / "+all.size()+" на сервере",15,51,132,0xff99ebcb);
         String[] filters={"Все","Онлайн","Избранные","Новые ЛС"};
         for(int i=0;i<4;i++){
            int id=i;
            button(146+66*i,44,62,filters[i],friendFilter==i,()->{friendFilter=id;offset=0;entered=System.nanoTime();});
         }
         field("Поиск или ник нового друга",288);button(309,73,97,"Добавить",true,this::add);
         String query=input.strip().toLowerCase(Locale.ROOT);
         var people=all.stream().filter(n->n.contains(query) || FriendBook.get(n).label().toLowerCase(Locale.ROOT).contains(query)).filter(n->switch(friendFilter){
            case 1->Roster.get(n).online();case 2->CollectionsIndex.pinned(n);case 3->Utility.unread.containsKey(n);default->true;
         }).sorted(Comparator.comparing((String n)->!CollectionsIndex.pinned(n)).thenComparing(n->!Utility.unread.containsKey(n)).thenComparing(n->!Roster.get(n).online()).thenComparing(n->n)).toList();
         range(people.size(),5);
         label("Перетащи файл данных HappyVisual для импорта",17,325,385,0xff9cadd0);
         if(people.isEmpty())label(all.isEmpty()?"Введи полный ник и нажми «Добавить»":"Нет совпадений. Попробуй другой фильтр",18,122,375,0xffbcccea);
         for(int i=0;i<5 && offset+i<people.size();i++){
            String n=people.get(offset+i);int y=105+i*44+rise(i);
            var c=Roster.get(n);
            boolean over=mx>=14 && mx<406 && my>=y && my<y+40;
            int unread=Utility.unread.getOrDefault(n,0);
            int hue=c.online()?0xff78edbd:0xff929aba;
            LiquidUI.panel(g,14,y,392,40,11,over?0xf32a2c4c:0xea181d31);
            Ui.ring(g,14,y,392,40,11,over?Config.uiAccent():0x2cffffff);
            LiquidUI.surface(g,16,y+11,2,18,1,hue);
            avatar(c,21,y+6,27);
            Ui.text(g,textRenderer,Ui.trim(textRenderer,c.name,86),56,y+7,-1,.94F,true,false);
            label(c.online()?"Онлайн  ·  "+c.ping():"Офлайн",145,y+7,88,hue);
            var log=Utility.conversations.getOrDefault(n,List.of());
            String tag=FriendBook.get(n).label();
            label(!tag.isBlank()?"◆  "+tag:log.isEmpty()?(c.online()?c.mode()+"   ·   ":"")+c.activity():log.getFirst(),56,y+23,174,unread>0?0xffe5dcff:0xffa8b1ce);
            Action open=()->{peer=n;offset=0;input=status="";entered=System.nanoTime();};
            hits.add(new Hit(14,y,220,40,open));
            boolean pin=CollectionsIndex.pinned(n);
            button(236,y+9,24,pin?"★":"☆",pin,()->CollectionsIndex.set("@"+n,pin?0:1));
            button(264,y+9,72,unread==0?"Открыть":"ЛС  +"+unread,unread>0,open);
            boolean confirm=removeName.equals(n) && System.nanoTime()<removeUntil;
            button(341,y+9,60,confirm?"Точно?":"Убрать",confirm,()->{
               if(!confirm){removeName=n;removeUntil=System.nanoTime()+3_000_000_000L;return;}
               Friends.remove(n);Utility.unread.remove(n);CollectionsIndex.set("@"+n,0);removeName="";
            });
         }
      }else{
         if(offset==0)Utility.unread.remove(peer);
         var c=Roster.get(peer);
         var rows=Utility.conversations.getOrDefault(peer,List.of());
         LiquidUI.panel(g,14,44,392,79,12,0xeb181c32);
         Ui.ring(g,14,44,392,79,12,0x42d3c7ff);
         Ui.themeBand(g,26,44,368,1,0,Config.theme(),.8F);
         avatar(c,24,55,40);
         label(c.name,75,54,125,-1);
         label(c.online()?"Онлайн  ·  "+c.ping():"Офлайн",202,54,104,c.online()?0xff80efbe:0xffaab9cf);
         label(c.mode()+"   ·   Команда  "+c.team(),75,71,227,0xffcbbcff);
         label(FriendBook.get(peer).date()+"  ·  "+FriendBook.get(peer).label(),75,88,226,0xffb7c9e7);
         if(Config.get("party")){
            boolean member=Quick.member(peer);
            button(22,99,164,member?"Party  ·  Убрать из группы":"+  Добавить в Party",member,
                  ()->status=Quick.party(client,new String[]{member?"remove":"add",peer}));
         }else label("Статус на текущем сервере",24,106,170,0xff95a8c5);
         button(310,76,89,"Копировать ник",false,()->{client.keyboard.setClipboard(c.name);status="Ник скопирован";});
         if(recentTicket!=null && recentTicket.until()>System.nanoTime()){
            button(199,99,200,"Вставить код · "+recentProfile,false,()->{
               if(recentTicket.until()<=System.nanoTime()){status="Код истёк";return;}
               if(!input.isBlank()){status="Сначала очисти поле сообщения";return;}
               input="Quarry "+recentTicket.code();status="Код вставлен. Для отправки нажми «Отправить»";
            });
         }
         button(310,51,89,"К друзьям",false,()->select(2));
         button(310,128,89,"Метка",editingLabel,()->{
            if(editingLabel){input=savedDraft;editingLabel=false;}
            else{savedDraft=input;input=FriendBook.get(peer).label();editingLabel=true;}
         });
         bubbles(rows,false,152,266);
         if(editingLabel){
            label("Личная метка  ·  до 32 символов  ·  пустая удалит метку",14,276,396,0xffcdbbff);
            field("Название или заметка",292);
            button(312,297,94,"Сохранить",true,this::saveLabel);return;
         }
         label("ЛС через /msg. Администрация сервера может их читать.",14,276,396,0xffffd499);
         field("Сообщение для "+c.name,292);
         button(312,297,94,c.online()?"Отправить":"Офлайн",c.online(),this::send);
      }
   }
   private int channel;
   private static final String[] channels={"Все","ЛС","Друзья","Упоминания"};
   private void chat(){
      label("История чата    /    Нажми на сообщение для копирования",15,49,391,-1);
      if(Config.get("streamer")){status="История скрыта в Streamer Mode";return;}
      if(Config.get("chatsearch"))field("Поиск по чату",392);
      boolean tabsOn=Config.get("chattabs");
      if(tabsOn)for(int i=0;i<4;i++){
         int k=i;button(14+i*99,101,95,channels[k],channel==k,()->{channel=k;offset=0;});
      }
      history(Utility.messages.stream().filter(s->(!tabsOn||FieldKit.tab(channel,s))&&s.toLowerCase(Locale.ROOT).contains(input.toLowerCase(Locale.ROOT))).toList(),tabsOn?128:105,tabsOn?10:11);
   }
   private void history(List<String> rows,int y,int n){
      range(rows.size(),n);
      for(int i=0;i<n && offset+i<rows.size();i++){
         String s=rows.get(offset+i);int top=y+i*19;
         if(my>=top && my<top+18)LiquidUI.surface(g,14,top,392,18,4,0x354e6999);
         label(s,18,top+5,383,0xffe5ebfc);
         hits.add(new Hit(14,top,392,18,()->{if(Config.get("chatcopy")){client.keyboard.setClipboard(s);status="Скопировано";}}));
      }
   }
   private boolean exporting;
   private void editPhoto(int mode){
      if(exporting)return;
      if(!photos.ready()){status="Сначала сделай снимок";return;}
      exporting=true;status="Сохранение копии…";
      photos.edit(mode).whenComplete((path,error)->net.minecraft.client.MinecraftClient.getInstance().execute(()->{
         exporting=false;
         if(error!=null){status="Ошибка записи копии";return;}
         if(client!=null&&client.currentScreen==this&&tab==4)run(()->{photos.scan();photos.select(path);status="Сохранена копия в screenshots";});
      }));
   }
   private void gallery(){
      if(!Config.get("gallery")&&!Config.get("photoedit")){label("Включи Screenshot Manager в Helper",15,50,390,-1);return;}
      photos.draw(g);
      if(Config.get("photoedit")){
         button(14,45,122,"Обрезать 80%",false,()->editPhoto(0));
         button(141,45,122,"Зеркало",false,()->editPhoto(1));
         button(268,45,138,"Чёрно-белое",false,()->editPhoto(2));
      }
      button(14,300,80,"←",false,()->photos.move(-1));
      button(325,300,81,"→",false,()->photos.move(1));
      label(photos.title(),102,307,215,-1);
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      int x=point(c.x(),width,span),y=point(c.y(),height,H);
      if(c.button()==0 || c.button()==1)for(Hit h:(c.button()==0?hits:secondary))if(x>=h.x && x<h.x+h.w && y>=h.y && y<h.y+h.h){run(h.fn);break;}
      return true;
   }
   @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
      int step=-(int)Math.signum(dy);
      if(tab==4)run(()->photos.move(step));else offset=Math.clamp(offset+((draft==null && (tab==0 || !peer.isEmpty()))?-step:step),0,limit);
      return true;
   }
   private void append(String text){
      if(waiting || ticket!=null || pending!=null)return;
      if(importing){
         String s=(shortInput+text.strip());
         if(s.startsWith("QV7-") && s.length()<=65536)shortInput=s;
         else{
            s=s.replace(" ","").toUpperCase(Locale.ROOT);
            if(!s.matches("[A-Z0-9]{0,3}-?[A-Z0-9]{0,3}") || s.startsWith("-")){
               status="Вставь код целиком без лишних символов";return;
            }
            shortInput=s;
         }
         status="";
         return;
      }
      if(draft!=null || tab>=4 || tab==3 && !Config.get("chatsearch"))return;
      int max=editingLabel?32:tab==1?48:tab==2 && peer.isEmpty()?16:220;
      text.codePoints().filter(c->!Character.isISOControl(c)).limit(max).forEach(c->{if(input.length()+Character.charCount(c)<=max)input+=Character.toString(c);});
      offset=0;overwrite="";
   }
   @Override public boolean charTyped(CharInput c){append(Character.toString(c.codepoint()));return true;}
   @Override public boolean keyPressed(KeyInput k){
      int code=k.key();
      if(code==256 && editingLabel){editingLabel=false;input=savedDraft;return true;}
      if(pending!=null){if(code==256)select(2);return true;}
      if(code==256){if(importing || !sharing.isEmpty()){dismiss();return true;}if(draft!=null){draft=null;offset=0;status="";}else if(!peer.isEmpty())select(2);else close();return true;}
      if(draft!=null || waiting || ticket!=null)return true;
      if(importing){
         if(code==259 && !shortInput.isEmpty()){shortInput=shortInput.substring(0,shortInput.length()-1);status="";}
         if((k.modifiers()&2)!=0 && code==86){shortInput="";append(client.keyboard.getClipboard());}
         if((k.modifiers()&2)!=0 && code==65)shortInput="";
         if(code==257 || code==335)run(this::receive);
         return true;
      }
      if(code==259 && !input.isEmpty()){input=input.substring(0,input.offsetByCodePoints(input.length(),-1));offset=0;}
      if((k.modifiers()&2)!=0 && code==86)append(client.keyboard.getClipboard());
      if((k.modifiers()&2)!=0 && code==65)input="";
      if(code==257 || code==335)run(()->{if(tab==0)plan();if(tab==1)save();if(tab==2 && !Config.get("streamer")){if(peer.isEmpty())add();else if(editingLabel)saveLabel();else send();}});
      return true;
   }
}
