"""The shape and the iron the pressure machines share: eight-sided iron vessels with steel rims, bolts and round gauges.

Shapes are lists of block model elements round an axis, 'y' (standing) or 'z' (lying, its front to the north); a is how far
a side is from the axis. Every texture they use but the gauges' faces (pressure_gauge.png) is in two sheets of 32x32, pressure_iron.png and
pressure_glass.png, whose parts REGIONS and GLASS name. Repainting one repaints every machine.
"""
import json
import math
import os
import sys
from collections import namedtuple

from png_write import png, hexc
from pressure_look import FROST, HIGH, angle, mix, noise, rgb, turned

ID = 'create_elsewhere'
ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources', 'assets', ID)
EIGHTH = math.tan(math.radians(22.5))

IRON = [0x232327, 0x2B2B2E, 0x353438, 0x3F3E42, 0x494848, 0x4F4F4F, 0x595858, 0x676161, 0x757171, 0x8D8B8B, 0x989797]
STEEL = [0x3B3A3F, 0x4E4E54, 0x66676D, 0x81858B, 0x9FA5AB, 0xBEC5CB, 0xDCE2E6]
DARK = [0x121214, 0x161618, 0x1C1C1F, 0x232326, 0x2B2B2F]
COPPER = [0x5B2924, 0x793B2B, 0x904931, 0xA75A40, 0xC26B4C, 0xD67B5B, 0xE3826C, 0xFFC191]
CREAM, CREAM_SHADE, RED, NEEDLE = 0xEEE4CE, 0xCFC3AC, 0xA93F4B, 0xB8343F
CLEAR = (0, 0, 0, 0)

SHEET = 'pressure_iron'
Region = namedtuple('Region', 'x y width height')
REGIONS = {name: Region(*at) for name, at in {
    'shell': (0, 0, 8, 16), 'band': (8, 0, 8, 3), 'steel': (8, 3, 8, 3), 'steel_top': (8, 6, 8, 3), 'shoulder': (8, 9, 8, 3),
    'dark': (8, 12, 8, 4), 'rod': (16, 0, 4, 15), 'copper': (20, 0, 8, 3), 'copper_top': (20, 3, 8, 3), 'pipe': (20, 6, 4, 10),
    'bolt': (24, 6, 3, 3), 'copper_shell': (0, 16, 8, 16), 'plate': (16, 16, 16, 16), 'copper_rod': (24, 9, 3, 7),
    'seal': (8, 16, 8, 3), 'pipe_end': (8, 20, 6, 6), 'tooth': (28, 0, 3, 6), 'tooth_top': (28, 9, 3, 5)}.items()}
GLASS_SHEET = 'pressure_glass'
GLASS = {'pane': Region(0, 0, 8, 32), 'pane_top': Region(8, 0, 8, 8)}


def part(region, width=None, height=None, down=0):
    """A face spec: the middle width pixels of a region, height pixels from its row down."""
    x, y, w, h = GLASS[region] if region in GLASS else REGIONS[region]
    width, height = min(width or w, w), min(height or h, h - down)
    left = x + (w - width) / 2
    return {'uv': [left / 2, (y + down) / 2, (left + width) / 2, (y + down + height) / 2], 'texture': '#glass' if region in GLASS else '#iron'}


def about(element, degrees, axis='y', centre=(8, 8)):
    """An element turned about an upright (centre x, z) or a lying axis (centre x, y)."""
    degrees = degrees if degrees <= 180 else degrees - 360
    if not degrees:
        return element
    origin = [centre[0], 8, centre[1]] if axis == 'y' else [centre[0], centre[1], 8]
    return dict(element, rotation={'axis': axis, 'angle': degrees, 'origin': origin})


def span(axis, centre, across, near, far, low, high):
    """A box half across wide, from near to far beside the axis and from low to high along it."""
    x, o = centre
    if axis == 'y':
        return {'from': [x - across, low, o + near], 'to': [x + across, high, o + far]}
    return {'from': [x - across, o + near, low], 'to': [x + across, o + far, high]}


def flipped(face):
    u0, v0, u1, v1 = face['uv']
    return dict(face, uv=[u0, v1, u1, v0])


