"""Writes the Apiary's placeholder textures (plain shapes, to be replaced by real art). Run: python3 -I tools/apiary_textures.py

A beehive gone mechanical: one wooden box of boards, held by brass corner straps, under an andesite rim. Front and
back are open frames (apiary_front.png) with a clear glass pane set 1 px in (apiary_glass.png), so the honey filling
it and the hive frames standing in it show; the bees leave through the entrance on top. Each hive frame has its own face (hive_frame_<frame>.png): comb in a frame whose
bars show which frame it is. Shades lean red as they darken (warm) or blue (cool andesite and glass). Files that
already exist are never written over: they may have been repainted. (The joined-edge code is from the old multiblock
hive; only the lone block's tiles are written.)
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


def apiary_side(joined=0, sight=False):
    """One box per block: boards, a seam between stacked boxes, brass straps on the hive's outer corners, the andesite
    rim along its top, the entrance slit and landing board along its bottom (and with sight, a sight glass up every
    column, from the old multiblock hive)."""
    rows = [[boards(x, y) for x in range(16)] for y in range(16)]
    for x in range(16):
        rows[0][x] = WOOD_SEAM
    top = 0 if joined & UP else 3
    bottom = 15 if joined & DOWN else 9
    # the sight glass: glass in a brass frame, closed where the column ends
    for y in range(top, bottom + 1 if sight else top):
        rows[y][6], rows[y][9] = BRASS_LIGHT, BRASS_DARK
        rows[y][7] = GLASS_SHINE if y % 6 == 1 else GLASS
        rows[y][8] = GLASS
    if sight and not joined & UP:
        for x in range(6, 10):
            rows[top][x] = BRASS_LIGHT
    if sight and not joined & DOWN:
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


CLEAR = (0, 0, 0, 0)
SHINE, SHINE_FAINT = hexc(0xF4FBFF, 110), hexc(0xE8F4FA, 60)
# the window in the front and back, in pixels: inside the brass straps, between the rim and the bottom board
WINDOW_X, WINDOW_Y = range(2, 14), range(3, 13)


def apiary_front():
    """Front and back: the side's andesite rim, bottom board and brass straps round an open window (see-through
    pixels, alpha 0), where the glass pane sits 1 px further in."""
    rows = apiary_side()
    for y in WINDOW_Y:
        for x in WINDOW_X:
            rows[y][x] = CLEAR
    for y in WINDOW_Y:
        rows[y][0], rows[y][1] = BRASS_DARK, BRASS_LIGHT if y % 8 == 5 else BRASS
        rows[y][14], rows[y][15] = BRASS_LIGHT if y % 8 == 5 else BRASS, BRASS_DARK
    return rows


def apiary_glass():
    """The pane in the window: clear, only two shine streaks across its top left (the model shows x 2..14,
    y 3..13 of it)."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for x, y in ((6, 4), (5, 5), (4, 6), (3, 7)):
        rows[y][x] = SHINE
    for x, y in ((8, 4), (7, 5), (6, 6)):
        rows[y][x] = SHINE_FAINT
    return rows


# a hive frame's bars and the comb it holds, dark -> light: warm shades lean red, cool ones blue
FRAMES = {
    'blaze': ([hexc(0x8A2E04), hexc(0xE07A10), hexc(0xFFC02C), hexc(0xFFF07A)],
              [hexc(0x6E1408), hexc(0xC03A10), hexc(0xF27A1C), hexc(0xFFC048)]),
    'chorus': ([hexc(0x3E2266), hexc(0x74468E), hexc(0xA674B4), hexc(0xD0A8D8)],
               [hexc(0x4A3A86), hexc(0x8070BE), hexc(0xBCAAE6), hexc(0xEEE2FA)]),
    'compass': ([hexc(0x1C3E3A), hexc(0x2C6A3C), hexc(0x4E9A3A), hexc(0x8CC850)],
                [hexc(0x24483A), hexc(0x3E7634), hexc(0x6AA640), hexc(0xA8D670)]),
}


def hive_frame(kind):
    """A hive frame side on, as it stands in the Apiary: a top bar, side bars and a bottom bar in the frame's colour
    (blaze rods, purpur, green), comb cells inside (embers, pale chorus, moss), the Compass Frame with a compass in
    the middle. The bars' pixels also colour the frame's edges, seen end on through the glass."""
    bars, comb = FRAMES[kind]
    rows = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            r = (y - 2) // 3
            wall = (y - 2) % 3 == 0 or (x + (2 if r % 2 else 0)) % 4 == 0
            shade = 3 if y < 6 else 2 if y < 11 else 1
            rows[y][x] = comb[shade - 1] if wall else comb[shade]
    for x in range(16):
        rows[0][x], rows[1][x] = bars[3], bars[1]
        rows[15][x] = bars[0]
    for y in range(2, 15):
        rows[y][0], rows[y][1] = bars[2], bars[1]
        rows[y][14], rows[y][15] = bars[2], bars[0]
    # columns 0..1 are also the frame's ends, seen edge on through the glass: a light and a dark stripe, so the
    # frame stands out in honey
    for y in range(2, 15):
        rows[y][0] = bars[0] if y in (2, 14) else bars[2]
        rows[y][1] = bars[0]
    if kind == 'compass':
        for y in range(4, 12):
            for x in range(4, 12):
                d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                if 2.6 <= d < 3.7:
                    rows[y][x] = hexc(0xD8DCE4) if y < 7 else hexc(0x9C9CAA)
                elif d < 2.6:
                    rows[y][x] = hexc(0xF4ECD8)
        for x, y in ((9, 6), (8, 7)):
            rows[y][x] = hexc(0xF26450)
        for x, y in ((7, 8), (6, 9)):
            rows[y][x] = hexc(0x6B6878)
    return rows


def write_new(name, rows):
    """Writes a texture only if it isn't there yet: an existing one may have been repainted."""
    path = os.path.join(ROOT, name + '.png')
    if os.path.exists(path):
        print('kept', name)
        return
    png(path, rows)
    print('wrote', name)


if __name__ == '__main__':
    write_new('apiary_side', apiary_side())
    write_new('apiary_top', apiary_top(entrance=True))
    write_new('apiary_bottom', apiary_bottom())
    write_new('apiary_front', apiary_front())
    write_new('apiary_glass', apiary_glass())
    for kind in FRAMES:
        write_new('hive_frame_' + kind, hive_frame(kind))
