"""Draws the Void Dome's block: a plate of the pressure machines' iron with a post at each corner and a gyroscope between them,
two rings round a star. The rings lie flat over the plate until it turns (VoidDomeRenderer). Writes its blockstate, item, recipe, loot table, texts and tag too.

Run: python3 -I tools/void_dome.py (keeps a texture that is there; --force draws it anew)"""
import json
import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pressure_models
from painted import HOLE, IRON, MIDDLE, STEEL, Pic, noise
from pressure_models import Sheet, lid, trim
from void_data import BLOCK, ID, ROOT, drops, shaped, write

SILVER = [0x233A5C, 0x34557C, 0x4A769B, 0x6796B4, 0x8AB6CA, 0xAFD2DD, 0xD2EAEE, 0xF2FCFC]
GLOW = [0x163464, 0x225B8F, 0x408FBF, 0x63BBE0, 0x8BDCF7, 0xD6F6FF, 0xFFFFFF]
MIDDLE.update({id(SILVER): 4, id(GLOW): 4})
pressure_models.PARTICLE = 'create_elsewhere:block/mooring_iron'


def lit(model):
    model.elements[-1].update(shade=False, light_emission=15)


PLATE = '''
iiiiiiiiiiiiiiie
iffffffffffffffd
iffffccwxccffffd
ifffcccwxcccfffd
iffccffffffeeffd
ifccftttttsfeefd
ifccftoooorfeefd
ifwwftoooorfwwfd
ifxxftoooorfxxfd
ifccftoooorfeefd
ifccfsrrrrrfeefd
iffceffffffeeffd
ifffeeewxeeefffd
iffffeewxeeffffd
iffffffffffffffd
eddddddddddddddd
'''


def plate():
    """The top of the base: an eight-sided track under the outer ring with four lights in it, and the collar the shaft comes through."""
    shades = {**dict(zip('abcdefghijk', IRON)), **dict(zip('pqrstu', STEEL)), 'o': HOLE, 'w': GLOW[4], 'x': GLOW[3]}
    out = Pic(16, 16)
    for y, row in enumerate(PLATE.split()):
        for x, letter in enumerate(row):
            out.put(x, y, shades[letter])
    return out


def strut(height, light, body):
    """A side of a corner's upright, two pixels wide, with a steel band at its head and its foot."""
    out = Pic(2, height)
    out.rect(0, 0, 1, height, IRON[light]).rect(1, 0, 2, height, IRON[body])
    for y in (0, height - 2):
        out.put(0, y, STEEL[6]).put(1, y, STEEL[4]).put(0, y + 1, STEEL[2]).put(1, y + 1, STEEL[1])
    return out


def underside():
    """The bottom of the base, with the collar the shaft goes into."""
    out = lid(16, IRON, panel=2)
    out.rect(5, 5, 11, 11, STEEL[2]).rect(5, 5, 11, 6, STEEL[4]).rect(5, 5, 6, 11, STEEL[4])
    return out.rect(6, 6, 10, 10, HOLE)


def cradle(model):
    """Each corner is an L of uprights with a lamp on it. All of it stays further from the middle than the outer ring's eight
    pixels, so the ring turns past it."""
    model.square(0, 0, 3, trim(16, 3, IRON, bolts=5), plate(), underside())
    post, wing, end = strut(10, 8, 5), strut(13, 5, 4), strut(13, 4, 3)
    cap = Pic(2, 2).rect(0, 0, 2, 2, STEEL[3]).put(0, 0, STEEL[6]).put(1, 1, STEEL[1])
    top = Pic(2, 1).put(0, 0, STEEL[5]).put(1, 0, STEEL[3])
    lamp = Pic(2, 3).rect(0, 0, 2, 3, GLOW[3]).put(0, 0, GLOW[5]).put(0, 1, GLOW[4]).put(1, 0, GLOW[4]).put(1, 2, GLOW[2])
    head = Pic(2, 2).rect(0, 0, 2, 2, GLOW[4]).put(0, 0, GLOW[5]).put(1, 1, GLOW[3])
    for x in (0, 14):
        for z in (0, 14):
            model.box((x, 3, z), (x + 2, 13, z + 2), post)
            model.box((x, 13, z), (x + 2, 16, z + 2), lamp, head)
            lit(model)
            inward_x, inward_z = 2 if x == 0 else 12, 2 if z == 0 else 12
            edge_x, edge_z = 0 if x == 0 else 15, 0 if z == 0 else 15
            model.box((inward_x, 3, edge_z), (inward_x + 2, 16, edge_z + 1), None, cap,
                      north=wing, south=wing, east=end, west=end)
            model.box((edge_x, 3, inward_z), (edge_x + 1, 16, inward_z + 2), None, top,
                      north=end, south=end, east=wing, west=wing)


