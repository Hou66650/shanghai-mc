from pathlib import Path
import numpy as np, math,struct,zlib,nbtlib as nb,io,collections,json
R=Path(__file__).parent; A=np.load(R/'site.npy',mmap_mode='r'); names=json.loads((R/'blocks.json').read_text())
def at(x,y,z):return int(A[y+14,z+512,x+512])
def ok(x,y,z):return at(x,y-1,z)!=0 and at(x,y,z)==0 and at(x,y+1,z)==0
def test(s,e,area,name):
 x1,x2,z1,z2=area;q=collections.deque([s]);v={s:0};assert ok(*s) and ok(*e),(s,e)
 while q:
  x,y,z=q.popleft()
  for dx,dz in [(1,0),(-1,0),(0,1),(0,-1)]:
   a=x+dx;b=z+dz
   if a<x1 or a>x2 or b<z1 or b>z2:continue
   for dy in [0,1,-1]:
    h=y+dy
    if (a,h,b) in v:break
    if ok(a,h,b) and not(dy>0 and at(x,h+1,z)) and not(dy<0 and at(a,y+1,b)):
     v[a,h,b]=v[x,y,z]+1;q.append((a,h,b));break
 print(name,s,e,'distance',v.get(e),'tiles',len(v),'below',sum(1 for t in v if t[1]<0),'above',sum(1 for t in v if t[1]>8))
 assert e in v
test((-122,1,-57),(122,1,-57),(-142,142,-151,37),'A')
test((-4,1,316),(178,1,316),(-25,199,244,388),'B')
test((-171,1,-276),(171,1,-276),(-189,189,-304,-232),'C')
assert ok(0,1,142)
for x,z,step in [(-122,-57,1),(122,-57,-1),(-4,316,1),(178,316,-1),(-171,-276,1),(171,-276,-1)]:
 for i in range(1,28):
  k=at(x+i*step,2,z)
  if k:break
 assert names[k]=='target',(x,z,i,names[k])
 print('range',x,z,'target at',i)
# Sample arena hits for standing, sneak height, blocked segment and red/blue isolation
def ray(start,z,step,op,team,enemy_team,guard):
 for i in range(134):
  offset=.24+.5*i
  x=start+.5+step*offset
  if at(math.floor(x),2,z)!=0:return 'cover'
  if abs(x-(op+.5))<.47 and team!=enemy_team and not guard:return 'hit'
 return 'miss'
assert ray(-122,-57,1,-116,1,2,False)=='hit'
assert ray(-122,-57,1,-116,1,1,False)=='cover'
assert ray(-122,-57,1,-116,1,2,True)=='cover'
assert ray(-122,-57,1,-99,1,2,False)=='cover'
print('ray geometry and guard cases OK')
def check():
 n=0
 for f in (R/'stage'/'region').glob('r.*.mca'):
  rx,rz=[int(x) for x in f.stem.split('.')[1:]];raw=f.read_bytes()
  for j in range(1024):
   x=32*rx+j%32;z=32*rz+j//32;pos=int.from_bytes(raw[4*j:4*j+3],'big')*4096
   size=int.from_bytes(raw[pos:pos+4],'big')
   assert pos and raw[pos+4]==2
   d=nb.File.parse(io.BytesIO(zlib.decompress(raw[pos+5:pos+4+size])))
   assert (d['xPos'],d['zPos'],d['Status'],d['DataVersion'])==(x,z,'minecraft:full',3465)
   for sec in d['sections']:
    s=sec['block_states'];l=len(s['palette'])
    if l>1:assert len(s['data'])==math.ceil(4096/(64//max(4,(l-1).bit_length())))
   n+=1
 print('NBT, palettes, positions',n);assert n==4096
check()