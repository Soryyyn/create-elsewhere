"""Renders Minecraft block models offline, as the game draws them, for a quick look without launching the game.

python3 -I tools/block_preview.py out.png MODEL [MODEL ...] [--views front,back] [--size 240]
                                  [--state key=value,...] [--jar some.jar] [--assets dir]
python3 -I tools/block_preview.py out.mp4 MODEL [MODEL ...] [--frames 40] [--fps 20] [--turntable [--turns 1]]

Each MODEL is a row of the sheet, one picture per view. --views takes names and angles, comma separated:
  front, back                         from the north-west and the south-east, a little above (the default)
  north, east, south, west            straight at that side; top, bottom straight down and up
  nw, ne, se, sw                      from that corner, a little above
  YAW/PITCH                           any angle: yaw 0 looks at the north side, 90 at the east, pitch 90 down from
                                      above, -30 from below (e.g. 200/-30)
  all                                 nw, ne, se, sw, the four sides, top and bottom
  around                              8 views round it, every 45 degrees, a little above
  sides                               the four sides, top and bottom, straight on
--turntable turns the camera round the model through the clip (--turns how often), for every view. Views wrap after
--columns (default 5), each model on rows of its own; named views are labelled.

  create_elsewhere:cloning_chamber    a block: its blockstate (the variant not turned, or the multipart parts that
                                      apply)
  create_elsewhere:block/cloning_chamber    a model by id
  path/to/model.json                  a model file
  a+b                                 models drawn together, e.g. a block and a part its block entity renders

--state picks the variant or the multipart parts, e.g. --state facing=east.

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
VIEWS = {'front': (-45, 30), 'back': (135, 30)}
# views every model has: yaw 0 looks at the north side (from the north), 90 at the east side; pitch 90 is from above
COMPASS = {'north': (0, 0), 'east': (90, 0), 'south': (180, 0), 'west': (270, 0), 'top': (0, 90),
           'bottom': (0, -90), 'nw': (-45, 30), 'ne': (45, 30), 'se': (135, 30), 'sw': (225, 30)}
GROUPS = {'all': 'nw,ne,se,sw,north,east,south,west,top,bottom', 'sides': 'north,east,south,west,top,bottom',
          'around': ','.join(f'{yaw}/30' for yaw in range(0, 360, 45))}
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
        """The texture {@code ref} (namespace:path) as rows of RGBA: the frame shown at {@code tick}, if animated.
        {@code A>B%n} is A blended n sixteenths of the way to B (same size); {@code A*RRGGBB} is A tinted (multiplied)
        by that colour, as the game tints grey particle sprites."""
        if '*' in ref:
            base, colour = ref.rsplit('*', 1)
            tint = [int(colour[i:i + 2], 16) / 255 for i in (0, 2, 4)]
            return [[tuple(round(c * k) for c, k in zip(px[:3], tint)) + tuple(px[3:]) for px in row]
                    for row in self.texture(base, tick)]
        if '>' in ref and '%' in ref:
            first, rest = ref.split('>', 1)
            second, step = rest.rsplit('%', 1)
            a, b, w = self.texture(first, tick), self.texture(second, tick), int(step) / 16
            if len(a) != len(b) or len(a[0]) != len(b[0]):
                return a
            return [[tuple(round(x + (y - x) * w) for x, y in zip(pa, pb)) for pa, pb in zip(ra, rb)]
                    for ra, rb in zip(a, b)]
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
    model = load_model_full(assets, ref)
    return model['elements'], model['textures']


def load_model_full(assets, ref):
    """The model {@code ref} with its parents merged in: elements, textures, display transforms, and whether it is a
    flat item sprite made solid (builtin/generated)."""
    textures, elements, display, generated = {}, None, {}, False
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
        for key, value in model.get('display', {}).items():
            display.setdefault(key, value)
        if elements is None and 'elements' in model:
            elements = model['elements']
        ref = model.get('parent')
        if ref and split(ref)[1] == 'builtin/generated':
            generated = True
    return {'elements': elements or [], 'textures': textures, 'display': display, 'generated': generated}


def item_models(assets, ref):
    """The models the item {@code ref} (namespace:id) shows, from its items/ definition: every part of a composite, else the
    first plain model in it."""
    ns, path = split(ref)
    data = assets.json(f'{ns}/items/{path}.json')

    def find(node):
        if isinstance(node, dict):
            kind = str(node.get('type', '')).split(':')[-1]
            if kind == 'model' and isinstance(node.get('model'), str):
                return [node['model']]
            if kind == 'composite':
                return [model for part in node['models'] for model in find(part)]
            node = list(node.values())
        return next(filter(None, map(find, node)), []) if isinstance(node, list) else []

    return find(data) or [f'{ns}:item/{path}']


def generated_quads(assets, textures):
    """A flat item sprite made solid, as the game does: front and back, and a side for every edge pixel."""
    out = []
    for layer in range(8):
        ref = resolve(textures, textures.get(f'layer{layer}', ''))
        if not ref or ref.startswith('#'):
            break
        tex = assets.texture(ref)
        h, w = len(tex), len(tex[0])
        f, t = (0, 0, 7.5), (16, 16, 8.5)
        for face in ('south', 'north'):
            u0, v0, u1, v1 = default_uv(face, f, t)
            if face == 'north':
                # The back is the front seen from behind, not a sprite of its own.
                u0, u1 = u1, u0
            out.append((corners(face, f, t), [(u0, v0), (u1, v0), (u1, v1), (u0, v1)], ref, True))
        solid = lambda x, y: 0 <= x < w and 0 <= y < h and tex[y][x][3] > 0
        for y in range(h):
            for x in range(w):
                if not solid(x, y):
                    continue
                x0, x1 = x * 16 / w, (x + 1) * 16 / w
                y1, y0 = 16 - y * 16 / h, 16 - (y + 1) * 16 / h
                box = [(x * 16 / w, y * 16 / h), ((x + 1) * 16 / w, y * 16 / h),
                       ((x + 1) * 16 / w, (y + 1) * 16 / h), (x * 16 / w, (y + 1) * 16 / h)]
                for face, (dx, dy) in (('west', (-1, 0)), ('east', (1, 0)), ('up', (0, -1)), ('down', (0, 1))):
                    if not solid(x + dx, y + dy):
                        out.append((corners(face, (x0, y0, 7.5), (x1, y1, 8.5)), box, ref, True))
    return out


def item_quads(assets, ref, context='ground'):
    """The item {@code ref} as the game shows it {@code context} (ground, gui, fixed, head, thirdperson_righthand...):
    its faces in pixels about its middle, (corners, uvs, texture, shaded) each."""
    return [face for model in item_models(assets, ref) for face in item_part(assets, load_model_full(assets, model), context)]


def item_part(assets, model, context):
    """One model of an item, as item_quads: each part of a composite is shown by its own display settings."""
    faces = generated_quads(assets, model['textures']) if model['generated'] and not model['elements'] \
        else quads_of(assets, model['elements'], model['textures'], 0, 0)
    display = model['display'].get(context, {})
    rx, ry, rz = display.get('rotation', [0, 0, 0])
    tx, ty, tz = display.get('translation', [0, 0, 0])
    sx, sy, sz = display.get('scale', [1, 1, 1])
    # the game: translate, then rotate x, y, z, then scale, about the item's middle
    turn = matmul(matmul(rot_axis('x', rx), rot_axis('y', ry)), rot_axis('z', rz))
    out = []
    for pts, uvs, tex, shaded in faces:
        placed = []
        for p in pts:
            q = [(p[0] - 8) * sx, (p[1] - 8) * sy, (p[2] - 8) * sz]
            placed.append([v + o for v, o in zip(mul(turn, q), (tx, ty, tz))])
        out.append((placed, uvs, tex, shaded))
    return out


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
        out += quads_of(assets, elements, textures, rx, ry)
    return out


def quads_of(assets, elements, textures, rx, ry):
    """The faces of a model's {@code elements}, turned like a blockstate (x, then y)."""
    out = []
    if True:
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

