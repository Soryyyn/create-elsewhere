"""Concept models without the game: boxes and parts as Minecraft's ModelPart has them (y down, facing -z, box UVs), so a
model here can be typed over into a LayerDefinition. Textures are painted with tools/void_creatures.py's Sheet, and
tools/block_preview.py's camera and raster draw them, the same as the minecraft-block-entity-preview skill does."""
import math
import os
import sys
import zipfile

sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(os.path.dirname(os.path.dirname(HERE)))
sys.path.insert(0, os.path.join(PROJECT, 'tools'))
import block_preview as bp  # noqa: E402
from entity_preview import shade as light_of  # noqa: E402
from png_read import decode  # noqa: E402
from void_creatures import Sheet  # noqa: E402
from void_textures import JAR  # noqa: E402

TEXTURES = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures')
RAD = math.pi / 180


def art(path):
    """One of the mod's own textures (block/driftstone, entity/driftbell), the first frame, as rows of RGBA."""
    rows = [[tuple(px) if len(px) == 4 else (*px, 255) for px in row] for row in decode(open(os.path.join(TEXTURES, path + '.png'), 'rb').read())[2]]
    return rows


def game(path):
    """One of the game's own textures (entity/cow/cow_temperate), from the jar Loom keeps."""
    with zipfile.ZipFile(JAR) as jar:
        rows = decode(jar.read(f'assets/minecraft/textures/{path}.png'))[2]
    return [[tuple(px) if len(px) == 4 else (*px, 255) for px in row] for row in rows]


def tiled(path, dark=1.0, glows=False):
    """A painter that lays a block texture over every side."""
    rows = art(path)[:16]

    def paint(s, side, x, y, w, h):
        px = rows[y % 16][x % 16]
        px = tuple(round(c * dark) for c in px[:3]) + (px[3],)
        return (px, True) if glows else px
    return paint


