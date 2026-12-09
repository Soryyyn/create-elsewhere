"""Honey sticks, slime bounces: the slime-green on sticky things turns to honey as the game loads.

Writes:
- resourcepacks/honey_look/assets/create_sticky/honey_look.json: the textures the Honey Look pack recolours in place
  (HoneyLook.java: every slime-green pixel takes the honey colour of the same brightness from this ramp), and the faces
  it paints with the honey block instead. The pack is on by default and can be switched off in the Resource Packs
  screen.
- textures/palettes/slime_ball_key.png and honey_blob.png: the Honey Blob is vanilla's slimeball recoloured with the same
  ramp (paletted_permutations in assets/minecraft/atlases/items.json), so it looks like honey with the pack off too.

No texture of Create or Minecraft ships with the mod: it reads them from the jars in the Gradle cache. Run it after a
Create or Minecraft update."""
import colorsys
import glob
import json
import os
import struct
import sys
import zipfile
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402

HOME = os.path.expanduser('~/.gradle/caches')
MINECRAFT = sorted(glob.glob(HOME + '/fabric-loom/*/minecraft-client.jar'))[-1]
RESOURCES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
PALETTES = os.path.join(RESOURCES, 'assets', 'create_sticky', 'textures', 'palettes')
LOOK = os.path.join(RESOURCES, 'resourcepacks', 'honey_look', 'assets', 'create_sticky', 'honey_look.json')

# The sticky faces: vanilla's sticky piston (Create's Sticky Mechanical Piston uses the same face), the Sticker and the
# sticky sides of Create's chassis. A name ending in / takes every texture in that folder (the chassis' connected
# textures). Super Glue stays green (user's call).
TEXTURES = ['minecraft:block/piston_top_sticky', 'create:block/sticker', 'create:block/linear_chassis_end_sticky',
            'create:block/linear_chassis_end_sticky_connected/', 'create:block/radial_chassis_side_sticky']

# Rectangles (in pixels of a texture_size texture) whose slime-green turns to honey, for textures that also have green
# that isn't slime: the Frogport's tongue tip is the 4x4 at 12,3 of its 32x32 port2 texture (the frog's dark parts are
# a greenish grey).
REGIONS = [{'texture': 'create:block/port2', 'texture_size': 32, 'x': 12, 'y': 3, 'width': 4, 'height': 4}]

# Faces painted with the honey block instead: the Sticker's sticky face (the 14x14 square at 17,17 of its 32x32
# texture) shows a honey block as it looks in the world, its outer shell (honey_block_bottom) over the core
# (honey_block_top), both from 1,1 of the 16x16 honey textures. Sizes are in the textures' own pixels, so higher
# resolution packs scale along.
PATCHES = [{'texture': 'create:block/sticker', 'texture_size': 32, 'x': 17, 'y': 17, 'size': 14,
            'layers': ['minecraft:block/honey_block_top', 'minecraft:block/honey_block_bottom'], 'layer_size': 16,
            'from': 1}]

# Honey by brightness, from vanilla's honey bottle, honey block and honeycomb, hue-shifted like them: the deep shades
# lean red, the light ones yellow. Keys are the brightness of the slime pixel (0.3 r + 0.59 g + 0.11 b); slime is a bit
# darker than honey, so each key sits lower than the honey colour's own brightness.
RAMP = [(18, (110, 38, 16)), (59, (151, 55, 22)), (99, (186, 95, 27)), (120, (215, 111, 24)), (145, (232, 140, 8)),
        (174, (250, 171, 28)), (194, (253, 193, 52)), (209, (255, 206, 93)), (228, (255, 228, 127)),
        (253, (255, 244, 196))]


def slime(c):
    """Slime-green: the same test as HoneyLook.java."""
    h, s, v = colorsys.rgb_to_hsv(*(x / 255 for x in c[:3]))
    return 70 <= h * 360 <= 170 and s >= 0.12 and v >= 0.15


def honey(c):
    lum = 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]
    if lum <= RAMP[0][0]:
        return RAMP[0][1]
    for (l0, c0), (l1, c1) in zip(RAMP, RAMP[1:]):
        if lum <= l1:
            f = (lum - l0) / (l1 - l0)
            return tuple(round(a + (b - a) * f) for a, b in zip(c0, c1))
    return RAMP[-1][1]


def write_palette(path, colors):
    raw = b'\x00' + b''.join(bytes(c) + b'\xff' for c in colors)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', len(colors), 1, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def main():
    with zipfile.ZipFile(MINECRAFT) as jar:
        _, _, rows = decode(jar.read('assets/minecraft/textures/item/slime_ball.png'))
    key = sorted({tuple(p[:3]) for row in rows for p in row if p[3] and slime(p)},
                 key=lambda c: 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2])
    write_palette(os.path.join(PALETTES, 'slime_ball_key.png'), key)
    write_palette(os.path.join(PALETTES, 'honey_blob.png'), [honey(c) for c in key])
    os.makedirs(os.path.dirname(LOOK), exist_ok=True)
    with open(LOOK, 'w') as f:
        json.dump({'textures': TEXTURES, 'regions': REGIONS, 'patches': PATCHES,
                   'ramp': [{'slime': lum, 'honey': '#%02x%02x%02x' % color} for lum, color in RAMP]}, f, indent=2)
        f.write('\n')
    print('slimeball colours:', len(key))


if __name__ == '__main__':
    main()
