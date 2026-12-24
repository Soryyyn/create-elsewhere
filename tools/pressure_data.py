"""Writes the names, tooltips, loot tables, recipes and pickaxe tag of the pressure machines. Their looks come from
pressure_models.py; the Void Lung's and the Atmospheric Engine's recipes from void_data.py.
Run: python3 -I tools/pressure_data.py"""
import json
import os

ID = 'create_elsewhere'
ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources')
NAMES = {
    'void_lung': 'Void Lung', 'atmospheric_engine': 'Atmospheric Engine', 'vacuum_line': 'Vacuum Line',
    'vacuum_regulator': 'Vacuum Regulator',
    'vacuum_pump': 'Vacuum Pump', 'vacuum_receiver': 'Vacuum Receiver', 'condenser': 'Condenser',
    'crystallization_chamber': 'Crystallization Chamber', 'decompressor': 'Decompressor', 'foot_valve': 'Foot Valve',
    'intake': 'Intake'}
FROM = ID + ':pressure_from'
STORED = [ID + ':stored_pressure', FROM]
KEEPS = {
    'void_lung': [ID + ':lung_pressure', FROM, ID + ':lung_strain', ID + ':lung_from_bottom'],
    'vacuum_receiver': STORED, 'condenser': STORED, 'crystallization_chamber': STORED, 'decompressor': STORED}
