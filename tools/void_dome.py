"""Draws the Void Dome: a casing of the pressure machines' iron and steel, and the gyroscope the shaft at its back drives, two
rings round a star, which VoidDomeRenderer lifts and leans. Writes its blockstate, item, recipe, loot table, texts and tag too.

Run: python3 -I tools/void_dome.py (keeps a texture that is there; --force draws it anew)
     python3 -I tools/void_dome.py --look a|b|c (draws another of its three looks, texture too, and tells the renderer)

The looks: a, the Well, a casing with steel caps and a well, which the gyroscope sleeps on and rises out of. b, the Yoke, a
plate on a pot, out of which two rams lift the outer ring by its pivots and turn with it. c, the Lantern, a foot, a neck and a
sill with the gyroscope behind glass."""
import json
import math
import os
import re
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pressure_models
from painted import HOLE, IRON, MIDDLE, STEEL, Pic
from pressure_models import Sheet, lid, trim
from void_data import BLOCK, ID, ROOT, drops, shaped, write

SILVER = [0x233A5C, 0x34557C, 0x4A769B, 0x6796B4, 0x8AB6CA, 0xAFD2DD, 0xD2EAEE, 0xF2FCFC]
GLOW = [0x163464, 0x225B8F, 0x408FBF, 0x63BBE0, 0x8BDCF7, 0xD6F6FF, 0xFFFFFF]
MIDDLE.update({id(SILVER): 4, id(GLOW): 4})
pressure_models.PARTICLE = 'create_elsewhere:block/mooring_iron'
SHADES = {**dict(zip('abcdefghijk', IRON)), **dict(zip('pqrstuvw', STEEL)), **dict(zip('0123456', GLOW)),
          **dict(zip('ABCDEFGH', SILVER)), 'o': HOLE, 'O': 0x08080A}
"""The letters the pictures below are drawn in: a to k iron, p to w steel, 0 to 6 the star's light, A to H the inner ring's
silver, each from dark to light, o and O the dark of an opening, a dot nothing."""
RENDERER = os.path.join(ROOT, '..', '..', 'client', 'java', 'io', 'github', 'soryyyn', 'elsewhere', 'client', 'depths', 'dome', 'VoidDomeRenderer.java')
RISEN = 5
"""How many pixels over the middle of the block the gyroscope turns. Lower, and the inner ring would dip into the socket
that hides the shaft's end."""
LEANS = {'outer': ('x', 24), 'inner': ('z', 58), 'star': ('x', 45)}
RESTS = {'a': {'outer': 1, 'inner': 1.5, 'star': 1.5}, 'b': {'outer': 0, 'inner': 0.5, 'star': 1.5}, 'c': {'outer': 0, 'inner': 0.5, 'star': 1.5}}
"""For each look, how many pixels over the middle of the block each part lies while the dome stands still, as Pose in
VoidDomeRenderer has it."""


def drawn(text):
    rows = text.split()
    out = Pic(len(rows[0]), len(rows))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != '.':
                out.put(x, y, SHADES[letter])
    return out


def plate(text):
    """The top of a casing: a plate as the pressure machines have it, with what is drawn let into it."""
    return lid(16, panel=0).paste(drawn(text), 0, 0)


def lit(model, since=-1):
    for element in model.elements[since:]:
        element.update(shade=False, light_emission=15)


def underside(size=16):
    """The bottom of a casing, with the collar the shaft goes into."""
    out, a = lid(size, IRON, panel=2), size // 2 - 3
    out.rect(a, a, a + 6, a + 6, STEEL[2]).rect(a, a, a + 6, a + 1, STEEL[4]).rect(a, a, a + 1, a + 6, STEEL[4])
    return out.rect(a + 1, a + 1, a + 5, a + 5, HOLE)


SOCKET = '''
uvvvvt
vsOOrs
vOOOOr
vOOOOr
usoooq
trrrqq
'''
"""The seat of the star, seen from above. The shaft ends under it."""


def socket(model, low):
    """The star's seat: it has to reach over the middle of the block, where the shaft ends."""
    model.box((5, low, 5), (11, 8.1, 11), trim(6, max(1, round(8 - low)), STEEL), drawn(SOCKET))


