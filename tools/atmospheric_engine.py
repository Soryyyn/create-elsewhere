"""Writes the Atmospheric Engine's models, blockstate, item model and placeholder textures.
Run: python3 -I tools/atmospheric_engine.py [--force]

Three looks of the engine to compare in the game; a click with an empty hand switches them. Each is one big shape round
the shaft, which leaves the north side, on a plate at the south that is bolted to the holder it runs on:
piston   a fat cylinder whose steel piston head the air pushes in, frost streaks running along it to the holder
bellows  leather pleats between two iron plates on four rods, drawn together towards the holder
turbine  a finned steel wheel on the shaft, in front of an iron box with slots for the air
models/block/atmospheric_engine/<look>/body.json stands still, the parts beside it and shaft.json move: PARTS has the
pixels each slides towards the holder and back in a turn of the shaft, and AtmosphericEngineRig must have the same.
Everything is modelled at the front end of its stroke.

Textures (textures/block/atmospheric_engine/), kept if they are there, unless --force: barrel, head (steel, also the rods
of the bellows and the end of the rotor), streaks (animated), hide, fin, grille. The plates are Create's industrial iron itself.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import png, hexc  # noqa: E402
from pressure_look import FROST, noise  # noqa: E402

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets', 'create_elsewhere')
ID = 'create_elsewhere:block/atmospheric_engine'
IRON_BLOCK = 'create:block/industrial_iron_block'
TEXTURES = {'iron': IRON_BLOCK, 'top': IRON_BLOCK + '_top', 'axis': 'create:block/axis', 'axis_top': 'create:block/axis_top',
            **{name: f'{ID}/{name}' for name in ('barrel', 'head', 'streaks', 'hide', 'fin', 'grille')}}
FACINGS = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}

IRON = [0x2B2B2E, 0x353438, 0x3F3E42, 0x444444, 0x494848, 0x4F4F4F, 0x595858, 0x676161, 0x757171, 0x8D8B8B, 0x989797]
STEEL = [0x3B3A3F, 0x4E4E54, 0x66676D, 0x81858B, 0x9FA5AB, 0xBEC5CB, 0xDCE2E6]
DARK = [0x121214, 0x161618, 0x1C1C1F, 0x232326, 0x2B2B2F]
LEATHER = [0x2A1B22, 0x412A2B, 0x5E3D34, 0x7C5540, 0x9A7150, 0xB48D66]
CLEAR = (0, 0, 0, 0)

EIGHTH = math.tan(math.radians(22.5))
SIDES = ('up', 'down', 'east', 'west')


def turned(element, angle):
    """An element turned about the shaft."""
    angle = angle if angle <= 180 else angle - 360
    return dict(element, rotation={'axis': 'z', 'angle': angle, 'origin': [8, 8, 8]}) if angle else element


def tube(a, z0, z1, uv, texture, inward=False):
    """The eight sides of a tube round the shaft, a from it; uv's v runs along the shaft."""
    h, (u0, v0, u1, v1) = a * EIGHTH, uv
    down, up = {'uv': [u0, v1, u1, v0], 'texture': texture}, {'uv': [u0, v0, u1, v1], 'texture': texture}
    out = []
    for i in range(4):
        if inward:
            out.append(turned({'from': [8 - h, 8 + a, z0], 'to': [8 + h, 8 + a, z1], 'faces': {'down': down}}, 45 * i))
            out.append(turned({'from': [8 - h, 8 - a, z0], 'to': [8 + h, 8 - a, z1], 'faces': {'up': up}}, 45 * i))
        else:
            out.append(turned({'from': [8 - h, 8 - a, z0], 'to': [8 + h, 8 + a, z1], 'faces': {'up': up, 'down': down}}, 45 * i))
    return out


