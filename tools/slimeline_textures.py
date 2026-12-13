"""Placeholder textures for the Slime Accumulator, Squeezer and Ooze Engine, from Create's copper casing and press
(read from the Create jar in the Gradle cache), with ooze-green slime (palettes/ooze.gpl):

- textures/block/slime_accumulator_side.png: copper casing with a window (cut out, so the slime inside shows) in an
  ooze-green rim.
- textures/block/slime_accumulator_top.png: Create's fluid tank top with a slime-green middle.
- textures/block/squeezer_side.png: Create's press side in copper, the slime pressed in its middle panel.
- textures/block/ooze_engine_side.png: copper casing with glowing ooze vents.

The fronts and backs are Create's copper casing, by reference in the models. It skips a texture that is already there
(it may have been repainted) unless --force. Run: python3 -I tools/slimeline_textures.py"""
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from drone_textures import hexc, png  # noqa: E402
from droneport_textures import create_jar  # noqa: E402
from png_read import decode  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_sticky', 'textures', 'block')
# dark -> light (palettes/ooze.gpl)
OOZE = [hexc(c) for c in (0x2B6A4A, 0x438950, 0x5BA755, 0x69B66B, 0x76C481, 0xA7DAB6, 0xC5ECD9)]
CLEAR = (0, 0, 0, 0)


def create_texture(name):
    with zipfile.ZipFile(create_jar()) as jar:
        _, _, rows = decode(jar.read(f'assets/create/textures/block/{name}.png'))
    return [list(row) for row in rows]


def luminance(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def ramp_of(img):
    """The texture's colours, dark to light."""
    return sorted({c for row in img for c in row if c[3] > 0}, key=luminance)


def remap(c, source, target):
    """A colour of the source ramp to the one at the same place in the target ramp."""
    i = source.index(c) if c in source else 0
    return target[min(len(target) - 1, i * len(target) // max(1, len(source)))]


def accumulator_side():
    img = create_texture('copper_casing')
    for y in range(16):
        for x in range(16):
            inner = 3 <= x <= 12 and 2 <= y <= 13
            if not inner:
                continue
            rim = x in (3, 12) or y in (2, 13)
            if rim:
                img[y][x] = OOZE[5] if x == 3 or y == 2 else OOZE[3]
            else:
                img[y][x] = CLEAR
    return img


def accumulator_top():
    img = create_texture('fluid_tank_top')
    for y in range(6, 10):
        for x in range(6, 10):
            img[y][x] = OOZE[4] if (x + y) % 3 else OOZE[2]
    return img


def squeezer_side():
    press = create_texture('mechanical_press_side')
    copper = ramp_of(create_texture('copper_casing'))
    source = ramp_of(press)
    img = [[remap(c, source, copper) if c[3] > 0 else c for c in row] for row in press]
    # the slime pressed flat in the middle panel
    for y in range(9, 13):
        for x in range(3, 13):
            img[y][x] = OOZE[5] if y == 9 else OOZE[3] if (x + y) % 4 else OOZE[2]
    return img


def engine_side():
    img = create_texture('copper_casing')
    for y in range(4, 12):
        for x in range(4, 12):
            if y % 2 == 0:
                img[y][x] = OOZE[1]
            else:
                img[y][x] = OOZE[5] if 6 <= x <= 9 else OOZE[4]
    return img


def main():
    force = '--force' in sys.argv
    for name, make in (('slime_accumulator_side', accumulator_side), ('slime_accumulator_top', accumulator_top),
                       ('squeezer_side', squeezer_side), ('ooze_engine_side', engine_side)):
        path = os.path.join(ROOT, name + '.png')
        if os.path.exists(path) and not force:
            print('kept', path)
            continue
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
