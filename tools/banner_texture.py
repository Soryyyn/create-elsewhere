"""Placeholder art for the banner over the mod's creative tab, in the manner of Create Aeronautics' banners: a calm
left side for the title, the scene on the right, in the Unstable Matter palette (palettes/unstable_matter.gpl): Unstable Matter with specks rising and
slime cubes bouncing, squashing as they land. CreativeBanner draws the title over the left side, so the art has no text.

Writes textures/gui/creative_banner_unstable_matter.png, 162x18 (the width of the 9 item slots, a row high): the scene's first
frame. The banner doesn't move for now; frame(f) still draws the others (cubes bouncing) for when it does. Round it a
pixel wide bevel sunk in like a slot's (dark grey top and left, white bottom and right), as Aeronautics' banners have.
It skips a banner that is already there (it may have been repainted); --force writes it anyway.
Run: python3 -I tools/banner_texture.py [--force]"""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import hexc, png  # noqa: E402

GUI = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                   'create_elsewhere', 'textures', 'gui')
W, H, FRAMES = 162, 18, 8

# palettes/unstable_matter.gpl: the dark ramp and the lighter violets, dark -> light, then the streaks
UNSTABLE_MATTER = [hexc(c) for c in (0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4)]
PINK, MINT, CYAN, PEACH = hexc(0xF773DB), hexc(0x81F7B0), hexc(0x8BDCF7), hexc(0xF3AF7B)
STREAKS = [PINK, MINT, CYAN, PEACH]

# the calm part under the title, and the dithered fade from it into the scene
CALM_END, FADE_END = 46, 86
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
# slime cubes: (x, y of the top when resting, size, phase)
CUBES = [(98, 9, 7, 0), (116, 8, 6, 3), (134, 8, 6, 6), (147, 3, 5, 5), (155, 10, 5, 1)]
# how high a cube is off its rest, frame by frame; it squashes on landing (frame 0)
HOP = [0, 2, 4, 5, 5, 4, 2, 0]
# specks of streak colour: (x, y at frame 0); they rise a pixel every other frame
BUBBLES = [(70, 12), (84, 6), (93, 14), (109, 4), (127, 13), (142, 9)]


def calm(y):
    """Plain dark Unstable Matter, a little lighter at the top."""
    return UNSTABLE_MATTER[2] if y < 4 else UNSTABLE_MATTER[1]


def unstable_matter(x, y):
    """Unstable Matter getting darker downwards, with faint lighter stripes across it."""
    level = 3 if y < 6 else 2 if y < 12 else 1
    if (x + 2 * y) % 13 == 0 and 2 < y < 15:
        return UNSTABLE_MATTER[level + 2]
    return UNSTABLE_MATTER[level]


def cube(img, x0, y0, size, squash):
    """A slime cube as the slime block looks, in Unstable Matter: a mint shell round a dark core; squashed, a pixel lower and
    wider."""
    w, h = (size + 1, size - 1) if squash else (size, size)
    if squash:
        y0 += 1
    for y in range(max(1, y0), min(H - 1, y0 + h)):
        for x in range(max(0, x0), min(W - 1, x0 + w)):
            dx, dy = x - x0, y - y0
            edge = dx in (0, w - 1) or dy in (0, h - 1)
            core = 2 <= dx <= w - 3 and 2 <= dy <= h - 3
            if edge and (dx == w - 1 or dy == h - 1):
                img[y][x] = UNSTABLE_MATTER[0]
            elif edge:
                img[y][x] = MINT
            else:
                img[y][x] = UNSTABLE_MATTER[5] if core else UNSTABLE_MATTER[7]
    if 1 <= y0 + 1 < H - 1:
        img[y0 + 1][x0 + 1] = CYAN


def frame(f):
    img = [[None] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            if x < CALM_END:
                img[y][x] = calm(y)
            elif x < FADE_END:
                t = (x - CALM_END) / (FADE_END - CALM_END)
                img[y][x] = unstable_matter(x, y) if t * 16 > BAYER[y % 4][x % 4] else calm(y)
            else:
                img[y][x] = unstable_matter(x, y)
    for i, (bx, by) in enumerate(BUBBLES):
        y = 2 + (by - 2 - f // 2) % 12
        img[y][bx] = STREAKS[i % len(STREAKS)]
        if y + 1 < H - 2:
            img[y + 1][bx] = UNSTABLE_MATTER[7]
    for x0, y0, size, phase in CUBES:
        step = (f + phase) % FRAMES
        cube(img, x0, y0 - HOP[step], size, step == 0)
    return img


def border(img):
    """The bevel of a slot, as the creative inventory's own: shade from the top left, light from the bottom right."""
    dark, light, corner = hexc(0x373737), hexc(0xFFFFFF), hexc(0x8B8B8B)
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
    write(os.path.join(GUI, 'creative_banner_unstable_matter.png'), border(frame(0)))


if __name__ == '__main__':
    main()
