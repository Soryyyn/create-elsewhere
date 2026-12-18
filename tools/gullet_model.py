"""Writes the Gloam Gullet's models, blockstates and placeholder textures. Run: python3 -I tools/gullet_model.py [--force]

The Gullet is a square basin over 3x3 blocks, one model a block (nw, n, ne, w, c, e, sw, s, se), each open and closed:
models/block/gloam_gullet/<part>_open.json    the rim and the pool, level, 1 px below it and on the underside, at full brightness
models/block/gloam_gullet/<part>_closed.json  the same with still, dark Gloam
models/block/gloam_gullet/slots.json          the plates of the two items it is linked by, on the north side
models/block/gloam_gullet/ripple.json         the ring that runs over the pool (moved by GloamGulletRenderer), and
                                            ripple_below.json for the underside
models/block/gloam_gullet/item.json           all of it, for the item
The parts are never turned, so the pool runs on from block to block. GloamGulletShapes.java has the same rim.

Textures (kept if they are there, they may have been repainted, unless --force): gloam_gullet.png (vanilla's netherite
block), gloam_gullet_slot.png, gloam_gullet_pool.png (48x48 over the 3x3 blocks, animated: half a turn, then it
repeats), gloam_gullet_pool_closed.png and gloam_gullet_ripple.png (white, coloured by the renderer). Also textures/particle/gloam_pull_<n>.png, the specks.
"""
import json
import math
import os
import random
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import png  # noqa: E402
from png_read import decode  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                      'create_elsewhere')
TEXTURES = os.path.join(ASSETS, 'textures', 'block')
MODELS = os.path.join(ASSETS, 'models', 'block', 'gloam_gullet')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
ID = 'create_elsewhere:block/gloam_gullet'
PARTS = {name: (x, z) for z, row in enumerate((('nw', 'n', 'ne'), ('w', 'c', 'e'), ('sw', 's', 'se')))
         for x, name in enumerate(row)}
NAMES = dict(nw='north_west', n='north', ne='north_east', w='west', c='center', e='east', sw='south_west', s='south',
             se='south_east')
HALF_POOL, CELL_PIXELS = 18, 2
RIM_TOP, POOL_TOP, POOL_BOTTOM = 13, 12, 1
FRAMES, FRAME_TICKS = 32, 10
BLACK, DARK, DEEP, BRIGHT = 0x0F0C18, 0x151026, 0x1B1433, 0x2B195B
STREAKS = [0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B]
LIGHTER_VIOLETS = [0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4]
# several, so the specks and streaks aren't all one shade
SPECK_VIOLETS = [BRIGHT, LIGHTER_VIOLETS[1], LIGHTER_VIOLETS[2], LIGHTER_VIOLETS[0]]


def from_middle(i, k):
    """How far out the square ring through the cell is."""
    return max(abs((i + .5) * CELL_PIXELS - 24), abs((k + .5) * CELL_PIXELS - 24))


def cell(i, k):
    """What stands in the cell: (bottom, top, texture), or None."""
    if not (0 <= i < 24 and 0 <= k < 24):
        return None
    return (0, RIM_TOP, '#rim') if from_middle(i, k) > HALF_POOL else (POOL_BOTTOM, POOL_TOP, '#pool')


def elements(part, open_, shift=(0, 0)):
    """The part's boxes: cells of one height and texture joined into rectangles, sides only where they show."""
    px, pz = PARTS[part]
    cells = {(i, k): cell(i, k) for i in range(px * 8, px * 8 + 8) for k in range(pz * 8, pz * 8 + 8)}
    out, done = [], set()
    for k in range(pz * 8, pz * 8 + 8):
        for i in range(px * 8, px * 8 + 8):
            what = cells[i, k]
            if what is None or (i, k) in done:
                continue
            i1 = i
            while (i1 + 1, k) in cells and cells[i1 + 1, k] == what and (i1 + 1, k) not in done:
                i1 += 1
            k1 = k
            while all((n, k1 + 1) in cells and cells[n, k1 + 1] == what and (n, k1 + 1) not in done
                      for n in range(i, i1 + 1)):
                k1 += 1
            done |= {(n, m) for n in range(i, i1 + 1) for m in range(k, k1 + 1)}
            out.append(element(i, k, i1, k1, what, open_, px, pz, shift))
    return out


