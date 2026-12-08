"""The Bee Cage: a 3D item model like a beekeeper's queen cage, and its texture (placeholders to repaint).

A wooden box lying on its side: two boards (bottom, top) between two end blocks, a fine wire screen front and back so
the bee shows (drawn by CagedBeeSpecialRenderer), brass bands round the ends and a candy plug in one end, as real queen
cages have. Writes models/item/bee_cage.json and textures/item/bee_cage.png (64x64, 2 texels per model pixel).

Run: python3 -I tools/bee_cage_model.py [--preview out.png]
"""
import colorsys
import json
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from bee_palette import png_bytes, write  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_sticky')
SIZE = 64
TEXELS = 2  # texels per model pixel


def hsv(h, s, v, a=255):
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360, s, v)
    return round(r * 255), round(g * 255), round(b * 255), a


# Hue-shifted ramps, light to dark: warm shades lean red as they darken.
WOOD = [hsv(38, .40, .88), hsv(33, .48, .78), hsv(27, .55, .66), hsv(21, .60, .52), hsv(15, .62, .40)]
BRASS = [hsv(50, .38, 1), hsv(44, .62, .95), hsv(37, .72, .80), hsv(28, .76, .58)]
WIRE = [hsv(205, .06, .90), hsv(212, .09, .70), hsv(222, .14, .48)]
CANDY = [hsv(48, .10, 1), hsv(42, .18, .92), hsv(34, .28, .78)]
CLEAR = (0, 0, 0, 0)

# Texture regions, in texels: (x, y, width, height).
R = {
    'board_face': (0, 0, 20, 18),    # top and bottom of the boards: planks along the cage
    'board_side': (0, 18, 20, 2),    # their long edges
    'end_face': (20, 0, 20, 18),     # the end blocks' big faces
    'end_side': (40, 0, 4, 18),      # their narrow sides
    'end_top': (44, 0, 4, 20),       # their top and bottom
    'mesh': (0, 22, 20, 14),         # the wire screen
    'brass': (20, 22, 22, 22),       # brass bands
    'candy': (48, 0, 6, 6),          # the candy plug
}


def texture():
    img = [[CLEAR] * SIZE for _ in range(SIZE)]

    def fill(region, colour_at):
        x0, y0, w, h = R[region]
        for y in range(h):
            for x in range(w):
                img[y0 + y][x0 + x] = colour_at(x, y, w, h)

    def planks(x, y, w, h):
        # two planks across, grain along x, darker seams and edges
        if y in (0, h - 1) or x in (0, w - 1):
            return WOOD[3]
        if y == h // 2:
            return WOOD[4]
        streak = (x * 7 + y * 13) % 11
        return WOOD[2] if streak == 0 else WOOD[0] if (x + y * 3) % 9 == 0 else WOOD[1]

    fill('board_face', planks)
    fill('board_side', lambda x, y, w, h: WOOD[1] if y == 0 else WOOD[3])

    def end_grain(x, y, w, h):
        if x in (0, w - 1) or y in (0, h - 1):
            return WOOD[3]
        cx, cy = (w - 1) / 2, (h - 1) / 2
        ring = int(((x - cx) ** 2 + ((y - cy) * 1.1) ** 2) ** .5)
        return WOOD[2] if ring % 3 == 0 else WOOD[1] if ring % 3 == 1 else WOOD[0]

    fill('end_face', end_grain)
    fill('end_side', lambda x, y, w, h: WOOD[3] if x in (0, w - 1) else WOOD[1] if (y + x) % 5 else WOOD[2])
    fill('end_top', lambda x, y, w, h: WOOD[3] if x in (0, w - 1) else WOOD[0] if (y * 3 + x) % 7 == 0 else WOOD[1])

    def mesh(x, y, w, h):
        # wires every 5 texels, both ways, the level ones lighter
        if y % 5 == 2:
            return WIRE[0]
        if x % 5 == 2:
            return WIRE[1]
        return CLEAR

    fill('mesh', mesh)
    fill('brass', lambda x, y, w, h: BRASS[0] if y == 0 or x == 0 else BRASS[3] if y == h - 1 or x == w - 1
         else BRASS[2] if (x + y) % 6 == 0 else BRASS[1])
    fill('candy', lambda x, y, w, h: CANDY[2] if x in (0, w - 1) or y in (0, h - 1) else CANDY[0] if x + y < 5
         else CANDY[1])
    return img


