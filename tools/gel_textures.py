"""Placeholder textures for Gel Cubes, in the gloam palette (palettes/gloam.gpl):

- textures/item/slime_sheet.png: Create's copper sheet, recoloured to gloam.
- textures/block/gel_cube_skin.png: the see-through slime skin of a Gel Cube, from the vanilla slime's outer face.

The Gel Cube's copper edges use Create's copper casing as it is. It skips a texture that is already there (it may have
been repainted). Run: python3 -I tools/gel_textures.py"""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from block_preview import Assets, gradle_jars  # noqa: E402
from cloning_textures import GLOAM  # noqa: E402
from drone_textures import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

PROJECT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ROOT = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures')


def read(assets, path):
    w, h, rows = decode(assets.read(path))
    return rows


def recolour(rows, alpha=None):
    """Each shade onto the gloam ramp, darkest to darkest, keeping the transparent pixels."""
    lum = lambda p: 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]
    shades = sorted({round(lum(p)) for row in rows for p in row if p[3] > 0})
    pick = {s: GLOAM[round(i * (len(GLOAM) - 1) / max(1, len(shades) - 1))] for i, s in enumerate(shades)}
    return [[p if p[3] == 0 else hexc(pick[round(lum(p))], alpha or p[3]) for p in row] for row in rows]


def slime_sheet(assets):
    return recolour(read(assets, 'create/textures/item/copper_sheet.png'))


def skin(assets):
    """The slime's outer front face (8x8 at 8,8 of its 64x32 texture), twice as big, see-through."""
    rows = read(assets, 'minecraft/textures/entity/slime/slime.png')
    face = [row[8:16] for row in rows[8:16]]
    big = [[face[y // 2][x // 2] for x in range(16)] for y in range(16)]
    out = recolour(big, 150)
    # a lighter rim, so the cube's shape reads against what is inside
    for y in range(16):
        for x in range(16):
            if min(x, y, 15 - x, 15 - y) == 0:
                out[y][x] = hexc(GLOAM[5], 190)
    return out


def main():
    assets = Assets(PROJECT, [os.path.join(PROJECT, 'src', 'main', 'resources', 'assets')], gradle_jars(PROJECT))
    for path, make in ((os.path.join(ROOT, 'item', 'slime_sheet.png'), slime_sheet),
                       (os.path.join(ROOT, 'block', 'gel_cube_skin.png'), skin)):
        if os.path.exists(path):
            print('kept', path)
            continue
        png(path, make(assets))
        print('wrote', path)


if __name__ == '__main__':
    main()
