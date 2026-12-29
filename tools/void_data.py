"""Writes the JSON of the void's blocks: blockstates, block and item models, loot tables, names and the tags they are in.

Run: python3 -I tools/void_data.py (writes over what it wrote before)"""
import json
import os
import zipfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
ID = 'create_elsewhere'
BLOCK = ID + ':block/'
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
NAMES = {
    'driftstone': 'Driftstone', 'driftstone_bricks': 'Driftstone Bricks', 'undermoss': 'Undermoss', 'undermoss_strands': 'Undermoss Strands',
    'plumbwood_log': 'Plumbwood Log', 'plumbwood_planks': 'Plumbwood Planks', 'plumbwood_slab': 'Plumbwood Slab', 'plumbwood_fence': 'Plumbwood Fence',
    'plumbwood_leaves': 'Plumbwood Leaves', 'plumbvine': 'Plumbvine', 'plumbglobe': 'Plumbglobe',
    'dark_driftstone': 'Dark Driftstone', 'dark_driftstone_bricks': 'Dark Driftstone Bricks', 'tidestone': 'Tidestone', 'tidestone_bricks': 'Tidestone Bricks',
    'hull_casing': 'Hull Casing',
    'driftsilver_ore': 'Driftsilver Ore', 'driftsilver_block': 'Block of Driftsilver', 'umbrite_block': 'Block of Umbrite',
    'umbrite_cluster': 'Umbrite Cluster', 'umbrite_lamp': 'Umbrite Lamp', 'hadalite_block': 'Block of Hadalite',
    'hadalite_cluster': 'Hadalite Cluster', 'pelagite_block': 'Block of Pelagite', 'pelagite_cluster': 'Pelagite Cluster',
    'littorite_block': 'Block of Littorite', 'littorite_cluster': 'Littorite Cluster'}

ITEMS = {'raw_driftsilver': 'Raw Driftsilver', 'driftsilver_ingot': 'Driftsilver Ingot', 'umbrite_shard': 'Umbrite Shard',
         'hadalite_shard': 'Hadalite Shard', 'abyssal_glue': 'Abyssal Glue', 'end_stone_dust': 'End Stone Dust',
         'pelagite_dust': 'Pelagite Dust', 'umbrite_dust': 'Umbrite Dust', 'hadalite_dust': 'Hadalite Dust',
         'littorite_shard': 'Littorite Shard', 'pelagite_shard': 'Pelagite Shard', 'littorite_dust': 'Littorite Dust',
         'littorite_cable': 'Littorite Cable', 'pelagite_cable': 'Pelagite Cable', 'umbrite_cable': 'Umbrite Cable'}
CRYSTALS = ('littorite', 'pelagite', 'umbrite', 'hadalite')
CABLES = {'littorite': ('the Shallows', -128), 'pelagite': ('the Lightless', -320), 'umbrite': ('the bottom', -512)}


def between(least, most):
    return least if least == most else {'type': 'minecraft:uniform', 'min': least, 'max': most}


def pool(least, most, *entries):
    return {'rolls': between(least, most), 'entries': list(entries)}


def nothing(weight):
    return {'type': 'minecraft:empty', 'weight': weight}


def some(item_id, least, most, weight, *changes):
    """An entry of a loot table: so many of an item, and how often it comes up."""
    count = [{'type': 'minecraft:set_count', 'count': between(least, most)}] if most > 1 else []
    return {'type': 'minecraft:item', 'name': item_id if ':' in item_id else 'minecraft:' + item_id, 'weight': weight,
            **({'modifier': count + list(changes)} if count or changes else {})}


def ours(name, *rest):
    return some(ID + ':' + name, *rest)


