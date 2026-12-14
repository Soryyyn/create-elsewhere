"""Placeholder textures for Gloam, the dark matter from the End, in the Gloam palette (palettes/gloam.gpl):

- textures/block/gloam_still.png and gloam_flow.png (+ .mcmeta): vanilla's lava, every frame, its brightness smeared
  sideways into wide stripes and mapped onto Gloam's dark ramp; comets of streak colour fly across it, a pixel a frame with a
  fading tail, and come and go. The still texture's there-and-back frame order is baked into its frames, so the
  comets only fly forwards.
- textures/item/gloam_bucket.png: vanilla's lava bucket, the lava in it in Gloam's dark ramp by brightness, its
  brightest pixel a pink speck.

Reads the lava from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already there (it
may have been repainted) unless --force. Run: python3 -I tools/gloam_textures.py [--force] [--jar client.jar]"""
import argparse
import json
import os
import random
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from drone_textures import png  # noqa: E402
from png_read import decode  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures', 'block')
JAR = os.path.expanduser('~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar')
# palettes/gloam.gpl: the dark ramp, dark -> light, then the streaks
RAMP = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B]
# how much of the fluid each shade of the ramp covers: mostly the darkest two
SHARES = [0.40, 0.30, 0.14, 0.10, 0.06]
STREAKS = [0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B]
# comets: specks of streak colour that fly across the fluid, a pixel a frame, with a tail, and fade in and out.
# About this many are in sight in every 16x16 at a time.
COMETS = 1.5
# a comet lives this many frames, at random in between (it fades in for 2 and out for 2)
LIFE = (6, 11)
# how strong the tail behind the head is, pixel by pixel (the head is 1)
TAIL = (0.55, 0.25)
# the lava's brightness is smeared sideways over this many pixels (wrapping round the frame), so its round blobs
# become wide stripes
SMEAR = 7
DIRECTIONS = ((1, 1), (-1, 1), (1, -1), (-1, -1), (2, 1), (-2, 1), (1, 0), (-1, 0))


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
    """Every frame in Gloam's dark ramp: the lava's brightness, smeared sideways (SMEAR), picks a shade by rank
    (SHARES)."""
    w = len(frames[0])
    shade = [[[sum(luma(row[(x + d) % w]) for d in range(-(SMEAR // 2), SMEAR - SMEAR // 2)) / SMEAR
               for x in range(w)] for row in frame] for frame in frames]
    values = sorted(v for frame in shade for line in frame for v in line)
    n = len(values)
    cuts = [values[int(n * sum(SHARES[:i + 1])) - 1] for i in range(len(RAMP) - 1)]
    return [[[rgb(RAMP[sum(1 for cut in cuts if v > cut)]) + (frame[y][x][3],) for x, v in enumerate(line)]
             for y, line in enumerate(sframe)] for frame, sframe in zip(frames, shade)]


def comets(frames, seed):
    """Flies comets over the frames, looping: a comet born near the end carries on at the start."""
    rnd = random.Random(seed)
    count, w = len(frames), len(frames[0])
    average = (LIFE[0] + LIFE[1]) / 2
    for _ in range(max(1, round(COMETS * w * w / 256 * count / average))):
        born, life = rnd.randrange(count), rnd.randint(*LIFE)
        x, y = rnd.randrange(w), rnd.randrange(w)
        dx, dy = rnd.choice(DIRECTIONS)
        colour = rgb(rnd.choice(STREAKS))
        for age in range(life):
            frame = frames[(born + age) % count]
            fade = min(1.0, (age + 1) / 2, (life - age) / 2)
            hx, hy = x + dx * age, y + dy * age
            for back, strength in enumerate((1.0,) + TAIL):
                if back > age:
                    break
                px, py = (hx - dx * back) % w, (hy - dy * back) % w
                under = frame[py][px]
                frame[py][px] = mix(under[:3], colour, strength * fade) + (under[3],)


def ping_pong(frames, mcmeta):
    """Lava's still texture plays its frames there and back (an mcmeta frame list); comets must only fly forwards,
    so bake that order into the frames and play them straight."""
    order = json.loads(mcmeta)['animation'].get('frames')
    if not order:
        return frames, mcmeta
    baked = [[list(row) for row in frames[i]] for i in order]
    time = json.loads(mcmeta)['animation'].get('frametime', 1)
    return baked, json.dumps({'animation': {'frametime': time}}, indent=2).encode() + b'\n'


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


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--force', action='store_true')
    parser.add_argument('--jar', default=JAR)
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as jar:
        for seed, (lava, gloam) in enumerate((('lava_still', 'gloam_still'), ('lava_flow', 'gloam_flow'))):
            out = os.path.join(ROOT, gloam + '.png')
            if os.path.exists(out) and not args.force:
                print('kept', out)
                continue
            _, _, rows = decode(jar.read('assets/minecraft/textures/block/' + lava + '.png'))
            frames, mcmeta = ping_pong(frames_of(rows),
                                       jar.read('assets/minecraft/textures/block/' + lava + '.png.mcmeta'))
            frames = body(frames)
            comets(frames, seed)
            png(out, [row for frame in frames for row in frame])
            with open(out + '.mcmeta', 'wb') as f:
                f.write(mcmeta)
            print('wrote', out)
        out = os.path.join(ROOT, '..', 'item', 'gloam_bucket.png')
        if os.path.exists(out) and not args.force:
            print('kept', out)
        else:
            png(out, bucket(decode(jar.read('assets/minecraft/textures/item/lava_bucket.png'))[2]))
            print('wrote', out)


if __name__ == '__main__':
    main()
