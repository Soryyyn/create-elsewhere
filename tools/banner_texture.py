"""Placeholder art for the banner at the top of the mod's creative tab, in the manner of Create Aeronautics' banners: a
calm left side for the title, the scene on the right. Honey on the left meets slime on the right: honey drips over the
slime and falls, slime cubes bounce, one cube is stuck in the honey and only squashes. CreativeBanner draws the title
over the left side, so the art has no text. Warm shades lean red as they darken, cool ones blue.

Writes textures/gui/creative_banner.png: FRAMES frames of 162x18 (the width of the 9 item slots, a row high) stacked
top to bottom. The first frame shows while the banner sits still; hovering it plays them all (CreativeBanner reads how
many from the height). And textures/gui/creative_banner_border.png, 162x18, drawn over the art: a pixel wide bevel
sunk in like a slot's (dark grey top and left, white bottom and right), as Aeronautics' banners have, so the art can
be repainted to its edges. It skips a file that is already there (it may have been repainted); --force writes it
anyway.
Run: python3 -I tools/banner_texture.py [--force]"""
import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from hive_textures import hexc, png  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                   'create_sticky', 'textures', 'gui', 'creative_banner.png')
BORDER_OUT = os.path.join(os.path.dirname(OUT), 'creative_banner_border.png')
W, H, FRAMES = 162, 18, 8

# dark -> light
HONEY = [hexc(0x4A1804), hexc(0x8A3A0E), hexc(0xC86A16), hexc(0xF2A52A), hexc(0xFFC84A), hexc(0xFFE79A)]
SLIME = [hexc(0x123430), hexc(0x2B6A4A), hexc(0x4E9A48), hexc(0x76BE4E), hexc(0xA2DA6A), hexc(0xD4F4A8)]

# the calm part under the title, and the dithered fade from it into the scene
CALM_END, FADE_END = 46, 86
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
# where the honey ends on each row: a slow wave
EDGE = [110 + round(2.5 * math.sin(y * 0.7 + 1)) for y in range(H)]
# honey running down over the slime from the top: (x, width, longest, phase)
DRIPS = [(114, 3, 9, 0), (122, 2, 6, 3), (129, 2, 4, 5)]
# slime cubes: (x, y of the top when resting, size, phase); the first is stuck in the honey
CUBES = [(102, 9, 7, 0), (136, 8, 6, 2), (149, 3, 5, 5), (155, 10, 5, 1)]
# how high a cube is off its rest, frame by frame; it squashes on landing (frame 0)
HOP = [0, 2, 4, 5, 5, 4, 2, 0]
# bubbles in the honey: (x, y at frame 0); they rise a pixel every other frame
BUBBLES = [(68, 13), (80, 9), (91, 14), (99, 6), (74, 4)]
SHINE = [(48, 62), (68, 84), (90, 104)]


def mix(a, b, t):
    return tuple(round(a[i] * (1 - t) + b[i] * t) for i in range(3)) + (255,)


def calm(y):
    """Plain dark honey, a little lighter at the top."""
    return HONEY[2] if y < 4 else HONEY[1]


def honey(x, y):
    level = 4 if y < 5 else 3 if y < 9 else 2 if y < 13 else 1
    if y == 2 and any(a <= x <= b for a, b in SHINE):
        return HONEY[5]
    return HONEY[level]


def slime(x, y):
    level = 3 if y < 6 else 2 if y < 12 else 1
    if (x + 2 * y) % 13 == 0 and 2 < y < 15:
        return SLIME[level + 1]
    return SLIME[level]