WORN = {'type': 'minecraft:set_damage', 'damage': between(0.15, 0.7)}
ENCHANTED = {'type': 'minecraft:enchant_with_levels', 'levels': between(20, 39), 'options': '#minecraft:on_random_loot'}
CHESTS = {
    'hut': [
        pool(3, 6, some('chorus_fruit', 2, 6, 10), some('glow_berries', 2, 6, 10), some('string', 1, 4, 7), some('iron_chain', 2, 5, 7),
             some('leather', 1, 3, 5), some('create:andesite_alloy', 2, 6, 6), ours('raw_driftsilver', 1, 4, 8), ours('umbrite_lamp', 1, 2, 4),
             ours('plumbglobe', 1, 3, 4), some('book', 1, 2, 3)),
        pool(1, 1, nothing(6), some('ender_pearl', 1, 3, 3), some('spyglass', 1, 1, 1))],
    'lost_rig': [
        pool(4, 7, some('create:andesite_alloy', 3, 8, 10), some('create:shaft', 2, 6, 8), some('create:cogwheel', 1, 4, 8),
             some('create:large_cogwheel', 1, 2, 5), some('copper_ingot', 3, 9, 8), some('iron_ingot', 2, 6, 8), some('iron_chain', 2, 6, 6),
             ours('umbrite_dust', 2, 5, 6), ours('driftsilver_ingot', 1, 3, 4)),
        pool(1, 1, nothing(5), some('diamond', 1, 2, 2), some('create:goggles', 1, 1, 1))],
    'digging': [
        pool(3, 6, ours('umbrite_dust', 3, 8, 12), ours('raw_driftsilver', 2, 6, 6), some('rail', 4, 12, 6), some('iron_ingot', 1, 4, 5),
             some('iron_pickaxe', 1, 1, 4, WORN), some('tnt', 1, 3, 3), some('glow_berries', 1, 4, 5))],
    'ruins': [
        pool(3, 5, ours('hadalite_dust', 2, 6, 12), ours('driftsilver_ingot', 3, 7, 10), some('diamond', 1, 4, 6),
             some('ender_pearl', 2, 4, 5), ours('stabilized_matter', 1, 3, 5), some('book', 1, 1, 6, ENCHANTED)),
        pool(1, 1, nothing(5), some('shulker_shell', 1, 2, 2), some('netherite_scrap', 1, 1, 1),
             some('diamond_helmet', 1, 1, 1, ENCHANTED), some('diamond_boots', 1, 1, 1, ENCHANTED))]}

ENTITIES = {'comet': 'Comet'}

WEATHERS = {'clear': 'Clear', 'comet_shower': 'Comet Shower', 'pressure_wind': 'Pressure Wind', 'black_frost': 'Black Frost'}
SOUNDS = {'entity.comet.strike': 'Comet strikes', 'entity.comet.burst': 'Comet bursts',
          'entity.comet.fall': 'Comet falls', 'weather.black_frost.freezes': 'Mob freezes', 'weather.black_frost.thaws': 'Mob breaks out of the ice',
          'contraption.groan': 'Contraption groans',
          'contraption.creak': 'Block creaks', 'contraption.break': 'Block breaks off',
          'effect.void_resistance.creak': 'The void presses in',
          'weather.comet_shower.nears': 'Thunder rolls far off',
          'weather.pressure_wind.nears': 'Pressure drops', 'weather.black_frost.nears': 'Ice cracks far off', 'weather.pressure_wind.breath': 'Wind draws in',
          'weather.pressure_wind.gust': 'Gust blows'}
# the void's own blocks hold by themselves, and its machines have to
WITHSTANDS = ('void_dome', 'void_lung', 'atmospheric_engine', 'vacuum_line', 'vacuum_pump', 'vacuum_tank', 'creative_vacuum_tank', 'vacuum_canister', 'canister_pump', 'canister_rack', 'foot_valve',
              'vacuum_regulator', 'vacuum_gauge', 'intake')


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


def flat_item(name, texture):
    write('assets/%s/models/item/%s.json' % (ID, name), {'parent': 'minecraft:item/generated', 'textures': {'layer0': texture}})
    item(name, ID + ':item/' + name)


def drops(name):
    write('data/%s/loot_table/blocks/%s.json' % (ID, name), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'condition': {'type': 'minecraft:survives_explosion'}, 'name': ID + ':' + name}]}],
        'random_sequence': '%s:blocks/%s' % (ID, name)})


SIDES = ('down', 'up', 'north', 'south', 'west', 'east')


def box(texture, sides=SIDES, **more):
    """A whole block's faces, as one element of a model."""
    return {'from': [0, 0, 0], 'to': [16, 16, 16], **more,
            'faces': {side: {'texture': texture, 'cullface': side} for side in sides}}


def crossed(texture, **more):
    """Vanilla's cross, as elements."""
    turn = {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True}
    return [{'from': a, 'to': b, 'rotation': turn, 'shade': False, **more,
             'faces': {side: {'uv': [0, 0, 16, 16], 'texture': texture} for side in sides}}
            for a, b, sides in (([0.8, 0, 8], [15.2, 16, 8], ('north', 'south')), ([8, 0, 0.8], [8, 16, 15.2], ('west', 'east')))]


def glowing(name, light):
    """A block that is never darker than this light."""
    model(name, {'parent': 'minecraft:block/block', 'textures': {'all': BLOCK + name, 'particle': BLOCK + name},
                 'elements': [box('#all', light_emission=light)]})


