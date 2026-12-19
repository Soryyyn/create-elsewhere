"""Placeholder textures for the three End biomes, in palettes/end.gpl. Each has a stone and a turf in a colour that vanilla
has no stairs, slabs or walls of:

- The Ruins: Fallstone in ink blue, from tuff and End stone bricks, and Flickerturf in teal.
- The Spires: Spirestone in plum, from dripstone and mud bricks, and Duskturf in periwinkle.
- The Steps: Stepstone in pistachio, from smooth basalt and stone bricks, and Deepturf in forest green.

Vanilla's textures get their brightness mapped onto a ramp. Bricks also come with cracks drawn in, and the chiseled stones
have a cogwheel, a rising drop and a hexagon cut into them. The grass is vanilla's with tips in a colour of its own. The
Upwell is Fallstone with glowing cracks; its top is a spiral. The Gloamthorn is pointed dripstone.
The Cairn is made of Stepstone with moss on it and a coral light.

Reads vanilla's textures from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already
there (it may have been repainted) unless --force. Run: python3 -I tools/end_textures.py [--force] [--jar client.jar]"""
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
INK = [hexc(c) for c in (0x141B33, 0x1B2744, 0x233556, 0x2D4468, 0x3A567B, 0x4C6B8E, 0x6684A3, 0x869FB8)]
PLUM = [hexc(c) for c in (0x2A1233, 0x391A45, 0x4B2458, 0x5E306A, 0x733E7C, 0x8A508E, 0xA368A1, 0xBC86B5)]
PISTACHIO = [hexc(c) for c in (0x346841, 0x417D4A, 0x519154, 0x66A560, 0x7EB96F, 0x98CC83, 0xB4DE9B, 0xCFF0B6)]
VOID = [hexc(c) for c in (0x0F0C18, 0x151026, 0x1B1433, 0x231747)]
GLOAM = [hexc(c) for c in (0x2B195B, 0x3D2482, 0x52309E, 0x6A48C4)]
TEAL = [hexc(c) for c in (0x1B3F73, 0x1A638F, 0x1787A8, 0x1FA5A0, 0x4CCBB0)]
PERIWINKLE = [hexc(c) for c in (0x5A58A8, 0x7272C4, 0x8C90DC, 0xA5AEEC, 0xC2CDF7)]
FOREST = [hexc(c) for c in (0x0B2819, 0x133922, 0x1F4C2B, 0x326236, 0x518046)]
PINK = [hexc(c) for c in (0x7A1F5C, 0xB0307A, 0xE0489E, 0xF47DB8, 0xFFC0DA)]
APRICOT = [hexc(c) for c in (0x9A4A3A, 0xC96F42, 0xEE9A55, 0xF9BE7C, 0xFFE3B4)]
AMBER = [hexc(c) for c in (0x9C4A1A, 0xD07A1C, 0xF2A92E, 0xFCCF55, 0xFFEFA0)]
ROSE = [hexc(c) for c in (0x7D2A4A, 0xB5466A, 0xE0708F, 0xF3A0B2, 0xFFD3D8)]
CORAL = [hexc(c) for c in (0x86263A, 0xC23F45, 0xF06B57, 0xFA9A7C, 0xFFCDB0)]
LILAC = [hexc(c) for c in (0x5B3C8C, 0x8460B8, 0xAE8ADD, 0xCDB0F0, 0xEADCFF)]
STREAKS = [hexc(c) for c in (0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B)]
CLEAR = (0, 0, 0, 0)

args = None
jar = None


