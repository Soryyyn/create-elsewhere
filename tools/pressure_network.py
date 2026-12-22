"""Placeholder art and data of the vacuum line, pump and receiver.

They are made of Create's industrial iron as it is, and show pressure as pressure_look draws it: frost and gauges.
- The pipe is 6 pixels across, a pixel thinner all round than Create's, so the two are told apart. Its multipart is a
  core face on each closed side and an arm on each open one, open at both ends. Where it meets a holder it wears the
  pump's flange (rim_<side>, which VacuumLineModel adds, looking at the neighbour). vacuum_line.png is Create's straight copper pipe, onto a grey ramp taken from Create's industrial iron by
  brightness rank, two rows narrower, laid across the middle both ways, so the parts read it where they are
  (narrow()). A straight pipe wears a dark iron collar in its middle (vacuum_line_band.png). Every part has a frosted
  twin (_frosted), shown while a pump moves pressure through the pipe.
- vacuum_pump.png: Create's pump texture, its copper onto the same grey ramp, its opening dark. The models are
  Create's pump models (the cog too), slimmed to the thinner pipe (slim()): flanges 10 across with an opening as wide as
  the pipe, the drum 11, the teeth thinner but still reaching the block's edge to mesh with cogwheels. The arrows on
  its cog show which way it pumps. While it pumps its flanges are frosted (vacuum_pump_frosted.png), their openings
  still dark, not its cog.
- The receiver is a rounded tank of Create's industrial iron between two square flanges, a post at each corner, and
  the gauge pressure_look draws on each side (ATM 0 to 10). Receivers side by side make one tank: each block of it
  shows the part of that look it is in (tank_model(), by SHAPE, TOP and BOTTOM): the flanges only on the tank's top
  and bottom, the rounded iron and the posts only on its outer sides. Its controller draws one gauge on each side of
  it, in the middle at the bottom, from the dial and needle models (dial_models()).

Reads Create Fly and Minecraft from the Gradle cache (or --create, --minecraft). It skips a texture that is already there
(it may have been repainted) unless --force. Also writes the blockstates, models, items, loot tables, recipes, the
pickaxe tag and the lang.
Run: python3 -I tools/pressure_network.py [--force]"""
import argparse
import glob
import json
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import png  # noqa: E402
from png_read import decode  # noqa: E402
import pressure_look as look  # noqa: E402

