"""Original mono game effects for directional playback. No recorded weapon samples."""
import json
from pathlib import Path
import numpy as np
import soundfile as sf
from scipy.signal import butter,sosfilt
out=Path(__file__).parent/'assets/jiangchao'
(out/'sounds').mkdir(exist_ok=True)
rate=32000
rng=np.random.default_rng(651081)
events={}
def write(name,data,peak):
 data=data-np.mean(data)
 data[-400:]*=np.linspace(1,0,400)
 data*=peak/max(abs(data))
 fn=out/'sounds'/(name+'.ogg')
 sf.write(fn,data,rate,format='OGG',subtype='VORBIS')
 back,sr=sf.read(fn)
 assert sr==rate and len(back)==len(data) and np.isfinite(back).all()
 if max(abs(back))>.96:sf.write(fn,data*.92/max(abs(back)),rate,format='OGG',subtype='VORBIS')
def band(t,a,b):
 x=sosfilt(butter(2,[a,b],btype='band',fs=rate,output='sos'),rng.normal(size=t.shape))
 return x/max(x.std(),1e-5)
def push(y,delay,x):
 i=int(rate*delay)
 y[i:]+=x[:len(y)-i]
def ring(t,hz,fall):return np.sin(6.2831853*hz*t)*np.exp(-t/fall)
def click(t,pitch):
 return .5*band(t,1500,10400)*np.exp(-t/.004)+.45*ring(t,pitch,.012)+.27*ring(t,pitch*2.3,.009)+.36*band(t,220,630)*np.exp(-t/.016)
for i,(hz,duration,body,tail) in enumerate([(132,.91,.059,.185),(96,1.13,.085,.24),(76,1.48,.117,.323)],1):
 t=np.arange(round(rate*duration))/rate
 names=[]
 for j in range(3):
  h=hz*rng.uniform(.94,1.04)
  y=band(t,2300,13100)*1.35*np.exp(-t/.0075)
  y+=.95*band(t,480,5900)*np.exp(-t/(body*.48))
  y+=.69*band(t,110,970)*np.exp(-t/body)
  y+=1.02*np.sin(2*np.pi*h*(t+.012*(1-np.exp(-t/.008))))*np.exp(-t/(body*.88))
  y+=.35*band(t,55,245)*np.exp(-t/(body*1.55))
  y=np.tanh(y*1.26)
  y[:12]*=np.linspace(0,1,12)
  result=y.copy()
  for delay,wt in [(.018,.17),(.046,.13),(.088,.107),(.162,.079),(.244,.039),(.355,.021)]:
   push(result,delay*rng.uniform(.9,1.15),sosfilt(butter(1,2800/(1+delay*5),fs=rate,output='sos'),y)*wt)
  push(result,.019,band(t,75,1350)*(.115+i*.013)*np.exp(-t/tail))
  push(result,.028,band(t,240,4800)*.061*np.exp(-t/(tail*.73)))
  push(result,.04+i*.009,.32*click(t,1570+i*77))
  push(result,.08+i*.013,.16*click(t,920+i*50))
  name=f'shot{i}_{j}'
  write(name,result,.79)
  names.append('jiangchao:'+name)
 events[f'shot{i}']={'sounds':names}
for name,seq in {'release':[(0,2170,.54),(.049,1310,.9),(.172,860,.58),(.198,630,.32)],'seat':[(0,571,.44),(.048,833,1),(.068,1419,.45)],'lock':[(0,1495,.55),(.065,996,1),(.086,2881,.34)],'swap':[(0,875,.5),(.151,1900,.7),(.193,993,.85)]}.items():
 t=np.arange(int(rate*.38))/rate
 y=band(t,430,4350)*np.sin(np.pi*t/.38)**2*.034
 for d,h,a in seq:push(y,d,click(t,h)*a)
 write(name,y,.68)
 events[name]={'sounds':['jiangchao:'+name]}
(out/'sounds.json').write_text(json.dumps(events,indent=1))
print('OGG checked',len(list((out/'sounds').glob('*.ogg'))),sum(p.stat().st_size for p in (out/'sounds').glob('*.ogg')))