def ring(inner, outer, z, uv, texture, side='north'):
    """A flat ring round the shaft; every other piece a hair behind, so that their overlaps do not flicker."""
    h, back = outer * EIGHTH, 0.01 if side == 'north' else -0.01
    return [turned({'from': [8 - h, 8 + inner, z + back * (i % 2)], 'to': [8 + h, 8 + outer, z + back * (i % 2)],
                    'faces': {side: {'uv': uv, 'texture': texture}}}, 45 * i) for i in range(8)]


def disc(a, z, uv, texture):
    h = a * EIGHTH
    return [turned({'from': [8 - h, 8 - a, z + 0.01 * i], 'to': [8 + h, 8 + a, z + 0.01 * i],
                    'faces': {'north': {'uv': uv, 'texture': texture}}}, 45 * i) for i in range(4)]


def head_face(a, z):
    """The end of the piston or rotor: a bright rim, a dark groove, a plate."""
    return disc(a, z, [14, 0, 15, 5], '#head') + ring(a - 1, a, z - 0.05, [12, 0, 14, 0.5], '#head') \
        + ring(a - 1.7, a - 1, z - 0.04, [12, 1, 14, 1.5], '#head')


def box(start, end, texture, uvs, along=False):
    """A box with the faces uvs names; along lays the texture's v along the shaft on all four sides."""
    faces = {side: {'uv': uv, 'texture': texture} for side, uv in uvs.items()}
    if along:
        for side in ('east', 'west'):
            faces[side]['rotation'] = 90
    return {'from': list(start), 'to': list(end), 'faces': faces}


def plate(z0, z1):
    """Industrial iron over the whole block, its texture running on over it so that its rim lies on the block's edges."""
    ends, u = {'uv': [0, 0, 16, 16], 'texture': '#iron'}, (z0, z1)
    faces = {'north': dict(ends), 'south': dict(ends), 'west': {'uv': [u[0], 0, u[1], 16], 'texture': '#iron'},
             'east': {'uv': [16 - u[1], 0, 16 - u[0], 16], 'texture': '#iron'},
             'up': {'uv': [0, u[0], 16, u[1]], 'texture': '#top'}, 'down': {'uv': [0, 16 - u[1], 16, 16 - u[0]], 'texture': '#top'}}
    for side in faces:
        if side in SIDES or side == 'south' and z1 == 16 or side == 'north' and z0 == 0:
            faces[side]['cullface'] = side
    return {'from': [0, 0, z0], 'to': [16, 16, z1], 'faces': faces}


def shaft():
    side = {'uv': [6, 0, 10, 3], 'texture': '#axis'}
    return [box((6, 6, 0), (10, 10, 3), '#axis', {s: side['uv'] for s in SIDES}, along=True),
            box((6, 6, 0), (10, 10, 0), '#axis_top', {'north': [6, 6, 10, 10]})]


def piston_body():
    return [plate(14, 16)] + tube(7.6, 12, 14, (6, 2, 12, 4), '#barrel') + ring(6.7, 7.6, 12, [6, 0, 12, 1], '#barrel') \
        + tube(6.7, 5, 12, (0, 0, 6, 7), '#barrel') + tube(7.6, 3, 5, (6, 2, 12, 4), '#barrel') \
        + ring(5.7, 7.6, 3, [6, 0, 12, 2], '#barrel') + ring(6.7, 7.6, 5, [6, 0, 12, 1], '#barrel', 'south') \
        + tube(5.7, 3, 9, (12, 0, 16, 6), '#barrel', inward=True) + disc(5.7, 9, [12, 8, 16, 14], '#barrel')


def piston_streaks():
    return tube(6.74, 5, 12, (0, 0, 6, 7), '#streaks')


def piston_head():
    return tube(5.6, 1, 8, (0, 8, 3, 11.5), '#head') + head_face(5.6, 1)


def bellows_body():
    rods = [box((x, y, 0.5), (x + 2, y + 2, 13), '#head', {'north': [8, 0, 10, 1], **{s: [8, 1, 10, 13] for s in SIDES}}, along=True)
            for x in (0.5, 13.5) for y in (0.5, 13.5)]
    core = box((3.5, 3.5, 6), (12.5, 12.5, 13), '#hide', {s: [4, 4, 10, 10] for s in SIDES})
    return [plate(13, 16), core] + rods


