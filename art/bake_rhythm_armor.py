"""Build the editable Blockbench project, GeckoLib armor and inventory sprites."""

import base64
import json
from pathlib import Path
from uuid import NAMESPACE_URL, uuid5

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent
RUNTIME = ROOT / "runtime"
NAME = "rhythm_armor"
WIDTH, HEIGHT = 128, 256
FACES = ("north", "east", "south", "west", "up", "down")
METALS = {
    "steel": (98, 116, 128),
    "gunmetal": (60, 74, 88),
    "slate": (40, 52, 70),
    "carbon": (24, 31, 45),
    "copper": (137, 65, 36),
    "rubber": (52, 35, 44),
    "brass": (169, 110, 53),
    "light": (244, 250, 255),
}
# These rows are used only by existing plates which can change finish.
GILDING = {
    ("hands", "steel"): (216, 159, 73),
    ("hands", "slate"): (175, 114, 46),
    ("trim", "steel"): (193, 128, 53),
}
BASE_ROWS = {name: index for index, name in enumerate(METALS)}
GOLD_ROWS = {finish: len(METALS) + index for index, finish in enumerate(GILDING)}


def shade(rgb, brightness):
    return tuple(min(255, max(0, round(ch * brightness))) for ch in rgb)


def paint_row(ink, row, rgb, unshaded=False):
    for col, tone in enumerate((1.03, .86, 1, .91, 1.16, .69)):
        start_x, start_y = col * 16, row * 16
        for y in range(16):
            for x in range(16):
                grain = ((x * 53 + y * 137 + x * y * 17 + row * 11) % 29 - 14) / 157
                light = tone * (.97 + .18 * (1 - y / 15) + grain)
                if not unshaded:
                    if y < 2 or x == 0:
                        light *= 1.18
                    if y >= 14 or x == 15:
                        light *= .67
                    if (x + 2 * y + row) % 43 == 7:
                        light *= .77
                ink.point((start_x + x, start_y + y), shade(rgb, light) + (255,))


texture = Image.new("RGBA", (WIDTH, HEIGHT), (255, 255, 255, 255))
texels = ImageDraw.Draw(texture)
for material, rgb in METALS.items():
    paint_row(texels, BASE_ROWS[material], rgb, material == "light")
texels.rectangle((0, 0, 1, 1), fill="white")  # Mount meshes sample the white texel.
for finish, material in GILDING:
    y = BASE_ROWS[material] * 16
    texture.paste(texture.crop((0, y, 16 * len(FACES), y + 16)), (0, GOLD_ROWS[finish, material] * 16))

gold_textures = {}
for variant, finishes in (("gilded_hands", {"hands"}), ("gilded_trim", {"hands", "trim"})):
    gold = texture.copy()
    ink = ImageDraw.Draw(gold)
    for (finish, material), rgb in GILDING.items():
        if finish in finishes:
            paint_row(ink, GOLD_ROWS[finish, material], rgb)
    gold_textures[variant] = gold

bones = {}


def bone(name, pivot, parent=None):
    bones[name] = {"name": name, "pivot": list(pivot), "cubes": []}
    if parent:
        bones[name]["parent"] = parent
    return name


def part(group, label, material, origin, size, rotation=0, gilding=None):
    row = BASE_ROWS[material] if gilding is None else GOLD_ROWS[gilding, material]
    uv = {face: {"uv": [col * 16 + 1, row * 16 + 1], "uv_size": [14, 14]}
          for col, face in enumerate(FACES)}
    cube = {"origin": list(origin), "size": list(size), "uv": uv}
    if rotation:
        cube["pivot"] = [round(a + b / 2, 4) for a, b in zip(origin, size)]
        cube["rotation"] = [0, 0, rotation]
    bones[group]["cubes"].append((label, cube))


def lamp(parent, label, band, origin, size):
    glow = bone(f"neon_{label}_{band}", (0, 0, 0), parent)
    part(glow, label, "light", origin, size)


head = bone("armorHead", (0, 24, 0))
body = bone("armorBody", (0, 24, 0))
part(head, "Helmet shell", "gunmetal", (-4.35, 24, -4.25), (8.7, 8.25, 8.48))
part(head, "Under the lenses", "carbon", (-4.26, 25.1, -4.66), (8.52, 6.05, .72))
part(head, "Crown", "steel", (-3.82, 31.7, -3.76), (7.64, 1.06, 7.4))
part(head, "Crown channel", "slate", (-1.38, 32.63, -3.44), (2.76, .23, 6.42))
part(head, "Brow between lenses", "steel", (-.52, 26.4, -4.91), (1.04, 5.38, .77))
part(head, "Grille", "carbon", (-1.35, 24.36, -4.96), (2.7, 1.77, .98))
for i in range(3):
    part(head, "Grille louver", "steel", (-1.10, 24.59 + i * .42, -5.04), (2.20, .15, .16))