class Mob:
    def __init__(self, name, seed, wide=512):
        self.name, self.seed, self.wide = name, seed, wide
        self.parts, self.children, self.boxes, self.above = {}, {None: []}, {}, {}
        self.keys, self.spots, self.shelf = {}, [], [0, 0, 0]
        self.sheet = None

    def part(self, name, parent=None, at=(0, 0, 0), turn=(0, 0, 0), boxes=()):
        """boxes: (x, y, z, wide, high, deep, painter[, key]); boxes with one key share their texture."""
        self.parts[name] = (at, turn)
        self.above[name] = parent
        self.children.setdefault(parent, []).append(name)
        self.children.setdefault(name, [])
        self.boxes[name] = []
        for box in boxes:
            x, y, z, w, h, d, paint = box[:7]
            key = box[7] if len(box) > 7 else None
            if isinstance(paint, tuple):  # a finished texture: (rows, glow rows, u, v)
                self.boxes[name].append((x, y, z, w, h, d, paint[2], paint[3], paint[:2]))
                continue
            key = (key, w, h, d) if key else None
            if key not in self.keys or key is None:
                spot = self.room(2 * (w + d), d + h)
                self.spots.append((spot, (w, h, d), paint))
                if key:
                    self.keys[key] = spot
            else:
                spot = self.keys[key]
            self.boxes[name].append((x, y, z, w, h, d, *spot, None))
        return name

    def room(self, wide, high):
        assert wide <= self.wide, (self.name, wide)
        x, y, row = self.shelf
        if x + wide > self.wide:
            x, y, row = 0, y + row, 0
        self.shelf = [x + wide, y, max(row, high)]
        return x, y

    def bake(self):
        self.sheet = Sheet(self.wide, self.shelf[1] + self.shelf[2] + 1, self.seed)
        for (u, v), (w, h, d), paint in self.spots:
            self.sheet.box(u, v, w, h, d, lambda side, x, y, wide, high: paint(self.sheet, side, x, y, wide, high))
        return self

    def where(self, name, point=(0, 0, 0), pose=None):
        """Where a point of a part is in the model (y down), the part and those it hangs on posed."""
        pose = pose or {}
        while name is not None:
            (p, r), more = self.parts[name], pose.get(name, {})
            m = rotation(*(r[i] + more.get(('rx', 'ry', 'rz')[i], 0) for i in range(3)))
            size = more.get('s', 1)
            size = size if isinstance(size, tuple) else (size,) * 3
            point = [p[i] + more.get('xyz'[i], 0) + sum(m[i][k] * point[k] * size[k] for k in range(3)) for i in range(3)]
            name = self.above[name]
        return point

    def reach(self, joints, goals, pose=None):
        """Turns joints ((part, axis, first guess) each, degrees) until points of parts are at their goals ((part, point, goal, weight)
        each): a pose of those joints alone."""
        turn = [guess for _, _, guess in joints]

        def posed(values):
            out = {k: dict(v) for k, v in (pose or {}).items()}
            for (part, axis, _), value in zip(joints, values):
                out.setdefault(part, {})[axis] = value
            return out

        def off(values):
            now = posed(values)
            return sum(w * math.dist(self.where(part, point, now), goal) for part, point, goal, w in goals)
        best, step = off(turn), 24.0
        while step > 0.7:
            better = False
            for i in range(len(turn)):
                for way in (-step, step):
                    tried = [*turn[:i], turn[i] + way, *turn[i + 1:]]
                    if (far := off(tried)) < best:
                        best, turn, better = far, tried, True
            step = step if better else step / 2
        out = {}
        for (part, axis, _), value in zip(joints, turn):
            out.setdefault(part, {})[axis] = value
        return out

    def faces(self, pose=None, at=(0, 0, 0), yaw=0, scale=1, ambient=1.0):
        """World faces (pixels, y up, facing south): (corners, uvs, (texture, glow), light)."""
        pose, out = pose or {}, []
        turned = [[math.cos(yaw * RAD), 0, math.sin(yaw * RAD)], [0, 1, 0], [-math.sin(yaw * RAD), 0, math.cos(yaw * RAD)]]
        mine = (self.sheet.rows, self.sheet.glow) if self.sheet else None

        def visit(name, m, o):
            p, r = self.parts[name]
            more = pose.get(name, {})
            if more.get('s', 1) == 0:
                return
            p = [p[i] + more.get('xyz'[i], 0) for i in range(3)]
            rx, ry, rz = (r[i] + more.get(('rx', 'ry', 'rz')[i], 0) for i in range(3))
            o = [o[i] + sum(m[i][k] * p[k] for k in range(3)) for i in range(3)]
            m = mat(m, rotation(rx, ry, rz))
            size = more.get('s', 1)
            size = size if isinstance(size, tuple) else (size,) * 3
            m = [[m[i][k] * size[k] for k in range(3)] for i in range(3)]
            for x, y, z, w, h, d, u, v, own in self.boxes[name]:
                for corners, uv, n in cube(x, y, z, w, h, d, u, v):
                    pts = []
                    for c in corners:
                        q = [o[i] + sum(m[i][k] * c[k] for k in range(3)) for i in range(3)]
                        q = [q[0] * scale, -q[1] * scale, -q[2] * scale]
                        pts.append([sum(turned[i][k] * q[k] for k in range(3)) + at[i] for i in range(3)])
                    n = [sum(m[i][k] * n[k] for k in range(3)) for i in range(3)]
                    n = [n[0], -n[1], -n[2]]
                    n = [sum(turned[i][k] * n[k] for k in range(3)) for i in range(3)]
                    size_n = math.sqrt(sum(k * k for k in n)) or 1
                    out.append((pts, uv, own or mine, light_of([k / size_n for k in n]) * ambient))
            for child in self.children[name]:
                visit(child, m, o)
        for name in self.children[None]:
            visit(name, [[1, 0, 0], [0, 1, 0], [0, 0, 1]], [0, 0, 0])
        return out


