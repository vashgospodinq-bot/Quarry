"""Run with Python 3 and Mesa EGL from the project root to check the world lighting and water."""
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
identity=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]
extra=[0]*4+identity+[0,0,1,0]
fb=U();g.glGenFramebuffers(1,c.byref(fb));g.glBindFramebuffer(0x8d40,fb)
tex=U();g.glGenTextures(1,c.byref(tex));g.glBindTexture(3553,tex)
w=h=256
g.glTexImage2D(3553,0,0x8058,w,h,0,6408,5121,None)
g.glFramebufferTexture2D(0x8d40,0x8ce0,3553,tex,0)
assert g.glCheckFramebufferStatus(0x8d40)==0x8cd5
g.glViewport(0,0,w,h)
def plane(slot,name,values):
 tex=U();g.glGenTextures(1,c.byref(tex))
 g.glActiveTexture(0x84c0+slot);g.glBindTexture(3553,tex)
 g.glTexParameteri(3553,10241,0x2600);g.glTexParameteri(3553,10240,0x2600)
 g.glTexImage2D(3553,0,0x8814,w,h,0,6408,5126,(c.c_float*len(values))(*values))
 g.glUniform1i(g.glGetUniformLocation(program,name),slot)
plane(0,b'HandDepth',[q for y in range(h) for x in range(w) for q in (1-.05/(5 if y>=105 else 19),0,0,1)])
plane(1,b'Scene',[q for y in range(h) for x in range(w) for q in ((.95,.34,.17,1) if y>=105 else (.07,.21,.44,1))])
def picture(flags,mask=0,wave=False):
 bits=struct.unpack('f',struct.pack('I',mask))[0]
 uniforms(1,b'GlowSettings',[0]*8+[-2-flags,4,0,0]+[0]*4+[0,-4,-4,1.45]+[0,0,0,1]+[12,1.2,12,1]+[bits]*24+[.7,0,0,0]+[0]*80+[.16 if wave and i%24==10 else 0 for i in range(576)])
 g.glClear(0x4000);g.glDrawArrays(4,0,3)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out)
 assert g.glGetError()==0
 return out.raw
base=picture(0)
assert picture(256)==base
all_water=picture(256,0xffffff)
half=picture(256,0xfff)
delta=[(i%w,i//w) for i in range(w*h) if half[4*i]!=base[4*i]]
print('Water reflection pixels',len(delta))
assert len(delta)>250 and all(x>=w//2 and y<105 for x,y in delta)
assert all_water!=half
torch=picture(64)
assert torch[:4*w*104]==base[:4*w*104] and torch!=base and torch!=picture(128)
print('Torch range, tint and shoreline exclusion passed')

assert picture(512)!=base

assert picture(256,0xffffff,True)!=all_water and picture(256,0,True)==base
