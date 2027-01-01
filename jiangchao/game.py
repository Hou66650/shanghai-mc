from pathlib import Path
import zipfile,json,re
ROOT=Path(__file__).parent
files={}
def js(o):return json.dumps(o,ensure_ascii=False,separators=(',',':'))
def obj(key,data):files[key]=js(data)
def func(name,*lines):
 data='\n'.join(lines).strip()+'\n'
 files['data/jc/functions/'+name+'.mcfunction']=data
def msg(s,color='aqua'):
 return js({'text':s,'color':color})
def btn(s,cmd,c):
 return {'text':s,'color':c,'bold':True,'clickEvent':{'action':'run_command','value':'/trigger jc set '+str(cmd)},'hoverEvent':{'action':'show_text','contents':{'text':'点击执行 /trigger jc set '+str(cmd)}}}
def score(name,key='jcStat'):return {'score':{'name':name,'objective':key}}
def text(s,c):return {'text':s,'color':c}
maps={
 1:('A   指挥堡',-122,-57,122,-57,-142,142,-151,37),
 2:('B   集装箱港',-4,316,178,316,-25,199,244,388),
 3:('C   航空机库',-171,-276,171,-276,-189,189,-304,-232)}
weapons={1:('赤电 · 连发枪',24,18,4,32,134,'orange',1.33),2:('蓝脉 · 脉冲枪',12,35,9,39,185,'aqua',.93),3:('白隼 · 精确枪',5,65,19,52,250,'white',.62)}
obj('pack.mcmeta',{'pack':{'pack_format':15,'description':'江潮 · 联机演习岛  |  1.20.1'}})
for k in ['load','tick']:obj(f'data/minecraft/tags/functions/{k}.json',{'values':['jc:'+k]})
obj('data/jc/tags/blocks/pass.json',{'values':['minecraft:'+s for s in ['air','cave_air','void_air','light','water','grass','tall_grass','ladder','vine','structure_void']]})
obj('data/jc/predicates/mounted.json',{'condition':'minecraft:entity_properties','entity':'this','predicate':{'vehicle':{}}})
obj('data/jc/predicates/crouch.json',{'condition':'minecraft:entity_properties','entity':'this','predicate':{'flags':{'is_sneaking':True}}})
names='jcStat jcHP jcMap jcID jcSafe jcGun jcAmmo jcCD jcReload jcDown jcFX jcSwitch jcPts jcDirty jcTour jcShow jcMode jcPrev'.split()
roles=[('R','red','红'),('B','blue','蓝')]
func('init',*[f'scoreboard objectives add {s} dummy' for s in names],
 'scoreboard objectives add jc trigger','scoreboard objectives add jcUse minecraft.used:minecraft.carrot_on_a_stick',
 'scoreboard objectives add jcOut minecraft.custom:minecraft.leave_game',
 *[f'team add jc{t} "{lab}队"' for t,c,lab in roles],
 *[f'team modify jc{t} color {c}' for t,c,lab in roles],
 *[f'team modify jc{t} friendlyFire false' for t,c,lab in roles],
 *[f'team modify jc{t} collisionRule never' for t,c,lab in roles],
 *[f'scoreboard players set #{t}{i} jcStat 0' for i in maps for t,_,_ in roles],
 'scoreboard players set #next jcID 0','scoreboard players set #clock jcStat 0',
 'data modify storage jc:state ready set value 1b')
func('load','execute unless data storage jc:state ready run function jc:init','scoreboard players enable @a jc')
ui=['tellraw @s '+msg('━━━━  江潮  /  联机演习岛  ━━━━','gold'),
 'tellraw @s '+msg('下车后留一个空快捷栏。选择同一张图的不同队伍。','gray')]
for i,(name,*_) in maps.items():
 ui+=['tellraw @s '+js(['',text(name+'   ','white'),btn('［红队］',i*10+1,'red'),text('  ','gray'),btn('［蓝队］',i*10+2,'aqua')])]
