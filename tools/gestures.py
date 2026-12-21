"""Bake local bobj clips to 60 Hz player pivots and unit quaternions. Requires numpy and scipy."""
import json,struct
import numpy as np
from scipy.spatial.transform import Rotation
bones=['anchor','low_body','body','head','left_arm','low_left_arm','right_arm','low_right_arm','right_leg','low_leg_right','left_leg','low_left_leg']
parents=[-1,0,1,2,2,4,2,6,1,8,1,10]
parts=[3,2,4,6,8,10]
bind=np.tile(np.eye(4),(12,1,1))
bind[:,:3,3]=np.array([[0,12,0],[0,12,0],[0,18,0],[0,24,0],[6,22,0],[6,18,0],[-6,22,0],[-6,18,0],[-2,12,0],[-2,6,0],[2,12,0],[2,6,0]])/16
bind[0,:3,:3]=[[-1,0,0],[0,0,1],[0,1,0]]
bind[[1,2],:3,:3]=np.diag([-1,1,-1])
bind[4:,:3,:3]=np.diag([-1,-1,1])
flip=np.diag([1,-1,-1,1.]);flip[1,3]=1.5
inverse=np.linalg.inv(bind)
origins=[[0,0,0],[0,0,0],[5,2,0],[-5,2,0],[-1.9,12,0],[1.9,12,0]]
def bez(a,b,c,d,t):
    return (1-t)**3*a+3*t*(1-t)**2*b+3*t*t*(1-t)*c+t**3*d
def curve(keys,x):
    line=np.array([k[:2] for k in keys])
    y=np.interp(x,*line.T)
    for a,b in zip(keys,keys[1:]):
        if a[2]=='LINEAR':continue
        sel=(x>=a[0])&(x<b[0])
        if a[2]=='CONSTANT':y[sel]=a[1];continue
        low,high=np.zeros(sel.sum()),np.ones(sel.sum())
        for _ in range(14):
            t=(low+high)/2
            mask=bez(a[0],a[5],b[3],b[0],t)<x[sel]
            low[mask]=t[mask];high[~mask]=t[~mask]
        y[sel]=bez(a[1],a[6],b[4],b[1],t)
    return y
def bake(d):
    tracks={}
    for row in d['bobj'].splitlines():
        f=row.split()
        if not f:continue
        if f[0]=='ao':bone=f[1]
        elif f[0]=='ag':track=tracks.setdefault((bone,{'location':0,'rotation':3,'scale':6}[f[1]]+int(f[2])),[])
        elif f[0]=='kf':
            x,y=map(float,f[1:3])
            track.append([x,y,f[3]]+(list(map(float,f[4:8])) if f[3]=='BEZIER' else [x,y,x,y]))
    frames=int(d['duration']*3)+1
    time=np.arange(frames)/3
    data=np.zeros((12,frames,9));data[:,:,6:]=1
    for (name,i),keys in tracks.items():
        if name in bones and keys:data[bones.index(name),:,i]=curve(keys,time)
    world=[];pose=[]
    for i,parent in enumerate(parents):
        v=data[i];a=np.tile(np.eye(4),(frames,1,1))
        a[:,:3,3]=v[:,:3]
        a[:,:3,:3]=Rotation.from_euler('xyz',v[:,3:6]).as_matrix()*v[:,None,6:]
        world.append((world[parent]@inverse[parent]@bind[i] if parent>=0 else bind[i])@a)
        pose.append(flip@world[-1]@inverse[i]@flip)
    out=[]
    for k,i in enumerate(parts):
        pos=(pose[i]@np.r_[np.array(origins[k])/16,1])[:,:3]*16
        rot=Rotation.from_matrix(pose[i][:,:3,:3].copy())
        if k>=2:
            lower=Rotation.from_matrix(pose[i+1][:,:3,:3].copy())
            rot=rot*Rotation.from_rotvec((rot.inv()*lower).as_rotvec()*.46)
        out.append(np.c_[pos,rot.as_quat()])
    values=np.stack(out,axis=1)
    assert np.isfinite(values).all() and np.max(np.abs(values))<512
    return struct.pack('>i?',frames,d['looping'])+values.astype('>f4').tobytes()
def add(z,out,base,dest,sounds):
    for i in [114,115,116,117,118,119,120,121,156,157,158,159,160,162]:
        data=bake(json.loads(z.read(base+f'emotes/{i}.json')))
        out.writestr(dest+f'gestures/{i}.bin',data)
        if i in (119,160,162):
            sound=z.read(base+f'sounds/emotes/{i}.ogg')
            assert sound.startswith(b'OggS')
            out.writestr(dest+f'sounds/emotes/{i}.ogg',sound)
            sounds[f'emote.{i}']={'sounds':[{'name':f'quarry_client:emotes/{i}','stream':True}]}
    out.writestr(dest+'sounds.json',json.dumps(sounds))
