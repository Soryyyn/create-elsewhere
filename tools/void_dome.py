"""Draws the Void Dome: a casing of the pressure machines' iron and steel, and the gyroscope the shaft at its back drives, two
rings round a star, which VoidDomeRenderer lifts and leans. Writes its blockstate, item, recipe, loot table, texts and tag too.

Run: python3 -I tools/void_dome.py (keeps a texture that is there; --force draws it anew)"""
import json
import math
import os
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
RISEN = 5
"""How many pixels over the middle of the block the gyroscope turns. Lower, and the inner ring would dip into the socket
that hides the shaft's end."""
LEANS = {'outer': ('x', 24), 'inner': ('z', 58), 'star': ('x', 45)}


def drawn(text):
    rows = text.split()
    out = Pic(len(rows[0]), len(rows))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != '.':
                out.put(x, y, SHADES[letter])
    return out


def lit(model, since=-1):
    for element in model.elements[since:]:
        element.update(shade=False, light_emission=15)


def underside():
    """The bottom of the casing, with the collar the shaft goes into."""
    out = lid(16, panel=2).rect(5, 5, 11, 11, STEEL[2]).rect(5, 5, 11, 6, STEEL[4]).rect(5, 5, 6, 11, STEEL[4])
    return out.rect(6, 6, 10, 10, HOLE)


SOCKET = '''
uvvvvt
vsOOrs
vOOOOr
vOOOOr
usoooq
trrrqq
'''
"""The seat of the star, seen from above."""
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


def casing(sheet):
    """A foot and a head of steel, a waist of iron between them, and in the head the well: its floor is the top of the
    waist. The outer ring sleeps on the head, round the well."""
    model = sheet.model('block')
    band = trim(16, 2, STEEL)
    model.box((0, 0.02, 0), (16, 2, 16), band, lid(16, panel=0), underside())
    waist = Pic(14, 4, IRON, 5, round=False, seed=6).ribs(4, start=0)
    for x in range(14):
        waist.tone(x, 0, -3)
    model.square(1, 2, 6, waist, drawn(FLOOR))
    top, under = lid(16, panel=0).paste(drawn(HEAD), 0, 0), lid(16, panel=0)
    shade, far = drawn('cccccccccccccccc bbbbbbbbbbbbbbbb'), drawn('dddddddddd cccccccccc')
    model.box((0, 6, 0), (16, 8, 3), None, top.copy(0, 0, 16, 3), under.copy(0, 0, 16, 3), north=band, south=shade,
              west=band.copy(0, 0, 3, 2), east=band.copy(13, 0, 3, 2))
    model.box((0, 6, 13), (16, 8, 16), None, top.copy(0, 13, 16, 3), under.copy(0, 13, 16, 3), south=band, north=shade,
              west=band.copy(13, 0, 3, 2), east=band.copy(0, 0, 3, 2))
    model.box((0, 6, 3), (3, 8, 13), None, top.copy(0, 3, 3, 10), under.copy(0, 3, 3, 10), west=band.copy(3, 0, 10, 2), east=far)
    model.box((13, 6, 3), (16, 8, 13), None, top.copy(13, 3, 3, 10), under.copy(13, 3, 3, 10), east=band.copy(3, 0, 10, 2), west=shade.copy(0, 0, 10, 2))
    model.box((5, 6, 5), (11, 8.1, 11), trim(6, 2, STEEL), drawn(SOCKET))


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


def data():
    write(f'assets/{ID}/blockstates/void_dome.json', {'variants': {
        'facing=' + side: {'model': BLOCK + 'void_dome/block', **turn} for side, turn in FACING.items()}})
    write(f'assets/{ID}/items/void_dome.json', {'model': {'type': 'minecraft:composite', 'models': [
        {'type': 'minecraft:model', 'model': BLOCK + 'void_dome/block'},
        *({'type': 'minecraft:model', 'model': BLOCK + 'void_dome/' + part, **posed(*lean, RISEN)} for part, lean in LEANS.items())]}})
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


if __name__ == '__main__':
    data()
    sheet = Sheet('void_dome')
    casing(sheet)
    gyroscope(sheet)
    sheet.write()
