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


WOOD, WOOD_DARK, WOOD_LIGHT, WOOD_SEAM = hexc(0xC89B5A), hexc(0xA97C42), hexc(0xDDB679), hexc(0x5E3F1E)
BRASS, BRASS_DARK, BRASS_LIGHT = hexc(0xE0B24A), hexc(0x9A6A1E), hexc(0xF8DC86)
METAL, METAL_DARK, METAL_LIGHT = hexc(0xB8BCC0), hexc(0x7D8287), hexc(0xDDE1E4)
BOARD, BOARD_LIGHT = hexc(0x7A5228), hexc(0xA87A45)
HOLE = hexc(0x2A1A0A)
GLASS_PANE, GLASS_SHINE = hexc(0xD8ECF2, 60), hexc(0xF4FBFF, 150)


def wood(x, y):
    """Horizontal planks; the grain repeats every 16 pixels so joined boxes run on without a seam."""
    if (x * 5 + y * 3) % 16 == 0 and y % 5 != 0:
        return WOOD_DARK
    if y in (4, 9) and (x + y) % 6 < 3:
        return WOOD_DARK
    if y in (2, 7, 12) and (x * 3 + y) % 7 == 0:
        return WOOD_LIGHT
    return WOOD


def apiary_side(joined=0):
    """One wooden hive box per block, stacked: a seam between boxes, a glass window on each (the honey shows through),
    brass strips on the outer corners, the lid's rim on the top box, and the entrance slit with its landing board under
    the bottom box."""
    rows = [[wood(x, y) for x in range(16)] for y in range(16)]
    for x in range(16):
        rows[0][x] = WOOD_SEAM
        rows[15][x] = WOOD_DARK
    for y in range(4, 10):
        for x in range(3, 13):
            if y in (4, 9) or x in (3, 12):
                rows[y][x] = WOOD_SEAM
            else:
                rows[y][x] = GLASS_SHINE if (x + y) % 7 == 0 else GLASS_PANE
    if not joined & UP:
        for x in range(16):
            rows[0][x], rows[1][x], rows[2][x] = METAL_LIGHT, METAL, METAL_DARK
    if not joined & DOWN:
        lo = 0 if joined & LEFT else 3
        hi = 15 if joined & RIGHT else 12
        for x in range(16):
            rows[13][x], rows[14][x], rows[15][x] = BOARD_LIGHT, BOARD, BOARD
            if lo <= x <= hi:
                rows[11][x] = HOLE
                rows[12][x] = HOLE
    top = 0 if joined & UP else 3
    for y in range(top, 16 if joined & DOWN else 13):
        if not joined & LEFT:
            rows[y][0], rows[y][1] = BRASS_DARK, BRASS_LIGHT if y % 5 == 2 else BRASS
        if not joined & RIGHT:
            rows[y][15], rows[y][14] = BRASS_DARK, BRASS_LIGHT if y % 5 == 2 else BRASS
    return rows


def apiary_top(joined=0, entrance=False):
    """The lid: glass in a metal rim along the outer edges, so you see the honey inside; the upper entrance (where the
    bees fly from) in the middle."""
    rows = []
    for y in range(16):
        row = []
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
                row.append(METAL_DARK)
            elif d == 1:
                row.append(METAL_LIGHT)
            else:
                row.append(GLASS_SHINE if (x + y) % 11 == 0 else GLASS_PANE)
        rows.append(row)
    if entrance:
        for y in range(5, 11):
            for x in range(5, 11):
                rows[y][x] = HOLE if 6 <= x <= 9 and 6 <= y <= 9 else BRASS_DARK if y == 10 or x == 10 else BRASS
    return rows


