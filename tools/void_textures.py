"""Placeholder textures for the void under the End, in palettes/void.gpl.

They are drawn by hand in `void_drawings.py`; only the glint of a Black Frost starts from a particle of vanilla's, read from the
26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already there (it may have been repainted) unless --force.
Next to each of a block or an item goes an .aseprite file to paint it in, which export_sheets.py turns into the PNG again. Run: python3 -I tools/void_textures.py [--force] [--jar client.jar]"""
import argparse
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402
import aseprite  # noqa: E402
import void_drawings  # noqa: E402
from painted import IRON as PLATE, STEEL  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_elsewhere', 'textures')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')


def ramp(*colours):
    return [hexc(c) for c in colours]


STONE = ramp(0x4C4169, 0x5E5279, 0x746890, 0x877A9F, 0x968AAA, 0xA699B4, 0xBAAEC1, 0xD3C9CD)
DEEP = ramp(0x0B0914, 0x16112A, 0x231D3D, 0x342B53, 0x4C4072)
NUGGET = ramp(0x4A5C84, 0x6F8CB4, 0x9DBCD8, 0xD0E8F4, 0xF8FFFF)
PINK = ramp(0x4C1760, 0x8A2189, 0xC63AA6, 0xEE62C4, 0xFF97D6, 0xFFD9EC)
TIDE = ramp(0x07040A, 0x140A15, 0x221122, 0x381A2B, 0x57263A, 0x7C3349)
MOSS = ramp(0x0E1A3D, 0x12294F, 0x163C66, 0x1A5279, 0x206C88, 0x2F8D96, 0x55B8AE, 0xA8EDD6)
LEAF = ramp(0x0E1842, 0x14275E, 0x1C3A78, 0x254F92, 0x3069A8, 0x428DBC, 0x62BACE, 0xB0ECE4)
BARK = ramp(0x141025, 0x1D1733, 0x281F42, 0x352A52, 0x453763, 0x594776, 0x72608C)
WOOD = ramp(0x55446F, 0x665385, 0x776294, 0x8872A1, 0x9984AD, 0xAB97BB, 0xBEACCA)
CRYSTALS = {'littorite': ramp(0x5D4E86, 0x7E6FAE, 0xA597D0, 0xC6BCE8, 0xDED8F6, 0xF1EEFF, 0xFFFFFF),
            'pelagite': ramp(0x1B3F86, 0x2563B4, 0x3A8FD6, 0x63BBE8, 0x96DDF6, 0xC8F4FC, 0xFFFFFF),
            'umbrite': ramp(0x6A1F24, 0x9E3526, 0xD15C2E, 0xEE8A3E, 0xF9B45A, 0xFFDA8A, 0xFFF6CF),
            'hadalite': ramp(0x073A44, 0x0C5F5B, 0x1C8F70, 0x3CC886, 0x78EFA4, 0xBDFDC4, 0xF4FFE4)}
# the pale lilac loses its edge on the grey of a slot, so Littorite's items have deeper darks than its clusters
CRYSTAL_ITEMS = {**CRYSTALS, 'littorite': ramp(0x514279, 0x7263A6, 0x9F90CC) + CRYSTALS['littorite'][3:]}
# a wall of them is seen by the hundred, so the blocks keep closer shades than the single crystals
CRYSTAL_WALLS = {'littorite': ramp(0x74659E, 0x8A7CB9, 0xA597D0, 0xBBB0E0, 0xCCC3EA),
                 'pelagite': ramp(0x2559A0, 0x2C71BF, 0x3A8FD6, 0x56ADE2, 0x79C4EC, 0x9BD4F0),
                 'umbrite': ramp(0x94412C, 0xB8502E, 0xDA6B33, 0xEE8A3E, 0xF5A751, 0xFAC072),
                 'hadalite': ramp(0x0E5552, 0x116E62, 0x1C8F70, 0x32B67F, 0x5BD093, 0x89DAA9)}
