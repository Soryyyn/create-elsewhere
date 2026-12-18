"""Writes the Gloam Funnel's models, blockstate and placeholder textures.
Run: python3 -I tools/funnel_textures.py [--force] [--create create-fly.jar]

The shapes are Create's belt funnel models, with a flat sheet of Gloam in the opening where the flaps would hang.
The textures (textures/block/) are the Brass Funnel's, with grey metal in place of the brass:
gloam_funnel.png, gloam_funnel_plate.png                                  the body
gloam_funnel_neutral.png, gloam_funnel_pull.png, gloam_funnel_push.png    the sides: a blue arrow in, an orange one out
gloam_funnel_lamp.png, gloam_funnel_lamp_powered.png                      the redstone lamps
gloam_funnel_gloam.png    the sheet: gloam_still.png's first frame, a few shades lighter, with streak pixels

A texture that is already there is kept (it may have been repainted), unless --force.
"""
import argparse
import glob
import json
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import png, hexc  # noqa: E402
from png_read import decode  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources', 'assets',
                      'create_elsewhere')
CREATE = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/*/*/create-fly-2*.jar')
ID = 'create_elsewhere:block/gloam_funnel'
METAL = [0x2A2730, 0x35323C, 0x423F4A, 0x504D59, 0x605D69, 0x72707B, 0x878590, 0xA09FA8]
DARKEST, BRIGHTEST = 70, 222
ARROW_LIGHT_DARK = {'pull': (0x8BDCF7, 0x5DA9CC), 'push': (0xF3AF7B, 0xC98252)}
CREATE_ARROW_LIGHT_DARK = [(0x87, 0x51, 0x37), (0x72, 0x47, 0x31)]
# left of it is the front, which has browns of its own
ARROWS_FROM_X = 16
LIGHTER = {0x0F0C18: 0x2B195B, 0x151026: 0x341E6F, 0x1B1433: 0x3D2482, 0x231747: 0x52309E, 0x2B195B: 0x6A48C4}
STREAKS = {(4, 5): 0xF773DB, (5, 5): 0xF773DB, (11, 9): 0x8BDCF7, (7, 12): 0x81F7B0, (10, 4): 0xF3AF7B}


def metal(px):
    lamp, grey = px[0] > 2.2 * px[1], max(px[:3]) - min(px[:3]) < 26
    if not px[3] or lamp or grey:
        return px
    luma = 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]
    shade = round((luma - DARKEST) / (BRIGHTEST - DARKEST) * (len(METAL) - 1))
    return hexc(METAL[max(0, min(len(METAL) - 1, shade))], px[3])


def sheet(elements):
    """The Gloam, a pixel behind the front of the frame and tilted like it."""
    frame = next(e for e in elements if any(f['texture'] == '#direction' for f in e['faces'].values()))
    z = frame['from'][2] + 1
    face = {'uv': [2, 2, 14, 15], 'texture': '#gloam'}
    tilt = {'rotation': frame['rotation']} if 'rotation' in frame else {}
    return {'name': 'Gloam', 'from': [1.9, -3, z], 'to': [14.1, 10.05, z + 0.2], **tilt,
            'faces': {'north': face, 'south': face}}


def main():
    args = argparse.ArgumentParser()
    args.add_argument('--force', action='store_true')
    args.add_argument('--create', default=next(iter(sorted(glob.glob(CREATE), reverse=True)), None))
    args = args.parse_args()
    jar = zipfile.ZipFile(args.create)

    def read(name):
        return decode(jar.read(f'assets/create/textures/block/{name}.png'))[2]

    def write(name, rows):
        path = os.path.join(ASSETS, 'textures', 'block', name + '.png')
        if os.path.exists(path) and not args.force:
            print('kept', name)
        else:
            png(path, rows)
            print('wrote', name)

    for name, source in (('', 'funnel/brass_funnel'), ('_plate', 'brass_block'), ('_neutral', 'funnel/brass_funnel_neutral'),
                         ('_lamp', 'funnel/brass_funnel_unpowered'), ('_lamp_powered', 'funnel/brass_funnel_powered')):
        write('gloam_funnel' + name, [[metal(px) for px in row] for row in read(source)])
    neutral = read('funnel/brass_funnel_neutral')
    for way, shades in ARROW_LIGHT_DARK.items():
        browns = dict(zip(CREATE_ARROW_LIGHT_DARK, shades))
        write('gloam_funnel_' + way, [
            [hexc(browns[tuple(px[:3])], px[3])
             if px[3] and x >= ARROWS_FROM_X and px != neutral[y][x] and tuple(px[:3]) in browns else metal(px)
             for x, px in enumerate(row)] for y, row in enumerate(read('funnel/brass_funnel_' + way))])
    with open(os.path.join(ASSETS, 'textures', 'block', 'gloam_still.png'), 'rb') as f:
        still = decode(f.read())[2][:16]
    write('gloam_funnel_gloam', [
        [hexc(STREAKS.get((x, y), LIGHTER.get(px[0] << 16 | px[1] << 8 | px[2], 0x6A48C4)), 255)
         for x, px in enumerate(row)] for y, row in enumerate(still)])

    def dump(data, *path):
        path = os.path.join(ASSETS, *path)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w') as f:
            json.dump(data, f, indent=2)
            f.write('\n')

    def model(source, name, direction):
        data = json.loads(jar.read(f'assets/create/models/block/{source}.json'))
        flaps = {'F4', 'F5', 'F6', 'F7'}
        data['elements'] = [e for e in data['elements'] if e.get('name') not in flaps]
        data['elements'].append(sheet(data['elements']))
        data['textures'].update(base=ID, block=ID + '_plate', particle=ID + '_plate', direction=f'{ID}_{direction}',
                                redstone=ID + '_lamp', gloam=ID + '_gloam')
        data.pop('groups', None)
        data.pop('credit', None)
        dump(data, 'models', 'block', 'gloam_funnel', name + '.json')

    variants = {}
    for shape, direction in (('retracted', 'neutral'), ('extended', 'neutral'), ('pulling', 'pull'), ('pushing', 'push')):
        model('belt_funnel/block_' + shape, shape, direction)
        dump({'parent': f'{ID}/{shape}', 'textures': {'redstone': ID + '_lamp_powered'}},
             'models', 'block', 'gloam_funnel', shape + '_powered.json')
        for name in (shape, shape + '_powered'):
            for facing, turn in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
                variants[f'facing={facing},powered={str(name != shape).lower()},shape={shape}'] = {
                    'model': f'{ID}/{name}', **({'y': turn} if turn else {})}
    dump({'variants': variants}, 'blockstates', 'gloam_funnel.json')
    model('funnel/item', 'item', 'neutral')
    dump({'model': {'type': 'minecraft:model', 'model': ID + '/item'}}, 'items', 'gloam_funnel.json')


if __name__ == '__main__':
    main()
