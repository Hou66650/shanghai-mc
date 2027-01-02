from pathlib import Path
import json
import re
import zipfile

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / 'build'
DP = BUILD / 'Yunhai-HSR-System'
errors = []
notes = []

# Validate every JSON and mcmeta file.
json_files = list(DP.rglob('*.json')) + list(DP.rglob('*.mcmeta')) + list(BUILD.joinpath('Yunhai-HSR-Beauty').rglob('*.json')) + list(BUILD.joinpath('Yunhai-HSR-Beauty').rglob('*.mcmeta'))
for path in json_files:
    try:
        json.loads(path.read_text(encoding='utf-8'))
    except Exception as exc:
        errors.append(f'JSON {path}: {exc}')

# Validate generated functions and command-fill limits.
functions = list((DP / 'data' / 'hsr' / 'functions').rglob('*.mcfunction'))
command_count = 0
for path in functions:
    for no, raw in enumerate(path.read_text(encoding='utf-8').splitlines(), 1):
        line = raw.strip()
        if not line or line.startswith('#'):
            continue
        command_count += 1
        if line.startswith('/'):
            errors.append(f'{path}:{no}: function commands must not start with /')
        for a, b in (('{', '}'), ('[', ']'), ('(', ')')):
            if line.count(a) != line.count(b):
                errors.append(f'{path}:{no}: unbalanced {a}{b}')
        if line.startswith('fill '):
            m = re.match(r'fill (\S+) (\S+) (\S+) (\S+) (\S+) (\S+) ', line + ' ')
            if not m:
                errors.append(f'{path}:{no}: cannot parse fill')
            else:
                vals = [float(v) for v in m.groups()]
                volume = int(abs(vals[3]-vals[0])+1) * int(abs(vals[4]-vals[1])+1) * int(abs(vals[5]-vals[2])+1)
                if volume > 32768:
                    errors.append(f'{path}:{no}: fill volume {volume} exceeds 32768')

# Ensure all direct function references resolve.
for path in functions:
    for no, line in enumerate(path.read_text(encoding='utf-8').splitlines(), 1):
        m = re.search(r'(?:run function|function) hsr:([a-z0-9_/]+)', line)
        if m:
            target = DP / 'data' / 'hsr' / 'functions' / (m.group(1) + '.mcfunction')
            if not target.exists():
                errors.append(f'{path}:{no}: missing function {target}')

# Validate archives and important pack entries.
for archive in (BUILD / 'Yunhai-HSR-Beauty-v1.zip', BUILD / 'Yunhai-HSR-System-v1.zip'):
    if not archive.exists() or archive.stat().st_size == 0:
        errors.append(f'Missing or empty archive: {archive}')
    else:
        with zipfile.ZipFile(archive) as z:
            bad = z.testzip()
            if bad:
                errors.append(f'{archive}: corrupt member {bad}')
            names = set(z.namelist())
            for required in ('pack.mcmeta', 'pack.png'):
                if required not in names:
                    errors.append(f'{archive}: missing {required}')

summary = json.loads((BUILD / 'build-summary.json').read_text(encoding='utf-8'))
if summary['train_controllers'] != 2:
    errors.append('Expected exactly two train controllers')
if summary['block_displays'] < 100:
    errors.append('Train geometry is unexpectedly incomplete')
notes.extend([
    f'Validated {len(json_files)} JSON/metadata files',
    f'Validated {len(functions)} functions containing {command_count} commands',
    f"Geometry: {summary['block_displays']} train block displays, {summary['station_text_displays']} text displays",
    'Both ZIP archives passed CRC checks',
    'All direct function references resolve',
    'All fill commands stay within the 32,768-block limit'
])
report = {'ok': not errors, 'checks': notes, 'errors': errors}
(BUILD / 'validation.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
print(json.dumps(report, ensure_ascii=False, indent=2))
raise SystemExit(1 if errors else 0)
