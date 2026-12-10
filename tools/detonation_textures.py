"""Placeholder art for step 7a, to repaint: Diamond Dust (a small heap of glittering blue powder). Skips files already
there. The Detonation Chamber itself is drawn with vanilla's sulfur bricks, polished and chiseled sulfur and glass,
and the cube inside is vanilla's sulfur cube."""
import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from apiary_textures import png  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures')
CLEAR = (0, 0, 0, 0)
# diamond blues, cool: the shadow leans deep blue, the light toward cyan white
DEEP, DARK = (0x1C, 0x3A, 0x7A, 255), (0x2A, 0x6E, 0xB0, 255)
MID, LIGHT, GLINT = (0x4C, 0xB8, 0xD8, 255), (0x9C, 0xEC, 0xEA, 255), (0xF2, 0xFF, 0xFC, 255)


def diamond_dust():
    """A low heap, lit from the top left, a few glints."""
    img = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            # a heap: a half ellipse sitting on row 13
            dx, dy = (x - 7.5) / 6.5, (13.5 - y) / 7.0
            if dy < 0 or dx * dx + dy * dy > 1:
                continue
            lit = -(x - 7.5) / 6.5 * 0.6 + dy * 0.8
            grain = ((x * 7 + y * 13) % 5) / 10.0
            shade = lit + grain - 0.25
            img[y][x] = DEEP if shade < -0.15 else DARK if shade < 0.15 else MID if shade < 0.5 else LIGHT
            if y == 13 and (x < 3 or x > 12):
                img[y][x] = DEEP
    for (x, y) in ((6, 8), (9, 10), (4, 11), (11, 12), (7, 12)):
        img[y][x] = GLINT
    # a few loose grains beside it
    for (x, y, c) in ((1, 13, DARK), (14, 13, DARK), (2, 12, MID), (13, 11, DEEP)):
        img[y][x] = c
    return img


def main():
    for rel, make in (('item/diamond_dust.png', diamond_dust),):
        path = os.path.join(OUT, rel)
        if os.path.exists(path):
            print('kept', path)
            continue
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
