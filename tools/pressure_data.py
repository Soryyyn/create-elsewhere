"""Writes the names, tooltips, loot tables, recipes and pickaxe tag of the pressure machines. Their looks come from
pressure_models.py, the Voidport's from voidport.py; the Void Lung's and the Atmospheric Engine's recipes from void_data.py.
Run: python3 -I tools/pressure_data.py"""
import json
import os

ID = 'create_elsewhere'
ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources')
NAMES = {
    'void_lung': 'Void Lung', 'atmospheric_engine': 'Atmospheric Engine', 'vacuum_line': 'Vacuum Line',
    'vacuum_regulator': 'Vacuum Regulator',
    'vacuum_pump': 'Vacuum Pump', 'vacuum_tank': 'Vacuum Tank', 'vacuum_canister': 'Vacuum Canister', 'canister_pump': 'Canister Pump', 'canister_rack': 'Canister Rack', 'creative_vacuum_tank': 'Creative Vacuum Tank', 'condenser': 'Condenser',
    'crystallization_chamber': 'Crystallization Chamber', 'destabilizer': 'Destabilizer', 'foot_valve': 'Foot Valve',
    'intake': 'Intake', 'voidport': 'Voidport'}
FROM = ID + ':pressure_from'
STORED = [ID + ':stored_pressure', FROM]
KEEPS = {
    'void_lung': [ID + ':lung_pressure', FROM, ID + ':lung_strain', ID + ':lung_from_bottom'],
    'vacuum_tank': STORED + ['minecraft:max_stack_size'], 'vacuum_canister': STORED + ['minecraft:max_stack_size'], 'condenser': STORED, 'crystallization_chamber': STORED, 'destabilizer': STORED, 'voidport': STORED}
