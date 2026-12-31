# Раскладывает файлы по папкам проекта и создаёт ресурсы
import glob, json, math, os, re, struct, zlib
from palace_templates import TITLES, write_palaces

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
               "CineFovMixin", "CineSkyMixin", "CineFogMixin", "HideMixin", "StatueRenderMixin", "PassiveArmorFireMixin", "PassiveArmorOverlayMixin", "RecordClientWorldMixin",
               "RecordCameraMixin", "RecordKeyboardMixin", "RecordPlayerRenderMixin"],
    "mixins": ["PowderSnowMixin", "MagmaCollisionMixin", "SawHitMixin", "GoldStatueMixin",
               "StatueMovementMixin", "StatueAiMixin", "DiscPassivesMixin", "PassiveArmorMixin", "VillagerTradeMixin", "RecordGravityLivingMixin",
               "RecordGravityEntityMixin", "RecordGravityNetworkMixin", "RecordWorldTickMixin"], "injectors": {"defaultRequire": 1}}))
NAMES = {"amethyst": "Аметистовый", "diamond": "Алмазный", "copper": "Медный", "gold": "Золотой",
         "netherite": "Незеритовый", "lapis": "Лазуритовый", "emerald": "Изумрудный"}
lang = {"item.discman.discman_butcher": "Discman Butcher", "key.discman.track": "Discman: следующая песня",
        "category.discman": "Discman", "key.discman.skill": "Discman: приём", "key.discman.ult": "Discman: ульта", "key.discman.skill2": "Discman: приём 2"}
