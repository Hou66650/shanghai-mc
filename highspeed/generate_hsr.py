from pathlib import Path
import json
import random
import shutil
import zipfile
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / 'build'
DP = BUILD / 'Yunhai-HSR-System'
RP = BUILD / 'Yunhai-HSR-Beauty'
if BUILD.exists():
    shutil.rmtree(BUILD)
DP.mkdir(parents=True)
RP.mkdir(parents=True)

def put(path, text):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text.rstrip() + '\n', encoding='utf-8')

def put_json(path, value):
    put(path, json.dumps(value, ensure_ascii=False, indent=2))

def func(rel, lines):
    put(DP / 'data' / 'hsr' / 'functions' / (rel + '.mcfunction'), '\n'.join(lines))

# ---------- Data pack metadata and entry points ----------
put_json(DP / 'pack.mcmeta', {
    'pack': {'pack_format': 15, 'description': '云海高铁：现代中国高铁实建、美化与自动调度系统'}
})
put_json(DP / 'data' / 'minecraft' / 'tags' / 'functions' / 'load.json', {'values': ['hsr:load']})
put_json(DP / 'data' / 'minecraft' / 'tags' / 'functions' / 'tick.json', {'values': ['hsr:tick']})

func('load', [
    'scoreboard objectives add hsr_flag dummy',
    'scoreboard objectives add hsr_state dummy',
    'scoreboard objectives add hsr_dir dummy',
    'scoreboard objectives add hsr_timer dummy',
    'scoreboard objectives add hsr_station dummy',
    'execute unless score #installed hsr_flag matches 1 run function hsr:setup'
])
func('tick', ['function hsr:train/tick'])
func('setup', [
    'forceload add -288 -16 288 16',
    'function hsr:build/clear',
    'function hsr:build/deck',
    'function hsr:build/supports',
    'function hsr:build/catenary',
    'function hsr:build/station_west',
    'function hsr:build/station_central',
    'function hsr:build/station_east',
    'function hsr:train/spawn',
    'setworldspawn 0 151 0',
    'tp @a 0 151 0 -90 0',
    'give @a paper{CustomModelData:443010,display:{Name:\'{"text":"云海高铁 · 纪念车票","color":"#c41632","italic":false}\',Lore:[\'{"text":"西云站 ↔ 中央枢纽 ↔ 东海站","color":"gray","italic":false}\',\'{"text":"YUNHAI HIGH-SPEED RAILWAY","color":"dark_gray","italic":false}\']}} 1',
    'give @a paper{CustomModelData:443011,display:{Name:\'{"text":"云海高铁 · 线路图","color":"#c41632","italic":false}\',Lore:[\'{"text":"一线 · 三站 · 双线自动运行","color":"gray","italic":false}\']}} 1',
    'tellraw @a {"text":"\\n====================================","color":"red"}',
    'tellraw @a {"text":"       云海高铁系统建设完成","color":"gold","bold":true}',
    'tellraw @a {"text":"西云站 — 中央枢纽站 — 东海站","color":"white"}',
    'tellraw @a {"text":"两列八编组列车将在停站后自动发车。","color":"yellow"}',
    'tellraw @a {"text":"控制命令：/function hsr:train/stop 或 /function hsr:train/start","color":"gray"}',
    'tellraw @a {"text":"====================================\\n","color":"red"}',
    'scoreboard players set #installed hsr_flag 1'
])
func('help', [
    'tellraw @s {"text":"云海高铁：西云站(-180) — 中央枢纽(0) — 东海站(180)","color":"gold"}',
    'tellraw @s {"text":"列车自动停站、换向；输入 /function hsr:train/stop 可暂停。","color":"yellow"}',
    'tellraw @s {"text":"重新启动：/function hsr:train/start；建设状态不会重复生成。","color":"gray"}'
])

# ---------- Civil works ----------
clear = []
for x in range(-280, 280, 40):
    clear.append(f'fill {x} 149 -15 {x+39} 166 15 air')
func('build/clear', clear)

