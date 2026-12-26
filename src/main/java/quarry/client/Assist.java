package quarry.client;

import java.util.*;
import com.google.gson.JsonObject;

/** Local conversation, kept only for the duration of this Minecraft connection. */
final class Assist {
   record Line(boolean mine,String text,long born){}
   static final List<Line> history=new ArrayList<>();
   static List<String[]> results=List.of();
   static JsonObject pending;
   static String request="";
   private static String nickname="";
   private static int joke;
   static void clear(){
      history.clear();pending=null;results=List.of();request="";nickname="";
   }
   static void hello(){
      if(history.isEmpty())reply("Привет! Я Quarry. Можешь описать, что отключить, например «убери круги при прыжке». Можем поболтать или собрать конфиг вместе. Во что играешь сегодня?");
   }
   private static void line(boolean mine,String text){
      if(history.size()>=64)history.removeFirst();
      history.add(new Line(mine,text,System.nanoTime()));
   }
   static void reply(String text){line(false,text);}
   static String visible(Line line,boolean animate){
      if(!animate || line.mine() || line!=history.getLast())return line.text();
      long elapsed=(System.nanoTime()-line.born())/1_000_000L;
      if(elapsed<330)return "Печатает"+".".repeat(1+(int)(elapsed/110));
      int n=(int)Math.min(line.text().length(),(elapsed-330)/12);
      return n==line.text().length()?line.text():line.text().substring(0,n)+"▏";
   }
   private static boolean hit(String q,String parts){
      for(String part:parts.split("\\|"))if(q.contains(part))return true;
      return false;
   }
   static void ask(String input){
      String text=input.strip();
      if(text.isEmpty())return;
      line(true,text);
      String q=text.toLowerCase(Locale.ROOT).replace('ё','е');
      results=List.of();pending=null;
      if(hit(q,"почему лагает|что грузит|просадк|нагрузк|что тормозит")){
         reply(ReleaseTools.doctor());
         var active=Arrays.stream(Config.FEATURES).filter(f->Profiles.heavy.contains(f[1])&&Config.get(f[1])).limit(4).map(f->f[2]).toList();
         if(!active.isEmpty())reply("Для сравнения попробуй по очереди выключить "+String.join(", ",active)+". Performance Guard может снижать плотность эффектов автоматически.");
         return;
      }
      if(hit(q,"как сравнить|сравни конфиг")){reply("Напиши .compare имя1 имя2 в чате игры. С одним именем сравню профиль с текущими настройками.");return;}
      if(hit(q,"хочу снег|как включить снег|сделай зиму|хочу зиму")){
         pending=Config.snapshot();pending.addProperty("yearcycle",true);
         pending.addProperty("s_yearcycle.season",4);pending.addProperty("s_yearcycle.cover",1);
         pending.addProperty("s_yearcycle.replace",1);pending.addProperty("s_yearcycle.crystals",1);
         request="";reply("Подготовил зиму с кристаллами и снегом вместо дождя. Подтверди применение.");return;
      }
      if(hit(q,"отключ|выкл|убер|убрать|найди|найти|не помню|что за функ|мешает|скрой|как называется|отруб|выруб|спряч")){
         request="";
         results=FeatureFinder.find(q,id->Config.saved(id)&&Config.get(id));
         if(results.isEmpty())reply("Среди включённых совпадений нет. Опиши, где и когда появляется эффект.");
         else reply("Нашёл среди включённых: "+String.join(", ",results.stream().map(f->f[2]).toList())+". Выбери ниже, что отключить, и подтверди изменение.");
         return;
      }
      pending=AssistSettings.propose(q);
      if(pending!=null){
         request="";
         reply("Сверь изменение в предпросмотре. Применю его только после подтверждения.");
         return;
      }
      String who=nickname.isEmpty()?"":", "+nickname;
      if(hit(q,"анализ|проверь конфиг|оцени кфг|оцени конфиг|что грузит|просадк")){
         var active=Config.FEATURES;
         var list=new ArrayList<String>();
         for(var f:active)if(Profiles.heavy.contains(f[1]) && Config.get(f[1]))list.add(f[2]);
         reply(list.isEmpty()?"Тяжёлые эффекты из моего списка отключены. При просадках попробуй уменьшить дальность прорисовки.":
            "Включено эффектов с высокой нагрузкой: "+list.size()+". Начни с "+String.join(", ",list.subList(0,Math.min(3,list.size())))+". Сравни FPS в одной точке. Могу собрать профиль «Оптимизация».");
      }else if(hit(q,"повернуть брон|развернуть брон|вертикальн|горизонтальн"))reply("Открой чат, наведи мышь на Armor и нажми ПКМ. Shift + ПКМ сбрасывает размер и позицию.");
      else if(hit(q,"мой отчет|моя статистика|как я играю"))reply(String.join(" / ",Report.rows()));
      else if(hit(q,"сюрприз|starfall"))reply("Выйди под открытое небо, открой Profile и нажми Starfall. Посмотри чуть выше горизонта!");
      else if(q.startsWith("меня зовут ") || q.startsWith("зови меня ")){
         String n=text.substring(q.startsWith("зови")?10:11).strip().split(" ")[0];
         if(n.matches("[А-Яа-яЁёA-Za-z0-9_-]{1,18}")){nickname=n;reply("Буду звать тебя "+nickname+"! Какой у тебя любимый режим?");}
         else reply("Как тебя звать? Напиши «зови меня» и имя.");
      }else if(hit(q,"как меня зовут|помнишь мое имя"))reply(nickname.isEmpty()?"Пока не знаю. Как тебя зовут?":"Конечно, "+nickname+"!");
      else if(hit(q,"как дела|как ты|как жизнь|как настроение|как сам"))reply("Отлично"+who+"! Выбираю между шахтой и закатом у воды. А как у тебя дела?");
      else if(hit(q,"груст|плохо|устал|не очень|фигово"))reply("Жаль, что так"+who+". Хочешь немного отвлечься? Могу рассказать шутку или придумать занятие в мире.");
      else if(hit(q,"анекдот|шутк|рассмеши|пошути"))reply(switch(joke++%3){
         case 0->"Крипер пришёл на день рождения. Сказал, что устроит сюрприссс. Теперь у нас бассейн.";
         case 1->"Собирался поиграть пять минут. В итоге у меня железная дорога, три кота и уже утро.";
         default->"Поставил табличку «Не копать вниз». Теперь не могу вспомнить, где спрятал сундук.";
      });
      else if(hit(q,"чем заняться|скучно|идею|что построить|задание"))reply("Попробуй построить дом прямо в скале. Оставь водопад за стеклянной стеной, а вход спрячь за книжной полкой.");
      else if(hit(q,"спасибо|спс|благодар"))reply("Всегда пожалуйста"+who+"! Если захочешь поменять конфиг, напиши, что добавить или убрать.");
      else if(hit(q,"кто ты|ты ии|что умеешь|что ты умеешь|что можешь|помощь"))reply("Я локальный помощник Quarry. Отвечаю по правилам, подбираю настройки и помню наш диалог до выхода с сервера. Попробуй «ПвП для слабого ПК».");
      else if(hit(q,"поделиться|передать конфиг|скинуть кфг|отправить конфиг"))reply("Сохрани профиль в Configs и нажми «Поделиться». Друг выбирает «Открыть по коду». Код действует час.");
      else if(hit(q,"как добавить друга|как написать|где друзья"))reply("В Friends введи ник и нажми «Добавить». Сообщения идут через /msg, когда вы на одном сервере.");
      else if(hit(q,"как открыть|где найти|как включить|как выключить|что такое|что делает")){
         for(var f:Config.FEATURES)if(q.contains(f[2].toLowerCase(Locale.ROOT))){reply(f[2]+" · "+f[3]+" Найди через Ctrl+K. Настройки открываются ПКМ в меню.");return;}
         reply("Нажми правый Shift для меню или Ctrl+K для поиска. Можешь спросить «Что делает Prism Forge?»");
      }else if(q.matches("[0-9 +,.*/()×÷-]+") && q.matches(".*[0-9].*"))reply("Получается "+Calculator.compute(text));
      else if(!request.isBlank() && hit(q,"почему|что поменял|что выбрал"))reply("Последний запрос — «"+(request.length()>130?request.substring(0,130)+"…":request)+"». Открой изменения, чтобы увидеть все переключатели. Без подтверждения я их не меняю.");
      else if(q.equals("пока") || hit(q,"до встречи|спокойной ночи"))reply("До встречи"+who+"! Пусть следующий сундук будет с алмазами.");
      else {
         boolean follow=!request.isBlank() && hit(q,"добав|убер|без |остав|еще |сделай |плюс |включ|отключ|а с |поменяй|верни");
         String next=follow?request+" "+text:text;
         if(next.length()>500)next=text;
         try{
            JsonObject plan=Profiles.plan(next);
            int count=Profiles.diff(plan).size();
            request=next;
            String kind=plan.get("optimize").getAsBoolean()?"Снизил нагрузку в проекте конфига. ":plan.get("hud_target").getAsBoolean()?"Подготовил боевой HUD. ":plan.get("compassplus").getAsBoolean()?"Собрал набор для путешествий. ":"Подобрал мягкое освещение и эффекты. ";
            reply(count==0?"У тебя уже стоят такие настройки. Попробуем другой вариант?":kind+"Изменений — "+count+". Можешь посмотреть их или уточнить, например «добавь дождь».");
         }catch(IllegalArgumentException bad){
            if(hit(q,"прив|здар|здоров|хай|hello|куку|йоу") || q.equals("ку"))reply("Привет"+who+"! Как прошла последняя игра? Или сразу подберём конфиг?");
            else if(hit(q,"крут|хорош|отлич|супер|имба|кайф|ахуен|прекрас"))reply("Вот это настрой"+who+"! Чем займёмся — дуэлями, стройкой или просто поболтаем?");
            else if(hit(q,"кфг|конфиг|настрой"))reply("Что важнее — FPS, PvP, PvE или комфорт? Можно выбрать несколько.");
            else reply("Пока не понял"+who+". Могу подсказать по моду, подобрать настройки, пошутить или предложить идею для постройки.");
         }
      }
   }
}
