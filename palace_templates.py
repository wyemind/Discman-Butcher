"""Build the seven survival palace templates and their 1.18.2 worldgen resources."""

import gzip
import json
import math
import struct
from functools import lru_cache

CENTER, FLOOR = 16, 7
SIZE = (33, 42, 77)
DISC_NAMES = ("amethyst", "diamond", "copper", "gold", "netherite", "lapis", "emerald")
MATERIALS = {
    # outside, facing, pillar, inside floor, color, window, lantern
    "amethyst": ("smooth_basalt", "polished_deepslate", "tuff", "deepslate_tiles", "amethyst_block",
                 "purple_stained_glass", "sea_lantern"),
    "diamond": ("calcite", "quartz_bricks", "polished_diorite", "packed_ice", "blue_ice",
                "light_blue_stained_glass", "sea_lantern"),
    "copper": ("deepslate_bricks", "waxed_cut_copper", "polished_deepslate", "waxed_exposed_cut_copper",
               "waxed_oxidized_cut_copper", "cyan_stained_glass", "shroomlight"),
    "gold": ("smooth_sandstone", "cut_sandstone", "quartz_bricks", "smooth_red_sandstone",
             "gilded_blackstone", "orange_stained_glass", "glowstone"),
    "netherite": ("polished_blackstone_bricks", "chiseled_nether_bricks", "polished_basalt", "polished_blackstone",
                  "crying_obsidian", "orange_stained_glass", "shroomlight"),
    "lapis": ("prismarine_bricks", "dark_prismarine", "prismarine", "dark_prismarine", "blue_concrete",
              "cyan_stained_glass", "sea_lantern"),
    "emerald": ("mossy_stone_bricks", "waxed_oxidized_cut_copper", "stripped_dark_oak_wood", "stone_bricks",
                "moss_block", "green_stained_glass", "glowstone"),
}
BIOMES = {
    "amethyst": ["dark_forest", "forest", "old_growth_birch_forest"],
    "diamond": ["snowy_plains", "snowy_taiga", "grove", "ice_spikes"],
    "copper": ["windswept_hills", "windswept_forest", "windswept_gravelly_hills", "stony_shore"],
    "gold": ["desert", "badlands", "wooded_badlands", "sunflower_plains", "savanna"],
    "netherite": ["nether_wastes", "basalt_deltas", "crimson_forest"],
    "lapis": ["deep_ocean", "deep_cold_ocean", "deep_lukewarm_ocean", "deep_frozen_ocean"],
    "emerald": ["jungle", "sparse_jungle", "bamboo_jungle", "flower_forest"],
}
TITLES = {
    "amethyst": ("Дворец эха", "Palace of Echoes"),
    "diamond": ("Дворец зеркального льда", "Palace of Mirror Ice"),
    "copper": ("Дворец громоотводов", "Palace of Lightning Rods"),
    "gold": ("Дворец противовесов", "Palace of Counterweights"),
    "netherite": ("Дворец под вулканом", "Palace beneath the Volcano"),
    "lapis": ("Затонувший дворец", "Sunken Palace"),
    "emerald": ("Дворец живых садов", "Palace of Living Gardens"),
}


def name_bytes(s):
    data = s.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def payload(value):
    if isinstance(value, dict):
        parts = []
        for key, entry in value.items():
            tag, data = payload(entry)
            parts.append(bytes([tag]) + name_bytes(key) + data)
        return 10, b"".join(parts) + b"\x00"
    if isinstance(value, tuple):
        return 11, struct.pack(">i", len(value)) + b"".join(struct.pack(">i", n) for n in value)
    if isinstance(value, list):
        entries = [payload(e) for e in value]
        tag = entries[0][0] if entries else 0
        assert all(t == tag for t, _ in entries)
        return 9, bytes([tag]) + struct.pack(">i", len(entries)) + b"".join(d for _, d in entries)
    if isinstance(value, str):
        return 8, name_bytes(value)
    if isinstance(value, bool):
        return 1, bytes([int(value)])
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    raise TypeError(value)


@lru_cache(maxsize=None)
def block_state(block):
    key, _, props = block.partition("[")
    state = {"Name": key if ":" in key else "minecraft:" + key}
    if props:
        state["Properties"] = dict(prop.split("=") for prop in props[:-1].split(","))
    return state


