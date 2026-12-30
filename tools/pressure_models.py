"""Writes the models, textures, blockstates and item models of the pressure machines and the Cloning Chamber: few boxes,
their detail painted (painted.py). Run: python3 -I tools/pressure_models.py [--force [sheet ...]]

A machine has one texture sheet for all its parts (textures/block/<machine>.png), and twins of that sheet for its other
states: lines and pumps with three levels of frost, a cracked lung, a glowing coil. A sheet that is
there is kept (it may have been repainted) unless --force. Changing a box or a picture moves the sheet's pictures, so that needs --force.
--force void_lung destabilizer draws only those sheets anew.

A sheet that is "whole" has each side of its block as one picture (sides.py), and next to it an .aseprite file with all its looks,
from which export_sheets.py writes the PNGs. The others are still packed picture by picture.

Machines stand upright here: an engine's shaft, a pump's front and a line's open end point up, and the blockstates turn
them. What the block entity renderers move is a model of its own: the engine's shaft, head and streaks, the pump's cog, the
condenser's lid, the Destabilizer's hood, the Canister Pump's hood, the lung's bellows, the regulator's wheel and mark, the Intake's flaps, and every needle (needle_<size>.json, straight up on the north side at z 0,
its pivot in the block's middle)."""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import aseprite  # noqa: E402
import sides  # noqa: E402
import void_drawings  # noqa: E402
from png_write import png  # noqa: E402
from painted import CLEAR, COPPER, CREAM, CREAM_SHADE, HOLE, IRON, NEEDLE, SOOT, STEEL, MIDDLE, Model, Pic, dial, glass, noise, pack, rgb, turned  # noqa: E402
from void_textures import CABLES  # noqa: E402

ID = 'create_elsewhere'
ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources', 'assets', ID)
PARTICLE = 'create:block/industrial_iron_block'
FORCE = '--force' in sys.argv
ONLY = [name for name in sys.argv[1:] if not name.startswith('-')]
VOID = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4]
STREAK = [0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B]
LEATHER = [0x2A1B22, 0x412A2B, 0x5E3D34, 0x7C5540, 0x9A7150, 0xB48D66]
LACQUER = [0x35121F, 0x541A29, 0x752530, 0x953439, 0xB34A45, 0xCB6653, 0xDC8568]
RIME = [0x4F6A96, 0x6F8DB8, 0x8FADD0, 0xAFC8E2, 0xCFE0F0, 0xE8F2FB, 0xFFFFFF]
FROST = {1: (0.57, 0.86, 0.54), 2: (0.45, 0.75, 0.58), 3: (0.31, 0.62, 0.62)}
"""For each level of frost: how far it must have grown to show, the same on a flange, and how thick it lies."""
THIN_FROST = {1: (0.62, 0.92, 0.4), 2: (0.46, 0.78, 0.5), 3: (0.31, 0.62, 0.62)}
"""The same on a Vacuum Line, whose ribs should stay clear under it."""
HOT = {
    'water': [0x7A2A1E, 0xA83A20, 0xD6561F, 0xF07F2A, 0xFBB04A, 0xFFE08A],
    'slow_falling': [0x94341B, 0xC54F18, 0xEC7C1D, 0xF9A52F, 0xFDCF6D, 0xFFEFB2],
    'wind_charging': [0xA94D20, 0xDA7822, 0xEFA73E, 0xF9C66D, 0xFDDEA0, 0xFFF3CC],
}
"""A Condenser's coil over each liquid: the stronger the vacuum, the brighter."""
MIDDLE[id(VOID)], MIDDLE[id(LEATHER)], MIDDLE[id(LACQUER)] = 2, 3, 3
UPRIGHT = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'east': {'x': 90, 'y': 90}, 'south': {'x': 90, 'y': 180}, 'west': {'x': 90, 'y': 270}}
SIDES = ('north', 'east', 'south', 'west')


class Sheet:
    """The texture sheet of a machine, and the models that wear it. Unless show() says otherwise, the first model is the block and the
    others are parts that move. block: whether there is such a first one, or only parts. whole: its sides lie on it whole."""

    def __init__(self, machine, block=True, whole=True):
        self.machine, self.block, self.whole, self.pictures, self.models, self.shown = machine, block, whole, [], {}, []

    def model(self, name):
        out = Model()
        out.pictures = self.pictures
        self.models[name] = out
        return out

    def show(self, label, *models, on=(), only=sides.SIDES, again=False, row=False):
        """What the sheet shows next, under that name: models that belong together, each a name or (name, how much higher it is). on:
        models that these always lie on. only: just these sides, the others follow later. again and row: see sides.Part. What is
        never named comes last, again."""
        self.shown.append((label, [(model, 0) if isinstance(model, str) else model for model in models], on, only, again, row))

    def parts(self):
        shown = self.shown or [(name, [(name, 0)], (), sides.SIDES, False, False) for name in self.models]
        named = {name for _, models, _, only, *_ in shown for name, _ in models if only == sides.SIDES}
        shown = shown + [(name, [(name, 0)], (), sides.SIDES, True, False) for name in self.models if name not in named]

        def lifted(name, by):
            return [{**element, **{end: [element[end][0], element[end][1] + by, element[end][2]] for end in ('from', 'to')}} for element in self.models[name].elements]
        return [sides.Part(label, [(lifted(name, by), [element for other in on for element in self.models[other].elements]) for name, by in models], only, again, row)
                for label, models, on, only, again, row in shown]

    def write(self, **twins):
        """Every model, the sheet, and for each twin a sheet changed by twin(picture, frame) or, given a pair, so many
        frames of it, 3 ticks each or as many as its fourth place says. models/<name>_<twin>.json are the models wearing a
        twin, for the names in its third place."""
        looks = {twin: [[change(as_pic(picture), frame).rows for picture in self.pictures] for frame in range(frames)]
                 for twin, (change, frames, *_) in twins.items()}
        worn = {name: [twin for twin, (_, _, names, *_) in twins.items() if name in names] for name in self.models}
        pages = self.in_sides(looks, worn) if self.whole else self.packed(looks)
        self.size = len(pages[None][0])
        ticks = {twin: (rest or [3])[0] if frames > 1 else 0 for twin, (_, frames, _, *rest) in twins.items()}
        save(self.machine, pages[None][0], of=self.machine)
        for name, model in self.models.items():
            self.put(name, model, f'{ID}:block/{self.machine}')
        for twin, (_, _, names, *_) in twins.items():
            save(f'{self.machine}_{twin}', [row for page in pages[twin] for row in page], ticks[twin], of=self.machine)
            for name in names:
                write(f'models/block/{self.machine}/{name}_{twin}.json', {
                    'parent': f'{ID}:block/{self.machine}/{name}', 'textures': {'all': f'{ID}:block/{self.machine}_{twin}'}})
        if self.whole:
            source(self.machine, self.names, ticks, RIME if any(twin.startswith('frost') for twin in twins) else ())

    def packed(self, looks):
        """The pages of each look, the sheet itself being None: every picture on its own, the tallest first."""
        spots, size, rows = pack(self.pictures)
        for model in self.models.values():
            for element in model.elements:
                for face in element['faces'].values():
                    (x, y), (w, h) = spots[face['pic']], face['size']
                    face['uv'], face['rotation'] = (x, y, x + w, y + h), face.get('turned', 0)
        pages = {None: [rows]}
        for twin, frames in looks.items():
            pages[twin] = []
            for pictures in frames:
                page = [[CLEAR] * size for _ in range(size)]
                for i, (x, y) in spots.items():
                    for dy, row in enumerate(pictures[i]):
                        page[y + dy][x:x + len(row)] = row
                pages[twin].append(page)
        return pages

    def in_sides(self, looks, worn):
        """The same with the sides whole. Only the models that wear a look have it on its pages, the others look as ever there."""
        frames = [(None, self.pictures)] + [(twin, pictures) for twin, pages in looks.items() for pictures in pages]
        for name, model in self.models.items():
            own = set()
            for element in model.elements:
                for side, face in element['faces'].items():
                    if id(face) in own:
                        face = element['faces'][side] = dict(face)
                    own.add(id(face))
                    if 'seen' not in face:
                        face['wears'] = [i for i, (twin, _) in enumerate(frames) if twin is None or twin in worn[name]]
                        layers = [pictures[face['pic']] if i in face['wears'] else self.pictures[face['pic']] for i, (_, pictures) in enumerate(frames)]
                        face['seen'] = [list(zip(*rows)) for rows in zip(*layers)]
        rows, self.names = sides.lay_out(self.parts(), self.block)
        pages = {}
        for i, (twin, _) in enumerate(frames):
            pages.setdefault(twin, []).append([[pixel[i] if pixel else CLEAR for pixel in row] for row in rows])
        return pages

    def put(self, name, model, texture):
        k, elements = 16 / self.size, []
        for element in model.elements:
            faces = {}
            for side, face in element['faces'].items():
                faces[side] = {'uv': [round(v * k, 4) for v in face['uv']], 'texture': '#all'}
                if face['rotation']:
                    faces[side]['rotation'] = face['rotation']
                low, high = element['from'], element['to']
                flush = {'down': low[1] == 0, 'up': high[1] == 16, 'north': low[2] == 0, 'south': high[2] == 16, 'west': low[0] == 0, 'east': high[0] == 16}
                if model.culled and flush[side] and 'rotation' not in element:
                    faces[side]['cullface'] = side
            element = {key: value for key, value in element.items() if key != 'name'}
            elements.append({**element, 'from': [round(v, 3) for v in element['from']], 'to': [round(v, 3) for v in element['to']], 'faces': faces})
        write(f'models/block/{self.machine}/{name}.json', {
            'parent': 'minecraft:block/block', 'textures': {'particle': PARTICLE, 'all': texture},
            **({'display': model.display} if model.display else {}), 'elements': elements})


Model.culled = False
Model.display = None


def in_slot(scale, up):
    """How an inventory slot shows a machine taller than a block: smaller, and moved up so many pixels to its middle. The game cuts
    off what reaches out of the slot. Every part of an item needs the same."""
    return {'gui': {'rotation': [30, 225, 0], 'translation': [0, up, 0], 'scale': [scale] * 3}}


LAID_DOWN = {'gui': {'rotation': [30, 135, 90], 'translation': [0, 0, 0], 'scale': [0.625] * 3}}
"""An upright model lying down in an inventory slot, at the angle of Create's pipe and pump."""


def as_pic(rows):
    out = Pic(len(rows[0]), len(rows))
    out.rows = [list(row) for row in rows]
    return out


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def forced(sheet):
    return FORCE and (not ONLY or sheet in ONLY)


def save(name, rows, ticks=0, of=None):
    """of: the sheet it is a look of."""
    path = os.path.join(ASSETS, 'textures', 'block', name + '.png')
    if os.path.exists(path) and not forced(of or name):
        print('kept', name)
        return
    png(path, rows)
    if ticks:
        write(f'textures/block/{name}.png.mcmeta', {'animation': {'frametime': ticks, 'interpolate': True}})
    print('wrote', name, f'{len(rows[0])}x{len(rows)}')


def source(sheet, names, looks=None, frost=()):
    """The file the sheet is painted in. See aseprite.write."""
    path = os.path.join(ASSETS, 'textures', 'block', sheet)
    if forced(sheet) or not os.path.exists(path + '.aseprite'):
        aseprite.write(path, looks, names, frost)