lang.update({f"item.discman.disc_{k}": v + " диск" for k, v in NAMES.items()})
lang["effect.discman.gold_statue"] = "Позолота Мидаса"
armor_text = {
    "block.discman.disc_stand": ("Коллекционный стенд", "Disc Collection Stand"),
    "block.discman.disc_projector": ("Дисковый проектор", "Disc Projector"),
    "item.discman.shoulder_player": ("Наплечный плеер", "Shoulder Player"),
    "item.discman.shoulder_record": ("Попутчик: %s", "Companion: %s"),
    "message.discman.shoulder_hint": ("Shift + ПКМ с диском в другой руке; носи плеер во второй руке",
                                     "Sneak + use with a disc in the other hand; carry the player offhand"),
    "message.discman.display_occupied": ("Ячейка занята. Shift + ПКМ пустой рукой — достать диск",
                                        "Slot occupied. Sneak + use with an empty hand to eject."),
    "message.discman.display_active": ("Выбран %s", "Selected %s"),
    "message.discman.display_off": ("Выключен", "Powered off"),
    "message.discman.projector_hint": ("Вставь диск или поставь рядом полный стенд",
                                      "Insert a disc or place a complete stand next to the projector"),
    "hud.discman.companion.amethyst": ("Проход", "Passage"),
    "hud.discman.companion.diamond": ("Открытая руда", "Exposed ore"),
    "hud.discman.companion.copper": ("Неактивный провод", "Unpowered wire"),
    "hud.discman.companion.gold": ("Золото", "Gold"),
    "hud.discman.companion.netherite": ("Лава", "Lava"),
    "hud.discman.companion.lapis": ("Воздух", "Air"),
    "hud.discman.companion.emerald": ("Житель", "Villager"),
    "item.discman.rhythm_helmet": ("Шлем Discman", "Rhythm Helmet"),
    "item.discman.rhythm_chestplate": ("Кираса Discman", "Rhythm Chestplate"),
    "item.discman.rhythm_leggings": ("Поножи Discman", "Rhythm Leggings"),
    "item.discman.rhythm_boots": ("Ботинки Discman", "Rhythm Boots"),
    "key.discman.golemjump": ("Discman: зацеп / прыжок голема", "Discman: Grapple / Golem Jump"),
    "key.discman.armor": ("Discman: диски брони", "Discman: Armor Discs"),
    "screen.discman.armor": ("Диски брони", "Armor Discs"),
    "screen.discman.receivers": ("Активные приёмники", "Active drives"),
    "screen.discman.storage": ("Хранилище нагрудника", "Chestplate Storage"),
    "screen.discman.storage_inactive": ("В хранилище пассивка диска выключена", "Stored discs grant no passive"),
    "screen.discman.belt": ("Пояс · запас", "Belt storage"),
    "screen.discman.receiver_empty": ("Приёмник даёт пассивку диска", "This drive grants its disc's passive"),
    "screen.discman.belt_swap": ("Shift + клик — обмен с резаком", "Shift-click to swap with the saw"),
    "screen.discman.belt_inactive": ("На поясе пассивка выключена", "Passives are inactive in belt storage"),
    "message.discman.equip_chestplate": ("Надень кирасу Discman", "Equip the Rhythm Chestplate"),
    "message.discman.hold_saw": ("Возьми Discman Butcher в основную руку", "Hold Discman Butcher in your main hand"),
    "message.discman.casting": ("Дождись конца способности", "Wait for the ability to finish"),
    "message.discman.empty_receivers": ("Вставь диск в приёмник через Shift + R", "Use Sneak + R to load a drive"),
    "message.discman.swapped": ("Диск в резаке: %s", "Saw disc: %s"),
    "passive.discman.amethyst": ("Каждые 4 попадания дают сердце щита на 12 с, максимум 5", "Every 4 hits grant one shield heart for 12s, up to 5"),
    "passive.discman.diamond": ("Ходьба по воде, скорость на льду и защита от замерзания", "Walk on water, move faster on ice and resist freezing"),
    "passive.discman.copper": ("Грозовой отклик: +20% по той же цели в следующий бит", "Thunder Return: +20% against the same target on the next beat"),
    "passive.discman.gold": ("Шанс добыть золото за убийство моба", "Chance to earn gold from mob kills"),
    "passive.discman.netherite": ("Огнестойкость, ходьба по лаве и двойной прыжок", "Fire resistance, lava walking and a double jump"),
    "passive.discman.lapis": ("Под водой: ×2 урон, дыхание, зрение и быстрое плавание", "Underwater: double damage, breathing, vision and faster swimming"),
    "passive.discman.emerald": ("Скидки у жителей", "Villager discounts"),
}
palace_text = {
    "cleared": ("Пройди три зала и активируй приёмник нужным диском.", "Clear the three halls and activate the receiver with its disc."),
    "direction.north": ("север", "north"), "direction.east": ("восток", "east"),
    "direction.south": ("юг", "south"), "direction.west": ("запад", "west"),
    "needs_disc": ("Поднеси к приёмнику %s", "Hold the %s at the receiver"),
    "entry": ("Вход открыт. В каждом зале есть панель с подсказкой.", "Entry open. Use the panel in each hall for a clue."),
    "previous": ("Сначала пройди предыдущий зал.", "Clear the previous hall first."),
    "done": ("Зал пройден. Следующие ворота открыты.", "Hall cleared. The next gate is open."),
    "vault": ("Дворец пройден. Приёмник подтвердил твой диск.", "Palace cleared. The receiver recognized your disc."),
    "copper": ("Башни слева направо: %s, %s, %s. ПКМ поворачивает башню.", "Towers from left to right: %s, %s, %s. Use to rotate each tower."),
    "tower": ("Башня %s направлена на %s", "Tower %s points %s"),
    "gold_0": ("Положи все шесть гирь. Каждая чаша тяжелее предыдущей на одну гирю. Shift + ПКМ снимает гирю.",
               "Use all six weights. Each scale is one heavier than the one before. Sneak + use takes a weight off."),
    "gold_1": ("Положи все шесть гирь поровну на крайние чаши. Среднюю оставь пустой.",
               "Share all six weights equally between the outer pans. Leave the middle empty."),
    "gold_2": ("Положи все шесть гирь. Средняя чаша тяжелее левой на одну, а правая легче левой на одну.",
               "Use all six weights. Middle is one heavier than left, and right is one lighter than left."),
    "weights": ("Чаши %s / %s / %s, в лотке осталось %s", "Pans %s / %s / %s. Weights in tray: %s"),
    "diamond": ("Щёлкай по зеркалам и направь луч в дальний фонарь.", "Flip the mirrors and guide the beam into the far lamp."),
    "lapis_0": ("Открой крайние шлюзы, средний закрой. Поднимись к панели на пузырях.",
                "Open the outer sluices and close the middle one. Ride the bubbles to the panel."),
    "lapis_1": ("Открой левый и средний шлюзы. Затем поднимись к панели.",
                "Open the left and middle sluices, then rise to the panel."),
    "lapis_2": ("Открой средний и правый шлюзы. Затем поднимись к панели.",
                "Open the middle and right sluices, then rise to the panel."),
    "lapis_route": ("Шлюз переключён. Потоку ещё не хватает давления.", "Valve switched. The lift still lacks pressure."),
    "lapis_no_flow": ("Сначала настрой шлюзы внизу.", "Set the sluices below first."),
    "lapis_lift": ("Поток поднялся. Доберись до верхней панели.", "Current established. Reach the upper panel."),
    "emerald_0": ("Пробуди левый корень и перейди к цветку за разломом.", "Grow the left root and cross to the blossom."),
    "emerald_1": ("Пробуди правый корень и перейди к цветку за разломом.", "Grow the right root and cross to the blossom."),
    "emerald_2": ("Пробуди средний корень и перейди к цветку за разломом.", "Grow the middle root and cross to the blossom."),
    "emerald_dormant": ("Цветок ждёт, пока нужный корень дорастёт до уступа.", "The blossom is waiting for the right root to reach the ledge."),
    "netherite_0": ("Подай лаву по левому и среднему каналам. Затем запусти отливку на наковальне.",
                    "Feed the left and middle lava channels, then cast at the forge."),
    "netherite_1": ("Подай лаву по среднему и правому каналам. Затем запусти отливку.",
                    "Feed the middle and right lava channels, then cast at the forge."),
    "netherite_2": ("Подай лаву по двум крайним каналам. Затем запусти отливку.",
                    "Feed the two outer lava channels, then cast at the forge."),
    "netherite_route": ("Канал переключён.", "Channel switched."),
    "netherite_cold": ("Кузнице не хватает жара из нужных каналов.", "The forge needs heat from the marked channels."),
    "netherite_hot": ("Кузница нагрелась. Запусти отливку на центральной панели.", "Forge hot. Start the cast on the central panel."),
    "echo_left": ("Запись идёт. Встань на левую плиту и задержись на ней.", "Recording. Walk to the left plate and stand on it."),
    "echo_right": ("Для второго эха нажми запись ещё раз и встань на правую плиту.",
                   "Record again, then stand on the right plate for the second echo."),
    "echo_final": ("Дождись эха на боковых плитах и встань на дальнюю плиту.", "Let the echoes reach their plates. Stand on the far plate."),
    "echo_wait": ("Запись уже идёт. Дойди до указанной плиты или сбрось запись через Shift + ПКМ.",
                  "Already recording. Reach the indicated plate or clear it with sneak + use."),
    "echo_reset": ("Запись зала сброшена.", "Hall recording cleared."),
    "echo_timeout": ("Запись прервалась. Вернись к панели и начни снова.", "Recording stopped. Return to the panel and start again."),
}
armor_text.update({f"discman.palace.{name}": pair for name, pair in TITLES.items()})
armor_text["discman.palace.cleared"] = palace_text.pop("cleared")
armor_text.update({f"discman.palace.{key}": pair for key, pair in palace_text.items() if key.startswith("direction.")})
armor_text.update({f"message.discman.palace.{key}": pair for key, pair in palace_text.items() if not key.startswith("direction.")})
record_names = {
    "amethyst": ("Повтор", "Replay"), "diamond": ("Морозная печать", "Frost Seal"),
    "copper": ("Грозовая линия", "Thunder Line"), "gold": ("Золотой приказ", "Golden Decree"),
    "netherite": ("Под сводом", "Under the Vault"), "lapis": ("Прилив", "Tide"),
    "emerald": ("Крона", "Canopy"),
}
armor_text.update({f"discman.record.{name}": pair for name, pair in record_names.items()})
armor_text.update({
    "key.discman.record_flip": ("Перевернуть диск", "Flip the record"),
    "key.discman.record_play": ("Включить сторону Б", "Play side B"),
    "item.discman.record.locked": ("Сторона Б открывается во дворце диска", "Unlock side B at this disc's palace"),
    "item.discman.record.a": ("Сторона А · Б: %s", "Side A · B: %s"),
    "item.discman.record.b": ("Сторона Б · %s", "Side B · %s"),
    "item.discman.record.controls": ("%s — сторона, %s — эффект, Shift + %s — настройка",
                                    "%s to flip, %s to play, sneak + %s to edit"),
})
record_text = {
    "recorded": ("На диск записана сторона Б — %s. Нажми B, чтобы перевернуть диск.",
                 "Side B recorded: %s. Press B to flip the record."),
    "locked": ("Запиши сторону Б у приёмника в сокровищнице.", "Record side B at the palace vault receiver."),
    "side_a": ("Сторона А", "Side A"),
    "side_b": ("Сторона Б · %s", "Side B · %s"),
    "flip_first": ("Сначала переверни диск на сторону Б.", "Flip the record to side B first."),
    "cooldown": ("Перезарядка · %s с", "Ready in %s s"),
    "anchors_clear": ("Метки маршрута очищены.", "Route markers cleared."),
    "anchors_full": ("Все %s меток заняты. Повторно отметь опору, чтобы убрать её.",
                     "All %s markers are set. Mark an anchor again to remove it."),
    "anchors_far": ("Следующая опора должна быть не дальше %s блоков.", "Place the next anchor within %s blocks."),
    "anchors_count": ("Опоры отмечены · %s/%s", "Anchors marked · %s/%s"),
    "copper_anchor": ("Наведи прицел на громоотвод и нажми Shift + V.", "Aim at a lightning rod and press sneak + V."),
    "copper_ready": ("Отметь громоотводы через Shift + V и подойди к одному из них.", "Mark lightning rods with sneak + V and stand near one."),
    "copper_broken": ("Одна из опор недоступна.", "A lightning rod in this link is unavailable."),
    "copper_blocked": ("На линии есть препятствие.", "The line is obstructed."),
    "gold_aim": ("Наведи прицел на край уступа.", "Aim at the edge of a ledge."),
    "gold_space": ("Здесь не хватает места для лестницы.", "There is not enough room for stairs here."),
    "gold_wait": ("Дождись, пока предыдущая лестница сложится.", "Wait for the previous stairway to fold."),
    "gold_active": ("Золотые ступени выдвигаются.", "Golden steps are unfolding."),
    "diamond_active": ("Морозная печать держится пять секунд.", "The frost seal lasts five seconds."),
    "lapis_anchor": ("Отметь морской фонарь с водой над ним через Shift + V.",
                     "Mark a sea lantern with water above it using sneak + V."),
    "lapis_pair": ("Для прилива нужны два морских фонаря под водой на расстоянии 3–48 блоков.",
                   "A tide needs two underwater sea lanterns 3–48 blocks apart."),
    "lapis_channel": ("Между фонарями нужен непрерывный водный путь.", "The lanterns need a continuous water path."),
    "lapis_on": ("Течение пошло от первого маяка ко второму.", "The current flows from the first beacon to the second."),
    "lapis_off": ("Течение стихло.", "The current has stopped."),
    "lapis_limit": ("Достигнут предел активных течений.", "The active current limit has been reached."),
    "lapis_occupied": ("Это течение включил другой игрок.", "Another player owns this current."),
    "echo_record": ("Запись идёт. Ещё раз V — остановить.", "Recording. Press V again to stop."),
    "echo_too_short": ("Запись слишком короткая.", "The recording is too short."),
    "echo_saved": ("Маршрут записан. V — повтор, Shift + V — новая запись.", "Route saved. V replays it, sneak + V records again."),
    "echo_origin": ("Вернись ближе к началу записи или запиши новый маршрут.", "Return to the recorded start or record a new route."),
    "echo_play": ("Эхо повторяет маршрут.", "Your echo is replaying its route."),
    "netherite_roof": ("Нужен свободный путь к потолку в пределах 17 блоков.", "Find a clear ceiling within 17 blocks."),
    "netherite_active": ("Беги по потолку. V — вернуть обычную гравитацию.", "Run on the ceiling. V restores normal gravity."),
}
armor_text.update({f"message.discman.record.{key}": pair for key, pair in record_text.items()})
lang.update({key: pair[0] for key, pair in armor_text.items()})
put(A + "lang/ru_ru.json", json.dumps(lang, ensure_ascii=False))
english = {key: pair[1] for key, pair in armor_text.items()}
english.update({f"item.discman.disc_{k}": k.title() + " Disc" for k in NAMES})
put(A + "lang/en_us.json", json.dumps(english))

def chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

def effect_texture(name, width, height, paint):
    rows = bytearray()
    for y in range(height):
        rows.append(0)
        for x in range(width):
            rows.extend(paint(x / (width - 1), y / (height - 1)))
    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    target = A + "textures/" + name + ".png"
    put(target, b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
        + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b""))
    put(target + ".mcmeta", json.dumps({"texture": {"blur": True, "clamp": True}}))

def statue_gold(u, v):
    shine = .74 + .20 * math.sin((u * 1.7 + v) * math.tau) ** 2 + .06 * math.sin(u * 15 + v * 49)
    return (min(255, int(255 * shine)), int(190 * shine + 21), int(52 * shine + 7), 255)

def statue_icon(u, v):
    x, y = round(u * 17), round(v * 17)
    if not ((5 <= x <= 12 and 2 <= y <= 8)
            or (3 <= x <= 14 and 9 <= y <= 13)
            or (2 <= x <= 15 and 14 <= y <= 15)):
        return (0, 0, 0, 0)
    if x < 5 or y == 2:
        return (255, 229, 143, 255)
    if x > 10 or y == 13:
        return (171, 106, 34, 255)
    return (245, 185, 68, 255)

def water_crest(u, v):
    ripple = .48 + .28 * math.sin(50 * u + 19 * v + 1.5 * math.sin(u * 34 - v * 7))
    crest = math.exp(-((v - .13 - .057 * math.sin(u * 20)) / .12) ** 2)
    light = min(1, crest * .86 + ripple * .44)
    return (int(27 + 204 * light), int(95 + 154 * light), int(205 + 50 * light),
            int(235 * (1 - v) ** .68 * (.53 + .47 * light)))

