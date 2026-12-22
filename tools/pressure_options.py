"""Three looks for each pressure machine to pick from, of few boxes with painted textures (painted.py).
Run: python3 -I tools/pressure_options.py <folder>; writes <folder>/<machine>_<a|b|c>.json and .png, to render only."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from painted import CLEAR, COPPER, HOLE, IRON, SOOT, STEEL, Model, Pic, glass  # noqa: E402


def lid(size, ramp=IRON, bolts=True, panel=3):
    """A plate seen from above: a raised edge, bolts in its corners and a sunk panel."""
    out = Pic(size, size, ramp, round=False, seed=size).edge()
    if size > 8 and panel:
        out.inset(panel)
    return out.corners(1) if bolts and size > 6 else out


def trim(w, h, ramp=IRON, bolts=0):
    """The side of a plate: lit above, dark below, with a bolt every so many pixels."""
    out = Pic(w, h, ramp, round=False, seed=w).edge(lit=3)
    if bolts and h > 2:
        for x in range(bolts // 2, w, bolts):
            out.bolt(x, h // 2)
    return out


def shackle(model, y, wide=6, high=3):
    """A lifting eye: one box with a painted hole."""
    eye = Pic(wide, high, STEEL, 5, round=False).edge(STEEL).rect(2, 1, wide - 2, high, CLEAR)
    top = Pic(wide, 2, STEEL, 6, round=False)
    return model.box((8 - wide / 2, y, 7), (8 + wide / 2, y + high, 9), None, top, north=eye, south=eye,
                     east=Pic(2, high, STEEL, 3, round=False), west=Pic(2, high, STEEL, 3, round=False))


def lung_ball():
    out = Model()
    belly = Pic(10, 8, IRON, 6)
    out.rounded(1, 2, 3, 11, belly.hoop(3, STEEL), Pic(2, 8, IRON, 4, round=False).hoop(3, STEEL), lid(14, bolts=False, panel=0))
    out.square(3, 0, 13, Pic(10, 13, IRON, 5).hoop(0).hoop(11), lid(10, panel=2))
    return shackle(out, 13).gauges(8, 7, 0.5, 4)


def lung_bell():
    out = Model()
    out.square(1, 0, 3, trim(14, 3, STEEL), lid(14, STEEL, panel=0))
    out.square(2, 3, 11, Pic(12, 8, IRON, 6), lid(12, panel=0))
    out.square(4, 11, 13, Pic(8, 2, IRON, 6).hoop(0), lid(8))
    return shackle(out, 13).gauges(8, 7, 1.5, 4)


def lung_bottles():
    out = Model()
    bottle = Pic(6, 12, IRON, 6).hoop(1, STEEL).hoop(9, STEEL)
    crown = lid(6, bolts=False)
    for x in (1, 9):
        for z in (1, 9):
            out.box((x, 0, z), (x + 6, 12, z + 6), bottle, crown)
            out.box((x + 1.5, 12, z + 1.5), (x + 4.5, 14, z + 4.5), Pic(3, 2, STEEL, 4), Pic(3, 3, STEEL, 6, round=False))
    return out.gauges(8, 6.5, 0.3, 4)


def coil(w, turns):
    """Copper pipe wound round and round, seen from the side: three pixels a turn and a dark gap."""
    out = Pic(w, turns * 3, COPPER)
    for y in range(turns * 3):
        for x in range(w):
            out.tone(x, y, Pic.bend(x, w) + (3, 0, -4)[y % 3])
    return out


def still_pot():
    out = Model()
    out.square(1, 0, 8, Pic(14, 8, IRON, 6).hoop(0).hoop(6), lid(14, bolts=False, panel=0))
    out.square(2, 8, 14, coil(12, 2), lid(12, COPPER, bolts=False, panel=0))
    out.square(4, 14, 15, trim(8, 1, COPPER), lid(8, COPPER, bolts=False, panel=0))
    out.square(6.5, 15, 16, Pic(3, 1, STEEL, 4), Pic(3, 3, STEEL, 6, round=False))
    return out.gauges(8, 4, 0.5, 1)


def still_onion():
    out = Model()
    out.square(3, 0, 2, trim(10, 2, bolts=0), lid(10))
    out.rounded(1, 2, 2, 9, Pic(10, 7, COPPER).hoop(5), Pic(2, 7, COPPER, 4, round=False).hoop(5), lid(14, COPPER, bolts=False, panel=0))
    out.square(4, 9, 11, Pic(8, 2, COPPER, 6), lid(8, COPPER, bolts=False))
    out.square(6, 11, 14, Pic(4, 3, COPPER))
    out.square(5, 14, 16, trim(6, 2, STEEL, 0), lid(6, STEEL))
    return out.gauges(8, 5, 0.5, 1)


def still_tubes():
    out = Model()
    out.square(1, 0, 8, Pic(14, 8, IRON, 6).hoop(6), lid(14, bolts=False, panel=0))
    tubes = Pic(10, 5, COPPER)
    for x in range(10):
        for y in range(5):
            tubes.tone(x, y, (-1, 3, 1, -2)[x % 4] if x % 4 < 3 else 0) if x % 4 < 3 else tubes.put(x, y, SOOT)
    out.square(3, 8, 13, tubes)
    out.square(1, 13, 16, trim(14, 3), lid(14))
    return out.gauges(8, 4, 0.5, 1)


def chamber_rods():
    out = Model()
    out.square(0, 0, 3, trim(16, 3), lid(16)).square(0, 13, 16, trim(16, 3), lid(16), lid(16))
    out.planes(2, 3, 13, glass(12, 10))
    rod = Pic(2, 10, STEEL).rect(0, 0, 1, 10, STEEL[6]).rect(1, 0, 2, 10, STEEL[3])
    for x in (0.5, 13.5):
        for z in (0.5, 13.5):
            out.box((x, 3, z), (x + 2, 13, z + 2), rod)
    return out


def chamber_cage():
    out = Model()
    out.square(0, 0, 3, trim(16, 3), lid(16)).square(0, 13, 16, trim(16, 3), lid(16), lid(16))
    pane = glass(14, 10, edge=False)
    for x in (0, 4, 9, 13):
        pane.rect(x, 0, x + 1, 10, STEEL[5 if x < 13 else 3])
    for x in range(14):
        pane.put(x, 4, STEEL[6]).put(x, 5, STEEL[2])
    return out.planes(1, 3, 13, pane)


def chamber_portholes():
    out = Model()
    wall = Pic(16, 16, IRON, round=False).edge().corners(1)
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            far = max(dx, dy, (dx + dy) * 0.7)
            if far < 6:
                lit = x + y < 15
                wall.put(x, y, STEEL[6 if lit else 3] if far > 4.7 else 0xA9CDD6, 255 if far > 4.7 else 34)
                if far < 4.7 and (x + y) in (12, 13):
                    wall.put(x, y, 0xE4F6F8, 110)
    inside = Pic(16, 16)
    inside.rows = [[(px if px[3] < 255 else tuple(c // 2 for c in px[:3]) + (255,)) for px in row] for row in wall.rows]
    out.square(0, 0, 16, wall, lid(16), lid(16))
    out.box((1, 1, 1), (15, 1, 15), None, Pic(14, 14, IRON, 2, round=False))
    a, b = 0.05, 15.95
    out.box((a, 0, a), (b, 16, a), south=inside).box((a, 0, b), (b, 16, b), north=inside)
    return out.box((a, 0, a), (a, 16, b), east=inside).box((b, 0, a), (b, 16, b), west=inside)


def jar_foot(out, inset=1, high=6):
    w = 16 - 2 * inset
    return out.square(inset, 0, high, Pic(w, high, IRON, 6).hoop(0, STEEL).hoop(high - 2), lid(w, panel=2))


def pane_top(w):
    return glass(w, w)


def jar_dome():
    out = jar_foot(Model())
    out.planes(3, 6, 13, glass(10, 7))
    out.box((3, 13, 3), (13, 13, 13), None, pane_top(10))
    out.square(5, 13, 14.5, glass(6, 2), pane_top(6))
    out.square(7, 14.5, 16, Pic(2, 2, STEEL, 5, round=False), Pic(2, 2, STEEL, 7, round=False))
    return out.gauges(6, 3, 0.5, 8)


def jar_globe():
    out = Model()
    out.square(2, 0, 2, trim(12, 2, bolts=0), lid(12, panel=0))
    out.square(4, 2, 7, Pic(8, 5, IRON, 5))
    out.square(3, 7, 8, trim(10, 1, STEEL, 0), lid(10, STEEL, bolts=False, panel=0))
    out.planes(2, 8, 14, glass(12, 6)).box((2, 14, 2), (14, 14, 14), None, pane_top(12))
    out.square(4, 14, 16, glass(8, 2), pane_top(8))
    return out.gauges(6, 4.5, 2.5, 8)


def jar_straps():
    out = jar_foot(Model())
    pane = glass(10, 8)
    pane.rect(4, 0, 5, 8, STEEL[6]).rect(5, 0, 6, 8, STEEL[3])
    top = pane_top(10).rect(4, 0, 5, 10, STEEL[7]).rect(5, 0, 6, 10, STEEL[5]).rect(0, 4, 10, 5, STEEL[7]).rect(0, 5, 10, 6, STEEL[5])
    out.planes(3, 6, 14, pane).box((3, 14, 3), (13, 14, 13), None, top)
    out.square(6, 14, 15.5, trim(4, 2, STEEL, 0), lid(4, STEEL))
    return out.gauges(6, 3, 0.5, 8)


def big(wide, tall, side, top, ends, inset, foot=3, head=3):
    """What three looks of the receiver share: a foot, a body and a head over the whole tank, their pictures repeated a
    block at a time as the blocks would show them."""
    out, w = Model(), 16 * wide
    def span(low, high, inset, pic, cap=None):
        for i in range(wide):
            a, b = 16 * i + (inset if i == 0 else 0), 16 * (i + 1) - (inset if i == wide - 1 else 0)
            part = pic.copy(int(a - 16 * i), 0, int(b - a), pic.h)
            out.box((a, low, inset), (b, high, inset), north=part).box((a, low, w - inset), (b, high, w - inset), south=part)
            out.box((inset, low, a), (inset, high, b), west=part).box((w - inset, low, a), (w - inset, high, b), east=part)
            for j in range(wide if cap else 0):
                c, d = 16 * j + (inset if j == 0 else 0), 16 * (j + 1) - (inset if j == wide - 1 else 0)
                out.box((a, high, c), (b, high, d), None, cap(i, j).copy(int(a - 16 * i), int(c - 16 * j), int(b - a), int(d - c)))
    h = 16 * tall
    span(0, foot, 0, ends, top if inset else None)
    for y in range(tall):
        low, high = max(foot, 16 * y), min(h - head, 16 * y + 16)
        span(low, high, inset, side.copy(0, 16 * (y + 1) - high, 16, high - low))
    span(h - head, h, 0, ends, top)
    return out


def cap(wide, ramp=IRON):
    """The top of a tank a block at a time: one edge round the whole tank and nothing along the seams."""
    def at(i, j):
        whole = Pic(16 * wide, 16 * wide, ramp, round=False, seed=9).edge().inset(3).corners(1)
        return whole.copy(16 * i, 16 * j, 16, 16)
    return at


def big_gauge(out, wide, front, y):
    if wide == 1:
        return out.gauges(8, y, front, 5)
    one = Model().gauges(12, y, front, 5)
    whole = Model()
    whole.pictures = one.pictures
    edge = 16 * wide
    for element in one.elements:
        a, b = list(element['from']), list(element['to'])
        for i in (0, 2):
            stretched = b[i] - a[i] > 14
            a[i], b[i] = (a[i], b[i] + edge - 16) if stretched else (a[i] + edge / 2 - 8, b[i] + edge / 2 - 8)
        thin = [i for i in (0, 2) if a[i] == b[i]]
        for i in thin:
            a[i] = b[i] = element['from'][i] if element['from'][i] < 8 else element['from'][i] + edge - 16
        new = dict(element, **{'from': a, 'to': b})
        if 'rotation' in new:
            o = list(new['rotation']['origin'])
            for i in (0, 2):
                o[i] = a[i] if i in thin else o[i] + edge / 2 - 8
            new['rotation'] = dict(new['rotation'], origin=o)
        whole.elements.append(new)
    return out.shifted(0, 0, 0, whole)


def tank_side(seed=4):
    """A wall that repeats a block at a time: upright plates with a seam at every block's edge."""
    out = Pic(16, 16, IRON, 5, round=False, seed=seed)
    for y in range(16):
        out.tone(0, y, 1).tone(15, y, -2)
    return out


