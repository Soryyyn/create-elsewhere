"""The Rift Anchor's placeholder art. Run: python3 -I tools/rift_anchor_textures.py [--force]

Keeps files that are there (they may have been repainted), unless --force.

textures/item/rift_anchor.png     vanilla's recovery compass in Gloam's colours
textures/entity/player_rift.png   the round pool under a player: 16 frames of 48x48, one under the other
textures/gui/rift_anchor.png      the order screen, 256x256: the screen is the top 256x196, light from the top left,
                                  the sprites below it are at the positions AnchorScreen uses:
    0,200  tab, 22x21           22,200  open tab, 22x21     48,200  Send to me hovered, 70x20
    164,200 / 170,200  stock light on / off, 6x6
    0,224  a Rift's row in the Rifts tab, 184x20 (its icon cell at 1,1)
"""
import math
import os
import random
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from drone_textures import png  # noqa: E402
from png_read import decode  # noqa: E402
from rift_model import BLACK, BRIGHT, DARK, DEEP, JAR, STREAKS, VIOLET, rgb  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_elsewhere', 'textures')
FRAMES = 16
NETHERITE = [rgb(c) for c in (0x7D7480, 0x5A525E, 0x463F49, 0x352F38, 0x231F27)]
PALE = [rgb(c) for c in (0xF1ECFF, 0xDBD2F4, 0xBDB1E0, 0x9587C0, 0x6A5C98)]
GLOAM = [rgb(c) for c in (BRIGHT, VIOLET, DEEP, DARK, BLACK)]
LINE = rgb(0x0B0910)
DARK_SLOT = rgb(0x2A2530)
CLEAR = (0, 0, 0, 0)

img = [[CLEAR] * 256 for _ in range(256)]


def px(x, y, c):
    if 0 <= x < 256 and 0 <= y < 256:
        img[y][x] = c


def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(x, y, c)


def shade(x0, y0, x1, y1, k):
    for y in range(y0, y1):
        for x in range(x0, x1):
            r, g, b, a = img[y][x]
            img[y][x] = (round(r * k), round(g * k), round(b * (k + (1 - k) * .2)), a)


def box(x0, y0, x1, y1, ramp, sunk=False, line=LINE):
    """A plate, lit from the top left, or a hole shaded there."""
    rect(x0, y0, x1, y1, line)
    rect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, ramp[3] if sunk else ramp[0])
    rect(x0 + 2, y0 + 2, x1 - 1, y1 - 1, ramp[0] if sunk else ramp[3])
    rect(x0 + 2, y0 + 2, x1 - 2, y1 - 2, ramp[2] if sunk else ramp[1])


