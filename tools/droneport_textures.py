"""Writes the Droneport's placeholder textures and its modules' item textures, made from Create's brass casing (read
from the Create jar in the Gradle cache: only what is made from it is written). To be replaced by real art.
Run: python3 -I tools/droneport_textures.py [--force]

A brass casing machine. Slim windows in its sides (droneport_side.png) show the wax inside and the drone docked on the
pad; the rim on top (droneport_top.png) holds the hatch, two brass flaps (droneport_hatch.png), and a socket for each
module. The pad (droneport_pad.png) rides on an iron spring (droneport_spring.png). Each module is a brass plug with a
coloured core: its face in the rim (droneport_module_<kind>.png) and its item (item/<kind>_module.png). Warm shades lean
red as they darken, cool ones (glass, iron) blue. Files that already exist are kept (they may have been repainted),
unless --force.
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
OUTLINE = hexc(0x2A1A10)
# each module's core, light -> dark: Blaze a blaze rod's glow, Chorus chorus fruit, Compass a red needle on steel
CORES = {
    'blaze': [hexc(0xFFF07A), hexc(0xFFB52A), hexc(0xE2621A), hexc(0x9A2A12)],
    'chorus': [hexc(0xE8C8F0), hexc(0xB88BC8), hexc(0x8A5AA6), hexc(0x553070)],
    'compass': [hexc(0xF0F2F6), hexc(0xB8BCC8), hexc(0xE0402E), hexc(0x8A1E1A)],
}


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
    """The rim round the hatch: the casing's brass edge, a dark lip into the hatch, and a socket in the rim for each
    module (Blaze left, Chorus at the back, Compass right, seen from the front)."""
    rows = [row[:] for row in base]
    for y in range(2, 14):
        for x in range(2, 14):
            rows[y][x] = BRASS[4] if x in (2, 13) or y in (2, 13) else WOOD
    for z in range(6, 10):
        rows[z][1] = BRASS[6]
        rows[z][14] = BRASS[6]
    for x in range(6, 10):
        rows[14][x] = BRASS[6]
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


def module_face(kind):
    """A module's face in the rim: on top, at x/y 4-7 (4 x 4 at most), its coloured core in a brass collar; rows 0-1
    its sides, brass over a band of its colour."""
    core = CORES[kind]
    rows = [[BRASS[3]] * 16 for _ in range(16)]
    for x in range(16):
        rows[0][x] = BRASS[1]
        rows[1][x] = core[2]
    for y in range(4, 8):
        for x in range(4, 8):
            rim = x in (4, 7) or y in (4, 7)
            rows[y][x] = BRASS[2] if rim else core[1]
    rows[5][5] = core[0]
    if kind == 'compass':
        rows[5][5], rows[6][6] = core[2], core[1]
    return rows


def module_item(kind):
    """A module as an item: a brass plug, two iron prongs below, its coloured core showing through a window."""
    core = CORES[kind]
    img = [[CLEAR] * 16 for _ in range(16)]
    for y in range(2, 12):
        for x in range(3, 13):
            if (x in (3, 12)) and (y in (2, 11)):
                continue
            img[y][x] = BRASS[1] if y < 4 else BRASS[2] if y < 9 else BRASS[3]
    for y in range(4, 10):
        for x in range(5, 11):
            edge = x in (5, 10) or y in (4, 9)
            img[y][x] = BRASS[5] if edge else core[1] if y > 5 else core[0]
    img[7][7] = core[2]
    img[8][8] = core[3]
    if kind == 'compass':
        for y, x in ((5, 9), (6, 8), (7, 7), (8, 6)):
            img[y][x] = core[2]
        img[7][7] = core[3]
    for x, y in ((4, 3), (11, 3), (4, 10), (11, 10)):
        img[y][x] = BRASS[0]
    for x in (5, 6, 9, 10):
        for y in (12, 13):
            img[y][x] = IRON[1] if x in (5, 9) else IRON[2]
    return outline(img)


def outline(img):
    """A dark edge on every filled pixel that touches an empty one."""
    h, w = len(img), len(img[0])
    out = [row[:] for row in img]
    for y in range(h):
        for x in range(w):
            if img[y][x][3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < w and 0 <= ny < h) or img[ny][nx][3] == 0:
                    out[y][x] = OUTLINE
                    break
    return out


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
    for kind in CORES:
        write(os.path.join(ROOT, f'droneport_module_{kind}.png'), module_face(kind))
        write(os.path.join(TEXTURES, 'item', f'{kind}_module.png'), module_item(kind))
