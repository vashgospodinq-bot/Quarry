"""Bundle the owner's local HappyVisual geometry and PNGs into a private Quarry build."""
from pathlib import Path
import json, re, sys, zipfile, struct

base='HappyVisual-project/src/main/resources/assets/happyvisual/'
dest='assets/quarry_client/'
def pack(source,jar,target):
    with zipfile.ZipFile(source) as z, zipfile.ZipFile(jar) as old, zipfile.ZipFile(target,'x',zipfile.ZIP_DEFLATED) as out:
        for f in old.namelist():
            if f==dest+"sounds.json":continue
            out.writestr(f,old.read(f))
        import gestures
        gestures.add(z,out,base,dest,json.loads(old.read(dest+"sounds.json")) if dest+"sounds.json" in old.namelist() else {})
        names={}
        for path in z.namelist():
            if re.fullmatch(base+r'icons/(configs|hud)/[a-zA-Z0-9_]+\.png',path):
                image=z.read(path)
                assert image.startswith(b'\x89PNG')
                out.writestr(dest+'textures/gui/'+path.split('/icons/')[-1].lower(),image)
        for f in sorted(z.namelist()):
            if re.fullmatch(base+'cosmetics/(hat|pet|body|wings)_[a-z0-9_]+.json',f):
                key=Path(f).stem
                names[key]='cosmetics/'+key
        for x in json.loads(z.read(base+'cosmetics/sword-collection.json')):
            names[x['id']]=x['texture']
        for key,stem in names.items():
            assert re.fullmatch('[a-z0-9_]+',key)
            data=json.loads(z.read(base+'cosmetics/'+key+'.json'))
            assert 0<len(data['bones'])<=512
            assert all(len(q) in (23,27) for b in data['bones'] for q in b['quads'])
            png=z.read(base+'textures/'+stem+'.png')
            assert png.startswith(b'\x89PNG\r\n\x1a\n') and max(struct.unpack('>II',png[16:24]))<=8192
            out.writestr(dest+'collection/'+key+'.json',json.dumps(data,separators=(',',':'),allow_nan=False))
            out.writestr(dest+'textures/collection/'+key+'.png',png)
            icon=z.read(base+'textures/cosmetics/icons/'+key+'.png')
            assert icon.startswith(b'\x89PNG')
            out.writestr(dest+'textures/collection/icons/'+key+'.png',icon)
        out.writestr(dest+'collection/list.txt','\n'.join(sorted(names)))
        out.writestr(dest+'collection/credits.txt','HappyVisual 2.1.1 / Mr.Cat778. All rights reserved. Private local import.')
        print(len(names),'models')
if __name__=='__main__':
    pack(*sys.argv[1:])
