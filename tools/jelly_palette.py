"""Royal Jelly is honey recoloured as the game loads (vanilla's paletted_permutations atlas source, the one armour
trims use), so no copy of the honey textures ships with the mod. This writes the two palettes it needs:
textures/palettes/honey_key.png, every honey colour of the textures recoloured, and royal_jelly.png, the jelly colour
for each. Run it after a Create or Minecraft update: it reads the honey textures from the jars in the Gradle cache.

Textures recoloured (see assets/minecraft/atlases/blocks.json and items.json): Create's honey_still, honey_flow and
honey_bucket, and vanilla's honey_block_top, _side and _bottom. The golds become creamy jelly; honey's pale
highlights become a pearly pink or lilac sheen."""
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
MINECRAFT = sorted(glob.glob(HOME + '/fabric-loom/*/minecraft-client.jar'))[-1]
SOURCES = [(CREATE, 'assets/create/textures/block/honey_still.png'),
           (CREATE, 'assets/create/textures/block/honey_flow.png'),
           (CREATE, 'assets/create/textures/item/honey_bucket.png'),
           (MINECRAFT, 'assets/minecraft/textures/block/honey_block_top.png'),
           (MINECRAFT, 'assets/minecraft/textures/block/honey_block_side.png'),
           (MINECRAFT, 'assets/minecraft/textures/block/honey_block_bottom.png')]
OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures',
                   'palettes')

# creamy jelly from deep gold to ivory, by how bright the honey colour is
RAMP = [(0.0, (0xD0, 0x94, 0x3E)), (0.3, (0xE4, 0xB2, 0x5C)), (0.55, (0xEF, 0xC7, 0x7A)), (0.8, (0xF6, 0xDA, 0xA0)),
        (1.0, (0xFB, 0xEA, 0xC4))]
PEARL_PINK, PEARL_LILAC = (0xF6, 0xCD, 0xE2), (0xDF, 0xD0, 0xF7)


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def honey(c):
    """Honey colours are strong oranges and golds; leave the bucket's iron greys alone."""
    return c[0] - c[2] > 80


def pale(c):
    """Honey's whitish highlights: much more blue than the golds."""
    return c[2] > 0x60


def ramp(t):
    t = min(max(t, 0.0), 1.0)
    for (t0, c0), (t1, c1) in zip(RAMP, RAMP[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0)
            return tuple(round(a + (b - a) * f) for a, b in zip(c0, c1))
    return RAMP[-1][1]


def write(path, colors):
    raw = b'\x00' + b''.join(bytes(c) + b'\xff' for c in colors)
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', len(colors), 1, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


colors = set()
for jar, name in SOURCES:
    _, _, rows = decode(zipfile.ZipFile(jar).read(name))
    colors |= {p[:3] for row in rows for p in row if p[3] and honey(p[:3])}
golds = [c for c in colors if not pale(c)]
low, high = min(map(lum, golds)), max(map(lum, golds))
key = sorted(colors, key=lum)
jelly = []
for c in key:
    if pale(c):
        # the brighter the highlight, the more lilac than pink
        jelly.append(PEARL_LILAC if lum(c) > 220 else PEARL_PINK)
    else:
        jelly.append(ramp((lum(c) - low) / (high - low)))
os.makedirs(OUT, exist_ok=True)
write(os.path.join(OUT, 'honey_key.png'), key)
write(os.path.join(OUT, 'royal_jelly.png'), jelly)
print(len(key), 'honey colours')
