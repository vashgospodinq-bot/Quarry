import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Original 64px pixel-art thumbnails for the wardrobe. */
class WardrobeIcons {
   static BufferedImage img;
   static Graphics2D g;
   static void start() {
      img=new BufferedImage(64,64,2);
      g=img.createGraphics();
      g.scale(2,2);
   }
   static void rect(int color,int x,int y,int w,int h) {
      g.setColor(new Color(color));
      g.fillRect(x,y,w,h);
   }
   static void save(String name)throws Exception {
      g.dispose();
      Path out=Path.of("src/main/resources/assets/quarry_client/textures/gui/cosmetic/"+name+".png");
      ImageIO.write(img,"png",out.toFile());
      Files.writeString(Path.of(out+".mcmeta"),"{\"texture\":{\"blur\":true}}\n");
   }
   public static void main(String[] args)throws Exception {
      start();
      for(int i=0;i<5;i++){
         int x=4+i*5,y=i%2==0?7:10;
         for(int j=-5;j<=5;j++){
            int w=3-Math.abs(j)/2;
            rect(0x9063FA,x+2-w,y+6+j,2*w,1);
            rect(0xE5C4FF,x+2-w,y+6+j,w,1);
         }
         rect(0xFFFFFF,x+1,y+4,1,3);
      }
      rect(0xB77A26,4,21,24,4);rect(0xFFE187,4,21,24,2);rect(0xFFFFFF,6,21,5,1);
      save("1_9");
      for(int kind=0;kind<2;kind++){
         start();
         for(int side=0;side<2;side++){
            for(int i=0;i<13;i++){
               int y=16-i+(i>9?(i-9)*2:0);
               int len=kind==0?8+(i%4==0?5:1):7+(i*7%9);
               rect(kind==0?0x1F395C:0xE24A21,17+i,y,1,len);
               rect(kind==0?0x31C6BA:0xFF9829,17+i,y,1,len-4);
               rect(kind==0?0xAEFFF7:0xFFF5B1,17+i,y-1,1,3);
               if(i%4==0)rect(kind==0?0x515C9A:0xFFC34A,17+i,y-3,1,3);
            }
            g.translate(32,0);g.scale(-1,1);
         }
         save("3_"+(kind+4));
      }
      start();
      rect(0x69578F,6,11,20,14);rect(0x372F5A,8,24,16,2);
      for(int x:new int[]{6,20}){
         rect(0x69578F,x,6,6,6);rect(0xFFAFCB,x+1,8,4,4);
         rect(0xFFFFFF,x+2,15,4,5);rect(0x39DDBD,x+2,17,4,3);rect(0x242043,x+3,15,2,4);
      }
      rect(0xF7DAE5,12,20,8,4);rect(0xF677AA,14,19,4,2);
      save("4_3");
      start();
      for(int i=0;i<72;i++){
         double t=i*Math.TAU/72;
         rect(0x90e7ff,15+(int)(12*Math.cos(t)),15+(int)(5*Math.sin(t)-4*Math.cos(t)),2,2);
      }
      for(int i=0;i<3;i++){
         int x=3+i*10,y=new int[]{17,8,11}[i];
         rect(new int[]{0xffb459,0xa284ff,0x62dbff}[i],x,y,6,6);rect(0xffffff,x+1,y+1,2,2);
      }
      save("1_10");
      for(int fox=0;fox<2;fox++){
         start();
         int base=fox==1?0xfb8028:0xfff3d9;
         for(int y=0;y<17;y++){
            int w=11-Math.max(0,y-9);
            rect(base,16-w,9+y,2*w,1);
         }
         for(int side:new int[]{-1,1}){
            for(int i=0;i<7;i++){
               int x=16+side*(10-i/2);
               rect(base,x-i/2,i+3,2+i,1);
               if(i>2)rect(0xe53456,x-i/3,i+4,1+i/2,1);
            }
            for(int i=0;i<3;i++){
               int x=15+side*(4+i*2);
               rect(0x271832,x,15-i,3,3);
               rect(fox==0?0xe13246:0xffecc2,x,19-i,3,2);
            }
         }
         rect(0xffeed9,12,19,8,5);rect(0x361f33,14,19,4,2);
         if(fox==0)rect(0xe93252,15,10,2,5);
         save(fox==0?"2_4":"4_4");
      }
      for(int mode=0;mode<3;mode++){
         start();
         for(int s:new int[]{-1,1})for(int i=0;i<13;i++){
            int x=15+s*(i+1);
            if(mode==0){
               for(int j=0;j<3;j++){
                  int y=14+4*j-i/2+i%4;
                  rect(0x5665f9,x,y,2,4);rect(0xbbffff,x,y+1,2,2);
               }
            }else if(mode==1){
               int r=(int)(6*Math.sin(Math.PI*(i+1)/14));
               rect(0x422960,x,12-r-i/5,2,2*r+1);
               rect(i%3==0?0xad7fff:0xeb9bff,x,13-r-i/5,2,2*r-1);
               if(i<10)rect(0x9370ef,x,18,2,r+1+i/4);
               if(i%3==0)rect(0xffffff,x,12-r-i/5,1,1);
            }else{
               rect(0x298789,x,7+i%4,2,13-i/2);
               rect(0x6af9db,x,7+i%4,2,2);
            }
         }
         if(mode==2){
            rect(0x305668,10,13,12,11);rect(0x80ffe1,11,15,3,3);rect(0x80ffe1,18,15,3,3);
            rect(0x468f98,12,19,8,7);
         }
         save(new String[]{"3_6","3_7","4_5"}[mode]);
      }
      start();
      for(int i=0;i<12;i++)for(int s:new int[]{-1,1}){
         int x=15+s*(i+1),y=8+(11-i)/3;
         rect(0x9061fc,x,y,2,15);rect(0xffebbd,x,y,2,12);
         if(i>1&&i<10)for(int k=0;k<3;k++)rect(0xbc7748,x,y+3+k*3,2,1);
      }
      rect(0xf65873,14,16,3,12);save("4_6");
   }
}
