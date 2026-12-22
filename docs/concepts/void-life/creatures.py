"""The nine creatures: models, textures (painted in palettes/void.gpl) and how each one moves over a clip (t from 0 to 1)."""
import math

from kit import RAD, Mob, art, key, tiled, wave
from void_creatures import BONE, FLESH, shade
from void_textures import APRICOT, BLUE, CLEAR, CRYSTALS, DARK, DRIFT, MINT, MOSS, PINK, TIDE, ramp

UMBRITE, PELAGITE, HADALITE = (CRYSTALS[k] for k in ('umbrite', 'pelagite', 'hadalite'))
RED = ramp(0x2A070B, 0x5E0F14, 0xA11B1B, 0xE0352A, 0xFF7A5C)
COPPER = ramp(0x4A2A2A, 0x7C4433, 0xB5654A, 0xDE8E6A)
HOLE = (3, 2, 8, 255)


def thin(colour, alpha):
    return (*colour[:3], max(0, min(255, int(alpha))))


def skin(ramp_, base, up=1.0, rough=1.0):
    """Mottled hide: lighter on top, darker below."""
    def paint(s, side, x, y, w, h):
        lift = {'top': up, 'bottom': -up}.get(side, up * (0.5 - y / max(1, h)))
        return shade(ramp_, base + lift + s.mottle(x + w * 3, y + h * 5) * rough)
    return paint


def jelly(base, alpha, rim=True):
    def paint(s, side, x, y, w, h):
        if rim and (y == 0 or x in (0, w - 1)) and side not in ('top', 'bottom'):
            return thin(shade(FLESH, base + 2), alpha + 60), True
        return thin(shade(FLESH, base + s.mottle(x + w, y + h) * 0.7), alpha)
    return paint


def glow(ramp_, base, rough=0.6):
    return lambda s, side, x, y, w, h: (shade(ramp_, base + s.mottle(x, y) * rough), True)


def strands(ramp_, every, tip, long, alpha=200):
    """Loose threads hanging in a plane, each its own length, with a lit tip."""
    def paint(s, side, x, y, w, h):
        if side not in ('front', 'back', 'left', 'right') or x % every:
            return CLEAR
        end = h * (long + (1 - long) * ((x * 7 + 3) % 11) / 10) - 1
        if y > end:
            return CLEAR
        if y > end - 2:
            return shade(tip, 4), True
        return CLEAR if (y + x) % 7 == 6 else thin(shade(ramp_, 4 - 2.5 * y / h), alpha - 60 * y / h)
    return paint


# ---- the player, for scale ----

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


# ---- the Shallows ----

def plumbline():
    """A bigfin squid. Its arms hang like Plumbvines until they bend at the elbow."""
    m = Mob('plumbline', 11)
    vine = art('block/plumbvine_plant')[:16]

    def mantle(s, side, x, y, w, h):
        if side in ('front', 'back', 'left', 'right') and (x + 2) % 5 == 0 and y % 9 == 4:
            return PINK[3], True
        return shade(ICE_FLESH, 2.6 - 1.6 * y / h + s.mottle(x, y) * 0.8)

    def fin(s, side, x, y, w, h):
        far = x / w if side == 'front' else 1 - x / w
        if abs(y - h / 2) > h / 2 * math.sqrt(max(0, 1 - far ** 2)) + 0.5:
            return CLEAR
        return thin(shade(FLESH, 3.2 - far + (x % 4 == 0) * 0.9 + s.mottle(x, y) * 0.5), 205 - 50 * far)

    def eye(s, side, x, y, w, h):
        if side in ('left', 'right') and 0 < x < w - 1 and 0 < y < h - 1:
            return (PINK[5], True) if x == w // 2 and y == h // 2 else (6, 5, 14, 255)
        return thin(shade(FLESH, 4.5), 255)

    def leaves(s, side, x, y, w, h):
        px = vine[y % 16][(x + 3) % 16]
        return px if side in ('front', 'back', 'left', 'right') and y < h - 6 else CLEAR

    def arm(s, side, x, y, w, h):
        return shade(MOSS, 2.2 + s.mottle(x, y) * 0.9 + (y % 8 == 0))

    def hook(s, side, x, y, w, h):
        return (PINK[4 if (x + y) % 3 else 5], True) if y > 1 else PINK[1]
    m.part('body', None, boxes=[(-5, -26, -4, 10, 22, 8, mantle), (-3, -32, -3, 6, 6, 6, mantle), (-4, -4, -4, 8, 8, 8, mantle),
                                (-6, -3, -3, 2, 6, 6, eye, 'eye'), (4, -3, -3, 2, 6, 6, eye, 'eye')])
    m.part('fin0', 'body', (5, -19, 0), boxes=[(0, -12, 0, 26, 24, 0, fin, 'fin')])
    m.part('fin1', 'body', (-5, -19, 0), (0, 180, 0), boxes=[(0, -12, 0, 26, 24, 0, fin, 'fin')])
    for i in range(10):
        a = i * 36 + 12
        m.part(f'a{i}', 'body', (-math.sin(a * RAD) * 3, 4, -math.cos(a * RAD) * 3), (0, a, 0), [(-1, -1, -26, 2, 2, 26, arm, 'upper')])
        m.part(f'f{i}', f'a{i}', (0, 0, -26), boxes=[(-1, 0, -1, 2, 72, 2, arm, 'fore'), (-5, 4, 0, 10, 68, 0, leaves, 'l'), (0, 4, -5, 0, 68, 10, leaves, 'm')])
        m.part(f'g{i}', f'f{i}', (0, 72, 0), boxes=[(-1, 0, -1, 2, 56, 2, arm, 'end'), (-4, 0, 0, 8, 56, 0, leaves, 'n'), (-2, 54, -2, 4, 7, 4, hook, 'hook')])

    def pose(t):
        out = {'fin0': {'ry': 16 * wave(t)}, 'fin1': {'ry': -16 * wave(t)}, 'body': {'y': 1.5 * wave(t, 1, 0.2)}}
        for i in range(10):
            late = (i * 7 % 10) * 0.012
            up = key(t, (0.16 + late, 0), (0.34 + late, 1), (0.8, 1), (0.98, 0))
            bend = 84 - 96 * up
            out[f'a{i}'] = {'rx': bend}
            out[f'f{i}'] = {'rx': -bend + up * 4 * wave(t, 2, i / 10)}
            out[f'g{i}'] = {'rx': -26 * up * (0.7 + 0.3 * wave(t, 2, i / 10))}
        return out
    return m.bake(), pose


