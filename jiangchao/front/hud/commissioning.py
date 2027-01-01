# Shanghai 651 Army HUD. Vanilla datapack 15, Fabric army 0.1.1
import json,zipfile,sys,os,hashlib
from pathlib import Path
root=Path(__file__).resolve().parent
pack={}
def js(x):return json.dumps(x,separators=(',',':'),ensure_ascii=False)
def fn(key,*rows):
 pack['data/shunit/functions/'+key+'.mcfunction']='\n'.join(rows)+'\n'
def meta(path,obj):pack[path]=js(obj)
meta("pack.mcmeta",{"pack":{"pack_format":15,"description":"上海 6.5.1  |  士兵和无人战车 · 跟随式血条"}})
meta('data/minecraft/tags/functions/load.json',{'values':['shunit:init']})
soldier='shanghai_army:soldier';tank='shanghai_army:unmanned_vehicle'
meta('data/shunit/tags/entity_types/units.json',{'values':[soldier,tank]})
meta('data/shunit/tags/entity_types/armor.json',{'values':[tank]})
meta('data/shunit/tags/entity_types/infantry.json',{'values':[soldier]})
soldier='#shunit:infantry';tank='#shunit:armor'
lab='@s[type=minecraft:text_display,tag=s65bar]'
fn('init','scoreboard objectives add s65hud dummy','scoreboard objectives add s65ammo dummy','schedule function shunit:scan 3t replace')
# Unit tags exist only within the current tick. Remove labels which no longer ride a living unit.
fn('scan','schedule function shunit:scan 4t replace',
 'tag @e[type=minecraft:text_display,tag=s65bar,tag=s65ok] remove s65ok',
 'execute as @a at @s as @e[type=#shunit:units,distance=..44,sort=nearest,limit=32,tag=!s65seen] at @s run function shunit:unit',
 'tag @e[type=#shunit:units,tag=s65seen] remove s65seen',
 'kill @e[type=minecraft:text_display,tag=s65bar,tag=!s65ok]')
fn('unit','tag @s add s65seen',
 'scoreboard players set #has s65hud 0',
 'execute on passengers if entity '+lab+' run scoreboard players set #has s65hud 1',
 'scoreboard players set #kind s65hud 0',
 'execute if entity @s[type='+tank+'] run scoreboard players set #kind s65hud 1',
 'execute if score #has s65hud matches 0 run function shunit:link',
 'execute store result score #life s65hud run data get entity @s Health 1',
 'execute store result score #rounds s65hud run data get entity @s ShanghaiArmyAmmo 1',
 'execute on passengers if entity '+lab+' run function shunit:update')
fn('link','tag @s add s65anchor','execute summon minecraft:text_display run function shunit:label','tag @s remove s65anchor')
def properties(dy,sc):
 return '{Tags:["s65bar"],billboard:"vertical",width:0f,height:0f,view_range:0.78f,background:-1324671454,shadow:1b,see_through:0b,line_width:220,brightness:{block:15,sky:15},transformation:{translation:[0f,'+str(dy)+'f,0f],scale:['+','.join([str(sc)+'f']*3)+'],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}'
fn('label','execute if score #kind s65hud matches 0 run data merge entity @s '+properties(0.80,0.87),
 'execute if score #kind s65hud matches 1 run data merge entity @s '+properties(0.34,1.04),
 'ride @s mount @e[type=#shunit:units,tag=s65anchor,distance=..2,limit=1,sort=nearest]')
fn('update','tag @s add s65ok',
 'execute unless score @s s65hud = #life s65hud run function shunit:paint',
 'execute unless score @s s65ammo = #rounds s65hud run function shunit:paint')
fn('paint',
 'scoreboard players operation @s s65hud = #life s65hud',
 'scoreboard players operation @s s65ammo = #rounds s65hud',
 'execute if score #kind s65hud matches 0 run function shunit:infantry',
 'execute if score #kind s65hud matches 1 run function shunit:armor')
def score(k,c):return {'score':{'name':k,'objective':'s65hud'},'color':c}
def seg(t,c):return {'text':t,'color':c}
for key,kind,cap in [('infantry','士兵',1000),('armor','战车',5000)]:
 rows=[]
 for step in range(13):
  lo=1+(step-1)*cap//12; hi=step*cap//12
  rr='..0' if not step else str(lo)+'..'+(str(hi) if step<12 else '')
  ink='#52E8AD' if step>=7 else '#FFC353' if step>=4 else '#FF665F'
  hp=score('#life','#FFFFFF') if step else seg('<1','#FF665F')
  rich=[{'text':''},seg(kind+'  ','#C8E9FF'),hp,seg(' / '+str(cap)+'\n','#9CBDD6'),
        seg('▌'*max(1,step),ink),seg('▌'*(12-max(1,step)),'#46556A'),seg('  弹 ','#A4B9CD'),score('#rounds','#FFE3A4')]
  rows.append('execute if score #life s65hud matches '+rr+" run data modify entity @s text set value '"+js(rich).replace('\\','\\\\')+"'")
 fn(key,*rows)

