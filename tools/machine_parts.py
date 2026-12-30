"""The parts that only go into the machines and into each other, Hull Casing and End Stone Dust among them, made with Create's
machines: their names, items and recipes, and placeholder textures with an .aseprite next to each.

Run: python3 -I tools/machine_parts.py [--force <part>] (keeps a texture that is there, --force draws that part's anew)"""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import aseprite
from png_write import hexc, png
from resources import ID, ROOT, add_to_tag, name, write

NAMES = {'end_stone_dust': 'End Stone Dust', 'airtight_seal': 'Airtight Seal', 'incomplete_airtight_seal': 'Incomplete Airtight Seal', 'one_way_valve': 'One-Way Valve',
         'incomplete_one_way_valve': 'Incomplete One-Way Valve', 'leather_pressure_indicator': 'Leather Pressure Indicator',
         'incomplete_leather_pressure_indicator': 'Incomplete Leather Pressure Indicator', 'matter_cell': 'Matter Cell',
         'incomplete_matter_cell': 'Incomplete Matter Cell'}
QUARTER_BUCKET = 20250


def assembled(name, start, *steps, count=1):
    """Each step takes the unfinished part and gives it back; after the last one it is the part."""
    write(f'data/{ID}/recipe/sequenced_assembly/{name}.json', {
        'type': 'create:sequenced_assembly', 'ingredient': start, 'transitional_item': {'id': f'{ID}:incomplete_{name}'},
        'result': {'id': f'{ID}:{name}', **({'count': count} if count > 1 else {})}, 'sequence': list(steps)})


def adds(item):
    return {'type': 'create:deploying', 'target': '$ingredient', 'ingredient': item, 'results': ['$result']}


def fills(fluid, amount):
    of = {'type': 'fluid_tag', 'amount': amount, 'fluid_tag': fluid} if fluid.startswith('#') else {'type': 'fluid_stack', 'amount': amount, 'fluid': fluid}
    return {'type': 'create:filling', 'ingredient': '$ingredient', 'result': '$result', 'fluid_ingredient': of}


PRESSED = {'type': 'create:pressing', 'ingredient': '$ingredient', 'results': ['$result']}


def recipes():
    seal, nugget, kelp = f'{ID}:airtight_seal', '#c:nuggets/iron', 'minecraft:dried_kelp'
    assembled('airtight_seal', kelp, adds(kelp), fills('#c:honey', QUARTER_BUCKET // 2), count=2)
    assembled('one_way_valve', 'create:copper_sheet', adds(seal), adds(nugget))
    assembled('leather_pressure_indicator', 'create:iron_sheet', adds('minecraft:leather'), adds(seal), adds(nugget), PRESSED)
    assembled('matter_cell', 'create:sturdy_sheet', adds('#c:glass_panes/colorless'), adds(seal), fills(f'{ID}:unstable_matter', QUARTER_BUCKET), PRESSED)


def materials():
    """Hull Casing is made like Create's own casings, and End Stone Dust sets Unstable Matter."""
    dust = {'id': f'{ID}:end_stone_dust'}
    write(f'data/{ID}/recipe/item_application/hull_casing.json', {
        'type': 'create:item_application', 'target': ['minecraft:deepslate', 'minecraft:cobbled_deepslate', 'minecraft:end_stone'],
        'ingredient': 'create:iron_sheet', 'results': [{'id': f'{ID}:hull_casing'}]})
    write(f'data/{ID}/recipe/crushing/end_stone.json', {
        'type': 'create:crushing', 'ingredient': 'minecraft:end_stone', 'processing_time': 250, 'results': [dust, {'chance': 0.5, **dust}]})
    write(f'data/{ID}/recipe/mixing/stabilized_matter.json', {
        'type': 'create:mixing', 'ingredients': [dust['id']] * 4,
        'fluid_ingredients': [{'type': 'fluid_stack', 'amount': 8100, 'fluid': f'{ID}:unstable_matter'}],
        'results': [{'id': f'{ID}:stabilized_matter'}]})


def hull_casing():
    block = f'{ID}:block/hull_casing'
    write(f'assets/{ID}/models/block/hull_casing.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': block}})
    write(f'assets/{ID}/blockstates/hull_casing.json', {'variants': {'': {'model': block}}})
    write(f'assets/{ID}/items/hull_casing.json', {'model': {'type': 'minecraft:model', 'model': block}})
    write(f'data/{ID}/loot_table/blocks/hull_casing.json', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'condition': {'type': 'minecraft:survives_explosion'}, 'name': f'{ID}:hull_casing'}]}],
        'random_sequence': f'{ID}:blocks/hull_casing'})
    add_to_tag('data/minecraft/tags/block/mineable/pickaxe.json', 'hull_casing')