for side in (-1, 1):
    x = side * 2.26
    part(head, "Visor rim", "steel", (x - 1.81, 31.15, -4.98), (3.62, .68, .68))
    part(head, "Chin cheek", "gunmetal", (x - 1.63, 24.43, -4.65), (3.26, 1.16, .78), side * 10)
    lamp(head, f"visor_{side}", 0 if side < 0 else 1, (x - 1.73, 26.06, -4.77), (3.46, 5.09, .27))
    for row in range(3):
        part(head, "Visor shutter", "gunmetal", (x - 1.74, 26.45 + row * 1.49, -5.07),
             (3.48, .57, .43))
    outer = side * 4.37
    part(head, "Comms bracket", "carbon", (outer - .46, 26.75, -1.73), (.92, 3.91, 3.61))
    part(head, "Comms cover", "brass", (outer - .59, 27.1, -1.38), (1.18, 3.05, 2.92))
    lamp(head, f"comms_{side}", 2, (outer - .64, 28.0, -1.44), (1.28, .71, .31))
    part(head, "Temple guard", "steel", (x - 1.49, 28.05, 4.17), (2.98, 2.58, .54))

part(body, "Undersuit", "carbon", (-4.12, 12.02, -2.13), (8.24, 11.80, 4.53))
part(body, "Collar", "steel", (-3.55, 22.88, -2.74), (7.10, .93, 5.34))
part(body, "Sternum socket", "slate", (-1.65, 16.03, -3.10), (3.30, 5.92, 1.05))
part(body, "Sternum frame", "steel", (-1.26, 18.71, -3.48), (2.52, 2.57, .80), gilding="trim")
part(body, "Power cell", "carbon", (-.86, 18.97, -3.64), (1.72, 2.05, .40))
lamp(body, "sternum", 1, (-.41, 19.22, -3.74), (.82, 1.57, .25))
for side in (-1, 1):
    x = side * 2.72
    part(body, "Pectoral plating", "gunmetal", (x - 1.72, 18.5, -2.96), (3.44, 3.72, 1.13), side * 7)
    part(body, "Collar clasp", "brass", (x - .50, 22.1, -3.23), (1, .71, .66))
    lamp(body, f"clavicle_{side}", 0, (x - 1.31, 21.64, -3.14), (2.62, .28, .23))
    part(body, "Rib segment", "steel", (x - 1.5, 16.99, -2.87), (3.0, 1.21, .94), side * 12)
    lamp(body, f"rib_{side}", 2, (x - 1.30, 16.43, -2.87), (2.60, .28, .53))
    lamp(body, f"drop_{side}", 2, (side * 1.6 - .14, 15.36, -2.91), (.28, 1.25, .48))
    part(body, "Abdominal plate", "slate", (x - 1.40, 14.93, -2.67), (2.8, 1.12, .91), side * -7)
    part(body, "Return line", "copper", (side * 4.12 - .25, 15.35, -1.98), (.5, 3.6, .59), side * 8)
    for j in range(3):
        part(body, "Heat sink", "steel", (side * 3.83 - .37, 17.1 + j * 1.0, -.62), (.74, .38, 2.28))

