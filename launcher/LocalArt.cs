using System;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Collections.Generic;
using System.Web.Script.Serialization;

static partial class Launcher {
    static byte[] ReadEntry(ZipArchiveEntry e,int max){
        if(e==null||e.Length<1||e.Length>max)return null;
        using(var stream=e.Open())using(var reader=new BinaryReader(stream))return reader.ReadBytes((int)e.Length);
    }
    static BitmapSource LocalImage(string path,bool pack){
        using(var file=new FileStream(path,FileMode.Open,FileAccess.Read,FileShare.ReadWrite|FileShare.Delete))
        using(var zip=new ZipArchive(file,ZipArchiveMode.Read)){
            string name="pack.png";
            if(!pack){
                byte[] meta=ReadEntry(zip.GetEntry("fabric.mod.json"),524288);
                if(meta==null)return null;
                var json=new JavaScriptSerializer().Deserialize<Dictionary<string,object>>(System.Text.Encoding.UTF8.GetString(meta));
                object icon;
                if(!json.TryGetValue("icon",out icon))return null;
                var sizes=icon as Dictionary<string,object>;
                name=sizes==null?icon as string:sizes.Values.OfType<string>().LastOrDefault();
            }
            if(string.IsNullOrEmpty(name))return null;
            byte[] data=ReadEntry(zip.GetEntry(name),2097152);
            if(data==null)return null;
            using(var mem=new MemoryStream(data)){
                var img=new BitmapImage();img.BeginInit();img.StreamSource=mem;img.CacheOption=BitmapCacheOption.OnLoad;
                img.DecodePixelWidth=100;img.DecodePixelHeight=100;img.EndInit();img.Freeze();return img;
            }
        }
    }
    static async void LocalPaint(Border badge,string path,bool pack,CancellationToken ct){
        try{
            var image=await Task.Run(()=>LocalImage(path,pack),ct);
            if(image==null||ct.IsCancellationRequested)return;
            badge.Child=null;badge.Background=new ImageBrush(image){Stretch=Stretch.UniformToFill};
        }catch(Exception){/* Optional artwork never prevents file management. */}
    }
}