def ring(model, r, wide, high, ramp, base, glows):
    """Eight-sided, flat round the middle of the block."""
    long = round(r * 0.83)
    top = Pic(long, wide, ramp, base, round=False, seed=int(r)).edge(ramp, 1, -2)
    side = Pic(long, high, ramp, base, round=False, seed=int(r) + 1)
    for x in range(long):
        side.tone(x, 0, 1).tone(x, high - 1, -2)
        if glows:
            top.put(x, wide // 2, GLOW[4 if x % 3 else 3])
    if not glows:
        top.bolt(long // 2, wide // 2, STEEL)
    half = r * 0.4142 + 0.04
    for eighth in range(8):
        slip = eighth % 2 * 0.02
        model.box((8 - half, 8 - high / 2 + slip, 8 - r), (8 + half, 8 + high / 2 - slip, 8 - r + wide), None, top, top,
                  turn=eighth * 45, north=side, south=side)
        if glows:
            lit(model)


def star(model):
    light = Pic(4, 4)
    for y in range(4):
        for x in range(4):
            far = max(abs(x - 1.5), abs(y - 1.5)) / 2
            light.put(x, y, GLOW[max(2, min(6, round(5.5 - far * 3.4 + noise(x, y, 5))))])
    model.square(6, 6, 10, light, light, light)
    lit(model)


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
LIFTED = 3.5
LEANING = {'outer': ('x', 24), 'inner': ('z', 58), 'star': ('x', 45)}
"""How many pixels the parts float over the plate in the item, where it runs, and how many degrees each leans about its own middle."""


def plain(value):
    value = round(value, 5)
    return int(value) if value == int(value) else value


def posed(axis, angle):
    half, middle = math.radians(angle) / 2, [0.5, 0.5, 0.5]
    a, b = {'x': (1, 2), 'z': (0, 1)}[axis]
    turned = list(middle)
    turned[a] = 0.5 * math.cos(2 * half) - 0.5 * math.sin(2 * half)
    turned[b] = 0.5 * math.sin(2 * half) + 0.5 * math.cos(2 * half)
    moved = [m - t for m, t in zip(middle, turned)]
    moved[1] += LIFTED / 16
    return {'transformation': {'translation': [plain(v) for v in moved],
                               'left_rotation': [plain(math.sin(half)) if axis == side else 0 for side in 'xyz'] + [plain(math.cos(half))],
                               'right_rotation': [0, 0, 0, 1], 'scale': [1, 1, 1]}}


def data():
    here = BLOCK + 'void_dome/'
    write(f'assets/{ID}/blockstates/void_dome.json', {'variants': {
        'facing=' + side: {'model': here + 'block', **turn} for side, turn in FACING.items()}})
    write(f'assets/{ID}/items/void_dome.json', {'model': {'type': 'minecraft:composite', 'models': [
        {'type': 'minecraft:model', 'model': here + 'block'},
        *({'type': 'minecraft:model', 'model': here + part, **posed(*lean)} for part, lean in LEANING.items())]}})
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
    cradle(sheet.model('block'))
    ring(sheet.model('outer'), 7.4, 2, 2, IRON, 5, False)
    ring(sheet.model('inner'), 4.9, 1, 1, SILVER, 4, True)
    star(sheet.model('star'))
    sheet.write()
