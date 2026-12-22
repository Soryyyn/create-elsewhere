"""Writes the models, blockstates and placeholder textures of the pressure machines but the Atmospheric Engine's.
Run: python3 -I tools/pressure_models.py [--force]

Each is one shape you can tell from afar, of the same round iron, steel rims and gauges (round_iron.py):
void_lung                a bathysphere: an iron ball with a steel band, a gauge in a porthole on each side, four feet and
                         a shackle to hang it on
condenser                a pot still: an iron pot with a copper coil round its neck, under a copper lid
crystallization_chamber  a glass tube between bolted iron caps, held by four steel rods, that joins into a pillar
bell_jar                 a glass dome with a steel knob, on a round iron foot with the gauges
vacuum_receiver          a standing eight-sided tank with steel hoops and bolted ends, its corners cut the same in any size
vacuum_pump              two bolted flanges on a thin pipe, and between them a slim iron wheel with steel teeth
vacuum_line              a thin round pipe with a collar, a ball joint where it bends or branches, and a flange at a holder

What moves or changes is a model of its own: a needle for each step of the gauge, the pump's wheel, the line's frosted twins.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import round_iron as iron  # noqa: E402
from pressure_look import turned  # noqa: E402
from round_iron import ID, all_round, bolts, box, disc, drum, gauge, needle, ring, tube, write_model  # noqa: E402

STEPS = 10
SIDES = ('north', 'east', 'south', 'west', 'up', 'down')


def write(path, data):
    path = os.path.join(iron.ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def stacked(steps, side, top, bottom=None, start=0, centre=(8, 8)):
    """Drums on top of each other, (a, low, high) each: a rounded body. Each shows the ring its neighbour leaves free."""
    out = []
    for i, (a, low, high) in enumerate(steps):
        above = steps[i + 1][0] if i + 1 < len(steps) else 0
        below = steps[i - 1][0] if i else 0
        out += tube(a, low, high, side, centre=centre, down=start)
        if above < a:
            out += ring(above, a, high, top, centre=centre)
        if below < a:
            out += ring(below, a, low, bottom or top, centre=centre, back=True) if below else disc(a, low, 'plate', centre=centre, back=True)
    return out


LUNG_GAUGE = ('small', 7.5, 0.2)


def lung():
    ball = stacked([(3.6, 0.6, 1.6), (5.1, 1.6, 3), (6.2, 3, 4.6), (6.9, 4.6, 10.4), (6.2, 10.4, 12), (5.1, 12, 13.4), (3.6, 13.4, 14.4)],
                   'shell', 'shoulder')
    band = drum(7.15, 6.3, 8.7, 'steel', 'steel_top', 'steel_top', inner=6.9)
    feet = [box((6.8, 0, 1.6), (9.2, 3.4, 4), 'band', degrees=45 + 90 * i) for i in range(4)]
    shackle = drum(2.4, 14.4, 15.2, 'steel', 'steel_top') + [
        box((5, 15, 7), (6.5, 18, 9), 'rod'), box((9.5, 15, 7), (11, 18, 9), 'rod'), box((5, 17, 7), (11, 18.5, 9), 'steel')]
    return ball + band + feet + shackle + all_round(gauge(*LUNG_GAUGE, 2.4))


CONDENSER_GAUGE = ('small', 4.6, 0.2)


def condenser():
    pot = stacked([(5.6, 0, 1), (6.9, 1, 7.6), (5.9, 7.6, 8.6), (3.4, 8.6, 14)], 'shell', 'shoulder')
    coil = []
    for low in (9, 11.4):
        coil += drum(6.4, low, low + 1.7, 'copper', 'copper_top', 'copper_top', inner=4.7) + tube(4.7, low, low + 1.7, 'copper', inward=True)
    pipe = [box((7.2, 10, 1.7), (8.8, 12, 3.2), 'copper_rod', degrees=45), box((7.2, 7, 1.7), (8.8, 9.5, 3.2), 'copper_rod', degrees=225)]
    lid = stacked([(5.2, 13.8, 14.8), (3.4, 14.8, 15.6), (1.3, 15.6, 17)], 'copper', 'copper_top')
    return pot + coil + pipe + lid + all_round(gauge(*CONDENSER_GAUGE, 2.4))


CAP, TUBE = 3, 6.4


def chamber(bottom, top):
    low, high = CAP if bottom else 0, 16 - CAP if top else 16
    glass = tube(TUBE, low, high, 'pane')
    out = [box((7.2, low, -0.2), (8.8, high, 1.4), 'rod', ('north', 'east', 'south', 'west'), degrees=45 + 90 * i) for i in range(4)]
    if bottom:
        out += drum(8, 0, 2, 'band', 'shoulder', 'shoulder', inner=5) + disc(7.9, 1.9, 'plate') + disc(7.9, 0.1, 'plate', back=True) \
            + drum(7, 2, CAP, 'steel', 'shoulder', inner=5) + disc(6.9, 2.9, 'plate') + bolts(7.4, 2, count=8)
    else:
        out += drum(6.8, 0, 1, 'steel', 'steel_top', inner=TUBE)
    if top:
        out += drum(8, 14, 16, 'band', 'shoulder', 'shoulder', inner=5) + disc(7.9, 15.9, 'plate') \
            + drum(7, 16 - CAP, 14, 'steel', None, 'steel_top') + bolts(6.6, 16, count=8)
    else:
        out += drum(6.8, 15, 16, 'steel', None, 'steel_top', inner=TUBE)
    return out + glass


JAR_GAUGE = ('tiny', 2.8, 0.4)
DOME = ((5.6, 6, 11), (5, 11, 12.6), (4, 12.6, 13.9), (2.6, 13.9, 14.8))


def bell_jar():
    foot = stacked([(7.4, 0, 1), (6.6, 1, 4.4), (7.2, 4.4, 5.4)], 'band', 'shoulder') + bolts(6.7, 5.4, count=4, height=0.5, start=45) \
        + drum(6, 5.4, 6, 'seal', 'shoulder')
    dome = []
    for i, (a, low, high) in enumerate(DOME):
        dome += tube(a, low, high, 'pane')
        above = DOME[i + 1][0] if i + 1 < len(DOME) else 1
        dome += ring(above, a, high, 'pane_top')
    knob = drum(1.1, 14.8, 15.4, 'steel') + drum(1.7, 15.4, 17, 'steel', 'steel_top', 'steel_top')
    return foot + knob + all_round(gauge(*JAR_GAUGE, 2.4)) + dome


RECEIVER_GAUGE = ('big', 8, 0.1)
# the names must match VacuumReceiverBlock.Shape's, the blockstate keys on them
SHAPES = {'single': 'nesw', 'north_west': 'nw', 'north': 'n', 'north_east': 'ne', 'east': 'e', 'south_east': 'se',
          'south': 's', 'south_west': 'sw', 'west': 'w', 'middle': ''}
LAYERS = {'whole': (True, True), 'top': (True, False), 'middle': (False, False), 'bottom': (False, True)}
CORNERS = {'nw': 45, 'sw': 135, 'es': 225, 'en': 315}


def outline(sides, inset):
    """The outer sides of a tank's block, each as the quarters to turn the north side by and where it starts and ends,
    and the angles of its cut corners. A corner is cut where two outer sides meet, as an eight-sided tank's are."""
    half = (8 - inset) * iron.EIGHTH
    flat = []
    for quarter, (side, left, right) in enumerate((('n', 'w', 'e'), ('e', 'n', 's'), ('s', 'e', 'w'), ('w', 's', 'n'))):
        if side in sides:
            flat.append((quarter, 8 - half if left in sides else 0, 8 + half if right in sides else 16))
    return flat, [angle for corner, angle in CORNERS.items() if set(corner) <= set(sides)], half


