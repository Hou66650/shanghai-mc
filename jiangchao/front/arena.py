from pathlib import Path
import sys,struct,time,math,zipfile,json
import numpy as np
p=Path(__file__).resolve().parent
sys.path.insert(0,str(p.parent))
import region_writer as av
A=np.zeros((144,512,512),np.uint8)
names=['air']
def box(x,z,w,d,y,h,t):
 if t not in names:names.append(t)
 A[y+64:y+64+h,max(0,z-d+256):min(512,z+d+257),max(0,x-w+256):min(512,x+w+257)]=names.index(t)
def q(x,z,y,t):box(x,z,0,0,y,1,t)
iron='iron_block';glow='sea_lantern';black='black_concrete';gray='gray_concrete';white='white_concrete';gold='yellow_concrete';line='light_gray_concrete';glass='cyan_stained_glass';base='polished_deepslate';water='water'
box(0,0,255,255,-4,12,'stone');box(0,0,255,255,8,2,water)
box(0,0,244,61,7,6,base);box(0,-54,113,85,7,6,base);box(0,55,113,75,7,6,base)
box(0,0,244,60,12,1,line);box(0,-54,112,84,12,1,line);box(0,55,112,74,12,1,line)
for i in range(-244,245,8):
 for z in range(-60,61,8):q(i,z,12,'smooth_stone')
for r in [-1,0,1]:
 for x in range(-120,121):
  z=round((108-max(0,abs(x)-87)*66/25)*r) if abs(x)<112 else r*42
  wide=14 if abs(x)<82 or r==0 else 21
  box(x,z,0,wide,12,1,gray)
 for x in range(-85,86):
  for a in [-1,1]:
   q(x,108*r+13*a,12,glow if x%8==0 else white)
   if (x%9)<5:q(x,108*r+7*a,12,line)
  if x%8<5:q(x,108*r,12,white if r<0 else gold)
for i in [-1,1]:
 for j in [-1,1]:
  for d in range(6):
   box(i*(43+d),j*(5-d),0,0,12,1,white)
def lamp(x,z):
 box(x,z,0,0,13,7,'polished_basalt');box(x,z,0,1,20,1,glow);box(x,z,0,1,21,1,black)
def shed(x,z,w,d,h,c,gate):
 box(x,z,w,d,13,h,base);box(x,z,w-1,d-1,13,h-1,'air')
 box(x,z,w,d,16,2,glass);box(x,z,w-1,d-1,16,2,'air')
 for k in range(-w+1,w,5):
  for sign in [-1,1]:box(x+k,z+d*sign,0,0,13,h,iron)
 for sign in [-1,1]:
  box(x+w*sign,z,0,d,13,h,gray)
  box(x+w*sign,z,0,3,13,5,'air')
  box(x+w*sign,z,0,3,18,1,glow)
 for y in range(3):box(x,z,w+1-y,d+1-y,13+h+y,1,[c,gray,base][y])
 for k in range(-w+3,w,6):
  box(x+k,z,0,d-1,12,1,glow)
  box(x+k,z,0,d-1,12+h,1,iron)
  if abs(k)>2:box(x+k,z+3,1,1,13,2,'stripped_spruce_wood')
 if gate:box(x,z+gate*d,5,0,13,6,'air');box(x,z+gate*d,5,0,19,1,glow)
def stack(x,z,t,y=13):
 box(x,z,5,2,y,4,t)
 for k in range(-5,6,2):
  for r in [-2,2]:box(x+k,z+r,0,0,y,4,base if abs(k)==5 else gray)
 box(x,z,5,2,y+4,1,t)
