"""Writes the Unmaker's models, blockstate and placeholder textures. Run: python3 -I tools/unmaker_model.py [--force]

models/block/unmaker/block.json   the frame: a base with room for Gloam, four posts, a shaft's way in on two sides and the
                                  opening on top. The shaft goes along Z; the blockstate turns it.
models/block/unmaker/claws.json   what turns in it: the ends of the shaft and their claws, along Y
models/block/unmaker/item.json    both
UnmakerRenderer draws the Gloam in the base and the item.

Textures, kept if they are there, unless --force:
unmaker.png       the frame: vanilla's netherite block in the ink blue of Fallstone
unmaker_claw.png  the claws: the same in the Gloam palette
unmaker_glow.png  the edge of the opening: the Upwell's light
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from end_textures import INK, LILAC, PERIWINKLE, VOID, mapped, vanilla  # noqa: E402
from siphon_model import box, posts, ring, texture, write  # noqa: E402

ID = 'create_elsewhere:block/unmaker'
TEXTURES = {'particle': ID, 'frame': ID, 'claw': ID + '_claw', 'glow': ID + '_glow', 'axis': 'create:block/axis',
            'axis_top': 'create:block/axis_top'}


def lit(boxes):
    return [{**each, 'light_emission': 12} for each in boxes]


def way_in(z0, z1):
    return [box('way_in', 4, 5, z0, 6, 12, z1), box('way_in', 10, 5, z0, 12, 12, z1), box('way_in', 6, 5, z0, 10, 6, z1),
            box('way_in', 6, 10, z0, 10, 12, z1)]


def frame():
    return ([box('floor', 0, 0, 0, 16, 2, 16)] + ring('base', 8, 2, 2, 5) + posts('post', 0, 5, 12, 2) + way_in(0, 2)
            + way_in(14, 16) + ring('top', 8, 4, 12, 16)
            + lit([{**each, 'faces': {side: {**face, 'texture': '#glow'} for side, face in each['faces'].items()}}
                   for each in ring('edge', 4.5, 1, 11.5, 12)]))


def shaft(y0, y1):
    side = {'texture': '#axis', 'uv': [6, y0, 10, y1]}
    end = {'texture': '#axis_top', 'uv': [6, 6, 10, 10]}
    return {'name': 'shaft', 'from': [6, y0, 6], 'to': [10, y1, 10],
            'faces': {**{face: side for face in ('north', 'east', 'south', 'west')}, 'up': end, 'down': end}}


def claws():
    def claw(y0, y1, inner):
        plate = [box('plate', 5, y0, 5, 11, y1, 11, '#claw')]
        return plate + [box('claw', x, min(inner, y0), z, x + 1, max(inner, y1), z + 1, '#claw')
                        for x, z in ((4, 7.5), (11, 7.5), (7.5, 4), (7.5, 11))]
    return [shaft(0, 3), shaft(13, 16)] + claw(2.5, 3.5, 5) + claw(12.5, 13.5, 11)


def model(elements):
    return {'parent': 'minecraft:block/block', 'textures': TEXTURES, 'elements': elements}


def along_z(element):
    """Turned from along Y to along Z, for the item."""
    def turn(at):
        x, y, z = at
        return [x, z, y]
    names = {'up': 'south', 'down': 'north', 'south': 'up', 'north': 'down', 'east': 'east', 'west': 'west'}
    faces = {names[side]: {**face, **({'rotation': 90} if side in ('east', 'west') else {})}
             for side, face in element['faces'].items()}
    return {**element, 'from': turn(element['from']), 'to': turn(element['to']), 'faces': faces}


def main():
    write('models/block/unmaker/block.json', model(frame()))
    write('models/block/unmaker/claws.json', model(claws()))
    write('models/block/unmaker/item.json', model(frame() + [along_z(each) for each in claws()]))
    write('items/unmaker.json', {'model': {'type': 'minecraft:model', 'model': ID + '/item'}})
    write('blockstates/unmaker.json', {'variants': {
        'axis=z': {'model': ID + '/block'}, 'axis=x': {'model': ID + '/block', 'y': 90}}})
    metal = vanilla('netherite_block')
    texture('unmaker', lambda: mapped(metal, INK, 0, 5))
    texture('unmaker_claw', lambda: mapped(metal, VOID + [LILAC[0]], 0, 4))
    texture('unmaker_glow', lambda: [[(LILAC + PERIWINKLE)[2 + (x * 5 + y * 3) % 3] for x in range(16)] for y in range(16)])


if __name__ == '__main__':
    main()
