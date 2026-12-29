using System;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Media.Animation;
using System.Windows.Shapes;
using System.Windows.Documents;
using System.Windows.Threading;
static partial class Launcher {
 static BitmapSource[] scenes=new BitmapSource[4];
 static void Palette(int n){
    if(scenes[0]==null) scenes[0]=Picture("Space");
    if(scenes[n]==null){
        var src=new FormatConvertedBitmap(scenes[0],PixelFormats.Bgra32,null,0);
        int w=src.PixelWidth,h=src.PixelHeight;
        var p=new byte[w*h*4];src.CopyPixels(p,4*w,0);
        for(int i=0;i<p.Length;i+=4){
            byte b=p[i],g=p[i+1],r=p[i+2];
            if(n==1){p[i+1]=r;p[i+2]=g;}
            if(n==2){p[i]=g;p[i+1]=(byte)((r+g)/2);p[i+2]=b;}
            if(n==3){p[i]=(byte)((r+b)/2);p[i+1]=(byte)((r+g)/2);p[i+2]=b;}
        }
        scenes[n]=BitmapSource.Create(w,h,96,96,PixelFormats.Bgra32,null,p,w*4);
        scenes[n].Freeze();
    }
    Find<Image>("Cosmos").Source=scenes[n];
    var logo=Find<Image>("Planet");logo.Width=n==3?354:154;logo.Height=n==3?200:154;
    logo.Margin=new Thickness(0,0,272-logo.Width/2,52);
    var a=((SolidColorBrush)ColorOf(new[]{"#A260FF","#478EFF","#FE506E","#7F7AFF"}[n])).Color;
    var highlight=((SolidColorBrush)ColorOf(new[]{"#FF9BD9","#81FFF4","#FFC475","#CFD9FF"}[n])).Color;
    var text=new LinearGradientBrush(highlight,a,8){SpreadMethod=GradientSpreadMethod.Reflect};
    var move=new TranslateTransform();text.RelativeTransform=move;
    if(SystemParameters.ClientAreaAnimation)move.BeginAnimation(TranslateTransform.XProperty,new DoubleAnimation(0,2,TimeSpan.FromSeconds(7)){RepeatBehavior=RepeatBehavior.Forever});
    Find<Run>("TitleInk").Foreground=text;
    Btn("Install").Background=new LinearGradientBrush(Color.FromRgb((byte)(a.R*.79),(byte)(a.G*.72),(byte)(a.B*.95)),a,175);
    Label("PlanetName").Foreground=new SolidColorBrush(highlight);
 }
 static void WarpSetup(){
   var button=Btn("Jump");var canvas=Find<Canvas>("Warp");
   var timer=new DispatcherTimer{Interval=TimeSpan.FromMilliseconds(25)};
   var rng=new Random(46);
   const int count=145;
   var rays=new Line[count];var x=new double[count];var y=new double[count];var phase=new double[count];
   for(int i=0;i<count;i++){
     double angle=rng.NextDouble()*Math.PI*2;
     x[i]=Math.Cos(angle);y[i]=Math.Sin(angle);phase[i]=rng.NextDouble();
     rays[i]=new Line{Stroke=i%3==0?Brushes.White:Brushes.Plum,StrokeThickness=i%4==0?1.5:.9,Opacity=0};
     canvas.Children.Add(rays[i]);
   }
   double speed=0;
   System.ComponentModel.DependencyPropertyDescriptor.FromProperty(System.Windows.Controls.Primitives.ButtonBase.IsPressedProperty,typeof(Button)).AddValueChanged(button,(s,e)=>{if(button.IsPressed && !timer.IsEnabled)timer.Start();});
   timer.Tick+=(s,e)=>{
      bool on=button.IsPressed&&window.IsActive&&window.WindowState!=WindowState.Minimized;
      speed+=((on?1:0)-speed)*.15;
      if(!on&&speed<.02){speed=0;timer.Stop();}
      canvas.Opacity=speed;
      if(!SystemParameters.ClientAreaAnimation){canvas.Opacity=0;timer.Stop();return;}
      for(int i=0;i<count;i++){
        phase[i]=(phase[i]+.014+.037*speed)%1;
        double d=phase[i],r=79+d*d*385,end=r+speed*d*120;
        var line=rays[i];
        line.X1=666+x[i]*r;line.Y1=196+y[i]*r;
        line.X2=666+x[i]*end;line.Y2=196+y[i]*end;
        line.Opacity=.84*Math.Sin(d*Math.PI);
      }
   };
   window.Closed+=(s,e)=>timer.Stop();
 }
}