LOWER_HALF_DROPS = ('canister_pump',)
"""What the item of a mined machine keeps of its block entity."""
TEXTS = {
    'void_lung': ('Fills with _vacuum_ in the void, to bring home.', [
        ('In the void', 'The deeper it hangs, the _stronger_ it gets: _10 VU_ at the bottom.'),
        ('Left down too long', 'Creaks, then _implodes_. Pull it up in time.'),
        ('Across from its gauge', 'Its _output_, for lines, pumps and engines. A _Wrench_ turns it.')]),
    'atmospheric_engine': ('Turns _vacuum_ into _rotation_.', [
        ('At its back', 'Needs a _Void Lung_, _Vacuum Tank_ or _Condenser_. Vacuum Lines don\'t work.'),
        ('For every VU', 'Gives _1024 SU_. A full lung runs it for _5 minutes_.')]),
    'vacuum_line': ('Carries _vacuum_ between pumps, tanks and machines.', [
        ('In the void', 'Longer than _16 blocks_ it needs _cables_, or it _caves in_.'),
        ('Longer than 64 blocks', 'Only carries vacuum with _cables_ round it.')]),
    'vacuum_regulator': ('Sets _how strong_ the vacuum is at its front, the _steel plate_.', [
        ('On its wheel or a gauge', 'Set it from _0 to 10 VU_. It only makes vacuum _weaker_, never stronger.'),
        ('Set weaker than its front', 'Lets air in. That vacuum is _lost_.')]),
    'vacuum_pump': ('Pumps _vacuum_ through Vacuum Lines, from its _back_ to its _front_.', [
        ('When turned', 'Pumps _faster_ the faster it turns. Both directions work.'),
        ('However long it runs', 'Vacuum never gets _stronger_ than where it came from.')]),
    'vacuum_tank': ('Stores _vacuum_, as much as _8 lungs_.', [
        ('Side by side', 'Join into one tank, up to _3x3_ wide. It holds _more_, but is not _stronger_.'),
        ('Mined', 'Keeps what it holds.')]),
    'vacuum_canister': ('Carries _vacuum_, as much as _4 lungs_.', [
        ('R-Click on a tank or machine', '_Empties_ into it. An empty canister _fills_ from it, and so does any while _sneaking_.'),
        ('Set down', 'Takes a _Vacuum Line_ on its valve. An _empty hand_ picks it up.')]),
    'canister_pump': ('Fills _Vacuum Canisters_, one at a time.', [
        ('When a Vacuum Pump pumps into it', '_Fills_ the canister, until that is as strong as the source.'),
        ('Mechanical Arms, funnels and belts', 'Bring canisters, and take out the ones that are _done_.')]),
    'canister_rack': ('Holds a _Vacuum Canister_, and empties it into your machines.', [
        ('Side by side or stacked', 'Work as _one tank_. The canisters run empty _one after another_.'),
        ('On top or below', 'Takes a _Vacuum Line_. _One_ is enough for all of them.'),
        ('Mechanical Arms, funnels and belts', 'Bring canisters, and take out the _empty_ ones.')]),
    'creative_vacuum_tank': ('Always at _10 VU_. It _never runs empty_.', [
        ('Side by side', 'Joins only other _Creative Vacuum Tanks_.')]),
    'condenser': ('Makes _1 VU_ of vacuum at home, from _Potions of Slow Falling_.', [
        ('On a lit Blaze Burner', 'Cooks a potion in _60 seconds_. _Two_ fill it.'),
        ('When R-Clicked', 'Takes a potion. An _empty hand_ takes the bottles out.')]),
    'crystallization_chamber': ('Grows _crystal dust_ into _shards_, with water and vacuum.', [
        ('Every 2 minutes', 'Each block turns _1 dust_ into _1 shard_. Stack up to _5_.'),
        ('Needs at least', 'Littorite _1 VU_, Pelagite _3_, Umbrite _6_, Hadalite _10_.')]),
    'destabilizer': ('Turns _ender pearls_ into _Unstable Matter_, _cobblestone_ into _End stone_ and _obsidian_ into _Crying obsidian_. Needs a full _10 VU_.', [
        ('Two blocks above a Basin', 'Takes _5 seconds_ for a pearl, which gives _100 mB_, or for _16 blocks_.'),
        ('Each time', 'Uses up a _tenth_ of a lung.')]),
    'foot_valve': ('Goes on the _lower end_ of a Vacuum Line in the void. It _never runs empty_.', [
        ('In the void', 'As strong as the void around it: _10 VU_ at the bottom.'),
        ('At the bottom', 'Fills _2 lungs_ a minute, enough for _10_ Atmospheric Engines.')]),
    'intake': ('Sucks in what is loose _straight in front_ of it, and passes it to the block _behind it_.', [
        ('With each VU', 'Reaches _one block_ farther. _1_ moves items, _4_ leaves and small animals, _6_ monsters, _8_ players and sand.'),
        ('Side by side', 'Join into _one wide mouth_. _One line_ and _one output_ are enough.'),
        ('When powered', 'Slams shut.')]),
    'voidport': ('Takes _packages_ apart and builds them again at _another Voidport_, however far away.', [
        ('When R-Clicked', 'Takes a _name_. Packages with that _address_ come out there.'),
        ('At both ends', 'Needs a full _10 VU_, and a moving _belt_ below it.'),
        ('For each package it gets', 'Uses up one _Stabilized Matter_.')]),
}
LANG = {
    'goggles.pressure': 'Vacuum: %s VU',
    'display_source.vacuum': 'Vacuum (VU)',
    'display_source.vacuum.vu': '%s VU',
    'display_source.depth': 'Depth (y level)',
    'goggles.void_lung.strain': 'Strained: %s%%',
    'goggles.vacuum_line.depth': 'Down to y %s',
    'goggles.vacuum_line.weak': 'Needs a cable at y %s',
    'goggles.vacuum_tank.size': 'Tank: %sx%sx%s',
    'goggles.vacuum_regulator.weak': 'Only %s VU comes in',
    'gui.vacuum_regulator.set': 'Lets through',
    'goggles.condenser.cooking': 'Cooking: %s%%',
    'goggles.condenser.no_heat': 'Needs heat below it',
    'goggles.condenser.bottles': 'Full of empty bottles',
    'goggles.crystallization_chamber.water': 'Water: %s of %s mB',
    'goggles.crystallization_chamber.growing': 'Growing %s: %s%%',
    'goggles.crystallization_chamber.no_water': 'Needs water',
    'goggles.crystallization_chamber.no_dust': 'Needs %s of one crystal dust',
    'goggles.crystallization_chamber.no_pressure': 'Needs %s VU',
    'goggles.destabilizer.no_basin': 'Needs a Basin two blocks below it',
    'goggles.destabilizer.no_pressure': 'Needs 10 VU',
    'goggles.intake.draws.items': 'Draws in items',
    'goggles.intake.draws.small': 'Draws in leaves and small animals',
    'goggles.intake.draws.big': 'Draws in monsters and big animals',
    'goggles.intake.draws.heavy': 'Draws in players, sand and gravel',
    'goggles.intake.full': 'No room behind it',
    'goggles.voidport.matter': 'Stabilized Matter: %s',
    'goggles.voidport.no_belt': 'Needs a level belt below it',
    'goggles.voidport.no_pressure': 'Needs 10 VU',
    'goggles.voidport.waits': 'Waits for %s',
    'goggles.voidport.no_matter': 'Needs Stabilized Matter to get packages',
    'goggles.canister_pump.no_pump': 'Needs a Vacuum Pump on its line',
    'goggles.canister_rack.no_canister': 'Needs a Vacuum Canister',
    'goggles.canister_rack.left': 'Canisters left: %s of %s',
    'recipe.destabilizing': 'Destabilizing',
    'subtitles.block.void_lung.full': 'Void Lung fills up',
    'subtitles.block.void_lung.hiss': 'Void Lung hisses',
    'subtitles.block.void_lung.implode': 'Void Lung implodes',
    'subtitles.block.intake.draw': 'Air rushes in',
    'subtitles.block.intake.click': 'Intake opens',
    'subtitles.block.intake.slam': 'Intake slams shut',
    'subtitles.block.intake.swallow': 'Intake swallows',
    'subtitles.block.vacuum_canister.fill': 'Vacuum Canister fills',
    'subtitles.block.vacuum_canister.empty': 'Vacuum Canister empties',
    'subtitles.block.canister_pump.grip': 'Canister Pump grips',
    'subtitles.block.canister_pump.stroke': 'Canister Pump pumps',
    'subtitles.block.canister_pump.release': 'Canister Pump lets go',
    'subtitles.block.voidport.shut': 'Voidport slams shut',
    'subtitles.block.voidport.strain': 'Voidport strains',
    'subtitles.block.voidport.pull': 'Package comes apart',
    'subtitles.block.voidport.build': 'Package comes together',
    'subtitles.block.voidport.thump': 'Voidport thumps',
    'subtitles.block.voidport.open': 'Voidport opens',
}


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def read(path):
    with open(os.path.join(ROOT, path)) as f:
        return json.load(f)


