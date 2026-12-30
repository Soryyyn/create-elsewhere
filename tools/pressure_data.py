"""Writes the names, tooltips, loot tables, recipes and pickaxe tag of the pressure machines. Their looks come from
pressure_models.py, the Voidport's from voidport.py, the Unstable
Station's from unstable_station.py; the Void Lung's and the Atmospheric Engine's recipes from void_data.py.
Run: python3 -I tools/pressure_data.py"""
import json
import os

ID = 'create_elsewhere'
ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources')
NAMES = {
    'void_lung': 'Void Lung', 'atmospheric_engine': 'Atmospheric Engine', 'vacuum_line': 'Vacuum Line',
    'vacuum_regulator': 'Vacuum Regulator', 'vacuum_gauge': 'Vacuum Gauge',
    'vacuum_pump': 'Vacuum Pump', 'vacuum_tank': 'Vacuum Tank', 'vacuum_canister': 'Vacuum Canister', 'canister_pump': 'Canister Pump', 'canister_rack': 'Canister Rack', 'creative_vacuum_tank': 'Creative Vacuum Tank', 'condenser': 'Condenser',
    'crystallization_chamber': 'Crystallization Chamber', 'destabilizer': 'Destabilizer', 'foot_valve': 'Foot Valve',
    'intake': 'Intake', 'voidport': 'Voidport', 'unstable_station': 'Unstable Station'}
STORED = [ID + ':stored_vacuum']
KEEPS = {
    'void_lung': STORED + [ID + ':lung_strain', ID + ':lung_from_bottom'],
    'vacuum_tank': STORED + ['minecraft:max_stack_size'], 'vacuum_canister': STORED + ['minecraft:max_stack_size'], 'condenser': STORED, 'crystallization_chamber': STORED, 'destabilizer': STORED, 'voidport': STORED, 'unstable_station': STORED}
