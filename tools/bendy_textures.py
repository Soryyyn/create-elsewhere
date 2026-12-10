"""Placeholder art for step 6c, to repaint: the Bendy Shaft item (a coiled slime-sheathed cable with iron ends) and the
iron cage round the slime collar on each end (cage_side: the band, bars and posts, 12 x 7 px in the middle top;
cage_end: the ring round the cable, 12 x 12 px in the middle). Skips files already there. The cable itself is drawn
with Create's axle and vanilla's slime textures unless textures/block/bendy_shaft/{core,goo}.png are painted."""
import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from apiary_textures import png  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures')
CLEAR = (0, 0, 0, 0)
# slime greens, cool: the shadow leans blue, the light yellow
SLIME_DEEP, SLIME_DARK = (0x1F, 0x4E, 0x3E, 255), (0x2E, 0x6B, 0x46, 255)
SLIME, SLIME_LIGHT = (0x5F, 0xA6, 0x4A, 255), (0xA4, 0xDA, 0x6C, 255)
# iron greys, cool: the shadow leans blue
IRON_DARK, IRON, IRON_LIGHT = (0x4A, 0x50, 0x5E, 255), (0x9A, 0xA0, 0xA8, 255), (0xD8, 0xDC, 0xDE, 255)
# the cage in the greenish greys of Create's shaft, so it reads as part of it; the shadow leans blue
CAGE_DARK, CAGE, CAGE_LIGHT = (0x50, 0x55, 0x56, 255), (0x69, 0x6E, 0x69, 255), (0x86, 0x8B, 0x86, 255)


def item():
    """A loop of cable, an iron fitting at each end."""
    img = [[CLEAR] * 16 for _ in range(16)]
    cx, cy = 7.5, 7.0
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            angle = math.atan2(y - cy, x - cx)
            if 3.4 <= d <= 6.2 and not (0.35 < angle < 1.25):
                lit = math.cos(angle + 2.4)
                ring = (d - 3.4) / 2.8
                if ring < 0.25 or ring > 0.8:
                    img[y][x] = SLIME_DARK if lit < 0.3 else SLIME
                else:
                    img[y][x] = SLIME_LIGHT if lit > 0.5 else SLIME if lit > -0.4 else SLIME_DARK
    # the two ends hanging out of the loop, with their iron cuffs
    for (x, y) in ((11, 11), (12, 12), (13, 13)):
        img[y][x] = SLIME
        img[y + 1][x] = SLIME_DARK
    for (x, y) in ((10, 8), (11, 8)):
        img[y][x] = SLIME
    for (x, y, c) in ((14, 13, IRON_LIGHT), (14, 14, IRON), (15, 14, IRON_DARK), (13, 15, IRON_DARK),
                      (14, 15, IRON_DARK), (12, 7, IRON_LIGHT), (12, 8, IRON), (12, 9, IRON_DARK),
                      (13, 8, IRON_DARK)):
        img[y][x] = c
    return img


def cage_side():
    """A side of the cage, 12 x 7 px from x 2, y 0: a band at each end (the cable's side on top), a post at each corner
    and two bars between, the slime showing through the gaps."""
    img = [[CLEAR] * 16 for _ in range(16)]
    for y in range(7):
        for x in range(2, 14):
            local = x - 2
            if y in (0, 1, 5, 6):
                # the bands: lit from above, a rivet over each bar
                img[y][x] = CAGE_LIGHT if y in (0, 5) else CAGE_DARK if y == 6 else CAGE
                if y in (0, 5) and local in (4, 7):
                    img[y][x] = CAGE
            elif local in (0, 11):
                img[y][x] = CAGE_DARK if local == 11 else CAGE
            elif local in (4, 7):
                img[y][x] = CAGE_LIGHT if local == 4 else CAGE
    return img


def cage_end():
    """An end of the cage, 12 x 12 px from 2, 2: a ring 2 px wide round the cable, lit from the top left."""
    img = [[CLEAR] * 16 for _ in range(16)]
    for y in range(2, 14):
        for x in range(2, 14):
            if 4 <= x <= 11 and 4 <= y <= 11:
                continue
            outer = x in (2, 13) or y in (2, 13)
            if outer:
                img[y][x] = CAGE_LIGHT if (x == 2 or y == 2) and x != 13 and y != 13 else CAGE_DARK
            else:
                img[y][x] = CAGE
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        img[y][x] = CAGE_LIGHT
    return img


def main():
    for rel, make in (('item/bendy_shaft.png', item), ('block/bendy_shaft/cage_side.png', cage_side),
                      ('block/bendy_shaft/cage_end.png', cage_end)):
        path = os.path.join(OUT, rel)
        if os.path.exists(path):
            print('kept', path)
            continue
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
