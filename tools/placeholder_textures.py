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
    # rows of little hexagon-ish cells
    cx = (x + (2 if (y // 3) % 2 else 0)) % 4
    cy = y % 3
    if cy == 0 or cx == 0:
        return HONEY_DARK
    return HONEY_LIGHT if (cx == 1 and cy == 1) else HONEY


def hive_side():
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                row.append(CASING_DARK)
            elif x in (1, 14) or y in (1, 14):
                row.append(CASING)
            else:
                row.append(comb(x, y))
        rows.append(row)
    return rows


def hive_top(hole):
    rows = hive_side()
    if hole:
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


png(os.path.join(ROOT, 'block', 'mechanical_hive_side.png'), hive_side())
png(os.path.join(ROOT, 'block', 'mechanical_hive_top.png'), hive_top(True))
png(os.path.join(ROOT, 'block', 'mechanical_hive_bottom.png'), hive_top(False))
png(os.path.join(ROOT, 'item', 'bottled_bee.png'), bottled_bee(hexc(0xF2C232)))
png(os.path.join(ROOT, 'item', 'bottled_bee_nether.png'), bottled_bee(hexc(0xE0442C)))
png(os.path.join(ROOT, 'item', 'bottled_bee_end.png'), bottled_bee(hexc(0xA866F0)))