def tube(a, low, high, region, axis='y', centre=(8, 8), inward=False, down=0):
    """The eight sides of a tube; the region's rows run from its top (or front) to its bottom (or back)."""
    h = a * EIGHTH
    face = part(region, 2 * h, high - low, down)
    out = []
    for i in range(4):
        if axis == 'y':
            sides = {'north': face, 'south': face}
        else:
            sides = {'up': face, 'down': flipped(face)}
        if not inward:
            out.append(about(dict(span(axis, centre, h, -a, a, low, high), faces=sides), 45 * i, axis, centre))
            continue
        for at, side in ((a, 'north' if axis == 'y' else 'down'), (-a, 'south' if axis == 'y' else 'up')):
            out.append(about(dict(span(axis, centre, h, at, at, low, high), faces={side: sides[side]}), 45 * i, axis, centre))
    return out


def ring(inner, outer, at, region, axis='y', centre=(8, 8), back=False):
    """A flat ring that looks up (or to the front; back: the other way), its outer edge the region's first row. Every
    other piece lies a hair deeper, so that overlaps do not flicker."""
    h = outer * EIGHTH
    face = part(region, 2 * h, outer - inner)
    out = []
    for i in range(8):
        hair = 0.01 * (i % 2)
        if axis == 'y':
            z = at - hair if not back else at + hair
            element = dict(span(axis, centre, h, -outer, -inner, z, z), faces={'down': flipped(face)} if back else {'up': face})
        else:
            z = at + hair if not back else at - hair
            element = dict(span(axis, centre, h, inner, outer, z, z), faces={'south' if back else 'north': face})
        out.append(about(element, 45 * i, axis, centre))
    return out


def disc(a, at, region, axis='y', centre=(8, 8), back=False, down=0):
    """A flat eight-sided plate that looks up (or to the front; back: the other way)."""
    h = a * EIGHTH
    face = part(region, 2 * h, 2 * a, down)
    out = []
    for i in range(4):
        hair = 0.01 * i * (1 if (axis == 'y') == back else -1)
        side = ('down' if back else 'up') if axis == 'y' else ('south' if back else 'north')
        out.append(about(dict(span(axis, centre, h, -a, a, at + hair, at + hair), faces={side: face}), 45 * i, axis, centre))
    return out


def drum(a, low, high, side, top=None, bottom=None, inner=0, axis='y', centre=(8, 8), down=0):
    """A tube with its two ends: whole plates, or rings if inner says how wide what stands on them is. On a lying drum top
    is the front."""
    out = tube(a, low, high, side, axis, centre, down=down)
    ends = ((top, high, False), (bottom, low, True)) if axis == 'y' else ((top, low, False), (bottom, high, True))
    for region, at, back in ends:
        if region:
            out += ring(inner, a, at, region, axis, centre, back) if inner else disc(a, at, region, axis, centre, back)
    return out


def box(start, end, region, sides=('north', 'east', 'south', 'west', 'up', 'down'), degrees=0, **ends):
    """A box; faces take the region's middle, up and down can take another one."""
    size = [b - a for a, b in zip(start, end)]
    across = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}
    faces = {s: part(ends.get(s, region), size[across[s][0]], size[across[s][1]]) for s in sides}
    return about({'from': list(start), 'to': list(end), 'faces': faces}, degrees)


def bolts(a, at, axis='y', centre=(8, 8), height=0.6, count=8, start=0, size=1.2):
    """Bolt heads on a flat ring, a from the axis to their middle, one on each side."""
    out = []
    for i in range(count):
        low, high = (at, at + height) if axis == 'y' else (at - height, at)
        element = span(axis, centre, size / 2, -a - size / 2, -a + size / 2, low, high)
        sides = ('north', 'south', 'east', 'west') + (('up',) if axis == 'y' else ())
        if axis == 'z':
            sides = ('up', 'down', 'east', 'west', 'north')
        element['faces'] = {side: part('bolt', 1, 1, 1 if side not in ('up', 'north') or axis == 'y' and side == 'north' else 0)
                            for side in sides}
        out.append(about(element, start + i * 360 / count, axis, centre))
    return out


GAUGES = {'big': (4.5, 0.9, 7, (0, 0)), 'small': (3.4, 0.8, 6, (8, 0)), 'tiny': (2.7, 0.6, 5, (8, 6))}
"""How far a gauge's rim is from its middle, how wide that is, how wide the face is and where it is in the texture."""


