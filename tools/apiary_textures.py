"""Writes the Apiary's placeholder textures (plain shapes, to be replaced by real art). Run: python3 -I tools/apiary_textures.py

A beehive gone mechanical: every block is one wooden box of boards, held by brass corner straps, under an andesite rim,
with a brass-framed sight glass in which the honey shows. Joined boxes run on into one hive: the straps, rim, sight
glasses, entrance slit and landing board only sit on the hive's outer edges (client/hive/HiveCTBehaviour picks the
tile). Behind the sight glass is the hive's inside (apiary_inside.png, drawn by client/hive/ApiaryRenderer), never the
world behind the hive. Shades lean red as they darken (warm) or blue (cool andesite).
"""
import os
import struct
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_sticky', 'textures', 'block')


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


# connected texture bits, as Create's rectangle CT types use them: which way the face joins its neighbours
UP, DOWN, LEFT, RIGHT = 1, 2, 4, 8
# tile n of a connected texture folder -> joined directions (RectangleCTType / RectangleWithoutSingleCTType)
RECTANGLE = [2, 10, 14, 6, 3, 11, 15, 7, 1, 9, 13, 5, 8, 12, 4]
RECTANGLE_WITHOUT_SINGLE = [10, 14, 6, 11, 15, 7, 9, 13, 5]

WOOD, WOOD_LIGHT, WOOD_DARK, WOOD_SEAM = hexc(0xC8914A), hexc(0xE2B467), hexc(0x9C5F2C), hexc(0x5C2F17)
BRASS, BRASS_LIGHT, BRASS_DARK = hexc(0xE0B24A), hexc(0xF8DC86), hexc(0x9A5A1E)
STONE, STONE_LIGHT, STONE_DARK = hexc(0xA3A59E), hexc(0xC6C8C2), hexc(0x666B78)
BOARD, BOARD_LIGHT = hexc(0x7A4A24), hexc(0xA06E3C)
HOLE = hexc(0x241008)
GLASS, GLASS_SHINE = hexc(0xD8ECF2, 70), hexc(0xF4FBFF, 160)


def boards(x, y):
    """Horizontal boards 4 px high, a dark seam under each; the grain repeats every 16 px so joined boxes run on."""
    if y % 4 == 3:
        return WOOD_DARK
    if y % 4 == 0 and (x * 3 + y) % 5 == 0:
        return WOOD_LIGHT
    if (x * 7 + y * 5) % 17 == 0:
        return WOOD_DARK
    return WOOD


def apiary_side(joined=0):
    """One box per block: boards, a seam between stacked boxes, brass straps on the hive's outer corners, the andesite
    rim along its top, the entrance slit and landing board along its bottom, and a sight glass up every column."""
    rows = [[boards(x, y) for x in range(16)] for y in range(16)]
    for x in range(16):
        rows[0][x] = WOOD_SEAM
    top = 0 if joined & UP else 3
    bottom = 15 if joined & DOWN else 9
    # the sight glass: glass in a brass frame, closed where the column ends
    for y in range(top, bottom + 1):
        rows[y][6], rows[y][9] = BRASS_LIGHT, BRASS_DARK
        rows[y][7] = GLASS_SHINE if y % 6 == 1 else GLASS
        rows[y][8] = GLASS
    if not joined & UP:
        for x in range(6, 10):
            rows[top][x] = BRASS_LIGHT
    if not joined & DOWN:
        for x in range(6, 10):
            rows[bottom][x] = BRASS_DARK
    if not joined & UP:
        for x in range(16):
            rows[0][x], rows[1][x], rows[2][x] = STONE_LIGHT, STONE, STONE_DARK
    if not joined & DOWN:
        lo = 0 if joined & LEFT else 3
        hi = 15 if joined & RIGHT else 12
        for x in range(16):
            rows[13][x], rows[14][x], rows[15][x] = BOARD_LIGHT, BOARD, BOARD
            if lo <= x <= hi:
                rows[11][x] = HOLE
                rows[12][x] = HOLE
                rows[10][x] = BRASS_DARK
    first = 0 if joined & UP else 3
    last = 15 if joined & DOWN else 12
    for y in range(first, last + 1):
        rivet = y % 8 == 5
        if not joined & LEFT:
            rows[y][0], rows[y][1] = BRASS_DARK, BRASS_LIGHT if rivet else BRASS
        if not joined & RIGHT:
            rows[y][14], rows[y][15] = BRASS_LIGHT if rivet else BRASS, BRASS_DARK
    return rows


