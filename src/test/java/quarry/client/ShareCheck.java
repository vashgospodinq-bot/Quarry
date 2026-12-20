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
      for(int n:new int[]{100,6200,65532}){
         Cache relay=new Cache();
         String payload="QV7-"+"x".repeat(n);
         var result=Share.send(payload,relay);
         String code=result.code();
         assert code.matches("[A-Z2-9]{3}-[A-Z2-9]{3}");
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