ui+=['tellraw @s '+js(['',btn('［自由参观］',8,'green'),btn('［退出回上海站］',9,'yellow')]),
 'tellraw @s '+msg('选中配发的模拟枪，按住右键开火。潜行＋右键切枪。','white'),
 'tellraw @s '+msg('100 HP  ·  自动换弹  ·  2 秒重生  ·  每图先得 10 分胜','gray'),
 'tellraw @s '+msg('随时输入 /trigger jc 打开此菜单。','aqua')]
func('menu',*ui)
func('invite','tellraw @a '+js(['',text('江潮演习岛已开放   ','gold'),btn('［选地图和队伍］',1,'aqua'),text('   /trigger jc','gray')]))
func('tick',
 'scoreboard players add #clock jcStat 1',
 'execute if score #clock jcStat matches 20.. run function jc:second',
 'execute as @a[scores={jc=1..}] at @s run function jc:cmd',
 'execute as @a[scores={jc=..-1}] run scoreboard players set @s jc 0',
 'scoreboard players enable @a jc',
 'execute as @a[tag=jc_here,scores={jcOut=1..}] at @s run function jc:leave',
 'execute as @a[tag=jc_live] at @s run function jc:player',
 'execute if entity @e[type=minecraft:block_display,tag=jc_fx,limit=1] run function jc:clean',
 'execute if entity @e[type=minecraft:text_display,tag=jc_label,limit=1] run function jc:cleanlabel')
func('second','scoreboard players set #clock jcStat 0',
 'execute as @a[tag=jc_here] unless entity @s[x=12288,y=-15,z=-3072,dx=1023,dy=260,dz=1023] run function jc:release',
 'execute as @a[tag=jc_here] run effect give @s resistance 3 4 true',
 'execute as @a[tag=jc_here] run effect give @s saturation 2 0 true',
 'execute as @a[tag=jc_here] run effect give @s night_vision 13 0 true',
 'execute as @a[tag=jc_here,tag=!jc_live] run title @s actionbar '+msg('江潮基地   ·   /trigger jc 选队   ·   /trigger jc set 9 回上海站','aqua'),
 *[f'execute unless entity @a[tag=jc_live,scores={{jcMap={i}}}] run scoreboard players set #{t}{i} jcStat 0' for i in maps for t,_,_ in roles],
 'execute positioned 12800 13 -2560 as @e[type=item,distance=..740,nbt={Item:{id:"minecraft:carrot_on_a_stick",tag:{JcDemo:1b}}}] run kill @s')
func('cmd','execute if score @s jc matches 1 run function jc:menu',
 'execute if score @s jc matches 9 if entity @s[tag=!jc_here] run tellraw @s '+msg('你未进入演习岛。','gray'),
 'execute if score @s jc matches 9 if entity @s[tag=jc_here] run function jc:leave',
 'execute if score @s jc matches 8 run function jc:request',
 *[f'execute if score @s jc matches {i}1..{i}2 run function jc:request' for i in maps],
 'scoreboard players set @s jc 0')
func('request','scoreboard players set @s jcTour 0',
 'execute if entity @s[tag=jc_here] run tellraw @s '+msg('已经在岛上。换队或换图前，请先 /trigger jc set 9 退出。','yellow'),
 'execute if entity @s[tag=!jc_here] if predicate jc:mounted run tellraw @s '+msg('请先下车或下船，再打开菜单。','yellow'),
 'execute if entity @s[tag=!jc_here] unless predicate jc:mounted if entity @s[team=] unless entity @s[gamemode=spectator] if dimension minecraft:overworld run scoreboard players set @s jcTour 1',
 'execute if entity @s[tag=!jc_here] if entity @s[team=!] run tellraw @s '+msg('请先从原队伍退出，以保留原队伍配置。','yellow'),
 'execute if score @s jcTour matches 1 if score @s jc matches 8 run function jc:visit',
 'execute if score @s jcTour matches 1 if score @s jc matches 11.. run function jc:checkslot')