def receiver_hoops(n):
    side = tank_side().hoop(7, STEEL)
    return big_gauge(big(n, n, side, cap(n), trim(16, 3, bolts=8), 1), n, 0, 8)


def receiver_ribs(n):
    side = tank_side(6).ribs(4, start=1)
    return big_gauge(big(n, n, side, cap(n), trim(16, 2, STEEL, 0), 1, 2, 2), n, 0, 8)


def receiver_frame(n):
    w = 16 * n
    out, drum = Model(), Pic(16, 16, IRON, 5, round=False, seed=7).hoop(0)
    brace = Pic(16, 16)
    for i in range(16):
        for x in (i, 15 - i):
            brace.put(x, i, STEEL[5]).put(x, i + 1, STEEL[2])
    brace.rect(0, 0, 1, 16, STEEL[6]).rect(1, 0, 2, 16, STEEL[3]).rect(14, 0, 15, 16, STEEL[5]).rect(15, 0, 16, 16, STEEL[3])
    brace.rect(0, 0, 16, 1, STEEL[6]).rect(0, 1, 16, 2, STEEL[3]).rect(0, 14, 16, 15, STEEL[5]).rect(0, 15, 16, 16, STEEL[2])
    for i in range(n):
        for y in range(n):
            a, b, low = 16 * i, 16 * i + 16, 16 * y
            back = brace.mirrored()
            out.box((a, low, 0), (b, low + 16, 0), north=brace, south=back).box((a, low, w), (b, low + 16, w), north=back, south=brace)
            out.box((0, low, a), (0, low + 16, b), west=brace, east=back).box((w, low, a), (w, low + 16, b), west=back, east=brace)
            c, d = (a + 2 if i == 0 else a), (b - 2 if i == n - 1 else b)
            high = low + (15 if y == n - 1 else 16)
            part = drum.copy(c - a, 0, d - c, high - low)
            out.box((c, low, 2), (d, high, 2), north=part).box((c, low, w - 2), (d, high, w - 2), south=part)
            out.box((2, low, c), (2, high, d), west=part).box((w - 2, low, c), (w - 2, high, d), east=part)
        for j in range(n):
            c, d = 16 * i + 2 * (i == 0), 16 * i + 16 - 2 * (i == n - 1)
            e, f = 16 * j + 2 * (j == 0), 16 * j + 16 - 2 * (j == n - 1)
            out.box((c, w - 1, e), (d, w - 1, f), None, cap(n)(i, j).copy(c - 16 * i, e - 16 * j, d - c, f - e))
    return big_gauge(out, n, -0.5, 8)


