"""Placeholder particles of the End's weather, and the speck that the particles of the pressure machines are too.

Only the glint of a Black Frost starts from a particle of vanilla's, read from the 26.3 client jar in the Gradle cache (or --jar). It
skips a texture that is already there (it may have been repainted) unless --force.
Run: python3 -B -I tools/weather_textures.py [--force] [--jar client.jar]"""
import argparse
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_read import decode  # noqa: E402
from png_write import hexc, png  # noqa: E402
from resources import ID, ROOT  # noqa: E402

JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
CLEAR = (0, 0, 0, 0)


def save(path, rows):
    full = os.path.join(ROOT, f'assets/{ID}/textures/{path}.png')
    if os.path.exists(full) and not args.force:
        print('kept', path)
    else:
        png(full, rows)


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def frost():
    """What is in the air of a Black Frost: specks, a flake now and then, and the flash of one that catches the light."""
    for i, glitter in enumerate((0, 1, 3)):
        vanilla = decode(jar.read(f'assets/minecraft/textures/particle/glitter_{glitter}.png'))[2]
        save(f'particle/frost_glint_{i}', [[hexc(0xD6F6FF if luma(px) > 200 else 0x8BDCF7, px[3]) if px[3] else CLEAR for px in row]
                                           for row in vanilla])
    colours = {'O': (0xFFFFFF, 255), '#': (0xD6F6FF, 235), '+': (0x8BDCF7, 210), '-': (0x63BBE0, 150), '.': None}
    for name, picture in (('frost_flake', ('...-....', '.+.#.+..', '..+#+...', '-##O##-.', '..+#+...', '.+.#.+..', '...-....', '........')),
                          ('frost_sparkle', ('....-...', '....+...', '...+#+..', '-+#O#+-.', '...+#+..', '....+...', '....-...', '........'))):
        save('particle/' + name, [[hexc(*colours[c]) if colours[c] else CLEAR for c in row] for row in picture])
    snow = {'W': (0xFFFFFF, 255), 'l': (0xE8F4FC, 255), 'b': (0xB2D0EA, 255), '.': None}
    for i, picture in enumerate((('b.l.b', '.lWl.', 'lWWWl', '.lWl.', 'b.l.b'),
                                 ('...b...', '.b.l.b.', '..lWl..', 'blWWWlb', '..lWl..', '.b.l.b.', '...b...'),
                                 ('..b..', '..l..', 'blWlb', '..l..', '..b..'), ('.l.', 'lWl', '.l.'), ('l.l', '.W.', 'l.l'))):
        margin = (8 - len(picture)) // 2
        rows = ['.' * 8] * margin + [('.' * margin + row).ljust(8, '.') for row in picture]
        save(f'particle/snow_{i}', [[hexc(*snow[c]) if snow[c] else CLEAR for c in row] for row in rows + ['.' * 8] * (8 - len(rows))])


def wind():
    # white and grey: WindChipParticle tints them
    grey = {'#': (0xFFFFFF, 255), '+': (0xC8C8C8, 255), '.': None}
    for i, picture in enumerate((('.##.', '###+', '#++.', '.+..'), ('##..', '###+', '.+++', '..+.'), ('.#..', '###.', '+##+', '.++.'))):
        save(f'particle/wind_chip_{i}', [[hexc(*grey[c]) if grey[c] else CLEAR for c in row] for row in picture])


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    jar = zipfile.ZipFile(args.jar)
    frost()
    wind()
    save('particle/speck', [[hexc(0xFFFFFF)] * 2] * 2)