class Palace:
    def __init__(self, theme, index):
        self.theme, self.index = theme, index
        self.shell, self.trim, self.pillar, self.tile, self.accent, self.glass, self.light = MATERIALS[theme]
        self.blocks = {}

    def set(self, x, y, z, block, nbt=None):
        assert 0 <= x < SIZE[0] and 0 <= y < SIZE[1] and 0 <= z < SIZE[2], (self.theme, x, y, z)
        self.blocks[x, y, z] = (block, nbt)

    def fill(self, x1, y1, z1, x2, y2, z2, block):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.set(x, y, z, block)

    def ring(self, x, z, y, radius, block, thickness=1.1):
        for dx in range(-radius, radius + 1):
            for dz in range(-radius, radius + 1):
                d = math.hypot(dx, dz)
                if radius - thickness < d <= radius + .22:
                    self.set(x + dx, y, z + dz, block)

    def panel(self, x, y, z, room, node=-1):
        self.set(x, y, z, f"discman:palace_panel[lit=false,theme={self.index}]",
                 {"id": "discman:palace_panel", "Layout": (-x, -y, -z), "Room": room, "Node": node})

    def gate(self, z):
        self.fill(14, 8, z, 18, 11, z, f"discman:palace_gate[theme={self.index}]")

    def hall_shell(self):
        for z in range(3, 74):
            for x in range(4, 29):
                if z <= 8 and not 8 <= x <= 24:
                    continue
                self.fill(x, FLOOR - 2, z, x, FLOOR - 1, z, self.shell)
                if x in (4, 5, 27, 28):
                    self.fill(x, FLOOR - 5, z, x, FLOOR - 3, z, self.pillar)
                edge = x in (4, 5, 27, 28)
                stripe = x in (6, 12, 15, 17, 20, 26) or z % 11 == 0
                material = self.trim if edge else self.pillar if stripe else self.tile
                self.set(x, FLOOR, z, material)
        self.fill(5, 8, 4, 27, 18, 72, "air")
        self.fill(8, 8, 0, 24, 14, 7, "air")
        for z in range(7, 74):
            for x in (4, 28):
                self.fill(x, 8, z, x, 20, z, self.shell)
                if z % 5 in (1, 2, 3) and not (z % 18 in (8, 9, 10)):
                    self.fill(x, 11, z, x, 15 - (z % 5 != 2), z, self.glass)
                if z % 5 == 0:
                    outer = x - 1 if x < CENTER else x + 1
                    self.fill(outer, 7, z, outer, 21, z, self.pillar)
                    self.set(outer, 14, z, self.light)
                self.set(x, 10, z, self.trim)
                self.set(x, 16, z, self.trim)
        for z in (10, 27, 45, 63, 73):
            self.fill(4, 8, z, 28, 19, z, self.shell)
            for x in range(5, 28):
                inset = min(7, abs(x - CENTER))
                self.set(x, 17 - inset // 2, z - 1, self.trim)
                self.set(x, 17 - inset // 2, z + 1, self.trim)
            for x in (7, 11, 13, 19, 21, 25):
                self.fill(x, 8, z - 1, x, 15, z - 1, self.pillar)
                self.set(x, 15, z + 1, self.light)
            for x in (9, 12, 20, 23):
                self.fill(x, 13, z, x, 16, z, self.accent)
            if z != 73:
                self.gate(z)
        for x in (5, 27):
            for z in range(8, 73):
                self.set(x, 19, z, self.trim)
                self.set(x, 20, z, self.pillar)
        for z in range(9, 74):
            for step in range(8):
                y = 20 + step // 2
                self.set(6 + step, y, z, self.shell if step % 2 == 0 else self.trim)
                self.set(26 - step, y, z, self.shell if step % 2 == 0 else self.trim)
            self.fill(14, 24, z, 18, 24, z, self.glass if z % 9 not in (0, 1) else self.pillar)
            if z % 9 == 0:
                self.fill(5, 19, z, 27, 19, z, self.pillar)
                for x in (9, 16, 23):
                    self.set(x, 18, z, self.light)
        for x in (6, 26):
            for z in (7, 27, 45, 63, 70):
                self.turret(x, z, 24 + (z % 3) * 2)
        for x in (12, 20):
            self.fill(x, 7, 2, x, 15, 5, self.pillar)
            self.fill(x, 16, 3, x, 18, 4, self.accent)
            self.set(x, 17, 2, self.light)
        self.fill(13, 15, 3, 19, 16, 4, self.trim)
        self.fill(14, 17, 3, 18, 18, 4, self.glass)
        self.fill(15, 19, 3, 17, 19, 4, self.trim)
        for x in range(12, 21):
            self.set(x, 7, 0, self.pillar)
            self.set(x, 7, 1, self.trim)
        self.panel(13, 8, 7, -1)

    def turret(self, x, z, top):
        self.fill(x - 2, 7, z - 2, x + 2, top - 4, z + 2, self.shell)
        for dy in (10, 15, top - 5):
            self.fill(x - 2, dy, z - 2, x + 2, dy, z + 2, self.trim)
        for dx, dz in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            self.fill(x + dx, 16, z + dz, x + dx, 19, z + dz, self.glass)
        self.fill(x - 3, top - 3, z - 3, x + 3, top - 3, z + 3, self.pillar)
        self.fill(x - 2, top - 2, z - 2, x + 2, top - 2, z + 2, self.trim)
        self.fill(x - 1, top - 1, z - 1, x + 1, top - 1, z + 1, self.accent)
        self.set(x, top, z, self.light)
        # Wing towers are hollowed where the horizontal route passes through.
        self.fill(x - 1, 8, z - 2, x + 1, 10, z + 2, "air")

    def rooms(self):
        for room in range(3):
            z = 12 + room * 18
            for x in (8, 24):
                for a in (z + 1, z + 13):
                    self.fill(x, 8, a, x, 14, a, self.pillar)
                    self.set(x, 14, a, self.light)
            for x in (7, 25):
                self.fill(x, 12, z + 3, x, 12, z + 12, self.trim)
                for a in range(z + 4, z + 13, 3):
                    self.set(x, 13, a, self.light)
            self.panel(8, 8, z + 2, room)
            getattr(self, self.theme + "_room")(room, z)
        self.vault()

    def amethyst_room(self, room, z):
        for x, at in ((12, z + 7), (20, z + 7), (16, z + 12)):
            if room == 0 and x == 20:
                continue
            self.fill(x - 1, 7, at - 1, x + 1, 7, at + 1, self.accent)
            self.set(x, 7, at, self.light)
            self.set(x, 8, at, "polished_blackstone_pressure_plate")
        for x in (6, 26):
            for a in (z + 4, z + 8, z + 11):
                self.spike(x, a, 8, 5 + (a % 3), "amethyst_block", "purple_stained_glass")
        for x in range(10, 24, 3):
            self.set(x, 17, z + 9, "large_amethyst_bud[facing=down,waterlogged=false]")

    def copper_room(self, room, z):
        for i, x in enumerate((10, 16, 22)):
            self.fill(x - 1, 7, z + 6, x + 1, 7, z + 8, self.accent)
            self.panel(x, 8, z + 7, room, i)
            self.fill(x - 1, 8, z + 10, x + 1, 9, z + 10, self.pillar)
            self.fill(x, 10, z + 10, x, 15 + i, z + 10, self.trim)
            self.set(x, 16 + i, z + 10, "lightning_rod[facing=up,powered=false,waterlogged=false]")
            for a in range(z + 8, z + 10):
                self.set(x, 7, a, "waxed_exposed_cut_copper")
        self.fill(9, 7, z + 11, 23, 7, z + 11, "waxed_oxidized_cut_copper")
        self.fill(13, 24, z + 8, 19, 24, z + 12, "air")

    def gold_room(self, room, z):
        self.pit(z, "orange_stained_glass")
        for i, x in enumerate((11, 16, 21)):
            self.fill(x - 1, 7, z + 4, x + 1, 7, z + 6, self.trim)
            self.panel(x, 8, z + 5, room, i)
            self.set(x, 7, z + 6, self.accent)
        for x in (7, 25):
            self.fill(x, 11, z + 8, x, 15, z + 8, "chain[axis=y,waterlogged=false]")
            self.fill(x - 1, 10, z + 7, x + 1, 10, z + 9, "cut_sandstone")
        for x in (14, 18):
            self.fill(x, 7, z + 14, x, 9, z + 14, self.pillar)
            self.set(x, 10, z + 14, self.light)

    def diamond_room(self, room, z):
        mirrors = (((16, 4), (16, 11)), ((14, 4), (14, 8), (20, 8), (20, 13)), ((22, 4), (22, 13)))[room]
        for i, (x, offset) in enumerate(mirrors):
            self.set(x, 8, z + offset, "quartz_pillar[axis=y]")
            self.panel(x, 9, z + offset, room, i)
        for x, offset in ((9, 4), (10 if room == 2 else 24, 11 if room == 0 else 13)):
            self.set(x, 8, z + offset, "quartz_pillar[axis=y]")
            self.set(x, 9, z + offset, self.light)
        for x in (6, 26):
            for a in (z + 4, z + 7, z + 11):
                self.spike(x, a, 8, 7 + a % 4, "packed_ice", "blue_ice")
                self.set(x + (1 if x < CENTER else -1), 8, a, self.light)

    def lapis_room(self, room, z):
        for i, x in enumerate((11, 16, 22)):
            self.fill(x - 1, 7, z + 4, x + 1, 7, z + 6, self.trim)
            self.panel(x, 8, z + 5, room, i)
            self.fill(x, 6, z + 7, x, 6, z + 10, "water")
            self.fill(x, 7, z + 7, x, 7, z + 10, self.glass)
        a = z + 10
        self.set(18, 7, a, "soul_sand")
        self.set(18, 8, a, "water")
        self.fill(17, 8, a, 17, 12, a, self.glass)
        self.fill(19, 8, a, 19, 12, a, self.glass)
        self.fill(18, 8, a + 1, 18, 12, a + 1, self.glass)
        self.fill(18, 9, a - 1, 18, 12, a - 1, self.glass)
        self.fill(17, 12, a + 2, 20, 12, a + 2, self.trim)
        self.panel(18, 13, a + 1, room, 3)
        for x in (11, 23):
            self.fill(x, 8, z + 11, x, 10, z + 11, self.pillar)
            self.set(x, 11, z + 11, self.light)

    def emerald_room(self, room, z):
        self.pit(z, "moss_block")
        for i, x in enumerate((12, 16, 20)):
            self.fill(x - 1, 7, z + 4, x + 1, 7, z + 6, self.accent)
            self.panel(x, 8, z + 5, room, i)
            self.fill(x, 12, z + 10, x, 14, z + 10, "oak_leaves[persistent=true]")
            self.set(x, 12, z + 10, self.light)
        self.panel(16, 8, z + 14, room, 3)
        self.fill(13, 7, z + 14, 19, 7, z + 14, "moss_block")

    def netherite_room(self, room, z):
        self.pit(z, "magma_block")
        for i, x in enumerate((12, 16, 20)):
            self.panel(x, 8, z + 3, room, i)
            self.fill(x, 7, z + 4, x, 7, z + 6, "magma_block")
            self.fill(x, 8, z + 4, x, 8, z + 6, "orange_stained_glass")
            for dx in (-1, 1):
                self.fill(x + dx, 7, z + 4, x + dx, 7, z + 6, self.pillar)
        self.fill(15, 8, z + 6, 17, 8, z + 6, self.trim)
        self.set(16, 8, z + 6, self.light)
        self.panel(16, 9, z + 6, room, 3)
        for x in (8, 24):
            self.spike(x, z + 10, 8, 8, "blackstone", "crying_obsidian")
            self.fill(x, 15, z + 6, x, 19, z + 13, self.accent)

    def pit(self, z, lining):
        self.fill(5, 7, z + 7, 27, 7, z + 13, "air")
        self.fill(5, 6, z + 7, 27, 6, z + 13, "air")
        self.fill(5, 5, z + 7, 27, 5, z + 13, lining)
        self.fill(8, 6, z + 7, 8, 7, z + 13, "air")
        self.fill(24, 6, z + 7, 24, 7, z + 13, "air")
        for x in (8, 24):
            self.set(x, 6, z + 7, "stone_brick_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
            self.set(x, 7, z + 6, "stone_brick_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
            # A ladder back to the mechanism keeps a missed crossing repeatable.
            for y in (6, 7):
                self.set(x, y, z + 13, "ladder[facing=north,waterlogged=false]")

    def vault(self):
        self.fill(13, 8, 69, 19, 8, 72, self.trim)
        self.fill(14, 8, 69, 18, 8, 70, self.accent)
        self.panel(16, 8, 70, 3)
        for x in (12, 20):
            self.fill(x, 8, 72, x, 14, 72, self.pillar)
            self.set(x, 15, 72, self.light)
            self.set(x, 8, 70, "barrel[facing=up,open=false]",
                     {"id": "minecraft:barrel", "LootTable": "discman:chests/palaces/" + self.theme})
        for x in range(12, 21):
            self.set(x, 16 - abs(x - 16) // 2, 72, self.accent)
            self.set(x, 17 - abs(x - 16) // 2, 72, self.trim)
        self.fill(14, 10, 72, 18, 15, 72, self.glass)

    def spike(self, x, z, base, size, material, cap):
        for i in range(size):
            radius = (size - i) // 4
            for dx in range(-radius, radius + 1):
                for dz in range(-radius, radius + 1):
                    if abs(dx) + abs(dz) <= radius + 1 and 0 <= x + dx < SIZE[0] and 0 <= z + dz < SIZE[2]:
                        self.set(x + dx, base + i, z + dz, cap if i >= size - 2 else material)

    def facade(self):
        theme = self.theme
        if theme == "amethyst":
            for x, z, h in ((4, 9, 12), (28, 9, 14), (3, 26, 13), (29, 45, 16), (4, 62, 16), (27, 67, 12)):
                self.spike(x, z, 20, h, "smooth_basalt", "amethyst_block")
            for x in (10, 22):
                self.spike(x, 1, 8, 9, "amethyst_block", "purple_stained_glass")
            for y in range(13, 24):
                radius = 8 - (y - 13) // 3
                for x in (CENTER - radius, CENTER + radius):
                    self.set(x, y, 4, "amethyst_block")
                    self.set(x - 1 if x > CENTER else x + 1, y, 4, "purple_stained_glass")
        elif theme == "diamond":
            for x, z, h in ((6, 8, 13), (26, 8, 14), (6, 29, 12), (26, 45, 14), (9, 69, 14), (23, 69, 15)):
                self.spike(x, z, 24, h, "packed_ice", "blue_ice")
            self.spike(16, 70, 24, 16, "quartz_block", "blue_ice")
            for x in (10, 22):
                self.spike(x, 3, 8, 11, "packed_ice", "light_blue_stained_glass")
        elif theme == "copper":
            for center, z in ((6, 8), (26, 27), (6, 46), (26, 64)):
                self.fill(center, 25, z, center, 34, z, "waxed_cut_copper")
                for y in (27, 30, 33):
                    self.fill(center - 2, y, z, center + 2, y, z, "waxed_oxidized_cut_copper")
                    self.set(center - 2, y + 1, z, self.light)
                    self.set(center + 2, y + 1, z, self.light)
                self.set(center, 35, z, "lightning_rod[facing=up,powered=false,waterlogged=false]")
            for z in (13, 30, 48, 65):
                self.fill(7, 26, z, 25, 26, z, "waxed_exposed_cut_copper")
                for x in (10, 16, 22):
                    self.fill(x, 24, z, x, 25, z, "chain[axis=y,waterlogged=false]")
        elif theme == "gold":
            for step in range(6):
                self.fill(8 + step, 24 + step, 64 + step, 24 - step, 24 + step, 75 - step,
                          "quartz_bricks" if step % 2 == 0 else "smooth_sandstone")
            self.set(16, 30, 69, "glowstone")
            for x in (9, 23):
                for z in (3, 8):
                    self.fill(x, 8, z, x, 16, z, "quartz_pillar[axis=y]")
                    self.fill(x - 1, 17, z - 1, x + 1, 17, z + 1, "smooth_sandstone")
                    self.set(x, 18, z, "glowstone")
        elif theme == "lapis":
            self.water_entry()
            for x in (6, 26):
                for z in (26, 46, 65):
                    for step in range(6):
                        self.ring(x, z, 26 + step, max(1, 4 - step), "dark_prismarine", 2)
                    self.set(x, 32, z, "sea_lantern")
        elif theme == "emerald":
            for x, z in ((3, 6), (29, 18), (3, 35), (29, 53), (4, 68), (28, 69)):
                self.fill(x, 8, z, x, 24 + z % 4, z, "dark_oak_log[axis=y]")
                for dy in range(4):
                    self.ring(x, z, 24 + z % 4 + dy, 3 - dy // 2, "azalea_leaves[persistent=true]", 4.1)
            for z in range(10, 74, 6):
                for x in range(7, 26):
                    y = 24 + int(2 * math.sin((x + z) / 5))
                    self.set(x, y, z, "moss_block")
                    if (x + z) % 4 == 0:
                        self.set(x, y + 1, z, "flowering_azalea")
        else:
            for x, z, h in ((5, 7, 11), (27, 7, 9), (4, 27, 13), (28, 43, 12), (5, 63, 15), (27, 66, 14)):
                self.spike(x, z, 23, h, "polished_basalt[axis=y]", "crying_obsidian")
            for x in (6, 26):
                for step in range(6):
                    a = x + step if x < 16 else x - step
                    self.fill(a, 21 + step, 5, a, 23 + step, 6, "blackstone")
                    self.set(a, 23 + step, 4, "magma_block")
            for z in range(13, 73, 4):
                self.set(16, 25, z, "magma_block")
                self.set(16, 24, z, "shroomlight")

    def water_entry(self):
        self.fill(13, 8, 1, 20, 36, 5, self.glass)
        self.fill(14, 8, 2, 19, 35, 4, "air")
        self.fill(14, 8, 4, 19, 10, 6, "air")
        self.fill(14, 11, 5, 19, 35, 5, self.trim)
        self.fill(13, 36, 1, 20, 36, 5, self.trim)
        self.fill(15, 36, 2, 18, 36, 4, "air")
        for y in range(8, 36):
            self.set(16, y, 2, "ladder[facing=south,waterlogged=false]")
            if y % 5 == 0:
                self.set(19, y, 2, self.light)
        for x in (13, 20):
            self.set(x, 37, 3, self.light)

    def bake(self):
        self.hall_shell()
        self.rooms()
        self.facade()
        palette, index, blocks = [], {}, []
        for pos, (block, nbt) in self.blocks.items():
            if block not in index:
                index[block] = len(palette)
                palette.append(block_state(block))
            data = {"pos": list(pos), "state": index[block]}
            if nbt is not None:
                data["nbt"] = nbt
            blocks.append(data)
        tag, content = payload({"size": list(SIZE), "entities": [], "blocks": blocks, "palette": palette, "DataVersion": 2975})
        return gzip.compress(bytes([tag]) + b"\x00\x00" + content, compresslevel=6, mtime=0)


def write_palaces(put, root):
    root += "data/discman/"
    for index, name in enumerate(DISC_NAMES):
        palace = Palace(name, index)
        put(root + f"structures/palaces/{name}.nbt", palace.bake())
        put(root + f"worldgen/configured_structure_feature/palaces/{name}.json", json.dumps({
            "type": "discman:palace", "config": {"theme": name}, "biomes": f"#discman:palace/{name}",
            "spawn_overrides": {}, "adapt_noise": False,
        }))
        place = {"type": "minecraft:random_spread", "spacing": 40 if name == "netherite" else 45,
                 "separation": 15, "salt": 16227170 + index * 1491, "spread_type": "linear"}
        put(root + f"worldgen/structure_set/palaces/{name}.json", json.dumps({
            "structures": [{"structure": f"discman:palaces/{name}", "weight": 1}], "placement": place}))
        put(root + f"tags/worldgen/biome/palace/{name}.json", json.dumps({
            "replace": False, "values": ["minecraft:" + biome for biome in BIOMES[name]]}))
        put(root + f"loot_tables/chests/palaces/{name}.json", json.dumps({
            "type": "minecraft:chest", "pools": [{"rolls": {"min": 2, "max": 4}, "entries": [
                {"type": "minecraft:item", "name": item, "weight": weight}
                for item, weight in (("minecraft:experience_bottle", 5), ("minecraft:iron_ingot", 5),
                                     ("minecraft:gold_ingot", 4), ("minecraft:golden_apple", 2), ("minecraft:diamond", 1))
            ]}]}))
        put(root + f"advancements/palaces/{name}.json", json.dumps({
            "display": {"icon": {"item": f"discman:disc_{name}"}, "title": {"translate": f"discman.palace.{name}"},
                        "description": {"translate": "discman.palace.cleared"},
                        "background": "minecraft:textures/gui/advancements/backgrounds/adventure.png",
                        "frame": "challenge", "show_toast": True, "announce_to_chat": False, "hidden": False},
            "criteria": {"trial": {"trigger": "minecraft:impossible"}}, "rewards": {"experience": 80}}))