func('checkslot','scoreboard players set @s jcFX 0',
 *[f'execute unless data entity @s Inventory[{{Slot:{i}b}}] run scoreboard players set @s jcFX 1' for i in range(9)],
 'execute if score @s jcFX matches 0 run tellraw @s '+msg('需要一个空快捷栏才可领枪，请整理后再选队。','yellow'),
 'execute if score @s jcFX matches 1 run function jc:join')
func('common','scoreboard players set @s jcMode 0',
 'execute if entity @s[gamemode=creative] run scoreboard players set @s jcMode 1',
 'execute if entity @s[gamemode=adventure] run scoreboard players set @s jcMode 2',
 'scoreboard players set @s jcOut 0','tag @s add jc_here','gamemode adventure @s',
 'effect give @s resistance 4 4 true','effect give @s night_vision 13 0 true')
func('visit','function jc:common','tp @s 12800.5 13 -2417.5 180 0','title @s title '+msg('江潮  ·  基地参观','gold'),
 'tellraw @s '+msg('你在指挥大厅南门。向北为 A 场和机场，向南为 B 场，西南侧为军港。/trigger jc set 9 返回上海站。'))
gun="""minecraft:carrot_on_a_stick{JcDemo:1b,Unbreakable:1b,HideFlags:7,CustomModelData:65108,display:{Name:'{"text":"江潮  /  模拟枪","color":"aqua","italic":false}',Lore:['{"text":"右键开火  ·  潜行右键切枪","color":"yellow","italic":false}']}}"""
func('join','function jc:common','tag @s add jc_live',
 'scoreboard players add #next jcID 1','scoreboard players operation @s jcID = #next jcID',
 'scoreboard players set @s jcPts 0','scoreboard players set @s jcGun 1',
 'scoreboard players set @s jcFX 0','scoreboard players set @s jcPrev -1','scoreboard players set @s jcShow 0',
 *[f'execute if score @s jc matches {i}1..{i}2 run scoreboard players set @s jcMap {i}' for i in maps],
 *[f'execute if score @s jc matches {i}{v} run team join jc{t} @s' for i in maps for v,(t,c,lab) in enumerate(roles,1)],
 'give @s '+gun+' 1','function jc:spawn',
 'tellraw @s '+msg('选中快捷栏的「江潮 / 模拟枪」  ·  右键开火  ·  潜行右键换枪  ·  自动装填','yellow'),
 'tellraw @s '+msg('队友免伤，重生后短暂无敌，主动射击解除保护。/trigger jc set 9 退出。','gray'),
 'execute at @s run playsound minecraft:block.beacon.activate player @s ~ ~ ~ 0.7 1.5')
func('spawn',*[f'scoreboard players set @s {s} {v}' for s,v in [('jcDown',0),('jcSafe',60),('jcHP',100),('jcCD',6),('jcSwitch',0),('jcReload',0),('jcUse',0),('jcDirty',1)]],
 'function jc:fill',
 *[f'execute if entity @s[team=jc{t},scores={{jcMap={i}}}] run tp @s {12800.5+x} 13 {-2559.5+z} {yaw} 0' for i,(name,x1,z1,x2,z2,*_) in maps.items() for t,x,z,yaw in [('R',x1,z1,-90),('B',x2,z2,90)]],
 'title @s times 4 25 6',
 *[f'execute if entity @s[team=jc{t},scores={{jcMap={i}}}] run title @s title '+msg(name+'   /   '+lab+'队','red' if t=='R' else 'aqua') for i,(name,*_) in maps.items() for t,c,lab in roles])
func('release','execute if entity @s[tag=jc_live] run clear @s minecraft:carrot_on_a_stick{JcDemo:1b}',
 'execute if entity @s[tag=jc_live] run team leave @s',
 'tag @s remove jc_live','tag @s remove jc_here','tag @s remove jc_firing',
 'execute if score @s jcMode matches 1 run gamemode creative @s',
 'execute if score @s jcMode matches 0 run gamemode survival @s',
 'scoreboard players set @s jcOut 0','scoreboard players set @s jcUse 0','scoreboard players set @s jcMap 0',
 'effect clear @s minecraft:night_vision','title @s clear')
