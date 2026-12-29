"""Build a small cover cache for Windows machines without a WebP codec."""
import concurrent.futures as cf
import hashlib, io, json, pathlib, urllib.request, urllib.parse, zipfile
from PIL import Image
Image.MAX_IMAGE_PIXELS=5000000
def get(url):
    req=urllib.request.Request(url,headers={"User-Agent":"QuarryVisuals/4.0 (+https://github.com/vashgospodinq-bot/Quarry)"})
    with urllib.request.urlopen(req,timeout=8) as f:
        data=f.read(3145729)
        if len(data)>3145728:raise ValueError("asset size")
        return data
def icon(url):
    try:
        if not url.startswith("https://cdn.modrinth.com/"):return
        with Image.open(io.BytesIO(get(url))) as src:
            if src.width*src.height>5000000:return
            img=src.convert("RGBA")
            img.thumbnail((104,104),Image.Resampling.LANCZOS)
            out=io.BytesIO()
            img.save(out,format="PNG")
            return hashlib.sha256(url.encode()).hexdigest(),out.getvalue()
    except Exception:return
urls=set()
for kind,query in [('mod',''),('resourcepack',''),('modpack',''),('mod','fabric api')]:
    filters=[['versions:1.21.11'],['project_type:'+kind]]
    if kind!='resourcepack':filters += [['categories:fabric'],['client_side:required','client_side:optional']]
    try:
        args=urllib.parse.urlencode(dict(limit=48 if not query else 12,offset=0,query=query,index="downloads",facets=json.dumps(filters,separators=(',',':'))))
        for item in json.loads(get("https://api.modrinth.com/v2/search?"+args))["hits"]:
            if item.get("icon_url"):urls.add(item["icon_url"])
    except Exception as error:print("Catalog preview",error)
count=0
with zipfile.ZipFile("out/covers.zip","w") as z, cf.ThreadPoolExecutor(6) as pool:
    for item in pool.map(icon,sorted(urls)):
        if item:
            z.writestr(*item)
            count+=1
print("Catalog thumbnails",count,"of",len(urls))
