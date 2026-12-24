"""Placeholder art for the banners in the mod's creative tab, in the manner of Create Aeronautics' banners: a calm
left side for the title, the scene on the right. CreativeBanner draws the title over the left side, so the art has no text.
- vacuum: a line of the pressure machines' metal with a gauge on it, frosting over to the right (palettes/void.gpl).
- matter: Unstable Matter with specks rising and slime cubes bouncing, squashing as they land (palettes/unstable_matter.gpl).
- below_void: an island from below, with strands and the four crystals hanging off it into the dark (palettes/void.gpl).

Writes textures/gui/creative_banner_<name>.png, 162x18 (the width of the 9 item slots, a row high). The matter one is its scene's
first frame: the banner doesn't move for now; frame(f) still draws the others (cubes bouncing) for when it does. Round it a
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


HULL = [hexc(c) for c in (0x2A2930, 0x35343A, 0x403F43, 0x494848, 0x535253, 0x636163, 0x78777F, 0x999CA3)]
FROST = [hexc(c) for c in (0x90BCD7, 0xAFD5E6, 0xC6E5EF, 0xE4F6F8, 0xFFFFFF)]
CREAM, RED = hexc(0xE8DFC0), hexc(0xC23B2E)
PIPE_SHADES = [HULL[2], HULL[6], HULL[7], HULL[6], HULL[5], HULL[4], HULL[3], HULL[1]]
FLANGES, GAUGE = (90, 144), 117


def vacuum():
    img = [[HULL[0] if y > 3 else HULL[1] for _ in range(W)] for y in range(H)]
    for x in range(CALM_END + 26, W):
        for i, shade in enumerate(PIPE_SHADES):
            img[5 + i][x] = shade
        rime = max(0, (x - 84) / (W - 84))
        for i in range(8):
            if rime * 15 > BAYER[(i + 1) % 4][x % 4] + abs(i - 1) * 1.2:
                img[5 + i][x] = FROST[max(0, 3 - i // 2)]
    for x0 in FLANGES:
        for x in range(x0, x0 + 4):
            for y in range(3, 15):
                img[y][x] = HULL[7] if y == 3 or x == x0 else HULL[1] if y == 14 or x == x0 + 3 else HULL[5]
    for x0, length in ((92, 1), (131, 2), (138, 3), (146, 2), (150, 4), (155, 2), (158, 3)):
        for i in range(length):
            img[13 + i][x0] = FROST[3 - i // 2]
    for y in range(H):
        for x in range(GAUGE - 8, GAUGE + 9):
            far = (x - GAUGE) ** 2 + (y - 8.5) ** 2
            if far < 60:
                img[y][x] = HULL[6] if y < 8 else HULL[4]
            if far < 42:
                img[y][x] = HULL[0]
            if far < 31:
                img[y][x] = CREAM
    for i in range(5):
        img[9 - i][GAUGE + i] = RED
    img[9][GAUGE - 1] = img[10][GAUGE - 1] = img[10][GAUGE] = HULL[0]
    return img


DRIFTSTONE = [hexc(c) for c in (0x4C4169, 0x5E5279, 0x746890, 0x877A9F, 0x968AAA)]
DARK = [hexc(c) for c in (0x0B0914, 0x16112A, 0x231D3D, 0x342B53)]
MOSS = [hexc(c) for c in (0x163C66, 0x206C88, 0x2F8D96, 0x55B8AE)]
CRYSTALS = [[hexc(c) for c in ramp] for ramp in ((0x7E6FAE, 0xA597D0, 0xDED8F6), (0x2563B4, 0x3A8FD6, 0x96DDF6),
                                                 (0x9E3526, 0xE8874A, 0xFFD9A0), (0x1F6B4A, 0x3FB37A, 0xB5F2CF))]
ISLAND_DEPTHS = (0, 2, 3, 5, 6, 5, 7, 8, 7, 6, 8, 7, 5, 6, 4, 3)
HANGING = ((94, 5), (110, 6), (128, 5), (146, 6))
STRANDS = ((86, 4), (102, 5), (104, 3), (119, 4), (121, 6), (137, 5), (139, 3), (154, 5))
MOTES = ((62, 11), (71, 5), (78, 14), (90, 14), (100, 15), (115, 15), (134, 14), (142, 15), (157, 13))


def below_void():
    img = [[DARK[1] if y < 5 else DARK[0] for _ in range(W)] for y in range(H)]
    start = FADE_END - 14

    def depth(x):
        at = (x - start) / 6
        if at < 0:
            return 0
        i = min(int(at), len(ISLAND_DEPTHS) - 2)
        return 1 + round(ISLAND_DEPTHS[i] + (ISLAND_DEPTHS[i + 1] - ISLAND_DEPTHS[i]) * min(1, at - i))
    for x in range(start, W):
        for y in range(1, 1 + depth(x)):
            low = depth(x) - y
            img[y][x] = MOSS[1 + (x % 3 == 0)] if low == 0 else DRIFTSTONE[min(4, low - 1 + (x * 5 + y * 3) % 7 // 5)]
    for x, length in STRANDS:
        for i in range(length):
            if 1 + depth(x) + i < H - 1:
                img[1 + depth(x) + i][x] = MOSS[3 - i * 3 // length]
    for (x0, length), (dark, mid, light) in zip(HANGING, CRYSTALS):
        for dx, less in ((-3, 3), (-2, 2), (-1, 1), (0, 0), (1, 1), (2, 2), (3, 4)):
            top = 1 + depth(x0 + dx)
            for y in range(top, min(H - 1, top + length + 2 - less)):
                img[y][x0 + dx] = light if dx == -1 else mid if dx in (0, -3) else dark
    for i, (x, y) in enumerate(MOTES):
        img[y][x] = CRYSTALS[i % 4][2 if i % 2 else 1]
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
    for name, img in (('vacuum', vacuum()), ('matter', frame(0)), ('below_void', below_void())):
        write(os.path.join(GUI, 'creative_banner_%s.png' % name), border(img))


if __name__ == '__main__':
    main()