func('leave','function jc:release','tp @s -1116.5 1 -1034.5 180 -10','tellraw @s '+msg('已退出演习，返回上海站。'))
# The firing player is the executor throughout the ray, except the call on a hit.
func('player',
 *[f'execute if score @s {key} matches 1.. run scoreboard players remove @s {key} 1' for key in ['jcSafe','jcCD','jcSwitch','jcReload']],
 'execute if score @s jcReload matches 1 run function jc:refill',
 'execute if score @s jcDown matches 1.. run function jc:recover',
 'execute if score @s jcDown matches 0 at @s run function jc:active',
 'scoreboard players set @s jcUse 0',
 'execute if score #clock jcStat matches 0 run function jc:bounds')
func('bounds',
 *[f'execute if score @s jcMap matches {i} unless entity @s[x={12800+x1},y=1,z={-2560+z1},dx={x2-x1},dy=78,dz={z2-z1}] run function jc:spawn' for i,(_,a,b,c,d,x1,x2,z1,z2) in maps.items()],
 'execute unless data entity @s Inventory[{tag:{JcDemo:1b}}] run function jc:recoveritem')
func('recoveritem','scoreboard players set @s jcFX 0',
 *[f'execute unless data entity @s Inventory[{{Slot:{i}b}}] run scoreboard players set @s jcFX 1' for i in range(9)],
 'execute if score @s jcFX matches 1 run give @s '+gun+' 1',
 'scoreboard players set @s jcFX 0')
func('active',
 'scoreboard players set @s jcShow 0',
 'execute if data entity @s SelectedItem.tag.JcDemo run scoreboard players set @s jcShow 1',
 'execute if entity @s[scores={jcUse=1..,jcShow=1,jcSwitch=0}] if predicate jc:crouch run function jc:switch',
 'execute if entity @s[scores={jcUse=1..,jcShow=1,jcAmmo=1..,jcCD=0,jcReload=0}] unless predicate jc:crouch run function jc:shoot',
 'execute if score @s jcAmmo matches 0 if score @s jcReload matches 0 run function jc:reload',
 'function jc:display',
 'execute if score @s jcShow matches 1 run function jc:hud',
 'execute if score @s jcShow matches 0 run title @s actionbar '+js(['',score('@s','jcHP'),text(' HP   ·   选中「江潮 / 模拟枪」   ·   /trigger jc set 9 退出','yellow')]))
func('recover','scoreboard players remove @s jcDown 1',
 'title @s actionbar '+msg('已被标记  ·  即将返回本队出生点','red'),
 'execute if score @s jcDown matches 0 run function jc:spawn')
func('switch','scoreboard players add @s jcGun 1','execute if score @s jcGun matches 4.. run scoreboard players set @s jcGun 1',
 'scoreboard players set @s jcSwitch 12','scoreboard players set @s jcCD 12',
 'scoreboard players set @s jcAmmo 0','scoreboard players set @s jcReload 9',
 'scoreboard players set @s jcDirty 1',
 'playsound minecraft:item.armor.equip_iron player @s ~ ~ ~ 0.7 1.2')
func('fill',*[f'execute if score @s jcGun matches {i} run scoreboard players set @s jcAmmo {w[1]}' for i,w in weapons.items()])
func('refill','function jc:fill','playsound minecraft:item.crossbow.loading_end player @s ~ ~ ~ 0.7 1.5')
func('reload',*[f'execute if score @s jcGun matches {i} run scoreboard players set @s jcReload {w[4]}' for i,w in weapons.items()],
 'playsound minecraft:item.crossbow.loading_start player @s ~ ~ ~ 0.7 1.1')
func('shoot','scoreboard players set @s jcSafe 0','scoreboard players remove @s jcAmmo 1',
 'scoreboard players operation #map jcStat = @s jcMap','tag @s add jc_firing',
 *[f'execute if score @s jcGun matches {i} run function jc:gun/{i}' for i in weapons],
 'execute anchored eyes positioned ^ ^ ^0.24 anchored feet run function jc:ray',
 'tag @s remove jc_firing')
