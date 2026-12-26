"""Lays the faces of a machine out on its texture sheet the way one sees them. Each side of the block is one whole picture, and a
face lies on it where it is on that side. What another face hides in that view is a picture of its own after the sides
("inside"), then come the parts that move, each with sides of its own. Pictures that look the same in every look are one."""
import math

SIDES = ('up', 'north', 'east', 'south', 'west', 'down')
OPPOSITE = {'up': 'down', 'down': 'up', 'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
SEEN = {'up': lambda a, b: (a[0], a[2], b[0], b[2], b[1]),
        'north': lambda a, b: (16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1], -a[2]),
        'east': lambda a, b: (16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1], b[0]),
        'south': lambda a, b: (a[0], 16 - b[1], b[0], 16 - a[1], b[2]),
        'west': lambda a, b: (a[2], 16 - b[1], b[2], 16 - a[1], -a[0]),
        'down': lambda a, b: (a[0], 16 - b[2], b[0], 16 - a[2], -a[1])}
"""Where a box from a to b is when one looks straight at that side of it: left, top, right and bottom in pixels from the upper left of
the block, and how near it is. These are also the game's own UVs for a face that has none."""
HAIR = 0.05
"""Gaps and steps thinner than this only keep faces from flickering. Nobody sees through them."""
STRETCHED = 0.25
"""A picture so much smaller than its face is stretched over it."""


class Part:
    """What the sheet shows as one thing: the block itself or a part that moves. models: the elements of each model it is made of,
    with those of others that it always lies on. only: the sides it shows here. again: a variant of what comes before it, whose faces lie where the same ones
    already do. row: it starts a row of its own."""

    def __init__(self, label, models, only=SIDES, again=False, row=False):
        self.label, self.models, self.only, self.again, self.row = label, models, only, again, row


