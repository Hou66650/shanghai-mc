from pathlib import Path
import sys,json,zipfile
p=Path(__file__).resolve().parent
d=Path(sys.argv[1])/'datapacks'
z=zipfile.ZipFile(d/'jiangchao-open.zip')
u=zipfile.ZipFile(d/'zz-sh651-impact.zip')
out=zipfile.ZipFile(p/'jc3-front.zip','w',zipfile.ZIP_DEFLATED)
out.writestr('pack.mcmeta',json.dumps(dict(pack=dict(pack_format=15,description='Jiangchao | Twin fronts 3.0'))))
def path(k):return 'data/'+k.replace(':','/functions/')+'.mcfunction'
def get(k):return (u if k.startswith('shunit') else z).read(path(k)).decode('utf8')
def put(k,t):out.writestr(path(k),t.strip()+'\n')
put('jc:second',get('jc:second').replace('as @a[tag=jc_here] unless entity','as @a[tag=jc_here,tag=!jc3] unless entity'))
spawn='\n'.join(x.replace('team=jc','tag=!jc3,team=jc') for x in get('jc:spawn').splitlines())
for team,x,yaw in [('R',13921,-78),('B',14239,78)]:
 spawn+=f'\nexecute if entity @s[tag=jc3,team=jc{team}] run tp @s {x}.5 13 -2830.5 {yaw} 0'
spawn+='\nexecute if entity @s[tag=jc3] run title @s title {"text":"江潮  /  双城前线","color":"gold"}\nexecute if entity @s[tag=jc3] run title @s subtitle {"text":"B 指挥面板   ·   F8 重炮   ·   摧毁敌方核心","color":"aqua"}'
put('jc:spawn',spawn)
put('jc:release',get('jc:release')+'\ntag @s remove jc3')
for k in ['point/1','point/2','point/3']:
 if path('jc:'+k) in z.namelist():put('jc:'+k,'\n'.join('execute unless entity @s[tag=jc3] run '+x for x in get('jc:'+k).splitlines() if x and not x.startswith('#')))
put('shunit:init',get('shunit:init').split('execute unless data storage')[0])
put('shunit:scan',get('shunit:scan').replace('type=#shunit:units,','type=#shunit:units,tag=!jc3unit,'))
put('jc3:check','tellraw @s {"text":"JC3 / FRONT · ONLINE","color":"green"}')
out.close()
