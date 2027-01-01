from pathlib import Path
import json,zipfile,hashlib
root=Path(__file__).parent
f=root/'Jiangchao-Optics-2.0.jar'
classes=['Action','Keys','Camera','Hands','Items','Hud']
with zipfile.ZipFile(f,'w',8,compresslevel=9) as z:
 z.writestr('fabric.mod.json',json.dumps({'schemaVersion':1,'id':'jcoptics','version':'2.0.0','name':'Jiangchao Optics','environment':'client','entrypoints':{'client':['jiangchao.Kit']},'mixins':['jcoptics.mixins.json'],'depends':{'minecraft':'1.20.1','fabricloader':'>=0.16.0','fabric-api':'*'}}))
 z.writestr('jcoptics.mixins.json',json.dumps({'required':True,'minVersion':'0.8','package':'jiangchao.mix','compatibilityLevel':'JAVA_17','client':classes,'injectors':{'defaultRequire':1}}))
 z.write(root/'arsenal.mesh','arsenal.mesh')
 for p in (root/'bin/jiangchao').rglob('*.class'):z.write(p,p.relative_to(root/'bin').as_posix())
 for p in (root/'assets').rglob('*'):
  if p.is_file():z.write(p,p.relative_to(root).as_posix())
with zipfile.ZipFile(f) as z:
 assert not z.testzip()
 for i in classes:assert 'jiangchao/mix/'+i+'.class' in z.namelist()
 audio=json.loads(z.read('assets/jiangchao/sounds.json'))
 for name,v in audio.items():
  for k in v['sounds']:assert 'assets/jiangchao/sounds/'+k.split(':')[1]+'.ogg' in z.namelist()
 with zipfile.ZipFile(root/'jiangchao.zip') as data:
  from re import findall
  fns='\n'.join(data.read(p).decode() for p in data.namelist() if p.endswith('mcfunction'))
  assert set(findall(r'playsound jiangchao:(\w+)',fns))==set(audio)
  assert 'summon minecraft:block_display' not in fns and 'summon text_display' in fns
print(f.name,f.stat().st_size,hashlib.sha256(f.read_bytes()).hexdigest())