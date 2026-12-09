"""Writes the placeholder textures (plain shapes, to be replaced by real art) that don't exist yet: a repainted one
is never overwritten. Run: python3 -I tools/placeholder_textures.py"""
import os
import struct
import zlib

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures')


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


HONEY, HONEY_DARK, HONEY_LIGHT = hexc(0xE8A82E), hexc(0xB07418), hexc(0xF6CF5A)
CLEAR = (0, 0, 0, 0)


# connected texture bits, as Create's rectangle CT types use them: which way the face joins its neighbours
UP, DOWN, LEFT, RIGHT = 1, 2, 4, 8
# tile n of a connected texture folder -> joined directions (RectangleCTType / RectangleWithoutSingleCTType)
RECTANGLE = [2, 10, 14, 6, 3, 11, 15, 7, 1, 9, 13, 5, 8, 12, 4]
RECTANGLE_WITHOUT_SINGLE = [10, 14, 6, 11, 15, 7, 9, 13, 5]


# The Apiary is not here: tools/apiary_textures.py writes it.

BRASS, BRASS_DARK, BRASS_LIGHT = hexc(0xE0B24A), hexc(0x9A6A1E), hexc(0xF8DC86)
METAL, METAL_DARK, METAL_LIGHT = hexc(0xB8BCC0), hexc(0x7D8287), hexc(0xDDE1E4)
WOOD_SEAM = hexc(0x5E3F1E)


# The textures below use these shades.
WOOD, WOOD_DARK, WOOD_LIGHT = hexc(0xB98A55), hexc(0x7E5634), hexc(0xD8AE74)
BRASS = hexc(0xE6B34A)


IRON, IRON_DARK = hexc(0xC6C6C6), hexc(0x6F6F6F)


def grease_tube(fill):
    """A squeezed metal tube lying diagonally, cap at the top right; honey shows through a band when it's full."""
    rows = [[CLEAR] * 16 for _ in range(16)]
    for i in range(3, 12):
        for w in range(-2, 3):
            x, y = i + w, 15 - i + w
            if 0 <= x < 16 and 0 <= y < 16:
                rows[y][x] = METAL_DARK if abs(w) == 2 else METAL_LIGHT if w == -1 else METAL
    for i in range(5, 9):
        for w in range(-1, 2):
            if fill:
                rows[15 - i + w][i + w] = HONEY_LIGHT if w == -1 else HONEY
    for i in range(12, 15):
        for w in range(-1, 2):
            rows[15 - i + w][i + w] = BRASS_DARK if w == 1 else BRASS
    rows[14][1] = rows[13][2] = METAL_DARK
    return rows


png(os.path.join(ROOT, 'item', 'honey_grease.png'), grease_tube(True))
png(os.path.join(ROOT, 'item', 'grease_tube.png'), grease_tube(False))


# honey splats: blobs of honey a Mechanical Bee throws about as it squelches through a block (particles)
SPLAT_EDGE, SPLAT, SPLAT_LIGHT, SPLAT_SHINE = hexc(0x9A3E14), hexc(0xE88A1C), hexc(0xFFB830), hexc(0xFFE07A)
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
    colours = {'.': CLEAR, '#': SPLAT_EDGE, 'l': SPLAT_LIGHT, 'm': SPLAT, 's': SPLAT_SHINE}
    png(os.path.join(ROOT, 'particle', 'honey_splat_%d.png' % index), [[colours[c] for c in row] for row in splat])