def bellows_front():
    front = plate(2, 4)
    for face in front['faces'].values():
        face.pop('cullface', None)
    return [front]


def pleat(i):
    z = 4.4 + 2.2 * i
    edge = [0, 14, 13, 16]
    return [box((1.5, 1.5, z), (14.5, 14.5, z + 1.5), '#hide',
                {'north': [0, 0, 14, 14], 'south': [0, 0, 14, 14], **{s: edge for s in SIDES}}, along=True)]


def turbine_body():
    front = box((0, 0, 9.98), (16, 16, 9.98), '#grille', {'north': [0, 0, 16, 16]})
    return [plate(10, 16), front]


def turbine_rotor():
    lean = 28
    x, y = 4.6 * math.sin(math.radians(lean)), 4.6 * math.cos(math.radians(lean))
    fins = []
    for i in range(8):
        blade = box((8 + x - 0.6, 8 + y, 2), (8 + x + 0.6, 8 + y + 3.4, 9.5), '#fin',
                    {'east': [0, 0, 4, 8], 'west': [0, 0, 4, 8], 'up': [0, 0, 1, 8], 'north': [1, 1, 2, 5], 'south': [1, 1, 2, 5]})
        blade['faces']['east']['rotation'], blade['faces']['west']['rotation'] = 90, 270
        fins.append(turned(blade, 45 * i + lean))
    return tube(5, 1.5, 10, (9, 0, 13, 8), '#fin') + head_face(5, 1.5) + fins


BODIES = {'piston': piston_body, 'bellows': bellows_body, 'turbine': turbine_body}
TURNS_WITH_THE_SHAFT = None
PARTS = {'piston': {'streaks': (piston_streaks, 0), 'head': (piston_head, 2)},
         'bellows': {'front': (bellows_front, 3), **{f'pleat_{i}': (lambda i=i: pleat(i), 2.4 - 0.6 * i) for i in range(4)}},
         'turbine': {'rotor': (turbine_rotor, TURNS_WITH_THE_SHAFT)}}


COLUMNS = [-2, 1, 1, 0, 0, -2]


def at(ramp, i):
    return hexc(ramp[max(0, min(len(ramp) - 1, int(i)))])


def painted(w, h, pixel):
    return [[pixel(x, y) for x in range(w)] for y in range(h)]