HEAD = '''
................
................
..dccccccccccg..
..c..........g..
..c..........g..
..c..........g..
..c..........g..
..c..........g..
..c..........g..
..c..........g..
..c..........g..
..c..........g..
..c..........g..
..dggggggggggg..
................
................
'''
FLOOR = '''
cccccccccccccc
cccccccccccccc
ccdbOOOOOObdcc
ccbOOOOOOOObcc
ccOOoooooooocc
ccOOoooooooocc
ccOOoooooooocc
ccOOoooooooocc
ccOOoooooooocc
ccOOoooooooocc
ccbOooooooobcc
ccdboooooobdcc
cccccccccccccc
cccccccccccccc
'''


def well(sheet):
    """Look a. A foot and a head of steel, a waist of iron between them, and in the head the well: its floor is the top of the
    waist. The outer ring sleeps on the head, round the well."""
    model = sheet.model('block')
    band = trim(16, 2, STEEL)
    model.box((0, 0.02, 0), (16, 2, 16), band, lid(16, panel=0), underside())
    waist = Pic(14, 4, IRON, 5, round=False, seed=6).ribs(4, start=0)
    for x in range(14):
        waist.tone(x, 0, -3)
    model.square(1, 2, 6, waist, drawn(FLOOR))
    top, under = plate(HEAD), lid(16, panel=0)
    shade, far = drawn('cccccccccccccccc bbbbbbbbbbbbbbbb'), drawn('dddddddddd cccccccccc')
    model.box((0, 6, 0), (16, 8, 3), None, top.copy(0, 0, 16, 3), under.copy(0, 0, 16, 3), north=band, south=shade,
              west=band.copy(0, 0, 3, 2), east=band.copy(13, 0, 3, 2))
    model.box((0, 6, 13), (16, 8, 16), None, top.copy(0, 13, 16, 3), under.copy(0, 13, 16, 3), south=band, north=shade,
              west=band.copy(13, 0, 3, 2), east=band.copy(0, 0, 3, 2))
    model.box((0, 6, 3), (3, 8, 13), None, top.copy(0, 3, 3, 10), under.copy(0, 3, 3, 10), west=band.copy(3, 0, 10, 2), east=far)
    model.box((13, 6, 3), (16, 8, 13), None, top.copy(13, 3, 3, 10), under.copy(13, 3, 3, 10), east=band.copy(3, 0, 10, 2), west=shade.copy(0, 0, 10, 2))
    socket(model, 6)


SLOT = '''
................
....OOOOOOOO....
...Obbbbbbbbb...
..Obbhhhhhhbbb..
.Obbh.......Obb.
.Obh.........Ob.
.Obh.........Ob.
.Obh.........Ob.
.Obh.........Ob.
.Obh.........Ob.
.Obh.........Ob.
.Obb........Obb.
..Obb......Obb..
...ObOOOOOObb...
....bbbbbbbb....
................
'''
PIVOT = '''
vvvut
vtqqs
utqps
tssrq
'''


def yoke(sheet):
    """Look b. A plate on a pot, and out of the slot in it a yoke: two rams that lift the outer ring by its pivots, lean it
    and turn with it. They go into the casing whole, and stay inside the circle the ring turns in. The yoke is drawn about the
    middle of the block, as the rings are."""
    model = sheet.model('block')
    model.square(1, 0.02, 4, Pic(14, 4, IRON, 6).hoop(2, STEEL), None, underside(14))
    model.box((0, 4, 0), (16, 7, 16), trim(16, 3, bolts=8), plate(SLOT), lid(16, panel=0))
    socket(model, 7)
    turning = sheet.model('yoke')
    ram, edge = Pic(4, 6, STEEL, 4).hoop(3, STEEL, 1), Pic(2, 6, STEEL, 2, round=False).hoop(3, STEEL, 1)
    pin, thin = drawn(PIVOT), drawn('ut ts sr rq')
    for x in (1.3, 13):
        turning.box((x, 1.2, 6), (x + 1.7, 6.7, 10), None, None, east=ram, west=ram, north=edge, south=edge)
        low = 0.4 if x < 8 else 13.2
        turning.box((low, 6.5, 5.5), (low + 2.4, 9.6, 10.5), None, drawn('wv vu vu vt us'), drawn('qq qq qq qq qq'),
                    east=pin, west=pin, north=thin, south=thin)