def apiary_top(joined=0, entrance=False):
    """The roof: boards in an andesite rim along the hive's outer edges, brass bolts at its corners, and the upper
    entrance (where the bees fly from) in the middle."""
    rows = [[boards(x, y) for x in range(16)] for y in range(16)]
    for y in range(16):
        for x in range(16):
            edges = []
            if not joined & UP:
                edges.append(y)
            if not joined & DOWN:
                edges.append(15 - y)
            if not joined & LEFT:
                edges.append(x)
            if not joined & RIGHT:
                edges.append(15 - x)
            d = min(edges, default=16)
            if d == 0:
                rows[y][x] = STONE_DARK
            elif d == 1:
                rows[y][x] = STONE
            elif d == 2:
                rows[y][x] = STONE_LIGHT
    corners = [(cx, cy) for cx, side_x in ((3, LEFT), (11, RIGHT)) for cy, side_y in ((3, UP), (11, DOWN))
               if not joined & side_x and not joined & side_y]
    for cx, cy in corners:
        rows[cy][cx], rows[cy][cx + 1] = BRASS_LIGHT, BRASS
        rows[cy + 1][cx], rows[cy + 1][cx + 1] = BRASS, BRASS_DARK
    if entrance:
        for y in range(5, 11):
            for x in range(5, 11):
                ring = x in (5, 10) or y in (5, 10)
                rows[y][x] = (BRASS_DARK if y == 10 or x == 10 else BRASS_LIGHT if y == 5 or x == 5 else BRASS) \
                    if ring else HOLE
    return rows


def apiary_bottom(joined=0):
    """The bottom board: dark planks with a frame along the hive's outer edges."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = (not joined & UP and y == 0) or (not joined & DOWN and y == 15) \
                or (not joined & LEFT and x == 0) or (not joined & RIGHT and x == 15)
            row.append(WOOD_SEAM if edge else BOARD_LIGHT if (x * 7 + y) % 13 == 0 else BOARD)
        rows.append(row)
    return rows


WAX, WAX_LIGHT = hexc(0x804A1E), hexc(0xB07430)
CELL, CELL_DEEP = hexc(0x401C12), hexc(0x2A100E)
CAP, CAP_SHINE = hexc(0xBE761E), hexc(0xE2A842)
# comb cells capped with honey, by (column, row) of the 4x4 cell grid
CAPPED = {(1, 0), (2, 1), (0, 2), (3, 2), (1, 3)}


def apiary_inside():
    """The hive's inside, seen through the sight glasses: dark comb, rows of wax cells (4 px wide, every other row
    shifted by 2), some capped with honey."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            r = y // 4
            shifted = (x + (2 if r % 2 else 0)) % 16
            column, cx, cy = shifted // 4, shifted % 4, y % 4
            if cx == 0 or cy == 0:
                row.append(WAX_LIGHT if cy == 0 and cx != 0 else WAX)
            elif (column, r) in CAPPED:
                row.append(CAP_SHINE if (cx, cy) == (1, 1) else CAP)
            else:
                row.append(CELL_DEEP if cy == 3 else CELL)
        rows.append(row)
    return rows


if __name__ == '__main__':
    png(os.path.join(ROOT, 'apiary_side.png'), apiary_side())
    png(os.path.join(ROOT, 'apiary_top.png'), apiary_top(entrance=True))
    png(os.path.join(ROOT, 'apiary_bottom.png'), apiary_bottom())
    png(os.path.join(ROOT, 'apiary_inside.png'), apiary_inside())
    # sides join any way, top and bottom as a square; the roof's middle keeps the entrance
    for n, joined in enumerate(RECTANGLE, 1):
        png(os.path.join(ROOT, 'apiary_side_connected', f'{n}.png'), apiary_side(joined))
    for n, joined in enumerate(RECTANGLE_WITHOUT_SINGLE, 1):
        png(os.path.join(ROOT, 'apiary_top_connected', f'{n}.png'),
            apiary_top(joined, entrance=joined == UP | DOWN | LEFT | RIGHT))
        png(os.path.join(ROOT, 'apiary_bottom_connected', f'{n}.png'), apiary_bottom(joined))
    print('wrote the apiary textures')