# The chestpiece carries both the back drives and the buckled cartridge belt.
part(body, "Shock mount", "carbon", (-4.63, 15.35, 2.20), (9.26, 8.19, 1.0))
part(body, "Drive bridge", "steel", (-.36, 16.23, 3.07), (.72, 6.85, 1.92))
# Bedrock's positive X appears on the player's left in the worn armor.
for index, side in enumerate((1, -1)):
    x = side * 2.45
    side_name = "Left" if index == 0 else "Right"
    part(body, "Drive enclosure", "gunmetal", (x - 2.28, 15.96, 2.93), (4.56, 7.03, 1.62))
    part(body, "Recessed well", "carbon", (x - 2.04, 17.58, 4.45), (4.08, 4.64, .33))
    part(body, "Top cap", "steel", (x - 2.12, 22.20, 3.62), (4.24, .79, 1.63))
    part(body, "Bottom cap", "steel", (x - 2.14, 16.00, 3.73), (4.28, .72, 1.45))
    part(body, "Meter recess", "carbon", (x - 1.85, 16.69, 4.61), (3.7, 1.23, .49))
    part(body, "Drive upper lock", "brass", (x - .53, 22.12, 4.83), (1.06, .48, .48))
    for rail in (-1, 1):
        part(body, "Case corner guard", "steel", (x + rail * 2.04 - .24, 18.15, 4.56), (.48, 3.68, .57))
        lamp(body, f"drive_{index}_{rail}", index + 2, (x + rail * 2.00 - .13, 18.55, 5.12), (.26, 2.88, .11))
    part(body, "Drive contrast panel", "slate", (x - 1.86, 17.91, 4.65), (3.72, 4.13, .15))
    bone(f"receiver{side_name}", (x, 20.05, 4.92), body)
    for j in range(4):
        bx = x - 1.30 + j * .72
        meter = bone(f"meter{side_name}_{j}", (bx, 16.90, 5.14), body)
        part(meter, "VU bar", "light", (bx - .19, 16.90, 5.09), (.38, .83, .11))
    part(body, "Reinforcing cable", "copper", (side * 4.43 - .23, 21.00, 2.49), (.46, 2.62, .59), side * -18)

part(body, "Utility belt", "carbon", (-4.52, 11.91, -2.71), (9.04, 1.78, 5.88))
part(body, "Belt buckle", "steel", (-.74, 11.90, -3.13), (1.48, 1.58, .54))
lamp(body, "belt_buckle", 3, (-.36, 12.44, -3.26), (.72, .36, .18))
for slot, (side, z) in enumerate(((1, -1.30), (1, 1.36), (-1, -1.30), (-1, 1.36))):
    x = side * 4.65
    part(body, "Side magazine", "carbon", (x - .47, 11.03, z - 1.22), (.94, 2.71, 2.44))
    part(body, "Cartridge latch", "brass", (x - .56, 13.18, z - .98), (1.12, .48, 1.96))
    part(body, "Cartridge guard", "gunmetal", (x - .55, 11.01, z - 1.10), (1.10, .45, 2.20))
    bone(f"beltDisc{slot}", (side * 5.18, 12.10, z), body)

# Carved visor frame, ventilated collar and layered shoulder plates.
for side in (-1, 1):
    x = side * 2.26
    part(head, "Armored visor brow", "steel", (x - 1.74, 30.95, -5.20), (3.48, .53, .58), side * -11)
    part(head, "Visor cheek ledge", "steel", (x - 1.64, 25.57, -5.10), (3.28, .47, .51), side * 9)
    part(head, "Rear shell bevel", "slate", (x - 1.83, 24.14, 4.13), (3.66, 3.08, .63), side * -7)
    part(head, "Rear radiator", "copper", (x - .61, 25.3, 4.72), (1.22, 1.26, .24))
    part(body, "Collar ribs", "brass", (side * 1.32 - .38, 22.55, -3.58), (.76, .64, .79))
    for j in range(3):
        part(body, "Chest cooling fin", "steel", (x - 1.09, 17.90 - .61 * j, -3.20), (2.18 - j * .24, .24, .48), side * 8)

