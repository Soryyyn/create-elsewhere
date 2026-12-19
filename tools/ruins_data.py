"""Writes the JSON of the Ruins' blocks: blockstates, block and item models, loot tables, recipes and the tags they are
in. Fraying Fallstone Bricks get four models whose upper half is cubes of 4 pixels, fewer and further apart the higher
they are. Worldgen data is written by hand.

Run: python3 -I tools/ruins_data.py (writes over what it wrote before)"""
import json
import os
import random
import re

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
ID = 'create_elsewhere'
BLOCK = ID + ':block/'
ACCENT_JAVA = os.path.join(ROOT, '..', 'java', 'io', 'github', 'soryyyn', 'elsewhere', 'ruins', 'Accent.java')
DYES = {'violet': 'purple'}


def accents():
    """Name, colour and dye of each Accent."""
    with open(ACCENT_JAVA) as f:
        found = re.findall(r'\("(\w+)", 0x(\w{6})\)', f.read())
    return {name: (int(rgb, 16), DYES.get(name, name)) for name, rgb in found}


ACCENTS = accents()


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def model(name, data):
    write('assets/%s/models/block/%s.json' % (ID, name), data)


def state(name, data):
    write('assets/%s/blockstates/%s.json' % (ID, name), data)


def item(name, model_id, tints=None):
    data = {'type': 'minecraft:model', 'model': model_id}
    if tints:
        data['tints'] = [{'type': 'minecraft:constant', 'value': t} for t in tints]
    write('assets/%s/items/%s.json' % (ID, name), {'model': data})


def drops(name, entry=None):
    write('data/%s/loot_table/blocks/%s.json' % (ID, name), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [entry or {
            'type': 'minecraft:item', 'condition': {'type': 'minecraft:survives_explosion'}, 'name': ID + ':' + name}]}],
        'random_sequence': '%s:blocks/%s' % (ID, name)})


def recipe(name, data):
    write('data/%s/recipe/%s.json' % (ID, name), data)


def shaped(name, pattern, key, count):
    recipe(name, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern,
                  'key': {k: ID + ':' + v for k, v in key.items()},
                  'result': {'id': ID + ':' + name, 'count': count}})


def cut(result, source, count=1):
    recipe('%s_from_%s_stonecutting' % (result, source), {
        'type': 'minecraft:stonecutting', 'ingredient': ID + ':' + source,
        'result': {'id': ID + ':' + result, 'count': count}})


def filled(name, source, millibuckets):
    """A Spout pours Gloam on it. Create Fly counts 81 to the millibucket."""
    recipe('filling/' + name, {
        'type': 'create:filling', 'ingredient': source,
        'fluid_ingredient': {'type': 'fluid_stack', 'amount': 81 * millibuckets, 'fluid': ID + ':gloam'},
        'result': {'id': ID + ':' + name}})


def cube(name, texture=None):
    model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': BLOCK + (texture or name)}})
    state(name, {'variants': {'': {'model': BLOCK + name}}})
    item(name, BLOCK + name)
    drops(name)


def stairs(name, full):
    textures = {side: BLOCK + full for side in ('bottom', 'top', 'side')}
    for suffix, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
        model(name + suffix, {'parent': 'minecraft:block/' + parent, 'textures': textures})
    variants = {}
    for facing, y in {'east': 0, 'south': 90, 'west': 180, 'north': 270}.items():
        for half in ('bottom', 'top'):
            for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                turn = y
                if shape.endswith('left') and half == 'bottom':
                    turn -= 90
                if shape.endswith('right') and half == 'top':
                    turn += 90
                variant = {'model': BLOCK + name + ('' if shape == 'straight' else '_' + shape.split('_')[0])}
                if half == 'top':
                    variant['x'] = 180
                if turn % 360:
                    variant['y'] = turn % 360
                if len(variant) > 1:
                    variant['uvlock'] = True
                variants['facing=%s,half=%s,shape=%s' % (facing, half, shape)] = variant
    state(name, {'variants': variants})
    item(name, BLOCK + name)
    drops(name)
    shaped(name, ['#  ', '## ', '###'], {'#': full}, 4)