for i,(name,clip,hit,cd,load,dist,color,pitch) in weapons.items():
 func(f'gun/{i}',f'scoreboard players set @s jcCD {cd}',f'scoreboard players set #ray jcStat {dist}',
  f'scoreboard players set #damage jcStat {hit}',
  f'playsound minecraft:entity.firework_rocket.blast player @a[distance=..52] ~ ~ ~ 0.85 {pitch}',
  f'playsound minecraft:item.crossbow.shoot player @a[distance=..42] ~ ~ ~ 0.9 {pitch}',
  'execute anchored eyes run particle minecraft:flame ^-0.26 ^-0.22 ^1.25 0.02 0.02 0.02 0.012 4 force @a[distance=..44]',
  'execute anchored eyes run particle minecraft:smoke ^-0.26 ^-0.22 ^1.25 0.05 0.05 0.05 0.008 3 normal @a[distance=..44]')
func('ray',
 'execute unless block ~ ~ ~ #jc:pass run function jc:solid',
 *[f'execute if score #ray jcStat matches 1.. if entity @s[team=jc{t}] positioned ~-0.83 ~-0.83 ~-0.83 as @a[tag=jc_live,team=jc{enemy},scores={{jcDown=0,jcSafe=0}},dx=0,dy=0,dz=0,limit=1,sort=nearest] positioned ~0.66 ~0.66 ~0.66 if entity @s[dx=0,dy=0,dz=0] if score @s jcMap = #map jcStat at @s run function jc:hit' for t,enemy in [('R','B'),('B','R')]],
 'scoreboard players remove #ray jcStat 1',
 'execute if score #ray jcStat matches 1.. positioned ^ ^ ^0.50 run function jc:ray2')
func('ray2',
 'execute unless block ~ ~ ~ #jc:pass run function jc:solid',
 *[f'execute if score #ray jcStat matches 1.. if entity @s[team=jc{t}] positioned ~-0.83 ~-0.83 ~-0.83 as @a[tag=jc_live,team=jc{enemy},scores={{jcDown=0,jcSafe=0}},dx=0,dy=0,dz=0,limit=1,sort=nearest] positioned ~0.66 ~0.66 ~0.66 if entity @s[dx=0,dy=0,dz=0] if score @s jcMap = #map jcStat at @s run function jc:hit' for t,enemy in [('R','B'),('B','R')]],
 'execute if score #ray jcStat matches 1.. run particle minecraft:dust 1.0 0.62 0.22 0.48 ~ ~ ~ 0 0 0 0 1 normal @a[distance=..48]',
 'scoreboard players remove #ray jcStat 1',
 'execute if score #ray jcStat matches 1.. positioned ^ ^ ^0.50 run function jc:ray')
func('solid','scoreboard players set #ray jcStat 0',
 'particle minecraft:crit ~ ~ ~ 0.1 0.1 0.1 0.05 4 normal @a[distance=..40]',
 'execute if block ~ ~ ~ minecraft:target run title @s actionbar '+msg('试射命中','green'),
 'execute if block ~ ~ ~ minecraft:target at @s run playsound minecraft:block.note_block.bell player @s ~ ~ ~ 0.6 1.5')
func('hit','scoreboard players set #ray jcStat 0',
 'scoreboard players operation @s jcHP -= #damage jcStat',
 'scoreboard players set @s jcDirty 1',
 'playsound minecraft:block.amethyst_block.hit player @s ~ ~ ~ 1 0.8',
 'execute as @a[tag=jc_firing,limit=1] at @s run playsound minecraft:entity.arrow.hit_player player @s ~ ~ ~ 0.8 1.35',
 'particle minecraft:electric_spark ~ ~1.3 ~ 0.25 0.32 0.25 0.06 12 normal @a[distance=..48]',
 'execute if score @s jcHP matches ..0 run function jc:down')
func('down','scoreboard players set @s jcHP 0','scoreboard players set @s jcDown 40',
 'scoreboard players set @s jcSafe 40',
 'title @s title '+msg('已被标记','red'),
 'scoreboard players add @a[tag=jc_firing,limit=1] jcPts 1',
 *[f'execute if score @s jcMap matches {i} run function jc:point/{i}' for i in maps])
