package quarry.client;

import com.google.gson.JsonParser;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

final class Share {
   private static final String ALPHABET="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
   private static final SecureRandom rng=new SecureRandom();
   private static final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
   private static final int CHUNK=3600;
   record Ticket(String code,long until){}
   record Page(String data,long now){}
   interface Transport { Page request(String topic,String body)throws Exception; }
   static String normalize(String input){
      String s=input.strip().replace("-","").toUpperCase(Locale.ROOT);
      if(!s.matches("[A-HJ-NP-Z2-9]{6}"))throw new IllegalArgumentException();
      return s.substring(0,3)+"-"+s.substring(3);
   }
   static String generate(){
      StringBuilder b=new StringBuilder();
      for(int i=0;i<6;i++)b.append(ALPHABET.charAt(rng.nextInt(ALPHABET.length())));
      return normalize(b.toString());
   }
   private static byte[] digest(String s)throws Exception{
      return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
   }
   private static String topic(String code)throws Exception{
      return "qv8-"+HexFormat.of().formatHex(digest("topic/"+code),0,20);
   }
   private static Cipher cipher(String code,byte[] nonce,int mode)throws Exception{
      Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
      c.init(mode,new SecretKeySpec(digest("profile/"+code),"AES"),new GCMParameterSpec(128,nonce));
      return c;
   }
   static Page relay(String topic,String body)throws Exception{
      String url="https://ntfy.sh/"+topic+(body==null?"/json?poll=1&since=1h":"");
      var b=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(9));
      if(body!=null)b.POST(HttpRequest.BodyPublishers.ofString(body));
      var res=http.send(b.build(),HttpResponse.BodyHandlers.ofInputStream());
      try(var stream=res.body()){
         if(res.statusCode()!=200)throw new IOException();
         byte[] bytes=stream.readNBytes(131073);
         if(bytes.length>131072)throw new IOException();
         long now=res.headers().firstValue("Date").map(s->ZonedDateTime.parse(s,DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond()).orElseGet(()->Instant.now().getEpochSecond());
         return new Page(new String(bytes,StandardCharsets.UTF_8),now);
      }
   }
   static Ticket send(String payload,Transport net)throws Exception{
      if(payload.length()>65536)throw new IOException();
      for(int attempt=0;attempt<3;attempt++){
         String code=generate(),topic=topic(code);
         if(!net.request(topic,null).data.isBlank())continue;
         long start=System.nanoTime();
         byte[] nonce=new byte[12];rng.nextBytes(nonce);
         byte[] encrypted=cipher(code,nonce,Cipher.ENCRYPT_MODE).doFinal(payload.getBytes(StandardCharsets.UTF_8));
         String data=Base64.getUrlEncoder().encodeToString(nonce)+Base64.getUrlEncoder().encodeToString(encrypted);
         int n=(data.length()+CHUNK-1)/CHUNK;
         for(int i=0;i<n;i++){
            String msg="QV8 "+i+" "+n+" "+data.substring(i*CHUNK,Math.min(data.length(),(i+1)*CHUNK));
            var result=JsonParser.parseString(net.request(topic,msg).data).getAsJsonObject();
            if(!msg.equals(result.get("message").getAsString()))throw new IOException();
         }
         if(!receive(code,net).equals(payload))throw new IOException();
         return new Ticket(code,start+3_600_000_000_000L);
      }
      throw new IOException();
   }
   static String receive(String input,Transport net)throws Exception{
      String code=normalize(input);
      Page page=net.request(topic(code),null);
      if(page.data.isBlank())throw new EOFException();
      String[] parts=null;
      for(String line:page.data.lines().toList()){
         if(line.isBlank())continue;
         var obj=JsonParser.parseString(line).getAsJsonObject();
         long at=obj.get("time").getAsLong();
         if(at<=page.now-3600 || at>page.now+10)throw new EOFException();
         String[] a=obj.get("message").getAsString().split(" ",4);
         if(a.length!=4 || !a[0].equals("QV8") || a[3].length()>CHUNK)throw new IOException();
         int i=Integer.parseInt(a[1]),n=Integer.parseInt(a[2]);
         if(n<1 || n>25 || i<0 || i>=n)throw new IOException();
         if(parts==null)parts=new String[n];
         if(parts.length!=n || parts[i]!=null)throw new IOException();
         parts[i]=a[3];
      }
      if(parts==null || Arrays.asList(parts).contains(null))throw new IOException();
      String data=String.join("",parts);
      var decoder=Base64.getUrlDecoder();
      byte[] nonce=decoder.decode(data.substring(0,16));
      return new String(cipher(code,nonce,Cipher.DECRYPT_MODE).doFinal(decoder.decode(data.substring(16))),StandardCharsets.UTF_8);
   }
}
