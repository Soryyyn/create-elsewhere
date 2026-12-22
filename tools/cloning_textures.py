"""The placeholder texture for cloning, in the Unstable Matter palette (palettes/unstable_matter.gpl):

- textures/entity/unstable_copy.png: the dark Unstable Matter an unstable copy is drawn in, nearly opaque, with specks of colour, a 6x6 tile the game repeats over
  any mob's model.

It skips a texture that is already there (it may have been repainted) unless --force.
Run: python3 -I tools/cloning_textures.py [--force]"""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import hexc, png  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures')
# palettes/unstable_matter.gpl: the dark ramp and the lighter violets, dark -> light, then the streaks (pink, mint, sky, peach)
UNSTABLE_MATTER = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4]
STREAKS = [0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B]


def unstable_copy():
    """A 6x6 tile; the game repeats it over a texture the size of each mob's own (UnstableCopyTextures)."""
    # dark Unstable Matter, nearly opaque, mostly its darkest shades, with two specks of streak colour (s = sky, p = pink) like
    # the stars in it: the digits are the shades in UNSTABLE_MATTER
    tile = ['101210',
            '01s501',
            '120102',
            '061010',
            '10120p',
            '201051']
    colour = {c: UNSTABLE_MATTER[int(c)] for c in '01256'}
    colour.update(s=STREAKS[2], p=STREAKS[0])
    alpha = {'0': 235, '1': 230, '2': 225, '5': 220, '6': 220, 's': 255, 'p': 255}
    return [[hexc(colour[c], alpha[c]) for c in row] for row in tile]


def main():
    force = '--force' in sys.argv
    for path, make in ((os.path.join(ROOT, 'entity', 'unstable_copy.png'), unstable_copy),):
        if os.path.exists(path) and not force:
            print('kept', path)
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
