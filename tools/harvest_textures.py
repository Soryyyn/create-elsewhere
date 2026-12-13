"""Writes the placeholder textures of the honey harvest (step 4): the Comb Hive, its combs and the wax cappings. Plain
shapes to be replaced by real art. Files already there are never written over: they may have been repainted.
Run: python3 -I tools/harvest_textures.py

The Comb Hive is a plain wooden beehive (no brass: it isn't a machine) with four slots in its lid, where the combs'
top bars stick out: bare wood for an empty comb, golden wax for a capped one. Shades lean red as they darken, yellow
as they lighten.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from droneport_textures import hexc, png  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_sticky', 'textures')
CLEAR = (0, 0, 0, 0)
# the hive's pine boards
PINE, PINE_LIGHT, PINE_DARK, PINE_SEAM = hexc(0xC89A5A), hexc(0xE2BC7C), hexc(0xA0683A), hexc(0x6A3A1E)
POST, POST_DARK = hexc(0x8A5430), hexc(0x5C2E18)
HOLE = hexc(0x2A120A)
# a comb's wooden frame, dark -> light
FRAME = [hexc(0x5C2E16), hexc(0x8A5026), hexc(0xB47A3E), hexc(0xD8A862)]
# wax foundation (empty), wax caps (capped), open honey (uncapped)
FOUNDATION = [hexc(0xA87A3E), hexc(0xCCA45C), hexc(0xE8CE8C)]
CAPS = [hexc(0xB8842C), hexc(0xE0B650), hexc(0xF6DC8A)]
HONEY = [hexc(0x9A400A), hexc(0xD2780E), hexc(0xF2A818), hexc(0xFFDC64)]
# the comb slots in the lid, x from..to (pixels), running front to back
SLOTS = [(2, 4), (5, 7), (9, 11), (12, 14)]


def write_new(path, rows):
    full = os.path.join(TEXTURES, path + '.png')
    if os.path.exists(full):
        print('kept', path)
        return
    png(full, rows)
    print('wrote', path)


def boards(x, y):
    if y % 5 == 4:
        return PINE_DARK
    if (x * 5 + y * 3) % 13 == 0:
        return PINE_LIGHT
    if (x * 7 + y) % 19 == 0:
        return PINE_DARK
    return PINE


def side(entrance=False):
    """Boards between dark corner posts, a dark seam under the lid; the front has the entrance slit and a landing
    board near the bottom."""
    rows = [[boards(x, y) for x in range(16)] for y in range(16)]
    for y in range(16):
        rows[y][0], rows[y][15] = POST_DARK, POST_DARK
        rows[y][1], rows[y][14] = POST, POST
    for x in range(16):
        rows[0][x], rows[1][x] = PINE_LIGHT, PINE
        rows[2][x] = PINE_SEAM
        rows[15][x] = POST_DARK
    if entrance:
        for x in range(4, 12):
            rows[11][x] = HOLE
            rows[12][x] = HOLE
            rows[13][x] = PINE_LIGHT
            rows[14][x] = PINE_DARK
    return rows


def top():
    """The lid: boards with four dark slots front to back, where the combs hang."""
    rows = [[boards(y, x) for x in range(16)] for y in range(16)]
    for i in range(16):
        rows[0][i] = rows[15][i] = rows[i][0] = rows[i][15] = POST_DARK
    for x0, x1 in SLOTS:
        for y in range(1, 15):
            for x in range(x0, x1):
                rows[y][x] = HOLE
    return rows


def bottom():
    return [[POST_DARK if x in (0, 15) or y in (0, 15) else PINE_DARK if (x + y * 3) % 7 == 0 else POST
             for x in range(16)] for y in range(16)]


def bar(capped):
    """A comb's top bar, as it sticks out of the lid: rows 0..1 its long side (light edge on top), rows 2..3 its top.
    A capped comb's bar is glazed with golden wax."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    ramp = CAPS if capped else FRAME[1:]
    for x in range(16):
        rows[0][x] = ramp[2]
        rows[1][x] = ramp[0] if x % 5 == 2 else ramp[1]
        rows[2][x] = ramp[2] if (x * 3) % 7 == 1 else ramp[1]
        rows[3][x] = ramp[1]
    return rows


def comb(kind):
    """A comb in its frame, face on: the top bar with lugs sticking out both sides, side bars and a bottom bar, and
    cells inside (2 px each, every other row shifted): empty wax foundation, golden caps, or open honey."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for y in range(3, 14):
        for x in range(2, 14):
            r = (y - 4) // 2
            cell_x = (x + (1 if r % 2 else 0)) % 2
            cell_y = (y - 4) % 2
            if kind == 'empty':
                c = FOUNDATION[0] if cell_x == 0 and cell_y == 0 else FOUNDATION[1] if cell_y == 0 else FOUNDATION[2]
            elif kind == 'capped':
                c = CAPS[0] if cell_x == 0 and cell_y == 1 else CAPS[2] if (x + y) % 7 == 0 else CAPS[1]
            else:
                c = HONEY[0] if cell_x == 0 and cell_y == 0 else HONEY[3] if (x * 2 + y) % 9 == 0 else \
                    HONEY[1] if cell_y == 1 else HONEY[2]
                if y in (3, 4) and x % 3 == 0:
                    c = CAPS[2]  # a rim of wax left where the knife went
            rows[y][x] = c
    for x in range(0, 16):
        rows[2][x] = FRAME[3]
        rows[3][x] = FRAME[1] if x in (0, 15) else rows[3][x]
    rows[3][0], rows[3][15] = FRAME[1], FRAME[1]
    for x in range(1, 15):
        rows[14][x] = FRAME[0]
    for y in range(3, 15):
        rows[y][1], rows[y][14] = FRAME[2], FRAME[0]
    rows[2][0], rows[2][15] = FRAME[2], FRAME[1]
    return rows


def cappings():
    """A small heap of wax flakes with a few drops of honey on them."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    flakes = [(4, 9, 4, 3), (8, 8, 5, 3), (5, 11, 6, 2), (10, 11, 3, 2), (6, 6, 4, 2), (3, 12, 3, 2), (9, 13, 4, 1)]
    for fx, fy, w, h in flakes:
        for y in range(fy, fy + h):
            for x in range(fx, fx + w):
                edge = y == fy or x == fx
                rows[y][x] = CAPS[2] if edge else CAPS[1] if (x + y) % 3 else CAPS[0]
    for x, y in ((6, 10), (10, 9), (7, 12)):
        rows[y][x] = HONEY[2]
    for x in range(3, 14):
        if rows[14][x] == CLEAR and rows[13][x] != CLEAR:
            rows[14][x] = CAPS[0]
    return rows


if __name__ == '__main__':
    write_new('block/comb_hive_side', side())
    write_new('block/comb_hive_front', side(entrance=True))
    write_new('block/comb_hive_top', top())
    write_new('block/comb_hive_bottom', bottom())
    write_new('block/comb_hive_bar', bar(False))
    write_new('block/comb_hive_bar_capped', bar(True))
    for kind in ('empty', 'capped', 'uncapped'):
        write_new('item/%s_comb' % kind, comb(kind))
    write_new('item/wax_cappings', cappings())
