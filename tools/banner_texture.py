"""Placeholder art for the two banners over the mod's creative tab, one per section, in the manner of Create
Aeronautics' banners: a calm left side for the title, the scene on the right. Honey: honey with bubbles rising, light
on its top and drips running down from the top edge. Gloam (palettes/gloam.gpl): gloam with bubbles rising and slime
cubes bouncing, squashing as they land. CreativeBanner draws the titles over the left side, so the art has no text.
Warm shades lean red as they darken, cool ones blue.

Writes textures/gui/creative_banner_honey.png and creative_banner_gloam.png, 162x18 (the width of the 9 item slots, a
row high): each scene's first frame. The banners don't move for now; frame(kind, f) still draws the others (drips
falling, cubes bouncing) for when they do. Round each a pixel wide bevel sunk in like a slot's (dark grey top and left,
white bottom and right), as Aeronautics' banners have. It skips a banner that is already there (it may have been
repainted); --force writes it anyway.
Run: python3 -I tools/banner_texture.py [--force]"""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from drone_textures import hexc, png  # noqa: E402

GUI = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                   'create_elsewhere', 'textures', 'gui')
W, H, FRAMES = 162, 18, 8

# dark -> light
HONEY = [hexc(0x4A1804), hexc(0x8A3A0E), hexc(0xC86A16), hexc(0xF2A52A), hexc(0xFFC84A), hexc(0xFFE79A)]
GLOAM = [hexc(0x2B6A4A), hexc(0x438950), hexc(0x5BA755), hexc(0x76C481), hexc(0xA7DAB6), hexc(0xC5ECD9)]

# the calm part under the title, and the dithered fade from it into the scene
CALM_END, FADE_END = 46, 86
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
# honey running down from the top: (x, width, longest, phase)
DRIPS = [(112, 3, 9, 0), (128, 2, 6, 3), (141, 2, 7, 5), (154, 2, 4, 2)]
# slime cubes: (x, y of the top when resting, size, phase)
CUBES = [(98, 9, 7, 0), (116, 8, 6, 3), (134, 8, 6, 6), (147, 3, 5, 5), (155, 10, 5, 1)]
# how high a cube is off its rest, frame by frame; it squashes on landing (frame 0)
HOP = [0, 2, 4, 5, 5, 4, 2, 0]
# bubbles: (x, y at frame 0); they rise a pixel every other frame
BUBBLES = {
    'honey': [(68, 13), (80, 9), (91, 14), (99, 6), (74, 4), (120, 11), (135, 5), (148, 13)],
    'gloam': [(70, 12), (84, 6), (93, 14), (109, 4), (127, 13), (142, 9)],
}
SHINE = [(48, 62), (68, 84), (90, 104), (118, 132), (140, 156)]


def calm(ramp, y):
    """Plain dark honey or gloam, a little lighter at the top."""
    return ramp[2] if y < 4 else ramp[1]


def honey(x, y):
    level = 4 if y < 5 else 3 if y < 9 else 2 if y < 13 else 1
    if y == 2 and any(a <= x <= b for a, b in SHINE):
        return HONEY[5]
    return HONEY[level]


def gloam(x, y):
    level = 3 if y < 6 else 2 if y < 12 else 1
    if (x + 2 * y) % 13 == 0 and 2 < y < 15:
        return GLOAM[level + 1]
    return GLOAM[level]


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
                img[y][x] = GLOAM[0]
            elif edge:
                img[y][x] = GLOAM[4]
            else:
                img[y][x] = GLOAM[2] if core else GLOAM[3]
    if 1 <= y0 + 1 < H - 1:
        img[y0 + 1][x0 + 1] = GLOAM[5]


def drips(img, f):
    for x0, width, longest, phase in DRIPS:
        step = (f + phase) % FRAMES
        # it runs longer for five frames, then lets go of a drop that falls
        length = max(1, round(longest * min(step, 5) / 5))
        for y in range(1, 1 + length):
            for x in range(x0, x0 + width):
                img[y][x] = HONEY[5] if x == x0 else HONEY[4]
        if step < 5:
            for x in range(x0 - 1, x0 + width + 1):
                img[1 + length][x] = HONEY[4]
            for x in range(x0, x0 + width):
                img[2 + length][x] = HONEY[3]
            img[1 + length][x0] = HONEY[5]
        else:
            drop = 1 + longest + 3 * (step - 4)
            for x in range(x0, x0 + width):
                if drop < H - 2:
                    img[drop][x] = HONEY[4]
                if drop + 1 < H - 2:
                    img[drop + 1][x] = HONEY[3]


def frame(kind, f):
    ramp, scene = (HONEY, honey) if kind == 'honey' else (GLOAM, gloam)
    img = [[None] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            if x < CALM_END:
                img[y][x] = calm(ramp, y)
            elif x < FADE_END:
                t = (x - CALM_END) / (FADE_END - CALM_END)
                img[y][x] = scene(x, y) if t * 16 > BAYER[y % 4][x % 4] else calm(ramp, y)
            else:
                img[y][x] = scene(x, y)
    for bx, by in BUBBLES[kind]:
        y = 2 + (by - 2 - f // 2) % 12
        img[y][bx] = ramp[5]
        img[y][bx + 1] = ramp[4]
        if y + 1 < H - 2:
            img[y + 1][bx] = ramp[4]
    if kind == 'honey':
        drips(img, f)
    else:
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
    for kind in ('honey', 'gloam'):
        write(os.path.join(GUI, 'creative_banner_' + kind + '.png'), border(frame(kind, 0)))


if __name__ == '__main__':
    main()
