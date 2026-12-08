"""Renders a bee texture (and its glow) on the vanilla bee model, as the game draws it, for previews of the bee
palettes (tools/bee_palette.py). The parts are vanilla's AdultBeeModel: Minecraft's model coordinates, pixels, y down.
"""
import math

WING_YAW = 0.2618
# name, parent, pivot (x, y, z), rotation (x, y, z radians), cubes: (texture u, v), corner, size, inflate, mirror
PARTS = [
    ('bone', None, (0, 19, 0), (0, 0, 0), []),
    ('body', 'bone', (0, 0, 0), (0, 0, 0), [((0, 0), (-3.5, -4, -5), (7, 7, 10), 0, False)]),
    ('stinger', 'body', (0, 0, 0), (0, 0, 0), [((26, 7), (0, -1, 5), (0, 1, 2), 0, False)]),
    ('left_antenna', 'body', (0, -2, -5), (0, 0, 0), [((2, 0), (1.5, -2, -3), (1, 2, 3), 0, False)]),
    ('right_antenna', 'body', (0, -2, -5), (0, 0, 0), [((2, 3), (-2.5, -2, -3), (1, 2, 3), 0, False)]),
    ('right_wing', 'bone', (-1.5, -4, -3), (0, -WING_YAW, 0), [((0, 18), (-9, 0, 0), (9, 0, 6), 0.001, False)]),
    ('left_wing', 'bone', (1.5, -4, -3), (0, WING_YAW, 0), [((0, 18), (0, 0, 0), (9, 0, 6), 0.001, True)]),
    ('front_legs', 'bone', (1.5, 3, -2), (0, 0, 0), [((26, 1), (-5, 0, 0), (7, 2, 0), 0, False)]),
    ('middle_legs', 'bone', (1.5, 3, 0), (0, 0, 0), [((26, 3), (-5, 0, 0), (7, 2, 0), 0, False)]),
    ('back_legs', 'bone', (1.5, 3, 2), (0, 0, 0), [((26, 5), (-5, 0, 0), (7, 2, 0), 0, False)]),
]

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
