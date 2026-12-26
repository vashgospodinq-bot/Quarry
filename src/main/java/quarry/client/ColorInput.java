package quarry.client;

final class ColorInput {
   static int parseColor(String value){
      if(value==null||value.length()>50)return -1;
      String s=value.trim();
      if(s.matches("#?[A-Fa-f0-9]{6}"))return Integer.parseInt(s.replace("#",""),16);
      String[] parts=s.split("[, ]+",-1);
      if(parts.length!=3)return -1;
      int v=0;
      for(String part:parts){
         if(!part.matches("[0-9]{1,3}"))return -1;
         int n=Integer.parseInt(part);
         if(n>255)return -1;
         v=(v<<8)|n;
      }
      return v;
   }
}
