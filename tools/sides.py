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


class Face:
    def __init__(self, own, element, side, pixels, solid):
        self.own, self.side, self.solid = own, side, solid
        self.box = element['from'], element['to']
        self.left, self.top, self.right, self.bottom, self.near = SEEN[side](*self.box)
        across, down = own['size']
        self.pixels = [row[:math.ceil(across - HAIR)] for row in pixels[:math.ceil(down - HAIR)]]
        self.wide, self.high = (self.right - self.left) / across, (self.bottom - self.top) / down

    def shows(self, boxes, touching):
        """For each of its pixels whether some of it is in the open: not under a box in front of it or, when touching, under one
        that lies right on it, so that no one sees it from anywhere."""
        over = []
        for box in boxes:
            left, top, right, bottom, near = SEEN[self.side](*box)
            if near > self.near + HAIR and (not touching or -SEEN[OPPOSITE[self.side]](*box)[4] < self.near + HAIR):
                over.append((left, top, right, bottom))
        return [[bare((self.left + x * self.wide, self.top + y * self.high, min(self.right, self.left + (x + 1) * self.wide),
                       min(self.bottom, self.top + (y + 1) * self.high)), over) for x in range(len(row))] for y, row in enumerate(self.pixels)]


def bare(spot, over):
    """Whether any of a spot is not under one of the boxes over it."""
    left, top, right, bottom = spot
    across = sorted({left, right, *(x for box in over for x in (box[0], box[2]) if left < x < right)})
    down = sorted({top, bottom, *(y for box in over for y in (box[1], box[3]) if top < y < bottom)})
    middles = [((a + b) / 2, (c + d) / 2) for a, b in zip(across, across[1:]) if b - a > HAIR for c, d in zip(down, down[1:]) if d - c > HAIR]
    return any(not any(box[0] <= x <= box[2] and box[1] <= y <= box[3] for box in over) for x, y in middles)


def view(faces, boxes):
    """One look at a side: the picture of what shows there, as {(x, y): pixel}, where on it each face is, and the faces that
    did not fit in because something hides them. A face that starts at half a pixel gets a whole one, and all below it moves down."""
    seen = [face for face in faces if any(map(any, face.shows([other.box for other in faces if other.solid], False)))]
    opened = {id(face): face.shows(boxes, True) for face in seen}
    seen.sort(key=lambda face: -face.near)
    moved = set(), set()

    def start(face):
        return tuple(math.floor(at + 0.5) + sum(at > other - HAIR for other in later) for at, later in zip((face.left, face.top), moved))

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
            seen.remove(clash[1])


def named(sides):
    sides = [side for side in SIDES if side in sides]
    if all(side in sides for side in SIDES[1:5]):
        sides = [side for side in sides if side not in SIDES[1:5]] + ['side']
    return ' '.join({'up': 'top', 'down': 'bottom'}.get(side, side) for side in sides)


class Picture:
    """kind: 0 for a side of the block, 1 for what is behind one, 2 for a part that moves."""

    def __init__(self, kind, part, depth, rows):
        self.kind, self.part, self.depth, self.rows, self.names, self.faces = kind, part, depth, rows, {}, []
        self.w, self.h = len(rows[0]), len(rows)


def pictures(models, pixels):
    """Every picture of a sheet, in the order they lie on it."""
    out, placed = {}, set()

    def add(depth, name, side, picture, corner, size, faces):
        rows = tuple(tuple(picture.get((corner[0] + x, corner[1] + y)) for x in range(size[0])) for y in range(size[1]))
        one = out.setdefault(rows, Picture(2 if i else min(depth, 1), i, depth, rows))
        one.names.setdefault(name, []).append(side)
        one.faces += [(face, x - corner[0], y - corner[1]) for face, (x, y) in faces]

    for i, (name, model) in enumerate(models.items()):
        flat, turned = [], []
        for element in model.elements:
            thick = all(b - a > HAIR for a, b in zip(element['from'], element['to']))
            looks = {side: pixels(name, face['pic']) for side, face in element['faces'].items()}
            solid = thick and 'rotation' not in element and all(pixel[0][3] == 255 for rows in looks.values() for row in rows for pixel in row)
            for side, face in element['faces'].items():
                (turned if 'rotation' in element else flat).append((Face(face, element, side, looks[side], solid), element.get('name', name)))
        boxes = [face.box for face, _ in flat if face.solid]
        for side in SIDES:
            faces, depth = [face for face, _ in flat if face.side == side and id(face.own) not in placed], 0
            while faces:
                picture, spots, left = view(faces, boxes)
                xs, ys = [x for x, _ in picture], [y for _, y in picture]
                low, high = [min(xs), min(ys)], [max(xs) + 1, max(ys) + 1]
                if i == 0 and depth == 0:
                    low, high = [min(at, 0) for at in low], [max(at, 16) for at in high]
                label = ' '.join(([name] if i else []) + (['inside'] if depth else []))
                add(depth, label, side, picture, low, (high[0] - low[0], high[1] - low[1]),
                    [(face, spots[id(face)]) for face in faces if id(face) in spots])
                faces, depth = left, depth + 1
        for face, label in turned:
            if id(face.own) not in placed:
                picture = {(x, y): pixel for y, row in enumerate(face.pixels) for x, pixel in enumerate(row)}
                add(0, label, None, picture, (0, 0), (len(face.pixels[0]), len(face.pixels)), [(face, (0, 0))])
        placed.update(id(face.own) for face, _ in flat + turned)
    return sorted(out.values(), key=lambda one: (one.part, one.depth))


def shelves(ones, size, together):
    """Where each picture lies on a sheet that size, in rows and on a grid of 8, or None. The block's sides, its insides and the
    moving parts start a row each, and so does a moving part that would not fit on the row whole, when they stay together."""
    spots, x, y, tall, last = [], 0, 0, 0, None
    for one in ones:
        starts = together and last and (one.kind, one.part) != (last.kind, last.part) and (
            one.kind != last.kind or x + sum(free(other.w) for other in ones if other.part == one.part) > size)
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


def lay_out(models, pixels):
    """Gives each face of the models its place on the sheet ('at'). pixels(model, picture): the rows of a picture as that model
    wears it, a pixel being its colour in every look. Returns the sheet's rows of such pixels, None where it is empty, and its
    pictures as (name, x, y, wide, high)."""
    ones = pictures(models, pixels)
    size, spots = next((size, spots) for size in (16, 32, 64, 128) for together in (True, False) if (spots := shelves(ones, size, together)))
    rows, names = [[None] * size for _ in range(size)], []
    for one, (left, top) in zip(ones, spots):
        for y, row in enumerate(one.rows):
            rows[top + y][left:left + one.w] = row
        for face, x, y in one.faces:
            face.own['at'] = left + x, top + y
        names.append((', '.join(' '.join(filter(None, (name, named(sides)))) for name, sides in one.names.items()), left, top, one.w, one.h))
    return rows, names
