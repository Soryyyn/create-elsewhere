"""Renders Minecraft block models offline, as the game draws them, for a quick look without launching the game.

python3 -I tools/block_preview.py out.png MODEL [MODEL ...] [--views front,back,top,side] [--size 240]
                                  [--state key=value,...] [--jar some.jar] [--assets dir]
python3 -I tools/block_preview.py out.mp4 MODEL [MODEL ...] [--frames 40] [--fps 20]    (or out.gif)

Each MODEL is a row of the sheet, one picture per view:
  create_sticky:apiary                a block: its blockstate (the variant not turned, or the multipart parts that
                                      apply)
  create_sticky:block/apiary          a model by id
  path/to/model.json                  a model file
  a+b                                 models drawn together, e.g. a block and a part its block entity renders

--state picks the variant or the multipart parts, e.g. --state facing=east,antennae=true.

Animation, the way a block entity renderer moves its parts: add moves to a model with @, as many as needed, in order.
Writing an .mp4 or .gif draws --frames pictures (default 40) at --fps (default 20, the game's ticks a second); the
clip loops. Animated textures run at their .mcmeta speed.
  @turn:AXIS:DEGREES      turned about the block's middle, standing still (to lay a shaft along x: @turn:z:90)
  @spin:AXIS[:TURNS[:START]]  spinning about the block's middle, TURNS whole turns a clip (default 1, minus for the
                          other way), starting START degrees round (to mesh a cog with the next: half a tooth)
  @bob:AXIS:PIXELS        moving PIXELS along AXIS and back once a clip, smoothly (a press head: @bob:y:-10)
  @move:X,Y,Z             moved by so many pixels, standing still
e.g. create:mechanical_press+create:block/shaft@turn:z:90@spin:x+create:block/mechanical_press/head@bob:y:-12

Models, textures and blockstates are looked up in this project's src/*/resources and src/*/generated assets, then in
--assets folders and --jar files, then in the jars of the mods build.gradle depends on (from the Gradle cache), then in
Minecraft's client jar. Parents, texture variables, element rotation (with rescale), face UVs and their rotation,
blockstate x/y rotation and the game's side shading are followed; tints, connected textures, custom model loaders
and block entity renderers are not (give a block entity's part models with + to see them).
"""
import glob
import json
import math
import os
import re
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_read import decode  # noqa: E402

BACKGROUND = (46, 44, 52)
# where the camera looks from: yaw (0 looks at the north side) and pitch, in degrees
VIEWS = {'front': (-45, 30), 'back': (135, 30), 'top': (-45, 70), 'side': (0, 10)}
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}


# ---- finding assets ----

