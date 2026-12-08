"""Writes the placeholder textures (plain shapes, to be replaced by real art). Run: python3 -I tools/placeholder_textures.py"""
import os
import struct
import zlib

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures')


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


CASING, CASING_DARK = hexc(0xA7A89C), hexc(0x6E6F66)
HONEY, HONEY_DARK, HONEY_LIGHT = hexc(0xE8A82E), hexc(0xB07418), hexc(0xF6CF5A)
CLEAR = (0, 0, 0, 0)


def comb(x, y):
    # rows of little hexagon-ish cells; the pattern repeats every 8 pixels so joined tiles run on without a seam
    cx = (x + (2 if (y // 4) % 2 else 0)) % 4
    cy = y % 4
    if cy == 0 or cx == 0:
        return HONEY_DARK
    return HONEY_LIGHT if (cx == 1 and cy == 1) else HONEY


# connected texture bits, as Create's rectangle CT types use them: which way the face joins its neighbours
UP, DOWN, LEFT, RIGHT = 1, 2, 4, 8
# tile n of a connected texture folder -> joined directions (RectangleCTType / RectangleWithoutSingleCTType)
RECTANGLE = [2, 10, 14, 6, 3, 11, 15, 7, 1, 9, 13, 5, 8, 12, 4]
RECTANGLE_WITHOUT_SINGLE = [10, 14, 6, 11, 15, 7, 9, 13, 5]


def hive_face(joined=0):
    """A casing frame along every edge that does not join another block of the same hive, comb inside."""
    def frame(x, y):
        edges = []
        if not joined & UP:
            edges.append(y)
        if not joined & DOWN:
            edges.append(15 - y)
        if not joined & LEFT:
            edges.append(x)
        if not joined & RIGHT:
            edges.append(15 - x)
        return min(edges, default=16)

    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            d = frame(x, y)
            row.append(CASING_DARK if d == 0 else CASING if d == 1 else comb(x, y))
        rows.append(row)
    return rows


def entrance(rows):
    for y in range(5, 11):
        for x in range(5, 11):
            rows[y][x] = hexc(0x3A2508) if 6 <= x <= 9 and 6 <= y <= 9 else HONEY_DARK
    return rows


GLASS, GLASS_EDGE = hexc(0xCFE6F0, 150), hexc(0xF4FBFF, 230)
CORK = hexc(0x9C6B3C)
BLACK = hexc(0x2A2118)
WING = hexc(0xFFFFFF, 210)


def bottled_bee(body):
    rows = [[CLEAR] * 16 for _ in range(16)]
    for y in range(1, 3):
        for x in range(6, 10):
            rows[y][x] = CORK
    for y in range(3, 5):
        for x in range(6, 10):
            rows[y][x] = GLASS_EDGE if x in (6, 9) else GLASS
    for y in range(5, 15):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (5, 14)
            rows[y][x] = GLASS_EDGE if edge else GLASS
    for y in range(7, 9):
        for x in (6, 7, 9, 10):
            rows[y][x] = WING
    for y in range(9, 13):
        for x in range(5, 11):
            rows[y][x] = BLACK if x in (7, 9) else body
    rows[10][10] = BLACK
    return rows


JELLY, JELLY_DARK, JELLY_LIGHT = hexc(0xF0DFA6), hexc(0xDCC27A), hexc(0xFFF7DC)
POLLEN, POLLEN_DARK, POLLEN_LIGHT = hexc(0xF2B627), hexc(0xC98712), hexc(0xFFE36A)
IRON, IRON_DARK = hexc(0xC6C6C6), hexc(0x6F6F6F)


def jelly(size):
    """Creamy jelly with a few soft bubbles (a fluid's still and flow texture)."""
    rows = []
    for y in range(size):
        row = []
        for x in range(size):
            n = (x * 7 + y * 13 + (x * y) % 5) % 23
            row.append(JELLY_LIGHT if n == 0 else JELLY_DARK if n in (5, 11) else JELLY)
        rows.append(row)
    return rows


def pollen():
    rows = [[CLEAR] * 16 for _ in range(16)]
    grains = [(5, 6), (8, 5), (10, 7), (6, 9), (9, 9), (7, 11), (11, 10), (4, 11), (8, 8)]
    for gx, gy in grains:
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            rows[gy + dy][gx + dx] = POLLEN
        rows[gy][gx] = POLLEN_LIGHT
        rows[gy + 1][gx + 1] = POLLEN_DARK
    return rows


def bucket(fill):
    rows = [[CLEAR] * 16 for _ in range(16)]
    for y in range(4, 15):
        inset = (y - 4) // 4
        for x in range(2 + inset, 14 - inset):
            edge = x in (2 + inset, 13 - inset) or y == 14
            rows[y][x] = IRON_DARK if edge else IRON
    for x in range(3, 13):
        rows[4][x] = IRON_DARK
        rows[5][x] = fill
        rows[6][x] = fill if 4 <= x <= 11 else rows[6][x]
    rows[5][5] = JELLY_LIGHT
    return rows


png(os.path.join(ROOT, 'block', 'mechanical_hive_side.png'), hive_face())
png(os.path.join(ROOT, 'block', 'mechanical_hive_top.png'), entrance(hive_face()))
png(os.path.join(ROOT, 'block', 'mechanical_hive_bottom.png'), hive_face())
# joined hives (client/hive/HiveCTBehaviour): sides join any way, top and bottom as a square; the top's middle keeps the entrance
for n, joined in enumerate(RECTANGLE, 1):
    png(os.path.join(ROOT, 'block', 'mechanical_hive_side_connected', f'{n}.png'), hive_face(joined))
for n, joined in enumerate(RECTANGLE_WITHOUT_SINGLE, 1):
    top = hive_face(joined)
    png(os.path.join(ROOT, 'block', 'mechanical_hive_top_connected', f'{n}.png'),
        entrance(top) if joined == UP | DOWN | LEFT | RIGHT else top)
    png(os.path.join(ROOT, 'block', 'mechanical_hive_bottom_connected', f'{n}.png'), hive_face(joined))
png(os.path.join(ROOT, 'item', 'bottled_bee.png'), bottled_bee(hexc(0xF2C232)))
png(os.path.join(ROOT, 'item', 'bottled_bee_nether.png'), bottled_bee(hexc(0xE0442C)))
png(os.path.join(ROOT, 'item', 'bottled_bee_end.png'), bottled_bee(hexc(0xA866F0)))
png(os.path.join(ROOT, 'item', 'pollen.png'), pollen())
png(os.path.join(ROOT, 'item', 'royal_jelly_bucket.png'), bucket(JELLY))
png(os.path.join(ROOT, 'block', 'royal_jelly_still.png'), jelly(16))
png(os.path.join(ROOT, 'block', 'royal_jelly_flow.png'), jelly(32))
