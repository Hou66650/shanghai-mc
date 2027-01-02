from pathlib import Path
import json
import re
import zipfile

ROOT = Path(__file__).resolve().parent
RES = ROOT / 'src' / 'main' / 'resources'
NS = RES / 'assets' / 'yunhai_hsr'
errors = []
checks = []

json_files = list(RES.rglob('*.json'))
for path in json_files:
    try:
        json.loads(path.read_text(encoding='utf-8'))
    except Exception as exc:
        errors.append(f'{path.relative_to(ROOT)}: {exc}')
checks.append(f'Parsed {len(json_files)} JSON files')

for blockstate in (NS / 'blockstates').glob('*.json'):
    data = json.loads(blockstate.read_text(encoding='utf-8'))
    for variant in data.get('variants', {}).values():
        model = variant['model']
        namespace, name = model.split(':', 1)
        path = RES / 'assets' / namespace / 'models' / f'{name}.json'
        if not path.exists():
            errors.append(f'Missing model {model} referenced by {blockstate.name}')
checks.append('Resolved all blockstate model references')

# Minecraft only accepts JSON model element coordinates from -16 through 32.
# Oversized bridge and catenary geometry is rendered by block entity renderers.
model_elements = 0
for model_path in (NS / 'models' / 'block').glob('*.json'):
    data = json.loads(model_path.read_text(encoding='utf-8'))
    for index, element in enumerate(data.get('elements', [])):
        model_elements += 1
        for boundary in ('from', 'to'):
            coordinates = element.get(boundary)
            if not isinstance(coordinates, list) or len(coordinates) != 3:
                errors.append(f'{model_path.name} element {index}: invalid {boundary}')
                continue
            if any(not isinstance(value, (int, float)) or not -16 <= value <= 32 for value in coordinates):
                errors.append(f'{model_path.name} element {index}: {boundary}={coordinates} is outside -16..32')
checks.append(f'Validated Minecraft coordinate bounds for {model_elements} block model elements')

for item_model in (NS / 'models' / 'item').glob('*.json'):
    data = json.loads(item_model.read_text(encoding='utf-8'))
    texture = data.get('textures', {}).get('layer0')
    if texture:
        namespace, name = texture.split(':', 1)
        path = RES / 'assets' / namespace / 'textures' / f'{name}.png'
        if not path.exists():
            errors.append(f'Missing texture {texture} referenced by {item_model.name}')
checks.append('Resolved all generated item texture references')

fabric = json.loads((RES / 'fabric.mod.json').read_text(encoding='utf-8'))
for side, entrypoint in fabric.get('entrypoints', {}).items():
    for class_name in entrypoint:
        path = ROOT / 'src' / 'main' / 'java' / Path(class_name.replace('.', '/')).with_suffix('.java')
        if not path.exists():
            errors.append(f'Missing {side} entrypoint {class_name}')
checks.append('Verified main and client entrypoints')

source = (ROOT / 'src/main/java/cn/shanghai/highspeed/train/HsrCarEntity.java').read_text(encoding='utf-8')
match = re.search(r'CAR_COUNT\s*=\s*(\d+)', source)
if not match or int(match.group(1)) != 8:
    errors.append('CRH380A consist must contain exactly eight cars')
checks.append('Verified eight-car consist declaration')

jars = [p for p in (ROOT / 'build' / 'libs').glob('yunhai-hsr-*.jar') if not p.name.endswith('-sources.jar')]
if not jars:
    errors.append('No built mod JAR; run Gradle build before validation')
else:
    jar = max(jars, key=lambda p: p.stat().st_mtime)
    with zipfile.ZipFile(jar) as z:
        bad = z.testzip()
        if bad:
            errors.append(f'Corrupt JAR member {bad}')
        names = set(z.namelist())
        for required in ('fabric.mod.json', 'assets/yunhai_hsr/lang/zh_cn.json', 'assets/yunhai_hsr/textures/entity/crh380a.png', 'assets/yunhai_hsr/textures/entity/structures.png', 'assets/yunhai_hsr/models/item/bridge_component.json', 'assets/yunhai_hsr/models/item/catenary_component.json'):
            if required not in names:
                errors.append(f'Built JAR is missing {required}')
    checks.append(f'Validated JAR CRC and packaged assets: {jar.name}')

report = {'ok': not errors, 'checks': checks, 'errors': errors}
print(json.dumps(report, ensure_ascii=False, indent=2))
raise SystemExit(1 if errors else 0)