def element(i, k, i1, k1, what, open_, px, pz, shift):
    bottom, top, texture = what
    x0, x1, z0, z1 = i * CELL_PIXELS, (i1 + 1) * CELL_PIXELS, k * CELL_PIXELS, (k1 + 1) * CELL_PIXELS
    pool = texture == '#pool'

    def hidden(cells):
        around = [cell(a, b) for a, b in cells]
        return all(c is not None and c[1] >= top for c in around)

    def face(uv, cull=None):
        f = {'texture': texture}
        if pool:
            f['uv'] = [round(v / 3, 3) for v in uv]
        if cull:
            f['cullface'] = cull
        return f

    faces = {'up': face([x0, z0, x1, z1])}
    # from below the same pool, so its v runs the other way round
    faces['down'] = face([x0, z1, x1, z0] if pool else None, 'down')
    sides = {
        'north': ([(a, k - 1) for a in range(i, i1 + 1)], [x0, z0, x1, z0 + 1], z0 == 0),
        'south': ([(a, k1 + 1) for a in range(i, i1 + 1)], [x0, z1 - 1, x1, z1], z1 == 48),
        'west': ([(i - 1, b) for b in range(k, k1 + 1)], [x0, z0, x0 + 1, z1], x0 == 0),
        'east': ([(i1 + 1, b) for b in range(k, k1 + 1)], [x1 - 1, z0, x1, z1], x1 == 48)}
    for side, (around, uv, edge) in sides.items():
        if not hidden(around):
            faces[side] = face(uv, side if edge else None)
    ox, oz = px * 16 - shift[0], pz * 16 - shift[1]
    out = {'from': [x0 - ox, bottom, z0 - oz], 'to': [x1 - ox, top, z1 - oz], 'faces': faces}
    if pool and open_:
        out['light_emission'] = 15
        out['shade'] = False
    return out


def plates():
    """The two items it is linked by, on the north side (GloamGulletSlot.java: 5.5 and 10.5, 6 up)."""
    return [{'from': [x - 2, 4, -.2], 'to': [x + 2, 8, 0],
             'faces': dict({'north': {'texture': '#slot', 'uv': [0, 0, 16, 16]}},
                           **{d: {'texture': '#slot', 'uv': [0, 0, 16, 1]} for d in ('up', 'down', 'east', 'west')})}
            for x in (5.5, 10.5)]


def ripple(y, face):
    """A flat square ring as wide as the pool, round the middle of a block."""
    low, high, width = 8 - HALF_POOL + 1, 8 + HALF_POOL - 1, 1
    strips = [(low, low, high, low + width), (low, high - width, high, high),
              (low, low + width, low + width, high - width), (high - width, low + width, high, high - width)]
    return [{'from': [x0, y, z0], 'to': [x1, y, z1], 'faces': {face: {'texture': '#ripple', 'uv': [0, 0, 16, 16]}}}
            for x0, z0, x1, z1 in strips]


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')
    print('wrote', os.path.relpath(path, ASSETS))


def textures(open_):
    return {'particle': ID, 'rim': ID, 'pool': ID + ('_pool' if open_ else '_pool_closed')}


