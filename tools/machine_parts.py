"""The parts that only go into the machines, each made with one of Create's machines: their names, items, recipes and the
tags they are in, and placeholder textures with an .aseprite next to each.

Run: python3 -I tools/machine_parts.py (keeps a texture that is there; --force draws it anew)"""
import json
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import aseprite
from painted import COPPER, CREAM, CREAM_SHADE, IRON, NEEDLE, SOOT, STEEL
from png_write import hexc, png
from pressure_models import LEATHER, STREAK, VOID
from void_data import ID, ROOT, flat_item, write
from void_textures import CRYSTALS, SILVER

NAMES = {'bellows': 'Bellows', 'incomplete_bellows': 'Incomplete Bellows', 'sealed_piston': 'Sealed Piston', 'copper_coil': 'Copper Coil',
         'vacuum_gauge': 'Vacuum Gauge', 'iron_shutter': 'Iron Shutter', 'driftsilver_sheet': 'Driftsilver Sheet',
         'driftsilver_ring': 'Driftsilver Ring', 'polished_hadalite': 'Polished Hadalite', 'matter_cell': 'Matter Cell',
         'incomplete_matter_cell': 'Incomplete Matter Cell'}
QUARTER_BUCKET = 20250


def result(name, count=1):
    return {'id': f'{ID}:{name}', **({'count': count} if count > 1 else {})}


def deployed(name, onto, item):
    write(f'data/{ID}/recipe/deploying/{name}.json', {
        'type': 'create:deploying', 'target': onto, 'ingredient': item, 'results': [result(name)]})


def sawn(name, of, count=1):
    write(f'data/{ID}/recipe/cutting/{name}.json', {
        'type': 'create:cutting', 'ingredient': of, 'processing_time': 100, 'results': [result(name, count)]})


def assembled(name, start, loops, *steps):
    """Each step takes the unfinished part and gives it back; after the last round it is the part."""
    write(f'data/{ID}/recipe/sequenced_assembly/{name}.json', {
        'type': 'create:sequenced_assembly', 'ingredient': start, 'transitional_item': {'id': f'{ID}:incomplete_{name}'},
        'result': result(name), **({'loops': loops} if loops > 1 else {}), 'sequence': list(steps)})


def adds(item):
    return {'type': 'create:deploying', 'target': '$ingredient', 'ingredient': item, 'results': ['$result']}


def fills(fluid, amount):
    return {'type': 'create:filling', 'ingredient': '$ingredient', 'result': '$result',
            'fluid_ingredient': {'type': 'fluid_stack', 'amount': amount, 'fluid': fluid}}


PRESSED = {'type': 'create:pressing', 'ingredient': '$ingredient', 'results': ['$result']}


def recipes():
    assembled('bellows', 'minecraft:leather', 2, adds('#c:nuggets/iron'), adds('minecraft:leather'), PRESSED)
    deployed('sealed_piston', 'create:iron_sheet', 'minecraft:leather')
    sawn('copper_coil', 'create:copper_sheet')
    deployed('vacuum_gauge', 'minecraft:compass', f'{ID}:pelagite_dust')
    sawn('iron_shutter', 'minecraft:iron_trapdoor', 2)
    write(f'data/{ID}/recipe/pressing/driftsilver_sheet.json', {
        'type': 'create:pressing', 'ingredient': f'{ID}:driftsilver_ingot', 'results': [result('driftsilver_sheet')]})
    write(f'data/{ID}/recipe/compacting/driftsilver_ring.json', {
        'type': 'create:compacting', 'heat_requirement': 'heated', 'ingredients': [f'{ID}:driftsilver_sheet'] * 2,
        'results': [result('driftsilver_ring')]})
    write(f'data/{ID}/recipe/sandpaper_polishing/polished_hadalite.json', {
        'type': 'create:sandpaper_polishing', 'ingredient': f'{ID}:hadalite_shard', 'result': result('polished_hadalite')})
    assembled('matter_cell', f'{ID}:driftsilver_sheet', 1, adds(f'{ID}:polished_hadalite'),
              fills(f'{ID}:unstable_matter', QUARTER_BUCKET), PRESSED)


