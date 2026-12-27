"""The parts that only go into the machines, each made with one of Create's machines: their names, items, recipes and the
tags they are in, and placeholder textures with an .aseprite next to each.

Run: python3 -I tools/machine_parts.py (keeps a texture that is there; --force draws it anew)"""
import json
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import aseprite
from png_write import hexc, png
from void_data import ID, ROOT, flat_item, write

NAMES = {'airtight_seal': 'Airtight Seal', 'one_way_valve': 'One-Way Valve', 'leather_pressure_indicator': 'Leather Pressure Indicator',
         'incomplete_leather_pressure_indicator': 'Incomplete Leather Pressure Indicator', 'driftsilver_sheet': 'Driftsilver Sheet',
         'matter_cell': 'Matter Cell', 'incomplete_matter_cell': 'Incomplete Matter Cell'}
QUARTER_BUCKET = 20250


def made(kind, name, count=1, **takes):
    write(f'data/{ID}/recipe/{kind}/{name}.json', {
        'type': f'create:{kind}', **takes, 'results': [{'id': f'{ID}:{name}', **({'count': count} if count > 1 else {})}]})


def assembled(name, start, *steps):
    """Each step takes the unfinished part and gives it back; after the last one it is the part."""
    write(f'data/{ID}/recipe/sequenced_assembly/{name}.json', {
        'type': 'create:sequenced_assembly', 'ingredient': start, 'transitional_item': {'id': f'{ID}:incomplete_{name}'},
        'result': {'id': f'{ID}:{name}'}, 'sequence': list(steps)})


def adds(item):
    return {'type': 'create:deploying', 'target': '$ingredient', 'ingredient': item, 'results': ['$result']}


def fills(fluid, amount):
    return {'type': 'create:filling', 'ingredient': '$ingredient', 'result': '$result',
            'fluid_ingredient': {'type': 'fluid_stack', 'amount': amount, 'fluid': fluid}}


PRESSED = {'type': 'create:pressing', 'ingredient': '$ingredient', 'results': ['$result']}


def recipes():
    sheet, seal = 'create:iron_sheet', f'{ID}:airtight_seal'
    # not in a Press: that would also pack the kelp and the honeycombs into blocks
    made('mixing', 'airtight_seal', 4, ingredients=['minecraft:dried_kelp'] * 4 + ['minecraft:honeycomb'])
    made('deploying', 'one_way_valve', target=sheet, ingredient=seal)
    # Leather goes first: a seal on a bare sheet already makes a One-Way Valve
    assembled('leather_pressure_indicator', sheet, adds('minecraft:leather'), adds(seal), adds('#c:nuggets/iron'), PRESSED)
    made('pressing', 'driftsilver_sheet', ingredient=f'{ID}:driftsilver_ingot')
    assembled('matter_cell', f'{ID}:driftsilver_sheet', adds(seal), fills(f'{ID}:unstable_matter', QUARTER_BUCKET), PRESSED)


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


