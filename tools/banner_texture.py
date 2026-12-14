"""Placeholder art for the three banners over the mod's creative tab, one per section, in the manner of Create
Aeronautics' banners: a calm left side for the title, the scene on the right. Drones and Gloam in the Gloam palette
(palettes/gloam.gpl). Drones: Gloam with specks of streak colour rising and drips running down from the top edge (the
drones grow out of it). Gloam: Gloam with specks rising and slime cubes bouncing, squashing as they land. Elsewhere,
in the Vestige palette (palettes/vestige.gpl): broken Vestige pillars with glowing lines on Umbra Grass, the End's
dark sky behind. CreativeBanner draws the titles over the left side, so the art has no text.

Writes textures/gui/creative_banner_drones.png, creative_banner_gloam.png and creative_banner_elsewhere.png, 162x18
(the width of the 9 item slots, a row high): each scene's first frame. The banners don't move for now; frame(kind, f) still draws the others (drips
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

# palettes/gloam.gpl: the dark ramp, dark -> light, then the streaks
GLOAM = [hexc(0x0F0C18), hexc(0x151026), hexc(0x1B1433), hexc(0x231747), hexc(0x2B195B)]
PINK, MINT, CYAN, PEACH = hexc(0xF773DB), hexc(0x81F7B0), hexc(0x8BDCF7), hexc(0xF3AF7B)
STREAKS = [PINK, MINT, CYAN, PEACH]

# palettes/vestige.gpl: the stone and the grass, dark -> light
STONE = [hexc(0x161B1E), hexc(0x272F32), hexc(0x41494D), hexc(0x5E6762), hexc(0x7C857F)]
GRASS = [hexc(0x33394A), hexc(0x3E5862), hexc(0x4F757F), hexc(0x5E8A93), hexc(0x76A3AE), hexc(0x93BCCB)]
# broken Vestige pillars: (x, width, height above the grass)
PILLARS = [(96, 5, 11), (112, 4, 6), (127, 6, 13), (146, 4, 8)]

# the calm part under the title, and the dithered fade from it into the scene
CALM_END, FADE_END = 46, 86
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
# Gloam running down from the top: (x, width, longest, phase)
DRIPS = [(112, 3, 9, 0), (128, 2, 6, 3), (141, 2, 7, 5), (154, 2, 4, 2)]
# slime cubes: (x, y of the top when resting, size, phase)
CUBES = [(98, 9, 7, 0), (116, 8, 6, 3), (134, 8, 6, 6), (147, 3, 5, 5), (155, 10, 5, 1)]
# how high a cube is off its rest, frame by frame; it squashes on landing (frame 0)
HOP = [0, 2, 4, 5, 5, 4, 2, 0]
# specks of streak colour: (x, y at frame 0); they rise a pixel every other frame
BUBBLES = {
    'drones': [(68, 13), (80, 9), (91, 14), (99, 6), (74, 4), (120, 11), (135, 5), (148, 13)],
    'gloam': [(70, 12), (84, 6), (93, 14), (109, 4), (127, 13), (142, 9)],
}


def calm(y):
    """Plain dark Gloam, a little lighter at the top."""
    return GLOAM[2] if y < 4 else GLOAM[1]


def gloam(x, y):
    """Gloam getting darker downwards, with faint lighter stripes across it."""
    level = 3 if y < 6 else 2 if y < 12 else 1
    if (x + 2 * y) % 13 == 0 and 2 < y < 15:
        return GLOAM[level + 1]
    return GLOAM[level]


def cube(img, x0, y0, size, squash):
    """A slime cube as the slime block looks, in Gloam: a mint shell round a dark core; squashed, a pixel lower and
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
                img[y][x] = GLOAM[0]
            elif edge:
                img[y][x] = MINT
            else:
                img[y][x] = GLOAM[3] if core else GLOAM[4]
    if 1 <= y0 + 1 < H - 1:
        img[y0 + 1][x0 + 1] = CYAN


def drips(img, f):
    for x0, width, longest, phase in DRIPS:
        step = (f + phase) % FRAMES
        # it runs longer for five frames, then lets go of a drop that falls
        length = max(1, round(longest * min(step, 5) / 5))
        for y in range(1, 1 + length):
            for x in range(x0, x0 + width):
                img[y][x] = GLOAM[4] if x == x0 else GLOAM[3]
        if step < 5:
            for x in range(x0 - 1, x0 + width + 1):
                img[1 + length][x] = GLOAM[4]
            for x in range(x0, x0 + width):
                img[2 + length][x] = GLOAM[3]
            img[1 + length][x0] = PINK
        else:
            drop = 1 + longest + 3 * (step - 4)
            for x in range(x0, x0 + width):
                if drop < H - 2:
                    img[drop][x] = PINK if x == x0 else GLOAM[4]
                if drop + 1 < H - 2:
                    img[drop + 1][x] = GLOAM[3]


def frame(kind, f):
    img = [[None] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            if x < CALM_END:
                img[y][x] = calm(y)
            elif x < FADE_END:
                t = (x - CALM_END) / (FADE_END - CALM_END)
                img[y][x] = gloam(x, y) if t * 16 > BAYER[y % 4][x % 4] else calm(y)
            else:
                img[y][x] = gloam(x, y)
    # a speck of streak colour each, its trail in the lightest dark below it
    for i, (bx, by) in enumerate(BUBBLES[kind]):
        y = 2 + (by - 2 - f // 2) % 12
        img[y][bx] = STREAKS[i % len(STREAKS)]
        if y + 1 < H - 2:
            img[y + 1][bx] = GLOAM[4]
    if kind == 'drones':
        drips(img, f)
    else:
        for x0, y0, size, phase in CUBES:
            step = (f + phase) % FRAMES
            cube(img, x0, y0 - HOP[step], size, step == 0)
    return img


def elsewhere():
    """The End's dark sky with a few sky-blue specks, Umbra Grass along the bottom and broken Vestige pillars on it,
    each with a glowing line; the calm part plain sky."""
    ground = H - 4
    img = [[STONE[0] if y < 9 else GLOAM[1] for x in range(W)] for y in range(H)]
    for x, y in [(70, 4), (84, 9), (103, 3), (121, 5), (139, 3), (155, 6)]:
        img[y][x] = CYAN
    for x0, width, height in PILLARS:
        top = ground - height
        for y in range(top, ground):
            for x in range(x0, x0 + width):
                img[y][x] = STONE[4] if x == x0 else STONE[1] if x == x0 + width - 1 else STONE[3]
        # a broken top: the right corner gone
        img[top][x0 + width - 1] = img[top - 1][x0] if top > 0 else img[top][x0 + width - 1]
        for y in range(top + 2, ground - 1, 3):
            img[y][x0 + width // 2] = CYAN
    for y in range(ground, H):
        for x in range(W):
            img[y][x] = GRASS[4] if y == ground else GRASS[2] if (x + y) % 5 else GRASS[1]
    for x in range(CALM_END, FADE_END):
        t = (x - CALM_END) / (FADE_END - CALM_END)
        for y in range(H):
            if t * 16 <= BAYER[y % 4][x % 4]:
                img[y][x] = STONE[0] if y < 9 else GLOAM[1]
    for x in range(CALM_END):
        for y in range(H):
            img[y][x] = STONE[0] if y < 9 else GLOAM[1]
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
    for kind in ('drones', 'gloam'):
        write(os.path.join(GUI, 'creative_banner_' + kind + '.png'), border(frame(kind, 0)))
    write(os.path.join(GUI, 'creative_banner_elsewhere.png'), border(elsewhere()))


if __name__ == '__main__':
    main()
