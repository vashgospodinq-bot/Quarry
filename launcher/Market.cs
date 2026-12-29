using System;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Net.Http;
using System.Security.Cryptography;
using System.Threading;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using System.Text.RegularExpressions;

static partial class Market {
    public class Hit {public string project_id,author,title,description,icon_url,project_type;public long downloads;}
    public class Listing {public int total_hits;public Hit[] hits;}
    public class Hashes {public string sha512;}
    public class Asset {public string filename,url;public bool primary;public long size;public Hashes hashes;}
    public class Dep {public string dependency_type,project_id,version_id;}
    public class Release {public string project_id,version_number,version_type;public string[] game_versions,loaders;public Asset[] files;public Dep[] dependencies;}
    public class Plan {public string version,dependencies;public Asset file;public bool pack,bundle;}
    const string Game="1.21.11";
    const long Limit=256L*1024*1024;
    static readonly HttpClient http=new HttpClient(new HttpClientHandler{AllowAutoRedirect=false,UseCookies=false}){Timeout=TimeSpan.FromSeconds(30),MaxResponseContentBufferSize=8388608};
    static Market(){http.DefaultRequestHeaders.UserAgent.ParseAdd("QuarryVisuals/4.0 (+https://github.com/vashgospodinq-bot/Quarry)");}
    static string Enc(string value){return Uri.EscapeDataString(value);}
    static async Task<T> Get<T>(string path,CancellationToken ct){
        using(var res=await http.GetAsync("https://api.modrinth.com/v2/"+path,ct)){
            if((int)res.StatusCode==429)throw new IOException("Слишком много запросов. Подождите минуту.");
            res.EnsureSuccessStatusCode();
            string json=await res.Content.ReadAsStringAsync();
            return new JavaScriptSerializer{MaxJsonLength=8388608}.Deserialize<T>(json);
        }
    }
    public static Task<Listing> Search(bool pack,string query,int page,string order,CancellationToken ct,bool bundle=false){
        string facets="[[\"versions:"+Game+"\"],[\"project_type:"+(bundle?"modpack":pack?"resourcepack":"mod")+"\"]"+(pack?"":",[\"categories:fabric\"],[\"client_side:required\",\"client_side:optional\"]")+"]";
        return Get<Listing>("search?limit=12&offset="+(page*12)+"&query="+Enc(query)+"&index="+order+"&facets="+Enc(facets),ct);
    }
    static bool Id(string s){return s!=null&&Regex.IsMatch(s,@"\A[a-zA-Z0-9_-]{1,64}\z");}
    static void Validate(Asset file,bool pack,bool bundle=false){
        Uri u;
        if(file==null || !Uri.TryCreate(file.url,UriKind.Absolute,out u)||u.Scheme!="https"||u.Host!="cdn.modrinth.com"||!u.IsDefaultPort||u.UserInfo!=""||!u.AbsolutePath.StartsWith("/data/",StringComparison.Ordinal))
            throw new InvalidDataException("Недопустимый адрес файла.");
        string name=file.filename;
        if(string.IsNullOrWhiteSpace(name)||name.Length>175||name.StartsWith(".")||name.Trim()!=name||name.IndexOfAny(Path.GetInvalidFileNameChars())>=0||Path.GetFileName(name)!=name||
            !name.EndsWith(bundle?".mrpack":pack?".zip":".jar",StringComparison.OrdinalIgnoreCase)||Regex.IsMatch(name,@"^(con|prn|aux|nul|com[0-9]|lpt[0-9])\s*\.",RegexOptions.IgnoreCase)||name.Any(c=>char.GetUnicodeCategory(c)==System.Globalization.UnicodeCategory.Format))
            throw new InvalidDataException("Недопустимое имя файла.");
        if(file.size<=0||file.size>Limit||file.hashes==null||!Regex.IsMatch(file.hashes.sha512??"",@"\A[0-9a-fA-F]{128}\z"))throw new InvalidDataException("Требуется SHA-512 и размер до 256 МБ.");
    }
    public static async Task<Plan> Resolve(Hit hit,bool pack,CancellationToken ct,bool bundle=false){
        if(!Id(hit.project_id))throw new InvalidDataException();
        var list=await Get<Release[]>("project/"+hit.project_id+"/version?game_versions="+Enc("[\""+Game+"\"]")+"&loaders="+Enc(pack?"[\"minecraft\"]":"[\"fabric\"]"),ct);
        foreach(var v in list.Where(v=>v.project_id==hit.project_id&&v.version_type=="release"&&v.game_versions.Contains(Game)&&v.loaders.Contains(pack?"minecraft":"fabric"))){
            var f=v.files.OrderByDescending(x=>x.primary).FirstOrDefault(x=>x.filename.EndsWith(bundle?".mrpack":pack?".zip":".jar",StringComparison.OrdinalIgnoreCase));
            if(f==null)continue;
            Validate(f,pack,bundle);
            var deps=new System.Collections.Generic.List<string>();
            foreach(var d in (v.dependencies??new Dep[0]).Where(x=>x.dependency_type=="required").Take(12)){
                string title=d.project_id??d.version_id??"См. страницу проекта";
                if(Id(d.project_id)){
                    try{var p=await Get<Hit>("project/"+d.project_id,ct);title=p.title??title;}catch(HttpRequestException){}
                }
                deps.Add(title);
            }
            return new Plan{version=v.version_number,file=f,pack=pack,bundle=bundle,dependencies=string.Join(", ",deps)};
        }
        throw new IOException("Нет стабильного выпуска для этого профиля. Откройте страницу проекта.");
    }
    static void Check(string path,Asset file,bool pack,bool bundle=false){
        using(var fs=File.OpenRead(path))using(var sha=SHA512.Create()){
            if(fs.Length!=file.size||!BitConverter.ToString(sha.ComputeHash(fs)).Replace("-","").Equals(file.hashes.sha512,StringComparison.OrdinalIgnoreCase))throw new InvalidDataException("SHA-512 или размер не совпадает.");
            fs.Position=0;
            using(var zip=new ZipArchive(fs,ZipArchiveMode.Read)){
                var meta=zip.GetEntry(bundle?"modrinth.index.json":pack?"pack.mcmeta":"fabric.mod.json");
                if(meta==null||meta.Length==0||meta.Length>(bundle?8388608:1048576))throw new InvalidDataException("Нет подходящего описания в архиве.");
                if(pack&&zip.Entries.Any(e=>e.FullName.Contains("../")||e.FullName.Contains("\\")||e.FullName.StartsWith("/")||e.FullName.Contains(":")))throw new InvalidDataException("Некорректная структура пака.");
            }
        }
    }
    public static async Task Save(Plan plan,string dir,IProgress<int> progress,CancellationToken ct){
        var f=plan.file;Validate(f,plan.pack,plan.bundle);
        Directory.CreateDirectory(dir);
        if((File.GetAttributes(dir)&FileAttributes.ReparsePoint)!=0)throw new IOException("Выберите обычную папку.");
        string target=Path.Combine(dir,f.filename);
        if(File.Exists(target))throw new IOException("Этот файл уже есть. Замена отменена.");
        string temp=Path.Combine(dir,".quarry-"+Guid.NewGuid().ToString("N")+".part");
        try{
            using(var res=await http.GetAsync(f.url,HttpCompletionOption.ResponseHeadersRead,ct)){
                res.EnsureSuccessStatusCode();
                using(var input=await res.Content.ReadAsStreamAsync())
                using(var output=new FileStream(temp,FileMode.CreateNew,FileAccess.Write,FileShare.None,65536,true)){
                    byte[] buffer=new byte[65536];int n,last=-1;long received=0;
                    using(ct.Register(()=>res.Dispose())){
                        while((n=await input.ReadAsync(buffer,0,buffer.Length,ct))>0){
                            received+=n;if(received>f.size)throw new InvalidDataException("Превышен заявленный размер.");
                            await output.WriteAsync(buffer,0,n,ct);
                            int pct=(int)(received*100/f.size);if(pct!=last&&progress!=null)progress.Report(pct);last=pct;
                        }
                    }
                }
            }
            await Task.Run(()=>Check(temp,f,plan.pack,plan.bundle),ct);
            ct.ThrowIfCancellationRequested();File.Move(temp,target);
        }finally{if(File.Exists(temp))File.Delete(temp);}
    }
    public static void Test(){
        var f=new Asset{url="https://cdn.modrinth.com/data/a/file",size=25,hashes=new Hashes{sha512=new string('a',128)}};
        foreach(string bad in new[]{"../a.jar","a.exe","test.jar:bad.jar","con.jar","a.zip"}){
            f.filename=bad;try{Validate(f,false);throw new Exception("name");}catch(InvalidDataException){}
        }
        f.filename="ok.jar";Validate(f,false);
        f.url="https://cdn.modrinth.com.example.org/data/file";try{Validate(f,false);throw new Exception("host");}catch(InvalidDataException){}
    }
    public static void Smoke(){
        var root=Directory.CreateDirectory(Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N"))).FullName;
        try{
            using(var cancel=new CancellationTokenSource(TimeSpan.FromSeconds(55))){
                foreach(int k in new[]{0,1,2}){
                    bool pack=k==1;
                    var hits=Search(pack,k==0?"fabric api":"",0,"downloads",cancel.Token,k==2).GetAwaiter().GetResult();
                    var images=Task.WhenAll(hits.hits.Select(h=>Icon(h.icon_url,cancel.Token))).GetAwaiter().GetResult();
                    File.AppendAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"catalog.txt"),"Art "+k+" "+images.Count(img=>img!=null)+"/"+images.Length+"\n");
                    bool ok=false;
                    foreach(var h in hits.hits.Take(6)){
                        Plan p;try{p=Resolve(h,pack,cancel.Token,k==2).GetAwaiter().GetResult();}catch(IOException){continue;}
                        if(p.file.size>20000000)continue;
                        Save(p,root,null,cancel.Token).GetAwaiter().GetResult();
                        File.AppendAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"catalog.txt"),h.title+" "+p.file.filename+" SHA512 OK\n");
                        ok=true;break;
                    }
                    if(!ok)throw new Exception("No sample for "+(k==2?"modpack":pack?"resourcepack":"mod"));
                }
                Launcher.CheckSets(cancel.Token);
            }
        }finally{Directory.Delete(root,true);}
    }
}
