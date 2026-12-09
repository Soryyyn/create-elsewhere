"""The Heat Pipe is Create's copper fluid pipe recoloured to iron as the game loads (paletted_permutations of
create:block/pipes and create:block/pipes_connected, in assets/minecraft/atlases). No texture of Create ships with the
mod: this reads the pipe textures from the Create jar in the Gradle cache and writes, to textures/palettes/:

- heat_pipe_key.png: every colour of the two copper pipe textures;
- heat_iron.png: cold iron, dark grey-blue, dark inside its open ends, rust-stained along its seams;
- heat_iron_hot.png: heated: dark red at the tube's edges and seams going a soft orange to its middle, as
  strong as the superheated colours;
- heat_iron_superheated.png: superheated, iron's last temper colours: purple in the shadows going blue where bright.

Each colour takes the ramp's colour at its brightness among the copper colours. Hue-shifted as the other palettes:
the cool iron leans blue as it darkens, the glow red. A palette already there is kept (it may
have been repainted); delete it to write it again.
Run: python3 -I tools/heat_pipe_palette.py
"""
import glob
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402
from wax_palette import OUT, lum, write  # noqa: E402

PROPERTIES = os.path.join(os.path.dirname(__file__), '..', 'gradle.properties')
TEXTURES = ['assets/create/textures/block/pipes.png', 'assets/create/textures/block/pipes_connected.png']
# (brightness among the copper colours 0..1, colour). The darkest copper (up to OPENING) is the inside of an open end
# and its rim; the next shade (SEAM) the seams and edges of the tube, where cold iron rusts.
OPENING, SEAM = 0.33, 0.38
RAMPS = {
    'heat_iron': [(0.0, 0x12141C), (OPENING, 0x2C323E), (SEAM, 0x4C403C), (0.44, 0x363C4C), (0.71, 0x6C7486),
                  (1.0, 0xA4ABB8)],
    'heat_iron_hot': [(0.0, 0x18080A), (OPENING, 0x341619), (SEAM, 0x38181C), (0.44, 0x622429), (0.55, 0x763534),
                      (0.65, 0x8E4E46), (0.71, 0x98574A), (1.0, 0xCCA88C)],
    'heat_iron_superheated': [(0.0, 0x0E0818), (SEAM, 0x241838), (0.44, 0x3A2462), (0.55, 0x4A3476),
                              (0.65, 0x46488E), (0.71, 0x4A5498), (1.0, 0x8C9ACC)],
}
# the pipe's black (inside a dark end) stays nearly black
BLACK = {'heat_iron': 0x0A0A0E, 'heat_iron_hot': 0x080202, 'heat_iron_superheated': 0x06040C}


def create_jar():
    version = None
    with open(PROPERTIES) as f:
        for line in f:
            if line.startswith('create_fly_version'):
                version = line.split('=', 1)[1].strip()
    jars = [p for p in glob.glob(os.path.expanduser(
        f'~/.gradle/caches/modules-2/files-2.1/maven.modrinth/create-fly/{version}/*/create-fly-{version}.jar'))]
    if not jars:
        sys.exit(f'no create-fly {version} jar in the Gradle cache: build once first')
    return jars[0]


def rgb(value):
    return (value >> 16) & 255, (value >> 8) & 255, value & 255


def at(ramp, t):
    t = min(max(t, 0.0), 1.0)
    for (t0, c0), (t1, c1) in zip(ramp, ramp[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0) if t1 > t0 else 0
            return tuple(round(a + (b - a) * f) for a, b in zip(rgb(c0), rgb(c1)))
    return rgb(ramp[-1][1])


def main():
    with zipfile.ZipFile(create_jar()) as jar:
        key = []
        for texture in TEXTURES:
            _, _, rows = decode(jar.read(texture))
            for row in rows:
                for p in row:
                    if p[3] > 0 and p[:3] not in key:
                        key.append(p[:3])
    key.sort(key=lum)
    copper = [c for c in key if c != (0, 0, 0)]
    low, high = lum(copper[0]), lum(copper[-1])
    path = os.path.join(OUT, 'heat_pipe_key.png')
    if os.path.exists(path):
        print('kept', path)
    else:
        write(path, key)
        print(len(key), 'key colours')
    for name, ramp in RAMPS.items():
        path = os.path.join(OUT, name + '.png')
        if os.path.exists(path):
            print('kept', path)
            continue
        write(path, [rgb(BLACK[name]) if c == (0, 0, 0) else at(ramp, (lum(c) - low) / (high - low)) for c in key])
        print('wrote', name)


if __name__ == '__main__':
    main()
