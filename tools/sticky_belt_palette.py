"""Sticky Belts are Create's belt recoloured as the game loads (vanilla's paletted_permutations atlas source, like Royal
Jelly), so no copy of Create's belt textures ships with the mod. This writes the palettes it needs:
textures/palettes/belt_key.png, every colour of the belt textures, sticky_belt.png, the see-through honey colour for
each (the belt), and sticky_belt_item.png, the same colours solid (the item's icon). Run it after a Create update: it
reads the belt textures from the Create jar in the Gradle cache.

Textures recoloured (see assets/minecraft/atlases/blocks.json and items.json): Create's belt, belt_scroll,
belt_diagonal, belt_diagonal_scroll and the belt_connector item. The rubber's dark greys become deep, red-leaning amber,
its light ones bright gold; on the belt see-through like a honey block (vanilla's honey is about 190 of 255 opaque)."""
import colorsys
import glob
import os
import struct
import sys
import zipfile
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402

HOME = os.path.expanduser('~/.gradle/caches')
CREATE = sorted(glob.glob(HOME + '/modules-2/files-2.1/maven.modrinth/create-fly/*/*/create-fly-*.jar'))[-1]
SOURCES = ['block/belt.png', 'block/belt_scroll.png', 'block/belt_diagonal.png', 'block/belt_diagonal_scroll.png',
           'item/belt_connector.png']
OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures',
                   'palettes')

# Honey, hue-shifted: the dark rubber turns a deep amber leaning red, the light ridges a pale gold.
# Stops as (hue in degrees, saturation, value, alpha) by how bright the rubber is.
RAMP = [(0.0, (22, 0.95, 0.62, 225)), (0.35, (31, 0.96, 0.90, 200)), (0.65, (38, 0.88, 0.98, 190)),
        (0.85, (43, 0.72, 1.0, 185)), (1.0, (48, 0.45, 1.0, 180))]


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def ramp(t):
    t = min(max(t, 0.0), 1.0)
    for (t0, c0), (t1, c1) in zip(RAMP, RAMP[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0)
            h, s, v, a = (x + (y - x) * f for x, y in zip(c0, c1))
            return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h / 360, s, v)) + (round(a),)
    return ramp(1.0)


def write(path, colors):
    raw = b'\x00' + b''.join(bytes(c) for c in colors)
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', len(colors), 1, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


colors = set()
for name in SOURCES:
    _, _, rows = decode(zipfile.ZipFile(CREATE).read('assets/create/textures/' + name))
    colors |= {tuple(p[:3]) for row in rows for p in row if p[3]}
key = sorted(colors, key=lum)
low, high = lum(key[0]), lum(key[-1])
honey = [ramp((lum(c) - low) / max(high - low, 1)) for c in key]
os.makedirs(OUT, exist_ok=True)
write(os.path.join(OUT, 'belt_key.png'), [c + (255,) for c in key])
write(os.path.join(OUT, 'sticky_belt.png'), honey)
write(os.path.join(OUT, 'sticky_belt_item.png'), [c[:3] + (255,) for c in honey])
print(len(key), 'belt colours')
