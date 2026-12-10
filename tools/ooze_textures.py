"""Placeholder textures for the Ooze Clutch, in the ooze palette (palettes/ooze.gpl). Its side, where Create's clutch
has its red band, gets a glass window that shows how full of ooze it is: textures/block/ooze_clutch/side_<doses>.png
for 1 to 5 doses (the window a fifth fuller per dose). The rest is drawn like an encased shaft's side: an andesite
frame round a wooden middle. Warm shades lean red as they darken, cool ones blue.

It skips a texture that is already there (it may have been repainted). Run: python3 -I tools/ooze_textures.py"""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from hive_textures import hexc, png  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                   'create_sticky', 'textures', 'block', 'ooze_clutch')

# dark -> light (palettes/ooze.gpl)
OOZE = [hexc(c) for c in (0x2B6A4A, 0x438950, 0x5BA755, 0x69B66B, 0x76C481, 0xA7DAB6, 0xC5ECD9)]
FRAME = [hexc(0x3E4447), hexc(0x6C7271), hexc(0x9A9F99), hexc(0xC4C8C0)]
WOOD = [hexc(0x4A2A18), hexc(0x6B4127), hexc(0x8A5A36), hexc(0xA87447)]
GLASS = [hexc(0x1C2A2C), hexc(0x2A3D3E)]
# the window: columns 2-13, rows 6-9, inside a dark rim
LEFT, RIGHT, TOP, BOTTOM = 2, 13, 6, 9


def side(doses):
    img = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if x < 2 or x > 13:
                # the andesite frame, lit from the top left
                edge = x in (0, 15)
                img[y][x] = FRAME[0] if edge else FRAME[3] if (x == 1 and y < 15) else FRAME[1] if x == 14 else FRAME[2]
            else:
                # the wooden middle: planks running along the shaft, a groove every 4 px
                img[y][x] = WOOD[1] if (x - 2) % 4 == 3 else WOOD[2] if (y + x) % 7 else WOOD[3]
    for x in range(1, 15):
        img[0][x] = FRAME[3]
        img[15][x] = FRAME[0]
    # the window, in a dark rim
    for x in range(LEFT - 1, RIGHT + 2):
        img[TOP - 1][x] = FRAME[0]
        img[BOTTOM + 1][x] = FRAME[1]
    width = RIGHT - LEFT + 1
    filled = round(width * doses / 5)
    for y in range(TOP, BOTTOM + 1):
        img[y][LEFT - 1] = FRAME[0]
        img[y][RIGHT + 1] = FRAME[1]
        for x in range(LEFT, RIGHT + 1):
            if x - LEFT < filled:
                level = 5 if y == TOP else 4 if y == TOP + 1 else 3 if y == TOP + 2 else 1
                img[y][x] = OOZE[level]
            else:
                img[y][x] = GLASS[1] if y == TOP else GLASS[0]
        # the ooze's front edge bulges a little
        if 0 < filled < width:
            img[y][LEFT + filled - 1] = OOZE[6] if y == TOP else OOZE[5] if y < BOTTOM else OOZE[2]
    # a glint on the glass over the empty part
    if filled < width - 1:
        img[TOP][RIGHT] = GLASS[1]
        img[TOP + 1][RIGHT - 1] = hexc(0x5E7774)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    for doses in range(1, 6):
        path = os.path.join(OUT, f'side_{doses}.png')
        if os.path.exists(path):
            print('kept', path)
            continue
        png(path, side(doses))
        print('wrote', path)


if __name__ == '__main__':
    main()
