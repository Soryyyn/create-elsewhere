"""Writes the Atmospheric Engine's models, blockstate, item model and placeholder textures.
Run: python3 -I tools/atmospheric_engine.py [--force]

Newcomen's atmospheric engine in one block, modelled with its shaft out of the north side and the holder it runs on
at the south; the blockstate and AtmosphericEngineRig turn it to its facing:
models/block/atmospheric_engine/block.json   what stands still: the plate it is bolted to the holder with, a bed and, on
                                          legs, a cylinder open at the bottom whose top is piped back through the plate
                                          to the holder's vacuum
models/block/atmospheric_engine/crank.json   the shaft's end with a crank arm, its counterweight and the crank pin
models/block/atmospheric_engine/rod.json     the connecting rod, from the pin up into the piston
models/block/atmospheric_engine/piston.json  the piston, the air pushing it up into the cylinder
models/block/atmospheric_engine/item.json    all of it, the crank pointing up
The moving parts are drawn standing at the top of the stroke; AtmosphericEngineRig moves them, with the numbers below.

Textures, kept if they are there, unless --force:
atmospheric_engine.png        the cylinder: Create's steam engine cylinder and bore, in the greys of industrial iron
atmospheric_engine_crank.png  the crank, rod and piston: Create's cam linkage, its brass turned to polished steel
The bed, the plate and the legs are Create's industrial iron itself.
"""
import json
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import block_preview as bp  # noqa: E402
from png_write import png, hexc  # noqa: E402
from png_read import decode  # noqa: E402

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets', 'create_elsewhere')
ID = 'create_elsewhere:block/atmospheric_engine'
IRON = 'create:block/industrial_iron_block'

# Pixels; AtmosphericEngineRig must use the same numbers.
AXLE = 8
THROW = 2
ROD = 3.5
PIN = AXLE + THROW
WRIST = PIN + ROD
PISTON = 1.5
MOUTH = 11
BORE = (5, 11, 4.5, 10.5)
CAP = 15

STEEL = [0x3B3A3F, 0x4E4E54, 0x66676D, 0x81858B, 0x9FA5AB, 0xBEC5CB, 0xDCE2E6]
DARK = [0x161618, 0x1C1C1F, 0x232326, 0x2B2B2F, 0x343438]


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def iron(name, x0, y0, z0, x1, y1, z1, skip=()):
    """A box of industrial iron whose texture runs on over the model, a pixel a pixel, so its rim lies on the
    block's edges."""
    def span(a, b):
        return (a, b) if b <= 16 else (16 - (b - a), 16)

    def uv(a, b, c, d):
        (u0, u1), (v0, v1) = span(a, b), span(c, d)
        return [u0, v0, u1, v1]

    sides = {'north': uv(16 - x1, 16 - x0, 16 - y1, 16 - y0), 'south': uv(x0, x1, 16 - y1, 16 - y0),
             'west': uv(z0, z1, 16 - y1, 16 - y0), 'east': uv(16 - z1, 16 - z0, 16 - y1, 16 - y0),
             'up': uv(x0, x1, z0, z1), 'down': uv(x0, x1, 16 - z1, 16 - z0)}
    edge = {'north': z0 == 0, 'south': z1 == 16, 'west': x0 == 0, 'east': x1 == 16, 'down': y0 == 0, 'up': y1 == 16}
    tex = {side: '#top' if side in ('up', 'down') else '#iron' for side in sides}
    out = {}
    for side, at in sides.items():
        if side in skip:
            continue
        out[side] = {'uv': [round(v, 3) for v in at], 'texture': tex[side]}
        if edge[side]:
            out[side]['cullface'] = side
    return {'name': name, 'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': out}


def part(name, frm, to, uvs, texture):
    return {'name': name, 'from': list(frm), 'to': list(to),
            'faces': {side: {'uv': [round(v, 3) for v in uv], 'texture': texture} for side, uv in uvs.items()}}