for i in maps:
 crowd=f'@a[tag=jc_live,scores={{jcMap={i}}}]'
 func(f'point/{i}',*[f'execute if entity @a[tag=jc_firing,team=jc{t}] run scoreboard players add #{t}{i} jcStat 1' for t,c,lab in roles],
  f'tellraw {crowd} '+js(['',{'selector':'@a[tag=jc_firing,limit=1]'},text(' 标记了 ','gold'),{'selector':'@s'},text('   红 ','red'),score(f'#R{i}'),text('  /  蓝 ','aqua'),score(f'#B{i}')]),
  *[f'execute if score #{t}{i} jcStat matches 10.. run function jc:win/{i}{t.lower()}' for t,c,lab in roles])
 for t,c,lab in roles:
  func(f'win/{i}{t.lower()}',f'title {crowd} times 5 50 6',f'title {crowd} title '+msg(lab+'队胜利','red' if t=='R' else 'aqua'),
   f'execute as {crowd} at @s run playsound minecraft:ui.toast.challenge_complete player @s ~ ~ ~ 0.5 1.4',
   f'scoreboard players set {crowd} jcDown 70',f'scoreboard players set {crowd} jcSafe 70',
   f'scoreboard players set {crowd} jcHP 100',f'scoreboard players set {crowd} jcPts 0',
   f'scoreboard players set #R{i} jcStat 0',f'scoreboard players set #B{i} jcStat 0')
# HUD score bar with health, clip, team score, cooldown.
def bar(k):
 return [text('▌'*k,'green' if k>5 else 'yellow' if k>2 else 'red'),text('▌'*(10-k),'dark_gray')]
def hud(gun,mp,k,loading):
 name,clip,*other=weapons[gun]
 return js(['',*bar(k),text(' ','white'),score('@s','jcHP'),text(' HP   ','gray'),text(name,other[-2] if other[-2]!='orange' else 'gold'),
  *([text('   装填中…','yellow')] if loading else [text('  ','gray'),score('@s','jcAmmo'),text('/'+str(clip),'gray')]),
  text('    红 ','red'),score(f'#R{mp}'),text('  /  蓝 ','aqua'),score(f'#B{mp}')])
func('hud',*[f'execute if entity @s[scores={{jcMap={mp},jcGun={g}}}] run function jc:hud/{mp}_{g}' for mp in maps for g in weapons])
for mp in maps:
 for g in weapons:
  func(f'hud/{mp}_{g}',*[f'execute if score @s jcHP matches {k*10-9}..{k*10} if score @s jcReload matches {"1.." if r else "0"} run title @s actionbar '+hud(g,mp,k,r) for k in range(1,11) for r in (0,1)])
# Vanilla display entities form a small 3D prop and a floating health gauge.
for kind,tag,fn in [('block_display','jc_fx','clean'),('text_display','jc_label','cleanlabel')]:
 sel=f'@e[type={kind},tag={tag}]'
 func(fn,f'scoreboard players add {sel} jcFX 1',f'kill @e[type={kind},tag={tag},scores={{jcFX=8..}}]')
func('display',
 'scoreboard players operation #now jcID = @s jcID',
 'scoreboard players set #seen jcFX 0',
 'scoreboard players set #label jcFX 0',
 'execute unless score @s jcPrev = @s jcGun run scoreboard players set @s jcDirty 1',
 'execute if score @s jcDirty matches 1 run function jc:redo',
 'execute if score @s jcShow matches 1 anchored eyes positioned ^-0.27 ^-0.26 ^0.40 anchored feet as @e[type=block_display,tag=jc_fx,distance=..14] if score @s jcID = #now jcID run function jc:movegun',
 'execute if score @s jcShow matches 1 if score #seen jcFX matches 0 anchored eyes positioned ^-0.27 ^-0.26 ^0.40 anchored feet run function jc:model',
 'execute positioned ~ ~2.58 ~ as @e[type=text_display,tag=jc_label,distance=..14] if score @s jcID = #now jcID run function jc:movelabel',
 'execute if score #label jcFX matches 0 run function jc:gauge')
