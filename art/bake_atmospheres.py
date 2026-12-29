"""Bake the panoramic skies and heat textures used by the cinematics.

The build packages the PNGs directly. Regeneration requires NumPy and Pillow.
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).parent / "atmosphere"
OUT.mkdir(exist_ok=True)
WIDTH, HEIGHT = 1024, 512
X, Y = np.meshgrid(np.linspace(0, 1, WIDTH, endpoint=False), np.linspace(0, 1, HEIGHT))
PALETTES = {
    # Gradient from zenith through the horizon to the nadir.
    "copper": (["071825", "17374d", "829fae", "293846", "18232a"], "a9d8ec", "162936", "577488", "storm"),
    "amethyst": (["0c0a23", "21143e", "846aa4", "3e325c", "211d38"], "e0b5ff", "322347", "75608e", "nebula"),
    "gold": (["49314c", "ac6174", "ffce8b", "8f5c5b", "583b49"], "fff0ba", "926072", "d3a18e", "gold"),
    "lapis": (["050e25", "182840", "6e90a9", "253d55", "101e35"], "c9e6f4", "132034", "465e79", "storm"),
    "diamond": (["101f4a", "355b86", "a6d9e7", "6083a2", "294467"], "dcf8ff", "293d64", "7798ae", "alpine"),
    "emerald": (["102a32", "245059", "c0d7a1", "608676", "273c43"], "e5f1b3", "2d5560", "7c9a83", "forest"),
    "nether": (["251423", "662838", "eca05d", "803d3d", "2a2029"], "ffd17c", "421e2d", "966257", "ash"),
}


def rgb(value):
    return np.array([int(value[i:i + 2], 16) for i in (0, 2, 4)], dtype=float)


def lerp(a, b, weight):
    return a + (b - a) * np.asarray(weight)[..., None]


def save(name, value):
    Image.fromarray(np.uint8(np.clip(value, 0, 255))).save(OUT / (name + ".png"), optimize=True)


def smooth(f):
    f = np.clip(f, 0, 1)
    return f * f * (3 - 2 * f)


def lattice(rng, horizontal, vertical, x=X, y=Y):
    table = rng.random((vertical + 1, horizontal))
    xx, yy = (x % 1) * horizontal, np.clip(y, 0, 0.99999) * vertical
    i, j = xx.astype(int), yy.astype(int)
    a, b = smooth(xx - i), smooth(yy - j)
    next_i = (i + 1) % horizontal
    return (table[j, i] * (1 - a) + table[j, next_i] * a) * (1 - b) + (
        table[j + 1, i] * (1 - a) + table[j + 1, next_i] * a) * b


def noise(rng, horizontal, vertical, x=X, y=Y, octaves=5):
    result = np.zeros_like(x)
    weight = 1.0
    for octave in range(octaves):
        result += weight * lattice(rng, horizontal * 2 ** octave, vertical * 2 ** octave, x, y)
        weight *= 0.55
    return result / sum(0.55 ** i for i in range(octaves))


def distance(center):
    return np.minimum(abs(X - center), 1 - abs(X - center))


def skyline(rng, scene, low, high, horizon):
    for layer in range(3):
        y = 0.55 + layer * 0.049
        x = X[0]
        layer_z = np.full_like(x, 0.52)
        ridge = noise(rng, 6 + layer * 5, 1, x, layer_z)
        relief = np.maximum(0, ridge - 0.25)
        if scene == "gold":
            # Connected terraces, offset roofs and an uneven silhouette in each district.
            count = 6 + layer * 3
            district = (x * count + layer * .47) % count
            positions = district % 1
            height = rng.uniform(.26, .62, count)[district.astype(int)]
            center = rng.uniform(.35, .65, count)[district.astype(int)]
            center_distance = abs(positions - center)
            terraces = np.maximum(0, .34 - center_distance * .62)
            roof = np.where(center_distance < .24, .12 + np.maximum(0, .22 - center_distance) * .8, 0)
            tower = np.where(center_distance < .095, height * (.66 + .34 * (1 - center_distance / .095)), 0)
            annex = np.where(abs(positions - (1 - center) * .51) < .068, height * .37, 0)
            relief = relief * .38 + terraces + np.maximum(roof + tower, annex)
        elif scene in ("alpine", "ash"):
            relief = relief ** 1.35 * 1.34
        elif scene == "storm":
            relief *= 0.37
        edge = y - relief * (0.22 - layer * 0.032)
        mask = smooth((Y - edge) / 0.010)
        tint = lerp(high if layer == 0 else low, horizon, np.clip((Y - edge) * (3.3 - layer * 0.45), 0, 0.53))
        yield mask * (0.61 + layer * 0.10), tint
        if scene == "alpine" and layer < 2:
            snow = (1 - smooth((Y - edge - 0.008) / .025)) * mask * smooth(relief * 2)
            yield snow * 0.42, rgb("b3d4e5")


def panorama(name, values, rng):
    gradient, light, shadow, bright, scene = values
    colors = np.array([rgb(c) for c in gradient])
    stamps = [0, .30, .49, .68, 1]
    result = np.stack([np.interp(Y, stamps, colors[:, i]) for i in range(3)], axis=-1)
    sunward = np.exp(-(distance(.39) / .21) ** 2)
    haze = np.exp(-((Y - .458) / .10) ** 2)
    result = lerp(result, rgb(light), sunward * haze * (.49 if scene == "gold" else .28))

    fine = noise(rng, 13, 5, X, Y, 4)
    cloud = noise(rng, 7, 3, X + (fine - .5) * .10, Y, 6)
    if scene == "nebula":
        belt = .34 + .14 * np.sin(X * 2 * np.pi - .8)
        veil = np.exp(-((Y - belt) / .125) ** 2)
        tint = lerp(rgb("533368"), rgb("c181d0"), fine)
        result = lerp(result, tint, veil * smooth((cloud - .31) * 2) * .67)
        for _ in range(410):
            x, y = rng.integers(0, WIDTH), rng.integers(14, int(HEIGHT * .44))
            intensity = rng.uniform(.10, .83)
            result[y, x] = lerp(result[y, x], rgb("e7cdff"), intensity)
    else:
        mask = smooth((cloud - (.35 if scene in ("storm", "ash") else .43)) * 3.8)
        breadth = np.exp(-((Y - .275) / .21) ** 2)
        lit = smooth((cloud - np.roll(cloud, 4, axis=0)) * 10 + fine - .21)
        tint = lerp(rgb(shadow), rgb(bright), lit * .72 + sunward * (0.28 if scene == "gold" else .08))
        result = lerp(result, tint, mask * breadth * (.96 if scene == "storm" else .77))
        result = lerp(result, rgb(light), sunward * np.exp(-((Y - .433) / .056) ** 2) * .16 * (1 - mask))
    if scene in ("alpine", "nebula"):
        tint = rgb("9cebd9" if scene == "alpine" else "df9fdf")
        for i in range(2):
            curve = .225 + .066 * i + .064 * np.sin(X * 4 * np.pi - i) + .032 * np.sin(X * 10 * np.pi + i)
            curtain = np.exp(-((Y - curve) / (.018 + .035 * fine)) ** 2)
            visibility = smooth((cloud - .33) * 4) * np.exp(-(distance(.29 + .23 * i) / .30) ** 2)
            result = lerp(result, tint, curtain * visibility * .34)
    for mask, tint in skyline(rng, scene, rgb(shadow), rgb(bright), rgb(gradient[2])):
        result = lerp(result, tint, mask)
    result += (fine - .5)[..., None] * 5
    save(name, result)


def moving_clouds(rng):
    warp = noise(rng, 8, 4, X, Y, 4) - .5
    clouds = noise(rng, 10, 4, X + warp * .07, Y, 6)
    cover = smooth((clouds - .34) * 3.5) * np.exp(-((Y - .32) / .17) ** 2)
    lit = smooth((clouds - np.roll(clouds, 4, axis=0)) * 9 + .55)
    shade = (0.38 + lit * .61) * 255
    save("cloud_layer", np.stack((shade, shade, shade, cover * 196), axis=-1))


def solar_surface(rng):
    field = noise(rng, 18, 12, X, Y)
    twist = noise(rng, 9, 6, X, Y, 4) - .5
    cells = noise(rng, 82, 44, X + twist * .055 + .016 * np.sin(12 * Y), Y, 5)
    flow = np.sin((field * 14 + twist * 6 + X * 8) * 2 * np.pi)
    plasma = np.clip(.54 + (cells - .47) * 1.75 + flow * .075, 0, 1)
    valleys = smooth((.37 - field) * 5) * .73
    base = lerp(rgb("b63413"), rgb("fff39a"), plasma)
    base = lerp(base, rgb("802313"), valleys)
    veins = np.exp(-((cells - .66) / .065) ** 2) * .35
    save("solar_surface", lerp(base, rgb("fffbc9"), veins))


if __name__ == "__main__":
    for i, (name, values) in enumerate(PALETTES.items()):
        panorama(name, values, np.random.default_rng(5761 + 137 * i))
    moving_clouds(np.random.default_rng(104))
    solar_surface(np.random.default_rng(277))
