"""Placeholder textures for cloning, in the Gloam palette (palettes/gloam.gpl):

- textures/block/cloning_chamber.png: a spawner-like cage (cut out between the bars, so the growing copy shows) in
  a brass frame.
- textures/block/cloning_chamber_top.png: the same cage with the open end of Create's fluid pipe in its middle (read
  from Create Fly in the Gradle cache), where Gloam goes in.
- textures/entity/gloam_copy.png: the dark Gloam a Gloam copy is drawn in, nearly opaque, with specks of colour, a 6x6 tile the game repeats over
  any mob's model.

It skips a texture that is already there (it may have been repainted) unless --force.
Run: python3 -I tools/cloning_textures.py [--force]"""
import glob
import os
import random
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402
from png_write import hexc, png  # noqa: E402

CREATE = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/*/*/create-fly-*.jar')
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures')
# palettes/gloam.gpl: the dark ramp and the lighter violets, dark -> light, then the streaks (pink, mint, sky, peach)
GLOAM = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4]
STREAKS = [0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B]
CLEAR = (0, 0, 0, 0)
BRASS = [hexc(0x6A3A16), hexc(0x9A6A1E), hexc(0xE0B24A), hexc(0xF8DC86)]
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
                # the bars, with a pink Gloam glint where they cross
                cross = x in (5, 10) and y in (5, 10)
                img[y][x] = hexc(STREAKS[0]) if cross else BAR[2] if x < 8 and y < 8 else BAR[1]
    return img


def chamber_top():
    img = chamber()
    pipes = decode(zipfile.ZipFile(sorted(glob.glob(CREATE))[-1]).read('assets/create/textures/block/pipes.png'))
    pipes = pipes if isinstance(pipes, list) else pipes[-1]
    for y in range(10):
        for x in range(10):
            img[3 + y][3 + x] = tuple(pipes[22 + y][22 + x][:3]) + (255,)
    return img


def gloam_copy():
    """A 6x6 tile; the game repeats it over a texture the size of each mob's own (GloamCopyTextures)."""
    # dark Gloam, nearly opaque, mostly its darkest shades, with two specks of streak colour (s = sky, p = pink) like
    # the stars in it: the digits are the shades in GLOAM
    tile = ['101210',
            '01s501',
            '120102',
            '061010',
            '10120p',
            '201051']
    colour = {c: GLOAM[int(c)] for c in '01256'}
    colour.update(s=STREAKS[2], p=STREAKS[0])
    alpha = {'0': 235, '1': 230, '2': 225, '5': 220, '6': 220, 's': 255, 'p': 255}
    return [[hexc(colour[c], alpha[c]) for c in row] for row in tile]


def main():
    force = '--force' in sys.argv
    for path, make in ((os.path.join(ROOT, 'block', 'cloning_chamber.png'), chamber),
                       (os.path.join(ROOT, 'block', 'cloning_chamber_top.png'), chamber_top),
                       (os.path.join(ROOT, 'entity', 'gloam_copy.png'), gloam_copy)):
        if os.path.exists(path) and not force:
            print('kept', path)
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