def amethyst_veil(u, v):
    x, y = 2 * u - 1, 2 * v - 1
    radius = math.hypot(x, y)
    edge = min(1, max(0, (1 - radius) / .32))
    haze = .5 + .32 * math.sin(7 * x - 5 * y + 1.8 * math.sin(y * 6)) + .18 * math.cos(8 * y + x * 9)
    light = .12 + .45 * haze + .24 * math.exp(-((radius - .45) / .18) ** 2)
    return (int(26 + 64 * light), int(18 + 39 * light), int(49 + 104 * light), int(250 * edge ** 1.5))

def solar_plasma(u, v):
    x, y = 2 * u - 1, 2 * v - 1
    r = math.hypot(x, y)
    a = math.atan2(y, x)
    stream = .70 + .18 * math.sin(11 * a - 13 * r) + .12 * math.sin(19 * a + 8 * r)
    edge = max(0, 1 - r / stream)
    heat = min(1, edge * 1.7)
    return (255, int(66 + 187 * heat), int(15 + 216 * heat), int(255 * edge ** .67))

effect_texture("effect/statue_gold", 32, 32, statue_gold)
effect_texture("mob_effect/gold_statue", 18, 18, statue_icon)
effect_texture("effect/water_crest", 96, 48, water_crest)
effect_texture("effect/amethyst_veil", 160, 160, amethyst_veil)
effect_texture("effect/solar_plasma", 128, 128, solar_plasma)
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
for piece, pattern in {
    "helmet": ["III", "QGQ", "GIG"],
    "chestplate": ["I I", "INI", "RIR"],
    "leggings": ["CIC", "R R", "I I"],
    "boots": ["R R", "I I"],
}.items():
    name = "rhythm_" + piece
    ingredients = {"I": mc("iron_ingot"), "C": mc("chain"), "Q": mc("quartz"),
                   "G": mc("glowstone_dust"), "R": mc("redstone"), "N": mc("note_block")}
    recipe(name, pattern, {key: value for key, value in ingredients.items() if any(key in row for row in pattern)})
    with open(f"art/armor_icons/{name}.png", "rb") as icon:
        put(f"{A}textures/item/{name}.png", icon.read())
    put(f"{A}models/item/{name}.json", json.dumps({"parent": "item/generated", "textures": {"layer0": f"discman:item/{name}"}}))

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

