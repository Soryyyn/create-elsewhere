"""Liquid Magma is Create's honey recoloured as the game loads, like Molten Wax (wax_palette.py). This writes
textures/palettes/liquid_magma.png, the magma colour for each honey key colour: molten magma cream, deep red in the
shadows, glowing orange and yellow where it is bright. Hue-shifted: the deep shades lean red, the bright ones yellow.
It skips a palette that is already there (it may have been repainted)."""
import colorsys
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402
from wax_palette import OUT, lum, pale, write  # noqa: E402

# (position by brightness, (hue, saturation, value))
RAMP_HSV = [(0.0, (4, 0.86, 0.32)), (0.35, (12, 0.90, 0.62)), (0.7, (24, 0.92, 0.92)), (1.0, (38, 0.85, 1.0))]
GLOW = (48, 0.55, 1.0)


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
    path = os.path.join(OUT, 'liquid_magma.png')
    if os.path.exists(path):
        print('kept', path)
        return
    with open(os.path.join(OUT, 'honey_key.png'), 'rb') as f:
        _, _, rows = decode(f.read())
    key = [tuple(p[:3]) for p in rows[0]]
    golds = [c for c in key if not pale(c)]
    low, high = min(map(lum, golds)), max(map(lum, golds))
    magma = [hsv(*GLOW) if pale(c) else ramp((lum(c) - low) / max(high - low, 1)) for c in key]
    write(path, magma)
    print(len(magma), 'magma colours')


if __name__ == '__main__':
    main()
