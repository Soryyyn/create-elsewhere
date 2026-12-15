"""Placeholder textures for the Abyssal Pulley, recoloured from Create's Hose Pulley onto vanilla netherite's shades
(by brightness rank: the darkest pixels take the darkest shade, and so on):

- abyssal_pulley.png: the Hose Pulley's casing, its copper turned to netherite. Its dark and grey parts stay.
- abyssal_pulley_coil.png and abyssal_pulley_coil_scroll.png: the hose wound on the coil, netherite with a ring line
  every few pixels, so it reads as an armoured hose.
- abyssal_hose.png: the hose itself and its nozzle (the Hose Pulley's hose texture), netherite, the hose strip ringed.

Reads Create Fly from the Gradle cache (or --create), vanilla from the 26.3 client jar (or --jar). It skips a texture
that is already there (it may have been repainted) unless --force.
Run: python3 -I tools/abyssal_textures.py [--force]"""
import argparse
import colorsys
import glob
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from drone_textures import png  # noqa: E402
from png_read import decode  # noqa: E402

JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
CREATE = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/*/*/create-fly-*.jar')
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures', 'block')
# vanilla netherite_block.png, dark to light (dark shades lean red, light ones a touch blue)
NETHERITE = [0x241E1F, 0x31292A, 0x3C3232, 0x434043, 0x4D494D, 0x5A575A, 0x6A676C]
# the hose: the darker half, so it stands apart from the casing
HOSE = [0x1A1516, 0x241E1F, 0x31292A, 0x3C3232, 0x434043]
RING = 0x6A676C


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def warm(px):
    """Copper and the hose's brown: a red-orange hue with some colour."""
    h, s, v = colorsys.rgb_to_hsv(px[0] / 255, px[1] / 255, px[2] / 255)
    return px[3] and s > 0.25 and (h < 0.12 or h > 0.95) and v > 0.2


def brown(px):
    h, s, v = colorsys.rgb_to_hsv(px[0] / 255, px[1] / 255, px[2] / 255)
    return px[3] and 0.05 < h < 0.2 and s > 0.1 and v < 0.35


def by_rank(rows, pick, ramp):
    """Pixels where pick() holds go onto ramp by brightness rank; the rest stay."""
    shades = sorted(luma(px) for row in rows for px in row if pick(px))
    if not shades:
        return [list(row) for row in rows]
    out = []
    for row in rows:
        line = []
        for px in row:
            if pick(px):
                rank = shades.index(luma(px)) / max(1, len(shades) - 1)
                line.append(rgb(ramp[min(len(ramp) - 1, int(rank * len(ramp)))]) + (px[3],))
            else:
                line.append(px)
        out.append(line)
    return out


def ringed(rows, x0, x1, every):
    """A light ring line across columns x0..x1 every few rows: armour segments."""
    out = [list(row) for row in rows]
    for y in range(0, len(out), every):
        for x in range(x0, x1):
            if out[y][x][3]:
                out[y][x] = rgb(RING) + (255,)
    return out


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    parser.add_argument('--create', default=None)
    args = parser.parse_args()
    create = zipfile.ZipFile(args.create or sorted(glob.glob(CREATE))[-1])

    def tex(name):
        return decode(create.read('assets/create/textures/block/' + name + '.png'))[2]

    def is_hose(px):
        return warm(px) or brown(px)

    textures = {
        'abyssal_pulley': lambda: by_rank(tex('hose_pulley'), warm, NETHERITE),
        'abyssal_pulley_coil': lambda: ringed(by_rank(tex('hose_pulley_coil'), brown, HOSE), 0, 16, 4),
        'abyssal_pulley_coil_scroll': lambda: ringed(by_rank(tex('hose_pulley_coil_scroll'), brown, HOSE), 0, 16, 4),
        # the hose strip the rope model shows is columns 12 to 15
        'abyssal_hose': lambda: ringed(by_rank(tex('hose'), is_hose, NETHERITE), 12, 16, 4),
    }
    os.makedirs(ROOT, exist_ok=True)
    for name, make in textures.items():
        out = os.path.join(ROOT, name + '.png')
        if os.path.exists(out) and not args.force:
            print('kept', name)
            continue
        png(out, make())
        print('wrote', name)


if __name__ == '__main__':
    main()
