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
    "client": ["SawPoseMixin", "FirstPersonSawMixin", "RhythmHotbarMixin", "RhythmInventoryMixin", "CineCameraMixin",
               "CineFovMixin", "CineSkyMixin", "CineFogMixin", "HideMixin"],
    "mixins": ["PowderSnowMixin", "MagmaCollisionMixin", "SawHitMixin"], "injectors": {"defaultRequire": 1}}))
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
    "netherite": ("netherite_ingot", (107, 90, 102)), "lapis": ("lapis_lazuli", (46, 91, 224)),
    "emerald": ("emerald", (47, 224, 106))}
for name, (item, color) in CENTER.items():
    recipe("disc_" + name, [" Q ", "ICI", " G "], {"Q": mc("quartz"), "I": mc("iron_ingot"),
        "C": mc(item), "G": mc("glass_pane")})
    rows = b""
    for y in range(16):
        rows += b"\0"
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = (dx * dx + dy * dy) ** 0.5
            if d > 7.6: px = (0, 0, 0, 0)
            elif d > 6.6: px = (20, 20, 26, 255)
            elif d < 1.3: px = (0, 0, 0, 0)
            elif d < 2.8: px = (210, 214, 224, 255)
            else:
                k = 1.35 if abs(dx + dy) < 2 else 0.75 if abs(dx - dy) < 2 else 1.0
                px = tuple(min(255, int(c * k)) for c in color) + (255,)
            rows += bytes(px)
    put(A + f"textures/item/disc_{name}.png", b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b""))
    put(A + f"models/item/disc_{name}.json", json.dumps({"parent": "builtin/entity", "gui_light": "front",
        "textures": {"particle": "discman:item/disc_" + name},
        "display": {"gui": view(8, -14, 0, [0, 0, 0], 1),
                    "ground": view(0, 0, 0, [0, 2, 0], .6),
                    "firstperson_righthand": view(7, -25, -8, [1, 2, 0], .75),
                    "firstperson_lefthand": view(7, -25, -8, [1, 2, 0], .75),
                    "thirdperson_righthand": view(0, -18, 0, [0, 3, 0], .75),
                    "thirdperson_lefthand": view(0, -18, 0, [0, 3, 0], .75)}}))

# ---- модель голема из Blockbench (GeckoLib) ----
for src, dst in (("golem.geo.json", "geo/golem.geo.json"), ("golem.animation.json", "animations/golem.animation.json"),
                 ("golem.png", "textures/entity/golem.png")):
    put(A + dst, open(src, "rb").read())

# Модели из проектов art/blockbench и анимации GeckoLib.
for source_dir, resource_dir, pattern in (
    ("geo", "geo", "*.geo.json"),
    ("animations", "animations", "*.animation.json"),
    ("textures", "textures/entity", "*.png"),
):
    for source in sorted(glob.glob(f"art/runtime/{source_dir}/{pattern}")):
        filename = os.path.basename(source)
        with open(source, "rb") as resource:
            put(f"{A}{resource_dir}/abilities/{filename}", resource.read())


# Панорамы и текстуры света для кат-сцен.
for source in sorted(glob.glob("art/atmosphere/*.png")):
    with open(source, "rb") as resource:
        destination = A + "textures/atmosphere/" + os.path.basename(source)
        put(destination, resource.read())
        put(destination + ".mcmeta", json.dumps({"texture": {"blur": True, "clamp": False}}))

for source in sorted(glob.glob("art/hud/*.png")):
    with open(source, "rb") as resource:
        destination = A + "textures/hud/" + os.path.basename(source)
        put(destination, resource.read())
        put(destination + ".mcmeta", json.dumps({"texture": {"blur": True, "clamp": True}}))