ICE_FLESH = ramp(0x10183A, 0x1C2F5E, 0x2B4A86, 0x4F7FB4, 0x8FB9D6, 0xCFE6F2)


def upgazer():
    """A barreleye. Harmless: it looks up, until something comes from below."""
    m = Mob('upgazer', 12)

    def tube(s, side, x, y, w, h):
        if side == 'top':
            return MINT[5 if x == 1 and y == 1 else 4], True
        return (MINT[3], True) if y == 0 else shade(BONE, 2.6 - y * 0.25)

    def snout(s, side, x, y, w, h):
        if side == 'front' and y == 1 and x in (1, w - 2):
            return DRIFT[0]
        if side == 'front' and y == h - 1 and 1 < x < w - 2:
            return PINK[0]
        return shade(DRIFT, 2.6 + s.mottle(x, y) * 0.6)

    def dome(s, side, x, y, w, h):
        edge = x in (0, w - 1) or y in (0, h - 1)
        return (thin(BLUE[5], 120), True) if edge else thin(BLUE[3], 46)

    def body(s, side, x, y, w, h):
        if side in ('left', 'right') and y == h - 3 and x % 4 == 1:
            return BLUE[4], True
        return shade(DRIFT, 1.7 + {'top': -0.6, 'bottom': 1.8}.get(side, 1.2 * y / h) + s.mottle(x, y) * 0.8)

    def fan(s, side, x, y, w, h):
        return CLEAR if (x * 3 + y) % 7 == 6 else thin(shade(DRIFT, 3.4 + (x % 3 == 0) + s.mottle(x, y) * 0.5), 215)
    m.part('body', None, boxes=[(-5, -4, -6, 10, 10, 16, body), (-4, -1, -15, 8, 6, 9, body), (-3, 0, -19, 6, 4, 4, snout), (-5, -8, -16, 10, 8, 11, dome)])
    m.part('tail', 'body', (0, 1, 10), boxes=[(-3, -4, 0, 6, 7, 8, body)])
    m.part('fan', 'tail', (0, 0, 8), boxes=[(0, -8, 0, 0, 15, 10, fan)])
    m.part('sail', 'body', (0, -4, 2), boxes=[(0, -6, 0, 0, 6, 9, fan)])
    for side in (-1, 1):
        m.part(f'eye{side}', 'body', (side * 2.5, -1, -10), boxes=[(-1.5, -6, -1.5, 3, 7, 3, tube, 'eye')])
        m.part(f'oar{side}', 'body', (side * 5, 2, -2), (0, 0, 14 * side if side > 0 else 180 - 14), [(0, 0, 0, 13, 0, 8, fan, 'oar')])

    def pose(t, late=0.0, down=True):
        look = key(t, (0.24 + late, 0), (0.33 + late, 1), (0.86, 1), (0.97, 0)) if down else 0
        return {'body': {'y': 1.5 * wave(t, 1, late * 4), 'rx': 9 * look}, 'tail': {'ry': 10 * wave(t, 2, late * 3)},
                'fan': {'ry': 16 * wave(t, 2, late * 3 + 0.15)}, 'oar1': {'rz': 14 * wave(t, 2, late * 2)}, 'oar-1': {'rz': -14 * wave(t, 2, late * 2)},
                'eye1': {'rx': 152 * look}, 'eye-1': {'rx': 152 * look}}
    return m.bake(), pose


