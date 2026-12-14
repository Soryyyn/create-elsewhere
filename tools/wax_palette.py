"""Molten Wax is Create's honey recoloured as the game loads, like Royal Jelly (see jelly_palette.py, which writes the
key: every honey colour of the honey textures). This writes textures/palettes/molten_wax.png, the wax colour for each
key colour: beeswax is paler and creamier than honey. Hue-shifted: the deep shades lean warm towards tan, the light
ones towards a cool ivory. Run it after jelly_palette.py."""
import colorsys
import os
import struct
import sys
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def pale(c):
    """Honey's whitish highlights: much more blue than the golds (as jelly_palette.py)."""
    return c[2] > 0x60


def write(path, colors):
    raw = b'\x00' + b''.join(bytes(c) + b'\xff' for c in colors)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', len(colors), 1, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures',
                   'palettes')
# (position by brightness, (hue, saturation, value))
RAMP_HSV = [(0.0, (30, 0.50, 0.72)), (0.35, (40, 0.42, 0.88)), (0.7, (47, 0.32, 0.96)), (1.0, (52, 0.20, 1.0))]
IVORY = (58, 0.07, 1.0)


def hsv(h, s, v):
    return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h / 360, s, v))


def ramp(t):
    t = min(max(t, 0.0), 1.0)
    for (t0, c0), (t1, c1) in zip(RAMP_HSV, RAMP_HSV[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0)
            return hsv(*(a + (b - a) * f for a, b in zip(c0, c1)))
    return hsv(*RAMP_HSV[-1][1])


def main():
    with open(os.path.join(OUT, 'honey_key.png'), 'rb') as f:
        _, _, rows = decode(f.read())
    key = [tuple(p[:3]) for p in rows[0]]
    golds = [c for c in key if not pale(c)]
    low, high = min(map(lum, golds)), max(map(lum, golds))
    wax = [hsv(*IVORY) if pale(c) else ramp((lum(c) - low) / max(high - low, 1)) for c in key]
    write(os.path.join(OUT, 'molten_wax.png'), wax)
    print(len(wax), 'wax colours')


if __name__ == '__main__':
    main()
