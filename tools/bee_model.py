"""The variant bee model: writes art/bee.bbmodel (open it in Blockbench), the placeholder textures for each variant
(textures/entity/bee/<variant>/bee.png and bee_glow.png), and with --preview <png> a render of them all.

Run: python3 -I tools/bee_model.py [--preview out.png]

One model for every variant bee; a variant is only a palette (PALETTES), so a new one is a new palette entry. The model
is the vanilla bee (same parts, places and texture spots, so vanilla's bee animation drives it) with a fungus cap on
top. Coordinates here are Minecraft's model ones (pixels, y down), as Blockbench's "Java Class" export writes them.
"""
import base64
import colorsys
import json
import math
import os
import random
import struct
import sys
import uuid
import zlib

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURES = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures', 'entity', 'bee')
BBMODEL = os.path.join(REPO, 'art', 'bee.bbmodel')
SIZE = 64

WING_YAW = 0.2618
# name, parent, pivot (x, y, z), rotation (x, y, z radians), cubes: (texture u, v), corner, size, inflate, mirror
PARTS = [
    ('bone', None, (0, 19, 0), (0, 0, 0), []),
    ('body', 'bone', (0, 0, 0), (0, 0, 0), [((0, 0), (-3.5, -4, -5), (7, 7, 10), 0, False)]),
    ('stinger', 'body', (0, 0, 0), (0, 0, 0), [((26, 7), (0, -1, 5), (0, 1, 2), 0, False)]),
    ('left_antenna', 'body', (0, -2, -5), (0, 0, 0), [((2, 0), (1.5, -2, -3), (1, 2, 3), 0, False)]),
    ('right_antenna', 'body', (0, -2, -5), (0, 0, 0), [((2, 3), (-2.5, -2, -3), (1, 2, 3), 0, False)]),
    ('cap', 'body', (0, -4, -1.5), (-0.2618, 0, 0.1745),
     [((20, 32), (-0.5, -2, -0.5), (1, 2, 1), 0, False), ((0, 32), (-2.5, -3, -2.5), (5, 1, 5), 0, False),
      ((0, 38), (-1.5, -4, -1.5), (3, 1, 3), 0, False)]),
    ('right_wing', 'bone', (-1.5, -4, -3), (0, -WING_YAW, 0), [((0, 18), (-9, 0, 0), (9, 0, 6), 0.001, False)]),
    ('left_wing', 'bone', (1.5, -4, -3), (0, WING_YAW, 0), [((0, 18), (0, 0, 0), (9, 0, 6), 0.001, True)]),
    ('front_legs', 'bone', (1.5, 3, -2), (0, 0, 0), [((26, 1), (-5, 0, 0), (7, 2, 0), 0, False)]),
    ('middle_legs', 'bone', (1.5, 3, 0), (0, 0, 0), [((26, 3), (-5, 0, 0), (7, 2, 0), 0, False)]),
    ('back_legs', 'bone', (1.5, 3, 2), (0, 0, 0), [((26, 5), (-5, 0, 0), (7, 2, 0), 0, False)]),
]


def hsv(h, s, v, a=255):
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360, s, v)
    return (round(r * 255), round(g * 255), round(b * 255), a)


