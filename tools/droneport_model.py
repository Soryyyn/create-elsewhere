"""Writes the Droneport's block models and blockstate. Run: python3 -I tools/droneport_model.py

models/block/droneport.json      the casing: a brass floor, four walls with a slim window each (droneport_side.png,
                                 the same inside and out, so the wax and the docked drone show through) and the rim
                                 round the hatch on top (droneport_top.png). The hatch itself is open: the renderer
                                 draws the flaps.
models/block/droneport_item.json the same with the hatch shut and the pad down, for the item.
models/block/droneport/          parts: hatch_left, hatch_right, pad and spring (drawn moving by DroneportRenderer),
                                 module_<kind> (each module plugged into the rim: Blaze left, Chorus at the back,
                                 Compass right, seen from the front).
blockstates/droneport.json       the casing and a module part for each module in it, turned to the port's facing.

All models face north. The game turns them; textures are tools/droneport_textures.py's.
"""
import json
import os

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                      'create_elsewhere')
MODELS = os.path.join(ASSETS, 'models', 'block')
CASING = 'create:block/brass_casing'
FACINGS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
MODULES = {
    # the module's box in the rim, from and to, in pixels
    'blaze': ([0.5, 15, 6], [2.5, 16.5, 10]),
    'chorus': ([6, 15, 13.5], [10, 16.5, 15.5]),
    'compass': ([13.5, 15, 6], [15.5, 16.5, 10]),
}


def face(texture, cull=None, uv=None):
    f = {'texture': texture}
    if uv:
        f['uv'] = uv
    if cull:
        f['cullface'] = cull
    return f


def box(frm, to, faces, name=None):
    e = {'from': frm, 'to': to, 'faces': faces}
    if name:
        e['name'] = name
    return e


def casing():
    """The casing's elements, UVs left to the game (taken from where each face is, so the texture runs on across). The
    floor's bottom is the whole block's."""
    side, top, bottom = '#side', '#top', '#casing'
    return [
        box([0, 0, 0], [16, 2, 16], {'down': face(bottom, 'down'), 'up': face(bottom)}, 'floor'),
        box([0, 0, 0], [16, 16, 2], {'north': face(side, 'north'), 'south': face(side), 'west': face(side, 'west'),
                                     'east': face(side, 'east'), 'up': face(top, 'up')}, 'front wall'),
        box([0, 0, 14], [16, 16, 16], {'south': face(side, 'south'), 'north': face(side), 'west': face(side, 'west'),
                                       'east': face(side, 'east'), 'up': face(top, 'up')}, 'back wall'),
        box([0, 0, 2], [2, 16, 14], {'west': face(side, 'west'), 'east': face(side), 'up': face(top, 'up')},
            'left wall'),
        box([14, 0, 2], [16, 16, 14], {'east': face(side, 'east'), 'west': face(side), 'up': face(top, 'up')},
            'right wall'),
        # the lip round the hatch, 1 px inside the walls
        box([2, 14, 2], [14, 16, 3], {'up': face(top, 'up'), 'south': face(bottom), 'down': face(bottom)}, 'lip'),
        box([2, 14, 13], [14, 16, 14], {'up': face(top, 'up'), 'north': face(bottom), 'down': face(bottom)}, 'lip'),
        box([2, 14, 3], [3, 16, 13], {'up': face(top, 'up'), 'east': face(bottom), 'down': face(bottom)}, 'lip'),
        box([13, 14, 3], [14, 16, 13], {'up': face(top, 'up'), 'west': face(bottom), 'down': face(bottom)}, 'lip'),
    ]


def flap(x0, u0):
    """A hatch flap, x0 to x0 + 5 by z 3 to 13, flush with the top; its texture at u0 of droneport_hatch.png."""
    edge = {d: face('#flap', uv=[u0, 0, u0 + 5, 1]) for d in ('north', 'south')}
    edge.update({d: face('#flap', uv=[3, 0, 13, 1]) for d in ('west', 'east')})
    return box([x0, 15, 3], [x0 + 5, 16, 13], dict(edge, up=face('#flap', uv=[u0, 3, u0 + 5, 13]),
                                                   down=face('#flap', uv=[u0, 3, u0 + 5, 13])), 'flap')