def cylinder():
    """Open at the bottom: a flange round the mouth, the walls, a cap on top; inside it is dark."""
    bx0, bx1, bz0, bz1 = BORE
    fx0, fx1, fz0, fz1 = bx0 - 1.5, bx1 + 1.5, bz0 - 1.5, bz1 + 1.5
    wx0, wx1, wz0, wz1 = bx0 - 1, bx1 + 1, bz0 - 1, bz1 + 1

    def ring(x0, z0, x1, z1):
        return [7 + x0 - fx0, 7 + z0 - fz0, 7 + x1 - fx0, 7 + z1 - fz0]

    out = []
    for (x0, z0), (x1, z1) in (((fx0, fz0), (fx1, bz0)), ((fx0, bz1), (fx1, fz1)), ((fx0, bz0), (bx0, bz1)),
                               ((bx1, bz0), (fx1, bz1))):
        uvs = {'north': [x0 - fx0, 3, x1 - fx0, 4], 'south': [x0 - fx0, 3, x1 - fx0, 4],
               'west': [z0 - fz0, 3, z1 - fz0, 4], 'east': [z0 - fz0, 3, z1 - fz0, 4],
               'down': ring(x0, z0, x1, z1), 'up': ring(x0, z0, x1, z1)}
        for side, inner in (('south', z1 == bz0), ('north', z0 == bz1), ('east', x1 == bx0), ('west', x0 == bx1)):
            if inner:
                del uvs[side]
        out.append(part('flange', (x0, MOUTH, z0), (x1, MOUTH + 1, z1), uvs, '#cylinder'))
    h = CAP - MOUTH - 1
    out.append(part('cylinder', (wx0, MOUTH + 1, wz0), (wx1, CAP, wz1),
                    {side: [0, 0, 8, h] for side in ('north', 'south', 'west', 'east')}, '#cylinder'))
    depth = CAP - MOUTH
    for frm, to, side in (((bx0, MOUTH, bz0), (bx1, CAP, bz0), 'south'), ((bx0, MOUTH, bz1), (bx1, CAP, bz1), 'north'),
                          ((bx0, MOUTH, bz0), (bx0, CAP, bz1), 'east'), ((bx1, MOUTH, bz0), (bx1, CAP, bz1), 'west')):
        out.append(part('bore', frm, to, {side: [9, 0, 15, depth]}, '#cylinder'))
    cap = part('cap', (fx0, CAP, fz0), (fx1, 16, fz1),
               {side: [0, 3, 9, 4] for side in ('north', 'south', 'west', 'east')}, '#cylinder')
    cap['faces']['down'] = {'uv': [7, 7, 16, 16], 'texture': '#cylinder'}
    cap['faces']['up'] = {'uv': [0, 0, 16, 16], 'texture': '#top', 'cullface': 'up'}
    return out + [cap]


def housing():
    bx0, bx1, bz0, bz1 = BORE
    legs = [iron('leg', bx0 - 1.5, 2, bz1 - 0.5, bx0, MOUTH, bz1 + 1),
            iron('leg', bx1, 2, bz1 - 0.5, bx1 + 1.5, MOUTH, bz1 + 1)]
    pipe = iron('pipe', 6, MOUTH + 1, bz1 + 1, 10, CAP, 14, skip=('north', 'south'))
    return [iron('plate', 0, 0, 14, 16, 16, 16), iron('bed', 1, 0, 0, 15, 2, 14)] + legs + [pipe] + cylinder()


def block_model():
    return {'parent': 'minecraft:block/block',
            'textures': {'particle': IRON, 'iron': IRON, 'top': IRON + '_top', 'cylinder': ID},
            'elements': housing()}


def crank():
    shaft = {'name': 'shaft', 'from': [6, 6, 0], 'to': [10, 10, 1], 'faces': {
        'north': {'uv': [6, 6, 10, 10], 'texture': '#axis_top'},
        'east': {'uv': [6, 0, 10, 1], 'rotation': 90, 'texture': '#axis'},
        'west': {'uv': [6, 0, 10, 1], 'rotation': 90, 'texture': '#axis'},
        'up': {'uv': [6, 0, 10, 1], 'texture': '#axis'},
        'down': {'uv': [6, 0, 10, 1], 'texture': '#axis'}}}
    top = PIN + 2
    arm = part('arm', (6, 5.5, 1), (10, top, 2.5),
               {'north': [0, 0, 4, top - 5.5], 'south': [0, 0, 4, top - 5.5], 'west': [4, 0, 5.5, top - 5.5],
                'east': [4, 0, 5.5, top - 5.5], 'up': [0, 6.5, 4, 8]}, '#crank')
    weight = part('counterweight', (5, 3.5, 1), (11, 5.5, 2.5),
                  {'north': [0, 8, 6, 10], 'south': [0, 8, 6, 10], 'west': [6, 8, 7.5, 10], 'east': [6, 8, 7.5, 10],
                   'down': [0, 10, 6, 11.5], 'up': [0, 10, 6, 11.5]}, '#crank')
    pin = part('pin', (7.25, PIN - 0.75, 2.5), (8.75, PIN + 0.75, 7),
               {'west': [8, 0, 12.5, 1.5], 'east': [8, 0, 12.5, 1.5], 'up': [8, 0, 12.5, 1.5],
                'down': [8, 0, 12.5, 1.5], 'south': [13, 0, 14.5, 1.5]}, '#crank')
    for f in ('west', 'east', 'up', 'down'):
        pin['faces'][f]['rotation'] = 90
    return [shaft, arm, weight, pin]