# Hue-shifted ramps: warm shades lean red, cool shades lean blue.
PALETTES = {
    'crimson': {
        'fur': [hsv(6, .66, .80), hsv(354, .72, .62), hsv(346, .78, .42)],
        'band': [hsv(350, .55, .26), hsv(345, .55, .15)],
        'glow': [hsv(48, .75, 1), hsv(30, .9, 1), hsv(12, .92, .92)],
        'eye': hsv(340, .4, .10),
        'wing': [hsv(22, .45, 1, 105), hsv(8, .7, .45, 215), hsv(14, .6, .75, 160)],
        'cap': [hsv(2, .7, .84), hsv(352, .78, .64), hsv(344, .8, .40), hsv(44, .8, 1)],
        'stem': [hsv(20, .25, .80), hsv(8, .35, .56)],
        'eyes': 'spark',
        'band_glow': 0.18,
    },
    'warped': {
        'fur': [hsv(168, .55, .74), hsv(178, .62, .56), hsv(192, .7, .38)],
        'band': [hsv(205, .5, .24), hsv(215, .55, .14)],
        'glow': [hsv(165, .55, 1), hsv(178, .75, 1), hsv(195, .85, .9)],
        'eye': hsv(220, .45, .10),
        'wing': [hsv(180, .35, 1, 100), hsv(200, .65, .45, 215), hsv(190, .55, .75, 160)],
        'cap': [hsv(170, .6, .74), hsv(178, .7, .56), hsv(192, .75, .38), hsv(28, .85, 1)],
        'stem': [hsv(185, .25, .74), hsv(200, .35, .50)],
        'eyes': 'spark',
        'band_glow': 0.18,
    },
    'end': {
        'fur': [hsv(58, .18, .97), hsv(52, .27, .88), hsv(40, .38, .68)],
        'band': [hsv(285, .45, .55), hsv(268, .55, .36)],
        'glow': [hsv(300, .35, 1), hsv(292, .6, 1), hsv(275, .75, .85)],
        'eye': hsv(265, .5, .12),
        'wing': [hsv(265, .06, 1, 120), hsv(280, .35, .75, 205), hsv(275, .2, .9, 150)],
        'cap': [hsv(300, .3, .86), hsv(285, .45, .66), hsv(268, .55, .45), hsv(300, .2, 1)],
        'stem': [hsv(285, .3, .70), hsv(268, .45, .50)],
        'eyes': 'ender',
        'band_glow': 0.1,
    },
}
CLEAR = (0, 0, 0, 0)

WING = ["..######.",
        ".########",
        "#########",
        "#########",
        ".########",
        "..#####.."]


