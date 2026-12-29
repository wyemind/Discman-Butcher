"""Draw the combo sticker and its numeral atlas from hand-lettered silhouettes."""
from pathlib import Path
from random import Random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

OUT = Path(__file__).parent / "hud"
OUT.mkdir(exist_ok=True)
SCALE = 3

# Each glyph is one silhouette followed by any cutouts.
GLYPHS = {
    "C": [[(8, 24), (28, 8), (67, 8), (58, 31), (39, 27), (26, 39), (21, 64), (29, 73),
           (52, 69), (54, 91), (18, 94), (3, 75)]],
    "O": [[(13, 16), (39, 6), (64, 13), (70, 32), (56, 83), (33, 99), (9, 87), (3, 65)],
          [(31, 31), (47, 28), (47, 44), (38, 69), (25, 73), (23, 58)]],
    "M": [[(2, 94), (18, 9), (33, 10), (40, 43), (56, 9), (72, 10), (67, 93), (45, 93),
           (48, 62), (36, 80), (27, 62), (22, 89)]],
    "B": [[(3, 92), (19, 8), (56, 10), (70, 24), (64, 44), (53, 49), (65, 60), (59, 82), (39, 96)],
          [(36, 26), (50, 27), (48, 36), (33, 39)], [(30, 58), (46, 58), (43, 69), (27, 73)]],
    "0": [[(11, 14), (44, 5), (65, 17), (66, 40), (54, 86), (30, 97), (8, 86), (4, 59)],
          [(28, 31), (44, 27), (45, 39), (36, 69), (24, 74), (22, 60)]],
    "1": [[(8, 29), (35, 10), (54, 9), (43, 73), (58, 74), (52, 94), (7, 94),
           (11, 75), (23, 73), (30, 39), (18, 47)]],
    "2": [[(13, 14), (40, 6), (63, 16), (66, 35), (54, 52), (28, 69),
           (59, 69), (53, 93), (4, 93), (6, 73), (42, 44), (46, 29), (34, 24), (15, 33)]],
    "3": [[(15, 11), (49, 7), (67, 21), (59, 44), (49, 50), (63, 61), (61, 79), (40, 95),
           (6, 91), (12, 72), (39, 74), (43, 65), (26, 59), (29, 42), (47, 37), (47, 27), (12, 32)]],
    "4": [[(32, 7), (51, 9), (22, 55), (39, 54), (45, 37), (61, 36), (58, 54), (68, 51),
           (64, 71), (54, 73), (50, 94), (29, 95), (32, 74), (4, 73), (6, 51)]],
    "5": [[(20, 10), (68, 9), (62, 29), (36, 30), (32, 43), (57, 44), (63, 60),
           (56, 81), (32, 96), (5, 89), (12, 69), (33, 73), (43, 66), (38, 57), (12, 57)]],
    "6": [[(25, 13), (59, 7), (66, 26), (41, 28), (29, 42), (49, 40), (62, 52),
           (62, 71), (47, 91), (25, 97), (5, 83), (4, 58)],
          [(25, 59), (41, 55), (43, 65), (34, 76), (22, 73)]],
    "7": [[(11, 13), (68, 7), (64, 33), (40, 63), (32, 92), (10, 96), (19, 65), (42, 34), (9, 36)]],
    "8": [[(18, 13), (45, 5), (64, 18), (64, 36), (52, 47), (63, 61), (59, 79), (36, 95),
           (13, 95), (3, 82), (6, 64), (16, 51), (10, 40)],
          [(31, 26), (43, 22), (45, 31), (38, 38), (28, 35)],
          [(26, 61), (41, 56), (43, 65), (35, 75), (22, 75)]],
    "9": [[(13, 16), (37, 5), (58, 11), (66, 30), (58, 58), (43, 84), (18, 96), (7, 82),
           (31, 70), (40, 57), (19, 60), (5, 46)],
          [(27, 26), (41, 22), (46, 32), (37, 43), (23, 40)]],
    "+": [[(28, 17), (47, 14), (44, 42), (66, 40), (61, 56), (41, 59),
           (37, 83), (18, 86), (23, 60), (5, 63), (8, 46), (25, 43)]],
    "x": [[(20, 27), (34, 23), (41, 42), (55, 24), (71, 33), (50, 58), (62, 82), (44, 87),
           (36, 70), (19, 89), (4, 79), (27, 54)]],
    ".": [[(24, 72), (53, 68), (48, 89), (22, 93)]],
}


