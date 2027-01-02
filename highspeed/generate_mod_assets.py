from pathlib import Path
import json
import math
import random
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent
RES = ROOT / 'src' / 'main' / 'resources'
NS = RES / 'assets' / 'yunhai_hsr'

def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

def faces(texture):
    return {name: {'texture': texture} for name in ('north', 'south', 'east', 'west', 'up', 'down')}

def element(start, end, texture, rotation=None):
    value = {'from': start, 'to': end, 'faces': faces(texture)}
    if rotation is not None:
        value['rotation'] = {'origin': [8, 4, 8], 'axis': 'x', 'angle': rotation, 'rescale': True}
    return value

def save_model(name, elements):
    write_json(NS / 'models' / 'block' / f'{name}.json', {
        'parent': 'block/block',
        'textures': {
            'ballast': 'yunhai_hsr:block/ballast',
            'steel': 'yunhai_hsr:block/steel',
            'sleeper': 'yunhai_hsr:block/sleeper',
            'concrete': 'yunhai_hsr:block/concrete',
            'glass': 'yunhai_hsr:block/noise_glass',
            'white': 'yunhai_hsr:block/station_white',
            'yellow': 'yunhai_hsr:block/safety_yellow',
            'particle': 'yunhai_hsr:block/concrete'
        },
        'elements': elements
    })

def track_elements(rotation=None, station=False):
    e = [element([0, 0, 0], [16, 2, 16], '#ballast', rotation)]
    for z in range(0, 16, 4):
        e.append(element([0, 2, z], [16, 3, z + 2], '#sleeper', rotation))
        for x in (2, 5, 10, 13):
            e.append(element([x, 3, z + .5], [x + 1, 3.7, z + 1.5], '#steel', rotation))
    e.extend([
        element([3, 3, 0], [4.5, 5, 16], '#steel', rotation),
        element([11.5, 3, 0], [13, 5, 16], '#steel', rotation)
    ])
    if station:
        e.extend([
            element([16, 0, 0], [32, 4, 16], '#white'),
            element([16, 4, 0], [17, 4.5, 16], '#yellow'),
            element([29, 4, 0], [30, 7, 16], '#steel')
        ])
    return e

def curve_elements():
    e = []
    # North-east quarter circle. Other quadrants rotate this blockstate.
    for i in range(49):
        angle = 3.141592653589793 - i * 3.141592653589793 / 96
        x = 16 + 8 * math.cos(angle)
        z = 8 * math.sin(angle)
        e.append(element([x - 2.6, 0, z - 2.6], [x + 2.6, 2, z + 2.6], '#ballast'))
        if i % 3 == 0:
            e.append(element([x - 1.3, 2, z - 1.3], [x + 1.3, 3, z + 1.3], '#sleeper'))
        for radius in (3.75, 12.25):
            rx = 16 + radius * math.cos(angle)
            rz = radius * math.sin(angle)
            e.append(element([rx - .38, 3, rz - .38], [rx + .38, 4.4, rz + .38], '#steel'))
    return e

save_model('track', track_elements())
save_model('curve_track', curve_elements())
save_model('track_ascending', track_elements(45))
save_model('track_descending', track_elements(-45))
save_model('station_track', track_elements(station=True))

# These two blocks use invisible baked models. Their full-size geometry is
# rendered by block entity renderers; JSON elements cannot exceed -16..32.
save_model('bridge', [])
save_model('catenary', [])

rotations = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
for block, prefix in (('track', 'track'), ('station_track', 'station_track')):
    variants = {}
    for facing, y in rotations.items():
        for slope in ('flat', 'ascending', 'descending'):
            model = prefix if slope == 'flat' else f'track_{slope}'
            variants[f'facing={facing},slope={slope}'] = {'model': f'yunhai_hsr:block/{model}', 'y': y}
    write_json(NS / 'models' / 'block' / f'{prefix}_unused.json', {'parent': 'yunhai_hsr:block/track'}) if False else None
    write_json(NS / 'blockstates' / f'{block}.json', {'variants': variants})
write_json(NS / 'blockstates' / 'curve_track.json', {'variants': {
    f'facing={facing},slope={slope}': {'model': 'yunhai_hsr:block/curve_track', 'y': y}
    for facing, y in rotations.items() for slope in ('flat', 'ascending', 'descending')
}})
for block in ('bridge', 'catenary'):
    write_json(NS / 'blockstates' / f'{block}.json', {
        'variants': {f'facing={facing}': {'model': f'yunhai_hsr:block/{block}', 'y': y} for facing, y in rotations.items()}
    })

for item, model in (('track_component', 'track'), ('curve_track_component', 'curve_track'), ('station_component', 'station_track')):
    write_json(NS / 'models' / 'item' / f'{item}.json', {'parent': f'yunhai_hsr:block/{model}'})
for item in ('bridge_component', 'catenary_component', 'route_planner', 'dispatch_tool', 'crh380a_spawner'):
    write_json(NS / 'models' / 'item' / f'{item}.json', {
        'parent': 'minecraft:item/generated',
        'textures': {'layer0': f'yunhai_hsr:item/{item}'}
    })
for item in ('route_planner', 'dispatch_tool', 'crh380a_spawner'):
    write_json(NS / 'models' / 'item' / f'{item}.json', {
        'parent': 'minecraft:item/generated',
        'textures': {'layer0': f'yunhai_hsr:item/{item}'}
    })