def paint(variant):
    """The texture and the glow texture (only what glows) of a variant."""
    p = PALETTES[variant]
    rnd = random.Random(variant)
    tex = [[CLEAR] * SIZE for _ in range(SIZE)]
    glow = [[CLEAR] * SIZE for _ in range(SIZE)]

    def put(x, y, color, lit=None):
        tex[y][x] = color
        if lit:
            glow[y][x] = lit

    def fur(shade):
        """A fur pixel: shade 0 light .. 2 dark, a little noise."""
        shade = max(0, min(2, shade + (1 if rnd.random() < 0.2 else 0) - (1 if rnd.random() < 0.15 else 0)))
        return p['fur'][shade]

    def band_pixel(x, y, shade):
        if rnd.random() < p['band_glow']:
            put(x, y, p['glow'][1 + (rnd.random() < 0.4)], p['glow'][rnd.random() < 0.5])
        else:
            put(x, y, p['band'][shade if rnd.random() < 0.8 else 1 - shade])

    def body(x, y, along, shade):
        """A pixel of the body, along = 0 at the face .. 9 at the tail: two dark bands."""
        if along in (3, 4, 7, 8):
            band_pixel(x, y, 0 if shade == 0 else 1)
        else:
            put(x, y, fur(shade))

    # body box at (0, 0), 7 x 7 x 10: top, belly, left (-x), right (+x), face, back
    for r in range(10):
        for c in range(7):
            body(10 + c, r, 9 - r, 0)
            body(17 + c, r, 9 - r, 2)
    for c in range(10):
        for row in range(7):
            shade = 0 if row < 2 else 1 if row < 5 else 2
            body(c, 10 + row, 9 - c, shade)
            body(17 + c, 10 + row, c, shade)
    for row in range(7):
        for c in range(7):
            put(10 + c, 10 + row, fur(0 if row < 2 else 1))
            put(27 + c, 10 + row, fur(1 if row < 4 else 2))
    put(30, 13, p['band'][1])
    # the face: eyes on both sides
    if p['eyes'] == 'ender':
        for c in (0, 1, 2, 4, 5, 6):
            put(10 + c, 13, p['glow'][1], p['glow'][0])
            put(10 + c, 12, p['eye'])
            put(10 + c, 14, p['eye'])
    else:
        for c in (0, 1, 5, 6):
            for row in (1, 2, 3):
                put(10 + c, 10 + row, p['eye'])
        for c in (1, 5):
            put(10 + c, 12, p['glow'][0], p['glow'][0])
    put(13, 15, p['band'][1])

    # antennae (2, 0) and (2, 3), 1 x 2 x 3, sharing a corner of the texture
    for y in range(0, 8):
        for x in range(2, 10):
            put(x, y, p['band'][0])
    for x, y in ((5, 3), (5, 4), (5, 6), (5, 7)):
        put(x, y, p['glow'][1], p['glow'][1])

    # legs (26, 1 / 3 / 5), 7 x 2 flat: two legs a side, front and back faces
    for strip in (1, 3, 5):
        for base in (26, 33):
            for c in (1, 2, 4, 5):
                for row in (0, 1):
                    put(base + c, strip + row, p['band'][row])

    # stinger (26, 7), 0 x 1 x 2: both sides on row 9, tip at x 26 and 29
    for x in range(26, 30):
        put(x, 9, p['band'][1])
    put(26, 9, p['glow'][2], p['glow'][2])
    put(29, 9, p['glow'][2], p['glow'][2])

    # wings (0, 18), 9 x 0 x 6: top at x 6, bottom at x 15; column 0 the tip, row 0 the trailing edge
    fill, edge, vein = p['wing']
    for x0 in (6, 15):
        for r, line in enumerate(WING):
            for c, ch in enumerate(line):
                if ch != '#':
                    continue
                inside = all(0 <= r + dr < 6 and 0 <= c + dc < 9 and WING[r + dr][c + dc] == '#'
                             for dr, dc in ((-1, 0), (1, 0), (0, -1), (0, 1)))
                color = fill if inside else edge
                if inside and (r == 3 and c > 1 or c == 5 and r in (1, 2)):
                    color = vein
                put(x0 + c, 18 + r, color)

    # cap: brim (0, 32), 5 x 1 x 5: top (5, 32), underside (10, 32), sides row 37; dome (0, 38), 3 x 1 x 3: top
    # (3, 38), sides row 41; stem (20, 32), 1 x 2 x 1: top (21, 32), sides rows 33-34
    cap_light, cap_mid, cap_dark, spot = p['cap']
    for r in range(5):
        for c in range(5):
            ring = r in (0, 4) or c in (0, 4)
            put(5 + c, 32 + r, spot if ring and (c + 2 * r) % 4 == 1 else cap_mid if ring else cap_light)
            put(10 + c, 32 + r, cap_dark if ring else p['stem'][1])
    for c in range(20):
        put(c, 37, spot if c % 5 == 2 else cap_dark)
    for r in range(3):
        for c in range(3):
            put(3 + c, 38 + r, spot if (c, r) == (1, 1) else cap_light)
            put(6 + c, 38 + r, cap_mid)
    for c in range(12):
        put(c, 41, cap_mid)
    for x in range(20, 24):
        for y in range(32, 35):
            put(x, y, p['stem'][0] if y < 34 else p['stem'][1])
    return tex, glow


def png_bytes(rows):
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(data)


# --- Blockbench ---------------------------------------------------------------------------------------------------
# Blockbench's Java export (modded_entity, Mojang mappings, flip_y) turns a group origin o (parent origin p) into
# x = -(o - p).x, y = -(o - p).y (+ 24 at the root), z = (o - p).z; a rotation r into (-r.x, -r.y, r.z) in radians;
# a cube into x = o.x - to.x, y = o.y - from.y - size.y, z = from.z - o.z. These invert that.

