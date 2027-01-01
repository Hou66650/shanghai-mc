import os,sys,math,random,time,struct,zlib,json,collections
from pathlib import Path
import numpy as np
import region_writer as av
R=Path(__file__).parent; W=R/'stage'; (W/'region').mkdir(parents=True,exist_ok=True)
random.seed(6502);rng=random.Random(651)
cx,cz=12800,-2560
# XYZ coordinates are local to the base. Zero is topmost paving block, at world Y=12.
A=np.zeros((116,1024,1024),np.uint8)
names=[]; props=[]
def bid(b):
 if isinstance(b,int):return b
 if b not in names:
  names.append(b)
  q={}
  if b.endswith('_leaves'):q={'persistent':'true','distance':'7','waterlogged':'false'}
  if b=='water':q={'level':'0'}
  if b.startswith('ladder_'):q={'facing':b[7:],'waterlogged':'false'}
  props.append(q)
 return names.index(b)
air='air'; bed='bedrock';rock='stone';land='grass_block';sea='water';tarmac='gray_concrete';cold='light_gray_concrete'
salt='smooth_quartz'; dark='black_concrete';bg='deepslate_tiles'; trim='polished_deepslate';wall='polished_andesite';sand='smooth_sandstone';sand2='cut_sandstone'; armor='green_terracotta';blue='blue_concrete';red='red_concrete';sky='light_blue_concrete';marine='cyan_terracotta';aqua='cyan_concrete'; teal='dark_prismarine';gold='yellow_concrete';edge='orange_concrete';rust='waxed_cut_copper';steel='iron_block'; glow='sea_lantern'; light='ochre_froglight';glass='light_blue_stained_glass';shade='gray_stained_glass';oak='spruce_planks';wood='stripped_spruce_log';rail='iron_bars';mesh='black_stained_glass';floor='smooth_stone';peb='gravel';white='white_concrete';road='gray_concrete_powder'
for name in [air,bed,rock,land,sea,tarmac,cold,salt,dark,bg,trim,wall,sand,armor,blue,red,sky,marine,aqua,teal,gold,edge,rust,steel,glow,glass,shade,oak,wood,rail,mesh,floor,peb,white,light]:bid(name)
def box(x,y,z,X,Y,Z,b):
 x,X=sorted((round(x),round(X)));z,Z=sorted((round(z),round(Z)));y,Y=sorted((round(y),round(Y)))
 assert -512<=x<=X<=511 and -512<=z<=Z<=511 and -14<=y<=Y<=101,(x,y,z,X,Y,Z)
 A[y+14:Y+15,z+512:Z+513,x+512:X+513]=bid(b)
def f(x,z,w,d,b,y=0):box(x-w,y,z-d,x+w,y,z+d,b)
def dot(x,y,z,b):box(x,y,z,x,y,z,b)
def bar(x,z,X,Z,y,b,r=0):
 n=max(abs(round(X-x)),abs(round(Z-z)),1)
 for j in range(n+1):
  v=j/n;f(round(x+v*(X-x)),round(z+v*(Z-z)),r,r,b,y)
def rim(x,z,w,d,y,b,h=1):
 for t in [-1,1]:
  box(x-w,y,z+t*d,x+w,y+h-1,z+t*d,b)
  box(x+t*w,y,z-d,x+t*w,y+h-1,z+d,b)
def circle(x,z,r,y,b,band=False):
 for i in range(-r,r+1):
  p=round(math.sqrt(max(0,r*r-i*i)))
  if band:
   for t in [-1,1]:dot(x+i,y,z+t*p,b);dot(x+t*p,y,z+i,b)
  else:box(x-p,y,z+i,x+p,y,z+i,b)
font={
 'A':'010/101/111/101/101','B':'110/101/110/101/110','C':'111/100/100/100/111','H':'101/101/111/101/101','J':'111/001/001/101/010','T':'111/010/010/010/010','P':'110/101/110/100/100','S':'111/100/111/001/111','E':'111/100/110/100/111','R':'110/101/110/101/101','D':'110/101/101/101/110','O':'111/101/101/101/111','K':'101/110/100/110/101','0':'111/101/101/101/111','1':'010/110/010/010/111','2':'111/001/111/100/111','3':'111/001/111/001/111','4':'101/101/111/001/001','5':'111/100/111/001/111','6':'111/100/111/101/111','7':'111/001/010/010/010','8':'111/101/111/101/111','9':'111/101/111/001/111','-':'000/000/111/000/000',' ':'000/000/000/000/000'}