"""What the item of a mined machine keeps of its block entity."""
TEXTS = {
    'void_lung': ('Hung in the void, it is emptied until it _pulls as hard as the void_ where it hangs: _-1 atm_ just under the islands, _-10 atm_ at the bottom. It keeps that pull when brought home.', [
        ('In the void', 'Takes _5 minutes_ divided by the pull, _30 seconds_ at the bottom. It may stay _10 minutes_ '
                        'divided by the pull, added up. Then it _implodes_ and is gone.'),
        ('When it creaks and hisses', 'It is about to implode. Out of the void it eases off within a minute.'),
        ('Mined', 'Keeps its pull, so it can be carried home.'),
        ('At its output', 'The only side that joins _lines, pumps and engines_, across from its gauge. A _Wrench_ turns it.')]),
    'atmospheric_engine': ('Air rushing into a vacuum slams its piston in, which turns the _shaft at its front_.', [
        ('With a holder at its back', 'A lung, a receiver or a condenser. Starts once it pulls _-1 atm_, then turns at '
                                      '_64 RPM_, as strong as the holder\'s gauge shows: _1024 SU_ an atm, _10240 SU_ at -10.'),
        ('While it turns', 'Lets in _1 atm_ of a lung every _30 seconds_: a lung at -10 atm lasts _5 minutes_, weaker as '
                           'its pull goes.')]),
    'vacuum_line': ('Carries _negative pressure_ between lungs, receivers, condensers, pumps, Crystallization Chambers and Decompressors. Nothing else: no fluid, no items.', [
        ('While a pump pumps through it', 'Frosts over.'),
        ('In the void', 'Longer than _16 blocks_ it needs a _crystal rope_. Without one it shakes, creaks and _caves in_ in its middle.'),
        ('Next to a Create pipe', 'Does not join it.')]),
    'vacuum_pump': ('Moves _negative pressure_ through vacuum lines, from its back to its front.', [
        ('When turned', 'Empties _a lung at -10 atm_ in a minute at 64 RPM, faster the faster it turns. It pumps to its front whichever way it turns.'),
        ('Never stronger', 'It fills its front until that pulls as hard as what the pressure _came from_: _-1 atm_ from condensers, _-10 atm_ only from lungs at the bottom of the void.')]),
    'vacuum_receiver': ('Holds _negative pressure_ that pumps bring it, like a tank.', [
        ('Holds', 'As much as _8 lungs_: full of 8 lungs from the bottom of the void, it pulls _-10 atm_. It never fills by itself.'),
        ('Side by side', 'Receivers join into one tank, up to _3x3_ wide and as tall as a Fluid Tank. Each block adds room for _8 lungs_.'),
        ('Mined', 'Keeps its share of what the tank holds.')]),
    'vacuum_regulator': ('Sits in a Vacuum Line and lets only as many atm on as you set, from its back to the _steel plate_ at its front. Needs no rotation.', [
        ('When its front pulls less', 'What is at its back _pulls on it_, never harder than it pulls itself.'),
        ('When its front pulls more', '_Lets air in_ until it is down to what you set. That suction is _lost_.')]),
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
    'decompressor': ('Pulls what lies in a Basin apart, at _-10 atm_: _ender pearls_ come apart into _Unstable Matter_.', [
        ('Two blocks above a Basin', 'Its hood slams down on the Basin, pulls, and lets go. It needs no shaft.'),
        ('Joined by a Vacuum Line', 'A pump keeps it at _-10 atm_, from lungs that hung at the _bottom of the void_. It never pulls by itself.'),
        ('Each pearl', 'Becomes _100 mB_ of Unstable Matter in _5 seconds_, using up a lung\'s _1 atm_.')]),
    'foot_valve': ('The lower end of a Vacuum Line in the void. It _pulls as hard as the void_ where it hangs, and _never wears out_.', [
        ('In the void', 'Gives _20 atm_ a minute at the bottom, enough for _ten_ Atmospheric Engines at full strength. '
                        'Less further up.'),
        ('Out of the void', 'Holds nothing.')]),
    'intake': ('Draws in what is loose in front of it, round corners and up shafts, and passes it on to what stands _behind it_.', [
        ('The harder it pulls', 'The heavier what it moves: items from _-1 atm_, leaves, packages and small animals from _-4_, '
                                'monsters and big animals from _-6_, players, sand and gravel from _-8_.'),
        ('In a passage', 'Reaches _far_. In the open it only reaches a few blocks.'),
        ('Mobs and players', 'Are held at its bars. It never swallows them.'),
        ('Side by side', 'Intakes that face the same way join into _one wide mouth_. Each uses up a lung\'s _1 atm_ a minute while something flies.'),
        ('When powered', 'Slams shut.')]),
}
LANG = {
    'goggles.pressure': 'Pressure: %s atm',
    'goggles.void_lung.strain': 'Strained: %s%%',
    'goggles.vacuum_line.depth': 'Down to y %s',
    'goggles.vacuum_line.weak': 'Needs a crystal rope at y %s',
    'goggles.vacuum_receiver.size': 'Tank: %sx%sx%s',
    'goggles.vacuum_regulator.weak': 'Only %s atm comes in',
    'gui.vacuum_regulator.set': 'Lets through',
    'goggles.condenser.cooking': 'Cooking: %s%%',
    'goggles.condenser.no_heat': 'Needs heat below it',
    'goggles.condenser.bottles': 'Full of empty bottles',
    'goggles.crystallization_chamber.water': 'Water: %s of %s mB',
    'goggles.crystallization_chamber.growing': 'Growing %s: %s%%',
    'goggles.crystallization_chamber.no_water': 'Needs water',
    'goggles.crystallization_chamber.no_dust': 'Needs %s of one crystal dust',
    'goggles.crystallization_chamber.no_pressure': 'Needs %s atm',
    'goggles.decompressor.no_basin': 'Needs a Basin two blocks below it',
    'goggles.decompressor.no_pressure': 'Needs -10 atm',
    'goggles.intake.draws.items': 'Draws in items',
    'goggles.intake.draws.small': 'Draws in leaves and small animals',
    'goggles.intake.draws.big': 'Draws in monsters and big animals',
    'goggles.intake.draws.heavy': 'Draws in players, sand and gravel',
    'goggles.intake.full': 'No room behind it',
    'recipe.decompressing': 'Decompressing',
    'subtitles.block.void_lung.full': 'Void Lung fills up',
    'subtitles.block.void_lung.hiss': 'Void Lung hisses',
    'subtitles.block.void_lung.implode': 'Void Lung implodes',
    'subtitles.block.intake.draw': 'Air rushes in',
    'subtitles.block.intake.click': 'Intake opens',
    'subtitles.block.intake.slam': 'Intake slams shut',
    'subtitles.block.intake.swallow': 'Intake swallows',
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
    sheet, tank = 'create:iron_sheet', 'create:fluid_tank'
    write(f'data/{ID}/recipe/vacuum_line.json', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': ['create:fluid_pipe', 'create:fluid_pipe', sheet],
        'result': {'id': f'{ID}:vacuum_line', 'count': 2}})
    shaped('vacuum_pump', ['S', 'P', 'S'], {'S': sheet, 'P': 'create:mechanical_pump'})
    shaped('vacuum_receiver', [' S ', 'STS', ' S '], {'S': sheet, 'T': tank})
    shaped('vacuum_regulator', [' W ', 'SVS', ' C '], {
        'W': 'create:hand_crank', 'S': sheet, 'V': f'{ID}:vacuum_line', 'C': 'minecraft:compass'})
    shaped('condenser', ['SPS', 'SBS', 'S S'], {'S': sheet, 'P': 'create:fluid_pipe', 'B': 'create:basin'})
    shaped('crystallization_chamber', ['SGS', 'GTG', 'SGS'], {'S': sheet, 'G': 'minecraft:glass', 'T': tank}, 2)
    shaped('decompressor', [' V ', 'SHS', ' B '], {
        'V': f'{ID}:vacuum_line', 'S': sheet, 'H': f'{ID}:hadalite_shard', 'B': 'create:industrial_iron_block'})
    crafted('foot_valve', [' DVD ', 'DHSHD', 'SSLSS', 'DHSHD', ' DID '], {
        'V': f'{ID}:vacuum_line', 'D': f'{ID}:driftsilver_ingot', 'H': f'{ID}:hadalite_shard', 'S': f'{ID}:stabilized_matter',
        'L': f'{ID}:void_lung', 'I': 'create:industrial_iron_block'})
    shaped('intake', ['STS', 'SCS', ' V '], {
        'S': sheet, 'T': 'minecraft:iron_trapdoor', 'C': 'create:chute', 'V': f'{ID}:vacuum_line'})
    write(f'data/{ID}/recipe/decompressing/unstable_matter.json', {
        'type': f'{ID}:decompressing', 'ingredients': ['minecraft:ender_pearl'],
        'fluid_results': [{'id': f'{ID}:unstable_matter', 'amount': 8100}], 'processing_time': 100})


def loot(name):
    entry = {'type': 'minecraft:item', 'name': f'{ID}:{name}'}
    if name in KEEPS:
        entry['modifier'] = {'type': 'minecraft:copy_components', 'source': 'block_entity', 'include': KEEPS[name]}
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