def bb_origins():
    origins = {}
    for name, parent, (px, py, pz), _, _ in PARTS:
        if parent is None:
            origins[name] = (-px, 24 - py, pz)
        else:
            ox, oy, oz = origins[parent]
            origins[name] = (ox - px, oy - py, oz + pz)
    return origins


def bb_faces(u, v, size, mirror):
    w, h, d = size
    faces = {'east': [u, v + d, u + d, v + d + h], 'north': [u + d, v + d, u + d + w, v + d + h],
             'west': [u + d + w, v + d, u + 2 * d + w, v + d + h],
             'south': [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h],
             'up': [u + d + w, v + d, u + d, v], 'down': [u + d + 2 * w, v, u + d + w, v + d]}
    if mirror:
        faces['east'], faces['west'] = faces['west'], faces['east']
        faces = {k: [a[2], a[1], a[0], a[3]] for k, a in faces.items()}
    return {k: {'uv': a, 'texture': 0} for k, a in faces.items()}


def bbmodel(textures):
    origins = bb_origins()
    ids = {}

    def uid(key):
        return ids.setdefault(key, str(uuid.uuid5(uuid.NAMESPACE_URL, 'create_sticky/bee/' + key)))

    elements, groups = [], {}
    for name, parent, _, (rx, ry, rz), cubes in PARTS:
        ox, oy, oz = origins[name]
        group = {'name': name, 'origin': [ox, oy, oz], 'color': 0, 'uuid': uid(name), 'export': True,
                 'mirror_uv': False, 'isOpen': True, 'locked': False, 'visibility': True, 'autouv': 0, 'children': []}
        if (rx, ry, rz) != (0, 0, 0):
            group['rotation'] = [round(-math.degrees(rx), 3), round(-math.degrees(ry), 3), round(math.degrees(rz), 3)]
        groups[name] = group
        for i, ((u, v), (x, y, z), (dx, dy, dz), inflate, mirror) in enumerate(cubes):
            to_x = ox - x
            from_y = oy - y - dy
            from_z = oz + z
            cube = {'name': name if len(cubes) == 1 else f'{name}_{i}', 'box_uv': True, 'rescale': False,
                    'locked': False, 'render_order': 'default', 'allow_mirror_modeling': True,
                    'from': [to_x - dx, from_y, from_z], 'to': [to_x, from_y + dy, from_z + dz], 'autouv': 0,
                    'color': i, 'inflate': inflate, 'origin': [ox, oy, oz], 'uv_offset': [u, v],
                    'mirror_uv': mirror, 'faces': bb_faces(u, v, (dx, dy, dz), mirror), 'type': 'cube',
                    'uuid': uid(f'{name}/{i}')}
            elements.append(cube)
            group['children'].append(cube['uuid'])
        if parent is not None:
            groups[parent]['children'].append(group)
    check(elements, groups)
    model = {
        'meta': {'format_version': '4.10', 'model_format': 'modded_entity', 'box_uv': True},
        'name': 'sticky_bee', 'model_identifier': '', 'modded_entity_entity_class': 'BeeRenderState',
        'modded_entity_version': '1.17', 'modded_entity_flip_y': True, 'visible_box': [1, 1, 0],
        'variable_placeholders': '', 'variable_placeholder_buttons': [], 'timeline_setups': [],
        'unhandled_root_fields': {}, 'resolution': {'width': SIZE, 'height': SIZE},
        'elements': elements, 'outliner': [groups[PARTS[0][0]]], 'textures': [],
    }
    for variant, data in textures:
        path = os.path.join(TEXTURES, variant, 'bee.png')
        model['textures'].append({
            'path': path, 'name': f'{variant}.png', 'folder': '', 'namespace': '', 'id': str(len(model['textures'])),
            'width': SIZE, 'height': SIZE, 'uv_width': SIZE, 'uv_height': SIZE, 'particle': False,
            'use_as_default': False, 'layers_enabled': False, 'sync_to_project': '', 'render_mode': 'default',
            'render_sides': 'auto', 'frame_time': 1, 'frame_order_type': 'loop', 'frame_order': '',
            'frame_interpolate': False, 'visible': True, 'internal': False, 'saved': True, 'uuid': uid('tex/' + variant),
            'relative_path': os.path.relpath(path, os.path.dirname(BBMODEL)),
            'source': 'data:image/png;base64,' + base64.b64encode(data).decode()})
    return model


