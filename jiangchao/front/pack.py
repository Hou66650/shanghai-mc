from pathlib import Path
import sys,json,zipfile
p=Path(__file__).resolve().parent
d=Path(sys.argv[1])/'datapacks'
z=zipfile.ZipFile(d/'jiangchao-open.zip')
u=zipfile.ZipFile(d/'zz-sh651-impact.zip')
out=zipfile.ZipFile(p/'jc3-front.zip','w',zipfile.ZIP_DEFLATED)
out.writestr('pack.mcmeta',json.dumps(dict(pack=dict(pack_format=15,description='Jiangchao | Twin fronts 4.0'))))
def path(k):return 'data/'+k.replace(':','/functions/')+'.mcfunction'
def get(k):return (u if k.startswith('shunit') else z).read(path(k)).decode('utf8')
def put(k,t):out.writestr(path(k),t.strip()+'\n')
put('jc:second',get('jc:second').replace('as @a[tag=jc_here] unless entity','as @a[tag=jc_here,tag=!jc3] unless entity'))
spawn='\n'.join(x.replace('team=jc','tag=!jc3,team=jc') for x in get('jc:spawn').splitlines())
for team,x,yaw in [('R',13921,-78),('B',14239,78)]:
 spawn+=f'\nexecute if entity @s[tag=jc3,team=jc{team}] run tp @s {x}.5 13 -2830.5 {yaw} 0'
spawn+='\nexecute if entity @s[tag=jc3] run title @s title {"text":"江潮  /  双城前线","color":"gold"}\nexecute if entity @s[tag=jc3] run title @s subtitle {"text":"B 指挥面板   ·   F8 重炮   ·   摧毁敌方核心","color":"aqua"}'
put('jc:release',get('jc:release')+'\ntag @s remove jc3')
for k in ['point/1','point/2','point/3']:
 if path('jc:'+k) in z.namelist():put('jc:'+k,'\n'.join('execute unless entity @s[tag=jc3] run '+x for x in get('jc:'+k).splitlines() if x and not x.startswith('#')))
put('shunit:init',get('shunit:init').split('execute unless data storage')[0])
put('shunit:scan',get('shunit:scan').replace('type=#shunit:units,','type=#shunit:units,tag=!jc3unit,'))
put('jc3:check','tellraw @s {"text":"JC3 / FRONT · ONLINE","color":"green"}')
# Original arena and this mode share the scoreboard, but not the fourth slot.
put('jc:switch',get('jc:switch').replace('execute if score @s jcGun matches 4..','execute if entity @s[tag=jc3] if score @s jcGun matches 5.. run scoreboard players set @s jcGun 1\nexecute unless entity @s[tag=jc3] if score @s jcGun matches 4..'))
put('jc:fill',get('jc:fill')+'\nexecute if score @s jcGun matches 4 run scoreboard players set @s jcAmmo 100')
put('jc:reload',get('jc:reload')+'\nexecute if score @s jcGun matches 4 run scoreboard players set @s jcReload 54')
put('jc:cmd','execute if entity @s[tag=jc3,scores={jc=5,jcDown=0,jcGun=4,jcAmmo=0..99,jcReload=0}] if data entity @s SelectedItem.tag.JcDemo run function jc:reload\n'+get('jc:cmd'))
put('jc:active',get('jc:active').replace('function jc:display','execute if entity @s[tag=jc3,scores={jcShow=1,jcGun=4}] unless data entity @s SelectedItem{tag:{JcType:4}} run item modify entity @s weapon.mainhand jc:equip4\nfunction jc:display'))
out.writestr('data/jc/item_modifiers/equip4.json',json.dumps({'function':'minecraft:set_nbt','tag':'{JcType:4,CustomModelData:65111}'}))
put('jc:hud',get('jc:hud')+'\nexecute if entity @s[tag=jc3,scores={jcGun=4}] run function jc:hud/3_4')
put('jc:hud/3_4',get('jc:hud/3_1').replace('赤电','疾风').replace('连发枪','机枪').replace('/24','/100'))
shot=u.read(path('jc:shoot')).decode()
put('jc:shoot',shot.replace('execute anchored eyes positioned','execute if entity @s[tag=jc3] run tag @s add front_shot\nexecute if score @s jcGun matches 4 run scoreboard players set @s jcCD 2\nexecute unless entity @s[tag=jc3] anchored eyes positioned'))
put('jc:down',get('jc:down')+'\nexecute if entity @s[tag=jc3] run scoreboard players set @s jcDown 100\nexecute if entity @s[tag=jc3] run scoreboard players set @s jcSafe 100')
recover=get('jc:recover')
for i in range(5,0,-1):
 recover+=f'\nexecute if entity @s[tag=jc3,scores={{jcDown={(i-1)*20+1}..{i*20}}}] run title @s actionbar {{"text":"返回基地  /  {i} 秒","color":"gold"}}'
put('jc:recover',recover)
put('jc:spawn',spawn.replace("双城前线","风暴前线").replace("摧毁敌方核心","潜行＋左键切换机枪"))
out.close()
