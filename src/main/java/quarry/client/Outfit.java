package quarry.client;

import java.util.StringJoiner;

/** One immutable render snapshot. Never apply a remote outfit to the local Config. */
record Outfit(int hat,int mask,int cape,int wings,int pet,int wear,int back,
              int wingSize,int wingColor,int haloColor,int accent,int secondary,int tints,long collection) {
   static final Outfit EMPTY=new Outfit(0,0,0,0,0,0,0,100,0,4,0,0,0,0L);
   private static int get(String key){return Config.setting("cosmetics",key);}
   static Outfit local(){
      if(BetaSystem.safe)return EMPTY;
      int tints=0;
      for(int i=0;i<7;i++)tints|=get(CosmeticStyle.KEYS[i])<<(3*i);
      tints|=get("mascot")<<21 | get("wrist")<<25 | get("wristTint")<<29;
      return new Outfit(get("hat"),get("mask"),get("cape")==1?1+get("capestyle"):0,
         Config.get("wings")?1+Config.setting("wings","model"):0,get("pet"),get("wear"),get("sword"),
         Config.setting("wings","size"),Config.setting("wings","color"),get("haloColor"),
         Config.accent()&0xffffff,Config.accent2()&0xffffff,tints,localPieces());
   }
   static long localPieces(){
      long bits=0;
      for(int i=0;i<6;i++)bits|=(long)Config.setting("collectionfx",i==5?"diamond":CollectionFX.keys[i])<<(7*i);
      return bits;
   }
   int piece(int slot){
      int id=(int)((collection>>>(7*slot))&127L);
      return id<CollectionFX.ids[Math.min(4,slot)].length?id:0;
   }
   int mascot(){return Math.min(9,(tints>>>21)&15);}
   int wrist(){return (tints>>>25)&15;}
   int color(int slot,int original){if(slot==7)return CosmeticStyle.resolve(tints>>>29,original);return CosmeticStyle.resolve((tints>>>(3*slot))&7,original);}
   int wing(double phase){return Gfx.palette(wingColor,phase,accent|0xff000000,secondary|0xff000000);}
   int halo(){return color(1,Gfx.palette(haloColor,0,accent|0xff000000,secondary|0xff000000));}
   String encode(){
      var out=new StringJoiner(",");
      for(int v:new int[]{hat,mask,cape,wings,pet,wear,back,wingSize,wingColor,haloColor,accent,secondary,tints})
         out.add(Integer.toUnsignedString(v,36));
      return collection==0?out.toString():out.add(Long.toString(collection,36)).toString();
   }
   private static final int[] MAX={Solstice.HATS.length-1,Solstice.MASKS.length-1,17,Solstice.WINGS.length-1,Solstice.PETS.length-1,29,3,160,6,6,0xffffff,0xffffff,Integer.MAX_VALUE};
   static Outfit decode(String data){
      if(data.length()>90)return null;
      String[] parts=data.split(",",-1);
      if(parts.length!=MAX.length && parts.length!=MAX.length+1)return null;
      long bits=0;
      int[] v=new int[MAX.length];
      try{
         if(parts.length>MAX.length){
            bits=Long.parseLong(parts[MAX.length],36);
            if(bits<0 || bits>=(1L<<42))return null;
         }
         for(int i=0;i<v.length;i++){
            if(i==12){v[i]=Integer.parseUnsignedInt(parts[i],36);if(((v[i]>>>21)&15)>9||((v[i]>>>25)&15)>10)return null;continue;}
            v[i]=Integer.parseInt(parts[i],36);
            if(v[i]<0 || v[i]>MAX[i])return null;
         }
      }catch(NumberFormatException ignored){return null;}
      if(v[7]<60)return null;
      return new Outfit(v[0],v[1],v[2],v[3],v[4],v[5],v[6],v[7],v[8],v[9],v[10],v[11],v[12],bits);
   }
}
