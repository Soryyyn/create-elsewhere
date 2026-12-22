"""Draws the Void Dome's block: a dish of Mooring Iron with a gyroscope in it, two rings round a star. The rings lie flat in the dish
until it turns (LostMachineParts). Blockstate, item and recipe come from lost_machines.py.

Run: python3 -I tools/void_dome.py (keeps a texture that is there; --force draws it anew)"""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pressure_models
from painted import MIDDLE, Pic, noise
from pressure_models import Sheet, lid, trim

MOORING = [0x10121C, 0x171A27, 0x1E2231, 0x272C3E, 0x2F364A, 0x3A4358, 0x465066, 0x556277, 0x657288, 0x7B899D, 0x92A0B2]
SILVER = [0x233A5C, 0x34557C, 0x4A769B, 0x6796B4, 0x8AB6CA, 0xAFD2DD, 0xD2EAEE, 0xF2FCFC]
GLOW = [0x163464, 0x225B8F, 0x408FBF, 0x63BBE0, 0x8BDCF7, 0xD6F6FF, 0xFFFFFF]
MIDDLE.update({id(MOORING): 4, id(SILVER): 4, id(GLOW): 4})
SHAFT = 0x0A0B12
pressure_models.PARTICLE = 'create_elsewhere:block/mooring_iron'


def lit(model):
    model.elements[-1].update(shade=False, light_emission=15)


def dish(model):
    top = lid(14, MOORING, panel=0)
    for i in range(5, 9):
        for x, y in ((i, 5), (i, 8), (5, i), (8, i)):
            top.put(x, y, GLOW[3 if (x + y) % 3 else 5])
    top.rect(6, 6, 8, 8, SHAFT)
    model.square(1, 0, 3, trim(14, 3, MOORING, bolts=4), top, lid(14, MOORING, panel=0).rect(4, 4, 10, 10, SHAFT))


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
        top.bolt(long // 2, wide // 2, SILVER)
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


if __name__ == '__main__':
    sheet = Sheet('void_dome')
    dish(sheet.model('block'))
    ring(sheet.model('outer'), 7.4, 2, 2, MOORING, 5, False)
    ring(sheet.model('inner'), 4.9, 1, 1, SILVER, 4, True)
    star(sheet.model('star'))
    sheet.write()