def label(x,y,z,txt,b=salt,n=1,upright=False):
 x-=((len(txt)*4-1)*n)//2
 for c in txt:
  for i,l in enumerate(font[c].split('/')):
   for j,v in enumerate(l):
    if v!='1':continue
    h=x+j*n
    if upright:box(h,y+(4-i)*n,z,h+n-1,y+(5-i)*n-1,z,b)
    else:box(h,y,z+(i-2)*n,h+n-1,y,z+(i-1)*n-1,b)
  x+=4*n
def lamp(x,z,h=7):
 box(x,1,z,x,h,z,trim);f(x,z,1,1,glow,h);f(x,z,1,1,bg,h+1)
def tree(x,z):
 h=rng.randrange(5,10)
 if A[14,z+512,x+512]!=bid(land):return
 box(x,1,z,x,h,z,'spruce_log')
 for i,r in enumerate([2,3,3,2,1]):circle(x,z,r,h-2+i,'spruce_leaves' if i<3 else 'oak_leaves')
def straight(x,z,n,axis=0,w=7):
 def lane(a,b,i,j,mat):
  if axis:box(x+i,0,z+a,x+j,0,z+b,mat)
  else:box(x+a,0,z+i,x+b,0,z+j,mat)
 lane(-n,n,-w-2,w+2,wall);lane(-n,n,-w,w,tarmac)
 for k in (-w,w):lane(-n,n,k,k,white)
 for k in range(-n+6,n-3,11):lane(k,k+4,0,0,gold)
 for k in range(-n+16,n-16,36):
  if axis:lamp(x+w+1,z+k)
  else:lamp(x+k,z-w-1)
def container(x,z,colour,y=1,w=6,d=2):
 box(x-w,y,z-d,x+w,y+4,z+d,colour)
 for u in (-w,w):
  box(x+u,y,z-d,x+u,y+4,z+d,trim)
  box(x+u,y+1,z-d+1,x+u,y+3,z+d-1,colour)
  box(x+u,y+1,z,x+u,y+3,z,cold)
 for u in range(-w+1,w,3):
  for v in [-d,d]:box(x+u,y+1,z+v,x+u,y+3,z+v,marine if colour==aqua else bg if colour==trim else wall)
 for v in [-d,d]:box(x-w+2,y+3,z+v,x-w+3,y+3,z+v,white)
def crate(x,z,w=2,y=1):
 box(x-w,y,z-w,x+w,y+w*2-1,z+w,oak)
 for v in [-w,w]:
  box(x+v,y,z-w,x+v,y+w*2-1,z-w,wood);box(x+v,y,z+w,x+v,y+w*2-1,z+w,wood)
 rim(x,z,w,w,y,trim);rim(x,z,w,w,y+w*2-1,wall)
def tower(x,z,h=15,c=gold):
 f(x,z,5,5,bg)
 for i in [-3,3]:
  for k in [-3,3]:box(x+i,1,z+k,x+i,h,z+k,wall)
 for i in range(4,h-1,4):rim(x,z,3,3,i,trim)
 box(x-1,1,z,x+1,h-1,z,trim);box(x,1,z+1,x,h,z+1,'ladder_south')
 f(x,z,5,5,bg,h);dot(x,h,z+1,'ladder_south')
 rim(x,z,5,5,h+1,wall);rim(x,z,5,5,h+2,rail)
 for i in [-4,4]:
  for j in [-4,4]:box(x+i,h+1,z+j,x+i,h+5,z+j,steel)
 f(x,z,5,5,c,h+6);f(x,z,6,6,trim,h+5);dot(x,h+5,z,glow)
 box(x+3,h+6,z,x+3,h+11,z,trim);dot(x+3,h+12,z,'redstone_block')
