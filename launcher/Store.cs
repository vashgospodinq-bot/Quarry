using System;
using System.IO;
using System.IO.Compression;
using System.Collections.Generic;
using System.Reflection;
using System.Security.Cryptography;
using System.Web.Script.Serialization;

static class Store {
    public static readonly string[] Version={"1.16.0-rc.11","1.16.0-rc.10"};
    public static readonly string[] FileName={"Quarry-Visuals-1.16.0-rc.11.jar","Quarry-Visuals-1.16.0-rc.10.jar"};
    static readonly string[] Hash={"10e7824f5b4cf518e5f19e3b2d9aa023e7196caef4992742d4bce2a0b097f736","e12612d259e8bdcd38496bd2de83174004a20e29dcf437abcc13fa97221e6c0c"};
    const int First=10413571, Second=10406274;
    public static string Digest(byte[] data) {
        using(var h=SHA256.Create())return BitConverter.ToString(h.ComputeHash(data)).Replace("-","").ToLowerInvariant();
    }
    public static byte[] Read(int idx){
        using(var f=File.OpenRead(Assembly.GetExecutingAssembly().Location))
        return FromStream(f,idx,First,Second,Hash[idx],Version[idx]);
    }
    static byte[] FromStream(Stream f,int idx,int first,int second,string hash,string version){
        using(var reader=new BinaryReader(f)){
            if(f.Length<=first+second)throw new IOException("Нет встроенных сборок. Используйте полный выпуск лаунчера.");
            f.Position=f.Length-second-(idx==0?first:0);
            byte[] b=reader.ReadBytes(idx==0?first:second);
            if(Digest(b)!=hash)throw new InvalidDataException("Нарушена целостность сборки. Установка отменена.");
            using(var s=new MemoryStream(b))if(Identify(s)!=version)throw new InvalidDataException("Неверная версия.");
            return b;
        }
    }
    static string Identify(Stream stream){
        using(var jar=new ZipArchive(stream,ZipArchiveMode.Read,true)){
            var entry=jar.GetEntry("fabric.mod.json");
            if(entry==null||entry.Length>524288)return null;
            using(var text=new StreamReader(entry.Open())){
                var d=new JavaScriptSerializer().Deserialize<Dictionary<string,object>>(text.ReadToEnd());
                object id,v;
                if(d!=null&&d.TryGetValue("id",out id)&&"quarry_client".Equals(id)&&d.TryGetValue("version",out v))return v as string;
            }
        }
        return null;
    }
    public static List<string> Existing(string folder){
        var list=new List<string>();
        if(Directory.Exists(folder))foreach(string path in Directory.EnumerateFiles(folder,"*.jar")){
            if(!Path.GetExtension(path).Equals(".jar",StringComparison.OrdinalIgnoreCase))continue;
            try{using(var s=File.OpenRead(path))if(Identify(s)!=null)list.Add(path);}
            catch(InvalidDataException){}catch(ArgumentException){}catch(InvalidOperationException){}
        }
        return list;
    }
    public static string Install(string folder,string name,byte[] data,List<string> old){
        Directory.CreateDirectory(folder);
        string dest=Path.Combine(folder,name), tmp=Path.Combine(folder,".quarry-"+Guid.NewGuid().ToString("N")+".tmp");
        string backup=Path.Combine(folder,".quarry-backup",DateTime.Now.ToString("yyyyMMdd-HHmmss")+"-"+Guid.NewGuid().ToString("N").Substring(0,6));
        var moved=new List<string>();
        try{
            using(var f=new FileStream(tmp,FileMode.CreateNew,FileAccess.Write,FileShare.None)){f.Write(data,0,data.Length);f.Flush(true);}
            if(Digest(File.ReadAllBytes(tmp))!=Digest(data))throw new IOException("Ошибка записи JAR");
            if(old.Count>0)Directory.CreateDirectory(backup);
            foreach(string p in old){
                using(var s=File.OpenRead(p))if(Identify(s)==null)throw new IOException("Список модов изменился.");
                File.Move(p,Path.Combine(backup,Path.GetFileName(p)+".bak"));
                moved.Add(p);
            }
            File.Move(tmp,dest);
            return old.Count==0?null:backup;
        }catch{
            bool failed=false;
            foreach(string p in moved)try{File.Move(Path.Combine(backup,Path.GetFileName(p)+".bak"),p);}catch{failed=true;}
            if(failed)throw new IOException("Проверьте резервные копии в "+backup);
            throw;
        }finally{if(File.Exists(tmp))File.Delete(tmp);}
    }
    public static void Test(){
        string dir=Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N"));
        Directory.CreateDirectory(dir);
        try{
            string old=Path.Combine(dir,"old.jar");
            using(var f=File.Create(old))using(var z=new ZipArchive(f,ZipArchiveMode.Create))
            using(var w=new StreamWriter(z.CreateEntry("fabric.mod.json").Open()))w.Write("{\"id\":\"quarry_client\",\"version\":\"1\"}");
            byte[] data=File.ReadAllBytes(old);
            byte[] second;
            using(var archive=new MemoryStream()){
                using(var zip=new ZipArchive(archive,ZipArchiveMode.Create,true))
                using(var meta=new StreamWriter(zip.CreateEntry("fabric.mod.json").Open()))
                    meta.Write("{\"id\":\"quarry_client\",\"version\":\"2-preview\"}");
                second=archive.ToArray();
            }
            var test=new MemoryStream();
            test.WriteByte(33);test.Write(data,0,data.Length);test.Write(second,0,second.Length);
            byte[] bundle=test.ToArray();
            FromStream(new MemoryStream(bundle),0,data.Length,second.Length,Digest(data),"1");
            FromStream(new MemoryStream(bundle),1,data.Length,second.Length,Digest(second),"2-preview");
            bundle[2]^=1;
            try{FromStream(new MemoryStream(bundle),0,data.Length,second.Length,Digest(data),"1");throw new Exception("digest");}catch(InvalidDataException){}
            File.WriteAllText(Path.Combine(dir,"other.jar"),"keep");
            var found=Existing(dir);
            if(found.Count!=1)throw new Exception("detect");
            try{Install(dir,"other.jar",data,found);throw new Exception("overwrite");}catch(IOException){}
            if(!File.Exists(old)||File.ReadAllText(Path.Combine(dir,"other.jar"))!="keep")throw new Exception("rollback");
            string backup=Install(dir,"new.jar",data,found);
            if(Existing(dir).Count!=1||File.Exists(old)||!File.Exists(Path.Combine(backup,"old.jar.bak")))throw new Exception("backup");
        }finally{Directory.Delete(dir,true);}
    }
}
