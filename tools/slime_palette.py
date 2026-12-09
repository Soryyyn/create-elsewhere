"""Liquid Slime is Create's honey recoloured as the game loads, like Liquid Magma (magma_palette.py). This writes
textures/palettes/liquid_slime.png, the slime colour for each honey key colour: slimeball green, blue-green in the
shadows going yellow-green where it is bright (hue-shifted: cool shades lean blue). It skips a palette that is already
there (it may have been repainted)."""
import colorsys
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402
from wax_palette import OUT, lum, pale, write  # noqa: E402

# (position by brightness, (hue, saturation, value))
RAMP_HSV = [(0.0, (150, 0.80, 0.30)), (0.35, (128, 0.66, 0.55)), (0.7, (108, 0.56, 0.78)), (1.0, (92, 0.45, 0.92))]
GLOW = (96, 0.28, 1.0)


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
    path = os.path.join(OUT, 'liquid_slime.png')
    if os.path.exists(path):
        print('kept', path)
        return
    with open(os.path.join(OUT, 'honey_key.png'), 'rb') as f:
        _, _, rows = decode(f.read())
    key = [tuple(p[:3]) for p in rows[0]]
    golds = [c for c in key if not pale(c)]
    low, high = min(map(lum, golds)), max(map(lum, golds))
    slime = [hsv(*GLOW) if pale(c) else ramp((lum(c) - low) / max(high - low, 1)) for c in key]
    write(path, slime)
    print(len(slime), 'slime colours')


if __name__ == '__main__':
    main()