def wheel(out, low, high):
    """A cogwheel: a solid eight-sided disc of two crossing squares, and eight teeth of four long bars through it."""
    t = int(high - low)
    disc, rim = Pic(12, 12, STEEL, 3, round=False), Pic(12, t - 1, STEEL, 2, round=False)
    disc.rect(1, 1, 11, 11, STEEL[2]).rect(3, 3, 9, 9, STEEL[3])
    bar, tip = Pic(18, 3, STEEL, 4, round=False), Pic(3, t, STEEL, 4, round=False)
    flank = Pic(18, t, STEEL, 2, round=False)
    for x in range(18):
        bar.tone(x, 0, 1).tone(x, 2, -1)
    for x in range(3):
        tip.tone(x, 0, 2).tone(x, t - 1, -2)
    for i in range(2):
        a, b, hair = 2, 14, 0.01 * i
        out.box((a, low + 0.5 + hair, a), (b, high - 0.5 - hair, b), rim, disc, disc, turn=45 * i)
    for i in range(4):
        hair = 0.01 * i
        out.box((6.5, low + hair, -1), (9.5, high - hair, 17), None, bar.turned(), bar.turned(), turn=45 * i - 45, north=tip, south=tip, east=flank, west=flank)
    return out


def mouth(w, hole):
    """The open end of a pipe: a raised edge, bolts and a dark hole."""
    out = Pic(w, w, IRON, 6, round=False).edge().corners(1, STEEL)
    a = (w - hole) // 2
    return out.rect(a, a, w - a, w - a, HOLE).rect(a, a, w - a, a + 1, 0x08080A)