def apiary_bottom(joined=0):
    """The bottom board: dark planks with a frame along the outer edges."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = (not joined & UP and y == 0) or (not joined & DOWN and y == 15) \
                or (not joined & LEFT and x == 0) or (not joined & RIGHT and x == 15)
            row.append(WOOD_SEAM if edge else BOARD_LIGHT if (x * 7 + y) % 13 == 0 else BOARD)
        rows.append(row)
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


POLLEN, POLLEN_DARK, POLLEN_LIGHT = hexc(0xF2B627), hexc(0xC98712), hexc(0xFFE36A)
IRON, IRON_DARK = hexc(0xC6C6C6), hexc(0x6F6F6F)


JELLY_HONEY, JELLY_HONEY_DARK, JELLY_HONEY_LIGHT = hexc(0xEDB447), hexc(0xCF8E26), hexc(0xF9D97A)
JELLY_PINK, JELLY_PURPLE, JELLY_SHINE = hexc(0xE88BB9), hexc(0xB47AD8), hexc(0xFBE3EE)


def jelly(size, frame=0, frames=1, flow=False):
    """Royal Jelly: smooth honey with one thin pink-to-purple swirl through each tile and a pale sparkle here and
    there. Every sine runs a whole number of times across the tile and the animation, so it tiles and loops."""
    import math
    tau = 2 * math.pi
    t = frame / frames
    rows = []
    for y in range(size):
        row = []
        for x in range(size):
            u, v = (x + 0.5) / size, (y + 0.5) / size
            if flow:
                v = (v - t) % 1  # runs down the face
            drift = 0 if flow else t
            shade = math.sin(tau * (u + v + drift)) + 0.7 * math.sin(tau * (u - v))
            swirl = math.sin(tau * (u + 0.22 * math.sin(tau * (v + drift)) + 0.5 * v))
            sparkle = (x * 7 + y * 13 + frame * 5) % 97 == 0
            if sparkle:
                c = JELLY_SHINE
            elif swirl > 0.965:
                c = JELLY_PURPLE if math.sin(tau * (v + u)) > 0.3 else JELLY_PINK
            elif swirl > 0.9:
                c = JELLY_HONEY_LIGHT
            elif shade > 1.25:
                c = JELLY_HONEY_LIGHT
            elif shade < -1.25:
                c = JELLY_HONEY_DARK
            else:
                c = JELLY_HONEY
            row.append(c)
        rows.append(row)
    return rows


def frames_strip(make, size, count):
    rows = []
    for f in range(count):
        rows.extend(make(size, f, count))
    return rows


def mcmeta(path, frametime):
    with open(path + '.mcmeta', 'w') as f:
        f.write('{\n  "animation": {\n    "frametime": %d\n  }\n}\n' % frametime)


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
    rows[5][5] = JELLY_HONEY_LIGHT
    rows[5][8] = JELLY_PINK
    rows[6][10] = JELLY_PURPLE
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
png(os.path.join(ROOT, 'block', 'apiary_side.png'), apiary_side())
png(os.path.join(ROOT, 'block', 'apiary_top.png'), apiary_top(entrance=True))
png(os.path.join(ROOT, 'block', 'apiary_bottom.png'), apiary_bottom())
# joined apiaries (client/hive/HiveCTBehaviour): sides join any way, top and bottom as a square; the lid's middle keeps
# the entrance
for n, joined in enumerate(RECTANGLE, 1):
    png(os.path.join(ROOT, 'block', 'apiary_side_connected', f'{n}.png'), apiary_side(joined))
for n, joined in enumerate(RECTANGLE_WITHOUT_SINGLE, 1):
    png(os.path.join(ROOT, 'block', 'apiary_top_connected', f'{n}.png'),
        apiary_top(joined, entrance=joined == UP | DOWN | LEFT | RIGHT))
    png(os.path.join(ROOT, 'block', 'apiary_bottom_connected', f'{n}.png'), apiary_bottom(joined))
png(os.path.join(ROOT, 'item', 'bottled_bee.png'), bottled_bee(hexc(0xF2C232)))
png(os.path.join(ROOT, 'item', 'bottled_bee_nether.png'), bottled_bee(hexc(0xE0442C)))
png(os.path.join(ROOT, 'item', 'bottled_bee_end.png'), bottled_bee(hexc(0xA866F0)))
png(os.path.join(ROOT, 'item', 'pollen.png'), pollen())
def jelly_block(face):
    """A Royal Jelly Block like a honey block: a see-through jelly shell ('bottom', used for every outer face) around
    a jelly core ('top' and 'side', inset by a pixel) with a rim."""
    rows = jelly(16)
    out = []
    for y in range(16):
        row = []
        for x in range(16):
            r, g, b, _ = rows[y][x]
            edge = x in (0, 15) or y in (0, 15)
            if face == 'bottom':
                row.append((r, g, b, 230 if edge else 150))
            elif edge or x in (1, 14) or y in (1, 14):
                row.append(JELLY_HONEY_DARK if face == 'side' and y in (0, 1) else JELLY_HONEY_LIGHT if edge else (r, g, b, 255))
            else:
                row.append((r, g, b, 255))
        out.append(row)
    return out


png(os.path.join(ROOT, 'item', 'royal_jelly_bucket.png'), bucket(JELLY_HONEY))
for face in ('top', 'side', 'bottom'):
    png(os.path.join(ROOT, 'block', f'royal_jelly_block_{face}.png'), jelly_block(face))
# animated like Create's honey: the still texture swirls slowly, the flow texture runs down
STILL = os.path.join(ROOT, 'block', 'royal_jelly_still.png')
FLOW = os.path.join(ROOT, 'block', 'royal_jelly_flow.png')
png(STILL, frames_strip(lambda size, f, n: jelly(size, f, n), 16, 32))
mcmeta(STILL, 3)
png(FLOW, frames_strip(lambda size, f, n: jelly(size, f, n, flow=True), 32, 16))
mcmeta(FLOW, 2)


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
