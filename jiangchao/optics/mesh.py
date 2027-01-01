"""Jiangchao fictional game props. Coordinates in art units, muzzle faces local -Z."""
from pathlib import Path
from math import cos,sin,tau
import struct
from PIL import Image, ImageDraw
root=Path(__file__).parent
tex=root/'assets/jiangchao/textures'
tex.mkdir(parents=True,exist_ok=True)
Image.new('RGBA',(2,2),'white').save(tex/'mat.png')
def face(color,*vs,glow=0):
 if len(vs)==3:vs=vs+(vs[-1],)
 parts[layer].append(struct.pack('>BBBB12f',glow,*bytes.fromhex(color),*(n for v in vs for n in v)))
def prism(rings,c,gl=0,cap=True):
 a,b=rings
 if cap:
  for r in (a[::-1],b):
   for i in range(1,len(r)-1):face(c,r[0],r[i],r[i+1],glow=gl)
 for i in range(len(a)):
  j=(i+1)%len(a)
  face(c,a[i],a[j],b[j],b[i],glow=gl)
def box(c,x,y,z,w,h,d,b=0,gl=0,skew=0):
 a=w/2;e=h/2;b=min(b,a*.91,e*.91)
 p=[(-a,-e),(a,-e),(a,e),(-a,e)] if not b else [(-a,-e+b),(-a+b,-e),(a-b,-e),(a,-e+b),(a,e-b),(a-b,e),(-a+b,e),(-a,e-b)]
 prism([[(x+u,y+v,z+s*d/2+v*skew) for u,v in p] for s in (-1,1)],c,gl)
def tube(c,x,y,z,r,d,gl=0,n=12,cap=True):
 prism([[(x+cos(tau*(i+.5)/n)*r,y+sin(tau*(i+.5)/n)*r,z+s*d/2) for i in range(n)] for s in (-1,1)],c,gl,cap)
def bridge(c,x,y,z,w,h,d,drop):
 prism([[(x+u*w/2,y+v*h/2+s*drop/2,z+s*d/2) for u,v in [(-1,-1),(1,-1),(1,1),(-1,1)]] for s in (-1,1)],c)
