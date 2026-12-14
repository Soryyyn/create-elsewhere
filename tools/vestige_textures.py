"""Placeholder textures for the End blocks, recoloured from vanilla's by brightness rank (the darkest pixels take
the darkest shade, and so on):

- Vestige, the ruin stone, onto the stone ramp of palettes/vestige.gpl: vestige_block.png from purpur,
  vestige_pillar_side.png and vestige_pillar_top.png from purpur pillar, vestige_bricks.png from End stone bricks,
  cracked_vestige_bricks.png from cracked stone bricks. carved_vestige.png from chiseled stone bricks, its carved
  ring (the darkest pixels inside the border) in Gloam's sky streak 8BDCF7.
- Umbra Grass onto the grass ramp of palettes/vestige.gpl: umbra_grass.png (top) from crimson nylium,
  umbra_grass_side.png the End stone with the nylium side's edge on top.
- gloam_stained_end_stone.png: End stone with blots of Gloam's dark ramp (palettes/gloam.gpl) soaked into it.

Reads them from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already there (it may
have been repainted) unless --force. Run: python3 -I tools/vestige_textures.py [--force] [--jar client.jar]"""
import argparse
import os
import random
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from drone_textures import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures', 'block')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
# palettes/vestige.gpl, dark -> light: the stone, then the grass
STONE = [0x161B1E, 0x272F32, 0x41494D, 0x5E6762, 0x7C857F]
GRASS = [0x33394A, 0x3E5862, 0x4F757F, 0x5E8A93, 0x76A3AE, 0x93BCCB]
GLOW = 0x8BDCF7
# palettes/gloam.gpl: the dark ramp
GLOAM = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B]


def luma(px):
    r, g, b, _ = px
    return 0.299 * r + 0.587 * g + 0.114 * b


def by_rank(rows, ramp, keep=lambda x, y, px: False):
    """Every pixel not kept onto the ramp by its brightness rank among the others."""
    values = sorted(luma(px) for y, row in enumerate(rows) for x, px in enumerate(row) if not keep(x, y, px))
    n = len(values)
    cuts = [values[min(n - 1, n * (i + 1) // len(ramp))] for i in range(len(ramp) - 1)]
    return [[px if keep(x, y, px) else hexc(ramp[sum(1 for c in cuts if luma(px) > c)], px[3])
             for x, px in enumerate(row)] for y, row in enumerate(rows)]


def carved(rows):
    """The chiseled bricks in stone, the darkest tenth inside the border (the carved ring) glowing."""
    stone = by_rank(rows, STONE)
    inner = sorted(luma(px) for y, row in enumerate(rows) for x, px in enumerate(row) if 2 <= x <= 13 and 2 <= y <= 13)
    cut = inner[len(inner) // 10]
    for y in range(2, 14):
        for x in range(2, 14):
            if luma(rows[y][x]) <= cut:
                stone[y][x] = hexc(GLOW)
    return stone


def grass_side(nylium_side, netherrack, end_stone):
    """The End stone with the nylium's edge in grass: the pixels where the nylium side differs from netherrack,
    joined to its top row."""
    edge, todo = set(), [(x, 0) for x in range(16)]
    while todo:
        x, y = todo.pop()
        if (x, y) in edge or not (0 <= x < 16 and 0 <= y < 16) or nylium_side[y][x] == netherrack[y][x]:
            continue
        edge.add((x, y))
        todo += [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
    grass = by_rank(nylium_side, GRASS, keep=lambda x, y, px: (x, y) not in edge)
    return [[grass[y][x] if (x, y) in edge else end_stone[y][x] for x in range(16)] for y in range(16)]


def stained(end_stone):
    """End stone with a few blots of Gloam soaked in, darker in the middle, wrapping round the edges."""
    rnd = random.Random(7)
    img = [list(row) for row in end_stone]
    shades = sorted(luma(px) for row in end_stone for px in row)
    for _ in range(4):
        cx, cy, r = rnd.randrange(16), rnd.randrange(16), rnd.uniform(2.0, 3.4)
        for y in range(16):
            for x in range(16):
                dx = min(abs(x - cx), 16 - abs(x - cx))
                dy = min(abs(y - cy), 16 - abs(y - cy))
                d = (dx * dx + dy * dy) ** 0.5 + rnd.uniform(-0.6, 0.6)
                if d < r:
                    rank = shades.index(luma(end_stone[y][x])) / len(shades)
                    deep = 1 - d / r
                    img[y][x] = hexc(GLOAM[max(0, min(4, round(rank * 3 + 2 - deep * 2)))])
    return img


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as jar:
        def vanilla(name):
            return decode(jar.read('assets/minecraft/textures/block/' + name + '.png'))[2]

        textures = {
            'vestige_block': lambda: by_rank(vanilla('purpur_block'), STONE),
            'vestige_pillar_side': lambda: by_rank(vanilla('purpur_pillar_side'), STONE),
            'vestige_pillar_top': lambda: by_rank(vanilla('purpur_pillar_top'), STONE),
            'vestige_bricks': lambda: by_rank(vanilla('end_stone_bricks'), STONE),
            'cracked_vestige_bricks': lambda: by_rank(vanilla('cracked_stone_bricks'), STONE),
            'carved_vestige': lambda: carved(vanilla('chiseled_stone_bricks')),
            'umbra_grass': lambda: by_rank(vanilla('crimson_nylium'), GRASS),
            'umbra_grass_side': lambda: grass_side(vanilla('crimson_nylium_side'), vanilla('netherrack'),
                                                      vanilla('end_stone')),
            'gloam_stained_end_stone': lambda: stained(vanilla('end_stone')),
        }
        for name, make in textures.items():
            out = os.path.join(ROOT, name + '.png')
            if os.path.exists(out) and not args.force:
                print('kept', out)
                continue
            png(out, make())
            print('wrote', out)


if __name__ == '__main__':
    main()