def pad(y):
    """The pad, 8 x 8 px and 1 px thick, its bottom at {@code y}."""
    sides = {d: face('#pad', uv=[4, 0, 12, 1]) for d in ('north', 'south', 'west', 'east')}
    return box([4, y, 4], [12, y + 1, 12], dict(sides, up=face('#pad', uv=[4, 4, 12, 12]),
                                                down=face('#pad', uv=[4, 4, 12, 12])), 'pad')


def module(kind):
    frm, to = MODULES[kind]
    w, d, h = to[0] - frm[0], to[2] - frm[2], to[1] - frm[1]
    sides = {dn: face('#module', uv=[0, 0, w if dn in ('north', 'south') else d, h])
             for dn in ('north', 'south', 'west', 'east')}
    return box(frm, to, dict(sides, up=face('#module', uv=[4, 4, 4 + w, 4 + d])), kind)


def write(path, model):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(model, f, indent=2)
        f.write('\n')
    print('wrote', os.path.relpath(path, ASSETS))


def main():
    textures = {'particle': CASING, 'casing': CASING, 'side': 'create_elsewhere:block/droneport_side',
                'top': 'create_elsewhere:block/droneport_top'}
    write(os.path.join(MODELS, 'droneport.json'), {'parent': 'minecraft:block/block', 'textures': textures,
                                                   'elements': casing()})
    write(os.path.join(MODELS, 'droneport_item.json'), {
        'parent': 'minecraft:block/block',
        'textures': dict(textures, flap='create_elsewhere:block/droneport_hatch', pad='create_elsewhere:block/droneport_pad'),
        'elements': casing() + [flap(3, 0), flap(8, 5), pad(4)]})
    parts = os.path.join(MODELS, 'droneport')
    hatch = {'particle': CASING, 'flap': 'create_elsewhere:block/droneport_hatch'}
    write(os.path.join(parts, 'hatch_left.json'), {'textures': hatch, 'elements': [flap(3, 0)]})
    write(os.path.join(parts, 'hatch_right.json'), {'textures': hatch, 'elements': [flap(8, 5)]})
    write(os.path.join(parts, 'pad.json'), {'textures': {'particle': CASING, 'pad': 'create_elsewhere:block/droneport_pad'},
                                            'elements': [pad(0)]})
    write(os.path.join(parts, 'spring.json'), {
        'textures': {'particle': CASING, 'spring': 'create_elsewhere:block/droneport_spring'},
        'elements': [box([6, 0, 6], [10, 16, 10], {d: face('#spring', uv=[0, 0, 4, 16])
                                                   for d in ('north', 'south', 'west', 'east')}, 'coil')]})
    for kind in MODULES:
        write(os.path.join(parts, f'module_{kind}.json'), {
            'textures': {'particle': CASING, 'module': f'create_elsewhere:block/droneport_module_{kind}'},
            'elements': [module(kind)]})
    multipart = []
    for facing, y in FACINGS.items():
        turn = {'y': y} if y else {}
        multipart.append({'when': {'facing': facing}, 'apply': dict(model='create_elsewhere:block/droneport', **turn)})
        for kind in MODULES:
            multipart.append({'when': {'facing': facing, f'{kind}_module': 'true'},
                              'apply': dict(model=f'create_elsewhere:block/droneport/module_{kind}', **turn)})
    write(os.path.join(ASSETS, 'blockstates', 'droneport.json'), {'multipart': multipart})
    write(os.path.join(ASSETS, 'items', 'droneport.json'),
          {'model': {'type': 'minecraft:model', 'model': 'create_elsewhere:block/droneport_item'}})


if __name__ == '__main__':
    main()
