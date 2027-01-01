"""Minimal writer for the generated Jiangchao 1.20.1 blocks (no imported game files)."""
import functools,struct,zlib
import numpy as np
def word(s):
 b=s.encode();return struct.pack('>H',len(b))+b
def tag(k,n):return bytes([k])+word(n)
def text(n,v):return tag(8,n)+word(v)
def num(n,v):return tag(3,n)+struct.pack('>i',v)
def compound(n,b=b''):return tag(10,n)+b+b'\0'
def seq(n,k,l):return tag(9,n)+struct.pack('>Bi',k,l)
def block(i):
 return text('Name','minecraft:'+names[i])+(compound('Properties',b''.join(text(k,v) for k,v in state(i).items())) if state(i) else b'')+b'\0'
head=tag(10,'')+num('DataVersion',3465)+num('yPos',-4)+text('Status','minecraft:full')+tag(4,'LastUpdate')+bytes(8)+tag(4,'InhabitedTime')+bytes(8)+tag(1,'isLightOn')+bytes(1)
biome=compound('biomes',seq('palette',8,1)+word('minecraft:plains'))
end=b''.join(seq(k,10,0) for k in ('block_entities','block_ticks','fluid_ticks'))+seq('PostProcessing',9,0)+compound('structures',compound('starts')+compound('References'))+bytes(1)
@functools.lru_cache(4096)
def palhdr(p):
 return seq('palette',10,len(p))+b''.join(states[k] for k in p)
def section(v):
 if v.min()==v.max():return palhdr(bytes([int(v[0])]))
 palette,index=np.unique(v,return_inverse=True)
 width=max(4,(len(palette)-1).bit_length()); per=64//width
 longs=np.zeros((4096+per-1)//per*per,dtype='uint64')
 longs[:4096]=index.ravel()
 a=(longs.reshape(-1,per)<<(np.arange(per,dtype='uint64')*width)).sum(axis=1,dtype='uint64').astype('>u8')
 return palhdr(palette.tobytes())+tag(12,'data')+struct.pack('>i',len(a))+a.tobytes()
def payload(x,z,c,n):
 parts=[head,num('xPos',x),num('zPos',z),seq('sections',10,n)]
 for i,v in enumerate(c.reshape(n,4096)):
  parts.append(tag(1,'Y')+struct.pack('b',i-4)+biome+compound('block_states',section(v))+bytes(1))
 parts.append(end)
 return zlib.compress(b''.join(parts),3)
