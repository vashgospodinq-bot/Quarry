import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.File;
import java.util.Random;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Periodic gas clouds with emission, absorption and diffraction stars. Java 21. */
public class AtlasForge {
 static final int W=3072,H=1056;
 static final float[] noise=new float[1024*1024];
 static {var rng=new Random(371);for(int i=0;i<noise.length;i++)noise[i]=rng.nextFloat()*2-1;}
 static double mix(double a,double b,double t){return a+(b-a)*t;}
 static double n(double x,double y,int period){
   int i=(int)floor(x),j=(int)floor(y);
   double u=x-i,v=y-j;
   u=u*u*(3-2*u);v=v*v*(3-2*v);
   int a=i&(period-1)&1023,b=(i+1)&(period-1)&1023,r=(j&1023)<<10,s=((j+1)&1023)<<10;
   return mix(mix(noise[r+a],noise[r+b],u),mix(noise[s+a],noise[s+b],u),v);
 }
 static double fb(double x,double y,int p,int count){
   double s=0,w=.6;
   for(int i=0;i<count;i++,p*=2,w*=.57)s+=n(x*p+13*i,y*p+56*i,p)*w;
   return s;
 }
 static int tone(double v){return (int)min(255,max(0,256*(1-exp(-v))));}
 static final double[][] colors={{.47,.13,1,1,.18,.43,.43,.68,1},{.015,.54,.74,1,.49,.12,.23,1,.81},{.64,.057,.03,1,.37,.034,1,.88,.55},{.06,.17,.8,.94,.1,.76,.03,.81,1}};
 static BufferedImage make(int mode){
   BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
   int[] pixels=((DataBufferInt)im.getRaster().getDataBuffer()).getData();
   double[] col=colors[mode];
   IntStream.range(0,H).parallel().forEach(j->{
    double y=(j-H*.55)/W+mode*4;
    for(int i=0;i<W;i++){
      double x=i/(double)W;
      double wave=(j-H*.56)/H+.185*sin(2*PI*x*(mode==1?3:2)+mode)+.068*sin(6*PI*x);
      double a=fb(x,y,8,7),b=fb(x,y+32,8,7);
      double u=x+.041*a,v=y+.051*b;
      double f=fb(u,v,16,9),q=fb(u+.014*f,v+.013*a+53,32,8);
      double filament=abs(f+.51*q+.18*a);
      double ridge=exp(-abs(wave+.2*a)*6.4);
      double hue=.5+.5*sin(x*6*PI+mode+3.1*b+1.2*f);
      double glow=exp(-filament*5)*(.28+.72*ridge)*(.6+.52*f+.6*b);
      double gas=(.024+ridge*.46+glow*.87)*max(.13,.54+a*.56+b*.33+.42*q);
      double fog=exp(-max(0,.19+q+.4*f)*3.75);
      double core=exp(-filament*19)*ridge*max(0,.38+b+q*.44)*1.16;
      double stars=pow(max(0,n(x*4096,y*4096,4096)),24)*(.13+ridge*1.7);
      double veil=min(1,(j+.0)/115);
      double r=.012,g=.017,bl=.046;
      for(int k=0;k<3;k++){
        double light=gas*mix(col[k],col[k+3],hue)*fog*2.6+core*col[k+6]*fog+stars*(.2+fog);
        if(k==0)r+=light*veil;else if(k==1)g+=light*veil;else bl+=light*veil;
      }
      pixels[j*W+i]=(tone(r)<<16)|(tone(g)<<8)|tone(bl);
    }
   });
   var rand=new Random(mode*577+111);
   for(int star=0;star<41000;star++){
     int x=rand.nextInt(W),y=rand.nextInt(H);
     double size=pow(rand.nextDouble(),12),hot=rand.nextDouble(),power=(.11+size*1.7)*min(1,y/120.);
     boolean major=star<56;
     double sigma=major?1.5+rand.nextDouble()*1.9:.37+.45*size;
     int radius=major?84:size>.46?9:2;
     for(int dy=-radius;dy<=radius;dy++)for(int dx=-radius;dx<=radius;dx++){
       if(y+dy<0||y+dy>=H)continue;
       double dist=hypot(dx,dy)/sigma;
       double value=power*(exp(-dist*dist*.64)+.072*exp(-dist*.41));
       if(major)value+=2.5*exp(-dist*.55)+.25*exp(-dist*.103)+1.04*exp(-min(abs(dx),abs(dy))*1.85-dist*.125);
       int at=(y+dy)*W+Math.floorMod(x+dx,W),rgb=pixels[at];
       int r=min(255,(rgb>>16)+tone(value*(.55+.77*hot))),g=min(255,((rgb>>8)&255)+tone(value*.82)),b=min(255,(rgb&255)+tone(value*(1.44-hot*.8)));
       pixels[at]=r<<16|g<<8|b;
     }
   }
   return im;
 }
 public static void main(String[] args)throws Exception{
   File dir=new File(args[0]);dir.mkdirs();
   for(int i=0;i<4;i++){
     var file=new File(dir,"atlas"+i+".png");
     ImageIO.write(make(i),"png",file);System.out.println(file+" "+file.length());
   }
 }
}