MOVES = ('turn', 'spin', 'sway', 'bob', 'move', 'scale', 'keys', 'pivot')


def parse_moves(text):
    moves = []
    for move in text.split('@')[1:]:
        kind, *args = move.split(':')
        if kind not in MOVES:
            sys.exit(f'unknown move @{move}: {", ".join(MOVES)}')
        moves.append((kind, args))
    return moves


def keyed(spec, t):
    """The value the keyframes {@code spec} (T=V,T=V,... with T from 0 to 1 of the clip) give at {@code t}: eased in
    and out from each key to the next, held before the first and after the last."""
    keys = sorted((float(a), float(b)) for a, b in (k.split('=', 1) for k in spec.split(',')))
    if t <= keys[0][0]:
        return keys[0][1]
    for (t0, v0), (t1, v1) in zip(keys, keys[1:]):
        if t <= t1:
            x = (t - t0) / (t1 - t0) if t1 > t0 else 1.0
            return v0 + (v1 - v0) * x * x * (3 - 2 * x)
    return keys[-1][1]


def moved(p, moves, t, pivot=(8, 8, 8), direction=False):
    """Where the point {@code p} is at {@code t} (0 to 1 of the clip) after {@code moves}, each applied to what the
    one before gave; turns and scales go about {@code pivot} (@pivot changes it). A {@code direction} (a normal)
    only turns."""
    p, pivot = list(p), list(pivot)
    for kind, args in moves:
        turn, offset, scale = None, None, None
        if kind == 'pivot':
            pivot = [float(v) for v in args[0].split(',')]
        elif kind == 'turn':
            turn = (args[0], float(args[1]))
        elif kind == 'spin':
            turns = float(args[1]) if len(args) > 1 else 1
            turn = (args[0], (float(args[2]) if len(args) > 2 else 0) + 360 * turns * t)
        elif kind == 'sway':
            cycles = float(args[2]) if len(args) > 2 else 1
            phase = float(args[3]) if len(args) > 3 else 0
            turn = (args[0], float(args[1]) * math.sin(2 * math.pi * (cycles * t + phase)))
        elif kind == 'bob':
            offset = [0.0, 0.0, 0.0]
            offset['xyz'.index(args[0])] = float(args[1]) * (1 - math.cos(2 * math.pi * t)) / 2
        elif kind == 'move':
            offset = [float(v) for v in args[0].split(',')]
        elif kind == 'scale':
            scale = float(args[0])
        elif kind == 'keys':
            what, value = args[0], keyed(args[1], t)
            if what in ('rx', 'ry', 'rz'):
                turn = (what[1], value)
            elif what in ('x', 'y', 'z'):
                offset = [0.0, 0.0, 0.0]
                offset['xyz'.index(what)] = value
            elif what == 's':
                scale = value
            elif what != 'blend':
                sys.exit(f'@keys:{what}: rx, ry, rz (degrees), x, y, z (pixels), s (scale) or blend (0 to 1)')
        if turn:
            m = rot_axis(*turn)
            p = mul(m, p) if direction else [v + o for v, o in zip(mul(m, [c - o for c, o in zip(p, pivot)]), pivot)]
        elif offset and not direction:
            p = [p[i] + offset[i] for i in range(3)]
        elif scale is not None and not direction:
            p = [o + (c - o) * scale for c, o in zip(p, pivot)]
    return p