SEAT = '''
................
....dddddddd....
...deeeeeeeee...
..deeggggggeee..
.deeg.......dee.
.deg.........de.
.deg.........de.
.deg.........de.
.deg.........de.
.deg.........de.
.deg.........de.
.dee........dee.
..dee......dee..
...deddddddee...
....eeeeeeee....
................
'''


def glazing(sheet, low):
    """Glass in the block's sides from so high up, in a steel frame, on a sheet of its own as the Crystallization Chamber's is."""
    panes, high = Sheet(sheet.machine + '_glass'), 16 - low
    pane = Pic(16, high).rect(0, 0, 16, high, 0xA9CDD6, 24)
    for x in range(16):
        pane.put(x, 0, STEEL[6 if 0 < x < 15 else 4])
    for y in range(1, high):
        pane.put(0, y, STEEL[5]).put(15, y, STEEL[3])
    for x, y in ((3, 2), (2, 3)):
        pane.put(x, y, 0xE4F6F8, 90)
    panes.model('glass').planes(0.02, low, 16, pane)
    return panes


def lantern(sheet):
    """Look c. A foot, a neck and a sill of steel, and on the sill glass in a steel frame, which stands in the block's sides so
    that the outer ring turns inside it."""
    model = sheet.model('block')
    model.box((0, 0.02, 0), (16, 3, 16), trim(16, 3, bolts=8), lid(16, panel=0), underside())
    neck = Pic(14, 2, IRON, 4, round=False, seed=6)
    for x in range(14):
        neck.tone(x, 0, -2)
    model.square(1, 3, 5, neck)
    model.box((0, 5, 0), (16, 7, 16), trim(16, 2, STEEL), plate(SEAT), lid(16, panel=0))
    socket(model, 7)
    return glazing(sheet, 7)


def ring(model, r, wide, high, top, side, inside=None, glows=False):
    """Eight-sided, flat round the middle of the block."""
    half = r * 0.4142 + 0.04
    for eighth in range(8):
        slip = eighth % 2 * 0.02
        model.box((8 - half, 8 - high / 2 + slip, 8 - r), (8 + half, 8 + high / 2 - slip, 8 - r + wide), None, top, top,
                  turn=eighth * 45, north=side, south=inside or side)
        if glows:
            lit(model)


def gyroscope(sheet):
    ring(sheet.model('outer'), 7.4, 2, 2, drawn('ghgvgf eefqed'), drawn('ggfwgf dddqdc'), drawn('CCCCCB BBBBBA'))
    ring(sheet.model('inner'), 4.9, 1, 1, drawn('5445'), drawn('EDDC'), glows=True)
    light = drawn('5554 5664 5654 4543')
    lit(sheet.model('star').square(6, 6, 10, light, light, light))


LOOKS = {'a': well, 'b': yoke, 'c': lantern}
TEXTS = {
    'block.{}.void_dome': 'Void Dome',
    'block.{}.void_dome.tooltip.summary': 'Keeps the _void_ out of a _bubble_ round it. Nothing in there comes to harm from it, and nothing dropped is lost.',
    'block.{}.void_dome.tooltip.condition1': 'While it turns',
    'block.{}.void_dome.tooltip.behaviour1':
        'Blows up the bubble: _3 blocks_ of radius at _16 RPM_, and _one more_ for every 16. When it stops, the bubble _shrinks slowly_.',
    'block.{}.void_dome.tooltip.condition2': 'On a contraption',
    'block.{}.void_dome.tooltip.behaviour2': 'Keeps the bubble it _left with_.',
    '{}.goggles.void_dome.radius': 'Bubble: %s blocks'}
FACING = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 270}}
GLASS = 'void_dome_glass/glass'


def plain(value):
    value = round(value, 5)
    return int(value) if value == int(value) else value