def staves(low, high):
    """A side cut into pieces a region can cover, about as wide as those of a tank of one block."""
    count = max(1, round((high - low) / 6))
    return [(low + (high - low) * i / count, low + (high - low) * (i + 1) / count) for i in range(count)]


def wall(sides, inset, low, high, region, down=0):
    flat, corners, half = outline(sides, inset)
    out = [turned({'from': [x0, low, inset], 'to': [x1, high, inset], 'faces': {'north': iron.part(region, x1 - x0, high - low, down)}}, quarter)
           for quarter, start, end in flat for x0, x1 in staves(start, end)]
    face = {'north': iron.part(region, 2 * half, high - low, down)}
    return out + [iron.about({'from': [8 - half, low, inset], 'to': [8 + half, high, inset], 'faces': face}, angle) for angle in corners]


def ledge(sides, inset, width, at, region, back=False):
    """A rim round a tank's top (or underside), width wide."""
    flat, corners, half = outline(sides, inset)
    side = 'down' if back else 'up'

    def strip(x0, x1, hair):
        face = iron.part(region, x1 - x0, width)
        y = at + hair if back else at - hair
        return {'from': [x0, y, inset], 'to': [x1, y, inset + width], 'faces': {side: iron.flipped(face) if back else face}}
    return [turned(strip(x0, x1, 0), quarter) for quarter, start, end in flat for x0, x1 in staves(start, end)] \
        + [iron.about(strip(8 - half, 8 + half, 0.01), angle) for angle in corners]


