"""Writes the Droneport's placeholder textures, made from Create's brass casing (read
from the Create jar in the Gradle cache: only what is made from it is written). To be replaced by real art.
Run: python3 -I tools/droneport_textures.py [--force]

A brass casing machine. Slim windows in its sides (droneport_side.png) show the Gloam inside and the drone docked on the
pad; the rim on top (droneport_top.png) holds the hatch: two brass flaps (droneport_hatch.png). The pad
(droneport_pad.png) rides on an iron spring (droneport_spring.png). Warm shades lean red as they darken, cool ones
(glass, iron) blue. Files that already exist are kept (they may have been repainted), unless --force.
"""
import glob
import os
import struct
import sys
import zipfile
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_read import decode  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURES = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures')
ROOT = os.path.join(TEXTURES, 'block')


def png(path, rows):
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def hexc(value, alpha=255):
    return ((value >> 16) & 255, (value >> 8) & 255, value & 255, alpha)


CLEAR = (0, 0, 0, 0)
# Create's brass casing, light -> dark, and its dark wood panel
BRASS = [hexc(0xFFEB8C), hexc(0xF7CB6C), hexc(0xE4B763), hexc(0xCEA05A), hexc(0x9E6947), hexc(0x724731),
         hexc(0x592424)]
WOOD = hexc(0x3A2411)
IRON = [hexc(0xD8DCE4), hexc(0x9C9CAA), hexc(0x6B6878), hexc(0x3E3A48)]
GLASS, GLASS_SHINE = hexc(0xCFE6EE, 64), hexc(0xF4FBFF, 150)


def create_jar():
    """The Create jar the build uses (create_fly_version in gradle.properties)."""
    version = None
    with open(os.path.join(REPO, 'gradle.properties')) as f:
        for line in f:
            if line.strip().startswith('create_fly_version'):
                version = line.split('=', 1)[1].strip()
    jars = glob.glob(os.path.expanduser(f'~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/{version}/*/'
                                        f'create-fly-{version}.jar'))
    if not jars:
        sys.exit(f'Create {version} not in the Gradle cache: build once first')
    return jars[0]


def casing():
    with zipfile.ZipFile(create_jar()) as jar:
        _, _, rows = decode(jar.read('assets/create/textures/block/brass_casing.png'))
    return [[tuple(p) for p in row] for row in rows]


def droneport_side(base):
    """The brass casing with a slim window in its wood panel: glass with a shine across it, in a dark brass frame lit
    from above-left."""
    rows = [row[:] for row in base]
    x0, x1, y0, y1 = 5, 10, 3, 12
    for y in range(y0 - 1, y1 + 2):
        for x in range(x0 - 1, x1 + 2):
            edge = x in (x0 - 1, x1 + 1) or y in (y0 - 1, y1 + 1)
            if edge:
                rows[y][x] = BRASS[5] if x == x0 - 1 or y == y0 - 1 else BRASS[3]
            else:
                rows[y][x] = GLASS_SHINE if 2 <= (x - x0) + (y1 - y) * 0.5 - (y - y0) * 0.5 + 4 <= 3 else GLASS
    return rows


def droneport_top(base):
    """The rim round the hatch: the casing's brass edge and a dark lip into the hatch."""
    rows = [row[:] for row in base]
    for y in range(2, 14):
        for x in range(2, 14):
            rows[y][x] = BRASS[4] if x in (2, 13) or y in (2, 13) else WOOD
    return rows


def droneport_hatch():
    """The two flaps, seen from above: left at x 0-4, right at x 5-9, both y 3-12; row 0 their edges. Brass plates with
    a dark rim, a rivet in each corner and a groove where they meet."""
    rows = [[BRASS[4]] * 16 for _ in range(16)]
    for x0 in (0, 5):
        for y in range(3, 13):
            for x in range(x0, x0 + 5):
                edge = x in (x0, x0 + 4) or y in (3, 12)
                rows[y][x] = BRASS[5] if edge else BRASS[1] if (x + y) % 5 else BRASS[2]
        for x, y in ((x0 + 1, 4), (x0 + 3, 4), (x0 + 1, 11), (x0 + 3, 11)):
            rows[y][x] = BRASS[0]
    for y in range(4, 12):
        rows[y][4] = BRASS[6]
        rows[y][5] = BRASS[6]
    return rows


def droneport_pad():
    """The pad, seen from above at x/y 4-11 (a dark edge, brass with a grip of grooves); row 0 its edge."""
    rows = [[BRASS[4]] * 16 for _ in range(16)]
    for y in range(4, 12):
        for x in range(4, 12):
            edge = x in (4, 11) or y in (4, 11)
            rows[y][x] = BRASS[5] if edge else BRASS[3] if (x + y) % 3 == 0 else BRASS[1]
    for x in range(16):
        rows[0][x] = BRASS[4]
    return rows


def droneport_spring():
    """An iron coil, x 0-3, the full height: bright turns with dark gaps, lit from the left."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(4):
            turn = y % 3
            rows[y][x] = IRON[3] if turn == 2 else IRON[0] if x == 0 and turn == 0 else IRON[1] if turn == 0 \
                else IRON[2]
    return rows


def write(path, rows):
    """Writes a texture, keeping one that is there already (it may have been repainted) unless --force."""
    name = os.path.relpath(path, TEXTURES)
    if os.path.exists(path) and '--force' not in sys.argv:
        print('kept', name)
        return
    png(path, rows)
    print('wrote', name)


if __name__ == '__main__':
    base = casing()
    write(os.path.join(ROOT, 'droneport_side.png'), droneport_side(base))
    write(os.path.join(ROOT, 'droneport_top.png'), droneport_top(base))
    write(os.path.join(ROOT, 'droneport_hatch.png'), droneport_hatch())
    write(os.path.join(ROOT, 'droneport_pad.png'), droneport_pad())
    write(os.path.join(ROOT, 'droneport_spring.png'), droneport_spring())
