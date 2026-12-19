import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Pixel fabric atlas. Each row has a front, back, sleeve and side panel. */
class Runway {
   static final Path DIR=Path.of("src/main/resources/assets/quarry_client/textures/gui/cosmetic");
   static final int[][] tones={
      {0x172845,0xdb394e,0xffdb8d},{0xa82344,0xffedce,0xffbd45},
      {0x352269,0x814bcd,0xffd985},{0x216884,0xe7fcff,0x86ddfa},
      {0x282435,0x9e233c,0xffb44c},{0x13192b,0xff552b,0xf9fbf7},
      {0xa83b28,0xffb63d,0xffe590},{0x1c1a36,0x615287,0xc39dff},
      {0xffa8be,0xffe9ea,0xae2859},{0x11263f,0x39efd1,0xc08aff}
   };
   static void rect(Graphics2D g,int col,int x,int y,int w,int h){
      g.setColor(new Color(col));g.fillRect(x,y,w,h);
   }
   static void pixel(Graphics2D g,int col,int x,int y){rect(g,col,x,y,1,1);}
   static void star(Graphics2D g,int x,int y,int col){
      rect(g,col,x-2,y,5,1);rect(g,col,x,y-3,1,7);pixel(g,0xffffff,x,y);
   }
   static void panel(Graphics2D g,int k,int part){
      int a=tones[k][0],b=tones[k][1],c=tones[k][2],w=part<2?32:16;
      boolean front=part==0,back=part==1,sleeve=part==2;
      rect(g,sleeve && (k==1||k==3)?b:a,0,0,w,48);
      for(int y=0;y<48;y++)for(int x=0;x<w;x++){
         int d=Math.min(x,w-1-x),m=Math.abs(x-w/2);
         switch(k){
            case 0 -> {
               if(front && (Math.abs(x-y*2/3)<3 || y<21 && Math.abs(x+y*2/3-31)<3))pixel(g,b,x,y);
               if(y>28&&y<36)pixel(g,y==30?c:b,x,y);
               if(!front && y<28 && (x+4*Math.sin(y*.4)+32)%12<2)pixel(g,0x365576,x,y);
               if(back && y<27 && Math.abs(x-16-5*Math.sin(y*.3))<2+3*Math.sin(y*.15))pixel(g,y%6==0?c:b,x,y);
            }
            case 1 -> {
               if(y<4||y>=43||front&&m<=1)pixel(g,y%3==0?c:b,x,y);
               if(sleeve && (y==12||y==15))pixel(g,a,x,y);
               if(front && x==16 && y%7==0)pixel(g,a,x,y);
               if(front && d>3 && d<10 && y==39-d/2)pixel(g,b,x,y);
            }
            case 2 -> {
               if(front && d==12 || d==0 || y>42 && (x+y)%4<2)pixel(g,c,x,y);
               if((x*31+y*17)%101==0)pixel(g,b,x,y);
            }
            case 3 -> {
               if(y%7<2)pixel(g,0x508fa5,x,y);
               if(y<7||y>42||front&&m<=1)pixel(g,b,x,y);
               if((front||back)&&y>24&&y<38&&d>=3&&d<12)pixel(g,y<28?c:0x164967,x,y);
            }
            case 4 -> {
               if(y%6<4)pixel(g,b,x,y);
               if((x%7==2||x%7==4)&&y%6==2)pixel(g,c,x,y);
               if(y>30&&y<36||d<2)pixel(g,a,x,y);
               if(front&&m<5&&y>28&&y<37)pixel(g,m==4||y==29||y==36?c:a,x,y);
            }
            case 5 -> {
               if((x+y/2)%32<6)pixel(g,b,x,y);
               if((x+y/2)%32==7)pixel(g,c,x,y);
               if(y>32&&y<39)pixel(g,((x/3+y/3)%2==0)?a:c,x,y);
            }
            case 6 -> {
               int band=Math.floorMod(y+d/2,14);
               if(band<3||band==5)pixel(g,b,x,y);
               if(band==8+Math.abs(x%6-3))pixel(g,c,x,y);
            }
            case 7 -> {
               if((x+y/3)%8==0 && y%8<6)pixel(g,0x373259,x,y);
               if(front && Math.abs(d-y/2)<2)pixel(g,b,x,y);
               if(front && m==1&&y>24&&y%6==0)pixel(g,c,x,y);
            }
            case 8 -> {
               if((x+((y/2)%2))%4==0)pixel(g,0xffc4d5,x,y);
               if(y<5||y>42)pixel(g,b,x,y);
            }
            case 9 -> {
               if(Math.abs(d-y/2)==2||x%13==1&&y>23||y==41)pixel(g,b,x,y);
               if((x+y)%13==0&&y%9<6)pixel(g,c,x,y);
            }
         }
      }
      if(k==1 && (front||back)){
         int x=front?21:10,y=front?9:13,u=front?1:2;
         rect(g,b,x,y,6*u,7*u);rect(g,a,x+u,y+u,4*u,5*u);rect(g,c,x+4*u,y+5*u,3*u,3*u);
      }
      if(k==2||k==7||k==9)star(g,front?23:w/2,13,c);
      if(k==2){star(g,w/3,28,c);star(g,w*2/3,35,b);}
      if(k==8)for(int i=0;i<(w==32?5:2);i++){
         int x=5+i*17%(w-10),y=9+i*7;
         rect(g,b,x-3,y-1,7,3);rect(g,b,x-1,y-3,3,7);rect(g,c,x,y,2,2);
      }
      if(k==0||k==4||k==6)star(g,w/2,32,c);
   }
   static void save(BufferedImage im,String name)throws Exception{
      ImageIO.write(im,"png",DIR.resolve(name+".png").toFile());
   }
   public static void main(String[] args)throws Exception{
      BufferedImage atlas=new BufferedImage(96,480,2);
      for(int k=0;k<10;k++){
         for(int part=0;part<4;part++){
            Graphics2D g=atlas.getSubimage(new int[]{0,32,64,80}[part],48*k,part<2?32:16,48).createGraphics();
            panel(g,k,part);g.dispose();
         }
      }
      for(int y=0;y<480;y++)for(int x=0;x<96;x++){
         int sx=x<64?x%32:x%16,sw=x<64?32:16;
         double f=.94+.026*Math.sin(x*2.4+y*1.2)+.035*Math.cos(x*.6)+.045*Math.cos(y*.41+x*.12);
         if(sx==0||sx==sw-1||y%48==47)f*=.72;
         Color c=new Color(atlas.getRGB(x,y));
         atlas.setRGB(x,y,new Color((int)Math.min(255,c.getRed()*f),(int)Math.min(255,c.getGreen()*f),(int)Math.min(255,c.getBlue()*f)).getRGB());
      }
      save(atlas,"runway");
      for(int k=0;k<10;k++){
         BufferedImage icon=new BufferedImage(64,64,2);Graphics2D g=icon.createGraphics();
         int y=k*48;
         for(int s:new int[]{-1,1}){
            Graphics2D arm=(Graphics2D)g.create();
            arm.rotate(-s*.21,32+s*19,12);
            arm.drawImage(atlas,26+s*19,10,38+s*19,48,64,y,80,y+48,null);arm.dispose();
         }
         g.drawImage(atlas,16,9,48,57,0,y,32,y+48,null);
         rect(g,0x151424,26,9,12,5);rect(g,tones[k][2],23,14,18,2);
         g.dispose();save(icon,"5_"+(5+k));
      }
      BufferedImage fabric=new BufferedImage(16,16,2);
      for(int x=0;x<16;x++)for(int y=0;y<16;y++){
         int l=(int)(238+6*Math.sin(x*.82+y*.48)+7*Math.cos(y*.51)+((x+y)%2)*4);
         if(x==0||y==15)l-=18;
         if(x==8&&y==8)l=255;
         fabric.setRGB(x,y,0xff000000|Math.min(l,255)*0x10101);
      }
      save(fabric,"weave");
   }
}
