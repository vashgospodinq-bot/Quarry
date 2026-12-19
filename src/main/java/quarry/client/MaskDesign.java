package quarry.client;

/** Shared silhouettes for wardrobe thumbnails and the stepped face meshes. */
public final class MaskDesign {
   private MaskDesign(){}
   public static final int[] ACCENT={0,0x52eaff,0xb394ff,0xffb654,0xf24258,0x8cecf7,0xff729e,0x65ffc5,0x92caff};
   public static final int[] BASE={0,0x394568,0x252337,0x9e213c,0xfff4d8,0x282433,0xffdbed,0x39485a,0x638ada};
   public static final String[][] ROWS={
      {},
      {"..BBBBBBBBBBBB..",".BDDDDDDDDDDDDB.","DGAAAAAAAAAAAAGD","DDAAAAAAAAGGAADD",".BDDDDDDDDDDDDB.","..BBBB....BBBB.."},
      {"BB............BB","BBA..........ABB",".BBBD......DBBB.",".BBBBBBBBBBBBBB.",".DDDBBBBBBBBDDD.","..BBBBDDDDBBBB..","..DDBBBBBBBBDD..","...BBBBAABBBB...","....DDDBBDDD...."},
      {".W............W.",".WA..........AW.",".BAA........AAB.","..BBBA.AA.ABBB..",".DBBBBAAAABBBBD.",".BAAABBBBBBAAAB.",".BDDDAABBAADDDB.","..BWWDDDDDDWWB..",".BBBBBDDDDBBBBB.",".ABBDWBBBBWDBBA.","..BBDWDDDDWDBB..","...BBWDDDDWBB...","....BBBBBBBB....","......BAAB......"},
      {".B............B.",".BB..........BB.",".BAB........BAB.",".BAAB..AA..BAAB.",".BBABBAAAABBABB.",".BBBBBBAABBBBBB.",".BADBBBBBBBBDAB.",".BBDDDBBBBDDDBB.",".BAABBDBBDBBAAB.","..BBAABBBBAABB..","..ABBBBDDBBBBA..","...BBBAAAABBB...",".....BBBBBB....."},
      {".....BBBBBB.....","...BBWWWWWWBB...","..BWWWWWWWWWWB..",".BWWWWWWWWWWWWB.",".BWDDDDWWDDDDWB.",".BWDAADWWDAADWB.","..WDDDWWWWDDDW..","..BWWWWDDWWWWB..","...BWWDDDDWWB...","...BWWWWWWWWB...","....WDWDDWDW....","....WDWDDWDW....",".....BBBBBB....."},
      {"...........A.A..","..........AAWAA.",".A........AWA...",".ABB......BBBBB.",".BWWBBBBBBWWWWB.",".BWDDWWWWWWDDWB.",".BAWWDDWWDDWWAB.","..BAAWWWWWWAAB..","...WAAWWWWAAW...",".....BWAAWB.....","......BBBB......"},
      {"B..............B","BB............BB","BAB..BBBBBB..BAB","BDBBBBDDDDBBBBDB",".BBDDAAAAAADDBB.",".DAADBWWWWBDAAD.",".DAADBWAAWBDAAD.",".BBDDBWWWWBDDBB.","..BBBBAAAABBBB..","....BBDDDDBB....","......BBBB......"},
      {".......AA.......","...A..AWWA..A...","..AWABBGGBBAWA..",".ABBBWWGGWWBBBA.","BWWBBBAAAABBBWWB",".BDDDDBBBBDDDDB.",".BADGGDDDDGGDAB.","..BBWBAAAABWBB..","...BWBWWWWBWB...","....BABWWBAB....",".....ABWWBA.....","......BGGB......",".......AA......."}
   };
   public static int ink(int kind,char material,int accent){
      return switch(material){
         case 'D' -> 0x110f21;
         case 'W' -> 0xfff8ee;
         case 'G' -> 0xe2fbff;
         case 'A' -> accent;
         default -> BASE[kind];
      };
   }
}