def data():
    for name in NAMES:
        flat_item(name, f'{ID}:item/{name}')
    recipes()
    write('data/c/tags/item/plates/driftsilver.json', {'values': [f'{ID}:driftsilver_sheet']})
    write('data/c/tags/item/plates.json', {'values': ['#c:plates/driftsilver']})
    path = os.path.join(ROOT, f'assets/{ID}/lang/en_us.json')
    with open(path) as f:
        words = json.load(f)
    with open(path, 'w') as f:
        json.dump({**words, **{f'item.{ID}.{name}': text for name, text in NAMES.items()}}, f, indent=2, ensure_ascii=False)
        f.write('\n')


COLOURS = {**dict(zip('klmnopq', IRON[1:8])), **dict(zip('rstuvwx', STEEL[1:])), **dict(zip('ABCDEF', LEATHER)),
           **dict(zip('GHIJKLM', (COPPER[0], COPPER[1], COPPER[3], COPPER[5], COPPER[7], COPPER[8], COPPER[9]))),
           **dict(zip('01234567', SILVER)), **dict(zip('NOPQRST', CRYSTALS['hadalite'])), **dict(zip('abcdef', (VOID[0], VOID[2], VOID[4], VOID[6], VOID[7], VOID[8]))),
           'y': STREAK[0], 'z': STREAK[2], 'U': CREAM, 'V': CREAM_SHADE, 'W': NEEDLE, 'X': SOOT, 'Y': CRYSTALS['pelagite'][2]}
"""The letters the pictures below are drawn in, each ramp from dark to light: k to q iron, r to x steel, A to F leather, G to M copper,
0 to 7 driftsilver, N to T Hadalite, a to f Unstable Matter with y and z for its streaks, U and V a dial, W its needle, X soot and
Y Pelagite. A dot is clear."""
PICTURES = {
    'bellows': '''
................
..kkkkkkkkkkkk..
..kxwwvvvvuutk..
..kuttttssssrk..
..kkkkkkkkkkkk..
...AFEEEEDDCA...
..AFEEEEDDDCCA..
...AABBBBBBAA...
...AFEEEEDDCA...
..AFEEEEDDDCCA..
...AABBBBBBAA...
...AFEEEEDDCA...
..kkkkkkkkkkkk..
..kwvvuuuuttsk..
..kkkkkkkkkkkk..
................''',
    'incomplete_bellows': '''
................
................
................
................
................
................
...AAAAAAAAAA...
..AFFEEEEDDDCA..
..AFEEEEDDDCCA..
...AABBBBBBAA...
...AFEEEEDDCA...
..kkkkkkkkkkkk..
..kwvvuuuuttsk..
..kkkkkkkkkkkk..
................
................''',
    'sealed_piston': '''
................
.....AAAAAA.....
...AAFFEEEEAA...
..AFFEEEEEDDDA..
..AEEEEEEDDDCA..
..kAAEEEDDDAAk..
..kxwAAAAAAsrk..
..kxwvvuuttsrk..
..kwvvvuuttsrk..
...kkvvuutkkk...
.....kkkkkk.....
......kwtk......
......kvtk......
......kvsk......
......kkkk......
................''',
    'vacuum_gauge': '''
................
.....kkkkkk.....
...kkxwwwvvkk...
..kxwUUYUUUutk..
..kwUYUUUUYUsk..
.kxUUUUUUUUWVsk.
.kwUUUUUUUWWVsk.
.kwYUUUUUWWUYsk.
.kvUUUUUWWUVVrk.
.kvUUUUXXUUVVrk.
..kuUUUXXUVVrk..
..kutVVVVVVrrk..
...kkttsssrkk...
.....kkkkkk.....
......kwtk......
......kkkk......''',
    'iron_shutter': '''
................
...kkkkkkkkkk...
...kxwwwvvvuk...
...kwkkkkkkuk...
...kwvvuuttuk...
...kvttsssrtk...
...kvkkkkkktk...
...kvvvuutttk...
...kvttsssrtk...
...kukkkkkktk...
...kuvvuuttsk...
...kuttsssrsk...
...kukkkkkksk...
...kuttttsssk...
...kkkkkkkkkk...
................''',
    'driftsilver_sheet': '''
................
................
................
................
........111.....
.....1114641....
..11146666641...
.1766666666641..
.15766666666641.
..1576666665420.
...15765542000..
....1622000.....
.....000........
................
................
................''',
    'driftsilver_ring': '''
................
.....000000.....
...0077666500...
..077641115540..
..07610...0140..
.0761......0140.
.076........030.
.061........030.
.061........030.
.051........020.
.0540......0120.
..0540...00120..
..044333332210..
...0033222100...
.....000000.....
................''',
    'polished_hadalite': '''
................
................
....NNNNNNNN....
...NRSSSSRRQN...
..NRSTTTSSRRQN..
..NRRSSSSRRQQN..
..NQSTTSSRRPPN..
..NQSTSSSRRPPN..
..NQSSSSRRRPPN..
..NPRSRRRRQOPN..
..NPQQQQQQQOON..
...NPPPPPOOON...
....NNNNNNNN....
................
................
................''',
    'matter_cell': '''
................
.0000......0000.
.07600000000640.
.06576666665430.
.00600000000400.
..060acddca040..
..060cdeedb030..
..050dyRSdc030..
..050deQRzc030..
..040cddedb020..
..040acdcba020..
.00300000000200.
.06433333332230.
.04300000000210.
.0000......0000.
................'''}


