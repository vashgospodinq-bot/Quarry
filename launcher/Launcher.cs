using System;
using System.IO;
using System.Reflection;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Media.Animation;
using System.Windows.Markup;
using System.Threading.Tasks;
using Forms=System.Windows.Forms;
using System.Net.Http;
using System.Web.Script.Serialization;
using System.Collections.Generic;

static partial class Launcher {
    static Window window;
    static string folder=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),".minecraft","mods");
    static int index;
    static T Find<T>(string name) where T:class {return (T)window.FindName(name);}
    static Button Btn(string name){return Find<Button>(name);}
    static TextBlock Label(string name){return Find<TextBlock>(name);}
    static Brush ColorOf(string hex){return (Brush)new BrushConverter().ConvertFromString(hex);}
    static Stream Asset(string name){return Assembly.GetExecutingAssembly().GetManifestResourceStream(name);}
    static BitmapImage Picture(string name){
        var image=new BitmapImage();
        using(var s=Asset(name)){image.BeginInit();image.CacheOption=BitmapCacheOption.OnLoad;image.StreamSource=s;image.EndInit();}
        return image;
    }
    static void Status(string text){Label("Status").Text=text;Label("Status").ToolTip=text;}
    static void Choose(int i){
        index=i;
        for(int j=0;j<2;j++){
            var b=Btn(j==0?"Current":"Older");
            b.Background=ColorOf(i==j?"#DC261939":"#CA120E1F");
            b.BorderBrush=ColorOf(i==j?"#A16BFF":"#2C283B");
            Label("Tick"+j).Text=i==j?"✓":"";
            var mark=Find<Border>("Choice"+j);
            mark.Background=ColorOf(i==j?"#9453F8":"Transparent");
            mark.BorderBrush=ColorOf(i==j?"#AD83FF":"#554F68");
        }
        Label("Meta").Text=Store.Version[i];
        Label("Channel").Text=i==0?"ECLIPSE  /  RC11":"ORBIT  /  RC10";
        Btn("GetJar").IsEnabled=i==0;Status(i==0?"Скачай JAR из профиля и нажми «Установить»":"Для отката выбери сохранённый JAR версии RC10");
    }
    static void PathLabel(){Label("Folder").Text=folder;Label("Folder").ToolTip=folder;}
    static void Browse(){
        using(var d=new Forms.FolderBrowserDialog()){
            d.Description="Выберите папку mods или корневую папку сборки Minecraft";
            if(Directory.Exists(folder))d.SelectedPath=folder;
            if(d.ShowDialog()!=Forms.DialogResult.OK)return;
            folder=d.SelectedPath;
            if(!new DirectoryInfo(folder).Name.Equals("mods",StringComparison.OrdinalIgnoreCase))folder=Path.Combine(new DirectoryInfo(folder).Name.Equals("resourcepacks",StringComparison.OrdinalIgnoreCase)?Directory.GetParent(folder).FullName:folder,"mods");
            PathLabel();Status("Папка выбрана для этой сессии");
        }
    }
    static bool Confirm(string text){
        return MessageBox.Show(window,text,"Quarry Nova",MessageBoxButton.YesNo,MessageBoxImage.Question)==MessageBoxResult.Yes;
    }
    static void Error(Exception e){Status("Операция не выполнена");MessageBox.Show(window,e.Message,"Quarry Nova",MessageBoxButton.OK,MessageBoxImage.Warning);}
    static string LocalJar(int i){
        string file=Path.Combine(AppDomain.CurrentDomain.BaseDirectory,Store.FileName[i]);
        if(File.Exists(file))return file;
        var pick=new Microsoft.Win32.OpenFileDialog{Title="Выберите "+Store.FileName[i],Filter="Quarry (*.jar)|*.jar",CheckFileExists=true};
        return pick.ShowDialog(window)==true?pick.FileName:null;
    }
    static async void Export(bool install){
        string source=LocalJar(index);if(source==null)return;
        int i=index;
        window.IsEnabled=false;
        try{
            Status("Проверяем SHA-256 сборки…");
            var data=await Task.Run(()=>Store.Read(i,source));
            window.IsEnabled=true;
            if(!install){
                var dialog=new Microsoft.Win32.SaveFileDialog{FileName=Store.FileName[i],DefaultExt=".jar",Filter="Файл мода (*.jar)|*.jar",OverwritePrompt=true};
                if(dialog.ShowDialog(window)!=true){Status("Сохранение отменено");return;}
                string file=dialog.FileName;
                if(!Path.GetExtension(file).Equals(".jar",StringComparison.OrdinalIgnoreCase))throw new IOException("Выберите расширение .jar");
                string temp=Path.Combine(Path.GetDirectoryName(file),Guid.NewGuid().ToString("N")+".tmp");
                try{
                    File.WriteAllBytes(temp,data);
                    if(Store.Digest(File.ReadAllBytes(temp))!=Store.Digest(data))throw new IOException("Ошибка проверки файла");
                    if(File.Exists(file))File.Replace(temp,file,null);else File.Move(temp,file);
                }finally{if(File.Exists(temp))File.Delete(temp);}
                Status("JAR сохранён   ·   "+file);return;
            }
            window.IsEnabled=false;
            Status("Ищем предыдущие версии Quarry…");
            var existing=await Task.Run(()=>Store.Existing(folder));
            window.IsEnabled=true;
            if(!Confirm("Закройте Minecraft перед установкой.\n\nУстановить Quarry "+Store.Version[i]+" в\n"+folder+"?"+
                (existing.Count>0?"\n\nСтарые версии будут перенесены в .quarry-backup:\n"+string.Join("\n",existing.ToArray()):""))){
                Status("Установка отменена");return;
            }
            window.IsEnabled=false;
            string backup=await Task.Run(()=>Store.Install(folder,Store.FileName[i],data,existing));
            Status("Установлена Quarry "+Store.Version[i]+"   ·   Откройте профиль Fabric 1.21.11");
            MessageBox.Show(window,"Мод установлен. Запустите Minecraft с Fabric 1.21.11 и Fabric API. Меню Quarry открывается правым Shift."+
                (backup==null?"":"\n\nРезервная копия:\n"+backup),"Quarry Nova");
        }catch(Exception e){window.IsEnabled=true;Error(e);}
        finally{window.IsEnabled=true;}
    }
    static async void Updates(){
        Btn("Updates").IsEnabled=false;
        try{
            Status("Проверяем GitHub Releases…");
            using(var http=new HttpClient()){
                http.Timeout=TimeSpan.FromSeconds(12);
                http.MaxResponseContentBufferSize=1500000;
                http.DefaultRequestHeaders.UserAgent.ParseAdd("QuarryLauncher/1.0");
                var json=await http.GetStringAsync("https://api.github.com/repos/vashgospodinq-bot/Quarry/releases?per_page=10");
                var list=new JavaScriptSerializer().Deserialize<Dictionary<string,object>[]>(json);
                if(list.Length==0){Status("На GitHub пока нет опубликованных релизов. ");return;}
                string tag=Convert.ToString(list[0]["tag_name"]);
                Status("Последняя публикация GitHub   ·   "+tag);
                if(Confirm("Последняя публикация GitHub: "+tag+"\nВыбрано в лаунчере: "+Store.Version[index]+"\nОткрыть страницу релизов для загрузки?"))
                    System.Diagnostics.Process.Start("https://github.com/vashgospodinq-bot/Quarry/releases");
            }
        }catch(Exception){Status("GitHub недоступен. Можно установить локальный JAR.");}
        finally{Btn("Updates").IsEnabled=true;}
    }
    static void Init(){
        using(var s=Asset("Layout"))window=(Window)XamlReader.Load(s);
        window.Icon=Find<Image>("Logo").Source=Picture("Iris");
        var planet=Find<Image>("Planet");Controls();WarpSetup();SetupMarket();Nova();
        var offset=new TranslateTransform();planet.RenderTransform=offset;
        if(SystemParameters.ClientAreaAnimation)
            offset.BeginAnimation(TranslateTransform.YProperty,new DoubleAnimation(-5,5,TimeSpan.FromSeconds(4)){
                AutoReverse=true,RepeatBehavior=RepeatBehavior.Forever,EasingFunction=new SineEase{EasingMode=EasingMode.EaseInOut}});
        var stars=Find<Canvas>("Sky");var rng=new Random(46);
        for(int k=0;k<174;k++){
            double size=k%12==0?2:1;
            var dot=new System.Windows.Shapes.Ellipse{Width=size,Height=size,Fill=Brushes.White,Opacity=.14+rng.NextDouble()*.57};
            Canvas.SetLeft(dot,10+rng.Next(847));Canvas.SetTop(dot,8+rng.Next(249));stars.Children.Add(dot);
        }
        Btn("Play").Click+=(s,e)=>{
            try{
                var picker=new Microsoft.Win32.OpenFileDialog{Title="Выберите свой лаунчер Minecraft",Filter="Лаунчер Minecraft (*.exe)|*.exe",CheckFileExists=true};
                if(picker.ShowDialog(window)!=true)return;
                var exe=Path.GetFullPath(picker.FileName);
                if(!Path.GetExtension(exe).Equals(".exe",StringComparison.OrdinalIgnoreCase)||new Uri(exe).IsUnc||exe.Equals(Assembly.GetExecutingAssembly().Location,StringComparison.OrdinalIgnoreCase))
                    throw new IOException("Выберите локальный игровой лаунчер.");
                if(Confirm("Открыть выбранный лаунчер?\n"+exe+"\n\nВ нём выберите Fabric 1.21.11.")){
                    System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo(exe){UseShellExecute=false,WorkingDirectory=Path.GetDirectoryName(exe)});
                    Status("Выберите профиль Fabric 1.21.11 в игровом лаунчере.");
                }
            }catch(Exception ex){Error(ex);}
        };
        Btn("Current").Click+=(s,e)=>Choose(0);Btn("Older").Click+=(s,e)=>Choose(1);
        Btn("Install").Click+=(s,e)=>Export(true);Btn("Save").Click+=(s,e)=>Export(false);
        Btn("Browse").Click+=(s,e)=>Browse();Btn("Updates").Click+=(s,e)=>Updates();
        Choose(0);PathLabel();
    }
    [STAThread] public static int Main(string[] args){
        bool test=args.Length>0&&args[0]=="--selftest";
        string root=AppDomain.CurrentDomain.BaseDirectory;
        try{
            System.Net.ServicePointManager.SecurityProtocol=System.Net.SecurityProtocolType.Tls12;
            if(args.Length>0&&args[0]=="--catalog-test"){Market.Smoke();return 0;}
            var app=new Application();Init();
            if(!test)return app.Run(window);
            Store.Test();Market.Test();Choose(1);Choose(0);
            for(int k=0;k<4;k++)SwitchPlanet(selectedPlanet+1);
            foreach(string id in new[]{"Notes","Keys","Help"}){
                Btn(id).RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
                if(Find<Grid>("Overlay").Visibility!=Visibility.Visible||Label("Body").Text.Length<20)throw new Exception(id);
                Hide();
            }
            folder=@"C:\Users\Player\AppData\Roaming\.minecraft\mods";PathLabel();
            var ui=(FrameworkElement)window.Content;
            ui.Measure(new Size(1040,744));ui.Arrange(new Rect(0,0,1040,744));ui.UpdateLayout();
            var bmp=new RenderTargetBitmap(1040,744,96,96,PixelFormats.Pbgra32);
            bmp.Render(ui);
            var png=new PngBitmapEncoder();try{
                CatalogPreview();
                ui.Measure(new Size(1040,744));ui.Arrange(new Rect(0,0,1040,744));ui.UpdateLayout();
                var visual=new DrawingVisual();
                using(var dc=visual.RenderOpen()){
                    dc.DrawImage(bmp,new Rect(0,0,1040,744));
                    var second=new RenderTargetBitmap(1040,744,96,96,PixelFormats.Pbgra32);
                    second.Render(ui);dc.DrawImage(second,new Rect(0,744,1040,744));
                }
                var combined=new RenderTargetBitmap(1040,1488,96,96,PixelFormats.Pbgra32);combined.Render(visual);
                png.Frames.Add(BitmapFrame.Create(combined));
            }catch(Exception e){File.WriteAllText(Path.Combine(root,"catalog-preview-error.txt"),e.ToString());png.Frames.Add(BitmapFrame.Create(bmp));}
            using(var f=File.Create(Path.Combine(root,"preview.png")))png.Save(f);
            return 0;
        }catch(Exception e){
            if(test||args.Length>0)File.WriteAllText(Path.Combine(root,"error.txt"),e.ToString());
            else MessageBox.Show(e.Message,"Quarry Nova");
            return 1;
        }
    }
}