class Face:
    def __init__(self, own, element, side, solid, boxes):
        self.own, self.side, self.solid, self.boxes = own, side, solid, boxes
        self.box = element['from'], element['to']
        self.left, self.top, self.right, self.bottom, self.near = SEEN[side](*self.box)
        self.across, self.down = own['size']
        rows = [row[:math.ceil(self.across - HAIR)] for row in own['seen'][:math.ceil(self.down - HAIR)]]
        self.x, self.y = 0, 0
        for _ in range(own.get('turned', 0) // 90):
            self.x, self.y = len(rows) - self.y - self.down, self.x
            self.across, self.down, rows = self.down, self.across, clockwise(rows)
        wide, high = self.right - self.left, self.bottom - self.top
        if wide - self.across > STRETCHED:
            count = math.ceil(wide - STRETCHED)
            rows = [[row[int(self.x + (x + 0.5) * self.across / wide)] for x in range(count)] for row in rows]
            self.x, self.across = 0, min(wide, count)
        if high - self.down > STRETCHED:
            count = math.ceil(high - STRETCHED)
            rows = [rows[int(self.y + (y + 0.5) * self.down / high)] for y in range(count)]
            self.y, self.down = 0, min(high, count)
        self.pixels = rows
        """As one sees them. The face itself starts at x, y on them and is across x down big."""
        self.wide, self.high = wide / self.across, high / self.down
        self.left_edge, self.top_edge = self.left - self.x * self.wide, self.top - self.y * self.high

    def inward(self):
        """Whether it looks at the middle of the block."""
        out = self.near - SEEN[self.side]((8, 8, 8), (8, 8, 8))[4]
        return out < 0 or out == 0 and self.side in SIDES[3:]

    def shows(self, boxes, touching):
        """For each of its pixels whether some of it is in the open: not under a box in front of it or, when touching, under one
        that lies right on it, so that no one sees it from anywhere."""
        over = []
        for box in boxes:
            left, top, right, bottom, near = SEEN[self.side](*box)
            if near > self.near + HAIR and (not touching or -SEEN[OPPOSITE[self.side]](*box)[4] < self.near + HAIR):
                over.append((left, top, right, bottom))
        x0, y0 = self.left_edge, self.top_edge
        return [[bare((max(self.left, x0 + x * self.wide), max(self.top, y0 + y * self.high), min(self.right, x0 + (x + 1) * self.wide),
                       min(self.bottom, y0 + (y + 1) * self.high)), over) for x in range(len(row))] for y, row in enumerate(self.pixels)]

    def place(self, spot):
        """Gives the model's face its UVs. spot(x, y): where on the sheet a place on its pixels is."""
        x0, y0, x1, y1 = self.x, self.y, self.x + self.across, self.y + self.down
        ends = [spot(*corner) for corner in ((x0, y0), (x1, y0), (x1, y1), (x0, y1))]
        ways = [(quarter, ends[quarter] + ends[(quarter + 2) % 4]) for quarter in range(4)]
        ways = [(quarter, uv) for quarter, uv in ways if ends[(quarter + 1) % 4] == (uv[2], uv[1])]
        quarter, self.own['uv'] = next(((quarter, uv) for quarter, uv in ways if uv[0] < uv[2] and uv[1] < uv[3]), ways[0])
        self.own['rotation'] = 90 * quarter


def clockwise(rows):
    return [list(row) for row in zip(*rows[::-1])]


def ways(rows):
    """The eight ways to lay a picture, turned and mirrored: its rows, and where on them a place on the picture goes."""
    for mirrored in (False, True):
        out, wide, high = [row[::-1] for row in rows] if mirrored else rows, len(rows[0]), len(rows)
        spot = (lambda x, y, wide=wide: (wide - x, y)) if mirrored else (lambda x, y: (x, y))
        for _ in range(4):
            yield out, spot
            spot = lambda x, y, before=spot, high=len(out): (high - before(x, y)[1], before(x, y)[0])
            out = clockwise(out)


def solid(element):
    return 'rotation' not in element and all(b - a > HAIR for a, b in zip(element['from'], element['to'])) and all(
        pixel[0][3] == 255 for face in element['faces'].values() for row in face['seen'] for pixel in row)


def bare(spot, over):
    """Whether any of a spot is not under one of the boxes over it."""
    left, top, right, bottom = spot
    across = sorted({left, right, *(x for box in over for x in (box[0], box[2]) if left < x < right)})
    down = sorted({top, bottom, *(y for box in over for y in (box[1], box[3]) if top < y < bottom)})
    middles = [((a + b) / 2, (c + d) / 2) for a, b in zip(across, across[1:]) if b - a > HAIR for c, d in zip(down, down[1:]) if d - c > HAIR]
    return any(not any(box[0] <= x <= box[2] and box[1] <= y <= box[3] for box in over) for x, y in middles)


def view(faces):
    """One look at a side: the picture of what shows there, as {(x, y): pixel}, where on it each face is, and the faces that did
    not fit in. Those are hidden by something, or lose to another that shows on the same pixel: the one behind, unless the one in
    front is only a line. A face that starts at half a pixel gets a whole one, and all below it moves down."""
    seen = [face for face in faces if any(map(any, face.shows([other.box for other in faces if other.solid], False)))]
    opened = {id(face): face.shows(face.boxes, True) for face in seen}
    seen.sort(key=lambda face: -face.near)
    moved = set(), set()

    def start(face):
        return tuple(math.floor(at + 0.5) + sum(at > other - HAIR for other in later) for at, later in zip((face.left_edge, face.top_edge), moved))

    def placed():
        """The picture, or the two faces that both want a pixel."""
        picture = {}
        for face in seen:
            left, top = start(face)
            for y, row in enumerate(face.pixels):
                for x, pixel in enumerate(row):
                    spot, shows = (left + x, top + y), opened[id(face)][y][x]
                    there = picture.get(spot)
                    if there and shows and there[1] and there[0] != pixel:
                        return None, (there[2], face)
                    if not there or shows and not there[1]:
                        picture[spot] = pixel, shows, face
        return picture, None

    while True:
        picture, clash = placed()
        if not clash:
            return {spot: pixel for spot, (pixel, _, _) in picture.items()}, {id(face): start(face) for face in seen}, [
                face for face in faces if face not in seen]
        for way, first, last in ((1, 'top', 'bottom'), (0, 'left', 'right')):
            before, after = sorted(clash, key=lambda face: getattr(face, first))
            if getattr(before, last) - getattr(after, first) < 1 - HAIR and getattr(after, first) not in moved[way]:
                moved[way].add(getattr(after, first))
                break
        else:
            thin = [min(face.across, face.down) <= 1 for face in clash]
            seen.remove(clash[0] if thin == [True, False] else clash[1])


def named(sides):
    sides = [side for side in SIDES if side in sides]
    if all(side in sides for side in SIDES[1:5]):
        sides = [side for side in sides if side not in SIDES[1:5]] + ['side']
    return ' '.join({'up': 'top', 'down': 'bottom'}.get(side, side) for side in sides)


class Picture:
    """kind: 0 for a side of the block, 1 for what is behind one, 2 for a part that moves."""

    def __init__(self, kind, part, depth, rows, row):
        self.kind, self.part, self.depth, self.rows, self.row, self.names, self.faces = kind, part, depth, rows, row, {}, []
        self.w, self.h = len(rows[0]), len(rows)


class Laying:
    """The pictures of a sheet as they come together."""

    def __init__(self, block):
        self.block, self.pictures, self.lying, self.same, self.done = block, {}, [], [], set()

    def add(self, index, part, depth, name, side, picture, corner, size, faces):
        rows = tuple(tuple(picture.get((corner[0] + x, corner[1] + y)) for x in range(size[0])) for y in range(size[1]))
        kind = 0 if self.block and index == 0 and depth == 0 else 1 if self.block and index == 0 else 2
        one = self.pictures.setdefault(rows, Picture(kind, index, depth, rows, part.row))
        one.names.setdefault(name, []).append(side)
        for face, (x, y) in faces:
            one.faces.append((face, x - corner[0], y - corner[1]))
            self.lying.append((face, one, x - corner[0], y - corner[1]))

    def lies_already(self, face, like=None):
        """Whether the picture of a face is on the sheet: that of a whole other face or cut from the same drawing, maybe turned or
        mirrored, with nothing over the pixels that show. If so, the face lies there too. like: only that face's will do."""
        shown = [(x, y) for y, row in enumerate(face.shows(face.boxes, True)) for x, shows in enumerate(row) if shows]
        for other, one, left, top in self.lying:
            cut = face.own.get('root') is not None and face.own.get('root') is other.own.get('root')
            if like and other is not like:
                continue
            for rows, spot in ways(face.pixels):
                spare = len(other.pixels[0]) - len(rows[0]), len(other.pixels) - len(rows)
                if min(spare) < 0 or max(spare) and not cut:
                    continue
                for dy in range(spare[1] + 1):
                    for dx in range(spare[0] + 1):
                        def alike(pixel, there):
                            return there is not None and all(pixel[i] == there[i] for i in face.own['wears'])
                        if not all(alike(pixel, there) for row, line in zip(rows, other.pixels[dy:]) for pixel, there in zip(row, line[dx:])):
                            continue
                        middles = [(x, y, spot(x + 0.5, y + 0.5)) for x, y in shown]
                        if all(alike(face.pixels[y][x], one.rows[top + dy + int(b)][left + dx + int(a)]) for x, y, (a, b) in middles):
                            self.same.append((face, one, lambda x, y, spot=spot, by=(left + dx, top + dy): (spot(x, y)[0] + by[0], spot(x, y)[1] + by[1])))
                            return True
        return False

    def lay(self, index, part):
        flat, turned, backs = [], [], []
        name = '' if self.block and index == 0 else part.label
        for elements, ground in part.models:
            boxes = [(element['from'], element['to']) for element in elements + ground if solid(element)]
            for element in elements:
                faces = {side: Face(face, element, side, solid(element), boxes) for side, face in element['faces'].items()
                         if side in part.only and id(face) not in self.done}
                thin = any(b - a <= HAIR for a, b in zip(element['from'], element['to']))
                for side, face in faces.items():
                    if 'rotation' in element:
                        turned.append((face, element.get('name', name)))
                    elif thin and OPPOSITE[side] in faces and face.inward():
                        backs.append((face, faces[OPPOSITE[side]]))
                    else:
                        flat.append(face)
        self.done.update(id(face.own) for face in flat + [face for face, _ in turned + backs])
        if part.again:
            flat = [face for face in flat if not self.lies_already(face)]
        self.sides(index, part, name, flat)
        self.sides(index, part, name, [face for face, front in backs if not self.lies_already(face, front) and not (part.again and self.lies_already(face))])
        for face, label in turned:
            if self.lies_already(face):
                continue
            picture = {(x, y): pixel for y, row in enumerate(face.pixels) for x, pixel in enumerate(row)}
            self.add(index, part, 0, label, None, picture, (0, 0), (len(face.pixels[0]), len(face.pixels)), [(face, (0, 0))])

    def sides(self, index, part, name, flat):
        for side in SIDES:
            faces, depth = [face for face in flat if face.side == side], 0
            while faces:
                picture, spots, left = view(faces)
                xs, ys = [x for x, _ in picture], [y for _, y in picture]
                low, high = [min(xs), min(ys)], [max(xs) + 1, max(ys) + 1]
                if self.block and index == 0 and depth == 0:
                    low, high = [min(at, 0) for at in low], [max(at, 16) for at in high]
                label = ' '.join(filter(None, (name, 'inside' if depth else '')))
                self.add(index, part, depth, label, side, picture, low, (high[0] - low[0], high[1] - low[1]),
                         [(face, spots[id(face)]) for face in faces if id(face) in spots])
                faces, depth = left, depth + 1


def shelves(ones, size, together):
    """Where each picture lies on a sheet that size, in rows and on a grid of 8, or None. The block's sides, its insides and the
    moving parts start a row each, and so does a moving part that would not fit on the row whole, when they stay together."""
    spots, x, y, tall, last = [], 0, 0, 0, None
    for one in ones:
        starts = last and (one.kind, one.part) != (last.kind, last.part) and (one.row or together and (
            one.kind != last.kind or x + sum(free(other.w) for other in ones if other.part == one.part) > size))
        if x and (starts or x + one.w > size):
            x, y, tall = 0, y + tall, 0
        if x + one.w > size or y + one.h > size:
            return None
        spots.append((x, y))
        x, tall, last = x + free(one.w), max(tall, free(one.h)), one
    return spots


def free(length):
    """How far on the next picture starts. Only whole block sides touch, all others have a gap between them."""
    return length if length % 16 == 0 else (length // 8 + 1) * 8


def lay_out(parts, block=True):
    """Gives each face its 'uv' in pixels of the sheet and its 'rotation'. A face comes with its 'size', the rows of its picture ('seen'),
    a pixel being its colour in every look, and which looks its model 'wears'. block: whether the first part is the block itself.
    Returns the sheet's rows of such pixels, None where it is empty, and its pictures as (name, x, y, wide, high)."""
    laying = Laying(block)
    for index, part in enumerate(parts):
        laying.lay(index, part)
    ones = sorted(laying.pictures.values(), key=lambda one: (one.part, one.depth))
    size, spots = next((size, spots) for size in (16, 32, 64, 128) for together in (True, False) if (spots := shelves(ones, size, together)))
    rows, names, at = [[None] * size for _ in range(size)], [], {}
    for one, (left, top) in zip(ones, spots):
        at[id(one)] = left, top
        for y, row in enumerate(one.rows):
            rows[top + y][left:left + one.w] = row
        for face, x, y in one.faces:
            face.place(lambda a, b: (left + x + a, top + y + b))
        names.append((', '.join(' '.join(filter(None, (name, named(sides)))) for name, sides in one.names.items()), left, top, one.w, one.h))
    for face, one, spot in laying.same:
        left, top = at[id(one)]
        face.place(lambda a, b: (left + spot(a, b)[0], top + spot(a, b)[1]))
    return rows, names
