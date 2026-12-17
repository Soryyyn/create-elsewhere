"""Placeholder textures for Gloam, the dark matter from the End, in the Gloam palette (palettes/gloam.gpl):

- textures/block/gloam_still.png and gloam_flow.png, each with variants _1.png to _7.png (+ .mcmeta): vanilla's lava, every frame, its brightness smeared
  sideways into wide stripes and mapped onto Gloam's dark ramp, played slowly and blended from frame to frame; single
  pixels of streak colour fade in and out, carried along by the flow in the flowing ones. The variants differ only in
  their specks: blocks next to each other show different ones (GloamFluidRenderHandler), and the specks start spread
  evenly over the loop. Lava's there-and-back frame order is baked into the still frames, and the flowing ones hold its
  loop twice, so the specks come up less often.
- textures/item/bucket_of_gloam.png: vanilla's lava bucket, the lava in it in Gloam's dark ramp by brightness, its
  brightest pixel a pink speck.
- textures/item/coagulated_gloam.png: four uneven cubes in Gloam's ramp and three lighter violets, with specks.

Reads the lava from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already there (it
may have been repainted) unless --force. Run: python3 -I tools/gloam_textures.py [--force] [--jar client.jar]"""
import argparse
import json
import math
import os
import random
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_write import png  # noqa: E402
from png_read import decode  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures', 'block')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
# palettes/gloam.gpl: the dark ramp, dark -> light, then the streaks
RAMP = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B]
# how much of the fluid each shade of the ramp covers: mostly the darkest two
SHARES = [0.40, 0.30, 0.14, 0.10, 0.06]
STREAKS = [0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B]
VARIANTS = 8
TILES = ((0, 0), (16, 16), (16, 0), (0, 16))
TICKS_PER_FRAME = 6
# the lava's brightness is smeared sideways over this many pixels (wrapping round the frame), so its round blobs
# become wide stripes
SMEAR = 7


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def luma(px):
    r, g, b, _ = px
    return 0.299 * r + 0.587 * g + 0.114 * b


def mix(a, b, t):
    """a blended towards b by t (0..1)."""
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def frames_of(rows):
    w = len(rows[0])
    return [rows[top:top + w] for top in range(0, len(rows), w)]  # frames are square, stacked


def body(frames):
    """Every frame in Gloam's dark ramp: the lava's brightness, smeared sideways (SMEAR), picks a shade by its rank in
    the frame (SHARES), so every frame is as dark as the next: lava itself pulses."""
    return [shaded(frame) for frame in frames]


