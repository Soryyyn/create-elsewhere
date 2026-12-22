"""Placeholder art and data of the Condenser, the Crystallization Chamber and the Bell Jar.

All are Create's industrial iron as it is.
- The condenser's body is Create's Basin, its lid and the weight on it industrial iron (their own textures, from Create).
  On each side the gauge pressure_look draws shows its atm (ATM 0 to 10).
- crystallization_chamber_glass.png: Create's industrial iron window, its frame left on the sides only so that layers join.
- crystallization_chamber_cap.png: industrial iron with a dark seam in its top three rows, which the caps show.
- The Bell Jar: a glass dome in steps (DOME) on an industrial iron plate, a riveted rim under the glass, an iron knob on
  top and a small gauge on each side of the plate. bell_jar_glass.png is vanilla's glass, faintly tinted all over, with
  only its left and right edges and an upright streak of light; bell_jar_pearl.png is vanilla's ender pearl, for the
  pearls its block entity renderer draws on the plate (block models can't use item textures).

Reads Create Fly and Minecraft from the Gradle cache (or --create, --minecraft). It skips a texture that is already
there (it may have been repainted) unless --force. Also writes the blockstates, models, items, loot tables, the pickaxe
tag, the recipes and the lang.
Run: python3 -I tools/pressure_machines.py [--force]"""
import argparse
import glob
import json
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import png  # noqa: E402
from png_read import decode  # noqa: E402
import pressure_look as look  # noqa: E402