# Hardware models use authored boxes and tiled, shaded metal.
DEVICE_PALETTE = {
    "case": (46, 55, 74),
    "frame": (77, 97, 113),
    "inset": (21, 31, 47),
    "brass": (147, 94, 44),
    "lamp": (75, 186, 183),
}
for material, tone in DEVICE_PALETTE.items():
    def metal(u, v, tone=tone):
        x, y = round(u * 15), round(v * 15)
        k = (.98 + .23 * (1 - v) + ((x * 19 + y * 31 + x * y * 7) % 17 - 8) * .007)
        if x == 0 or y == 0:
            k *= 1.23
        if x == 15 or y >= 14:
            k *= .71
        return (*[min(255, round(channel * k)) for channel in tone], 255)
    effect_texture("block/device_" + material, 16, 16, metal)

def cuboid(x, y, z, width, height, depth, material):
    return {"from": [x, y, z], "to": [x + width, y + height, z + depth],
            "faces": {face: {"texture": "#" + material} for face in
                      ("north", "south", "east", "west", "up", "down")}}

def device_model(name, boxes):
    model = {"textures": {"particle": "#case", **{m: "discman:block/device_" + m for m in DEVICE_PALETTE}},
             "elements": boxes}
    put(A + f"models/block/{name}.json", json.dumps(model))

