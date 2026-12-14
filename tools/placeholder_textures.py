"""Writes the placeholder textures (plain shapes, to be replaced by real art) that don't exist yet: a repainted one
is never overwritten. Run: python3 -I tools/placeholder_textures.py"""
import os
import struct
import zlib

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures')


def png(path, rows):
    if os.path.exists(path):
        return
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def hexc(value, alpha=255):
    return ((value >> 16) & 255, (value >> 8) & 255, value & 255, alpha)


CLEAR = (0, 0, 0, 0)


# connected texture bits, as Create's rectangle CT types use them: which way the face joins its neighbours
UP, DOWN, LEFT, RIGHT = 1, 2, 4, 8
# tile n of a connected texture folder -> joined directions (RectangleCTType / RectangleWithoutSingleCTType)
RECTANGLE = [2, 10, 14, 6, 3, 11, 15, 7, 1, 9, 13, 5, 8, 12, 4]
RECTANGLE_WITHOUT_SINGLE = [10, 14, 6, 11, 15, 7, 9, 13, 5]


# The Droneport is not here: tools/droneport_textures.py writes it.

BRASS, BRASS_DARK, BRASS_LIGHT = hexc(0xE0B24A), hexc(0x9A6A1E), hexc(0xF8DC86)
METAL, METAL_DARK, METAL_LIGHT = hexc(0xB8BCC0), hexc(0x7D8287), hexc(0xDDE1E4)
WOOD_SEAM = hexc(0x5E3F1E)


# The textures below use these shades.
WOOD, WOOD_DARK, WOOD_LIGHT = hexc(0xB98A55), hexc(0x7E5634), hexc(0xD8AE74)
BRASS = hexc(0xE6B34A)


IRON, IRON_DARK = hexc(0xC6C6C6), hexc(0x6F6F6F)


# palettes/gloam.gpl: the dark ramp, dark -> light, and the streaks. The Gloam particles are mostly the darkest
# shades, with a pixel of streak colour now and then, so they read as dark matter.
GLOAM = [0x0F0C18, 0x151026, 0x1B1433, 0x231747, 0x2B195B]
STREAKS = [0xF773DB, 0x8BDCF7, 0x81F7B0, 0xF3AF7B]


# Gloam splats: blobs of Gloam a Gloam Drone throws about as it seeps through a block (particles): the rim darkest, a
# glint of streak colour
SPLAT_EDGE, SPLAT, SPLAT_LIGHT = hexc(GLOAM[0]), hexc(GLOAM[2]), hexc(GLOAM[4])
SPLATS = [
    ['..####..',
     '.#llll#.',
     '#lsslll#',
     '#lsllll#',
     '#llllmm#',
     '#lllmmm#',
     '.#mmmm#.',
     '..####..'],
    ['........',
     '...##...',
     '..#ls#..',
     '.#lslm#.',
     '.#llmm#.',
     '..#mm#..',
     '...##...',
     '........'],
    ['.#....#.',
     '#l#..#l#',
     '.#l##l#.',
     '..#slm#.',
     '.#llmm#.',
     '#m#mm#m#',
     '.#.##.#.',
     '........'],
    ['........',
     '.##.....',
     '#ls##...',
     '#llll##.',
     '.#llllm#',
     '..##mmm#',
     '....###.',
     '........'],
]
for index, splat in enumerate(SPLATS):
    colours = {'.': CLEAR, '#': SPLAT_EDGE, 'l': SPLAT_LIGHT, 'm': SPLAT, 's': hexc(STREAKS[index % len(STREAKS)])}
    png(os.path.join(ROOT, 'particle', 'gloam_splat_%d.png' % index), [[colours[c] for c in row] for row in splat])


# Gloam stains: a splat of Gloam flat on a block's face where a Gloam Drone seeped through it (particles), a lumpy
# blob with a darker rim, see-through, a glint of streak colour, and a few drops round it
def stain(seed):
    import math
    lumps = [(2 + seed, 0.9 + 0.2 * seed, 0.7), (3 + seed, 2.1 + seed, 0.5), (5, 0.4 * seed, 0.35)]
    drops = [[(2, 3), (13, 12), (12, 2)], [(1, 9), (14, 5), (6, 14)], [(3, 13), (13, 3), (2, 2)]][seed]
    rim, body, light, shine = (hexc(GLOAM[0], 235), hexc(GLOAM[1], 200), hexc(GLOAM[3], 190),
                               hexc(STREAKS[seed % len(STREAKS)], 220))
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            angle, dist = math.atan2(dy, dx), math.hypot(dx, dy)
            radius = 4.6 + sum(a * math.sin(k * angle + p) for k, p, a in lumps)
            if dist <= radius - 1.2:
                row.append(shine if (x, y) in ((6, 5), (7, 5), (6, 6)) else light if dx + dy < -1.5 else body)
            elif dist <= radius:
                row.append(rim)
            else:
                row.append(rim if (x, y) in drops else CLEAR)
        rows.append(row)
    return rows


for index in range(3):
    png(os.path.join(ROOT, 'particle', 'gloam_stain_%d.png' % index), stain(index))


# Gloam bits: specks of Gloam, a single pixel big, dripping off a Gloam Drone and round one turned to Gloam
# (particles): a plain square of one colour each, drawn 1/16 of a block across; two dark ones and a pink streak
for index, colour in enumerate((GLOAM[2], GLOAM[4], STREAKS[0])):
    png(os.path.join(ROOT, 'particle', 'gloam_bit_%d.png' % index), [[hexc(colour, 255)] * 4 for _ in range(4)])