def pump_wheel():
    out, flange = Model(), trim(10, 3).triangle(1)
    out.square(3, 0, 3, flange, mouth(10, 4), mouth(10, 6)).square(3, 13, 16, flange, mouth(10, 6), mouth(10, 4))
    return wheel(out.square(5, 3, 13, Pic(6, 10, IRON, 6)), 6, 10)


def pump_barrel():
    out = Model()
    out.square(5, 0, 16, Pic(6, 16, IRON, 6), mouth(6, 4), mouth(6, 4))
    barrel = Pic(10, 12, IRON, 6).hoop(0).hoop(10).triangle(8)
    out.square(3, 2, 14, barrel, lid(10, bolts=False, panel=0), lid(10, bolts=False, panel=0))
    return wheel(out, 6.5, 9.5)


def pump_cone():
    out = Model()
    out.square(2, 0, 5, Pic(12, 5, IRON, 6).hoop(3).triangle(1), lid(12, bolts=False, panel=0), mouth(12, 8))
    out.square(4, 5, 12, Pic(8, 7, IRON, 6), lid(8, bolts=False, panel=0))
    out.square(5, 12, 16, Pic(6, 4, IRON, 6).hoop(0), mouth(6, 4))
    return wheel(out, 6, 10)


def pipe(out, axis, low, high, half, pic, front=None, back=None, at=(8, 8, 8)):
    """A square pipe along an axis; pic runs along it from left to right."""
    i = 'xyz'.index(axis)
    a, b = [c - half for c in at], [c + half for c in at]
    a[i], b[i] = low, high
    part = pic.copy(0, 0, int(round(high - low)), int(2 * half))
    if axis == 'y':
        return out.box(a, b, part.turned(), front, back)
    return out.box(a, b, None, part.turned(), part.turned(), east=part, west=part, north=front, south=back)


