"""Placeholder textures for the Ruins, the End biome that fell up, in palettes/ruins.gpl:

- Fallstone: vanilla textures with their brightness mapped onto the Ruins' greys. Plain stone from tuff, bricks from End
  stone bricks (also with cracks drawn in), tiles from deepslate tiles, the pillar from the quartz pillar. The chiseled one
  has a cogwheel cut into it.
- Seamlit Fallstone: the pillar's greys with a groove, and the light in it (seam.png and seam_end.png, which the game
  colours).
- glyphs.png: 16 square glyphs, drawn over Glyph Fallstone (GlyphRenderer).
- Voidglass from far away: black with stars. Near, the game draws it (VoidglassRenderer). As an item its edges are split
  into cyan and red.
- Flickerturf, Flickergrass and Risevine: vanilla's grass and twisting vines in greys with some rows shifted sideways,
  like a bad signal; the game colours them by place (FlickerColours). The _tips textures are the pixels that get a
  colour of their own.
- Upwell: Fallstone with glowing cracks; its top is a spiral.
- particle/fallstone_bit_0.png to _3.png: crumbs that rise off broken stone. particle/flicker_mote.png: a white pixel that
  the game colours.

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
CYAN, RED, YELLOW = hexc(0x46E2F5), hexc(0xFF4A6A), hexc(0xFFD85E)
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


def stone(name, low, high):
    """A vanilla texture in the Ruins' greys: its darkest pixels in shade {@code low}, its lightest in {@code high}."""
    rows = vanilla(name)
    lights = sorted(luma(px) for row in rows for px in row)
    dark, light = lights[4], lights[-5]
    out = []
    for row in rows:
        shades = [low + (luma(px) - dark) / max(1.0, light - dark) * (high - low) for px in row]
        out.append([GREY[max(0, min(7, round(s)))] for s in shades])
    return out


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


def groove(end):
    """Where the light of Seamlit Fallstone lies: a line down its side, a square at its ends."""
    rows = stone('deepslate_tiles' if end else 'quartz_pillar_side', 1, 4)
    light = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            off = max(abs(x - 7.5), abs(y - 7.5)) if end else abs(x - 7.5)
            if off < 3:
                rows[y][x] = GREY[0]
            if off < 2:
                glow = 255 if off < 1 else 190
                light[y][x] = (glow, glow, glow, 255)
    return rows, light


def glyph(rng):
    """A square letter of one line that turns, 8 pixels wide, as on a seal."""
    size = 5
    cells = set()
    x, y = rng.randrange(size), rng.randrange(size)
    cells.add((x, y))
    for _ in range(9):
        dx, dy = rng.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
        for _ in range(rng.choice((2, 2, 4))):
            nx, ny = x + dx, y + dy
            if not (0 <= nx < size and 0 <= ny < size):
                break
            x, y = nx, ny
            cells.add((x, y))
    return cells


def glyphs():
    sheet = [[CLEAR] * 64 for _ in range(64)]
    rng = random.Random(80)
    for i in range(16):
        cells = glyph(rng)
        while not 9 <= len(cells) <= 17:
            cells = glyph(rng)
        left, top = i % 4 * 16 + 3, i // 4 * 16 + 3
        for x, y in cells:
            for a in range(2):
                for b in range(2):
                    sheet[top + 2 * y + b][left + 2 * x + a] = (255, 255, 255, 255)
    return sheet


def voidglass(edges):
    rng = random.Random(7)
    rows = [[VOID[0] if (x * 7 + y * 3 + x * y) % 11 else VOID[1] for x in range(16)] for y in range(16)]
    for colour in STREAKS + [(255, 255, 255, 255)]:
        rows[rng.randrange(2, 14)][rng.randrange(2, 14)] = colour
    x, y = 10, 5
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        rows[y + dy][x + dx] = STREAKS[2]
    if not edges:
        return rows
    for i in range(16):
        rows[0][i] = rows[i][0] = CYAN
        rows[15][i] = rows[i][15] = RED
    for i in range(1, 15):
        if i % 5:
            rows[1][i] = YELLOW if i % 3 else rows[1][i]
    return rows


def grey(rows, low=95, high=255):
    """Greys only, stretched from {@code low} to {@code high}, for the game to colour."""
    lights = [luma(px) for row in rows for px in row if px[3]]
    dark, light = min(lights), max(lights)
    return [[CLEAR if not px[3] else (round(low + (luma(px) - dark) / max(1.0, light - dark) * (high - low)),) * 3 + (255,)
             for px in row] for row in rows]


def glitch(rows, seed, share=0.3):
    """Some rows shifted a pixel or two sideways."""
    rng = random.Random(seed)
    out = []
    for row in rows:
        by = rng.choice((-2, -1, 1, 2)) if rng.random() < share else 0
        out.append([row[(x - by) % 16] for x in range(16)])
    return out


def tips(rows, seed, share):
    """The plant without its tips, and only its tips: pixels with nothing over them, and some at random."""
    rng = random.Random(seed)
    base = [list(row) for row in rows]
    only = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if rows[y][x][3] and ((y == 0 or not rows[y - 1][x][3]) and rng.random() < share or rng.random() < 0.05):
                only[y][x] = (255, 255, 255, 255)
                base[y][x] = CLEAR
    return base, only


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


def turf_overlay():
    """What hangs over the sides: ragged columns, 3 to 6 pixels."""
    rng = random.Random(5)
    rows = [[CLEAR] * 16 for _ in range(16)]
    for x in range(16):
        deep = rng.choice((2, 3, 3, 4, 4, 6))
        for y in range(deep):
            light = 225 - y * 24 + rng.randrange(-14, 14)
            rows[y][x] = (light, light, light, 255)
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
    save('block/fallstone_tiles', stone('deepslate_tiles', 1, 5))
    save('block/fallstone_pillar', stone('quartz_pillar_side', 2, 6))
    save('block/fallstone_pillar_top', stone('quartz_pillar_top', 2, 6))
    save('block/chiseled_fallstone', chiseled())
    for end in (False, True):
        rows, light = groove(end)
        save('block/seamlit_fallstone' + '_top' * end, rows)
        save('block/seam' + '_end' * end, light)
    save('block/glyphs', glyphs())
    save('block/voidglass', voidglass(False))
    save('block/voidglass_item', voidglass(True))
    save('block/upwell', upwell(False))
    save('block/upwell_top', upwell(True))
    save('block/flickerturf_top', glitch(grey(vanilla('grass_block_top'), 70, 255), 3, 0.5))
    save('block/flickerturf_side', turf_overlay())
    for name, source, seed, share in (('flickergrass', 'short_grass', 21, 0.5),
                                      ('tall_flickergrass_bottom', 'tall_grass_bottom', 22, 0.0),
                                      ('tall_flickergrass_top', 'tall_grass_top', 23, 0.7),
                                      ('risevine_plant', 'twisting_vines_plant', 24, 0.1),
                                      ('risevine', 'twisting_vines', 25, 0.9)):
        base, only = tips(glitch(grey(vanilla(source)), seed), seed, share)
        save('block/' + name, base)
        save('block/' + name + '_tips', only)
    for i, colour in enumerate((GREY[3], GREY[5], GREY[6], CYAN)):
        save('particle/fallstone_bit_%d' % i, [[colour] * 4 for _ in range(4)])
    save('particle/flicker_mote', [[(255, 255, 255, 255)] * 4 for _ in range(4)])


main()
