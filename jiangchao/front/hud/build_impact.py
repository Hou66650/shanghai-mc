# Shanghai 651 Army HUD. Vanilla datapack 15, Fabric army 0.1.1
import math,json,zipfile,sys,os,hashlib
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

import re
world=Path(os.environ.get("WORLD651",""))
jc=zipfile.ZipFile(world/'datapacks'/'jiangchao-open.zip')
def get(key): return jc.read('data/jc/functions/'+key+'.mcfunction').decode('utf-8').splitlines()
def replace(key,rows): pack['data/jc/functions/'+key+'.mcfunction']='\n'.join(rows)+'\n'
# Local overlay: disable the obsolete one-time commissioning/drill entry points
for k in ['drill','arrive','launch','drive/red','drive/blue','initial','after','snapshot','proof','probe','label']:
 fn(k,'# Commissioning completed. This function has no repeat effects.')
def sound(name,volume,pitch,lim=40):
 return f'playsound minecraft:{name} player @a[distance=..{lim}] ~ ~ ~ {volume} {pitch}'
def part(name,loc='~ ~ ~',size='0 0 0',speed=0,count=1,r=48,force='normal'):
 return f'particle minecraft:{name} {loc} {size} {speed} {count} {force} @a[distance=..{r}]'
def charge(n):return 'execute if score #gun s65hud matches '+str(n)+' run '
def fx(key):return 'function shunit:fx/'+key
def stream(l):
 return [row.replace('function jc:ray2','function jc:ray2') for row in l]
tones=['1 0.26 0.045','0.16 0.72 1','0.93 0.95 1']
# Vanilla MC 1.20.1, coordinates from jc:shoot. No hit past a solid block.
for idx,key in enumerate(('ray','ray2')):
 rows=get(key)
 out=[rows[0],
  'execute if score #ray jcStat matches 1.. if score #units s65hud matches 1 positioned ~-0.80 ~-0.78 ~-0.80 as @e[type=#shunit:units,dx=0,dy=0,dz=0,sort=nearest,limit=1] positioned ~0.60 ~0.56 ~0.60 if entity @s[dx=0,dy=0,dz=0] positioned ~0.20 ~0.22 ~0.20 run function shunit:strike']
 out.extend(rows[1:3])
 if idx:
  out.extend(['execute if score #ray jcStat matches 1.. if score #gun s65hud matches '+str(i)+' run '+part('dust '+color+' '+str(s),r=52) for i,(color,s) in enumerate(zip(tones,(0.66,0.83,0.94)),1)])
 out.extend(rows[-2:])
 replace(key,out)
s=get('shoot')
s.insert(3,'execute store success score #units s65hud if entity @e[type=#shunit:units,distance=..130,limit=1]')
s.insert(3,'scoreboard players operation #gun s65hud = @s jcGun')
replace('shoot',s)
for i,(rgb,amt) in enumerate(zip(tones,(24,52,85)),1):
 g=get('gun/'+str(i))
 g[2]='scoreboard players set #damage jcStat '+str(amt)
 g+=['execute anchored eyes run '+part('dust '+rgb+' 1.06','^-0.26 ^-0.22 ^1.40','0.046 0.04 0.055',0,3+i,r=36)]
 if i==2:g+=['execute anchored eyes run '+part('electric_spark','^-0.26 ^-0.22 ^1.5','0.04 0.04 0.06',0.055,6)]
 if i==3:g+=['execute anchored eyes run '+part('cloud','^-0.26 ^-0.22 ^1.8','0.075 0.062 0.04',0.038,6),sound('entity.firework_rocket.large_blast',0.55,0.7)]
 replace('gun/'+str(i),g)
replace('solid',get('solid')+['execute positioned ^ ^ ^-0.25 run '+part('electric_spark',size='0.05 0.05 0.05',speed=.08,count=5),
 charge(3)+part('poof',size='0.1 0.1 0.1',speed=.046,count=6)])
replace('hit',get('hit')+['execute positioned ~ ~1.2 ~ run '+fx('glow')])
fn('fx/glow',*[charge(i)+part('dust '+v+' 1.1',size='0.2 0.22 0.2',count=7+i*3)for i,v in enumerate(tones,1)])
fn('fx/bounce',part('electric_spark',size='0.07 0.08 0.07',speed=0.115,count=5),sound('block.anvil.place',.24,1.85,22))
fn('fx/hit',fx('glow'),part('crit',size='0.10 0.12 0.10',speed=.28,count=11),
 part('electric_spark',size='0.11 0.13 0.11',speed=.19,count=13),
 part('smoke',size='0.12 0.12 0.12',speed=.036,count=6),
 sound('block.anvil.land',.34,1.48,32),
 charge(1)+part('flame',size='0.08 0.08 0.08',speed=.071,count=6),
 charge(2)+part('soul_fire_flame',size='0.14 0.13 0.14',speed=.066,count=9),
 charge(2)+sound('block.respawn_anchor.charge',.39,1.93),
 charge(3)+part('explosion',count=1),
 charge(3)+sound('entity.firework_rocket.blast',.83,.58))
