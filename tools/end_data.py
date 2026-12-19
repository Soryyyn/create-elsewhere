"""Writes the JSON of the End biomes' blocks: blockstates, block and item models, loot tables, recipes and the tags they are
in. Worldgen data is written by hand.

Run: python3 -I tools/end_data.py (writes over what it wrote before)"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
ID = 'create_elsewhere'
BLOCK = ID + ':block/'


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


def item(name, model_id):
    write('assets/%s/items/%s.json' % (ID, name), {'model': {'type': 'minecraft:model', 'model': model_id}})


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


def cube(name):
    model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': BLOCK + name}})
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


def ids(names):
    return {'values': ['%s:%s' % (ID, name) for name in names]}


def pillar(name):
    column = {'end': BLOCK + name + '_top', 'side': BLOCK + name}
    model(name, {'parent': 'minecraft:block/cube_column', 'textures': column})
    model(name + '_horizontal', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': column})
    state(name, {'variants': {
        'axis=y': {'model': BLOCK + name},
        'axis=x': {'model': BLOCK + name + '_horizontal', 'x': 90, 'y': 90},
        'axis=z': {'model': BLOCK + name + '_horizontal', 'x': 90}}})
    item(name, BLOCK + name)
    drops(name)


def topped(name, below):
    """A block with a top of its own, on another."""
    model(name, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
        'bottom': BLOCK + below, 'side': BLOCK + name, 'top': BLOCK + name + '_top'}})
    item(name, BLOCK + name)


def turf(name, stone):
    topped(name, stone)
    state(name, {'variants': {'': [{'model': BLOCK + name}] + [{'model': BLOCK + name, 'y': y} for y in (90, 180, 270)]}})
    drops(name, {'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': ID + ':' + name},
        {'type': 'minecraft:item', 'condition': {'type': 'minecraft:survives_explosion'}, 'name': ID + ':' + stone}]})


def cross(name, entry=None):
    """A plant of two crossed planes, flat in the hand."""
    model(name, {'parent': 'minecraft:block/cross', 'textures': {'cross': BLOCK + name}})
    state(name, {'variants': {'': {'model': BLOCK + name}}})
    flat_item(name, BLOCK + name)
    drops(name, entry)


def flat_item(name, texture):
    write('assets/%s/models/item/%s.json' % (ID, name), {'parent': 'minecraft:item/generated', 'textures': {'layer0': texture}})
    item(name, ID + ':item/' + name)


def petals(name):
    """Like vanilla's pink petals: one to four on a block."""
    parts = []
    for amount in (1, 2, 3, 4):
        model('%s_%d' % (name, amount), {'parent': 'minecraft:block/flowerbed_%d' % amount, 'textures': {
            'flowerbed': BLOCK + name, 'stem': BLOCK + name + '_stem'}})
        for i, facing in enumerate(('north', 'east', 'south', 'west')):
            when = {'facing': facing}
            if amount > 1:
                when['flower_amount'] = '|'.join(str(more) for more in range(amount, 5))
            apply = {'model': '%s%s_%d' % (BLOCK, name, amount)}
            if i:
                apply['y'] = 90 * i
            parts.append({'apply': apply, 'when': when})
    state(name, {'multipart': parts})
    flat_item(name, ID + ':item/' + name)
    drops(name, {'type': 'minecraft:item', 'name': ID + ':' + name, 'modifier': [
        {'type': 'minecraft:set_count', 'count': amount, 'condition': {
            'type': 'minecraft:match_block', 'blocks': ID + ':' + name, 'state': {'flower_amount': str(amount)}}}
        for amount in (1, 2, 3, 4)] + [{'type': 'minecraft:explosion_decay'}]})


def leaves(name, flower):
    """Like vanilla's: whole with shears or Silk Touch, else now and then a flower."""
    model(name, {'parent': 'minecraft:block/leaves', 'textures': {'all': BLOCK + name}})
    state(name, {'variants': {'': {'model': BLOCK + name}}})
    item(name, BLOCK + name)
    drops(name, {'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': ID + ':' + name, 'condition': {
            'type': 'minecraft:any_of', 'terms': ['minecraft:tool/can_shear', 'minecraft:tool/can_silk_touch']}},
        {'type': 'minecraft:item', 'name': ID + ':' + flower, 'condition': {
            'type': 'minecraft:all_of', 'terms': [{'type': 'minecraft:survives_explosion'}, {
                'type': 'minecraft:table_bonus', 'chances': [0.05, 0.0625, 0.083333336, 0.1],
                'enchantment': 'minecraft:fortune'}]}}]})