# Optional two-player test fixture, for a disposable test world only.
import re
red=os.environ['JC_TEST_RED']
blue=os.environ['JC_TEST_BLUE']
if red.lower()==blue.lower() or not all(re.fullmatch('[A-Za-z0-9_]{3,16}',n) for n in (red,blue)):
 raise ValueError('Expected two distinct Minecraft names')
def chat(to,msg): return 'tellraw '+to+' '+js(msg)
def query(k):return {'nbt':k,'entity':'@s','color':'white'}
def inspect(prefix):return chat(red,[seg(prefix+'  ','#5BF3D4'),{'nbt':'text','entity':'@s','interpret':True}])
# Run a report while processing the first loaded soldier that has a new label.
pack['data/shunit/functions/unit.mcfunction']+='execute if score #kind s65hud matches 0 unless data storage shunit:qa checked on passengers if entity '+lab+' run function shunit:proof\n'
fn('proof',inspect('士兵血条已挂载'),'data modify storage shunit:qa checked set value 1b')
# The two-player drill is manual and guarded. Each owner can consume this dispatch only once.
people=[(red,'jcR','red',12925.5,-90,-70),(blue,'jcB','blue',12943.5,90,70)]
gate='execute if entity @s[name='+red+'] unless data storage shunit:qa dispatched'
for n,team,side,x,yaw,cam in people:
 gate+=' if entity @a[name='+n+',tag=jc_live,team='+team+',x=12288,y=-15,z=-3072,dx=1023,dy=260,dz=1023,limit=1]'
gate+=' unless predicate jc:mounted as '+blue+' at @s unless predicate jc:mounted'
fn('drill',gate+' run function shunit:arrive')
fn('arrive','data modify storage shunit:qa dispatched set value 1b',
 *[f'tp {n} {x} 13 -2880.5 {yaw} 3' for n,team,side,x,yaw,cam in people],
 'schedule function shunit:launch 6t replace')
steps=[]
for n,team,side,x,yaw,cam in people:
 fn('drive/'+side,'data modify storage shunit:qa '+side+' set value 1b',
   'execute store success score #'+side+' s65hud run sh_army spawn vehicle',
   'sh_army status',
   f'execute if score #{side} s65hud matches 1 run tp @s {x} 13 -2877.0 {cam} 5')
 steps.append(f'execute unless data storage shunit:qa {side} as @a[name={n},team={team},tag=jc_live,x={x},y=13,z=-2880.5,distance=..2,limit=1] at @s run function shunit:drive/{side}')
fn('launch',*steps,'schedule function shunit:initial 12t replace','schedule function shunit:after 9s replace')
fn('initial','execute as @e[type='+tank+',x=12934,y=13,z=-2880,distance=..32,limit=2] on passengers if entity '+lab+' run '+inspect('战车血条'))
fn('after','execute as @e[type='+tank+',x=12934,y=13,z=-2880,distance=..45,limit=2] run function shunit:snapshot')
report=[seg('战车实测  ','#73E2E2'),seg('生命 ','#AABBCC'),query('Health'),seg('   炮弹 ','#AABBCC'),query('ShanghaiArmyAmmo'),seg(' / 80','#AABBCC')]
fn('snapshot',*[chat(name,report) for name,*rest in people])
# Static checks for references and rendering thresholds.
import re
for path,data in pack.items():
 if path.endswith('.json') or path.endswith('mcmeta'):json.loads(data)
 for func in re.findall(r'function shunit:([a-z_/]+)',data):
  assert 'data/shunit/functions/'+func+'.mcfunction' in pack,func
 assert not any(bad in data for bad in ('kill @s','kill @a','clear @','terrain on','data merge entity @e','setblock ','fill '))
for k,cap in [('infantry',1000),('armor',5000)]:
 ct=[0]*(cap+1)
 for row in pack['data/shunit/functions/'+k+'.mcfunction'].splitlines():
  lo,hi=row.split('matches ')[1].split(' ')[0].split('..')
  val=json.loads(row.split("set value '")[1][:-1].replace('\\\\','\\'))
  assert val[4]['text'].count('▌')+val[5]['text'].count('▌')==12
  for h in range(int(lo or 0),int(hi or cap)+1): ct[h]+=1
 assert all(c==1 for c in ct)
print("Health buckets: all 6002 cases passed, JSON and local function references checked.")
with zipfile.ZipFile(root/'sh651-test-bars.zip','w',zipfile.ZIP_DEFLATED) as z:
 for path,data in pack.items():z.writestr(path,data.encode('utf8'))
print(len(pack),'entries',hashlib.sha256((root/'sh651-test-bars.zip').read_bytes()).hexdigest())
