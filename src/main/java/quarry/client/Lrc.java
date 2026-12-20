package quarry.client;

import java.util.*;
import java.util.regex.*;

final class Lrc {
   record Line(long ms,String text){}
   private static final Pattern TIME=Pattern.compile("\\[(\\d{1,4}):([0-5]\\d)(?:[.:](\\d{1,3}))?]");
   private static final Pattern OFFSET=Pattern.compile("(?i)\\[offset:([+-]?\\d{1,7})]");
   static List<Line> parse(String input){
      var offset=OFFSET.matcher(input);
      long shift=offset.find()?Long.parseLong(offset.group(1)):0;
      var entries=new TreeMap<Long,String>();
      for(String raw:input.split("\\R")){
         if(raw.length()>2048)continue;
         Matcher m=TIME.matcher(raw);
         var stamps=new ArrayList<Long>();int start=0;
         while(m.find() && stamps.size()<16){
            String sub=m.group(3);
            long ms=Long.parseLong(m.group(1))*60000+Integer.parseInt(m.group(2))*1000;
            if(sub!=null)ms+=Integer.parseInt((sub+"000").substring(0,3));
            stamps.add(ms-shift);start=m.end();
         }
         if(stamps.isEmpty())continue;
         String text=raw.substring(start).replaceAll("<[0-9:.]+>|[\\p{Cntrl}§]","").strip();
         for(long at:stamps)entries.put(at,text);
         if(entries.size()>4096)return List.of();
      }
      return entries.entrySet().stream().map(e->new Line(e.getKey(),e.getValue())).toList();
   }
   static int current(List<Line> lines,long ms){
      int lo=0,hi=lines.size();
      while(lo<hi){
         int mid=(lo+hi)>>>1;
         if(lines.get(mid).ms<=ms)lo=mid+1;else hi=mid;
      }
      return lo-1;
   }
}
