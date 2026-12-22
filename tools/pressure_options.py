"""Three looks to pick from for every pressure machine but the Atmospheric Engine, as models to render, not for the game.
Run: python3 -I tools/pressure_options.py <folder>

Writes <folder>/<machine>_<a|b|c>.json, each a whole picture: the machine with its gauges, a run of line, a tank.
a is what pressure_models.py builds. Once the looks are picked, they move there and this goes.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pressure_models as models  # noqa: E402
import round_iron as iron  # noqa: E402
from pressure_look import turned  # noqa: E402
from round_iron import about, all_round, bolts, box, disc, drum, gauge, needle, part, ring, tube  # noqa: E402

stacked = models.stacked
UPRIGHT = ('north', 'east', 'south', 'west')


def moved(elements, x=0, y=0, z=0):
    def shift(p):
        return [p[0] + x, p[1] + y, p[2] + z]
    return [dict(e, **{'from': shift(e['from']), 'to': shift(e['to'])},
                 **({'rotation': dict(e['rotation'], origin=shift(e['rotation']['origin']))} if 'rotation' in e else {})) for e in elements]


def dials(size, y, front, back, atm):
    return all_round(gauge(size, y, front, back) + needle(size, y, front, atm))


def shackle(y, wide=3):
    return [box((8 - wide, y, 7), (9.5 - wide, y + 3, 9), 'rod'), box((6.5 + wide, y, 7), (8 + wide, y + 3, 9), 'rod'),
            box((8 - wide, y + 2, 7), (8 + wide, y + 3.5, 9), 'steel')]


def lung_bell():
    bell = drum(7.7, 0, 1.8, 'steel', 'steel_top', inner=6.9) + disc(7.6, 0.1, 'dark', back=True)
    bell += stacked([(6.9, 1.8, 7.2), (6.4, 7.2, 9.4), (5.5, 9.4, 11.2), (4.2, 11.2, 12.6), (2.6, 12.6, 13.6)], 'shell', 'shoulder')
    return bell + drum(1.9, 13.6, 14.4, 'steel', 'steel_top') + shackle(14.4, 2.6) + bolts(7.3, 1.8, start=45, count=4) + dials('small', 5.4, 0.3, 2.4, 4)


def lung_bottles():
    out = []
    for x in (4.4, 11.6):
        for z in (4.4, 11.6):
            out += stacked([(3.6, 0.8, 11), (2.9, 11, 12.2), (1.6, 12.2, 13.2)], 'shell', 'shoulder', centre=(x, z))
            out += drum(0.9, 13.2, 14.2, 'steel', 'steel_top', centre=(x, z))
    for low in (2.2, 9.4):
        out.append(box((0.5, low, 0.5), (15.5, low + 1.3, 15.5), 'steel', up='plate', down='plate'))
    out.append(box((1, 0, 1), (15, 0.8, 15), 'band', up='plate', down='plate'))
    out += [about(box((7, 14.2, 1.6), (9, 15.2, 14.4), 'rod'), lean) for lean in (45, 135)]
    return out + shackle(15, 2.6) + dials('small', 6.4, 0.2, 4, 4)


def condenser_onion():
    foot = drum(5.6, 0, 1.8, 'band', 'shoulder', 'plate')
    pot = stacked([(5.9, 1.8, 3), (7, 3, 7.4), (6.3, 7.4, 8.8), (5, 8.8, 10), (3.4, 10, 11), (2.3, 11, 14.4)], 'copper_shell', 'copper_top')
    seam = drum(7.25, 6.2, 7.4, 'copper', 'copper_top', 'copper_top', inner=6.8)
    cap = drum(3.2, 11.8, 12.8, 'steel', 'steel_top', 'steel_top') + stacked([(3.6, 14.4, 15.4), (2.2, 15.4, 16.2)], 'band', 'shoulder')
    return foot + pot + seam + cap + dials('small', 5, 0.2, 2.4, 1)


def condenser_tubes():
    foot = stacked([(7.4, 0, 1), (6.9, 1, 5.4), (7.4, 5.4, 6.4)], 'shell', 'shoulder')
    head = drum(7.4, 12.2, 14.6, 'band', 'shoulder', 'shoulder') + drum(5.6, 14.6, 15.4, 'steel', 'plate') + bolts(6.6, 14.6)
    pipes = []
    for i in range(8):
        a = math.radians(45 * i + 22.5)
        pipes += tube(1.15, 6.4, 12.2, 'copper_rod', centre=(8 + 5.5 * math.sin(a), 8 + 5.5 * math.cos(a)))
    return foot + head + pipes + tube(3.4, 6.4, 12.2, 'dark') + dials('tiny', 3.2, 0.5, 2.4, 1)


def chamber_cage():
    glass = tube(6.2, 3, 13, 'pane')
    bars = [box((7.4, 2.6, 0.7), (8.6, 13.4, 1.7), 'rod', UPRIGHT, degrees=45 * i + 22.5) for i in range(8)]
    hoops = drum(6.9, 7.4, 8.6, 'steel', 'steel_top', 'steel_top', inner=6.2)
    foot = drum(7.9, 0, 1.6, 'band', 'shoulder', 'plate') + drum(7.4, 1.6, 3, 'shell', 'plate')
    head = drum(7.4, 13, 14.2, 'shell', None, 'shoulder') + stacked([(7.9, 14.2, 15.2), (5.8, 15.2, 16)], 'band', 'shoulder')
    return foot + head + bars + hoops + glass


def chamber_portholes():
    out = []
    for side in range(4):
        wall = [box((1, 2, 1), (3.4, 14, 2), 'shell', ('north', 'south')), box((12.6, 2, 1), (15, 14, 2), 'shell', ('north', 'south')),
                box((3.4, 2, 1), (12.6, 3.4, 2), 'shell', ('north', 'south', 'up')), box((3.4, 12.6, 1), (12.6, 14, 2), 'shell', ('north', 'south', 'down'))]
        wall += [box((x, y, 1), (x + 1.4, y + 1.4, 2), 'shell', ('north', 'south')) for x in (3.4, 11.2) for y in (3.4, 11.2)]
        wall += drum(5.7, 0.2, 1.4, 'steel', 'steel_top', inner=4.6, axis='z') + tube(4.6, 0.2, 2, 'dark', 'z', inward=True)
        wall += bolts(5.15, 0.2, 'z', height=0.5, size=0.9)
        wall.append({'from': [3.4, 3.4, 1.6], 'to': [12.6, 12.6, 1.6], 'faces': {'north': dict(part('pane'), uv=[0, 0, 4, 8])}})
        out += [turned(e, side) for e in wall]
    for low, high in ((0, 2), (14, 16)):
        out.append(box((0.4, low, 0.4), (15.6, high, 15.6), 'band', up='plate', down='plate'))
    return out


def jar_globe():
    foot = stacked([(7, 0, 1.2), (5.4, 1.2, 2.2), (4, 2.2, 6), (5.4, 6, 7)], 'band', 'shoulder')
    globe = []
    steps = ((3.6, 7, 7.8), (5.1, 7.8, 9), (6, 9, 12.6), (5.1, 12.6, 13.9), (3.6, 13.9, 14.8))
    for i, (a, low, high) in enumerate(steps):
        above = steps[i + 1][0] if i + 1 < len(steps) else 1
        globe += tube(a, low, high, 'pane')
        globe += ring(above, a, high, 'pane_top') if above < a else ring(a, above, high, 'pane_top', back=True)
    knob = drum(1.6, 14.8, 15.4, 'steel', 'steel_top') + drum(1, 15.4, 16.6, 'steel', 'steel_top')
    return foot + knob + dials('tiny', 4, 3, 5, 10) + globe


STRAPPED = ((6.2, 5, 9.8), (5.6, 9.8, 11.8), (4.5, 11.8, 13.3), (2.8, 13.3, 14.4))


def jar_straps():
    foot = stacked([(7.6, 0, 1), (7.1, 1, 4.2)], 'shell', 'shoulder') + drum(6.8, 4.2, 5, 'steel', 'plate')
    dome, strap = [], []
    for i, (a, low, high) in enumerate(STRAPPED):
        above = STRAPPED[i + 1][0] if i + 1 < len(STRAPPED) else 1
        dome += tube(a, low, high, 'pane') + ring(above, a, high, 'pane_top')
        strap.append(box((7.1, low, 7.3 - a), (8.9, high + 0.7, 8 - a), 'rod'))
        strap.append(box((7.1, high, 7.4 - a), (8.9, high + 0.7, 8 - above), 'steel'))
    straps = [about(e, 45 + 90 * i) for i in range(4) for e in strap]
    hub = drum(2.2, 14.4, 15.6, 'band', 'shoulder') + drum(1.1, 15.6, 16.8, 'steel', 'steel_top')
    return foot + straps + hub + dials('tiny', 2.8, 0.1, 2, 10) + dome


def tank(block, wide, tall):
    """A tank of blocks, its gauges in the middle of its lowest row."""
    size, out = 16 * wide, []
    for x in range(wide):
        for z in range(wide):
            sides = ('n' if z == 0 else '') + ('e' if x == wide - 1 else '') + ('s' if z == wide - 1 else '') + ('w' if x == 0 else '')
            for y in range(tall):
                out += moved(block(sides, y == tall - 1, y == 0), 16 * x, 16 * y, 16 * z)
    front = moved(gauge(*models.RECEIVER_GAUGE, 3) + needle(*models.RECEIVER_GAUGE, 5), size / 2 - 8)
    return moved(out + front + moved([turned(e, 3) for e in moved(front, 8 - size / 2)], 0, 0, size / 2 - 8), 8 - size / 2, 0, 8 - size / 2)


def ribbed(sides, top, bottom):
    low, high = 1.6 if bottom else 0, 13 if top else 16
    out = models.wall(sides, 1.8, low, high, 'shell')
    flat, _, _ = models.outline(sides, 1.8)
    rib = box((7.3, low, 0.8), (8.7, high, 1.8), 'pipe', UPRIGHT)
    for quarter, start, end in flat:
        for x0, x1 in models.staves(start, end):
            for x in {x0, x1} - {0}:
                out += [turned(e, quarter) for e in moved([rib], x - 8)]
    if bottom:
        out += models.wall(sides, 0, 0, 1.6, 'band') + models.ledge(sides, 0, 1.6, 1.6, 'shoulder') + models.lid(sides, 0, 0, back=True)
    if top:
        out += models.wall(sides, 0, 13, 14.6, 'band') + models.ledge(sides, 0, 1.6, 13, 'shoulder', back=True) + models.ledge(sides, 0, 2.2, 14.6, 'shoulder') \
            + models.wall(sides, 1.4, 14.6, 16, 'steel') + models.lid(sides, 1.4, 16)
    return out


def gasholder(sides, top, bottom):
    low, high = 1.5 if bottom else 0, 13 if top else 16
    out = models.wall(sides, 2.4, low, high, 'shell') + models.wall(sides, 2, 7.4, 8.6, 'band') + models.ledge(sides, 2, 0.4, 8.6, 'shoulder')
    if top:
        out += models.lid(sides, 2.4, 13) + models.ledge(sides, 2.4, 1.4, 13.05, 'steel_top')
    if bottom:
        out += models.lid(sides, 0, 1.5) + models.lid(sides, 0, 0, back=True) + models.wall(sides, 0, 0, 1.5, 'band')
    for quarter, side in enumerate('nesw'):
        if side not in sides:
            continue
        frame = [about(box((7.5, -2, 0.7), (8.5, 18, 1.2 + 0.1 * i), 'rod', ('north', 'south', 'east', 'west')), lean, 'z') for i, lean in enumerate((45, -45))]
        left, right = 'nesw'[(quarter + 3) % 4] in sides, 'nesw'[(quarter + 1) % 4] in sides
        frame.append(box((0 if left else -0.75, 0, 0), (2 if left else 0.75, 14.4 if top else 16, 2 if left else 1.5), 'rod', up='steel'))
        if top:
            end = 14 if right else 16
            frame += [box((x, 14.4, 0), (x + end / 2, 16, 2), 'steel') for x in (0, end / 2)]
        out += [turned(e, quarter) for e in frame]
    return out


def toothed(teeth, low, high, hub, rim, width=3):
    out = drum(hub, low - 0.4, high + 0.4, 'shell', 'shoulder', 'shoulder', inner=2.9) + drum(rim, low - 0.6, low + 0.6, 'steel', 'steel_top', 'steel_top', inner=4) \
        + drum(rim, high - 0.6, high + 0.6, 'steel', 'steel_top', 'steel_top', inner=4)
    tooth = box((8 - width / 2, low, 8 - 9), (8 + width / 2, high, 8 - 5), 'steel', ('up', 'down', 'east', 'west', 'north'), north='tooth_top')
    return out + [about(tooth, 360 / teeth * i) for i in range(teeth)]


def pump_wheel():
    """What pressure_models builds lying, stood up."""
    return toothed(8, 5.7, 10.3, 5.4, 5.8)


def pump_ring():
    ends = models.flange(0, 1.6, 'y') + models.flange(16, 14.4, 'y') + disc(3, 15.95, 'dark') + disc(3, 0.05, 'dark', back=True)
    barrel = stacked([(3.6, 1.6, 2.8), (4.8, 2.8, 13.2), (3.6, 13.2, 14.4)], 'shell', 'shoulder')
    gear = drum(6.2, 6.6, 9.4, 'steel', 'steel_top', 'steel_top', inner=4.8)
    tooth = box((6.8, 6.6, -1), (9.2, 9.4, 2), 'steel', ('up', 'down', 'east', 'west', 'north'))
    return ends + barrel + gear + [about(tooth, 45 * i) for i in range(8)] + drum(5.2, 4, 4.9, 'steel', 'steel_top', 'steel_top', inner=4.8) \
        + drum(5.2, 11.1, 12, 'steel', 'steel_top', 'steel_top', inner=4.8)


def pump_cone():
    """Wide where it draws in and narrow where it pushes out, so its shape says which way it pumps."""
    ends = models.flange(0, 1.6, 'y') + drum(4.2, 14.6, 16, 'band', 'shoulder', 'shoulder', inner=2.9) + disc(3, 15.95, 'dark') + disc(3, 0.05, 'dark', back=True)
    cone = stacked([(5.7, 2.4, 5), (5.2, 5, 11), (4.6, 11, 12.2), (3.8, 12.2, 13.4), (3, 13.4, 14.6)], 'shell', 'shoulder') + drum(4, 1.6, 2.4, 'steel')
    return ends + cone + toothed(8, 6.4, 9.6, 5.4, 5.9)


def line_run(arm, straight, joint, end):
    """Out of a holder, straight on, and down round a bend: arm runs from the north side to the block's middle."""
    west, east = [turned(e, 3) for e in arm], [turned(e, 1) for e in arm]
    pieces = moved(west + east + [turned(e, 1) for e in straight] + [turned(e, 3) for e in end], -16)
    pieces += west + east + [turned(e, 1) for e in straight]
    return pieces + moved(west + joint, 16) + moved(lying_to_down(arm), 16)


