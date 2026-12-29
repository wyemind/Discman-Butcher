# Раскладывает файлы по папкам проекта и создаёт ресурсы
import glob, json, os, re, struct, zlib

def put(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(data if isinstance(data, bytes) else data.encode("utf-8"))

for name in glob.glob("*.java"):
    package = re.search(r"package ([\w.]+);", open(name, encoding="utf-8").read()).group(1)
    put(f"src/main/java/{package.replace('.', '/')}/{name}", open(name, "rb").read())
R = "src/main/resources/"
A = R + "assets/discman/"
put(R + "fabric.mod.json", open("fabric.mod.json", "rb").read())
put(R + "discman.mixins.json", json.dumps({"required": True, "package": "discman.mixin", "compatibilityLevel": "JAVA_17",
    "client": ["SawPoseMixin", "FirstPersonSawMixin", "CineCameraMixin", "HideMixin", "HandledScreenAccessor", "HandledScreenMixin", "PhaseCollisionClientMixin"], "mixins": ["PowderSnowMixin"], "injectors": {"defaultRequire": 1}}))
NAMES = {"amethyst": "Аметистовый", "diamond": "Алмазный", "copper": "Медный", "gold": "Золотой",
         "netherite": "Незеритовый", "lapis": "Лазуритовый", "emerald": "Изумрудный"}
lang = {"item.discman.discman_butcher": "Discman Butcher", "key.discman.track": "Discman: следующая песня",
        "category.discman": "Discman", "key.discman.skill": "Discman: приём", "key.discman.ult": "Discman: ульта", "key.discman.skill2": "Discman: приём 2", "key.discman.golemjump": "Discman: прыжок голема"}
lang.update({f"item.discman.disc_{k}": v + " диск" for k, v in NAMES.items()})
put(A + "lang/ru_ru.json", json.dumps(lang, ensure_ascii=False))

def chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
put(A + "textures/item/white.png", b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
    + chunk(b"IDAT", zlib.compress((b"\0" + b"\xff" * 64) * 16)) + chunk(b"IEND", b""))

def view(rx, ry, rz, t, s):
    return {"rotation": [rx, ry, rz], "translation": t, "scale": [s, s, s]}
put(A + "models/item/discman_butcher.json", json.dumps({"parent": "builtin/entity", "gui_light": "front", "display": {
    "thirdperson_righthand": view(0, 0, 0, [0, 0, 0], 0), "thirdperson_lefthand": view(0, 0, 0, [0, 0, 0], 0),
    "firstperson_righthand": view(0, 105, 6, [0.5, 3.5, 0], 1.15),
    "firstperson_lefthand": view(0, 105, 6, [0.5, 3.5, 0], 1.15),
    "gui": view(0, 0, 40, [-2.6, -2.2, 0], 0.82), "ground": view(0, 0, 0, [0, 3, 0], 0.7),
    "fixed": view(0, 0, 40, [-3, -2.5, 0], 0.9)}}))
def recipe(name, pattern, key):
    put(R + f"data/discman/recipes/{name}.json", json.dumps({"type": "minecraft:crafting_shaped",
        "pattern": pattern, "key": key, "result": {"item": "discman:" + name}}))
def mc(n):
    return {"item": "minecraft:" + n}

recipe("discman_butcher", [" QI", "NBI", "SI "], {"Q": mc("quartz"), "I": mc("iron_ingot"),
    "N": mc("note_block"), "B": mc("blaze_rod"), "S": mc("stick")})

CENTER = {"amethyst": ("amethyst_shard", (164, 92, 232)), "diamond": ("diamond", (69, 230, 224)),
    "copper": ("copper_ingot", (224, 122, 74)), "gold": ("gold_ingot", (255, 210, 60)),
    "netherite": ("netherite_ingot", (139, 113, 132)), "lapis": ("lapis_lazuli", (46, 91, 224)),
    "emerald": ("emerald", (47, 224, 106))}

def blend(a, b, amount):
    amount = max(0.0, min(1.0, amount))
    return tuple(int(a[i] * (1.0 - amount) + b[i] * amount) for i in range(3))

import math
for name, (item, color) in CENTER.items():
    recipe("disc_" + name, [" Q ", "ICI", " G "], {"Q": mc("quartz"), "I": mc("iron_ingot"),
        "C": mc(item), "G": mc("glass_pane")})
    size = 128
    center = (size - 1) / 2.0
    rows = bytearray()
    for y in range(size):
        rows.append(0)
        for x in range(size):
            dx, dy = x - center, y - center
            distance = math.hypot(dx, dy)
            angle = math.atan2(dy, dx)
            if distance > 63.4:
                px = (0, 0, 0, 0)
            else:
                edge_alpha = 255 if distance < 62.5 else int(255 * (63.4 - distance) / 0.9)
                if distance > 59.0:
                    pulse = 0.5 + 0.5 * math.cos(angle * 2.0 - 0.8)
                    px = (*blend((24, 27, 38), (236, 244, 255), pulse * 0.82), edge_alpha)
                elif distance > 55.8:
                    groove = 0.5 + 0.5 * math.cos(angle * 24)
                    px = (*blend((35, 38, 48), (210, 221, 239), groove * 0.62), 255)
                else:
                    radial = max(0.48, 1.08 - distance / 190.0)
                    machining = 0.94 + 0.06 * math.sin(angle * 40 + distance * 0.8)
                    glow = 0.08 * (0.5 + 0.5 * math.sin(angle * 6 + distance * 0.11))
                    face = tuple(min(255, int(c * radial * machining + 255 * glow)) for c in color)
                    if abs(distance - 39.0) < 1.0:
                        face = blend(face, (225, 238, 255), 0.6)
                    if abs(distance - 31.0) < 1.0:
                        face = blend(face, (18, 22, 32), 0.62)
                    if distance < 17.0:
                        face = blend(face, (20, 23, 34), 0.80)
                    if distance < 12.0:
                        gem = 0.72 + 0.28 * max(0.0, math.cos(angle * 4))
                        face = tuple(min(255, int(c * gem + 255 * (1 - gem) * 0.25)) for c in color)
                    if distance < 4.0:
                        face = (245, 249, 255)
                    notch = abs(distance - 53.0) < 1.8 and abs(math.sin(angle * 4)) < 0.055
                    if notch:
                        face = blend(face, (12, 15, 23), 0.78)
                    px = (*face, 255)
            rows.extend(px)
    put(A + f"textures/item/disc_{name}.png", b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(bytes(rows), 9)) + chunk(b"IEND", b""))
    put(A + f"models/item/disc_{name}.json", json.dumps({"parent": "minecraft:item/generated",
        "textures": {"layer0": "discman:item/disc_" + name}}))

# ---- модель голема из Blockbench (GeckoLib) ----
for src, dst in (("golem.geo.json", "geo/golem.geo.json"), ("golem.animation.json", "animations/golem.animation.json"),
                 ("golem.png", "textures/entity/golem.png")):
    put(A + dst, open(src, "rb").read())