def lid(sides, inset, at, back=False):
    """The plate that closes a tank: all of the block but its cut corners, and a turned piece in each of those."""
    flat, corners, half = outline(sides, inset)
    x0, z0, x1, z1 = inset * ('w' in sides), inset * ('n' in sides), 16 - inset * ('e' in sides), 16 - inset * ('s' in sides)
    cut, side = 8 - half, 'down' if back else 'up'

    def plate(ax, az, bx, bz, hair=0):
        y = at + hair if back else at - hair
        return {'from': [ax, y, az], 'to': [bx, y, bz], 'faces': {side: {'uv': [8 + ax / 2, 8 + az / 2, 8 + bx / 2, 8 + bz / 2], 'texture': '#iron'}}}
    west, east = any(a in (45, 135) for a in corners), any(a in (225, 315) for a in corners)
    north, south = any(a in (45, 315) for a in corners), any(a in (135, 225) for a in corners)
    low, high = cut if north else z0, 16 - cut if south else z1
    out = [plate(x0, low, x1, high)]
    if north:
        out.append(plate(cut if west else x0, z0, 16 - cut if east else x1, low))
    if south:
        out.append(plate(cut if west else x0, high, 16 - cut if east else x1, z1))
    return out + [iron.about(plate(8 - half, inset, 8 + half, 8, 0.01), angle) for angle in corners]


def tank_bolts(sides, at):
    flat, corners, _ = outline(sides, 0)
    bolt = bolts(7.2, at, count=1)[0]
    return [turned(bolt, quarter) for quarter, _, _ in flat] + [iron.about(bolt, angle) for angle in corners]


def tank(sides, top, bottom):
    """A block of a receiver tank: iron walls on the outer sides, a hoop where a layer meets the next, and bolted ends."""
    low, high = 2 if bottom else 0, 14 if top else 16
    out = wall(sides, 1, low, high, 'shell', down=low)
    if bottom:
        out += wall(sides, 0, 0, 2, 'band') + ledge(sides, 0, 1, 2, 'shoulder') + lid(sides, 0, 0, back=True) \
            + wall(sides, 0.5, 2, 3, 'steel') + ledge(sides, 0.5, 0.5, 3, 'steel_top')
    else:
        out += wall(sides, 0.6, 0, 0.8, 'band') + ledge(sides, 0.6, 0.4, 0.8, 'shoulder')
    if top:
        out += wall(sides, 0, 14, 16, 'band') + ledge(sides, 0, 1, 14, 'shoulder', back=True) + ledge(sides, 0, 1.6, 16, 'shoulder') \
            + lid(sides, 0.5, 15.98) + wall(sides, 0.5, 13, 14, 'steel') + ledge(sides, 0.5, 0.5, 13, 'steel_top', back=True) + tank_bolts(sides, 16)
    else:
        out += wall(sides, 0.6, 15.2, 16, 'band') + ledge(sides, 0.6, 0.4, 15.2, 'shoulder', back=True)
    return out


PIPE = 3


def flange(outer_end, inner_end, axis):
    """A bolted flange over the end of a pipe, 2 deep: outer_end is the block's side, the bolts are on the other one."""
    low, high = min(outer_end, inner_end), max(outer_end, inner_end)
    out = drum(5, low, high, 'band', 'shoulder', 'shoulder', inner=PIPE, axis=axis)
    return out


def pump_body(axis):
    """The flanges and the necks of the pipe between them and the wheel, which the wheel's model turns round."""
    holes = disc(PIPE, 0.05 if axis == 'y' else 15.95, 'dark', axis, back=True) + disc(PIPE, 15.95 if axis == 'y' else 0.05, 'dark', axis)
    return flange(0, 2, axis) + flange(16, 14, axis) + tube(PIPE, 2, 5, 'pipe', axis) + tube(PIPE, 11, 14, 'pipe', axis) \
        + tube(3.7, 2, 3, 'steel', axis) + tube(3.7, 13, 14, 'steel', axis) + holes


