"""Placeholder textures for the void under the End, in palettes/void.gpl.

The stones, the moss, the tree, the lamp and the crystals are drawn by hand in `void_drawings.py`. The rest takes the brightness
of vanilla's textures, mapped onto a ramp.
Reads vanilla's textures from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already there (it
may have been repainted) unless --force. Run: python3 -I tools/void_textures.py [--force] [--jar client.jar]"""
import argparse
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402
import void_drawings  # noqa: E402
from painted import IRON as PLATE, STEEL  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_elsewhere', 'textures')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')

CREATE = os.path.expanduser('~/projects/private/port-ref/dl/create-fly-26.3-6.0.9-3.jar')


def ramp(*colours):
    return [hexc(c) for c in colours]


DRIFT = ramp(0x241F3A, 0x352D52, 0x4A3F6B, 0x625583, 0x7D6E9A, 0x9A8CB1, 0xB7ABC6, 0xD3CADA)
DARK = ramp(0x0D0B18, 0x16122A, 0x211A3B, 0x2E254D, 0x3E3362, 0x524579, 0x6B5D92)
STONE = ramp(0x4C4169, 0x5E5279, 0x746890, 0x877A9F, 0x968AAA, 0xA699B4, 0xBAAEC1, 0xD3C9CD)
DEEP = ramp(0x0B0914, 0x16112A, 0x231D3D, 0x342B53, 0x4C4072)
NUGGET = ramp(0x4A5C84, 0x6F8CB4, 0x9DBCD8, 0xD0E8F4, 0xF8FFFF)
IRON = ramp(0x10121C, 0x1E2231, 0x2F364A, 0x465066, 0x657288, 0x92A0B2)
BLUE = ramp(0x163464, 0x225B8F, 0x408FBF, 0x63BBE0, 0x8BDCF7, 0xD6F6FF)
PINK = ramp(0x4C1760, 0x8A2189, 0xC63AA6, 0xEE62C4, 0xFF97D6, 0xFFD9EC)
APRICOT = ramp(0x5E1E22, 0x9C3E27, 0xD66D38, 0xF39D5C, 0xF3AF7B, 0xFFE2B2)
LITTORITE = ramp(0x4A3866, 0x6E5592, 0x9A7FC0, 0xC4AEE6, 0xEDE4FF)
# the icy blue of the Shallows, its darkest shade turned a little warmer
ICE = ramp(0x1D2A60, 0x225B8F, 0x408FBF, 0x63BBE0, 0x8BDCF7, 0xD6F6FF)
UNSTABLE_MATTER = ramp(0x0F0C18, 0x1B1433, 0x231747, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4)
TIDE = ramp(0x07040A, 0x140A15, 0x221122, 0x381A2B, 0x57263A, 0x7C3349)
MOSS = ramp(0x0E1A3D, 0x12294F, 0x163C66, 0x1A5279, 0x206C88, 0x2F8D96, 0x55B8AE, 0xA8EDD6)
LEAF = ramp(0x0E1842, 0x14275E, 0x1C3A78, 0x254F92, 0x3069A8, 0x428DBC, 0x62BACE, 0xB0ECE4)
BARK = ramp(0x141025, 0x1D1733, 0x281F42, 0x352A52, 0x453763, 0x594776, 0x72608C)
WOOD = ramp(0x55446F, 0x665385, 0x776294, 0x8872A1, 0x9984AD, 0xAB97BB, 0xBEACCA)
CRYSTALS = {'littorite': ramp(0x5D4E86, 0x7E6FAE, 0xA597D0, 0xC6BCE8, 0xDED8F6, 0xF1EEFF, 0xFFFFFF),
            'pelagite': ramp(0x1B3F86, 0x2563B4, 0x3A8FD6, 0x63BBE8, 0x96DDF6, 0xC8F4FC, 0xFFFFFF),
            'umbrite': ramp(0x6A1F24, 0x9E3526, 0xD15C2E, 0xEE8A3E, 0xF9B45A, 0xFFDA8A, 0xFFF6CF),
            'hadalite': ramp(0x073A44, 0x0C5F5B, 0x1C8F70, 0x3CC886, 0x78EFA4, 0xBDFDC4, 0xF4FFE4)}
