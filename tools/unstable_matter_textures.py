"""Placeholder textures for Unstable Matter, the dark matter from the End, in the Unstable Matter palette (palettes/unstable_matter.gpl):

- textures/block/unstable_matter_still.png and unstable_matter_flow.png, each with variants _1.png to _7.png (+ .mcmeta): vanilla's lava, every frame, its brightness smeared
  sideways into wide stripes and mapped onto Unstable Matter's dark ramp, played slowly and blended from frame to frame; single
  pixels of streak colour fade in and out, carried along by the flow in the flowing ones. The variants differ only in
  their specks: blocks next to each other show different ones (UnstableMatterFluidRenderHandler), and the specks start spread
  evenly over the loop. Lava's there-and-back frame order is baked into the still frames, and the flowing ones hold its
  loop twice, so the specks come up less often.
- textures/block/unstable_matter_block.png (+ .mcmeta): the Block of Unstable Matter, one frame of the still fluid in its darkest shades that
  doesn't move, with specks of streak colour that fade in and out like stars.
- textures/item/bucket_of_unstable_matter.png: vanilla's lava bucket, the lava and its glow on the iron in Unstable Matter's violets, with two
  specks.
- textures/item/stabilized_matter.png: a lumpy clot with one glowing edge and two specks, put on a 16x16 grid
  from a picture the user generated.

Reads the lava from the 26.3 client jar in the Gradle cache (or --jar). It skips a texture that is already there (it
may have been repainted) unless --force. Run: python3 -I tools/unstable_matter_textures.py [--force] [--jar client.jar]"""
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
# palettes/unstable_matter.gpl: the dark ramp, dark -> light, then the streaks
RAMP = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B]
# how much of the fluid each shade of the ramp covers: mostly the darkest two
SHARES = [0.40, 0.30, 0.14, 0.10, 0.06]
STREAKS = [0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B]
VARIANTS = 8
TILES = ((0, 0), (16, 16), (16, 0), (0, 16))
TICKS_PER_FRAME = 6
STAR_FRAMES, STARS = 40, 9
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
    """Every frame in Unstable Matter's dark ramp: the lava's brightness, smeared sideways (SMEAR), picks a shade by its rank in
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


LAVA_TO_UNSTABLE_MATTER = {0x7F3E2C: RAMP[0], 0xCC4628: RAMP[2], 0xE38C3F: RAMP[4], 0xE4D25C: 0x3D2482, 0x9F7F78: 0x52309E,
                 0xB68C7B: 0x6A48C4}
BUCKET_SPECKS = {(9, 3): STREAKS[0], (5, 4): STREAKS[2]}


def bucket(rows):
    """The lava bucket with Unstable Matter in it: its lava in Unstable Matter's violets, two pixels of it specks of streak colour."""
    def colour(x, y, px):
        new = BUCKET_SPECKS.get((x, y), LAVA_TO_UNSTABLE_MATTER.get(px[0] << 16 | px[1] << 8 | px[2]))
        return px if new is None else rgb(new) + (px[3],)
    return [[colour(x, y, px) for x, px in enumerate(row)] for y, row in enumerate(rows)]


CLUMP = ('........ra......',
         '.......agca.....',
         '......affaa.....',
         '....rredbaa.....',
         '...rpecaaafraa..',
         '...rdpfaaebeda..',
         '...accogcaaaca..',
         '....abfdecabbbr.',
         '...aaabddcaacnga',
         '..rfebaaaabaffba',
         '.afgfcaaeggabra.',
         '.adaacaeaafdr...',
         '.aaaaaebaaafr...',
         '..acbaaaaabta...',
         '...rra.acfca....',
         '........rrr.....')
CLUMP_COLOURS = {'a': RAMP[0], 'r': RAMP[2], 'b': RAMP[3], 'c': RAMP[4], 'd': 0x341E6F, 'e': 0x3D2482, 'f': 0x52309E,
                 'g': 0x6A48C4, 'p': STREAKS[0], 'n': STREAKS[1], 't': STREAKS[2], 'o': STREAKS[3]}


def coagulated():
    """A lumpy clot of Unstable Matter with one glowing edge and two specks."""
    return [[(0, 0, 0, 0) if key == '.' else rgb(CLUMP_COLOURS[key]) + (255,) for key in row]
            for row in CLUMP]


def starfield(still):
    """The Block of Unstable Matter: Unstable Matter that stands still, darker than the fluid, with stars that come and go."""
    darker = {rgb(shade): rgb(RAMP[max(0, i - 1)]) for i, shade in enumerate(RAMP)}
    frames = [[[darker[px[:3]] + (255,) for px in row] for row in still[0]] for _ in range(STAR_FRAMES)]
    specks([(frames, 0, 0)] * STARS, 7, (16, 30), 0)
    return frames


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
        names = [name + (f'_{n}' if n else '') for name in ('unstable_matter_still', 'unstable_matter_flow') for n in range(VARIANTS)]
        names.append('unstable_matter_block')
        for name, frames in zip(names, stills + flows + [starfield(still)]):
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
        for name, rows in (('bucket_of_unstable_matter', bucket_rows), ('stabilized_matter', coagulated())):
            out = os.path.join(ROOT, '..', 'item', name + '.png')
            if os.path.exists(out) and not args.force:
                print('kept', out)
                continue
            png(out, rows)
            print('wrote', out)


if __name__ == '__main__':
    main()