def slab(name, full):
    textures = {side: BLOCK + full for side in ('bottom', 'top', 'side')}
    model(name, {'parent': 'minecraft:block/slab', 'textures': textures})
    model(name + '_top', {'parent': 'minecraft:block/slab_top', 'textures': textures})
    state(name, {'variants': {'type=bottom': {'model': BLOCK + name}, 'type=top': {'model': BLOCK + name + '_top'},
                              'type=double': {'model': BLOCK + full}}})
    item(name, BLOCK + name)
    drops(name, {'type': 'minecraft:item', 'name': ID + ':' + name, 'modifier': [
        {'type': 'minecraft:set_count', 'count': 2, 'condition': {
            'type': 'minecraft:match_block', 'blocks': ID + ':' + name, 'state': {'type': 'double'}}},
        {'type': 'minecraft:explosion_decay'}]})
    shaped(name, ['###'], {'#': full}, 6)


def wall(name, full):
    for suffix, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'),
                           ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')):
        model(name + suffix, {'parent': 'minecraft:block/' + parent, 'textures': {'wall': BLOCK + full}})
    parts = [{'apply': {'model': BLOCK + name + '_post'}, 'when': {'up': 'true'}}]
    for height, suffix in (('low', '_side'), ('tall', '_side_tall')):
        for i, side in enumerate(('north', 'east', 'south', 'west')):
            apply = {'model': BLOCK + name + suffix, 'uvlock': True}
            if i:
                apply['y'] = 90 * i
            parts.append({'apply': apply, 'when': {side: height}})
    state(name, {'multipart': parts})
    item(name, BLOCK + name + '_inventory')
    drops(name)
    shaped(name, ['###', '###'], {'#': full}, 6)


def family(full, base, kinds, also_from=()):
    """Stairs, slabs and walls of {@code full}, crafted or cut from it or from the stone it is made of."""
    for kind in kinds:
        name = base + '_' + kind
        {'stairs': stairs, 'slab': slab, 'wall': wall}[kind](name, full)
        for source in (full, *also_from):
            cut(name, source, 2 if kind == 'slab' else 1)


def cubes(seed):
    """The upper half of a brick block as cubes of 4 pixels: higher ones are fewer, smaller and further out."""
    rng = random.Random(seed)
    elements = [box((0, 0, 0), (16, 6, 16), full=True)]
    for layer, (share, size, out) in enumerate(((0.92, 4, 0), (0.62, 3.6, 0.35), (0.3, 3, 1.0))):
        for cx in range(4):
            for cz in range(4):
                if rng.random() > share:
                    continue
                y = 6 + layer * 4 + (rng.random() * 1.4 if layer else 0)
                mid = [4 * c + 2 + (c - 1.5) * out * rng.uniform(0.3, 1) for c in (cx, cz)]
                lo = (max(0, mid[0] - size / 2), y, max(0, mid[1] - size / 2))
                hi = (min(16, mid[0] + size / 2), min(17.5, y + size), min(16, mid[1] + size / 2))
                elements.append(box(lo, hi))
    return elements


def box(lo, hi, full=False):
    lo, hi = [round(v, 2) for v in lo], [round(v, 2) for v in hi]
    x0, y0, z0, x1, y1, z1 = *lo, *hi
    v0, v1 = max(0, 16 - y1), min(16, 16 - y0)
    uvs = {'down': [x0, z0, x1, z1], 'up': [x0, z0, x1, z1], 'north': [16 - x1, v0, 16 - x0, v1],
           'south': [x0, v0, x1, v1], 'west': [z0, v0, z1, v1], 'east': [16 - z1, v0, 16 - z0, v1]}
    faces = {side: {'uv': [round(c, 2) for c in uv], 'texture': '#all'} for side, uv in uvs.items()}
    if full:
        for side in ('down', 'north', 'south', 'west', 'east'):
            faces[side]['cullface'] = side
    return {'from': lo, 'to': hi, 'faces': faces}