def tenant():
    """A Phronima: it ate a Driftbell hollow and lives in the bell."""
    m = Mob('tenant', 13)
    bell = (art('entity/driftbell'), art('entity/driftbell_glow'))
    m.part('all')
    m.part('bell', 'all', boxes=[(-6, -5, -6, 12, 5, 12, (*bell, 0, 0)), (-5, -9, -5, 10, 4, 10, (*bell, 0, 17)), (-3, -11, -3, 6, 2, 6, (*bell, 0, 31))])
    for i in range(4):
        a = i * 90
        m.part(f'hem{i}', 'bell', (-math.sin(a * RAD) * 6, 0, -math.cos(a * RAD) * 6), (0, a, 0), [(-7, 0, 0, 14, 3, 0, (*bell, 0, 41))])
    m.part('torn', 'bell', (4.2, 0, 4.2), (-10, 225, 0), [(-1.5, 0, 0, 3, 12, 0, (*bell, 48, 0))])

    def plate(s, side, x, y, w, h):
        if side not in ('top', 'bottom') and y % 5 == 4:
            return BONE[0]
        return shade(BONE, 2.3 + (y % 5 == 0) * 0.7 + s.mottle(x, y) * 0.5)

    def face(s, side, x, y, w, h):
        if side == 'front' and y > h - 4 and abs(x - (w - 1) / 2) < 1:
            return PINK[0]
        return shade(BONE, 2.5 - 0.8 * y / h + s.mottle(x, y) * 0.4)

    def facets(s, side, x, y, w, h):
        lit = (x + y) % 2
        return PINK[(4 if lit else 1) if y < h * 0.7 else 0], bool(lit)

    def limb(s, side, x, y, w, h):
        along = max(w, h)
        return shade(BONE, 2.6 - 1.6 * (y if h == along else 0) / along + s.mottle(x, y) * 0.5)
    m.part('guest', 'all', boxes=[(-4, -14, -3, 8, 14, 6, plate)])
    m.part('back', 'guest', (0, -14, 1), boxes=[(-3, -11, -2, 6, 11, 4, plate), (-2, -17, 0, 1, 6, 1, limb), (1, -17, 0, 1, 6, 1, limb)])
    m.part('head', 'guest', (0, 0, -1), boxes=[(-5, 0, -5, 10, 11, 9, face), (-3, 11, -4, 6, 4, 6, face), (-7, 0, -4, 2, 9, 7, facets, 'e'),
                                              (5, 0, -4, 2, 9, 7, facets, 'e'), (-4, 1, -6, 8, 5, 1, facets)])
    for side in (-1, 1):
        for k in range(4):
            m.part(f'leg{side}{k}', 'guest', (side * 4, -12 + 3 * k, 0), (0, side * (34 - 23 * k), 0), [(0 if side > 0 else -17, -1, -1, 17, 2, 2, limb, 'thigh')])
            m.part(f'shin{side}{k}', f'leg{side}{k}', (side * 17, 0, 0), boxes=[(-1, 0, -1, 2, 14, 2, limb, 'shin'), (-0.5, 14, -0.5, 1, 8, 1, limb, 'toe')])
        m.part(f'claw{side}', 'guest', (side * 4, -2, -4), (0, side * 62, 0), [(0 if side > 0 else -13, -1, -1, 13, 3, 3, limb, 'arm')])
        m.part(f'hand{side}', f'claw{side}', (side * 13, 0, 0), boxes=[(-3, 0, -1, 6, 9, 3, face, 'hand'), (-3, 9, 0, 2, 8, 1, limb, 'f1'), (1, 9, 0, 2, 6, 1, limb, 'f2')])

    def pose(t):
        out_ = key(t, (0.3, 0), (0.42, 1), (0.84, 1), (0.98, 0))
        beat = max(0, wave(t, 3)) * (1 - out_)
        size = 2.7
        out = {'bell': {'s': (size * (1.03 - 0.16 * beat), size * (1 + 0.12 * beat), size * (1.03 - 0.16 * beat))},
               'guest': {'y': -13 + 25 * out_, 's': 0.92}, 'back': {'rx': 168 - 150 * out_}, 'head': {'rx': -20 * out_, 'rz': 9 * out_ * wave(t, 5)}}
        for i in range(4):
            out[f'hem{i}'] = {'rx': -30 + 40 * beat + 12 * out_}
        for side in (-1, 1):
            for k in range(4):
                lift = -84 + (56 - 6 * k) * out_ + 5 * out_ * wave(t, 6, k * 0.23 + side * 0.1)
                out[f'leg{side}{k}'] = {'rz': side * lift}
                out[f'shin{side}{k}'] = {'rz': side * (-lift + 10 - 24 * out_)}
            out[f'claw{side}'] = {'rz': side * (-80 + 72 * out_), 's': 0.4 + 0.6 * out_}
            out[f'hand{side}'] = {'rz': side * (80 - 74 * out_ + 14 * out_ * wave(t, 4))}
        return out
    return m.bake(), pose


# ---- the Lightless ----

