package quarry.client;

import java.util.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public final class AltScreen extends Screen {
   private static final int W=446,H=278,ROWS=5;
   private static final String RU="йцукенгшщзфывапролджячсмить", EN="qwertyuiopasdfghjklzxcvbnm";
   private final Screen parent;
   private final Smooth intro=new Smooth();
   private final Smooth[] hover={new Smooth(),new Smooth(),new Smooth(),new Smooth(),new Smooth()};
   private record Hit(int x,int y,int w,int h,Runnable action){
      boolean inside(double a,double b){return a>=x&&b>=y&&a<x+w&&b<y+h;}
   }
   private final List<Hit> hits=new ArrayList<>();
   private String query="",nick="",notice="",confirm="";
   private boolean searching,stars;
   private int offset,limit,mx,my;
   private long expires;
   private float scale=1,left,top;
   public AltScreen(Screen parent){super(Text.literal("Quarry Accounts"));this.parent=parent;}
   @Override public void close(){client.setScreen(parent);}
   @Override public void renderBackground(DrawContext g,int x,int y,float delta){}
   private void label(DrawContext g,String text,int x,int y,int w,int ink){
      Ui.draw(g,textRenderer,Ui.trim(textRenderer,text,w),x,y,ink,false);
   }
   private void button(DrawContext g,int x,int y,int w,String name,boolean accent,Runnable action){
      Hit hit=new Hit(x,y,w,21,action);
      boolean hot=hit.inside(mx,my);
      if(accent)Ui.themeBand(g,x,y,w,21,7,Config.theme(),hot?1F:.8F);
      else Ui.rrect(g,x,y,w,21,7,hot?0x51ffffff:0x1affffff);
      String s=Ui.trim(textRenderer,name,w-4);
      Ui.draw(g,textRenderer,s,x+(w-Ui.w(textRenderer,s))/2,y+7,
         name.equals("×")&&hot?0xffff94ae:name.equals("★")?0xffffd280:-1,false);
      hits.add(hit);
   }
   private void field(DrawContext g,int x,int y,int w,boolean search,String hint){
      boolean focus=searching==search;
      String value=search?query:nick;
      Ui.rrect(g,x,y,w,24,8,0x98070817);
      Ui.ring(g,x,y,w,24,8,focus?Config.uiAccent():0x32ffffff);
      boolean caret=focus&&System.currentTimeMillis()/500%2==0;
      label(g,value.isEmpty()?hint:value+(caret?"|":""),x+8,y+8,w-14,value.isEmpty()?0xffa0a7be:-1);
      hits.add(new Hit(x,y,w,24,()->searching=search));
   }
   // Stable, local identicons keep the manager usable without a skin provider.
   private void avatar(DrawContext g,String name,int x,int y,int size){
      int seed=name.toLowerCase(Locale.ROOT).hashCode()*0x9e3779b9;
      int col=Config.themeColor(Config.theme(),(seed&255)*.024);
      Ui.rrect(g,x,y,size,size,size/3,Ui.lerp(0xff12162c,col,.42F));
      int step=size/7;
      for(int j=0;j<5;j++)for(int i=0;i<5;i++){
         int bit=j*3+Math.min(i,4-i);
         if((seed>>>bit&1)==0 && !(i==2&&j==2))continue;
         int a=x+(size-5*step)/2+i*step,b=y+(size-5*step)/2+j*step;
         Ui.fill(g,a,b,a+step,b+step,Ui.lerp(col,-1,.82F-j*.11F));
      }
   }
   private void tell(String s){notice=s;expires=System.nanoTime()+3_000_000_000L;}
   private void add(){
      if(!Alts.valid(nick)){tell("Нужно 3–16 символов · A–Z, 0–9, _");return;}
      if(Alts.contains(nick)){tell("Такой ник уже есть");return;}
      if(!Alts.add(nick)){tell("Не удалось записать файл");return;}
      query=nick;nick="";offset=0;stars=false;searching=true;tell("Добавлено · выбери «Войти»");
   }
   private void switchTo(String name){
      tell(Alts.use(client,name)?name==null?"Сессия лаунчера восстановлена":"Выбран "+name:"Не удалось сменить профиль");
   }
   private void remove(String name){
      if(!confirm.equals(name)||System.nanoTime()>=expires){
         confirm=name;tell("Повтори × для удаления "+name);return;
      }
      confirm="";tell(Alts.remove(name)?"Профиль удалён":"Ошибка записи");
   }
   @Override public void render(DrawContext g,int mouseX,int mouseY,float delta){
      Wallpaper.draw(g,width,height);
      g.fillGradient(0,0,width,height,0x9d080918,0xe5060711);
      float a=Config.setting("menustyle","motion")==3?1:intro.to(1,17);
      scale=Math.min(1.35F,Math.min((width-10F)/W,(height-10F)/H));
      left=(width-W*scale)/2;top=(height-H*scale)/2+7*(1-a);
      mx=(int)Math.floor((mouseX-left)/scale);my=(int)Math.floor((mouseY-top)/scale);
      hits.clear();
      var m=g.getMatrices();float old=Ui.GA;
      m.pushMatrix();
      try{
         m.translate(left,top);m.scale(scale,scale);Ui.GA=a;
         drawManager(g);
      }finally{Ui.GA=old;m.popMatrix();}
   }
   private void drawManager(DrawContext g){
      String current=client.getSession().getUsername();
      var all=Alts.list();
      int muted=0xffb2bbd7,accent=Ui.lerp(Config.uiAccent(),-1,.55F);
      LiquidUI.panel(g,0,0,W,H,19,0xf0080b19);
      Ui.tex(g,"quarry_mark",14,10,22,22,128,-1);
      Ui.text(g,textRenderer,"Профили",43,15,-1,1.24F,true,false);
      button(g,410,10,23,"×",false,this::close);
      Ui.themeBand(g,15,39,416,1,0,Config.theme(),.74F);
      LiquidUI.panel(g,13,49,151,216,13,0xf6141730);
      avatar(g,current,25,61,36);
      label(g,"СЕЙЧАС",69,66,85,0xff92ebcf);
      label(g,Alts.offline()?"Локально":"Лаунчер",69,81,85,muted);
      label(g,current,25,106,127,-1);
      if(Alts.offline())button(g,24,121,129,"Вернуть сессию",false,()->switchTo(null));
      else button(g,24,121,129,"Копировать ник",false,()->{client.keyboard.setClipboard(current);tell("Ник скопирован");});
      label(g,"Новый локальный ник",25,158,130,accent);
      field(g,24,174,129,false,"Введи ник");
      button(g,24,205,129,"+  Добавить",true,this::add);
      button(g,24,232,129,"Случайный ник",false,()->{nick=Alts.random();searching=false;});
      field(g,175,49,179,true,"Поиск  ·  Ctrl + F");
      button(g,360,50,73,stars?"★  Избранное":"☆  Все",stars,()->{stars=!stars;offset=0;});
      var rows=all.stream().filter(n->!stars||Alts.pinned(n))
         .filter(n->n.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
         .sorted(Comparator.comparing((String n)->!Alts.pinned(n)).thenComparing(String.CASE_INSENSITIVE_ORDER)).toList();
      limit=Math.max(0,rows.size()-ROWS);offset=Math.clamp(offset,0,limit);
      label(g,rows.size()+" / "+all.size(),326,17,78,muted);
      if(rows.isEmpty())label(g,all.isEmpty()?"Добавь первый ник слева":"Нет совпадений",188,148,222,muted);
      for(int i=0;i<ROWS&&i+offset<rows.size();i++){
         String n=rows.get(offset+i);
         int y=81+34*i;
         boolean active=current.equalsIgnoreCase(n),hot=mx>=175&&mx<429&&my>=y&&my<y+30;
         float v=hover[i].to(hot?1:0,20);
         LiquidUI.panel(g,175,y,254,30,9,Ui.lerp(active?0xf13e3264:0xe914192c,0xff414661,v));
         if(active)Ui.ring(g,175,y,254,30,9,Config.uiAccent());
         avatar(g,n,180,y+4,22);
         label(g,n,208,y+11,108,active?accent:-1);
         button(g,318,y+4,21,Alts.pinned(n)?"★":"☆",false,()->{if(!Alts.pin(n))tell("Ошибка записи");});
         if(active)label(g,"Выбран",346,y+11,53,0xff91efc8);
         else button(g,343,y+4,54,"Войти",false,()->switchTo(n));
         if(!active)button(g,401,y+4,22,"×",confirm.equals(n)&&System.nanoTime()<expires,()->remove(n));
      }
      if(limit>0){
         int h=166*ROWS/rows.size();h=Math.max(8,h);
         Ui.rrect(g,432,81,2,166,1,0x30ffffff);
         Ui.rrect(g,432,81+(166-h)*offset/limit,2,h,1,accent);
      }
      label(g,Alts.failed()?"Ошибка чтения списка":System.nanoTime()<expires?notice:"Локальные ники  ·  Esc для выхода",177,255,254,muted);
   }
   @Override public boolean mouseClicked(Click c,boolean twice){
      if(c.button()!=0)return false;
      for(Hit h:hits)if(h.inside((c.x()-left)/scale,(c.y()-top)/scale)){
         h.action.run();hits.clear();return true;
      }
      return false;
   }
   @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
      offset=Math.clamp(offset-(int)Math.signum(dy),0,limit);return true;
   }
   private void edit(String s){
      if(searching){query=s;offset=0;}else nick=s;
      confirm="";notice="";expires=0;
   }
   @Override public boolean charTyped(CharInput c){
      if(c.codepoint()>65535)return false;
      char ch=(char)c.codepoint();
      int k=RU.indexOf(Character.toLowerCase(ch));
      if(k>=0)ch=Character.isUpperCase(ch)?Character.toUpperCase(EN.charAt(k)):EN.charAt(k);
      String old=searching?query:nick;
      if(old.length()<16&&ch<128&&(Character.isLetterOrDigit(ch)||ch=='_'))edit(old+ch);
      return true;
   }
   @Override public boolean keyPressed(KeyInput e){
      int k=e.key();boolean ctrl=(e.modifiers()&2)!=0;
      String old=searching?query:nick;
      if(k==256){if(searching&&!query.isEmpty())edit("");else close();}
      else if(k==258)searching=!searching;
      else if(ctrl&&k==70)searching=true;
      else if(ctrl&&k==86){
         String s=client.keyboard.getClipboard().strip();
         if(s.matches("[A-Za-z0-9_]{1,16}"))edit(s);else tell("Вставь только ник");
      }else if(k==259&&!old.isEmpty())edit(ctrl?"":old.substring(0,old.length()-1));
      else if(k==257&&!searching)add();
      else return super.keyPressed(e);
      return true;
   }
}