PICTURES = {
    'airtight_seal': '''
a=0D0F0A b=1A1D13 c=2A2E1E d=3E4430 e=5A6146 f=7F8767 g=A7AE8C
......bbbb......
.....bgffeb.....
..bbbbfaaebbbb..
..bggffeeeeedb..
..bgfdbbbbbcdb..
.bbfdbaaaaabcbb.
bgffba....abcedb
bfafb......bdaea
bfafb......beada
beffbb....bbedca
.bbfgebbbbeedba.
..bfggfffeedca..
..bdefeeeeddca..
..aabbeaacbaaa..
.....bdccca.....
......aaaa......''',
    'one_way_valve': '''
a=1E222B b=363B45 c=565D67 d=7E868F e=A9B1B7 f=D5DBDD g=FFFFFF
......bbbb......
.....bgffeb.....
..bbbbfaaebbbb..
..bggffeeeeedb..
..bgfdbbbbbcdb..
.bbfdbaaaaabcbb.
bgffba....abcedb
bfafb......bdaea
bfafb......beada
beffbb....bbedca
.bbfgebbbbeedba.
..bfggfffeedca..
..bdefeeeeddca..
..aabbeaacbaaa..
.....bdccca.....
......aaaa......''',
    'leather_pressure_indicator': '''
a=1E222B b=363B45 c=565D67 d=7E868F e=A9B1B7 f=D5DBDD g=FFFFFF h=2B1410 i=4A2218 j=74391F k=A0582E l=C77F47
m=E3A668 n=F6CC94
.....bbbbbb.....
...bbfgggfebb...
..bgfbbbbbddeb..
.bgfbaaaaaabdcb.
.bffebaaaabddcb.
.bbffggfeedccbb.
..bbbdeeedcbbh..
.ikmmjbbbbjlkjh.
..ikmmnnmmlkjh..
..hhijkkkjjihh..
.ikmihhhhhhhkjh.
..ikmmnnmmlkjh..
.bbhijkkkjjihcb.
bffbhhhhhhhhacda
.bfgggfffeeddca.
..aaaabbbbaaaa..''',
    'incomplete_leather_pressure_indicator': '''
a=1E222B b=363B45 c=565D67 d=7E868F e=A9B1B7 f=D5DBDD g=FFFFFF h=2B1410 i=4A2218 j=74391F k=A0582E l=C77F47
m=E3A668 n=F6CC94
................
................
................
.....iiiiii.....
...iimnnnmlii...
..imnjhhhhjkli..
.ikmjhhhhhhhjkh.
.ikmmjhhhhjkljh.
..ikmmnnmmlkjh..
..hhijkkkjjihh..
.ikmihhhhhhhkjh.
..ikmmnnmmlkjh..
.bbhijkkkjjihcb.
bffbhhhhhhhhacda
.bfgggfffeeddca.
..aaaabbbbaaaa..''',
    'driftsilver_sheet': '''
a=26345F b=3A5088 c=5B82B4 d=85B2D2 e=B0D7E8 f=DDF3F8 g=FFFFFF
................
.........bb.....
........beeb....
......bbgfeeb...
....bbeggffeeb..
.bbbcdefggffeeb.
bfgeccdefggffeea
bfgfeccdefggffea
bdfgfeccdefggfda
.bdfgfeccdefgeca
..bdfgfeccdedca.
...bdfgfeddcaa..
....bcdddcaa....
.....aaaaa......
................
................''',
    'matter_cell': '''
a=26345F b=3A5088 c=5B82B4 d=85B2D2 e=B0D7E8 f=DDF3F8 g=FFFFFF h=1C8F70 i=3CC886 j=78EFA4 k=BDFDC4 l=F4FFE4
m=0F0C18 n=151026 o=1B1433 p=2B195B q=3D2482 r=52309E s=6A48C4 t=F773DB u=81F7B0 v=8BDCF7 w=F3AF7B
......bbbb......
.....blkjib.....
...bbfjihhcbb...
..bgfebbbbcdeb..
..bfeboqrqpbdb..
.bgborgsrqpobda.
.bfbqgsrqpoobca.
.bfprsrqtponpca.
.bepqrqppoonoca.
.bdbpvqoonunbca.
.bebopoonnnobca.
..bebnownnmbda..
..bfebbbaabdca..
...beffeddcca...
....aacccbaa....
......aaaa......''',
    'incomplete_matter_cell': '''
a=26345F b=3A5088 c=5B82B4 d=85B2D2 e=B0D7E8 f=DDF3F8 g=FFFFFF h=073A44 i=1C8F70 j=3CC886 k=78EFA4 l=BDFDC4
m=F4FFE4
......bbbb......
.....bmlkjb.....
...bbfkjiicbb...
..bgfebbbbcdeb..
..bfeb....bddb..
.bgb........bda.
.bfb........bca.
.bfc........cca.
.bec...hh...bca.
.bdb..hmlh..bca.
.beb.hmlkjh.bca.
..bebhlkjihbda..
..bfebhjihbdca..
...beffeddcca...
....aacccbaa....
......aaaa......'''}
"""Each picture's colours, a letter each, and its 16 rows of them. A dot is clear."""


def drawing(name):
    lines = PICTURES[name].strip().split('\n')
    colours = {'.': (0, 0, 0, 0), **{word[0]: hexc(int(word[2:], 16)) for line in lines if '=' in line for word in line.split()}}
    rows = [line for line in lines if '=' not in line]
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError(f'{name} is not 16 by 16: {[len(row) for row in rows]}')
    return [[colours[letter] for letter in row] for row in rows]


def textures():
    for name in NAMES:
        path = os.path.join(ROOT, f'assets/{ID}/textures/item/{name}')
        if os.path.exists(path + '.png') and '--force' not in sys.argv:
            print('kept', name)
            continue
        png(path + '.png', drawing(name))
        aseprite.write(path)


if __name__ == '__main__':
    data()
    textures()
