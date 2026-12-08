"""Bee variant palettes: the vanilla bee's textures are recoloured as the game loads (BeeVariantTextures), every
vanilla colour swapped for the variant's, so each variant is the vanilla bee with other colours. Writes
textures/palettes/bee_key.png (the vanilla colours, one row) and bee_<variant>.png (row 0 the colour each becomes,
row 1 the glow: what shines in the dark, transparent where nothing does). With --preview <png>, renders each variant
on the vanilla bee model.

Run it after a Minecraft update, or after changing a palette here: python3 -I tools/bee_palette.py [--preview out.png]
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
        'pollen': [(0, (50, .30, 1)), (1, (30, .65, .72))],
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
            out.append((ramp(spec[role], t), hsv(*glow) if glow else None))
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
    previews = []
    for variant in VARIANTS:
        pal = palette(variant)
        write(os.path.join(PALETTES, f'bee_{variant}.png'),
              png_bytes([[c + (255,) for c, _ in pal], [g + (255,) if g else (0, 0, 0, 0) for _, g in pal]]))
        previews.append(dict(zip(key(), pal)))
    if '--preview' in sys.argv:
        from bee_preview import render, sheet
        # rows: calm, calm with pollen, angry, angry with pollen; columns: each bee from the front, then the back
        views = []
        for state in ('bee', 'bee_nectar', 'bee_angry', 'bee_angry_nectar'):
            for mapping in [{}] + previews:
                tex, glow = recolour(textures[state], mapping)
                for yaw in (215, 35):
                    views.append(render(tex, glow, math.radians(yaw), math.radians(22), scale=9, size=(230, 180)))
        write(sys.argv[sys.argv.index('--preview') + 1], png_bytes(sheet(views, 2 * (len(previews) + 1))))


if __name__ == '__main__':
    main()
