"""Bee variant palettes: the vanilla bee's textures are recoloured as the game loads (BeeVariantTextures), every
vanilla colour swapped for the variant's, so each variant is the vanilla bee with other colours. Writes
textures/palettes/bee_key.png (the vanilla colours, one row) and bee_<variant>.png (row 0 the colour each becomes,
row 1 the glow: what shines in the dark, transparent where nothing does). With --preview <png>, renders each variant
on the vanilla bee model.

Run it after a Minecraft update, or after changing a palette here:
python3 -I tools/bee_palette.py [--preview out.png [--only common,warm,cold]]
It reads the vanilla bee textures from the Minecraft jar in the Gradle cache; only colours are written, never Mojang's
textures.
"""
import colorsys
import glob
import io
import math
import os
import struct
import sys
import zipfile
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_read import decode  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PALETTES = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures', 'palettes')
MINECRAFT = sorted(glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/*/minecraft-client.jar')))[-1]
TEXTURES = ['bee', 'bee_nectar', 'bee_angry', 'bee_angry_nectar',
            'bee_baby', 'bee_nectar_baby', 'bee_angry_baby', 'bee_angry_nectar_baby']

# The vanilla colours by what they paint. Ramps go light to dark.
ROLES = {
    'fur': [(254, 214, 104), (237, 195, 67), (228, 174, 59), (208, 142, 72), (197, 130, 60), (171, 103, 32),
            (150, 83, 36)],
    'band': [(165, 72, 22), (147, 66, 21), (116, 52, 16), (96, 51, 38), (95, 50, 37), (90, 36, 11), (85, 46, 34),
             (68, 37, 28), (67, 36, 27), (52, 25, 17), (22, 16, 14)],
    'pollen': [(255, 240, 230), (255, 220, 196), (248, 208, 181), (235, 202, 165), (217, 181, 141), (170, 134, 98)],
    'wing': [(247, 253, 253), (241, 242, 224)],
    'outline': [(48, 43, 55)],
    'eye': [(30, 30, 40)],
    'shine': [(124, 201, 209)],
    'angry': [(228, 0, 24), (171, 13, 30)],
}


def hsv(h, s, v):
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360, s, v)
    return round(r * 255), round(g * 255), round(b * 255)


def ramp(points, t):
    """A colour along hue-shifted (t, (h, s, v)) points, t 0 light .. 1 dark; hue takes the short way round."""
    for (t0, a), (t1, b) in zip(points, points[1:]):
        if t <= t1:
            k = (t - t0) / (t1 - t0) if t1 > t0 else 0
            dh = (b[0] - a[0] + 180) % 360 - 180
            return hsv(a[0] + dh * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k)
    return hsv(*points[-1][1])


# Each variant: a ramp per role (warm shades lean red, cool ones blue), and the glow colours.
VARIANTS = {
    'crimson': {
        'fur': [(0, (8, .64, .92)), (.35, (358, .74, .80)), (.7, (350, .80, .64)), (1, (342, .84, .48))],
        'band': [(0, (8, .62, .62)), (.4, (350, .6, .36)), (.75, (342, .55, .22)), (1, (335, .45, .10))],
        'pollen': [(0, (44, .42, 1)), (1, (34, .62, .84))],
        'wing': [(0, (24, .22, 1)), (1, (12, .32, .93))],
        'outline': [(0, (340, .35, .18))],
        'eye': [(0, (340, .40, .08))],
        'shine': [(0, (40, .80, 1))],
        'angry': [(0, (32, .95, 1)), (1, (14, .95, .85))],
        'glow': {'shine': (44, .75, 1), 'angry': (30, .9, 1)},
    },
    'warped': {
        'fur': [(0, (160, .45, .90)), (.35, (170, .58, .78)), (.7, (180, .66, .60)), (1, (192, .72, .46))],
        'band': [(0, (190, .6, .55)), (.4, (205, .55, .32)), (.75, (215, .55, .20)), (1, (225, .45, .09))],
        'pollen': [(0, (170, .18, 1)), (1, (190, .45, .75))],
        'wing': [(0, (180, .18, 1)), (1, (195, .28, .93))],
        'outline': [(0, (210, .40, .16))],
        'eye': [(0, (220, .45, .08))],
        'shine': [(0, (165, .60, 1))],
        'angry': [(0, (352, .90, 1)), (1, (342, .90, .80))],
        'glow': {'shine': (165, .55, 1), 'angry': (350, .85, 1)},
    },
    # Overworld bees, by the biome they're born in: close to the vanilla bee. A ('shift', hue, saturation x,
    # value x) role nudges the vanilla colours instead of replacing them; a role left out stays vanilla.
    'warm': {
        'fur': ('shift', -19, 1.30, 1.0),
        'band': ('shift', -12, 1.20, .88),
        'pollen': ('shift', -14, 1.25, 1.0),
        'wing': [(0, (40, .06, 1)), (1, (32, .14, .95))],
        'glow': {},
    },
    'cold': {
        'fur': [(0, (194, .07, 1)), (.35, (200, .13, .97)), (.7, (206, .21, .89)), (1, (214, .29, .77))],
        'band': [(0, (212, .22, .58)), (.4, (218, .27, .38)), (.75, (224, .30, .23)), (1, (230, .32, .09))],
        'pollen': [(0, (200, .06, 1)), (1, (210, .22, .82))],
        'wing': [(0, (200, .08, 1)), (1, (208, .18, .96))],
        'glow': {},
    },
    'cherry': {
        'fur': [(0, (340, .20, 1)), (.35, (336, .31, .99)), (.7, (331, .42, .92)), (1, (325, .52, .79))],
        'band': [(0, (338, .46, .52)), (.4, (333, .50, .36)), (.75, (328, .50, .23)), (1, (320, .42, .09))],
        'pollen': [(0, (345, .06, 1)), (1, (336, .30, .92))],
        'wing': [(0, (340, .08, 1)), (1, (334, .18, .97))],
        'glow': {},
    },
    'swamp': {
        'fur': ('shift', 24, .82, .82),
        'band': [(0, (60, .55, .50)), (.4, (75, .55, .34)), (.75, (90, .50, .21)), (1, (110, .40, .09))],
        'pollen': ('shift', 30, .8, .92),
        'wing': [(0, (90, .08, .98)), (1, (105, .16, .92))],
        'glow': {},
    },
    # Lush caves: fresh moss green, pink azalea pollen.
    'lush': {
        'fur': [(0, (74, .42, .93)), (.35, (82, .52, .85)), (.7, (92, .60, .72)), (1, (104, .64, .57))],
        'band': [(0, (100, .48, .42)), (.4, (112, .50, .29)), (.75, (126, .48, .18)), (1, (140, .42, .08))],
        'pollen': [(0, (322, .16, 1)), (1, (316, .42, .90))],
        'wing': [(0, (88, .06, 1)), (1, (98, .14, .96))],
        'glow': {},
    },
    # Sculk: dark sculk teal going blue-black, pale cyan pollen, glowing soul-cyan eyes.
    'sculk': {
        'fur': [(0, (186, .58, .50)), (.35, (192, .66, .40)), (.7, (198, .72, .30)), (1, (206, .76, .21))],
        'band': [(0, (200, .50, .20)), (.4, (206, .55, .13)), (.75, (212, .55, .08)), (1, (220, .50, .04))],
        'pollen': [(0, (178, .30, 1)), (1, (186, .55, .86))],
        'wing': [(0, (182, .10, 1)), (1, (192, .20, .96))],
        'outline': [(0, (212, .50, .10))],
        'eye': [(0, (215, .55, .05))],
        'shine': [(0, (180, .75, 1))],
        'angry': [(0, (184, .95, 1)), (1, (192, .95, .85))],
        'glow': {'shine': (180, .70, 1), 'angry': (184, .90, 1)},
    },
    'end': {
        'fur': [(0, (58, .14, .99)), (.35, (54, .22, .93)), (.7, (46, .32, .82)), (1, (36, .42, .68))],
        'band': [(0, (300, .40, .75)), (.4, (285, .50, .55)), (.75, (272, .55, .38)), (1, (262, .50, .18))],
        'pollen': [(0, (290, .12, 1)), (1, (275, .35, .78))],
        'wing': [(0, (280, .08, 1)), (1, (268, .15, .95))],
        'outline': [(0, (268, .45, .20))],
        'eye': [(0, (268, .50, .10))],
        'shine': [(0, (262, .16, .96))],
        'angry': [(0, (335, .78, .92)), (1, (325, .80, .76))],
        'glow': {'shine': (262, .16, .96), 'angry': (335, .78, .92)},
    },
}


def shift(c, dh, sat, val):
    h, s, v = colorsys.rgb_to_hsv(*(x / 255 for x in c))
    return hsv(h * 360 + dh, min(1, s * sat), min(1, v * val))


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def key():
    return [c for colours in ROLES.values() for c in colours]


def palette(variant):
    """The colour and the glow (or None) each key colour becomes."""
    spec = VARIANTS[variant]
    out = []
    for role, colours in ROLES.items():
        hi, lo = max(map(lum, colours)), min(map(lum, colours))
        for c in colours:
            t = (hi - lum(c)) / (hi - lo) if hi > lo else 0
            glow = spec['glow'].get(role)
            rule = spec.get(role, ('shift', 0, 1, 1))
            out.append((shift(c, *rule[1:]) if rule[0] == 'shift' else ramp(rule, t), hsv(*glow) if glow else None))
    return out


def png_bytes(rows):
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(data)


def vanilla():
    with zipfile.ZipFile(MINECRAFT) as jar:
        return {name: decode(jar.read(f'assets/minecraft/textures/entity/bee/{name}.png'))[2] for name in TEXTURES}


def egg_colours():
    """The vanilla bee spawn egg's colours (the egg is recoloured as the items atlas loads: atlases/items.json)."""
    with zipfile.ZipFile(MINECRAFT) as jar:
        rows = decode(jar.read('assets/minecraft/textures/item/bee_spawn_egg.png'))[2]
    return sorted({px[:3] for row in rows for px in row if px[3]})


def egg_palette(pal):
    """What each egg colour becomes for a bee whose key colours become {@code pal}: the nearest bee colour's new
    colour, off by as much as the egg colour is off that bee colour."""
    keys = key()
    out = []
    for e in egg_colours():
        i = min(range(len(keys)), key=lambda j: sum((a - b) ** 2 for a, b in zip(keys[j], e)))
        out.append(tuple(max(0, min(255, round(v + e[c] - keys[i][c]))) for c, v in enumerate(pal[i][0])))
    return out


def recolour(rows, mapping):
    """As BeeVariantTextures does it: the texture and its glow."""
    tex, glow = [], []
    for row in rows:
        tex.append([])
        glow.append([])
        for px in row:
            colour, lit = mapping.get(px[:3], (px[:3], None))
            tex[-1].append(tuple(colour) + (px[3],) if px[3] else px)
            glow[-1].append(tuple(lit) + (255,) if lit and px[3] else (0, 0, 0, 0))
    return tex, glow


def main():
    textures = vanilla()
    used = {px[:3] for rows in textures.values() for row in rows for px in row if px[3]}
    missing = used - set(key())
    assert not missing, f'vanilla bee colours without a role (Minecraft update?): {sorted(missing)}'
    write(os.path.join(PALETTES, 'bee_key.png'), png_bytes([[c + (255,) for c in key()]]))
    write(os.path.join(PALETTES, 'bee_egg_key.png'), png_bytes([[c + (255,) for c in egg_colours()]]))
    only = sys.argv[sys.argv.index('--only') + 1].split(',') if '--only' in sys.argv else ['common'] + list(VARIANTS)
    order = ['warm', 'cold', 'cherry', 'swamp', 'lush', 'crimson', 'warped', 'end', 'sculk']
    previews = []
    for variant in sorted(VARIANTS, key=lambda v: order.index(v) if v in order else len(order)):
        pal = palette(variant)
        write(os.path.join(PALETTES, f'bee_{variant}.png'),
              png_bytes([[c + (255,) for c, _ in pal], [g + (255,) if g else (0, 0, 0, 0) for _, g in pal]]))
        write(os.path.join(PALETTES, f'bee_egg_{variant}.png'), png_bytes([[c + (255,) for c in egg_palette(pal)]]))
        if variant in only:
            previews.append(dict(zip(key(), pal)))
    if '--preview' in sys.argv:
        from bee_preview import render, sheet
        # a row per bee; columns: calm, calm with pollen, angry, angry with pollen, each from the front then the back
        views = []
        for mapping in ([{}] if 'common' in only else []) + previews:
            for state in ('bee', 'bee_nectar', 'bee_angry', 'bee_angry_nectar'):
                tex, glow = recolour(textures[state], mapping)
                for yaw in (215, 35):
                    views.append(render(tex, glow, math.radians(yaw), math.radians(22), scale=9, size=(230, 180)))
        write(sys.argv[sys.argv.index('--preview') + 1], png_bytes(sheet(views, 8)))


if __name__ == '__main__':
    main()
