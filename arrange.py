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
    "client": ["SawPoseMixin"], "injectors": {"defaultRequire": 1}}))
put(A + "lang/ru_ru.json", json.dumps({"item.discman.discman_butcher": "Discman Butcher",
    "key.discman.track": "Discman: следующая песня", "category.discman": "Discman"}, ensure_ascii=False))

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
put(R + "data/discman/recipes/discman_butcher.json", json.dumps({"type": "minecraft:crafting_shaped",
    "pattern": ["III", " J ", "  #"], "key": {"I": {"item": "minecraft:iron_ingot"},
    "J": {"item": "minecraft:jukebox"}, "#": {"item": "minecraft:stick"}},
    "result": {"item": "discman:discman_butcher"}}))
