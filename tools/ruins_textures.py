"""Placeholder textures for the Ruins, an End biome, in palettes/ruins.gpl:

- Fallstone: vanilla textures with their brightness mapped onto the Ruins' greys. Plain stone from tuff, bricks from End
  stone bricks (also with cracks drawn in), the pillar from the quartz pillar. The chiseled one has a cogwheel cut into it.
- Flickerturf and Flickergrass: vanilla's grass with its brightness mapped onto the Ruins' teals, some rows shifted
  sideways, like a bad signal. The grass has pink tips. Turf hangs over the sides of Fallstone.
- Upwell: Fallstone with glowing cracks; its top is a spiral.

Reads vanilla's textures from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already
there (it may have been repainted) unless --force. Run: python3 -I tools/ruins_textures.py [--force] [--jar client.jar]"""
import argparse
import math
import os
import random
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_elsewhere', 'textures')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
GREY = [hexc(c) for c in (0x17131A, 0x231E28, 0x312C38, 0x41404C, 0x535661, 0x68707A, 0x818C94, 0x9CAAB0)]
VOID = [hexc(c) for c in (0x0F0C18, 0x151026, 0x1B1433, 0x231747)]
TEAL = [hexc(c) for c in (0x1B3F73, 0x1A638F, 0x1787A8, 0x1FA5A0, 0x4CCBB0)]
PINK = hexc(0xE0489E)
STREAKS = [hexc(c) for c in (0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B)]
CLEAR = (0, 0, 0, 0)

args = None
jar = None


def vanilla(name):
    rows = decode(jar.read('assets/minecraft/textures/block/%s.png' % name))[2]
    return [list(row) for row in rows[:16]]


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def save(path, rows):
    path = os.path.join(TEXTURES, path + '.png')
    if os.path.exists(path) and not args.force:
        print('kept', os.path.relpath(path, TEXTURES))
        return
    png(path, rows)


def mapped(rows, ramp, low, high):
    """Its darkest pixels in shade {@code low} of the ramp, its lightest in {@code high}."""
    lights = sorted(luma(px) for row in rows for px in row if px[3])
    dark, light = lights[4], lights[-5]
    shade = lambda px: low + (luma(px) - dark) / max(1.0, light - dark) * (high - low)
    return [[ramp[max(0, min(len(ramp) - 1, round(shade(px))))] if px[3] else CLEAR for px in row] for row in rows]


def stone(name, low, high):
    """A vanilla texture in the Ruins' greys."""
    return mapped(vanilla(name), GREY, low, high)


def cracked(rows):
    """Cracks from edge to edge, a light pixel under each dark one here and there."""
    rows = [list(row) for row in rows]
    rng = random.Random(11)
    for x, y, steps in ((2, 0, 11), (15, 5, 8), (6, 15, 6), (11, 9, 5)):
        dx = 1 if x < 8 else -1
        dy = -1 if y > 12 else 1
        for _ in range(steps):
            if 0 <= x < 16 and 0 <= y < 16:
                rows[y][x] = GREY[0]
                if y < 15 and rng.random() < 0.5:
                    rows[y + 1][x] = GREY[5]
            if rng.random() < 0.6:
                x += dx
            else:
                y += dy
    return rows


def chiseled():
    """A cogwheel cut into a framed stone."""
    rows = [[GREY[3]] * 16 for _ in range(16)]
    for i in range(16):
        rows[0][i] = rows[i][0] = GREY[5]
        rows[15][i] = rows[i][15] = GREY[1]
    rows[0][15] = rows[15][0] = GREY[3]
    for y in range(1, 15):
        for x in range(1, 15):
            px, py = x - 7.5, y - 7.5
            far = math.hypot(px, py)
            tooth = math.cos(8 * math.atan2(py, px)) > 0.1
            if far < 1.6 or 4.6 <= far < 5.4 and tooth or 2.6 <= far < 4.6:
                rows[y][x] = GREY[1]
                if rows[y - 1][x] == GREY[3]:
                    rows[y][x] = GREY[0]
            elif rows[y - 1][x] in (GREY[0], GREY[1]) and far < 6.4:
                rows[y][x] = GREY[5]
    return rows


def glitch(rows, seed, share=0.3):
    """Some rows shifted a pixel or two sideways."""
    rng = random.Random(seed)
    out = []
    for row in rows:
        by = rng.choice((-2, -1, 1, 2)) if rng.random() < share else 0
        out.append([row[(x - by) % 16] for x in range(16)])
    return out


def tipped(rows, seed, share):
    """Pink where nothing is over a pixel, here and there."""
    rng = random.Random(seed)
    return [[PINK if px[3] and (y == 0 or not rows[y - 1][x][3]) and rng.random() < share else px
             for x, px in enumerate(row)] for y, row in enumerate(rows)]


def upwell(top):
    rows = stone('tuff', 1, 4)
    for y in range(16):
        for x in range(16):
            px, py = x - 7.5, y - 7.5
            far = math.hypot(px, py)
            if top:
                turn = (math.atan2(py, px) / math.tau * 3 + far * 0.32) % 1
                if far < 6.8:
                    rows[y][x] = (STREAKS[2] if turn < 0.22 else STREAKS[0] if turn < 0.4 else VOID[3] if turn < 0.6
                                  else VOID[1])
                if far < 1.3:
                    rows[y][x] = (236, 255, 246, 255)
                elif 6.8 <= far < 7.7:
                    rows[y][x] = GREY[0]
            elif abs(x - 7.5 - 2.6 * math.sin(y * 0.9)) < 0.8 and y < 12 or abs(x - 3 - y * 0.35) < 0.5 and y < 8:
                rows[y][x] = STREAKS[2] if y < 5 else STREAKS[0] if y < 9 else VOID[3]
    return rows


def turf_side():
    """Turf hangs over the stone in ragged columns, 3 to 6 pixels."""
    rng = random.Random(5)
    rows = stone('tuff', 2, 5)
    for x in range(16):
        for y in range(rng.choice((2, 3, 3, 4, 4, 6))):
            rows[y][x] = TEAL[max(0, 3 - (y + rng.randrange(2)) // 2)]
    return rows


def main():
    global args, jar
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    jar = zipfile.ZipFile(args.jar)
    bricks = stone('end_stone_bricks', 1, 6)
    save('block/fallstone', stone('tuff', 2, 5))
    save('block/fallstone_bricks', bricks)
    save('block/cracked_fallstone_bricks', cracked(bricks))
    save('block/fallstone_pillar', stone('quartz_pillar_side', 2, 6))
    save('block/fallstone_pillar_top', stone('quartz_pillar_top', 2, 6))
    save('block/chiseled_fallstone', chiseled())
    save('block/upwell', upwell(False))
    save('block/upwell_top', upwell(True))
    save('block/flickerturf_top', glitch(mapped(vanilla('grass_block_top'), TEAL, 0, 4), 3, 0.5))
    save('block/flickerturf', turf_side())
    save('block/flickergrass', tipped(glitch(mapped(vanilla('short_grass'), TEAL, 1, 4), 21), 21, 0.5))


main()
