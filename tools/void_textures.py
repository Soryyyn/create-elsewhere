"""Placeholder textures for the void under the End, in palettes/void.gpl.

Vanilla's textures get their brightness mapped onto a ramp, and what vanilla has nothing like is drawn here pixel by pixel.
Reads vanilla's textures from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already there (it
may have been repainted) unless --force. Run: python3 -I tools/void_textures.py [--force] [--jar client.jar]"""
import argparse
import os
import random
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                        'create_elsewhere', 'textures')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')

CREATE = os.path.expanduser('~/projects/private/port-ref/dl/create-fly-26.3-6.0.9-3.jar')


def ramp(*colours):
    return [hexc(c) for c in colours]


DRIFT = ramp(0x241F3A, 0x352D52, 0x4A3F6B, 0x625583, 0x7D6E9A, 0x9A8CB1, 0xB7ABC6, 0xD3CADA)
DARK = ramp(0x0D0B18, 0x16122A, 0x211A3B, 0x2E254D, 0x3E3362, 0x524579, 0x6B5D92)
IRON = ramp(0x10121C, 0x1E2231, 0x2F364A, 0x465066, 0x657288, 0x92A0B2)
BLUE = ramp(0x163464, 0x225B8F, 0x408FBF, 0x63BBE0, 0x8BDCF7, 0xD6F6FF)
PINK = ramp(0x65185E, 0xA62D8E, 0xDC4FBB, 0xF773DB, 0xFFADEE, 0xFFE4FA)
APRICOT = ramp(0x5E1E22, 0x9C3E27, 0xD66D38, 0xF39D5C, 0xF3AF7B, 0xFFE2B2)
MINT = ramp(0x0A3E3F, 0x13705E, 0x2BA878, 0x51DB98, 0x81F7B0, 0xDEFFEA)
PELAGITE = ramp(0x14235F, 0x1F459E, 0x3A78DE, 0x6FB8FF, 0xA6DBFF, 0xE8F8FF)
LITTORITE = ramp(0x4A3866, 0x6E5592, 0x9A7FC0, 0xC4AEE6, 0xEDE4FF)
# the icy blue of the Shallows, its darkest shade turned a little warmer
ICE = ramp(0x1D2A60, 0x225B8F, 0x408FBF, 0x63BBE0, 0x8BDCF7, 0xD6F6FF)
UNSTABLE_MATTER = ramp(0x0F0C18, 0x1B1433, 0x231747, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4)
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


def lumps(ore, stone, ramp_, low, high):
    """The lumps of a vanilla ore on another stone."""
    a, b = vanilla(ore), vanilla('stone')
    cut = [[p if sum(abs(p[i] - q[i]) for i in range(3)) > 24 else CLEAR for p, q in zip(r, s)] for r, s in zip(a, b)]
    return over(stone, mapped(cut, ramp_, low, high))


def facets(ramp_, seed, count, low, high):
    """Cut crystal: flat faces that meet in light edges. It tiles."""
    rng = random.Random(seed)
    points = [(rng.random() * 16, rng.random() * 16, rng.uniform(low, high)) for _ in range(count)]
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            near = sorted((min(abs(x - px), 16 - abs(x - px)) * 1.25 + min(abs(y - py), 16 - abs(y - py))
                           + 0.45 * abs(min(abs(x - px), 16 - abs(x - px)) - min(abs(y - py), 16 - abs(y - py))), s, px, py)
                          for px, py, s in points)
            first, second = near[0], near[1]
            at = first[1]
            dx = (x - first[2] + 8) % 16 - 8
            dy = (y - first[3] + 8) % 16 - 8
            at += -0.55 if dx + dy > 1.5 else 0.45 if dx + dy < -1.5 else 0
            if second[0] - first[0] < 1.0:
                at += 1.4 if first[1] >= second[1] else 0.4
            row.append(ramp_[max(0, min(len(ramp_) - 1, round(at)))])
        rows.append(row)
    return rows


def hanging(moss, stone):
    """A side of {@code stone} with moss over its lower edge."""
    side = [list(row) for row in stone]
    for x, reach in enumerate((5, 4, 6, 7, 5, 4, 4, 6, 8, 6, 5, 4, 5, 7, 6, 5)):
        for up in range(reach):
            side[15 - up][x] = moss[15 - up][x] if up < reach - 1 else BLUE[0]
    return side


