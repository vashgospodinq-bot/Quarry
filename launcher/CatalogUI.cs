using System;
using System.IO;
using System.Linq;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Threading;
using System.Threading.Tasks;

static partial class Launcher {
    static int tab,page,total,order;
    static readonly string[] orders={"downloads","updated","newest","relevance"};
    static readonly string[] titles={"Популярные","Обновлены","Новинки","По запросу"};
    static string query="";
    static CancellationTokenSource job;
    static StackPanel Cards{get{return Find<StackPanel>("Cards");}}
    static string Packs{get{return Path.Combine(Directory.GetParent(folder).FullName,"resourcepacks");}}
    static TextBox SearchBox{get{return Find<TextBox>("Query");}}
    static void Info(string t){Label("Info").Text=t;Label("Info").ToolTip=t;}
    static void State(){
        bool free=job==null;
        Find<StackPanel>("Tools").IsEnabled=Cards.IsEnabled=free;
        Btn("CancelJob").Visibility=free?Visibility.Collapsed:Visibility.Visible;
        Btn("Back").IsEnabled=free&&page>0;
        Btn("Forward").IsEnabled=free&&(page+1)*12<total;
        Btn("Sort").IsEnabled=tab<2||tab==3;
        foreach(string name in new[]{"Favorites","Presets","Refresh"})Btn(name).IsEnabled=free;
        Label("Page").Text="Страница "+(page+1)+"   ·   "+(tab==2?"Локальные файлы":total+" результатов")+"   ·   "+(tab==3?PackStorage:tab==1?Packs:folder);
        Label("Page").ToolTip=Label("Page").Text;
    }
    static void CloseCatalog(){
        if(job!=null){job.Cancel();return;}
        artwork.Cancel();Find<Grid>("MarketPanel").Visibility=Visibility.Collapsed;
        Find<Grid>("Dashboard").IsEnabled=true;Btn("ShopMods").Focus();
    }
    static void SetupMarket(){
        Btn("ShopMods").Click+=(s,e)=>ShowMarket(0);Btn("TabMods").Click+=(s,e)=>ShowMarket(0);
        Btn("ShopPacks").Click+=(s,e)=>ShowMarket(1);Btn("TabPacks").Click+=(s,e)=>ShowMarket(1);
        Btn("Library").Click+=(s,e)=>ShowMarket(2);Btn("TabLocal").Click+=(s,e)=>ShowMarket(2);
        Btn("PackFolder").Click+=(s,e)=>OpenDir(Packs,"Папка появится после установки первого пака.");
        Btn("CloseShop").Click+=(s,e)=>CloseCatalog();
        Btn("CancelJob").Click+=(s,e)=>{if(job!=null)job.Cancel();};
        Btn("Back").Click+=(s,e)=>{page--;LoadCards();};
        Btn("Forward").Click+=(s,e)=>{page++;LoadCards();};
        Btn("Search").Click+=(s,e)=>SearchNow();
        Btn("Sort").Click+=(s,e)=>{order=(order+1)%4;page=0;LoadCards();};
        SearchBox.KeyDown+=(s,e)=>{if(e.Key==Key.Enter&&job==null){e.Handled=true;SearchNow();}};
        window.PreviewKeyDown+=(s,e)=>{if(e.Key==Key.Escape&&Find<Grid>("MarketPanel").IsVisible){CloseCatalog();e.Handled=true;}};
        window.Closing+=(s,e)=>{if(job!=null){job.Cancel();e.Cancel=true;Info("Отмена операции…");}};
    }
    static void SearchNow(){query=SearchBox.Text.Trim();page=0;if(query!="")order=3;else order=0;LoadCards();}
    static void ShowMarket(int n){
        if(job!=null)return;
        tab=n;page=order=0;query=SearchBox.Text="";
        Find<Grid>("Dashboard").IsEnabled=false;Find<Grid>("MarketPanel").Visibility=Visibility.Visible;
        int i=0;
        foreach(string key in new[]{"TabMods","TabPacks","TabLocal","TabBuild","Favorites","Presets"})Btn(key).Background=ColorOf(i++==tab?"#693ABA":"#211C30");
        LoadCards();
    }
    static Button ActionButton(string text,Action click,bool primary){
        var b=new Button{Content=text,Height=39,MinWidth=104,Margin=new Thickness(8,0,0,0),Background=ColorOf(primary?"#693ABA":"#251F35")};
        b.Click+=(s,e)=>click();return b;
    }
    static Border Row(string name,string note,string symbol,params Button[] buttons){
        var line=new DockPanel{LastChildFill=true};
        var badge=new Border{Width=48,Height=48,Margin=new Thickness(0,0,16,0),Background=ColorOf("#362352"),CornerRadius=new CornerRadius(14),
            Child=new TextBlock{Text=symbol,FontSize=24,Foreground=ColorOf("#CDADFF"),VerticalAlignment=VerticalAlignment.Center,HorizontalAlignment=HorizontalAlignment.Center}};
        line.Children.Add(badge);
        foreach(var b in buttons.Reverse()){DockPanel.SetDock(b,Dock.Right);line.Children.Add(b);}
        var labels=new StackPanel{VerticalAlignment=VerticalAlignment.Center,Margin=new Thickness(0,0,14,0)};
        labels.Children.Add(new TextBlock{Text=name,ToolTip=name,FontSize=17,FontWeight=FontWeights.SemiBold,TextTrimming=TextTrimming.CharacterEllipsis});
        labels.Children.Add(new TextBlock{Text=note,ToolTip=note,Margin=new Thickness(0,5,0,0),FontSize=13,Foreground=ColorOf("#BEB1DA"),TextTrimming=TextTrimming.CharacterEllipsis});
        line.Children.Add(labels);
        Cards.Children.Add(new Border{Background=ColorOf("#1B162A"),CornerRadius=new CornerRadius(18),Padding=new Thickness(16,12,16,12),Child=line,Margin=new Thickness(0,0,0,9)});return badge;
    }
    static void Local(){
        var files=new[]{folder,Packs}.Where(Directory.Exists).SelectMany(d=>Directory.EnumerateFiles(d))
          .Where(f=>new[]{".jar",".zip",".jar.disabled",".zip.disabled"}.Any(x=>f.EndsWith(x,StringComparison.OrdinalIgnoreCase))&&Path.GetFileName(f).IndexOf(query,StringComparison.OrdinalIgnoreCase)>=0)
          .OrderBy(f=>Path.GetFileName(f)).ToArray();
        total=files.Length;page=Math.Min(page,Math.Max(0,(total-1)/12));
        foreach(string path in files.Skip(page*12).Take(12)){
            bool off=path.EndsWith(".disabled",StringComparison.OrdinalIgnoreCase),pack=Path.GetDirectoryName(path)==Packs;
            string name=Path.GetFileName(path);
            var localBadge=Row(off?name.Substring(0,name.Length-9):name,(pack?"Ресурспак":"Мод")+"   ·   "+(off?"Отключён":"В папке игры")+"   ·   "+(new FileInfo(path).Length/1048576.0).ToString("0.00")+" МБ",pack?"▧":"◈",
              ActionButton("Папка",()=>OpenDir(Path.GetDirectoryName(path),"Папка недоступна."),false),
              ActionButton(off?"Вернуть":"Отключить",()=>{
                try{
                    if(!Confirm("Закройте игру. "+(off?"Вернуть":"Отключить")+" файл?\n\n"+path+"\n\nИзменится только расширение. Проверьте зависимости других модов."))return;
                    File.Move(path,off?path.Substring(0,path.Length-9):path+".disabled");LoadCards();
                }catch(Exception e){Error(e);}
              },off));
            LocalPaint(localBadge,path,pack,artwork.Token);
        }
        Info(total==0?"Нет файлов по этому запросу. Проверьте путь к профилю.":"Файлы в mods и resourcepacks   ·   Отключённые файлы можно вернуть");
    }
    static async void LoadCards(){
        if(job!=null)return;
        artwork.Cancel();artwork.Dispose();artwork=new CancellationTokenSource();Cards.Children.Clear();Find<ScrollViewer>("Results").ScrollToTop();total=0;
        job=new CancellationTokenSource(TimeSpan.FromSeconds(35));State();Btn("Sort").Content=titles[order];
        try{
            if(tab==2){Local();return;}if(tab==4){Favorites();return;}if(tab==5){PresetRows();return;}
            Info("Запрашиваем каталог Modrinth…");
            var data=await Market.Search(tab==1,query,page,orders[order],job.Token,tab==3);
            job.Token.ThrowIfCancellationRequested();
            total=data.total_hits;
            DrawHits(data);
            Info(tab==3?"Сборки Modrinth   ·   Скачайте .mrpack для импорта в совместимый игровой лаунчер":data.hits.Length==0?"Ничего не найдено. Измените запрос.":"Стабильные версии проверяются перед загрузкой   ·   Нажмите «Установить» для просмотра деталей");
        }catch(Exception e){Info(job.IsCancellationRequested?"Запрос прерван. Нажмите «Найти» для повтора.":"Каталог недоступен. "+e.Message);}
        finally{job.Dispose();job=null;State();SearchBox.Focus();}
    }
    static void OpenProject(Market.Hit hit){
        if(!System.Text.RegularExpressions.Regex.IsMatch(hit.project_id??"",@"\A[a-zA-Z0-9_-]{1,64}\z"))return;
        try{System.Diagnostics.Process.Start("https://modrinth.com/"+Kind(hit)+"/"+hit.project_id);}
        catch(Exception e){Error(e);}
    }
    static void DrawHits(Market.Listing data){
            foreach(var hit in data.hits){
                var item=hit;
                string kind=Kind(item);
                var star=ActionButton(Liked(item)?"★":"☆",()=>{},false);
                star.MinWidth=0;star.Width=39;star.FontSize=19;star.Padding=new Thickness(0);
                star.Foreground=ColorOf(Liked(item)?"#FFD289":"#BDACDE");star.ToolTip="В избранное / убрать";
                star.Click+=(s,e)=>ToggleStar(item,star);
                var badge=Row(item.title,item.author+"   ·   "+item.downloads.ToString("N0")+"   ·   "+item.description,string.IsNullOrEmpty(item.title)?"✦":item.title.Substring(0,1),
                    star,ActionButton("Modrinth ↗",()=>OpenProject(item),false),
                    ActionButton("Описание",()=>MessageBox.Show(window,item.title+"   ·   "+item.author+"\n\n"+item.description+"\n\nModrinth   /   "+kind+"   /   "+item.project_id,"Quarry Nova"),false),
                    ActionButton(kind=="modpack"?".mrpack ↓":"Установить",()=>Download(item),true));
                Paint(badge,item.icon_url,artwork.Token);
            }
    }
    static void CatalogPreview(){
        var data=Task.Run(()=>Market.Search(false,"",0,"downloads",CancellationToken.None)).GetAwaiter().GetResult();
        Task.Run(async ()=>{
            var imgs=await Task.WhenAll(data.hits.Select(h=>Market.Icon(h.icon_url,CancellationToken.None)));
            File.WriteAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"art.txt"),"Dashboard artwork "+imgs.Count(i=>i!=null)+"/"+imgs.Length);
        }).GetAwaiter().GetResult();
        tab=0;total=data.total_hits;
        Find<Grid>("Dashboard").IsEnabled=false;
        Find<Grid>("MarketPanel").Visibility=Visibility.Visible;
        Btn("TabMods").Background=ColorOf("#693ABA");
        State();DrawHits(data);
        Info("Стабильные версии проверяются перед загрузкой   ·   Нажмите «Установить» для просмотра деталей");
        if(Cards.Children.Count==0)throw new InvalidDataException("No catalog results");
    }
    static async void Download(Market.Hit hit){
        if(job!=null)return;
        bool pack=Kind(hit)=="resourcepack",bundle=Kind(hit)=="modpack";string dest=bundle?PackStorage:pack?Packs:folder;
        var current=job=new CancellationTokenSource(TimeSpan.FromMinutes(4));State();
        try{
            Info("Проверяем выпуски и зависимости…");
            var plan=await Market.Resolve(hit,pack,current.Token,bundle);
            current.Token.ThrowIfCancellationRequested();
            var f=plan.file;string target=Path.Combine(dest,f.filename);
            if(File.Exists(target)||File.Exists(target+".disabled")){Info("Файл уже есть. Проверьте вкладку «Установлено».");return;}
            string details=hit.title+"   /   "+hit.author+"\n"+plan.version+"   ·   "+(f.size/1048576.0).ToString("0.00")+" МБ   ·   Modrinth\n\n"+target;
            if(plan.dependencies!="")details+="\n\nОбязательные зависимости (устанавливаются отдельно)\n"+plan.dependencies;
            if(!pack&&!bundle)details+="\n\nМоды выполняют код в игре. Проверьте автора и удалите дубликаты версий перед запуском.";
            if(!Confirm(bundle?details+"\n\nСкачать архив .mrpack? Импортируйте его в совместимом игровом лаунчере.":details+"\n\nЗакройте Minecraft. Скачать и установить?")){Info("Установка отменена.");return;}
            var progress=new Progress<int>(p=>{if(job==current)Info(hit.title+"   ·   "+p+"%"+(p==100?"   ·   Проверяем SHA-512…":""));});
            await Market.Save(plan,dest,progress,current.Token);
            if(bundle){Info("Готово   ·   "+target);OpenDir(dest,"Папка сборок недоступна");return;}Info("Установлено   ·   "+hit.title+(pack?"   ·   Включите пак в настройках игры":"   ·   Перезапустите игру"));
        }catch(Exception e){Info(current.IsCancellationRequested?"Загрузка отменена или истекло время.":e.Message);}
        finally{job=null;current.Dispose();State();}
    }
}