ID = 'create_elsewhere'
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
CREATE = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/26.3-6.0.9-2/*/create-fly-*.jar')
MINECRAFT = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
STEPS = 10
ARC_START, ARC_SWEEP = 225, 270
NAMES = {'condenser': 'Condenser', 'crystallization_chamber': 'Crystallization Chamber', 'bell_jar': 'Bell Jar'}
KEEPS_PRESSURE = NAMES
TEXTS = {
    'condenser': ('Cooks a _Potion of Slow Falling_ down to nothing but _negative pressure_.', [
        ('On a heated Blaze Burner', 'Cooks a potion in _60 seconds_, in _30_ seething. Two potions pull _-1 atm_, as hard '
                                     'as it gets outside the void, for pumps and Atmospheric Engines to take out.'),
        ('When R-Clicked with a potion', 'Puts it in. The empty bottle comes back to an empty hand, or to a funnel.')]),
    'crystallization_chamber': ('Grows _crystal dust_ back into _shards_ in water, under negative pressure.', [
        ('Stacked', 'Up to _5_ join into one pillar. Each layer needs _1000 mB_ of water and _1 dust_ a cycle, and '
                    'grows _1 shard_.'),
        ('Each cycle', 'Takes _2 minutes_, while the chamber pulls as hard as the crystal\'s layer: '
                       'Littorite _-1 atm_, Pelagite _-3_, Umbrite _-6_, Hadalite _-10_.'),
        ('When R-Clicked', 'Takes water and dust. With an empty hand, gives the shards.')]),
    'bell_jar': ('Boils _ender pearls_ away into _Unstable Matter_ under glass, at _-10 atm_.', [
        ('Joined by a Vacuum Line', 'A pump keeps it at _-10 atm_. It never pulls by itself.'),
        ('At -10 atm', 'Boils a pearl into _100 mB_ of Unstable Matter in _5 seconds_, using up a lung\'s _1 atm_.'),
        ('When R-Clicked', 'With pearls, puts up to _16_ in. With an empty bucket, takes out _1000 mB_.')]),
}
LANG = {
    'create_elsewhere.goggles.condenser.cooking': 'Cooking: %s%%',
    'create_elsewhere.goggles.condenser.no_heat': 'Needs heat below it',
    'create_elsewhere.goggles.crystallization_chamber.water': 'Water: %s of %s mB',
    'create_elsewhere.goggles.crystallization_chamber.growing': 'Growing %s: %s%%',
    'create_elsewhere.goggles.crystallization_chamber.no_water': 'Needs water',
    'create_elsewhere.goggles.crystallization_chamber.no_dust': 'Needs %s of one crystal dust',
    'create_elsewhere.goggles.crystallization_chamber.no_pressure': 'Needs %s atm',
    'create_elsewhere.goggles.bell_jar.pearls': 'Ender Pearls: %s',
    'create_elsewhere.goggles.bell_jar.unstable_matter': 'Unstable Matter: %s of %s mB',
    'create_elsewhere.goggles.bell_jar.no_pressure': 'Needs -10 atm',
    'create_elsewhere.goggles.bell_jar.no_pearls': 'Needs ender pearls',
    'create_elsewhere.goggles.bell_jar.full': 'Full',
}
TEXTURES = os.path.join(ROOT, 'assets', ID, 'textures', 'block')
SIDES = ('north', 'south', 'west', 'east', 'up', 'down')
args = None


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255, 255


def save(name, rows):
    path = os.path.join(TEXTURES, name + '.png')
    if os.path.exists(path) and not args.force:
        print('kept', name)
        return
    png(path, rows)
    print('wrote', name)


def glass(window):
    """The window with its frame on the left and right only: the middle row's ends carried up and down."""
    out = [list(row) for row in window]
    for y in (0, 1, 14, 15):
        out[y] = list(window[7])
    return out


def cap(iron):
    """A dark seam along the top three rows, which a cap's sides show, with brighter rivets in it."""
    out = [list(row) for row in iron]
    out[0] = [rgb(0x353438)] * 16
    out[1] = [rgb(0x9A99A1 if x % 4 == 1 else 0x55545B) for x in range(16)]
    out[2] = [rgb(0x2B2B2E)] * 16
    return out


def jar_glass(glass):
    """Vanilla's glass, faintly tinted all over, with only its left and right edges and an upright streak of light."""
    lit, shade = glass[0][0][:3], glass[8][15][:3]
    out = [[lit + (56,)] * 16 for _ in range(16)]
    for y in range(16):
        out[y][0] = lit + (210,)
        out[y][15] = shade + (210,)
        if 2 <= y <= 12:
            out[y][3] = lit + (150,)
        if y in (3, 5, 6, 9):
            out[y][4] = lit + (90,)
        if 10 <= y <= 12:
            out[y][12] = lit + (100,)
    return out


def textures(create, minecraft):
    def read(name, jar=create, path='assets/create/textures/block/%s.png'):
        return [[tuple(px) + (255,) * (4 - len(px)) for px in row] for row in decode(jar.read(path % name))[2][:16]]
    iron = read('industrial_iron_block')
    top = read('industrial_iron_block_top')
    save('crystallization_chamber_glass', glass(read('palettes/industrial_iron_window_end')))
    save('crystallization_chamber_cap', cap(iron))
    save('bell_jar_glass', jar_glass(read('glass', minecraft, 'assets/minecraft/textures/block/%s.png')))
    save('bell_jar_pearl', read('ender_pearl', minecraft, 'assets/minecraft/textures/item/%s.png'))


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def box(start, end, faces, **extra):
    return dict({'from': start, 'to': end, 'faces': faces}, **extra)


def condenser_model(atm):
    basin = lambda uv: {'texture': '#basin', 'uv': uv}
    iron = lambda side: {'texture': '#top' if side in ('up', 'down') else '#iron'}
    elements = [
        box([2, 0, 2], [14, 2, 14], dict({s: basin([1, 7, 7, 8]) for s in SIDES[:4]}, down=basin([9, 9, 15, 15]))),
        box([1, 2, 1], [15, 12, 15], dict({s: basin([0.5, 0, 7.5, 5]) for s in SIDES[:4]}, down=basin([0.5, 8.5, 7.5, 15.5]))),
        box([0, 12, 0], [16, 14, 16], {s: dict(iron(s), uv=[0, 0, 16, 2]) if s not in ('up', 'down') else iron(s) for s in SIDES}),
        box([3, 14, 3], [13, 15, 13], {s: dict(iron(s), uv=[3, 0, 13, 1]) if s not in ('up', 'down') else iron(s) for s in SIDES}),
        box([6.5, 15, 6.5], [9.5, 17, 9.5], {s: dict(iron(s), uv=[6.5, 0, 9.5, 2]) if s not in ('up', 'down') else iron(s) for s in SIDES}),
    ]
    elements += look.gauges(atm, box=(3, 2, 13, 12), face=1)
    write('assets/%s/models/block/condenser/atm_%d.json' % (ID, atm), {
        'parent': 'minecraft:block/block',
        'textures': {'particle': 'create:block/industrial_iron_block', 'basin': 'create:block/basin',
                     'iron': 'create:block/industrial_iron_block', 'top': 'create:block/industrial_iron_block_top',
                     'gauge': '%s:block/%s' % (ID, look.GAUGE)},
        'elements': elements})


def chamber_model(name, bottom, top):
    """A glass column between iron posts, with an iron cap under the pillar's bottom layer and over its top one."""
    low, high = (3 if bottom else 0), (13 if top else 16)
    side = lambda: {'texture': '#glass'}
    elements = [box([1, low, 1], [15, high, 15], {s: side() for s in SIDES[:4]})]
    for x, z in ((0, 0), (13, 0), (0, 13), (13, 13)):
        post = {s: {'texture': '#iron'} for s in SIDES[:4]}
        elements.append(box([x, low, z], [x + 3, high, z + 3], post))
    cap_faces = lambda y0, y1, inner: dict(
        {s: {'texture': '#cap', 'uv': [0, 0, 16, 3]} for s in SIDES[:4]},
        **{('up' if inner == 'up' else 'down'): {'texture': '#top'}, ('down' if inner == 'up' else 'up'): {'texture': '#top', 'cullface': 'down' if inner == 'up' else 'up'}})
    if bottom:
        elements.append(box([0, 0, 0], [16, 3, 16], cap_faces(0, 3, 'up')))
    if top:
        elements.append(box([0, 13, 0], [16, 16, 16], cap_faces(13, 16, 'down')))
    write('assets/%s/models/block/crystallization_chamber/%s.json' % (ID, name), {
        'parent': 'minecraft:block/block',
        'textures': {'particle': 'create:block/industrial_iron_block', 'iron': 'create:block/industrial_iron_block',
                     'top': 'create:block/industrial_iron_block_top', 'cap': ID + ':block/crystallization_chamber_cap',
                     'glass': ID + ':block/crystallization_chamber_glass'},
        'elements': elements})


DOME = ((2.5, 6, 11.5), (3, 11.5, 13), (4, 13, 14.5), (5, 14.5, 15.5))
"""The Bell Jar's glass, bottom up, each step as how far in from the block's sides it is, where it starts and ends."""


def bell_jar_model(atm):
    """An industrial iron plate with a riveted rim, a glass dome in steps on it and an iron knob on top."""
    iron = lambda uv: {'texture': '#iron', 'uv': uv}
    glass = {'texture': '#glass', 'uv': [0, 0, 16, 16]}
    pane = {'texture': '#glass', 'uv': [6, 6, 10, 10]}
    elements = [
        box([1, 0, 1], [15, 5, 15], dict({s: iron([1, 11, 15, 16]) for s in SIDES[:4]},
                                         up={'texture': '#top', 'uv': [1, 1, 15, 15]}, down={'texture': '#top', 'cullface': 'down'})),
        box([2, 5, 2], [14, 6, 14], dict({s: {'texture': '#cap', 'uv': [2, 1, 14, 2]} for s in SIDES[:4]},
                                         up={'texture': '#top', 'uv': [2, 2, 14, 14]})),
    ]
    for i, (inset, low, high) in enumerate(DOME):
        top = i == len(DOME) - 1
        elements.append(box([inset, low, inset], [16 - inset, high, 16 - inset],
                            dict({s: dict(glass) for s in SIDES[:4]}, **({'up': dict(pane)} if top else {}))))
        if not top:
            inner, far = DOME[i + 1][0], 16 - inset
            for start, end in (([inset, high, inset], [far, high, inner]), ([inset, high, 16 - inner], [far, high, far]),
                               ([inset, high, inner], [inner, high, 16 - inner]), ([16 - inner, high, inner], [far, high, 16 - inner])):
                elements.append(box(start, end, {'up': dict(pane)}))
    elements.append(box([7, 15.5, 7], [9, 17, 9], dict({s: iron([7, 0, 9, 1.5]) for s in SIDES[:4]},
                                                       up={'texture': '#top', 'uv': [7, 7, 9, 9]})))
    elements += look.gauges(atm, box=(5.5, 0, 10.5, 5), face=1)
    write('assets/%s/models/block/bell_jar/atm_%d.json' % (ID, atm), {
        'parent': 'minecraft:block/block',
        'textures': {'particle': 'create:block/industrial_iron_block', 'iron': 'create:block/industrial_iron_block',
                     'top': 'create:block/industrial_iron_block_top', 'cap': ID + ':block/crystallization_chamber_cap',
                     'glass': ID + ':block/bell_jar_glass', 'gauge': '%s:block/%s' % (ID, look.GAUGE)},
        'elements': elements})


def pearl_model():
    """A pearl 4 pixels across, standing on the middle of the block's floor: three crossed boxes, each face showing the
    part of the pearl's picture it covers, as if the picture were held in front of it."""
    def uv(a0, a1, b0, b1, flip):
        return [2 + (a0 - 6) * 3, 2 + ((4 - b1) if flip else (b0 - 6)) * 3, 2 + (a1 - 6) * 3, 2 + ((4 - b0) if flip else (b1 - 6)) * 3]
    elements = []
    for (x0, y0, z0), (x1, y1, z1) in (((6, 1, 7), (10, 3, 9)), ((7, 1, 6), (9, 3, 10)), ((7, 0, 7), (9, 4, 9))):
        faces = {s: {'texture': '#pearl', 'uv': uv(x0, x1, y0, y1, True)} for s in ('north', 'south')}
        faces.update({s: {'texture': '#pearl', 'uv': uv(z0, z1, y0, y1, True)} for s in ('east', 'west')})
        faces.update({s: {'texture': '#pearl', 'uv': uv(x0, x1, z0, z1, False)} for s in ('up', 'down')})
        elements.append(box([x0, y0, z0], [x1, y1, z1], faces))
    write('assets/%s/models/block/bell_jar/pearl.json' % ID, {
        'textures': {'particle': ID + ':block/bell_jar_pearl', 'pearl': ID + ':block/bell_jar_pearl'}, 'elements': elements})


def recipes():
    write('data/%s/recipe/condenser.json' % ID, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['SPS', 'SBS', 'S S'],
        'key': {'S': 'create:iron_sheet', 'P': 'create:fluid_pipe', 'B': 'create:basin'},
        'result': {'id': '%s:condenser' % ID, 'count': 1}})
    write('data/%s/recipe/crystallization_chamber.json' % ID, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['SGS', 'GTG', 'SGS'],
        'key': {'S': 'create:iron_sheet', 'G': 'minecraft:glass', 'T': 'create:fluid_tank'},
        'result': {'id': '%s:crystallization_chamber' % ID, 'count': 2}})
    write('data/%s/recipe/bell_jar.json' % ID, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['GGG', 'GHG', 'IVI'],
        'key': {'G': 'minecraft:glass', 'H': '%s:hadalite_shard' % ID, 'I': 'create:iron_sheet', 'V': '%s:vacuum_line' % ID},
        'result': {'id': '%s:bell_jar' % ID, 'count': 1}})


def main():
    global args
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--create', default=None)
    parser.add_argument('--minecraft', default=MINECRAFT)
    args = parser.parse_args()
    create = zipfile.ZipFile(args.create or sorted(j for j in glob.glob(CREATE) if 'sources' not in j)[-1])
    textures(create, zipfile.ZipFile(args.minecraft))

    for atm in range(STEPS + 1):
        condenser_model(atm)
    write('assets/%s/blockstates/condenser.json' % ID, {'variants': {
        'atm=%d' % atm: {'model': '%s:block/condenser/atm_%d' % (ID, atm)} for atm in range(STEPS + 1)}})

    shapes = {'single': (True, True), 'bottom': (True, False), 'middle': (False, False), 'top': (False, True)}
    for name, (bottom, top) in shapes.items():
        chamber_model(name, bottom, top)
    variants = {}
    for storey in range(5):
        for top in (False, True):
            shape = ('single' if top else 'bottom') if storey == 0 else ('top' if top else 'middle')
            variants['storey=%d,top=%s' % (storey, str(top).lower())] = {'model': '%s:block/crystallization_chamber/%s' % (ID, shape)}
    write('assets/%s/blockstates/crystallization_chamber.json' % ID, {'variants': variants})

    for atm in range(STEPS + 1):
        bell_jar_model(atm)
    pearl_model()
    write('assets/%s/blockstates/bell_jar.json' % ID, {'variants': {
        'atm=%d' % atm: {'model': '%s:block/bell_jar/atm_%d' % (ID, atm)} for atm in range(STEPS + 1)}})

    for name, model in (('condenser', 'condenser/atm_0'), ('crystallization_chamber', 'crystallization_chamber/single'),
                        ('bell_jar', 'bell_jar/atm_0')):
        write('assets/%s/items/%s.json' % (ID, name), {'model': {'type': 'minecraft:model', 'model': '%s:block/%s' % (ID, model)}})
    for name in NAMES:
        entry = {'type': 'minecraft:item', 'name': '%s:%s' % (ID, name)}
        if name in KEEPS_PRESSURE:
            entry['modifier'] = {'type': 'minecraft:copy_components', 'source': 'block_entity', 'include': [ID + ':stored_pressure']}
        write('data/%s/loot_table/blocks/%s.json' % (ID, name), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0, 'condition': {'type': 'minecraft:survives_explosion'},
                       'entries': [entry]}],
            'random_sequence': '%s:blocks/%s' % (ID, name)})
    recipes()

    path = os.path.join(ROOT, 'data/minecraft/tags/block/mineable/pickaxe.json')
    ours = ['%s:%s' % (ID, name) for name in NAMES]
    values = json.load(open(path))['values']
    write(os.path.relpath(path, ROOT), {'values': values + [v for v in ours if v not in values]})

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
    lang.update(LANG)
    with open(path, 'w') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')


if __name__ == '__main__':
    main()
