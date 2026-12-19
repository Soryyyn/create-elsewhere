"""Writes the JSON of the Ruins' blocks: blockstates, block and item models, loot tables, recipes and the tags they are
in. Worldgen data is written by hand.

Run: python3 -I tools/ruins_data.py (writes over what it wrote before)"""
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


def colour(rgb):
    return rgb - 0x1000000


def main():
    for name in ('fallstone', 'fallstone_bricks', 'cracked_fallstone_bricks', 'chiseled_fallstone'):
        cube(name)
    family('fallstone', 'fallstone', ('stairs', 'slab', 'wall'))
    family('fallstone_bricks', 'fallstone_brick', ('stairs', 'slab', 'wall'), ('fallstone',))

    column = {'end': BLOCK + 'fallstone_pillar_top', 'side': BLOCK + 'fallstone_pillar'}
    model('fallstone_pillar', {'parent': 'minecraft:block/cube_column', 'textures': column})
    model('fallstone_pillar_horizontal', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': column})
    state('fallstone_pillar', {'variants': {
        'axis=y': {'model': BLOCK + 'fallstone_pillar'},
        'axis=x': {'model': BLOCK + 'fallstone_pillar_horizontal', 'x': 90, 'y': 90},
        'axis=z': {'model': BLOCK + 'fallstone_pillar_horizontal', 'x': 90}}})
    item('fallstone_pillar', BLOCK + 'fallstone_pillar')
    drops('fallstone_pillar')

    for name in ('upwell', 'flickerturf'):
        model(name, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
            'bottom': BLOCK + 'fallstone', 'side': BLOCK + name, 'top': BLOCK + name + '_top'}})
        item(name, BLOCK + name)
    state('upwell', {'variants': {'': {'model': BLOCK + 'upwell'}}})
    drops('upwell')
    state('flickerturf', {'variants': {'': [{'model': BLOCK + 'flickerturf'}] + [
        {'model': BLOCK + 'flickerturf', 'y': y} for y in (90, 180, 270)]}})
    drops('flickerturf', {'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': ID + ':flickerturf'},
        {'type': 'minecraft:item', 'condition': {'type': 'minecraft:survives_explosion'}, 'name': ID + ':fallstone'}]})

    model('flickergrass', {'parent': 'minecraft:block/cross', 'textures': {'cross': BLOCK + 'flickergrass'}})
    state('flickergrass', {'variants': {'': {'model': BLOCK + 'flickergrass'}}})
    write('assets/%s/models/item/flickergrass.json' % ID, {
        'parent': 'minecraft:item/generated', 'textures': {'layer0': BLOCK + 'flickergrass'}})
    item('flickergrass', ID + ':item/flickergrass')
    drops('flickergrass', {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_shear', 'name': ID + ':flickergrass'})

    shaped('fallstone_bricks', ['##', '##'], {'#': 'fallstone'}, 4)
    shaped('chiseled_fallstone', ['#', '#'], {'#': 'fallstone_brick_slab'}, 1)
    shaped('fallstone_pillar', ['#', '#'], {'#': 'fallstone_bricks'}, 2)
    for result in ('fallstone_bricks', 'chiseled_fallstone', 'fallstone_pillar'):
        cut(result, 'fallstone')
    recipe('cracked_fallstone_bricks', {
        'type': 'minecraft:smelting', 'category': 'blocks', 'cookingtime': 200, 'experience': 0.1,
        'ingredient': ID + ':fallstone_bricks', 'result': {'id': ID + ':cracked_fallstone_bricks'}})
    filled('fallstone', 'minecraft:end_stone', 10)
    filled('flickerturf', ID + ':fallstone', 25)

    stone = ['fallstone', 'fallstone_bricks', 'cracked_fallstone_bricks', 'fallstone_pillar', 'chiseled_fallstone']
    shapes = {'stairs': ['fallstone_stairs', 'fallstone_brick_stairs'], 'slabs': ['fallstone_slab', 'fallstone_brick_slab'],
              'walls': ['fallstone_wall', 'fallstone_brick_wall']}
    for tag, names in shapes.items():
        write('data/minecraft/tags/block/%s.json' % tag, ids(names))
        write('data/minecraft/tags/item/%s.json' % tag, ids(names))
    write('data/minecraft/tags/block/blocks_motion_no_leaves.json', ids(stone + ['upwell', 'flickerturf']))
    write('data/%s/tags/block/flicker_grows_on.json' % ID, {
        'values': ['minecraft:end_stone'] + ids(stone + ['flickerturf'])['values']})
    write('data/minecraft/tags/block/mineable/pickaxe.json', ids(
        ['cloning_chamber', 'abyssal_pulley', 'gloam_gullet', 'gloam_gullet_edge', 'gloam_siphon']
        + stone + ['upwell'] + sum(shapes.values(), [])))
    write('data/minecraft/tags/block/mineable/shovel.json', ids(['flickerturf']))


main()
