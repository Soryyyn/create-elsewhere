"""Writes the textures of the specks, drips and arcs of Unstable Matter and which of them each particle shows, in the colours of
palettes/unstable_matter.gpl. A speck is a crumb of the fluid: dark violet, lit from the top left; now and then one is a single spot
of the colours that drift through it. Drips and arcs are dark with a violet edge, and carry a spot of colour or two.
Textures that are already there are kept, they may have been painted since; --force writes them anyway. Each has an .aseprite file to paint it in.
Run: python3 -B tools/matter_particles.py [--force]"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import aseprite  # noqa: E402
from png_write import hexc, png  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'create_elsewhere')
CRUMBS = [(0x6A48C4, 0x3D2482, 0x3D2482, 0x1B1433), (0x52309E, 0x341E6F, 0x231747, 0x0F0C18),
          (0x6A48C4, 0x6A48C4, 0x341E6F, 0x2B195B), (0x52309E, 0x2B195B, 0x341E6F, 0x151026)]
SPOTS = {'pink': 0xF773DB, 'mint': 0x81F7B0, 'cyan': 0x8BDCF7, 'peach': 0xF3AF7B}
CORE, EDGE = (0x2B195B, 0x1B1433, 0x231747, 0x151026), 0x52309E


def quarters(colours):
    return [[hexc(colours[y // 2 * 2 + x // 2]) for x in range(4)] for y in range(4)]


def texture(name, colours):
    path = os.path.join(ASSETS, 'textures', 'particle', name)
    if os.path.exists(path + '.png') and '--force' not in sys.argv:
        print('kept', name)
        return
    png(path + '.png', quarters(colours))
    aseprite.write(path)


def particle(name, textures):
    with open(os.path.join(ASSETS, 'particles', name + '.json'), 'w') as f:
        json.dump({'textures': ['create_elsewhere:' + texture for texture in textures]}, f, indent=2)
        f.write('\n')


def main():
    crumbs = [f'unstable_matter_crumb_{i}' for i in range(len(CRUMBS))]
    spots = [f'unstable_matter_spot_{colour}' for colour in SPOTS]
    for name, colours in zip(crumbs, CRUMBS):
        texture(name, colours)
    for name, colour in zip(spots, SPOTS.values()):
        texture(name, [colour] * 4)
    texture('unstable_matter_core', CORE)
    texture('unstable_matter_edge', [EDGE] * 4)
    # the game picks one at random, so a name more often means more of them: one spot of colour in five specks, or in seven
    particle('unstable_matter_bit', crumbs * 4 + spots)
    particle('unstable_matter_rise', crumbs * 6 + spots)
    for name, spot in (('unstable_matter_drip', 'cyan'), ('unstable_matter_arc', 'pink')):
        particle(name, ['unstable_matter_core', 'unstable_matter_edge', 'unstable_matter_spot_' + spot])


if __name__ == '__main__':
    main()