def rod():
    """An atm from round the pin up into the piston."""
    y0, y1 = PIN - 1.25, WRIST + 0.5
    return [part('rod', (7, y0, 5), (9, y1, 6.5),
                 {'north': [6, 0, 8, y1 - y0], 'south': [6, 0, 8, y1 - y0], 'west': [14.5, 0, 16, y1 - y0],
                  'east': [14.5, 0, 16, y1 - y0], 'down': [8, 2, 10, 3.5]}, '#crank')]


def piston():
    bx0, bx1, bz0, bz1 = BORE
    band = [8, 8, 14, 8 + PISTON]
    return [part('piston', (bx0, WRIST, bz0), (bx1, WRIST + PISTON, bz1),
                 {'north': band, 'south': band, 'west': band, 'east': band, 'down': [8, 10, 14, 16],
                  'up': [8, 10, 14, 16]}, '#crank')]


def moving(elements):
    return {'textures': {'particle': ID + '_crank', 'crank': ID + '_crank', 'axis': 'create:block/axis',
                         'axis_top': 'create:block/axis_top'},
            'elements': elements}


def create_textures():
    for jar in bp.gradle_jars(PROJECT):
        with zipfile.ZipFile(jar) as z:
            if 'assets/create/textures/block/engine.png' in z.namelist():
                return {name: [list(map(tuple, row)) for row in decode(z.read(f'assets/create/textures/block/{name}.png'))[2]]
                        for name in ('engine', 'cam_linkage', 'industrial_iron_block', 'industrial_iron_block_top')}
    sys.exit('Create Fly is not in the Gradle cache')


def onto(rows, ramp, pick=lambda px: px[3] > 0):
    """The pixels pick() takes, onto ramp by their brightness rank among them; the rest stay."""
    shades = sorted({luma(px) for row in rows for px in row if pick(px)})
    out = []
    for row in rows:
        line = []
        for px in row:
            if pick(px):
                rank = shades.index(luma(px)) / max(1, len(shades) - 1)
                line.append(rgb(ramp[min(len(ramp) - 1, int(rank * len(ramp)))]) + (255,))
            else:
                line.append(px)
        out.append(line)
    return out


