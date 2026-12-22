"""Placeholder art and data of the Void Lung and the Atmospheric Engine.

- The Void Lung is a round iron vessel lowered on a rope, like a bathysphere: Create's industrial iron rounded off,
  a lifting lug on top and a foot below. A gauge on each side shows its atm (ATM 0 to 10); once it strains its needle
  swings into the red and the iron cracks (void_lung_cracked.png, the iron with vanilla's breaking cracks).
- pressure_gauge.png, the gauge pressure_look draws, for every block that shows pressure.
- The Atmospheric Engine's look comes from tools/atmospheric_engine.py; this writes its lang, loot table and tag.

Reads Create Fly and Minecraft from the Gradle cache (or --create, --minecraft). It skips a texture that is already
there (it may have been repainted) unless --force. Also writes the blockstates, models, items, loot tables, the
pickaxe tag and the lang.
Run: python3 -I tools/pressure_blocks.py [--force]"""
import argparse
import glob
import json
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_write import png  # noqa: E402
from png_read import decode  # noqa: E402
import pressure_look as look  # noqa: E402

ID = 'create_elsewhere'
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
CREATE = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/26.3-6.0.9-2/*/create-fly-*.jar')
MINECRAFT = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
STEPS = 10
NAMES = {'void_lung': 'Void Lung', 'atmospheric_engine': 'Atmospheric Engine'}
TEXTS = {
    'void_lung': ('Hung in the void, it is emptied until it _pulls as hard as the void_ where it hangs: _-1 atm_ just under the islands, _-10 atm_ at the bottom. It keeps that pull when brought home.', [
        ('In the void', 'Takes _5 minutes_ divided by the pull, _30 seconds_ at the bottom. It may stay _10 minutes_ '
                        'divided by the pull, added up. Then it _implodes_ and is gone.'),
        ('When it creaks and hisses', 'It is about to implode. Out of the void it eases off within a minute.'),
        ('Mined', 'Keeps its pull, so it can be carried home.')]),
    'atmospheric_engine': ('Air rushing into a vacuum pushes its piston, and a crank turns the _shaft at its front_.', [
        ('With a holder at its back', 'A lung, a receiver or a condenser. Starts once it pulls _-1 atm_, then turns at '
                                      '_64 RPM_, as strong as the holder\'s gauge shows: _1024 SU_ an atm, _10240 SU_ at -10.'),
        ('While it turns', 'Lets in _1 atm_ of a lung every _30 seconds_: a lung at -10 atm lasts _5 minutes_, weaker as '
                           'its pull goes.')]),
}
LANG = {
    'create_elsewhere.goggles.pressure': 'Pressure: %s atm',
    'create_elsewhere.goggles.void_lung.strain': 'Strained: %s%%',
    'create_elsewhere.subtitles.block.void_lung.full': 'Void Lung fills up',
    'create_elsewhere.subtitles.block.void_lung.hiss': 'Void Lung hisses',
    'create_elsewhere.subtitles.block.void_lung.implode': 'Void Lung implodes',
}
TEXTURES = os.path.join(ROOT, 'assets', ID, 'textures', 'block')
args = None


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def save(name, rows):
    path = os.path.join(TEXTURES, name + '.png')
    if os.path.exists(path) and not args.force:
        print('kept', name)
        return
    png(path, rows)
    print('wrote', name)


def textures(create, minecraft):
    def read(name):
        return [list(row) for row in decode(create.read('assets/create/textures/block/%s.png' % name))[2][:16]]
    iron = sorted({tuple(px[:3]) for row in read('industrial_iron_block') for px in row}, key=luma)
    iron = [(r << 16) | (g << 8) | b for r, g, b in iron[::max(1, len(iron) // 7)]]
    save(look.GAUGE, look.gauge_texture(iron))
    cracks = decode(minecraft.read('assets/minecraft/textures/block/destroy_stage_4.png'))[2]
    save('void_lung_cracked', look.cracked(read('industrial_iron_block'), cracks, lambda x, y: True))


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def cube(start, end, texture, sides=('north', 'south', 'west', 'east', 'up', 'down')):
    """A box whose faces show the part of the texture under them, so boxes side by side read as one surface."""
    x0, y0, z0 = start
    x1, y1, z1 = end
    uv = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
          'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0],
          'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    return {'from': list(start), 'to': list(end), 'faces': {side: {'texture': texture, 'uv': uv[side]} for side in sides}}


def lung_model(name, reading):
    """A rounded vessel: three slabs crossed through a cube, a lug on top, a foot below. Strained, its gauges read
    'strained' whatever it holds and its iron is cracked."""
    strained = reading == 'strained'
    body = [cube((1, 3, 3), (15, 13, 13), '#iron'), cube((3, 3, 1), (13, 13, 15), '#iron'),
            cube((2, 3, 2), (14, 13, 14), '#iron')]
    for low, high in ((2, 3), (13, 14)):
        body += [cube((2, low, 3), (14, high, 13), '#iron'), cube((3, low, 2), (13, high, 14), '#iron')]
    for low, high in ((1, 2), (14, 15)):
        body.append(cube((4, low, 4), (12, high, 12), '#cap'))
    lug = [cube((7, 15, 5), (9, 17, 6), '#cap'), cube((7, 15, 10), (9, 17, 11), '#cap'),
           cube((7, 17, 5), (9, 18, 11), '#cap')]
    foot = [cube((5, 0, 5), (11, 1, 11), '#cap')]
    write('assets/%s/models/block/void_lung/%s.json' % (ID, name), {
        'parent': 'minecraft:block/block',
        'textures': {'particle': 'create:block/industrial_iron_block',
                     'iron': ID + ':block/void_lung_cracked' if strained else 'create:block/industrial_iron_block',
                     'cap': 'create:block/industrial_iron_block_top', 'gauge': '%s:block/%s' % (ID, look.GAUGE)},
        'elements': body + lug + foot + look.gauges(reading, face=1)})


def main():
    global args
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--create', default=None)
    parser.add_argument('--minecraft', default=MINECRAFT)
    args = parser.parse_args()
    create = zipfile.ZipFile(args.create or sorted(j for j in glob.glob(CREATE) if 'sources' not in j)[-1])
    textures(create, zipfile.ZipFile(args.minecraft))

    for atm in range(STEPS + 1):
        lung_model('atm_%d' % atm, atm)
    lung_model('strained', 'strained')
    write('assets/%s/blockstates/void_lung.json' % ID, {'variants': {
        'atm=%d,strained=%s' % (atm, str(strained).lower()): {
            'model': '%s:block/void_lung/%s' % (ID, 'strained' if strained else 'atm_%d' % atm)}
        for atm in range(STEPS + 1) for strained in (False, True)}})

    for name, model in (('void_lung', 'void_lung/atm_0'),):
        write('assets/%s/items/%s.json' % (ID, name), {'model': {'type': 'minecraft:model', 'model': '%s:block/%s' % (ID, model)}})
    copied = {'type': 'minecraft:copy_components', 'source': 'block_entity',
              'include': [ID + ':lung_pressure', ID + ':lung_strain', ID + ':lung_from_bottom']}
    for name in NAMES:
        entry = {'type': 'minecraft:item', 'name': '%s:%s' % (ID, name)}
        if name == 'void_lung':
            entry['modifier'] = copied
        write('data/%s/loot_table/blocks/%s.json' % (ID, name), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0, 'condition': {'type': 'minecraft:survives_explosion'},
                       'entries': [entry]}],
            'random_sequence': '%s:blocks/%s' % (ID, name)})

    path = os.path.join(ROOT, 'data/minecraft/tags/block/mineable/pickaxe.json')
    ours = ['%s:%s' % (ID, name) for name in NAMES]
    values = json.load(open(path))['values']
    write(os.path.relpath(path, ROOT), {'values': [v for v in values if v not in ours] + ours})

    path = os.path.join(ROOT, 'assets/%s/lang/en_us.json' % ID)
    lang = json.load(open(path))
    for name, text in NAMES.items():
        lang['block.%s.%s' % (ID, name)] = text
    for name, (summary, rest) in TEXTS.items():
        key = 'block.%s.%s.tooltip.' % (ID, name)
        lang[key + 'summary'] = summary
        for i, (condition, behaviour) in enumerate(rest, 1):
            lang['%scondition%d' % (key, i)] = condition
            lang['%sbehaviour%d' % (key, i)] = behaviour
    lang.update(LANG)
    with open(path, 'w') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')


if __name__ == '__main__':
    main()
