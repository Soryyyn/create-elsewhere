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


HONEY, HONEY_DARK, HONEY_LIGHT = hexc(0xE8A82E), hexc(0xB07418), hexc(0xF6CF5A)
CLEAR = (0, 0, 0, 0)


# connected texture bits, as Create's rectangle CT types use them: which way the face joins its neighbours
UP, DOWN, LEFT, RIGHT = 1, 2, 4, 8
# tile n of a connected texture folder -> joined directions (RectangleCTType / RectangleWithoutSingleCTType)
RECTANGLE = [2, 10, 14, 6, 3, 11, 15, 7, 1, 9, 13, 5, 8, 12, 4]
RECTANGLE_WITHOUT_SINGLE = [10, 14, 6, 11, 15, 7, 9, 13, 5]


# The Apiary is not here: tools/apiary_textures.py writes it.

BRASS, BRASS_DARK, BRASS_LIGHT = hexc(0xE0B24A), hexc(0x9A6A1E), hexc(0xF8DC86)
METAL, METAL_DARK, METAL_LIGHT = hexc(0xB8BCC0), hexc(0x7D8287), hexc(0xDDE1E4)
WOOD_SEAM = hexc(0x5E3F1E)


# The textures below use these shades.
WOOD, WOOD_DARK, WOOD_LIGHT = hexc(0xB98A55), hexc(0x7E5634), hexc(0xD8AE74)
BRASS = hexc(0xE6B34A)


POLLEN, POLLEN_DARK, POLLEN_LIGHT = hexc(0xF2B627), hexc(0xC98712), hexc(0xFFE36A)
IRON, IRON_DARK = hexc(0xC6C6C6), hexc(0x6F6F6F)


def pollen():
    rows = [[CLEAR] * 16 for _ in range(16)]
    grains = [(5, 6), (8, 5), (10, 7), (6, 9), (9, 9), (7, 11), (11, 10), (4, 11), (8, 8)]
    for gx, gy in grains:
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            rows[gy + dy][gx + dx] = POLLEN
        rows[gy][gx] = POLLEN_LIGHT
        rows[gy + 1][gx + 1] = POLLEN_DARK
    return rows


def grease_tube(fill):
    """A squeezed metal tube lying diagonally, cap at the top right; honey shows through a band when it's full."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for i in range(3, 12):
        for w in range(-2, 3):
            x, y = i + w, 15 - i + w
            if 0 <= x < 16 and 0 <= y < 16:
                rows[y][x] = METAL_DARK if abs(w) == 2 else METAL_LIGHT if w == -1 else METAL
    for i in range(5, 9):
        for w in range(-1, 2):
            if fill:
                rows[15 - i + w][i + w] = HONEY_LIGHT if w == -1 else HONEY
    for i in range(12, 15):
        for w in range(-1, 2):
            rows[15 - i + w][i + w] = BRASS_DARK if w == 1 else BRASS
    rows[14][1] = rows[13][2] = METAL_DARK
    return rows


png(os.path.join(ROOT, 'item', 'honey_grease.png'), grease_tube(True))
png(os.path.join(ROOT, 'item', 'grease_tube.png'), grease_tube(False))
png(os.path.join(ROOT, 'item', 'pollen.png'), pollen())
# Royal Jelly is not here: it is honey recoloured as the game loads (tools/jelly_palette.py).


def duster_side():
    """The Pollen Duster's casing: a brass frame around a honey-yellow panel with vent slits."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                row.append(BRASS_DARK)
            elif edge == 1:
                row.append(BRASS_LIGHT if x < 8 and y < 8 else BRASS)
            elif y in (5, 8, 11) and 4 <= x <= 11:
                row.append(WOOD_SEAM)
            elif y in (6, 9, 12) and 4 <= x <= 11:
                row.append(WOOD_LIGHT)
            else:
                row.append(hexc(0xE9B847) if (x * 5 + y * 3) % 13 else hexc(0xF4CC5C))
        rows.append(row)
    return rows


def duster_grill():
    """The front grate the pollen blows out of: brass bars, see-through between them, pollen stuck on a few."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            bar = x % 4 == 1 or y % 4 == 1 or x in (2, 13) and 2 <= y <= 13 or y in (2, 13) and 2 <= x <= 13
            if not 2 <= x <= 13 or not 2 <= y <= 13:
                row.append(hexc(0, 0))
            elif bar:
                row.append(hexc(0xFFE98A) if (x * 7 + y * 11) % 17 == 0 else BRASS if (x + y) % 2 else BRASS_DARK)
            else:
                row.append(hexc(0, 0))
        rows.append(row)
    return rows


def pollen_puff(kind):
    """An 8x8 puff, near white (the particle tints it): a speck, a ball, a fuzzy ball, a few specks."""
    rows = [[hexc(0, 0)] * 8 for _ in range(8)]
    def put(x, y, alpha):
        rows[y][x] = hexc(0xFFFFFF if alpha > 200 else 0xF2F2F2, alpha)
    if kind == 0:
        for x, y in ((3, 3), (4, 3), (3, 4), (4, 4)):
            put(x, y, 255)
    elif kind == 1:
        for y in range(2, 6):
            for x in range(2, 6):
                put(x, y, 255 if 3 <= x <= 4 or 3 <= y <= 4 else 150)
    elif kind == 2:
        for y in range(1, 7):
            for x in range(1, 7):
                d = abs(x - 3.5) + abs(y - 3.5)
                if d < 4:
                    put(x, y, 255 if d < 2 else 170 if d < 3 else 80)
    else:
        for x, y in ((2, 2), (5, 3), (3, 5), (2, 3), (5, 4)):
            put(x, y, 230)
    return rows


png(os.path.join(ROOT, 'block', 'pollen_duster_side.png'), duster_side())
png(os.path.join(ROOT, 'block', 'pollen_duster_grill.png'), duster_grill())
os.makedirs(os.path.join(ROOT, 'particle'), exist_ok=True)
for kind in range(4):
    png(os.path.join(ROOT, 'particle', f'pollen_{kind}.png'), pollen_puff(kind))