def panel_edges():
    return [cuboid(0, 0, 0, 16, 16, 1, "case"),
            cuboid(0, 0, 1, 16, 2, 4, "frame"), cuboid(0, 14, 1, 16, 2, 4, "frame"),
            cuboid(0, 2, 1, 2, 12, 4, "frame"), cuboid(14, 2, 1, 2, 12, 4, "frame"),
            cuboid(2, 2, 4, 12, .5, 1.25, "brass"), cuboid(2, 13.5, 4, 12, .5, 1.25, "brass")]

device_model("disc_stand", panel_edges() + [
    cuboid(2, 2, 1, 12, 12, 2, "inset"), cuboid(2, 7.7, 3, 12, .6, .75, "frame"),
    cuboid(.5, 4, 4.9, .55, 8, .25, "lamp"), cuboid(15, 4, 4.9, .55, 8, .25, "lamp")])
device_model("disc_projector_wall", panel_edges() + [
    cuboid(1, 2.5, 4.9, .55, 11, .33, "lamp"), cuboid(14.5, 2.5, 4.9, .55, 11, .33, "lamp"),
    cuboid(5.5, .4, 5, 5, .8, .35, "case"), cuboid(6.6, .6, 5.34, 2.8, .4, .11, "lamp")])
device_model("disc_projector", [
    cuboid(2, 0, 2, 12, 1, 12, "inset"), cuboid(1, 1, 1, 14, 2.5, 14, "case"),
    cuboid(2, 3.5, 2, 12, .6, 12, "frame"), cuboid(4, 4.1, 4, 8, .4, 8, "inset"),
    cuboid(6, 4.5, 6, 4, .5, 4, "lamp"), cuboid(3, 1.4, 15, 10, .45, .2, "brass"),
    cuboid(6, 2.2, 15, 4, .55, .25, "lamp")])
device_model("shoulder_player", [
    cuboid(4, 3, 6, 8, 10, 4, "case"), cuboid(4.5, 3, 10, 7, 9.5, .6, "frame"),
    cuboid(6, 6.7, 10.6, 4, 4, .4, "inset"), cuboid(7, 7.7, 11, 2, 2, .35, "lamp"),
    cuboid(6, 4.5, 10.65, 4, .55, .3, "brass"), cuboid(10, 12, 7, 1, 3, 1, "brass")])