def ring(col,r,n,y):
 return [part('dust '+col+' 1.38','~%.3f ~%.3f ~%.3f'%(r*math.cos(2*math.pi*i/n),y,r*math.sin(2*math.pi*i/n)),r=48) for i in range(n)]
fn('fx/break',part('explosion',size='0.25 0.2 0.25',count=3),part('large_smoke',size='0.3 0.2 0.3',speed=.08,count=19),
 part('lava',size='0.36 0.22 0.36',count=10),part('electric_spark',size='0.36 0.2 0.36',speed=.24,count=28),
 *ring('1 0.58 0.13',1.37,18,-0.34),sound('entity.generic.explode',1.4,.74),sound('entity.iron_golem.death',.9,.83))
# actual HP lost (post armor); a brief billboard on the affected chassis only
def number(dead):
 num=[{'text':'击毁  ' if dead else '−','bold':True,'color':'#FFD058' if dead else '#FFED9A'},score('#loss','#FFF6CD')]
 return 'summon minecraft:text_display ~ ~2.91 ~ '+""" {Tags:["s65flash"],alignment:"center",billboard:"center",background:0,shadow:1b,see_through:0b,view_range:0.7f,brightness:{block:15,sky:15},text:'""".strip()+js(num)+"'}"
fn('result','execute store result score #end s65hud run data get entity @s Health 1',
 'scoreboard players operation #loss s65hud -= #end s65hud',
 'execute if score #loss s65hud matches 1.. run '+fx('hit'),
 'execute if score #loss s65hud matches ..0 run '+fx('bounce'),
 'execute if score #loss s65hud matches 1.. if score #end s65hud matches 1.. at @s run '+number(False),
 'execute if score #loss s65hud matches 1.. if score #end s65hud matches 0 if entity @s[nbt={Health:0.0f}] run '+fx('break'),
 'execute if score #loss s65hud matches 1.. if score #end s65hud matches 0 at @s run '+number(True))
pack['data/shunit/functions/scan.mcfunction']+='scoreboard players add @e[type=minecraft:text_display,tag=s65flash] s65hud 1\nexecute as @e[type=minecraft:text_display,tag=s65flash] at @s run tp @s ~ ~0.105 ~\nkill @e[type=minecraft:text_display,tag=s65flash,scores={s65hud=4..}]\n'
# Vanilla player attribution triggers ArmyRelations (same owner + allied players are protected).
aim=['scoreboard players set #ray jcStat 0','execute store result score #loss s65hud run data get entity @s Health 1']
for cat,amounts in [(soldier,(110,192,250)),(tank,(320,680,1200))]:
 for i,amt in enumerate(amounts,1):
  aim.append(f'execute if score #gun s65hud matches {i} if entity @s[type={cat}] run damage @s {amt} minecraft:player_attack by @a[tag=jc_firing,limit=1]')
aim.append('function shunit:result')
fn('strike',*aim)

# Boost the separate item-based pulse weapons only on confirmed army hits.
# Let the vanilla invulnerability window turn this second call into a delta, never a second full hit.
meta('data/shunit/advancements/impact.json',{'criteria':{'landed':{'trigger':'minecraft:player_hurt_entity','conditions':{
 'player':{'equipment':{'mainhand':{'items':['shanghai_army:pulse_rifle','shanghai_army:arc_cannon']}}},
 'entity':{'type':'#shunit:units'}}}},'rewards':{'function':'shunit:pulse'}})
fn('pulse',
 'execute unless entity @s[tag=jc_firing] unless entity @s[tag=s65pulse] at @s run function shunit:confirm',
 'advancement revoke @s only shunit:impact')
fn('confirm','tag @s add s65pulse','scoreboard players set #gun s65hud 2',
 'execute if data entity @s SelectedItem{id:"shanghai_army:arc_cannon"} run scoreboard players set #gun s65hud 3',
 'execute as @e[type=#shunit:units,tag=!s65bench,distance=..36,sort=nearest,limit=24,nbt={HurtTime:10s}] at @s run function shunit:owner',
 'tag @s remove s65pulse')
fn('owner','scoreboard players set #from s65hud 0',
 'execute on attacker if entity @s[tag=s65pulse] run scoreboard players set #from s65hud 1',
 'execute if score #from s65hud matches 1 unless score @s s65hud = #recent s65hud run function shunit:boost')
