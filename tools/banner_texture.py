"""Placeholder art for the banner at the top of the mod's creative tab: honey on the left, slime on the right, meeting
in the middle (honey drips over the slime, a slime cube is stuck in the honey). The title is drawn over it by
CreativeBanner, so the art has no text. Warm shades lean red as they darken, cool ones blue.

Writes textures/gui/sprites/creative_banner.png (162x18, the width of the 9 item slots and the height of a row). It
skips a banner that is already there (it may have been repainted); --force writes it anyway.
Run: python3 -I tools/banner_texture.py [--force]"""
import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from hive_textures import hexc, png  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                   'create_sticky', 'textures', 'gui', 'sprites', 'creative_banner.png')
W, H = 162, 18

# dark -> light
HONEY = [hexc(0x5A1E06), hexc(0x9A4210), hexc(0xD9791A), hexc(0xF2A52A), hexc(0xFFC84A), hexc(0xFFE79A)]
SLIME = [hexc(0x163A34), hexc(0x2B6A4A), hexc(0x4E9A48), hexc(0x76BE4E), hexc(0xA2DA6A), hexc(0xD4F4A8)]

# where the honey ends on each row: a slow wave round the middle
EDGE = [80 + round(2.5 * math.sin(y * 0.7 + 1)) for y in range(H)]
# honey running down over the slime from the top: (x, width, length)
DRIPS = [(84, 3, 8), (92, 2, 5), (99, 2, 3)]
# small slime cubes: (x, y, size); the first is stuck in the honey
CUBES = [(70, 9, 7), (108, 8, 6), (124, 3, 5), (139, 9, 7), (153, 4, 5)]
# bubbles in the honey: (x, y)
BUBBLES = [(12, 9), (27, 12), (41, 7), (55, 11), (63, 5), (20, 5)]
# the shine along the honey's top
SHINE = [(3, 18), (23, 36), (42, 52), (58, 66)]


def honey(x, y):
    """Glossy honey: light at the top, deep red-brown at the bottom."""
    level = 4 if y < 5 else 3 if y < 9 else 2 if y < 13 else 1
    if y == 2 and any(a <= x <= b for a, b in SHINE):
        return HONEY[5]
    return HONEY[level]


def slime(x, y):
    """Jelly: green, bluer as it darkens, a faint sheen running through it."""
    level = 3 if y < 6 else 2 if y < 12 else 1
    if (x + 2 * y) % 13 == 0 and 2 < y < 15:
        return SLIME[level + 1]
    return SLIME[level]


def mix(a, b, t):
    return tuple(round(a[i] * (1 - t) + b[i] * t) for i in range(3)) + (255,)


def cube(img, x0, y0, size):
    """A slime cube as the slime block looks: a light shell round a darker core, lit from the top left."""
    for y in range(y0, min(H - 1, y0 + size)):
        for x in range(x0, min(W - 1, x0 + size)):
            dx, dy = x - x0, y - y0
            edge = dx in (0, size - 1) or dy in (0, size - 1)
            core = 2 <= dx <= size - 3 and 2 <= dy <= size - 3
            if edge and (dx == size - 1 or dy == size - 1):
                img[y][x] = SLIME[1]
            elif edge:
                img[y][x] = SLIME[4]
            elif core:
                img[y][x] = SLIME[2]
            else:
                img[y][x] = SLIME[3]
    img[y0 + 1][x0 + 1] = SLIME[5]


def banner():
    img = [[None] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            img[y][x] = honey(x, y) if x < EDGE[y] else slime(x, y)
    # the honey's edge: a lighter lip where it meets the slime
    for y in range(1, H - 1):
        img[y][EDGE[y] - 1] = HONEY[4] if y < 9 else HONEY[3]
    for bx, by in BUBBLES:
        img[by][bx] = HONEY[5]
        img[by + 1][bx] = HONEY[4]
        img[by][bx + 1] = HONEY[4]
    for x0, y0, size in CUBES:
        cube(img, x0, y0, size)
    # honey over the cube stuck in it: its left half shows through the honey, tinted amber
    x0, y0, size = CUBES[0]
    for y in range(y0, y0 + size):
        for x in range(x0, x0 + size):
            if x < EDGE[y] - 1:
                img[y][x] = mix(img[y][x], honey(x, y), 0.6)
    for x0, width, length in DRIPS:
        for y in range(1, 1 + length):
            for x in range(x0, x0 + width):
                img[y][x] = HONEY[4] if x == x0 else HONEY[3]
        # a drop at the end, wider and darker underneath
        for x in range(x0 - 1, x0 + width + 1):
            img[1 + length][x] = HONEY[3]
        for x in range(x0, x0 + width):
            img[2 + length][x] = HONEY[2]
        img[1 + length][x0] = HONEY[5]
    # the edges: a dark rim round it all, a shade over the bottom one
    for x in range(W):
        side = HONEY if x < EDGE[0] else SLIME
        img[0][x] = side[0]
        img[H - 1][x] = (HONEY if x < EDGE[H - 1] else SLIME)[0]
        img[H - 2][x] = (HONEY if x < EDGE[H - 2] else SLIME)[1]
    for y in range(H):
        img[y][0] = HONEY[0]
        img[y][W - 1] = SLIME[0]
    return img


def main():
    if os.path.exists(OUT) and '--force' not in sys.argv:
        print('kept', OUT)
        return
    png(OUT, banner())
    print('wrote', OUT)


if __name__ == '__main__':
    main()
