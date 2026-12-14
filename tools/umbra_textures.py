"""Placeholder textures for the Umbra wood set, recoloured from vanilla's poplar set onto the Umbra ramps of
palettes/vestige.gpl, so Umbra looks like poplar, only darker:

- poplar's dark brown bark onto the bark ramp, its pale wood onto the wood ramp: each by brightness rank among all of
  that set's colours, so one poplar colour becomes the same Umbra colour in every texture;
- the red leaves (umbra_leaves.png, with its mipmap .mcmeta) and the sapling's orange leaves onto four shades of the
  Umbra Grass ramp around 5E8A93, ranked within the texture;
- chains and other grey or blue pixels (the hanging sign's) are kept.

Writes textures/block/ (log, log top, stripped log and top, planks, door top and bottom, trapdoor, sign, hanging sign,
shelf, leaves, sapling), textures/item/ (door, sign, hanging sign) and the edit screens' textures/gui/signs/umbra.png and
textures/gui/hanging_signs/umbra.png. Reads them from the 26.3 client jar in the Gradle cache (or --jar). It skips a
texture that is already there (it may have been repainted) unless --force.
Run: python3 -I tools/umbra_textures.py [--force] [--jar client.jar]"""
import argparse
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from drone_textures import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
# palettes/vestige.gpl, dark -> light
BARK = [0x0F0B15, 0x161019, 0x1D1522, 0x231B2B, 0x292334, 0x2F2C3E]
WOOD = [0x2A2130, 0x302838, 0x362F41, 0x3D384A, 0x444254, 0x4D4D5E, 0x585A69]
LEAVES = [0x3E5862, 0x4F757F, 0x5E8A93, 0x76A3AE]
# poplar's bark; every other warm colour of the set is its wood
POPLAR_BARK = {0x382C1F, 0x42302A, 0x473626, 0x4B3B2E, 0x56402A, 0x59432B, 0x5D492D, 0x645132}
# Umbra texture <- poplar texture, both under textures/
TEXTURES = {
    'block/umbra_log': 'block/poplar_log',
    'block/umbra_log_top': 'block/poplar_log_top',
    'block/stripped_umbra_log': 'block/stripped_poplar_log',
    'block/stripped_umbra_log_top': 'block/stripped_poplar_log_top',
    'block/umbra_planks': 'block/poplar_planks',
    'block/umbra_door_top': 'block/poplar_door_top',
    'block/umbra_door_bottom': 'block/poplar_door_bottom',
    'block/umbra_trapdoor': 'block/poplar_trapdoor',
    'block/umbra_sign': 'block/poplar_sign',
    'block/umbra_hanging_sign': 'block/poplar_hanging_sign',
    'block/umbra_shelf': 'block/poplar_shelf',
    'block/umbra_leaves': 'block/red_poplar_leaves',
    'block/umbra_sapling': 'block/poplar_sapling',
    'item/umbra_door': 'item/poplar_door',
    'item/umbra_sign': 'item/poplar_sign',
    'item/umbra_hanging_sign': 'item/poplar_hanging_sign',
    'gui/signs/umbra': 'gui/signs/poplar',
    'gui/hanging_signs/umbra': 'gui/hanging_signs/poplar',
}


def luma(rgb):
    return 0.299 * (rgb >> 16) + 0.587 * ((rgb >> 8) & 255) + 0.114 * (rgb & 255)


def rgb(px):
    return (px[0] << 16) | (px[1] << 8) | px[2]


def kind(px):
    """'keep' (transparent, grey or blue), 'leaf' (red to orange), 'bark' or 'wood'."""
    r, g, b, a = px
    if a == 0 or b >= r:
        return 'keep'
    if r - g > 40:
        return 'leaf'
    return 'bark' if rgb(px) in POPLAR_BARK else 'wood'


def ranked(colours, ramp):
    """Each colour onto the ramp by its brightness rank among the colours."""
    order = sorted(colours, key=luma)
    return {c: ramp[i * len(ramp) // len(order)] for i, c in enumerate(order)}


def recolour(rows, bark, wood):
    leaves = ranked({rgb(px) for row in rows for px in row if kind(px) == 'leaf'} or {0}, LEAVES)
    maps = {'bark': bark, 'wood': wood, 'leaf': leaves}
    return [[px if kind(px) == 'keep' else hexc(maps[kind(px)][rgb(px)], px[3]) for px in row] for row in rows]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as jar:
        sources = {name: decode(jar.read('assets/minecraft/textures/' + name + '.png'))[2]
                   for name in TEXTURES.values()}
        leaves_meta = jar.read('assets/minecraft/textures/block/red_poplar_leaves.png.mcmeta')
    every = [px for rows in sources.values() for row in rows for px in row]
    bark = ranked({rgb(px) for px in every if kind(px) == 'bark'}, BARK)
    wood = ranked({rgb(px) for px in every if kind(px) == 'wood'}, WOOD)
    for name, source in TEXTURES.items():
        out = os.path.join(ROOT, name + '.png')
        if os.path.exists(out) and not args.force:
            print('kept', out)
            continue
        png(out, recolour(sources[source], bark, wood))
        print('wrote', out)
    meta = os.path.join(ROOT, 'block', 'umbra_leaves.png.mcmeta')
    if not os.path.exists(meta) or args.force:
        with open(meta, 'wb') as f:
            f.write(leaves_meta)


if __name__ == '__main__':
    main()