def posed(axis, angle, lifted):
    """A part of the item as the renderer shows it while the dome runs: leant about its own middle and lifted."""
    half, middle = math.radians(angle) / 2, [0.5, 0.5, 0.5]
    a, b = {'x': (1, 2), 'z': (0, 1)}[axis]
    turned = list(middle)
    turned[a] = 0.5 * math.cos(2 * half) - 0.5 * math.sin(2 * half)
    turned[b] = 0.5 * math.sin(2 * half) + 0.5 * math.cos(2 * half)
    moved = [m - t for m, t in zip(middle, turned)]
    moved[1] += lifted / 16
    return {'transformation': {'translation': [plain(v) for v in moved],
                               'left_rotation': [plain(math.sin(half)) if axis == side else 0 for side in 'xyz'] + [plain(math.cos(half))],
                               'right_rotation': [0, 0, 0, 1], 'scale': [1, 1, 1]}}


def data(look):
    still = ['void_dome/block'] + [GLASS] * (look == 'c')
    if len(still) == 1:
        write(f'assets/{ID}/blockstates/void_dome.json', {'variants': {
            'facing=' + side: {'model': BLOCK + still[0], **turn} for side, turn in FACING.items()}})
    else:
        write(f'assets/{ID}/blockstates/void_dome.json', {'multipart': [
            {'when': {'facing': side}, 'apply': {'model': BLOCK + part, **turn}} for side, turn in FACING.items() for part in still]})
    lifted = {'yoke': ('x', 0)} if look == 'b' else {}
    write(f'assets/{ID}/items/void_dome.json', {'model': {'type': 'minecraft:composite', 'models': [
        *({'type': 'minecraft:model', 'model': BLOCK + part} for part in still),
        *({'type': 'minecraft:model', 'model': BLOCK + 'void_dome/' + part, **posed(*lean, RISEN)} for part, lean in {**lifted, **LEANS}.items())]}})
    shaped('void_dome', ['DPD', 'DGD', 'ISI'], {
        'I': 'mooring_iron', 'S': 'create:shaft', 'D': 'driftsilver_ingot', 'P': 'minecraft:ender_pearl', 'G': 'plumbglobe'})
    drops('void_dome')
    path = os.path.join(ROOT, f'assets/{ID}/lang/en_us.json')
    with open(path) as f:
        words = json.load(f)
    with open(path, 'w') as f:
        json.dump({**words, **{key.format(ID): text for key, text in TEXTS.items()}}, f, indent=2, ensure_ascii=False)
        f.write('\n')
    path = 'data/minecraft/tags/block/mineable/pickaxe.json'
    with open(os.path.join(ROOT, path)) as f:
        mined = json.load(f)['values']
    write(path, {'values': mined + [f'{ID}:void_dome'] * (f'{ID}:void_dome' not in mined)})


def draw(look, machine='void_dome'):
    """The models and the texture sheets of a look, under the name of a machine."""
    sheet = Sheet(machine)
    glazed = LOOKS[look](sheet)
    gyroscope(sheet)
    sheet.write()
    if glazed:
        glazed.write()
    return sheet


def picked():
    """The look the renderer is set to, which is the one drawn last."""
    with open(RENDERER) as f:
        return re.search(r'Pose POSE = Pose\.(\w)', f.read()).group(1).lower()


def pick(look):
    """Tells the renderer which look's poses to take, and removes what only another look has."""
    with open(RENDERER) as f:
        java = f.read()
    with open(RENDERER, 'w') as f:
        f.write(re.sub(r'(Pose POSE = Pose\.)\w', lambda found: found.group(1) + look.upper(), java))
    stale = ['models/block/void_dome/yoke.json'] * (look != 'b') + [f'models/block/{GLASS}.json', 'textures/block/void_dome_glass.png'] * (look != 'c')
    for path in stale:
        path = os.path.join(pressure_models.ASSETS, path)
        if os.path.exists(path):
            os.remove(path)


if __name__ == '__main__':
    look = picked()
    if '--look' in sys.argv:
        look = sys.argv[sys.argv.index('--look') + 1]
        if look not in LOOKS:
            sys.exit('--look a, b or c')
        pressure_models.FORCE = True
        pick(look)
    data(look)
    draw(look)