LOWER_HALF_DROPS = ('canister_pump',)
"""What the item of a mined machine keeps of its block entity."""
TEXTS = {
    'void_lung': 'Collects _vacuum_ in the void, stronger the _deeper_ it hangs.',
    'atmospheric_engine': 'Turns _vacuum_ into _rotation_.',
    'vacuum_line': 'Carries _vacuum_ between machines. Long ones need _cables_.',
    'vacuum_regulator': 'Makes strong vacuum _weaker_ for your machines.',
    'vacuum_gauge': 'Shows how strong a line\'s _vacuum_ is.',
    'vacuum_pump': 'Uses _rotation_ to pump _vacuum_ from its _back_ to its _front_.',
    'vacuum_tank': 'Stores _vacuum_. Side by side they make _one big tank_.',
    'vacuum_canister': 'Carries _vacuum_ to your tanks and machines.',
    'canister_pump': 'Fills _Vacuum Canisters_.',
    'canister_rack': 'Empties _Vacuum Canisters_ into your machines.',
    'creative_vacuum_tank': 'An endless supply of the _strongest vacuum_.',
    'condenser': 'Cooks _water_ and some _potions_ into _vacuum_.',
    'crystallization_chamber': 'Uses _vacuum_ to grow _crystal dust_ into _shards_.',
    'destabilizer': 'Uses _vacuum_ to destabilize materials in a _Basin_.',
    'foot_valve': 'Draws endless _vacuum_ from the void, at the _lower end_ of a Vacuum Line.',
    'intake': 'Uses _vacuum_ to suck in what is loose _in front_ of it.',
    'voidport': 'Uses _vacuum_ to send _packages_ to another _Voidport_.',
    'unstable_station': 'Uses _vacuum_ to send _trains_ to another _Unstable Station_.',
}
LANG = {
    'goggles.vacuum.strength': 'Vacuum: %s',
    'goggles.vacuum.left': '%s%% left',
    'goggles.vacuum.none': 'No vacuum',
    'goggles.vacuum.needs': 'Needs vacuum %s',
    'goggles.vacuum.weak': 'Vacuum too weak',
    'goggles.vacuum.strong': 'Vacuum too strong',
    'display_source.vacuum': 'Vacuum strength',
    'display_source.vacuum_left': 'Vacuum left',
    'display_source.depth': 'Depth (y level)',
    'goggles.void_lung.strain': 'Strained: %s%%',
    'goggles.vacuum_line.depth': 'Down to y %s',
    'goggles.vacuum_line.weak': 'Needs a cable at y %s',
    'goggles.vacuum_tank.size': 'Tank: %sx%sx%s',
    'goggles.vacuum_regulator.weak': 'Only %s comes in',
    'gui.vacuum_regulator.set': 'Lets through',
    'gui.vacuum_regulator.vacuum': 'Strength',
    'goggles.condenser.liquid': '%s: %s mB',
    'goggles.condenser.makes': 'Makes vacuum %s',
    'goggles.condenser.waits': 'Makes vacuum %s once it is empty',
    'goggles.condenser.no_heat': 'Needs heat below it',
    'goggles.condenser.bottles': 'Full of empty bottles',
    'goggles.crystallization_chamber.water': 'Water: %s of %s mB',
    'goggles.crystallization_chamber.growing': 'Growing %s: %s%%',
    'goggles.crystallization_chamber.no_water': 'Needs water',
    'goggles.crystallization_chamber.no_dust': 'Needs %s of one crystal dust',
    'goggles.destabilizer.no_basin': 'Needs a Basin two blocks below it',
    'goggles.intake.draws.items': 'Draws in items',
    'goggles.intake.draws.small': 'Draws in leaves and small animals',
    'goggles.intake.draws.big': 'Draws in monsters and big animals',
    'goggles.intake.draws.heavy': 'Draws in players, sand and gravel',
    'goggles.intake.full': 'No room behind it',
    'goggles.voidport.matter': 'Stabilized Matter: %s',
    'goggles.voidport.no_belt': 'Needs a level belt below it',
    'goggles.voidport.waits': 'Waits for %s',
    'goggles.voidport.no_matter': 'Needs Stabilized Matter to get packages',
    'goggles.unstable_station.matter': 'Stabilized Matter: %s',
    'goggles.unstable_station.vacuum': 'Needs more vacuum for this train',
    'goggles.unstable_station.no_matter': 'Needs %s Stabilized Matter for this train',
    'goggles.unstable_station.name': 'No Unstable Station has that name',
    'goggles.unstable_station.room': 'No room for this train at the other station',
    'schedule.instruction.teleport': 'Teleport to Unstable Station',
    'schedule.instruction.teleport.summary': 'Teleport to:',
    'schedule.instruction.teleport.edit_box': 'Unstable Station Name',
    'schedule.instruction.teleport.edit_box_1': 'It can be in any dimension',
    'schedule.instruction.teleport.edit_box_2': 'Train leaves from the nearest Unstable Station',
    'goggles.canister_pump.no_pump': 'Needs a Vacuum Pump on its line',
    'goggles.canister_pump.other': 'Canister holds another strength',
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
    seal, valve, indicator, line = f'{ID}:airtight_seal', f'{ID}:one_way_valve', f'{ID}:leather_pressure_indicator', f'{ID}:vacuum_line'
    write(f'data/{ID}/recipe/vacuum_line.json', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': ['create:fluid_pipe', 'create:fluid_pipe', seal],
        'result': {'id': line, 'count': 2}})
    shaped('vacuum_pump', ['O', 'P', 'H'], {'O': valve, 'P': 'create:mechanical_pump', 'H': casing})
    shaped('vacuum_tank', ['I', 'T', 'H'], {'I': indicator, 'T': tank, 'H': casing})
    shaped('vacuum_canister', [' O ', 'SIS', ' S '], {'O': valve, 'I': indicator, 'S': sheet}, 2)
    shaped('canister_pump', [' V ', 'SIS', ' H '], {'V': line, 'S': sheet, 'I': indicator, 'H': casing})
    shaped('canister_rack', ['SSS', 'O O', 'SSS'], {'O': valve, 'S': sheet}, 2)
    shaped('vacuum_regulator', [' W ', 'SVS', ' I '], {'W': 'create:hand_crank', 'S': sheet, 'V': line, 'I': indicator})
    shaped('vacuum_gauge', ['I', 'H'], {'I': indicator, 'H': casing})
    shaped('condenser', [' P ', 'EBE', ' H '], {'E': seal, 'P': 'create:fluid_pipe', 'B': 'create:basin', 'H': casing})
    shaped('crystallization_chamber', ['SGS', 'GTG', 'SHS'], {'S': sheet, 'G': 'minecraft:glass', 'T': tank, 'H': casing}, 2)
    shaped('destabilizer', [' V ', 'ECE', ' H '], {'V': line, 'E': seal, 'C': f'{ID}:hadalite_shard', 'H': casing})
    crafted('foot_valve', [' DOD ', 'DCSCD', 'SSLSS', 'DCSCD', ' DHD '], {
        'O': valve, 'D': f'{ID}:driftsilver_sheet', 'C': f'{ID}:matter_cell', 'S': f'{ID}:stabilized_matter',
        'L': f'{ID}:void_lung', 'H': casing})
    shaped('intake', ['SOS', 'SCS', ' V '], {'S': sheet, 'O': valve, 'C': 'create:chute', 'V': line})
    shaped('voidport', [' V ', 'ETE', 'CMC'], {
        'V': line, 'E': seal, 'T': 'create:andesite_tunnel', 'C': f'{ID}:hadalite_shard', 'M': f'{ID}:matter_cell'})
    shaped('unstable_station', [' V ', 'ETE', 'CMC'], {
        'V': line, 'E': seal, 'T': 'create:track_station', 'C': f'{ID}:hadalite_shard', 'M': f'{ID}:matter_cell'})
    write(f'data/{ID}/recipe/destabilizing/unstable_matter.json', {
        'type': f'{ID}:destabilizing', 'ingredients': ['minecraft:ender_pearl'],
        'fluid_results': [{'id': f'{ID}:unstable_matter', 'amount': 8100}], 'processing_time': 100})
    for block, becomes in (('cobblestone', 'end_stone'), ('obsidian', 'crying_obsidian')):
        write(f'data/{ID}/recipe/destabilizing/{becomes}.json', {
            'type': f'{ID}:destabilizing', 'ingredients': [f'minecraft:{block}'],
            'results': [{'id': f'minecraft:{becomes}'}], 'processing_time': 100})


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
        words[f'block.{ID}.{name}.tooltip.summary'] = TEXTS[name]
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
