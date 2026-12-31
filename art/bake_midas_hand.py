"""Export the left Midas gauntlet and its assembly clip for Blockbench and GeckoLib."""

import base64
import json
import math
from pathlib import Path
from uuid import NAMESPACE_URL, uuid5

from PIL import Image, ImageDraw

ART = Path(__file__).resolve().parent
NAME = "midas_hand"
CLIP = "animation.midas_hand.cast"
LENGTH = 7
SIZE = 128
FACES = ("north", "east", "south", "west", "up", "down")
METALS = {
    "gold": (190, 123, 32),
    "polished": (232, 173, 64),
    "edge": (249, 202, 102),
    "bronze": (125, 68, 23),
    "seal": (87, 47, 21),
}
image = Image.new("RGBA", (SIZE, SIZE))
ink = ImageDraw.Draw(image)


def color(rgb, brightness):
    return tuple(min(255, max(0, round(ch * brightness))) for ch in rgb)


def uid(name):
    return str(uuid5(NAMESPACE_URL, f"discman/{NAME}/{name}"))


def dump(path, payload):
    path.write_text(json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


for row, rgb in enumerate(METALS.values()):
    for column, tone in enumerate((1.10, .93, .90, .77, 1.24, .69)):
        for y in range(16):
            for x in range(16):
                streak = .18 * math.exp(-((x - .32 * y - 5) / 4.2) ** 2)
                grain = ((x * 53 + y * 137 + x * y * 17 + row * 11) % 29 - 14) / 440
                light = tone * (.94 + streak + .14 * (1 - y / 15) + grain)
                if x < 2 or y < 2:
                    light *= 1.16
                if x >= 14 or y >= 14:
                    light *= .73
                ink.point((column * 16 + x, row * 16 + y), color(rgb, light) + (255,))

# Ivory enamel field, coin milling and an original lion relief for the dorsal crest.
crest = Image.new("RGBA", (48, 48))
stamp = ImageDraw.Draw(crest)
for y in range(48):
    for x in range(48):
        dx, dy = x - 23.5, y - 23.5
        r = math.hypot(dx, dy)
        if r > 23.4:
            continue
        tone = 1.09 - (.57 * dx + .81 * dy) / 110
        base = (221, 175, 91) if r > 18 else (247, 221, 167)
        stamp.point((x, y), color(base, tone) + (255,))
stamp.ellipse((4, 4, 43, 43), outline="#975a29", width=1)
stamp.ellipse((6, 6, 41, 41), outline="#ffeab0", width=1)
for i in range(24):
    a = i * math.tau / 24
    stamp.line([(23.5 + math.cos(a) * r, 23.5 + math.sin(a) * r) for r in (19.9, 21.8)], fill="#825324")
mane = [(13, 14), (17, 15), (19, 10), (23, 13), (28, 10), (30, 15), (35, 14),
        (34, 20), (38, 22), (33, 25), (35, 30), (30, 31), (29, 35), (24, 38),
        (19, 34), (17, 35), (15, 30), (11, 30), (13, 26), (10, 22), (14, 20)]
stamp.polygon([(x + 1, y + 1) for x, y in mane], fill="#733d1b")
stamp.polygon(mane, fill="#bc7a21", outline="#e5a945")
stamp.polygon([(19, 15), (24, 16), (29, 15), (31, 21), (28, 29), (24, 33),
               (20, 29), (17, 24), (17, 20)], fill="#efb34d")
stamp.polygon([(18, 19), (23, 20), (24, 27), (20, 26), (18, 23)], fill="#ffe38d")
stamp.polygon([(24, 20), (29, 19), (28, 25), (25, 27)], fill="#d08a31")
stamp.line([(18, 21), (21, 22), (22, 21)], fill="#763f1b", width=1)
stamp.line([(26, 21), (27, 22), (29, 21)], fill="#763f1b", width=1)
stamp.polygon([(21, 26), (27, 26), (24, 29)], fill="#7a441c")
stamp.line([(21, 31), (24, 30), (27, 31)], fill="#8d4e1f", width=1)
image.paste(crest, (0, 80))

bones = {}
tracks = {}
labels = {}


def bone(name, pivot, parent=None):
    labels[name] = []
    bones[name] = {"name": name, "pivot": list(pivot), "cubes": []}
    if parent:
        bones[name]["parent"] = parent
    return name


def cube(group, label, material, origin, size, rotation=None, pivot=None, coin=False):
    row = list(METALS).index(material)
    uv = {face: {"uv": [col * 16 + 1, row * 16 + 1], "uv_size": [14, 14]}
          for col, face in enumerate(FACES)}
    if coin:
        uv["north"] = {"uv": [0, 80], "uv_size": [48, 48]}
        uv["south"] = {"uv": [0, 80], "uv_size": [48, 48]}
    part = {"origin": list(origin), "size": list(size), "uv": uv}
    if rotation:
        part.update(rotation=list(rotation), pivot=list(pivot))
    labels[group].append(label)
    bones[group]["cubes"].append(part)


def motion(group, channel, keys):
    tracks.setdefault(group, {})[channel] = {str(tick): list(value) for tick, value in keys}


def assembly(group, start, end, offset, spin):
    motion(group, "position", [(0, offset), (start, offset),
           (round(start + (end - start) * .67, 3), tuple(x * .17 for x in offset)), (end, (0, 0, 0))])
    motion(group, "rotation", [(0, spin), (start, spin), (end, (0, 0, 0))])
    motion(group, "scale", [(0, (.001,) * 3), (start, (.001,) * 3),
           (round(start + .10, 3), (.86,) * 3), (end, (1,) * 3)])


def octagon(group, label, material, y, h, width, depth):
    # The three crossing bars share an octagonal silhouette and preserve cube editing in Blockbench.
    cube(group, label + " core", material, (-width * .5, y, -depth * .322), (width, h, depth * .644))
    cube(group, label + " face", material, (-width * .326, y + .02, -depth * .5), (width * .652, h - .04, depth))
    for sign in (-1, 1):
        cube(group, label + " diagonal", material, (-width * .45, y + .04, -depth * .293),
             (width * .90, h - .08, depth * .586), (0, sign * 36, 0), (0, y, 0))


root = bone("root", (0, 0, 0))
hand = bone("gauntlet", (0, 0, 0), root)
palm = bone("palm", (0, 9, 0), hand)
octagon(palm, "Tapered palm", "gold", -5, 27, 45, 28)
octagon(palm, "Wrist seat", "bronze", 18, 13, 34, 23)
cube(palm, "Dorsal main plate", "polished", (-17, 1, -16), (34, 21, 4.5))
cube(palm, "Raised dorsal ridge", "edge", (-15, 19, -17.5), (30, 3.2, 4.8))
for side in (-1, 1):
    cube(palm, "Palm bevel", "edge", (side * 16 - 2, 2, -15), (4, 18, 5), (0, side * 31, side * 12), (side * 16, 11, -10))
    cube(palm, "Palm plating seam", "bronze", (side * 9.5 - .7, 4, -16.3), (1.4, 14, .9), (0, 0, side * 18), (side * 9.5, 9, -16))
assembly(palm, 1.00, 1.89, (0, -9, -47), (-27, 19, 7))

for i, (x, length, width) in enumerate(((-16.5, 21, 9), (-5.6, 28, 10.1), (5.7, 31, 10.8), (17.1, 27, 10.7))):
    knuckle = bone(f"knuckle_{i}", (x, -2, 1), hand)
    a = 1.04 + .14 * i
    assembly(knuckle, a, a + .68, (x * 1.5, -17 - i * 5, 19 - i * 9), (23 - i * 7, 14, (i - 1.5) * 21))
    # Preserve each plate's assembly turn and drive the later curl separately on the hinge.
    proximal = bone(f"finger_{i}", (x, -3, 0), knuckle)
    cube(proximal, "Gold finger sleeve", "gold", (x - width / 2, -length * .53, -7.5), (width, length * .53, 14))
    cube(proximal, "Beveled knuckle", "edge", (x - width * .43, -9, -10), (width * .86, 7.5, 4), (13, 0, 0), (x, -5, -8))
    middle = bone(f"middle_{i}", (x, -length * .49, 1), proximal)
    cube(middle, "Joint gasket", "seal", (x - width * .42, -length * .59, -6.8), (width * .84, length * .18, 13.1))
    cube(middle, "Middle plate", "polished", (x - width * .45, -length * .82, -7.5), (width * .9, length * .26, 13))
    tip = bone(f"tip_{i}", (x, -length * .80, 1.2), middle)
    cube(tip, "Rounded fingertip", "edge", (x - width * .38, -length - 1, -6), (width * .76, length * .23, 11))
    motion(proximal, "rotation", [(0, (-4, 0, (i - 1.4) * 4)), (3.45, (-8, 0, (i - 1.4) * 4)),
           (4.39, (59, 0, 0)), (4.65, (77, 0, 0)), (5.07, (66, 0, 0)), (5.8, (2, 0, 0))])
    motion(middle, "rotation", [(0, (9, 0, 0)), (3.5, (9, 0, 0)), (4.65, (52, 0, 0)), (5.8, (13, 0, 0))])
    motion(tip, "rotation", [(0, (3, 0, 0)), (3.5, (3, 0, 0)), (4.65, (26, 0, 0)), (5.8, (8, 0, 0))])

thumb_mount = bone("thumb_mount", (18, 9, 3), hand)
assembly(thumb_mount, 1.53, 2.19, (42, -14, 13), (-22, -36, 31))
thumb = bone("left_thumb", (18, 9, 3), thumb_mount)
cube(thumb, "Thumb saddle", "bronze", (17, 1, -2), (12, 14, 13), (0, -12, 31), (21, 8, 3))
cube(thumb, "Thumb dorsal plate", "polished", (22, -5, -5), (12.8, 16, 13), (0, -7, 32), (23, 4, 2))
thumb_tip = bone("thumb_tip", (27, -2, 3.5), thumb)
cube(thumb_tip, "Thumb end plate", "edge", (24, -14, -4.5), (10.6, 14, 11), (0, 4, 24), (27, -2, 3.5))
motion(thumb, "rotation", [(0, (-4, -18, 16)), (3.5, (-4, -18, 16)), (4.65, (36, 29, -24)), (5.85, (4, -18, 13))])
motion(thumb_tip, "rotation", [(0, (0, 0, 0)), (3.8, (0, 0, 0)), (4.65, (32, 0, -17)), (5.85, (0, 0, 0))])

wrist = bone("wrist", (0, 26, 0), hand)
octagon(wrist, "Wrist gasket", "seal", 22, 12, 34, 29)
octagon(wrist, "Wrist lock", "edge", 30, 7, 40, 35)
octagon(wrist, "Wrist collar", "polished", 36, 11, 42, 37)
assembly(wrist, 2.03, 2.58, (0, 21, 37), (38, -32, 12))

for i, (y, height, width, depth) in enumerate(((45, 18, 42, 38), (62, 18, 48, 42), (79, 19, 54, 46), (97, 18, 56, 49))):
    shell = bone(f"vambrace_{i}", (0, y + height / 2, 0), hand)
    octagon(shell, "Nested gold shell", "gold" if i % 2 == 0 else "polished", y, height, width, depth)
    octagon(shell, "Burnished seam", "edge", y + .5, 2.6, width + 1.6, depth + 1.6)
    octagon(shell, "Undercut", "bronze", y + height - 2.1, 2.3, width - .9, depth - .9)
    start = 2.24 + i * .20
    assembly(shell, start, start + .73, ((-1) ** i * (55 - 6 * i), 8 + i * 6, 23 - i * 14),
             (i * 13, (-1) ** i * 65, (-1) ** i * 26))

rim = bone("upper_rim", (0, 116, 0), hand)
octagon(rim, "Flared end cap", "bronze", 112, 7, 57, 48)
octagon(rim, "Turned gold rim", "polished", 118, 5, 58, 50)
octagon(rim, "Dark cuff lining", "seal", 121.5, 2.4, 49, 43)
assembly(rim, 2.94, 3.72, (0, 47, 18), (-52, 45, 12))

crest_group = bone("lion_crest", (0, 88, -25), hand)
cube(crest_group, "Embossed coin enamel", "gold", (-24, 64, -32.4), (48, 48, .8), coin=True)
for i in range(16):
    theta = math.tau * i / 16
    x, y = 23.3 * math.cos(theta), 88 + 23.3 * math.sin(theta)
    cube(crest_group, "Coin rim", "edge" if i % 4 < 3 else "polished",
         (x - 2.2, y - 4.96, -33.2), (4.4, 9.92, 3.7),
         (0, 0, math.degrees(theta)), (x, y, -31.4))
assembly(crest_group, 3.09, 3.77, (9, 24, -66), (-59, 28, -36))

motion(hand, "position", [(0, (0, 274, 0)), (1.0, (0, 269, 0)), (2.12, (0, 258, 0)), (3.77, (0, 247, 0)),
       (4.05, (0, 235, 0)), (4.30, (0, 182, 0)), (4.48, (0, 92, 0)), (4.65, (0, 23, 0)),
       (4.77, (0, 30, 0)), (5.17, (0, 25, 0)), (5.50, (0, 75, 0)), (6.10, (0, 204, 0)), (6.70, (0, 278, 0))])
motion(hand, "rotation", [(0, (-9, 0, -13)), (2.22, (-7, 7, -9)), (3.77, (-4, 5, 8)),
       (4.41, (0, 0, 4)), (4.65, (0, 0, 0)), (5.28, (1, -5, 5)), (6.60, (-8, -8, 16))])
motion(hand, "scale", [(0, (1,) * 3), (6.13, (1,) * 3), (6.80, (.001,) * 3)])

runtime = ART / "runtime"
png = runtime / "textures" / f"{NAME}.png"
image.save(png, optimize=True)
dump(runtime / "geo" / f"{NAME}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{
    "description": {"identifier": f"geometry.discman.{NAME}",
                    "texture_width": SIZE, "texture_height": SIZE,
                    "visible_bounds_width": 34, "visible_bounds_height": 34, "visible_bounds_offset": [0, 14, 0]},
    "bones": list(bones.values()),
}]})
dump(runtime / "animations" / f"{NAME}.animation.json", {"format_version": "1.8.0",
     "animations": {CLIP: {"loop": "hold_on_last_frame", "animation_length": LENGTH, "bones": tracks}}})

