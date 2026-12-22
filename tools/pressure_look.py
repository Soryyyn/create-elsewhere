"""How pressure shows: a gauge on the blocks that hold it, frost on the pipes and pump that move it, never a fluid.

- frosted(): a texture with frost risen from the bottom, like the frost on a cold gas bottle; pipes wear it while
  pressure moves through them.
- cracked(): a texture with vanilla's block-breaking cracks drawn in, for a vessel about to give.
- gauge_texture(): pressure_gauge.png, a round dial in an industrial iron case: a cream face whose red needle sweeps
  from 0 atm at the lower left to -10 at the lower right, and a red wedge past -10 for a vessel that strains.
- gauges(): the elements of a gauge on each side, its needle at one of POSITIONS + 1 steps, for a block model."""
import math

GAUGE = 'pressure_gauge'
FROST = [0x9DB6D4, 0xBDD2E8, 0xDCE8F4, 0xF4F9FF]
CRACK = 0x2A2A31
CREAM, CREAM_SHADE, RED = 0xEEE4CE, 0xCFC3AC, 0xA93F4B
NEEDLE = 0xB8343F
POSITIONS = 10
LOW, HIGH, STRAINED = -120, 120, 150
BOX = (3, 3, 13, 13)


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def noise(x, y, seed):
    h = (x * 374761393 + y * 668265263 + seed * 2246822519) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 0xFFFF


def frosted(rows, fill, seed=1):
    """rows with frost from the bottom up to fill (0 to 1) of their height."""
    h, w = len(rows), len(rows[0])
    if fill <= 0:
        return [list(row) for row in rows]
    out = []
    for y, row in enumerate(rows):
        line = []
        for x, px in enumerate(row):
            edge = fill * h + (noise(x, 0, seed) - 0.5) * 3
            depth = edge - (h - y - 0.5)
            speck = fill >= 1 or (depth > -2 and noise(x, y, seed + 7) < 0.25)
            if depth <= 0 and not speck:
                line.append(tuple(px))
                continue
            shade = FROST[min(3, int(noise(x, y, seed + 3) * 2 + (2 if depth > 2 else 1)))]
            if px[3] == 0:
                line.append(rgb(shade) + (255,))
            else:
                line.append(mix(px[:3], rgb(shade), 0.8 if depth > 1 else 0.55) + (px[3],))
        out.append(line)
    return out


def cracked(rows, cracks, glass):
    """rows with the dark lines of cracks where glass(x, y) says there is glass."""
    return [[rgb(CRACK) + (255,) if cracks[y][x][3] > 128 and cracks[y][x][0] < 100 and glass(x, y) else tuple(px)
             for x, px in enumerate(row)]
            for y, row in enumerate(rows)]


def gauge_texture(iron):
    """A 16x16 texture: the gauge's front at 0,0 (10x10), its edge at 0,12 (10x1), its needle at 12,0 (1x4).
    iron is the industrial iron ramp, darkest first."""
    rows = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    for y in range(10):
        for x in range(10):
            dx, dy = x + 0.5 - 5, y + 0.5 - 5
            r = math.hypot(dx, dy)
            if r > 4.1:
                rows[y][x] = rgb(iron[2] if dx + dy < 0 else iron[0]) + (255,)
                continue
            a = math.degrees(math.atan2(dx, -dy))
            colour = CREAM if abs(a) <= HIGH + 10 else CREAM_SHADE
            if r > 2.5 and HIGH + 18 < a < 172:
                colour = RED
            rows[y][x] = rgb(colour) + (255,)
    for x in range(10):
        rows[12][x] = rgb(iron[1 + x % 2]) + (255,)
    for y in range(4):
        rows[y][12] = rgb(NEEDLE) + (255,)
    return rows


def angle(position):
    """The needle's angle, clockwise from straight up, at a position from 0 to POSITIONS, or strained."""
    if position == 'strained':
        return STRAINED
    return LOW + (HIGH - LOW) * position / POSITIONS


def turned(element, quarter):
    """element turned a quarter of a turn at a time about the block's middle, as a blockstate's y does it."""
    if quarter % 4 == 0:
        return element

    def point(p):
        x, y, z = p
        for _ in range(quarter % 4):
            x, z = 16 - z, x
        return [round(x, 4), y, round(z, 4)]

    sides = ['north', 'east', 'south', 'west']
    a, b = point(element['from']), point(element['to'])
    out = dict(element, **{'from': [min(a[i], b[i]) for i in range(3)], 'to': [max(a[i], b[i]) for i in range(3)]})
    out['faces'] = {(sides[(sides.index(side) + quarter) % 4] if side in sides else side): face
                    for side, face in element['faces'].items()}
    if 'rotation' in element:
        r = element['rotation']
        axis, angle = r['axis'], r['angle']
        if axis in 'xz':
            for _ in range(quarter % 4):
                axis, angle = ('x', -angle) if axis == 'z' else ('z', angle)
        out['rotation'] = dict(r, axis=axis, angle=angle, origin=point(r['origin']))
    return out


def gauges(position, box=BOX, face=0):
    """The elements of a gauge on each side, its needle at that position, with the texture #gauge. box is where it
    sits on a side (x and y from, x and y to), face how deep in from the block's edge that side is. The needle grows
    and shrinks with the box, which is 10 wide by default."""
    x0, y0, x1, y1 = box
    pivot_x, pivot_y = (x0 + x1) / 2, (y0 + y1) / 2
    size = (x1 - x0) / 10
    edge = {'uv': [0, 12, 10, 13], 'texture': '#gauge'}
    front = face - 1.05
    north = [
        {'from': [x0, y0, face - 1], 'to': [x1, y1, face], 'faces': {
            'north': {'uv': [0, 0, 10, 10], 'texture': '#gauge'},
            'east': edge, 'west': edge, 'up': edge, 'down': edge}},
        {'from': [pivot_x - 0.5 * size, pivot_y - 0.5 * size, front], 'to': [pivot_x + 0.5 * size, pivot_y + 3.5 * size, front],
         'rotation': {'axis': 'z', 'angle': angle(position), 'origin': [pivot_x, pivot_y, front]},
         'faces': {'north': {'uv': [12, 0, 13, 4], 'texture': '#gauge'}}},
    ]
    return [turned(element, quarter) for quarter in range(4) for element in north]