func('redo',
 'execute as @e[type=text_display,tag=jc_label,distance=..14] if score @s jcID = #now jcID run kill @s',
 'execute unless score @s jcPrev = @s jcGun as @e[type=block_display,tag=jc_fx,distance=..14] if score @s jcID = #now jcID run kill @s',
 'scoreboard players operation @s jcPrev = @s jcGun','scoreboard players set @s jcDirty 0')
func('movegun','tp @s ~ ~ ~ ~ ~','scoreboard players set @s jcFX 0','scoreboard players set #seen jcFX 1')
func('movelabel','tp @s ~ ~ ~','scoreboard players set @s jcFX 0','scoreboard players set #label jcFX 1')
def part(b,x,y,z,dx,dy,dz):
 v=lambda arr:'['+','.join(str(a)+'f' for a in arr)+']'
 return 'summon minecraft:block_display ~ ~ ~ {Tags:["jc_fx","jc_fresh"],view_range:0.7f,shadow_radius:0f,block_state:{Name:"minecraft:'+b+'"},transformation:{translation:'+v([x,y,z])+',scale:'+v([dx,dy,dz])+',left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}'
for g,band in enumerate(['orange_concrete','light_blue_concrete','quartz_block'],1):
 length=[.31,.45,.66][g-1]
 func(f'prop/{g}',
  part('gray_concrete',-.067,-.062,-.24,.134,.125,.58),
  part('black_concrete',-.042,-.032,.30,.084,.076,length),
  part(band,-.076,-.069,.065,.152,.146,.15),
  part('black_concrete',-.05,-.25,-.1,.10,.20,.116),
  part('black_concrete',-.048,.07,-.155,.096,.093,.31 if g==3 else .09),
  part('cyan_stained_glass' if g==2 else 'yellow_concrete',-.034,.079,-.171,.068,.067,.022),
  part(band,-.06,-.049,.26+length,.12,.11,.062))
func('model',*[f'execute if score @s jcGun matches {i} run function jc:prop/{i}' for i in weapons],
 'execute as @e[type=block_display,tag=jc_fresh,distance=..1] run scoreboard players operation @s jcID = #now jcID',
 'execute as @e[type=block_display,tag=jc_fresh,distance=..1] run function jc:movegun',
 'tag @e[type=block_display,tag=jc_fresh,distance=..1] remove jc_fresh')
gauge=[]
for k in range(1,11):
 for t,c,lab in roles:
  s=js(['',text(lab+'  ','red' if t=='R' else 'aqua'),*bar(k)])
  gauge.append(f'execute if entity @s[team=jc{t},scores={{jcHP={k*10-9}..{k*10}}}] run summon text_display ~ ~2.58 ~ '+'''{Tags:["jc_label","jc_new"],text:'%s',billboard:"center",background:1107296256,shadow:1b,view_range:0.8f,transformation:{scale:[0.65f,0.65f,0.65f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}'''%s)
func('gauge',*gauge,'execute as @e[type=text_display,tag=jc_new,distance=..4] run scoreboard players operation @s jcID = #now jcID','tag @e[type=text_display,tag=jc_new,distance=..4] remove jc_new')
func('check','execute if data storage jc:state ready run tellraw @s '+msg('JC / 已加载  ·  3 张对抗地图  ·  /trigger jc','green'))
# Idle overhead and replay validation
for key,data in files.items():
 if key.endswith('.mcfunction'):
  for link in re.findall(r'function jc:([a-z0-9_/]+)',data):
   assert 'data/jc/functions/'+link+'.mcfunction' in files,link
 else:json.loads(data)
with zipfile.ZipFile(ROOT/'jiangchao.zip','w',8) as z:
 for path,data in files.items():z.writestr(path,data)
print(len(files),'files',sum(s.count(chr(10)) for s in files.values()),'lines')