def lying_to_down(arm):
    """The arm that runs down: north becomes down."""
    names = {'north': 'down', 'south': 'up', 'up': 'north', 'down': 'south', 'east': 'east', 'west': 'west'}
    out = []
    for e in arm:
        a, b = [[p[0], p[2], 16 - p[1]] for p in (e['from'], e['to'])]
        new = {'from': [min(a[i], b[i]) for i in range(3)], 'to': [max(a[i], b[i]) for i in range(3)],
               'faces': {names[s]: dict(f, rotation=90) if s in ('east', 'west') else f for s, f in e['faces'].items()}}
        if 'rotation' in e:
            o = e['rotation']['origin']
            new['rotation'] = {'axis': 'y', 'angle': -e['rotation']['angle'], 'origin': [o[0], o[2], 16 - o[1]]}
        out.append(new)
    return out


def line_plain():
    return line_run(models.arm('north'), models.collar('z'), models.joint(), models.flange(0, 2, 'z'))


def line_hose():
    arm = tube(2.4, 0, 8, 'dark', 'z')
    for low in (0.5, 2.5, 4.5, 6.5):
        arm += drum(3, low, low + 1, 'band', 'shoulder', 'shoulder', inner=2.3, axis='z')
    ball = stacked([(2.4, 4.6, 5.4), (3.3, 5.4, 10.6), (2.4, 10.6, 11.4)], 'steel', 'steel_top')
    clamp = drum(4.6, 0, 1.2, 'steel', 'steel_top', 'steel_top', inner=2.4, axis='z') + drum(3.5, 1.2, 3, 'steel', None, 'steel_top', inner=2.4, axis='z') \
        + disc(2.4, 0.05, 'dark', 'z')
    return line_run(arm, [], ball, clamp)