def ore(name):
    """Its brightest pixels shine on their own."""
    model(name, {'parent': 'minecraft:block/block',
                 'textures': {'all': BLOCK + name, 'glow': BLOCK + name + '_glow', 'particle': BLOCK + name},
                 'elements': [box('#all'), box('#glow', light_emission=15)]})


def cube(name):
    model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': BLOCK + name}})
    state(name, {'variants': {'': {'model': BLOCK + name}}})
    item(name, BLOCK + name)


def stones():
    for rock in ('driftstone', 'dark_driftstone', 'tidestone'):
        bricks = rock + '_bricks'
        # Rotating a brick block would turn the courses on the floor as well.
        choices = []
        for suffix in ('', '_2', '_3', '_4'):
            part = bricks + suffix
            model(part, {'parent': 'minecraft:block/cube_all', 'textures': {'all': BLOCK + part}})
            choices.append({'model': BLOCK + part})
        state(bricks, {'variants': {'': choices}})
        item(bricks, BLOCK + bricks)

        column = rock != 'driftstone'
        sides = [BLOCK + rock + suffix for suffix in ('', '_other' if rock == 'tidestone' else '_2', '_3', '_4')]
        end = BLOCK + rock + '_top' if column else sides[0]
        compass = ('north', 'east', 'south', 'west')
        textures = {'particle': sides[0], 'up': end, 'down': end, **dict(zip(compass, sides))}
        model(rock, {'parent': 'minecraft:block/cube', 'textures': textures})
        if rock == 'tidestone':
            other = {**textures, **dict(zip(compass, sides[1:] + sides[:1]))}
            model('tidestone_other', {'parent': 'minecraft:block/cube', 'textures': other})
            choices = [{'model': BLOCK + rock + suffix, 'y': y} for y in (0, 180) for suffix in ('', '_other')]
        else:
            model(rock + '_mirrored', {'parent': 'minecraft:block/cube_mirrored', 'textures': textures})
            choices = [{'model': BLOCK + rock + suffix, 'y': y} for suffix in ('', '_mirrored') for y in (0, 90, 180, 270)]
        variants = {'axis=y' if column else '': choices}
        if column:
            horizontal = []
            for suffix, side in zip(('', '_2', '_3', '_4'), sides):
                part = rock + '_horizontal' + suffix
                model(part, {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'end': end, 'side': side}})
                horizontal.append({'model': BLOCK + part, 'x': 90})
            variants['axis=z'] = horizontal
            variants['axis=x'] = [dict(part, y=90) for part in horizontal]
        state(rock, {'variants': variants})
        item(rock, BLOCK + rock)


def cluster(name):
    # full light (15) flattens the pale crystals to white in the dark, 11 still glows and keeps their two sides apart
    planes = crossed('#cross', light_emission=11)
    for face in planes[1]['faces'].values():
        face['texture'] = '#cross_2'
    model(name, {'ambientocclusion': False,
                 'textures': {'cross': BLOCK + name, 'cross_2': BLOCK + name + '_2', 'particle': BLOCK + name},
                 'elements': planes})
    turned = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 90},
              'west': {'x': 90, 'y': 270}}
    state(name, {'variants': {'facing=' + side: {'model': BLOCK + name, **turn} for side, turn in turned.items()}})
    flat_item(name, BLOCK + name)


def like_oak(part):
    """Vanilla's oak block of that kind, in Plumbwood."""
    name = 'plumbwood_' + part
    with zipfile.ZipFile(JAR) as jar:
        def taken(path):
            text = jar.read(path).decode()
            return json.loads(text.replace('minecraft:block/oak_planks', BLOCK + 'plumbwood_planks')
                              .replace('minecraft:block/oak_' + part, BLOCK + name).replace('minecraft:oak_' + part, ID + ':' + name)
                              .replace('minecraft:blocks/oak_' + part, ID + ':blocks/' + name))
        if part == 'fence':
            state(name, taken('assets/minecraft/blockstates/oak_fence.json'))
        item(name, BLOCK + name + ('_inventory' if part == 'fence' else ''))
        write('data/%s/loot_table/blocks/%s.json' % (ID, name), taken('data/minecraft/loot_table/blocks/oak_%s.json' % part))


def like(kind, of, names):
    """A JSON file of vanilla's, with other names in it."""
    with zipfile.ZipFile(JAR) as jar:
        text = jar.read('data/minecraft/%s/%s.json' % (kind, of)).decode()
    for a, b in names.items():
        text = text.replace('minecraft:%s"' % a, '%s:%s"' % (ID, b))
    return json.loads(text)


