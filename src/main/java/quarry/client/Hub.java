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
   private int scope,recall,order;
   private String buffer="",anchor="",versus="";
   private JsonObject original,baseline;
   private final Map<String,String> tags=new HashMap<>();
   private final Map<String,Long> modified=new HashMap<>();
   private String lookup="";
   private List<String[]> matches=List.of();
   private void historyStep(int step){
      var sent=Assist.history.stream().filter(Assist.Line::mine).map(Assist.Line::text).toList();
      if(sent.isEmpty())return;
      if(recall==0)buffer=input;
      recall=Math.clamp(recall+step,0,sent.size());
      input=recall==0?buffer:sent.get(sent.size()-recall);
      offset=0;
   }
   private void snapshotNow()throws IOException{
      String name="Silk-"+java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd-HHmmss"));
      java.nio.file.Files.createDirectories(BetaSystem.profiles());
      java.nio.file.Files.writeString(BetaSystem.file(name),Config.snapshot().toString(),java.nio.file.StandardOpenOption.CREATE_NEW);
      profiles=BetaSystem.names();latest=name;folder=offset=0;starred=false;input=overwrite="";status="Снимок сохранён  /  "+name;
   }
   private void scope(int i){
      scope=i;offset=0;draft=SilkDesk.blend(baseline,original,i);changes=Profiles.diff(draft);
   }
   private void compare(String name)throws IOException{
      if(anchor.isEmpty()||anchor.equals(name)){
         anchor=anchor.isEmpty()?name:"";
         status=anchor.isEmpty()?"Сравнение отменено":"ПКМ по второму профилю для сравнения";
         return;
      }
      var a=BetaSystem.inspect(anchor);var b=BetaSystem.inspect(name);
      changes=SilkDesk.compare(a,b);draft=b;versus=anchor+"  →  "+name;anchor="";
      imported=false;offset=0;status="Сравнение  /  настройки не меняются";
   }
   private void glass(int x,int y,int w,int h,int color){
      LiquidUI.panel(g,x,y,w,h,12,0xcc101427);
      Ui.ring(g,x,y,w,h,12,0x36ffffff);
      int length=w-30;
      double time=motion?System.nanoTime()*1e-9:0;
      for(int i=0;i<length;i++){
         float p=i/(float)length;
         int a=(int)(Math.sin(Math.PI*p)*(72+120*Math.pow(.5+.5*Math.sin(p*6-time*1.6),3)));
         g.fill(x+15+i,y,x+16+i,y+1,a<<24|(color&0xffffff));
      }
   }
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
      renaming="";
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
      else LiquidUI.surface(g,x,y,w,21,7,Ui.lerp(0xff20253e,Config.uiAccent(),glow));
      if(!on)Ui.ring(g,x,y,w,21,7,0x23cdcaff);
      if(on)Ui.ring(g,x,y,w,21,7,0x58ffffff);
      if(glow>0)Ui.ring(g,x,y,w,21,7,((int)(132*glow)<<24)|0xffffff);
      String show=Ui.trim(textRenderer,s,w-7);
      label(show,x+(w-Ui.w(textRenderer,show))/2,y+7,w-4,-1);
      hits.add(new Hit(x,y,w,21,fn));
   }
   private void field(String hint,int w){
      int y=tab==0 || tab==2&&!peer.isEmpty()?296:72;
      LiquidUI.surface(g,14,y,w,24,8,0xff090d1c);Ui.ring(g,14,y,w,24,8,input.isEmpty()?0x66b5bde1:Config.uiAccent());
      Ui.rrect(g,17,y+7,2,10,1,Config.uiAccent());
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
      secondary.clear();tip="";
      fit=Math.min(width/(float)W,height/(float)H);
      span=(tab==1 && draft==null || tab==2 && pending==null && peer.isEmpty())?Math.clamp((int)(width/fit),W,812):W;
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
      if(draft!=null || tab==0)glass(7,40,W-14,289,Config.uiAccent());
      if(draft!=null)preview();
      else switch(tab){
         case 0->assistant();
         case 1->configs();
         case 2->friends();
         case 3->chat();
         case 4->gallery();
         case 5->profile();
      }
      label(!tip.isEmpty()?tip:status.isEmpty()?"Esc  /  Назад     ·     Колесо  /  Прокрутка":status,15,337,307,status.isEmpty()?0xff8592af:0xffcbbeff);
      m.popMatrix();g=null;
   }
   static Hub composite(JsonObject plan){
      Hub hub=new Hub(null,1);hub.draft(plan);hub.imported=true;return hub;
   }
   private void draft(JsonObject plan){
      imported=false;entered=System.nanoTime();original=plan;baseline=Config.snapshot();versus="";scope(0);status="До подтверждения настройки не изменятся";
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
         int[] preview=Spectrum.read(draft,"stop",new int[]{draft.get("customA").getAsInt(),draft.get("customB").getAsInt()});
         for(int i=0;i<160;i++)g.fill(235+i,81,236+i,95,Spectrum.sample(preview,i/159F));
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
      boolean comparing=!versus.isEmpty();
      label((comparing?versus:"Изменения")+"    /    "+changes.size(),18,49,comparing?380:125,-1);
      if(!comparing)for(int i=0;i<4;i++){
         int j=i;button(148+i*65,43,62,SilkDesk.scopes[i],scope==i,()->scope(j));
      }
      if(changes.isEmpty())label("Нет отличий",20,82,180,0xff9decd6);
      range(changes.size(),13);
      for(int i=0;i<13 && i+offset<changes.size();i++){
         String row=changes.get(i+offset);
         int ry=70+i*17+rise(i);
         if(i%2==0)Ui.rrect(g,15,ry-2,201,15,5,0x10ffffff);
         if(mx>=15&&mx<216&&my>=ry-2&&my<ry+13)tip=row;
         label(row,19,ry,196,row.startsWith("+")?0xff88f4ce:row.startsWith("−")?0xffffa8bc:0xffcedaf8);
      }
      if(comparing){
         button(14,302,190,"К профилям",false,()->{draft=null;offset=0;status="";});
         button(212,302,194,"Посмотреть второй",true,()->draft(draft));return;
      }
      button(224,260,182,"Копировать изменения",false,()->{client.keyboard.setClipboard(String.join("\n",changes));status="Список скопирован";});
      button(14,302,imported?124:190,"Применить",true,()->{
         BetaSystem.replace(draft);if(tab==0)Assist.reply("Готово! Конфиг применён. В Configs есть кнопка отката.");draft=null;offset=0;status="Готово. Откат доступен в Configs";
      });
      if(imported)button(144,302,145,"Сохранить копию",false,this::keepCopy);
      button(imported?295:212,302,imported?111:194,"Отмена",false,()->{draft=null;status="";offset=0;});
   }
   private void plan(){
      if(input.isBlank())return;
      recall=0;Assist.ask(input);input=status="";offset=0;
      if(Assist.pending!=null){draft(Assist.pending);Assist.pending=null;}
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
         if(bot){
            int bx=x,by=y;
            if(mx>=bx&&mx<bx+w&&my>=by&&my<by+h){
               Ui.ring(g,bx,by,w,h,9,0x999faaff);
               tip=mine?"ЛКМ  /  Редактировать      ПКМ  /  Скопировать":"ПКМ  /  Скопировать ответ";
            }
            secondary.add(new Hit(x,y,w,h,()->{client.keyboard.setClipboard(line.text());status="Скопировано";}));
            if(mine)hits.add(new Hit(x,y,w,h,()->{input=line.text();recall=0;offset=0;}));
         }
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
      for(int i=0;i<9;i++){
         int h=motion?3+(int)(9*(.5+.5*Math.sin(i*.9+System.nanoTime()*4e-9))):4+i%3*3;
         Ui.rrect(g,18+i*3,54-h/2,2,h,1,Config.themeColor(Config.theme(),i*.12));
      }
      label("Quarry Assist  /  локально",52,49,154,0xffd6d1ff);
      if(status.isEmpty())tip="↑ ↓  история    ·    Tab  дополнить    ·    ПКМ  копировать";
      if(!Assist.request.isEmpty())button(212,43,102,"Изменения",true,()->draft(Profiles.plan(Assist.request)));
      button(319,43,87,"Новый чат",false,()->{Assist.clear();Assist.hello();recall=offset=0;buffer="";input=status="";});
      bubbles(List.of(),true,70,248);
      if(!lookup.equals(input)){lookup=input;matches=SilkDesk.find(input);}
      if(!matches.isEmpty()){
         int step=396/matches.size();
         for(int i=0;i<matches.size();i++){
            var f=matches.get(i);boolean active=Config.saved(f[1]);
            int x=14+i*step;
            if(mx>=x&&mx<x+step&&my>=259&&my<280)tip=f[3];
            button(x,259,step-4,(active?"− ":"+ ")+f[2],active,()->{
               var plan=Config.snapshot();plan.addProperty(f[1],!active);draft(plan);
            });
         }
      }
      int count=matches.isEmpty()?Assist.results.size():0;
      for(int i=0;i<count;i++){
         var f=Assist.results.get(i);
         int step=396/count;
         button(14+i*step,259+rise(i),step-4,Ui.trim(client.textRenderer,f[2],step-16),true,()->{
            Assist.results=List.of();
            if(!Config.saved(f[1])){Assist.reply("Уже выключено: "+f[2]);return;}
            var snapshot=Config.snapshot();
            snapshot.addProperty(f[1],false);
            draft(snapshot);
         });
      }
      if(count==0 && matches.isEmpty())for(int i=0;i<4;i++){int j=i;button(14+i*99,259+rise(i),95,Profiles.prompts[i],false,()->{input=Profiles.prompts[j];plan();});}
      field("Напиши сообщение или попроси собрать конфиг…",292);
      button(312,297,94,"Отправить",true,this::plan);
   }
   private void save() throws IOException{
      String name=input.strip();
      if(!name.matches("[A-Za-z0-9_-]{1,48}")){status="Имя профиля — латиница, цифры, _ и -";return;}
      if(!renaming.isEmpty()){
         if(profiles.stream().anyMatch(name::equalsIgnoreCase)){status="Имя уже занято";return;}
         BetaSystem.rename(renaming,name);
         latest=name;input=renaming="";offset=0;profiles=BetaSystem.names();summary.clear();status="Профиль переименован";return;
      }
      if(profiles.stream().anyMatch(name::equalsIgnoreCase) && !overwrite.equals(name)){overwrite=name;status="Нажми ещё раз для перезаписи";return;}
      BetaSystem.saveProfile(name);summary.remove(name);starred=false;latest=name;if(folder!=0)CollectionsIndex.set(name,folder);entered=System.nanoTime();offset=0;profiles=BetaSystem.names();overwrite="";input="";status="Сохранено  ·  Нажми «Получить код» рядом с "+name;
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
      draft=null;imported=false;offset=folder=0;latest=name;input=renaming="";starred=false;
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
            status="Импорт  ·  распознано "+r.matched()+"  ·  пропущено "+r.skipped().size();
            changes=new ArrayList<>(changes);
            for(String n:r.skipped())changes.add("Пропуск  /  "+n);
         }
      }catch(Exception ex){status="Проверь раздел и формат файла JSON";}
   }
   private void confirmFriends(){
      var names=new ArrayList<>(pending.keySet());
      range(names.size(),9);
      label("Импорт  /  "+names.size()+" контактов",16,52,380,-1);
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
   private String renaming="",tip="";
   private boolean starred;
   private final Map<String,String> summary=new HashMap<>();
   private static final int[] swatches={0xff9470ee,0xffed78ac,0xff4f95ed,0xff36c7ad,0xffe79a5c};
   private void banner(int x,int y,int w,int h,int color,boolean active){
      boolean over=mx>=x&&mx<x+w&&my>=y&&my<y+h;
      float k=motion?hover.computeIfAbsent(900000+x+4096*y,z->new Smooth()).to(over?1:0,18):over?1:0;
      LiquidUI.panel(g,x,y,w,h,9,Ui.lerp(0xf016161e,0xfa282837,k));
      int bh=h-24;
      Ui.rrect(g,x+1,y+1,w-2,bh,8,Ui.lerp(0xff24232c,color,.42f+k*.16f));
      for(int j=0;j<64;j++){
         int start=x+6+(w-12)*j/64,end=x+6+(w-12)*(j+1)/64;
         g.fill(start,y+1,end,y+bh,((64-j)<<24)|(color&0xffffff));
      }
      int shine=(int)((w-40)*(.5+.5*Math.sin((motion?System.nanoTime()*1e-9:0)+x*.02+y*.04)));
      Ui.rrect(g,x+9+shine,y+1,21,1,0,0x66ffffff);
      Ui.ring(g,x,y,w,h,9,active?color:Ui.lerp(0x24ffffff,0x92ffffff,k));
   }
   private void tool(int x,int y,String icon,String hint,boolean on,Action fn){
      boolean hot=mx>=x&&mx<x+18&&my>=y&&my<y+18;
      if(hot)tip=hint;
      if(hot || on)Ui.rrect(g,x,y,18,18,5,on?0x60bf94ff:0x32ffffff);
      Modern.icon(g,"configs/"+icon,x+4,y+4,10,on?0xffffe197:hot?-1:0xffdbdfed,switch(icon){
         case "star","star_filled"->22;case "trash"->15;case "check","load"->14;case "pencil"->7;
         case "share"->16;case "globe"->28;case "palette"->21;case "folder"->19;default->2;});
      hits.add(new Hit(x,y,18,18,fn));
   }
   private String describe(String name){
      try{
         var data=BetaSystem.inspect(name);
         int count=0;StringBuilder active=new StringBuilder();
         for(var f:Config.FEATURES)if(data.has(f[1]) && data.get(f[1]).getAsBoolean()){
            count++;active.append(f[2]).append('|').append(f[1]).append('|');
         }
         tags.put(name,active.toString().toLowerCase(Locale.ROOT));
         var date=java.nio.file.Files.getLastModifiedTime(BetaSystem.file(name)).toInstant().atZone(java.time.ZoneId.systemDefault());
         modified.put(name,date.toInstant().toEpochMilli());
         return count+" вкл.  ·  "+date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yy  HH:mm"));
      }catch(Exception e){return "Проверь файл профиля";}
   }
   private void configs(){
      if(importing || !sharing.isEmpty()){sharePanel();return;}
      tip="";
      int right=span-14;
      button(span-232,12,94,"Снимок",false,()->{if(renaming.isEmpty())snapshotNow();});
      button(span-134,12,88,new String[]{"По имени","Сначала новые","По активности"}[order],order!=0,()->{order=(order+1)%3;offset=0;});
      if(status.isEmpty())tip="ПКМ  сравнить два профиля   ·   #rain  поиск по модулю";
      int fw=(span-28-5*4)/6;
      for(int i=0;i<CollectionsIndex.folders.length;i++){
         int j=i;button(14+i*(fw+4),43,fw,CollectionsIndex.folders[i],folder==i,()->{folder=j;offset=0;entered=System.nanoTime();});
      }
      button(14+5*(fw+4),43,fw,"★",starred,()->{starred=!starred;offset=0;});
      field(renaming.isEmpty()?"Поиск или имя профиля":"Новое имя",span-251);
      button(right-218,73,93,renaming.isEmpty()?"+ Сохранить":"Переименовать",true,this::save);
      button(right-120,73,67,renaming.isEmpty()?"По коду":"Отмена",false,()->{
         if(!renaming.isEmpty()){renaming=input="";return;}dismiss();importing=true;
      });
      button(right-48,73,48,"Откат",false,this::undo);
      String query=renaming.isEmpty()?input.strip().toLowerCase(Locale.ROOT):"";
      boolean byModule=query.startsWith("#");
      if(byModule||order!=0)for(String name:profiles)summary.computeIfAbsent(name,this::describe);
      Comparator<String> sort=switch(order){
         case 1->Comparator.comparingLong((String n)->modified.getOrDefault(n,0L)).reversed();
         case 2->Comparator.comparingLong((String n)->tags.getOrDefault(n,"").chars().filter(c->c=='|').count()).reversed();
         default->String.CASE_INSENSITIVE_ORDER;
      };
      var visible=profiles.stream().filter(n->folder==0 || CollectionsIndex.get(n)==folder)
         .filter(n->!starred || CollectionsIndex.get("*"+n)>0)
         .filter(n->byModule?tags.getOrDefault(n,"").contains(query.substring(1)):n.toLowerCase(Locale.ROOT).contains(query))
         .sorted(Comparator.comparing((String n)->CollectionsIndex.get("*"+n)==0).thenComparing(sort)).toList();
      int cols=Math.clamp((span-21)/184,2,4),w=(span-28-7*(cols-1))/cols;
      range((visible.size()+cols-1)/cols,3);
      if(visible.isEmpty())label("Нет профилей. Сохрани настройки или перетащи профиль JSON",18,127,span-36,0xffbdc7de);
      String server=Utility.server(client);
      for(int i=0;i<cols*3 && offset*cols+i<visible.size();i++){
         String name=visible.get(offset*cols+i);
         int x=14+i%cols*(w+7),y=103+i/cols*76+rise(i/cols);
         int color=CollectionsIndex.get("#"+name),group=CollectionsIndex.get(name);
         boolean star=CollectionsIndex.get("*"+name)>0,linked=name.equals(Utility.servers.get(server));
         banner(x,y,w,69,color==0?Config.uiAccent():swatches[color],name.equals(latest)||name.equals(anchor));
         Modern.icon(g,"configs/file",x+9,y+11,19,-1,19);
         Ui.text(g,textRenderer,Ui.trim(textRenderer,name,w-67),x+34,y+9,-1,1,true,false);
         label(summary.computeIfAbsent(name,this::describe),x+34,y+25,w-40,0xffe0dcf6);
         tool(x+w-24,y+5,star?"star_filled":"star","Закрепить профиль",star,()->{CollectionsIndex.set("*"+name,star?0:1);offset=0;});
         if(name.equals(anchor))Ui.ring(g,x,y,w,69,9,0xff8aefca);
         secondary.add(new Hit(x,y,w,44,()->compare(name)));
         Action view=()->draft(BetaSystem.inspect(name));
         hits.add(new Hit(x,y,w,44,view));
         int gap=(w-28)/8,bx=x+5,by=y+48;
         tool(bx,by,"load","Просмотреть и применить",false,view);
         tool(bx+gap,by,"save","Обновить текущими настройками",false,()->{
            if(!renaming.isEmpty())return;
            if(!overwrite.equals(name)){overwrite=name;status="Ещё раз для перезаписи "+name;return;}
            BetaSystem.saveProfile(name);summary.remove(name);overwrite="";latest=name;status="Обновлено";
         });
         tool(bx+gap*2,by,"pencil","Переименовать",renaming.equals(name),()->{renaming=name;input="";status="Введи новое имя для "+name;});
         tool(bx+gap*3,by,"copy","Создать копию",false,()->{
            latest=BetaSystem.saveCopy(BetaSystem.inspect(name));profiles=BetaSystem.names();input=renaming="";folder=offset=0;starred=false;status="Сохранено  ·  "+latest;
         });
         tool(bx+gap*4,by,"palette","Сменить цвет  ·  ПКМ сброс",false,()->CollectionsIndex.set("#"+name,(color+1)%5));
         secondary.add(new Hit(bx+gap*4,by,18,18,()->CollectionsIndex.set("#"+name,0)));
         tool(bx+gap*5,by,"folder","Папка  /  "+CollectionsIndex.folders[group],group!=0,()->CollectionsIndex.set(name,(group+1)%5));
         tool(bx+gap*6,by,"globe",linked?"Отвязать от сервера":"Привязать к серверу",linked,()->{
            if(server.isBlank()){status="Сначала подключись к серверу";return;}
            if(linked)Utility.servers.remove(server);else Utility.servers.put(server,name);Utility.save();
         });
         tool(bx+gap*7,by,"share","Получить код на час · ntfy.sh  /  ПКМ длинный код",false,()->transfer(name,null));
         secondary.add(new Hit(bx+gap*7,by,18,18,()->{client.keyboard.setClipboard(Profiles.exportCode(BetaSystem.inspect(name)));status="Код скопирован";}));
         boolean confirm=name.equals(removeName) && System.nanoTime()<removeUntil;
         tool(bx+gap*8,by,"trash",confirm?"Подтвердить перенос в архив":"В архив",confirm,()->{
            if(!confirm){removeName=name;removeUntil=System.nanoTime()+3000000000L;status="Повторный клик переместит профиль в архив";return;}
            BetaSystem.rename(name,null);summary.remove(name);profiles=BetaSystem.names();renaming=input=removeName="";status="Файл в quarry_profiles/archive";
         });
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
         int bw=(span-44)/5;
         String[] filters={"Друзья","Онлайн","★ Избранные","Новые ЛС","Сервер"};
         for(int i=0;i<filters.length;i++){
            int id=i;
            button(14+(bw+4)*i,44,bw,filters[i],friendFilter==i,()->{friendFilter=id;offset=0;entered=System.nanoTime();});
         }
         field("Поиск по нику или метке",span-140);
         button(span-120,73,106,"+ Добавить",true,this::add);
         String query=input.strip().toLowerCase(Locale.ROOT);
         Map<String,net.minecraft.client.network.PlayerListEntry> server=new TreeMap<>();
         if(friendFilter==4 && client.getNetworkHandler()!=null)for(var e:client.getNetworkHandler().getPlayerList()){
            String name=e.getProfile().name();
            if(!name.equalsIgnoreCase(client.getSession().getUsername()) && name.matches("[a-zA-Z0-9_]{1,16}"))
               server.put(name.toLowerCase(Locale.ROOT),e);
         }
         var people=(friendFilter==4?server.keySet():all).stream()
            .filter(n->n.contains(query) || FriendBook.get(n).label().toLowerCase(Locale.ROOT).contains(query))
            .filter(n->switch(friendFilter){
               case 1->Roster.get(n).online();case 2->CollectionsIndex.pinned(n);case 3->Utility.unread.containsKey(n);default->true;
            }).sorted(Comparator.comparing((String n)->!CollectionsIndex.pinned(n)).thenComparing(n->!server.containsKey(n) && !Roster.get(n).online()).thenComparing(n->n)).toList();
         int cols=Math.clamp((span-21)/184,2,4),w=(span-28-7*(cols-1))/cols;
         range((people.size()+cols-1)/cols,3);
         if(people.isEmpty())label(friendFilter==4?"На сервере нет других игроков":"Введите ник или перетащите файл контактов JSON",18,127,span-36,0xffbdc7de);
         for(int i=0;i<cols*3 && offset*cols+i<people.size();i++){
            String n=people.get(offset*cols+i);
            boolean known=all.contains(n);
            var c=known?Roster.get(n):new Roster.Contact(n);
            if(!known){
               c.entry=server.get(n);c.name=c.entry.getProfile().name();c.face=c.entry.getSkinTextures();
            }
            boolean pin=CollectionsIndex.pinned(n);
            int unread=Utility.unread.getOrDefault(n,0);
            int x=14+i%cols*(w+7),y=104+i/cols*70+rise(i/cols);
            banner(x,y,w,63,known?swatches[Math.floorMod(n.hashCode(),5)]:0xff536071,pin);
            avatar(c,x+7,y+6,26);
            Ui.text(g,textRenderer,Ui.trim(textRenderer,c.name,w-72),x+41,y+8,-1,1,true,false);
            String note=FriendBook.get(n).label();
            label(!known?"Игрок на сервере":note.isBlank()?"Добавить метку":note,x+41,y+23,w-49,0xffe1daed);
            int by=y+42;
            label(c.online()?"●  "+c.ping():"Офлайн",x+8,by+5,w-116,c.online()?0xff79e8ba:0xffb1abbe);
            if(!known){
               button(x+w-83,by-2,78,"+ В друзья",true,()->{
                  if(!Friends.add(c.name)){status="Не удалось добавить";return;}
                  Roster.update(client);status=c.name+" теперь в друзьях";
               });continue;
            }
            Action open=()->{peer=n;offset=0;input=status="";entered=System.nanoTime();};
            Action edit=()->{open.run();savedDraft="";input=FriendBook.get(n).label();editingLabel=true;};
            tool(x+w-23,y+3,pin?"star_filled":"star","В избранное",pin,()->CollectionsIndex.set("@"+n,pin?0:1));
            hits.add(new Hit(x+37,y+20,w-38,18,edit));
            hits.add(new Hit(x,y,w,39,open));
            tool(x+w-109,by,"copy","Копировать ник",false,()->{client.keyboard.setClipboard(c.name);status="Ник скопирован";});
            tool(x+w-88,by,"pencil","Изменить метку",false,edit);
            button(x+w-67,by-2,39,unread>0?"+"+unread:"ЛС",unread>0,open);
            boolean confirm=removeName.equals(n) && System.nanoTime()<removeUntil;
            tool(x+w-23,by,"trash",confirm?"Нажми ещё раз для удаления":"Удалить из друзей",confirm,()->{
               if(!confirm){removeName=n;removeUntil=System.nanoTime()+3000000000L;status="Нажми ещё раз для удаления "+c.name;return;}
               Friends.remove(n);Utility.unread.remove(n);CollectionsIndex.set("@"+n,0);removeName=status="";
            });
         }
         label(all.stream().filter(n->Roster.get(n).online()).count()+" / "+all.size()+" онлайн     ·     Импорт JSON перетаскиванием",16,316,span-32,0xffa6abc4);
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
      if(code==256 && !renaming.isEmpty()){input=renaming=status="";return true;}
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
      if(!sharing.isEmpty())return true;
      if(tab==0){
         if(code==265||code==264){historyStep(code==265?1:-1);return true;}
         if(code==258){var options=SilkDesk.find(input);if(!options.isEmpty())input=options.getFirst()[2];return true;}
      }
      if(tab==1&&renaming.isEmpty()&&(k.modifiers()&2)!=0&&code==83){run(this::snapshotNow);return true;}
      if(code==259 && !input.isEmpty()){input=input.substring(0,input.offsetByCodePoints(input.length(),-1));offset=0;}
      if((k.modifiers()&2)!=0 && code==86)append(client.keyboard.getClipboard());
      if((k.modifiers()&2)!=0 && code==65)input="";
      if(code==257 || code==335)run(()->{if(tab==0)plan();if(tab==1)save();if(tab==2 && !Config.get("streamer")){if(peer.isEmpty())add();else if(editingLabel)saveLabel();else send();}});
      return true;
   }
}
