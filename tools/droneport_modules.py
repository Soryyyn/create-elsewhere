"""Makes the Droneport's three frame models from one: edit models/block/droneport_module.json (in Blockbench:
models/blocks/droneport/droneport_module.bbmodel, exported over that json), then run
python3 -I tools/droneport_modules.py

The frame is modelled standing in the middle slot. Each kind gets a copy moved into its slot along x (Blaze on the
right, Chorus in the middle, Compass on the left, seen from the front) with its own texture,
textures/block/droneport_module_<kind>.png. The three droneport_<kind>_module.json it writes are made by this script: edit the
one frame, not them.
"""
import copy
import json
import os

MODELS = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'models',
                      'block')
# how far each kind's slot is from the middle one, in pixels along x
SLOTS = {'blaze': 4, 'chorus': 0, 'compass': -4}


def main():
    with open(os.path.join(MODELS, 'droneport_module.json')) as f:
        frame = json.load(f)
    for kind, shift in SLOTS.items():
        model = copy.deepcopy(frame)
        texture = f'create_sticky:block/droneport_module_{kind}'
        model['textures'] = {key: texture if key in ('frame', 'particle') else value
                             for key, value in model.get('textures', {}).items()}
        model['textures'].setdefault('frame', texture)
        model['textures'].setdefault('particle', texture)
        for element in model.get('elements', []):
            element['from'][0] += shift
            element['to'][0] += shift
            if 'rotation' in element and 'origin' in element['rotation']:
                element['rotation']['origin'][0] += shift
        path = os.path.join(MODELS, f'droneport_{kind}_module.json')
        with open(path, 'w') as f:
            f.write(json.dumps(model, indent=2) + '\n')
        print('wrote', os.path.relpath(path))


if __name__ == '__main__':
    main()