deck = [
    'fill -280 148 -14 280 148 14 smooth_stone',
    'fill -280 149 -14 280 149 -14 white_concrete',
    'fill -280 149 14 280 149 14 white_concrete',
    'fill -280 149 -8 280 149 -4 gray_concrete',
    'fill -280 149 4 280 149 8 gray_concrete',
    'fill -280 150 -7 280 150 -7 rail[shape=east_west]',
    'fill -280 150 -5 280 150 -5 rail[shape=east_west]',
    'fill -280 150 5 280 150 5 rail[shape=east_west]',
    'fill -280 150 7 280 150 7 rail[shape=east_west]'
]
for x in range(-280, 281, 3):
    deck.append(f'fill {x} 149 -8 {x} 149 -4 black_concrete')
    deck.append(f'fill {x} 149 4 {x} 149 8 black_concrete')
# Glazed noise barriers on non-station sections.
for a, b in [(-280, -256), (-104, -76), (76, 104), (256, 280)]:
    deck.append(f'fill {a} 150 -14 {b} 152 -14 light_blue_stained_glass')
    deck.append(f'fill {a} 150 14 {b} 152 14 light_blue_stained_glass')
    deck.append(f'fill {a} 153 -14 {b} 153 -14 red_concrete')
    deck.append(f'fill {a} 153 14 {b} 153 14 red_concrete')
func('build/deck', deck)

supports = []
for x in range(-270, 271, 30):
    for z in (-12, 11):
        supports.append(f'fill {x} 64 {z} {x+1} 147 {z+1} smooth_stone')
        supports.append(f'fill {x-1} 146 {z-1} {x+2} 147 {z+2} light_gray_concrete')
    supports.append(f'fill {x} 64 -1 {x+1} 147 0 light_gray_concrete')
func('build/supports', supports)

catenary = [
    'fill -280 156 -6 280 156 -6 iron_bars',
    'fill -280 156 6 280 156 6 iron_bars'
]
for x in range(-280, 281, 20):
    catenary.extend([
        f'fill {x} 151 -11 {x} 158 -11 iron_bars',
        f'fill {x} 151 11 {x} 158 11 iron_bars',
        f'fill {x} 158 -11 {x} 158 11 iron_bars',
        f'fill {x} 157 -6 {x} 157 -6 chain',
        f'fill {x} 157 6 {x} 157 6 chain'
    ])
func('build/catenary', catenary)

# ---------- Stations ----------
def text_display(x, y, z, text, scale=2.0, color='white'):
    payload = json.dumps({'text': text, 'color': color}, ensure_ascii=False, separators=(',', ':'))
    s = f'{scale}f'
    return (f'summon text_display {x} {y} {z} '
            f'{{Tags:["hsr_station_decoration"],text:\'{payload}\',billboard:"center",'
            f'transformation:{{translation:[0f,0f,0f],scale:[{s},{s},{s}],'
            f'left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}}}')

