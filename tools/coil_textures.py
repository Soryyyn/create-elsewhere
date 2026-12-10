"""Placeholder art for step 6c, to repaint: the Coil Shaft item (a coiled slime-sheathed cable with iron ends) and the
cable's sheath (slime green wound with a darker helix, so it shows turning). Skips files already there. The coupling's
placeholder cuff uses Create's own textures."""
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


def cable():
    """16 wide (round the cable: four faces of 4) by 16 long (a block of cable): a helix wound along it."""
    img = [[SLIME] * 16 for _ in range(16)]
    for v in range(16):
        for u in range(16):
            k = (u + v) % 8
            if k < 2:
                img[v][u] = SLIME_DARK if k == 0 else SLIME_DEEP
            elif k == 2:
                img[v][u] = SLIME_LIGHT
    return img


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


def main():
    for rel, make in (('item/coil_shaft.png', item), ('block/coil_shaft/cable.png', cable)):
        path = os.path.join(OUT, rel)
        if os.path.exists(path):
            print('kept', path)
            continue
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