for side, name in ((-1, "Right"), (1, "Left")):
    x = side * 6.04
    arm = bone(f"armor{name}Arm", (side * 5, 22, 0))
    part(arm, "Arm sleeve", "carbon", (x - 2.15, 11.78, -2.18), (4.3, 12.04, 4.35))
    part(arm, "Shoulder hub", "gunmetal", (x - 2.6, 19.34, -2.52), (5.20, 4.68, 5.06))
    part(arm, "Shoulder bevel", "steel", (x - 2.46, 22.0, -2.75), (4.92, 1.65, 5.43), side * 8)
    part(arm, "Outer shoulder bevel", "steel", (x + side * 1.65 - .91, 20.25, -2.37), (1.82, 2.45, 4.75), side * -24)
    part(arm, "Shoulder edge channel", "copper", (x + side * 1.71 - .33, 22.18, -2.80), (.66, .38, 5.40), side * -20)
    part(arm, "Shoulder face", "slate", (x - 1.74, 20.29, -2.75), (3.48, 1.66, .64), side * 10)
    lamp(arm, f"arm_{name}", 1, (x - 1.39, 21.05, -2.88), (2.78, .35, .28))
    part(arm, "Servo cable", "copper", (side * 8.16 - .31, 17.1, -1.33), (.62, 4.46, .71), side * -9)
    part(arm, "Arm cuff", "steel", (x - 2.30, 17.44, -2.4), (4.60, 1.45, 4.68), gilding="trim")
    part(arm, "Forearm shell", "gunmetal", (x - 2.37, 13.43, -2.50), (4.74, 4.02, 4.92))
    part(arm, "Forearm blade", "slate", (x - 1.68, 14.15, -2.79), (3.36, 2.69, .58), side * -12, gilding="hands")
    lamp(arm, f"gauntlet_{name}", 3, (x - .20, 14.79, -3.02), (.40, 1.42, .24))
    for j in range(4):
        part(arm, "Gauntlet knuckle", "steel", (x - 2.06 + j * 1.04, 12.20 + (j % 2) * .17, -2.52), (.91, 1.03, 1.23), gilding="hands")

    x = side * 1.99
    leg = bone(f"armor{name}Leg", (x, 12, 0))
    part(leg, "Leg liner", "carbon", (x - 2.05, .30, -2.19), (4.1, 11.8, 4.37))
    part(leg, "Thigh plate", "gunmetal", (x - 1.82, 7.41, -2.57), (3.64, 4.17, 1.25), side * -6)
    lamp(leg, f"thigh_{name}", 2, (x - 1.16, 8.14, -2.82), (2.32, .35, .43))
    part(leg, "Kneepad", "steel", (x - 1.94, 5.34, -2.85), (3.88, 2.1, 1.45), side * 5)
    part(leg, "Knee panel", "slate", (x - 1.34, 5.74, -3.02), (2.68, 1.26, .6), side * 5)
    part(leg, "Calf guard", "gunmetal", (x - 1.82, 2.25, 1.73), (3.64, 5.16, 1.03))
    part(leg, "Calf flex line", "copper", (side * 3.54 - .15, 4.17, 2.64), (.3, 2.12, .26))

    boot = bone(f"armor{name}Boot", (x, 12, 0))
    part(boot, "Boot body", "gunmetal", (x - 2.13, .07, -2.65), (4.26, 4.0, 4.88))
    part(boot, "Outsole", "carbon", (x - 2.28, -.16, -3.43), (4.56, .68, 5.85))
    part(boot, "Angular toe", "steel", (x - 1.96, .54, -3.44), (3.92, 1.25, 1.72))
    part(boot, "Shin panel", "slate", (x - 1.86, 1.68, -2.91), (3.72, 1.93, 1.21))
    lamp(boot, f"boot_{name}", 4, (x - 1.36, 2.12, -3.06), (2.72, .37, .33))
    part(boot, "Ankle guard", "steel", (side * 3.89 - .30, 1.59, -.85), (.60, 1.34, 1.7))


def uid(key):
    return str(uuid5(NAMESPACE_URL, f"discman/{NAME}/{key}"))


def dump(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


texture_path = RUNTIME / "textures" / f"{NAME}.png"
texture.save(texture_path, optimize=True)
for variant, gold in gold_textures.items():
    gold.save(RUNTIME / "textures" / f"{NAME}.{variant}.png", optimize=True)
geo = [{**data, "cubes": [cube for _, cube in data["cubes"]]} for data in bones.values()]
dump(RUNTIME / "geo" / f"{NAME}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{
    "description": {"identifier": f"geometry.{NAME}", "texture_width": WIDTH, "texture_height": HEIGHT,
                    "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1, 0]},
    "bones": geo,
}]})
dump(RUNTIME / "animations" / f"{NAME}.animation.json", {"format_version": "1.8.0", "animations": {}})

groups, outliner, elements = {}, {}, []
for name, data in bones.items():
    group_id = uid(name)
    groups[name] = {"uuid": group_id, "name": name, "origin": data["pivot"], "color": 0, "export": True,
                    "isOpen": False, "type": "group"}
    outliner[name] = {"uuid": group_id, "isOpen": False, "children": []}
    for index, (label, cube) in enumerate(data["cubes"]):
        cube_id = uid(f"{name}/{index}")
        faces = {}
        for face, coords in cube["uv"].items():
            u, v = coords["uv"]
            w, h = coords["uv_size"]
            faces[face] = {"uv": [u, v, u + w, v + h], "texture": 0}
        element = {"name": label, "uuid": cube_id, "type": "cube", "box_uv": False, "rescale": False,
                   "from": cube["origin"], "to": [round(x + size, 4) for x, size in zip(cube["origin"], cube["size"])],
                   "origin": cube.get("pivot", data["pivot"]), "faces": faces, "autouv": 0}
        if "rotation" in cube:
            element["rotation"] = cube["rotation"]
        elements.append(element)
        outliner[name]["children"].append(cube_id)