def shaded(frame):
    w = len(frame)
    smeared = [[sum(luma(row[(x + d) % w]) for d in range(-(SMEAR // 2), SMEAR - SMEAR // 2)) / SMEAR
                for x in range(w)] for row in frame]
    values = sorted(v for line in smeared for v in line)
    cuts = [values[int(len(values) * sum(SHARES[:i + 1])) - 1] for i in range(len(RAMP) - 1)]
    return [[rgb(RAMP[sum(1 for cut in cuts if v > cut)]) + (frame[y][x][3],) for x, v in enumerate(line)]
            for y, line in enumerate(smeared)]


def specks(spots, seed, life, flow):
    """Puts a speck on every spot (its frames, the left and top of a 16x16 tile in them). Each fades in and out over
    {@code life} (from, to) frames, moving {@code flow} pixels down a frame. They loop, and start in the spots' order,
    spread evenly over the loop."""
    rnd = random.Random(seed)
    for number, (frames, left, top) in enumerate(spots):
        count, w = len(frames), len(frames[0])
        born, lives = number * count // len(spots), rnd.randint(*life)
        x, y = left + rnd.randrange(16), top + rnd.randrange(16)
        colour = rgb(rnd.choice(STREAKS))
        for age in range(lives):
            row = frames[(born + age) % count][(y + flow * age) % w]
            row[x] = mix(row[x][:3], colour, math.sin(math.pi * (age + 1) / (lives + 1))) + (row[x][3],)


def ping_pong(frames, mcmeta):
    """Lava's still texture plays its frames there and back (an mcmeta frame list), which would show every speck twice:
    bake that order into the frames and play them straight."""
    order = json.loads(mcmeta)['animation'].get('frames')
    return [[list(row) for row in frames[i]] for i in order] if order else frames


def variants(frames):
    return [[[list(row) for row in frame] for frame in frames] for _ in range(VARIANTS)]


def lava_body(jar, name):
    texture = 'assets/minecraft/textures/block/' + name + '.png'
    return body(ping_pong(frames_of(decode(jar.read(texture))[2]), jar.read(texture + '.mcmeta')))


def bucket(rows):
    """The lava bucket with Gloam in it: its lava (the saturated pixels; the iron is grey) in the ramp by
    brightness, the brightest a streak colour."""
    def lava(px):
        r, g, b, a = px
        return a > 0 and max(r, g, b) - min(r, g, b) > 60
    shades = sorted(luma(px) for row in rows for px in row if lava(px))
    cuts = [shades[int(len(shades) * sum(SHARES[:i + 1])) - 1] for i in range(len(RAMP) - 1)]
    top = shades[-1]
    return [[(rgb(STREAKS[0]) if luma(px) >= top else rgb(RAMP[sum(1 for cut in cuts if luma(px) > cut)])) + (px[3],)
             if lava(px) else px for px in row] for row in rows]


BIG_CUBE = ('...tt...',
            '.tttttt.',
            'etttttte',
            'leettter',
            'lllererr',
            'llllrrrr',
            'llllrrrr',
            '.lllrrr.',
            '...lr...')
TURNED_CUBE = ('.ttttt',
               'tttttr',
               'eeeerr',
               'llllrr',
               'llllrr',
               'llllr.')
TILTED_CUBE = ('..tt.',
               'ettte',
               'lleer',
               'lllrr',
               '.lrr.')
CRUMB = ('.tt.',
         'ette',
         'llrr',
         '.lr.')
SHAPE_LEFT_TOP_LIGHTNESS = ((BIG_CUBE, 0, 3, 1), (TURNED_CUBE, 9, 8, 0), (TILTED_CUBE, 9, 4, 2), (CRUMB, 5, 11, 2))


def coagulated():
    """A few uneven cubes of Gloam, lying about, each with a pixel of streak colour."""
    shades = [RAMP[0], RAMP[2], RAMP[3], RAMP[4], 0x45206E, 0x52309E, 0x6A48C4]
    right, left_side, top_side, edge = 0, 1, 3, 4
    tone = {'r': right, 'l': left_side, 't': top_side, 'e': edge}
    out = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    for (shape, left, top, light), streak in zip(SHAPE_LEFT_TOP_LIGHTNESS, STREAKS):
        for y, row in enumerate(shape):
            for x, kind in enumerate(row):
                if kind != '.':
                    out[top + y][left + x] = rgb(shades[tone[kind] + light]) + (255,)
        out[top + 1][left + 2] = rgb(streak) + (255,)
    return out


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as jar:
        still = lava_body(jar, 'lava_still')
        stills = variants(still)
        spots = [(frames, 0, 0) for frames in stills for _ in range(3)]
        random.Random(0).shuffle(spots)
        specks(spots, 0, (12, 20), 0)
        flows = variants(lava_body(jar, 'lava_flow') * 2)
        specks([(frames, *tile) for tile in TILES * 2 for frames in flows], 1, (8, 14), 1)
        names = [name + (f'_{n}' if n else '') for name in ('gloam_still', 'gloam_flow') for n in range(VARIANTS)]
        for name, frames in zip(names, stills + flows):
            out = os.path.join(ROOT, name + '.png')
            if os.path.exists(out) and not args.force:
                print('kept', out)
                continue
            png(out, [row for frame in frames for row in frame])
            with open(out + '.mcmeta', 'w') as f:
                json.dump({'animation': {'frametime': TICKS_PER_FRAME, 'interpolate': True}}, f, indent=2)
                f.write('\n')
            print('wrote', out)
        bucket_rows = bucket(decode(jar.read('assets/minecraft/textures/item/lava_bucket.png'))[2])
        for name, rows in (('bucket_of_gloam', bucket_rows), ('coagulated_gloam', coagulated())):
            out = os.path.join(ROOT, '..', 'item', name + '.png')
            if os.path.exists(out) and not args.force:
                print('kept', out)
                continue
            png(out, rows)
            print('wrote', out)


if __name__ == '__main__':
    main()