HULL = ramp(0x1C1A22, 0x27262C, 0x34343B, 0x3F4047, 0x4E5058, 0x656973, 0x858C97, 0xC9D5DE)
SILVER = ramp(0x2F3F6B, 0x4A689A, 0x6C95BE, 0x90BCD7, 0xAFD5E6, 0xC6E5EF, 0xE4F6F8, 0xFFFFFF)
# seen as a wall, the items' contrast is too loud
STORED = SILVER[:2] + ramp(0x86AECF, 0x9CC5DC, 0xAFD5E6, 0xC0E1ED, 0xD8F1F6, 0xF4FDFD)
CABLES = {'littorite': ramp(0x3E3266, 0x6A58A6, 0x8E7CC6, 0xAC9BDE, 0xC9BCEF, 0xE3DBFB),
         'pelagite': ramp(0x1B2F66, 0x2563B4, 0x3A8FD6, 0x63BBE8, 0x96DDF6, 0xC8F4FC),
         'umbrite': ramp(0x551620, 0xA53A24, 0xD15C2E, 0xEE8A3E, 0xF9B45A, 0xFFDA8A)}
END_DUST = ramp(0x6B5A3C, 0x9A8D5C, 0xC2BA83, 0xDCE29C, 0xEEF6B4, 0xFBFDDC)
GLUE = dict(zip('abcdefghi12345PC', ramp(0x0F0C18, 0x1B1433, 0x2B195B, 0x3D2482, 0x52309E, 0x6A48C4, 0x8E6FE0, 0xB9A4F4, 0xE2D8FF,
                                         0x2B353B, 0x4C5657, 0x768285, 0xBCC4C8, 0xEFF4F6, 0xF773DB, 0x8BDCF7)))
CLEAR = (0, 0, 0, 0)

args = None
jar = None


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def save(path, rows):
    full = os.path.join(TEXTURES, path)
    if os.path.exists(full + '.png') and not args.force:
        print('kept', path + '.png')
    else:
        png(full + '.png', rows)
    if not path.startswith('particle/') and (args.force or not os.path.exists(full + '.aseprite')):
        aseprite.write(full)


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
    snow = {'W': (0xFFFFFF, 255), 'l': (0xE8F4FC, 255), 'b': (0xB2D0EA, 255), '.': None}
    for i, picture in enumerate((('b.l.b', '.lWl.', 'lWWWl', '.lWl.', 'b.l.b'),
                                 ('...b...', '.b.l.b.', '..lWl..', 'blWWWlb', '..lWl..', '.b.l.b.', '...b...'),
                                 ('..b..', '..l..', 'blWlb', '..l..', '..b..'), ('.l.', 'lWl', '.l.'), ('l.l', '.W.', 'l.l'))):
        margin = (8 - len(picture)) // 2
        rows = ['.' * 8] * margin + [('.' * margin + row).ljust(8, '.') for row in picture]
        save('particle/snow_%d' % i, [[hexc(*snow[c]) if snow[c] else CLEAR for c in row] for row in rows + ['.' * 8] * (8 - len(rows))])
    # white and grey: WindChipParticle tints them
    grey = {'#': (0xFFFFFF, 255), '+': (0xC8C8C8, 255), '.': None}
    for i, picture in enumerate((('.##.', '###+', '#++.', '.+..'), ('##..', '###+', '.+++', '..+.'), ('.#..', '###.', '+##+', '.++.'))):
        save('particle/wind_chip_%d' % i, [[hexc(*grey[c]) if grey[c] else CLEAR for c in row] for row in picture])


def stones():
    for rock, ramp_ in (('driftstone', STONE), ('dark_driftstone', DEEP), ('tidestone', TIDE)):
        for name in (rock, rock + '_bricks'):
            for suffix in ('', '_other' if name == 'tidestone' else '_2', '_3', '_4'):
                save('block/' + name + suffix, shaded(getattr(void_drawings, (name + suffix).upper()), ramp_))
        if rock != 'driftstone':
            save('block/' + rock + '_top', shaded(getattr(void_drawings, rock.upper() + '_TOP'), ramp_))
    stone = shaded(void_drawings.DRIFTSTONE, STONE)
    ore = over(stone, drawn(void_drawings.DRIFTSILVER, {**dict(zip('stuvw', NUGGET)), 'r': STONE[1]}))
    save('block/driftsilver_ore', ore)
    save('block/driftsilver_ore_glow', brightest(ore, NUGGET, 4))
    metal = {**{str(i): hexc(c) for i, c in enumerate(PLATE[:10])}, **{letter: hexc(c) for letter, c in zip('ABCDEFGH', STEEL)}}
    save('block/umbrite_lamp', drawn(void_drawings.UMBRITE_LAMP, {**metal, **dict(zip('tuvwxyz', CRYSTALS['umbrite']))}))


