"""Writes the placeholder textures of the Magma Burner (step 5): its cage and floor, and the Brulee Base and Magma
Brulee items. Plain shapes to be replaced by real art. Files already there are never written over: they may have been
repainted.
Run: python3 -I tools/magma_textures.py

The cage is dark iron (cool shades leaning blue), standing on a floor of blackstone with glowing cracks (warm shades
leaning red as they darken, yellow as they brighten). The brulees sit in a pale ceramic ramekin: the base is magma
cream custard, the brulee has its top burnt dark with glowing seams, as the torched sugar of a creme brulee.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from apiary_textures import hexc, png  # noqa: E402
from harvest_textures import CLEAR, write_new  # noqa: E402

IRON = [hexc(0x1C1C28), hexc(0x30303E), hexc(0x4A4A5C), hexc(0x6E6E82), hexc(0x9494A6)]
STONE = [hexc(0x1A1218), hexc(0x261C22), hexc(0x34282C), hexc(0x443636)]
GLOW = [hexc(0x6A160C), hexc(0xB8340E), hexc(0xF07A1C), hexc(0xFFC24A)]
CERAMIC = [hexc(0x9C9AA8), hexc(0xC8C6D0), hexc(0xE8E6EC), hexc(0xFAF8FA)]
CUSTARD = [hexc(0xB8481A), hexc(0xE07A2A), hexc(0xF4A848), hexc(0xFFD27A)]
BURNT = [hexc(0x2A0C08), hexc(0x4A1A0E), hexc(0x6E2A12)]


def cage():
    """Bars: a light edge, a dark one, the iron between; rivets where the rim crosses them."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            band = x % 4
            c = IRON[3] if band == 0 else IRON[1] if band == 3 else IRON[2]
            if y in (0, 15):
                c = IRON[4] if y == 0 else IRON[0]
            if y % 8 == 2 and band == 1:
                c = IRON[4]
            row.append(c)
        rows.append(row)
    return rows


def floor():
    """Blackstone with a few cracks glowing through, brightest where they meet."""
    rows = [[STONE[(x * 7 + y * 13 + (x * y) % 5) % 4] for x in range(16)] for y in range(16)]
    cracks = [(x, 7 + (x % 5 == 0) - (x % 7 == 3)) for x in range(2, 14)] + [(8, y) for y in range(3, 13)]
    for x, y in cracks:
        rows[y][x] = GLOW[1]
    for x, y in [(8, 7), (8, 8), (7, 7), (9, 8)]:
        rows[y][x] = GLOW[2]
    rows[7][8] = GLOW[3]
    for i in range(16):
        rows[0][i], rows[15][i], rows[i][0], rows[i][15] = STONE[3], STONE[0], STONE[2], STONE[0]
    return rows


def ramekin(top):
    """A round ramekin seen from the front and a little above: its rim, the filling, its fluted side."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for y in range(5, 15):
        inset = 2 if y < 12 else 3 if y < 14 else 4
        for x in range(inset, 16 - inset):
            fluted = (x % 2 == 0)
            rows[y][x] = CERAMIC[2] if fluted else CERAMIC[1]
            if x == inset or x == 15 - inset:
                rows[y][x] = CERAMIC[0]
        rows[14][x] = CERAMIC[0]
    for y in range(3, 8):
        half = [5, 6, 7, 7, 6][y - 3]
        for x in range(8 - half, 8 + half):
            edge = x in (8 - half, 7 + half) or y in (3, 7)
            rows[y][x] = CERAMIC[3] if edge else top(x, y)
    return rows


def custard(x, y):
    return CUSTARD[2] if (x + y) % 5 else CUSTARD[3]


def burnt(x, y):
    if (x * 3 + y * 5) % 7 == 0:
        return GLOW[2]
    if (x + y * 2) % 6 == 0:
        return GLOW[1]
    return BURNT[(x + y) % 3]


def cube():
    """The magma cube in the burner's item: dark red shell, glowing seams between its slices."""
    rows = []
    for y in range(16):
        seam = y % 4 == 3
        rows.append([GLOW[2] if seam and 2 < x < 13 else GLOW[0] if seam
                     else (STONE[3] if (x + y) % 5 else GLOW[0]) if x in (0, 15) or y == 0
                     else GLOW[0] if (x * 3 + y) % 7 else GLOW[1] for x in range(16)])
    return rows


def main():
    write_new('block/magma_burner_cube', cube())
    write_new('block/magma_burner_cage', cage())
    write_new('block/magma_burner_floor', floor())
    write_new('item/brulee_base', ramekin(custard))
    write_new('item/magma_brulee', ramekin(burnt))


if __name__ == '__main__':
    main()