for name in ("disc_stand", "disc_projector"):
    variants = {}
    for facing, rotation in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for attached in ("true", "false"):
            model = name + ("_wall" if name == "disc_projector" and attached == "true" else "")
            variants[f"attached={attached},facing={facing}"] = {"model": "discman:block/" + model, "y": rotation}
    put(A + f"blockstates/{name}.json", json.dumps({"variants": variants}))
    put(R + f"data/discman/loot_tables/blocks/{name}.json", json.dumps({"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "discman:" + name}],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}]}))
    put(A + f"models/item/{name}.json", json.dumps({"parent": "discman:block/" + name}))
put(A + "models/item/shoulder_player.json", json.dumps({"parent": "discman:block/shoulder_player",
    "display": {"gui": view(24, 215, 0, [0, 0, 0], 1.1), "ground": view(0, 0, 0, [0, 2, 0], .65),
                "firstperson_righthand": view(0, 190, 0, [0, 1, 0], .82),
                "firstperson_lefthand": view(0, 190, 0, [0, 1, 0], .82),
                "thirdperson_righthand": view(60, 90, 0, [0, 1, 0], .72),
                "thirdperson_lefthand": view(60, 90, 0, [0, 1, 0], .72)}}))
recipe("disc_stand", ["ICI", "RGR", "ICI"], {"I": mc("iron_ingot"), "C": mc("copper_ingot"),
    "R": mc("redstone"), "G": mc("glass_pane")})
recipe("disc_projector", [" G ", "ICI", "IRI"], {"G": mc("tinted_glass"), "I": mc("iron_ingot"),
    "R": mc("redstone"), "C": mc("amethyst_shard")})
recipe("shoulder_player", [" C ", "INI", " R "], {"C": mc("copper_ingot"), "I": mc("iron_ingot"),
    "N": mc("note_block"), "R": mc("redstone")})

# Trial palettes match the architecture and make the interactive blocks identifiable from a distance.
panel_blocks, gate_blocks = {}, {}
palace_palette = ("amethyst_block", "blue_ice", "cut_copper", "sandstone_top", "crying_obsidian",
                  "prismarine_bricks", "mossy_stone_bricks")
for i, accent in enumerate(palace_palette):
    for lit in ("false", "true"):
        name = f"palace_panel_{i}_{lit}"
        device_model(name, [
            cuboid(2, 0, 2, 12, 3, 12, "frame"), cuboid(3, 3, 3, 10, 8, 10, "case"),
            cuboid(2, 11, 2, 12, 2, 12, "accent"), cuboid(4, 13, 4, 8, 1, 8, "inset"),
            cuboid(6, 14, 6, 4, 1, 4, "lamp" if lit == "true" else "accent"),
            cuboid(2.5, 4, 4.5, 1, 1, 7, "brass"), cuboid(12.5, 4, 4.5, 1, 1, 7, "brass"),
        ])
        model_file = A + f"models/block/{name}.json"
        with open(model_file, encoding="utf-8") as file:
            model = json.load(file)
        model["textures"]["accent"] = "minecraft:block/" + accent
        put(model_file, json.dumps(model))
        panel_blocks[f"lit={lit},theme={i}"] = {"model": "discman:block/" + name}
    name = f"palace_gate_{i}"
    model = {"parent": "minecraft:block/cube_all", "textures": {"all": "minecraft:block/" + accent}}
    put(A + f"models/block/{name}.json", json.dumps(model))
    gate_blocks[f"theme={i}"] = {"model": "discman:block/" + name}
put(A + "blockstates/palace_panel.json", json.dumps({"variants": panel_blocks}))
put(A + "blockstates/palace_gate.json", json.dumps({"variants": gate_blocks}))
write_palaces(put, R)

# Golden decree steps use the vanilla stair geometry with their own gold faces.
def decree_gold(u, v):
    edge = min(u, v, 1 - u, 1 - v)
    tone = (.8 + .19 * math.sin((u + v) * math.pi) ** 2 + .08 * (1 - v)) * (.80 if edge < .066 else 1)
    if .13 < u < .188 or .81 < u < .87:
        tone *= 1.15
    return (min(255, round(246 * tone)), min(255, round(180 * tone)), min(255, round(70 * tone)), 255)

effect_texture("block/gold_record_step", 32, 32, decree_gold)
for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    put(A + f"models/block/gold_record_step{suffix}.json", json.dumps({
        "parent": "minecraft:block/" + parent,
        "textures": {face: "discman:block/gold_record_step" for face in ("bottom", "top", "side")},
    }))
step_variants = {}
for facing, yaw in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
    for half in ("bottom", "top"):
        for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
            suffix = "" if shape == "straight" else "_" + shape.split("_")[0]
            y = (yaw + (270 if shape.endswith("left") else 0)
                 + (90 if half == "top" and shape != "straight" else 0)) % 360
            step_variants[f"facing={facing},half={half},shape={shape}"] = {
                "model": "discman:block/gold_record_step" + suffix,
                "x": 180 if half == "top" else 0, "y": y, "uvlock": True}
put(A + "blockstates/gold_record_step.json", json.dumps({"variants": step_variants}))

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
            directory = resource_dir if filename.startswith("rhythm_armor.") else resource_dir + "/abilities"
            put(f"{A}{directory}/{filename}", resource.read())


# Панорамы и текстуры света для кат-сцен.
for source in sorted(glob.glob("art/atmosphere/*.png")):
    with open(source, "rb") as resource:
        destination = A + "textures/atmosphere/" + os.path.basename(source)
        put(destination, resource.read())
        put(destination + ".mcmeta", json.dumps({"texture": {"blur": True, "clamp": False}}))
