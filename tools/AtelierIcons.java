import quarry.client.MaskDesign;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

// Compile together with src/main/java/quarry/client/MaskDesign.java.
public class AtelierIcons {
   static BufferedImage image;
   static Graphics2D g;
   static void start(){
      image=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
      g=image.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
   }
   static void box(int x,int y,int w,int h,int rgb){
      g.setColor(new Color(rgb));g.fillRect(x,y,w,h);
   }
   static void save(String name)throws Exception{
      Path path=Path.of("src/main/resources/assets/quarry_client/textures/gui/cosmetic/"+name+".png");
      g.dispose();ImageIO.write(image,"png",path.toFile());
      Files.writeString(Path.of(path+".mcmeta"),"{\"texture\":{\"blur\":true}}\n");
   }
   public static void main(String[] args)throws Exception{
      for(int k=1;k<=8;k++){
         start();
         String[] grid=MaskDesign.ROWS[k];
         for(int y=grid.length-1;y>=0;y--){
            if(grid[y].length()!=16)throw new IllegalStateException(grid[y]);
            for(int x=0;x<16;x++){
               char material=grid[y].charAt(x);
               if(material=='.')continue;
               int color=MaskDesign.ink(k,material,MaskDesign.ACCENT[k]);
               int top=30-grid.length*2+y*4;
               box(8+x*3,top+3,3,4,new Color(color).darker().getRGB());
               box(8+x*3,top,3,4,color);
               if(material=='A')box(8+x*3,top,3,1,0xfff7ef);
            }
         }
         save("2_"+k);
      }
      start();
      g.setStroke(new BasicStroke(10));
      g.setColor(new Color(0xd67616));g.drawOval(8,24,48,18);
      g.setColor(new Color(0xffc33d));g.drawOval(8,21,48,18);
      g.setStroke(new BasicStroke(3));g.setColor(new Color(0xfff8bc));g.drawOval(8,19,48,18);
      box(47,11,2,16,-1);box(40,18,16,2,-1);save("1_3");
      start();box(11,23,42,20,0x354470);box(17,16,30,10,0x445485);box(23,13,18,4,0x505e9d);
      box(7,40,47,6,0x161931);box(10,44,38,3,0x74e4ff);
      for(int i=0;i<5;i++)box(20+4*i,24+Math.abs(2-i)*2,3,12-Math.abs(2-i)*2,0x78eeff);
      save("1_11");
      start();box(5,44,54,6,0x8e76cf);box(9,40,46,4,0x473765);
      for(int i=0;i<7;i++)box(15+i*4,35-5*i,33-4*i,5,i==1?0xffb850:0x926be4);
      box(43,8,6,6,0xffdc63);save("1_12");
      start();box(17,22,11,33,0xb02045);box(31,22,11,24,0xe54465);
      box(17,46,11,3,0xffe3ce);box(31,39,11,3,0xffe3ce);
      box(10,12,44,16,0xee4465);box(13,21,38,8,0xcf3354);box(16,14,31,3,0xff8298);save("5_1");
      start();box(14,13,36,39,0x546685);
      for(int x:new int[]{13,41}){box(x,8,10,22,0x242c46);box(x+2,10,6,13,0x81ece9);}
      for(int x:new int[]{17,34}){box(x,34,13,12,0x25344a);box(x+1,36,11,2,0x75ffcf);}
      box(24,23,16,5,0x17192a);box(26,25,12,2,0x73fdd2);save("5_2");
      start();
      for(int i=0;i<10;i++){box(15-i,12+4*i,34+2*i,4,0xb51c47);box(20-i,12+4*i,4,4,0xee5976);}
      box(17,11,30,11,0xf8bc43);box(26,14,12,12,0xffe495);box(29,17,6,6,0xda1659);
      for(int x:new int[]{6,44}){box(x,16,14,5,0xffcc5b);for(int j=0;j<3;j++)box(x+j*5,21,3,8,0xe99f29);}
      save("5_3");
      start();box(17,7,30,22,0xb095ff);box(21,12,22,16,0x2b2246);
      box(5,22,54,24,0x7962bd);box(14,22,36,31,0x9373ed);box(14,50,36,5,0x57418f);
      box(22,37,20,10,0x614697);box(26,23,2,11,-1);box(36,23,2,11,-1);save("5_4");
   }
}