def blocks():
    stones()
    plants()


def plants():
    for name, shades in (('plumbvine', MOSS), ('plumbvine_plant', MOSS), ('plumbvine_berries', PINK), ('plumbvine_plant_berries', PINK),
                         ('plumbglobe', PINK), ('plumbglobe_bottom', PINK), ('plumbglobe_calyx', MOSS), ('plumbglobe_crown', MOSS)):
        save('block/' + name, shaded(getattr(void_drawings, name.upper()), shades))

    stone = shaded(void_drawings.DRIFTSTONE, STONE)
    end = [BARK[1], BARK[3]] + WOOD[:6]
    for name, shades in (('undermoss', MOSS), ('plumbwood_leaves', LEAF), ('plumbwood_log', BARK),
                         ('plumbwood_log_2', BARK), ('plumbwood_log_top', end), ('plumbwood_log_top_2', end),
                         ('plumbwood_planks', WOOD), ('plumbwood_planks_2', WOOD), ('plumbwood_planks_3', WOOD), ('plumbwood_planks_4', WOOD),
                         ('plumbwood_fence', WOOD), ('plumbwood_rail', WOOD)):
        save('block/' + name, shaded(getattr(void_drawings, name.upper()), shades))
    save('block/plumbwood_leaves_glow', shaded(void_drawings.PLUMBWOOD_LEAVES_GLOW, MOSS))
    for suffix in ('', '_2', '_3', '_4'):
        fringe = shaded(getattr(void_drawings, 'MOSS_FRINGE' + suffix), MOSS)
        shadow = [[STONE[0] if below[3] else CLEAR for below in row] for row in fringe[1:]] + [[CLEAR] * 16]
        save('block/undermoss_side' + suffix, over(over(stone, shadow), fringe))
    save('block/undermoss_strands', shaded(void_drawings.MOSS_STRANDS, MOSS))
    save('block/undermoss_glow', shaded(void_drawings.MOSS_GLOW, MOSS[:6] + [MOSS[6], hexc(0xE4FFF2)]))


def crystals():
    """The clusters, blocks and shards of crystal, what Littorite and Pelagite are mined as, and the cables."""
    for name, shades in CRYSTALS.items():
        save('block/%s_block' % name, shaded(getattr(void_drawings, name.upper() + '_BLOCK'), CRYSTAL_WALLS[name]))
        for part in ('cluster', 'cluster_2'):
            save('block/%s_%s' % (name, part), shaded(getattr(void_drawings, '%s_%s' % (name.upper(), part.upper())), shades))
        for part in ('shard', 'dust'):
            save('item/%s_%s' % (name, part), shaded(getattr(void_drawings, '%s_%s' % (name.upper(), part.upper())), CRYSTAL_ITEMS[name]))
    save('item/littorite_cluster', shaded(void_drawings.ITEM_LITTORITE_CLUSTER, CRYSTAL_ITEMS['littorite']))
    for name, shades in CABLES.items():
        save('item/%s_cable' % name, shaded(void_drawings.CABLE, shades))


def main():
    blocks()
    for name, shades in (('block/driftsilver_block', STORED), ('item/raw_driftsilver', SILVER), ('item/driftsilver_ingot', SILVER),
                         ('item/end_stone_dust', END_DUST), ('block/hull_casing', HULL)):
        save(name, shaded(getattr(void_drawings, name.split('/')[1].upper()), shades))
    in_the_air()
    save('item/abyssal_glue', drawn(void_drawings.ABYSSAL_GLUE, GLUE))
    crystals()
    save('particle/void_mote', [[hexc(0xFFFFFF)] * 2] * 2)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    jar = zipfile.ZipFile(args.jar)
    main()
