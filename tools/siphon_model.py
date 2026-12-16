"""Writes the Gloam Siphon's models, blockstates and placeholder texture. Run: python3 -I tools/siphon_model.py [--force]

The Siphon is two blocks long. Its whole model sits on the exit's block and reaches into the entry's, from y 0 (exit) to
32 (entry), standing with the exit down; the blockstate turns it. The entry's block draws nothing.
models/block/gloam_siphon/open.json    funnel, ribs, spout and the bare block of Gloam in the middle, at full brightness
models/block/gloam_siphon/closed.json  the same with still, dark Gloam
models/block/gloam_siphon/entry.json   nothing, only the specks when it breaks
models/block/gloam_siphon/item.json    all of it, for the item
GloamSiphonShapes.java has the same boxes, GloamSiphonRenderer draws the liquid between them.

The texture gloam_siphon.png is vanilla's netherite block; it is kept if it is there, unless --force.
"""
import json
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from drone_textures import png  # noqa: E402
from png_read import decode  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                      'create_elsewhere')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
ID = 'create_elsewhere:block/gloam_siphon'
GLOAM_LOW, GLOAM_HIGH = 12, 20
TURNS = {'down': {}, 'up': {'x': 180}, 'north': {'x': 270}, 'east': {'x': 270, 'y': 90},
         'south': {'x': 270, 'y': 180}, 'west': {'x': 270, 'y': 270}}


def box(name, x0, y0, z0, x1, y1, z1, texture='#frame'):
    """A box whose texture runs on over the frame, a pixel a pixel."""
    def span(a, b):
        start = a % 16
        return (start, start + b - a) if start + b - a <= 16 else (0, min(16, b - a))

    def uv(a, b, c, d):
        (u0, u1), (v0, v1) = span(a, b), span(c, d)
        return [u0, v0, u1, v1]

    sides = {'north': uv(x0, x1, 32 - y1, 32 - y0), 'south': uv(x0, x1, 32 - y1, 32 - y0),
             'west': uv(z0, z1, 32 - y1, 32 - y0), 'east': uv(z0, z1, 32 - y1, 32 - y0),
             'up': uv(x0, x1, z0, z1), 'down': uv(x0, x1, z0, z1)}
    return {'name': name, 'from': [x0, y0, z0], 'to': [x1, y1, z1],
            'faces': {side: {'texture': texture, 'uv': at} for side, at in sides.items()}}


def ring(name, half, wall, y0, y1):
    a, b = 8 - half, 8 + half
    return [box(name, a, y0, a, b, y1, a + wall), box(name, a, y0, b - wall, b, y1, b),
            box(name, a, y0, a + wall, a + wall, y1, b - wall), box(name, b - wall, y0, a + wall, b, y1, b - wall)]


def frame():
    out = ring('funnel', 8, 2, 26, 32) + ring('funnel', 7, 2, 24, 26) + ring('spout', 5, 1.5, 0, 6)
    for at, y0, y1 in ((1, 11, 24), (2, 8, 11), (3, 6, 8)):
        out += [box('ribs', x, y0, z, x + 2, y1, z + 2) for x in (at, 14 - at) for z in (at, 14 - at)]
    return out


def gloam(open_):
    """Its sides show Gloam as a liquid, its two faces the Gullet's pool."""
    block = box('gloam', 2, GLOAM_LOW, 2, 14, GLOAM_HIGH, 14, '#gloam')
    for side in ('up', 'down'):
        block['faces'][side] = {'texture': '#pool', 'uv': [6, 6, 10, 10]}
    if open_:
        block.update(light_emission=15, shade=False)
    return [block]


def model(open_):
    pool = 'create_elsewhere:block/gloam_gullet_pool'
    return {'parent': 'minecraft:block/block',
            'textures': {'particle': ID, 'frame': ID, 'pool': pool if open_ else pool + '_closed',
                         'gloam': 'create_elsewhere:block/gloam_still' if open_ else pool + '_closed'},
            'elements': frame() + gloam(open_)}


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')
    print('wrote', os.path.relpath(path, ASSETS))


def main():
    for open_ in (True, False):
        write(f'models/block/gloam_siphon/{"open" if open_ else "closed"}.json', model(open_))
    write('models/block/gloam_siphon/entry.json', {'textures': {'particle': ID}})

    def at(scale, rotation, up=0):
        return {'rotation': rotation, 'translation': [0, up, 0], 'scale': [scale] * 3}

    item = model(True)
    for element in item['elements']:
        for end in ('from', 'to'):
            element[end] = [element[end][0], element[end][1] - 8, element[end][2]]
    item['display'] = {'gui': at(.45, [30, 225, 0]), 'ground': at(.22, [0, 0, 0], 3), 'fixed': at(.4, [0, 0, 0]),
                       'thirdperson_righthand': at(.28, [75, 45, 0], 2.5),
                       'firstperson_righthand': at(.3, [0, 45, 0], 2), 'firstperson_lefthand': at(.3, [0, 225, 0], 2)}
    write('models/block/gloam_siphon/item.json', item)
    write('items/gloam_siphon.json', {'model': {'type': 'minecraft:model', 'model': ID + '/item'}})
    write('blockstates/gloam_siphon.json', {'variants': {
        f'facing={exit_},open={str(open_).lower()}': {'model': f'{ID}/{"open" if open_ else "closed"}', **turn}
        for exit_, turn in TURNS.items() for open_ in (True, False)}})
    write('blockstates/gloam_siphon_entry.json', {'variants': {'': {'model': ID + '/entry'}}})
    out = os.path.join(ASSETS, 'textures', 'block', 'gloam_siphon.png')
    if os.path.exists(out) and '--force' not in sys.argv:
        print('kept gloam_siphon')
        return
    png(out, decode(zipfile.ZipFile(JAR).read('assets/minecraft/textures/block/netherite_block.png'))[2])
    print('wrote gloam_siphon')


if __name__ == '__main__':
    main()
