"""Placeholder art for step 7b, to repaint: the Mining Charges. Skips files already there.

block/mining_charge/side.png      red paper sticks with a sulfur band round them
block/mining_charge/back.png      the iron back plate with the fuse cap; back_lit.png the cap burning
block/mining_charge/tunnel_front.png  a sulfur plate with a 3x3 of caps: the tunnel's cross-section
block/mining_charge/layer_front.png   a sulfur plate with a wide 4x4 grid of caps: the flat layer
Warm shades lean red, cool (the iron) lean blue."""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from apiary_textures import png  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures',
                   'block', 'mining_charge')
# paper sticks: the shadow leans crimson, the light orange
RED_DARK, RED, RED_LIGHT = (0x7E, 0x16, 0x26, 255), (0xC2, 0x34, 0x2C, 255), (0xE6, 0x66, 0x3A, 255)
# sulfur: the shadow leans orange-red, the light pale
SUL_DARK, SUL, SUL_LIGHT = (0xB0, 0x7E, 0x26, 255), (0xE2, 0xC2, 0x3A, 255), (0xF6, 0xE6, 0x7C, 255)
# iron: the shadow leans blue
IRON_DARK, IRON, IRON_LIGHT = (0x34, 0x38, 0x4A, 255), (0x58, 0x5C, 0x66, 255), (0x82, 0x88, 0x90, 255)
CAP, CAP_LIGHT = (0x4A, 0x2A, 0x22, 255), (0x6E, 0x40, 0x2E, 255)
EMBER, EMBER_HOT, EMBER_WHITE = (0xD8, 0x4A, 0x1C, 255), (0xFF, 0x9A, 0x2E, 255), (0xFF, 0xF0, 0xB0, 255)


def grid(fill):
    return [[fill] * 16 for _ in range(16)]


def side():
    img = grid(RED)
    for y in range(16):
        for x in range(16):
            col = x % 4
            img[y][x] = RED_LIGHT if col == 1 else RED_DARK if col == 3 else RED
    for y in (6, 7, 8, 9):
        for x in range(16):
            img[y][x] = SUL_LIGHT if y == 6 else SUL_DARK if y == 9 else SUL
    for x in range(16):
        img[0][x] = img[15][x] = RED_DARK
    return img


def plate(fill, dark, light):
    img = grid(fill)
    for i in range(16):
        img[0][i] = img[i][0] = light
        img[15][i] = img[i][15] = dark
    return img


def back(lit):
    img = plate(IRON, IRON_DARK, IRON_LIGHT)
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img[y][x] = IRON_LIGHT
        img[y + 1 if y < 8 else y - 1][x] = IRON_DARK
    for y in range(5, 11):
        for x in range(5, 11):
            edge = x in (5, 10) or y in (5, 10)
            img[y][x] = CAP if edge else CAP_LIGHT
    for (x, y) in ((7, 7), (8, 7), (7, 8), (8, 8)):
        img[y][x] = (EMBER_WHITE if (x, y) == (7, 7) else EMBER_HOT) if lit else CAP
    if lit:
        for (x, y) in ((6, 7), (9, 8), (7, 6), (8, 9)):
            img[y][x] = EMBER
    return img


def cap(img, x, y):
    img[y][x], img[y][x + 1] = RED_LIGHT, RED
    img[y + 1][x], img[y + 1][x + 1] = RED, RED_DARK


def tunnel_front():
    img = plate(SUL, SUL_DARK, SUL_LIGHT)
    for y in (3, 7, 11):
        for x in (3, 7, 11):
            cap(img, x, y)
    return img


def layer_front():
    img = plate(SUL, SUL_DARK, SUL_LIGHT)
    for y in (2, 5, 9, 12):
        for x in (2, 5, 9, 12):
            cap(img, x, y)
    return img


def main():
    for name, make in (('side', side), ('back', lambda: back(False)), ('back_lit', lambda: back(True)),
                       ('tunnel_front', tunnel_front), ('layer_front', layer_front)):
        path = os.path.join(OUT, name + '.png')
        if os.path.exists(path):
            print('kept', path)
            continue
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
