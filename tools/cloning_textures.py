"""Placeholder textures for cloning, in the gloam palette (palettes/gloam.gpl):

- textures/block/cloning_chamber.png: a spawner-like cage (cut out between the bars, so the growing copy shows) in
  a brass frame.
- textures/entity/gloam_copy.png: the see-through gloam a gloam copy is drawn in, a 6x6 tile the game repeats over
  any mob's model.

It skips a texture that is already there (it may have been repainted). Run: python3 -I tools/cloning_textures.py"""
import os
import random
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from drone_textures import BRASS, hexc, png  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures')
# dark -> light (palettes/gloam.gpl)
GLOAM = [0x2B6A4A, 0x438950, 0x5BA755, 0x69B66B, 0x76C481, 0xA7DAB6, 0xC5ECD9]
CLEAR = (0, 0, 0, 0)
BAR = [hexc(0x2C2F3A), hexc(0x4F5563), hexc(0x7D8490)]


def chamber():
    img = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                img[y][x] = BRASS[0] if x == 15 or y == 15 else BRASS[1]
            elif edge == 1:
                img[y][x] = BRASS[3] if x == 1 or y == 1 else BRASS[2]
            elif x in (5, 10) or y in (5, 10):
                # the bars, with a gloam-green glint where they cross
                cross = x in (5, 10) and y in (5, 10)
                img[y][x] = hexc(GLOAM[5]) if cross else BAR[2] if x < 8 and y < 8 else BAR[1]
    return img


def gloam_copy():
    """A 6x6 tile; the game repeats it over a texture the size of each mob's own (GloamCopyTextures)."""
    # shades of the gloam palette and their alpha: the see-through gloam, a bubble (light ring, bright glint) in it
    tile = ['223212',
            '255232',
            '356522',
            '255223',
            '222242',
            '123222']
    alpha = {1: 175, 2: 175, 3: 175, 4: 185, 5: 200, 6: 230}
    return [[hexc(GLOAM[int(c)], alpha[int(c)]) for c in row] for row in tile]


def main():
    for path, make in ((os.path.join(ROOT, 'block', 'cloning_chamber.png'), chamber),
                       (os.path.join(ROOT, 'entity', 'gloam_copy.png'), gloam_copy)):
        if os.path.exists(path):
            print('kept', path)
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