def mat(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def rotation(rx, ry, rz):
    """Degrees, applied as the game's rotationZYX."""
    cx, sx, cy, sy, cz, sz = (f(a * RAD) for a in (rx, ry, rz) for f in (math.cos, math.sin))
    x = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    y = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    z = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    return mat(mat(z, y), x)


def cube(x, y, z, w, h, d, u, v):
    """The six sides of ModelPart.Cube with their UVs; flat boxes give only the sides that have an area."""
    a, b, c, e = (x, y, z), (x + w, y, z), (x + w, y + h, z), (x, y + h, z)
    f, g, i, j = (x, y, z + d), (x + w, y, z + d), (x + w, y + h, z + d), (x, y + h, z + d)
    sides = []
    if w and d:
        sides += [((g, f, a, b), (u + d, v, u + d + w, v + d), (0, -1, 0)),
                  ((c, e, j, i), (u + d + w, v + d, u + d + 2 * w, v), (0, 1, 0))]
    if h and d:
        sides += [((a, f, j, e), (u, v + d, u + d, v + d + h), (-1, 0, 0)),
                  ((g, b, c, i), (u + d + w, v + d, u + 2 * d + w, v + d + h), (1, 0, 0))]
    if w and h:
        sides += [((b, a, e, c), (u + d, v + d, u + d + w, v + d + h), (0, 0, -1)),
                  ((f, g, i, j), (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h), (0, 0, 1))]
    return [(pts, ((u1, v0), (u0, v0), (u0, v1), (u1, v1)), n) for pts, (u0, v0, u1, v1), n in sides]


def key(t, *keys):
    """The value at {@code t} between (time, value) keys, eased."""
    if t <= keys[0][0]:
        return keys[0][1]
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if t < t1:
            k = (t - t0) / (t1 - t0)
            return a + (b - a) * k * k * (3 - 2 * k)
    return keys[-1][1]


def between(calm, awake, k):
    """A pose k of the way from one to the other, joint by joint."""
    out = {}
    for part in {*calm, *awake}:
        a, b = calm.get(part, {}), awake.get(part, {})
        out[part] = {}
        for what in {*a, *b}:
            rest = 1 if what == 's' else 0
            out[part][what] = a.get(what, rest) + (b.get(what, rest) - a.get(what, rest)) * k
    return out


def wave(t, turns=1, late=0.0):
    return math.sin(2 * math.pi * (t * turns - late))


# ---- pictures ----

def frame_of(faces, angles, w, h, margin=0.9):
    """The middle and scale that fit {@code faces} into w x h pixels seen from {@code angles}."""
    pts = [p for f in faces for p in f[0]]
    middle = [(min(p[i] for p in pts) + max(p[i] for p in pts)) / 2 for i in range(3)]
    cam = bp.camera(*angles)
    seen = [bp.project(p, cam, middle) for p in pts]
    x0, x1, y0, y1 = min(p[0] for p in seen), max(p[0] for p in seen), min(p[1] for p in seen), max(p[1] for p in seen)
    scale = min(w * margin / (x1 - x0), h * margin / (y1 - y0))
    return middle, scale, ((x0 + x1) / 2, (y0 + y1) / 2)


def draw(faces, angles, w, h, framed, background):
    middle, scale, (ox, oy) = framed
    cam = bp.camera(*angles)
    img = [list(row) for row in background]
    depth, translucent = [[1e9] * w for _ in range(h)], []
    for pts, uvs, (tex, glow), light in faces:
        scr = []
        for p, (u, v) in zip(pts, uvs):
            x, y, d = bp.project(p, cam, middle)
            scr.append(((x - ox) * scale + w / 2, (y - oy) * scale + h / 2, d, u, v))
        us, vs = [q[3] for q in scr], [q[4] for q in scr]
        box = (min(us), min(vs), max(us) - 1e-3, max(vs) - 1e-3)
        for tri in ((scr[0], scr[1], scr[2]), (scr[0], scr[2], scr[3])):
            bp.raster((*tri, light, box), tex, glow, img, depth, w, h, translucent)
    translucent.sort(key=lambda px: -px[2])
    for x, y, d, color in translucent:
        if d < depth[y][x]:
            a = color[3] / 255
            img[y][x] = tuple(round(color[i] * a + img[y][x][i] * (1 - a)) for i in range(3))
    return img


def save(path, rows):
    with open(path, 'wb') as f:
        f.write(bp.png_bytes([[tuple(px) + (255,) for px in row] for row in rows]))