def line_sections():
    arm = tube(2.1, 0, 8, 'pipe', 'z') + drum(4, 0, 1.1, 'band', 'shoulder', 'shoulder', inner=2, axis='z') + bolts(3.2, 1.7, 'z', height=0.6, size=1, count=8, start=22.5)
    cross = stacked([(2.4, 4.4, 5.2), (3.4, 5.2, 10.8), (2.4, 10.8, 11.6)], 'shell', 'shoulder') + drum(3.7, 7.3, 8.7, 'steel', 'steel_top', 'steel_top', inner=3.3)
    return line_run(arm, [], cross, models.flange(0, 2, 'z') + bolts(4.2, 2.6, 'z', height=0.6, start=22.5))


OPTIONS = {
    'void_lung': (lambda: models.lung() + all_round(needle(*models.LUNG_GAUGE, 4)), lung_bell, lung_bottles),
    'condenser': (lambda: models.condenser() + all_round(needle(*models.CONDENSER_GAUGE, 1)), condenser_onion, condenser_tubes),
    'crystallization_chamber': (lambda: models.chamber(True, True), chamber_cage, chamber_portholes),
    'bell_jar': (lambda: models.bell_jar() + all_round(needle(*models.JAR_GAUGE, 10)), jar_globe, jar_straps),
    'vacuum_receiver': tuple(lambda block=block: tank(block, 1, 1) for block in (models.tank, ribbed, gasholder)),
    'vacuum_receiver_tank': tuple(lambda block=block: tank(block, 2, 2) for block in (models.tank, ribbed, gasholder)),
    'vacuum_pump': (lambda: models.pump_body('y') + pump_wheel(), pump_ring, pump_cone),
    'vacuum_line': (line_plain, line_hose, line_sections),
}


def main():
    out = os.path.abspath(sys.argv[1])
    os.makedirs(out, exist_ok=True)
    for machine, looks in OPTIONS.items():
        for letter, look in zip('abc', looks):
            iron.write_model(os.path.join(out, f'{machine}_{letter}'), look())


if __name__ == '__main__':
    main()
