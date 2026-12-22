"""Draws the lost machines of the void and writes their JSON: models, blockstates, items, recipes, loot tables, names, tags.

Every machine is modelled standing up: its shaft comes from below and it works on what is above it. The blockstate and the
renderers turn it. Parts that move are models of their own (block/<machine>/<part>).

Run: python3 -I tools/lost_machines.py (writes over what it wrote before)"""
import json
import math
import os
import random
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import hexc, png
from void_data import BLOCK, ID, ROOT, drops, write

TEXTURES = os.path.join(ROOT, 'assets', ID, 'textures', 'block')
RAMPS = {'mint': (0x0B3F3F, 0x1F8A6A, 0x4FE0A0, 0xD9FFE8), 'blue': (0x163464, 0x408FBF, 0x8BDCF7, 0xE9FBFF),
         'apricot': (0x5C1F2A, 0xD06A35, 0xF8B070, 0xFFE9C8), 'violet': (0x1B1238, 0x46307E, 0x8A63D8, 0xE0CCFF)}
FLESH = (0x3D0F3C, 0x65185E, 0x8A2478, 0xA62D8E, 0xC43FA5)
TAKEN = {'iron': 'mooring_iron', 'stone': 'dark_driftstone', 'silver': 'driftsilver_block'}
BRIGHT = ('glow', 'hole', 'disc', 'wave')

NAMES = {'void_dome': 'Void Dome', 'gravity_inverter': 'Gravity Inverter', 'phaser': 'Phaser', 'resonator': 'Resonator',
         'singularity': 'Singularity', 'heart': 'Heart', 'vein': 'Vein', 'phased_block': 'Phased Block'}
TEXTS = {
    'void_dome': ('Keeps the _void_ out of a _bubble_ round it. Nothing in there comes to harm from it, and nothing dropped is lost.', [
        ('While it turns', 'Blows up the bubble: _3 blocks_ of radius at _16 RPM_, and _one more_ for every 16. When it stops, the bubble _shrinks slowly_.'),
        ('On a contraption', 'Keeps the bubble it _left with_.')]),
    'gravity_inverter': ('Changes what everything _weighs_ in the _5x5 blocks_ before it, 12 deep.', [
        ('At 64 RPM', 'Everything is _weightless_.'),
        ('Faster', 'Things _fall up_, sand and anvils too. Twice the speed, and they fall up as fast as they would fall down.'),
        ('Turned backwards', 'Everything gets _heavier_.'),
        ('On a contraption', 'Goes on as strong as it was.')]),
    'phaser': ('Turns the _3x3 blocks_ before it into _ghosts_ that everything passes through.', [
        ('While it turns', 'Reaches _a block deeper_ for every _32 RPM_. When it stops, they come back. Blocks that _hold something_ stay as they are.'),
        ('On a contraption', 'Opens the way for it, through _solid rock_ too, which closes again behind it.')]),
    'resonator': ('Every kind of block has its own _note_, a number of _RPM_. It shakes loose what it is tuned to.', [
        ('At exactly that speed', 'Blocks of that kind come loose in the _9x9 blocks_ before it, 12 deep, the nearest first.'),
        ('Used with a block', 'Tells the _note_ of that block.'),
        ('On a contraption', 'Keeps its note, and what it shakes loose goes into the _chests_ there.')]),
    'singularity': ('A small _black hole_. Items near it fall into an orbit and then into it.', [
        ('While it turns', 'Crushes _nine of a kind_ to one, if they can be crafted to it. Funnels take out what is in it. Faster reaches further.'),
        ('Turned backwards', 'Gives everything back.'),
        ('When it stops', '_Bursts_, if there is still something in it.')]),
    'heart': ('It is _alive_. Fed with _food_, it gives rotation on all six sides.', [
        ('While it is fed', 'Beats for _10 seconds_ per point of hunger. One kind of food gives _16 RPM_, two kinds _32_, three kinds _64_.')]),
    'vein': ('Carries _rotation_ to every side, round any corner.', [])}
