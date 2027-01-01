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
fn('init','scoreboard objectives add s65hud dummy','scoreboard objectives add s65ammo dummy','kill @e[type=minecraft:text_display,tag=s65bar]','schedule function shunit:scan 3t replace')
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
def properties(dy,sc):
 return '{Tags:["s65bar","s65new"],alignment:"center",billboard:"vertical",width:0f,height:0f,view_range:0.78f,background:-1324671454,shadow:1b,see_through:0b,line_width:220,brightness:{block:15,sky:15},transformation:{translation:[0f,'+str(dy)+'f,0f],scale:['+','.join([str(sc)+'f']*3)+'],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}'
fn('link','tag @s add s65anchor',
 'execute if score #kind s65hud matches 0 run summon minecraft:text_display ~ ~ ~ '+properties(0.80,0.87),
 'execute if score #kind s65hud matches 1 run summon minecraft:text_display ~ ~ ~ '+properties(0.34,1.04),
 'execute as @e[type=minecraft:text_display,tag=s65new,distance=..0.1,limit=1,sort=nearest] run ride @s mount @e[type=#shunit:units,tag=s65anchor,distance=..2,limit=1,sort=nearest]',
 'tag @e[type=minecraft:text_display,tag=s65new,distance=..4] remove s65new',
 'tag @s remove s65anchor')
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
with zipfile.ZipFile(root/'sh651-unit-bars.zip','w',zipfile.ZIP_DEFLATED) as z:
 for path,data in pack.items():z.writestr(path,data.encode('utf8'))
print(len(pack),'entries',hashlib.sha256((root/'sh651-unit-bars.zip').read_bytes()).hexdigest())
