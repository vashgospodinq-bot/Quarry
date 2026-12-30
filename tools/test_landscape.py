"""Run with Python 3 and Mesa EGL from the project root to check the landscape shaders."""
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
 s=Path("src/main/resources/assets/quarry_client/shaders/core/rain."+ext).read_text()
 s=s.replace('#moj_import <minecraft:projection.glsl>','layout(std140) uniform Projection {mat4 ProjMat;};')
 sh=g.glCreateShader(k);g.glShaderSource(sh,1,c.byref(C(s.encode())),None);g.glCompileShader(sh)
 check(sh,'Shader',0x8b81);g.glAttachShader(program,sh)
g.glLinkProgram(program);check(program,'Program',0x8b82)
print('rain compiled and linked')
g.glUseProgram(program)
studio=[1023,0,0,0]
def uniforms(ix,name,values):
 if name==b'Storm':values=values+list(studio)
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
def render(time,ripples=1,wet=1,exposed=1):
 uniforms(1,b'Storm',[2,0,0,0,0,0,.2,0,0,2,0,0,0,0,0,1,time,1,wet,ripples,1,2,12,1]+[0]*16+extra+[-.5,-1,-.5,exposed]+[0]*(899*4))
 g.glClear(0x4000);g.glDrawArrays(4,0,6)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out);assert g.glGetError()==0
 return out.raw[3::4]
a=render(.5);b=render(.5,0);d=render(.65)
assert not any(render(0,wet=0)) and not any(render(0,exposed=0))
print('alpha range',min(a),max(a),'wave pixels',sum(x!=y for x,y in zip(a,b)),'animated pixels',sum(x!=y for x,y in zip(a,d)))
assert a!=b and a!=d and min(a)>0 and max(a)>120
def effect(index,material,layer,tm=1.7):
 args=[0.]*16
 if index>=0:args[index]=1
 mat=[2,0,0,0,0,0,.2,0,0,2,0,0,0,0,0,1]
 if layer==5:mat=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]
 if layer in (3,4):mat=[2,0,0,0,0,2,0,0,0,0,.2,0,0,0,0,1]
 uniforms(1,b'Storm',mat+[tm,0,0,0,seed,seed*3,48,1]+args+extra+[-.5,0 if layer in (3,4) else -.18,-.5,material]+[0]*(899*4))
 g.glClear(0x4000);g.glDrawArrays(4,27000 if layer==5 else layer*6,3 if layer==5 else 6)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out);assert g.glGetError()==0
 return out.raw
for i in range(15):
 m=[2]*4+[0]*4+[3]*3+[4]*3+[1]
 layer=[0]*4+[5]*4+[3,0,4,3,0,4,0]
 for seed in range(1,100):
  u=effect(i,m[i],layer[i]);v=effect(i,m[i],layer[i],2.3)
  if max(u[3::4])>3 and u!=v:break
 print(i,seed,max(u[3::4]),sum(x!=y for x,y in zip(u,v)))
 assert max(u[3::4])>3 and u!=v
def rain_at(distance):
 matrix=[1,0,0,0,0,.1,0,0,0,0,.01,0,0,0,0,1]
 uniforms(1,b'Storm',matrix+[.5,1,0,0,0,0,48,1]+[0]*16+extra+[-.5,-6,-distance,1]+[0]*(899*4))
 g.glClear(0x4000);g.glDrawArrays(4,6,12)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out)
 assert g.glGetError()==0
 return max(out.raw[3::4])
print('Rain at 40/52 blocks:',rain_at(40),rain_at(52))
assert rain_at(40)>0 and rain_at(52)==0

# Two real quarter-block snow patches sharing a ridge.
def powder(time, sun, world=12, compressed=False):
 mat=[4,0,0,0,0,0,.2,0,0,8,0,0,0,0,0,1]
 tiles=[]
 for i in range(2):
  depth=.015 if compressed else .11
  tiles.extend([-.25+.25*i,0,-.125,0]+[depth]*4+[1]*4)
 uniforms(1,b'Storm',mat+[time,0,0,0,world,8,32,sun]+[0]*15+[-1]+extra+tiles+[0]*(900*4-len(tiles)))
 g.glClear(0x4000);g.glDrawArrays(4,0,12)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out)
 assert g.glGetError()==0 and min(out.raw[3::4])==255
 return out.raw[::4]
day=powder(.5,1)
assert day==powder(.5,1) and day!=powder(1.75,1)
assert sum(day)>sum(powder(.5,.32)) and sum(day)>sum(powder(.5,1,compressed=True))
assert day!=powder(.5,1,13) and max(day)-min(day)>25
print('Snow patches and lighting passed')

def orbit(tm,day,stars,hole):
 uniforms(1,b'Storm',identity+[tm,0,0,0,0,0,48,day]+[0]*16+extra+[stars,hole,0,947]+[0]*(899*4))
 g.glClear(0x4000);g.glDrawArrays(4,27000,3)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out)
 assert g.glGetError()==0
 return out.raw
night=orbit(1,0,1,0)
assert night!=orbit(5,0,1,0) and max(night[3::4])>100
assert orbit(1,1,1,0)==orbit(1,1,0,0)
assert orbit(1,0,0,1)!=night and max(orbit(1,0,0,1)[3::4])>155
print("Deep Space and Gravity Well passed")

# Independently exercise every Solstice flag. Compare visible premultiplied
# pixels, so changes to color in invisible regions don't count.
import math
def atmosphere(angle,yaw):
 view=identity.copy()
 view[0]=view[10]=math.cos(yaw)
 view[2]=math.sin(yaw);view[8]=-view[2]
 uniforms(1,b'Storm',view+[3,0,0,0,0,0,48,.55]+[0]*16+extra+[0,0,0,947,angle,0,0,190]+[0]*(898*4))
 g.glClear(0x4000);g.glDrawArrays(4,27000,3)
 out=c.create_string_buffer(w*h*4);g.glReadPixels(0,0,w,h,6408,5121,out)
 assert g.glGetError()==0
 return out.raw
def visible(raw):
 return bytes(a*b//255 for a,b in zip(raw[0::4],raw[3::4]))+raw[3::4]
for group,count in enumerate([12,10,9,7]):
 for bit in range(count):
  for seed in range(1,25):
   def frame(mask):
    studio[group]=mask
    if group==0:return powder(1.25,.64,seed)
    if group==1:return visible(atmosphere([.16,-.22,.04,-.5][(seed-1)//5%4],[1.57,-1.57,0.,.76,-.76][(seed-1)%5]))
    return visible(effect(-1,2 if group==2 else 5,0,seed*1.71))
   before=frame(0);after=frame(1<<bit)
   studio[group]=0
   if before!=after:break
  print('Solstice',group,bit,seed,sum(x!=y for x,y in zip(before,after)))
  assert before!=after,(group,bit)