def materials():
    """Their items, what ore and crystals drop, and the recipes between them."""
    for name in ITEMS:
        flat_item(name, ID + ':item/' + name)
    write('data/%s/loot_table/blocks/driftsilver_ore.json' % ID, like('loot_table', 'blocks/iron_ore', {
        'iron_ore': 'driftsilver_ore', 'raw_iron': 'raw_driftsilver', 'blocks/iron_ore': 'blocks/driftsilver_ore'}))
    for name in CRYSTALS:
        dust(name + '_cluster', name, 1, 2)
        dust(name + '_block', name, 2, 4, silk=True)
        write('data/%s/recipe/%s_block.json' % (ID, name), like('recipe', 'amethyst_block', {
            'amethyst_shard': name + '_shard', 'amethyst_block': name + '_block'}))
        crushed(name + '_shard', name, 1)
        crushed(name + '_block', name, 4)
    iron = {'raw_iron': 'raw_driftsilver', 'iron_ingot': 'driftsilver_ingot', 'iron_block': 'driftsilver_block'}
    for of, name in (('iron_ingot_from_smelting_raw_iron', 'driftsilver_ingot_from_smelting'),
                     ('iron_ingot_from_blasting_raw_iron', 'driftsilver_ingot_from_blasting'),
                     ('iron_block', 'driftsilver_block'), ('iron_ingot_from_iron_block', 'driftsilver_ingot_from_block')):
        data = like('recipe', of, iron)
        if 'group' in data:
            data['group'] = 'driftsilver_ingot'
        write('data/%s/recipe/%s.json' % (ID, name), data)
    write('data/%s/recipe/item_application/hull_casing.json' % ID, {
        'type': 'create:item_application',
        'target': ['minecraft:deepslate', 'minecraft:cobbled_deepslate', 'minecraft:end_stone', ID + ':driftstone'],
        'ingredient': 'create:iron_sheet', 'results': [{'id': ID + ':hull_casing'}]})


def dust(name, crystal, least, most, silk=False):
    """Mined, a block of crystal gives only its dust, the ores even with Silk Touch."""
    entry = {'type': 'minecraft:item', 'name': '%s:%s_dust' % (ID, crystal), 'modifier': [
        {'type': 'minecraft:set_count', 'count': between(least, most)},
        {'type': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:uniform_bonus_count',
         'parameters': {'bonusMultiplier': 1}},
        {'type': 'minecraft:explosion_decay'}]}
    if silk:
        entry = {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': ID + ':' + name}, entry]}
    write('data/%s/loot_table/blocks/%s.json' % (ID, name), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [entry]}], 'random_sequence': '%s:blocks/%s' % (ID, name)})


def crushed(name, crystal, shards):
    """Crushing Wheels give a dust a shard and half the time a second, as Create's do for amethyst. A Crystallization Chamber grows a shard
    from a dust, so with both a crystal is farmed for vacuum of its strength."""
    dusts = {'id': '%s:%s_dust' % (ID, crystal)}
    if shards > 1:
        dusts['count'] = shards
    write('data/%s/recipe/crushing/%s.json' % (ID, name), {
        'type': 'create:crushing', 'ingredient': '%s:%s' % (ID, name), 'processing_time': 150, 'results': [dusts, {'chance': 0.5, **dusts}]})


def shaped(name, pattern, key, category='misc', count=1):
    write('data/%s/recipe/%s.json' % (ID, name), {
        'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
        'key': {k: v if ':' in v else ID + ':' + v for k, v in key.items()}, 'result': {'id': ID + ':' + name, 'count': count}})


def bricks():
    """Made like vanilla's stone bricks, by hand or in a stonecutter."""
    for stone in ('driftstone', 'dark_driftstone', 'tidestone'):
        shaped(stone + '_bricks', ['##', '##'], {'#': stone}, 'building', 4)
        write('data/%s/recipe/%s_bricks_from_%s_stonecutting.json' % (ID, stone, stone), {
            'type': 'minecraft:stonecutting', 'ingredient': '%s:%s' % (ID, stone), 'result': {'id': '%s:%s_bricks' % (ID, stone)}})


