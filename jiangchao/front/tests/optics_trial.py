import os,nbtlib as nb,shutil
from pathlib import Path
root=Path(__file__).parent
w=Path(os.environ['WORLD651']); t=w.with_name(w.name+'-QA')
if t.exists(): raise FileExistsError(t)
(t/'region').mkdir(parents=True)
(t/'datapacks').mkdir()
for x in [24,25]:
 for z in [-5,-6]:
  f=w/'region'/f'r.{x}.{z}.mca'
  shutil.copy2(f,t/'region'/f.name)
lev=nb.load(w/'level.dat');d=lev['Data'];p=d['Player']
d['LevelName']=nb.String('JC OPTICS - TEST ONLY')
d['DataPacks']['Enabled']=nb.List[nb.String](['vanilla','file/jiangchao-open.zip'])
d['DataPacks']['Disabled']=nb.List[nb.String]([])
for key,v in [('SpawnX',12629),('SpawnY',13),('SpawnZ',-2836)]:d[key]=nb.Int(v)
d['DayTime']=nb.Long(5800);d['allowCommands']=nb.Byte(1)
d['GameRules']['doDaylightCycle']=nb.String('false')
for key in ['RootVehicle','Tags','ActiveEffects','EnderItems','ShoulderEntityLeft','ShoulderEntityRight']:p.pop(key,None)
p['Pos']=nb.List[nb.Double]([12629.5,13,-2835.5])
p['Rotation']=nb.List[nb.Float]([-90,0])
p['Motion']=nb.List[nb.Double]([0,0,0])
p['Inventory']=nb.List[nb.Compound]([])
p['SelectedItemSlot']=nb.Int(0)
p['playerGameType']=nb.Int(1)
lev.save(t/'level.dat')
shutil.copy2(root.parent/'build/example/datapacks/jiangchao-open.zip',t/'datapacks'/'jiangchao-open.zip')
print('QA created',t.name)