def rows_of(picture):
    rows = picture.strip('\n').split('\n')
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError(f'not 16 by 16: {[len(row) for row in rows]}')
    return [list(row) for row in rows]


def coil():
    """A flat spiral, as on top of the Condenser: the pipe is two pixels wide, lit from the top left."""
    turns = [(0, 0), (4, 0), (4, 4), (0, 4), (0, 1), (3, 1), (3, 3), (1, 3), (1, 2), (2, 2)]
    pipe = set()
    for (x0, y0), (x1, y1) in zip(turns, turns[1:]):
        pipe |= {(x, y) for x in range(1 + 3 * min(x0, x1), 3 + 3 * max(x0, x1)) for y in range(1 + 3 * min(y0, y1), 3 + 3 * max(y0, y1))}
    rows = [['G' if min(x, y) and max(x, y) < 15 or (0 < x < 15 or 0 < y < 15) else '.' for x in range(16)] for y in range(16)]
    for x, y in pipe:
        lit = ((x, y - 1) not in pipe) + ((x - 1, y) not in pipe) - ((x, y + 1) not in pipe) - ((x + 1, y) not in pipe)
        rows[y][x] = 'IJKLM'[max(0, min(4, 2 + lit))]
    return rows


def started():
    """The first step of a Matter Cell: a crystal on the sheet."""
    rows = rows_of(PICTURES['driftsilver_sheet'])
    for y, row in enumerate(('..NNN..', '.NTSRN.', 'NSTSRQN', 'NRSRQPN', '.NQQPN.', '..NNN..'), 4):
        for x, letter in enumerate(row, 5):
            if letter != '.':
                rows[y][x] = letter
    return rows


def textures():
    drawn = {**{name: rows_of(picture) for name, picture in PICTURES.items()}, 'copper_coil': coil(), 'incomplete_matter_cell': started()}
    for name in NAMES:
        path = os.path.join(ROOT, f'assets/{ID}/textures/item/{name}')
        if os.path.exists(path + '.png') and '--force' not in sys.argv:
            print('kept', name)
            continue
        colours = {letter: colour if isinstance(colour, tuple) else hexc(colour) for letter, colour in COLOURS.items()}
        png(path + '.png', [[colours[letter] if letter != '.' else (0, 0, 0, 0) for letter in row] for row in drawn[name]])
        aseprite.write(path)


if __name__ == '__main__':
    data()
    textures()
