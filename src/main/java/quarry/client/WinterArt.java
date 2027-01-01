package quarry.client;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

final class WinterArt {
    private final Random rng=new Random(2512);
    private final BufferedImage canvas=new BufferedImage(2160,1215,BufferedImage.TYPE_INT_RGB);
    private final Graphics2D g=canvas.createGraphics();
    private int r(int n){return rng.nextInt(n);}
    private void rect(int x,int y,int w,int h,int c){g.setColor(new Color(c));g.fillRect(x,y,w,h);}
    private void glow(int x,int y,int rad,int rgb,int alpha){
        g.setPaint(new RadialGradientPaint(x,y,rad,new float[]{0,.32f,1},
            new Color[]{new Color(rgb|(alpha<<24),true),new Color(rgb|((alpha/2)<<24),true),new Color(rgb,true)}));
        g.fillRect(x-rad,y-rad,rad*2,rad*2);
    }
    private void tree(int x,int y,int h,boolean lit){
        int k=Math.max(2,h/45);
        rect(x-k,y-h+6*k,2*k,h-4*k,0x251f35);
        for(int j=8;j>=0;j--){
            int base=y-h+(j*4+5)*k;
            for(int i=-j-2;i<=j+2;i++){
                int top=base+(Math.abs(i)*2/3+r(2))*k;
                int a=x+i*k;
                rect(a,top,k,6*k,i<0?0x10283d:0x142038);
                rect(a,top,k,k*(2+r(3)),i<0?0x204454:0x19314a);
                rect(a,top-k,k,k+r(k),i<0?0xc6dcff:0x88a5db);
                if(lit&&r(5)==0){
                    int tint=r(3)==0?0xff3b41:0xffb42e;
                    rect(a,top+2*k,k,k,tint);glow(a+k/2,top+2*k,4*k,tint,185);
                    rect(a+k/4,top+2*k,k/2,k/2,0xffeb9c);
                }
            }
        }
        if(lit){
            glow(x,y-h,6*k,0xffad3c,220);
            rect(x-2*k,y-h,k*4,k,0xffca50);rect(x-k/2,y-h-k*2,k,5*k,0xffea84);
        }
    }
    private void cabin(int x,int y,int k){
        rect(x-10*k,y-13*k,20*k,13*k,0x482335);
        for(int j=0;j<13;j++)
            rect(x-10*k,y-(j+1)*k,20*k,k-1,r(2)==0?0x844133:0x733529);
        rect(x+4*k,y-23*k,3*k,k*8,0x403446);
        rect(x+4*k,y-23*k,3*k,k,0xd4e6ff);
        for(int i=-11;i<=11;i++){
            int a=x+i*k,b=y-(21-Math.abs(i))*k;
            if(Math.abs(i)<10)rect(a,b,k,(11-Math.abs(i))*k,0x532834);
            rect(a,b-k,k,4*k,0x341f32);rect(a,b-k,k,3*k,i>0?0x829cd0:0x627dbd);
            rect(a,b-k,k,k,0xd2e2ff);
        }
        for(int j=-1;j<=1;j++){
            int a=x+(j*6-2)*k,b=y-(j==0?16:8)*k;
            rect(a-k/2,b-k/2,5*k,6*k,0x371d2a);
            rect(a,b,k*4,k*5,0xffb33e);glow(a+2*k,b+2*k,k*8,0xff821d,184);
            rect(a+2*k,b,Math.max(1,k/3),k*5,0x824125);
            rect(a,b+2*k,4*k,Math.max(1,k/3),0x824125);
            rect(a-k/2,b+5*k,5*k,k/2,0xdaebff);
        }
        rect(x-2*k,y-8*k,k*4,k*8,0x382035);
        rect(x+k,y-4*k,k/3,k/3,0xffb330);
        glow(x,y,k*9,0xf47c30,76);
    }
    BufferedImage render(){
        g.setPaint(new GradientPaint(0,0,new Color(0x142659),0,825,new Color(0xe0a8bb)));g.fillRect(0,0,2160,1215);
        glow(1510,214,386,0xffc6aa,140);g.setColor(new Color(0xfff4e4));g.fillOval(1440,144,140,140);
        for(int i=0;i<650;i++)rect(r(2160),r(490),2,2,0xebedff);
        for(int l=0;l<3;l++){
            int b=500;
            for(int x=0;x<2160;x+=12){
                b=(int)(.86*b+.14*(380+l*93+119*Math.sin(x*.007+l*4)+77*Math.sin(.019*x+l)))+r(29)-14;
                int c=0x7187bd-l*0x1a1c18;
                rect(x,b,12,980,c);rect(x,b,12,11+r(37),0xaac4ed-l*0x172019);
            }
        }
        for(int i=0;i<125;i++)tree(r(2160),815+r(65),110+r(220),false);
        g.setPaint(new GradientPaint(0,798,new Color(0xb6c9eb),0,1215,new Color(0x415fac)));g.fillRect(0,798,2160,417);
        for(int i=0;i<2600;i++)rect(r(2160),798+r(417),4+r(90),1+r(4),r(2)==0?0x859fd4:0x7288c1);
        cabin(1495,830,10);cabin(722,843,12);cabin(458,954,27);tree(1680,939,811,true);
        tree(2080,1031,914,false);tree(37,1150,1160,false);
        for(int j=0;j<2;j++){
            int x=j==0?218:1928,y=j==0?415:1080;
            rect(x-13,y-385,26,385,0x211c30);rect(x-77,y-205,154,140,0x292030);
            rect(x-59,y-190,118,108,0xffb33a);glow(x,y-140,222,0xff850d,210);
            rect(x-7,y-190,14,108,0x713823);rect(x-87,y-224,174,21,0xbddaff);
        }
        g.dispose();return canvas;
    }
}