class Assets:
    def __init__(self, project, folders, jars):
        self.folders = [f for f in folders if os.path.isdir(f)]
        self.jars = [zipfile.ZipFile(j) for j in jars if os.path.isfile(j)]
        self.project = project
        self.textures = {}

    def read(self, path):
        for folder in self.folders:
            full = os.path.join(folder, path)
            if os.path.isfile(full):
                with open(full, 'rb') as f:
                    return f.read()
        for jar in self.jars:
            try:
                return jar.read('assets/' + path)
            except KeyError:
                pass
        return None

    def list(self, prefix):
        """Every asset path starting with {@code prefix} (namespace/...), in folders and jars."""
        found = set()
        for folder in self.folders:
            base = os.path.join(folder, prefix)
            root = base if os.path.isdir(base) else os.path.dirname(base)
            for dirpath, _, files in os.walk(root):
                for name in files:
                    rel = os.path.relpath(os.path.join(dirpath, name), folder).replace(os.sep, '/')
                    if rel.startswith(prefix):
                        found.add(rel)
        for jar in self.jars:
            for name in jar.namelist():
                if name.startswith('assets/' + prefix):
                    found.add(name[len('assets/'):])
        return sorted(found)

    def json(self, path):
        data = self.read(path)
        return None if data is None else json.loads(data)

    def texture(self, ref, tick=0):
        """The texture {@code ref} (namespace:path) as rows of RGBA: the frame shown at {@code tick}, if animated."""
        if ref not in self.textures:
            self.textures[ref] = self.frames(ref)
        frames, order = self.textures[ref]
        if len(order) == 1:
            return frames[order[0][0]]
        tick %= sum(time for _, time in order)
        for index, time in order:
            if tick < time:
                return frames[index]
            tick -= time
        return frames[order[0][0]]

    def frames(self, ref):
        """The texture's frames, and which is shown for how many ticks, from its .mcmeta."""
        if ref.endswith('.png') and os.path.isfile(ref):
            # a file, e.g. a texture being painted or a recolour to try
            with open(ref, 'rb') as f:
                data, meta = f.read(), None
        else:
            ns, path = split(ref)
            data = self.read(f'{ns}/textures/{path}.png')
            meta = self.read(f'{ns}/textures/{path}.png.mcmeta')
        if data is None:
            print(f'no texture {ref}: drawn magenta', file=sys.stderr)
            return [[[(255, 0, 255, 255)] * 16 for _ in range(16)]], [(0, 1)]
        w, h, rows = decode(data)
        animation = json.loads(meta).get('animation') if meta else None
        if animation is None or h <= w:
            return [rows[:w] if h > w and h % w == 0 else rows], [(0, 1)]
        fw = animation.get('width', w)
        fh = animation.get('height', fw)
        frames = [[row[:fw] for row in rows[i * fh:(i + 1) * fh]] for i in range(h // fh)]
        default = animation.get('frametime', 1)
        order = []
        for frame in animation.get('frames', range(len(frames))):
            if isinstance(frame, dict):
                order.append((frame['index'], frame.get('time', default)))
            else:
                order.append((frame, default))
        return frames, order


def split(ref, default='minecraft'):
    return tuple(ref.split(':', 1)) if ':' in ref else (default, ref)


def gradle_jars(project):
    """The jars of the mods build.gradle depends on, as the Gradle cache has them."""
    props = {}
    for line in open(os.path.join(project, 'gradle.properties'), encoding='utf-8') if os.path.isfile(
            os.path.join(project, 'gradle.properties')) else []:
        if '=' in line and not line.lstrip().startswith('#'):
            key, value = line.split('=', 1)
            props[key.strip()] = value.strip()
    jars = []
    build = os.path.join(project, 'build.gradle')
    if not os.path.isfile(build):
        return jars
    text = open(build, encoding='utf-8').read()
    for group, name, version in re.findall(r'["\']([\w.\-]+):([\w.\-]+):([^"\']+)["\']', text):
        version = re.sub(r'\$\{(?:project\.)?([\w.]+)\}', lambda m: props.get(m.group(1), m.group(0)), version)
        found = glob.glob(os.path.expanduser(
            f'~/.gradle/caches/modules-2/files-2.1/{group}/{name}/{version}/*/{name}-{version}*.jar'))
        jars += [j for j in found if not j.endswith(('-sources.jar', '-javadoc.jar'))][:1]
    minecraft = props.get('minecraft_version')
    clients = glob.glob(os.path.expanduser(f'~/.gradle/caches/fabric-loom/{minecraft}/minecraft-client.jar')) \
        or sorted(glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/*/minecraft-client.jar')))[-1:]
    return jars + clients


# ---- models ----

def load_model(assets, ref):
    """The model {@code ref} (an id or a .json file) with its parents merged in: (elements, textures)."""
    textures, elements = {}, None
    seen = 0
    while ref and seen < 32:
        seen += 1
        if ref.endswith('.json') and os.path.isfile(ref):
            model = json.load(open(ref, encoding='utf-8'))
        else:
            ns, path = split(ref)
            model = assets.json(f'{ns}/models/{path}.json')
            if model is None:
                if not path.startswith('builtin/'):
                    print(f'no model {ref}', file=sys.stderr)
                break
        for key, value in model.get('textures', {}).items():
            textures.setdefault(key, value)
        if elements is None and 'elements' in model:
            elements = model['elements']
        ref = model.get('parent')
    return elements or [], textures


def resolve(textures, name):
    for _ in range(16):
        if not name.startswith('#'):
            return name
        name = textures.get(name[1:], '')
    return name


def blockstate_models(assets, ref, state):
    """The models a block's blockstate draws in {@code state}: (model, x, y) each."""
    ns, path = split(ref)
    data = assets.json(f'{ns}/blockstates/{path}.json')
    if data is None:
        return None
    pick = lambda v: v[0] if isinstance(v, list) else v
    out = []
    if 'variants' in data:
        variants = data['variants']
        fitting = [pick(value) for key, value in variants.items()
                   if all(state.get(k) == v for k, v in (p.split('=', 1) for p in key.split(',') if '=' in p)
                          if k in state)] or [pick(next(iter(variants.values())))]
        # of those, the one not turned (like facing=north), as the game's default state mostly is
        chosen = next((v for v in fitting if not v.get('x') and not v.get('y')), fitting[0])
        out.append((chosen['model'], chosen.get('x', 0), chosen.get('y', 0)))
    for part in data.get('multipart', []):
        if 'when' in part and not matches(part['when'], state):
            continue
        apply = pick(part['apply'])
        out.append((apply['model'], apply.get('x', 0), apply.get('y', 0)))
    return out


def matches(when, state):
    if 'OR' in when:
        return any(matches(w, state) for w in when['OR'])
    if 'AND' in when:
        return all(matches(w, state) for w in when['AND'])
    return all(state.get(k) in str(v).split('|') for k, v in when.items())


# ---- geometry ----

def rot_axis(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    if axis == 'x':
        return [[1, 0, 0], [0, c, -s], [0, s, c]]
    if axis == 'y':
        return [[c, 0, s], [0, 1, 0], [-s, 0, c]]
    return [[c, -s, 0], [s, c, 0], [0, 0, 1]]


def mul(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def matmul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def default_uv(face, f, t):
    return {'down': [f[0], 16 - t[2], t[0], 16 - f[2]], 'up': [f[0], f[2], t[0], t[2]],
            'north': [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], 'south': [f[0], 16 - t[1], t[0], 16 - f[1]],
            'west': [f[2], 16 - t[1], t[2], 16 - f[1]], 'east': [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]}[face]


def corners(face, f, t):
    """The face's corners as seen from outside it: top left, top right, bottom right, bottom left."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    return {'north': [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
            'south': [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
            'west': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
            'east': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
            'up': [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
            'down': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]}[face]


def quads(assets, parts):
    """Every face of the models {@code parts} ((model, x, y) each) in block space: (corners, uvs, texture, shaded)."""
    out = []
    for ref, rx, ry in parts:
        elements, textures = load_model(assets, ref)
        # blockstate rotation: x, then y, both clockwise, about the block's middle
        state = matmul(rot_axis('y', -ry), rot_axis('x', -rx))
        for element in elements:
            f, t = element['from'], element['to']
            rotation = element.get('rotation')
            if rotation and 'axis' in rotation:
                rm = rot_axis(rotation['axis'], rotation.get('angle', 0))
                origin = rotation.get('origin', [8, 8, 8])
                scale = [1, 1, 1]
                if rotation.get('rescale'):
                    k = 1 / math.cos(math.radians(abs(rotation.get('angle', 0))))
                    scale = [1 if a == rotation['axis'] else k for a in 'xyz']
            else:
                rm = None
            for face, spec in element.get('faces', {}).items():
                tex_ref = resolve(textures, spec.get('texture', ''))
                if not tex_ref or tex_ref.startswith('#'):
                    continue
                pts = []
                for p in corners(face, f, t):
                    if rm:
                        d = [(p[i] - origin[i]) * scale[i] for i in range(3)]
                        p = [v + o for v, o in zip(mul(rm, d), origin)]
                    p = [v + 8 for v in mul(state, [c - 8 for c in p])]
                    pts.append(p)
                u0, v0, u1, v1 = spec.get('uv') or default_uv(face, f, t)
                uvs = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
                turns = (spec.get('rotation', 0) // 90) % 4
                uvs = [uvs[(i - turns) % 4] for i in range(4)]
                out.append((pts, uvs, tex_ref, element.get('shade', True)))
    return out


def shade_of(pts, shaded):
    """How bright the game draws a face that way up: the top full, the sides less, the bottom half."""
    if not shaded:
        return 1.0
    a, b, c = pts[0], pts[1], pts[2]
    n = cross(sub(b, a), sub(c, a))
    ln = math.sqrt(sum(k * k for k in n)) or 1
    # the outside of a face, seen from outside, runs clockwise: its normal points the other way
    nx, ny, nz = (-k / ln for k in n)
    return nx * nx * 0.6 + nz * nz * 0.8 + ny * ny * (1.0 if ny > 0 else 0.5)


# ---- animation ----

def parse_moves(text):
    moves = []
    for move in text.split('@')[1:]:
        kind, *args = move.split(':')
        if kind not in ('turn', 'spin', 'bob', 'move'):
            sys.exit(f'unknown move @{move}: turn, spin, bob or move')
        moves.append((kind, args))
    return moves


def moved(p, moves, t):
    """Where the point {@code p} is at {@code t} (0 to 1 of the clip) after {@code moves}."""
    for kind, args in moves:
        if kind in ('turn', 'spin'):
            axis = args[0]
            if kind == 'turn':
                degrees = float(args[1])
            else:
                turns = float(args[1]) if len(args) > 1 else 1
                degrees = (float(args[2]) if len(args) > 2 else 0) + 360 * turns * t
            m = rot_axis(axis, degrees)
            p = [v + 8 for v in mul(m, [c - 8 for c in p])]
        elif kind == 'bob':
            axis, pixels = 'xyz'.index(args[0]), float(args[1])
            p = list(p)
            p[axis] += pixels * (1 - math.cos(2 * math.pi * t)) / 2
        else:
            offset = [float(v) for v in args[0].split(',')]
            p = [p[i] + offset[i] for i in range(3)]
    return p


def at_time(pieces, t):
    """The faces of {@code pieces} ((faces, moves) each) where they are at {@code t}."""
    out = []
    for faces, moves in pieces:
        for pts, uvs, tex_ref, shaded in faces:
            pts = [moved(p, moves, t) for p in pts] if moves else pts
            out.append((pts, uvs, tex_ref, shade_of(pts, shaded)))
    return out


def sub(a, b):
    return [a[i] - b[i] for i in range(3)]


def cross(a, b):
    return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]


# ---- drawing ----

def camera(yaw, pitch):
    y, p = math.radians(yaw), math.radians(pitch)
    # from the camera towards the block; yaw 0 looks south, at the block's north side
    fwd = [-math.sin(y) * math.cos(p), -math.sin(p), math.cos(y) * math.cos(p)]
    right = cross(fwd, [0, 1, 0])
    ln = math.sqrt(sum(k * k for k in right)) or 1
    right = [k / ln for k in right]
    up = cross(right, fwd)
    return fwd, right, up


def project(p, cam, middle=(8, 8, 8)):
    fwd, right, up = cam
    c = [p[i] - middle[i] for i in range(3)]
    return (sum(c[i] * right[i] for i in range(3)), -sum(c[i] * up[i] for i in range(3)),
            sum(c[i] * fwd[i] for i in range(3)))


def render(assets, faces, view, size, scale, tick=0, middle=(8, 8, 8), views=VIEWS):
    cam = camera(*views[view])
    img = [[BACKGROUND] * size for _ in range(size)]
    depth = [[1e9] * size for _ in range(size)]
    translucent = []
    for pts, uvs, tex_ref, shade in faces:
        tex = assets.texture(tex_ref, tick)
        th, tw = len(tex), len(tex[0])
        glow = [[(0, 0, 0, 0)] * tw for _ in range(th)]
        scr = []
        for p, (u, v) in zip(pts, uvs):
            x, y, d = project(p, cam, middle)
            scr.append((x * scale + size / 2, y * scale + size / 2, d, u * tw / 16, v * th / 16))
        us, vs = [q[3] for q in scr], [q[4] for q in scr]
        box = (max(0, min(us)), max(0, min(vs)), min(tw, max(us)) - 1e-3, min(th, max(vs)) - 1e-3)
        if box[2] < box[0] or box[3] < box[1]:
            continue
        raster((scr[0], scr[1], scr[2], shade, box), tex, glow, img, depth, size, size, translucent)
        raster((scr[0], scr[2], scr[3], shade, box), tex, glow, img, depth, size, size, translucent)
    translucent.sort(key=lambda px: -px[2])
    for x, y, d, color in translucent:
        if d < depth[y][x]:
            r, g, b = img[y][x]
            a = color[3] / 255
            img[y][x] = (round(color[0] * a + r * (1 - a)), round(color[1] * a + g * (1 - a)),
                         round(color[2] * a + b * (1 - a)))
    return img


def raster(tri, tex, glow, img, depth, w, h, translucent):
    """Fills the triangle {@code tri} (screen corners with depth and texture pixel coordinates, its shade, the texture
    box to sample within) into {@code img}, nearest first; see-through pixels go to {@code translucent}, to be
    blended back to front after."""
    (ax, ay, ad, au, av), (bx, by, bd, bu, bv), (cx, cy, cd, cu, cv), shade, (umin, vmin, umax, vmax) = tri
    area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
    if abs(area) < 1e-9:
        return
    for y in range(max(0, int(min(ay, by, cy))), min(h, int(max(ay, by, cy)) + 1)):
        for x in range(max(0, int(min(ax, bx, cx))), min(w, int(max(ax, bx, cx)) + 1)):
            px, py = x + 0.5, y + 0.5
            w0 = ((bx - px) * (cy - py) - (by - py) * (cx - px)) / area
            w1 = ((cx - px) * (ay - py) - (cy - py) * (ax - px)) / area
            w2 = 1 - w0 - w1
            if w0 < -1e-6 or w1 < -1e-6 or w2 < -1e-6:
                continue
            d = w0 * ad + w1 * bd + w2 * cd
            u = min(max(w0 * au + w1 * bu + w2 * cu, umin), umax)
            v = min(max(w0 * av + w1 * bv + w2 * cv, vmin), vmax)
            tu, tv = int(u), int(v)
            color = tex[tv][tu]
            if color[3] == 0:
                continue
            lit = glow[tv][tu]
            if color[3] < 255:
                translucent.append((x, y, d, color))
                continue
            if d >= depth[y][x]:
                continue
            depth[y][x] = d
            img[y][x] = lit[:3] if lit[3] else tuple(round(c * shade) for c in color[:3])


def sheet(views, cols):
    vw, vh = len(views[0][0]), len(views[0])
    rows = (len(views) + cols - 1) // cols
    out = [[(30, 28, 34, 255)] * (cols * vw) for _ in range(rows * vh)]
    for i, view in enumerate(views):
        ox, oy = (i % cols) * vw, (i // cols) * vh
        for y in range(vh):
            for x in range(vw):
                out[oy + y][ox + x] = view[y][x] + (255,)
    return out


def fit(faces, views, size, middle=(8, 8, 8), table=VIEWS, least=8.0):
    """One scale for every view of the model, so it fills the picture with a margin."""
    extent = least
    for view in views:
        cam = camera(*table[view])
        for pts, _, _, _ in faces:
            for p in pts:
                x, y, _ = project(p, cam, middle)
                extent = max(extent, abs(x), abs(y))
    return size * 0.44 / extent


def model_pieces(assets, spec, state):
    """The models of {@code spec} ({@code a+b}, each with its moves): (faces, moves) each."""
    pieces = []
    for piece in spec.split('+'):
        ref, moves = piece.split('@')[0], parse_moves(piece)
        found = None if ref.endswith('.json') or '/' in split(ref)[1] else blockstate_models(assets, ref, state)
        pieces.append((quads(assets, found if found is not None else [(ref, 0, 0)]), moves))
    return pieces


def png_bytes(rows):
    import struct
    import zlib
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)) + chunk(
        b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')


def option(args, name, default=None, many=False):
    values = []
    while name in args:
        i = args.index(name)
        values.append(args[i + 1])
        del args[i:i + 2]
    return values if many else (values[-1] if values else default)


def main():
    args = sys.argv[1:]
    views = option(args, '--views', 'front,back').split(',')
    size = int(option(args, '--size', '240'))
    state = dict(p.split('=', 1) for p in option(args, '--state', '').split(',') if '=' in p)
    extra_jars = option(args, '--jar', many=True)
    extra_assets = option(args, '--assets', many=True)
    animated = '--frames' in args or args and args[0].endswith(('.mp4', '.gif'))
    frames = int(option(args, '--frames', '40')) if animated else 1
    fps = float(option(args, '--fps', '20'))
    if len(args) < 2:
        sys.exit(__doc__)
    out, models = args[0], args[1:]
    project = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    folders = sorted(glob.glob(os.path.join(project, 'src', '*', 'resources', 'assets'))) + sorted(
        glob.glob(os.path.join(project, 'src', '*', 'generated', 'assets'))) + extra_assets
    assets = Assets(project, folders, extra_jars + gradle_jars(project))
    rows = []
    for spec in models:
        pieces = model_pieces(assets, spec, state)
        if not any(faces for faces, _ in pieces):
            print(f'{spec}: nothing to draw', file=sys.stderr)
        # one scale for the whole clip, so nothing grows or shrinks as it moves
        scale = min(fit(at_time(pieces, t), views, size) for t in (0, 0.25, 0.5, 0.75))
        rows.append((pieces, scale))
    pictures = []
    for frame in range(frames):
        t, tick = frame / frames, frame * 20 / fps
        views_drawn = []
        for pieces, scale in rows:
            faces = at_time(pieces, t)
            views_drawn += [render(assets, faces, view, size, scale, tick) for view in views]
        pictures.append(png_bytes(sheet(views_drawn, len(views))))
    if not animated:
        with open(out, 'wb') as f:
            f.write(pictures[0])
        return
    encode(pictures, fps, out)


def encode(pictures, fps, out):
    """The pictures as a looping clip: an .mp4, or a .gif."""
    import shutil
    import subprocess
    import tempfile
    folder = tempfile.mkdtemp(prefix='block_preview_')
    try:
        for i, picture in enumerate(pictures):
            with open(os.path.join(folder, f'{i:04d}.png'), 'wb') as f:
                f.write(picture)
        frames = os.path.join(folder, '%04d.png')
        if out.endswith('.gif'):
            command = ['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', frames, '-vf',
                       'split[a][b];[a]palettegen=reserve_transparent=0[p];[b][p]paletteuse=dither=none',
                       '-loop', '0', out]
        else:
            command = ['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', frames, '-vf',
                       'pad=ceil(iw/2)*2:ceil(ih/2)*2', '-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-crf', '18', out]
        subprocess.run(command, check=True)
    finally:
        shutil.rmtree(folder)


if __name__ == '__main__':
    main()