def models():
    for part in PARTS:
        for open_ in (True, False):
            write(f'models/block/gloam_gullet/{part}_{"open" if open_ else "closed"}.json',
                  {'parent': 'minecraft:block/block', 'textures': textures(open_), 'elements': elements(part, open_)})
    write('models/block/gloam_gullet/slots.json',
          {'textures': {'particle': ID, 'slot': ID + '_slot'}, 'elements': plates()})
    for name, y, face in ('ripple', POOL_TOP + .1, 'up'), ('ripple_below', POOL_BOTTOM - .1, 'down'):
        write(f'models/block/gloam_gullet/{name}.json',
              {'textures': {'particle': ID, 'ripple': ID + '_ripple'}, 'elements': ripple(y, face)})

    whole = []
    for part, (x, z) in PARTS.items():
        for e in elements(part, True):
            for at in ('from', 'to'):
                e[at] = [e[at][0] + (x - 1) * 16, e[at][1], e[at][2] + (z - 1) * 16]
            for f in e['faces'].values():
                f.pop('cullface', None)
                # the game's own uvs follow the coordinates, which lie outside 0 to 16 here
                f.setdefault('uv', [0, 0, 16, 16])
            whole.append(e)
    for e in plates():
        whole.append(dict(e, **{'from': [e['from'][0], 4, -16.2 + .2], 'to': [e['to'][0], 8, -15.9]}))

    def at(scale, rotation, up=0):
        return {'rotation': rotation, 'translation': [0, up, 0], 'scale': [scale] * 3}

    write('models/block/gloam_gullet/item.json', {
        'parent': 'minecraft:block/block', 'textures': dict(textures(True), slot=ID + '_slot'),
        'display': {'gui': at(.3, [30, 225, 0], 1.5), 'ground': at(.15, [0, 0, 0], 3), 'fixed': at(.3, [0, 0, 0]),
                    'thirdperson_righthand': at(.18, [75, 45, 0], 2.5),
                    'firstperson_righthand': at(.2, [0, 45, 0], 2), 'firstperson_lefthand': at(.2, [0, 225, 0], 2)},
        'elements': whole})
    write('items/gloam_gullet.json', {'model': {'type': 'minecraft:model', 'model': ID + '/item'}})

    def model(part, open_):
        return f'{ID}/{part}_{"open" if open_ else "closed"}'

    write('blockstates/gloam_gullet_edge.json', {'variants': {
        f'open={str(open_).lower()},part={NAMES[part]}': {'model': model(part, open_)}
        for part in PARTS for open_ in (True, False)}})
    front = []
    for part, y in (('n', 0), ('e', 90), ('s', 180), ('w', 270)):
        for open_ in (True, False):
            front.append({'when': {'facing': NAMES[part], 'open': str(open_).lower()},
                          'apply': {'model': model(part, open_)}})
        front.append({'when': {'facing': NAMES[part]}, 'apply': dict({'model': ID + '/slots'}, **({'y': y} if y else {}))})
    write('blockstates/gloam_gullet.json', {'multipart': front})


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255, 255


def pool(phase):
    """The pool seen from above: one faint, slow swirl in near-black shades, a few specks coming and going."""
    rnd = random.Random(4)
    specks = {(rnd.randrange(7, 41), rnd.randrange(7, 41)): (rnd.random(), rnd.choice(STREAKS)) for _ in range(12)}
    rows = []
    for z in range(48):
        row = []
        for x in range(48):
            r, angle = math.hypot(x - 23.5, z - 23.5), math.atan2(z - 23.5, x - 23.5) / (2 * math.pi)
            arm = (angle * 2 - r / 30 - phase) % 1
            colour = DEEP if arm < .18 else DARK if arm < .42 or arm > .94 else BLACK
            if (x, z) in specks:
                age = (specks[x, z][0] + phase) % 1
                colour = specks[x, z][1] if .1 < age < .3 else LIGHTER_VIOLETS[1] if age < .4 else colour
            row.append(rgb(colour))
        rows.append(row)
    return rows


def closed():
    rnd = random.Random(9)
    return [[rgb(rnd.choice([BLACK, BLACK, BLACK, DARK, DARK, DEEP])) for _ in range(48)] for _ in range(48)]


def slot():
    return [[rgb(LIGHTER_VIOLETS[2] if min(x, y, 15 - x, 15 - y) < 2 else BLACK) for x in range(16)] for y in range(16)]


def main():
    models()
    made = {
        'gloam_gullet': lambda: decode(zipfile.ZipFile(JAR).read('assets/minecraft/textures/block/netherite_block.png'))[2],
        'gloam_gullet_slot': slot,
        'gloam_gullet_pool_closed': closed,
        'gloam_gullet_ripple': lambda: [[rgb(0xFFFFFF)] * 16] * 16,
        **{f'../particle/gloam_pull_{n}': lambda c=c: [[rgb(c)] * 4] * 4
           for n, c in enumerate([LIGHTER_VIOLETS[3]] + STREAKS + SPECK_VIOLETS)},
        'gloam_gullet_pool': lambda: [row for n in range(FRAMES) for row in pool(n / FRAMES)]}
    for name, make in made.items():
        out = os.path.join(TEXTURES, name + '.png')
        if os.path.exists(out) and '--force' not in sys.argv:
            print('kept', name)
            continue
        png(out, make())
        print('wrote', name)
    write('textures/block/gloam_gullet_pool.png.mcmeta', {'animation': {'frametime': FRAME_TICKS, 'interpolate': True}})


if __name__ == '__main__':
    main()
