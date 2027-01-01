import zipfile,sys,hashlib,json
from pathlib import Path
p=Path(__file__).resolve().parent
old=zipfile.ZipFile(p.parents[1]/'army/build/libs/shanghai-army-0.1.1.jar')
new=zipfile.ZipFile(sys.argv[1])
dest=p/'Jiangchao-Front-4.0.jar'
with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED) as out:
 for n in old.namelist():
  if n.endswith('.class') or n.endswith('/'):continue
  data=old.read(n)
  if n=='fabric.mod.json':
   j=json.loads(data);j.update(name='Jiangchao | Twin Fronts',version="4.0.0")
   j['entrypoints']['client'].insert(0,'jiangchao.Kit');j['mixins'].append('jcoptics.mixins.json')
   j['entrypoints']['main'].append('cn.shanghai.army.front.Front');j['entrypoints']['client'].append('cn.shanghai.army.front.Board')
   data=json.dumps(j,indent=2)
  out.writestr(n,data)
 for n in new.namelist():
  if n.endswith('.class'):out.writestr(n,new.read(n))
 opt=zipfile.ZipFile(p.parent/'optics/build/Jiangchao-Optics-2.0.jar')
 for n in opt.namelist():
  if n.startswith('assets/') or n=='jcoptics.mixins.json':out.writestr(n,opt.read(n))
 out.writestr('assets/jiangchao/textures/optic4.png',opt.read('assets/jiangchao/textures/optic1.png'))
 out.write(p/'arsenal.mesh','arsenal.mesh')
 for f in (p/'opt-bin').rglob('*.class'):out.write(f,f.relative_to(p/'opt-bin'))
print(dest.stat().st_size,hashlib.sha256(dest.read_bytes()).hexdigest())