def wood():
    """Plumbwood is worked like oak. Create makes the Mechanical Saw's recipes itself, for any wood named like this."""
    own = {'oak_planks': 'plumbwood_planks', 'oak_slab': 'plumbwood_slab', 'oak_fence': 'plumbwood_fence'}
    planks = like('recipe', 'oak_planks', own)
    planks['ingredients'] = [ID + ':plumbwood_log']
    write('data/%s/recipe/plumbwood_planks.json' % ID, planks)
    for part in ('slab', 'fence'):
        write('data/%s/recipe/plumbwood_%s.json' % (ID, part), like('recipe', 'oak_' + part, own))
    for tag, part in (('logs_that_burn', 'log'), ('planks', 'planks'), ('wooden_slabs', 'slab'), ('wooden_fences', 'fence'), ('leaves', 'leaves')):
        merged_tag('minecraft:' + tag, ['plumbwood_' + part], 'item')


def crystals():
    """The cables, and what the first crystal makes."""
    for name in CABLES:
        shaped(name + '_cable', [' S ', 'SLS', ' S '], {'S': name + '_shard', 'L': 'minecraft:lead'}, 'equipment', 4)
    shaped('void_lung', [' I ', 'STS', ' H '], {
        'I': 'leather_pressure_indicator', 'S': 'littorite_shard', 'T': 'create:fluid_tank', 'H': 'hull_casing'})
    shaped('atmospheric_engine', [' S ', 'EAE', ' H '], {
        'S': 'littorite_shard', 'E': 'airtight_seal', 'A': 'create:andesite_alloy', 'H': 'hull_casing'})


def unstable_matter():
    write('data/%s/recipe/filling/abyssal_glue.json' % ID, {
        'type': 'create:filling', 'ingredient': 'create:super_glue',
        'fluid_ingredient': {'type': 'fluid_stack', 'amount': 20250, 'fluid': ID + ':unstable_matter'}, 'result': {'id': ID + ':abyssal_glue'}})
    dust = {'id': ID + ':end_stone_dust'}
    write('data/%s/recipe/crushing/end_stone.json' % ID, {
        'type': 'create:crushing', 'ingredient': 'minecraft:end_stone', 'processing_time': 250, 'results': [dust, {'chance': 0.5, **dust}]})
    write('data/%s/recipe/mixing/stabilized_matter.json' % ID, {
        'type': 'create:mixing', 'ingredients': [dust['id']] * 4,
        'fluid_ingredients': [{'type': 'fluid_stack', 'amount': 8100, 'fluid': ID + ':unstable_matter'}], 'results': [{'id': ID + ':stabilized_matter'}]})


def potions():
    """Void Resistance is brewed like vanilla's Slow Falling, from Umbrite Dust. Create makes the Mixer's recipes from these."""
    names = {'slow_falling': 'void_resistance', 'long_slow_falling': 'long_void_resistance', 'phantom_membrane': 'umbrite_dust'}
    steps = ['%s_awkward_phantom_membrane' % bottle for bottle in ('potion', 'splash_potion', 'lingering_potion')]
    steps += ['%s_slow_falling_redstone' % bottle for bottle in ('potion', 'splash_potion', 'lingering_potion')]
    steps += [start + potion + end for potion in ('slow_falling', 'long_slow_falling')
              for start, end in (('potion_', '_gunpowder'), ('splash_potion_', '_dragon_breath'))]
    for step in steps:
        own = step.replace('slow_falling', 'void_resistance').replace('phantom_membrane', 'umbrite_dust')
        write('data/%s/recipe/brewing/%s.json' % (ID, own), like('recipe', 'brewing/' + step, names))


def comets():
    for crystal in ('pelagite', 'umbrite', 'hadalite'):
        write('data/%s/loot_table/gameplay/comet/%s.json' % (ID, crystal), {
            'type': 'minecraft:gift',
            'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:random_chance', 'chance': 0.05},
                       'entries': [{'type': 'minecraft:item', 'name': '%s:%s_dust' % (ID, crystal)}]}],
            'random_sequence': '%s:gameplay/comet/%s' % (ID, crystal)})


def chests():
    for name, pools in CHESTS.items():
        write('data/%s/loot_table/chests/%s.json' % (ID, name), {
            'type': 'minecraft:chest', 'pools': pools, 'random_sequence': '%s:chests/%s' % (ID, name)})


