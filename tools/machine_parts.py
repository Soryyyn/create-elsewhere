"""The parts that only go into the machines and into each other, made with Create's machines: their names, items, recipes
and the tags they are in, and placeholder textures with an .aseprite next to each. Liquid Rubber, which the Airtight Seal is
pressed from, too: its textures are Create's chocolate in the black of the seal, read from the Create Fly jar in the Gradle
cache.

Run: python3 -I tools/machine_parts.py (keeps a texture that is there; --force draws it anew)"""
import glob
import json
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import aseprite
from png_read import decode
from png_write import hexc, png
from void_data import ID, ROOT, flat_item, model, state, write

NAMES = {'airtight_seal': 'Airtight Seal', 'one_way_valve': 'One-Way Valve', 'incomplete_one_way_valve': 'Incomplete One-Way Valve',
         'leather_pressure_indicator': 'Leather Pressure Indicator', 'incomplete_leather_pressure_indicator': 'Incomplete Leather Pressure Indicator',
         'driftsilver_sheet': 'Driftsilver Sheet', 'matter_cell': 'Matter Cell', 'incomplete_matter_cell': 'Incomplete Matter Cell'}
RUBBER = 'liquid_rubber'
QUARTER_BUCKET = 20250
CREATE = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/26.3-*/*/create-fly-26.3-*.jar')
BLACKS = [0x0B0A0D, 0x161519, 0x222126, 0x302F35, 0x454449]
"""From dark to light, the colours of the Airtight Seal."""
IN_BUCKET = {0x612A34: 0x161519, 0x904238: 0x222126, 0xAF523D: 0x302F35, 0xCE6B4C: 0x454449, 0xF98965: 0x8B8C90}
"""The chocolate in Create's bucket, and what it becomes. The iron stays."""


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
    seal, nugget = f'{ID}:airtight_seal', '#c:nuggets/iron'
    write(f'data/{ID}/recipe/mixing/{RUBBER}.json', {
        'type': 'create:mixing', 'ingredients': ['minecraft:dried_kelp'] * 4,
        'fluid_ingredients': [{'type': 'fluid_tag', 'amount': QUARTER_BUCKET, 'fluid_tag': '#c:honey'}],
        'fluid_results': [{'amount': 2 * QUARTER_BUCKET, 'id': f'{ID}:{RUBBER}'}]})
    made('compacting', 'airtight_seal', 2, fluid_ingredients=[{'type': 'fluid_stack', 'amount': QUARTER_BUCKET, 'fluid': f'{ID}:{RUBBER}'}])
    assembled('one_way_valve', 'create:copper_sheet', adds(seal), adds(nugget))
    assembled('leather_pressure_indicator', 'create:iron_sheet', adds('minecraft:leather'), adds(seal), adds(nugget), PRESSED)
    made('pressing', 'driftsilver_sheet', ingredient=f'{ID}:driftsilver_ingot')
    assembled('matter_cell', f'{ID}:driftsilver_sheet', adds('#c:glass_panes/colorless'), adds(seal), fills(f'{ID}:unstable_matter', QUARTER_BUCKET), PRESSED)


def data():
    for name in NAMES:
        flat_item(name, f'{ID}:item/{name}')
    flat_item(f'bucket_of_{RUBBER}', f'{ID}:item/bucket_of_{RUBBER}')
    model(RUBBER, {'textures': {'particle': f'{ID}:block/{RUBBER}_still'}})
    state(RUBBER, {'variants': {'': {'model': f'{ID}:block/{RUBBER}'}}})
    # like Create's honey and chocolate: one swims in it
    write('data/minecraft/tags/fluid/water.json', {'values': [f'{ID}:{RUBBER}', f'{ID}:flowing_{RUBBER}']})
    recipes()
    write('data/c/tags/item/plates/driftsilver.json', {'values': [f'{ID}:driftsilver_sheet']})
    write('data/c/tags/item/plates.json', {'values': ['#c:plates/driftsilver']})
    path = os.path.join(ROOT, f'assets/{ID}/lang/en_us.json')
    with open(path) as f:
        words = json.load(f)
    with open(path, 'w') as f:
        json.dump({**words, **{f'item.{ID}.{name}': text for name, text in NAMES.items()},
                   f'item.{ID}.bucket_of_{RUBBER}': 'Bucket of Liquid Rubber', f'block.{ID}.{RUBBER}': 'Liquid Rubber', f'fluid.{ID}.{RUBBER}': 'Liquid Rubber', 'tag.item.c.plates.driftsilver': 'Driftsilver Plates'},
                  f, indent=2, ensure_ascii=False)
        f.write('\n')


PICTURES = {
    'airtight_seal': '''
a=0B0A0D b=161519 c=222126 d=302F35 e=454449 f=636269 g=8B8C90 h=6E2F16 i=A34B1A j=D56B2B k=EA8E16 l=FAAB1C
m=FFCE5D
................
................
................
....deeeeddc....
..dfbaaaaaaacb..
.dfbaaaaaaaaacb.
.egfbaaaaaabdcb.
.eggffeeeedddcb.
..dffeeeedddcb..
..jlmkkkkkkjih..
.dflmkkkkkjjidb.
.eggffeeeeddcba.
..dffeeeeddcba..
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
a=26345F b=2F3F6B c=4A689A d=6C95BE e=90BCD7 f=AFD5E6 g=C6E5EF h=FFFFFF i=0F0C18 j=1B1433 k=2B195B l=3D2482
m=52309E n=6A48C4 o=F773DB p=8BDCF7
................
......cccb......
....cchgdabb....
..ccggfdcbfeeb..
..chhggffeeddb..
...bdeddccbba...
...jbbbaaaaai...
...kmnllllkji...
...kmnllolkji...
...kmnllllkji...
...kmnlllpkji...
..cgmnlllkkjdb..
..chhggffeeddb..
...bdeddccbba...
....bbbaaaaa....
................''',
    'incomplete_matter_cell': '''
a=26345F b=2F3F6B c=4A689A d=6C95BE e=90BCD7 f=AFD5E6 g=C6E5EF h=FFFFFF
................
......cccb......
....cchgdabb....
..ccggfdcbfeeb..
..chhggffeeddb..
...bdeddccbba...
...abbbaaaaaa...
...cbdbbbbabb...
...cbdbbbbabb...
...cbdbbbbabb...
...cbdbbbbabb...
..cgbdbbbbabdb..
..chhggffeeddb..
...bdeddccbba...
....bbbaaaaa....
................'''}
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


def luma(pixel):
    return 0.299 * pixel[0] + 0.587 * pixel[1] + 0.114 * pixel[2]


def black(shade):
    """Between the darkest and the lightest black, for a shade from 0 to 1."""
    at = shade * (len(BLACKS) - 1)
    low = min(int(at), len(BLACKS) - 2)
    return tuple(round(a + (b - a) * (at - low)) for a, b in zip(hexc(BLACKS[low])[:3], hexc(BLACKS[low + 1])[:3])) + (255,)


def rubber():
    pictures = {f'block/{RUBBER}_still': 1, f'block/{RUBBER}_flow': 2, f'item/bucket_of_{RUBBER}': 0}
    folder = os.path.join(ROOT, f'assets/{ID}/textures')
    missing = [name for name in pictures if '--force' in sys.argv or not os.path.exists(os.path.join(folder, name + '.png'))]
    for name in pictures:
        if name not in missing:
            print('kept', name.split('/')[1])
    if not missing:
        return
    with zipfile.ZipFile(sorted(glob.glob(CREATE))[-1]) as jar:
        still, flow, bucket = (decode(jar.read(f'assets/create/textures/{name}.png'))[2] for name in ('block/chocolate_still', 'block/chocolate_flow', 'item/chocolate_bucket'))
    lights = [luma(pixel) for rows in (still, flow) for row in rows for pixel in row]
    least, most = min(lights), max(lights)
    drawn = [[[black((luma(pixel) - least) / (most - least)) for pixel in row] for row in rows] for rows in (still, flow)]
    drawn.append([[hexc(IN_BUCKET[colour]) if (colour := pixel[0] << 16 | pixel[1] << 8 | pixel[2]) in IN_BUCKET else tuple(pixel) for pixel in row] for row in bucket])
    for (name, ticks), rows in zip(pictures.items(), drawn):
        if name not in missing:
            continue
        path = os.path.join(folder, name)
        png(path + '.png', rows)
        if ticks:
            write(f'assets/{ID}/textures/{name}.png.mcmeta', {'animation': {'frametime': ticks}})
            aseprite.write_film(path, len(rows[0]), ticks, RUBBER)
        else:
            aseprite.write(path)


if __name__ == '__main__':
    data()
    textures()
    rubber()