def lengthwise(length, wide):
    """The side of a pipe that lies: a gleam above its middle, dark towards both edges."""
    out = Pic(length, wide, IRON, 6, round=False, seed=11)
    for x in range(length):
        for y in range(wide):
            out.tone(x, y, (Pic.bend(y, wide) * 2 if wide > 4 else (1, 3, 0, -3)[y]) + (Pic.grain(x, y, 11) > 0))
    return out


def run(side, half, flange, joint, collar=None):
    """Two blocks of line from a holder in the north to a bend down in the south."""
    out, w = Model(), int(2 * half)
    pipe(out, 'z', 1, 24, half, side(23, w))
    pipe(out, 'y', 0, 8, half, side(8, w), at=(8, 8, 24))
    flange(out, 'z', 0, True)
    joint(out)
    if collar:
        collar(out)
    return out


def plate(out, axis, low, w, thick, ramp=IRON, hole=0, at=(8, 8, 8)):
    edge = Pic(thick, w, ramp, 5, round=False).edge(ramp, 2)
    face = mouth(w, hole) if hole else Pic(w, w, ramp, 5, round=False).edge().corners(1, STEEL)
    return pipe(out, axis, low, low + thick, w / 2, edge, face, face, at)


def cube(out, half, ramp=IRON, z=24):
    pic = lid(int(2 * half), ramp)
    return out.box((8 - half, 8 - half, z - half), (8 + half, 8 + half, z + half), pic, pic, pic)


def line_collars():
    return run(lengthwise, 3, lambda o, a, low, end: plate(o, a, low, 10, 2, hole=4),
               lambda o: cube(o, 4), lambda o: plate(plate(o, 'z', 7, 8, 2, STEEL), 'z', 15, 8, 2, STEEL))


def ribbed(length, wide):
    out = Pic(length, wide, IRON, 5, round=False)
    for x in range(length):
        for y in range(wide):
            out.tone(x, y, (3, -4)[x % 2] + (Pic.bend(y, wide) if x % 2 == 0 else 0))
    return out


def line_hose():
    return run(ribbed, 3, lambda o, a, low, end: plate(o, a, low, 8, 3, STEEL, hole=4), lambda o: cube(o, 4, STEEL))


def line_flanges():
    def flanges(o):
        plate(o, 'z', 15, 8, 2)
        return plate(o, 'y', 0, 8, 1, at=(8, 8, 24))
    return run(lengthwise, 2, lambda o, a, low, end: plate(o, a, low, 8, 1, hole=2), lambda o: cube(o, 3), flanges)


OPTIONS = {
    'void_lung': (lung_ball, lung_bell, lung_bottles),
    'condenser': (still_pot, still_onion, still_tubes),
    'crystallization_chamber': (chamber_rods, chamber_cage, chamber_portholes),
    'bell_jar': (jar_dome, jar_globe, jar_straps),
    'vacuum_receiver': tuple(lambda f=f: f(1) for f in (receiver_hoops, receiver_ribs, receiver_frame)),
    'vacuum_receiver_tank': tuple(lambda f=f: f(2) for f in (receiver_hoops, receiver_ribs, receiver_frame)),
    'vacuum_pump': (pump_wheel, pump_barrel, pump_cone),
    'vacuum_line': (line_collars, line_hose, line_flanges),
}


if __name__ == '__main__':
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for machine, looks in OPTIONS.items():
        print(machine, *(look().write(folder, f'{machine}_{letter}') for letter, look in zip('abc', looks)))