def station_lines(center, cn, en, code):
    lines = [
        f'fill {center-75} 150 -4 {center+75} 150 4 smooth_quartz',
        f'fill {center-75} 150 -4 {center+75} 150 -4 yellow_concrete',
        f'fill {center-75} 150 4 {center+75} 150 4 yellow_concrete',
        f'fill {center-75} 151 -4 {center+75} 151 -4 light_blue_stained_glass',
        f'fill {center-75} 151 4 {center+75} 151 4 light_blue_stained_glass',
        f'fill {center-75} 152 -4 {center+75} 152 -4 iron_bars',
        f'fill {center-75} 152 4 {center+75} 152 4 iron_bars',
        f'fill {center-75} 160 -14 {center+75} 160 14 white_concrete',
        f'fill {center-75} 159 -14 {center+75} 159 -14 red_concrete',
        f'fill {center-75} 159 14 {center+75} 159 14 red_concrete',
        f'fill {center-65} 138 -12 {center+65} 138 12 light_gray_concrete',
        f'fill {center-65} 139 -12 {center+65} 147 -12 light_blue_stained_glass',
        f'fill {center-65} 139 12 {center+65} 147 12 light_blue_stained_glass',
        f'fill {center-65} 139 -12 {center-65} 147 12 light_blue_stained_glass',
        f'fill {center+65} 139 -12 {center+65} 147 12 light_blue_stained_glass',
        f'fill {center-65} 139 -12 {center+65} 139 -12 red_concrete',
        f'fill {center-65} 139 12 {center+65} 139 12 red_concrete'
    ]
    for x in range(center-70, center+71, 14):
        for z in (-12, 11):
            lines.append(f'fill {x} 139 {z} {x+1} 159 {z+1} white_concrete')
            lines.append(f'fill {x} 151 {z} {x+1} 152 {z+1} red_concrete')
        lines.append(f'fill {x} 159 0 {x+5} 159 0 sea_lantern')
    for x in range(center-70, center+71, 10):
        lines.append(f'setblock {x} 150 0 sea_lantern')
    for x in range(center-60, center+61, 20):
        lines.append(f'setblock {x} 151 -2 smooth_quartz_stairs[facing=north]')
        lines.append(f'setblock {x} 151 2 smooth_quartz_stairs[facing=south]')
    # Platform screen-door openings aligned with the eight cars.
    for n in range(8):
        x = center + 52.5 - 15*n
        for z in (-4, 4):
            lines.append(f'fill {x-1} 151 {z} {x+1} 152 {z} air')
            lines.append(f'setblock {x-2} 151 {z} red_concrete')
            lines.append(f'setblock {x+2} 151 {z} red_concrete')
    # Two open stairways between platform and concourse.
    for base_x in (center-64, center+52):
        for i in range(12):
            x = base_x + i
            y = 150 - i
            lines.append(f'fill {x} {y+1} -1 {x} 154 1 air')
            lines.append(f'fill {x} {y} -1 {x} {y} 1 smooth_quartz_stairs[facing=west,half=bottom,shape=straight]')
            lines.append(f'fill {x} 139 -2 {x} {y-1} -2 light_gray_concrete')
            lines.append(f'fill {x} 139 2 {x} {y-1} 2 light_gray_concrete')
    lines.extend([
        text_display(center, 157.3, 0, f'{cn}\\n{en}', 2.4),
        text_display(center-32, 154.2, 0, f'{code}  ·  1站台  西云方向', 1.25, '#ffffff'),
        text_display(center+32, 154.2, 0, f'{code}  ·  2站台  东海方向', 1.25, '#ffffff'),
        text_display(center, 145, -11.5, f'云海高铁  {cn}\\n售票 · 安检 · 候车', 2.0, '#ffffff')
    ])
    return lines

func('build/station_west', station_lines(-180, '西云站', 'XIYUN RAILWAY STATION', 'XY'))
func('build/station_central', station_lines(0, '中央枢纽站', 'CENTRAL HUB', 'CH'))
func('build/station_east', station_lines(180, '东海站', 'DONGHAI RAILWAY STATION', 'DH'))

# ---------- Trains made from moving block displays ----------
def transform(t, s):
    tv = ','.join(f'{v}f' for v in t)
    sv = ','.join(f'{v}f' for v in s)
    return ('transformation:{translation:[' + tv + '],scale:[' + sv + '],'
            'left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]},'
            'interpolation_duration:1,teleport_duration:2')

def display(lines, train_id, x, y, z, block, t, s):
    init = f'hsr_init{train_id}'
    tags = f'["hsr_train","hsr_id{train_id}","{init}"]'
    lines.append(f'summon block_display {x} {y} {z} {{Tags:{tags},block_state:{{Name:"minecraft:{block}"}},'
                 f'{transform(t,s)}}}')