# ---- particles ----

PARTICLE_KEYS = {'rate': '1', 'at': '0,0,0', 'spread': '2,2,2', 'speed': '0.03', 'up': '0', 'gravity': '0',
                 'friction': '0.98', 'life': '20-40', 'size': '0.05-0.1', 'shrink': '0', 'fade': '0', 'seed': '1',
                 'sprite': 'random', 'tint': ''}


def parse_emitter(assets, text):
    """A particle emitter: fx:NS:NAME[:key=value...] (the sprites from the particle's particles/NAME.json); the rate
    may be keyframes, rate=0=0,0.5=3 (how many a tick through the clip); tint=RRGGBB colours grey sprites."""
    base = text.split('@')[0]
    _, ns, name, *rest = base.split(':')
    options = dict(PARTICLE_KEYS)
    for item in rest:
        key, _, value = item.partition('=')
        if key not in PARTICLE_KEYS:
            sys.exit(f'fx {name}: unknown {key}, one of {", ".join(PARTICLE_KEYS)}')
        options[key] = value
    data = assets.json(f'{ns}/particles/{name}.json')
    if data is None:
        sys.exit(f'no particle {ns}:{name} (particles/{name}.json)')
    tint = '*' + options['tint'].lstrip('#') if options['tint'] else ''
    sprites = [f'{split(ref)[0]}:particle/{split(ref)[1]}{tint}' for ref in data.get('textures', [])]
    vec = lambda key: [float(v) for v in options[key].split(',')]
    span = lambda key: [float(v) for v in options[key].split('-', 1)] * (1 if '-' in options[key] else 2)
    rate = options['rate']
    return {'sprites': sprites, 'rate': (lambda t: keyed(rate, t)) if '=' in rate else (lambda t: float(rate)), 'at': vec('at'), 'spread': vec('spread'),
            'speed': float(options['speed']), 'up': float(options['up']), 'gravity': float(options['gravity']),
            'friction': float(options['friction']), 'life': span('life'), 'size': span('size'),
            'shrink': int(options['shrink']), 'fade': int(options['fade']), 'seed': int(options['seed']),
            'by_age': options['sprite'] == 'age', 'moves': parse_moves(text)}