def data():
    for part in NAMES:
        write(f'assets/{ID}/models/item/{part}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:item/{part}'}})
        write(f'assets/{ID}/items/{part}.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:item/{part}'}})
    hull_casing()
    recipes()
    materials()
    name({**{f'item.{ID}.{part}': text for part, text in NAMES.items()},
          f'item.{ID}.end_stone_dust.tooltip.summary': 'Mixed with _Unstable Matter_, it sets into _Stabilized Matter_.',
          f'block.{ID}.hull_casing': 'Hull Casing',
          f'block.{ID}.hull_casing.tooltip.summary': 'The casing of the vacuum machines. Use an _Iron Sheet_ on _Deepslate_ or _End Stone_ to make it.'})


PICTURES = {
    'hull_casing': '''
a=1C1A22 b=27262C c=34343B d=3F4047 e=4E5058 f=656973 g=858C97 h=C9D5DE
gggggggggggggggf
gfffffffffffffec
gfhgfbbbbbbfhgec
gfgcbccccccbgcec
gffbceeeeeeeffec
gfbceeeeeeeeegec
gfbceefffeeefgec
gfbcefffeeeefgec
gfbceffeeeeffgec
gfbceeeeeffffgec
gfbceeeefffefgec
gffbeeeeeeefgfec
gfhgbeeeeefghgec
gfgcfggggggfgcec
geeeeeeeeeeeeeec
fccccccccccccccb''',
    'end_stone_dust': '''
a=6B5A3C b=9A8D5C c=C2BA83 d=DCE29C e=EEF6B4 f=FBFDDC
................
................
................
................
......bbb.......
.....bffea......
....bffeedba....
..bbeeeddccba...
.befeddededcba..
.bdddffeedccba..
bdeeefeddcbddca.
bdeedddccbddcca.
.abcccbbccccaa..
...aaaaaaaaa....
................
................''',
    'airtight_seal': '''
a=0E0B14 b=1C1921 c=302D35 d=46464D e=686E74 f=969EA2
h=662911 i=9E4415 j=D87215 k=F7A519 l=FFD45A m=FFF2A0
................
................
.....ddddcc.....
...deeeedddcb...
..efdbaaaabbdc..
.defa......bacb.
.efedb....abccb.
.deffeeddddccba.
..cdeedddccbaa..
..jmlkkkjjjihh..
.dellkkkjjiihba.
.eeedddcccbbbba.
..cdeeddcccbaa..
....bbbbbaaa....
................
................''',
    'incomplete_airtight_seal': '''
a=0E0B14 b=1C1921 c=302D35 d=46464D e=686E74 f=969EA2
................
................
.....ddddcc.....
...deeeedddcb...
..efdbaaaabbdc..
.defa......bacb.
.efedb....abccb.
.deffeeddddccba.
..cdeedddccbaa..
..bbcccccbbbaa..
.cedddddcccbbba.
.eeedddcccbbbba.
..cdeeddcccbaa..
....bbbbbaaa....
................
................''',
    'one_way_valve': '''
a=383A4D b=5C6479 c=8694A6 d=B7C5CE e=E4EAE2 f=121019 g=0B0A0D h=302F35 i=3E1B1C j=5B2924 k=8C4631 l=B26247
m=D67B5B n=F2AA88
................
................
........bba.....
......bdedag....
....bdeddcag....
...beedccag.....
...bddcaahfl....
...acaahffffk...
...mnnffffmlj...
...knnmmmllkj...
....jlmlkkji....
....kmnmlkki....
...mjnmlkkijj...
...knnmmmllkj...
....jjjjiiii....
................''',
    'incomplete_one_way_valve': '''
a=121019 b=302F35 c=454449 d=3E1B1C e=5B2924 f=8C4631 g=B26247 h=D67B5B i=F2AA88
................
................
................
................
................
.....fghhgf.....
....gbccbbbg....
...hbaaaaaabf...
...hiibbbbhge...
...fiihhhggfe...
....eghgffed....
....fhihgffd....
...heihgffdee...
...fiihhhggfe...
....eeeedddd....
................''',
    'leather_pressure_indicator': '''
a=1F1E2B b=383A4D c=5C6479 d=8694A6 e=B7C5CE f=E4EAE2 g=2E1A1E h=4A2A27 i=6C4031 j=8E5A3E k=AF7A50 l=CB9A68
m=E4BE90 n=CFC3AC o=EEE4CE p=B8343F
................
................
.....deeddc.....
...efoooooocb...
..dfoooooopocb..
..deooooppooba..
..ceoobpooonba..
..bdeoooooncba..
...cdedddccba...
..jmbcccbbbaih..
..ijkkkkjjiihg..
...gghiihhggg...
..jmmlllkkjjih..
..ijkkkkjjiihg..
...gggggggggg...
................''',
    'incomplete_leather_pressure_indicator': '''
a=1F1E2B b=383A4D c=5C6479 d=8694A6 e=B7C5CE f=E4EAE2 g=121019 h=2E1A1E i=4A2A27 j=6C4031 k=8E5A3E l=AF7A50
m=CB9A68 n=E4BE90
................
................
.....deeddc.....
...efggggggcb...
..dfggaaaaaacb..
..degaaaaaabba..
..ceaaaaabbbba..
..bdeabbbbbcba..
...cdedddccba...
..knbcccbbbaji..
..jkllllkkjjih..
...hhijjiihhh...
..knnmmmllkkji..
..jkllllkkjjih..
...hhhhhhhhhh...
................''',
    'matter_cell': '''
a=191B24 b=2A2A37 c=434251 d=525161 e=706E82 f=8E8DA1 g=ABAABC h=E4E3EE
i=0F0C18 j=1B1433 k=2B195B l=3D2482 m=52309E n=6A48C4 o=F773DB p=8BDCF7 q=BBA7FF
................
......cccc......
....ceggffdc....
..cghhggfeedcb..
..ehggffeedcba..
...beddcccbba...
...ijjjjjjjji...
...lqnnmlkkji...
...nhnmookkji...
...nqmookkjji...
...mnllkkpjji...
..dmlkkjjjjieb..
..ghgffeedccba..
...cddcccbbba...
....bbbaaaaa....
................''',
    'incomplete_matter_cell': '''
a=191B24 b=2A2A37 c=434251 d=525161 e=706E82 f=8E8DA1 g=ABAABC h=E4E3EE
................
......cccc......
....ceggffdc....
..cghhggfeedcb..
..ehggffeedcba..
...beddcccbba...
...aaaaaaaaaa...
...dfcbbbbbba...
...fhdbbbbbba...
...efcbbbbbaa...
...debbbbbaaa...
..ddcbbbaaaacb..
..ghgffeedccba..
...cddcccbbba...
....bbbaaaaa....
................'''}
"""Each picture's colours, a letter each, and its 16 rows of them. A dot is clear."""


def drawing(part):
    lines = PICTURES[part].strip().split('\n')
    colours = {'.': (0, 0, 0, 0), **{word[0]: hexc(int(word[2:], 16)) for line in lines if '=' in line for word in line.split()}}
    rows = [line for line in lines if '=' not in line]
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError(f'{part} is not 16 by 16: {[len(row) for row in rows]}')
    return [[colours[letter] for letter in row] for row in rows]


def textures():
    """Draws the ones that are missing; --force <part> draws that one anew."""
    for part in PICTURES:
        path = os.path.join(ROOT, f'assets/{ID}/textures/{"block" if part == "hull_casing" else "item"}/{part}')
        if os.path.exists(path + '.png') and part not in sys.argv:
            print('kept', part)
            continue
        png(path + '.png', drawing(part))
        aseprite.write(path)


if __name__ == '__main__':
    data()
    textures()
