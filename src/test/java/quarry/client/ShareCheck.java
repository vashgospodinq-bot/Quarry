package quarry.client;

import java.io.EOFException;
import java.util.*;
import com.google.gson.JsonObject;

/** Offline transport fixture, never contacts the relay or reads a player profile. */
public final class ShareCheck {
   static final class Cache implements Share.Transport {
      final Map<String,List<String>> cache=new HashMap<>();
      long now=100000;
      public Share.Page request(String topic,String body){
         List<String> rows=cache.computeIfAbsent(topic,k->new ArrayList<>());
         if(body==null)return new Share.Page(String.join("\n",rows),now);
         JsonObject o=new JsonObject();o.addProperty("time",now);o.addProperty("message",body);
         rows.add(o.toString());return new Share.Page(o.toString(),now);
      }
   }
   public static void main(String[] args)throws Exception{
      LegacyCheck.check();
      var lines=Lrc.parse("[offset:100]\n[00:03.456]Third\n[00:01.20][00:02.3]First\n[00:04.00]\n[bad]");
      assert lines.equals(List.of(new Lrc.Line(1100,"First"),new Lrc.Line(2200,"First"),new Lrc.Line(3356,"Third"),new Lrc.Line(3900,"")));
      assert Lrc.current(lines,1099)==-1 && Lrc.current(lines,1100)==0;
      assert Lrc.current(lines,3999)==3 && Lrc.current(lines,3355)==1;
      assert Lrc.current(Lrc.parse("[00:62]bad"),5000)==-1;
      assert Share.normalize("000007").equals("000007");
      assert Share.normalize(" 012 345 ").equals("012345");
      assert Share.normalize("abc-234").equals("ABC-234");
      assert Share.normalize("234-567").equals("234-567");
      for(String bad:List.of("","12345","1234567","12-3456","01234X")){
         try{Share.normalize(bad);throw new AssertionError(bad);}catch(IllegalArgumentException expected){}
      }
      Cache occupied=new Cache();
      int[] attempts={0};
      Share.Transport busy=(topic,body)->{
         if(attempts[0]++==0)return new Share.Page("taken",occupied.now);
         return occupied.request(topic,body);
      };
      var saved=Share.send("saved-profile",busy);
      assert attempts[0]>=4;
      assert Share.receive(saved.code(),occupied).equals("saved-profile");
      try{Share.receive("999999",new Cache());throw new AssertionError("missing");}catch(EOFException expected){}
      for(int n:new int[]{100,6200,65532}){
         Cache relay=new Cache();
         String payload="QV7-"+"x".repeat(n);
         var result=Share.send(payload,relay);
         String code=result.code();
         assert code.matches("[0-9]{6}");
         var rows=relay.cache.values().iterator().next();
         assert rows.stream().noneMatch(s->s.contains(payload)||s.length()>4096);
         Collections.reverse(rows);
         relay.now+=3599;
         assert payload.equals(Share.receive(code.toLowerCase(Locale.ROOT).replace("-",""),relay));
         relay.now++;
         try{Share.receive(code,relay);throw new AssertionError("expired");}catch(EOFException expected){}
         relay.now--;
         rows.add(rows.getFirst());
         try{Share.receive(code,relay);throw new AssertionError("duplicate");}catch(java.io.IOException expected){}
         rows.removeLast();rows.removeFirst();
         try{Share.receive(code,relay);throw new AssertionError("incomplete");}catch(java.io.IOException expected){}
      }
      System.out.println("Share tests passed");
   }
}