for block, item in (('track', 'track_component'), ('curve_track', 'curve_track_component'), ('bridge', 'bridge_component'), ('catenary', 'catenary_component'), ('station_track', 'station_component')):
    write_json(RES / 'data' / 'yunhai_hsr' / 'loot_tables' / 'blocks' / f'{block}.json', {
        'type': 'minecraft:block',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': f'yunhai_hsr:{item}'}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]
        }]
    })

random.seed(380)
def texture(name, base, flecks=0, horizontal=False):
    im = Image.new('RGBA', (64, 64), base + (255,))
    d = ImageDraw.Draw(im)
    for _ in range(flecks):
        x, y = random.randrange(64), random.randrange(64)
        delta = random.choice((-28, -18, 18, 24))
        color = tuple(max(0, min(255, c + delta)) for c in base) + (255,)
        r = random.choice((1, 1, 2, 3))
        d.ellipse((x-r, y-r, x+r, y+r), fill=color)
    if horizontal:
        for y in range(0, 64, 8):
            d.line((0, y, 63, y), fill=tuple(max(0, c-12) for c in base)+(255,), width=1)
    path = NS / 'textures' / 'block' / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)
    return im

textures = [
    texture('ballast', (91, 96, 99), 260),
    texture('steel', (141, 153, 160), 25, True),
    texture('sleeper', (103, 108, 111), 45, True),
    texture('concrete', (187, 193, 194), 35),
    texture('station_white', (226, 231, 232), 20, True),
    texture('safety_yellow', (226, 178, 29), 12),
]
glass = Image.new('RGBA', (64, 64), (104, 170, 192, 65))
d = ImageDraw.Draw(glass)
d.rectangle((0, 0, 63, 63), outline=(174, 211, 222, 150), width=2)
d.line((0, 32, 63, 32), fill=(174, 211, 222, 100), width=1)
glass.save(NS / 'textures' / 'block' / 'noise_glass.png')
textures.append(glass)

entity_texture = Image.new('RGBA', (64, 64), (255, 255, 255, 255))
entity_path = NS / 'textures' / 'entity' / 'crh380a.png'
entity_path.parent.mkdir(parents=True, exist_ok=True)
entity_texture.save(entity_path)
entity_texture.save(NS / 'textures' / 'entity' / 'structures.png')

icons = []
for name in ('route_planner', 'dispatch_tool', 'crh380a_spawner', 'bridge_component', 'catenary_component'):
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if name == 'crh380a_spawner':
        d.polygon([(5, 38), (18, 19), (48, 19), (59, 34), (56, 43), (8, 43)], fill=(231, 235, 235, 255), outline=(37, 54, 67, 255))
        d.polygon([(20, 22), (46, 22), (54, 29), (14, 29)], fill=(20, 45, 67, 255))
        d.line((8, 35, 57, 35), fill=(24, 83, 148, 255), width=5)
        for x in (18, 47): d.ellipse((x-4, 41, x+4, 49), fill=(25, 29, 33, 255))
    elif name == 'bridge_component':
        d.rectangle((4, 23, 60, 32), fill=(191, 199, 201, 255), outline=(72, 86, 94, 255))
        d.rectangle((12, 32, 20, 57), fill=(174, 183, 186, 255))
        d.rectangle((44, 32, 52, 57), fill=(174, 183, 186, 255))
        d.line((4, 20, 60, 20), fill=(91, 157, 181, 255), width=3)
        for x in range(7, 60, 9): d.line((x, 20, x, 29), fill=(222, 232, 234, 255), width=1)
    elif name == 'catenary_component':
        d.line((13, 57, 13, 8), fill=(141, 157, 164, 255), width=5)
        d.line((13, 12, 54, 12), fill=(141, 157, 164, 255), width=4)
        d.line((20, 30, 53, 30), fill=(109, 126, 134, 255), width=2)
        for x in (37, 43, 49): d.line((x, 22, x, 33), fill=(124, 78, 53, 255), width=3)
        d.line((15, 40, 60, 40), fill=(205, 216, 219, 255), width=2)
        d.rectangle((7, 55, 20, 60), fill=(181, 188, 190, 255))
    elif name == 'route_planner':
        d.line((10, 50, 28, 16, 53, 42), fill=(213, 32, 53, 255), width=6)
        for x, y in ((10, 50), (28, 16), (53, 42)):
            d.ellipse((x-7, y-7, x+7, y+7), fill=(236, 240, 239, 255), outline=(25, 73, 111, 255), width=3)
    else:
        d.rectangle((10, 7, 54, 57), fill=(34, 49, 61, 255), outline=(182, 196, 202, 255), width=3)
        d.rectangle((16, 13, 48, 36), fill=(29, 103, 125, 255))
        d.line((20, 44, 44, 44), fill=(222, 181, 43, 255), width=4)
        d.line((20, 51, 37, 51), fill=(216, 227, 229, 255), width=3)
    path = NS / 'textures' / 'item' / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)
    icons.append(im)

preview = Image.new('RGBA', (1024, 256), (24, 34, 43, 255))
for i, im in enumerate(textures):
    preview.alpha_composite(im.resize((96, 96)), (16+i*104, 16))
for i, im in enumerate(icons):
    preview.alpha_composite(im.resize((128, 128)), (48+i*192, 120))
(ROOT / 'build').mkdir(exist_ok=True)
preview.save(ROOT / 'build' / 'mod-assets-preview.png')
print('Generated block models, blockstates, loot tables, textures and item icons.')