def make_train(lines, train_id, center, z, direction, station, headsign):
    controller_x = center + 52.5
    lines.append(f'summon marker {controller_x} 151 {z} {{Tags:["hsr_train","hsr_controller","hsr_id{train_id}","hsr_init{train_id}"]}}')
    for n in range(8):
        x = center + 52.5 - 15*n
        # Chassis, silver body, dark glazing, crimson waistline and roof.
        display(lines, train_id, x, 151, z, 'black_concrete', [-6, -0.1, -1.2], [12, 0.5, 2.4])
        display(lines, train_id, x, 151, z, 'white_concrete', [-7, 0.35, -1.5], [14, 2.4, 3])
        display(lines, train_id, x, 151, z, 'black_concrete', [-6.8, 1.65, -1.53], [13.6, 0.72, 3.06])
        display(lines, train_id, x, 151, z, 'red_concrete', [-7, 1.18, -1.55], [14, 0.28, 3.10])
        display(lines, train_id, x, 151, z, 'light_gray_concrete', [-6.5, 2.75, -1.35], [13, 0.35, 2.7])
        if n > 0:
            display(lines, train_id, x, 151, z, 'black_concrete', [6.8, 0.6, -1.25], [1.4, 1.8, 2.5])
        if 1 <= n <= 6:
            for door_x in (-4.5, 3.5):
                display(lines, train_id, x, 151, z, 'light_gray_concrete', [door_x, 0.55, 1.535], [1.0, 1.9, 0.06])
                display(lines, train_id, x, 151, z, 'light_gray_concrete', [door_x, 0.55, -1.595], [1.0, 1.9, 0.06])
        if n in (2, 5):
            display(lines, train_id, x, 151, z, 'black_concrete', [-1, 3.1, -0.7], [2, 1.7, 1.4])
            display(lines, train_id, x, 151, z, 'red_concrete', [-1.4, 4.65, -0.85], [2.8, 0.16, 1.7])
        if n == 0:
            display(lines, train_id, x, 151, z, 'white_concrete', [6.5, 0.45, -1.4], [2.2, 2.0, 2.8])
            display(lines, train_id, x, 151, z, 'red_concrete', [6.6, 1.15, -1.43], [2.1, 0.25, 2.86])
            display(lines, train_id, x, 151, z, 'black_concrete', [7.0, 1.7, -1.2], [1.6, 0.65, 2.4])
        if n == 7:
            display(lines, train_id, x, 151, z, 'white_concrete', [-8.7, 0.45, -1.4], [2.2, 2.0, 2.8])
            display(lines, train_id, x, 151, z, 'red_concrete', [-8.7, 1.15, -1.43], [2.1, 0.25, 2.86])
            display(lines, train_id, x, 151, z, 'black_concrete', [-8.6, 1.7, -1.2], [1.6, 0.65, 2.4])
    lines.extend([
        f'scoreboard players set @e[tag=hsr_init{train_id}] hsr_state 1',
        f'scoreboard players set @e[tag=hsr_init{train_id}] hsr_dir {direction}',
        f'scoreboard players set @e[tag=hsr_controller,tag=hsr_id{train_id}] hsr_timer 100',
        f'scoreboard players set @e[tag=hsr_controller,tag=hsr_id{train_id}] hsr_station {station}',
        f'tag @e[tag=hsr_init{train_id}] remove hsr_init{train_id}',
        f'data merge entity @e[tag=hsr_controller,tag=hsr_id{train_id},limit=1] {{CustomName:\'{{"text":"{headsign}"}}\'}}'
    ])

trains = []
make_train(trains, 1, -180, -6, 1, 0, 'G701 西云—东海')
make_train(trains, 2, 180, 6, -1, 2, 'G702 东海—西云')
func('train/spawn', trains)

# ---------- Automatic dispatching ----------
tick = []
for tid in (1, 2):
    tick.append(f'execute as @e[tag=hsr_train,tag=hsr_id{tid},scores={{hsr_state=0,hsr_dir=1}}] at @s run tp @s ~1.5 ~ ~')
    tick.append(f'execute as @e[tag=hsr_train,tag=hsr_id{tid},scores={{hsr_state=0,hsr_dir=-1}}] at @s run tp @s ~-1.5 ~ ~')
tick.extend([
    'execute as @e[tag=hsr_controller,scores={hsr_state=0,hsr_dir=1,hsr_station=0}] at @s if entity @s[x=52.5,dx=1000] run function hsr:train/arrive_middle',
    'execute as @e[tag=hsr_controller,scores={hsr_state=0,hsr_dir=1,hsr_station=1}] at @s if entity @s[x=232.5,dx=1000] run function hsr:train/arrive_east',
    'execute as @e[tag=hsr_controller,scores={hsr_state=0,hsr_dir=-1,hsr_station=2}] at @s if entity @s[x=-1000,dx=1052.5] run function hsr:train/arrive_middle',
    'execute as @e[tag=hsr_controller,scores={hsr_state=0,hsr_dir=-1,hsr_station=1}] at @s if entity @s[x=-1000,dx=872.5] run function hsr:train/arrive_west',
    'scoreboard players remove @e[tag=hsr_controller,scores={hsr_state=1,hsr_timer=1..}] hsr_timer 1',
    'execute as @e[tag=hsr_controller,scores={hsr_state=1,hsr_timer=0,hsr_station=0}] run function hsr:train/depart_west',
    'execute as @e[tag=hsr_controller,scores={hsr_state=1,hsr_timer=0,hsr_station=1}] run function hsr:train/depart_middle',
    'execute as @e[tag=hsr_controller,scores={hsr_state=1,hsr_timer=0,hsr_station=2}] run function hsr:train/depart_east'
])
func('train/tick', tick)