def helipad(x,z,y=0):
 circle(x,z,20,y,bg);circle(x,z,18,y,gold,True);label(x,y,z,'H',white,4)
 for dx,dz in [(16,0),(-16,0),(0,16),(0,-16)]:f(x+dx,z+dz,1,1,glow,y)
def heli(x,z,y=1):
 for i in [-3,3]:
  box(x+i,y,z-5,x+i,y,z+6,dark)
  for v in [-3,4]:box(x+i,y,z+v,x+i,y+2,z+v,wall)
 for h,r,l in [(2,2,6),(3,3,7),(4,3,7),(5,3,6),(6,2,4),(7,1,3)]:
  box(x-r,y+h,z-l,x+r,y+h,z+l,armor)
 box(x-2,y+4,z-7,x+2,y+5,z-5,glass)
 for i in (-3,3):
  box(x+i,y+4,z-3,x+i,y+5,z+3,shade);dot(x+i,y+4,z,white)
 box(x-1,y+4,z+5,x+1,y+5,z+17,armor);box(x,y+4,z+17,x,y+9,z+19,armor)
 box(x-4,y+6,z+16,x+4,y+6,z+17,armor)
 box(x,y+7,z,x,y+9,z,trim)
 bar(x-12,z-5,x+12,z+5,y+9,dark);bar(x+5,z-12,x-5,z+12,y+9,dark)
 for i in [-1,1]:dot(x+i*12,y+9,z+i*5,gold);dot(x-i*5,y+9,z+i*12,gold)
 box(x+1,y+5,z+18,x+1,y+9,z+18,dark);box(x+1,y+7,z+16,x+1,y+7,z+20,dark)
def jet(x,z,y=1):
 for t in range(-20,18):
  r=1 if t<-13 else 2 if t<-7 else 3
  box(x-r,y+2,z+t,x+r,y+4,z+t,wall)
  if -6<=t<=11:
   w=min(17,4+round((t+6)*.88));box(x-w,y+3,z+t,x+w,y+3,z+t,cold)
   if t in (9,10):box(x-w,y+3,z+t,x+w,y+3,z+t,trim)
  if t>12:box(x-8,y+3,z+t,x+8,y+3,z+t,wall)
 for i in [-1,1]:
  box(x+i*2,y+1,z-4,x+i*3,y+2,z+14,trim)
  box(x+i*3,y,z+7,x+i*3,y+1,z+8,dark)
  for k in range(7):box(x+i*3,y+4+k,z+8+k,x+i*3,y+4+k,z+16,wall if k!=5 else red)
  f(x+i*11,z+7,1,1,blue,y+3)
 box(x,y,z-10,x,y+2,z-9,dark);box(x-1,y+5,z-12,x+1,y+5,z-4,glass)
 box(x-1,y+6,z-9,x+1,y+6,z-6,shade);dot(x,y+3,z-21,glow)
def rover(x,z):
 box(x-2,2,z-5,x+2,4,z+5,armor);box(x-2,5,z-3,x+2,5,z+3,armor)
 box(x-2,4,z-4,x+2,4,z-4,glass)
 for i in [-1,1]:
  for v in (-3,2,4):box(x+i*3,1,z+v,x+i*3,2,z+v+1,dark)
  dot(x+i*2,3,z-5,glow);box(x+i*2,4,z-3,x+i*2,4,z,shade)
 f(x,z+2,1,1,trim,6);dot(x,7,z+2,glow)