def simulate(emitter, ticks, pivot):
    """The emitter's particles at every tick of the clip ({@code ticks} of them), as the game moves particles: spawned
    round its spot (which follows its moves), falling with gravity, slowed by friction, shrinking at the end of their
    life. It runs a lifetime first, so the clip starts full. Each: (where in pixels, half size in pixels, sprite)."""
    import random
    rng = random.Random(emitter['seed'])
    warm = int(emitter['life'][1]) + 1
    alive, out = [], []
    for tick in range(-warm, ticks):
        t = (tick % ticks) / ticks
        origin = moved(emitter['at'], emitter['moves'], t, pivot)
        count = max(0.0, emitter['rate'](t))
        for _ in range(int(count) + (1 if rng.random() < count % 1 else 0)):
            pos = [origin[i] + rng.gauss(0, 1) * emitter['spread'][i] / 2 for i in range(3)]
            vel = [rng.gauss(0, 1) * emitter['speed'] * 16 for _ in range(3)]
            vel[1] += emitter['up'] * 16
            life = rng.randint(int(emitter['life'][0]), int(emitter['life'][1]))
            size = rng.uniform(*emitter['size']) * 16
            alive.append({'pos': pos, 'vel': vel, 'age': 0, 'life': life, 'size': size,
                          'sprite': rng.randrange(max(1, len(emitter['sprites'])))})
        for part in alive:
            part['vel'][1] -= 0.04 * emitter['gravity'] * 16
            part['pos'] = [part['pos'][i] + part['vel'][i] for i in range(3)]
            part['vel'] = [v * emitter['friction'] for v in part['vel']]
            part['age'] += 1
            if part['life'] - part['age'] < emitter['shrink']:
                part['size'] *= 0.75
        alive = [part for part in alive if part['age'] < part['life']]
        if tick >= 0:
            shown = []
            for part in alive:
                size = part['size']
                if emitter['fade'] and part['life'] - part['age'] < emitter['fade']:
                    size *= (part['life'] - part['age']) / emitter['fade']
                sprite = part['sprite'] if not emitter['by_age'] else min(
                    len(emitter['sprites']) - 1, part['age'] * len(emitter['sprites']) // part['life'])
                shown.append((part['pos'], size, emitter['sprites'][sprite] if emitter['sprites'] else None))
            out.append(shown)
    return out


def billboards(particles, angles):
    """The particles as squares turned to the camera at {@code angles}, unshaded."""
    _, right, up = camera(*angles)
    out = []
    for pos, half, sprite in particles:
        if sprite is None or half <= 0:
            continue
        r, u = [k * half for k in right], [k * half for k in up]
        pts = [[pos[i] - r[i] + u[i] for i in range(3)], [pos[i] + r[i] + u[i] for i in range(3)],
               [pos[i] + r[i] - u[i] for i in range(3)], [pos[i] - r[i] - u[i] for i in range(3)]]
        out.append((pts, [(0, 0), (16, 0), (16, 16), (0, 16)], sprite, 1.0))
    return out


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

def views_of(text, own=VIEWS):
    """The views {@code text} names (names, YAW/PITCH angles and groups, comma separated): (label, (yaw, pitch))."""
    table = dict(COMPASS, **own)
    out = []
    for name in text.split(','):
        name = name.strip().lower()
        if name in GROUPS:
            out += views_of(GROUPS[name], own)
        elif name in table:
            out.append((name, table[name]))
        elif '/' in name:
            yaw, pitch = name.split('/', 1)
            out.append((name, (float(yaw), max(-90.0, min(90.0, float(pitch))))))
        else:
            sys.exit(f'unknown view {name}: {", ".join(sorted(table) + sorted(GROUPS))} or YAW/PITCH')
    return out


def camera(yaw, pitch):
    y, p = math.radians(yaw), math.radians(max(-90.0, min(90.0, pitch)))
    # from the camera towards the block; yaw 0 looks south, at the block's north side
    fwd = [-math.sin(y) * math.cos(p), -math.sin(p), math.cos(y) * math.cos(p)]
    # the screen's right only turns with the yaw, so straight down and up work too
    right = [-math.cos(y), 0, -math.sin(y)]
    up = cross(right, fwd)
    return fwd, right, up


def project(p, cam, middle=(8, 8, 8)):
    fwd, right, up = cam
    c = [p[i] - middle[i] for i in range(3)]
    return (sum(c[i] * right[i] for i in range(3)), -sum(c[i] * up[i] for i in range(3)),
            sum(c[i] * fwd[i] for i in range(3)))


def faces_away(pts, fwd):
    n = cross(sub(pts[1], pts[0]), sub(pts[2], pts[0]))
    return sum(a * b for a, b in zip(n, fwd)) < -1e-9


def render(assets, faces, angles, size, scale, tick=0, middle=(8, 8, 8), label=None, one_sided=False):
    """The faces seen from {@code angles} (yaw, pitch), {@code size} pixels square, {@code label} in the corner."""
    cam = camera(*angles)
    img = [[BACKGROUND] * size for _ in range(size)]
    depth = [[1e9] * size for _ in range(size)]
    translucent = []
    for pts, uvs, tex_ref, shade in faces:
        if one_sided and faces_away(pts, cam[0]):
            continue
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
    if label:
        write_label(img, label)
    return img


# a 3x5 pixel font for the view labels
FONT = dict(zip('abcdefghijklmnopqrstuvwxyz0123456789/-. ', [g.split(',') for g in (
    '.#.,#.#,###,#.#,#.#|##.,#.#,##.,#.#,##.|.##,#..,#..,#..,.##|##.,#.#,#.#,#.#,##.|###,#..,##.,#..,###|'
    '###,#..,##.,#..,#..|.##,#..,#.#,#.#,.##|#.#,#.#,###,#.#,#.#|###,.#.,.#.,.#.,###|..#,..#,..#,#.#,.#.|'
    '#.#,#.#,##.,#.#,#.#|#..,#..,#..,#..,###|#.#,###,###,#.#,#.#|##.,#.#,#.#,#.#,#.#|.#.,#.#,#.#,#.#,.#.|'
    '##.,#.#,##.,#..,#..|.#.,#.#,#.#,##.,.##|##.,#.#,##.,#.#,#.#|.##,#..,.#.,..#,##.|###,.#.,.#.,.#.,.#.|'
    '#.#,#.#,#.#,#.#,###|#.#,#.#,#.#,#.#,.#.|#.#,#.#,###,###,#.#|#.#,#.#,.#.,#.#,#.#|#.#,#.#,.#.,.#.,.#.|'
    '###,..#,.#.,#..,###|###,#.#,#.#,#.#,###|.#.,##.,.#.,.#.,###|##.,..#,.#.,#..,###|##.,..#,.#.,..#,##.|'
    '#.#,#.#,###,..#,..#|###,#..,##.,..#,##.|.##,#..,###,#.#,###|###,..#,.#.,.#.,.#.|###,#.#,###,#.#,###|'
    '###,#.#,###,..#,##.|..#,..#,.#.,#..,#..|...,...,###,...,...|...,...,...,...,.#.|...,...,...,...,...'
).split('|')]))


def write_label(img, text, colour=(150, 146, 162), scale=2):
    x0 = y0 = 4
    for i, char in enumerate(text.lower()):
        for gy, row in enumerate(FONT.get(char, FONT[' '])):
            for gx, bit in enumerate(row):
                if bit == '#':
                    for dy in range(scale):
                        for dx in range(scale):
                            x, y = x0 + (i * 4 + gx) * scale + dx, y0 + gy * scale + dy
                            if 0 <= y < len(img) and 0 <= x < len(img[0]):
                                img[y][x] = colour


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


def layout(models, columns):
    """Each model's pictures (a list per model), wrapped after {@code columns}, every model on rows of its own."""
    height, width = len(models[0][0]), len(models[0][0][0])
    blank = [[BACKGROUND] * width for _ in range(height)]
    pictures = []
    for drawn in models:
        pictures += drawn + [blank] * (-len(drawn) % columns)
    return sheet(pictures, columns)


def fit(faces, angles, size, middle=(8, 8, 8), least=8.0):
    """One scale for every view ({@code angles}: (yaw, pitch) each), so the model fills the picture with a margin."""
    extent = least
    for view in angles:
        cam = camera(*view)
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


def turntable(args):
    """How many times the camera goes round the model in the clip (--turntable, --turns), 0 for not at all."""
    if '--turntable' not in args:
        return 0
    args.remove('--turntable')
    return float(option(args, '--turns', '1'))


def angles_for(views, turns):
    """Every angle a view is seen from in the clip: the views, and with a turntable every 30 degrees round too."""
    if not turns:
        return [angles for _, angles in views]
    return [(yaw + offset, pitch) for _, (yaw, pitch) in views for offset in range(0, 360, 30)]


def main():
    args = sys.argv[1:]
    named = '--views' in args
    views = views_of(option(args, '--views', 'front,back'))
    turns = turntable(args)
    # a view's name says where the camera is: not while it goes round
    named = named and not turns
    columns = min(len(views), int(option(args, '--columns', '5')))
    size = int(option(args, '--size', '240'))
    state = dict(p.split('=', 1) for p in option(args, '--state', '').split(',') if '=' in p)
    extra_jars = option(args, '--jar', many=True)
    extra_assets = option(args, '--assets', many=True)
    animated = turns or '--frames' in args or args and args[0].endswith(('.mp4', '.gif'))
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
        scale = min(fit(at_time(pieces, t), angles_for(views, turns), size) for t in (0, 0.25, 0.5, 0.75))
        rows.append((pieces, scale))
    pictures = []
    for frame in range(frames):
        t, tick = frame / frames, frame * 20 / fps
        drawn = []
        for pieces, scale in rows:
            faces = at_time(pieces, t)
            spin = 360 * turns * t
            drawn.append([render(assets, faces, (yaw + spin, pitch), size, scale, tick,
                                 label=name if named else None, one_sided=True) for name, (yaw, pitch) in views])
        pictures.append(png_bytes(layout(drawn, columns)))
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