def arrive(name, station, title):
    lines = [f'scoreboard players set @s hsr_station {station}', 'scoreboard players set @s hsr_timer 100']
    for tid in (1, 2):
        lines.append(f'execute if entity @s[tag=hsr_id{tid}] run scoreboard players set @e[tag=hsr_train,tag=hsr_id{tid}] hsr_state 1')
    lines.extend([
        f'title @a actionbar {json.dumps({"text": title, "color": "gold"}, ensure_ascii=False)}',
        'playsound minecraft:block.note_block.chime master @a ~ ~ ~ 1 1.4'
    ])
    func('train/' + name, lines)

arrive('arrive_west', 0, '列车抵达西云站 · 终点站到站')
arrive('arrive_middle', 1, '列车抵达中央枢纽站 · 请留意站台方向')
arrive('arrive_east', 2, '列车抵达东海站 · 终点站到站')

def depart(name, direction=None):
    lines = []
    for tid in (1, 2):
        if direction is not None:
            lines.append(f'execute if entity @s[tag=hsr_id{tid}] run scoreboard players set @e[tag=hsr_train,tag=hsr_id{tid}] hsr_dir {direction}')
        lines.append(f'execute if entity @s[tag=hsr_id{tid}] run scoreboard players set @e[tag=hsr_train,tag=hsr_id{tid}] hsr_state 0')
    lines.append('playsound minecraft:block.note_block.bell master @a ~ ~ ~ 0.7 1.8')
    func('train/' + name, lines)

depart('depart_west', 1)
depart('depart_middle')
depart('depart_east', -1)

stop_lines = ['scoreboard players set #paused hsr_flag 1']
start_lines = ['scoreboard players set #paused hsr_flag 0']
for tid in (1, 2):
    stop_lines.append(f'scoreboard players set @e[tag=hsr_train,tag=hsr_id{tid}] hsr_state 2')
    start_lines.extend([
        f'scoreboard players set @e[tag=hsr_train,tag=hsr_id{tid},scores={{hsr_state=2}}] hsr_state 0',
        f'scoreboard players set @e[tag=hsr_controller,tag=hsr_id{tid},scores={{hsr_state=2}}] hsr_state 1'
    ])
stop_lines.append('tellraw @a {"text":"云海高铁：全线列车已暂停。","color":"yellow"}')
start_lines.append('tellraw @a {"text":"云海高铁：自动运行已恢复。","color":"green"}')
func('train/stop', stop_lines)
func('train/start', start_lines)

# ---------- Resource pack ----------
put_json(RP / 'pack.mcmeta', {
    'pack': {'pack_format': 15, 'description': '云海高铁美化包：银红列车、蓝色车窗、现代站场与纪念物品'}
})
put_json(RP / 'assets' / 'minecraft' / 'models' / 'item' / 'paper.json', {
    'parent': 'minecraft:item/generated',
    'textures': {'layer0': 'minecraft:item/paper'},
    'overrides': [
        {'predicate': {'custom_model_data': 443010}, 'model': 'hsr:item/hsr_ticket'},
        {'predicate': {'custom_model_data': 443011}, 'model': 'hsr:item/hsr_route_map'}
    ]
})
put_json(RP / 'assets' / 'hsr' / 'models' / 'item' / 'hsr_ticket.json', {
    'parent': 'minecraft:item/generated', 'textures': {'layer0': 'hsr:item/hsr_ticket'}
})
put_json(RP / 'assets' / 'hsr' / 'models' / 'item' / 'hsr_route_map.json', {
    'parent': 'minecraft:item/generated', 'textures': {'layer0': 'hsr:item/hsr_route_map'}
})

random.seed(651)
def concrete(name, base, metallic=False):
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            wave = 2 if metallic and y % 4 == 0 else 0
            n = random.choice([-2, -1, 0, 0, 0, 1, 2]) + wave
            px[x, y] = tuple(max(0, min(255, c+n)) for c in base) + (255,)
    path = RP / 'assets' / 'minecraft' / 'textures' / 'block' / (name + '.png')
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)

concrete('white_concrete', (226, 231, 233), True)
concrete('light_gray_concrete', (154, 166, 174), True)
concrete('gray_concrete', (78, 87, 94), False)
concrete('red_concrete', (183, 20, 46), True)
concrete('black_concrete', (12, 29, 43), True)
concrete('iron_block', (192, 204, 210), True)

