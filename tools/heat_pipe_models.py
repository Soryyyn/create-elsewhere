"""Writes the Heat Pipe's blockstate and models: Create's fluid pipe models (as parents, nothing copied) with the pipe
textures swapped for their iron recolours (heat_pipe_palette.py), one set per heat: cold, hot, superheated.

Create draws a fluid pipe from the cores in its blockstate (read from the Create jar, so this follows Create) plus, per
side, a connection to another pipe or a rim (rim_connector + rim), and a casing round a junction. The Heat Pipe keeps
those in its blockstate: each side is none, pipe, rim, or (on top) target, a rim under a basin or boiler.
Run: python3 -I tools/heat_pipe_models.py (generated files: it writes over them)
"""
import itertools
import json
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from heat_pipe_palette import create_jar  # noqa: E402

ASSETS = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky')
HEATS = {'cold': ('none|smouldering', 'heat_iron'), 'hot': ('fading|kindled', 'heat_iron_hot'),
         'superheated': ('seething', 'heat_iron_superheated')}
DIRECTIONS = ['north', 'east', 'south', 'west', 'up', 'down']
AXES = {'x': ['north', 'south', 'up', 'down'], 'y': ['north', 'south', 'east', 'west'],
        'z': ['east', 'west', 'up', 'down']}


def opened(direction):
    return 'pipe|rim|target' if direction == 'up' else 'pipe|rim'


def rims(direction):
    return 'rim|target' if direction == 'up' else 'rim'


def put(path, data):
    full = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def model(heat, part, connected=False):
    """Create's pipe part with this heat's iron texture."""
    texture = 'create:block/pipes%s_%s' % ('_connected' if connected else '', HEATS[heat][1])
    put('models/block/heat_pipe/%s/%s.json' % (heat, part), {
        'parent': 'create:block/fluid_pipe/' + part,
        'textures': {'0': texture, 'particle': 'create:block/pipes_' + HEATS[heat][1]}})
    return 'create_sticky:block/heat_pipe/%s/%s' % (heat, part)


def main():
    with zipfile.ZipFile(create_jar()) as jar:
        cores = json.loads(jar.read('assets/create/blockstates/fluid_pipe.json'))['multipart']
    parts = []
    for heat, (blaze, _) in HEATS.items():
        for core in cores:
            name = core['apply']['model'].split('fluid_pipe/', 1)[1]
            when = {d: opened(d) if v == 'true' else 'none' for d, v in core['when'].items()}
            parts.append({'when': dict(when, blaze=blaze), 'apply': {'model': model(heat, name, connected=True)}})
        for d in DIRECTIONS:
            parts.append({'when': {d: 'pipe', 'blaze': blaze}, 'apply': {'model': model(heat, 'connection/' + d)}})
            for part in ('rim_connector', 'rim'):
                parts.append({'when': {d: rims(d), 'blaze': blaze}, 'apply': {'model': model(heat, part + '/' + d)}})
        # a junction: more than two openings around one axis
        junctions = [dict({d: opened(d) for d in three}, blaze=blaze)
                     for sides in AXES.values() for three in itertools.combinations(sides, 3)]
        parts.append({'when': {'OR': junctions}, 'apply': {'model': model(heat, 'casing')}})
    put('blockstates/heat_pipe.json', {'multipart': parts})
    put('models/item/heat_pipe.json', {'parent': 'create:block/fluid_pipe/item',
                                       'textures': {'1': 'create:block/pipes_heat_iron',
                                                    'particle': 'create:block/pipes_heat_iron'}})
    print(len(parts), 'blockstate parts')


if __name__ == '__main__':
    main()