def shaped(name, pattern, key, count=1):
    write(f'data/{ID}/recipe/{name}.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': key,
        'result': {'id': f'{ID}:{name}', 'count': count}})


def crafted(name, pattern, key):
    """In Mechanical Crafters."""
    write(f'data/{ID}/recipe/mechanical_crafting/{name}.json', {
        'type': 'create:mechanical_crafting', 'accept_mirrored': True, 'key': key, 'pattern': pattern,
        'result': {'count': 1, 'id': f'{ID}:{name}'}})


def recipes():
    sheet, tank, casing = 'create:iron_sheet', 'create:fluid_tank', f'{ID}:hull_casing'
    write(f'data/{ID}/recipe/vacuum_line.json', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': ['create:fluid_pipe', 'create:fluid_pipe', sheet],
        'result': {'id': f'{ID}:vacuum_line', 'count': 2}})
    shaped('vacuum_pump', ['S', 'P', 'H'], {'S': sheet, 'P': 'create:mechanical_pump', 'H': casing})
    shaped('vacuum_tank', ['S', 'T', 'H'], {'S': sheet, 'T': tank, 'H': casing})
    shaped('vacuum_canister', [' V ', 'S S', 'SSS'], {'V': f'{ID}:vacuum_line', 'S': sheet}, 2)
    shaped('canister_pump', [' V ', 'SLS', ' H '], {'V': f'{ID}:vacuum_line', 'S': sheet, 'L': 'minecraft:leather', 'H': casing})
    shaped('canister_rack', ['SSS', 'V V', 'SSS'], {'V': f'{ID}:vacuum_line', 'S': sheet}, 2)
    shaped('vacuum_regulator', [' W ', 'SVS', ' C '], {
        'W': 'create:hand_crank', 'S': sheet, 'V': f'{ID}:vacuum_line', 'C': 'minecraft:compass'})
    shaped('condenser', [' P ', 'SBS', ' H '], {'S': sheet, 'P': 'create:fluid_pipe', 'B': 'create:basin', 'H': casing})
    shaped('crystallization_chamber', ['SGS', 'GTG', 'SHS'], {'S': sheet, 'G': 'minecraft:glass', 'T': tank, 'H': casing}, 2)
    shaped('destabilizer', [' V ', 'SCS', ' H '], {
        'V': f'{ID}:vacuum_line', 'S': sheet, 'C': f'{ID}:hadalite_shard', 'H': casing})
    crafted('foot_valve', [' DVD ', 'DHSHD', 'SSLSS', 'DHSHD', ' DID '], {
        'V': f'{ID}:vacuum_line', 'D': f'{ID}:driftsilver_ingot', 'H': f'{ID}:hadalite_shard', 'S': f'{ID}:stabilized_matter',
        'L': f'{ID}:void_lung', 'I': casing})
    shaped('intake', ['STS', 'SCS', ' V '], {
        'S': sheet, 'T': 'minecraft:iron_trapdoor', 'C': 'create:chute', 'V': f'{ID}:vacuum_line'})
    shaped('voidport', [' V ', 'STS', 'HMH'], {
        'V': f'{ID}:vacuum_line', 'S': sheet, 'T': 'create:andesite_tunnel', 'H': f'{ID}:hadalite_shard', 'M': f'{ID}:stabilized_matter'})
    write(f'data/{ID}/recipe/destabilizing/unstable_matter.json', {
        'type': f'{ID}:destabilizing', 'ingredients': ['minecraft:ender_pearl'],
        'fluid_results': [{'id': f'{ID}:unstable_matter', 'amount': 8100}], 'processing_time': 100})
    for block, becomes in (('cobblestone', 'end_stone'), ('obsidian', 'crying_obsidian')):
        write(f'data/{ID}/recipe/destabilizing/{becomes}.json', {
            'type': f'{ID}:destabilizing', 'ingredients': [f'minecraft:{block}'] * 16,
            'results': [{'id': f'minecraft:{becomes}', 'count': 16}], 'processing_time': 100})