def uv(region, w, h, dx=0, dy=0):
    """UVs (0..16) of a w x h model-pixel face, from the region's corner (moved dx, dy model pixels)."""
    x0, y0, rw, rh = R[region]
    x, y = x0 + dx * TEXELS, y0 + dy * TEXELS
    assert w * TEXELS <= rw and h * TEXELS <= rh, f'{w}x{h} face is bigger than the {region} region'
    k = 16 / SIZE
    return [x * k, y * k, (x + w * TEXELS) * k, (y + h * TEXELS) * k]


def box(name, frm, to, faces):
    """An element; faces: direction -> (region, rotation) or region; UVs sized to the face."""
    dx, dy, dz = (to[i] - frm[i] for i in range(3))
    sizes = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy), 'up': (dx, dz),
             'down': (dx, dz)}
    out = {}
    for direction, region in faces.items():
        w, h = sizes[direction]
        out[direction] = {'uv': uv(region, w, h), 'texture': '#cage'}
    return {'name': name, 'from': frm, 'to': to, 'faces': out}


def model():
    wood_board = {'north': 'board_side', 'south': 'board_side', 'up': 'board_face', 'down': 'board_face'}
    wood_end = {d: 'end_face' for d in ('east', 'west')}
    wood_end.update({'north': 'end_side', 'south': 'end_side', 'up': 'end_top', 'down': 'end_top'})
    brass = {d: 'brass' for d in ('north', 'south', 'up', 'down', 'east', 'west')}
    mesh = {'north': 'mesh', 'south': 'mesh'}
    elements = [
        box('bottom board', [3, 3.5, 3.5], [13, 4.5, 12.5], wood_board),
        box('top board', [3, 11.5, 3.5], [13, 12.5, 12.5], wood_board),
        box('left end', [1, 3.5, 3], [3, 12.5, 13], wood_end),
        box('right end', [13, 3.5, 3], [15, 12.5, 13], wood_end),
        box('front screen', [3, 4.5, 4], [13, 11.5, 4], mesh),
        box('back screen', [3, 4.5, 12], [13, 11.5, 12], mesh),
        box('left band', [2.25, 3.25, 2.75], [2.75, 12.75, 13.25], brass),
        box('right band', [13.25, 3.25, 2.75], [13.75, 12.75, 13.25], brass),
        box('candy plug', [0.5, 6.5, 6.5], [1, 9.5, 9.5],
            {d: 'candy' for d in ('north', 'south', 'up', 'down', 'west')}),
    ]
    return {
        'parent': 'minecraft:block/block',
        'textures': {'cage': 'create_sticky:item/bee_cage', 'particle': 'create_sticky:item/bee_cage'},
        'elements': elements,
        'display': {
            'gui': {'rotation': [30, 155, 0], 'translation': [0, 0.5, 0], 'scale': [0.85, 0.85, 0.85]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.38, 0.38, 0.38]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
            'head': {'rotation': [0, 0, 0], 'translation': [0, 6, 0], 'scale': [0.9, 0.9, 0.9]},
            'thirdperson_righthand': {'rotation': [70, -40, 0], 'translation': [0, 1.5, 1.5],
                                      'scale': [0.45, 0.45, 0.45]},
            'thirdperson_lefthand': {'rotation': [70, 140, 0], 'translation': [0, 1.5, 1.5],
                                     'scale': [0.45, 0.45, 0.45]},
            'firstperson_righthand': {'rotation': [10, -30, 0], 'translation': [-1.5, 4, 0], 'scale': [0.38, 0.38, 0.38]},
            'firstperson_lefthand': {'rotation': [10, -30, 0], 'translation': [-1.5, 4, 0], 'scale': [0.38, 0.38, 0.38]},
        },
    }


def main():
    write(os.path.join(ASSETS, 'textures', 'item', 'bee_cage.png'), png_bytes(texture()))
    with open(os.path.join(ASSETS, 'models', 'item', 'bee_cage.json'), 'w') as f:
        json.dump(model(), f, indent=2)
        f.write('\n')


if __name__ == '__main__':
    main()
