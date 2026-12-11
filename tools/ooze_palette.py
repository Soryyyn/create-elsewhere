"""Mysterious Ooze is Create's honey recoloured as the game loads, like Molten Wax (see wax_palette.py). This writes
textures/palettes/mysterious_ooze.png, the ooze colour for each key colour of honey_key.png, from the mod's ooze
palette (palettes/ooze.gpl) by brightness; honey's whitish highlights take its palest green. Cool shades, so the deep
ones lean blue."""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402
from wax_palette import OUT, lum, pale, write  # noqa: E402

# dark -> light (palettes/ooze.gpl)
OOZE = [(0x2B, 0x6A, 0x4A), (0x43, 0x89, 0x50), (0x5B, 0xA7, 0x55), (0x69, 0xB6, 0x6B), (0x76, 0xC4, 0x81),
        (0xA7, 0xDA, 0xB6)]
HIGHLIGHT = (0xC5, 0xEC, 0xD9)


def ramp(t):
    t = min(max(t, 0.0), 1.0) * (len(OOZE) - 1)
    i = min(int(t), len(OOZE) - 2)
    f = t - i
    return tuple(round(a + (b - a) * f) for a, b in zip(OOZE[i], OOZE[i + 1]))


def main():
    with open(os.path.join(OUT, 'honey_key.png'), 'rb') as f:
        _, _, rows = decode(f.read())
    key = [tuple(p[:3]) for p in rows[0]]
    golds = [c for c in key if not pale(c)]
    low, high = min(map(lum, golds)), max(map(lum, golds))
    ooze = [HIGHLIGHT if pale(c) else ramp((lum(c) - low) / max(high - low, 1)) for c in key]
    write(os.path.join(OUT, 'mysterious_ooze.png'), ooze)
    print(len(ooze), 'ooze colours')


if __name__ == '__main__':
    main()
