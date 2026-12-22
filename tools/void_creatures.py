"""Placeholder textures for what lives in the void, in palettes/void.gpl, and a second one for each with what glows.

The boxes here are those of the models (DriftrayModel, DriftbellModel, KnellModel, FalseLightModel). Run: python3 -I tools/void_creatures.py [--force]"""
import argparse
import math
import os
import random
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import png  # noqa: E402
from png_read import decode  # noqa: E402
import void_textures as void  # noqa: E402
from void_textures import APRICOT, BLUE, CLEAR, DARK, DRIFT, PINK  # noqa: E402

ENTITY = os.path.join(void.TEXTURES, 'entity')
BONE = void.ramp(0x4B4660, 0x8F8A92, 0xC9C3B4, 0xEDE8D6)


class Sheet:
    def __init__(self, wide, high, seed):
        self.rows = [[CLEAR] * wide for _ in range(high)]
        self.glow = [[CLEAR] * wide for _ in range(high)]
        self.rng = random.Random(seed)
        self.grain = {}

    def box(self, u, v, w, h, d, paint):
        """{@code paint(side, x, y, wide, high)} gives a pixel's colour, or a colour and True if it glows."""
        for side, (x0, y0, wide, high) in {
                'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}.items():
            for y in range(high):
                for x in range(wide):
                    colour = paint(side, x, y, wide, high)
                    glows = len(colour) == 2
                    colour = colour[0] if glows else colour
                    self.rows[y0 + y][x0 + x] = colour
                    if glows:
                        self.glow[y0 + y][x0 + x] = colour

    def mottle(self, x, y):
        """Grain in lumps of two pixels, from -1 to 1."""
        a = self.grain.setdefault((x // 2, y // 2), self.rng.uniform(-1, 1))
        b = self.grain.setdefault((x, y, 'fine'), self.rng.uniform(-1, 1))
        return 0.65 * a + 0.35 * b

    def save(self, name, force):
        for suffix, rows in (('', self.rows), ('_glow', self.glow)):
            path = os.path.join(ENTITY, name + suffix + '.png')
            if os.path.exists(path) and not force:
                print('kept', name + suffix)
            else:
                png(path, rows)


def shade(ramp, at):
    return ramp[max(0, min(len(ramp) - 1, round(at)))]


def driftray():
    s = Sheet(64, 64, 4)

    def skin(side, x, y, wide, high, light=0.0):
        grain = s.mottle(x + wide * 3, y + high * 5) * 0.7
        if side == 'bottom':
            return shade(DRIFT, 5.2 + grain + light)
        if side == 'top':
            return shade(DRIFT, 1.6 + grain + light)
        return shade(DRIFT, 2.4 + grain + light + (1.4 if y >= high / 2 else 0))

    def body(side, x, y, wide, high):
        middle = abs(x - (wide - 1) / 2)
        if side == 'top':
            if middle in (1.5, 2.5) and y in (3, 7, 11) and (middle == 1.5) == (y != 7):
                return BLUE[4], True
            if middle < 1 and y % 2 == 0:
                return DRIFT[0]
            return skin(side, x, y, wide, high, -0.8 if middle < 2 else 0)
        if side == 'bottom' and middle in (2.5,) and 3 < y < 11 and y % 2:
            return DRIFT[2]
        if side == 'front':
            return DRIFT[1] if y == 2 and 0 < x < wide - 1 else skin(side, x, y, wide, high)
        if side in ('left', 'right') and y == 1 and (x if side == 'left' else wide - 1 - x) == 2:
            return PINK[4], True
        return skin(side, x, y, wide, high)

    def wing(far):
        def paint(side, x, y, wide, high):
            if side in ('top', 'bottom'):
                if y == 0:
                    return BLUE[4 if (x + far) % 3 else 3], True
                if y == 1:
                    return BLUE[1]
                if side == 'top' and (x * 3 + y * 5 + far) % 17 == 0 and 2 < y < high - 1:
                    return BLUE[3], True
                if y == high - 1:
                    return DRIFT[4]
            if side == 'back':
                return BLUE[3], True
            return skin(side, x, y, wide, high, 0.5 if far else 0)
        return paint
    s.box(0, 0, 8, 4, 15, body)
    s.box(0, 19, 10, 2, 11, wing(0))
    s.box(0, 32, 11, 1, 7, wing(5))
    s.box(0, 40, 2, 2, 12, skin)
    s.box(28, 40, 1, 1, 12, lambda side, x, y, w, h: skin(side, x, y, w, h, -0.5))

    def bulb(side, x, y, wide, high):
        return PINK[5 if x in (1, 2) and y in (1, 2) else 4 if (x + y) % 3 else 3], True
    s.box(46, 0, 4, 4, 4, bulb)
    s.save('driftray', args.force)


FLESH = [(0x14, 0x1A, 0x3A), (0x1E, 0x2C, 0x5C), (0x2B, 0x4A, 0x86), (0x3F, 0x74, 0xB4), (0x63, 0xBB, 0xE0), (0x8B, 0xDC, 0xF7), (0xD6, 0xF6, 0xFF)]


def driftbell():
    s = Sheet(64, 64, 6)

    def clear(at, alpha):
        return (*shade(FLESH, at)[:3], alpha)

    def bell(low, ribs):
        def paint(side, x, y, wide, high):
            grain = s.mottle(x + wide * 3, y + high * 5) * 0.5
            if side == 'bottom':
                return clear(1, 110) if low else CLEAR
            if side == 'top':
                far = math.hypot(x - (wide - 1) / 2, y - (high - 1) / 2)
                if far < 1.6 and wide == 6:
                    return clear(6, 240), True
                rib = abs(abs(x - (wide - 1) / 2) - abs(y - (high - 1) / 2)) < 0.6
                return (clear(5, 225), True) if rib else clear(4.2 - far / 2.6 + grain, 165)
            if y == 0:
                return clear(5, 225), True
            if (x - wide // 2) % ribs == 0:
                return clear(5 - y * 0.4, 215), True
            return clear(3.4 - (y / 2 if low else 0) + grain, 145)
        return paint

    def heart(side, x, y, wide, high):
        far = abs(x - 2) + abs(y - 2)
        return PINK[5 if far < 1 else 4 if far < 3 else 3], True

    def hem(side, x, y, wide, high):
        if side not in ('front', 'back') or y > (x * 5 % 7 > 2) + (x % 3 == 1):
            return CLEAR
        return (PINK[4 if y == 0 else 3], True) if x % 4 == 1 else clear(5 - y, 235)

    def limb(start):
        def paint(side, x, y, wide, high):
            if side not in ('front', 'back'):
                return CLEAR
            down = start + y
            middle = 1 + round(math.sin(down * 0.8) * 0.9)
            if x == middle:
                return clear(5 - down / 6, 230 - down * 4)
            return (PINK[4], True) if down % 4 == 1 and x == max(0, middle - 1) and down < 21 else CLEAR
        return paint

    def arm(start):
        def paint(side, x, y, wide, high):
            down = start + y
            if side not in ('front', 'back') or (x + down // 2) % 4 == 0 or down >= 16 - x % 2 * 3 or down > 9 and x in (0, 4):
                return CLEAR
            return shade(PINK, 4 - down / 5)[:3] + (225 - down * 5,)
        return paint
    s.box(0, 0, 12, 5, 12, bell(True, 4))
    s.box(0, 17, 10, 4, 10, bell(False, 5))
    s.box(0, 31, 6, 2, 6, bell(False, 3))
    s.box(24, 31, 5, 5, 5, heart)
    s.box(0, 41, 14, 3, 0, hem)
    s.box(48, 0, 3, 12, 0, limb(0))
    s.box(48, 12, 3, 12, 0, limb(12))
    s.box(48, 24, 5, 9, 0, arm(0))
    s.box(48, 33, 5, 9, 0, arm(9))
    s.save('driftbell', args.force)


def knell():
    s = Sheet(256, 128, 7)

    def clear(at, alpha):
        return (*shade(FLESH, at)[:3], max(0, min(255, int(alpha))))

    def bell(level, lines):
        def paint(side, x, y, wide, high):
            grain = s.mottle(x + wide * 3, y + high * 5) * 0.7
            if side == 'bottom':
                return clear(0.6 + grain, 95) if level == 0 else CLEAR
            across = abs(x - (wide - 1) / 2)
            if side == 'top':
                along = abs(y - (high - 1) / 2)
                if level == 3:
                    return clear(6 if max(across, along) < 3 else 4.6, 235), True
                if abs(across - along) < 0.6 or min(across, along) < 0.6 and max(across, along) > wide / 4:
                    return clear(4.8, 215), True
                return clear(3.9 - max(across, along) / wide * 3 + grain, 150)
            if y == 0:
                return clear(5 - level * 0.2, 225), True
            if across % lines == lines // 2 + 0.5 and (y + int(across)) % 5:
                return clear(4.6 - y * 0.18, 205), True
            if level == 0 and y == high - 1:
                return clear(4.2, 215), True
            return clear(3.1 - (y / high * 1.7 if level < 2 else 0) + grain, 140)
        return paint

    def ring(side, x, y, wide, high):
        if side in ('top', 'bottom'):
            far = math.hypot(x - (wide - 1) / 2, y - (high - 1) / 2)
            if not 2 < far < 5.2:
                return CLEAR
            return PINK[5 if 3 < far < 4.2 else 3], True
        return (PINK[4 if y == 1 else 3], True) if 1 < x < wide - 2 else CLEAR

    def hem(side, x, y, wide, high):
        lobe = abs(x % 11 - 5)
        end = high - 1 - (lobe * lobe) // 7
        if side not in ('front', 'back') or y > end:
            return CLEAR
        if y >= end - 1:
            return PINK[4 if lobe < 2 else 3], True
        return clear(4.8 - y * 0.35, 215 - y * 12)

    def limb(joint):
        def paint(side, x, y, wide, high):
            if side in ('top', 'bottom'):
                return CLEAR
            down = joint * 24 + y
            if down > 84 and (down + x) % 3 == 0:
                return CLEAR
            if down % 16 in (7, 8):
                return PINK[4 if down % 16 == 7 else 3], True
            return clear(4.6 - down / 26 - (x == 0) * 0.5, 225 - down * 1.2)
        return paint

    def arm(joint):
        def paint(side, x, y, wide, high):
            down = joint * 22 + y
            left, right = [round(math.sin(down * 0.55 + turn) * 1.4) + down // 16 for turn in (0, 2.2)]
            if side not in ('front', 'back') or not left <= x < wide - right or down > 60 - x * 5 % 9:
                return CLEAR
            if x in (left, wide - right - 1):
                return PINK[4], True
            if (x + down // 3) % 5 == 0 and down % 3:
                return CLEAR
            return shade(PINK, 3.4 - down / 24 + s.mottle(x, down) * 0.8)[:3] + (215 - down * 2,)
        return paint
    for level, (u, v, wide, high, lines) in enumerate(((0, 0, 40, 10, 5), (0, 50, 34, 8, 5), (0, 92, 22, 5, 5), (88, 92, 10, 2, 3))):
        s.box(u, v, wide, high, wide, bell(level, lines))
    s.box(136, 50, 10, 3, 10, ring)
    s.box(0, 119, 44, 8, 0, hem)
    for joint in range(4):
        s.box(160 + joint * 8, 0, 2, 24, 2, limb(joint))
    for joint in range(3):
        s.box(192, joint * 22, 12, 22, 0, arm(joint))
    s.save('knell', args.force)


def block(name):
    return decode(open(os.path.join(void.TEXTURES, 'block', name + '.png'), 'rb').read())[2]


def false_light():
    s = Sheet(256, 128, 9)
    lamp, chain = block('umbrite_lamp'), void.vanilla('iron_chain')

    def skin(side, x, y, wide, high, light=0.0):
        grain = s.mottle(x + wide * 3, y + high * 5) * 1.1
        up = {'top': 1.4, 'bottom': -0.8}.get(side, 0.9 - 1.4 * y / high)
        return shade(DARK, 1.6 + grain + up + light)

    def body(side, x, y, wide, high):
        if side in ('left', 'right'):
            ahead = x if side == 'left' else wide - 1 - x
            if y in (11, 15) and ahead % 5 == 2 and ahead > 5:
                return PINK[3], True
        return skin(side, x, y, wide, high)

    def head(side, x, y, wide, high):
        if side in ('left', 'right'):
            ahead = x if side == 'left' else wide - 1 - x
            if 3 <= ahead <= 5 and 2 <= y <= 4:
                return (PINK[5] if ahead == 4 and y == 3 else PINK[3]), True
            if 2 <= ahead <= 6 and 1 <= y <= 5:
                return DARK[0]
        if side == 'bottom':
            return shade(PINK, 0.2 + s.mottle(x, y) * 0.4)
        return skin(side, x, y, wide, high, 0.3)

    def jaw(side, x, y, wide, high):
        if side == 'top':
            return shade(PINK, 0.3 + s.mottle(x, y) * 0.5 + (0.8 if abs(x - wide / 2) < 4 else 0))
        return skin(side, x, y, wide, high, 0.2)

    def teeth(down):
        def paint(side, x, y, wide, high):
            at = y if down else high - 1 - y
            long = (7, 4, 6, 3, 7, 5)[x // 4 % 6]
            narrow = abs(x % 4 - 1.5) > (1.6 if at < long * 0.45 else 0.6)
            if at >= long or narrow:
                return CLEAR
            return BONE[3 if at > long * 0.5 else 2 if at else 1]
        return paint

    def fan(side, x, y, wide, high):
        if side not in ('left', 'right'):
            return skin(side, x, y, wide, high)
        back = x if side == 'left' else wide - 1 - x
        back = back if side == 'left' else back
        edge = (y * 5) % 7 < 2
        if back >= wide - 1 - (2 if y % 4 == 0 else 0) and edge:
            return CLEAR
        return DARK[4] if y % 4 == 1 else shade(DARK, 1.6 + s.mottle(x, y))

    def spines(side, x, y, wide, high):
        if side not in ('left', 'right'):
            return CLEAR
        ahead = x if side == 'left' else wide - 1 - x
        tall = 8 - abs(ahead - 8) * 0.45
        return CLEAR if high - y > tall + (1.5 if ahead % 4 == 0 else -1.5) else DARK[4] if ahead % 4 == 0 else DARK[2]

    s.box(0, 0, 26, 22, 24, body)
    s.box(0, 46, 24, 9, 16, head)
    s.box(100, 0, 23, 7, 0, teeth(True))
    s.box(100, 8, 0, 7, 15, teeth(True))
    s.box(180, 40, 0, 8, 20, spines)
    s.box(150, 96, 20, 18, 8, body)
    s.box(0, 71, 25, 5, 20, jaw)
    s.box(100, 30, 24, 7, 0, teeth(False))
    s.box(100, 38, 0, 7, 17, teeth(False))
    s.box(0, 96, 14, 14, 14, body)
    s.box(58, 88, 1, 24, 16, fan)
    s.box(94, 96, 1, 12, 15, fan)
    s.box(128, 64, 3, 15, 3, lambda side, x, y, w, h: skin(side, x, y, w, h, 0.5))
    s.box(142, 64, 2, 2, 14, lambda side, x, y, w, h: skin(side, x, y, w, h, 0.5))
    s.box(176, 64, 2, 2, 12, lambda side, x, y, w, h: skin(side, x, y, w, h, 0.5))
    for y in range(10):
        for x in range(3):
            s.rows[86 + y][128 + x] = chain[y][x]
            s.rows[86 + y][134 + x] = chain[y][x + 3]
            s.rows[86 + y][131 + x] = chain[y][x]
            s.rows[86 + y][137 + x] = chain[y][x + 3]
    s.box(192, 0, 16, 16, 16, lambda side, x, y, w, h: (tuple(lamp[y][x]), True))
    s.save('false_light', args.force)


if __name__ == '__main__':
    import zipfile
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=void.JAR)
    args = parser.parse_args()
    void.jar = zipfile.ZipFile(args.jar)
    driftray()
    driftbell()
    knell()
    false_light()
