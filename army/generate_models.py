"""Generate the two original item models and the unit renderer's neutral texture."""
import json
from pathlib import Path
import struct
import zlib

root = Path(__file__).resolve().parent / "src/main/resources/assets/shanghai_army"


def png_chunk(name, data):
    return struct.pack(">I", len(data)) + name + data + struct.pack(">I", zlib.crc32(name + data))


paint = root / "textures/entity/paint.png"
paint.parent.mkdir(parents=True, exist_ok=True)
paint.write_bytes(b"\x89PNG\r\n\x1a\n"
                  + png_chunk(b"IHDR", struct.pack(">IIBBBBB", 2, 2, 8, 2, 0, 0, 0))
                  + png_chunk(b"IDAT", zlib.compress((b"\0" + b"\xff" * 6) * 2))
                  + png_chunk(b"IEND", b""))


def make_item(name, heavy):
    colors = dict(dark="black_concrete", body="gray_concrete", rail="light_gray_concrete",
                  lamp="orange_concrete" if heavy else "cyan_concrete", edge="iron_block")
    obj = {"textures": {k: "minecraft:block/" + v for k, v in colors.items()},
           "gui_light": "front", "display": {}, "elements": []}

    def box(c, x, y, z, width, height, depth):
        lo = [round(v - size / 2, 3) for v, size in zip((x,y,z), (width,height,depth))]
        hi = [round(v + size / 2, 3) for v, size in zip((x,y,z), (width,height,depth))]
        obj["elements"].append({"from": lo, "to": hi, "faces": {
            face: {"uv": [0,0,12,12], "texture": "#" + c}
            for face in ("up","down","north","south","east","west")}})

    def display(mode, rotation, position, scale):
        obj["display"][mode] = {"rotation": rotation, "translation": position, "scale": [scale]*3}

    display("gui", [15,122,12], [0,0,0], .72)
    display("ground", [0,0,0], [0,4,0], .56)
    display("fixed", [0,90,0], [0,0,0], .76)
    for hand in ("righthand","lefthand"):
        display("firstperson_"+hand, [0,14,-3], [-1,2,-5], .91)
        display("thirdperson_"+hand, [80,0,0], [0,2,1], .78)
    box("body",8,8,10,3.6,3.4,8)
    box("dark",8,4.9,11,2,4,2.3)
    box("rail",8,8,15,2.4,1.6,3)
    box("dark",8,7.7,16.5,3,4.3,1)
    box("dark",8,10,9,2.4,.6,6.5)
    box("lamp",8,8,12.85,3.8,2.8,.58)
    box("dark",8,5.2,7.5,2.3,3,2.2)
    box("rail",8,3.8,7.5,2.45,.5,2.4)
    if heavy:
        box("dark",8,8,3.3,5.8,5.8,6.9)
        box("rail",8,8,3.3,6.1,4.7,5.5)
        for z in (1.7,3.3,4.9):
            box("lamp",8,8,z,6.24,4.9,.55)
        box("body",8,8,-.4,5.3,5.3,.83)
        box("dark",8,8,-.92,3.8,3.8,.25)
        box("lamp",8,8,-1.12,2.8,2.8,.23)
        box("body",8,11.29,9.1,3.2,2.1,2.6)
        box("lamp",8,11.41,10.5,1.9,1,.28)
    else:
        box("body",8,8,4.3,3.1,2.9,4.7)
        box("dark",8,8,.96,1.6,1.6,4.1)
        box("rail",8,8,-1,2.1,2.1,1.6)
        box("lamp",8,8,-.82,2.19,2.19,.4)
        for z in (3,4,5):
            box("dark",8,8,z,3.26,1.4,.54)
        box("lamp",8,8,7,3.76,1.45,1.44)
        box("body",8,11.1,9.4,2.15,1.72,4.2)
        box("lamp",8,11.1,11.59,1.45,1.02,.26)
    path = root / ("models/item/" + name + ".json")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, separators=(",",":")) + "\n", encoding="utf-8")


make_item("pulse_rifle", False)
make_item("arc_cannon", True)
