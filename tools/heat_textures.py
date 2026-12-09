"""Writes the placeholder textures of the Heat Pipe (step 5): the pipe cold, hot and superheated, the plate it grows
under a basin or boiler, and the Incomplete Heat Pipe. Plain shapes to be replaced by real art. Files already there are
never written over: they may have been repainted.
Run: python3 -I tools/heat_textures.py

The pipe's texture is a plus: the models use it at their own place in the block (no uv set), so the horizontal band
(rows 5-10) is a pipe seen from the side lengthwise, the vertical band (columns 5-10) one seen from above, and the
middle the joint. Copper shades lean red as they darken and yellow as they brighten; hot, a glowing seam runs along it,
orange, or cyan when superheated (soul fire).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from apiary_textures import hexc  # noqa: E402
from harvest_textures import CLEAR, write_new  # noqa: E402

COPPER = [hexc(0x5E2618), hexc(0x8E4226), hexc(0xBC6636), hexc(0xDC9152), hexc(0xF2BE84)]
JOINT = [hexc(0x4A1E14), hexc(0x7A3820), hexc(0xA85A30)]
HOT = [hexc(0x8A1C0C), hexc(0xE0541A), hexc(0xFFB040)]
SOUL = [hexc(0x0E4660), hexc(0x2AB4D8), hexc(0xA8F4FF)]
# across the pipe, edge to edge
ACROSS = [0, 2, 4, 3, 2, 0]


def pipe(glow=None):
    rows = [[CLEAR] * 16 for _ in range(16)]
    for a in range(16):
        for i in range(6):
            c = COPPER[ACROSS[i]]
            if glow and i in (2, 3):
                c = glow[2] if i == 2 else glow[1]
            # bands every 5 px along the pipe, as the seams of the wound sheet
            if a % 5 == 4 and i not in (0, 5):
                c = COPPER[1] if not glow else glow[0]
            rows[5 + i][a] = c
            rows[a][5 + i] = c
    # the joint: a darker collar with a rim
    for y in range(5, 11):
        for x in range(5, 11):
            edge = x in (5, 10) or y in (5, 10)
            rows[y][x] = JOINT[0] if edge else JOINT[2] if (x + y) % 2 else JOINT[1]
    if glow:
        for x, y in ((7, 7), (8, 8), (7, 8), (8, 7)):
            rows[y][x] = glow[1]
    return rows


def plate(glow=None):
    """A copper plate seen from above: a dark rim, ribs a basin rests on; its last two rows are the rim's side."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if y >= 14:
                c = COPPER[1] if y == 14 else COPPER[0]
            elif x in (0, 15) or y in (0, 13):
                c = COPPER[0]
            elif x % 4 == 2 or y % 4 == 2:
                c = (glow[1] if glow else COPPER[3]) if (x % 4 == 2 and y % 4 == 2) else (
                    glow[0] if glow else COPPER[2])
            else:
                c = COPPER[2] if (x + y) % 3 else COPPER[1]
            row.append(c)
        rows.append(row)
    return rows


def incomplete():
    """A copper sheet rolled up the diagonal, its seam still open."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for t in range(2, 14):
        for w in range(-2, 3):
            x, y = t + w, 15 - t + w
            if 0 <= x < 16 and 0 <= y < 16:
                rows[y][x] = COPPER[[0, 2, 4, 3, 1][w + 2]]
        x, y = t + 2, 15 - t - 2
        if 0 <= x < 16 and 0 <= y < 16 and t % 3:
            rows[y][x] = CLEAR
    return rows


def main():
    write_new('block/heat_pipe', pipe())
    write_new('block/heat_pipe_hot', pipe(HOT))
    write_new('block/heat_pipe_superheated', pipe(SOUL))
    write_new('block/heat_pipe_plate', plate())
    write_new('block/heat_pipe_plate_hot', plate(HOT))
    write_new('block/heat_pipe_plate_superheated', plate(SOUL))
    write_new('item/incomplete_heat_pipe', incomplete())


if __name__ == '__main__':
    main()