GOGGLES = {
    'create_elsewhere.resonator.note': '%s: %s RPM',
    'create_elsewhere.goggles.resonator.faced': '%s: %s RPM',
    'create_elsewhere.goggles.gravity_inverter.up': 'Falls up: %s%%',
    'create_elsewhere.goggles.gravity_inverter.weightless': 'Weightless',
    'create_elsewhere.goggles.gravity_inverter.down': 'Weight: %s%%',
    'create_elsewhere.goggles.void_dome.radius': 'Bubble: %s blocks',
    'create_elsewhere.goggles.heart.starves': 'Hungry',
    'create_elsewhere.goggles.heart.kinds': 'Kinds of food: %s of 3'}


def texture(name, at, width=16, height=16):
    png(os.path.join(TEXTURES, name + '.png'), [[at(x, y) for x in range(width)] for y in range(height)])


def noise(seed, size=16):
    rng = random.Random(seed)
    return [[rng.random() for _ in range(size)] for _ in range(size)]


def disc(x, y):
    r, a = math.hypot(x - 23.5, y - 23.5), math.atan2(y - 23.5, x - 23.5)
    if r < 8 or r > 23:
        return 0, 0, 0, 0
    hot = (1 - (r - 8) / 15) * 0.8 + (math.sin(a * 3 + r * 0.55) * 0.5 + 0.5) * 0.4
    for least, colour in ((0.95, 0xFFE9C8), (0.72, 0xF8B070), (0.5, 0xF773DB), (0.3, 0x8A63D8), (0, 0x46307E)):
        if hot >= least:
            return hexc(colour, int(90 + 160 * min(1, hot)))


def flesh(x, y, seed):
    wave = math.sin(x * math.pi / 4) + math.sin(y * math.pi / 8 * 3 - x * math.pi / 8) + 2
    return min(4, int(wave / 4.01 * 4 + noise(seed)[y % 16][x]))


def textures():
    for name, ramp in RAMPS.items():
        speck = noise(name)
        texture('glow_' + name, lambda x, y: hexc(ramp[3 if speck[y][x] > 0.8 else 2 if speck[y][x] > 0.25 else 1]))
    texture('hole', lambda x, y: (2, 1, 5, 255))
    texture('accretion_disc', disc, 48, 48)
    texture('resonator_wave', lambda x, y: hexc(0xE9FBFF if min(x, y, 15 - x, 15 - y) == 0 else 0x8BDCF7, 150))
    texture('phased_block', lambda x, y: hexc(0x4FE0A0, 120) if x in (0, 15) or y in (0, 15) else
            hexc(0x2BB98A if noise(3)[y][x] > 0.9 else 0x1F8A6A, 70 if (x + y) % 8 == 0 else 48))
    texture('flesh', lambda x, y: hexc(FLESH[flesh(x, y, 4)]))
    texture('vein', lambda x, y: hexc(FLESH[flesh(x, y, 8)]))

    def beating(x, y):
        frame, y = divmod(y, 16)
        near = min((y - frame * 2) % 16, (frame * 2 - y) % 16)
        return hexc(0xFFE4FA if near == 0 else 0xF773DB) if near < 3 and flesh(x, y, 8) > 1 else hexc(FLESH[min(4, flesh(x, y, 8) + 1)])
    texture('vein_beating', beating, 16, 128)
    with open(os.path.join(TEXTURES, 'vein_beating.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': 2, 'interpolate': True}}, f, indent=2)
        f.write('\n')


def model(name, boxes):
    """Boxes: from, to, texture and, if it is turned, (axis, degrees)."""
    elements, used = [], {}
    for low, high, name_, *turn in boxes:
        size = [b - a for a, b in zip(low, high)]
        used[name_] = BLOCK + TAKEN.get(name_, name_)
        faces = {}
        for side, (u, v) in {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}.items():
            if size[u] and size[v]:
                uv = [0, 0, 16, 16] if name_ in ('accretion_disc', 'resonator_wave') else [0, 0, min(16, size[u]), min(16, size[v])]
                faces[side] = {'uv': uv, 'texture': '#' + name_}
        bright = any(word in name_ for word in BRIGHT)
        elements.append({'from': list(low), 'to': list(high), 'faces': faces, **({'shade': False, 'light_emission': 15} if bright else {}),
                         **({'rotation': {'axis': turn[0][0], 'angle': turn[0][1], 'origin': [8, 8, 8]}} if turn else {})})
    write('assets/%s/models/block/%s.json' % (ID, name), {
        'parent': 'minecraft:block/block', 'textures': {**used, 'particle': BLOCK + 'mooring_iron'}, 'elements': elements})


