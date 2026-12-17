"""The Gloam Gullet screen's art: textures/gui/gloam_gullet.png (256x256), a placeholder to repaint.

Netherite like the Gullet's rim round a dark pool with a few specks, with the wells of the slots in it. The screen is
the top left 178x216. The sprites are at the positions GulletScreen uses:

    180,0    the mode buttons, 18x18 each: off, hovered, on, disabled
    180,20   their icons, 8x8 each, white, coloured by the screen: both, send, receive, in turn, random, nearest

Run: python3 -I tools/gullet_gui.py
"""
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_elsewhere', 'textures')
RIM = 5
# palettes/gloam.gpl: the dark ramp and the lighter violets, dark -> light, then two of the streaks
GLOAM = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4]
MINT, PINK = 0x81F7B0, 0xF773DB
WELL, POOL, VIOLET, BRIGHT = GLOAM[0], GLOAM[1], GLOAM[4], GLOAM[8]
BUTTONS = [(GLOAM[3], GLOAM[5], GLOAM[2], WELL), (GLOAM[5], GLOAM[7], GLOAM[3], BRIGHT),
           (GLOAM[6], GLOAM[7], GLOAM[4], BRIGHT), (GLOAM[2], GLOAM[3], GLOAM[1], WELL)]
ICONS = [
    '..#..... .###.... #####.#. ..#...#. ..#...#. ..#.##### ....###. .....#..',
    '...##... ..####.. .######. ...##... ...##... ...##... ........ ########',
    '...##... ...##... ...##... .######. ..####.. ...##... ........ ########',
    '..####.. .#....#. #.....## #....### #....... #......# .#....#. ..####..',
    '######## #......# #.##...# #.##...# #...##.# #...##.# #......# ########',
    '..####.. .##..##. .##..##. .######. ..####.. ...##... ...##... ........']

img = [[(0, 0, 0, 0)] * 256 for _ in range(256)]


def rect(x, y, w, h, colour):
    for j in range(y, y + h):
        for i in range(x, x + w):
            img[j][i] = hexc(colour)


def frame(x, y, w, h, colour):
    rect(x, y, w, 1, colour)
    rect(x, y + h - 1, w, 1, colour)
    rect(x, y, 1, h, colour)
    rect(x + w - 1, y, 1, h, colour)


def well(x, y, colour=VIOLET):
    rect(x, y, 18, 18, colour)
    rect(x + 1, y + 1, 16, 16, WELL)


def clear():
    for row in img:
        row[:] = [(0, 0, 0, 0)] * 256


def panel(width, height, labels):
    """The netherite frame round the dark pool. No specks where the labels are, each 9 px high."""
    with open(os.path.join(TEXTURES, 'block', 'gloam_gullet.png'), 'rb') as f:
        rim = decode(f.read())[2]
    for y in range(height):
        for x in range(width):
            img[y][x] = tuple(rim[y % 16][x % 16])
    frame(0, 0, width, height, WELL)
    rect(RIM, RIM, width - 2 * RIM, height - 2 * RIM, WELL)
    rect(RIM + 1, RIM + 1, width - 2 * RIM - 2, height - 2 * RIM - 2, POOL)
    rnd = random.Random(8)
    for _ in range(60):
        x, y = rnd.randrange(8, width - 8), rnd.randrange(8, height - 8)
        if not any(top - 1 <= y <= top + 8 for top in labels):
            rect(x, y, 1, 1, rnd.choice([VIOLET] * 3 + [BRIGHT, MINT, PINK]))


def field(x, y, w):
    rect(x, y, w, 14, VIOLET)
    rect(x + 1, y + 1, w - 2, 12, WELL)


def inventory(y):
    rect(8, y - 5, 162, 1, VIOLET)
    for i in range(9):
        for row in (0, 18, 36, 58):
            well(8 + 18 * i, y + row)


def button(x, y, w, look):
    fill, light, dark, edge = look
    rect(x, y, w, 18, fill)
    rect(x + 1, y + 1, w - 2, 1, light)
    rect(x + 1, y + 16, w - 2, 1, dark)
    frame(x, y, w, 18, edge)


def icon(x, y, rows):
    for j, row in enumerate(rows.split()):
        for i, c in enumerate(row):
            if c == '#':
                rect(x + i, y + j, 1, 1, 0xFFFFFF)


def screen():
    panel(178, 216, [8, 35, 66, 97])
    field(10, 18, 158)
    for i in range(2):
        well(10 + 19 * i, 44, BRIGHT)
    for i in range(9):
        well(8 + 18 * i, 75)
        well(8 + 18 * i, 106)
    inventory(133)


def sprites():
    for n, look in enumerate(BUTTONS):
        button(180 + 18 * n, 0, 18, look)
    for n, rows in enumerate(ICONS):
        icon(180 + 8 * n, 20, rows)


if __name__ == '__main__':
    screen()
    sprites()
    png(os.path.join(TEXTURES, 'gui', 'gloam_gullet.png'), img)
