package quarry.client;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import static java.lang.Math.*;

// Evaluate the site's lens, cloud layers and inclined disk at build time.
public final class Space {
 static double frac(double x){return x-floor(x);}
 static double hash(double x,double y){return frac(sin(x*127.1+y*311.7)*43758.5453);}
 static double blend(double x){x=max(0,min(1,x));return x*x*(3-2*x);}
 static double noise(double x,double y){
  double a=blend(frac(x)), b=blend(frac(y));x=floor(x);y=floor(y);
  return (1-b)*((1-a)*hash(x,y)+a*hash(x+1,y))+b*((1-a)*hash(x,y+1)+a*hash(x+1,y+1));
 }
 static double fb(double x,double y){
  double v=0,a=.5;
  for(int i=0;i<6;i++){v+=a*noise(x,y);x=x*2.03+7;y=y*2.03+7;a*=.5;}
  return v;
 }
 static int channel(double x){return (int)min(255,x*255/(1+.35*x));}
 public static void main(String[] args)throws Exception{
  int w=2080,h=1420;var out=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
  for(int j=0;j<h;j++)for(int i=0;i<w;i++){
   double x=(i*.5-740)/440,y=(495-j*.5)/440,l=hypot(x,y);
   double lens=.05/(l*l+.08),u=x*(1-lens),v=y*(1-lens);
   double f=fb(u*2+2,v*2+4),a=pow(f,3)*.84,b=pow(fb(u*3.5+4,v*3.5+4),4)*.86;
   b+=pow(1-abs(fb(u*5+f*2,v*5+f*2)*2-1),10)*f*f*.56;
   double ox=x*.97+y*.22,oy=(y*.97-x*.22)*3.6,r=hypot(ox,oy);
   double angle=atan2(oy,ox)-1.3/(r+.4);
   double sw=fb(cos(angle)*4+r*30,sin(angle)*4+r*30);
   double disk=exp(-pow((r-.43)*5.5,2))*(.25+2.2*sw*sw);
   double visibility=oy<0?1:blend((l-.16)/.04);
   double edge=exp(-abs(l-.178)*105),shell=blend((l-.16)/.015);
   a=(a+exp(-abs(l-.19)*11)*.82)*shell+(1-sw)*disk*1.65*visibility;
   b=b*shell+sw*disk*1.65*visibility+edge;
   double white=edge+.37*disk*disk*disk*visibility;
   double mask=(.22+.78*blend((x+1.1)/.8))*(.13+.87*blend((y+.67)/.42))*blend((.59-y)/.32);
   int red=channel(.014+mask*(.545*a+b+white)),green=channel(.009+mask*(.282*a+.608*b+.9*white)),blue=channel(.028+mask*(.99*a+.85*b+white));
   out.setRGB(i,j,(red<<16)|(green<<8)|blue);
  }
  ImageIO.write(out,"png",new File("out/space.png"));
 }
}