def around(*boxes):
    """The same boxes on all four sides."""
    turned = []
    for low, high, *rest in boxes:
        for _ in range(4):
            turned.append((low, high, *rest))
            low, high = (16 - high[2], low[1], low[0]), (16 - low[2], high[1], high[0])
    return turned


def ball(middle, r, name):
    """Seven boxes that look round."""
    half = [(r, .62, .62), (.62, r, .62), (.62, .62, r), (.85, .85, .4), (.85, .4, .85), (.4, .85, .85)]
    size = [[r * k if k != r else r for k in three] for three in half]
    return [(tuple(m - s for m, s in zip(middle, three)), tuple(m + s for m, s in zip(middle, three)), name) for three in size]


def ring(r, name, thick=1, wide=2):
    """Upright, round the middle of the block."""
    low, high, a, b = 8 - r, 8 + r, 8 - thick, 8 + thick
    return [((low, low, a), (high, low + wide, b), name), ((low, high - wide, a), (high, high, b), name),
            ((low, low + wide, a), (low + wide, high - wide, b), name), ((high - wide, low + wide, a), (high, high - wide, b), name)]


def base(glow):
    """What all of them stand on, with a hole for the shaft."""
    return [((1, 2, 1), (15, 4, 15), 'iron'), ((3, 0, 3), (13, 2, 13), 'stone'), ((4, 4, 4), (12, 5, 12), 'stone')] + around(
        ((6, 1, 0), (10, 5, 2), 'iron'), ((7, 2, -0.1), (9, 4, 0), glow))


def models():
    model('gravity_inverter/block', base('glow_blue') + around(((1, 4, 1), (3, 12, 3), 'iron'), ((1, 12, 1), (4, 14, 4), 'silver')))
    model('gravity_inverter/weight', [((5, 0, 5), (11, 3, 11), 'silver'), ((6, 3, 6), (10, 4, 10), 'glow_blue'), ((6, -1, 6), (10, 0, 10), 'glow_apricot')])
    model('phaser/block', base('glow_mint') + [((0, 4, 6), (2, 11, 10), 'iron'), ((14, 4, 6), (16, 11, 10), 'iron')])
    model('phaser/outer_ring', ring(5.5, 'silver', 0.9))
    model('phaser/inner_ring', ring(3.4, 'iron', 0.8, 1.2))
    model('phaser/core', [((7, 6, 7), (9, 10, 9), 'glow_mint', ('y', 45))])
    model('resonator/block', base('glow_blue') + [((6, 5, 6), (10, 6, 10), 'silver'), ((2, 6, 6), (14, 8, 10), 'silver')])
    model('resonator/left', [((2, 8, 6), (4.5, 15, 10), 'silver'), ((2.5, 15, 6.5), (4, 16, 9.5), 'glow_blue')])
    model('resonator/right', [((11.5, 8, 6), (14, 15, 10), 'silver'), ((12, 15, 6.5), (13.5, 16, 9.5), 'glow_blue')])
    model('resonator/crystal', [((7, 9, 7), (9, 14, 9), 'glow_blue', ('y', 45)), ((7.4, 8.4, 7.4), (8.6, 14.6, 8.6), 'glow_blue', ('y', 45))])
    model('resonator/wave', [((4, 8, 4), (12, 8, 12), 'resonator_wave')])
    model('singularity/block', base('glow_violet') + around(
        ((7, 4, 1), (9, 7, 3), 'iron'), ((7, 6, 0), (9, 13, 1.5), 'iron'), ((7, 13, 0.5), (9, 14.5, 3), 'iron'), ((7.4, 14, 2), (8.6, 15.5, 4), 'glow_violet')))
    model('singularity/hole', ball((8, 8, 8), 3.4, 'hole'))
    model('singularity/disc', [((-4, 8, -4), (20, 8, 20), 'accretion_disc')])
    model('heart/block', around(((1, 0, 1), (15, 2, 3), 'iron'), ((1, 14, 1), (15, 16, 3), 'iron'), ((1, 2, 1), (2.5, 14, 2.5), 'iron'),
                                ((6, 6, 0), (10, 10, 1.5), 'iron')) + [((6, 0, 6), (10, 1.5, 10), 'iron'), ((6, 14.5, 6), (10, 16, 10), 'iron')])
    model('heart/flesh', [((3.5, 5.5, 4.5), (9, 12.5, 11.5), 'flesh'), ((7, 4.5, 4), (12.5, 11.5, 12), 'flesh'), ((5, 3, 6), (10.5, 5.5, 10.5), 'flesh'),
                          ((4.5, 12.5, 6.5), (7, 14.2, 9), 'flesh'), ((9, 11.5, 7), (11.5, 14, 9.5), 'flesh'), ((6, 6.5, 4.2), (7, 11, 4.5), 'glow_apricot'),
                          ((9.5, 6, 3.7), (10.3, 9.5, 4), 'glow_apricot'), ((5.5, 7, 11.5), (6.3, 11, 11.8), 'glow_apricot'), ((9, 6, 12), (10, 10, 12.3), 'glow_apricot'),
                          ((12.5, 6, 7), (12.8, 10, 8), 'glow_apricot'), ((3.2, 7, 8), (3.5, 11, 9), 'glow_apricot')])
    for part, skin in (('', 'vein'), ('_beating', 'vein_beating')):
        knot = ((5, 5, 5), (11, 11, 11), skin)
        model('vein/middle' + part, [knot])
        model('vein/side' + part, [((6, 6, 0), (10, 10, 5), skin)])
        model('vein/item' + part, [knot, ((6, 6, 0), (10, 10, 5), skin), ((6, 6, 11), (10, 10, 16), skin), ((11, 6, 6), (15, 10, 10), skin)])
    write('assets/%s/models/block/phased_block.json' % ID, {'parent': 'minecraft:block/cube_all', 'textures': {'all': BLOCK + 'phased_block'}})