roots = []
for name, data in bones.items():
    if "parent" in data:
        outliner[data["parent"]]["children"].append(outliner[name])
    else:
        roots.append(outliner[name])

dump(ROOT / "blockbench" / f"{NAME}.bbmodel", {"meta": {"format_version": "5.0", "model_format": "bedrock", "box_uv": False},
    "name": "Rhythm Armor", "model_identifier": f"discman.{NAME}", "resolution": {"width": WIDTH, "height": HEIGHT},
    "elements": elements, "groups": list(groups.values()), "outliner": roots, "animations": [],
    "textures": [{"name": f"{NAME}.png", "id": "0", "uuid": uid("texture"), "width": WIDTH, "height": HEIGHT,
                  "uv_width": WIDTH, "uv_height": HEIGHT, "visible": True, "internal": True,
                  "source": "data:image/png;base64," + base64.b64encode(texture_path.read_bytes()).decode()}]})

# Inventory artwork uses the same silhouette and trims as the worn set.
icons = ROOT / "armor_icons"
icons.mkdir(exist_ok=True)
for piece in ("helmet", "chestplate", "leggings", "boots"):
    image = Image.new("RGBA", (32, 32))
    ink = ImageDraw.Draw(image)
    outline, frame, plate, shade_color = "#111824", "#8497ab", "#4d6176", "#253247"
    if piece == "helmet":
        ink.polygon([(6, 5), (11, 2), (23, 3), (27, 8), (27, 24), (23, 29), (9, 28), (5, 23)], fill=outline)
        ink.polygon([(7, 7), (12, 4), (23, 5), (25, 9), (24, 25), (9, 26), (7, 22)], fill=plate)
        ink.rectangle((9, 10, 23, 21), fill=shade_color)
        for x in (9, 18):
            ink.rectangle((x, 11, x + 5, 19), fill="#30d5d6")
            ink.rectangle((x, 12, x + 4, 13), fill="#b9ffeb")
            ink.rectangle((x, 15, x + 5, 16), fill=frame)
        ink.rectangle((14, 22, 19, 26), fill=outline)
        ink.line((9, 7, 22, 7), fill=frame, width=2)
    elif piece == "chestplate":
        ink.polygon([(4, 5), (11, 3), (14, 7), (18, 7), (21, 3), (28, 5), (30, 15), (25, 16), (24, 28), (7, 28), (7, 17), (2, 15)], fill=outline)
        ink.polygon([(5, 7), (10, 5), (13, 10), (19, 10), (22, 5), (27, 7), (27, 13), (23, 14), (22, 26), (9, 26), (9, 14), (4, 13)], fill=plate)
        ink.polygon([(9, 15), (15, 17), (21, 15), (22, 23), (19, 26), (11, 26), (9, 23)], fill=shade_color)
        ink.line((6, 9, 10, 9, 13, 13, 13, 19, 10, 21), fill="#ec6775", width=2)
        ink.line((25, 9, 22, 9, 19, 13, 19, 19, 22, 21), fill="#58f2cf", width=2)
        ink.rectangle((15, 13, 17, 17), fill="#ffd57c")
        ink.line((11, 24, 21, 24), fill=frame, width=2)
    elif piece == "leggings":
        ink.polygon([(5, 4), (27, 4), (27, 27), (18, 28), (16, 15), (14, 28), (5, 27)], fill=outline)
        for x, color in ((7, "#43e4ba"), (19, "#81a8ff")):
            ink.polygon([(x, 8), (x + 6, 10), (x + 5, 25), (x, 25)], fill=plate)
            ink.rectangle((x, 16, x + 5, 19), fill=frame)
            ink.line((x, 12, x + 4, 12), fill=color, width=2)
        ink.rectangle((7, 6, 25, 8), fill=frame)
        ink.rectangle((13, 6, 18, 10), fill="#b4794d")
    else:
        for x, color in ((3, "#a979ff"), (17, "#608dff")):
            ink.polygon([(x + 2, 8), (x + 12, 8), (x + 12, 21), (x + 13, 26), (x, 26), (x, 21), (x + 2, 18)], fill=outline)
            ink.rectangle((x + 4, 10, x + 10, 21), fill=plate)
            ink.rectangle((x + 2, 21, x + 11, 24), fill=frame)
            ink.line((x + 4, 16, x + 10, 16), fill=color, width=2)
    image.save(icons / f"rhythm_{piece}.png", optimize=True)