def cube(img, x0, y0, size, squash):
    """A slime cube as the slime block looks: a light shell round a darker core; squashed, a pixel lower and wider."""
    w, h = (size + 1, size - 1) if squash else (size, size)
    if squash:
        y0 += 1
    for y in range(max(1, y0), min(H - 1, y0 + h)):
        for x in range(max(0, x0), min(W - 1, x0 + w)):
            dx, dy = x - x0, y - y0
            edge = dx in (0, w - 1) or dy in (0, h - 1)
            core = 2 <= dx <= w - 3 and 2 <= dy <= h - 3
            if edge and (dx == w - 1 or dy == h - 1):
                img[y][x] = SLIME[1]
            elif edge:
                img[y][x] = SLIME[4]
            else:
                img[y][x] = SLIME[2] if core else SLIME[3]
    if 1 <= y0 + 1 < H - 1:
        img[y0 + 1][x0 + 1] = SLIME[5]


def frame(f):
    img = [[None] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            scene = honey(x, y) if x < EDGE[y] else slime(x, y)
            if x < CALM_END:
                img[y][x] = calm(y)
            elif x < FADE_END:
                t = (x - CALM_END) / (FADE_END - CALM_END)
                img[y][x] = scene if t * 16 > BAYER[y % 4][x % 4] else calm(y)
            else:
                img[y][x] = scene
    for y in range(1, H - 1):
        img[y][EDGE[y] - 1] = HONEY[4] if y < 9 else HONEY[3]
    for bx, by in BUBBLES:
        y = 2 + (by - 2 - f // 2) % 12
        img[y][bx] = HONEY[5]
        img[y][bx + 1] = HONEY[4]
        if y + 1 < H - 2:
            img[y + 1][bx] = HONEY[4]
    stuck = CUBES[0]
    for i, (x0, y0, size, phase) in enumerate(CUBES):
        step = (f + phase) % FRAMES
        if i == 0:
            # stuck: it only squashes, it can't get off the ground
            cube(img, x0, y0, size, step in (3, 4))
        else:
            cube(img, x0, y0 - HOP[step], size, step == 0)
    # the stuck cube's honey side shows through the honey, tinted amber
    x0, y0, size, _ = stuck
    for y in range(y0, min(H - 1, y0 + size)):
        for x in range(x0, x0 + size + 1):
            if x < EDGE[y] - 1 and img[y][x] in SLIME:
                img[y][x] = mix(img[y][x], honey(x, y), 0.6)
    for x0, width, longest, phase in DRIPS:
        step = (f + phase) % FRAMES
        # it runs longer for five frames, then lets go of a drop that falls
        length = max(1, round(longest * min(step, 5) / 5))
        for y in range(1, 1 + length):
            for x in range(x0, x0 + width):
                img[y][x] = HONEY[4] if x == x0 else HONEY[3]
        img[1][x0] = HONEY[5]
        if step < 5:
            for x in range(x0 - 1, x0 + width + 1):
                img[1 + length][x] = HONEY[3]
            for x in range(x0, x0 + width):
                img[2 + length][x] = HONEY[2]
            img[1 + length][x0] = HONEY[5]
        else:
            drop = 1 + longest + 3 * (step - 4)
            for x in range(x0, x0 + width):
                if drop < H - 2:
                    img[drop][x] = HONEY[3]
                if drop + 1 < H - 2:
                    img[drop + 1][x] = HONEY[2]
    return img


def border():
    """The bevel of a slot, as the creative inventory's own: shade from the top left, light from the bottom right."""
    clear = (0, 0, 0, 0)
    dark, light, corner = hexc(0x373737), hexc(0xFFFFFF), hexc(0x8B8B8B)
    img = [[clear] * W for _ in range(H)]
    for x in range(W):
        img[0][x] = dark
        img[H - 1][x] = light
    for y in range(H):
        img[y][0] = dark
        img[y][W - 1] = light
    img[0][W - 1] = corner
    img[H - 1][0] = corner
    return img


def write(path, rows):
    if os.path.exists(path) and '--force' not in sys.argv:
        print('kept', path)
        return
    png(path, rows)
    print('wrote', path)


def main():
    write(OUT, [row for f in range(FRAMES) for row in frame(f)])
    write(BORDER_OUT, border())


if __name__ == '__main__':
    main()