def land(stone, plant, poured_on):
    """The blocks of one biome. A Spout makes its stone from a vanilla one."""
    bricks, brick, cracked, chiseled = stone + '_bricks', stone + '_brick', 'cracked_%s_bricks' % stone, 'chiseled_' + stone
    for name in (stone, bricks, cracked, chiseled):
        cube(name)
    family(stone, stone, ('stairs', 'slab', 'wall'))
    family(bricks, brick, ('stairs', 'slab', 'wall'), (stone,))
    pillar(stone + '_pillar')
    turf(plant + 'turf', stone)
    cross(plant + 'grass', {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_shear', 'name': '%s:%sgrass' % (ID, plant)})
    cross(plant + 'bell')
    petals(plant + 'petals')
    leaves(plant + 'leaves', plant + 'bell')
    cube(plant + 'bloom')

    shaped(bricks, ['##', '##'], {'#': stone}, 4)
    shaped(chiseled, ['#', '#'], {'#': brick + '_slab'}, 1)
    shaped(stone + '_pillar', ['#', '#'], {'#': bricks}, 2)
    shaped(plant + 'bloom', ['##', '##'], {'#': plant + 'bell'}, 1)
    for result in (bricks, chiseled, stone + '_pillar'):
        cut(result, stone)
    recipe(cracked, {
        'type': 'minecraft:smelting', 'category': 'blocks', 'cookingtime': 200, 'experience': 0.1,
        'ingredient': ID + ':' + bricks, 'result': {'id': ID + ':' + cracked}})
    filled(stone, poured_on, 10)
    filled(plant + 'turf', ID + ':' + stone, 25)


LANDS = (('fallstone', 'flicker', 'minecraft:end_stone'), ('spirestone', 'dusk', 'minecraft:dripstone_block'),
         ('stepstone', 'deep', 'minecraft:basalt'))


def main():
    for names in LANDS:
        land(*names)
    topped('upwell', 'fallstone')
    state('upwell', {'variants': {'': {'model': BLOCK + 'upwell'}}})
    drops('upwell')
    model('gloamthorn', {'parent': 'minecraft:block/pointed_dripstone', 'textures': {'cross': BLOCK + 'gloamthorn'}})
    state('gloamthorn', {'variants': {'': {'model': BLOCK + 'gloamthorn'}}})
    flat_item('gloamthorn', BLOCK + 'gloamthorn')
    drops('gloamthorn')

    stones = [names[0] for names in LANDS]
    turfs, bells, blooms = ([names[1] + kind for names in LANDS] for kind in ('turf', 'bell', 'bloom'))
    full = [form % stone for stone in stones for form in ('%s', '%s_bricks', 'cracked_%s_bricks', '%s_pillar', 'chiseled_%s')]
    shapes = {kind + ending: [stone + part + kind for stone in stones for part in ('_', '_brick_')]
              for kind, ending in (('stairs', ''), ('slab', 's'), ('wall', 's'))}
    for tag, names in shapes.items():
        write('data/minecraft/tags/block/%s.json' % tag, ids(names))
        write('data/minecraft/tags/item/%s.json' % tag, ids(names))
    write('data/minecraft/tags/block/blocks_motion_no_leaves.json', ids(full + turfs + blooms + ['upwell']))
    for kind in ('block', 'item'):
        write('data/minecraft/tags/%s/small_flowers.json' % kind, ids(bells))
        write('data/minecraft/tags/%s/leaves.json' % kind, ids([names[1] + 'leaves' for names in LANDS]))
    write('data/minecraft/tags/block/mineable/hoe.json', ids(blooms))
    for part in ('plant', 'flower'):
        write('data/minecraft/tags/block/supports_chorus_%s.json' % part, ids(turfs))
    write('data/%s/tags/block/end_grass_grows_on.json' % ID, {'values': ['minecraft:end_stone'] + ids(full + turfs)['values']})
    write('data/minecraft/tags/block/mineable/pickaxe.json', ids(
        ['cloning_chamber', 'abyssal_pulley', 'unmaker', 'gloam_gullet', 'gloam_gullet_edge', 'gloam_siphon']
        + full + ['upwell', 'gloamthorn'] + sum(shapes.values(), [])))
    write('data/minecraft/tags/block/mineable/shovel.json', ids(turfs))


main()