def hall(x,z,w,d,h,c,code,base=0,vault=False):
 y=base
 f(x,z,w+1,d+1,floor,y);rim(x,z,w,d,y+1,wall,h-1)
 for j in range(0,h-4,6):
  rim(x,z,w,d,y+j+3,glass,2);rim(x,z,w,d,y+j+5,trim)
 for dx in [-w,w]:
  for dz in range(-d,d+1,6):box(x+dx,y+1,z+dz,x+dx,y+h,z+dz,steel)
 for dz in [-d,d]:
  for dx in range(-w,w+1,6):box(x+dx,y+1,z+dz,x+dx,y+h,z+dz,cold)
  box(x-5,y+1,z+dz,x+5,y+min(7,h-2),z+dz,air)
  box(x-7,y+min(8,h-1),z+dz,x+7,y+min(8,h-1),z+dz,c)
  for i in [-6,6]:box(x+i,y+1,z+dz,x+i,y+min(7,h-2),z+dz,c)
 for dx in [-w,w]:box(x+dx,y+1,z-3,x+dx,y+5,z+3,air)
 if vault:
  for dx in range(-w,w+1):
   H=h+round(7*(1-(dx/w)**2))
   box(x+dx,y+H,z-d-1,x+dx,y+H,z+d+1,trim if dx%6 else wall)
   for dz in [-d,d]:box(x+dx,y+h,z+dz,x+dx,y+H-1,z+dz,c)
   if dx%8==0:box(x+dx,y+H-1,z-d+1,x+dx,y+H-1,z+d-1,glow)
  label(x,y+h,z+d+1,code,white,1,True)
 else:
  f(x,z,w+1,d+1,bg,y+h);rim(x,z,w,d,y+h+1,c)
  for dx in range(-w+4,w,6):
   box(x+dx,y+h,z-d+2,x+dx,y+h,z+d-2,glow)
  if w>10:label(x,y+h+1,z,code,salt,2)
  for i in (-1,1):
   box(x+i*(w-1),y+1,z-d+1,x+i*(w-1),y+h+1,z-d+1,'ladder_south')
   dot(x+i*(w-1),y+h,z-d+1,'ladder_south')
 for s in (-1,1):
  for t in (-1,1):
   for k in range(2):
    box(x+s*(w-5),y+1,z+t*(d-4-k*4),x+s*(w-9),y+2,z+t*(d-4-k*4),trim)
    box(x+s*(w-5),y+3,z+t*(d-4-k*4),x+s*(w-9),y+3,z+t*(d-4-k*4),oak)
   box(x+s*(w-4),y+1,z+t*(d-2),x+s*(w-4),y+4,z+t*(d-2),glow)
def tank(x,z,r,h):
 for j in range(h+1):
  circle(x,z,r,j,wall if j in (0,1,h) else edge if j in (h-3,h-4) else white,j not in (0,h))
 for j in range(1,h+2):dot(x,j,z+r+1,'ladder_south')
 circle(x,z,r-1,h+1,rail,True);dot(x,h+2,z,light)
def radar(x,z,r):
 for y in range(1,16):circle(x,z,r-4,y,bg if y<5 else glass if y in (9,10,11) else wall,True)
 for y in (5,14,15):circle(x,z,r,y,trim)
 for h in range(0,2*r+1):
  d=round(math.sqrt(max(0,r*r-(h-r)**2)))
  circle(x,z,d,16+h,glow if h%7==1 else salt,True)
 for h in [-1,1]:
  box(x+h*(r+4),1,z-1,x+h*(r+4),28,z+1,trim);dot(x+h*(r+4),29,z,glow)
def crane(x,z):
 for i in [-11,11]:
  for j in [-8,8]:box(x+i-1,1,z+j-1,x+i+1,28,z+j+1,edge)
  box(x+i-1,28,z-48,x+i+1,30,z+16,edge)
  for v in range(-46,15,6):dot(x+i,27,z+v,glow)
  for v in range(15):
   dot(x+i,31+v,z-34+2*v,steel);dot(x+i,31+v,z+11-v,steel)
  box(x+i-1,30,z-4,x+i+1,46,z-3,edge)
 for k in range(-48,17,8):box(x-11,29,z+k,x+11,29,z+k,gold)
 box(x-8,25,z-12,x+8,28,z-7,wall);box(x-3,22,z-12,x+3,24,z-7,glass)
 for i in [-5,5]:box(x+i,13,z-10,x+i,24,z-10,dark)
 container(x,z-10,red,8)
