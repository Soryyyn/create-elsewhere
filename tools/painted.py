"""Machines made of few boxes, whose hoops, bolts, ribs and gauges are painted: pictures (Pic), and models (Model) that
collect the pictures their boxes wear on one texture sheet each."""
import json
import math
import os

from png_write import png, hexc

IRON = [0x232327, 0x2B2B2E, 0x353438, 0x3F3E42, 0x494848, 0x4F4F4F, 0x595858, 0x676161, 0x757171, 0x8D8B8B, 0x989797]
STEEL = [0x3B3A3F, 0x4E4E54, 0x66676D, 0x7B7F86, 0x90959C, 0xA6ACB2, 0xBEC5CB, 0xDCE2E6]
COPPER = [0x5B2924, 0x793B2B, 0x904931, 0x9A5038, 0xA75A40, 0xB26247, 0xC26B4C, 0xC87456, 0xD67B5B, 0xE3826C]
CREAM, CREAM_SHADE, RED, NEEDLE, HOLE, SOOT = 0xEEE4CE, 0xCFC3AC, 0xA93F4B, 0xB8343F, 0x121214, 0x1C1C1F
CLEAR = (0, 0, 0, 0)
MIDDLE = {id(IRON): 5, id(STEEL): 4, id(COPPER): 5}
SIDES = ('north', 'east', 'south', 'west')

LOW, HIGH, POSITIONS = -120, 120, 10
"""Where a gauge's needle points at 0 and at 10 VU, clockwise from up."""


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def noise(x, y, seed):
    h = (x * 374761393 + y * 668265263 + seed * 2246822519) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 0xFFFF


def angle(position):
    """The needle's angle, clockwise from straight up, at a position from 0 to POSITIONS."""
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


