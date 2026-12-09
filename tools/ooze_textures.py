"""Placeholder art for step 6a, to repaint: the Dowsing Rod (a Y of sticks with slime tips). Skips files already
there. The Ooze Well's placeholder models use Create's and Minecraft's own textures."""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from apiary_textures import png  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures')
CLEAR = (0, 0, 0, 0)
# stick browns, warm: the shadow leans red
STICK_DARK, STICK, STICK_LIGHT = (0x3A, 0x22, 0x10, 255), (0x6E, 0x4C, 0x22, 255), (0x9A, 0x74, 0x36, 255)
# slime greens, cool: the shadow leans blue, the light yellow
SLIME_DARK, SLIME, SLIME_LIGHT = (0x2E, 0x6B, 0x46, 255), (0x5F, 0xA6, 0x4A, 255), (0xA4, 0xDA, 0x6C, 255)


def line(img, a, b, color, shade):
    (x0, y0), (x1, y1) = a, b
    steps = max(abs(x1 - x0), abs(y1 - y0))
    for i in range(steps + 1):
        x = round(x0 + (x1 - x0) * i / steps)
        y = round(y0 + (y1 - y0) * i / steps)
        img[y][x] = color
        if y + 1 < 16 and img[y + 1][x] == CLEAR:
            img[y + 1][x] = shade


def blob(img, x, y):
    for dx, dy, c in ((0, 0, SLIME), (1, 0, SLIME_LIGHT), (0, 1, SLIME_DARK), (1, 1, SLIME), (-1, 0, SLIME_DARK),
                      (0, -1, SLIME_LIGHT), (1, -1, SLIME_LIGHT), (-1, 1, SLIME_DARK), (2, 0, SLIME), (1, 2, SLIME_DARK)):
        if 0 <= x + dx < 16 and 0 <= y + dy < 16:
            img[y + dy][x + dx] = c


def dowsing_rod():
    img = [[CLEAR] * 16 for _ in range(16)]
    line(img, (2, 14), (7, 9), STICK, STICK_DARK)
    line(img, (7, 9), (7, 3), STICK_LIGHT, STICK_DARK)
    line(img, (7, 9), (12, 7), STICK, STICK_DARK)
    blob(img, 7, 2)
    blob(img, 12, 6)
    return img


def main():
    path = os.path.join(OUT, 'item', 'dowsing_rod.png')
    if os.path.exists(path):
        print('kept', path)
        return
    png(path, dowsing_rod())
    print('wrote', path)


if __name__ == '__main__':
    main()