# a wall of them is seen by the hundred, so the blocks keep closer shades than the single crystals
CRYSTAL_WALLS = {'littorite': ramp(0x74659E, 0x8A7CB9, 0xA597D0, 0xBBB0E0, 0xCCC3EA),
                 'pelagite': ramp(0x2559A0, 0x2C71BF, 0x3A8FD6, 0x56ADE2, 0x79C4EC, 0x9BD4F0),
                 'umbrite': ramp(0x94412C, 0xB8502E, 0xDA6B33, 0xEE8A3E, 0xF5A751, 0xFAC072),
                 'hadalite': ramp(0x0E5552, 0x116E62, 0x1C8F70, 0x32B67F, 0x5BD093, 0x89DAA9)}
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


def mapped(rows, ramp, low=0, high=None, only=lambda px: True):
    """Its darkest pixels in shade {@code low} of the ramp, its lightest in {@code high}; the others as they were."""
    high = len(ramp) - 1 if high is None else high
    lights = sorted(luma(px) for row in rows for px in row if px[3] and only(px))
    if not lights:
        return rows
    few = min(4, (len(lights) - 1) // 2)
    dark, light = lights[few], lights[-1 - few]

    def shade(px):
        at = low + (luma(px) - dark) / max(1.0, light - dark) * (high - low)
        return ramp[max(0, min(len(ramp) - 1, round(at)))]
    return [[(shade(px) if only(px) else px) if px[3] else CLEAR for px in row] for row in rows]


def over(under, top):
    return [[t if t[3] else u for u, t in zip(a, b)] for a, b in zip(under, top)]


def drawn(picture, colours):
    """Rows of letters, each a colour; a dot is clear."""
    rows = [row for row in picture.strip('\n').split('\n')]
    return [[colours.get(c, CLEAR) for c in row.ljust(16, '.')[:16]] for row in rows]


def shaded(picture, ramp_):
    """One of `void_drawings`: a is the ramp's darkest shade."""
    return drawn(picture, dict(zip('abcdefgh', ramp_)))


def brightest(rows, ramp_, low):
    """Only its lightest pixels, the part of an ore that glows."""
    of_ramp = {colour: i for i, colour in enumerate(ramp_)}
    return [[px if of_ramp.get(px, -1) >= low else CLEAR for px in row] for row in rows]


def whole(name):
    return [list(row) for row in decode(jar.read('assets/minecraft/textures/%s.png' % name))[2]]


def in_the_air():
    """What is in the air of a Black Frost: specks, a flake now and then, and the flash of one that catches the light."""
    for i, glitter in enumerate((0, 1, 3)):
        save('particle/frost_glint_%d' % i, [[hexc(0xD6F6FF if luma(px) > 200 else 0x8BDCF7, px[3]) if px[3] else CLEAR for px in row]
                                              for row in whole('particle/glitter_%d' % glitter)])
    colours = {'O': (0xFFFFFF, 255), '#': (0xD6F6FF, 235), '+': (0x8BDCF7, 210), '-': (0x63BBE0, 150), '.': None}
    for name, picture in (('frost_flake', ('...-....', '.+.#.+..', '..+#+...', '-##O##-.', '..+#+...', '.+.#.+..', '...-....', '........')),
                          ('frost_sparkle', ('....-...', '....+...', '...+#+..', '-+#O#+-.', '...+#+..', '....+...', '....-...', '........'))):
        save('particle/' + name, [[hexc(*colours[c]) if colours[c] else CLEAR for c in row] for row in picture])
    # white and grey: WindChipParticle tints them
    grey = {'#': (0xFFFFFF, 255), '+': (0xC8C8C8, 255), '.': None}
    for i, picture in enumerate((('.##.', '###+', '#++.', '.+..'), ('##..', '###+', '.+++', '..+.'), ('.#..', '###.', '+##+', '.++.'))):
        save('particle/wind_chip_%d' % i, [[hexc(*grey[c]) if grey[c] else CLEAR for c in row] for row in picture])


def greenish(px):
    return px[1] > px[0] and px[1] > px[2]


def blocks():
    """What islands and rocks are made of, and what grows and was built there."""
    stone = shaded(void_drawings.DRIFTSTONE, STONE)
    save('block/driftstone', stone)
    save('block/driftstone_bricks', shaded(void_drawings.DRIFTSTONE_BRICKS, STONE))
    for name, shades in (('dark_driftstone', DEEP), ('dark_driftstone_top', DEEP), ('dark_driftstone_bricks', DEEP),
                         ('tidestone', TIDE), ('tidestone_top', TIDE), ('tidestone_other', TIDE), ('tidestone_bricks', TIDE)):
        save('block/' + name, shaded(getattr(void_drawings, name.upper()), shades))
    for name, shades in (('undermoss', MOSS), ('plumbwood_leaves', LEAF), ('plumbwood_log', BARK),
                         ('plumbwood_log_top', [BARK[1], BARK[3]] + WOOD[:6]), ('plumbwood_planks', WOOD)):
        save('block/' + name, shaded(getattr(void_drawings, name.upper()), shades))
    save('block/plumbwood_leaves_glow', shaded(void_drawings.PLUMBWOOD_LEAVES_GLOW, MOSS))
    fringe = shaded(void_drawings.MOSS_FRINGE, MOSS)
    shadow = [[STONE[0] if below[3] else CLEAR for below in row] for row in fringe[1:]] + [[CLEAR] * 16]
    save('block/undermoss_side', over(over(stone, shadow), fringe))
    save('block/undermoss_strands', shaded(void_drawings.MOSS_STRANDS, MOSS))
    save('block/undermoss_glow', shaded(void_drawings.MOSS_GLOW, MOSS[:6] + [MOSS[6], hexc(0xE4FFF2)]))
    ore = over(stone, drawn(void_drawings.DRIFTSILVER, {**dict(zip('stuvw', NUGGET)), 'r': STONE[1]}))
    save('block/driftsilver_ore', ore)
    save('block/driftsilver_ore_glow', brightest(ore, NUGGET, 4))
    metal = {**{str(i): hexc(c) for i, c in enumerate(PLATE[:10])}, **{letter: hexc(c) for letter, c in zip('ABCDEFGH', STEEL)}}
    save('block/umbrite_lamp', drawn(void_drawings.UMBRITE_LAMP, {**metal, **dict(zip('tuvwxyz', CRYSTALS['umbrite']))}))


def crystals():
    """The clusters, blocks and shards of crystal, what Littorite and Pelagite are mined as, and the ropes made of crystal."""
    for name, shades in CRYSTALS.items():
        save('block/%s_block' % name, shaded(getattr(void_drawings, name.upper() + '_BLOCK'), CRYSTAL_WALLS[name]))
        for part in ('cluster', 'cluster_2'):
            save('block/%s_%s' % (name, part), shaded(getattr(void_drawings, '%s_%s' % (name.upper(), part.upper())), shades))
        for part in ('shard', 'dust'):
            save('item/%s_%s' % (name, part), shaded(getattr(void_drawings, '%s_%s' % (name.upper(), part.upper())), shades))
    save('item/littorite_cluster', shaded(void_drawings.ITEM_LITTORITE_CLUSTER, CRYSTALS['littorite']))
    for name, colours in (('littorite', LITTORITE), ('pelagite', ICE), ('umbrite', APRICOT)):
        save('item/%s_rope' % name, mapped(vanilla('lead', 'item'), colours))


def main():
    blocks()
    for name, shades in (('plumbvine', MOSS), ('plumbvine_plant', MOSS), ('plumbvine_berries', PINK), ('plumbvine_plant_berries', PINK),
                         ('plumbglobe', PINK), ('plumbglobe_bottom', PINK), ('plumbglobe_calyx', MOSS), ('plumbglobe_crown', MOSS)):
        save('block/' + name, shaded(getattr(void_drawings, name.upper()), shades))

    save('block/driftsilver_block', mapped(vanilla('iron_block'), ramp(0x408FBF, 0x63BBE0, 0x8BBEDC, 0xA9D3EA, 0xC6E9F6, 0xE9FBFF), 0, 5))

    save('block/mooring_iron', mapped(vanilla('netherite_block'), IRON, 0.4, 4.4))
    in_the_air()
    with zipfile.ZipFile(args.create) as create:
        glue = [list(row) for row in decode(create.read('assets/create/textures/item/super_glue.png'))[2]]
    save('item/abyssal_glue', mapped(glue, UNSTABLE_MATTER, 1, 6, only=greenish))
    silver = ramp(0x2C5A86, 0x408FBF, 0x63BBE0, 0x8BBEDC, 0xA9D3EA, 0xC6E9F6, 0xE9FBFF)
    for name, of, colours in (('raw_driftsilver', 'raw_iron', BLUE), ('driftsilver_ingot', 'iron_ingot', silver)):
        save('item/' + name, mapped(vanilla(of, 'item'), colours))
    crystals()
    save('particle/void_mote', [[hexc(0xFFFFFF)] * 2] * 2)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    parser.add_argument('--create', default=CREATE, help="Create's jar")
    args = parser.parse_args()
    jar = zipfile.ZipFile(args.jar)
    main()