ID = 'create_elsewhere'
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
CREATE = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/26.3-6.0.9-2/*/create-fly-*.jar')
MINECRAFT = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
STEPS = 10
TEXTURES = os.path.join(ROOT, 'assets', ID, 'textures', 'block')
NAMES = {'vacuum_line': 'Vacuum Line', 'vacuum_pump': 'Vacuum Pump', 'vacuum_receiver': 'Vacuum Receiver'}
TEXTS = {
    'vacuum_line': ('Carries _negative pressure_ between lungs, receivers, condensers, pumps and Crystallization Chambers. Nothing else: no fluid, no items.', [
        ('While a pump pumps through it', 'Frosts over.'),
        ('Next to a Create pipe', 'Does not join it.')]),
    'vacuum_pump': ('Moves _negative pressure_ through vacuum lines, from its back to its front.', [
        ('When turned', 'Empties _a lung at -10 atm_ in a minute at 64 RPM, faster the faster it turns. Turned the other way, it moves it back.'),
        ('Squeezing', 'It pushes on until its front pulls _-10 atm_, so many weak lungs make one strong holder.')]),
    'vacuum_receiver': ('Holds _negative pressure_ that pumps bring it, like a tank.', [
        ('Holds', 'As much as _8 lungs_: full of 8 lungs from the bottom of the void, it pulls _-10 atm_. It never fills by itself.'),
        ('Side by side', 'Receivers join into one tank, up to _3x3_ wide and as tall as a Fluid Tank. Each block adds room for _8 lungs_.'),
        ('Mined', 'Keeps its share of what the tank holds.')]),
}
LANG = {'create_elsewhere.goggles.vacuum_receiver.size': 'Tank: %sx%sx%s'}
args = None


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def by_rank(rows, ramp, pick=lambda px: px[3] > 0):
    """Pixels where pick() holds go onto ramp by brightness rank; the rest stay."""
    shades = sorted(set(luma(px) for row in rows for px in row if pick(px)))
    out = []
    for row in rows:
        line = []
        for px in row:
            if pick(px):
                rank = shades.index(luma(px)) / max(1, len(shades) - 1)
                line.append(rgb(ramp[min(len(ramp) - 1, int(rank * len(ramp)))]) + (255,))
            else:
                line.append(tuple(px))
        out.append(line)
    return out


def warm(px):
    return px[3] and px[0] > px[2] + 20


def darkest_to(rows, colour, pick=lambda px: px[3] > 0):
    lowest = min(luma(px) for row in rows for px in row if pick(px))
    return [[rgb(colour) + (255,) if pick(px) and luma(px) == lowest else tuple(px) for px in row] for row in rows]


def save(name, rows):
    path = os.path.join(TEXTURES, name + '.png')
    if os.path.exists(path) and not args.force:
        print('kept', name)
        return
    png(path, rows)
    print('wrote', name)


def textures(create, minecraft):
    def read(jar, path):
        return [list(row) for row in decode(jar.read(path))[2]]
    iron = read(create, 'assets/create/textures/block/industrial_iron_block.png')
    ramp = sorted({(px[0] << 16) | (px[1] << 8) | px[2] for row in iron for px in row if px[3]}, key=lambda c: luma(rgb(c)))
    dark = ramp[0]
    pipe = narrow(by_rank(read(create, 'assets/create/textures/block/pipes_connected.png'), ramp))
    save('vacuum_line', pipe)
    save('vacuum_line_frosted', look.frosted(pipe, 1, seed=5))
    band = by_rank(iron, ramp[:4])
    save('vacuum_line_band', band)
    save('vacuum_line_band_frosted', look.frosted(band, 1, seed=6))
    pump = slimmed_texture(by_rank(darkest_to(read(create, 'assets/create/textures/block/pump.png'), dark, warm), ramp,
                           lambda px: warm(px) and px[:3] != rgb(dark)))
    save('vacuum_pump', pump)
    frosted = look.frosted(pump, 1, seed=7)
    hole = rgb(dark)
    save('vacuum_pump_frosted', [[px if tuple(px[:3]) == hole else frost for px, frost in zip(row, frosted_row)]
                                   for row, frosted_row in zip(pump, frosted)])


def slimmed_texture(pump):
    """The pump's texture for slim()'s models. The flange is 10 pixels across: its face (Create's, the 12x12 at 0,0) in
    the middle of that square, its opening as wide as a vacuum line, and its edge (the 3x12 at 13,0) in the middle of
    that strip. The slimmer drum shows the sides of the teeth (the 18x10 at 0,18) a pixel further in, where Create's
    are dark."""
    face = [0, 1, 2, 4, 5, 6, 7, 9, 10, 11]
    edge = [0, 2, 3, 4, 5, 6, 7, 8, 9, 11]
    out = [list(row) for row in pump]
    for y in range(10):
        for x in range(10):
            out[1 + y][1 + x] = pump[face[y]][face[x]]
        for x in range(13, 16):
            out[1 + y][x] = pump[edge[y]][x]
    for y in range(19, 27):
        out[y][3], out[y][14] = pump[y][2], pump[y][15]
    return out


SLIM = {'flange': {2: 3, 14: 13}, 'tooth': {3: 5, 13: 11}, 'drum': {0.9: 2.5, 15.1: 13.5, 5.5: 5.75, 10.5: 10.25}}
FACE_AXES = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}


def slim(element):
    """One of Create's pump elements, slimmed to the vacuum line: flanges 10 across, the drum 11, the teeth 6 thick
    and still reaching the block's edge to mesh with cogwheels. Each face shows the middle of what it showed."""
    size = sorted(b - a for a, b in zip(element['from'], element['to']))
    kind = 'flange' if size == [3, 12, 12] else 'tooth' if 18 in size else 'drum'
    old = element['from'], element['to']
    new = [[SLIM[kind].get(v, v) for v in corner] for corner in old]
    faces = {}
    for side, face in element['faces'].items():
        axes = FACE_AXES[side]
        if face.get('rotation', 0) % 180:
            axes = axes[::-1]
        uv = list(face['uv'])
        for i, axis in enumerate(axes):
            k = (new[1][axis] - new[0][axis]) / (old[1][axis] - old[0][axis])
            middle, half = (uv[i] + uv[i + 2]) / 2, (uv[i + 2] - uv[i]) / 2 * k
            uv[i], uv[i + 2] = middle - half, middle + half
        faces[side] = dict(face, uv=uv)
    return dict(element, **{'from': new[0], 'to': new[1], 'faces': faces})


def narrow(connected):
    """16x16: a pipe 6 pixels wide across the middle both ways, from Create's seamless straight pipe (the strip at 0,8 of
    pipes_connected, 8 across) without the two rows beside its shine; the middle square framed all round."""
    strip = [row[0:8] for row in connected[8:16]]
    keep = [0, 1, 3, 4, 6, 7]
    rows = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    for y, ty in enumerate(keep):
        for x in range(16):
            rows[5 + y][x] = tuple(strip[ty][x % 8])
            rows[x][5 + y] = tuple(strip[ty][x % 8])
    for y, ty in enumerate(keep):
        for x in range(6):
            edge = x in (0, 5) or y in (0, 5)
            rows[5 + y][5 + x] = tuple(strip[0][x] if edge else strip[ty][x + 1])
    return rows


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def cube(start, end, texture, sides=('north', 'south', 'west', 'east', 'up', 'down')):
    """A box whose faces show the part of the texture under them, so boxes side by side read as one surface."""
    x0, y0, z0 = start
    x1, y1, z1 = end
    uv = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
          'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0],
          'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    return {'from': list(start), 'to': list(end), 'faces': {side: {'texture': texture, 'uv': uv[side]} for side in sides}}


def container_model(atm):
    """A tank between two square flanges, held by a post at each corner, a gauge on each side."""
    elements = [cube((0, 0, 0), (16, 2, 16), '#flange'), cube((0, 14, 0), (16, 16, 16), '#flange'),
                cube((1, 2, 3), (15, 14, 13), '#iron'), cube((3, 2, 1), (13, 14, 15), '#iron'),
                cube((2, 2, 2), (14, 14, 14), '#iron')]
    for x in (0, 14):
        for z in (0, 14):
            elements.append(cube((x, 2, z), (x + 2, 14, z + 2), '#post'))
    write('assets/%s/models/block/vacuum_receiver/atm_%d.json' % (ID, atm), {
        'parent': 'minecraft:block/block',
        'textures': {'particle': 'create:block/industrial_iron_block', 'iron': 'create:block/industrial_iron_block',
                     'flange': 'create:block/industrial_iron_block_top', 'post': 'create:block/industrial_iron_block_top',
                     'gauge': '%s:block/%s' % (ID, look.GAUGE)},
        'elements': elements + look.gauges(atm, face=1)})


# the names must match VacuumReceiverBlock.Shape's, the blockstate keys on them
SHAPES = {'single': 'nesw', 'north_west': 'nw', 'north': 'n', 'north_east': 'ne', 'east': 'e', 'south_east': 'se',
          'south': 's', 'south_west': 'sw', 'west': 'w', 'middle': ''}
LAYERS = {'whole': (True, True), 'top': (True, False), 'middle': (False, False), 'bottom': (False, True)}


def tank_model(shape, layer):
    """A block of a receiver tank, without gauges: the flanges if it is the tank's top or bottom, and on the tank's
    outer sides the rounded iron, inset a pixel and rounded where two outer sides meet, and the posts at its corners.
    No face lies where it meets the next block of the tank."""
    sides = SHAPES[shape]
    n, e, s, w = ('n' in sides), ('e' in sides), ('s' in sides), ('w' in sides)
    top, bottom = LAYERS[layer]
    outer = [side for side, on in (('north', n), ('south', s), ('west', w), ('east', e)) if on]
    low, high = (2 if bottom else 0), (14 if top else 16)
    elements = []
    if bottom:
        elements.append(cube((0, 0, 0), (16, 2, 16), '#flange', outer + ['up', 'down']))
    if top:
        elements.append(cube((0, 14, 0), (16, 16, 16), '#flange', outer + ['up', 'down']))
    x0, x1, z0, z1 = (1 if w else 0), (15 if e else 16), (1 if n else 0), (15 if s else 16)
    rn, rs, rw, re = n and (w or e), s and (w or e), w and (n or s), e and (n or s)
    boxes = {(x0, z0 + 2 * rn, x1, z1 - 2 * rs), (x0 + 2 * rw, z0, x1 - 2 * re, z1), (x0 + rw, z0 + rn, x1 - re, z1 - rs)}
    for ax, az, bx, bz in sorted(boxes):
        faces = [side for side, inside in (('west', ax == 0), ('east', bx == 16), ('north', az == 0), ('south', bz == 16)) if not inside]
        if faces:
            elements.append(cube((ax, low, az), (bx, high, bz), '#iron', faces))
    for x, z, on in ((0, 0, n and w), (14, 0, n and e), (0, 14, s and w), (14, 14, s and e)):
        if on:
            elements.append(cube((x, low, z), (x + 2, high, z + 2), '#post', ('north', 'south', 'west', 'east')))
    write('assets/%s/models/block/vacuum_receiver/tank/%s_%s.json' % (ID, shape, layer), {
        'parent': 'minecraft:block/block',
        'textures': {'particle': 'create:block/industrial_iron_block', 'iron': 'create:block/industrial_iron_block',
                     'flange': 'create:block/industrial_iron_block_top', 'post': 'create:block/industrial_iron_block_top'},
        'elements': elements})


def dial_models():
    """A receiver's gauge on its north side and its needle pointing straight up, each alone: the block entity of a
    tank puts them on each side of the tank and turns the needle."""
    dial, needle = look.gauges(0, face=1)[:2]
    needle = {key: value for key, value in needle.items() if key != 'rotation'}
    gauge = '%s:block/%s' % (ID, look.GAUGE)
    for name, element in (('dial', dial), ('needle', needle)):
        write('assets/%s/models/block/vacuum_receiver/%s.json' % (ID, name),
              {'textures': {'particle': gauge, 'gauge': gauge}, 'elements': [element]})


def receiver_blockstate():
    """A receiver on its own shows its gauges by ATM; a block of a bigger tank shows its part of the tank."""
    variants = {'atm=%d,bottom=true,shape=single,top=true' % atm: {'model': '%s:block/vacuum_receiver/atm_%d' % (ID, atm)}
                for atm in range(STEPS + 1)}
    for shape in SHAPES:
        for layer, (top, bottom) in LAYERS.items():
            if shape == 'single' and layer == 'whole':
                continue
            tank_model(shape, layer)
            variants['bottom=%s,shape=%s,top=%s' % (str(bottom).lower(), shape, str(top).lower())] = {
                'model': '%s:block/vacuum_receiver/tank/%s_%s' % (ID, shape, layer)}
    write('assets/%s/blockstates/vacuum_receiver.json' % ID, {'variants': variants})




SIDES = ('north', 'south', 'west', 'east', 'up', 'down')
LOW, HIGH = 5, 11


def arm(side):
    """The part of a pipe from its core out to the side, open at both ends."""
    axis = {'west': 0, 'east': 0, 'down': 1, 'up': 1, 'north': 2, 'south': 2}[side]
    start, end = [LOW] * 3, [HIGH] * 3
    start[axis], end[axis] = (0, LOW) if side in ('west', 'down', 'north') else (HIGH, 16)
    around = [other for other in SIDES if {'west': 0, 'east': 0, 'down': 1, 'up': 1, 'north': 2, 'south': 2}[other] != axis]
    return cube(start, end, '#pipe', around)


def rim(side):
    """The flange where a pipe meets a holder: the pump's flange, 10 across and 2 deep, at that side of the pipe."""
    axis = {'west': 0, 'east': 0, 'down': 1, 'up': 1, 'north': 2, 'south': 2}[side]
    start, end = [3] * 3, [13] * 3
    start[axis], end[axis] = (0, 2) if side in ('west', 'down', 'north') else (14, 16)
    face_axes = {'north': (0, 1), 'south': (0, 1), 'west': (2, 1), 'east': (2, 1), 'up': (0, 2), 'down': (0, 2)}
    faces = {}
    for face in SIDES:
        u, v = face_axes[face]
        if axis not in (u, v):
            faces[face] = {'texture': '#flange', 'uv': [0.5, 0.5, 5.5, 5.5]}
        else:
            faces[face] = {'texture': '#flange', 'uv': [6.5, 0.5, 7.5, 5.5], 'rotation': 0 if axis == u else 90}
    return {'from': start, 'to': end, 'faces': faces}


def pipe(create):
    for frost in ('', '_frosted'):
        texture = '%s:block/vacuum_line%s' % (ID, frost)
        flange = '%s:block/vacuum_pump%s' % (ID, frost)
        for side in SIDES:
            write('assets/%s/models/block/vacuum_line/rim_%s%s.json' % (ID, side, frost),
                  {'textures': {'flange': flange, 'particle': flange}, 'elements': [rim(side)]})
            write('assets/%s/models/block/vacuum_line/arm_%s%s.json' % (ID, side, frost),
                  {'textures': {'pipe': texture, 'particle': texture}, 'elements': [arm(side)]})
            write('assets/%s/models/block/vacuum_line/core_%s%s.json' % (ID, side, frost),
                  {'textures': {'pipe': texture, 'particle': texture}, 'elements': [cube((LOW,) * 3, (HIGH,) * 3, '#pipe', [side])]})
    multipart = []
    for side in SIDES:
        multipart.append({'when': {side: 'true'}, 'apply': {'model': '%s:block/vacuum_line/arm_%s' % (ID, side)}})
        multipart.append({'when': {side: 'false'}, 'apply': {'model': '%s:block/vacuum_line/core_%s' % (ID, side)}})
    for axis, (low, high) in {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}.items():
        along = 'xyz'.index(axis)
        start, end = [LOW - 0.5] * 3, [HIGH + 0.5] * 3
        start[along], end[along] = 6.5, 9.5
        across = HIGH - LOW + 1
        faces = {side: {'texture': '#band', 'uv': [0, 0, across, 3] if side not in (low, high) else [LOW - 0.5, LOW - 0.5, HIGH + 0.5, HIGH + 0.5]}
                 for side in SIDES}
        for frost in ('', '_frosted'):
            band = '%s:block/vacuum_line_band%s' % (ID, frost)
            write('assets/%s/models/block/vacuum_line/band_%s%s.json' % (ID, axis, frost), {
                'textures': {'band': band, 'particle': band}, 'elements': [{'from': start, 'to': end, 'faces': faces}]})
        straight = {side: 'true' if side in (low, high) else 'false' for side in SIDES}
        multipart.append({'when': straight, 'apply': {'model': '%s:block/vacuum_line/band_%s' % (ID, axis)}})
    twins = []
    for part in multipart:
        for frost in (False, True):
            twins.append({'when': {'AND': [part['when'], {'frosted': str(frost).lower()}]},
                          'apply': dict(part['apply'], model=part['apply']['model'] + ('_frosted' if frost else ''))})
    write('assets/%s/blockstates/vacuum_line.json' % ID, {'multipart': twins})
    texture = ID + ':block/vacuum_line'
    write('assets/%s/models/block/vacuum_line/item.json' % ID, {
        'parent': 'minecraft:block/block', 'textures': {'pipe': texture, 'particle': texture},
        'elements': [cube((LOW, LOW, 0), (HIGH, HIGH, 16), '#pipe', ('west', 'east', 'up', 'down'))]})


def pump(create):
    texture = ID + ':block/vacuum_pump'

    def slimmed(name, frost=''):
        model = json.loads(create.read('assets/create/models/block/mechanical_pump/%s.json' % name))
        model.pop('credit', None)
        model['textures'] = {slot: texture + frost for slot in model['textures']}
        model['elements'] = [slim(element) for element in model['elements']]
        return model

    for name in ('item', 'cog'):
        write('assets/%s/models/block/vacuum_pump/%s.json' % (ID, name), slimmed(name))
    for frost in ('', '_frosted'):
        write('assets/%s/models/block/vacuum_pump/block%s.json' % (ID, frost), slimmed('block', frost))
    state = json.loads(create.read('assets/create/blockstates/mechanical_pump.json'))
    variants = {}
    for key, variant in state['variants'].items():
        model = variant['model'].replace('create:block/mechanical_pump/', ID + ':block/vacuum_pump/')
        variants[key + ',frosted=false'] = dict(variant, model=model)
        variants[key + ',frosted=true'] = dict(variant, model=model + '_frosted')
    write('assets/%s/blockstates/vacuum_pump.json' % ID, {'variants': variants})


def recipes():
    write('data/%s/recipe/vacuum_line.json' % ID, {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': ['create:fluid_pipe', 'create:fluid_pipe', 'create:iron_sheet'],
        'result': {'id': ID + ':vacuum_line', 'count': 2}})
    write('data/%s/recipe/vacuum_pump.json' % ID, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['S', 'P', 'S'],
        'key': {'S': 'create:iron_sheet', 'P': 'create:mechanical_pump'},
        'result': {'id': ID + ':vacuum_pump', 'count': 1}})
    write('data/%s/recipe/vacuum_receiver.json' % ID, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' S ', 'STS', ' S '],
        'key': {'S': 'create:iron_sheet', 'T': 'create:fluid_tank'},
        'result': {'id': ID + ':vacuum_receiver', 'count': 1}})


def main():
    global args
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--create', default=None)
    parser.add_argument('--minecraft', default=MINECRAFT)
    args = parser.parse_args()
    create = zipfile.ZipFile(args.create or sorted(j for j in glob.glob(CREATE) if 'sources' not in j)[-1])
    textures(create, zipfile.ZipFile(args.minecraft))

    pipe(create)
    pump(create)
    for atm in range(STEPS + 1):
        container_model(atm)
    receiver_blockstate()
    dial_models()

    for name, model in (('vacuum_line', 'vacuum_line/item'), ('vacuum_pump', 'vacuum_pump/item'),
                        ('vacuum_receiver', 'vacuum_receiver/atm_0')):
        write('assets/%s/items/%s.json' % (ID, name), {'model': {'type': 'minecraft:model', 'model': '%s:block/%s' % (ID, model)}})
    for name in NAMES:
        entry = {'type': 'minecraft:item', 'name': '%s:%s' % (ID, name)}
        if name == 'vacuum_receiver':
            entry['modifier'] = {'type': 'minecraft:copy_components', 'source': 'block_entity', 'include': [ID + ':stored_pressure']}
        write('data/%s/loot_table/blocks/%s.json' % (ID, name), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0, 'condition': {'type': 'minecraft:survives_explosion'},
                       'entries': [entry]}],
            'random_sequence': '%s:blocks/%s' % (ID, name)})
    recipes()

    path = os.path.join(ROOT, 'data/minecraft/tags/block/mineable/pickaxe.json')
    ours = ['%s:%s' % (ID, name) for name in NAMES]
    values = json.load(open(path))['values']
    write(os.path.relpath(path, ROOT), {'values': values + [v for v in ours if v not in values]})

    path = os.path.join(ROOT, 'assets/%s/lang/en_us.json' % ID)
    lang = json.load(open(path))
    for name, text in NAMES.items():
        lang['block.%s.%s' % (ID, name)] = text
    for name, (summary, rest) in TEXTS.items():
        key = 'block.%s.%s.tooltip.' % (ID, name)
        lang[key + 'summary'] = summary
        for i, (condition, behaviour) in enumerate(rest, 1):
            lang['%scondition%d' % (key, i)] = condition
            lang['%sbehaviour%d' % (key, i)] = behaviour
    lang.update(LANG)
    with open(path, 'w') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')


if __name__ == '__main__':
    main()
