"""Sticky Belts are Create's belt coated with honey or slime, recoloured as the game loads (vanilla's
paletted_permutations atlas source, like Royal Jelly), so no copy of Create's belt textures ships with the mod. This
writes the palettes it needs: textures/palettes/belt_key.png, every colour of the belt textures, and honey_belt.png and
slime_belt.png, the see-through coat colour for each. Run it after a Create update: it reads the belt textures from the
Create jar in the Gradle cache.

Textures recoloured (see assets/minecraft/atlases/blocks.json): Create's belt, belt_scroll, belt_diagonal and
belt_diagonal_scroll. Honey: the rubber's dark greys become deep, red-leaning amber, its light ones bright gold. Slime:
dark greys a deep green leaning blue, light ones a pale yellow-green. Both see-through like a honey or slime block
(about 190 of 255 opaque)."""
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
SOURCES = ['block/belt.png', 'block/belt_scroll.png', 'block/belt_diagonal.png', 'block/belt_diagonal_scroll.png']
OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures',
                   'palettes')

# Hue-shifted ramps: shades lean warm-red (honey) or cool-blue (slime), highlights go pale.
# Stops as (hue in degrees, saturation, value, alpha) by how bright the rubber is.
HONEY = [(0.0, (22, 0.95, 0.62, 225)), (0.35, (31, 0.96, 0.90, 200)), (0.65, (38, 0.88, 0.98, 190)),
         (0.85, (43, 0.72, 1.0, 185)), (1.0, (48, 0.45, 1.0, 180))]
SLIME = [(0.0, (152, 0.78, 0.40, 225)), (0.35, (130, 0.70, 0.62, 205)), (0.65, (110, 0.62, 0.80, 190)),
         (0.85, (97, 0.52, 0.90, 185)), (1.0, (86, 0.36, 0.97, 180))]


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def ramp(stops, t):
    t = min(max(t, 0.0), 1.0)
    for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0)
            h, s, v, a = (x + (y - x) * f for x, y in zip(c0, c1))
            return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h / 360, s, v)) + (round(a),)
    return ramp(stops, 1.0)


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
os.makedirs(OUT, exist_ok=True)
write(os.path.join(OUT, 'belt_key.png'), [c + (255,) for c in key])
for name, stops in (('honey_belt', HONEY), ('slime_belt', SLIME)):
    write(os.path.join(OUT, name + '.png'), [ramp(stops, (lum(c) - low) / max(high - low, 1)) for c in key])
print(len(key), 'belt colours')