def vanilla(name, kind='block'):
    rows = decode(jar.read('assets/minecraft/textures/%s/%s.png' % (kind, name)))[2]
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
    few = min(4, (len(lights) - 1) // 2)
    dark, light = lights[few], lights[-1 - few]
    shade = lambda px: low + (luma(px) - dark) / max(1.0, light - dark) * (high - low)
    return [[ramp[max(0, min(len(ramp) - 1, round(shade(px))))] if px[3] else CLEAR for px in row] for row in rows]


def cracked(rows, ramp):
    """Cracks from edge to edge, a light pixel under each dark one here and there."""
    rows = [list(row) for row in rows]
    rng = random.Random(11)
    for x, y, steps in ((2, 0, 11), (15, 5, 8), (6, 15, 6), (11, 9, 5)):
        dx = 1 if x < 8 else -1
        dy = -1 if y > 12 else 1
        for _ in range(steps):
            if 0 <= x < 16 and 0 <= y < 16:
                rows[y][x] = ramp[0]
                if y < 15 and rng.random() < 0.5:
                    rows[y + 1][x] = ramp[5]
            if rng.random() < 0.6:
                x += dx
            else:
                y += dy
    return rows


def cogwheel(px, py):
    far = math.hypot(px, py)
    return far < 1.6 or 2.6 <= far < 4.6 or 4.6 <= far < 5.4 and math.cos(8 * math.atan2(py, px)) > 0.1


def drop(px, py):
    """Its point is down: it falls up."""
    return math.hypot(px, py + 1.2) < 3.1 and not math.hypot(px, py + 1.2) < 1.2 or 1 < py < 5.5 and abs(px) < (5.8 - py) * 0.55


def hexagon(px, py):
    far = max(abs(px), abs(px) * 0.5 + abs(py) * 0.87)
    return 3.7 <= far < 5.3 or far < 1.8


def chiseled(ramp, cut):
    """A shape cut into a framed stone."""
    rows = [[ramp[3]] * 16 for _ in range(16)]
    for i in range(16):
        rows[0][i] = rows[i][0] = ramp[5]
        rows[15][i] = rows[i][15] = ramp[1]
    rows[0][15] = rows[15][0] = ramp[3]
    inside = lambda x, y: 0 < x < 15 and 0 < y < 15 and cut(x - 7.5, y - 7.5)
    for y in range(1, 15):
        for x in range(1, 15):
            if inside(x, y):
                rows[y][x] = ramp[1 if inside(x, y - 1) else 0]
            elif inside(x, y - 1):
                rows[y][x] = ramp[5]
    return rows


def glitch(rows, seed, share=0.3):
    """Some rows shifted a pixel or two sideways."""
    rng = random.Random(seed)
    out = []
    for row in rows:
        by = rng.choice((-2, -1, 1, 2)) if rng.random() < share else 0
        out.append([row[(x - by) % 16] for x in range(16)])
    return out


def tipped(rows, colour, seed, share):
    """Coloured where nothing is over a pixel, here and there."""
    rng = random.Random(seed)
    return [[colour if px[3] and (y == 0 or not rows[y - 1][x][3]) and rng.random() < share else px
             for x, px in enumerate(row)] for y, row in enumerate(rows)]


def upwell(top):
    rows = mapped(vanilla('tuff'), INK, 1, 4)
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
                    rows[y][x] = INK[0]
            elif abs(x - 7.5 - 2.6 * math.sin(y * 0.9)) < 0.8 and y < 12 or abs(x - 3 - y * 0.35) < 0.5 and y < 8:
                rows[y][x] = STREAKS[2] if y < 5 else STREAKS[0] if y < 9 else VOID[3]
    return rows


def gloamthorn():
    """Pointed dripstone in plum at its foot and Gloam's violets at its tip, with a few streaks running up it."""
    tip = vanilla('pointed_dripstone_up_tip')
    plum, gloam = mapped(tip, PLUM, 1, 5), mapped(tip, VOID + GLOAM, 2, 7)
    rng = random.Random(4)
    first = next(y for y in range(16) if any(px[3] for px in tip[y]))
    rows = []
    for y in range(16):
        share = 1 - (y - first) / 10
        rows.append([CLEAR if not tip[y][x][3] else gloam[y][x] if rng.random() < share else plum[y][x] for x in range(16)])
    for y in (first, first + 1):
        rows[y] = [STREAKS[0 if y == first else 2] if px[3] else CLEAR for px in rows[y]]
    return rows


# has to match the boxes in CairnModel: texture offset, then width, height and depth
CAIRN_STONES = ((0, 0, 12, 5, 11), (0, 16, 9, 4, 9), (0, 29, 7, 4, 6), (26, 29, 5, 3, 4), (46, 0, 2, 2, 2))


def cairn(glow=False):
    rows = [[CLEAR] * 64 for _ in range(64)]
    light = [(x, y) for y in range(16, 22) for x in range(36, 48)]
    for x, y in light:
        rows[y][x] = CORAL[4 if (x + y) % 3 else 3]
    if glow:
        return rows
    stone = mapped(vanilla('smooth_basalt'), PISTACHIO, 1, 6)
    rng = random.Random(6)
    for left, up, w, h, d in CAIRN_STONES:
        for y in range(d + h):
            for x in range(2 * (w + d)):
                side = y >= d
                if not side and not d <= x < d + 2 * w:
                    continue
                px = stone[(y * 3 + up) % 16][(x + left) % 16]
                shade = PISTACHIO.index(px)
                if side:
                    shade += 1 if y == d else -2 if y == d + h - 1 else 0
                    corners = (0, d - 1, d, d + w - 1, d + w, 2 * d + w - 1, 2 * d + w, 2 * (d + w) - 1)
                    shade -= x in corners and rng.random() < 0.6
                elif x >= d + w:
                    shade -= 2
                rows[up + y][left + x] = PISTACHIO[max(0, min(7, shade))]
                top = not side and x < d + w
                if w > 5 and (top and rng.random() < 0.45 or side and y == d and rng.random() < 0.4):
                    rows[up + y][left + x] = FOREST[rng.choice((1, 2, 2, 3))]
    return rows


def cairnlight():
    """A bead of light with chips of Stepstone floating round it."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            far = math.hypot(x - 7.5, y - 7.5)
            if far < 4.3:
                rows[y][x] = CORAL[0 if far > 3.6 else 1 if far > 3 and x + y > 14 else 2 if far > 2.6 else 3 if x + y > 13 else 4]
    for x, y, w, h in ((1, 4, 3, 2), (12, 2, 2, 2), (13, 8, 2, 3), (2, 11, 2, 2), (9, 13, 3, 2), (6, 1, 2, 1)):
        for dy in range(h):
            for dx in range(w):
                rows[y + dy][x + dx] = PISTACHIO[5 - dy * 2 - (dx == w - 1)]
    return rows


def cairn_egg():
    egg = mapped(vanilla('silverfish_spawn_egg', 'item'), PISTACHIO, 0, 7)
    for x, y in ((6, 7), (9, 7), (7, 8), (8, 8), (7, 7), (8, 7)):
        egg[y][x] = CORAL[4 if y == 7 and x in (7, 8) else 3]
    return egg


def flower(rows, blossom, green):
    """What is green in it in one ramp, all else in another."""
    is_green = lambda px: px[3] and px[1] > px[0] and px[1] > px[2]
    part = lambda wanted: [[px if px[3] and bool(is_green(px)) == wanted else CLEAR for px in row] for row in rows]
    leaves, petals = (mapped(part(wanted), ramp, 0, len(ramp) - 1) if any(px[3] for row in part(wanted) for px in row) else part(wanted)
                      for wanted, ramp in ((True, green), (False, blossom)))
    return [[a if a[3] else b for a, b in zip(*pair)] for pair in zip(leaves, petals)]


def speckled(rows, specks, seed):
    """With some spots in a second colour, where there is something."""
    rng = random.Random(seed)
    for _ in range(7):
        x, y = rng.randrange(16), rng.randrange(16)
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            row, at = rows[(y + dy) % 16], (x + dx) % 16
            if row[at][3]:
                row[at] = specks[3 - dx - dy]
    return rows


def turf_side(stone, ramp):
    """Turf hangs over the stone in ragged columns, 3 to 6 pixels."""
    rng = random.Random(5)
    rows = [list(row) for row in stone]
    for x in range(16):
        for y in range(rng.choice((2, 3, 3, 4, 4, 6))):
            rows[y][x] = ramp[max(0, 3 - (y + rng.randrange(2)) // 2)]
    return rows


class Source:
    """A vanilla texture, and the shades of a ramp it spans."""

    def __init__(self, name, low, high):
        self.name, self.low, self.high = name, low, high

    def on(self, ramp):
        return mapped(vanilla(self.name), ramp, self.low, self.high)


def land(seed, stone, ramp, plain, bricks, pillar, pillar_top, cut, plant, green, light, blossom, bell, leaves):
    """All textures of one biome: its stone in a ramp, its turf and grass in another, and two more for its blossoms."""
    plain, bricks = plain.on(ramp), bricks.on(ramp)
    save('block/' + stone, plain)
    save('block/%s_bricks' % stone, bricks)
    save('block/cracked_%s_bricks' % stone, cracked(bricks, ramp))
    save('block/%s_pillar' % stone, pillar.on(ramp))
    save('block/%s_pillar_top' % stone, pillar_top.on(ramp))
    save('block/chiseled_' + stone, chiseled(ramp, cut))
    save('block/%sturf_top' % plant, glitch(mapped(vanilla('grass_block_top'), green, 0, 4), 3 + seed, 0.5))
    save('block/%sturf' % plant, turf_side(plain, green))
    save('block/%sgrass' % plant, tipped(glitch(mapped(vanilla('short_grass'), green, 1, 4), 21 + seed), light[2], 21 + seed, 0.5))
    save('block/%sbell' % plant, flower(vanilla(bell), light, green))
    save('block/%sleaves' % plant, speckled(mapped(vanilla(leaves), light, 0, 4), blossom, 41 + seed))
    save('block/%sbloom' % plant, speckled(mapped(vanilla('shroomlight'), light, 1, 4), blossom, 31 + seed))
    save('block/%spetals' % plant, flower(vanilla('pink_petals'), blossom[:4], green))
    save('block/%spetals_stem' % plant, mapped(vanilla('pink_petals_stem'), green, 1, 4))
    save('item/%spetals' % plant, flower(vanilla('pink_petals', 'item'), blossom[:4], green))


def main():
    global args, jar
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    jar = zipfile.ZipFile(args.jar)
    land(0, stone='fallstone', ramp=INK, plain=Source('tuff', 1, 4), bricks=Source('end_stone_bricks', 0, 5),
         pillar=Source('quartz_pillar_side', 1, 5), pillar_top=Source('quartz_pillar_top', 1, 5), cut=cogwheel,
         plant='flicker', green=TEAL, light=PINK, blossom=APRICOT, bell='allium', leaves='cherry_leaves')
    land(1, stone='spirestone', ramp=PLUM, plain=Source('dripstone_block', 2, 6), bricks=Source('mud_bricks', 1, 6),
         pillar=Source('purpur_pillar_side', 2, 6), pillar_top=Source('purpur_pillar_top', 2, 6), cut=drop,
         plant='dusk', green=PERIWINKLE, light=AMBER, blossom=ROSE, bell='torchflower', leaves='pale_oak_leaves')
    land(2, stone='stepstone', ramp=PISTACHIO, plain=Source('smooth_basalt', 2, 6), bricks=Source('stone_bricks', 1, 6),
         pillar=Source('basalt_side', 2, 6), pillar_top=Source('basalt_top', 2, 6), cut=hexagon,
         plant='deep', green=FOREST, light=CORAL, blossom=LILAC, bell='open_eyeblossom', leaves='azalea_leaves')
    save('particle/bloom_mote', [[(255, 255, 255, 255)] * 2] * 2)
    save('block/upwell', upwell(False))
    save('block/upwell_top', upwell(True))
    save('block/gloamthorn', gloamthorn())
    save('entity/cairn', cairn())
    save('entity/cairn_glow', cairn(glow=True))
    save('item/cairnlight', cairnlight())
    save('item/cairn_spawn_egg', cairn_egg())


if __name__ == '__main__':
    main()