def gauge(size, y, front, back):
    """A round gauge on the north side with its middle at y: a steel rim that reaches from front back into the machine,
    and the face just behind the rim."""
    outer, rim, wide, (u, v) = GAUGES[size]
    centre, half, inner = (8, y), wide / 2, outer - rim
    face = {'from': [8 - half, y - half, front + 0.5], 'to': [8 + half, y + half, front + 0.5],
            'faces': {'north': {'uv': [u, v, u + wide, v + wide], 'texture': '#gauge'}}}
    return tube(outer, front, back, 'steel', 'z', centre) + ring(inner, outer, front, 'steel_top', 'z', centre) \
        + tube(inner, front, front + 0.5, 'dark', 'z', centre, inward=True) + [face]


def needle(size, y, front, position=None):
    """The gauge's needle and the pin it turns on, pointing up unless position says where."""
    long, half = GAUGES[size][2] / 2 - 0.5, 0.4 if size == 'tiny' else 0.5
    hand = {'from': [8 - half, y - half, front + 0.35], 'to': [8 + half, y + long, front + 0.35],
            'faces': {'north': {'uv': [0, 9, 1, 12], 'texture': '#gauge'}}}
    pin = {'from': [8 - half, y - half, front + 0.3], 'to': [8 + half, y + half, front + 0.3],
           'faces': {'north': {'uv': [2, 9, 3, 10], 'texture': '#gauge'}}}
    if position is not None:
        hand['rotation'] = {'axis': 'z', 'angle': angle(position), 'origin': [8, y, front]}
    return [hand, pin]


def all_round(elements):
    """The elements of the north side on all four sides."""
    return [turned(element, quarter) for quarter in range(4) for element in elements]


COLUMNS = [-2, 0, 1, 1, 0, 0, -1, -2]


def shade(ramp, i):
    return hexc(ramp[max(0, min(len(ramp) - 1, int(i)))])


def column(x, width):
    """How much lighter or darker a column of a curved side is."""
    return COLUMNS[int((x + 0.5) * 8 / width)]


def region_pixel(name, x, y):
    grain = noise(x + len(name) * 7, y, 5) > 0.72
    if name == 'shell':
        return shade(IRON, 5 + column(x, 8) + grain - (y % 8 == 7) * 2 + (y % 8 == 0))
    if name == 'copper_shell':
        return shade(COPPER, 4 + column(x, 8) - (y % 8 == 7) + (grain and x > 3))
    if name == 'band':
        return shade(IRON, (8, 6, 3)[y] + (x in (3, 4)) - (x in (0, 7)) * 2)
    if name in ('steel', 'copper'):
        ramp, base = (STEEL, 5) if name == 'steel' else (COPPER, 5)
        return shade(ramp, base - y + (x in (2, 3) and y == 0) - (x in (0, 7)))
    if name == 'steel_top':
        return shade(STEEL, (6, 4, 3)[y] - (x in (0, 7)))
    if name == 'copper_top':
        return shade(COPPER, (6, 5, 4)[y] - (x in (0, 7)))
    if name == 'shoulder':
        return shade(IRON, (8, 6, 5)[y] - (x in (0, 7)) + grain)
    if name == 'dark':
        return shade(DARK, 3 - y)
    if name == 'seal':
        return shade(DARK, 4 - y + (x % 2))
    if name == 'rod':
        return shade(STEEL, (3, 5, 4, 2)[x] - (y == 15))
    if name == 'copper_rod':
        return shade(COPPER, (4, 6, 3)[x] - (y == 6))
    if name == 'pipe':
        return shade(IRON, (4, 8, 6, 3)[x] + (noise(x, y, 8) > 0.8))
    if name == 'bolt':
        return shade(STEEL, 5 - y * 2 - (x == 2))
    if name == 'pipe_end':
        r = max(abs(x - 2.5), abs(y - 2.5))
        return CLEAR if abs(x - 2.5) + abs(y - 2.5) > 4 else shade(IRON, 8 - (x + y > 5) * 3) if r > 2 else shade(DARK, 1 + (y < 2))
    if name == 'tooth':
        return shade(STEEL, (3, 4, 2)[x] - (y > 3))
    if name == 'tooth_top':
        arrow = x == 1 and y == 1 or y == 2
        return shade(IRON, 1) if arrow else shade(STEEL, 5)
    r = max(abs(x - 7.5), abs(y - 7.5))
    return shade(IRON, 7 if r > 7 else 3 if r > 6 else 5 + grain)