for s,c,lite in [(-1,'red_concrete','red_stained_glass'),(1,'blue_concrete','light_blue_stained_glass')]:
 def B(x,z,w,d,y,h,t):box(x*s,z,w,d,y,h,t)
 # curtain wall, illuminated armored gates
 B(178,0,60,60,13,6,base);B(178,0,59,59,13,6,'air')
 B(178,0,60,60,18,1,c);B(178,0,59,59,18,1,'air')
 for i in range(-60,61,10):
  for r in [-1,1]:
   B(178+i,60*r,1,0,13,7,gray);B(178+i,60*r,0,0,19,1,glow)
   B(178+r*60,i,0,1,13,7,gray)
 for z in [-42,0,42]:
  B(118,z,1,10,13,9,'air');B(118,z,2,11,19,2,base)
  B(118,z,2,9,19,1,glow);B(118,z,2,7,21,1,c)
  for r in [-1,1]:
   B(118,z+r*11,2,1,13,7,gray);B(118,z+r*11,2,0,13,6,gold)
  for x in range(105,139,4):B(x,z,0,0,12,1,glow)
 for r in [-1,1]:
  B(120,24*r,3,3,13,8,gray);B(120,24*r,3,3,19,1,c)
  B(120,24*r,2,2,21,2,black);B(116,24*r,3,0,22,1,iron);B(112,24*r,0,0,22,1,glow)
  shed(s*151,32*r,10,8,8,c,-r)
  for n in [-1,0,1]:
   B(150+n*4,22*r,1,1,13,2,iron if r<0 else black);B(150+n*4,22*r,1,1,15,1,c)
  for i in range(4):B(144+i*4,12*r,1,0,12,1,c)
  lamp(s*165,r*25)
 B(121,0,1,1,20,2,iron);B(123,0,2,2,21,2,gray);B(121,0,3,0,23,1,c);B(117,0,0,0,23,1,glow)
 # armored command core, lit fins and antenna
 B(178,0,12,12,13,10,base)
 for y in [14,18,22]:
  B(178,0,12,12,y,1,c);B(178,0,11,11,y,1,base)
 for r in [-1,1]:
  B(178,12*r,10,0,16,2,lite)
  B(166,9*r,0,1,13,10,iron)
  B(166,7*r,0,0,13,10,glow)
 B(166,0,0,4,15,6,glow);B(166,0,0,3,16,4,lite)
 B(178,0,8,8,23,9,gray)
 for y in [24,27,30]:
  B(178,0,8,8,y,1,glass);B(178,0,7,7,y,1,glow)
 for r in [-1,1]:
  for t in [-1,1]:B(178+8*r,8*t,1,1,23,12,c);B(178+8*r,8*t,0,0,35,1,glow)
 for y in range(32,39):B(178,0,38-y,38-y,y,1,c if y%2 else glow)
 B(178,0,0,0,39,7,iron);B(178,0,0,0,46,1,'shroomlight')
 # console & armory; helipad
 B(162,-16,2,1,13,1,black);B(162,-16,0,0,13,1,'lodestone')
 for dx in [-1,1]:B(162+dx,-16,0,0,13,1,glow)
 shed(s*211,-29,13,10,10,c,1)
 B(210,36,15,15,12,1,gray)
 for angle in range(360):
  q(s*(210+round(12*math.cos(math.radians(angle)))),36+round(12*math.sin(math.radians(angle))),12,glow if angle%10==0 else white)
 B(210,36,6,1,12,1,gold)
 for dx in [-6,6]:B(210+dx,36,1,6,12,1,gold)
 for z in [-48,0,48]:lamp(s*229,z)
 for x in [156,201]:
  B(x,85,3,24,9,4,base);B(x,85,3,24,12,1,line)
  for z in range(64,109,8):B(x,z,0,0,12,1,glow)
 B(178,60,6,0,13,6,'air')
 # hangars, cargo terminal and cranes
 shed(s*43,-68,18,14,12,c,-1)
 for x in [23,35,47,59]:
  for z in [58,67,76,85]:
   stack(s*x,z,[c,gold,'cyan_concrete',gray][(x//12+z//9)%4])
   if (x+z)%3==0:stack(s*x,z,c,18)
 for x in [30,67]:
  for dx in [-4,4]:B(x+dx,125,1,2,13,18,gold)
  B(x,125,6,2,30,2,black);B(x,135,1,17,32,2,gold)
  B(x,119,2,3,34,4,glass);B(x,119,2,3,38,1,gray)
  for z in [129,148]:B(x,z,0,0,23,9,black);B(x,z,1,1,22,1,gold)
 for z in [-1,1]:
  for x in [18,48,72]:B(x,19*z,5,2,13,2,base);B(x,19*z,4,2,15,1,c);lamp(s*x,24*z)
  for x in [21,62]:lamp(s*x,z*92)
for z in [-56,43]:
 box(0,z,6,6,13,20,base)
 for y in range(24,33,3):box(0,z,7,7,y,1,glow)
 box(0,z,7,7,33,3,glass);box(0,z,8,8,36,1,gray);box(0,z,0,0,37,8,iron);q(0,z,45,glow)
for z in [-18,18]:
 for i in range(-3,4):box(i*2,z,0,1,13,3,black if i%2 else gold)
# Continuous clearance checks at chassis width on every ground lane
for side in [-1,1]:
 for r in [-1,0,1]:
  for t in [0,1]:
   for slot in range(30 if t==0 else 8):
    o=(slot%5-2)*1.65+2.6;e=(slot%10-4.5)*2.12 if t==0 else (slot%4-1.5)*4
    path=[(-149,12 if t else -12),(-137,8 if t else -8),(-131,42*r+o),(-112,42*r+o),(-87,108*r+o),(87,108*r+o),(112,42*r+o),(126,42*r+o),(138,e),(144+(slot//4)*4 if t else 156+2*(slot//10),e)]
    for (x,z),(xx,zz) in zip(path,path[1:]):
     a=np.linspace(0,1,int(math.hypot(xx-x,zz-z)*3)+2)
     X=256+np.rint((x+a*(xx-x))*side).astype(int);Z=256+np.rint(z+a*(zz-z)).astype(int)
     for dx,dz in [(0,0),(1,1),(-1,-1),(1,-1),(-1,1)]:
      bad=np.where((A[77:80,Z+dz,X+dx].max(axis=0)>0)|(A[76,Z+dz,X+dx]==names.index(water)))[0]
      if len(bad):raise ValueError(('blocked',X[bad[0]]-256,Z[bad[0]]-256,r,side,slot))
print('228 paths clear, writing region',flush=True)
av.names=names;av.state=lambda i:{};av.states=[av.block(i) for i in range(len(names))];av.palhdr.cache_clear()
raw=bytearray(8192)
for j in range(1024):
 x=j%32;z=j//32;slab=A[:,z*16:z*16+16,x*16:x*16+16]
 n=np.where(slab.max(axis=(1,2))>0)[0][-1]//16+1
 data=av.payload(864+x,-192+z,slab[:n*16].copy(),n)
 count=(len(data)+4100)//4096
 struct.pack_into('>I',raw,j*4,(len(raw)//4096)*256+count);struct.pack_into('>I',raw,j*4+4096,int(time.time()))
 raw+=struct.pack('>IB',len(data)+1,2)+data+bytes(count*4096-len(data)-5)
(p/'r.27.-6.mca').write_bytes(raw)
print(len(raw))