def loot(name):
    entry = {'type': 'minecraft:item', 'name': f'{ID}:{name}'}
    if name in KEEPS:
        entry['modifier'] = {'type': 'minecraft:copy_components', 'source': 'block_entity', 'include': KEEPS[name]}
    if name in LOWER_HALF_DROPS:
        entry['condition'] = {'type': 'minecraft:match_block', 'blocks': f'{ID}:{name}', 'state': {'half': 'lower'}}
    pools = [{'rolls': 1, 'bonus_rolls': 0, 'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [entry]}]
    write(f'data/{ID}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block',
        'pools': pools,
        'random_sequence': f'{ID}:blocks/{name}'})


def lang():
    path = f'assets/{ID}/lang/en_us.json'
    words = read(path)
    for name, text in NAMES.items():
        words[f'block.{ID}.{name}'] = text
        summary, rest = TEXTS[name]
        key = f'block.{ID}.{name}.tooltip.'
        for old in [k for k in words if k.startswith((key + 'condition', key + 'behaviour')) and int(k[-1]) > len(rest)]:
            del words[old]
        words[key + 'summary'] = summary
        for i, (condition, behaviour) in enumerate(rest, 1):
            words[f'{key}condition{i}'], words[f'{key}behaviour{i}'] = condition, behaviour
    words.update({f'{ID}.{key}': text for key, text in LANG.items()})
    write(path, words)


if __name__ == '__main__':
    for machine in NAMES:
        loot(machine)
    recipes()
    lang()
    pickaxe = 'data/minecraft/tags/block/mineable/pickaxe.json'
    mined = read(pickaxe)['values']
    write(pickaxe, {'values': mined + [f'{ID}:{name}' for name in NAMES if f'{ID}:{name}' not in mined]})
