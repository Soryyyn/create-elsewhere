"""Writes the Gloam Funnel's models, blockstate and placeholder textures.
Run: python3 -I tools/funnel_textures.py [--force] [--create create-fly.jar]

The shapes are Create's belt funnel models, with these textures in place of the brass (textures/block/):
gloam_funnel.png          the body: the Brass Funnel's, its brass on the dark shades of palettes/gloam.gpl by brightness
gloam_funnel_neutral.png, gloam_funnel_pull.png, gloam_funnel_push.png    the sides: blue if it swallows, orange if it spits
The frame behind it is vanilla's netherite block; the redstone lamps stay Create's.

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
RAMP = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B, 0x341E6F, 0x3D2482, 0x52309E, 0x6A48C4]
ARROWS = {'pull': 0x8BDCF7, 'push': 0xF3AF7B}


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def on_ramp(rows):
    shades = sorted({round(luma(px)) for row in rows for px in row if px[3]})
    last = max(1, len(shades) - 1)
    return [[hexc(RAMP[round(shades.index(round(luma(px))) / last * (len(RAMP) - 1))], px[3]) if px[3] else px
             for px in row] for row in rows]


def main():
    args = argparse.ArgumentParser()
    args.add_argument('--force', action='store_true')
    args.add_argument('--create', default=next(iter(sorted(glob.glob(CREATE), reverse=True)), None))
    args = args.parse_args()
    jar = zipfile.ZipFile(args.create)

    def read(name):
        return decode(jar.read(f'assets/create/textures/block/funnel/{name}.png'))[2]

    def write(name, rows):
        path = os.path.join(ASSETS, 'textures', 'block', name + '.png')
        if os.path.exists(path) and not args.force:
            print('kept', name)
        else:
            png(path, rows)
            print('wrote', name)

    write('gloam_funnel', on_ramp(read('brass_funnel')))
    neutral = read('brass_funnel_neutral')
    plain = on_ramp(neutral)
    write('gloam_funnel_neutral', plain)
    for way, colour in ARROWS.items():
        arrow = read('brass_funnel_' + way)
        write('gloam_funnel_' + way, [[plain[y][x] if px == neutral[y][x] else hexc(colour, px[3])
                                       for x, px in enumerate(row)] for y, row in enumerate(arrow)])

    def textures(direction, powered):
        return {'base': ID, 'block': 'minecraft:block/netherite_block', 'particle': 'minecraft:block/netherite_block',
                'direction': f'{ID}_{direction}',
                'redstone': f'create:block/funnel/brass_funnel_{"" if powered else "un"}powered'}

    def dump(data, *path):
        path = os.path.join(ASSETS, *path)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w') as f:
            json.dump(data, f, indent=2)
            f.write('\n')

    variants = {}
    for shape, direction in (('retracted', 'neutral'), ('extended', 'neutral'), ('pulling', 'pull'), ('pushing', 'push')):
        for powered in (False, True):
            name = f'{shape}_powered' if powered else shape
            dump({'parent': 'create:block/belt_funnel/block_' + shape, 'textures': textures(direction, powered)},
                 'models', 'block', 'gloam_funnel', name + '.json')
            for facing, turn in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
                variants[f'facing={facing},powered={str(powered).lower()},shape={shape}'] = {
                    'model': f'{ID}/{name}', **({'y': turn} if turn else {})}
    dump({'variants': variants}, 'blockstates', 'gloam_funnel.json')
    dump({'parent': 'create:block/funnel/item', 'textures': textures('neutral', False)},
         'models', 'block', 'gloam_funnel', 'item.json')
    dump({'model': {'type': 'minecraft:model', 'model': ID + '/item'}}, 'items', 'gloam_funnel.json')


if __name__ == '__main__':
    main()