black='14191F';dark='232A31';steel='414C55';edge='697782';silver='91A1AD';rubber='1D2227';glove='2F3637'
with (root/'arsenal.mesh').open('wb') as f:
 for g,(accent,trim,skin,front) in enumerate([('F36624','FFC455','545F63',35),('008CA1','4AF7FF','324C60',43),('C9D9D6','FF7749','788580',56)],1):
  parts=[[] for j in range(5)]
  layer=0
  # Sculpted rear stock, rubber pad and comb.
  box(dark,0,.5,14,4.2,4.1,18,.72)
  box(skin,0,1.1,17,4.7,3.2,13,.62)
  box(black,0,-1.6,23,5.0,10,2.2,.8)
  box(rubber,0,-1.6,24.25,4.55,9.2,.7,.32)
  for k in range(7):box(steel,0,-5.5+k*1.24,24.63,3.8,.22,.12)
  bridge(steel,0,-3.65,16,3,1.4,13,-4.1)
  box(accent,0,1.2,19.5,4.9,3.45,1,.55)
  # Receiver, fore-end and floating ribs.
  box(black,0,-.86,-4.8,5.9,5.5,21,.65)
  box(skin,0,.82,-5,6.5,5.4,22,1.13)
  box(steel,0,.28,6.25,5.8,5.6,1.59,1)
  box(black,0,.18,7.15,4.1,3.05,.4,.55)
  box(edge,0,.75,7.42,1.35,.4,.23)
  box(rubber,0,-2.9,-10.2,5.55,3.55,7,.5)
  box(accent,0,.53,-14.85,6.68,5.27,1.3,.97)
  length=[12,16,21][g-1]
  box(dark,0,.47,-16-length/2,5.78,5.33,length,.92)
  box(skin,0,.14,-16.05-length/2,6,3.8,length-.4,.68)
  for side in [-1,1]:
   box(black,side*3.28,.49,-5.2,.2,2.61,13,.06)
   box(steel,side*3.42,.54,-5.9,.18,1.47,8.9,.05)
   box(edge,side*3.54,1.04,-4.2,.12,.24,5.45)
   box(accent,side*3.36,-.19,2.92,.17,1.4,2.03)
   for i in range(3):box(trim,side*3.38,1.4,1.7+i*.8,.14,.26,.41,0,1)
   for i in range(length//2):
    box(black,side*3.01,.63,-17.35-i*1.93,.28,1.22,1.21,.12)
    box(edge,side*3.15,-.41,-17.4-i*1.93,.18,.16,1.14)
   for z in (-12.3,4.7):
    box(steel,side*3.22,-.67,z,.37,.74,.74,.09)
    box(silver,side*3.44,-.67,z,.14,.32,.32)
  for i in range(3):box(black,0,-2.04,-17.3-3.1*i,5,.98,1.2,.2)
  box(black,0,3.53,-5.7-length*.48,3.75,.94,21.5+length,.22)
  for k in range(int((22+length)/1.58)):
   box(steel,0,4.12,4.9-k*1.58,4.2,.65,1.05,.18)
  # Guard, handgrip, muzzle shroud.
  box(rubber,0,-7.8,1.35,4.27,10,4.72,.56,skew=-.25)
  box(steel,0,-12.54,2.6,4.48,.96,4.97,.31)
  for n in range(5):box(dark,0,-6.46-n*1.13,1.18+n*.28,4.5,.57,4.92,.18)
  box(black,0,-6.95,-4,1.72,.65,6.88,.2)
  box(steel,0,-5.05,-6.95,1.62,4,.66,.23)
  box(edge,0,-4.53,-2.91,.83,2.82,.75,.13,skew=.31)
  tube(steel,0,.48,-(front+15+length)*.5,1.39,front-13-length)
  tube(black,0,.48,-front,[1.88,2.45,2.12][g-1],[5,7,12][g-1])
  for k in range(3):tube(accent if k==1 else steel,0,.48,-front+1.7-k*.95,[2.02,2.58,2.26][g-1],.53)
  end=front+[2.5,3.5,6][g-1]
  tube(edge,0,.48,-end,1.54,.21)
  tube(black,0,.48,-end-.14,1.11,.15)
  # Reflex window or multi-ring optic.
  box(dark,0,4.82,-3.4,4.51,1.12,8,.33)
  if g==1:
   for side in [-1,1]:
    box(black,side*2.58,7.42,-5.21,.87,4.7,2.06,.29)
    box(steel,side*2.58,7.44,-4.13,.68,4.63,.36,.22)
    box(accent,side*2.58,6.2,-3.9,.66,.76,.13,0,1)
   box(dark,0,9.67,-5.2,5.8,.88,2,.32)
   box('FF4221',0,7.51,-5.71,.38,.39,.21,0,1)
   box(black,0,5.37,-.32,4.38,.95,2.7,.22)
   for x in [-1,0,1]:box(trim,x,5.53,1.06,.42,.21,.12,0,1)
  else:
   y=8.28
   tube(steel,0,y,-4.15,2.89,11 if g==2 else 20)
   for z in ([1.4,-9.2] if g==2 else [5.25,-14.2]):
    tube(black,0,y,z,3.72,4.48)
    tube(accent,0,y,z,3.82,.61)
    tube(edge,0,y,z+1.77,3.78,.37)
    tube(dark,0,y,z+2.29,3.21,.36)
    tube('12404B',0,y,z+2.53,2.71,.19,1)
    tube('176475',0,y,z+2.67,2.05,.13,1)
    box('87D3DC',-.76,y+1.22,z+2.77,1.54,.28,.16,0,1)
    box(trim,0,y,z+2.79,.28,.28,.16,0,1)
   for z in (-1.5,-6.9):tube(dark,0,y,z,3.22,1.8)
   box(black,0,11.82,-3.76,3.45,1.46,3.04,.51)
   box(silver,0,12.01,-2.19,.46,.77,.15)
   box(dark,3.6,y,-3.74,2.35,3.12,3.42,.66)
  layer=1
  # Detachable coloured cartridge; animated independently during reload.
  for k in range(3):
   box([steel,dark,steel][k],0,-5.43-k*3.15,-10.46-k*.42,4.8,3.38,5.55,.4,skew=.13)
  for x in (-2.41,2.41):
   for z in (-9.77,-11.27,-12.77):box(black,x,-8.58,z,.21,7.33,.59,.074,skew=.13)
  box(accent,0,-12.74,-11.52,5,.89,5.8,.36)
  box(black,0,-13.62,-11.65,5.24,1.22,6.31,.42)
  layer=2
  # Gloved support arm and wrist seam.
  bridge(dark,-5.85,-9.83,-12.35,7,6.6,18,-11.5)
  box(glove,-2.84,-3.41,-20.4,6.52,5.87,7.99,1.19)
  box(black,-5.95,-6.76,-17.4,7.35,5.29,2.6,1.37)
  box(accent,-5.95,-6.61,-15.91,5.75,.64,.49,.17)
  for k in range(4):box(glove,.87,-3.11,-17.4-k*1.98,5.4,2.88,1.88,.71)
  box(steel,-3.68,.01,-18.34,2.45,2.84,5.8,.81)
  layer=3
  bridge(dark,4.12,-13.16,6.26,8.2,7.65,12,-10)
  box(glove,1.17,-7.15,1.17,7,6.88,7.18,1.52)
  for k in range(3):box(black,-1.7,-6.04-k*1.87,.82,3.37,1.81,4.8,.62)
  layer=4
  tube('FF9C34',0,.48,-end-1.9,2.72,3.24,1,7)
  tube('FFF8CC',0,.48,-end-5.3,1.69,5.6,1,7)
  for p in parts:
   f.write(struct.pack('>I',len(p)))
   for faceData in p:f.write(faceData)
  print(g,[len(p) for p in parts])
# Glass bezel, edge falloff, fine reticle increments. A clear centre remains for the live world.
for g,color in enumerate(['#F9803C','#47DDE7','#FF5B39'],1):
 n=768;m=n//2
 im=Image.new('RGBA',(n,n),(6,10,14,255));draw=ImageDraw.Draw(im)
 def disk(r,fill):draw.ellipse((m-r,m-r,m+r,m+r),fill=fill)
 for r,c in [(383,'#181F24'),(378,'#455460'),(375,'#11171C'),(365,'#272D30'),(361,'#05090B'),(357,'#526471'),(355,'#050A10')]:disk(r,c)
 for i in range(120):
  a=tau*i/120
  draw.line([(m+cos(a)*r,m+sin(a)*r) for r in (366,373)],fill='#6B737B' if i%5==0 else '#3E4951',width=2)
 for r in range(350,269,-1):disk(r,(3,22,32,round(187*((r-270)/80)**2)))
 disk(270,(0,0,0,0))
 if g==1:
  for a in range(0,360,90):draw.arc([m-52,m-52,m+52,m+52],a+13,a+77,fill=color,width=5)
 else:
  for a in range(4):
   dx,dy=round(cos(a*tau/4)),round(sin(a*tau/4))
   def line(lo,hi,t,col):draw.line([(m+dx*r,m+dy*r) for r in (lo,hi)],fill=col,width=t)
   line(19,348,3,'#0A1016');line(180,335,9,'#0A1016')
   for k in range(1,8):
    tick=12 if k%2==0 else 7
    draw.line([(m+dx*22*k+dy*j,m+dy*22*k+dx*j) for j in (-tick,tick)],fill='#0A1016',width=3)
  if g==2:
   for a in range(0,360,90):draw.arc([m-91,m-91,m+91,m+91],a+16,a+74,fill=color,width=5)
  else:
   for k in (2,4,6,8):
    draw.line([(m-6*k,m+k*22),(m+6*k,m+k*22)],fill='#13191D',width=2)
 disk(6,'#351F17');disk(4,color)
 im.resize((448,448),Image.Resampling.LANCZOS).quantize(64,method=Image.Quantize.FASTOCTREE,dither=Image.Dither.NONE).save(tex/f'optic{g}.png',optimize=True)
print('mesh bytes',(root/'arsenal.mesh').stat().st_size)