# one additional adjustment per entity in a single damage tick
t="data/shunit/functions/owner.mcfunction"
pack[t]=pack[t].replace('unless score @s s65hud = #recent s65hud','unless entity @s[tag=s65hit]')
pack['data/shunit/functions/scan.mcfunction']+='tag @e[type=#shunit:units,tag=s65hit] remove s65hit\n'
fn('boost','tag @s add s65hit','execute store result score #loss s65hud run data get entity @s Health 1',
 *[f'execute if score #gun s65hud matches {i} if entity @s[type={typ}] run damage @s {v} minecraft:player_attack by @a[tag=s65pulse,limit=1]' for typ,amounts in [(tank,[490,1110]),(soldier,[175,210])] for i,v in enumerate(amounts,2)],'execute positioned ~ ~1 ~ run function shunit:result')
# Check the actual jc:ray in clear space high above the player, never calling jc:shoot or changing their ammo/selected gun.
from uuid import UUID
# The optional fixture uses synthetic test IDs unless explicitly configured.
owner=str(UUID(os.environ.get('JC_TEST_OWNER', '00000000-0000-0000-0000-000000000001')))
other=str(UUID(os.environ.get('JC_TEST_OTHER', '00000000-0000-0000-0000-000000000002')))
assert owner != other
def case(name,who,gun,initial=5000):
 ent='@e[type=shanghai_army:unmanned_vehicle,tag=s65bench,limit=1,sort=nearest,distance=..10]'
 return ['summon shanghai_army:unmanned_vehicle ~ ~-6 ~ {Tags:["s65bench"],NoAI:1b,NoGravity:1b,Silent:1b,DeathLootTable:"minecraft:empty",Health:'+str(initial)+'.0f,ShanghaiArmyOwner:"'+who+'",ShanghaiArmyMode:"HOLD"}',
 'scoreboard players set #gun s65hud '+str(gun),
 'scoreboard players set #ray jcStat 17',
 'scoreboard players set #units s65hud 1',
 'scoreboard players set #loss s65hud -1',
 'function jc:ray',
 'scoreboard players operation #'+name+' s65hud = #loss s65hud',
 'tag '+ent+' remove s65bench',
 'kill @e[type=shanghai_army:unmanned_vehicle,tag=s65fixture,distance=..10,limit=1]']
# Each temporary dummy is removed immediately. All probes run synchronously, without selectors that could target regular units.
rows=['tag @s add jc_firing']
for name,who,gun in [('red',other,1),('cyan',other,2),('white',other,3),('safe',owner,3)]:
 qq=case(name,who,gun)
 qq[0]=qq[0].replace('["s65bench"]','["s65bench","s65fixture"]')
 # Move the spent dummy out of the next probe's line while it runs its vanilla death animation.
 qq[-2:] = ['tp '+qq[-2].split(' ')[1]+' ~3 ~-6 ~3','kill @e[type=shanghai_army:unmanned_vehicle,tag=s65bench,tag=s65fixture,distance=..10]','tag @e[type=shanghai_army:unmanned_vehicle,tag=s65bench,tag=s65fixture,distance=..10] remove s65bench']
 rows+=qq
rows+=['tag @s remove jc_firing','scoreboard players set #ray jcStat 0','data modify storage shunit:qa armorcheck set value 1b',
 'tellraw @s '+js([seg('靶测  赤电 ','gold'),score('#red','white'),seg('   蓝脉 ','aqua'),score('#cyan','white'),seg('   白隼 ','yellow'),score('#white','white'),seg('   友军 ','green'),score('#safe','white')])]
fn('bench',*rows)
fn('test','execute as @a[tag=jc_qa,limit=1] at @s if entity @s[tag=jc_live] unless entity @a[tag=jc_firing] positioned ~ ~40 ~ rotated 0 90 unless entity @a[distance=..12] unless entity @e[type=#shunit:units,distance=..13] if block ~ ~-6 ~ minecraft:air unless data storage shunit:qa armorcheck run function shunit:bench')
if os.environ.get('JC_TEST_OWNER') and os.environ.get('JC_TEST_OTHER'):
 pack['data/shunit/functions/init.mcfunction']+='execute unless data storage shunit:qa armorcheck run schedule function shunit:test 2s replace\n'
# exact low-health termination check
r='data/shunit/functions/result.mcfunction'
pack[r]=pack[r].replace('if score #end s65hud matches 1.. at @s','unless entity @s[nbt={Health:0.0f}] at @s').replace('if score #end s65hud matches 0 at @s','if entity @s[nbt={Health:0.0f}] at @s')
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
with zipfile.ZipFile(root/'zz-sh651-impact.zip','w',zipfile.ZIP_DEFLATED) as z:
 for path,data in pack.items():z.writestr(path,data.encode('utf8'))
print(len(pack),'entries',hashlib.sha256((root/'zz-sh651-impact.zip').read_bytes()).hexdigest())