def ship(x,z):
 for k in range(-87,88):
  r=min(21,4+(k+87)//2,14+87-k)
  box(x-r,-8,z+k,x+r,0,z+k,trim)
  box(x-r,1,z+k,x+r,4,z+k,marine)
  box(x-r,5,z+k,x+r,5,z+k,wall)
  if r>=21:
   for i in [-19,19]:dot(x+i,5,z+k,gold)
 for i in (-15,15):
  for k in (-56,-34,-12,10,32,54):dot(x+i,5,z+k,glow)
 hall(x,z,12,20,11,tarmac,'S1',5)
 box(x-8,17,z-12,x+8,24,z+4,trim);box(x-11,20,z-13,x+11,22,z+5,glass)
 box(x-12,23,z-14,x+12,23,z+6,wall)
 box(x,24,z,x,48,z,trim)
 for h in (31,41):box(x-7,h,z,x+7,h,z,steel)
 dot(x,49,z,glow);helipad(x,z+55,5);heli(x,z+55,6)
 for k in (-63,-44):f(x,z+k,7,5,bg,6);f(x,z+k,5,3,steel,7)
 for i in [-1,1]:box(x+18,3,z+i*31,x+47,3,z+i*31,steel)
def fence(x,z,w,d,c):
 for t in [-1,1]:
  for y,b,h in [(1,wall,2),(3,rail,3),(6,trim,1)]:
   box(x-w,y,z+t*d,x+w,y+h-1,z+t*d,b);box(x+t*w,y,z-d,x+t*w,y+h-1,z+d,b)
  for dx in range(-w,w+1,12):
   box(x+dx,1,z+t*d,x+dx,6,z+t*d,c);dot(x+dx,7,z+t*d,glow)
  for dz in range(-d,d+1,12):
   box(x+t*w,1,z+dz,x+t*w,6,z+dz,c);dot(x+t*w,7,z+dz,glow)
  for dz in [-d,d]:
   box(x-5,1,z+dz,x+5,6,z+dz,air);box(x-6,6,z+dz,x+6,7,z+dz,c)
  for dx in [-w,w]:box(x+dx,1,z-3,x+dx,5,z+3,air)
def pad(x,z,c):
 f(x,z,6,6,trim);rim(x,z,6,6,0,c);circle(x,z,4,0,c,True)
 for a in [-4,4]:
  for b in [-4,4]:dot(x+a,0,z+b,glow)
# outer shelf, sea and beveled breakwater
box(-512,-14,-512,511,-12,511,rock)
box(-512,-11,-512,511,-9,511,sea)
for z in range(-456,457):
 r=459-max(0,abs(z)-365)
 box(-r,-11,z,r,0,z,rock)
 box(-r,0,z,r,0,z,wall)
 if abs(z)<451:box(-r+6,0,z,r-6,0,z,land)
 if z%15==0:
  for i in [-1,1]:dot(i*(r-2),1,z,glow)
# harbour inlet and quay, two access bridges
box(-328,-11,235,-128,2,465,air);box(-328,-11,235,-128,-9,465,sea)
box(-376,0,229,326,0,246,wall)
for x in (-348,-109):
 box(x-23,0,213,x+23,0,407,wall)
 for z in range(246,404,8):box(x-10,0,z,x+10,0,z+1,gold)
for z in [-216,167]:straight(0,z,410,0,9)
straight(0,226,383,0,6);straight(115,411,222,0,6)
for x in [-410,-176,177,410]:
 straight(x,-18,183,1)
for x in [-302,300]:straight(x,-22,175,1,5)
straight(-57,310,92,1);straight(237,315,89,1)
for i in range(2350):
 x,z=rng.randint(-446,446),rng.randint(-433,436)
 if not(-385<x<-90 and z>210) and abs(x)>36 and abs(z)>14:tree(x,z)
# long runway 09/27, high speed exits, lights, center and threshold bars
box(-389,0,-410,389,28,-241,air);box(-388,0,-414,388,0,-236,wall)
f(0,-358,389,39,bg);f(0,-358,382,33,tarmac)
for x in range(-380,381,10):
 for z in [-391,-325]:dot(x,0,z,glow)
 if abs(x)<312 and x%20==0:f(x,-358,4,0,white)
for z in [-389,-327]:box(-382,0,z,382,0,z,white)
for t in [-1,1]:
 for z in range(-382,-331,5):box(t*378,0,z,t*351,0,z+1,white)
 label(t*332,0,-358,'09' if t<0 else '27',white,3)
 for j in [-1,1]:
  for k in range(3):f(t*(260-45*k),-358+j*20,10,1,white)
 for x in range(-344,345,86):
  if t>0:bar(x,-310,x+30,-330,0,gold)
 box(-382,0,-307,382,0,-307,gold)
for j,x in enumerate([-326,-241,-156,157,241,326]):
 hall(x,-268,31,23,13,marine,'H'+str(j+1),vault=True);jet(x,-269)
for x in [-100,-55,0,55,100]:jet(x,-272)
for x in (-280,280):
 for i in [-1,1]:tower(x+i*78,-421,21,edge)
# south docks
ship(-188,342)
for x,z in [(-310,284),(-310,368)]:crane(x,z)
for j,z in enumerate(range(262,400,17)):
 for x in [-358,-340,-112]:
  for k in range(1+j%3):container(x,z,[red,blue,edge,aqua][(k+j)%4],1+k*5)
for z in [311,373]:
 for h in range(3):box(-145+h*4,1+h,z-2,-141+h*4,1+h,z+2,steel)
 box(-140,1,z-2,-127,2,z+2,wall)
for x in [-295,-262]:
 for k in range(-55,56):
  d=min(10,(k+59)//2);box(x-d,-9,300+k,x+d,-5,300+k,marine)
  box(x-d,-4,300+k,x+d,-4,300+k,wall)
 box(x-5,-3,300,x+5,2,324,bg);box(x-5,0,300,x+5,0,324,glass)
 box(x,3,314,x,13,314,trim)
# clear inland parcels
def plot(x,z,w,d,b=wall):
 box(x-w,0,z-d,x+w,24,z+d,air);f(x,z,w,d,b)
for i in [-1,1]:
 for k in [-1,1]:
  x=i*236;z=-118 if k<0 else 87
  plot(x,z,48,62);hall(x,z-24,36,26,10,marine,'B'+str(1+(k==1)))
  for dx in (-32,-16,0,16,32):
   rover(x+dx,z+26);f(x+dx,z+42,5,0,gold)
  for dx in [-46,46]:lamp(x+dx,z,12)
for z in [-136,-60,20,97]:
 plot(-357,z,39,34,floor);helipad(-357,z)
 if z!=20:heli(-357,z)
plot(355,-32,43,158);radar(355,-110,26);radar(355,-15,19)
for z in [44,83]:
 for x in [332,374]:tank(x,z,13,18)
plot(325,307,65,70,floor)
for x in [288,352]:
 for z in [267,311,355]:tank(x,z,16,21)
for i in [-1,1]:
 for z in [-118,106]:tower(i*433,z,25,edge)
# command and briefing hall with a rooftop bridge
plot(0,104,74,42);hall(0,103,40,26,15,aqua,'JC')
for i in [-1,1]:
 x=i*55;box(x-9,1,84,x+9,33,122,trim)
 for h in range(4,33,5):box(x-10,h,83,x+10,h+2,123,glass)
 f(x,103,11,21,white,34);box(x,35,97,x,50,97,wall);dot(x,51,97,glow)
box(-56,25,97,56,26,110,wall);box(-55,27,97,55,32,110,glass)
box(-55,27,98,55,32,109,air);box(-56,33,97,56,33,110,bg)
label(0,27,111,'JC - 651',glow,1,True)
pad(0,142,aqua)

# A: central courtyard, offices, symmetrical elevated gallery, two underpasses.
def tunnel(z):
 box(-89,-8,z-4,89,-2,z+4,bg)
 box(-89,-7,z-3,89,-3,z+3,air)
 for x in range(-85,86,9):
  box(x,-2,z-2,x,-2,z+2,glow)
 for s in [-1,1]:
  for j in range(8):
   x=s*(90+j)
   box(x,-8+j,z-3,x,4,z+3,air);box(x,-7+j-1,z-3,x,-7+j-1,z+3,wall)
  box(s*98,0,z-3,s*99,0,z+3,wall)
 for x in [-45,0,45]:f(x,z+1,1,1,trim,-7);f(x,z+1,1,1,cold,-6)
def wallseg(x,z,d,c):
 box(x,1,z-d,x+1,3,z+d,c)
 box(x,4,z-d,x+1,4,z+d,trim);dot(x,3,z-d,glow)
def corners(x,z,w,d,c):
 for i in [-1,1]:
  for j in [-1,1]:tower(x+i*(w-10),z+j*(d-10),11,c)
az=-57
plot(0,az,148,100,floor);fence(0,az,144,96,marine);corners(0,az,144,96,gold)
for dx in range(-120,131,20):box(dx,0,az-94,dx,0,az+94,wall)
for dz in range(-80,90,20):box(-142,0,az+dz,142,0,az+dz,wall)
for v in (-1,1):tunnel(az+v*36)
hall(0,az,26,20,12,teal,'A1')
for i in [-1,1]:
 for k in [-1,1]:
  tower(i*18,az+k*12,12,marine)
  container(i*5,az+k*11,aqua)
for t,col in [(-1,red),(1,blue)]:
 pad(122*t,az,col)
 wallseg(111*t,az,8,col)
 for u in [-1,1]:
  wallseg(t*134,az+u*12,5,col)
  box(t*117,1,az+u*11,t*126,4,az+u*12,wall)
  hall(t*84,az+u*65,24,17,9,col,'A2')
  hall(t*48,az+u*31,14,12,7,col,'P')
  container(t*65,az+u*12,col);crate(t*77,az+u*23,2)
  container(t*36,az+u*67,teal)
  wallseg(t*22,az+u*53,8,cold)
  for dx,dz in [(103,25),(70,40),(115,70),(9,46),(57,77),(6,26),(50,10)]:crate(t*dx,az+u*dz,2)
  for m in range(12):
   x=t*(39-m);box(x,1+m,az+u*6-2,x,1+m,az+u*6+2,wall)
  f(t*27,az+u*6,1,2,wall,12)
  box(t*26,13,az+u*6-2,t*26,14,az+u*6+2,air)
 wallseg(t*83,az,5,marine);rover(t*60,az)
 for j in [-1,1]:lamp(t*102,az+j*50,10)
for u in [-1,1]:
 f(0,az+u*70,16,8,trim);helipad(0,az+u*70);heli(0,az+u*70)
# B: container port. Midpoint cover and open flanks.
bx,bz=87,316
plot(bx,bz,119,78,tarmac);fence(bx,bz,114,74,edge)
corners(bx,bz,114,74,edge)
for i in range(-96,97,16):box(bx+i,0,bz-62,bx+i,0,bz+62,white)
for s,col in [(-1,red),(1,blue)]:
 pad(bx+s*91,bz,col);wallseg(bx+s*80,bz,7,col)
 for t in [-1,1]:
  for j,(dx,dz) in enumerate([(18,9),(39,17),(66,10),(88,19),(58,33),(27,36),(9,49),(78,52),(46,58),(102,36),(13,24)]):
   c=[aqua,rust,blue,marine,edge,red][(j+2*s+t)%6]
   container(bx+s*dx,bz+t*dz,c)
   if j in (1,3,4,8):container(bx+s*dx,bz+t*dz,col,6)
   if j in (1,4,8):box(bx+s*dx,1,bz+t*dz+3,bx+s*dx,10,bz+t*dz+3,'ladder_south')
  for dx,dz in [(37,7),(54,17),(93,44),(73,28),(28,25),(66,55),(16,61)]:crate(bx+s*dx,bz+t*dz)
  lamp(bx+s*60,bz+t*62,13)
 wallseg(bx+s*50,bz,5,cold)
 for dx in [-1,1]:crate(bx+dx*10,bz+s*30)
for i in [-1,1]:
 for j in [-1,1]:box(bx+i*7,1,bz+j*5,bx+i*7+1,22,bz+j*5+1,edge)
 box(bx+i*7,22,bz-56,bx+i*7+1,24,bz+56,edge)
for j in range(-56,57,8):box(bx-7,23,bz+j,bx+8,23,bz+j+1,gold);dot(bx,22,bz+j,glow)
f(bx,bz,6,5,wall,1);f(bx,bz,3,2,marine,2);label(bx,0,bz+16,'B',gold,2)
# C: aprons, shelters and fighters. Runway north of arena.
czone=-268
for s,col in [(-1,red),(1,blue)]:
 pad(s*171,czone-8,col);wallseg(s*162,czone-8,6,col)
 for i in [-1,1]:
  for j,x in enumerate((118,73,25)):
   z=czone+i*(14+4*(j%2))
   if j!=1:container(s*x,z,col if i<0 else marine)
   else:rover(s*x,z)
   crate(s*(x-11),z,2)
  for k in (62,105):lamp(k*s,czone+i*30)
  tower(s*132,czone+29,12,col)
 for x in [28,77,121]:wallseg(x*s,czone+(5 if x==77 else -4),4,trim)
for z in (-305,-231):
 box(-190,0,z,190,0,z,gold)
 for x in range(-190,191,10):dot(x,0,z,glow)
# labels and route markers
for x,z,letter in [(0,51,'A'),(87,236,'B'),(0,-222,'C')]:
 f(x,z,14,6,tarmac);label(x,0,z,letter+{'A':'01','B':'02','C':'03'}[letter],white,2)
for x in [-286,-192,192,286]:
 for z in [203,189]:container(x,z,marine)
for i in [-1,1]:
 for j in range(12):
  x=i*(22+11*j);box(x,1,76,x,2,80,trim);dot(x,3,78,glow)
# Additional control tower, barracks and illuminated pier beacons.
for i in [-1,1]:
 for j in range(3):
  tower(i*403,-270-46*j,16,red if i<0 else blue)
for i in [-1,1]:
 x=i*65;z=-425;box(x-5,1,z-5,x+5,35,z+5,wall)
 for k in [11,23,35]:f(x,z,7,7,marine,k)
 for k in range(36,42):f(x,z,10,9,glass,k)
 f(x,z,11,10,trim,42);f(x,z,7,8,white,43)
 box(x,44,z,x,57,z,steel);dot(x,58,z,glow)
for j in range(3):
 x=292+j*34;hall(x,185,14,12,9,teal,'J'+str(j+1))
# Six non-player practice plates and a retaining wall along the outer sea.
for x,z in [(-111,-57),(112,-57),(7,316),(168,316),(-162,-276),(163,-276)]:
 for h in [2,3]:dot(x,h,z,'target')
rim(0,0,511,511,-11,rock,3)
# Keep arena entrance decks clear.
for t in [-1,1]:
 box(-1,1,az+t*96,1,5,az+t*96,air)
def properties(i):
 return props[i]
av.names=[s if not s.startswith('ladder_') else 'ladder' for s in names];av.state=properties
av.states=[av.block(i) for i in range(len(names))]
av.palhdr.cache_clear()
print('palette',len(names),'blocks',int((A[15:]!=0).sum()),flush=True)
def region(rx,rz):
 raw=bytearray(8192);now=int(time.time())
 for j in range(1024):
  x=rx*32+j%32;z=rz*32+j//32
  a=x*16-cx+512;b=z*16-cz+512
  slab=A[:,b:b+16,a:a+16];h=np.flatnonzero(slab.any(axis=(1,2)))[-1]+1
  n=max(5,(62+h+15)//16)
  c=np.zeros((16*n,16,16),np.uint8);c[0]=bid(bed);c[1:62]=bid(rock);c[62:62+h]=slab[:h]
  data=av.payload(x,z,c,n)
  s=(len(data)+4100)//4096
  struct.pack_into('>I',raw,j*4,(len(raw)//4096)*256+s)
  struct.pack_into('>I',raw,j*4+4096,now)
  raw+=struct.pack('>IB',len(data)+1,2)+data+bytes(s*4096-len(data)-5)
 dst=W/'region'/f'r.{rx}.{rz}.mca'
 dst.write_bytes(raw)
 print(dst.name,len(raw),flush=True)
if __name__=='__main__':
 np.save(R/'site.npy',A);(R/'blocks.json').write_text(json.dumps(names))
 for rx in (24,25):
  for rz in (-6,-5):region(rx,rz)