def item(machine, *parts):
    models = [{'type': 'minecraft:model', 'model': f'{ID}:block/{part}'} for part in parts]
    write(f'items/{machine}.json', {'model': models[0] if len(models) == 1 else {'type': 'minecraft:composite', 'models': models}})


def variants(machine, states):
    write(f'blockstates/{machine}.json', {'variants': {
        key: {'model': f'{ID}:block/{machine}/{model}', **turn} for key, (model, turn) in states.items()}})


def lid(size, ramp=IRON, bolts=True, panel=3):
    """A plate seen from above: a raised edge, bolts in its corners and a sunk panel."""
    out = Pic(size, size, ramp, round=False, seed=size).edge()
    if size > 8 and panel:
        out.inset(panel)
    return out.corners(1) if bolts and size > 6 else out


def trim(w, h, ramp=IRON, bolts=0):
    """The side of a plate: lit above, dark below, with a bolt every so many pixels."""
    out = Pic(w, h, ramp, round=False, seed=w).edge(lit=3)
    if bolts and h > 2:
        for x in range(bolts // 2, w, bolts):
            out.bolt(x, h // 2)
    return out


def mouth(w, hole, ramp=IRON):
    """The open end of a pipe: a raised edge, bolts and a dark hole."""
    out = Pic(w, w, ramp, round=False).edge().corners(1, STEEL)
    a = (w - hole) // 2
    return out.rect(a, a, w - a, w - a, HOLE).rect(a, a, w - a, a + 1, 0x08080A)


def matter(w, h, frame=0, frames=8, streaks=2):
    """Unstable Matter behind glass: near-black violet clouds that drift, and streaks of colour."""
    out, turn = Pic(w, h, VOID, 2, round=False, seed=3), 2 * math.pi * frame / frames
    for y in range(h):
        for x in range(w):
            out.tone(x, y, round(1.6 * math.sin(x * 0.7 + y * 0.4 + turn) + 1.2 * math.cos(y * 0.9 - x * 0.3 - turn)))
    for i in range(streaks):
        for k in range(2):
            out.put((i * 5 + 1 + frame + k) % w, (i + frame // 3) % h, STREAK[(i + frame // 4) % 4])
    return out


def rime(level, *bare, by=FROST):
    """Frost in patches on what stands out and catches the light, with the metal showing through and the gaps left dark;
    the higher the level, the wider and thicker the patches. Always less on the pictures given: the flanges."""
    shows, on_bare, lies = by[level]

    def patch(x, y):
        """Noise that changes over three pixels, so frost comes in patches and not in specks."""
        i, j, u, v = x // 3, y // 3, x % 3 / 3, y % 3 / 3
        low = noise(i, j, 31) * (1 - u) + noise(i + 1, j, 31) * u
        return low * (1 - v) + (noise(i, j + 1, 31) * (1 - u) + noise(i + 1, j + 1, 31) * u) * v

    def frosted(pic, _frame):
        out, dusted = pic.copy(), any(pic.rows == other.rows for other in bare)
        shades = [sum(px[:3]) for row in pic.rows for px in row if px[3]]
        low, high = min(shades, default=0), max(shades, default=1)
        for y, row in enumerate(pic.rows):
            for x, px in enumerate(row):
                if not px[3] or px[:3] in (rgb(HOLE), rgb(0x08080A)):
                    continue
                light = (sum(px[:3]) - low) / max(1, high - low)
                grown = patch(x, y) * 0.8 + noise(x, y, 7) * 0.2 + (light - 0.5) * 0.5
                if grown < (on_bare if dusted else shows):
                    continue
                ice = rgb(RIME[max(0, min(6, int(2 + light * 3 + noise(x, y, 3) * 1.4)))])
                thick = lies if dusted else min(0.94, lies + min(0.35, (grown - shows) * 1.4))
                out.rows[y][x] = tuple(round(c * (1 - thick) + i * thick) for c, i in zip(px[:3], ice)) + (px[3],)
        return out
    return frosted


def frosts(models, *bare, by=FROST):
    """The twins of a sheet for every level of frost, worn by those models."""
    return {f'frost_{level}': (rime(level, *bare, by=by), 1, models) for level in by}


def drips(w, *each):
    """Icicles, each (left, wide, long), that hang from the picture's upper edge: a dark root, a lit left edge, a white tip."""
    out = Pic(w, max(long for _, _, long in each))
    for left, wide, long in each:
        for y in range(long):
            tip = y == long - 1
            for x in range(1 if tip or y == long - 2 and long > 3 else wide):
                out.put(left + x, y, RIME[6 if tip else (3 if y else 2) + (wide > 1 and x == 0)])
    return out


HANGS = {2: ([(2, 1, 3), (3, 1, 1), (6, 1, 2)], [(1, 1, 1), (4, 1, 3)]),
         3: ([(0, 1, 2), (2, 2, 4), (5, 1, 1), (6, 1, 3)], [(1, 1, 3), (2, 1, 1), (4, 2, 4), (7, 1, 2)])}
"""The icicles along half a block of line at each level of frost that has some, for one side of it and for the other."""


def icicles():
    """What hangs from a line that lies north, and from a pump's barrel, both sides of its wheel. Two of each for a line,
    so that a long one does not repeat."""
    sheet = Sheet('icicles', block=False)

    def pair(model, x, y, z, *pics):
        for at, pic in zip((x, 16 - x), pics):
            model.box((at, y - pic.h, z), (at, y, z + pic.w), west=pic, east=pic.mirrored())

    def short(each, start):
        """Half of a line's icicles, for one end of the barrel."""
        return drips(4, *[(left - start, wide, min(4, long)) for left, wide, long in each if start <= left <= start + 4 - wide])

    for level, (one, other) in HANGS.items():
        one, other = drips(8, *one), drips(8, *other)
        pair(sheet.model(f'line_{level}_a'), 5.1, 5, 0, one, other)
        pair(sheet.model(f'line_{level}_b'), 5.1, 5, 0, other, one)
        if level > 2:
            barrel = sheet.model(f'pump_{level}')
            pair(barrel, 3.1, 3, 2, short(HANGS[level][0], 0), short(HANGS[level][1], 4))
            pair(barrel, 3.1, 3, 10, short(HANGS[level][1], 0), short(HANGS[level][0], 4))
    for name in sheet.models:
        if not name.endswith('_b'):
            sheet.show(name.removesuffix('_a'), name)
    sheet.write()


def cracked(pic, _frame):
    """The lung's rims with cracks across them, its bellows torn open, and its gauge's glass broken from one spot."""
    if (pic.w, pic.h) == RIM:
        for x, y in ((4, 0), (5, 1), (5, 2), (6, 3), (11, 3), (11, 2), (12, 1)):
            pic.put(x, y, 0x08080A)
        for x, y in ((4, 1), (6, 2), (12, 2)):
            pic.put(x, y, STEEL[6])
    elif (pic.w, pic.h) == FOLDS:
        for x, y in ((4, 0), (4, 1), (5, 2), (5, 3), (6, 4), (9, 8), (10, 7), (10, 6), (11, 5)):
            pic.put(x, y, 0x0E0A10)
        for x, y in ((5, 1), (6, 3), (9, 7), (10, 5)):
            pic.put(x, y, LEATHER[5])
    elif (pic.w, pic.h) == (16, 16) and pic.rows[7][3:13] == dial(12).rows[5][1:11]:
        for x, y in ((11, 3), (10, 4), (9, 5), (8, 5), (7, 6), (6, 5), (5, 5), (8, 7), (9, 8), (10, 8), (11, 9), (7, 8), (6, 9)):
            pic.put(x, y, 0x2A2A30)
        for x, y in ((8, 6), (7, 7), (9, 7), (6, 6)):
            pic.put(x, y, 0xFFFFFF)
    return pic


def gauge(model, size, y, front):
    """A gauge on every side, without needles: two boxes right through the machine."""
    half, rim = size / 2 - 0.02, Pic(16, size, STEEL, 3, round=False)
    face, side = dial(size), {'east': rim, 'west': rim}
    model.box((8 - half, y - half, front), (8 + half, y + half, 16 - front), None, rim.turned(), rim.turned(), north=face, south=face, **side)
    return model.box((front, y - half + 0.02, 8 - half), (16 - front, y + half - 0.02, 8 + half), None, rim, rim, east=face, west=face, north=rim, south=rim)


def hand(size):
    """A needle straight up from the middle of a gauge so big."""
    reach = math.ceil(size / 2 - 1)
    pic = Pic(1, reach).rect(0, 0, 1, reach, NEEDLE)
    if size > 6:
        pic.put(0, reach - 1, STEEL[0])
    return pic, (7.5, 7.5, -0.06), (8.5, 7.5 + size / 2 - 1, -0.06)


NEEDLES = {8: 'needle_8', 12: 'needle_12'}
RIM, FOLDS = (16, 4), (14, 9)
"""The pictures of the lung's plates and of its bellows, seen from the side."""


def gauges():
    sheet = Sheet('pressure_gauge', block=False)
    for size, name in NEEDLES.items():
        pic, low, high = hand(size)
        sheet.model(name).box(low, high, north=pic)
    half = 6 - 0.02
    sheet.model('dial_12').box((8 - half, 8 - half, 0), (8 + half, 8 + half, 1), Pic(1, 12, STEEL, 3, round=False), Pic(12, 1, STEEL, 5, round=False),
                               Pic(12, 1, STEEL, 2, round=False), north=dial(12))
    for name, (y, front, stands) in GAUGES.items():
        at_rest = sheet.model(f'rest_{name}')
        pic, low, high = hand(8)
        for quarter in range(4):
            one = Model()
            one.pictures = sheet.pictures
            one.box((low[0], low[1] + y - 8, front - 0.05), (high[0], high[1] + y - 8, front - 0.05), turn=stands, axis='z', middle=(8, y, front), north=pic)
            at_rest.elements.append(turned(one.elements[0], quarter))
    sheet.show('dial', 'dial_12')
    for name in NEEDLES.values():
        sheet.show(name, name)
    sheet.write()


GAUGES = {'vacuum_tank': (8, 0, -120), 'creative_vacuum_tank': (8, 0, 120)}
"""Each machine's gauges: their middle's height, how deep in from the block's side, and where the needles of its item stand."""


def lung():
    """Two plates and the bellows between them, which reach half a pixel into both and which the vacuum sucks in: its output on
    top, its one gauge below. The item lies, so that its gauge shows in the inventory."""
    sheet = Sheet('void_lung')
    under = Pic(*RIM, IRON, 5, round=False).edge().hoop(0, STEEL)
    over = Pic(*RIM, IRON, 5, round=False).edge().hoop(2, STEEL)
    for pic, y in ((under, 2), (over, 0)):
        pic.bolt(1, y, STEEL).bolt(14, y, STEEL)
    hollow = lid(16, STEEL, panel=0).rect(2, 2, 14, 14, HOLE)
    out = sheet.model('body')
    out.square(0, 0, 4, under, hollow, lid(16, panel=0).paste(dial(12), 2, 2))
    out.square(0, 12, 16, over, lid(16, panel=0).paste(mouth(10, 4, STEEL), 3, 3), hollow)
    folds = Pic(*FOLDS, LEATHER, 3, round=False)
    for y in range(folds.h):
        for x in range(folds.w):
            folds.tone(x, y, (2, 0, -2)[y % 3] - (x in (0, 13)) + (x in (3, 4)) * (y % 3 == 0))
    bellows = sheet.model('bellows').square(1, 3.5, 12.5, folds)
    pic, low, high = hand(12)
    whole = sheet.model('item')
    whole.elements += out.elements + bellows.elements
    whole.box((low[0], low[2], low[1]), (high[0], high[2], high[1]), turn=-120, middle=(8, 0, 8), down=pic)
    whole.elements[-1]['name'] = 'needle of the item'
    sheet.write(cracked=(cracked, 1, ['body', 'bellows']))
    path = os.path.join(ASSETS, 'models/block/void_lung/item.json')
    lying = json.load(open(path))
    write('models/block/void_lung/item.json', {**lying, 'elements': [facing(element, 'south') for element in lying['elements']]})
    variants('void_lung', {f'facing={side},strained={"true" if strained else "false"}': ('body_cracked' if strained else 'body', turn)
                           for side, turn in UPRIGHT.items() for strained in (False, True)})
    item('void_lung', 'void_lung/item')


def blend(ramp, value):
    """A shade between two of a ramp, so that heat swells and never jumps."""
    value = max(0, min(len(ramp) - 1.001, value))
    return tuple(round(a * (1 - value % 1) + b * (value % 1)) for a, b in zip(rgb(ramp[int(value)]), rgb(ramp[int(value) + 1]))) + (255,)


def coil(w, turns):
    """Copper pipe wound round and round, seen from the side: three pixels a turn and a dark gap."""
    out = Pic(w, turns * 3, COPPER)
    for y in range(turns * 3):
        for x in range(w):
            out.tone(x, y, Pic.bend(x, w) + (4, 0, -5)[y % 3] + (2 <= x <= 4))
    return out


def rings(w):
    """The same coil seen from above: the pipe goes round and round towards the middle."""
    out = Pic(w, w, COPPER, round=False)
    for y in range(w):
        for x in range(w):
            out.tone(x, y, (3, 0, -4)[min(x, y, w - 1 - x, w - 1 - y) % 3] - (x + y > w))
    return out


def condenser():
    """An iron pot, and on it a copper coil that goes on over the top, with a lid on it that stays shut. The ports are parts of their own, for
    the sides where something joins it: copper for a pipe, steel for a line."""
    sheet = Sheet('condenser')
    body = sheet.model('body')
    pot = Pic(12, 5, IRON, 4).ribs(7, start=2)
    plate = lid(14, STEEL, bolts=False, panel=0)
    body.square(1, 0, 2, trim(14, 2), plate, lid(14))
    body.square(2, 2, 7, pot)
    body.square(1, 7, 9, trim(14, 2, STEEL), plate, plate)
    body.square(7, 15, 16, Pic(2, 1, STEEL, 4), Pic(2, 2, STEEL, 6, round=False))

    intake = mouth(10, 6, COPPER)
    liquid = sheet.model('port_liquid')
    liquid.box((3, 3, 14), (13, 13, 16), trim(2, 10, COPPER), trim(10, 2, COPPER),
             trim(10, 2, COPPER), north=None, south=intake)
    liquid.box((5, 2, 14), (11, 3, 15), trim(1, 1, COPPER), north=None, south=trim(6, 1, COPPER))

    outlet = mouth(10, 6, STEEL)
    outlet.paste(Pic(6, 6, IRON, round=False).edge().rect(1, 1, 5, 5, HOLE), 2, 2)
    vacuum = sheet.model('port_vacuum')
    vacuum.box((3, 3, 0), (13, 13, 2), trim(2, 10, STEEL), trim(10, 2, STEEL),
             trim(10, 2, STEEL), north=outlet, south=None)

    winding = sheet.model('coil')
    winding.square(2, 9, 14, coil(12, 2).copy(0, 0, 12, 5), rings(12))
    winding.square(5, 14, 15, trim(6, 1, COPPER), lid(6, COPPER, bolts=False, panel=0))

    def glowing(pic, frame, ramp):
        """Red-hot, the hottest at the pot. A slow swell climbs the sides and goes on over the top to the lid."""
        def swell(late):
            return math.sin(2 * math.pi * (frame / 16 - late))
        for y in range(pic.h):
            for x in range(pic.w):
                ring = min(x, y, pic.w - 1 - x, pic.h - 1 - y)
                if (pic.w, pic.h) == (12, 5):
                    far, pipe = 4 - y, (0.7, 0, -1.9)[y % 3] + Pic.bend(x, 12) * 0.35
                elif (pic.w, pic.h) == (12, 12):
                    far, pipe = 6 + ring, (0.63, 0, -1.7)[ring % 3]
                elif pic.w == 6 and pic.h in (1, 6):
                    pic.put(x, y, blend(ramp, 2 + 0.45 * swell(0.5) + (0.8 if x == 0 or y == 0 else 0)))
                    continue
                else:
                    return pic
                pic.put(x, y, blend(ramp, 3.5 - far * 0.2 + pipe + 0.45 * swell(far / 22)))
        return pic
    sheet.show('condenser', 'body', 'coil', on=('body', 'coil'))
    sheet.show('ports', 'port_liquid', 'port_vacuum')
    sheet.write(**{liquid: (lambda pic, frame, ramp=ramp: glowing(pic, frame, ramp), 16, ['coil'], 6) for liquid, ramp in HOT.items()})
    hot = json.load(open(os.path.join(ASSETS, 'models/block/condenser/coil.json')))
    for element in hot['elements']:
        element['light_emission'] = 13
    for liquid in HOT:
        hot['textures']['all'] = f'{ID}:block/condenser_{liquid}'
        write(f'models/block/condenser/coil_{liquid}.json', hot)
    for name, drawn in (('port_liquid', 'south'), ('port_vacuum', 'north')):
        path = os.path.join(ASSETS, f'models/block/condenser/{name}.json')
        port = json.load(open(path))
        for side in SIDES:
            quarter = (SIDES.index(side) - SIDES.index(drawn)) % 4
            write(f'models/block/condenser/{name}_{side}.json', {**port, 'elements': [about(element, quarter) for element in port['elements']]})
        os.remove(path)
    parts = [{'apply': {'model': f'{ID}:block/condenser/body'}}]
    parts.append({'when': {'cooking': 'false'}, 'apply': {'model': f'{ID}:block/condenser/coil'}})
    parts += [{'when': {'cooking': 'true', 'liquid': liquid}, 'apply': {'model': f'{ID}:block/condenser/coil_{liquid}'}} for liquid in HOT]
    write('blockstates/condenser.json', {'multipart': parts})
    item('condenser', 'condenser/body', 'condenser/coil')


def chamber():
    caps, panes = Sheet('crystallization_chamber'), Sheet('crystallization_chamber_glass')
    shapes = {'single': (True, True), 'bottom': (True, False), 'middle': (False, False), 'top': (False, True)}
    for name, (foot, head) in shapes.items():
        low, high = (3 if foot else 0), (13 if head else 16)
        pane = Pic(14, high - low).rect(0, 0, 14, high - low, 0xA9CDD6, 30)
        for y in range(pane.h):
            for x, tone in ((0, 6), (1, 2), (12, 5), (13, 1)):
                pane.put(x, y, STEEL[tone])
            if 1 <= y <= 4:
                pane.put(6 - y, y, 0xD1F6FF, 132).put(7 - y, y, 0xD1F6FF, 72)
        if not head:
            pane.rect(0, 0, 14, 1, STEEL[6]).rect(0, 1, 14, 2, STEEL[1])
        panes.model(name).planes(1, low, high, pane)
        if foot or head:
            iron = caps.model(name)
            iron.culled = True
            if foot:
                iron.square(0, 0, 2, trim(16, 2, STEEL), lid(16), lid(16))
                iron.square(1, 2, 3, trim(14, 1), lid(14, STEEL, panel=2))
            if head:
                iron.square(1, 13, 14, trim(14, 1), None, lid(14))
                iron.square(0, 14, 16, trim(16, 2, STEEL), lid(16, panel=2), lid(16))
    caps.show('chamber', 'single')
    caps.write()
    panes.write()
    parts = []
    for name, (foot, head) in shapes.items():
        when = {'storey': '0' if foot else '1|2|3|4', 'top': str(head).lower()}
        parts.append({'when': when, 'apply': {'model': f'{ID}:block/crystallization_chamber_glass/{name}'}})
        if foot or head:
            parts.append({'when': when, 'apply': {'model': f'{ID}:block/crystallization_chamber/{name}'}})
    write('blockstates/crystallization_chamber.json', {'multipart': parts})
    item('crystallization_chamber', 'crystallization_chamber/single', 'crystallization_chamber_glass/single')


OPENING = ('5677887765 6322222236 720....027 72......28 82......28 82......28 72......28 720....027 6322222236 5677887765')
"""The copper opening for a pipe on top of a Cloning Chamber: shades of COPPER round a dark hole."""


def cloning():
    """A full block: an iron plate below and one above with the opening for a pipe, four posts, and glass between them."""
    frame, panes = Sheet('cloning_chamber'), Sheet('cloning_chamber_glass')
    top = Pic(10, 10)
    for y, row in enumerate(OPENING.split()):
        for x, key in enumerate(row):
            top.put(x, y, 0x3D161E if key == '.' else COPPER[int(key)])
    iron = frame.model('frame')
    iron.culled = True
    iron.square(0, 0, 3, Pic(16, 3, IRON, 2).hoop(1, STEEL), lid(16, panel=0), lid(16))
    iron.square(0, 13, 14, Pic(16, 1, STEEL, 5), lid(16, panel=0), lid(16, panel=0))
    iron.square(2, 14, 16, trim(12, 2, COPPER), lid(12, COPPER, False, 0).paste(top, 1, 1))
    post = Pic(2, 10, STEEL, 4, round=False, seed=2)
    for y in range(10):
        post.tone(0, y, 2).tone(1, y, -1)
    for x in (0, 14):
        for z in (0, 14):
            iron.box((x, 3, z), (x + 2, 13, z + 2), post)
    window = glass(14, 10)
    window.rect(0, 0, 14, 1, COPPER[2]).rect(0, 9, 14, 10, COPPER[6])
    panes.model('panes').planes(1, 3, 13, window)
    frame.write()
    panes.write()
    names = ('cloning_chamber/frame', 'cloning_chamber_glass/panes')
    write('blockstates/cloning_chamber.json', {'multipart': [{'apply': {'model': f'{ID}:block/{name}'}} for name in names]})
    item('cloning_chamber', *names)


SHAPES = {'single': 'nesw', 'north_west': 'nw', 'north': 'n', 'north_east': 'ne', 'east': 'e', 'south_east': 'se',
          'south': 's', 'south_west': 'sw', 'west': 'w', 'middle': ''}
"""Which sides of its tank a block is on, by VacuumTankBlock.Shape's names."""
LAYERS = {'whole': (True, True), 'top': (True, False), 'middle': (False, False), 'bottom': (False, True)}


MAGENTA = [0x010015, 0x161529, 0x321B3C, 0x44284F, 0x542E5D, 0x5D3569, 0x6B3A73, 0x7C3F80, 0x8B458C, 0x9F5D9F, 0xB06EA8]
BAND = [0x62005A, 0x82117A, 0x982293, 0x9D2593, 0xB33AA9, 0xCB53C4]
"""The purple plating of Create's creative blocks, and the bright band round them."""


def creative(caps):
    """The iron in Create's creative purple, with a bright band round the walls but not over the caps. Flanges and gauges stay as they are."""
    iron, steel = [rgb(c) for c in IRON], {rgb(c) for c in STEEL}

    def painted(pic, _frame):
        if pic.rows == dial(8).rows or any(px[:3] in steel for row in pic.rows for px in row):
            return pic
        out, band = pic.copy(), () if any(pic.rows == cap.rows for cap in caps) else range(pic.h - 5, pic.h - 2)
        for y, row in enumerate(pic.rows):
            for x, px in enumerate(row):
                if px[3] and px[:3] in iron:
                    light = iron.index(px[:3])
                    out.put(x, y, BAND[min(5, light // 2 + 1)] if y in band else MAGENTA[light])
        return out
    return painted


def tank():
    """A block on its own has its gauges in its model; those of a bigger tank its block entity renderer draws."""
    sheet = Sheet('vacuum_tank')
    wall = Pic(16, 16, IRON, 4, round=False, seed=6)
    for y in range(16):
        for x in (2, 10):
            wall.tone(x, y, 5).tone(x + 1, y, 2).tone(x + 2, y, -3).tone(x + 3, y, -1)
    band = trim(16, 2, STEEL)
    states, caps = {}, []
    for shape, sides in SHAPES.items():
        whole = Pic(48, 48, IRON, 4, round=False, seed=9).edge(lit=5).inset(3, -2).corners(1)
        n, e, s, w = (side in sides for side in 'nesw')

        def crop(low, high):
            """That stretch of a cap 48 across: its edge, where the tank ends, or its plain middle."""
            return (0, 8) if low else (16, 24), (40, 48) if high else (24, 32)
        cap = Pic(16, 16)
        for i, x in enumerate(crop(w, e)):
            for j, y in enumerate(crop(n, s)):
                cap.paste(whole.copy(x[0], y[0], 8, 8), 8 * i, 8 * j)
        caps.append(cap)
        outer = [side for side, on in (('north', n), ('east', e), ('south', s), ('west', w)) if on]
        for layer, (top, bottom) in LAYERS.items():
            out = sheet.model(f'{shape}_{layer}')
            out.culled = True
            low, high = (2 if bottom else 0), (14 if top else 16)
            a, b = (1 if w else 0, low, 1 if n else 0), (15 if e else 16, high, 15 if s else 16)
            if outer:
                faces = {side: wall.copy(int(a[0 if side in ('north', 'south') else 2]), 16 - high, int(b[0 if side in ('north', 'south') else 2] - a[0 if side in ('north', 'south') else 2]), high - low) for side in outer}
                out.box(a, b, **faces)
            for on, y in ((bottom, 0), (top, 14)):
                if on:
                    out.box((0, y, 0), (16, y + 2, 16), None, cap, cap, **{side: band for side in outer})
            if shape == 'single' and layer == 'whole':
                gauge(out, 8, *GAUGES['vacuum_tank'][:2])
            states[f'bottom={str(bottom).lower()},shape={shape},top={str(top).lower()}'] = (f'{shape}_{layer}', {})
    sheet.show('tank', 'single_whole')
    sheet.show('wall', 'north_middle', again=True)
    sheet.show('wall at the foot', 'north_bottom', only=('north',), again=True)
    for shape in ('north_west', 'north', 'north_east', 'west', 'middle', 'east', 'south_west', 'south', 'south_east'):
        sheet.show(f'cap {shape}', f'{shape}_whole', again=True, row='west' in shape)
    sheet.write(creative=(creative(caps), 1, list(sheet.models)))
    variants('vacuum_tank', states)
    item('vacuum_tank', 'vacuum_tank/single_whole', 'pressure_gauge/rest_vacuum_tank')
    write('blockstates/creative_vacuum_tank.json', {'variants': {
        key: {'model': f'{ID}:block/vacuum_tank/{model}_creative'} for key, (model, _) in states.items()}})
    item('creative_vacuum_tank', 'vacuum_tank/single_whole_creative', 'pressure_gauge/rest_creative_vacuum_tank')


def wheel(out, low, high):
    """A cogwheel round y: a solid eight-sided disc of two crossing squares, and eight teeth of four long bars through it."""
    t = int(high - low)
    disc, rim = Pic(12, 12, STEEL, 3, round=False), Pic(12, t - 1, STEEL, 2, round=False)
    disc.rect(1, 1, 11, 11, STEEL[2]).rect(3, 3, 9, 9, STEEL[3])
    bar, tip = Pic(18, 3, STEEL, 4, round=False), Pic(3, t, STEEL, 4, round=False)
    flank = Pic(18, t, STEEL, 2, round=False)
    for x in range(18):
        bar.tone(x, 0, 1).tone(x, 2, -1)
    for x in range(3):
        tip.tone(x, 0, 2).tone(x, t - 1, -2)
    for i in range(2):
        a, b, hair = 2, 14, 0.01 * i
        out.box((a, low + 0.5 + hair, a), (b, high - 0.5 - hair, b), rim, disc, disc, turn=45 * i)
    for i in range(4):
        hair = 0.01 * i
        out.box((6.5, low + hair, -1), (9.5, high - hair, 17), None, bar.turned(), bar.turned(), turn=45 * i - 45, north=tip, south=tip, east=flank, west=flank)
    return out


def along_z(element):
    """An upright element laid down: its top to the north."""
    def point(p):
        return [p[0], p[2], 16 - p[1]]
    a, b = point(element['from']), point(element['to'])
    to = {'up': 'north', 'north': 'down', 'down': 'south', 'south': 'up', 'east': 'east', 'west': 'west'}
    quarter = {'east': 90, 'west': 270, 'south': 180, 'north': 0, 'up': 180, 'down': 0}
    out = {'from': [min(p) for p in zip(a, b)], 'to': [max(p) for p in zip(a, b)],
           'faces': {to[side]: dict(face, **({'rotation': quarter[side]} if quarter[side] else {})) for side, face in element['faces'].items()}}
    if 'rotation' in element:
        r = element['rotation']
        out['rotation'] = {'axis': 'z', 'angle': -r['angle'], 'origin': point(r['origin'])}
    return out


def spun(faces, by):
    return {name: {**face, 'rotation': (face.get('rotation', 0) + by.get(name, 0)) % 360} for name, face in faces.items()}


def about(element, quarter):
    """turned(), the pictures above and below too."""
    out = turned(element, quarter)
    return {**out, 'faces': spun(out['faces'], {'up': 90 * quarter, 'down': 360 - 90 * quarter})}


def facing(element, side):
    """An upright element as UPRIGHT turns it, for a part that is no blockstate's: its top to that side."""
    if side == 'up':
        return element
    if side == 'down':
        def point(p):
            return [p[0], 16 - p[1], 16 - p[2]]
        a, b = point(element['from']), point(element['to'])
        to = {'up': 'down', 'down': 'up', 'north': 'south', 'south': 'north', 'east': 'east', 'west': 'west'}
        return {'from': [min(p) for p in zip(a, b)], 'to': [max(p) for p in zip(a, b)],
                'faces': spun({to[name]: face for name, face in element['faces'].items()}, dict.fromkeys(SIDES, 180))}
    return about(along_z(element), SIDES.index(side))


def pump():
    """Upright, the cog too, but for the cog's own model: that lies along z, as Create's shafts and cogs turn it."""
    sheet = Sheet('vacuum_pump')
    out = sheet.model('body')
    out.square(5, 0, 16, Pic(6, 16, IRON, 6), mouth(6, 4), mouth(6, 4))
    barrel = Pic(10, 12, IRON, 4).hoop(0, STEEL).hoop(10, STEEL).triangle(3)
    out.square(3, 2, 14, barrel, lid(10, bolts=False, panel=0), lid(10, bolts=False, panel=0))
    cog = wheel(sheet.model('cog'), 6.5, 9.5)
    upright = sheet.model('cog_upright')
    upright.elements = list(cog.elements)
    out.display = upright.display = LAID_DOWN
    sheet.write(**frosts(['body'], mouth(6, 4)))
    path = os.path.join(ASSETS, 'models/block/vacuum_pump/cog.json')
    laid = json.load(open(path))
    laid['elements'] = [along_z(element) for element in laid['elements']]
    write('models/block/vacuum_pump/cog.json', laid)
    parts = [{'when': {'facing': side, 'frost': str(level)}, 'apply': {'model': f'{ID}:block/vacuum_pump/body' + (f'_frost_{level}' if level else ''), **turn}}
             for side, turn in UPRIGHT.items() for level in (0, *FROST)]
    parts += [{'when': {'facing': sides, 'frost': str(level)}, 'apply': {'model': f'{ID}:block/icicles/pump_{level}', **turn}}
              for sides, turn in (('north|south', {}), ('east|west', {'y': 90})) for level in HANGS if level > 2]
    write('blockstates/vacuum_pump.json', {'multipart': parts})
    item('vacuum_pump', 'vacuum_pump/body', 'vacuum_pump/cog_upright')


def line():
    """A ribbed hose out to each open side, a steel joint where it bends or branches, and a flange where it meets a holder,
    which VacuumLineModel puts on."""
    sheet = Sheet('vacuum_line', block=False)
    hose = Pic(6, 8, IRON, 5, round=False)
    for y in range(8):
        for x in range(6):
            hose.tone(x, y, (3, -4)[y % 2] + (Pic.bend(x, 6) if y % 2 == 0 else 0))
    sheet.model('arm').square(5, 8, 16, hose, mouth(6, 4))
    joint = lid(8, STEEL).inset(2, -4)
    sheet.model('joint').square(4, 4, 12, joint, joint, joint)
    flange, edge = mouth(8, 4, STEEL), trim(8, 3, STEEL)
    sheet.model('rim').square(4, 13, 16.02, edge, flange, flange)
    both = sheet.model('item')
    both.display = LAID_DOWN
    both.square(5, 3, 13, Pic(6, 10).paste(hose, 0, 0).paste(hose.copy(0, 0, 6, 2), 0, 8), None, None)
    both.square(4, 13, 16, edge, flange, flange).square(4, 0, 3, edge, flange, flange)
    for label, name in (('hose', 'arm'), ('joint', 'joint'), ('flange', 'rim')):
        sheet.show(label, name)
    sheet.write(**frosts(['arm', 'joint', 'rim'], edge, flange, mouth(6, 4), by=THIN_FROST))
    folder = os.path.join(ASSETS, 'models/block/vacuum_line')
    for level in (0, *FROST):
        name = f'_frost_{level}' if level else ''
        rim = json.load(open(os.path.join(folder, f'rim{name}.json')))
        for side in UPRIGHT:
            own = {'parent': f'{ID}:block/vacuum_line/rim_{side}'} if level else {'elements': [facing(element, side) for element in rim['elements']]}
            write(f'models/block/vacuum_line/rim_{side}{name}.json', {**rim, **own})
        os.remove(os.path.join(folder, f'rim{name}.json'))
    parts = []
    for level in (0, *FROST):
        def apply(when, model, turn):
            parts.append({'when': {'AND': [when, {'frost': str(level)}]}, 'apply': {
                'model': f'{ID}:block/vacuum_line/{model}' + (f'_frost_{level}' if level else ''), **turn}})
        for side, turn in UPRIGHT.items():
            apply({side: 'true'}, 'arm', turn)
        pairs = (('north', 'south'), ('east', 'west'), ('up', 'down'))
        for i, side in enumerate(SIDES if level in HANGS else ()):
            parts.append({'when': {'AND': [{side: 'true'}, {'frost': str(level)}]}, 'apply': [
                {'model': f'{ID}:block/icicles/line_{level}_{which}', **({'y': 90 * i} if i else {})} for which in 'ab']})
        apply({'OR': [{a: 'true', b: 'true'} for i, one in enumerate(pairs) for other in pairs[i + 1:] for a in one for b in other]}, 'joint', {})
    for name in CABLES:
        for half, sides in (('upper', ('up', 'north', 'east')), ('lower', ('down', 'south', 'west'))):
            for side, along in zip(sides, ('up', 'north', 'east')):
                parts.append({'when': {'AND': [{side: 'true'}, {'cable': name}]},
                              'apply': {'model': f'{ID}:block/{name}_cable/{half}', **UPRIGHT[along]}})
    write('blockstates/vacuum_line.json', {'multipart': parts})
    item('vacuum_line', 'vacuum_line/item')


def cables():
    """A cable that winds round a line once a block. Its lower half is turned along with the upper one, so that they meet."""
    for name in CABLES:
        sheet = Sheet(f'{name}_cable', block=False)
        for half, bottom in (('upper', 8), ('lower', 0)):
            sides = {}
            for quarter, side in enumerate(('north', 'west', 'south', 'east')):
                sides[side] = Pic(7, 8)
                for x in range(7):
                    for i, shade in enumerate((1, 4, 3, 0)):
                        y = ((quarter * 7 + x) * 16 // 28 + i) % 16 - 8 + bottom
                        if 0 <= y < 8:
                            sides[side].put(x, y, tuple(CABLES[name][shade]))
            sheet.model(half).box((4.5, bottom, 4.5), (11.5, bottom + 8, 11.5), **sides)
        sheet.show('cable', 'upper', 'lower')
        sheet.write()
        for half in ('upper', 'lower'):
            path = f'models/block/{name}_cable/{half}.json'
            drawn = json.load(open(os.path.join(ASSETS, path)))
            for element in drawn['elements']:
                element['light_emission'] = 8
            write(path, drawn)


def void_tap():
    """The floor drops about the east-west pin at y 0, z 2. Its free edge doubles as the south rail. The leather hangs one pixel inside
    the frame, and the vacuum sucks it in further."""
    sheet = Sheet('void_tap')
    out = sheet.model('body')
    out.culled = True
    rail = trim(16, 2, STEEL)
    cap = rail.copy(0, 0, 2, 2)
    cross = trim(12, 2, IRON)
    post = Pic(2, 12, STEEL, 3, round=False)
    for y in range(12):
        post.tone(0, y, 1).tone(1, y, -2)
    pin = Pic(4, 4, IRON, round=False).edge().rect(1, 1, 3, 3, STEEL[2]).rect(1, 1, 3, 2, STEEL[7])
    lug = trim(2, 4, STEEL)
    sill = trim(12, 2, STEEL)
    for x in (0, 14):
        out.box((x, 14, 0), (x + 2, 16, 16), rail, rail.turned(), rail.turned(), north=cap, south=cap)
        out.box((2, 14, x), (14, 16, x + 2), None, cross, cross, north=cross, south=cross)
        for z in (0, 14):
            out.box((x, 2, z), (x + 2, 14, z + 2), post)
        out.box((x, 0, 4), (x + 2, 2, 16), sill, sill.turned(), sill.turned(), north=None, south=cap)
        out.box((x, -2, 0), (x + 2, 2, 4), lug, lug, lug, east=pin, west=pin)

    socket = mouth(6, 4, STEEL)
    out.square(5, 14, 16, trim(6, 2, STEEL), socket, socket)
    roof = Pic(12, 12, STEEL, 3, round=False).edge(lit=1, dark=-1)
    out.box((2, 14, 2), (14, 15, 14), None, roof, roof)

    hinge = Pic(12, 2)
    for x in range(12):
        hinge.put(x, 0, STEEL[(4, 6, 5, 1)[x % 4]]).put(x, 1, STEEL[(2, 3, 2, 0)[x % 4]])
    out.box((2, 0, 0), (14, 2, 2), None, hinge, hinge, north=hinge, south=cross)

    plate = Pic(12, 14, STEEL, 4, round=False).edge()
    plate.paste(Pic(10, 12, IRON, 3, round=False), 1, 1)
    field = Pic(8, 10, STEEL, 2, round=False).edge(lit=1, dark=-1)
    plate.paste(field, 2, 2)
    edge = trim(14, 3, STEEL)
    lip = trim(12, 3, STEEL)
    flap = sheet.model('flap')
    flap.box((2, 0, 2), (14, 3, 16), edge, plate, plate, north=lip, south=lip)
    skin, lining = Pic(14, 11, LEATHER, 3, round=False), Pic(14, 11, LEATHER, 1, round=False)
    for y in range(11):
        for x in range(14):
            fold = (2, 0, -2)[y % 3]
            skin.tone(x, y, fold - (x in (0, 13)) + (x in (3, 4)) * (y % 3 == 0))
            lining.tone(x, y, fold // 2)
    around = Model()
    around.pictures = out.pictures
    around.box((1, 3, 1), (15, 14, 1), north=skin, south=lining)
    leather = sheet.model('leather')
    leather.elements += [turned(around.elements[0], quarter) for quarter in range(4)]
    out.display = flap.display = leather.display = in_slot(0.58, 0.5)
    sheet.write()
    variants('void_tap', {'': ('body', {})})
    item('void_tap', 'void_tap/body', 'void_tap/flap', 'void_tap/leather')


def engine():
    """A cylinder on a plate that is bolted to the holder below it; the air pushes the head in, towards that holder."""
    sheet = Sheet('atmospheric_engine')
    out = sheet.model('body')
    out.square(0, 0, 2, trim(16, 2, STEEL, 0), lid(16), lid(16))
    rim = Pic(14, 14, STEEL, 5, round=False, seed=2).edge(STEEL)
    seal = Pic(12, 12, LEATHER, 2, round=False, seed=4).edge(lit=1, dark=-1)
    for x, y in ((1, 1), (10, 1), (1, 10), (10, 10)):
        seal.tone(x, y, 1 if x + y < 12 else 0)
    bore = rim.copy().paste(seal, 1, 1)
    for x, y in ((2, 1), (1, 2), (11, 1), (12, 2), (1, 11), (2, 12), (12, 11), (11, 12)):
        bore.put(x, y, rim.rows[0 if y < 7 else 13][x] if y in (1, 12) else rim.rows[y][0 if x < 7 else 13])
    drum = Pic(10, 9, IRON, 3).ribs(6, 2, 7, start=1).hoop(0, STEEL, 2).hoop(7, STEEL, 2)
    cut = Pic(2, 9, IRON, 4, round=False).hoop(0, STEEL, 2).hoop(7, STEEL, 2)
    for x in (1, 8):
        drum.bolt(x, 0, STEEL)
    out.rounded(1, 2, 2, 11, drum, cut, bore)

    crown = Pic(10, 10, STEEL, 5, round=False, seed=5).edge(STEEL)
    crown.inset(2, -4).corners(2)
    skirt, side = Pic(6, 7, STEEL, 5), Pic(2, 7, STEEL, 3, round=False)
    for pic in (skirt, side):
        for y, tone in enumerate((5, 4, 1, 3), 1):
            for x in range(pic.w):
                pic.tone(x, y, Pic.bend(x, pic.w), LEATHER, tone)
    sheet.model('head').rounded(3, 2, 8, 15, skirt, side, crown)
    sheet.model('streaks').rounded(0.94, 2, 4, 9, Pic(10, 5), Pic(2, 5))

    def rushing(pic, frame):
        """Frost streaks that rush down the cylinder to the holder."""
        if (pic.w, pic.h) not in ((10, 5), (2, 5)):
            return pic
        out = Pic(pic.w, pic.h)
        if pic.w == 10:
            for x, start in ((2, 0), (6, 4)):
                for k, shade in enumerate((6, 5, 4, 2)):
                    y = (start + frame - k) % 8
                    out.put(x, y, RIME[shade], 255 - 45 * k)
                    out.put(x + 1, y, RIME[shade - 1], 185 - 45 * k)
        return out
    sheet.show('engine', 'body')
    sheet.show('head', 'head')
    sheet.show('streaks', 'streaks', on=['body'])
    sheet.write(running=(rushing, 8, ['streaks']))
    side, end = {'uv': [6, 0, 10, 8], 'texture': '#side'}, {'uv': [6, 6, 10, 10], 'texture': '#end'}
    write('models/block/atmospheric_engine/shaft.json', {
        'parent': 'minecraft:block/block', 'textures': {'particle': PARTICLE, 'side': 'create:block/axis', 'end': 'create:block/axis_top'},
        'elements': [{'from': [6, 8, 6], 'to': [10, 16, 10], 'faces': {**dict.fromkeys(SIDES, side), 'up': end}}]})
    variants('atmospheric_engine', {f'facing={facing}': ('body', turn) for facing, turn in UPRIGHT.items()})
    item('atmospheric_engine', 'atmospheric_engine/body', 'atmospheric_engine/head', 'atmospheric_engine/shaft')


def destabilizer():
    """Create's press turned round: a hood that comes down on the Basin two blocks below and pulls."""
    sheet = Sheet('destabilizer')
    body = sheet.model('body')
    body.square(0, 13, 16, trim(16, 3, bolts=8), lid(16), lid(16, panel=0))
    body.square(1, 4, 13, Pic(14, 9, IRON, 6).hoop(0).hoop(7), None, lid(14, bolts=False, panel=0))
    body.square(2, 2, 4, trim(12, 2, STEEL), None, mouth(12, 4, STEEL))
    pane = Pic(10, 3, VOID, 3, round=False)
    pane.rect(0, 0, 10, 1, VOID[6])
    window = Pic(14, 6, IRON, 3).hoop(4, STEEL).paste(pane, 2, 1)
    under = lid(14, STEEL, bolts=False, panel=0).rect(1, 1, 13, 13, HOLE)
    hood = sheet.model('hood')
    hood.square(1, -5, 1, window, lid(14, bolts=False, panel=0), under)
    hood.square(4, 1, 2.5, trim(8, 2, STEEL), lid(8, STEEL, bolts=False, panel=0))
    hood.square(6, 2, 14, Pic(4, 12, STEEL, 5))
    body.display = hood.display = in_slot(0.55, 1)
    seen = window.copy()

    def pulling(pic, frame):
        return pic.copy().paste(matter(10, 3, frame), 2, 1) if pic.rows == seen.rows else pic
    sheet.write(pulling=(pulling, 8, ['hood']))
    variants('destabilizer', {'': ('body', {})})
    item('destabilizer', 'destabilizer/body', 'destabilizer/hood')


FULL = 7
"""How many marks the level of a Vacuum Canister has above empty, as VacuumCanisterBlock has it."""
ORANGE = [0x3E1620, 0x63231F, 0x8C3820, 0xB65024, 0xD66C2C, 0xEB8C3E, 0xF7AE5C, 0xFFD18C]
MIDDLE[id(ORANGE)] = 4
BLACK = 0x0B0A10


def rim(w):
    """A steel rim from the side, a bolt every few pixels."""
    out = Pic(w, 2, STEEL, 4, round=False, seed=w).edge(STEEL, 2, -2)
    for x in range(2, w, 4):
        out.put(x, 0, STEEL[7]).put(x, 1, STEEL[1])
    return out


def level(full):
    """The front of a canister: its lacquer, and a strip of steel with the level behind it."""
    out = Pic(10, 9)
    for y, shade in enumerate((1, 0, 0, 0, 0, 0, 0, -1, -2)):
        for x, tone in enumerate((4, 6, 6, 5, 5, 5, 5, 4, 4, 3)):
            glint = x in (1, 2) and 1 <= y <= 3
            out.put(x, y, ORANGE[tone + shade + glint])
    if full is None:
        return out
    out.rect(2, 0, 8, 9, IRON[1])
    for y in range(9):
        out.put(3, y, STEEL[6]).put(6, y, STEEL[4])
    for x in range(3, 7):
        out.put(x, 0, STEEL[7]).put(x, 8, STEEL[1])
    for up in range(FULL):
        for x, cream in ((4, CREAM), (5, CREAM_SHADE)):
            out.put(x, FULL - up, HOLE if up >= full else NEEDLE if up == full - 1 else cream)
    return out


def canister():
    """A squat orange block on a steel foot, a steel handle round its valve. The level is on its front only. racked_* is the one in a Canister Rack."""
    sheet = Sheet('vacuum_canister')

    def whole(middle):
        out = Pic(14, 12, ORANGE, 6)
        for y in range(1, 10):
            for x, tone in ((0, 2), (1, 3), (12, 3), (13, 2)):
                out.put(x, y, ORANGE[tone + (y == 1) - (y == 9)])
        return out.paste(middle, 2, 1).paste(rim(14), 0, 10)

    top = Pic(14, 14, ORANGE, 5, round=False, seed=2).edge(ORANGE, 2, -2).paste(Pic(12, 12, ORANGE, 5, round=False, seed=6).edge(ORANGE, 2, -2), 1, 1)
    side, base = whole(level(None)), lid(14, STEEL, False, 0)
    neck, shoulder, stem, mouthpiece = Pic(6, 2, IRON, 4), lid(6, IRON, False, 0), Pic(4, 2, STEEL, 4), mouth(4, 2, STEEL)
    post = Pic(2, 3, STEEL, 4, round=False)
    for y in range(3):
        post.tone(0, y, 2).tone(1, y, -1)
    rail, over = trim(10, 2, STEEL), Pic(10, 10, STEEL, 5, round=False).edge(STEEL, 2, -1)
    for full in range(FULL + 1):
        model = sheet.model(f'canister_{full}')
        front = whole(level(full))
        model.box((1, 0, 1), (15, 11.5, 15), None, top, base, east=side, south=side, west=side)
        # In five, so that the sheet has the front once and only the strip that differs for each level
        for left, up, right, down in ((0, 0, 6, 11.5), (8, 0, 14, 11.5), (6, 0, 8, 2), (6, 9, 8, 11.5), (6, 2, 8, 9)):
            model.box((15 - right, 11.5 - down, 1), (15 - left, 11.5 - up, 1), None, north=front.copy(left, up, right - left, math.ceil(down - up)))
        model.square(5, 11.5, 13.5, neck, shoulder).square(6, 13.5, 15, stem, mouthpiece)
        for x in (3, 11):
            for z in (3, 11):
                model.box((x, 11.5, z), (x + 2, 14, z + 2), post)
        model.box((3, 14, 3), (13, 16, 5), rail, over.copy(0, 0, 10, 2), rail.copy(0, 0, 10, 2))
        model.box((3, 14, 11), (13, 16, 13), rail, over.copy(0, 8, 10, 2), rail.copy(0, 0, 10, 2))
        model.box((3, 14, 5), (5, 16, 11), rail.copy(2, 0, 6, 2), over.copy(0, 2, 2, 6), rail.copy(0, 0, 2, 2))
        model.box((11, 14, 5), (13, 16, 11), rail.copy(2, 0, 6, 2), over.copy(8, 2, 2, 6), rail.copy(0, 0, 2, 2))
        racked = sheet.model(f'racked_{full}')
        for element in model.elements:
            racked.elements.append({**element, **{end: [1.6 + 0.8 * element[end][0], 2 + 0.8 * element[end][1], 1.6 + 0.8 * element[end][2]] for end in ('from', 'to')}})
    sheet.show('canister', 'canister_0')
    sheet.write()
    variants('vacuum_canister', {f'facing={side},fill={full}': (f'canister_{full}', {'y': 90 * i} if i else {})
                          for i, side in enumerate(SIDES) for full in range(FULL + 1)})

    def shown(full):
        return {'type': 'minecraft:model', 'model': f'{ID}:block/vacuum_canister/canister_{full}'}
    write('items/vacuum_canister.json', {'model': {
        'type': 'minecraft:range_dispatch', 'property': f'{ID}:canister_fill', 'fallback': shown(0), 'entries': [
            {'threshold': round((full - 0.5) / FULL, 4), 'model': shown(full)} for full in range(1, FULL + 1)]}})


def canister_rack():
    """A floor and a roof on four steel posts, each with an opening for a line."""
    sheet = Sheet('canister_rack')
    model = sheet.model('rack')
    post = Pic(2, 13, STEEL, 4, round=False, seed=2)
    for y in range(13):
        post.tone(0, y, 2).tone(1, y, -1)
    seat = lid(16, STEEL, False, 0).rect(2, 2, 14, 14, IRON[1]).paste(lid(10, IRON, False, 0), 3, 3)
    under = Pic(16, 16, IRON, 4, round=False, seed=8).edge(IRON, 2, -2).paste(mouth(6, 2, STEEL), 5, 5)
    model.square(0, 0, 2, trim(16, 2, STEEL), seat, lid(16, IRON, True, 0).paste(mouth(8, 4, STEEL), 4, 4))
    model.square(0, 14.8, 16, trim(16, 2, STEEL), lid(16, STEEL, True, 0).rect(2, 2, 14, 14, IRON[2]).paste(mouth(8, 4, STEEL), 4, 4), under)
    for x in (0, 14):
        for z in (0, 14):
            model.box((x, 2, z), (x + 2, 14.8, z + 2), post)
    sheet.write()
    parts = [{'apply': {'model': f'{ID}:block/canister_rack/rack'}}]
    for i, side in enumerate(SIDES):
        for full in range(FULL + 1):
            parts.append({'when': {'canister': 'true', 'facing': side, 'fill': str(full)},
                          'apply': {'model': f'{ID}:block/vacuum_canister/racked_{full}', **({'y': 90 * i} if i else {})}})
    write('blockstates/canister_rack.json', {'multipart': parts})
    item('canister_rack', 'canister_rack/rack')


HOOD_RESTS, LEATHER_ENDS = 22, 29
"""How high the hood's lip is when it is up, and where the leather above it ends in the head, as CanisterPumpParts has them."""


def canister_pump():
    """An open iron frame two blocks tall: a steel seat for a canister, a ribbed back, and a hollow head that a steel hood on a leather hose
    drops out of. Lines join its back and the top of its head."""
    sheet = Sheet('canister_pump')
    front = Pic(16, 23, IRON, 4, round=False, seed=11)
    front.rect(2, 0, 3, 23, IRON[1]).rect(13, 0, 14, 23, IRON[6])
    back = Pic(16, 23, IRON, 4, round=False, seed=12).edge(IRON, 2, -2)
    for x in (5, 10):
        for y in range(1, 22):
            for panel in (front, back):
                panel.tone(x - 1, y, 5).tone(x, y, 2).tone(x + 1, y, -4)
    back.paste(mouth(8, 4, STEEL), 4, 13)
    for panel in (front, back):
        for y in range(23):
            panel.tone(0, y, 2, STEEL, 4).tone(1, y, -1, STEEL, 4).tone(14, y, 1, STEEL, 4).tone(15, y, -2, STEEL, 4)
    side = Pic(2, 23, STEEL, 4, round=False, seed=13)
    wall = Pic(16, 7, IRON, 3, round=False, seed=14).ribs(4, 2, 6)
    wall.hoop(0, STEEL, bolts=6, start=2).rect(0, 6, 16, 7, BLACK)
    foot, floor = trim(16, 3, STEEL), lid(16, IRON, True, 0)
    seat = Pic(12, 12, STEEL, 4, round=False, seed=3).edge(STEEL, 2, -2).rect(2, 2, 10, 10, IRON[1])
    under, dark, end = Pic(16, 2, STEEL, 3, round=False), Pic(16, 7, IRON, 1, round=False), wall.copy(14, 0, 2, 7)
    start, along = wall.copy(0, 0, 2, 7), wall.copy(2, 0, 13, 7)
    over, inside = lid(16, IRON, True, 3).paste(mouth(8, 4, STEEL), 4, 4), Pic(14, 14).rect(0, 0, 14, 14, BLACK)

    def lower(model):
        model.square(0, 0, 2.5, foot, floor, floor)
        model.square(2, 2.5, 3.5, Pic(12, 1, STEEL, 5, round=False), seat)
        return model.box((0, 2.5, 14.1), (16, 16, 16), None, None, None, north=front.copy(0, 9, 16, 14), south=back.copy(0, 9, 16, 14),
                         east=side.copy(0, 9, 2, 14), west=side.copy(0, 9, 2, 14))

    def upper(model, y):
        model.box((0, y, 14.1), (16, y + 9, 16), None, None, None, north=front.copy(0, 0, 16, 9), south=back.copy(0, 0, 16, 9),
                  east=side.copy(0, 0, 2, 9), west=side.copy(0, 0, 2, 9))
        low, high = y + 9, y + 15.99
        model.box((0, low, 0), (16, high, 1.5), None, None, under, north=wall, south=dark, east=end, west=start)
        model.box((0, low, 14.5), (16, high, 16), None, None, under, south=wall, north=dark, east=start, west=end)
        model.box((0, low, 1.5), (1.5, high, 14.5), None, None, under.turned(), west=along, east=dark)
        model.box((14.5, low, 1.5), (16, high, 14.5), None, None, under.turned(), east=along, west=dark)
        return model.square(0, y + 15, y + 16, None, over).square(1, y + 13, y + 14, None, None, inside)

    ring, lip = Pic(12, 5, STEEL, 4, round=False, seed=15).edge(STEEL, 2, -1), Pic(12, 1, LEATHER, 2, round=False)
    for x in range(12):
        ring.put(x, 4, LEATHER[2]).put(x, 3, LEATHER[4 + Pic.bend(x, 12)])
    for x in range(2, 12, 4):
        ring.put(x, 1, STEEL[7]).put(x, 2, STEEL[1])
    shade, crown, within = Pic(12, 5, IRON, 1, round=False), lid(12, STEEL, False, 0), Pic(12, 12).rect(0, 0, 12, 12, BLACK)

    def hood(model, y):
        model.box((2, y, 2), (14, y + 5, 3), None, None, lip, north=ring, south=shade, east=ring.copy(11, 0, 1, 5), west=ring.copy(0, 0, 1, 5))
        model.box((2, y, 13), (14, y + 5, 14), None, None, lip, south=ring, north=shade, east=ring.copy(0, 0, 1, 5), west=ring.copy(11, 0, 1, 5))
        model.box((2, y, 3), (3, y + 5, 13), None, None, lip.turned(), west=ring.copy(1, 0, 10, 5), east=shade)
        model.box((13, y, 3), (14, y + 5, 13), None, None, lip.turned(), east=ring.copy(1, 0, 10, 5), west=shade)
        return model.square(2, y + 4.9, y + 5, None, crown, within)

    # Folds only painted on: the renderer squeezes it, so it is taller here than it ever shows
    folds = Pic(10, 16, LEATHER, 3, round=False, seed=5)
    for y in range(16):
        for x in range(10):
            folds.tone(x, y, (1, 1, -1, -3)[y % 4] + Pic.bend(x, 10))
    lower(sheet.model('lower'))
    upper(sheet.model('upper'), 0)
    hood(sheet.model('hood'), 0)
    sheet.model('leather').square(3, 0, 16, folds, Pic(10, 10, LEATHER, 2, round=False), Pic(10, 10, LEATHER, 2, round=False))
    whole = hood(upper(lower(sheet.model('item')), 16), HOOD_RESTS)
    whole.square(3, HOOD_RESTS + 5, LEATHER_ENDS, folds.copy(0, 0, 10, 2))
    whole.display = {
        **in_slot(0.4, -2.8),
        'ground': {'translation': [0, 1.5, 0], 'scale': [0.2, 0.2, 0.2]},
        'fixed': {'translation': [0, -3.2, 0], 'scale': [0.4, 0.4, 0.4]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1, -1], 'scale': [0.28, 0.28, 0.28]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1.5, 0], 'scale': [0.3, 0.3, 0.3]},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1.5, 0], 'scale': [0.3, 0.3, 0.3]}}
    sheet.show('pump', 'lower', ('upper', 16))
    sheet.show('hood', 'hood')
    sheet.show('leather', 'leather')
    sheet.write()
    variants('canister_pump', {f'facing={side},half={half}': (half, {'y': 90 * i} if i else {}) for i, side in enumerate(SIDES) for half in ('lower', 'upper')})
    item('canister_pump', 'canister_pump/item')


def upside_down(pic):
    out = pic.copy()
    out.rows = out.rows[::-1]
    return out


def laid(model, way, low, high, out=None, into=None, wheel=None, base=None, side=None, dials=None):
    """A box of the regulator, given as it lies: its output to the north and its wheel on top. Also as it stands, output up
    ("rising") or down ("sinking") and its wheel to the north. Dials stay upright however it is turned."""
    (x0, y0, z0), (x1, y1, z1) = low, high
    if way == 'lying':
        return model.box(low, high, None, wheel, base, north=out, south=into, east=dials or side, west=dials or side)
    ends = (into, out) if way == 'rising' else (out, into)
    a, b = (16 - z1, 16 - z0) if way == 'rising' else (z0, z1)
    side = dials or side and side.turned()
    return model.box((x0, a, 16 - y1), (x1, b, 16 - y0), None, ends[1], ends[0] and upside_down(ends[0]), north=wheel, south=base, east=side, west=side)


def handwheel(out):
    """A lacquered wheel on a steel hub, two pixels thick, on top of the block."""
    rim, edge = Pic(7, 2, LACQUER, 4, round=False), Pic(7, 2, LACQUER, 3, round=False)
    for x in range(7):
        rim.tone(x, 1, -1)
        edge.tone(x, 0, 1).tone(x, 1, -2)
    for i in range(8):
        hair = 0.01 * (i % 2)
        out.box((4.7, 14 + hair, 0), (11.3, 16 - hair, 2), edge, rim, rim, turn=45 * i if i < 5 else 45 * i - 360)
    spoke, flank = Pic(12, 2, LACQUER, 4, round=False), Pic(12, 1, LACQUER, 2, round=False)
    for x in range(12):
        spoke.tone(x, 1, -2)
    for turn in (0, 90):
        out.box((2, 14.5 + turn / 9000, 7), (14, 15.5 - turn / 9000, 9), flank, spoke, spoke, turn=turn)
    nut = lid(4, STEEL, bolts=False).rect(1, 1, 3, 3, STEEL[2])
    return out.square(6, 14.02, 15.98, trim(4, 2, STEEL), nut, nut)


DIAL_AT = 6.5
"""How high the middle of the regulator's gauges is as it lies, as VacuumRegulatorParts has it."""


def regulator():
    """An iron housing in the line with a steel plate at its output, a big gauge on both sides and a handwheel on top."""
    sheet = Sheet('vacuum_regulator')
    side = Pic(12, 13, IRON, 5, round=False, seed=4).edge()
    for x in (1, 10):
        for y in (2, 6, 10):
            side.bolt(x, y, STEEL)
    top, base = Pic(14, 12, IRON, 5, round=False, seed=7).edge(), Pic(14, 12, IRON, 4, round=False, seed=8).edge().inset(2).corners(1)
    end = Pic(14, 13, IRON, 5, round=False, seed=9).edge().corners(1)
    inlet, collar = mouth(8, 4, STEEL), trim(8, 2, STEEL)
    plate = Pic(16, 14, STEEL, 4, round=False, seed=10).edge(STEEL).corners(1, STEEL).paste(mouth(8, 4, IRON), 4, 2)
    behind = Pic(16, 14, STEEL, 3, round=False, seed=10).edge(STEEL)
    face, over, rim = dial(12), Pic(16, 12, STEEL, 3, round=False), Pic(16, 12, STEEL, 5, round=False)
    low, high = DIAL_AT - 6 + 0.02, DIAL_AT + 6 - 0.02
    for way in ('lying', 'rising', 'sinking'):
        out = sheet.model(way)
        laid(out, way, (1, 0, 2), (15, 13, 14), None, end, top, base, side)
        laid(out, way, (4, 4, 14), (12, 12, 16), None, inlet, collar, collar, collar.turned())
        laid(out, way, (0, 0, 0), (16, 14, 2), plate, behind, trim(16, 2, STEEL), trim(16, 2, STEEL), trim(2, 14, STEEL))
        laid(out, way, (0, low, 2 + 0.02), (16, high, 14 - 0.02), over, over, rim, rim, None, face)
        laid(out, way, (6.5, 13, 6.5), (9.5, 14, 9.5), *[Pic(3, 1, STEEL, 3, round=False)] * 2, None, None, Pic(3, 1, STEEL, 3, round=False))
    handwheel(sheet.model('wheel'))
    mark = Pic(2, 2).rect(0, 0, 2, 2, SOOT)
    sheet.model('mark').box((7, 12, -0.03), (9, 14, -0.03), north=mark)
    rest = sheet.model('rest')
    pic, at, to = hand(12)
    for quarter in (1, 3):
        one = Model()
        one.pictures = sheet.pictures
        one.box((at[0], at[1] + DIAL_AT - 8, -0.06), (to[0], to[1] + DIAL_AT - 8, -0.06), turn=-120, axis='z', middle=(8, DIAL_AT, 0), north=pic)
        one.box((7, DIAL_AT + 4, -0.03), (9, DIAL_AT + 6, -0.03), turn=120, axis='z', middle=(8, DIAL_AT, 0), north=mark)
        rest.elements += [turned(element, quarter) for element in one.elements]
    sheet.show('regulator', 'lying')
    sheet.show('wheel', 'wheel')
    sheet.show('mark', 'mark')
    sheet.show('needle', 'rest', again=True)
    sheet.write()
    states = {}
    for i, looks in enumerate(SIDES):
        turn = {'y': 90 * i} if i else {}
        states[f'facing={looks}'] = ('lying', turn)
        states[f'facing=up,wheel={looks}'] = ('rising', turn)
        states[f'facing=down,wheel={looks}'] = ('sinking', turn)
    variants('vacuum_regulator', states)
    item('vacuum_regulator', 'vacuum_regulator/lying', 'vacuum_regulator/wheel', 'vacuum_regulator/rest')


FAN = [0xEAD4AD, 0xFFF1CF, 0xFFF1CF, 0xF3DEB9, 0xE9BB8F, 0xE56855, 0xC72D42]
"""The Vacuum Gauge's dial from 0 to 10. No blue, so that it stands out from the ice on a line."""
PIVOT, RESTS = 5.75, 10
"""Where its needle turns, from the bottom and from the right of the dial, and how it points at 0, as VacuumGaugeParts has it."""


def fan():
    """A dial like that of Create's gauges: colours in a quarter circle round a needle that turns in its corner."""
    out = Pic(8, 8).rect(0, 0, 8, 8, 0x1B1A22).rect(1, 1, 7, 7, 0x24232C)
    for y in range(6):
        for x in range(6):
            left, up = 5.5 - x, 5.5 - y
            if max(left, up) > 2:
                out.put(1 + x, 1 + y, FAN[int(math.degrees(math.atan2(up, left)) / 90 * len(FAN))])
    return out


def vacuum_gauge():
    """In the shape of Create's gauges: a housing on a plate, the line right through it from north to south, and a dial on every side that
    shows. "wall" is the same with its plate on the west side. The dial and its needle are those of the east side."""
    sheet = Sheet('vacuum_gauge')
    plate, long, short = lid(16, STEEL, bolts=False).copy(1, 0, 14, 16), trim(16, 2, STEEL), trim(14, 2, STEEL)
    side = Pic(14, 12, IRON, 5, round=False, seed=4).edge().corners(0, STEEL)
    top = Pic(12, 14, IRON, 5, round=False, seed=7).edge().inset(2).corners(0, STEEL)
    end = Pic(12, 12, IRON, 5, round=False, seed=9).edge().corners(0, STEEL)
    pipe, stub = mouth(8, 4, STEEL), trim(8, 1, STEEL)
    face, frame = fan(), Pic(10, 10, STEEL, 4, round=False, seed=2).edge(STEEL)
    lit, rim, dark = (Pic(2, 10, STEEL, tone, round=False) for tone in (6, 3, 2))
    knob, ink = Pic(1, 1).rect(0, 0, 1, 1, STEEL[5]), Pic(5, 1).rect(0, 0, 5, 1, SOOT)

    def pipes(model):
        for z in (0, 15):
            model.box((4, 4, z), (12, 12, z + 1), None, stub, stub, north=pipe, south=pipe, east=stub.turned(), west=stub.turned())
        return model

    body = sheet.model('body')
    body.box((1, 0, 0), (15, 2, 16), None, plate, plate, north=short, south=short, east=long, west=long)
    pipes(body.box((2, 2, 1), (14, 14, 15), None, top, None, north=end, south=end, east=side, west=side))
    wall = sheet.model('wall')
    wall.box((0, 1, 0), (2, 15, 16), None, long.turned(), long.turned(), north=short.turned(), south=short.turned(), east=plate.turned(), west=plate.turned())
    pipes(wall.box((2, 2, 1), (14, 14, 15), None, side.turned(), side.turned(), north=end, south=end, east=top.turned()))
    head = sheet.model('head')
    head.box((14, 3, 3), (16, 13, 13), None, lit, dark, north=rim, south=rim, east=frame)
    head.box((16.05, 4, 4), (16.05, 12, 12), east=face)
    head.box((15.5, PIVOT - 0.55, PIVOT - 0.55), (16.6, PIVOT + 0.55, PIVOT + 0.55), knob, knob, knob)
    needle, resting = sheet.model('needle'), Model()
    resting.pictures = needle.pictures
    for model, turn in ((needle, 0), (resting, -RESTS)):
        model.box((15.75, PIVOT - 0.5, PIVOT), (16.45, PIVOT + 0.5, PIVOT + 5), None, ink.turned(), ink.turned(), turn, 'x', (16, PIVOT, PIVOT), east=ink, west=ink)
    whole = sheet.model('item')
    whole.elements += body.elements + [turned(element, quarter) for quarter in (0, 2) for element in head.elements + resting.elements]
    sheet.show('gauge', 'body', 'head', on=('body', 'head'))
    sheet.show('on a wall', 'wall', again=True)
    sheet.show('needle', 'needle')
    sheet.write()
    parts = []
    walls = {('east', 'false'): {}, ('north', 'false'): {'x': 90, 'y': 270}, ('south', 'false'): {'x': 90, 'y': 90}, ('west', 'false'): {'y': 180},
             ('east', 'true'): {'x': 90}, ('west', 'true'): {'x': 90, 'y': 180}, ('north', 'true'): {'y': 270}, ('south', 'true'): {'y': 90}}
    def apply(when, model, turn):
        parts.append({'when': when, 'apply': {'model': f'{ID}:block/vacuum_gauge/{model}', **turn}})

    for along, way in (('false', {}), ('true', {'y': 90})):
        apply({'facing': 'up', 'axis_along_first': along}, 'body', way)
        apply({'facing': 'down', 'axis_along_first': along}, 'body', {'x': 180, **way})
    for (looks, along), turn in walls.items():
        apply({'facing': looks, 'axis_along_first': along}, 'wall', turn)
    for i, looks in enumerate(('east', 'south', 'west', 'north')):
        apply({'OR': [{'facing': looks}, {'facing': 'up|down', 'axis_along_first': ('false', 'true')[i % 2]}]}, 'head', {'y': 90 * i} if i else {})
    write('blockstates/vacuum_gauge.json', {'multipart': parts})
    item('vacuum_gauge', 'vacuum_gauge/item')


def relief(rows, wear=(), rivets=()):
    """A picture 16 wide from how high each spot stands: a digit is iron that high, a letter steel, "#" a hole and "." nothing. Lit
    from the top left. wear: where it is worn lighter or darker (x, y, wide, tones); rivets: (x, y)."""
    high = [[None if mark in '#.' else int(mark) if mark.isdigit() else 'abc'.index(mark) for mark in row] for row in rows]
    around = min(h for row in high for h in row if h is not None) - 1
    out = Pic(16, 16)

    def at(x, y):
        spot = high[y][x] if 0 <= x < 16 and 0 <= y < 16 else None
        return around if spot is None else spot

    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            if mark == '#':
                out.put(x, y, 0x08080A if rows[y - 1][x] != '#' else HOLE)
            if mark in '#.':
                continue
            h, up, left, down, right = high[y][x], at(x, y - 1), at(x - 1, y), at(x, y + 1), at(x + 1, y)
            tone = (h - 1) * 0.5 if mark.isdigit() else 0
            tone += 3 if up < h else -2 if up > h else 0
            tone += -1 if left > h else 1 if left < h <= up else 0
            tone -= (2 if down < h else 1 if right < h else 0) if up >= h else 0
            tone += sum(by for wx, wy, wide, by in wear if wy == y and wx <= x < wx + wide)
            ramp = IRON if mark.isdigit() else STEEL
            out.put(x, y, ramp[max(0, min(len(ramp) - 1, int(MIDDLE[id(ramp)] + tone)))])
    for x, y in rivets:
        out.put(x, y, STEEL[7]).put(x, y + 1, IRON[1])
    return out


LYING = {'north': ('up', 180), 'up': ('south', 0), 'south': ('down', 0), 'down': ('north', 180), 'east': ('east', 270), 'west': ('west', 90)}
"""Where each side of what lies with its front to the north goes when that points up, and how far its picture turns with it."""
ACROSS = {'up': lambda a, back: (a, back), 'down': lambda a, back: (a, 15 - back), 'west': lambda a, back: (back, a), 'east': lambda a, back: (15 - back, a)}
"""Where on the picture of a side of the lying Intake a spot is, so far across and so far back from the mouth."""


def lying(model, low, high, stands, **faces):
    """A box of the Intake as it lies, its mouth to the north, cut out of a picture 16 wide for each face; stands: turned so that the
    mouth is up, as the blockstates need it."""
    (x0, y0, z0), (x1, y1, z1) = low, high
    spots = {'north': (16 - x1, 16 - y1, x1 - x0, y1 - y0), 'south': (x0, 16 - y1, x1 - x0, y1 - y0), 'west': (z0, 16 - y1, z1 - z0, y1 - y0),
             'east': (16 - z1, 16 - y1, z1 - z0, y1 - y0), 'up': (x0, z0, x1 - x0, z1 - z0), 'down': (x0, 16 - z1, x1 - x0, z1 - z0)}
    cut = {}
    for side, pic in faces.items():
        x, y, w, h = spots[side]
        cut[side] = model.face(pic.copy(int(x), int(y), math.ceil(w), math.ceil(h)), w, h)
    if stands:
        low, high = (x0, 16 - z1, y0), (x1, 16 - z0, y1)
        cut = {LYING[side][0]: dict(face, turned=LYING[side][1]) for side, face in cut.items()}
    model.elements.append({'from': list(low), 'to': list(high), 'faces': cut})


def intake():
    """The Shutter: a black iron box whose mouth two steel flaps shut. It has no wall where another Intake joins it."""
    sheet = Sheet('intake')
    side = ['2' * 16] * 2 + ['1' * 16] * 2 + ['1111cccccccc1111'] + ['1111c######c1111'] * 6 + ['1111cccccccc1111'] + ['1' * 16] * 2 + ['2' * 16] * 2
    worn = {'up': [(2, 3, 4, 1), (9, 12, 5, 1), (6, 13, 3, -1), (1, 9, 2, -1), (13, 6, 3, 1), (12, 3, 2, -1)],
            'west': [(2, 2, 3, 1), (11, 3, 3, -1), (2, 13, 3, -1), (11, 13, 2, 1)]}
    outside, inside = {}, {}
    for way, across in ACROSS.items():
        rows, deep = [[None] * 16 for _ in range(16)], Pic(16, 16)
        for back in range(16):
            for a in range(16):
                x, y = across(a, back)
                rows[y][x] = side[back][a]
                deep.put(x, y, IRON[max(0, 5 - back) if back < 4 else 2 if back == 4 else 1 if back < 8 else 0])
        outside[way] = relief(rows, worn['up' if way in ('up', 'down') else 'west'], [across(a, back) for a in (3, 4, 11, 12) for back in (0, 14)])
        inside[way] = deep
    rim = relief(['1' * 16] * 2 + ['11' + '.' * 12 + '11'] * 12 + ['1' * 16] * 2)
    for a in (3, 11):
        for b in (0, 14):
            for i, tone in enumerate((7, 6, 3, 2)):
                rim.put(a + i % 2, b + i // 2, STEEL[tone])
            for i, tone in enumerate((7, 5, 4, 2)):
                rim.put(b + i % 2, a + i // 2, STEEL[tone])
    bars, black = Pic(16, 16), Pic(16, 16).rect(0, 0, 16, 16, 0x08080A)
    for x in range(-1, 16, 4):
        bars.rect(x, 0, x + 1, 16, IRON[4]).rect(x + 1, 0, x + 2, 16, IRON[2])
    grate = relief(['2' * 16] * 2 + ['22' + '1' * 12 + '22', '221' + '3' * 10 + '122'] + ['2213' + '#' * 8 + '3122'] * 8 + ['221' + '3' * 10 + '122', '22' + '1' * 12 + '22']
                   + ['2' * 16] * 2, [(4, 2, 5, 1), (7, 13, 4, -1)], [(x, y) for x in (1, 14) for y in (1, 13)])

    def band(tones):
        out = Pic(16, len(tones))
        for y, tone in enumerate(tones):
            out.rect(0, y, 16, y + 1, STEEL[tone])
        return out
    front, behind, lip = band((2, 5, 1, 7, 6, 5, 4, 0, 7, 6, 5, 4, 3, 1, 5, 2)), band((2, 2, 3, 2, 2, 3, 2, 1, 3, 2, 3, 2, 2, 3, 2, 2)), band((7, 6, 4, 3) * 4)
    for x in (3, 11):
        for y, light, dark in ((4, 7, 2), (5, 6, 2), (6, 6, 1), (9, 7, 3), (10, 7, 2), (11, 6, 2), (12, 6, 1)):
            front.put(x, y, STEEL[light]).put(x + 1, y, STEEL[dark])
    for x, y, wide, tone in ((5, 5, 2, 5), (9, 6, 2, 3), (14, 6, 2, 3), (5, 10, 1, 5), (9, 11, 2, 3), (0, 10, 2, 5)):
        front.rect(x, y, x + wide, y + 1, STEEL[tone])

    walls = {'upper': ('up', 'down', (2, 14, 0), (14, 16, 16)), 'lower': ('down', 'up', (2, 0, 0), (14, 2, 16)),
             'left': ('east', 'west', (14, 2, 0), (16, 14, 16)), 'right': ('west', 'east', (0, 2, 0), (2, 14, 16))}

    def core(model, stands):
        lying(model, (0, 0, 13), (16, 16, 16), stands, north=black, south=grate)
        lying(model, (0, 0, 11), (16, 16, 11), stands, north=bars)

    def wall(model, name, stands):
        out, back, low, high = walls[name]
        lying(model, low, high, stands, north=rim, south=grate, **{out: outside[out], back: inside[back]})

    def corner(model, high, wide, stands):
        (one, one_in, (_, y0, _), (_, y1, _)), (other, other_in, (x0, _, _), (x1, _, _)) = walls[high], walls[wide]
        lying(model, (x0, y0, 0), (x1, y1, 16), stands, north=rim, south=grate,
              **{one: outside[one], one_in: inside[one_in], other: outside[other], other_in: inside[other_in]})

    def flap(model, upper, reach, stands):
        lying(model, (0, 8 if upper else 8 - reach, 2), (16, 8 + reach if upper else 8, 3.5), stands, north=front, south=behind, up=lip, down=lip)

    corners = [(high, wide) for high in ('upper', 'lower') for wide in ('left', 'right')]
    core(sheet.model('core'), True)
    for name in walls:
        wall(sheet.model(name), name, True)
    for high, wide in corners:
        corner(sheet.model(f'{high}_{wide}'), high, wide, True)
    still = list(sheet.models)
    for name in still:
        sheet.models[name].culled = True
    for tall, reach in (('', 6), ('_tall', 8)):
        for upper in (True, False):
            flap(sheet.model(f'flap_{"upper" if upper else "lower"}{tall}'), upper, reach, True)
    whole = sheet.model('item')
    core(whole, False)
    for name in walls:
        wall(whole, name, False)
    for high, wide in corners:
        corner(whole, high, wide, False)
    for upper in (True, False):
        flap(whole, upper, 6, False)
    sheet.show('intake', *still)
    sheet.show('flaps', 'flap_upper_tall', 'flap_lower_tall')
    sheet.write()

    parts = []
    for facing, turn in UPRIGHT.items():
        when = {'facing': facing}

        def part(name, asks):
            parts.append({'when': asks, 'apply': {'model': f'{ID}:block/intake/{name}', **turn}})
        part('core', when)
        for name in walls:
            part(name, {**when, name: 'false'})
        for high, wide in corners:
            part(f'{high}_{wide}', {'OR': [{**when, high: 'false'}, {**when, wide: 'false'}]})
    write('blockstates/intake.json', {'multipart': parts})
    item('intake', 'intake/item')


if __name__ == '__main__':
    for make in (gauges, lung, condenser, chamber, cloning, tank, icicles, pump, line, cables, void_tap, engine, destabilizer, canister, canister_pump, canister_rack, regulator, vacuum_gauge, intake):
        make()
