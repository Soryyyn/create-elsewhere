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
    'vacuum_pump': 'Vacuum Pump', 'vacuum_tank': 'Vacuum Tank', 'creative_vacuum_tank': 'Creative Vacuum Tank', 'condenser': 'Condenser',
    'crystallization_chamber': 'Crystallization Chamber', 'decompressor': 'Decompressor', 'foot_valve': 'Foot Valve',
    'intake': 'Intake'}
FROM = ID + ':pressure_from'
STORED = [ID + ':stored_pressure', FROM]
KEEPS = {
    'void_lung': [ID + ':lung_pressure', FROM, ID + ':lung_strain', ID + ':lung_from_bottom'],
    'vacuum_tank': STORED, 'condenser': STORED, 'crystallization_chamber': STORED, 'decompressor': STORED}
"""What the item of a mined machine keeps of its block entity."""
TEXTS = {
    'void_lung': ('Gathers _negative pressure_ in the void, to bring home. The deeper it hangs, the _harder it pulls_.', [
        ('In the void', 'Fills by itself: _-1 atm_ just under the islands, _-10 atm_ at the bottom. Down there it takes _30 seconds_.'),
        ('Left down too long', 'Creaks, hisses, then _implodes_: after _1 minute_ at the bottom, later higher up. Pull it up and it recovers.'),
        ('Mined', 'Keeps its pull, so you can _carry it home_.'),
        ('At its output', 'The only side that joins _lines, pumps and engines_, across from its gauge. A _Wrench_ turns it.')]),
    'atmospheric_engine': ('Turns _negative pressure_ into _rotation_, at _64 RPM_.', [
        ('At its back', 'Needs a _Void Lung_, _Vacuum Tank_ or _Condenser_ that pulls at least _-1 atm_. Vacuum Lines don\'t join it.'),
        ('The harder that pulls', 'The stronger it is: _1024 SU_ for every atm, up to _10240 SU_. It gets weaker as it uses the pull up. A lung at -10 atm lasts _5 minutes_, a Vacuum Tank _40_.')]),
    'vacuum_line': ('Joins pumps to whatever holds or uses _negative pressure_. No fluids, no items.', [
        ('While a pump pumps through it', 'Frosts over, _thicker_ the more goes through.'),
        ('In the void', 'Longer than _16 blocks_ it needs a _crystal rope_. Without one it shakes, creaks and _caves in_ in its middle.'),
        ('Next to a Create pipe', 'Does not join it.')]),
    'vacuum_regulator': ('Sets _how hard_ a Vacuum Line pulls past it, from its back to the _steel plate_ at its front. It needs no rotation.', [
        ('On its wheel or a gauge', 'Set how many atm it lets through. It never pulls _harder_ than what comes in.'),
        ('Set weaker than its front', '_Lets air in_ until that is down to it. What goes is _lost_, so keep tanks at its _back_.')]),
    'vacuum_pump': ('Moves _negative pressure_ through Vacuum Lines, from its _back_ to its _front_.', [
        ('When turned', 'Empties _a full lung_ in a minute at 64 RPM. Faster moves more. Which way it turns doesn\'t matter.'),
        ('However long it pumps', 'What it fills never pulls _harder than the source_. Condensers give _-1 atm_, only the bottom of the void gives _-10_.')]),
    'vacuum_tank': ('A _battery_ for negative pressure. Pumps fill it, and engines and pumps draw from it.', [
        ('Holds', 'As much as _8 lungs_. It never fills by itself.'),
        ('Side by side', 'They join into one tank, up to _3x3_ wide. A bigger tank _lasts longer_, but never pulls _harder_ than what filled it.'),
        ('Mined', 'Keeps its share, so you can _carry it home_.')]),
    'creative_vacuum_tank': ('A Vacuum Tank that _never runs empty_. It always pulls at _-10 atm_.', []),
    'condenser': ('Makes _negative pressure_ at home, out of _Potions of Slow Falling_. It never gets past _-1 atm_.', [
        ('On a heated Blaze Burner', 'Cooks a potion in _60 seconds_, in _30_ seething. _Two_ potions fill it.'),
        ('When R-Clicked', 'Takes the potion. With an empty hand, gives the empty bottles. Hoppers and funnels do both too.')]),
    'crystallization_chamber': ('Grows _crystal dust_ back into whole _shards_. It needs water and negative pressure.', [
        ('Stacked', 'Up to _5_ join into one pillar. Each layer turns _1 dust_ into _1 shard_ a cycle, in _1000 mB_ of water that is _not used up_.'),
        ('Each cycle', 'Takes _2 minutes_, at the pull the crystal needs: Littorite _-1 atm_, Pelagite _-3_, Umbrite _-6_, Hadalite _-10_.'),
        ('When R-Clicked', 'Takes water and dust. With an empty hand, gives the shards.')]),
    'decompressor': ('Pulls _ender pearls_ in a Basin apart into _Unstable Matter_. It needs _-10 atm_, but no rotation.', [
        ('Two blocks above a Basin', 'Slams its hood down, _5 seconds_ a pearl. Each gives _100 mB_ and uses up _1 atm_.'),
        ('Joined by a Vacuum Line', 'A pump fills it, from lungs or a Foot Valve at the _bottom of the void_.'),
        ('Its hood', 'Frosts over as it fills. Iced over and still, it waits for _a pearl_.')]),
    'foot_valve': ('Goes on the _lower end_ of a Vacuum Line in the void. Gathers _negative pressure_ there for as long as you pump.', [
        ('In the void', 'Pulls as hard as the void where it hangs, _-10 atm_ at the bottom. It _never wears out_.'),
        ('At the bottom', 'Gives _20 atm_ a minute, enough for _ten_ Atmospheric Engines. Less further up.'),
        ('Out of the void', 'Holds nothing.')]),
    'intake': ('A _mouth_ on a Vacuum Line. Sucks in what is loose in front of it, and passes it on to what stands _behind it_.', [
        ('The harder it pulls', 'The heavier the catch: items from _-1 atm_, leaves, packages and small animals from _-4_, monsters and big animals from _-6_, players, sand and gravel from _-8_.'),
        ('In a passage', 'Reaches _far_, round corners and up shafts. In the open, only a few blocks.'),
        ('Mobs and players', 'Are held at its bars, _never swallowed_.'),
        ('Side by side', 'Join into _one wide mouth_. Each uses up _1 atm_ a minute while something flies.'),
        ('When powered', 'Slams shut.')]),
}
LANG = {
    'goggles.pressure': 'Pressure: %s atm',
    'goggles.void_lung.strain': 'Strained: %s%%',
    'goggles.vacuum_line.depth': 'Down to y %s',
    'goggles.vacuum_line.weak': 'Needs a crystal rope at y %s',
    'goggles.vacuum_tank.size': 'Tank: %sx%sx%s',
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
    shaped('vacuum_tank', [' S ', 'STS', ' S '], {'S': sheet, 'T': tank})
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
