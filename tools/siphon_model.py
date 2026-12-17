"""Writes the Gloam Siphon's models, blockstate and placeholder textures. Run: python3 -I tools/siphon_model.py [--force]

Two forms, each with Gloam that glows (open) and dark Gloam (closed), standing with the mouth up; the blockstate turns
them:
models/block/gloam_siphon/sender_open.json, sender_closed.json      an opening as wide as a pipe's end, flush with the frame
models/block/gloam_siphon/receiver_open.json, receiver_closed.json  a spout that sticks out of it
models/block/gloam_siphon/item.json                                 the open sender
GloamSiphonShapes.java has their outlines, GloamSiphonRenderer draws the liquid behind the glass and the filter's item.

Textures, kept if they are there, unless --force:
gloam_siphon.png        the frame: vanilla's netherite block
gloam_siphon_glass.png  a pane
gloam_siphon_gloam.png  the Gloam behind it, seen from the side: its face is up
gloam_siphon_spout.png  the end of the spout, the top left 8x8: the opening of Create's pipe, smaller
The sender's opening is Create's pipe texture itself, the rest of the copper vanilla's block.
"""
import json
import os
import random
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import block_preview as bp  # noqa: E402
from drone_textures import png  # noqa: E402
from png_read import decode  # noqa: E402

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets', 'create_elsewhere')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
ID = 'create_elsewhere:block/gloam_siphon'
TURNS = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'east': {'x': 90, 'y': 90}, 'south': {'x': 90, 'y': 180},
         'west': {'x': 90, 'y': 270}}
# must match GloamSiphonRenderer, which draws the liquid there
GLOAM_FACE, INSIDE = 7, 5.7


def box(name, x0, y0, z0, x1, y1, z1, texture='#frame'):
    """A box whose texture runs on over the model, a pixel a pixel."""
    def span(a, b):
        start = a % 16
        return (start, start + b - a) if start + b - a <= 16 else (0, min(16, b - a))

    def uv(a, b, c, d):
        (u0, u1), (v0, v1) = span(a, b), span(c, d)
        return [round(v, 3) for v in (u0, v0, u1, v1)]

    sides = {'north': uv(x0, x1, 16 - y1, 16 - y0), 'south': uv(x0, x1, 16 - y1, 16 - y0),
             'west': uv(z0, z1, 16 - y1, 16 - y0), 'east': uv(z0, z1, 16 - y1, 16 - y0),
             'up': uv(x0, x1, z0, z1), 'down': uv(x0, x1, z0, z1)}
    return {'name': name, 'from': [x0, y0, z0], 'to': [x1, y1, z1],
            'faces': {side: {'texture': texture, 'uv': at} for side, at in sides.items()}}


def solid(name, half, y0, y1, texture='#frame'):
    return box(name, 8 - half, y0, 8 - half, 8 + half, y1, 8 + half, texture)


def ring(name, half, wall, y0, y1):
    a, b = 8 - half, 8 + half
    return [box(name, a, y0, a, b, y1, a + wall), box(name, a, y0, b - wall, b, y1, b),
            box(name, a, y0, a + wall, a + wall, y1, b - wall), box(name, b - wall, y0, a + wall, b, y1, b - wall)]


def posts(name, at, y0, y1, wide):
    far = 16 - wide - at
    return [box(name, x, y0, z, x + wide, y1, z + wide) for x in (at, far) for z in (at, far)]


def glass(top):
    """Seen from both sides, so that the far panes show through the near ones."""
    out = []
    for side, frm, to in (('north', [2, 3, 2], [14, top, 2]), ('south', [2, 3, 14], [14, top, 14]),
                          ('west', [2, 3, 2], [2, top, 14]), ('east', [14, 3, 2], [14, top, 14])):
        back = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}[side]
        out.append({'name': 'glass', 'from': frm, 'to': to,
                    'faces': {face: {'texture': '#glass', 'uv': [0, 0, 16, 16]} for face in (side, back)}})
    return out


def plates():
    """What the filter's item is drawn on (SiphonFilterSlot)."""
    out = [box('plates', 5.25, .25, .1, 10.75, 5.75, .6), box('plates', 5.25, .25, 15.4, 10.75, 5.75, 15.9),
           box('plates', .1, .25, 5.25, .6, 5.75, 10.75), box('plates', 15.4, .25, 5.25, 15.9, 5.75, 10.75)]
    for plate, side in zip(out, ('north', 'south', 'west', 'east')):
        plate['faces'][side] = {'texture': '#slot', 'uv': [0, 0, 16, 16]}
    return out


