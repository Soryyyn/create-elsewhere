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
from drone_textures import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_elsewhere', 'textures')
WIDTH, HEIGHT, RIM = 178, 216, 5
BLACK, DARK, VIOLET, BRIGHT, MINT, PINK = 0x0F0C18, 0x1B1433, 0x2B195B, 0x6A48C4, 0x81F7B0, 0xF773DB
WELL = 0x08060F
LABELS = [8, 35, 66, 97]
BUTTONS = [(0x2A2733, 0x3B3746, 0x1D1B24, WELL), (0x3A3350, 0x554A78, 0x262138, BRIGHT),
           (VIOLET, BRIGHT, DARK, 0x8C69E0), (0x17141F, 0x1D1926, 0x121018, WELL)]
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


def screen():
    with open(os.path.join(TEXTURES, 'block', 'gloam_gullet.png'), 'rb') as f:
        rim = decode(f.read())[2]
    for y in range(HEIGHT):
        for x in range(WIDTH):
            img[y][x] = tuple(rim[y % 16][x % 16])
    frame(0, 0, WIDTH, HEIGHT, 0x17141C)
    rect(RIM, RIM, WIDTH - 2 * RIM, HEIGHT - 2 * RIM, WELL)
    rect(RIM + 1, RIM + 1, WIDTH - 2 * RIM - 2, HEIGHT - 2 * RIM - 2, BLACK)
    rnd = random.Random(8)
    for _ in range(60):
        x, y = rnd.randrange(8, WIDTH - 8), rnd.randrange(8, HEIGHT - 8)
        if not any(top - 1 <= y <= top + 8 for top in LABELS):
            rect(x, y, 1, 1, rnd.choice([VIOLET] * 3 + [BRIGHT, MINT, PINK]))
    rect(10, 18, WIDTH - 20, 14, VIOLET)
    rect(11, 19, WIDTH - 22, 12, WELL)
    for i in range(2):
        well(10 + 19 * i, 44, BRIGHT)
    for i in range(9):
        well(8 + 18 * i, 75)
        well(8 + 18 * i, 106)
        for y in (133, 151, 169, 191):
            well(8 + 18 * i, y)
    rect(8, 128, WIDTH - 16, 1, VIOLET)


def sprites():
    for n, (fill, light, dark, edge) in enumerate(BUTTONS):
        x = 180 + 18 * n
        rect(x, 0, 18, 18, fill)
        rect(x + 1, 1, 16, 1, light)
        rect(x + 1, 16, 16, 1, dark)
        frame(x, 0, 18, 18, edge)
    for n, icon in enumerate(ICONS):
        for j, row in enumerate(icon.split()):
            for i, c in enumerate(row):
                if c == '#':
                    rect(180 + 8 * n + i, 20 + j, 1, 1, 0xFFFFFF)


screen()
sprites()
png(os.path.join(TEXTURES, 'gui', 'gloam_gullet.png'), img)