def specks(ramp_, places):
    """Single bright pixels, each with a darker one beside it."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for x, y in places:
        rows[y][x] = ramp_[4]
        rows[y][(x + 1) % 16] = ramp_[3]
    return rows


def round_berries(places):
    rows = [[CLEAR] * 16 for _ in range(16)]
    for x, y in places:
        for dx, dy, shade in ((0, 0, 4), (1, 0, 3), (0, 1, 3), (1, 1, 2), (0, -1, 1)):
            rows[(y + dy) % 16][x + dx] = PINK[shade]
    return rows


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


def crystals():
    """Littorite and Pelagite, and the ropes made of crystal."""
    save('block/littorite_block', mapped(vanilla('amethyst_block'), LITTORITE, 0.4, 4))
    hanging = mapped(vanilla('amethyst_cluster'), LITTORITE, 0, 4)
    save('block/littorite_cluster', hanging)
    save('item/littorite_cluster', hanging[::-1])
    save('block/pelagite_cluster', mapped(vanilla('amethyst_cluster'), ICE, 1, 5))
    for name, colours in (('littorite', LITTORITE), ('pelagite', ICE)):
        save('item/%s_shard' % name, mapped(vanilla('amethyst_shard', 'item'), colours))
    save('item/littorite_dust', mapped(vanilla('glowstone_dust', 'item'), LITTORITE))
    for name, colours in (('littorite', LITTORITE), ('pelagite', ICE), ('umbrite', APRICOT)):
        save('item/%s_rope' % name, mapped(vanilla('lead', 'item'), colours))


def main():
    stone = mapped(vanilla('end_stone'), DRIFT, 1.6, 5.4)
    save('block/driftstone', stone)
    save('block/driftstone_bricks', mapped(vanilla('end_stone_bricks'), DRIFT, 0.8, 5.6))
    dark = mapped(vanilla('deepslate'), DARK, 0.6, 4.6)
    save('block/dark_driftstone', dark)
    save('block/dark_driftstone_top', mapped(vanilla('deepslate_top'), DARK, 0.6, 4.6))
    save('block/dark_driftstone_bricks', mapped(vanilla('deepslate_bricks'), DARK, 0.2, 5.2))

    moss = mapped(vanilla('moss_block'), BLUE, 0.2, 3)
    save('block/undermoss', moss)
    save('block/undermoss_glow', specks(BLUE, ((3, 2), (12, 5), (7, 9), (1, 12), (14, 13), (9, 15))))
    save('block/undermoss_side', hanging(moss, stone))

    for part, berries in (('weeping_vines', ((5, 3), (10, 6), (4, 9))), ('weeping_vines_plant', ((10, 2), (4, 7), (11, 12)))):
        name = 'block/' + part.replace('weeping_vines', 'plumbvine')
        save(name, mapped(vanilla(part), BLUE, 0.2, 3.6))
        save(name + '_berries', round_berries(berries))

    save('block/plumbwood_leaves', mapped(vanilla('azalea_leaves'), BLUE, 0, 3.4))
    save('block/plumbwood_log', mapped(vanilla('dark_oak_log'), DRIFT, 0, 3.4))
    save('block/plumbwood_log_top', mapped(vanilla('dark_oak_log_top'), DRIFT, 0.4, 6))
    save('block/plumbwood_planks', mapped(vanilla('dark_oak_planks'), DRIFT, 2, 6.4))
    save('block/plumbglobe', drawn('''
cccccccc........
cddccddc........
dddddddd........
deeedddd........
deffeddd........
deffeedc........
deeeeddc........
ddeedddc........
cdddddcc........
bcddccbb........
................
................
................
................
................
................''', {c: PINK[i] for i, c in enumerate('abcdef')}))

    ore = lumps('iron_ore', stone, [DRIFT[0]] + BLUE, 0.6, 6)
    save('block/driftsilver_ore', ore)
    save('block/driftsilver_ore_glow', brightest(ore, BLUE, 3))
    save('block/driftsilver_block', mapped(vanilla('iron_block'), ramp(0x408FBF, 0x63BBE0, 0x8BBEDC, 0xA9D3EA, 0xC6E9F6, 0xE9FBFF), 0, 5))

    save('block/pelagite_block', facets(PELAGITE, 4, 7, 1.6, 3.8))
    save('block/umbrite_block', mapped(vanilla('amethyst_block'), APRICOT, 0.8, 5))
    save('block/umbrite_cluster', mapped(vanilla('amethyst_cluster'), APRICOT, 1, 5))
    save('block/umbrite_lamp', mapped(vanilla('redstone_lamp_on'), [IRON[1]] + APRICOT, 0, 6))
    save('block/hadalite_block', facets(MINT, 5, 9, 1.4, 3.6))
    save('block/hadalite_cluster', drawn('''
................
.......e........
.......ed.......
......fed.......
......fed...e...
......fdc...ed..
..e...fdc..fdc..
..ed..edc..fdc..
..fd..edc..edc..
..fdc.edb.eddb..
...edceddbedcb..
...eddedcbdcb...
....edddcbdcb...
....edcdcccb....
.....dccbcb.....
.....cbbabb.....''', {c: MINT[i] for i, c in enumerate('abcdef')}))
    save('block/mooring_iron', mapped(vanilla('netherite_block'), IRON, 0.4, 4.4))
    in_the_air()
    with zipfile.ZipFile(args.create) as create:
        glue = [list(row) for row in decode(create.read('assets/create/textures/item/super_glue.png'))[2]]
    save('item/abyssal_glue', mapped(glue, UNSTABLE_MATTER, 1, 6, only=greenish))
    silver = ramp(0x2C5A86, 0x408FBF, 0x63BBE0, 0x8BBEDC, 0xA9D3EA, 0xC6E9F6, 0xE9FBFF)
    for name, of, colours in (('raw_driftsilver', 'raw_iron', BLUE), ('driftsilver_ingot', 'iron_ingot', silver),
                              ('umbrite_shard', 'amethyst_shard', APRICOT), ('hadalite_shard', 'amethyst_shard', MINT)):
        save('item/' + name, mapped(vanilla(of, 'item'), colours))
    for name, colours in (('pelagite', PELAGITE), ('umbrite', APRICOT), ('hadalite', MINT)):
        save('item/%s_dust' % name, mapped(vanilla('glowstone_dust', 'item'), colours))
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