UP = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 270}}
NORTH = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
PARTS = {'void_dome': ['outer', 'inner', 'star'], 'gravity_inverter': ['weight'], 'phaser': ['outer_ring', 'inner_ring', 'core'],
         'resonator': ['left', 'right', 'crystal'], 'singularity': ['hole', 'disc'], 'heart': ['flesh']}
LIFTED = {'void_dome/outer': 3.5, 'void_dome/inner': 3.5, 'void_dome/star': 3.5, 'gravity_inverter/weight': 8, 'phaser/outer_ring': 2,
          'phaser/inner_ring': 2, 'phaser/core': 2, 'singularity/hole': 3, 'singularity/disc': 3}
LEANING = {'void_dome/outer': ('x', 24), 'void_dome/inner': ('z', 58), 'void_dome/star': ('x', 45)}
"""How many degrees a part is turned about its own middle in the item, where the machine runs."""


def plain(value):
    value = round(value, 5)
    return int(value) if value == int(value) else value


def posed(part):
    """Where a part is in the item: lifted by so many pixels, and turned."""
    axis, angle = LEANING.get(part, ('x', 0))
    half, middle = math.radians(angle) / 2, [0.5, 0.5, 0.5]
    a, b = {'x': (1, 2), 'z': (0, 1)}[axis]
    turned = list(middle)
    turned[a] = 0.5 * math.cos(2 * half) - 0.5 * math.sin(2 * half)
    turned[b] = 0.5 * math.sin(2 * half) + 0.5 * math.cos(2 * half)
    moved = [m - t for m, t in zip(middle, turned)]
    moved[1] += LIFTED[part] / 16
    return {'transformation': {'translation': [plain(v) for v in moved],
                               'left_rotation': [plain(math.sin(half)) if axis == side else 0 for side in 'xyz'] + [plain(math.cos(half))],
                               'right_rotation': [0, 0, 0, 1], 'scale': [1, 1, 1]}}


