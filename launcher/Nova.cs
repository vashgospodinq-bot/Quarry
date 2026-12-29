using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Shell;
using System.Web.Script.Serialization;
using Forms=System.Windows.Forms;

static partial class Market {
    static readonly SemaphoreSlim slots=new SemaphoreSlim(4);
    static readonly Dictionary<string,BitmapSource> pictures=new Dictionary<string,BitmapSource>();
    static BitmapSource Cover(string url){
        using(var sha=System.Security.Cryptography.SHA256.Create())
        using(var data=typeof(Market).Assembly.GetManifestResourceStream("Covers"))
        using(var zip=new System.IO.Compression.ZipArchive(data,System.IO.Compression.ZipArchiveMode.Read)){
            var key=BitConverter.ToString(sha.ComputeHash(System.Text.Encoding.UTF8.GetBytes(url))).Replace("-","").ToLowerInvariant();
            var entry=zip.GetEntry(key);if(entry==null)return null;
            using(var stream=entry.Open())using(var buf=new MemoryStream()){
                stream.CopyTo(buf);buf.Position=0;
                var img=new BitmapImage();img.BeginInit();img.StreamSource=buf;img.CacheOption=BitmapCacheOption.OnLoad;
                img.EndInit();img.Freeze();return img;
            }
        }
    }
    public static async Task<BitmapSource> Icon(string url,CancellationToken ct){
        Uri u;
        if(!Uri.TryCreate(url,UriKind.Absolute,out u)||u.Scheme!="https"||u.Host!="cdn.modrinth.com"||u.UserInfo!=""||!u.IsDefaultPort)return null;
        lock(pictures){BitmapSource value;if(pictures.TryGetValue(url,out value))return value;}
        var cached=Cover(url);
        if(cached!=null){lock(pictures){if(pictures.Count>=128)pictures.Clear();pictures[url]=cached;}return cached;}
        await slots.WaitAsync(ct).ConfigureAwait(false);
        try{
            var candidates=new List<Uri>{u};
            if(u.AbsolutePath.EndsWith("_96.webp",StringComparison.OrdinalIgnoreCase)&&u.Query==""){
                string origin=u.GetLeftPart(UriPartial.Path);
                origin=origin.Substring(0,origin.Length-8);
                foreach(string ext in new[]{".png",".jpg",".gif",".jpeg"})candidates.Add(new Uri(origin+ext));
            }
            foreach(var uri in candidates){
                try{
                    using(var result=await http.GetAsync(uri,ct).ConfigureAwait(false)){
                        if(!result.IsSuccessStatusCode)continue;
                        byte[] bytes=await result.Content.ReadAsByteArrayAsync().ConfigureAwait(false);
                        if(bytes.Length>3145728)continue;
                        using(var mem=new MemoryStream(bytes)){
                            var img=new BitmapImage();img.BeginInit();img.StreamSource=mem;img.CacheOption=BitmapCacheOption.OnLoad;
                            img.DecodePixelWidth=108;img.DecodePixelHeight=108;img.EndInit();img.Freeze();
                            lock(pictures){if(pictures.Count>=128)pictures.Clear();pictures[url]=img;}
                            return img;
                        }
                    }
                }catch(NotSupportedException){}catch(FileFormatException){}catch(ArgumentException){}
            }
            return null;
        }catch(Exception){return null;}finally{slots.Release();}
    }
    public static async Task<Plan> FromSlug(string slug,CancellationToken token){
        if(!Id(slug))throw new InvalidDataException();
        var p=await Get<Project>("project/"+slug,token);
        return await Resolve(new Hit{project_id=p.id},false,token);
    }
    public class Project{public string id;}
}