class Pic:
    """A picture of w x h pixels; everything that paints gives the picture back. root: the one it was cut from."""

    def __init__(self, w, h, ramp=None, base=None, round=True, seed=1):
        self.w, self.h, self.ramp = w, h, ramp
        self.base = MIDDLE.get(id(ramp)) if base is None else base
        self.root = self
        self.rows = [[CLEAR] * w for _ in range(h)]
        if ramp:
            for y in range(h):
                for x in range(w):
                    self.tone(x, y, (self.bend(x, w) if round else 0) + self.grain(x, y, seed))

    @staticmethod
    def bend(x, w):
        """How much lighter a column of a round side is: dark at its edges, brightest left of its middle."""
        at = (x + 0.5) / w
        return -2 if at < 0.07 or at > 0.93 else -1 if at < 0.2 or at > 0.76 else 1 if 0.32 < at < 0.56 else 0

    @staticmethod
    def grain(x, y, seed):
        n = noise(x, (y + x * 2) // 4, seed)
        return 1 if n > 0.86 else -1 if n < 0.1 else 0

    def put(self, x, y, colour, alpha=255):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.rows[y][x] = colour if isinstance(colour, tuple) else hexc(colour, alpha)
        return self

    def tone(self, x, y, by, ramp=None, base=None):
        ramp, base = ramp or self.ramp, self.base if base is None else base
        return self.put(x, y, ramp[max(0, min(len(ramp) - 1, base + by))])

    def rect(self, x0, y0, x1, y1, colour, alpha=255):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, colour, alpha)
        return self

    def hoop(self, y, ramp=None, height=2, bolts=0, start=2):
        """A raised band right across: lit above, dark below, with its shadow under it and a bolt every so many pixels."""
        ramp = ramp or self.ramp
        base = MIDDLE[id(ramp)]
        for x in range(self.w):
            bend = self.bend(x, self.w)
            for i in range(height):
                self.tone(x, y + i, bend + (2 if i == 0 else -1 if i == height - 1 else 0), ramp, base)
            if y + height < self.h:
                self.tone(x, y + height, bend - 3)
        for x in range(start, self.w if bolts else 0, bolts or 1):
            self.bolt(x, y + height // 2, ramp)
        return self

    def bolt(self, x, y, ramp=None):
        ramp = ramp or self.ramp
        return self.tone(x, y, 5, ramp, MIDDLE[id(ramp)]).tone(x, y + 1, -3, ramp, MIDDLE[id(ramp)])

    def edge(self, ramp=None, lit=3, dark=-2):
        """A raised edge all round, lit from the top left."""
        ramp = ramp or self.ramp
        base = MIDDLE[id(ramp)]
        for x in range(self.w):
            self.tone(x, self.h - 1, dark, ramp, base).tone(x, 0, lit - (x % 5 == 3), ramp, base)
        for y in range(self.h):
            self.tone(self.w - 1, y, dark + 1, ramp, base).tone(0, y, lit - 1, ramp, base)
        return self

    def inset(self, by, sunk=-3):
        """A panel let into the picture: a dark line round it, lit on its lower right where the light falls in."""
        for x in range(by, self.w - by):
            self.tone(x, by, sunk).tone(x, self.h - 1 - by, 2)
        for y in range(by, self.h - by):
            self.tone(by, y, sunk).tone(self.w - 1 - by, y, 2)
        return self

    def corners(self, at=1, ramp=None):
        for x, y in ((at, at), (self.w - 1 - at, at), (at, self.h - 1 - at), (self.w - 1 - at, self.h - 1 - at)):
            self.bolt(x, y, ramp)
        return self

    def ribs(self, step, y0=0, y1=None, start=1, ramp=None):
        """Upright ribs, each a light column with its shadow to the right."""
        for x in range(start, self.w - 1, step):
            for y in range(y0, self.h if y1 is None else y1):
                self.tone(x, y, 3, ramp, MIDDLE[id(ramp or self.ramp)]).tone(x + 1, y, -3)
        return self

    def turned(self):
        """Laid on its side, for the top of something that lies."""
        out = Pic(self.h, self.w)
        out.rows, out.root = [[self.rows[y][x] for y in range(self.h)] for x in range(self.w)], self.root
        return out

    def mirrored(self):
        out = Pic(self.w, self.h)
        out.rows, out.root = [row[::-1] for row in self.rows], self.root
        return out

    def triangle(self, y, high=2, ramp=STEEL):
        """An arrow head that points up."""
        middle = self.w // 2
        for i in range(high):
            for x in range(middle - 1 - i, middle + 1 + i):
                self.tone(x, y + i, 2 if x < middle else 0, ramp, MIDDLE[id(ramp)])
        return self

    def copy(self, x0=0, y0=0, w=None, h=None):
        out = Pic(w or self.w, h or self.h)
        out.rows = [row[x0:x0 + out.w] for row in self.rows[y0:y0 + out.h]]
        out.ramp, out.base, out.root = self.ramp, self.base, self.root
        return out

    def paste(self, other, x0, y0):
        for y, row in enumerate(other.rows):
            for x, colour in enumerate(row):
                if colour[3]:
                    self.put(x0 + x, y0 + y, colour)
        return self


def dial(size):
    """A round gauge in a steel ring, on an iron plate that shows at its corners: cream, darker where the needle never
    points, red past 10 VU."""
    out = Pic(size, size, STEEL, 5, round=False).edge(STEEL, 3, -2)
    for x in (0, size - 1):
        for y in (0, size - 1):
            out.put(x, y, IRON[3])
    half = size / 2
    for y in range(1, size - 1):
        for x in range(1, size - 1):
            dx, dy = x + 0.5 - half, y + 0.5 - half
            corner = abs(dx) + abs(dy)
            if corner >= half + (size > 6):
                out.put(x, y, STEEL[6 if dx + dy < 0 else 3])
                continue
            a = math.degrees(math.atan2(dx, -dy))
            out.put(x, y, RED if HIGH + 5 < a < 172 and max(abs(dx), abs(dy)) > half - 2.6 else CREAM if abs(a) <= HIGH + 10 else CREAM_SHADE)
    return out


def glass(w, h, edge=True, seed=3):
    """Faint glass, clearer in the middle, with a slanting gleam."""
    out = Pic(w, h).rect(0, 0, w, h, 0xA9CDD6, 30)
    for y in range(h):
        for x in range(w):
            lean = (x + y) % (w + 2)
            if lean in (3, 4) and 0 < y < h - 2:
                out.put(x, y, 0xE4F6F8, 80)
            if edge and (x in (0, w - 1) or y in (0, h - 1)):
                out.put(x, y, 0xD6EEF1, 85)
    return out


class Model:
    def __init__(self):
        self.elements, self.pictures = [], []

    def face(self, pic, w, h):
        rows = tuple(map(tuple, pic.rows))
        if rows not in self.pictures:
            self.pictures.append(rows)
        return {'pic': self.pictures.index(rows), 'size': (min(w, pic.w), min(h, pic.h)), 'root': pic.root}

    def box(self, start, end, side=None, top=None, bottom=None, turn=0, axis='y', middle=(8, 8, 8), **sides):
        """A box; side is the picture of every side not named on its own."""
        x, y, z = (b - a for a, b in zip(start, end))
        size = {'north': (x, y), 'south': (x, y), 'east': (z, y), 'west': (z, y), 'up': (x, z), 'down': (x, z)}
        pics = {**{s: side for s in SIDES}, 'up': top, 'down': bottom, **sides}
        element = {'from': list(start), 'to': list(end), 'faces': {s: self.face(p, *size[s]) for s, p in pics.items() if p}}
        if turn:
            element['rotation'] = {'axis': axis, 'angle': turn, 'origin': list(middle)}
        self.elements.append(element)
        return self

    def square(self, inset, low, high, side, top=None, bottom=None):
        """A box in the middle of the block, inset from every side."""
        return self.box((inset, low, inset), (16 - inset, high, 16 - inset), side, top, bottom)

    def rounded(self, inset, cut, low, high, wide, narrow, top=None, bottom=None):
        """Two crossing boxes, which leaves the four corners cut: wide is the picture of the sides, narrow the edge of a cut."""
        a, b = inset, inset + cut
        lid = None if top is None else top.copy(cut, 0, 16 - 2 * b, 16 - 2 * a)
        wing = None if top is None else top.copy(0, cut, 16 - 2 * a, 16 - 2 * b)
        self.box((b, low, a), (16 - b, high, 16 - a), None, lid, bottom, north=wide, south=wide, east=narrow, west=narrow)
        return self.box((a, low + 0.01, b), (16 - a, high - 0.01, 16 - b), None, wing, bottom, east=wide, west=wide, north=narrow, south=narrow)

    def gauges(self, size, y, front, position, rim=None):
        """A gauge on every side: two boxes right through the machine, and the needles."""
        half, face, rim = size / 2 - 0.02, dial(size), rim or Pic(16, size, STEEL, 3, round=False)
        side = {'east': rim, 'west': rim}
        self.box((8 - half, y - half, front), (8 + half, y + half, 16 - front), None, rim.turned(), rim.turned(), north=face, south=face, **side)
        self.box((front, y - half + 0.02, 8 - half), (16 - front, y + half - 0.02, 8 + half), None, rim.copy(0, 0, 16, size), rim.copy(0, 0, 16, size),
                 east=face, west=face, north=rim, south=rim)
        long = size / 2 - 1.5
        reach = math.ceil(long + 0.5)
        hand = Pic(1, reach).rect(0, 0, 1, reach, NEEDLE)
        if size > 6:
            hand.put(0, reach - 1, STEEL[0])
        one = Model()
        one.pictures = self.pictures
        one.box((7.5, y - 0.5, front - 0.05), (8.5, y + long, front - 0.05), turn=angle(position) if angle(position) <= 180 else 0, axis='z', middle=(8, y, front), north=hand)
        self.elements += [turned(one.elements[0], quarter) for quarter in range(4)]
        return self

    def planes(self, inset, low, high, pic, inside=None):
        """Four thin walls seen from both sides, so that glass and frames show their far side too."""
        a, b, s = inset, 16 - inset, (inside or pic).mirrored()
        self.box((a, low, a), (b, high, a), north=pic, south=s).box((a, low, b), (b, high, b), south=pic, north=s)
        return self.box((a, low, a), (a, high, b), west=pic, east=s).box((b, low, a), (b, high, b), east=pic, west=s)

    def shifted(self, dx, dy, dz, other):
        """Another model's boxes, moved."""
        for element in other.elements:
            def move(p):
                return [p[0] + dx, p[1] + dy, p[2] + dz]
            new = dict(element, **{'from': move(element['from']), 'to': move(element['to'])}, faces={
                s: self.face(as_pic(other.pictures[f['pic']]), *f['size']) for s, f in element['faces'].items()})
            if 'rotation' in new:
                new['rotation'] = dict(new['rotation'], origin=move(new['rotation']['origin']))
            self.elements.append(new)
        return self

    def write(self, folder, name):
        spots, size, rows = pack(self.pictures)
        texture = os.path.join(os.path.abspath(folder), name + '.png')
        png(texture, rows)
        k = 16 / size
        out = []
        for element in self.elements:
            faces = {}
            for side, face in element['faces'].items():
                (x, y), (w, h) = spots[face['pic']], face['size']
                faces[side] = {'uv': [round(v, 4) for v in (x * k, y * k, (x + w) * k, (y + h) * k)], 'texture': '#all'}
            out.append({**element, 'from': [round(v, 3) for v in element['from']], 'to': [round(v, 3) for v in element['to']], 'faces': faces})
        with open(os.path.join(folder, name + '.json'), 'w') as f:
            json.dump({'textures': {'all': texture}, 'elements': out}, f)
        return len(out), size


def as_pic(rows):
    out = Pic(len(rows[0]), len(rows))
    out.rows = [list(row) for row in rows]
    return out


def pack(pictures):
    """Where each picture lies on the smallest square sheet that holds them all, in rows, the tallest first."""
    order = sorted(range(len(pictures)), key=lambda i: (-len(pictures[i]), -len(pictures[i][0]), i))
    for size in (16, 32, 64, 128):
        spots, x, y, tall = {}, 0, 0, 0
        for i in order:
            w, h = len(pictures[i][0]), len(pictures[i])
            if x + w > size:
                x, y, tall = 0, y + tall, 0
            if x + w > size or y + h > size:
                break
            spots[i], x, tall = (x, y), x + w, max(tall, h)
        else:
            rows = [[CLEAR] * size for _ in range(size)]
            for i, (x, y) in spots.items():
                for dy, row in enumerate(pictures[i]):
                    rows[y + dy][x:x + len(row)] = row
            return spots, size, rows
    raise ValueError('too many pictures for one sheet')