groups, tree, elements, animators = [], {}, [], {}
for name, data in bones.items():
    group_id = uid(name)
    groups.append({"uuid": group_id, "name": name, "origin": data["pivot"], "color": 0, "export": True,
                   "isOpen": False, "type": "group"})
    tree[name] = {"uuid": group_id, "isOpen": False, "children": []}
    for i, part in enumerate(data["cubes"]):
        cube_id = uid(f"{name}/{i}")
        faces = {}
        for face, coords in part["uv"].items():
            u, v = coords["uv"]
            w, h = coords["uv_size"]
            faces[face] = {"uv": [u, v, u + w, v + h], "texture": 0}
        element = {"uuid": cube_id, "name": labels[name][i], "type": "cube", "box_uv": False, "autouv": 0,
                   "from": part["origin"], "to": [round(x + size, 4) for x, size in zip(part["origin"], part["size"])],
                   "origin": part.get("pivot", data["pivot"]), "faces": faces}
        if "rotation" in part:
            element["rotation"] = part["rotation"]
        elements.append(element)
        tree[name]["children"].append(cube_id)
    if name not in tracks:
        continue
    keyframes = []
    for channel, values in tracks[name].items():
        for tick, value in values.items():
            if channel == "rotation":
                value = (-value[0], -value[1], value[2])
            elif channel == "position":
                value = (-value[0], value[1], value[2])
            keyframes.append({"channel": channel, "time": float(tick), "interpolation": "linear", "color": -1,
                              "uuid": uid(f"{name}/{channel}/{tick}"),
                              "data_points": [dict(zip("xyz", map(str, value)))]})
    animators[group_id] = {"name": name, "type": "bone", "rotation_global": False, "keyframes": keyframes}
for name, data in bones.items():
    if "parent" in data:
        tree[data["parent"]]["children"].append(tree[name])
dump(ART / "blockbench" / f"{NAME}.bbmodel", {
    "meta": {"format_version": "5.0", "model_format": "bedrock", "box_uv": False},
    "name": "Midas Left Gauntlet", "model_identifier": f"discman.{NAME}",
    "resolution": {"width": SIZE, "height": SIZE}, "visible_box": [34, 34, 14],
    "elements": elements, "groups": groups, "outliner": [tree[root]],
    "animations": [{"uuid": uid(CLIP), "name": CLIP, "loop": "hold", "length": LENGTH,
                    "snapping": 20, "selected": True, "saved": True, "animators": animators}],
    "textures": [{"name": png.name, "id": "0", "uuid": uid("texture"), "width": SIZE, "height": SIZE,
                  "uv_width": SIZE, "uv_height": SIZE, "visible": True, "internal": True,
                  "source": "data:image/png;base64," + base64.b64encode(png.read_bytes()).decode()}],
})
