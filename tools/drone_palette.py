"""The Wax Drone's coats: its own texture (textures/entity/wax_drone/wax_drone.png, tools/drone_textures.py) is
recoloured as the game loads (WaxDroneTextures), every colour in it swapped by what it paints (brass frame, wax belly,
iron key and claws, glass wings, lenses).
Writes textures/palettes/drone_key.png (the texture's colours, one row), drone_brass.png (the same: the brass coat is
the texture itself), drone_wax.png (the drone as hot wax, melting through a block), drone_nether.png (in the Nether, red
hot) and drone_end.png (in the End, purpur).

Run it after repainting the texture or changing the palettes here:
python3 -I tools/drone_palette.py [--preview out.png]
With --drones DIR, also writes the texture as the game recolours it (brass.png, wax.png, nether.png, end.png) to DIR,
for tools/entity_preview.py scenes. With --preview, also renders the drone in each coat on its model
(tools/entity_preview.py), a row each, from the front and the back. A colour the texture has that no role here names
stops it: add it to its role.
"""
import colorsys
import os
import struct
import sys
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_read import decode  # noqa: E402
import drone_textures as dt  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURES = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures')
PALETTES = os.path.join(TEXTURES, 'palettes')
TEXTURE = os.path.join(TEXTURES, 'entity', 'wax_drone', 'wax_drone.png')
MODEL = 'code:io.github.soryyyn.sticky.client.WaxDroneModel#createBodyLayer'


def rgb(colours):
    return [c[:3] for c in colours]


# The texture's colours by what they paint. Ramps go light to dark.
ROLES = {
    'brass': rgb(reversed(dt.D_BRASS)),
    'wax': rgb(reversed(dt.D_WAX)),
    'iron': rgb(reversed(dt.D_IRON)),
    'glass': rgb(reversed(dt.D_GLASS)),
    'lens': rgb([dt.D_LENS]),
    'glint': rgb([dt.D_GLINT]),
}


def hsv(h, s, v):
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360, s, v)
    return round(r * 255), round(g * 255), round(b * 255)


def ramp(points, t):
    """A colour along hue-shifted (t, (h, s, v)) points, t 0 light .. 1 dark; hue takes the short way round."""
    for (t0, a), (t1, b) in zip(points, points[1:]):
        if t <= t1:
            k = (t - t0) / (t1 - t0) if t1 > t0 else 0
            dh = (b[0] - a[0] + 180) % 360 - 180
            return hsv(a[0] + dh * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k)
    return hsv(*points[-1][1])


# The drone as hot wax (palettes/molten_wax.gpl): all of it cream, the brass a little deeper than the belly, no dark
# left; light shades lean yellow, dark ones orange.
WAX = {
    'brass': [(0, (48, .16, .98)), (.5, (45, .34, .93)), (1, (36, .46, .76))],
    'wax': [(0, (46, .10, .98)), (1, (42, .30, .90))],
    'iron': [(0, (44, .30, .88)), (1, (34, .46, .70))],
    'glass': [(0, (48, .10, 1)), (1, (44, .20, .98))],
    'lens': [(0, (30, .55, .52))],
    'glint': [(0, (50, .14, 1))],
}

# The drone in the Nether: brass glowing red hot, the wax belly lit orange, iron gone to nether brick, a lens glint
# like an ember. Highlights lean orange, shadows deep crimson.
NETHER = {
    'brass': [(0, (16, .70, 1)), (.35, (6, .82, .96)), (.7, (358, .88, .80)), (1, (348, .92, .60))],
    'wax': [(0, (34, .55, 1)), (1, (16, .78, .94))],
    'iron': [(0, (356, .42, .46)), (.5, (348, .56, .28)), (1, (340, .64, .12))],
    'glass': [(0, (14, .10, 1)), (1, (6, .20, .94))],
    'lens': [(0, (338, .60, .09))],
    'glint': [(0, (36, .70, 1))],
}

# The drone in the End: purpur and chorus. Light shades lean pink, dark ones blue; the iron deep indigo like obsidian,
# a lens glint the teal of an ender pearl.
END = {
    'brass': [(0, (296, .22, 1)), (.35, (286, .40, .90)), (.7, (274, .52, .74)), (1, (260, .60, .54))],
    'wax': [(0, (300, .10, 1)), (1, (286, .30, .92))],
    'iron': [(0, (256, .28, .50)), (.5, (248, .40, .30)), (1, (240, .52, .12))],
    'glass': [(0, (276, .07, 1)), (1, (266, .15, .95))],
    'lens': [(0, (240, .50, .09))],
    'glint': [(0, (172, .58, .92))],
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def key():
    return [c for colours in ROLES.values() for c in colours]


def palette(ramps):
    """The colour each key colour becomes, by {@code ramps}; None: as it is."""
    if ramps is None:
        return key()
    out = []
    for role, colours in ROLES.items():
        hi, lo = max(map(lum, colours)), min(map(lum, colours))
        for c in colours:
            t = (hi - lum(c)) / (hi - lo) if hi > lo else 0
            out.append(ramp(ramps[role], t))
    return out


def png_bytes(rows):
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(data)


COATS = {'brass': None, 'wax': WAX, 'nether': NETHER, 'end': END}


def drone_files(texture, folder):
    """Writes the drone in each coat to {@code folder}: their paths."""
    paths = []
    for name, ramps in COATS.items():
        mapping = dict(zip(key(), palette(ramps)))
        path = os.path.join(folder, name + '.png')
        write(path, png_bytes([[(mapping.get(px[:3], px[:3]) + (px[3],)) if px[3] else px for px in row]
                               for row in texture]))
        paths.append(path)
    return paths


def main():
    with open(TEXTURE, 'rb') as f:
        texture = [[tuple(p) for p in row] for row in decode(f.read())[2]]
    used = {px[:3] for row in texture for px in row if px[3]}
    missing = used - set(key())
    assert not missing, f'drone colours without a role (repainted?): {sorted(missing)}'
    for name, ramps in COATS.items():
        write(os.path.join(PALETTES, f'drone_{name}.png'), png_bytes([[c + (255,) for c in palette(ramps)]]))
    write(os.path.join(PALETTES, 'drone_key.png'), png_bytes([[c + (255,) for c in key()]]))
    if '--drones' in sys.argv:
        drone_files(texture, sys.argv[sys.argv.index('--drones') + 1])
    if '--preview' in sys.argv:
        import subprocess
        import tempfile
        with tempfile.TemporaryDirectory() as folder:
            drones = [f'{MODEL}={path}' for path in drone_files(texture, folder)]
            subprocess.run([sys.executable, '-I', os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                                               'entity_preview.py'),
                            sys.argv[sys.argv.index('--preview') + 1], *drones, '--size', '230'], check=True)


if __name__ == '__main__':
    main()