def sheet():
    rows = [[CLEAR] * 32 for _ in range(32)]
    for name, (x0, y0, w, h) in REGIONS.items():
        for y in range(h):
            for x in range(w):
                rows[y0 + y][x0 + x] = region_pixel(name, x, y)
    return rows


def glass_sheet():
    """Faint glass, brighter at a pane's edges, with a streak of light that breaks off here and there."""
    lit, clear = 0xD6EEF1, 0xA9CDD6
    rows = [[CLEAR] * 32 for _ in range(32)]
    for y in range(32):
        for x in range(8):
            alpha = {1: 70, 6: 50}.get(x, 26)
            if x == 3 and y % 16 in (3, 4, 5, 6, 8) or x == 4 and y % 16 in (10, 11):
                alpha = 120
            rows[y][x] = rgb(lit if alpha > 26 else clear) + (alpha,)
            if y < 8:
                rows[y][8 + x] = rgb(lit) + (44,)
    return rows


def dial(wide):
    """A gauge's face: cream, darker below where the needle never points, and red past -10 atm, where a vessel strains."""
    rows, half = [[CLEAR] * wide for _ in range(wide)], wide / 2
    for y in range(wide):
        for x in range(wide):
            dx, dy = x + 0.5 - half, y + 0.5 - half
            if abs(dx) + abs(dy) > half * 1.5:
                continue
            a = math.degrees(math.atan2(dx, -dy))
            colour = CREAM if abs(a) <= HIGH + 10 else CREAM_SHADE
            if HIGH + 5 < a < 175 and max(abs(dx), abs(dy)) > half - 2:
                colour = RED
            rows[y][x] = hexc(colour)
    return rows


def gauge_sheet():
    """16x16: the big face at 0,0, the small one at 8,0, the needle at 0,9 (1x3) and its pin at 2,9."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for _, _, wide, (u, v) in GAUGES.values():
        for y, row in enumerate(dial(wide)):
            rows[v + y][u:u + wide] = row
    for y in range(3):
        rows[9 + y][0] = hexc(NEEDLE)
    rows[9][2] = hexc(STEEL[1])
    return rows


def frosted(rows, amount=0.62, seed=5):
    """The sheet under frost, its dark holes left dark."""
    return [[px if px[3] == 0 or sum(px[:3]) < 100 else
             mix(px[:3], rgb(FROST[2 + (noise(x, y, seed) > 0.55)]), amount) + (px[3],) for x, px in enumerate(row)]
            for y, row in enumerate(rows)]


def save(name, rows, force):
    path = os.path.join(ASSETS, 'textures', 'block', name + '.png')
    if os.path.exists(path) and not force:
        print('kept', name)
        return
    png(path, rows)
    print('wrote', name)


def save_shared(force):
    save(SHEET, sheet(), force)
    save(SHEET + '_frosted', frosted(sheet()), force)
    save(GLASS_SHEET, glass_sheet(), force)
    save('pressure_gauge', gauge_sheet(), force)


def rounded(value):
    if isinstance(value, dict):
        return {k: rounded(v) for k, v in value.items()}
    if isinstance(value, (list, tuple)):
        return [rounded(v) for v in value]
    return round(value, 3) if isinstance(value, float) else value


def write_model(name, elements, parent='minecraft:block/block', **textures):
    """models/block/<name>.json, an element a line."""
    textures = {'iron': f'{ID}:block/{SHEET}', 'glass': f'{ID}:block/{GLASS_SHEET}', 'gauge': f'{ID}:block/pressure_gauge', **textures}
    used = {face['texture'][1:] for element in elements for face in element['faces'].values()}
    head = {'textures': {'particle': 'create:block/industrial_iron_block', **{key: textures[key] for key in sorted(used)}}}
    if parent:
        head = {'parent': parent, **head}
    path = os.path.join(ASSETS, 'models', 'block', name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(json.dumps(head, indent=2)[:-2] + ',\n  "elements": [\n    ')
        f.write(',\n    '.join(json.dumps(rounded(element)) for element in elements) + '\n  ]\n}\n')


if __name__ == '__main__':
    save_shared('--force' in sys.argv)