def plant(name, light=11):
    """Crossed planes that shine: the plant in its place's colour, its tips in another."""
    elements = []
    for layer, tint in (('plant', 0), ('tips', 1)):
        for lo, hi, sides in (([0.8, 0, 8], [15.2, 16, 8], ('north', 'south')),
                              ([8, 0, 0.8], [8, 16, 15.2], ('west', 'east'))):
            elements.append({'from': lo, 'to': hi, 'light_emission': light, 'shade_direction_override': 'up',
                             'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True},
                             'faces': {side: {'uv': [0, 0, 16, 16], 'texture': '#' + layer, 'tintindex': tint}
                                       for side in sides}})
    model(name, {'ambientocclusion': False, 'textures': {
        'particle': BLOCK + name, 'plant': BLOCK + name, 'tips': BLOCK + name + '_tips'}, 'elements': elements})


def flat(name, texture, tints):
    write('assets/%s/models/item/%s.json' % (ID, name), {'parent': 'minecraft:item/generated', 'textures': {
        'layer0': BLOCK + texture, 'layer1': BLOCK + texture + '_tips'}})
    item(name, '%s:item/%s' % (ID, name), tints)


def ids(names):
    return {'values': ['%s:%s' % (ID, name) for name in names]}


def colour(rgb):
    return rgb - 0x1000000


