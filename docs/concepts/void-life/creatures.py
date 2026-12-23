"""The creatures of the void: models, textures (painted in palettes/void.gpl) and how each one moves over a clip (t from 0 to 1).

All of them are copies that Unstable Matter made of what fell down, so each has a place where it is not finished (unstable)."""
import math

from kit import RAD, Mob, art, between, game, key, tiled, wave
from void_creatures import BONE, shade
from void_textures import APRICOT, BLUE, CLEAR, CRYSTALS, DARK, MINT, MOSS, PINK, TIDE, UNSTABLE_MATTER, ramp

UMBRITE = CRYSTALS['umbrite']
RED = ramp(0x2A070B, 0x5E0F14, 0xA11B1B, 0xE0352A, 0xFF7A5C)
COPPER = ramp(0x4A2A2A, 0x7C4433, 0xB5654A, 0xDE8E6A)
SKIN = ramp(0x352D52, 0x4A3F6B, 0x6F6483, 0x8F8A92, 0xB7ABC6, 0xC9C3B4, 0xEDE8D6)
STREAKS = (BLUE[4], APRICOT[4], MINT[4], PINK[3])
HOLE, BLACK = (3, 2, 8, 255), (6, 4, 12, 255)
SIDES = ('front', 'back', 'left', 'right')


def thin(colour, alpha):
    return (*colour[:3], max(0, min(255, int(alpha))))


def glow(ramp_, base, rough=0.6):
    return lambda s, side, x, y, w, h: (shade(ramp_, base + s.mottle(x, y) * rough), True)


def unstable(s, side, x, y, w, h):
    """Unstable Matter with its streaks: where a copy is not finished."""
    n = (x * 73 + y * 151 + w * 31 + h * 17) % 83
    if n < 4:
        return STREAKS[n], True
    return shade(UNSTABLE_MATTER, 1.6 + s.mottle(x + w, y + h) * 1.8)


def skin(ramp_, base, up=0.8, rough=0.7):
    """Hide, lighter on top and at its upper end."""
    def paint(s, side, x, y, w, h):
        lift = {'top': up, 'bottom': -up}.get(side, up * (0.5 - y / max(1, h)))
        return shade(ramp_, base + lift + s.mottle(x + w * 3, y + h * 5) * rough)
    return paint


def unfinished(paint, start, up=False):
    """The same, but from {@code start} of its length on it is still Unstable Matter."""
    def mixed(s, side, x, y, w, h):
        far = {'top': 0, 'bottom': 1}.get(side, y / max(1, h - 1))
        far = 1 - far if up else far
        return (unstable if far + s.mottle(x + w, y + 3) * 0.16 > start else paint)(s, side, x, y, w, h)
    return mixed