def check(elements, groups):
    """Runs Blockbench's export formulas on the groups and cubes made, and compares with PARTS."""
    by_uuid = {e['uuid']: e for e in elements}
    parents = {}
    for g in groups.values():
        for child in g['children']:
            if isinstance(child, dict):
                parents[child['name']] = g
    for name, parent, pivot, rot, cubes in PARTS:
        g = groups[name]
        o = g['origin']
        p = parents[name]['origin'] if name in parents else (0, 0, 0)
        got = (-(o[0] - p[0]), -(o[1] - p[1]) + (24 if name not in parents else 0), o[2] - p[2])
        assert all(abs(a - b) < 1e-6 for a, b in zip(got, pivot)), (name, got, pivot)
        r = g.get('rotation', [0, 0, 0])
        got_rot = (math.radians(-r[0]), math.radians(-r[1]), math.radians(r[2]))
        assert all(abs(a - b) < 1e-4 for a, b in zip(got_rot, rot)), (name, got_rot, rot)
        cube_ids = [c for c in g['children'] if isinstance(c, str)]
        for cube_id, (_, corner, size, _, _) in zip(cube_ids, cubes):
            e = by_uuid[cube_id]
            got = (o[0] - e['to'][0], o[1] - e['from'][1] - (e['to'][1] - e['from'][1]), e['from'][2] - o[2])
            assert all(abs(a - b) < 1e-6 for a, b in zip(got, corner)), (name, got, corner)


# --- Preview ------------------------------------------------------------------------------------------------------
# Vanilla's ModelPart.Cube faces (vertices, texture rectangle), rendered as the game does: parts posed, then the
# entity flipped (x, 24 - y, -z) and lit from above.

def mat_rot(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    mx = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    my = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    mz = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    return mul3(mz, mul3(my, mx))


def mul3(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def apply(m, t, v):
    return [sum(m[i][k] * v[k] for k in range(3)) + t[i] for i in range(3)]


def part_poses():
    poses = {}
    for name, parent, pivot, rot, _ in PARTS:
        m, t = mat_rot(*rot), list(pivot)
        if parent is not None:
            pm, pt = poses[parent]
            t = apply(pm, pt, t)
            m = mul3(pm, m)
        poses[name] = (m, t)
    return poses


def cube_faces(u, v, corner, size, inflate, mirror):
    (x0, y0, z0), (w, h, d) = corner, size
    x1, y1, z1 = x0 + w + inflate, y0 + h + inflate, z0 + d + inflate
    x0, y0, z0 = x0 - inflate, y0 - inflate, z0 - inflate
    if mirror:
        x0, x1 = x1, x0
    p = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1),
         (x0, y1, z1)]
    u0, u1, u2, u3, u4, u5 = u, u + d, u + d + w, u + d + w + w, u + d + w + d, u + d + w + d + w
    v0, v1, v2 = v, v + d, v + d + h
    faces = [((5, 4, 0, 1), u1, v0, u2, v1), ((2, 3, 7, 6), u2, v1, u3, v0), ((0, 4, 7, 3), u0, v1, u1, v2),
             ((1, 0, 3, 2), u1, v1, u2, v2), ((5, 1, 2, 6), u2, v1, u4, v2), ((4, 5, 6, 7), u4, v1, u5, v2)]
    out = []
    for idx, ua, va, ub, vb in faces:
        uvs = [(ub, va), (ua, va), (ua, vb), (ub, vb)]
        out.append([(p[i], uv) for i, uv in zip(idx, uvs)])
    return out