def resample(rows, x0, y0, w, h, to_w, to_h):
    return [[rows[y0 + y * h // to_h][x0 + x * w // to_w] for x in range(to_w)] for y in range(to_h)]


def paste(canvas, rows, x, y):
    for dy, row in enumerate(rows):
        for dx, px in enumerate(row):
            canvas[y + dy][x + dx] = px


def cylinder_texture(tex):
    """32x32, two texels a pixel; in pixels of the model:
    [0, 0, 8, 3]   the walls: the steam engine's cylinder, round shading, a dark band at the bottom
    [0, 3, 9, 4]   the side of a flange and of the cap: the steam engine's flange
    [9, 0, 15, 4]  the bore: dark, darker deeper in
    [7, 7, 16, 16] the flange round the mouth seen from below, and the cap's underside: the steam engine's bore, its
                   ring iron and its hole as wide as the bore"""
    iron = sorted({px[:3] for row in tex['industrial_iron_block'] for px in row}, key=luma)
    ramp = [(r << 16) | (g << 8) | b for r, g, b in iron]
    engine = onto(tex['engine'], ramp, lambda px: px[3] > 0 and luma(px) > 60)
    engine = onto(engine, DARK, lambda px: px[3] > 0 and luma(px) <= 60)
    canvas = [[hexc(DARK[2]) for _ in range(32)] for _ in range(32)]
    paste(canvas, resample(engine, 3, 5, 10, 6, 16, 6), 0, 0)
    paste(canvas, resample(engine, 1, 13, 14, 2, 18, 2), 0, 6)
    for y in range(8):
        for x in range(12):
            canvas[y][18 + x] = hexc(DARK[min(4, 1 + y // 2)] if x not in (0, 11) else DARK[0])
    paste(canvas, resample(engine, 19, 19, 11, 11, 18, 18), 14, 14)
    for y in range(3, 15):
        for x in range(3, 15):
            canvas[14 + y][14 + x] = hexc(DARK[0 if 4 < x < 13 and 4 < y < 13 else 1])
    return canvas


def crank_texture(tex):
    """32x32, two texels a pixel: Create's cam linkage, its brass onto polished steel, its greys onto darker steel and
    its red slots onto dark iron. In pixels of the model:
    [0, 0, 4, 6.5] the arm, [4, 0, 5.5, 6.5] its side, [0, 6.5, 4, 8] its end: the linkage's atm
    [0, 8, 6, 10] the counterweight, [6, 8, 7.5, 10] its side, [0, 10, 6, 11.5] its top: the linkage's foot
    [6, 0, 8, 5.25] the rod, a steel atm with a dark groove: the slotted brass atm; [14.5, 0, 16, 5.25] its side
    [8, 0, 12.5, 1.5] the pin, [13, 0, 14.5, 1.5] its end; [8, 2, 10, 3.5] the rod's end
    [8, 8, 14, 9.5] the piston's side, [8, 10, 14, 16] its face: the cam, the slot the rod goes into"""
    def brass(px):
        return px[3] > 0 and px[0] > px[2] + 40 and px[1] > 70

    def red(px):
        return px[3] > 0 and px[0] > px[1] + 30 and not brass(px)

    def grey(px):
        return px[3] > 0 and not brass(px) and not red(px)

    cam = onto(onto(onto(tex['cam_linkage'], STEEL[1:6], grey), STEEL[2:], brass), DARK, red)
    canvas = [[hexc(DARK[2]) for _ in range(32)] for _ in range(32)]
    paste(canvas, resample(cam, 0, 0, 8, 14, 8, 13), 0, 0)
    paste(canvas, resample(cam, 0, 0, 3, 14, 3, 13), 8, 0)
    paste(canvas, resample(cam, 0, 18, 8, 3, 8, 3), 0, 13)
    paste(canvas, resample(cam, 0, 20, 16, 4, 12, 4), 0, 16)
    paste(canvas, resample(cam, 0, 20, 3, 4, 3, 4), 12, 16)
    paste(canvas, resample(cam, 0, 24, 16, 4, 12, 3), 0, 20)
    paste(canvas, resample(cam, 12, 0, 4, 14, 4, 11), 12, 0)
    paste(canvas, resample(cam, 13, 0, 3, 14, 3, 11), 29, 0)
    paste(canvas, resample(cam, 8, 14, 4, 3, 4, 3), 16, 4)
    for x in range(9):
        for y, shade in enumerate((6, 5, 3)):
            canvas[y][16 + x] = hexc(STEEL[shade - (x % 4 == 3)])
    for y in range(3):
        for x in range(3):
            canvas[y][26 + x] = hexc(STEEL[6 if (x, y) == (1, 1) else 4])
    paste(canvas, resample(cam, 16, 17, 16, 3, 12, 3), 16, 16)
    paste(canvas, resample(cam, 16, 18, 16, 14, 12, 12), 16, 20)
    return canvas


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')
    print('wrote', os.path.relpath(path, ASSETS))


def texture(name, make):
    out = os.path.join(ASSETS, 'textures', 'block', name + '.png')
    if os.path.exists(out) and '--force' not in sys.argv:
        print('kept', name)
        return
    png(out, make())
    print('wrote', name)


def main():
    write('models/block/atmospheric_engine/block.json', block_model())
    write('models/block/atmospheric_engine/crank.json', moving(crank()))
    write('models/block/atmospheric_engine/rod.json', moving(rod()))
    write('models/block/atmospheric_engine/piston.json', moving(piston()))
    item = block_model()
    item['textures'].update(moving([])['textures'])
    item['textures']['particle'] = IRON
    item['elements'] += crank() + rod() + piston()
    write('models/block/atmospheric_engine/item.json', item)
    write('items/atmospheric_engine.json', {'model': {'type': 'minecraft:model', 'model': ID + '/item'}})
    turns = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
    write('blockstates/atmospheric_engine.json', {'variants': {
        f'facing={facing}': {'model': ID + '/block', **turn} for facing, turn in turns.items()}})
    tex = create_textures()
    texture('atmospheric_engine', lambda: cylinder_texture(tex))
    texture('atmospheric_engine_crank', lambda: crank_texture(tex))


if __name__ == '__main__':
    main()