def metal(x0, y0, x1, y1):
    """Netherite: a plate with darker flecks."""
    box(x0, y0, x1, y1, NETHERITE)
    rnd = random.Random(x0 * 31 + y0)
    for _ in range((x1 - x0) * (y1 - y0) // 14):
        x, y, w = rnd.randrange(x0 + 2, max(x0 + 3, x1 - 5)), rnd.randrange(y0 + 2, y1 - 2), rnd.randrange(2, 5)
        rect(x, y, min(x + w, x1 - 2), y + 1, NETHERITE[2])


def gloam(x0, y0, x1, y1):
    """A dark swirl with a few specks, as in the Rift's pool."""
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    for y in range(y0, y1):
        for x in range(x0, x1):
            # in steps of 2, the size of the pool's own pixels
            dx, dy = x // 2 * 2 - cx, (y // 2 * 2 - cy) * 1.6
            arm = (math.atan2(dy, dx) / math.pi - math.hypot(dx, dy) / 62) % 1
            px(x, y, GLOAM[2] if arm < .2 else GLOAM[3] if arm < .46 or arm > .94 else GLOAM[4])
    rnd = random.Random(x0 + y1)
    for _ in range((x1 - x0) * (y1 - y0) // 900):
        rect(*(lambda x, y: (x, y, x + 2, y + 1))(rnd.randrange(x0, x1 - 2), rnd.randrange(y0, y1)), GLOAM[0])


def send(x0, y0, hover):
    ramp = [PALE[0], PALE[0], PALE[0], PALE[1]] if hover else PALE
    for dy in range(20):
        end = 63 + int(max(0, 6 - abs(dy - 9.5)))
        for dx in range(end + 1):
            edge = dx == 0 or dy in (0, 19) or dx == end
            px(x0 + dx, y0 + dy, LINE if edge else PALE[3] if dy == 18 or dx == end - 1 else ramp[0]
               if dy == 1 or dx == 1 else ramp[1])


def screen():
    metal(24, 14, 232, 196)
    box(32, 15, 224, 118, GLOAM, sunk=True)
    gloam(34, 37, 222, 116)
    rect(33, 16, 223, 36, NETHERITE[3])
    rect(33, 36, 223, 37, LINE)
    box(37, 17, 55, 35, NETHERITE)
    box(41, 21, 51, 31, GLOAM, sunk=True)
    box(62, 18, 195, 34, GLOAM[2:] + GLOAM[3:], sunk=True)
    for dx, dy in ((2, 0), (3, 0), (4, 0), (1, 1), (5, 1), (0, 2), (6, 2), (0, 3), (6, 3), (1, 4), (5, 4), (2, 5), (3, 5),
                   (4, 5), (6, 6), (7, 7), (8, 8)):
        px(66 + dx, 21 + dy, PALE[2])
    box(199, 19, 223, 34, GLOAM, sunk=True)

    metal(28, 119, 228, 145)
    for i in range(9):
        box(38 + 20 * i, 122, 56 + 20 * i, 140, [NETHERITE[1], DARK_SLOT, DARK_SLOT, NETHERITE[4]], sunk=True)

    box(32, 151, 157, 177, GLOAM, sunk=True)
    gloam(34, 153, 155, 175)
    box(36, 156, 74, 174, PALE)
    send(160, 155, False)
    box(161, 178, 226, 190, GLOAM, sunk=True)

    box(3, 34, 24, 118, GLOAM[1:] + GLOAM[4:], sunk=True)
    rect(5, 38, 6, 114, PALE[4])
    for y0 in (33, 113):
        metal(2, y0, 25, y0 + 6)

    metal(20, 1, 236, 16)
    rect(22, 14, 234, 15, GLOAM[0])
    for x0 in (16, 232):
        metal(x0, 3, x0 + 8, 14)
        rect(x0 + 3, 7, x0 + 5, 10, rgb(STREAKS[0] if x0 < 100 else STREAKS[2]))


def gui():
    screen()
    for x0, ramp in ((0, NETHERITE), (22, PALE)):
        box(x0, 200, x0 + 22, 221, ramp)
        rect(x0 + 1, 219, x0 + 21, 221, ramp[1])
    send(48, 200, True)
    box(0, 224, 184, 244, PALE)
    box(1, 225, 19, 243, PALE[2:] + PALE[3:], sunk=True, line=PALE[4])
    for x0, c in ((164, STREAKS[1]), (170, 0xA8324E)):
        rect(x0, 200, x0 + 6, 206, LINE)
        rect(x0 + 1, 201, x0 + 5, 205, rgb(c))
        px(x0 + 1, 201, rgb(0xFFFFFF))
    return img


def item():
    """Greys become violet, teals the streaks."""
    violets = [(20, BLACK), (40, VIOLET), (80, 0x40307A), (110, 0x5D4AA0), (140, 0x8672C8), (200, 0xB5A6E8), (256, 0xF1ECFF)]
    teals = [(70, BRIGHT), (120, 0x9C4A9A), (160, STREAKS[0]), (256, 0xFFC4F2)]

    def colour(p):
        r, g, b, a = p
        if not a:
            return CLEAR
        ramp = teals if b - r > 40 else violets
        return rgb(next(c for top, c in ramp if (r + g + b) / 3 < top))

    return [[colour(p) for p in row]
            for row in decode(zipfile.ZipFile(JAR).read('assets/minecraft/textures/item/recovery_compass_00.png'))[2]]


def player_rift():
    rnd = random.Random(12)
    specks = {(rnd.randrange(8, 40), rnd.randrange(8, 40)): (rnd.random(), rnd.choice(STREAKS)) for _ in range(8)}
    rows = []
    for frame in range(FRAMES):
        phase = frame / FRAMES
        for z in range(48):
            row = []
            for x in range(48):
                r, angle = math.hypot(x - 23.5, z - 23.5), math.atan2(z - 23.5, x - 23.5) / (2 * math.pi)
                arm = (angle * 3 - r / 22 - phase) % 1
                # the arms reach out over the rim, so its edge turns with them
                if r > 20 + 3.5 * math.cos((arm - .1) * 2 * math.pi):
                    row.append(CLEAR)
                    continue
                c = BLACK if r < 5 else BRIGHT if arm < .12 else VIOLET if arm < .25 else DEEP if arm < .45 else DARK \
                    if arm < .6 or arm > .92 else BLACK
                if (x, z) in specks and .1 < (specks[x, z][0] + phase) % 1 < .35:
                    c = specks[x, z][1]
                row.append(rgb(c))
            rows.append(row)
    return rows


def main():
    for name, make in (('item/rift_anchor', item), ('entity/player_rift', player_rift), ('gui/rift_anchor', gui)):
        out = os.path.join(TEXTURES, name + '.png')
        if os.path.exists(out) and '--force' not in sys.argv:
            print('kept', name)
            continue
        png(out, make())
        print('wrote', name)


if __name__ == '__main__':
    main()