def mouth(receiver):
    if receiver:
        end = solid('spout', 4, 14.5, 16, '#copper')
        end['faces']['up'] = {'texture': '#spout', 'uv': [0, 0, 8, 8], 'cullface': 'up'}
        return ring('frame', 7.5, 3.5, 11, 12) + [solid('spout', 4.5, 11.5, 12.8, '#copper'),
                                                   solid('spout', 3, 12.8, 14.5, '#copper'), end]
    end = solid('opening', 5, 13.5, 16, '#copper')
    end['faces']['up'] = {'texture': '#opening', 'uv': [11, 11, 16, 16], 'cullface': 'up'}
    return ring('frame', 7.5, 3.5, 13, 14) + ring('frame', 7.5, 2.5, 14, 16) + [end]


def gloam(open_):
    block = solid('gloam', INSIDE, 3, GLOAM_FACE, '#gloam')
    for side in ('north', 'south', 'west', 'east'):
        block['faces'][side]['uv'] = [2, 0, 14, 8]
    block['faces']['up'] = {'texture': '#pool', 'uv': [6, 6, 10, 10]}
    del block['faces']['down']
    if open_:
        block.update(light_emission=15, shade=False)
    return [block]


def model(receiver, open_):
    top = 11 if receiver else 13
    pool = 'create_elsewhere:block/gloam_gullet_pool'
    return {'parent': 'minecraft:block/block',
            'textures': {'particle': ID, 'frame': ID, 'copper': 'minecraft:block/copper_block',
                         'glass': ID + '_glass', 'slot': 'create_elsewhere:block/gloam_gullet_slot',
                         **({'spout': ID + '_spout'} if receiver else {'opening': 'create:block/pipes'}),
                         'gloam': ID + '_gloam' if open_ else pool + '_closed', 'pool': pool if open_ else pool + '_closed'},
            'elements': [solid('frame', 7.5, 0, 2), solid('frame', 7, 2, 3)] + posts('frame', 1, 3, top, 1.5)
            + posts('frame', .5, 2, 4.5, 2.5) + posts('frame', .5, top - 1.5, top, 2.5) + plates() + mouth(receiver)
            + gloam(open_) + glass(top)}


def pane():
    img = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    for i in range(16):
        for x, y in ((i, 0), (0, i), (i, 15), (15, i)):
            img[y][x] = (112, 138, 150, 255)
    for x, y in ((2, 4), (3, 3), (4, 2), (3, 5), (12, 12)):
        img[y][x] = (206, 226, 230, 255)
    return img


def deep():
    """From the Gloam's face down, dithered between the shades of palettes/gloam.gpl."""
    ramp = [(0x2B, 0x19, 0x5B), (0x23, 0x17, 0x47), (0x1B, 0x14, 0x33), (0x15, 0x10, 0x26), (0x0E, 0x0B, 0x18)]
    rnd = random.Random(3)
    return [[ramp[max(0, min(4, int(y / 2.4 + rnd.uniform(-.45, .55))))] + (255,) for _ in range(16)] for y in range(16)]


def spout():
    """The opening of Create's pipe, 10 pixels wide, without the middle of its sides."""
    for jar in bp.gradle_jars(PROJECT):
        with zipfile.ZipFile(jar) as z:
            if 'assets/create/textures/block/pipes.png' in z.namelist():
                pipe = [row[22:32] for row in decode(z.read('assets/create/textures/block/pipes.png'))[2][22:32]]
    at = [0, 1, 2, 3, 6, 7, 8, 9]
    end = [[tuple(pipe[y][x])[:3] + (255,) for x in at] for y in at]
    return [[end[y][x] if x < 8 and y < 8 else (0, 0, 0, 0) for x in range(16)] for y in range(16)]


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')
    print('wrote', os.path.relpath(path, ASSETS))


def texture(name, make):
    out = os.path.join(ASSETS, 'textures', 'block', name + '.png')
    if os.path.exists(out) and '--force' not in sys.argv:
        print('kept', name)
        return
    png(out, make())
    print('wrote', name)


def main():
    def name(receiver, open_):
        return f'{"receiver" if receiver else "sender"}_{"open" if open_ else "closed"}'

    forms = [(receiver, open_) for receiver in (False, True) for open_ in (True, False)]
    for form in forms:
        write(f'models/block/gloam_siphon/{name(*form)}.json', model(*form))
    write('models/block/gloam_siphon/item.json', model(False, True))
    write('items/gloam_siphon.json', {'model': {'type': 'minecraft:model', 'model': ID + '/item'}})
    write('blockstates/gloam_siphon.json', {'variants': {
        f'facing={mouth_},open={str(open_).lower()},receives={str(receiver).lower()}':
            {'model': f'{ID}/{name(receiver, open_)}', **turn}
        for mouth_, turn in TURNS.items() for receiver, open_ in forms}})
    texture('gloam_siphon',
            lambda: decode(zipfile.ZipFile(JAR).read('assets/minecraft/textures/block/netherite_block.png'))[2])
    texture('gloam_siphon_glass', pane)
    texture('gloam_siphon_gloam', deep)
    texture('gloam_siphon_spout', spout)


if __name__ == '__main__':
    main()
