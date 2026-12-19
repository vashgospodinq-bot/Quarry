"""Run with Python 3 and Mesa EGL from the project root to check the hand shaders."""
import ctypes as c
from pathlib import Path
import os,re,struct
os.environ["EGL_PLATFORM"]="surfaceless"
e=c.CDLL("libEGL.so.1");g=c.CDLL("libGL.so.1")
P=c.c_void_p;I=c.c_int;C=c.c_char_p;U=c.c_uint
def fn(lib,name,r,*args):
 f=getattr(lib,name);f.restype=r;f.argtypes=args;return f
d=fn(e,'eglGetDisplay',P,P)(None)
assert fn(e,'eglInitialize',I,P,P,P)(d,None,None)
assert fn(e,'eglBindAPI',I,I)(0x30a2)
ctx=fn(e,'eglCreateContext',P,P,P,P,P)(d,None,None,None)
assert ctx and fn(e,'eglMakeCurrent',I,P,P,P,P)(d,None,None,ctx)
print(fn(g,'glGetString',C,I)(0x1f02))
program=g.glCreateProgram()
def check(n,kind,query):
 result=I()
 getattr(g,'glGet'+kind+'iv')(n,query,c.byref(result))
 if not result.value:
  log=c.create_string_buffer(2048);getattr(g,'glGet'+kind+'InfoLog')(n,2048,None,log);raise ValueError(log.value)
for ext,k in [('vsh',0x8b31),('fsh',0x8b30)]:
 s=Path("src/main/resources/assets/quarry_client/shaders/core/weapon_glow."+ext).read_text()
 s=s.replace('#moj_import <minecraft:projection.glsl>','layout(std140) uniform Projection {mat4 ProjMat;};')
 sh=g.glCreateShader(k);g.glShaderSource(sh,1,c.byref(C(s.encode())),None);g.glCompileShader(sh)
 check(sh,'Shader',0x8b81);g.glAttachShader(program,sh)
g.glLinkProgram(program);check(program,'Program',0x8b82)
print('hand compiled and linked')
g.glUseProgram(program)
def uniforms(ix,name,values):
 buf=U();g.glGenBuffers(1,c.byref(buf));g.glBindBuffer(0x8a11,buf)
 g.glBufferData(0x8a11,len(values)*4,(c.c_float*len(values))(*values),0x88e4)
 g.glUniformBlockBinding(program,g.glGetUniformBlockIndex(program,name),ix);g.glBindBufferBase(0x8a11,ix,buf)
fb=U();g.glGenFramebuffers(1,c.byref(fb));g.glBindFramebuffer(0x8d40,fb)
tex=U();g.glGenTextures(1,c.byref(tex));g.glBindTexture(3553,tex)
w=h=256
g.glTexImage2D(3553,0,0x8058,w,h,0,6408,5121,None)
g.glFramebufferTexture2D(0x8d40,0x8ce0,3553,tex,0)
assert g.glCheckFramebufferStatus(0x8d40)==0x8cd5
g.glViewport(0,0,w,h)
# A test mask with empty margins. Verify movement, edge isolation and five different materials.
mask=U();g.glGenTextures(1,c.byref(mask));g.glBindTexture(3553,mask)
dep=(c.c_float*(w*h))(*[.73 if 24<x<232 and 24<y<232 else 1. for y in range(h) for x in range(w)])
g.glTexImage2D(3553,0,0x8CAC,w,h,0,0x1902,0x1406,dep)
for key in (0x2800,0x2801):g.glTexParameteri(3553,key,0x2600)
def render(mode,time):
 uniforms(1,b'GlowSettings',[1,1,1,0,1,0,1,0,mode,time,.9,0,.58,.35,1,1])
 g.glClear(0x4000);g.glDrawArrays(4,0,3)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out)
 assert g.glGetError()==0
 assert all(bool(a)==(24<i%w<232 and 24<i//w<232) for i,a in enumerate(out.raw[3::4]))
 return out.raw
frames=set()
for mode in range(4,9):
 a=render(mode,1.1);b=render(mode,1.7)
 assert a!=b and a not in frames
 frames.add(a)
 print(mode,'animated channels',sum(x!=y for x,y in zip(a,b)))
# Check depth reads at the same two positions used by the CPU picker.
reader=U();g.glGenFramebuffers(1,c.byref(reader))
g.glBindFramebuffer(0x8ca8,reader);g.glReadBuffer(0)
g.glFramebufferTexture2D(0x8ca8,0x8d00,3553,mask,0)
assert g.glCheckFramebufferStatus(0x8ca8)==0x8cd5
for x,expected in [(0,False),(128,True)]:
 depth=c.c_float()
 g.glReadPixels(x,128,1,1,0x1902,0x1406,c.byref(depth))
 assert g.glGetError()==0 and (depth.value<.999999)==expected
print('Depth hit and miss OK')
