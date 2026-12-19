import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Run java tools/InterfaceAtlas.java from the project root. No external art or libraries. */
class InterfaceAtlas {
   static final BufferedImage atlas=new BufferedImage(1024,2048,BufferedImage.TYPE_INT_ARGB);
   static Graphics2D g;
   static void path(int... xy) {
      Path2D p=new Path2D.Float();
      p.moveTo(xy[0],xy[1]);
      for (int i=2;i<xy.length;i+=2) p.lineTo(xy[i],xy[i+1]);
      g.draw(p);
   }
   static void icon(int slot) {
      if (g!=null) g.dispose();
      g=atlas.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
      g.translate(slot%16*64,1536+slot/16*64);
      g.scale(2,2);
      g.setColor(Color.WHITE);
      g.setStroke(new BasicStroke(2.7F,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
   }
   public static void main(String[] args) throws Exception {
      // 24 radii at 3x with a gutter. Left half of each pair is the solid mask.
      for (int i=0;i<24;i++) {
         int r=3*(i+1),x0=(i%3)*336+4,y0=i/3*192+4;
         for (int y=0;y<2*r;y++) for (int x=0;x<2*r;x++) {
            double d=r-Math.hypot(x+.5-r,y+.5-r);
            int a=(int)Math.round(255*Math.clamp(d+.5,0,1));
            int b=(int)Math.round(255*Math.clamp(d-1.5,0,1));
            atlas.setRGB(x0+x,y0+y,0xffffff|a<<24);
            atlas.setRGB(x0+x+168,y0+y,0xffffff|(a-b)<<24);
         }
      }
      icon(0); g.drawOval(6,3,20,20); path(8,19,16,29,24,19);g.drawOval(13,10,6,6);
      icon(1); g.drawArc(3,5,26,26,-22,224); path(16,18,23,11);g.fillOval(13,15,6,6);path(6,24,26,24);
      icon(2); for(int i=0;i<4;i++)g.fillRoundRect(3+i*7,22-i*6,4,6+i*6,4,4);
      icon(3);g.drawOval(3,3,26,26);path(16,8,16,16,22,19);
      icon(4);g.drawOval(3,3,26,26);g.drawOval(10,3,12,26);path(4,16,28,16);
      icon(5);g.drawRoundRect(7,7,18,18,5,5);g.drawRect(13,13,6,6);for(int k=11;k<24;k+=5){path(k,3,k,6);path(k,26,k,29);path(3,k,6,k);path(26,k,29,k);}
      icon(6);path(25,6,7,12,12,16,16,24,25,6);path(7,12,4,26,16,24);
      icon(7);path(3,24,12,9,18,17,22,12,30,24,3,24);g.fillOval(19,3,5,5);
      icon(8);g.drawOval(10,10,12,12);for(int i=0;i<8;i++){path(16,2,16,5);g.rotate(Math.PI/4,16,16);}
      icon(9);g.drawRoundRect(7,3,18,26,16,16);path(16,4,16,12);path(8,13,24,13);
      icon(10);path(4,6,27,26,23,28,4,6);path(5,27,27,5,23,5,5,27);path(5,20,12,27);path(20,27,27,20);
      icon(11);path(16,3,28,10,28,23,16,29,4,23,4,10,16,3);path(4,10,16,17,28,10);path(16,17,16,28);
      icon(12);path(3,17,9,17,13,6,19,26,23,17,29,17);
      icon(13);g.drawOval(4,4,17,17);path(19,19,28,28);
      icon(14);path(7,16,13,22,26,9);
      icon(15);path(7,7,25,25);path(7,25,25,7);
      icon(16);path(5,12,16,22,27,12);
      icon(17);path(11,5,21,16,11,27);
      icon(18);g.drawRoundRect(3,5,26,21,5,5);path(4,13,28,13);path(13,14,13,25);
      icon(19);g.drawOval(3,3,26,26);path(13,10,22,16,13,22,13,10);
      icon(20);path(5,9,10,9);path(17,9,27,9);path(5,23,15,23);path(22,23,27,23);g.drawOval(10,6,6,6);g.drawOval(16,20,6,6);
      icon(21);g.drawRoundRect(4,5,24,9,4,4);g.drawRoundRect(4,18,24,9,4,4);g.fillOval(8,8,3,3);g.fillOval(8,21,3,3);
      icon(22);path(16,3,20,11,29,13,22,20,24,29,16,24,8,29,10,20,3,13,12,11,16,3);
      icon(23);path(16,2,19,12,29,16,19,20,16,30,12,20,3,16,12,12,16,2);path(23,5,26,5);path(25,3,25,7);
      icon(24);path(16,24,11,11,2,6,5,18,11,25,16,24,21,25,27,18,30,6,21,11,16,24);path(6,15,12,18);path(26,15,20,18);
      icon(25);path(16,2,22,13,25,9,27,19,23,26,16,29,9,27,5,21,7,12,11,16,16,2);path(12,26,16,18,20,26);
      icon(26);g.drawOval(6,6,20,20);g.rotate(-.44,16,16);g.drawOval(1,12,30,8);
      icon(27);for(int i=0;i<6;i++){path(16,2,16,16);path(12,5,16,9,20,5);g.rotate(Math.PI/3,16,16);}
      icon(28);g.drawOval(6,6,20,20);for(int i=0;i<4;i++){path(16,2,16,10);g.rotate(Math.PI/2,16,16);}g.fillOval(14,14,4,4);
      icon(29);path(2,16,8,9,16,7,24,9,30,16,24,23,16,25,8,23,2,16);g.drawOval(11,11,10,10);
      icon(30);g.drawOval(7,4,11,11);g.drawArc(3,18,19,18,0,180);path(21,7,25,9,25,13,22,15);path(24,20,28,24,28,27);
      icon(31);path(3,12,9,12,16,5,16,27,9,20,3,20,3,12);g.drawArc(13,10,11,12,-60,120);g.drawArc(8,5,21,22,-55,110);
      icon(32);path(16,3,27,7,26,18,23,24,16,29,9,24,6,18,5,7,16,3);path(16,9,16,21);
      icon(33);path(16,2,25,15,26,21,23,26,16,29,9,26,6,21,7,15,16,2);path(11,19,12,22,16,24);
      icon(34);path(2,9,15,9);path(6,16,11,16);path(3,23,15,23);path(17,6,27,16,17,26);
      icon(35);g.drawOval(12,12,8,8);for(int i=0;i<5;i++){g.drawOval(12,2,8,10);g.rotate(Math.PI*.4,16,16);}
      g.dispose();
      Path file=Path.of("src/main/resources/assets/quarry_client/textures/gui/interface.png");
      ImageIO.write(atlas,"png",file.toFile());
      Files.writeString(Path.of(file+".mcmeta"),"{\"texture\":{\"blur\":true,\"clamp\":true}}\n");
   }
}
