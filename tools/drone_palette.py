"""The Wax Drone's palette: the vanilla bee's textures are recoloured as the game loads (WaxDroneTextures),
every vanilla colour swapped for a brass or andesite one, so the Wax Drone is the vanilla bee in other colours.
Writes textures/palettes/drone_key.png (the vanilla colours, one row), drone_brass.png (the colour each becomes),
drone_wax.png (the drone as wax: melting through a block, going in and out of a port), drone_nether.png and drone_end.png
(the drone in the Nether, red hot, and in the End, purpur).

Run it after a Minecraft update, or after changing the palette here:
python3 -I tools/drone_palette.py [--preview out.png]
With --drones DIR, also writes the drone's textures as the game recolours them (vanilla.png, mechanical.png, wax.png,
nether.png, end.png) to DIR, for tools/entity_preview.py scenes. With --preview, also renders the vanilla bee, the Wax Drone and the Wax Drone as wax, in the Nether and
in the End on the game's bee model (tools/entity_preview.py), a row each, from the front and the back.
It reads the vanilla bee textures from the Minecraft jar in the Gradle cache; only colours are written, never Mojang's
textures.
"""
import colorsys
import glob
import os
import struct
import sys
import zipfile
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_read import decode  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PALETTES = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures', 'palettes')
MINECRAFT = sorted(glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/*/minecraft-client.jar')))[-1]
TEXTURES = ['bee', 'bee_nectar', 'bee_angry', 'bee_angry_nectar',
            'bee_baby', 'bee_nectar_baby', 'bee_angry_baby', 'bee_angry_nectar_baby']

# The vanilla colours by what they paint. Ramps go light to dark.
ROLES = {
    'fur': [(254, 214, 104), (237, 195, 67), (228, 174, 59), (208, 142, 72), (197, 130, 60), (171, 103, 32),
            (150, 83, 36)],
    'band': [(165, 72, 22), (147, 66, 21), (116, 52, 16), (96, 51, 38), (95, 50, 37), (90, 36, 11), (85, 46, 34),
             (68, 37, 28), (67, 36, 27), (52, 25, 17), (22, 16, 14)],
    'pollen': [(255, 240, 230), (255, 220, 196), (248, 208, 181), (235, 202, 165), (217, 181, 141), (170, 134, 98)],
    'wing': [(247, 253, 253), (241, 242, 224)],
    'outline': [(48, 43, 55)],
    'eye': [(30, 30, 40)],
    'shine': [(124, 201, 209)],
    'angry': [(228, 0, 24), (171, 13, 30)],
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


# Brass fur (highlights lean yellow, shadows red), andesite bands (darks lean blue), glassy wings, a lens glint for an
# eye. A ramp per role, light to dark.
MECHANICAL = {
    'fur': [(0, (52, .42, 1)), (.35, (44, .62, .93)), (.7, (34, .72, .78)), (1, (22, .78, .58))],
    'band': [(0, (210, .06, .66)), (.4, (214, .09, .48)), (.75, (220, .13, .32)), (1, (228, .18, .14))],
    'pollen': [(0, (48, .22, 1)), (1, (38, .55, .88))],
    'wing': [(0, (190, .05, 1)), (1, (198, .12, .92))],
    'outline': [(0, (228, .22, .17))],
    'eye': [(0, (230, .25, .10))],
    'shine': [(0, (188, .55, .95))],
    'angry': [(0, (8, .90, .95)), (1, (356, .88, .72))],
}


# The drone as hot wax (palettes/molten_wax.gpl): all of it cream, nothing of the brass's gold or the andesite's grey
# left, and no dark browns: its darkest parts are still wax with light shining through. Light shades lean yellow, dark
# ones orange.
WAX = {
    'fur': [(0, (50, .12, 1)), (.35, (47, .22, .98)), (.7, (44, .32, .93)), (1, (40, .42, .84))],
    'band': [(0, (40, .40, .82)), (.5, (36, .48, .72)), (1, (30, .56, .60))],
    'pollen': [(0, (50, .08, 1)), (1, (46, .18, .98))],
    'wing': [(0, (50, .08, 1)), (1, (46, .16, 1))],
    'outline': [(0, (28, .58, .52))],
    'eye': [(0, (26, .62, .44))],
    'shine': [(0, (52, .06, 1))],
    'angry': [(0, (40, .40, .98)), (1, (32, .52, .86))],
}


# The drone in the Nether: brass glowing red hot. Highlights lean orange, shadows deep crimson; the bands nether brick,
# a lens glint like an ember.
NETHER = {
    'fur': [(0, (16, .70, 1)), (.35, (6, .82, .96)), (.7, (358, .88, .80)), (1, (348, .92, .60))],
    'band': [(0, (356, .42, .46)), (.4, (352, .50, .34)), (.75, (346, .58, .22)), (1, (340, .64, .12))],
    'pollen': [(0, (28, .35, 1)), (1, (14, .62, .92))],
    'wing': [(0, (14, .10, 1)), (1, (6, .20, .94))],
    'outline': [(0, (342, .62, .15))],
    'eye': [(0, (338, .60, .09))],
    'shine': [(0, (36, .70, 1))],
    'angry': [(0, (48, .90, 1)), (1, (34, .95, .90))],
}

# The drone in the End: purpur and chorus. Light shades lean pink, dark ones blue; the bands deep indigo like obsidian,
# a lens glint the teal of an ender pearl.
END = {
    'fur': [(0, (296, .22, 1)), (.35, (286, .40, .90)), (.7, (274, .52, .74)), (1, (260, .60, .54))],
    'band': [(0, (256, .28, .50)), (.4, (252, .36, .36)), (.75, (246, .44, .24)), (1, (240, .52, .12))],
    'pollen': [(0, (300, .14, 1)), (1, (286, .38, .90))],
    'wing': [(0, (276, .07, 1)), (1, (266, .15, .95))],
    'outline': [(0, (246, .45, .14))],
    'eye': [(0, (240, .50, .09))],
    'shine': [(0, (172, .58, .92))],
    'angry': [(0, (322, .80, 1)), (1, (308, .86, .80))],
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def key():
    return [c for colours in ROLES.values() for c in colours]


def palette(ramps):
    """The colour each key colour becomes, by {@code ramps}."""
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


def vanilla():
    with zipfile.ZipFile(MINECRAFT) as jar:
        return {name: decode(jar.read(f'assets/minecraft/textures/entity/bee/{name}.png'))[2] for name in TEXTURES}


def drone_files(textures, folder):
    """Writes the vanilla bee, the Wax Drone, and it as wax, in the Nether and in the End to {@code folder}:
    their paths."""
    paths = []
    for name, mapping in (('vanilla', {}), ('mechanical', dict(zip(key(), palette(MECHANICAL)))),
                          ('wax', dict(zip(key(), palette(WAX)))), ('nether', dict(zip(key(), palette(NETHER)))),
                          ('end', dict(zip(key(), palette(END))))):
        path = os.path.join(folder, name + '.png')
        write(path, png_bytes([[(mapping.get(px[:3], px[:3]) + (px[3],)) if px[3] else px for px in row]
                               for row in textures['bee']]))
        paths.append(path)
    return paths


def main():
    textures = vanilla()
    used = {px[:3] for rows in textures.values() for row in rows for px in row if px[3]}
    missing = used - set(key())
    assert not missing, f'vanilla bee colours without a role (Minecraft update?): {sorted(missing)}'
    write(os.path.join(PALETTES, 'drone_key.png'), png_bytes([[c + (255,) for c in key()]]))
    write(os.path.join(PALETTES, 'drone_brass.png'), png_bytes([[c + (255,) for c in palette(MECHANICAL)]]))
    write(os.path.join(PALETTES, 'drone_wax.png'), png_bytes([[c + (255,) for c in palette(WAX)]]))
    write(os.path.join(PALETTES, 'drone_nether.png'), png_bytes([[c + (255,) for c in palette(NETHER)]]))
    write(os.path.join(PALETTES, 'drone_end.png'), png_bytes([[c + (255,) for c in palette(END)]]))
    if '--drones' in sys.argv:
        drone_files(textures, sys.argv[sys.argv.index('--drones') + 1])
    if '--preview' in sys.argv:
        import subprocess
        import tempfile
        with tempfile.TemporaryDirectory() as folder:
            drones = ['minecraft:bee=' + path for path in drone_files(textures, folder)]
            subprocess.run([sys.executable, '-I', os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                                               'entity_preview.py'),
                            sys.argv[sys.argv.index('--preview') + 1], *drones, '--size', '230'], check=True)


if __name__ == '__main__':
    main()