def main():
    for name in ('fallstone', 'fallstone_bricks', 'cracked_fallstone_bricks', 'fallstone_tiles', 'chiseled_fallstone',
                 'voidglass'):
        cube(name)
    cube('glyph_fallstone', 'fallstone')
    model('voidglass_item', {'parent': 'minecraft:block/cube_all', 'textures': {'all': BLOCK + 'voidglass_item'}})
    item('voidglass', BLOCK + 'voidglass_item')
    drops('voidglass', {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch',
                        'name': ID + ':voidglass'})
    family('fallstone', 'fallstone', ('stairs', 'slab', 'wall'))
    family('fallstone_bricks', 'fallstone_brick', ('stairs', 'slab', 'wall'), ('fallstone',))
    family('fallstone_tiles', 'fallstone_tile', ('stairs', 'slab'), ('fallstone', 'fallstone_bricks'))

    column = {'end': BLOCK + 'fallstone_pillar_top', 'side': BLOCK + 'fallstone_pillar'}
    model('fallstone_pillar', {'parent': 'minecraft:block/cube_column', 'textures': column})
    model('fallstone_pillar_horizontal', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': column})
    state('fallstone_pillar', {'variants': {
        'axis=y': {'model': BLOCK + 'fallstone_pillar'},
        'axis=x': {'model': BLOCK + 'fallstone_pillar_horizontal', 'x': 90, 'y': 90},
        'axis=z': {'model': BLOCK + 'fallstone_pillar_horizontal', 'x': 90}}})
    item('fallstone_pillar', BLOCK + 'fallstone_pillar')
    drops('fallstone_pillar')

    ends = ('down', 'up')
    for horizontal in (False, True):
        model('seamlit_fallstone' + '_horizontal' * horizontal, {'parent': 'minecraft:block/block', 'textures': {
            'particle': BLOCK + 'seamlit_fallstone', 'side': BLOCK + 'seamlit_fallstone',
            'end': BLOCK + 'seamlit_fallstone_top', 'seam': BLOCK + 'seam', 'seam_end': BLOCK + 'seam_end'}, 'elements': [
            {'from': [0, 0, 0], 'to': [16, 16, 16], **light, 'faces': {
                side: {'uv': [0, 0, 16, 16], 'texture': ('#%s_end' if light else '#%send') % ('seam' if light else '')
                       if side in ends else '#seam' if light else '#side', 'cullface': side, **tint}
                for side in ('down', 'up', 'north', 'south', 'west', 'east')}}
            for light, tint in (({}, {}), ({'light_emission': 15}, {'tintindex': 0}))]})
    for accent, (rgb, dye) in ACCENTS.items():
        name = accent + '_seamlit_fallstone'
        state(name, {'variants': {
            'axis=y': {'model': BLOCK + 'seamlit_fallstone'},
            'axis=x': {'model': BLOCK + 'seamlit_fallstone_horizontal', 'x': 90, 'y': 90},
            'axis=z': {'model': BLOCK + 'seamlit_fallstone_horizontal', 'x': 90}}})
        item(name, BLOCK + 'seamlit_fallstone', [colour(rgb)])
        drops(name)
        recipe(name, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['###', '#D#', '###'],
                      'key': {'#': ID + ':fallstone_bricks', 'D': 'minecraft:%s_dye' % dye},
                      'result': {'id': ID + ':' + name, 'count': 8}})

    bricks = {'all': BLOCK + 'fallstone_bricks', 'particle': BLOCK + 'fallstone_bricks'}
    models = []
    for i in range(4):
        name = 'fraying_fallstone_bricks_%d' % i
        model(name, {'parent': 'minecraft:block/block', 'textures': bricks, 'elements': cubes(100 + i)})
        models += [{'model': BLOCK + name}, {'model': BLOCK + name, 'y': 180}]
    state('fraying_fallstone_bricks', {'variants': {'': models}})
    item('fraying_fallstone_bricks', BLOCK + 'fraying_fallstone_bricks_0')
    drops('fraying_fallstone_bricks')

    model('drifting_rubble', {'textures': {'particle': BLOCK + 'fallstone_bricks'}})
    state('drifting_rubble', {'variants': {'': {'model': BLOCK + 'drifting_rubble'}}})
    pieces = (((4, 5, 4), 7), ((11.5, 11, 2), 3.5), ((1, 10.5, 9.5), 4), ((10, 1.5, 10), 4), ((2.5, 1, 2), 3),
              ((8, 13, 10), 2.5))
    model('drifting_rubble_item', {'parent': 'minecraft:block/block', 'textures': bricks, 'elements': [
        box(at, [a + s for a, s in zip(at, (w, w * 0.8, w))]) for at, w in pieces]})
    item('drifting_rubble', BLOCK + 'drifting_rubble_item')
    drops('drifting_rubble')

    model('upwell', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
        'bottom': BLOCK + 'fallstone', 'side': BLOCK + 'upwell', 'top': BLOCK + 'upwell_top'}})
    state('upwell', {'variants': {'': {'model': BLOCK + 'upwell'}}})
    item('upwell', BLOCK + 'upwell')
    drops('upwell')

    overlay = {side: {'uv': [0, 0, 16, 16], 'texture': '#overlay', 'tintindex': 0, 'cullface': side}
               for side in ('north', 'south', 'west', 'east')}
    sides = {side: {'uv': [0, 0, 16, 16], 'texture': '#side', 'cullface': side}
             for side in ('down', 'north', 'south', 'west', 'east')}
    for name, glow in (('flickerturf', 6), ('flickerturf_line', 15)):
        model(name, {'parent': 'minecraft:block/block', 'textures': {
        'particle': BLOCK + 'fallstone', 'side': BLOCK + 'fallstone', 'top': BLOCK + 'flickerturf_top',
        'overlay': BLOCK + 'flickerturf_side'}, 'elements': [
        {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': sides},
        {'from': [0, 0, 0], 'to': [16, 16, 16], 'light_emission': glow, 'faces': {
            'up': {'uv': [0, 0, 16, 16], 'texture': '#top', 'tintindex': 0, 'cullface': 'up'}, **overlay}}]})
    state('flickerturf', {'variants': {'line=' + line: [{'model': BLOCK + turf}] + [
        {'model': BLOCK + turf, 'y': y} for y in (90, 180, 270)] for line, turf in
        [('none', 'flickerturf')] + [(accent, 'flickerturf_line') for accent in ACCENTS]}})
    item('flickerturf', BLOCK + 'flickerturf', [colour(0x1787A8)])
    drops('flickerturf', {'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': ID + ':flickerturf'},
        {'type': 'minecraft:item', 'condition': {'type': 'minecraft:survives_explosion'}, 'name': ID + ':fallstone'}]})

    tints = [colour(0x1FA57C), colour(0xE0489E)]
    sheared = {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_shear'}
    plant('flickergrass')
    state('flickergrass', {'variants': {'': {'model': BLOCK + 'flickergrass'}}})
    flat('flickergrass', 'flickergrass', tints)
    drops('flickergrass', {**sheared, 'name': ID + ':flickergrass'})
    plant('tall_flickergrass_bottom')
    plant('tall_flickergrass_top')
    state('tall_flickergrass', {'variants': {'half=lower': {'model': BLOCK + 'tall_flickergrass_bottom'},
                                             'half=upper': {'model': BLOCK + 'tall_flickergrass_top'}}})
    flat('tall_flickergrass', 'tall_flickergrass_top', tints)
    half = lambda name: {'blocks': ID + ':tall_flickergrass', 'state': {'half': name}}
    write('data/%s/loot_table/blocks/tall_flickergrass.json' % ID, {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:all_of', 'terms': [
            {'type': 'minecraft:match_block', **half(this)},
            {'type': 'minecraft:location_check', 'offsetY': offset, 'predicate': {'block': half(other)}}]},
            'entries': [{**sheared, 'name': ID + ':tall_flickergrass'}]}
            for this, other, offset in (('lower', 'upper', 1), ('upper', 'lower', -1))],
        'random_sequence': ID + ':blocks/tall_flickergrass'})
    plant('risevine', 15)
    plant('risevine_plant', 9)
    for name in ('risevine', 'risevine_plant'):
        state(name, {'variants': {'': {'model': BLOCK + name}}})
    flat('risevine', 'risevine', tints)
    drops('risevine')
    drops('risevine_plant', {'type': 'minecraft:item', 'condition': {'type': 'minecraft:survives_explosion'},
                             'name': ID + ':risevine'})

    shaped('fallstone_bricks', ['##', '##'], {'#': 'fallstone'}, 4)
    shaped('fallstone_tiles', ['##', '##'], {'#': 'fallstone_bricks'}, 4)
    shaped('chiseled_fallstone', ['#', '#'], {'#': 'fallstone_brick_slab'}, 1)
    shaped('fallstone_pillar', ['#', '#'], {'#': 'fallstone_bricks'}, 2)
    shaped('drifting_rubble', [' # ', '#C#', ' # '], {'#': 'fallstone', 'C': 'coagulated_gloam'}, 8)
    for result in ('fallstone_bricks', 'fallstone_tiles', 'chiseled_fallstone', 'fallstone_pillar', 'glyph_fallstone'):
        cut(result, 'fallstone')
    cut('fallstone_tiles', 'fallstone_bricks')
    recipe('cracked_fallstone_bricks', {
        'type': 'minecraft:smelting', 'category': 'blocks', 'cookingtime': 200, 'experience': 0.1,
        'ingredient': ID + ':fallstone_bricks', 'result': {'id': ID + ':cracked_fallstone_bricks'}})
    filled('fallstone', 'minecraft:end_stone', 10)
    filled('voidglass', 'minecraft:glass', 25)
    filled('fraying_fallstone_bricks', ID + ':fallstone_bricks', 10)
    filled('flickerturf', ID + ':fallstone', 25)

    solid = ['fallstone', 'fallstone_bricks', 'cracked_fallstone_bricks', 'fallstone_tiles', 'fallstone_pillar',
             'chiseled_fallstone', *(accent + '_seamlit_fallstone' for accent in ACCENTS), 'glyph_fallstone', 'fraying_fallstone_bricks', 'voidglass', 'upwell', 'flickerturf']
    shapes = {'stairs': ['fallstone_stairs', 'fallstone_brick_stairs', 'fallstone_tile_stairs'],
              'slabs': ['fallstone_slab', 'fallstone_brick_slab', 'fallstone_tile_slab'],
              'walls': ['fallstone_wall', 'fallstone_brick_wall']}
    for tag, names in shapes.items():
        write('data/minecraft/tags/block/%s.json' % tag, ids(names))
        write('data/minecraft/tags/item/%s.json' % tag, ids(names))
    write('data/minecraft/tags/block/blocks_motion_no_leaves.json', ids(solid))
    write('data/minecraft/tags/block/climbable.json', ids(['risevine', 'risevine_plant']))
    write('data/%s/tags/block/flicker_grows_on.json' % ID, {'values': ['minecraft:end_stone'] + ids(
        [n for n in solid if n not in ('voidglass', 'upwell', 'fraying_fallstone_bricks')])['values']})
    write('data/minecraft/tags/block/mineable/pickaxe.json', ids(
        ['cloning_chamber', 'abyssal_pulley', 'gloam_gullet', 'gloam_gullet_edge', 'gloam_siphon']
        + [n for n in solid if n != 'flickerturf'] + ['drifting_rubble'] + sum(shapes.values(), [])))
    write('data/minecraft/tags/block/mineable/shovel.json', ids(['flickerturf']))


main()