def threads(tip, every=3):
    """Unstable Matter that trails off in threads, each its own length."""
    def paint(s, side, x, y, w, h):
        if side not in SIDES or x % every == every - 1:
            return CLEAR
        end = h * (0.4 + 0.6 * ((x // every * 7 + 3) % 5) / 4) - 1
        if y > end:
            return CLEAR
        return (shade(tip, 4), True) if y > end - 2 else thin(shade(UNSTABLE_MATTER, 4 - 2 * y / h + s.mottle(x, y)), 245 - 110 * y / h)
    return paint


def hand(m, name, parent, at, size, paint, nails=None, turn=(0, 0, 0)):
    """A hand that hangs down (+y) from a wrist, its palm to the front: four fingers of two bones and a thumb. Returns pose(open)."""
    nails = nails or paint
    wide, long, thick = 5 * size, 5 * size, max(1, 2 * size)
    m.part(name, parent, at, turn, [(-wide / 2, 0, -thick / 2, round(wide), round(long), round(thick), paint, name[:4])])
    f, bone = max(1, round(size)), round(5 * size)
    for k in range(4):
        m.part(f'{name}k{k}', name, ((k - 1.5) * wide / 3.6, long, 0), boxes=[(-f / 2, 0, -f / 2, f, bone, f, paint, 'k')])
        m.part(f'{name}t{k}', f'{name}k{k}', (0, bone, 0), boxes=[(-f / 2, 0, -f / 2, f, bone, f, nails, 't')])
    m.part(f'{name}k4', name, (wide / 2, long * 0.3, 0), boxes=[(-f / 2, 0, -f / 2, f, round(bone * 1.2), f, nails, 'q')])

    def pose(open_, curl=8.0):
        """1: spread wide; 0: hanging; the fingers bend towards the palm (-z) by curl."""
        out = {}
        for k in range(4):
            out[f'{name}k{k}'] = {'rz': -(k - 1.5) * 15 * open_, 'rx': -curl}
            out[f'{name}t{k}'] = {'rx': -curl * 1.5}
        out[f'{name}k4'] = {'rz': -12 - 45 * open_, 'rx': -curl}
        return out
    return pose


def joined(*poses):
    out = {}
    for pose in poses:
        for part, moves in pose.items():
            out[part] = {**out.get(part, {}), **moves}
    return out


# ---- what is there for scale ----

def player():
    m = Mob('player', 3)
    flat = lambda c: lambda s, side, x, y, w, h: shade(ramp(*c), 1 + s.mottle(x, y) * 0.8 - (y / h if side not in ('top', 'bottom') else 0))
    skin_, shirt, legs = (0x8A5A44, 0xB57B5E, 0xC98F70), (0x0A6E73, 0x0FA0A0, 0x2BBDBD), (0x2A2E73, 0x3B3FA0, 0x4C50B8)

    def head(s, side, x, y, w, h):
        if side == 'top' or side != 'front' and y < 5 or y < 2:
            return shade(ramp(0x24160C, 0x35210F, 0x452C15), 1 + s.mottle(x, y))
        if side == 'front' and y == 4 and x in (1, 2, 5, 6):
            return (255, 255, 255, 255) if x in (1, 6) else (70, 58, 160, 255)
        return shade(ramp(*skin_), 1 + s.mottle(x, y) * 0.6)
    m.part('body', None, (0, 0, 0), boxes=[(-4, 0, -2, 8, 12, 4, flat(shirt)), (-4, 12, -2, 4, 12, 4, flat(legs)), (0, 12, -2, 4, 12, 4, flat(legs))])
    m.part('head', 'body', boxes=[(-4, -8, -4, 8, 8, 8, head)])
    for side in (-1, 1):
        m.part(f'arm{side}', 'body', (side * 6, 1, 0), (0, 0, -4 * side), [(-2, -1, -2, 4, 12, 4, flat(skin_))])
    return m.bake()


def block(path, w, h, d, dark=1.0, glows=False):
    m = Mob(path, 1, 1024)
    m.part('b', None, boxes=[(-w / 2, 0, -d / 2, w, h, d, tiled(path, dark, glows))])
    return m.bake()


def crossed(path, high, glow_path=None):
    """A plant's two crossed planes, {@code high} pixels of them."""
    rows, lit = art(path)[:16], art(glow_path)[:16] if glow_path else None

    def paint(s, side, x, y, w, h):
        if lit and lit[y % 16][x % 16][3]:
            return lit[y % 16][x % 16], True
        return rows[y % 16][x % 16]
    m = Mob(path, 1)
    for i in range(2):
        m.part(f'p{i}', None, turn=(0, 45 + 90 * i, 0), boxes=[(-8, 0, 0, 16, high, 0, paint, 'p')])
    return m.bake()


# ---- the Shallows: it tries out single parts ----

def plumbline():
    """Arms, and nothing they belong to. They hang out of a crack among the Plumbvines, each with an elbow or two too many."""
    m = Mob('plumbline', 11)
    vine, roof = art('block/plumbvine_plant')[:16], -60

    def leaves(s, side, x, y, w, h):
        return vine[y % 16][(x + 3) % 16] if side in SIDES and y < h - 5 else CLEAR
    upper = unfinished(skin(MOSS, 2.3), 0.72, up=True)
    middle, lower = skin(MOSS, 2.7), skin(SKIN, 3.0)

    def mixed(s, side, x, y, w, h):
        return (lower if y / h + s.mottle(x, y) * 0.3 > 0.45 else middle)(s, side, x, y, w, h)

    def rim(s, side, x, y, w, h):
        return (STREAKS[(x // 3) % 4], True) if side in SIDES and (x + y * 2) % 7 < 2 else unstable(s, side, x, y, w, h)
    m.part('crack')
    for k, (x, z, w, d, turn) in enumerate(((-54, 6, 24, 7, 18), (-34, -2, 24, 12, -24), (-13, 2, 26, 17, 14), (8, -3, 26, 20, -10), (30, 3, 26, 14, 22), (50, -1, 22, 8, -16), (66, 5, 16, 4, 20))):
        m.part(f'c{k}', 'crack', (x, roof + 0.02 * k, z), (0, turn, 0), [(-w / 2, -2, -d / 2, w, 3, d, rim)])
    hands, arms = [], [(38, 34 + d, 32, 30 + d) for d in (0, -7, 4, -2, 6, -9, 2, -5)]
    for i in range(8):
        at = (-50 + 15 * i, roof - 2, (6, -5, 3, -7, 5, -4, 7, -2)[i])
        above, where = 'crack', at
        for k, long in enumerate(arms[i]):
            size = 4 if k < 2 else 3
            boxes = [(-size / 2, 0, -size / 2, size, long, size, (upper, middle, mixed, lower)[k], f'b{k}'), (-size / 2 - 0.5, long - 2, -size / 2 - 0.5, size + 1, 4, size + 1, (middle, middle, lower, lower)[k], f'e{k}')]
            boxes += [(-5, 4, 0, 10, long - 4, 0, leaves, f'l{k}'), (0, 4, -5, 0, long - 4, 10, leaves, f'm{k}')] if k < 3 and (i + k) % 3 else []
            above = m.part(f'a{i}{k}', above, where, boxes=boxes)
            where = (0, long, 0)
        hands.append(hand(m, f'hand{i}', above, where, 1.3, lower, glow(PINK, 1.6)))
    # where the player is held, and the hands round them: two on the chest, the others not there yet
    held, awake = (8, 26, -24), {}
    for i in range(8):
        a, far = i * 137 * RAD, 7 if i in (3, 4) else 22 + 5 * (i % 3)
        goal = [held[0] + (-7 if i == 3 else 7) if i in (3, 4) else held[0] + math.cos(a) * far * 1.4, held[1] + (0 if i in (3, 4) else math.sin(a) * far), held[2] + (2 if i in (3, 4) else 6 + 10 * math.sin(a * 2))]
        way = 1 if i % 2 else -1
        guess = [(f'a{i}0', 'rz', 30 * way), (f'a{i}0', 'rx', 24), (f'a{i}1', 'rz', -74 * way), (f'a{i}2', 'rz', 80 * way), (f'a{i}2', 'rx', -30), (f'a{i}3', 'rz', -48 * way), (f'a{i}3', 'rx', -20)]
        awake.update(m.reach(guess, [(f'a{i}3', (0, arms[i][-1] + 5, 0), goal, 1)]))

    def pose(t):
        out = {}
        for i in range(8):
            late = (i * 5 % 8) * 0.012
            up = key(t, (0.16 + late, 0), (0.36 + late, 1), (0.82, 1), (0.98, 0))
            arm = between({}, {p: v for p, v in awake.items() if p.startswith(f'a{i}')}, up)
            for k in range(4):
                arm.setdefault(f'a{i}{k}', {})
                arm[f'a{i}{k}']['rz'] = arm[f'a{i}{k}'].get('rz', 0) + 2.5 * up * wave(t, 2, i * 0.13 + k * 0.2)
            out = joined(out, arm, hands[i](up, 4 + (26 if i in (3, 4) else 12) * up + 5 * up * wave(t, 3, i / 8)))
        return out
    return m.bake(), pose


def tenant():
    """Somebody who has moved into a Driftbell. They are far too big for it, so they are folded."""
    m = Mob('tenant', 13)
    bell = (art('entity/driftbell'), art('entity/driftbell_glow'))
    m.part('all')
    m.part('bell', 'all', boxes=[(-6, -5, -6, 12, 5, 12, (*bell, 0, 0)), (-5, -9, -5, 10, 4, 10, (*bell, 0, 17)), (-3, -11, -3, 6, 2, 6, (*bell, 0, 31))])
    for i in range(4):
        a = i * 90
        m.part(f'hem{i}', 'bell', (-math.sin(a * RAD) * 6, 0, -math.cos(a * RAD) * 6), (0, a, 0), [(-7, 0, 0, 14, 3, 0, (*bell, 0, 41))])
    pale, dim = skin(SKIN, 4.2), skin(SKIN, 3.4)

    def ribs(s, side, x, y, w, h):
        if side == 'back' and abs(x - (w - 1) / 2) < 1:
            return shade(SKIN, 5 if y % 3 else 2)
        return shade(SKIN, (2.4 if y % 3 == 2 and side in SIDES else 4.3) + s.mottle(x, y) * 0.5)

    def face(s, side, x, y, w, h):
        y = h - 1 - y  # the head hangs upside down
        if side == 'front' and y in (4, 5) and x in (1, 2, w - 3, w - 2):
            return shade(SKIN, 1.4)
        if side == 'front' and y == h - 3 and 0 < x < w - 1:
            return shade(SKIN, 0)
        return shade(SKIN, 4.4 - 0.7 * abs(y / h - 0.4) + s.mottle(x, y) * 0.5)

    def eyes(s, side, x, y, w, h):
        y = h - 1 - y
        if side != 'front':
            return CLEAR
        if y in (4, 5) and x in (1, 2, w - 3, w - 2):
            return (PINK[5 if x in (2, w - 3) else 3], True) if y == 4 or x in (1, w - 2) else BLACK
        return BLACK if y in (h - 3, h - 4) and 0 < x < w - 1 and (x + y) % 3 else CLEAR
    m.part('guest', 'all', boxes=[(-5, -3, -3, 10, 5, 6, dim), (-4, 2, -2, 8, 7, 5, unfinished(ribs, 0.45, up=True)), (-6, 9, -3, 12, 9, 7, ribs)])
    m.part('head', 'guest', (0, 18, 0), boxes=[(-1.5, -1, -1.5, 3, 5, 3, dim), (-4, 3, -5, 8, 11, 8, face)])
    m.part('eyes', 'head', (0, 3, -5.1), boxes=[(-4, 0, 0, 8, 11, 0, eyes)])
    hands, calm, awake = {}, {'guest': {'y': -24, 's': 0.86}, 'head': {'rx': -28}}, {'guest': {'y': -10, 'rx': 8}, 'head': {'rx': -26}}
    for side in (-1, 1):
        for what, at, upper, fore, thick in (('arm', (side * 6, 14, 0), 24, 31, 3), ('leg', (side * 4, -1, 2), 27, 36, 4)):
            n = f'{what}{side}'
            m.part(n, 'guest', at, boxes=[(-thick / 2, 0, -thick / 2, thick, upper, thick, dim, what)])
            m.part('low' + n, n, (0, upper, 0), boxes=[(-1.5, -1, -1.5, 3, fore + 1, 3, pale, 'low' + what), (-2, -2, -2, 4, 4, 4, pale, 'knob')])
            if what == 'arm':
                hands[side] = hand(m, f'palm{side}', 'low' + n, (0, fore, 0), 1.1, pale, skin(SKIN, 2))
            else:
                m.part(f'foot{side}', 'low' + n, (0, fore, 0), boxes=[(-2, -1, -9, 4, 2, 11, pale, 'foot')])
        for pose_, goals in ((calm, {'arm': ((-side * 9, -22, -8), (side * 9, -5, -11)), 'leg': ((side * 9, -3, 8), (-side * 10, -26, 10))}),
                             (awake, {'arm': ((side * 22, -10, -13), (side * 33, 17, -21)), 'leg': ((side * 22, -28, 13), (side * 34, 5, 20))})):
            for what, (bend, end) in goals.items():
                n, upper, fore = f'{what}{side}', *((24, 31) if what == 'arm' else (27, 36))
                flip = -1 if pose_ is calm and what == 'arm' else 1
                pose_.update({k: v for k, v in m.reach([(n, 'rx', 20 if what == 'arm' else -20), (n, 'rz', -120 * side * flip)], [(n, (0, upper, 0), bend, 1)], pose_).items()})
                pose_.update(m.reach([('low' + n, 'rx', 0), ('low' + n, 'rz', 100 * side * flip)], [('low' + n, (0, fore, 0), end, 1)], pose_))
        calm.update(m.reach([(f'palm{side}', 'rx', 0), (f'palm{side}', 'rz', 0)], [(f'palm{side}', (0, 9, 0), (side * 2, -2, -9), 1)], calm))

    def pose(t):
        out_ = key(t, (0.3, 0), (0.44, 1), (0.84, 1), (0.98, 0))
        beat, size = max(0, wave(t, 3)) * (1 - out_), 2.7
        out = between(calm, awake, out_)
        out['bell'] = {'s': (size * (1.03 - 0.16 * beat), size * (1 + 0.12 * beat), size * (1.03 - 0.16 * beat))}
        out['head']['rz'] = 24 * key(t, (0.5, 0), (0.54, 1), (0.66, 1), (0.7, 0))
        out['eyes'] = {'s': 1 if out_ > 0.5 else 0}
        for i in range(4):
            out[f'hem{i}'] = {'rx': -30 + 40 * beat + 12 * out_}
        for side in (-1, 1):
            tap = max(0, wave(t, 8)) if side > 0 and 0.46 < t < 0.8 else 0
            out[f'lowarm{side}']['rx'] += -9 * tap
            out = joined(out, hands[side](out_, 10 + 8 * out_))
        return out
    return m.bake(), pose


# ---- the Lightless: it copies what you would come to ----

def false_light():
    """The rework of the anglerfish. One of the riggers, copied with their lamp. The lamp is the only thing that came out right."""
    m = Mob('false_light', 14)
    hide = skin(DARK, 3.2, 0.9)
    lamp = art('block/umbrite_lamp')[:16]

    def shell(s, side, x, y, w, h):
        """Half a chest: ribs under the hide, raw inside."""
        if y % 6 in (4, 5) and side in SIDES:
            return shade(DARK, 1.6 + s.mottle(x, y) * 0.4)
        return shade(DARK, 3.6 + (y % 6 == 0) + s.mottle(x + w, y) * 0.6)

    def raw(s, side, x, y, w, h):
        return shade(PINK, 0.4 + (y % 6 == 1) * 0.8 + s.mottle(x + w, y) * 0.7)

    def ribs(left):
        """The ribs' ends are its teeth. Those of one half stand between those of the other."""
        def paint(s, side, x, y, w, h):
            if side not in ('front', 'back'):
                return CLEAR
            reach = x if (side == 'front') == left else w - 1 - x
            row = (y + (0 if left else 3)) % 6
            if row > 2 or row != 1 and reach > w * 0.5:
                return CLEAR
            return BONE[3 if reach > w * 0.6 else 2 if reach > 1 else 1]
        return paint

    def hood(s, side, x, y, w, h):
        if side == 'front' and y in (5, 6) and x in (2, 3, w - 4, w - 3):
            return shade(DARK, 1)
        return shade(DARK, 3.9 - 0.9 * y / h + s.mottle(x, y) * 0.5)

    def collar(s, side, x, y, w, h):
        return shade(COPPER, 1.2 + (y == 0) + s.mottle(x, y) * 0.8)
    m.part('body', None, boxes=[(-4, -22, 6, 8, 46, 5, hide), (-7, 18, -3, 14, 12, 10, unfinished(hide, 0.55)), (-8, -24, -5, 16, 4, 13, collar), (-13, -20, 7, 26, 5, 4, hide)])
    m.part('heart', 'body', (0, -2, 0), boxes=[(-4, -5, -4, 8, 10, 8, glow(PINK, 2.4, 1)), (-1, -20, -1, 2, 15, 2, glow(PINK, 1))])
    for side in (-1, 1):
        x = 0 if side > 0 else -13
        m.part(f'half{side}', 'body', (0, 0, 8), boxes=[(x, -20, -18, 13, 38, 2, shell, f'front{side}'), (11 if side > 0 else -13, -20, -16, 2, 38, 16, shell, f'side{side}'),
                                                        (x, -20, -16, 11 if side > 0 else 13, 2, 14, hide, f'lid{side}'), (0.4 if side > 0 else -11, -18, -15.8, 11, 36, 0, raw, f'raw{side}'),
                                                        (10.8 if side > 0 else -10.8, -18, -16, 0, 36, 14, raw, f'cheek{side}')])
        m.part(f'ribs{side}', f'half{side}', (0, 0, -15), boxes=[(-9 if side > 0 else 0, -18, 0, 9, 36, 0, ribs(side < 0), f'ribs{side}')])
    m.part('head', 'body', (0, -24, -1), boxes=[(-2, -4, -2, 4, 5, 4, hide), (-5, -15, -7, 10, 12, 10, hood)])
    for side in (-1, 1):
        m.part(f'leg{side}', 'body', (side * 4, 28, 2), boxes=[(-2, 0, -2, 4, 26, 4, hide, 'thigh')])
        m.part(f'shin{side}', f'leg{side}', (0, 26, 0), boxes=[(-1.5, 0, -1.5, 3, 26, 3, unfinished(hide, 0.5), 'shin'), (-4, 22, 0, 8, 22, 0, threads(UMBRITE), 'thread')])
        m.part(f'arm{side}', 'body', (side * 12, -17, 5), boxes=[(-2, 0, -2, 4, 26, 4, hide, 'arm')])
        m.part(f'fore{side}', f'arm{side}', (0, 26, 0), boxes=[(-1.5, -1, -1.5, 3, 27, 3, hide, 'fore')])
    hands = {side: hand(m, f'palm{side}', f'fore{side}', (0, 26, 0), 1.5, skin(DARK, 4.6), skin(BONE, 1.4)) for side in (-1, 1)}
    # the third arm grows out of its back and holds the lamp in front of it
    m.part('rod', 'body', (3, -18, 9), boxes=[(-2.5, 0, -2.5, 5, 36, 5, hide)])
    m.part('bow', 'rod', (0, 36, 0), boxes=[(-3, -3, -3, 6, 6, 6, hide), (-2, 0, -2, 4, 34, 4, hide)])
    m.part('end', 'bow', (0, 34, 0), boxes=[(-2.5, -2.5, -2.5, 5, 5, 5, hide), (-1.5, 0, -1.5, 3, 26, 3, hide)])
    holds = hand(m, 'grip', 'end', (0, 26, 0), 1.5, skin(DARK, 4.6), skin(BONE, 1.4))
    m.part('line', 'end', (0, 33, 0), boxes=[(-0.5, 0, -0.5, 1, 14, 1, lambda s, side, x, y, w, h: shade(BONE, (y // 2) % 2)), (-1.5, 0, 0, 3, 14, 0, lambda s, side, x, y, w, h: shade(BONE, 1) if (x + y) % 2 else CLEAR)])
    m.part('lit', 'line', (0, 14, 0), boxes=[(-8, 0, -8, 16, 16, 16, lambda s, side, x, y, w, h: (lamp[y][x], True))])
    m.part('out', 'line', (0, 14, 0), boxes=[(-8, 0, -8, 16, 16, 16, lambda s, side, x, y, w, h: tuple(round(c * 0.16) for c in lamp[y][x][:3]) + (255,))])
    # the arm with the lamp: up behind the head, over it, down in front; and out of the way once it bites
    calm, awake = {}, {}
    for pose_, one, two, three in ((calm, (6, -53, 14), (4, -62, -19), (0, -44, -38)), (awake, (12, -52, 17), (22, -76, -7), (30, -64, -30))):
        pose_.update(m.reach([('rod', 'rx', 170), ('rod', 'rz', 0)], [('rod', (0, 36, 0), one, 1)], pose_))
        pose_.update(m.reach([('bow', 'rx', 100), ('bow', 'rz', 0)], [('bow', (0, 34, 0), two, 1)], pose_))
        pose_.update(m.reach([('end', 'rx', 50), ('end', 'rz', 0)], [('end', (0, 26, 0), three, 1)], pose_))
        pose_.update(m.reach([('line', 'rx', -300), ('line', 'rz', 0)], [('line', (0, 30, 0), tuple(a + b for a, b in zip(m.where('line', (0, 0, 0), pose_), (0, 30, 0))), 1)], pose_))
    for side in (-1, 1):
        for pose_, bend, end in ((calm, (side * 21, 4, -8), (side * 5, -4, -13)), (awake, (side * 36, -9, 10), (side * 20, 4, -7))):
            pose_.update(m.reach([(f'arm{side}', 'rx', 20), (f'arm{side}', 'rz', -30 * side)], [(f'arm{side}', (0, 26, 0), bend, 1)], pose_))
            pose_.update(m.reach([(f'fore{side}', 'rx', 10), (f'fore{side}', 'rz', 60 * side)], [(f'fore{side}', (0, 26, 0), end, 1)], pose_))

    def pose(t):
        lit = t < 0.3 or 0.33 < t < 0.35 or t > 0.52
        gape = key(t, (0.44, 0), (0.54, 1), (0.74, 1), (0.78, 0.15), (0.84, 0.9), (0.98, 0))
        beat = max(0, wave(t, 6)) ** 2
        out = between(calm, awake, key(t, (0.4, 0), (0.54, 1), (0.84, 1), (0.99, 0)))
        out = joined(out, {'body': {'y': 1.4 * wave(t)}, 'heart': {'s': 0.86 + 0.26 * beat}, 'head': {'rx': 24 - 58 * gape, 'rz': 7 + 5 * wave(t)},
                           'lit': {'s': 1 if lit else 0}, 'out': {'s': 0 if lit else 1}}, holds(0.1, 32))
        out['line']['rz'] = out['line'].get('rz', 0) + 5 * wave(t, 1, 0.1)
        for side in (-1, 1):
            out[f'half{side}'] = {'ry': -side * (72 * gape + 1.5 * beat)}
            out[f'ribs{side}'] = {'ry': side * 38 * gape}
            out[f'leg{side}'] = {'rx': 9 + 6 * wave(t, 1, 0.1 * side), 'rz': -side * 3}
            out[f'shin{side}'] = {'rx': 13 + 9 * wave(t, 1, 0.2 + 0.1 * side)}
            out = joined(out, hands[side](0.25 + 0.5 * gape, 14 + 26 * gape))
        return out
    return m.bake(), pose


# head (box, its corner in the texture), more on the head, torso, limbs (box, corner, how many), eyes (rows, columns), one of the game's textures
BODIES = {'cow': (((8, 8, 6), (0, 0)), (), ((12, 18, 10), (18, 4)), ((4, 12, 4), (0, 16), 4), ((3,), (0, 1, 6, 7)), 'cow/cow_temperate'),
          'pig': (((8, 8, 8), (0, 0)), ((-2, 4, -1, 4, 3, 1, 16, 16),), ((10, 16, 8), (28, 8)), ((4, 6, 4), (0, 16), 4), ((3,), (0, 1, 6, 7)), 'pig/pig_temperate'),
          'sheep': (((6, 6, 8), (0, 0)), (), ((8, 16, 6), (28, 8)), ((4, 12, 4), (0, 16), 4), ((2,), (0, 1, 4, 5)), 'sheep/sheep'),
          'villager': (((8, 10, 8), (0, 0)), ((-1, 7, -2, 2, 4, 2, 24, 0),), ((8, 12, 6), (16, 20)), ((4, 8, 4), (44, 22), 2), ((6,), (1, 2, 5, 6)), 'villager/villager'),
          'enderman': (((8, 8, 8), (0, 0)), (), ((8, 12, 4), (32, 16)), ((2, 30, 2), (56, 0), 2), ((4,), (0, 1, 2, 5, 6, 7)), 'enderman/enderman'),
          'player': (((8, 8, 8), (0, 0)), (), ((8, 12, 4), (16, 16)), ((4, 12, 4), (40, 16), 2), ((4,), (1, 2, 5, 6)), 'player/wide/steve')}
FELL = ('enderman', 'villager', 'cow', 'sheep', 'villager', 'pig', 'cow', 'enderman', 'villager', 'player')


def tally():
    """What fell, grown into each other: one body longer for each. The newest hangs at the end."""
    m = Mob('tally', 15)

    def copied(kind):
        """The game's own texture, washed out, and Unstable Matter where the copy is not finished."""
        rows, lit = game('entity/' + BODIES[kind][-1]), []
        grain = Mob(kind, 40 + len(kind))
        grain.shelf = [0, 0, 0]
        s = grain.bake().sheet
        for y, row in enumerate(rows):
            lit.append([CLEAR] * len(row))
            for x, px in enumerate(row):
                if s.mottle(x // 2, y // 2 + 70) > 0.52:
                    colour = unstable(s, 'front', x, y, 64, 64)
                    row[x] = colour[0] if len(colour) == 2 else colour
                    if len(colour) == 2:
                        lit[y][x] = colour[0]
                    continue
                grey = sum(px[:3]) / 3 if px[3] else 14
                row[x] = tuple(round((c * 0.4 + grey * 0.6 if px[3] else 14) * 0.78 + v * 0.14) for c, v in zip(px[:3], (150, 120, 210))) + (255,)
        return rows, lit
    made = {kind: copied(kind) for kind in BODIES}

    def stare(rows, columns):
        def paint(s, side, x, y, w, h):
            if side == 'front' and y in rows and x in columns:
                return PINK[5 if x in (columns[1], columns[-2]) else 3], True
            return CLEAR
        return paint

    def links(s, side, x, y, w, h):
        return shade(DARK, 3.6 + (y % 12 in (0, 1)) * 1.4 - (y % 12 > 9) * 1.6 + s.mottle(x, y)) if y > 5 or (x * 5 + y) % 4 else CLEAR
    m.part('chain', None, boxes=[(-4, -52, -4, 8, 54, 8, links)])
    above, at, turned = 'chain', (0, 0, 0), {}
    for i, kind in enumerate(FELL):
        (size, uv), more, (torso, body_uv), (limb, limb_uv, count), (rows, columns), _ = BODIES[kind]
        tex, (w, h, d) = made[kind], torso
        m.part(f's{i}', above, at, (0, (0, 24, -18, 30, -26, 12, -34, 20, -12, 6)[i], 0), [(-w / 2, 0, -d / 2, w, h, d, (*tex, *body_uv)), (-3.5, -4, -3, 7, 7, 6, unstable, 'knot')])
        hw, hh, hd = size
        m.part(f'h{i}', f's{i}', (0, h * 0.42, 0), boxes=[(-hw / 2, -hh / 2, -d / 2 - hd + 2, hw, hh, hd, (*tex, *uv))]
               + [(x, y - hh / 2, z - d / 2 - hd + 2, bw, bh, bd, (*tex, u, v)) for x, y, z, bw, bh, bd, u, v in more])
        m.part(f'e{i}', f'h{i}', (0, -hh / 2, -d / 2 - hd + 1.9), boxes=[(-hw / 2, 0, 0, hw, hh, 0, stare(rows, columns), kind)])
        turned[i] = (150, -128, 172, -146, 120, -165, 138, -115, 158, -140)[i]
        for k in range(count):
            side, lw, ll, ld = -1 if k % 2 else 1, *limb
            m.part(f'l{i}{k}', f's{i}', (side * (w / 2 - 0.5), 3 if k < 2 else h - 4, 0), boxes=[(-lw / 2, 0, -ld / 2, lw, ll, ld, (*tex, *limb_uv))])
        above, at = f's{i}', (0, h + 1, 0)

    def pose(t):
        out = {}
        for i, kind in enumerate(FELL):
            out[f's{i}'] = {'rz': 3.4 * wave(t, 1, i * 0.085), 'rx': 2.4 * wave(t, 1, i * 0.085 + 0.25)}
            turn = key(t, (0.16 + i * 0.036, 0), (0.2 + i * 0.036, 1), (0.9, 1), (0.99, 0))
            out[f'h{i}'] = {'ry': turned[i] * (1 - turn) - (0, 24, 6, 36, 10, 22, -12, 8, -4, 2)[i] * turn, 'rz': (0, 12, -9, 16, -14, 8, -11, 5, -17, 21)[i]}
            out[f'e{i}'] = {'s': 1 if turn > 0.6 else 0}
            for k in range(BODIES[kind][3][2]):
                side, low = -1 if k % 2 else 1, k > 1
                if kind == 'enderman':  # the first holds on to the chain, the other holds the next body
                    lift = 171 if i == 0 else 14
                else:
                    lift = (96 if low else 52) + (i * 29 + k * 17) % 34
                out[f'l{i}{k}'] = {'rz': -side * (lift + 8 * turn + 4 * wave(t, 2, i * 0.13 + k * 0.3)), 'rx': ((i * 37 + k * 53) % 60 - 30) * (0.3 if kind == 'enderman' else 1)}
        return out
    return m.bake(), pose


def landing():
    """A hand as big as a house, held out flat. There are no floors in the void."""
    m = Mob('landing', 16, 1024)
    stone, bricks, lamp = art('block/dark_driftstone')[:16], art('block/dark_driftstone_bricks')[:16], art('block/umbrite_lamp')[:16]
    flesh = skin(SKIN, 2.6, 0.9)

    def palm(s, side, x, y, w, h):
        if side != 'top':
            return flesh(s, side, x, y, w, h) if side == 'bottom' or y > 3 + s.mottle(x // 3, 1) * 2 else stone[y % 16][x % 16]
        for at, bend in ((0.30, 0.10), (0.46, -0.08), (0.62, 0.22)):  # the lines of a hand
            if abs(y / h - at - bend * math.sin(x / w * 2.6) + 0.05) < 0.011:
                return DARK[0]
        return (bricks if s.mottle(x // 10, y // 10) > -0.25 else stone)[y % 16][x % 16]

    def finger(nail):
        def paint(s, side, x, y, w, h):
            if side == 'top':
                return DARK[0] if y in (0, h - 1) else (stone if s.mottle(x // 8, y // 8) > 0 else bricks)[y % 16][x % 16]
            if nail and side == 'bottom' and y > h * 0.5 and 2 < x < w - 3 or nail and side == 'front' and 2 < x < w - 3 and y > h * 0.35:
                return shade(BONE, 1.4 + (x % 5 == 0) * 0.5 + s.mottle(x, y) * 0.4)
            return shade(SKIN, 1) if side in ('left', 'right') and x in (0, 1, w - 1) else flesh(s, side, x, y, w, h)
        return paint
    m.part('palm', None, boxes=[(-52, 0, -56, 104, 22, 112, palm)])
    m.part('lamp', 'palm', (-34, 0, 34), boxes=[(-2, -18, -2, 4, 18, 4, tiled('block/mooring_iron')), (-8, -34, -8, 16, 16, 16, lambda s, side, x, y, w, h: (lamp[y][x], True))])
    m.part('wrist', 'palm', (0, 11, 52), boxes=[(-35, -11, 0, 70, 24, 40, flesh)])
    m.part('arm', 'wrist', (0, 0, 36), boxes=[(-29, -12, 0, 58, 26, 120, lambda s, side, x, y, w, h: arm(s, side, x, y, w, h))])
    m.part('ends', 'arm', (0, 0, 118), (90, 0, 0), [(-28, 0, 0, 56, 70, 0, threads(APRICOT, 5)), (0, 0, -12, 0, 60, 24, threads(APRICOT, 5))])

    def arm(s, side, x, y, w, h):
        far = {'top': 1 - y / h, 'bottom': 1 - y / h, 'left': x / w, 'right': 1 - x / w, 'front': 0, 'back': 1}[side]
        return (unstable if far + s.mottle(x // 2, y // 2) * 0.16 > 0.55 else flesh)(s, side, x, y, w, h)
    for i, (x, bones) in enumerate(((-39, (38, 28, 24)), (-13, (48, 38, 30)), (13, (52, 40, 30)), (39, (46, 34, 28)))):
        above, at = 'palm', (x, 1, -56 + (6 if i in (0, 3) else 0))
        for k, long in enumerate(bones):
            w, h = 24 - 2 * k, 18 - 2 * k
            above = m.part(f'f{i}{k}', above, at, (0, (5, 1.5, -1.5, -6)[i] if k == 0 else 0, 0), [(-w / 2, -1 + 0.02 * k, -long, w, h, long, finger(k == 2))])
            at = (0, 0, -long)
    m.part('thumb0', 'palm', (44, 3, 26), (0, -52, 0), [(-13, -1, -46, 26, 19, 46, finger(False))])
    m.part('thumb1', 'thumb0', (0, 0, -46), boxes=[(-12, -0.9, -40, 24, 17, 40, finger(True))])

    def pose(t):
        shut = key(t, (0.34, 0), (0.62, 1), (0.88, 1), (0.99, 0))
        out = {'palm': {'y': 1.5 * wave(t)}, 'wrist': {'rx': -28 - 4 * shut}, 'arm': {'rx': -46 + 3 * wave(t)}, 'ends': {'rx': 12 * wave(t, 1, 0.2)}}
        for i in range(4):
            late = min(1, max(0, shut * 1.15 - (3 - i) * 0.05))
            for k, bend in enumerate((-84, -72, -34)):
                out[f'f{i}{k}'] = {'rx': bend * late}
        return {**out, 'thumb0': {'rx': -74 * shut, 'ry': 12 * shut}, 'thumb1': {'rx': -62 * shut}}
    return m.bake(), pose


def gondola():
    m = Mob('gondola', 5)
    planks, log = tiled('block/plumbwood_planks'), tiled('block/plumbwood_log')
    m.part('g', None, boxes=[(-24, 0, -24, 48, 5, 48, planks), (-1, -230, -1, 2, 184, 2, lambda s, side, x, y, w, h: shade(BONE, 1 + (y // 2) % 2)), (-24, -46, -2, 48, 4, 4, log), (-2, -46, -24, 4, 4, 48, log)]
           + [(x, -42, z, 3, 42, 3, log, 'post') for x in (-24, 21) for z in (-24, 21)])
    return m.bake()


# ---- the Event Horizon: those it was all copied from ----

SHAPE = (((12, 0),), ((16, 0),), ((16, 0),), ((12, 0),), ((6, 0),), ((38, 0),), ((30, 0), (7, -21.5), (7, 21.5)), ((28, 0), (6, -22), (6, 22)), ((24, 0), (6, -23), (6, 23)),
         ((20, 0), (6, -23), (6, 23)), ((22, 0), (6, -24), (6, 24)), ((10, -7), (10, 7), (6, -24), (6, 24)), ((9, -7), (9, 7), (6, -25), (6, 25)), ((9, -7), (9, 7), (9, -25), (9, 25)),
         ((8, -7), (8, 7), (2, -28), (2, -24.5), (2, -21), (2, 28), (2, 24.5), (2, 21)), ((8, -7), (8, 7), (2, -28), (2, -24.5), (2, 28), (2, 24.5)), ((7, -7), (7, 7)), ((7, -7), (7, 7)),
         ((6, -7), (6, 7)), ((6, -7), (6, 7)), ((9, -8), (9, 8)))


def vacancy():
    """What is missing since somebody was copied: a hole in the sky. In pieces it looks like a crack, until they slide into place."""
    m = Mob('vacancy', 17)

    def hole(first=False, last=False, small=False):
        def paint(s, side, x, y, w, h):
            edge = x in (0, w - 1) and side in SIDES or first and (y == 0 or side == 'top') or last and (y == h - 1 or side == 'bottom') or small and (y in (0, h - 1))
            if edge and (x * 5 + y * 3 + w) % 11 > 0:
                west = (x == 0) == (side != 'back')
                return (BLUE[4] if west else PINK[3] if y % 5 else MINT[4]), True
            n = (x * 73 + y * 151 + w * 31 + h * 17) % 113
            return (MINT[5] if n == 0 else BLUE[4] if n == 40 else PINK[4] if n == 77 else HOLE), True
        return paint
    m.part('all')
    for i, slab in enumerate(SHAPE):
        ends = i == len(SHAPE) - 1 or i == 15
        m.part(f's{i}', 'all', (0, -62 + 6 * i, 0), boxes=[(x - w / 2, 0, -3, w, 6, 6, hole(i == 0 or w == 38, ends and (w == 2 or w == 9))) for w, x in slab])
    for k in range(9):
        size = 3 + k * 5 % 4
        m.part(f'o{k}', 'all', ((1 if k % 2 else -1) * (10 + k * 7 % 14), -50 + 13 * k, 0), (15 * k, 40 * k, 25 * k), [(-size / 2, -size / 2, -size / 2, size, size, size, hole(small=True), f'bit{size}')])
    for k, what in enumerate(('plumbwood_planks', 'mooring_iron', 'plumbwood_log', 'plumbwood_planks', 'plumbwood_planks', 'driftstone_bricks')):
        size = (9, 5, 7, 6, 8, 5)[k]
        m.part(f'r{k}', 'all', (0, 0, 0), (20 * k, 31 * k, 0), [(-size / 2, -size / 2, -size / 2, size, size, size, tiled('block/' + what), f'{what}{size}')])

    def pose(t):
        out = {'all': {'y': 2.5 * wave(t), 'ry': 4 * wave(t, 1, 0.3)}}
        for i in range(len(SHAPE)):
            late = (i * 8 % 21) * 0.008
            k = key(t, (0.26 + late, 0), (0.36 + late, 1), (0.84, 1), (0.98, 0))
            thin_ = 0.12 + 0.3 * math.sin(math.pi * (i + 0.7) / len(SHAPE))
            jag = 13 * math.sin(i * 1.15) + 7 * ((i * 5 % 7) / 3 - 1)
            slip = (6 if i % 2 else -6) if k > 0.98 and (int(t * 40) * 7 + i * 3) % 23 == 0 else 0
            out[f's{i}'] = {'x': jag * (1 - k) + slip, 'z': 5 * math.sin(i * 2.3) * (1 - k), 'ry': 26 * math.sin(i * 1.9) * (1 - k), 's': (thin_ + (1 - thin_) * k, 1, 1)}
        for k in range(9):
            far = (t + k / 9) % 1
            out[f'o{k}'] = {'x': (1 if k % 2 else -1) * 42 * far, 'y': -16 * far + 4 * math.sin(k), 'z': 14 * math.sin(k * 2) * far, 'rx': 360 * t, 's': 1 - far}
        for k in range(6):  # what it touched, on the way in
            near = 1 - (t + k / 6) % 1
            out[f'r{k}'] = {'x': 12 + 66 * near, 'y': -34 + 26 * k * near + 10 * k * (1 - near), 'z': -8 - 22 * near, 'ry': 360 * t, 's': min(1, 0.15 + 1.6 * near) if near < 0.96 else 0.5}
        return out
    return m.bake(), pose


def drawn():
    """One of the people of the void, pulled long by the hole they look at. The only ones here who are nobody's copy."""
    m = Mob('drawn', 18)
    cloth = ramp(0x120A14, 0x1E1220, 0x301D30, 0x46304A, 0x5F4763)

    def robe(s, side, x, y, w, h):
        return shade(cloth, 2.4 - 1.2 * y / h + (x % 3 == 0) * 0.7 + s.mottle(x, y) * 0.6)

    def head(s, side, x, y, w, h):
        if side == 'front' and x in (1, 2, w - 3, w - 2) and 3 < y < h:
            return (4, 2, 6, 255) if y < 8 else shade(BONE, 0.3)
        return shade(BONE, 1.8 - 0.7 * y / h + (y % 3 == 0) * 0.4 + s.mottle(x, y) * 0.6)

    def chin(s, side, x, y, w, h):
        return shade(BONE, (0.2 if side == 'front' and y == 0 and 0 < x < w - 1 else 1.4) + s.mottle(x, y) * 0.6)

    def maw(s, side, x, y, w, h):
        """Skin pulled into strings, and something lit far down."""
        if x in (0, w - 1) and side in SIDES:
            return shade(BONE, 1.2 - y / h + s.mottle(x, y) * 0.5) if (y + x) % 5 else (4, 2, 6, 255)
        if side == 'front' and abs(x - (w - 1) / 2) < 1.6 and y > h * 0.4:
            return PINK[min(4, 1 + round(4 * (y / h - 0.4)) + (abs(x - (w - 1) / 2) < 1))], True
        return (4, 2, 6, 255)

    def collar(s, side, x, y, w, h):
        return shade(COPPER, 1.6 + (y == 0) + s.mottle(x, y) * 0.8)

    def shred(s, side, x, y, w, h):
        if side not in ('front', 'back'):
            return CLEAR
        down, wide = y / h, w * (1 - 0.8 * y / h) / 2
        if abs(x - (w - 1) / 2 - math.sin(y * 0.13) * 0.6) > wide or (x * 5 + y * 3) % 13 == 0 and down > 0.2:
            return CLEAR
        if down < 0.45:
            return shade(cloth, 2.2 - 2 * down + s.mottle(x, y) * 0.5)
        return thin(shade(RED, 0.4 + 2.6 * (down - 0.45) / 0.55), 255 - 190 * (down - 0.45) / 0.55), True

    def bony(s, side, x, y, w, h):
        return shade(BONE, 1.8 - 1.1 * y / h + s.mottle(x, y) * 0.5)
    m.part('body', None, boxes=[(-5, 0, -3, 10, 22, 6, robe), (-6, -1, -4, 12, 4, 8, collar), (-2, 8, -5, 4, 5, 2, glow(UMBRITE, 5))])
    m.part('head', 'body', (0, -1, 0), boxes=[(-4, -16, -4, 8, 11, 8, head), (-1, -5, 0, 2, 5, 2, bony)])
    m.part('maw', 'head', (0, -5, -4.2), boxes=[(-3, 0, 0, 6, 20, 4, maw)])
    m.part('chin', 'head', (0, -5, -0.4), boxes=[(-4, 0, -4, 8, 4, 5, chin)])
    for side in (-1, 1):
        m.part(f'arm{side}', 'body', (side * 6.5, 2, 0), boxes=[(-1.5, 0, -1.5, 3, 24, 3, robe, 'sleeve')])
        m.part(f'fore{side}', f'arm{side}', (0, 24, 0), boxes=[(-1, 0, -1, 2, 30, 2, bony, 'bone')])
        for k in range(3):
            m.part(f'n{side}{k}', f'fore{side}', (k - 1, 30, 0), (0, 0, 3 * (k - 1)), [(-1, 0, 0, 2, 36, 0, shred, 'nail')])
    for k in range(5):
        m.part(f'leg{k}', 'body', (-4 + 2 * k, 21, (k % 2 - 0.5) * 3), (0, 25 * (k - 2), 0), [(-3, 0, 0, 6, 84 - 9 * abs(k - 2), 0, shred, f'shred{abs(k - 2)}')])

    def pose(t, late=0.0, look=None, wide=None):
        look = key(t, (0.12 + late, 0), (0.15 + late, 1), (0.93, 1), (0.99, 0)) if look is None else look
        wide = key(t, (0.7, 0), (0.8, 1), (0.91, 1), (0.97, 0)) if wide is None else wide
        out = {'body': {'y': 1.5 * wave(t, 1, late)}, 'head': {'ry': 180 * look, 'rx': 12 * (1 - look)}, 'maw': {'s': (1, wide, 1)}, 'chin': {'y': 19 * wide, 'rx': -6 * wide}}
        for side in (-1, 1):
            out[f'arm{side}'] = {'rz': -side * (3 + 2 * wave(t, 1, late)), 'rx': -3 * wave(t, 1, late)}
            out[f'fore{side}'] = {'rx': -4 + 2 * wave(t, 1, late + 0.2)}
        for k in range(5):
            out[f'leg{k}'] = {'rx': 3 * wave(t, 1, k * 0.21 + late), 'rz': 3 * wave(t, 1, k * 0.13)}
        return out
    return m.bake(), pose


def wake():
    """The first that fell, and too big to be pulled apart. It lies curled up round its heart, with four arms and no mouth."""
    m = Mob('wake', 19)
    cluster = art('block/hadalite_cluster')[:16]

    def bone(s, side, x, y, w, h):
        return shade(BONE, 1.5 + {'top': 0.9, 'bottom': -0.7}.get(side, 0.4 - y / max(h, 1)) + s.mottle(x + w, y + h) * 0.8)

    def husk(s, side, x, y, w, h):
        """Bone with stone grown over it."""
        if s.mottle(x // 4 + w, y // 4 + h) > 0.12:
            return shade(TIDE, 3 + {'top': 0.8, 'bottom': -0.8}.get(side, 0.3) + s.mottle(x, y))
        return bone(s, side, x, y, w, h)

    def limb(s, side, x, y, w, h):
        return husk(s, side, x, y, w, h) if y < h * 0.4 else shade(BONE, 1.7 - 0.5 * y / h + (y % 9 == 0) * 0.4 + s.mottle(x, y) * 0.7)

    def lid(s, side, x, y, w, h):
        return shade(TIDE, 3 + s.mottle(x, y) * 0.8 - (y % 3 == 0))

    def eyeball(s, side, x, y, w, h):
        if side not in ('left', 'right'):
            return CLEAR
        far = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2) / (h / 2)
        return (4, 2, 6, 255) if far < 0.34 else MINT[5 if far < 0.55 else 4 if far < 0.8 else 3], True
    crystal = lambda s, side, x, y, w, h: (cluster[y % 16][x % 16], True) if cluster[y % 16][x % 16][3] else CLEAR
    m.part('all')
    m.part('heart', 'all', (0, -2, -2), boxes=[(-9, -9, -9, 18, 18, 18, lambda s, side, x, y, w, h: (PINK[3 if s.mottle(x // 2, y // 2) > 0.35 else 2 if s.mottle(x // 2, y // 2) > -0.2 else 1], True))])
    for k, (x, z) in enumerate(((0, 6), (5, 2), (-5, 3))):
        m.part(f'cord{k}', 'all', (x, -8, z), (28 - 12 * k, 0, 6 * x), [(-1.5, -34, -1.5, 3, 34, 3, glow(PINK, 1), 'cord')])
    # the back: an arc round the heart, from the neck over behind it to the hips
    above = 'all'
    for i in range(14):
        size = 13 - abs(i - 4) // 2
        m.part(f'v{i}', above, (0, -48, -4) if i == 0 else (0, 0, 11), (0, 0, 0) if i == 0 else (-13, 0, 0),
               [(-size // 2, -size // 2, 0, size, size, 9, husk, f'v{size}'), (-1.5, -size // 2 - 13 + i // 2, 2, 3, 14 - i // 2, 5, bone, f'n{i // 2}')])
        above = f'v{i}'
        if 1 < i < 10:
            long = 24 - abs(i - 5) * 2
            for side in (-1, 1):
                m.part(f'r{i}{side}', f'v{i}', (side * 5, 0, 4), (0, 0, side * 14), [(0 if side > 0 else -18, -1, -1, 18, 3, 3, bone, 'rib')])
                m.part(f't{i}{side}', f'r{i}{side}', (side * 18, 0, 0), (0, 0, side * 6), [(-1.5, 0, -1, 3, long, 3, bone, f'side{long}')])
        if i in (1, 3, 4, 6, 8, 11):
            for k in range(2):
                m.part(f'x{i}{k}', f'v{i}', (4 * (i % 3 - 1), -size // 2 - 8, 6), (0, 45 + 90 * k, 14 * (i % 3 - 1)), [(-8, -7, 0, 16, 16, 0, crystal, 'x')])
    # the skull, bowed down in front of the heart: long, smooth, three eyes on each side
    m.part('neck', 'all', (0, -48, -2), (24, 0, 0), [(-6, -6, -18, 12, 12, 20, husk)])
    m.part('skull', 'neck', (0, 0, -16), (46, 0, 0), [(-15, -13, -26, 30, 27, 32, husk), (-11, -10, -50, 22, 20, 24, bone), (-7, -7, -68, 14, 13, 18, bone), (-3, -3, -80, 6, 6, 12, bone),
                                                     (-13, -15, -8, 26, 4, 34, husk), (-9, -16, 22, 18, 3, 22, bone)])
    for side in (-1, 1):
        for k, (y, z, size, x) in enumerate(((-2, -14, 14, 15.3), (-1, -36, 10, 11.3), (0, -56, 7, 7.3))):
            lid_ = size // 2 + 1
            m.part(f'eye{side}{k}', 'skull', (side * x, y, z), boxes=[(0, -size / 2, -size / 2, 0, size, size, eyeball, f'ball{k}')])
            m.part(f'up{side}{k}', f'eye{side}{k}', (0, -size / 2 - 1, 0), boxes=[(-0.5, 0, -size / 2 - 1, 1, lid_, size + 2, lid, f'lid{k}')])
            m.part(f'low{side}{k}', f'eye{side}{k}', (0, size / 2 + 1, 0), boxes=[(-0.5, -lid_, -size / 2 - 1, 1, lid_, size + 2, lid, f'lid{k}')])
    fold = {}
    for side in (-1, 1):
        for n, at, upper, fore, bend, end in (('high', (18, -34, 10), 50, 34, (40, 4, -16), (12, -8, -8)), ('mid', (18, 12, 34), 42, 38, (38, 34, 4), (12, 6, -6)), ('leg', (12, 38, 6), 64, 58, (24, -4, -42), (15, 50, -50))):
            thick = 9 if n == 'leg' else 6
            m.part(f'{n}{side}', 'all', (side * at[0], *at[1:]), boxes=[(-thick / 2, -2, -thick / 2, thick, upper + 2, thick, limb, n)])
            m.part(f'{n}low{side}', f'{n}{side}', (0, upper, 0), boxes=[(-2.5, 0, -2.5, 5, fore, 5, limb, n + 'low'), (-thick / 2, -thick / 2, -thick / 2, thick, thick, thick, husk, n + 'knob')])
            fold.update(m.reach([(f'{n}{side}', 'rx', -20 if n != 'leg' else -110), (f'{n}{side}', 'rz', -30 * side)], [(f'{n}{side}', (0, upper, 0), (side * bend[0], *bend[1:]), 1)], fold))
            fold.update(m.reach([(f'{n}low{side}', 'rx', 0), (f'{n}low{side}', 'rz', 90 * side if n != 'leg' else 0)], [(f'{n}low{side}', (0, fore, 0), (side * end[0], *end[1:]), 1)], fold))
            if n == 'leg':
                m.part(f'foot{side}', f'{n}low{side}', (0, fore, 0), boxes=[(-4, -2, -18, 8, 4, 22, limb, 'foot')])
    hands = {(n, side): hand(m, f'{n[0]}and{side}', f'{n}low{side}', (0, fore, 0), 2.4, bone) for n, fore in (('high', 34), ('mid', 38)) for side in (-1, 1)}

    def pose(t):
        awake = key(t, (0.34, 0), (0.5, 1), (0.84, 1), (0.96, 0))
        beat = max(0, wave(t, 3)) ** 3
        out = joined(fold, {'all': {'y': 1.5 * wave(t)}, 'heart': {'s': 0.86 + 0.26 * beat}, 'neck': {'rx': -10 * awake + 1.2 * wave(t)}, 'skull': {'rx': -16 * awake, 'ry': 5 * awake}})
        for i in range(1, 14):
            out[f'v{i}'] = {'rx': 0.9 * awake + 0.4 * wave(t, 1, i * 0.05)}
        for i in range(2, 10):
            for side in (-1, 1):
                out[f'r{i}{side}'] = {'rz': side * -(2 + 5 * awake) * (0.6 + 0.4 * wave(t, 3))}
        for (n, side), pose_ in hands.items():
            out = joined(out, pose_(0.5 + 0.3 * awake, 26 - 10 * awake - 5 * beat))
        for side in (-1, 1):
            for k in range(3):
                open_ = min(1, max(0, awake * 1.5 - 0.25 * k))
                out[f'up{side}{k}'] = {'s': (1, 1 - 0.86 * open_, 1)}
                out[f'low{side}{k}'] = {'s': (1, 1 - 0.82 * open_, 1)}
        return out
    return m.bake(), pose