def mask(size, glyph, anchor, scale=1, slope=0):
    image = Image.new("L", size)
    draw = ImageDraw.Draw(image)
    for i, shape in enumerate(GLYPHS[glyph]):
        points = [((anchor[0] + x * scale) * SCALE, (anchor[1] + (y + x * slope) * scale) * SCALE)
                  for x, y in shape]
        draw.polygon(points, fill=255 if i == 0 else 0)
    return image


def outline(image, radius):
    return image.filter(ImageFilter.MaxFilter(2 * radius * SCALE + 1))


def lay(canvas, region, color):
    layer = Image.new("RGBA", canvas.size, color)
    layer.putalpha(region)
    canvas.alpha_composite(layer)


def logo():
    size = (520 * SCALE, 200 * SCALE)
    result = Image.new("RGBA", size)
    silhouettes = Image.new("L", size)
    sticker = Image.new("L", size)
    ink = ImageDraw.Draw(sticker)
    ink.polygon([(x * SCALE, y * SCALE) for x, y in [
        (24, 90), (52, 78), (35, 65), (137, 30), (175, 43), (248, 19), (283, 39),
        (371, 10), (404, 27), (484, 15), (467, 44), (503, 66), (470, 98), (485, 134),
        (437, 146), (417, 181), (369, 157), (297, 181), (249, 159), (166, 192),
        (144, 164), (69, 184), (79, 159), (16, 151), (45, 126), (9, 115)]], fill=255)
    lay(result, outline(sticker, 5), "#100e19")
    lay(result, sticker, "#9281dc")
    core = sticker.filter(ImageFilter.MinFilter(2 * 6 * SCALE + 1))
    lay(result, core, "#21192d")
    speckles = ImageDraw.Draw(result)
    random = Random(621)
    for _ in range(94):
        x, y = random.randrange(17, 504), random.randrange(19, 180)
        radius = random.choice((1, 1, 1.5, 2, 3))
        if core.getpixel((x * SCALE, y * SCALE)) == 0:
            continue
        speckles.ellipse(((x-radius)*SCALE, (y-radius)*SCALE, (x+radius)*SCALE, (y+radius)*SCALE),
                         fill=random.choice(("#593752", "#79649e", "#d34b9b")))
    for glyph, x, y, slope in zip("COMBO", (42, 125, 210, 301, 385), (51, 46, 44, 39, 30),
                                   (-.04, -.11, -.09, -.12, -.18)):
        silhouettes = ImageChops.lighter(silhouettes, mask(size, glyph, (x, y), 1.33, slope))
    shadow = ImageChops.offset(silhouettes, 0, 7 * SCALE)
    lay(result, outline(shadow, 7), "#0e0b15")
    lay(result, outline(shadow, 2), "#9f2b75")
    lay(result, outline(silhouettes, 4), "#15111c")
    lay(result, silhouettes, "#f86cb6")
    fill = Image.new("RGBA", size)
    paint = ImageDraw.Draw(fill)
    paint.polygon([(0, 0), (size[0], 0), (size[0], 67 * SCALE), (0, 122 * SCALE)], fill="#ffb5d8")
    fill.putalpha(ImageChops.multiply(fill.getchannel("A"), silhouettes))
    result.alpha_composite(fill)
    lay(result, ImageChops.subtract(silhouettes, ImageChops.offset(silhouettes, 2 * SCALE, 3 * SCALE)), "#ffdfec")
    return result.resize((520, 200), Image.Resampling.LANCZOS)


def numerals():
    size = (80 * SCALE, 110 * SCALE)
    atlas = Image.new("RGBA", (13 * 80, 110))
    for i, glyph in enumerate("0123456789+x."):
        face = mask(size, glyph, (6, 4), .92, -.045)
        cast = ImageChops.offset(face, 2 * SCALE, 4 * SCALE)
        cell = Image.new("RGBA", size)
        lay(cell, outline(cast, 6), "#110f1b")
        lay(cell, outline(cast, 3), "#765fbb")
        lay(cell, outline(face, 3), "#221930")
        lay(cell, face, "#fff4e8")
        low = Image.new("L", size)
        ImageDraw.Draw(low).polygon([(0, 71 * SCALE), (size[0], 47 * SCALE), (size[0], size[1]), (0, size[1])], fill=255)
        lay(cell, ImageChops.multiply(low, face), "#e8d6ed")
        atlas.paste(cell.resize((80, 110), Image.Resampling.LANCZOS), (i * 80, 0))
    return atlas


if __name__ == "__main__":
    logo().save(OUT / "combo.png", optimize=True)
    numerals().save(OUT / "digits.png", optimize=True)