def render(tex, glow, yaw, pitch, scale=15, size=(400, 320)):
    w, h = size
    img = [[(46, 44, 52)] * w for _ in range(h)]
    depth = [[1e9] * w for _ in range(h)]
    cy_, sy_, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
    right = (cy_, 0, -sy_)
    fwd = (sy_ * cp, -sp, cy_ * cp)
    up = (fwd[1] * right[2] - fwd[2] * right[1], fwd[2] * right[0] - fwd[0] * right[2],
          fwd[0] * right[1] - fwd[1] * right[0])
    light = (0.35, 0.85, -0.4)
    poses = part_poses()
    tris = []
    for name, _, _, _, cubes in PARTS:
        m, t = poses[name]
        for (u, v), corner, sz, inflate, mirror in cubes:
            for face in cube_faces(u, v, corner, sz, inflate, mirror):
                pts = []
                for pos, uv in face:
                    x, y, z = apply(m, t, pos)
                    world = (x, 24 - y, -z)
                    pts.append((world, uv))
                a, b, c = (pts[i][0] for i in range(3))
                n = cross(sub(b, a), sub(c, a))
                ln = math.sqrt(sum(k * k for k in n)) or 1
                n = [k / ln for k in n]
                shade = 0.55 + 0.45 * abs(sum(n[i] * light[i] for i in range(3)) / 1.13)
                scr = []
                for world, uv in pts:
                    sx = sum(world[i] * right[i] for i in range(3)) * scale + w / 2
                    sy = -sum(world[i] * up[i] for i in range(3)) * scale + h * 0.78
                    sd = sum(world[i] * fwd[i] for i in range(3))
                    scr.append((sx, sy, sd, uv[0], uv[1]))
                us = [q[3] for q in scr]
                vs = [q[4] for q in scr]
                box = (min(us), min(vs), max(us) - 1e-3, max(vs) - 1e-3)
                if box[2] < box[0] or box[3] < box[1]:
                    continue
                tris.append((scr[0], scr[1], scr[2], shade, box))
                tris.append((scr[0], scr[2], scr[3], shade, box))
    translucent = []
    for tri in tris:
        raster(tri, tex, glow, img, depth, w, h, translucent)
    translucent.sort(key=lambda px: -px[2])
    for x, y, d, color in translucent:
        if d < depth[y][x]:
            r, g, b = img[y][x]
            a = color[3] / 255
            img[y][x] = (round(color[0] * a + r * (1 - a)), round(color[1] * a + g * (1 - a)),
                         round(color[2] * a + b * (1 - a)))
    return img


def sub(a, b):
    return [a[i] - b[i] for i in range(3)]


def cross(a, b):
    return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]


def raster(tri, tex, glow, img, depth, w, h, translucent):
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


def main():
    made = []
    for variant in PALETTES:
        tex, glow = paint(variant)
        data = png_bytes(tex)
        write(os.path.join(TEXTURES, variant, 'bee.png'), data)
        write(os.path.join(TEXTURES, variant, 'bee_glow.png'), png_bytes(glow))
        made.append((variant, data, tex, glow))
    write(BBMODEL, (json.dumps(bbmodel([(v, d) for v, d, _, _ in made]), indent=1) + '\n').encode())
    if '--preview' in sys.argv:
        out = sys.argv[sys.argv.index('--preview') + 1]
        views = []
        for yaw, pitch in ((math.radians(215), math.radians(22)), (math.radians(110), math.radians(12))):
            for _, _, tex, glow in made:
                views.append(render(tex, glow, yaw, pitch))
        write(out, png_bytes(sheet(views, len(made))))


if __name__ == '__main__':
    main()