# Ticket icon.
im = Image.new('RGBA', (32, 32), (239, 237, 224, 255))
d = ImageDraw.Draw(im)
d.rectangle((1, 1, 30, 30), outline=(183, 20, 46, 255), width=2)
d.rectangle((3, 4, 28, 8), fill=(183, 20, 46, 255))
d.polygon([(5, 21), (10, 14), (24, 14), (28, 19), (27, 23), (6, 23)], fill=(218, 225, 228, 255), outline=(50, 63, 70, 255))
d.rectangle((10, 15, 23, 18), fill=(12, 29, 43, 255))
d.line((7, 20, 27, 20), fill=(183, 20, 46, 255), width=2)
for x in (10, 24): d.ellipse((x-2, 22, x+2, 26), fill=(25, 28, 30, 255))
path = RP / 'assets' / 'hsr' / 'textures' / 'item' / 'hsr_ticket.png'
path.parent.mkdir(parents=True, exist_ok=True)
im.save(path)

# Route-map icon.
im = Image.new('RGBA', (32, 32), (239, 242, 242, 255))
d = ImageDraw.Draw(im)
d.rectangle((1, 1, 30, 30), outline=(40, 58, 67, 255), width=1)
d.line((5, 21, 16, 10, 27, 17), fill=(183, 20, 46, 255), width=3)
for x, y in ((5, 21), (16, 10), (27, 17)):
    d.ellipse((x-3, y-3, x+3, y+3), fill=(245, 245, 240, 255), outline=(183, 20, 46, 255), width=2)
d.line((5, 27, 27, 27), fill=(125, 138, 143, 255), width=1)
path = RP / 'assets' / 'hsr' / 'textures' / 'item' / 'hsr_route_map.png'
im.save(path)

# Pack icon.
im = Image.new('RGBA', (128, 128), (16, 31, 42, 255))
d = ImageDraw.Draw(im)
d.rounded_rectangle((8, 8, 120, 120), radius=18, outline=(195, 23, 49, 255), width=6)
d.polygon([(24, 78), (38, 39), (85, 39), (107, 70), (104, 88), (26, 88)], fill=(224, 230, 232, 255))
d.polygon([(43, 45), (82, 45), (96, 62), (38, 62)], fill=(12, 37, 55, 255))
d.line((28, 73, 103, 73), fill=(195, 23, 49, 255), width=7)
d.ellipse((37, 82, 53, 98), fill=(8, 14, 18, 255))
d.ellipse((81, 82, 97, 98), fill=(8, 14, 18, 255))
d.line((24, 104, 105, 104), fill=(176, 190, 195, 255), width=3)
im.save(RP / 'pack.png')

# Copy the icon to the data pack as well.
shutil.copy2(RP / 'pack.png', DP / 'pack.png')

# ---------- Install-ready archives and modified options ----------
zip_path = BUILD / 'Yunhai-HSR-Beauty-v1.zip'
with zipfile.ZipFile(zip_path, 'w', zipfile.ZIP_DEFLATED) as z:
    for path in sorted(RP.rglob('*')):
        if path.is_file():
            z.write(path, path.relative_to(RP).as_posix())

dp_zip = BUILD / 'Yunhai-HSR-System-v1.zip'
with zipfile.ZipFile(dp_zip, 'w', zipfile.ZIP_DEFLATED) as z:
    for path in sorted(DP.rglob('*')):
        if path.is_file():
            z.write(path, path.relative_to(DP).as_posix())

# Build summary for validation.
functions = list((DP / 'data' / 'hsr' / 'functions').rglob('*.mcfunction'))
commands = sum(len(p.read_text(encoding='utf-8').splitlines()) for p in functions)
summary = {
    'datapack': str(DP),
    'resource_pack_zip': str(zip_path),
    'functions': len(functions),
    'commands': commands,
    'block_displays': sum(p.read_text(encoding='utf-8').count('summon block_display') for p in functions),
    'station_text_displays': sum(p.read_text(encoding='utf-8').count('summon text_display') for p in functions),
    'train_controllers': sum(p.read_text(encoding='utf-8').count('summon marker') for p in functions)
}
put_json(BUILD / 'build-summary.json', summary)
print(json.dumps(summary, ensure_ascii=False, indent=2))