static partial class Launcher {
    static string PackStorage{get{return Path.Combine(Directory.GetParent(folder).FullName,"Quarry Packs");}}
    static readonly string favFile=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"QuarryNova","stars.json");
    static List<Market.Hit> starsSaved=new List<Market.Hit>();
    static CancellationTokenSource artwork=new CancellationTokenSource();
    static void WebLink(string url){
        try{System.Diagnostics.Process.Start(url);}catch(Exception e){Error(e);}
    }
    static void Settings(bool show){
        Find<Grid>("SettingsPanel").Visibility=show?Visibility.Visible:Visibility.Collapsed;
        Find<Grid>("Dashboard").IsEnabled=!show;
        Btn(show?"ReturnHome":"Settings").Focus();
    }
    static void Nova(){
        Btn("GetJar").Click+=(s,e)=>WebLink("https://quarry-iris.builteucalyptus64.chatgpt.site/?account=1");
        Btn("Site").Click+=(s,e)=>WebLink("https://quarry-visuals-hy1a.netlify.app/");
        Btn("SocialD").Click+=(s,e)=>WebLink("https://discord.gg/zKxSEpfPa");
        Btn("SocialT").Click+=(s,e)=>WebLink("https://t.me/QuarryVisual");
        Btn("Settings").Click+=(s,e)=>Settings(true);
        Btn("ReturnHome").Click+=(s,e)=>Settings(false);
        Btn("Profile").Click+=(s,e)=>WebLink("https://quarry-iris.builteucalyptus64.chatgpt.site/?account=1");
        Btn("Discord").Click+=(s,e)=>WebLink("https://discord.gg/zKxSEpfPa");
        Btn("Telegram").Click+=(s,e)=>WebLink("https://t.me/QuarryVisual");

        WindowChrome.SetWindowChrome(window,new WindowChrome{CaptionHeight=29,ResizeBorderThickness=new Thickness(5),GlassFrameThickness=new Thickness(0),CornerRadius=new CornerRadius(0),UseAeroCaptionButtons=false});
        Find<Image>("BarLogo").Source=window.Icon;
        Btn("ExitApp").Click+=(s,e)=>window.Close();
        Btn("MinApp").Click+=(s,e)=>window.WindowState=WindowState.Minimized;
        Btn("MaxApp").Click+=(s,e)=>window.WindowState=window.WindowState==WindowState.Maximized?WindowState.Normal:WindowState.Maximized;
        window.StateChanged+=(s,e)=>{
            bool full=window.WindowState==WindowState.Maximized;
            window.Padding=full?SystemParameters.WindowResizeBorderThickness:new Thickness(0);
            Btn("MaxApp").Content=full?"❐":"□";Btn("MaxApp").ToolTip=full?"Восстановить":"Развернуть";
        };
        Find<Border>("ArtCurrent").Background=new ImageBrush(scenes[0]){Viewbox=new Rect(.427,.214,.53,.355),Stretch=Stretch.UniformToFill};
        Find<Border>("ArtOlder").Background=new ImageBrush(skins[3]){Stretch=Stretch.UniformToFill};
        Btn("Bundles").Click+=(s,e)=>ShowMarket(3);Btn("TabBuild").Click+=(s,e)=>ShowMarket(3);
        Btn("Favorites").Click+=(s,e)=>ShowMarket(4);Btn("Presets").Click+=(s,e)=>ShowMarket(5);
        Btn("Refresh").Click+=(s,e)=>{if(job==null)LoadCards();};
        window.PreviewKeyDown+=(s,e)=>{
            if(job!=null||e.Handled||Find<Grid>("Overlay").IsVisible)return;
            if(Find<Grid>("SettingsPanel").IsVisible){if(e.Key==Key.Escape){Settings(false);e.Handled=true;}return;}
            if(e.Key==Key.F&&Keyboard.Modifiers==ModifierKeys.Control){
                if(!Find<Grid>("MarketPanel").IsVisible)ShowMarket(0);
                SearchBox.Focus();SearchBox.SelectAll();e.Handled=true;
            }
            if(e.Key==Key.F5&&Find<Grid>("MarketPanel").IsVisible){LoadCards();e.Handled=true;}
        };
        try{if(File.Exists(favFile)&&new FileInfo(favFile).Length<2000000){
            var items=new JavaScriptSerializer().Deserialize<List<Market.Hit>>(File.ReadAllText(favFile));
            starsSaved=items.Where(x=>x!=null&&!string.IsNullOrWhiteSpace(x.project_id)&&x.title!=null).Take(200).ToList();
        }}catch(Exception){starsSaved.Clear();}
    }
    static bool Liked(Market.Hit h){return starsSaved.Any(x=>x.project_id==h.project_id);}
    static void ToggleStar(Market.Hit h,Button b){
        var old=new List<Market.Hit>(starsSaved);
        try{
            if(Liked(h))starsSaved.RemoveAll(x=>x.project_id==h.project_id);
            else if(starsSaved.Count<200)starsSaved.Insert(0,h);else{Info("В избранном уже 200 проектов.");return;}
            Directory.CreateDirectory(Path.GetDirectoryName(favFile));
            string tmp=favFile+"."+Guid.NewGuid().ToString("N");
            File.WriteAllText(tmp,new JavaScriptSerializer().Serialize(starsSaved));
            if(File.Exists(favFile))File.Replace(tmp,favFile,null);else File.Move(tmp,favFile);
            b.Content=Liked(h)?"★":"☆";b.Foreground=ColorOf(Liked(h)?"#FFD289":"#BDACDE");
            if(tab==4)LoadCards();else Info(Liked(h)?"Добавлено в избранное   ·   "+h.title:"Удалено из избранного   ·   "+h.title);
        }catch(Exception e){starsSaved=old;Info(e.Message);}
    }
    static void Favorites(){
        var items=starsSaved.Where(x=>(x.title+" "+x.author).IndexOf(query,StringComparison.OrdinalIgnoreCase)>=0).ToArray();
        total=items.Length;page=Math.Min(page,Math.Max(0,(total-1)/12));
        DrawHits(new Market.Listing{hits=items.Skip(page*12).Take(12).ToArray()});
        Info(total==0?"Пока пусто. Нажмите ☆ рядом с проектом, чтобы сохранить его.":"Избранное   ·   "+total+"   /   200");
    }
    static async void Paint(Border badge,string url,CancellationToken ct){
        try{
            var source=await Market.Icon(url,ct);
            if(ct.IsCancellationRequested)return;
            if(source==null){badge.Child=null;badge.Background=new ImageBrush(skins[3]){Stretch=Stretch.UniformToFill};return;}
            badge.Child=null;badge.Background=new ImageBrush(source){Stretch=Stretch.UniformToFill};
        }catch(OperationCanceledException){}
    }
    static string Kind(Market.Hit h){return h.project_type=="modpack"?"modpack":h.project_type=="resourcepack"?"resourcepack":"mod";}
    static readonly string[][] sets={
        new[]{"Pulse","FPS и отзывчивость","fabric-api","sodium","lithium"},
        new[]{"Prism","Основа для шейдеров","fabric-api","sodium","iris"},
        new[]{"Feather","Экономия ресурсов в фоне и отсечение объектов","fabric-api","entityculling","dynamic-fps"},
        new[]{"Studio","Меню модов и настройки","fabric-api","cloth-config","modmenu"}
    };
    public static void CheckSets(CancellationToken token){
        foreach(var slug in sets.SelectMany(x=>x.Skip(2)).Distinct()){
            try{
                var plan=Market.FromSlug(slug,token).GetAwaiter().GetResult();
                File.AppendAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"catalog.txt"),"Preset "+slug+" "+plan.file.filename+"\n");
            }catch(Exception e){File.AppendAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"catalog.txt"),"Preset FAILED "+slug+" "+e.Message+"\n");}
        }
    }
    static void PresetRows(){
        var shown=sets.Where(x=>string.Join(" ",x).IndexOf(query,StringComparison.OrdinalIgnoreCase)>=0).ToArray();total=shown.Length;
        foreach(var set in shown){
            string[] entry=set;
            var badge=Row(entry[0]+"   /   "+entry[1],string.Join("   ·   ",entry.Skip(2)),entry[0].Substring(0,1),
              ActionButton("Состав",()=>MessageBox.Show(window,string.Join("\n",entry.Skip(2))+"\n\nВерсии подбираются на Modrinth перед загрузкой.",entry[0]),false),
              ActionButton("Собрать",()=>BuildSet(entry),true));
            badge.Background=new LinearGradientBrush(ColorsFor(entry[0]),System.Windows.Media.Colors.MidnightBlue,60);
        }
        Info("Наборы Nova   ·   Моды сохраняются в новом профиле. Установленную сборку не меняем.");
    }
    static Color ColorsFor(string name){return ((SolidColorBrush)ColorOf(name=="Pulse"?"#B35DFF":name=="Prism"?"#EB76CE":name=="Studio"?"#FEA569":"#44DCCE")).Color;}
    static async void BuildSet(string[] set){
        if(job!=null)return;
        string root;
        using(var d=new Forms.FolderBrowserDialog{Description="Куда создать отдельную папку профиля Nova?"}){
            if(d.ShowDialog()!=Forms.DialogResult.OK)return;root=d.SelectedPath;
        }
        string target=Path.Combine(root,"Nova-"+set[0]+"-1.21.11");
        if(Directory.Exists(target)){Info("Такая сборка уже есть. Выберите другую папку.");return;}
        var current=job=new CancellationTokenSource(TimeSpan.FromMinutes(5));State();
        string temp=Path.Combine(root,"Nova-"+Guid.NewGuid().ToString("N"));
        try{
            var plans=new List<Market.Plan>();
            foreach(string slug in set.Skip(2)){Info("Подбор версии   ·   "+slug);plans.Add(await Market.FromSlug(slug,current.Token));}
            var names=plans.Select(p=>p.file.filename+(string.IsNullOrEmpty(p.dependencies)?"":"   /   требует "+p.dependencies));
            if(!Confirm("Создать профиль "+target+"?\n\n"+string.Join("\n",names)+"\n\nСкачиваются только перечисленные файлы. Дополнительные зависимости, Fabric и Quarry устанавливаются отдельно.")){Info("Создание отменено.");return;}
            foreach(var plan in plans){
                string label=plan.file.filename;
                await Market.Save(plan,Path.Combine(temp,"mods"),new Progress<int>(n=>{if(job==current)Info(label+"   ·   "+n+"%");}),current.Token);
            }
            current.Token.ThrowIfCancellationRequested();
            Directory.Move(temp,target);
            Info("Готово   ·   "+target);
            if(Confirm("Папка готова. Выберите её как каталог игры в профиле Fabric 1.21.11.\n\n"+target+"\n\nПереключить Quarry Nova на эту папку?")){
                folder=Path.Combine(target,"mods");PathLabel();Status("Профиль Nova   /   "+set[0]);
            }
        }catch(Exception e){Info(current.IsCancellationRequested?"Создание отменено":e.Message);}
        finally{
            try{if(Directory.Exists(temp))Directory.Delete(temp,true);}catch(IOException){Info("Проверьте временную папку "+temp);}catch(UnauthorizedAccessException){Info("Не удалось очистить "+temp);}
            job=null;current.Dispose();State();
        }
    }
}
