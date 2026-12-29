"""Paints the Unstable Station: Create's Train Station in the Voidport's dark iron under a steel lid, with a window onto its Stabilized
Matter in each side and a small one in the lid. It keeps the plain shape of Create's, so the flag and a schedule lying on top fit.
Run: python3 -B -I tools/unstable_station.py [--force]

All pictures are on one sheet (unstable_station.png). A sheet that is there is kept (it may have been repainted) unless --force."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pressure_models as pm  # noqa: E402
from painted import IRON, STEEL  # noqa: E402
from png_write import hexc  # noqa: E402

NAME = 'unstable_station'
SIZE = 32
INKS = {**dict(zip('abcdefghijk', IRON)), **dict(zip('01234567', STEEL)), **dict(zip('ABCDEFGHI', pm.VOID)),
        **dict(zip('p+sw', pm.STREAK)), '#': 0x121214}
"""What each letter below is: small ones iron, numbers steel, capitals Unstable Matter with its four streaks."""

SIDE = ['56665555556665',
        '34432222223443',
        'aaa65555554aaa',
        'd7a5HHHGGG3a7d',
        'cba5IDppFE3abc',
        'gba5HppEDC3abg',
        'gba5GDEDDC3abg',
        'gba5EDDC+B3abg',
        'd7a4DCCBBB2a7d',
        'dba43333332abd',
        'baaaaaaaaaaaab']
LID = ['56666665556665',
       '65743333334754',
       '64421111112444',
       '63aaaaaaaaaa34',
       '53ad######da34',
       '53ad#HHGGada34',
       '53ad#IpFEada34',
       '53ad#HEDDada34',
       '63ad#EDC+ada34',
       '63ada1111ada34',
       '53aeeeeeeeea34',
       '54421111112443',
       '54743333334743',
       '43333333333332']
EDGE = ['4555666555556554',
        '1222333222223221']
RING = ['45555553',
        '5######2',
        '5#ababa2',
        '5#b##ab2',
        '4#a##ba2',
        '4#babab2',
        '3aaaaaa2',
        '32222221']


def plate():
    """A steel plate, light at its rim."""
    return [''.join('bacd'[min(x, y, 15 - x, 15 - y, 3)] for x in range(16)) for y in range(16)]


def under():
    """The same from below, with the ring the Vacuum Line goes into."""
    rows = plate()
    return rows[:4] + [row[:4] + ring + row[12:] for row, ring in zip(rows[4:12], RING)] + rows[12:]


PICTURES = {'floor': (0, 0, plate()), 'under': (0, 16, under()), 'lid': (16, 0, LID), 'side': (16, 16, SIDE), 'edge': (16, 28, EDGE)}


def face(name):
    x, y, rows = PICTURES[name]
    return {'uv': [v * 16 / SIZE for v in (x, y, x + len(rows[0]), y + len(rows))], 'texture': '#all'}


def box(low, high, around, **ends):
    return {'from': low, 'to': high, 'faces': {**{side: face(around) for side in pm.SIDES}, **{end: face(name) for end, name in ends.items()}}}


if __name__ == '__main__':
    sheet = [[(0, 0, 0, 0)] * SIZE for _ in range(SIZE)]
    for x, y, rows in PICTURES.values():
        for down, row in enumerate(rows):
            sheet[y + down][x:x + len(row)] = [hexc(INKS[ink]) for ink in row]
    pm.save(NAME, sheet)
    pm.source(NAME, [(name, x, y, len(rows[0]), len(rows)) for name, (x, y, rows) in PICTURES.items()])
    pm.write(f'models/block/{NAME}/block.json', {
        'parent': 'minecraft:block/block', 'textures': {'particle': pm.PARTICLE, 'all': f'{pm.ID}:block/{NAME}'},
        'elements': [box([0, 0, 0], [16, 2, 16], 'edge', up='floor', down='under'), box([1, 2, 1], [15, 13, 15], 'side', up='lid')]})
    pm.write(f'blockstates/{NAME}.json', {'variants': {'': {'model': f'{pm.ID}:block/{NAME}/block'}}})
    pm.item(NAME, f'{NAME}/block')