def pump_wheel():
    """The wheel lies along z. Its teeth reach over the block's edge, as a cogwheel's do, to mesh with one beside it."""
    out = drum(5.4, 4.8, 11.2, 'shell', 'shoulder', 'shoulder', inner=2.9, axis='z')
    for low, high in ((4.5, 5.7), (10.3, 11.5)):
        out += drum(5.8, low, high, 'steel', 'steel_top', 'steel_top', inner=4.6, axis='z')
    teeth = [box((6.5, 13, 5.7), (9.5, 17, 10.3), 'tooth', ('north', 'east', 'south', 'west', 'up'), up='tooth_top')]
    return out + [iron.about(tooth, 45 * i, 'z') for i in range(8) for tooth in teeth]


def arm(side):
    """A pipe from the block's middle to that side, its end a dark hole."""
    if side in ('up', 'down'):
        low, high, at = (8, 16, 15.97) if side == 'up' else (0, 8, 0.03)
        end = {'from': [5, at, 5], 'to': [11, at, 11], 'faces': {side: iron.part('pipe_end')}}
        return tube(PIPE, low, high, 'pipe') + [end]
    end = {'from': [5, 5, 0.03], 'to': [11, 11, 0.03], 'faces': {'north': iron.part('pipe_end')}}
    return [turned(e, SIDES.index(side)) for e in tube(PIPE, 0, 8, 'pipe', 'z') + [end]]


def rim(side):
    """The pump's flange at that side of the line, where it meets a holder."""
    if side in ('up', 'down'):
        return flange(*((16, 14) if side == 'up' else (0, 2)), 'y')
    return [turned(e, SIDES.index(side)) for e in flange(0, 2, 'z')]


def collar(axis):
    if axis == 'y':
        return drum(3.7, 6.5, 9.5, 'band', 'shoulder', 'shoulder', inner=PIPE)
    lying = drum(3.7, 6.5, 9.5, 'band', 'shoulder', 'shoulder', inner=PIPE, axis='z')
    return [turned(e, 1) for e in lying] if axis == 'x' else lying


def joint():
    return stacked([(2.7, 4, 4.8), (3.7, 4.8, 11.2), (2.7, 11.2, 12)], 'shell', 'shoulder')


def main():
    force = '--force' in sys.argv
    iron.save_shared(force)
    write_model('void_lung/body', lung())
    write_model('condenser/body', condenser())
    for name, ends in {'single': (True, True), 'bottom': (True, False), 'middle': (False, False), 'top': (False, True)}.items():
        write_model('crystallization_chamber/' + name, chamber(*ends))
    write_model('bell_jar/body', bell_jar())
    for shape, sides in SHAPES.items():
        for layer, ends in LAYERS.items():
            write_model(f'vacuum_receiver/tank/{shape}_{layer}', tank(sides, *ends))
    write_model('vacuum_receiver/gauges', all_round(gauge(*RECEIVER_GAUGE, 3)))
    write_model('vacuum_receiver/dial', gauge(*RECEIVER_GAUGE, 3), None)
    write_model('vacuum_receiver/needle', needle(*RECEIVER_GAUGE), None)
    for machine, at in {'void_lung': LUNG_GAUGE, 'condenser': CONDENSER_GAUGE, 'bell_jar': JAR_GAUGE, 'vacuum_receiver': RECEIVER_GAUGE}.items():
        for atm in list(range(STEPS + 1)) + (['strained'] if machine == 'void_lung' else []):
            write_model(f'{machine}/needle_{atm}', all_round(needle(*at, position=atm)))
    write_model('vacuum_pump/cog', pump_wheel())
    write_model('vacuum_pump/item', pump_body('z') + pump_wheel())
    write_model('vacuum_line/item', arm('north') + arm('south') + collar('z'))
    for frost in ('', '_frosted'):
        sheet = f'{ID}:block/{iron.SHEET}{frost}'
        write_model('vacuum_pump/block' + frost, pump_body('y'), iron=sheet)
        write_model('vacuum_line/joint' + frost, joint(), None, iron=sheet)
        for side in SIDES:
            write_model(f'vacuum_line/arm_{side}{frost}', arm(side), None, iron=sheet)
            write_model(f'vacuum_line/rim_{side}{frost}', rim(side), None, iron=sheet)
        for axis in 'xyz':
            write_model(f'vacuum_line/collar_{axis}{frost}', collar(axis), None, iron=sheet)


if __name__ == '__main__':
    main()
