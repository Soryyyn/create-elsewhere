"""Draws the pictures of the void's creatures next to this file: python3 -I draw.py [NAME ...] [--stills]

For each one a still (calm, and what it does) and a looping clip, and sizes.png with all nine beside a player."""
import math
import os
import random
import sys
from multiprocessing import Pool

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import creatures as c  # noqa: E402
from kit import HERE, bp, draw, frame_of, save  # noqa: E402

LAYERS = {'shallows': ((0x2C, 0x5F, 0x8C), (0x12, 0x26, 0x4C), (0x8B, 0xDC, 0xF7)), 'lightless': ((0x35, 0x2A, 0x5C), (0x14, 0x0F, 0x26), (0xF3, 0xAF, 0x7B)),
          'horizon': ((0x5A, 0x1A, 0x2C), (0x1C, 0x07, 0x10), (0x81, 0xF7, 0xB0))}
AMBIENT = {'shallows': 1.0, 'lightless': 0.95, 'horizon': 1.0}
FRAMES, FPS = 40, 13
YOU = c.player()


def air(layer, w, h):
    """The layer's air, lighter above; the Event Horizon has its whirl of stars."""
    top, low, _ = LAYERS[layer]
    rows = [[tuple(round(a + (b - a) * y / h) for a, b in zip(top, low))] * w for y in range(h)]
    rng = random.Random(5)
    if layer == 'horizon':
        for _ in range(w * h // 170):
            turn, far = rng.uniform(0, 6.28), rng.uniform(0.05, 1.2)
            x, y = w / 2 + math.cos(turn + far * 3) * far * w * 0.7, h * 0.62 + math.sin(turn + far * 3) * far * h * 0.45
            x, y = (rng.uniform(0, w), rng.uniform(0, h)) if rng.random() < 0.35 else (x, y)
            colour = rng.choice([(255, 226, 214), (255, 150, 140), (214, 90, 100), (129, 247, 176), (247, 180, 219)])
            size = 2 if rng.random() < 0.3 else 1
            for dy in range(size):
                for dx in range(size):
                    if 0 <= int(y) + dy < h and 0 <= int(x) + dx < w:
                        rows[int(y) + dy][int(x) + dx] = colour
    return rows


# ---- a scene each: what is in it at t, and what the picture is framed round ----

def you(at, yaw=0):
    return YOU.faces(at=at, yaw=yaw)


def plumbline():
    mob, pose = c.plumbline()
    roof = c.block('block/driftstone', 150, 26, 150)
    vines = [(c.crossed('block/plumbvine_plant', high), at) for high, at in ((120, (52, 40)), (150, (-50, 34)), (96, (-34, -52)), (136, (40, -46)), (70, (4, 62)), (110, (-62, -8)))]

    def scene(t):
        return mob.faces(pose(t)) + roof.faces(at=(0, 60, 0)) + [f for v, (x, z) in vines for f in v.faces(at=(x, 34, z))] + you((26, -88, 44), 200)
    return scene, lambda: mob.faces(pose(0)) + mob.faces(pose(0.5)) + roof.faces(at=(0, 48, 0))


def upgazer():
    mob, pose = c.upgazer()
    school = [((0, 0, 0), 12, 0.0), ((-46, 18, -26), -14, 0.05), ((44, 24, -34), 30, 0.09), ((-30, -26, 26), 4, 0.13), ((40, -20, 22), -20, 0.17)]

    def scene(t):
        return [f for at, yaw, late in school for f in mob.faces(pose(t, late), at=at, yaw=yaw)] + you((2, 18, -62))
    return scene, lambda: scene(0)


def tenant():
    mob, pose = c.tenant()
    return (lambda t: mob.faces(pose(t)) + you((50, 14, -20), 20)), (lambda: mob.faces(pose(0)) + mob.faces(pose(0.6)) + you((50, 14, -20)))


def afterglow():
    mob, pose = c.afterglow()
    return (lambda t: mob.faces(pose(t)) + you((-4, 6, 112), 170)), (lambda: mob.faces(pose(0)) + mob.faces(pose(0.6)) + you((0, 6, 112)))


def tally():
    mob, pose = c.tally()
    return (lambda t: mob.faces(pose(t)) + you((62, -232, 20), 20)), (lambda: mob.faces(pose(0)) + mob.faces(pose(0.5)) + you((62, -232, 20)))


def landing():
    mob, pose = c.landing()
    lift = c.gondola()
    return (lambda t: mob.faces(pose(t)) + lift.faces(at=(0, 6, 0)) + you((4, 25, 6), 150)), (lambda: mob.faces(pose(0)) + mob.faces(pose(0.7)))


def vacancy():
    mob, pose = c.vacancy()
    return (lambda t: mob.faces(pose(t))), (lambda: mob.faces(pose(0)) + mob.faces(pose(0.6)))


def drawn():
    mob, pose = c.drawn()
    row = [((-92, 8, 22), 0.30), ((-48, -4, -8), 0.10), ((0, 6, -20), 0.42), ((48, -8, -6), 0.0), ((90, 4, 26), 0.2)]

    def scene(t):
        return [f for at, late in row for f in mob.faces(pose(t, late), at=at, yaw=180 - at[0] * 0.25)]
    return scene, lambda: scene(0)


def drawn_near(t):
    mob, pose = c.drawn()
    return mob.faces(pose(0.4, 0, 0, 1 if t > 0.5 else 0), at=(0, 0, 0), yaw=-6) + you((34, -18, 0))


def wake():
    mob, pose = c.wake()
    return (lambda t: mob.faces(pose(t), scale=4) + you((150, 30, 130), 60)), (lambda: mob.faces(pose(0), scale=4) + mob.faces(pose(0.6), scale=4))


# layer, scene, view, clip size, still panel size, calm and awake moments with their captions
SHEET = {
    'plumbline': ('shallows', plumbline, (152, -6), (320, 480), (420, 600), (0.05, 'vines'), (0.6, 'not vines')),
    'upgazer': ('shallows', upgazer, (152, 14), (420, 340), (520, 420), (0.05, 'nothing below you'), (0.7, 'something below you')),
    'tenant': ('shallows', tenant, (150, 2), (400, 360), (500, 440), (0.02, 'a driftbell'), (0.6, 'the tenant')),
    'afterglow': ('lightless', afterglow, (112, 12), (480, 300), (640, 400), (0.05, 'what you see'), (0.6, 'what it does')),
    'tally': ('lightless', tally, (160, 4), (280, 600), (330, 760), (0.05, 'asleep'), (0.75, 'counting')),
    'landing': ('lightless', landing, (150, 24), (440, 420), (560, 520), (0.1, 'a place to land'), (0.72, 'closed')),
    'vacancy': ('horizon', vacancy, (162, 6), (380, 400), (480, 500), (0.1, 'a hole in the stars'), (0.66, 'it has found you')),
    'drawn': ('horizon', drawn, (180, 5), (460, 320), (560, 420), (0.05, 'they look at the hole'), (0.85, 'they look at you')),
    'wake': ('horizon', wake, (118, 12), (560, 280), (760, 380), (0.1, 'dead'), (0.7, 'awake')),
}


def shot(job):
    name, t, w, h, text = job
    layer, make, view, *_ = SHEET[name]
    if text == 'near':
        near = [drawn_near(k) for k in (0, 1)]
        faces, around, view = near[1], near[0] + near[1], (165, 6)
        text = 'one of them'
    else:
        scene, subject = make()
        faces, around = scene(t), subject()
    dim = AMBIENT[layer]
    empty = air(layer, w, h)
    img = draw([(p, u, x, light * dim) for p, u, x, light in faces], view, w, h, frame_of(around, view, w, h), empty)
    drawn_ = sum(img[y][x] != empty[y][x] for y in range(h) for x in range(w)) / (w * h)
    if text:
        bp.write_label(img, text, LAYERS[layer][2], 3)
    return img, drawn_


def sizes(w=1500, h=760):
    """All nine at one scale, seen level from the front or the side."""
    at, faces, labels = 0, [], []
    rows = [[('plumbline', c.plumbline, 0.6, 1, 0), ('upgazer', c.upgazer, 0, 1, 40), ('tenant', c.tenant, 0.6, 1, 0), ('afterglow', c.afterglow, 0.1, 1, 80), ('tally', c.tally, 0.5, 2.4, 0),
             ('landing', c.landing, 0.1, 1, 0), ('vacancy', c.vacancy, 0.6, 1, 0), ('drawn', c.drawn, 0.4, 1, 0)], [('wake', c.wake, 0.7, 4, 82)]]
    down = 0
    for row in rows:
        at, lowest = 0, 0
        for name, make, t, scale, yaw in row:
            mob, pose = make()
            these = mob.faces(pose(t, 0, 0, 1) if name == 'drawn' else pose(t), scale=scale, yaw=yaw)
            pts = [p for f in these for p in f[0]]
            x0, x1, y0, y1 = min(p[0] for p in pts), max(p[0] for p in pts), min(p[1] for p in pts), max(p[1] for p in pts)
            faces += [([[p[0] - x0 + at, p[1] - y1 + down, p[2]] for p in f[0]], *f[1:]) for f in these]
            faces += you((at + 8 if name == 'wake' else at - 14, down - 20, 60))
            labels.append((name, at, down))
            at += x1 - x0 + 56
            lowest = max(lowest, y1 - y0)
        down -= lowest + 70
    view = (180, 0)
    framed = frame_of(faces, view, w, h, 0.95)
    top, low = (0x2E, 0x2C, 0x34), (0x1C, 0x1A, 0x22)
    back = [[tuple(round(a + (b - a) * y / h) for a, b in zip(top, low))] * w for y in range(h)]
    img = draw(faces, view, w, h, framed, back)
    middle, scale, (ox, oy) = framed
    for name, x, y in labels:
        sx, sy, _ = bp.project((x, y, 0), bp.camera(*view), middle)
        px, py = int((sx - ox) * scale + w / 2), int((sy - oy) * scale + h / 2)
        window = [row[max(0, px - 4):] for row in img[max(0, py - 20):]]
        layer = SHEET[name][0]
        bp.write_label(window, name, LAYERS[layer][2], 2)
        for dy, row in enumerate(window):
            img[max(0, py - 20) + dy][max(0, px - 4):] = row
    return img


def main():
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    names = args or [*SHEET, 'sizes']
    with Pool() as pool:
        for name in names:
            if name == 'sizes':
                save(os.path.join(HERE, 'sizes.png'), sizes())
                continue
            _, _, _, (cw, ch), (sw, sh), (t0, calm), (t1, does) = SHEET[name]
            jobs = [(name, t0, sw, sh, calm), (name, t1, sw, sh, does)] + ([(name, 0, sh, sh, 'near')] if name == 'drawn' else [])
            stills = pool.map(shot, jobs, 1)
            save(os.path.join(HERE, name + '.png'), [sum(rows, []) for rows in zip(*(img for img, _ in stills))])
            print(name, 'filled', [round(f, 3) for _, f in stills])
            if '--stills' not in sys.argv:
                clip = pool.map(shot, [(name, i / FRAMES, cw, ch, '') for i in range(FRAMES)], 1)
                pictures = [bp.png_bytes([[tuple(px) + (255,) for px in row] for row in img]) for img, _ in clip]
                bp.encode(pictures, FPS, os.path.join(HERE, name + '.gif'))


if __name__ == '__main__':
    main()