def teeth(down, long, every=4):
    def paint(s, side, x, y, w, h):
        at = y if down else h - 1 - y
        end = h * (1 if (x // every) % 3 == 0 else long + 0.12 * ((x // every * 5) % 3))
        if at >= end or abs(x % every - (every - 1) / 2) > (every / 2 if at < end * 0.35 else 0.6):
            return CLEAR
        return BONE[3 if at > end * 0.5 else 2 if at else 1]
    return paint


def afterglow():
    """A stoplight loosejaw: black, with a red lamp under each eye that nothing else down there can see."""
    m = Mob('afterglow', 14)

    def hide(s, side, x, y, w, h):
        if side in ('left', 'right') and y == h - 4 and x % 6 == 2:
            return DARK[5]
        edge = side == 'top' and x in (0, w - 1)
        return shade(DARK, (1.5 if edge else 0.5) + s.mottle(x + w, y + h) * 0.7 + (0.7 if side == 'top' else 0))

    def eye(s, side, x, y, w, h):
        far = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
        if side not in ('left', 'right') or far > 2.9:
            return DARK[1]
        return (5, 4, 10, 255) if far < 1.5 else BONE[1]

    def lamp(s, side, x, y, w, h):
        return RED[4 if 1 < x < w - 2 and 0 < y < h - 1 else 3], True

    def fin(s, side, x, y, w, h):
        return CLEAR if (x * 5 + y * 3) % 11 == 0 else DARK[3] if x % 4 == 1 else thin(DARK[1], 235)

    def beam(s, side, x, y, w, h):
        flat = side in ('top', 'bottom')
        far, across = (1 - y / h, abs(x - (w - 1) / 2) / (w / 2)) if flat else ((x if side == 'right' else w - 1 - x) / w, abs(y - (h - 1) / 2) / (h / 2))
        far = 1 - far if side in ('right', 'left') else far
        return CLEAR if across > 0.12 + 0.88 * far else (thin(RED[3], 105 * (1 - far) + 14), True)
    red = lambda s, side, x, y, w, h: shade(RED, 2 + s.mottle(x, y))
    m.part('body', None, boxes=[(-6, -8, 0, 12, 15, 20, hide)])
    m.part('b1', 'body', (0, 0, 20), boxes=[(-5, -7, 0, 10, 13, 20, hide)])
    m.part('b2', 'b1', (0, 0, 20), boxes=[(-3, -5, 0, 6, 9, 20, hide), (0, -13, 4, 0, 8, 15, fin), (0, 4, 4, 0, 8, 15, fin)])
    m.part('b3', 'b2', (0, 0, 20), boxes=[(-1, -3, 0, 2, 5, 9, hide), (0, -9, 7, 0, 17, 13, fin)])
    m.part('head', 'body', (0, -3, 0), boxes=[(-6, -6, -17, 12, 9, 17, hide), (-5.5, 3, -16.5, 11, 8, 0, teeth(True, 0.4)), (-5.5, 3, -16.5, 0, 6, 15, teeth(True, 0.5), 'gum'),
                                              (5.5, 3, -16.5, 0, 6, 15, teeth(True, 0.5), 'gum'), (-7, -5, -12, 1, 6, 6, eye, 'eye'), (6, -5, -12, 1, 6, 6, eye, 'eye'),
                                              (-7, 1, -14, 1, 3, 8, lamp, 'lamp'), (6, 1, -14, 1, 3, 8, lamp, 'lamp')])
    m.part('jaw', 'body', (0, 4, -1), boxes=[(-6, -1, -27, 2, 2, 27, hide, 'bone'), (4, -1, -27, 2, 2, 27, hide, 'bone'), (-6, -1, -29, 12, 3, 2, hide), (-5.5, -14, -28, 11, 13, 0, teeth(False, 0.35, 3)),
                                             (-5.5, -7, -27, 0, 6, 22, teeth(False, 0.4), 'low'), (5.5, -7, -27, 0, 6, 22, teeth(False, 0.4), 'low')])
    m.part('strand', 'jaw', (0, 0, -27), boxes=[(-1, -0.5, 0, 2, 1, 27, red)])
    m.part('barbel', 'jaw', (0, 2, -27), boxes=[(-0.5, 0, 0, 1, 22, 1, hide), (-1, 22, -0.5, 2, 3, 2, glow(UMBRITE, 5))])
    for side in (-1, 1):
        m.part(f'beam{side}', 'head', (side * 6.6, 2.5, -14), (4, -4 * side, 0), [(-20, 0, -110, 40, 0, 110, beam, 'flat'), (0, -20, -110, 0, 40, 110, beam, 'tall')])

    def pose(t):
        on = 1 if 0.18 < t < 0.94 else 0
        drop = key(t, (0.42, 0), (0.55, 1), (0.6, 1), (0.66, 1.25), (0.72, 0.1), (0.8, 0))
        thrust = key(t, (0.56, 0), (0.63, 1), (0.72, 0))
        return {'body': {'y': 1.2 * wave(t), 'ry': 2 * wave(t, 1)}, 'b1': {'ry': 8 * wave(t, 1, 0.12)}, 'b2': {'ry': 13 * wave(t, 1, 0.24)}, 'b3': {'ry': 18 * wave(t, 1, 0.36)},
                'head': {'rx': -30 * min(1, drop)}, 'jaw': {'rx': 4 + 62 * drop, 'z': -15 * thrust}, 'barbel': {'rx': -20 - 40 * drop + 8 * wave(t, 2)},
                'beam1': {'s': on}, 'beam-1': {'s': on}}
    return m.bake(), pose


FACES = {  # what it has eaten: 8x8, p pale, d dark, b brown, g green-grey, n nose, m mouth, w white
    'none': ['pppppppp', 'pppppppp', 'pppppppp', 'pppppppp', 'pppppppp', 'pppddppp', 'pppppppp', 'pppppppp'],
    'cow': ['bbwwwwbb', 'bbbwwbbb', 'bbbwwbbb', 'bddwwddb', 'bbbwwbbb', 'bbnnnnbb', 'bndnndnb', 'bbnnnnbb'],
    'ender': ['kkkkkkkk', 'kkkkkkkk', 'kkkkkkkk', 'kkkkkkkk', 'dddkkddd', 'kkkkkkkk', 'kkkkkkkk', 'kkkkkkkk'],
    'villager': ['ssssssss', 'ssssssss', 'sbbbbbbs', 'sddssdds', 'sssnnsss', 'sssnnsss', 'ssmnnmss', 'sssnnsss'],
    'player': ['hhhhhhhh', 'hhhhhhhh', 'hsssssssh'[:8], 'ssssssss', 'sddssdds', 'sssnnsss', 'ssmmmmss', 'ssssssss']}
TONES = {'p': 0xB9B3C9, 'd': 0x2B2338, 'b': 0x5B4550, 'w': 0xBDB6C2, 'n': 0x9A7584, 'k': 0x17131F, 's': 0xA98C93, 'm': 0x6B4658, 'h': 0x3B2C38}
MEALS = ['none', 'none', 'cow', 'none', 'ender', 'none', 'villager', 'cow', 'none', 'villager', 'none', 'ender', 'player']


def tally():
    """A siphonophore: a chain of bodies, one longer for everything it has eaten. The newest hangs at the end."""
    m = Mob('tally', 15)

    def bead(kind):
        rows = [[ramp(TONES[c])[0] for c in row] for row in FACES[kind]]

        def paint(s, side, x, y, w, h):
            px = rows[y][x] if side == 'front' else rows[min(y, 2)][x] if kind != 'player' or y < 5 else ramp(TONES['s'])[0]
            grey = 1 + s.mottle(x, y) * 0.1
            return tuple(max(0, min(255, round(c * grey))) for c in px[:3]) + (255,)
        return paint

    def stare(s, side, x, y, w, h):
        return (PINK[5], True) if y in (3, 4) and x in (1, 2, 5, 6) and side == 'front' else (6, 4, 12, 255) if y in (6, 7) and 1 < x < 6 and side == 'front' else CLEAR
    core = lambda s, side, x, y, w, h: (PINK[3 if y % 4 else 5], True)
    m.part('float', None, boxes=[(-9, -12, -9, 18, 12, 18, jelly(3, 120)), (-6, -19, -6, 12, 7, 12, jelly(4, 130)), (-2, -15, -2, 4, 15, 4, glow(PINK, 3))])
    above = 'float'
    for i, kind in enumerate(MEALS):
        m.part(f's{i}', above, (0, 0 if i == 0 else 20, 0), boxes=[(-1, 0, -1, 2, 20, 2, core, 'core')])
        m.part(f'h{i}', f's{i}', (0, 9, 0), boxes=[(-4, -4, -4, 8, 8, 8, bead(kind), kind), (-6, -6, -6, 12, 11, 12, jelly(3, 52), 'coat')])
        m.part(f'e{i}', f'h{i}', (0, 0, -4.15), boxes=[(-4, -4, 0, 8, 8, 0, stare, 'stare')])
        for side in (-1, 1):
            m.part(f'c{i}{side}', f's{i}', (side * 5, 13, 0), (0, 24 * side + 13 * i, -26 * side), [(0 if side > 0 else -22, 0, 0, 22, 44, 0, strands(FLESH, 3, UMBRITE, 0.45), 'curtain')])
        above = f's{i}'

    def pose(t):
        out = {}
        for i in range(len(MEALS)):
            out[f's{i}'] = {'rz': 5.5 * wave(t, 1, i * 0.085), 'rx': 4 * wave(t, 1, i * 0.085 + 0.25)}
            turn = key(t, (0.14 + i * 0.032, 0), (0.2 + i * 0.032, 1), (0.9, 1), (0.99, 0))
            out[f'h{i}'] = {'ry': (70 + 47 * i % 200 - 60) * (1 - turn) * (1 if i % 2 else -1) + 6 * wave(t, 1, i * 0.1)}
            out[f'e{i}'] = {'s': 1 if turn > 0.6 else 0}
            for side in (-1, 1):
                out[f'c{i}{side}'] = {'rz': 9 * wave(t, 1, i * 0.09 + side * 0.1), 'rx': 6 * wave(t, 1, i * 0.09)}
        return out
    return m.bake(), pose


def landing():
    """A gulper eel that hangs mouth up. Its mouth looks like the one thing the void does not have: a floor."""
    m = Mob('landing', 16, 1024)
    stone, bricks = art('block/dark_driftstone')[:16], art('block/dark_driftstone_bricks')[:16]

    def floor(s, side, x, y, w, h):
        if side == 'top':
            return bricks[y % 16][x % 16]
        return shade(DARK, 1 + s.mottle(x, y))

    def lip(s, side, x, y, w, h):
        if side == 'top':
            if (x * 7 + y * 3 + int(s.mottle(x // 3, y // 3) * 6)) % 61 == 0:
                return PINK[1], True
            return (stone if s.mottle(x // 8, y // 8) > -0.2 else bricks)[y % 16][x % 16]
        if side == 'bottom':
            return shade(PINK, 0.1 + s.mottle(x, y) * 0.5) if (x // 5) % 3 == 0 else shade(DARK, 1.4 + s.mottle(x, y))
        return shade(DARK, 1.2 + s.mottle(x, y))

    def sac(s, side, x, y, w, h):
        if side not in ('top', 'bottom') and (x + round(3 * math.sin(y * 0.2))) % 19 == 0:
            return PINK[1 if y % 5 else 2], True
        return shade(DARK, 2 - 1.3 * y / h + s.mottle(x + w, y) * 0.7)

    def post(s, side, x, y, w, h):
        return shade(BONE, 0.8 + 2 * (1 - y / h) + s.mottle(x, y) * 0.6)
    lamp = art('block/umbrite_lamp')[:16]
    m.part('all')
    for i in range(4):
        m.part(f'floor{i}', 'all', (0, i * 0.05, 0), (0, i * 45, 0), [(-88, 0, -36, 176, 8, 73, floor, 'floor')])
    m.part('lamp', 'all', (-52, 0, -34), boxes=[(-2, -20, -2, 4, 20, 4, post), (-8, -36, -8, 16, 16, 16, lambda s, side, x, y, w, h: (lamp[y][x], True))])
    m.part('sac', 'all', (0, 8, 0), boxes=[(-62, 0, -62, 124, 46, 124, sac), (-40, 46, -40, 80, 40, 80, sac), (-20, 86, -20, 40, 44, 40, sac)])
    m.part('tail', 'sac', (0, 130, 0), boxes=[(-9, 0, -9, 18, 60, 18, sac)])
    m.part('tip', 'tail', (0, 60, 0), boxes=[(-4, 0, -4, 8, 56, 8, sac), (-5, 56, -5, 10, 10, 10, glow(PINK, 4))])
    for i in range(8):
        a = i * 45
        m.part(f'p{i}', 'all', (-math.sin(a * RAD) * 88, 0.2 + i % 2 * 0.1, -math.cos(a * RAD) * 88), (0, a, 0), [(-36, 0, -60, 72, 7, 60, lip, 'lip')])
        m.part(f'q{i}', f'p{i}', (0, 0, -60), boxes=[(-27, 0, -56, 54, 6, 56, lip, 'lip2')]
               + [(-26 + 12 * k, -22 + (k * 5 % 3) * 4, -55, 4, 22 - (k * 5 % 3) * 4, 4, post, f'post{k * 5 % 3}') for k in range(5)])

    def pose(t):
        shut = key(t, (0.34, 0), (0.62, 1), (0.88, 1), (0.99, 0))
        out = {'sac': {'s': (1 + 0.05 * shut, 1 + 0.03 * wave(t), 1 + 0.05 * shut)}, 'tail': {'rx': 10 * wave(t), 'rz': 8 * wave(t, 1, 0.25)}, 'tip': {'rx': 16 * wave(t, 1, 0.2)}}
        for i in range(8):
            late = min(1, max(0, shut * 1.12 - (i * 3 % 8) * 0.015))
            out[f'p{i}'] = {'rx': -86 * late}
            out[f'q{i}'] = {'rx': -70 * late}
        return out
    return m.bake(), pose


def gondola():
    m = Mob('gondola', 5)
    planks, log = tiled('block/plumbwood_planks'), tiled('block/plumbwood_log')
    m.part('g', None, boxes=[(-24, 0, -24, 48, 5, 48, planks), (-1, -230, -1, 2, 184, 2, lambda s, side, x, y, w, h: shade(BONE, 1 + (y // 2) % 2)), (-24, -46, -2, 48, 4, 4, log), (-2, -46, -24, 4, 4, 48, log)]
           + [(x, -42, z, 3, 42, 3, log, 'post') for x in (-24, 21) for z in (-24, 21)])
    return m.bake()


# ---- the Event Horizon ----

def vacancy():
    """A sea angel that is not there: the shape of one, cut out of the sky."""
    m = Mob('vacancy', 17)

    def hole(edge, every=0):
        def paint(s, side, x, y, w, h):
            if (x in (0, w - 1) or y in (0, h - 1)) and (x + y * 3 + w) % 9 > 1:
                return (*edge[(x + y) // 5 % len(edge)][:3], 255), True
            n = (x * 73 + y * 151 + w * 31 + h * 17) % 97
            return (MINT[5] if n == 0 else BLUE[4] if n == 40 else HOLE), True
        return paint

    def wing(s, side, x, y, w, h):
        far = x / w if side == 'front' else 1 - x / w
        top, low = h * 0.5 * far ** 1.6 * 0.7, h - h * 0.42 * far ** 1.4
        if not top <= y <= low:
            return CLEAR
        if y < top + 1 or y > low - 1 or far > 1 - 1.5 / w:
            return (PINK[3] if int(far * 12) % 3 == 0 else BLUE[4] if int(far * 12) % 3 == 1 else MINT[4]), True
        return (MINT[5] if (x * 73 + y * 151) % 131 == 0 else HOLE), True
    rim = (BLUE[4], BLUE[4], PINK[3], MINT[4])
    m.part('body', None, boxes=[(-7, -10, -6, 14, 28, 12, hole(rim)), (-5, 18, -4, 10, 24, 8, hole(rim)), (-3, 42, -2, 6, 18, 4, hole(rim)), (-1, 60, -1, 2, 14, 2, hole(rim))])
    m.part('neck', 'body', (0, -10, 0), boxes=[(-5, -5, -4, 10, 5, 8, hole(rim)), (-6, -17, -6, 12, 12, 12, hole(rim))])
    for i in range(6):
        a = i * 60 + 30
        m.part(f'c{i}', 'neck', (-math.sin(a * RAD) * 4, -17, -math.cos(a * RAD) * 4), (0, a, 0), [(-2, -13, -2, 4, 13, 4, hole((PINK[3], PINK[4])), 'cone')])
        m.part(f'd{i}', f'c{i}', (0, -13, 0), boxes=[(-1, -15, -1, 2, 15, 2, hole((PINK[4], PINK[5])), 'tip')])
    for side in (0, 1):
        m.part(f'w{side}', 'body', (7 if side == 0 else -7, -4, 0), (0, 180 * side, 0), [(0, -14, 0, 44, 32, 0, wing, 'wing')])
    for k, what in enumerate(('tidestone', 'plumbwood_planks', 'driftstone_bricks', 'mooring_iron', 'tidestone', 'dark_driftstone_bricks', 'plumbwood_planks', 'tidestone')):
        size = (9, 6, 7, 5, 4, 5, 4, 6)[k]
        m.part(f'o{k}', 'body', (0, -30 + 13 * k, 0), (0, k * 137, 0), [])
        m.part(f'r{k}', f'o{k}', (0, 0, -(26 + k * 11 % 17)), (20 * k, 31 * k, 0), [(-size / 2, -size / 2, -size / 2, size, size, size, tiled('block/' + what), f'{what}{size}')])

    def pose(t):
        flap = wave(t, 2)
        wide = key(t, (0.4, 0), (0.52, 1), (0.8, 1), (0.94, 0))
        out = {'body': {'y': 4 * wave(t, 2, 0.2), 'ry': 9 * wave(t)}, 'w0': {'rz': -10 - 26 * flap, 'ry': 12 * wave(t, 2, 0.25)}, 'w1': {'rz': 10 + 26 * flap, 'ry': -12 * wave(t, 2, 0.25)},
               'neck': {'rx': 14 * wide}}
        for i in range(6):
            out[f'c{i}'] = {'rx': 3 + 62 * wide + 6 * wide * wave(t, 3, i / 6), 's': (1, 0.35 + 0.95 * wide, 1)}
            out[f'd{i}'] = {'rx': -8 - 40 * wide, 's': (1, 0.1 + 0.9 * wide, 1)}
        for k in range(8):
            out[f'o{k}'] = {'ry': 360 * t * (1 if k % 3 else -1), 'y': 3 * wave(t, 1, k * 0.2)}
            out[f'r{k}'] = {'rx': 360 * t, 's': 1}
        return out
    return m.bake(), pose


def drawn():
    """One of the people of the void, pulled long by the hole. A bone worm's plume grows where the face was."""
    m = Mob('drawn', 18)
    cloth = ramp(0x120A14, 0x1E1220, 0x301D30, 0x46304A, 0x5F4763)

    def robe(s, side, x, y, w, h):
        return shade(cloth, 2.4 - 1.2 * y / h + (x % 3 == 0) * 0.7 + s.mottle(x, y) * 0.6)

    def head(s, side, x, y, w, h):
        if side == 'front' and 2 < y < h - 3 and 0 < x < w - 1:
            return (4, 2, 6, 255) if 1 < x < w - 2 else PINK[0]
        return shade(BONE, 1.7 - y / h + (y % 3 == 0) * 0.5 + s.mottle(x, y) * 0.7)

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

    def feather(s, side, x, y, w, h):
        if side not in ('front', 'back'):
            return CLEAR
        middle = abs(x - (w - 1) / 2)
        if middle > 1 and (y % 2 or middle > 1 + (h - y) * 0.5 and y > h - 4):
            return CLEAR
        return PINK[5 if middle < 1 else 4 if y < h / 2 else 3], True
    m.part('body', None, boxes=[(-5, 0, -3, 10, 22, 6, robe), (-6, -1, -4, 12, 4, 8, collar), (-2, 8, -5, 4, 5, 2, glow(UMBRITE, 5))])
    m.part('head', 'body', (0, -1, 0), boxes=[(-4, -14, -4, 8, 14, 8, head), (-1, -3, -1, 2, 3, 2, bony)])
    for k in range(6):
        m.part(f'f{k}', 'head', (0, -7.5, -4), (0, 0, k * 60), [(-2, -13, 0, 5, 13, 0, feather, 'feather')])
    for side in (-1, 1):
        m.part(f'arm{side}', 'body', (side * 6.5, 2, 0), boxes=[(-1.5, 0, -1.5, 3, 24, 3, robe, 'sleeve')])
        m.part(f'fore{side}', f'arm{side}', (0, 24, 0), boxes=[(-1, 0, -1, 2, 30, 2, bony, 'bone')])
        for k in range(3):
            m.part(f'n{side}{k}', f'fore{side}', (k - 1, 30, 0), (0, 0, 3 * (k - 1)), [(-1, 0, 0, 2, 36, 0, shred, 'nail')])
    for k in range(5):
        m.part(f'leg{k}', 'body', (-4 + 2 * k, 21, (k % 2 - 0.5) * 3), (0, 25 * (k - 2), 0), [(-3, 0, 0, 6, 84 - 9 * abs(k - 2), 0, shred, f'shred{abs(k - 2)}')])

    def pose(t, late=0.0, look=None, wide=None):
        look = key(t, (0.12 + late, 0), (0.15 + late, 1), (0.93, 1), (0.99, 0)) if look is None else look
        wide = key(t, (0.72, 0), (0.78, 1), (0.93, 1), (0.98, 0)) if wide is None else wide
        out = {'body': {'y': 1.5 * wave(t, 1, late)}, 'head': {'ry': 180 * look, 'rx': 12 * (1 - look)}}
        for k in range(6):
            out[f'f{k}'] = {'rx': 82 - 62 * wide + 5 * wide * wave(t, 4, k / 6), 's': 0.62 + 0.4 * wide}
        for side in (-1, 1):
            out[f'arm{side}'] = {'rz': -side * (3 + 2 * wave(t, 1, late)), 'rx': -3 * wave(t, 1, late)}
            out[f'fore{side}'] = {'rx': -4 + 2 * wave(t, 1, late + 0.2)}
        for k in range(5):
            out[f'leg{k}'] = {'rx': 3 * wave(t, 1, k * 0.21 + late), 'rz': 3 * wave(t, 1, k * 0.13)}
        return out
    return m.bake(), pose


def wake():
    """A dead leviathan that goes round the hole, and the things that live on it. It is not quite dead."""
    m = Mob('wake', 19)
    cluster = art('block/hadalite_cluster')[:16]

    def bone(s, side, x, y, w, h):
        return shade(BONE, 1.7 + {'top': 0.9, 'bottom': -0.9}.get(side, 0.4 - y / max(h, 1)) + s.mottle(x + w, y + h) * 0.8)

    def skull(s, side, x, y, w, h):
        if side in ('left', 'right') and y < h * 0.62 and s.mottle(x // 4, y // 4 + w) > -0.35:
            return shade(TIDE, 2.4 + s.mottle(x, y) * 1.1)
        if side == 'top' and s.mottle(x // 5, y // 5 + h) > 0:
            return shade(TIDE, 2.9 + s.mottle(x, y))
        return bone(s, side, x, y, w, h)

    def lid(s, side, x, y, w, h):
        return shade(TIDE, 3 + s.mottle(x, y) * 0.8 - (y % 3 == 0))

    def eyeball(s, side, x, y, w, h):
        if side not in ('left', 'right'):
            return CLEAR
        far = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
        if abs(x - (w - 1) / 2) < 1.6 and abs(y - (h - 1) / 2) < h / 2 - 1:
            return (4, 2, 6, 255), True
        return MINT[5 if far < 3 else 4 if far < 5 else 3], True

    def worms(s, side, x, y, w, h):
        if side not in ('front', 'back', 'left', 'right'):
            return CLEAR
        stalk = x % 5 == 2 and y > 3
        plume = abs(x % 5 - 2) + abs(y - 2) < 3 and (x // 5 * 3 + 1) % 4 != 0
        return (PINK[4 if y < 2 else 3], True) if plume else PINK[0] if stalk else CLEAR

    def shroud(s, side, x, y, w, h):
        if side not in ('left', 'right') or y > h * (0.55 + 0.4 * abs(math.sin(x * 0.37))) or s.mottle(x // 3, y // 3) < -0.45:
            return CLEAR
        return thin(shade(TIDE, 2.6 + s.mottle(x, y) - y / h), 235)
    crystal = lambda s, side, x, y, w, h: (cluster[y % 16][x % 16], True) if cluster[y % 16][x % 16][3] else CLEAR
    m.part('all')
    m.part('skull', 'all', boxes=[(-15, -14, -44, 30, 22, 44, skull), (-11, -8, -72, 22, 13, 28, skull), (-10.5, 5, -71, 21, 9, 0, teeth(True, 0.5, 5)), (-10.5, 5, -71, 0, 9, 27, teeth(True, 0.5, 5), 'g'), (10.5, 5, -71, 0, 9, 27, teeth(True, 0.5, 5), 'g')])
    m.part('jaw', 'skull', (0, 9, -4), (13, 0, 0), [(-14, 0, -66, 5, 6, 66, bone, 'j'), (9, 0, -66, 5, 6, 66, bone, 'j'), (-14, 0, -70, 28, 6, 5, bone), (-10.5, -9, -68, 21, 9, 0, teeth(False, 0.5, 5))])
    for side in (-1, 1):
        m.part(f'eye{side}', 'skull', (side * 15.3, -3, -24), boxes=[(0, -7, -7, 0, 14, 14, eyeball, 'ball')])
        m.part(f'up{side}', f'eye{side}', (0, -8, 0), boxes=[(-0.5, 0, -8, 1, 8, 16, lid, 'lid')])
        m.part(f'low{side}', f'eye{side}', (0, 8, 0), boxes=[(-0.5, -8, -8, 1, 8, 16, lid, 'lid')])
        m.part(f'flip{side}', 'all', (side * 12, 12, 14), (0, 0, side * 34), [(0 if side > 0 else -40, -1, 0, 40, 3, 12, skull, 'flip')])
    above = 'all'
    for i in range(16):
        size = 11 - i // 3
        m.part(f'v{i}', above, (0, -2 if i == 0 else 0, 2 if i == 0 else 11), boxes=[(-size // 2, -size // 2, 0, size, size, 9, bone, f'v{size}'), (-1, -size // 2 - 12 + i // 2, 2, 2, 12 - i // 2, 5, bone, f'n{i // 2}')])
        above = f'v{i}'
        if i < 9:
            long = 34 - abs(i - 3) * 3
            for side in (-1, 1):
                m.part(f'r{i}{side}', f'v{i}', (side * 4, 0, 4), (0, 0, side * 16), [(0 if side > 0 else -20, -1, -1, 20, 3, 3, bone, 'rib')])
                m.part(f't{i}{side}', f'r{i}{side}', (side * 20, 0, 0), (0, 0, -side * 4), [(-1.5, 0, -1, 3, long, 3, bone, f'side{long}')])
                m.part(f'u{i}{side}', f't{i}{side}', (0, long, 0), (0, 0, side * 52), [(-1.5, 0, -1, 3, 14, 3, bone, 'end')])
                if (i + (side > 0)) % 2 == 0:
                    m.part(f'w{i}{side}', f't{i}{side}', (side * 1.6, 4, 0), boxes=[(0, 0, -7, 0, 9, 15, worms, 'worms')])
                if i in (0, 1, 2):
                    m.part(f'h{i}{side}', f't{i}{side}', (side * 1.7, -2, 0), boxes=[(0, 0, -1, 0, long, 12, shroud, f'shroud{i}')])
        if i in (1, 4, 6, 9, 12):
            for k in range(2):
                m.part(f'x{i}{k}', f'v{i}', (0, -size // 2 - 10, 5), (0, 45 + 90 * k, 0), [(-8, -6, 0, 16, 16, 0, crystal, 'x')])
    m.part('heart', 'v3', (0, 20, 4), boxes=[(-7, -7, -7, 14, 14, 14, lambda s, side, x, y, w, h: (PINK[2 if s.mottle(x // 2, y // 2) > 0 else 1], True)), (-2, -20, -2, 4, 13, 4, glow(PINK, 1))])
    for side in (0, 1):
        m.part(f'fluke{side}', above, (0, 0, 8), (0, 180 * side + (28 if side == 0 else -28), 0), [(0, 0, -7, 38, 2, 16, skull, 'fluke')])

    def pose(t):
        awake = key(t, (0.34, 0), (0.5, 1), (0.84, 1), (0.96, 0))
        beat = max(0, wave(t, 3)) ** 3
        out = {'all': {'y': 2 * wave(t)}, 'jaw': {'rx': 10 * awake + 1.5 * wave(t)}, 'heart': {'s': 0.85 + 0.3 * beat}, 'skull': {'ry': 7 * awake}}
        for i in range(16):
            out[f'v{i}'] = {'ry': 1.6 * wave(t, 1, i * 0.05), 'rx': (1.2 + 1.2 * awake) * wave(t, 1, i * 0.05)}
        for i in range(9):
            for side in (-1, 1):
                out[f'r{i}{side}'] = {'rz': side * -5 * awake * (0.6 + 0.4 * wave(t, 3))}
        for side in (-1, 1):
            out[f'up{side}'] = {'s': (1, 1 - 0.86 * awake, 1)}
            out[f'low{side}'] = {'s': (1, 1 - 0.8 * awake, 1)}
            out[f'flip{side}'] = {'rz': side * 6 * wave(t)}
        return out
    return m.bake(), pose