def undermoss():
    textures = {'top': BLOCK + 'driftstone', 'bottom': BLOCK + 'undermoss', 'particle': BLOCK + 'undermoss'}
    for side, suffix in zip(SIDES[2:], ('', '_2', '_3', '_4')):
        textures[side] = BLOCK + 'undermoss_side' + suffix
    sides = box('#side', SIDES[2:])
    for side, face in sides['faces'].items():
        face['texture'] = '#' + side
    plain = [box('#top', ('up',)), sides, box('#bottom', ('down',), shade=False)]
    model('undermoss', {'parent': 'minecraft:block/block', 'textures': {**textures, 'glow': BLOCK + 'undermoss_glow'},
                        'elements': plain + [box('#glow', ('down',), shade=False, light_emission=15)]})
    model('undermoss_plain', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': plain})
    state('undermoss', {'variants': {'': [{'model': BLOCK + name, **({'y': y} if y else {}), 'weight': weight}
                                          for name, weight in (('undermoss', 1), ('undermoss_plain', 2)) for y in (0, 90, 180, 270)]}})
    item('undermoss', BLOCK + 'undermoss')
    mirrored = crossed('#cross', light_emission=8)
    for element in mirrored:
        for face in element['faces'].values():
            face['uv'] = [16, 0, 0, 16]
    for name, elements in (('undermoss_strands', crossed('#cross', light_emission=8)), ('undermoss_strands_mirrored', mirrored)):
        model(name, {'ambientocclusion': False, 'textures': {'cross': BLOCK + 'undermoss_strands', 'particle': BLOCK + 'undermoss_strands'},
                     'elements': elements})
    state('undermoss_strands', {'variants': {'': [{'model': BLOCK + 'undermoss_strands'}, {'model': BLOCK + 'undermoss_strands_mirrored'}]}})
    flat_item('undermoss_strands', BLOCK + 'undermoss_strands')


def plumbwood():
    log = BLOCK + 'plumbwood_log'
    item('plumbwood_log', log)
    for suffix in ('', '_2'):
        textures = {'side': log + suffix, 'end': log + '_top' + suffix}
        model('plumbwood_log' + suffix, {'parent': 'minecraft:block/cube_column', 'textures': textures})
        model('plumbwood_log_horizontal' + suffix, {'parent': 'minecraft:block/cube_column_horizontal', 'textures': textures})
    state('plumbwood_log', {'variants': {
        'axis=y': [{'model': log + suffix, 'y': y} for y in (0, 90, 180, 270) for suffix in ('', '_2')],
        'axis=x': [{'model': log + '_horizontal' + suffix, 'x': 90, 'y': 90} for suffix in ('', '_2')],
        'axis=z': [{'model': log + '_horizontal' + suffix, 'x': 90} for suffix in ('', '_2')]}})

    like_oak('slab')
    item('plumbwood_planks', BLOCK + 'plumbwood_planks')
    boards = []
    slabs = {'type=bottom': [], 'type=top': [], 'type=double': boards}
    for suffix in ('', '_2', '_3', '_4'):
        plank = 'plumbwood_planks' + suffix
        model(plank, {'parent': 'minecraft:block/cube_all', 'textures': {'all': BLOCK + plank}})
        boards.append({'model': BLOCK + plank})
        for half, shape in (('bottom', 'slab'), ('top', 'slab_top')):
            slab = 'plumbwood_' + shape + suffix
            model(slab, {'parent': 'minecraft:block/' + shape, 'textures': dict.fromkeys(('bottom', 'side', 'top'), BLOCK + plank)})
            slabs['type=' + half].append({'model': BLOCK + slab})
    state('plumbwood_slab', {'variants': slabs})
    state('plumbwood_planks', {'variants': {'': boards}})

    like_oak('fence')
    post, rail = BLOCK + 'plumbwood_fence', BLOCK + 'plumbwood_rail'
    for shape, texture in (('fence_post', post), ('fence_side', rail)):
        model('plumbwood_' + shape, {'parent': 'minecraft:block/' + shape, 'textures': {'texture': texture}})
    with zipfile.ZipFile(JAR) as jar:
        inventory = json.loads(jar.read('assets/minecraft/models/block/fence_inventory.json'))
    inventory['textures'] = {'particle': post, 'post': post, 'rail': rail}
    for element in inventory['elements']:
        element.pop('__comment', None)
        for face in element['faces'].values():
            face['texture'] = '#post' if element['to'][1] == 16 else '#rail'
    model('plumbwood_fence_inventory', inventory)


def plumbwood_leaves():
    """One in a few has tips that shine."""
    model('plumbwood_leaves_lit', {'parent': 'minecraft:block/block', 'textures': {
        'all': BLOCK + 'plumbwood_leaves', 'glow': BLOCK + 'plumbwood_leaves_glow', 'particle': BLOCK + 'plumbwood_leaves'},
        'elements': [box('#all'), box('#glow', light_emission=15)]})
    state('plumbwood_leaves', {'variants': {'': [{'model': BLOCK + 'plumbwood_leaves', 'weight': 6},
                                                 {'model': BLOCK + 'plumbwood_leaves_lit', 'weight': 1}]}})


def plumbvine():
    fruit = crossed('#berries', light_emission=15)
    # just off the leaves' planes on both sides, or the two fight for the same pixels
    for element, axis in zip(fruit, (2, 0)):
        element['from'][axis] -= 0.05
        element['to'][axis] += 0.05
    variants = {}
    for tip, part in ((True, 'plumbvine'), (False, 'plumbvine_plant')):
        for berries in (False, True):
            name = part + ('_lit' if berries else '')
            model(name, {'ambientocclusion': False,
                         'textures': {'vine': BLOCK + part, 'berries': BLOCK + part + '_berries', 'particle': BLOCK + part},
                         'elements': crossed('#vine') + (fruit if berries else [])})
            variants['berries=%s,tip=%s' % (str(berries).lower(), str(tip).lower())] = {'model': BLOCK + name}
    state('plumbvine', {'variants': variants})
    flat_item('plumbvine', BLOCK + 'plumbvine')


def plumbglobe():
    def part(low, high, faces, glows=True, **more):
        return {'from': low, 'to': high, **({'shade': False, 'light_emission': 13} if glows else {}), **more,
                'faces': {side: {'uv': uv, 'texture': texture} for sides, texture, uv in faces for side in sides.split()}}

    def tier(edge, bottom, top):
        far = 16 - edge
        return part([edge, bottom, edge], [far, top, far],
                    (('north south east west', '#skin', [edge, 16 - top, far, 16 - bottom]),
                     ('up', '#skin', [edge, edge, far, far]), ('down', '#under', [edge, edge, far, far])))

    def leaf(low, high, side, origin, axis, angle):
        return part(low, high, ((side, '#calyx', [0, 0, 10, 6]),), glows=False,
                    rotation={'origin': origin, 'axis': axis, 'angle': angle})
    model('plumbglobe', {
        'parent': 'minecraft:block/block', 'ambientocclusion': False,
        'textures': {'skin': BLOCK + 'plumbglobe', 'under': BLOCK + 'plumbglobe_bottom', 'calyx': BLOCK + 'plumbglobe_calyx',
                     'crown': BLOCK + 'plumbglobe_crown', 'stalk': BLOCK + 'plumbvine_plant', 'particle': BLOCK + 'plumbglobe'},
        'elements': [
            tier(5, 10, 12),
            tier(3, 8, 10),
            tier(2, 3, 8),
            tier(3, 1, 3),
            tier(5, 0, 1),
            leaf([3, 6, 5], [13, 12, 5], 'north south', [8, 12, 5], 'x', 45),
            leaf([3, 6, 11], [13, 12, 11], 'north south', [8, 12, 11], 'x', -45),
            leaf([5, 6, 3], [5, 12, 13], 'east west', [5, 12, 8], 'z', -45),
            leaf([11, 6, 3], [11, 12, 13], 'east west', [11, 12, 8], 'z', 45),
            part([1, 12.05, 1], [15, 12.05, 15], (('up down', '#crown', [0, 0, 16, 16]),), glows=False),
            part([7, 12, 7], [9, 16, 9], (('north south east west', '#stalk', [7, 0, 9, 4]),), glows=False)]})
    state('plumbglobe', {'variants': {'': {'model': BLOCK + 'plumbglobe'}}})
    item('plumbglobe', BLOCK + 'plumbglobe')


def tag(kind, names):
    write('data/%s/tags/block/%s.json' % tuple(kind.split(':')), {'values': sorted(ID + ':' + name for name in names)})


def merged_tag(kind, names, of='block'):
    """Adds to a tag file that the mod already has."""
    space, name = kind.split(':')
    path = os.path.join(ROOT, 'data/%s/tags/%s/%s.json' % (space, of, name))
    kept = [v for v in json.load(open(path))['values'] if v.split(':')[-1] not in NAMES] if os.path.exists(path) else []
    write(os.path.relpath(path, ROOT), {'values': kept + [ID + ':' + name for name in names]})


def names():
    path = os.path.join(ROOT, 'assets/%s/lang/en_us.json' % ID)
    lang = json.load(open(path))
    lang.update({'block.%s.%s' % (ID, name): text for name, text in NAMES.items()})
    lang.update({'item.%s.%s' % (ID, name): text for name, text in ITEMS.items()})
    lang.update({'entity.%s.%s' % (ID, name): text for name, text in ENTITIES.items()})
    lang.update({'biome.%s.the_%s' % (ID, name.lower().replace(' ', '_')): 'The ' + name for name in ('Shallows', 'Lightless', 'Event Horizon')})
    lang.update({'%s.subtitles.%s' % (ID, name): text for name, text in SOUNDS.items()})
    lang.update({'%s.weather.%s' % (ID, name): text for name, text in WEATHERS.items()})
    lang['commands.%s.weather' % ID] = 'The weather of the End is now: %s'
    lang.update({'item.%s.abyssal_glue.tooltip.%s' % (ID, name): text for name, text in {
        'summary': 'Glues like _Super Glue_, and holds against the _pull_ of the void.',
        'condition1': 'On a contraption under the End',
        'behaviour1': 'Blocks in it _stay on_. The others _break off_ one by one.'}.items()})
    for name, (layer, floor) in CABLES.items():
        lang.update({'item.%s.%s_cable.tooltip.%s' % (ID, name, part): text for part, text in {
            'summary': 'Holds _Vacuum Lines_ and _Rope Pulleys_ in the void, down to _%s_, y %d.' % (layer, floor),
            'condition1': 'Used on a Vacuum Line',
            'behaviour1': 'Winds round _16 blocks_ of it. The next cable goes on _where it ends_.',
            'condition2': 'Used on a Rope Pulley in the End',
            'behaviour2': 'One cable lets it down _all the way_. Without one it stops at _y 0_.'}.items()})
    for name in CRYSTALS:
        lang['item.%s.%s_dust.tooltip.summary' % (ID, name)] = 'Grows into a whole _%s Shard_ in a _Crystallization Chamber_.' % name.title()
    lang['item.%s.end_stone_dust.tooltip.summary' % ID] = 'Mixed with _Unstable Matter_, it sets into _Stabilized Matter_.'
    lang['block.%s.hull_casing.tooltip.summary' % ID] = 'The casing of the vacuum machines. Use an _Iron Sheet_ on _Deepslate_, _End Stone_ or _Driftstone_ to make it.'
    lang['%s.goggles.cable' % ID] = '%s: down to y %s'
    lang['effect.%s.void_resistance' % ID] = 'Void Resistance'
    lang.update({'item.minecraft.%s.effect.%s.void_resistance' % (item, ID): text % 'Void Resistance' for item, text in {
        'potion': 'Potion of %s', 'splash_potion': 'Splash Potion of %s', 'lingering_potion': 'Lingering Potion of %s',
        'tipped_arrow': 'Arrow of %s'}.items()})
    lang['%s.tooltip.void_resistance' % ID] = 'Runs out faster deeper in the void'
    with open(path, 'w') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')


def main():
    for name in ('hull_casing', 'driftsilver_ore', 'driftsilver_block',
                 'umbrite_block', 'umbrite_lamp', 'hadalite_block', 'plumbwood_leaves', 'pelagite_block',
                 'littorite_block'):
        cube(name)
    for name, light in (('umbrite_block', 14), ('umbrite_lamp', 15), ('hadalite_block', 14), ('pelagite_block', 14),
                        ('littorite_block', 12)):
        glowing(name, light)
    ore('driftsilver_ore')
    stones()
    for name in ('umbrite_cluster', 'hadalite_cluster', 'pelagite_cluster', 'littorite_cluster'):
        cluster(name)
    flat_item('littorite_cluster', ID + ':item/littorite_cluster')
    undermoss()
    plumbwood_leaves()
    plumbvine()
    plumbglobe()
    for name in NAMES:
        drops(name)
    materials()
    bricks()
    wood()
    crystals()
    unstable_matter()
    potions()
    chests()
    comets()
    plumbwood()
    merged_tag('minecraft:mineable/pickaxe', [n for n in NAMES if not n.startswith('plumb') and not n.startswith('undermoss')])
    merged_tag('minecraft:mineable/hoe', ['undermoss', 'undermoss_strands', 'plumbwood_leaves'])
    merged_tag('minecraft:mineable/axe', ['plumbwood_log', 'plumbwood_planks', 'plumbwood_slab', 'plumbwood_fence', 'plumbvine', 'plumbglobe'])
    write('data/%s/tags/block/withstands_pressure.json' % ID, {'values': sorted(ID + ':' + name for name in (*NAMES, *WITHSTANDS))})
    merged_tag('minecraft:leaves', ['plumbwood_leaves'])
    merged_tag('minecraft:planks', ['plumbwood_planks'])
    merged_tag('minecraft:wooden_slabs', ['plumbwood_slab'])
    merged_tag('minecraft:wooden_fences', ['plumbwood_fence'])
    names()


if __name__ == '__main__':
    main()
