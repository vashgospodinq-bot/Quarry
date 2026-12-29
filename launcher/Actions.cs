using System;
using System.IO;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Controls;
using System.Windows.Input;
using System.Threading.Tasks;

static partial class Launcher {
    static readonly string[] Themes={"Iris","Glacier","Sunset","Orbit"};
    static BitmapSource[] skins=new BitmapSource[4];
    static int selectedPlanet;
    static void SwitchPlanet(int n){
        selectedPlanet=(n+4)%4;
        if(skins[selectedPlanet]==null){
            var source=new FormatConvertedBitmap(skins[0],PixelFormats.Bgra32,null,0);
            int w=source.PixelWidth,h=source.PixelHeight;
            byte[] pixels=new byte[w*h*4];source.CopyPixels(pixels,4*w,0);
            for(int i=0;i<pixels.Length;i+=4){
                byte b=pixels[i],g=pixels[i+1],r=pixels[i+2];
                if(selectedPlanet==1){pixels[i+1]=r;pixels[i+2]=g;}
                if(selectedPlanet==2){pixels[i]=g;pixels[i+1]=r;pixels[i+2]=b;}
                if(selectedPlanet==3){pixels[i]=r;pixels[i+2]=b;}
            }
            skins[selectedPlanet]=BitmapSource.Create(w,h,96,96,PixelFormats.Bgra32,null,pixels,w*4);
        }
        Find<Image>("Planet").Source=skins[selectedPlanet];
        Label("PlanetName").Text=Themes[selectedPlanet];
        Palette(selectedPlanet);
    }
    static void Panel(string title,string content){
        Label("Heading").Text=title;Label("Body").Text=content;
        Find<Grid>("SettingsPanel").IsEnabled=false;Find<Grid>("Dashboard").IsEnabled=false;
        Find<Grid>("Overlay").Visibility=Visibility.Visible;
        Btn("Dismiss").Focus();
    }
    static void Hide(){
        Find<Grid>("Overlay").Visibility=Visibility.Collapsed;
        Find<Grid>("SettingsPanel").IsEnabled=true;
        if(Find<Grid>("SettingsPanel").Visibility==Visibility.Visible){Btn("ReturnHome").Focus();return;}
        Find<Grid>("Dashboard").IsEnabled=true;
        Btn(index==0?"Current":"Older").Focus();
    }
    static void OpenDir(string path,string missing){
        try{
            if(!Directory.Exists(path)){Panel("Папка пока не создана",missing+"\n\n"+path);return;}
            System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo("explorer.exe","\""+Path.GetFullPath(path)+"\""){UseShellExecute=false});
        }catch(Exception e){Error(e);}
    }
    static async void Check(){
        int i=index;string source=LocalJar(i);if(source==null)return;
        window.IsEnabled=false;Status("Сверяем SHA-256…");
        try{
            string dir=folder;
            string result=await Task.Run(()=>{
                string digest=Store.Digest(Store.Read(i,source));
                string report="Выбранный JAR прошёл проверку SHA-256.";
                var jars=Store.Existing(dir);
                if(jars.Count==0)return report+"\n\nВ выбранной папке Quarry пока нет.";
                int matches=0;
                foreach(string jar in jars)using(var f=File.OpenRead(jar))using(var sha=System.Security.Cryptography.SHA256.Create()){
                    if(BitConverter.ToString(sha.ComputeHash(f)).Replace("-","").ToLowerInvariant()==digest)matches++;
                }
                return report+"\n\n"+(matches>0?"Выбранная версия установлена и совпадает с оригиналом.":"Установленный JAR отличается от выбранной сборки. Возможно, это другая версия.")+
                    (jars.Count>1?"\n\nНайдено несколько копий Quarry. Для запуска оставьте одну.":"");
            });
            window.IsEnabled=true;Status("Проверка завершена");Panel("Quarry "+Store.Version[i],result);
        }catch(Exception e){window.IsEnabled=true;Error(e);}
    }
    static void Controls(){
        skins[0]=Picture("Iris");skins[3]=Picture("Orbit");SwitchPlanet(0);
        Btn("Prev").Click+=(s,e)=>SwitchPlanet(selectedPlanet-1);
        Btn("Next").Click+=(s,e)=>SwitchPlanet(selectedPlanet+1);
        Btn("Dismiss").Click+=(s,e)=>Hide();
        window.PreviewKeyDown+=(s,e)=>{if(e.Key==Key.Escape&&Find<Grid>("Overlay").Visibility==Visibility.Visible){Hide();e.Handled=true;}};
        Btn("Help").Click+=(s,e)=>Panel("Как установить Quarry",
            "1. Закройте игру. Установите Java 21, Minecraft 1.21.11, Fabric Loader 0.18.1 или новее и Fabric API.\n\n2. Выберите версию Quarry. Если используете отдельную сборку Minecraft, укажите её папку mods через «Изменить».\n\n3. Нажмите «Установить», затем запустите профиль Fabric в игровом лаунчере. Меню Quarry открывается правым Shift.\n\nВыберите отдельный JAR Quarry для своей версии. В каталоге Modrinth можно установить моды и ресурспаки. Пак включается в настройках игры.");
        Btn("Notes").Click+=(s,e)=>Panel("Что нового  ·  "+Store.Version[index],index==0?
            "Eclipse   /   RC11\n\nКапли на стекле сливаются и набирают скорость. Ветер двигает листву, цепи и ткань. Трава и цветы реагируют на приближение.\n\n.try Deep Space   —   показать эффект на 15 секунд\n.audit   —   проверить конфликты\n.warmup   —   прогреть шейдеры":
            "Orbit   /   RC10\n\nРезервная версия с отражениями на воде, физикой волн, редактором HUD и слиянием галактик.\n\nДля возврата выберите RC10 и нажмите «Установить». При замене текущий мод попадёт в резервную копию.");
        Btn("Keys").Click+=(s,e)=>Panel("Команды Quarry",
            "Правый Shift    —    открыть меню\nV    —    удерживать для выбора эмоции\n\nВведите команду в игровом чате\n\n.studio    —    редактор эффектов\n.shader    —    редактор шейдеров\n.photos    —    галерея\n.replay    —    посмотреть запись при активном Replay\n.cine stop    —    остановить камеру"+
            (index==0?"\n.photo    —    фоторежим\n.cine point    —    сохранить точку камеры\n.replay 15    —    последние 15 секунд":""));
        Btn("Mods").Click+=(s,e)=>OpenDir(folder,"Установите мод или выберите другую папку.");
        Btn("Configs").Click+=(s,e)=>{
            var root=Directory.GetParent(folder);
            if(root!=null)OpenDir(Path.Combine(root.FullName,"config"),"Запустите профиль Fabric один раз или проверьте путь.");
        };
        Btn("Backups").Click+=(s,e)=>OpenDir(Path.Combine(folder,".quarry-backup"),"При замене установленной Quarry лаунчер сохранит старый JAR с расширением .bak.");
        Btn("Copy").Click+=(s,e)=>{try{Clipboard.SetText(folder);Status("Путь к папке модов скопирован");}catch(Exception ex){Error(ex);}};
        Btn("Verify").Click+=(s,e)=>Check();
    }
}

