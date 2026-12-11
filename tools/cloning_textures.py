"""Placeholder textures for cloning, in the ooze palette (palettes/ooze.gpl):

- textures/block/cloning_chamber.png: a spawner-like cage (cut out between the bars, so the growing copy shows) in
  a brass frame.
- textures/entity/ooze_copy.png: the see-through ooze an ooze copy is drawn in, wrapped round any mob's model.

It skips a texture that is already there (it may have been repainted). Run: python3 -I tools/cloning_textures.py"""
import os
import random
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from hive_textures import BRASS, hexc, png  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_sticky', 'textures')
# dark -> light (palettes/ooze.gpl)
OOZE = [0x2B6A4A, 0x438950, 0x5BA755, 0x69B66B, 0x76C481, 0xA7DAB6, 0xC5ECD9]
CLEAR = (0, 0, 0, 0)
BAR = [hexc(0x2C2F3A), hexc(0x4F5563), hexc(0x7D8490)]


def chamber():
    img = [[CLEAR] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                img[y][x] = BRASS[0] if x == 15 or y == 15 else BRASS[1]
            elif edge == 1:
                img[y][x] = BRASS[3] if x == 1 or y == 1 else BRASS[2]
            elif x in (5, 10) or y in (5, 10):
                # the bars, with an ooze-green glint where they cross
                cross = x in (5, 10) and y in (5, 10)
                img[y][x] = hexc(OOZE[5]) if cross else BAR[2] if x < 8 and y < 8 else BAR[1]
    return img


def ooze_copy(size=64):
    rnd = random.Random(7)
    img = [[CLEAR] * size for _ in range(size)]
    for y in range(size):
        for x in range(size):
            shade = 2 + (rnd.random() < 0.35) + (rnd.random() < 0.15) - (rnd.random() < 0.2)
            img[y][x] = hexc(OOZE[shade], 175)
    # bubbles: a light ring with a bright glint
    for _ in range(40):
        cx, cy, r = rnd.randrange(size), rnd.randrange(size), rnd.choice((1, 1, 2))
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if 0 <= x < size and 0 <= y < size and abs(x - cx) + abs(y - cy) <= r:
                    img[y][x] = hexc(OOZE[5], 200)
        if 0 <= cx - r // 2 < size and 0 <= cy - r // 2 < size:
            img[cy - r // 2][cx - r // 2] = hexc(OOZE[6], 230)
    return img


def main():
    for path, make in ((os.path.join(ROOT, 'block', 'cloning_chamber.png'), chamber),
                       (os.path.join(ROOT, 'entity', 'ooze_copy.png'), ooze_copy)):
        if os.path.exists(path):
            print('kept', path)
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        png(path, make())
        print('wrote', path)


if __name__ == '__main__':
    main()