def blocks():
    for name, parts in PARTS.items():
        here = '%s%s/' % (BLOCK, name)
        write('assets/%s/blockstates/%s.json' % (ID, name), {'variants': {'': {'model': here + 'block'}} if name == 'heart' else {
            'facing=' + side: {'model': here + 'block', **turn} for side, turn in UP.items()}})
        write('assets/%s/items/%s.json' % (ID, name), {'model': {'type': 'minecraft:composite', 'models': [
            {'type': 'minecraft:model', 'model': here + part, **(posed('%s/%s' % (name, part)) if '%s/%s' % (name, part) in LIFTED else {})}
            for part in ['block'] + parts]}})
    parts = []
    for beating, suffix in (('false', ''), ('true', '_beating')):
        parts.append({'when': {'beating': beating}, 'apply': {'model': BLOCK + 'vein/middle' + suffix}})
        parts += [{'when': {'beating': beating, side: 'true'}, 'apply': {'model': BLOCK + 'vein/side' + suffix, **turn}} for side, turn in NORTH.items()]
    write('assets/%s/blockstates/vein.json' % ID, {'multipart': parts})
    write('assets/%s/items/vein.json' % ID, {'model': {'type': 'minecraft:model', 'model': BLOCK + 'vein/item'}})
    write('assets/%s/blockstates/phased_block.json' % ID, {'variants': {'': {'model': BLOCK + 'phased_block'}}})


def shaped(name, rows, keys, count=1):
    write('data/%s/recipe/%s.json' % (ID, name), {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {
        k: v if ':' in v else '%s:%s' % (ID, v) for k, v in keys.items()}, 'result': {'id': '%s:%s' % (ID, name), 'count': count}})


def recipes():
    body = {'I': 'mooring_iron', 'S': 'create:shaft'}
    shaped('mooring_iron', ['ISI', 'SIS', 'ISI'], {'I': 'minecraft:iron_ingot', 'S': 'driftstone'}, 4)
    shaped('void_dome', ['DPD', 'DGD', 'ISI'], {**body, 'D': 'driftsilver_ingot', 'P': 'minecraft:ender_pearl', 'G': 'plumbglobe'})
    shaped('gravity_inverter', ['D D', 'UCU', 'ISI'], {**body, 'D': 'driftsilver_ingot', 'U': 'umbrite_shard', 'C': 'stabilized_matter'})
    shaped('phaser', ['DDD', 'DHD', 'ISI'], {**body, 'D': 'driftsilver_ingot', 'H': 'hadalite_block'})
    shaped('resonator', ['D D', 'DHD', 'ISI'], {**body, 'D': 'driftsilver_ingot', 'H': 'hadalite_shard'})
    shaped('singularity', ['H H', 'HNH', 'ISI'], {**body, 'H': 'hadalite_shard', 'N': 'minecraft:nether_star'})
    shaped('heart', ['IGI', 'GCG', 'IGI'], {'I': 'mooring_iron', 'G': 'plumbglobe', 'C': 'stabilized_matter'})
    shaped('vein', ['GRG'], {'G': 'plumbglobe', 'R': 'create:shaft'}, 8)


def names():
    path = os.path.join(ROOT, 'assets/%s/lang/en_us.json' % ID)
    lang = json.load(open(path))
    for name, text in NAMES.items():
        lang['block.%s.%s' % (ID, name)] = text
    for name, (summary, rest) in TEXTS.items():
        key = 'block.%s.%s.tooltip.' % (ID, name)
        lang[key + 'summary'] = summary
        for i, (condition, behaviour) in enumerate(rest, 1):
            lang['%scondition%d' % (key, i)] = condition
            lang['%sbehaviour%d' % (key, i)] = behaviour
    lang.update(GOGGLES)
    with open(path, 'w') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')


def tag(path, names_):
    path = 'data/%s.json' % path
    full = os.path.join(ROOT, path)
    values = json.load(open(full))['values'] if os.path.exists(full) else []
    ours = ['%s:%s' % (ID, name) for name in names_]
    write(path, {'values': [v for v in values if v not in ours] + ours})


def main():
    textures()
    models()
    blocks()
    recipes()
    for name in NAMES:
        if name != 'phased_block':
            drops(name)
    names()
    tag('minecraft/tags/block/mineable/pickaxe', [name for name in PARTS if name != 'heart'])
    write('data/%s/tags/block/never_phased.json' % ID, {'values': ['create:' + name for name in
        ('rope', 'pulley_magnet', 'piston_extension_pole', 'mechanical_piston_head', 'gantry_shaft')]})


if __name__ == '__main__':
    main()