def barrel(x, y):
    """0-5: the cylinder's side, its front at the top. 6-11: a collar with bolts. 12-15: the dark of the bore."""
    if x < 6:
        i = 4 + COLUMNS[x] + (noise(x, y, 5) > 0.7)
        if y in (3, 7):
            i = 2 + (COLUMNS[x] > 0)
        return at(IRON, i + 2 if y in (4, 8) else i)
    if x < 12:
        c = x - 6
        if y < 2:
            return at(IRON, [6, 8, 9, 8, 7, 5][c] - (3 if y else 0))
        if y < 4:
            return at(IRON, 9 if c in (2, 3) and y == 2 else 5 + (c in (1, 2)) - (y == 3))
        return at(IRON, 5 if c in (0, 5) else 7)
    return at(DARK, 3 - y // 2)


def head(x, y):
    """32x32. 0-11 from row 16: the piston's side, steel with two leather rings. 16-19: a rod. 24-27: the rim and groove of
    head_face(). 28-29: its plate."""
    if x < 12 and y >= 16:
        light = (COLUMNS[x % 6] > 0) - (COLUMNS[x % 6] < 0)
        return at(LEATHER, 3 + light) if y in (18, 20) else at(STEEL, 3 + light + (y == 16))
    if 16 <= x < 20:
        return at(STEEL, [3, 5, 4, 2][x - 16] if y else 4)
    if 24 <= x < 28:
        return at(STEEL, 5 - (x in (24, 27)) if y < 2 else 1)
    if 28 <= x < 30:
        return at(STEEL, 3 + (noise(x, y, 3) > 0.55))
    return at(STEEL, 3)


def hide(x, y):
    """0-13: a pleat seen from the front; rows 14 and 15: its edge."""
    if y >= 14:
        return at(LEATHER, 4 - (y == 15) - (noise(x, y, 9) > 0.7))
    r = max(abs(x - 6.5), abs(y - 6.5))
    return at(LEATHER, 3 - (r < 6) - (noise(x, y, 4) > 0.75) if r > 4 else 0)


def fin(x, y):
    """0-7: a blade, bright at its rim. From 8: the rotor's drum."""
    if x < 8:
        return at(STEEL, 5 - (x > 0) - (x > 1) + (noise(x, y, 2) > 0.7) - (y in (0, 7)))
    return at(IRON, 4 + (x in (10, 11)) * 2 - (y in (0, 7)) * 2)


def grille(x, y):
    """The turbine's box from the front: slots all round that the air goes into."""
    dx, dy = abs(x - 7.5), abs(y - 7.5)
    r = max(dx, dy)
    if r > 6.6:
        return at(IRON, 10 if dx == dy else 6 if x + y < 15 else 4)
    if r > 5 and min(dx, dy) < 5 and int(min(dx, dy)) % 2 == 0:
        return at(DARK, 1)
    return at(IRON, 4 if r > 5 else 2)


def streaks():
    """8 frames of 16x16: frost streaks running from the top, the cylinder's front, to the holder."""
    rows = []
    for f in range(8):
        frame = [[CLEAR] * 16 for _ in range(16)]
        for i in range(12):
            x, start = int(noise(i, 1, 11) * 16), noise(i, 2, 11) * 16
            for k in range(3):
                frame[int(start + f * 2 - k) % 16][x] = hexc(FROST[3 - k])
        rows += frame
    return rows


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def rounded(value):
    if isinstance(value, dict):
        return {k: rounded(v) for k, v in value.items()}
    if isinstance(value, (list, tuple)):
        return [rounded(v) for v in value]
    return round(value, 4) if isinstance(value, float) else value


def model(name, elements, parent=None):
    used = {face['texture'][1:] for element in elements for face in element['faces'].values()}
    write(f'models/block/atmospheric_engine/{name}.json', {
        **({'parent': parent} if parent else {}),
        'textures': {'particle': IRON_BLOCK, **{key: TEXTURES[key] for key in sorted(used)}}, 'elements': rounded(elements)})


def texture(name, make, animation=None):
    out = os.path.join(ASSETS, 'textures', 'block', 'atmospheric_engine', name + '.png')
    if os.path.exists(out) and '--force' not in sys.argv:
        print('kept', name)
        return
    png(out, make())
    if animation:
        with open(out + '.mcmeta', 'w') as f:
            json.dump({'animation': animation}, f, indent=2)
            f.write('\n')
    print('wrote', name)


def main():
    model('shaft', shaft())
    for look, parts in PARTS.items():
        model(look + '/body', BODIES[look](), 'minecraft:block/block')
        for name, (make, _) in parts.items():
            model(f'{look}/{name}', make())
    model('item', piston_body() + piston_head() + shaft(), 'minecraft:block/block')
    write('items/atmospheric_engine.json', {'model': {'type': 'minecraft:model', 'model': ID + '/item'}})
    write('blockstates/atmospheric_engine.json', {'variants': {
        f'facing={facing},look={look}': {'model': f'{ID}/{look}/body', **turn} for look in PARTS for facing, turn in FACINGS.items()}})
    texture('barrel', lambda: painted(16, 16, barrel))
    texture('head', lambda: painted(32, 32, head))
    texture('streaks', streaks, {'frametime': 2})
    texture('hide', lambda: painted(16, 16, hide))
    texture('fin', lambda: painted(16, 16, fin))
    texture('grille', lambda: painted(16, 16, grille))


if __name__ == '__main__':
    main()
