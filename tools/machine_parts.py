"""The parts that only go into the machines and into each other, made with Create's machines: their names, items, recipes
and the tags they are in, and placeholder textures with an .aseprite next to each.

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
    # not a seal on a sheet: an indicator's belt would make valves whenever its leather Deployer stands still
    made('deploying', 'one_way_valve', target=seal, ingredient=sheet)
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
        json.dump({**words, **{f'item.{ID}.{name}': text for name, text in NAMES.items()}, 'tag.item.c.plates.driftsilver': 'Driftsilver Plates'},
                  f, indent=2, ensure_ascii=False)
        f.write('\n')


PICTURES = {
    'airtight_seal': '''
a=0D0F0A b=1A1D13 c=2A2E1E d=3E4430 e=5A6146 f=7F8767 g=B4531C h=D56B2B i=EA8E16
................
...........ddc..
.......ddddefec.
.....deffedcc.b.
....deiihhdccbb.
...deiaaaahdcbb.
..deiabbbbcgcba.
..ddha....cgba..
.dedch....gcba..
.dfdccghhgccba..
decccccccccba...
dc..dcccccbaa...
.bdccbbbbbaa....
.abbbaaaaa......
..aaa...........
................''',
    'one_way_valve': '''
a=1E222B b=363B45 c=565D67 d=7E868F e=A9B1B7 f=D5DBDD g=FFFFFF h=0D0F0A i=1A1D13 j=2A2E1E k=3E4430 l=B4531C
m=D56B2B n=EA8E16
...........bbb..
..........bgfeb.
.........jibfedb
........bckibeda
.......bcgggibda
......bdcbbghia.
.....bdgggbgbha.
...bbbbccgbgba..
..bgffebbgbba...
.bgfhhfebgbba...
bgfhnnhedbca....
bfhniimhdcba....
bfhmiilhdca.....
beehllhddcb.....
.bdehhddcb......
..bbbbbbb.......''',
    'leather_pressure_indicator': '''
a=1E222B b=363B45 c=565D67 d=7E868F e=A9B1B7 f=D5DBDD g=FFFFFF h=35170A i=51210C j=7F3919 k=A74E21 l=D0662E
m=EE8E58 n=F9BE93 o=1A1D13 p=3E4430 q=D3BF9B r=F4E9CF s=E2323A t=9C1F2C
......bbb.......
.....bgdab......
..bbbeecabbb....
.bgffbaaacedb...
.cgffffeeedda...
.aceeeeddccba...
.aooppooooooh...
.jnnmmlllbbbbb..
..hjkkkkbggfecb.
.jnhhiibgrrrrsca
.knnmmlbfrrrstca
..hjkkkbfrrstqca
.bihhiiberatqqca
.bgfeedacrrqqqca
..abccbaacccbba.
....aaaa.aaaaa..''',
    'incomplete_leather_pressure_indicator': '''
a=1E222B b=363B45 c=565D67 d=7E868F e=A9B1B7 f=D5DBDD g=FFFFFF h=35170A i=51210C j=7F3919 k=A74E21 l=D0662E
m=EE8E58 n=F9BE93 o=1A1D13 p=3E4430
......bbb.......
.....bgdab......
..bbbeecabbb....
.bgffbaaacedb...
.cgffffeeedda...
.aceeeeddccba...
.aooppooooooh...
.jnnmmlllbbbbb..
..hjkkkkbggfecb.
.jnhhiibgbaaabca
.knnmmlbfaaaabca
..hjkkkbfaaeabca
.bihhiibeaaaabca
.bgfeedacbabbbca
..abccbaacccbba.
....aaaa.aaaaa..''',
    'driftsilver_sheet': '''
a=1C2450 b=26345F c=2F3F6B d=4A689A e=6C95BE f=90BCD7 g=AFD5E6 h=C6E5EF i=FFFFFF
................
................
................
..........dd....
........ddiid...
......ddhiigfd..
....ddhhiigeffc.
..ddhhhiigdffhec
.dhhhhiigdffhedb
.cihhiggeffhedb.
..cihgggffddbb..
...ciggfddbb....
....ciddbb......
.....bba........
................
................''',
    'matter_cell': '''
a=26345F b=2F3F6B c=4A689A d=6C95BE e=90BCD7 f=C6E5EF g=FFFFFF h=0D0F0A i=1A1D13 j=2A2E1E k=3E4430 l=1B1433
m=2B195B n=3D2482 o=52309E p=6A48C4 q=F773DB r=8BDCF7 s=F3AF7B
......bbbb......
.....bgfdca.....
.....bkjiha.....
...bbcgfedcbb...
.bggffeeeedddca.
.bjggffeedddcha.
.bgkjggfdcbhiaa.
.bgpojjgciincba.
..epgqnfcnmmda..
..eonnnfcmnrda..
..epnmofcmqmda..
..eosnmecnmlca..
..dfonnecmnmca..
..bggfoecndcba..
...abdfgdbaaa...
.....aabaa......''',
    'incomplete_matter_cell': '''
a=26345F b=2F3F6B c=4A689A d=6C95BE e=90BCD7 f=C6E5EF g=FFFFFF h=0D0F0A i=1A1D13 j=2A2E1E k=3E4430
................
................
......kjji......
...bbkhhhhibb...
.bggffkjjidddca.
.bjggffeedddcha.
.bgkjggfdcbhiaa.
.bg..jjgcii.cba.
..e....fc...da..
..e....fc...da..
..e....fc...da..
..e...cec...ca..
..dfccdecbbbca..
..bggfcecbdcba..
...abdfgdbaaa...
.....aabaa......'''}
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
