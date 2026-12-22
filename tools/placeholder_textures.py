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


# palettes/unstable_matter.gpl: two of the lighter violets (the dark ramp can't be seen as a speck) and a streak
BITS = [0x341E6F, 0x52309E, 0xF773DB]


# one flat colour each: the game draws a bit 1/16 of a block across, a single pixel
for index, colour in enumerate(BITS):
    png(os.path.join(ROOT, 'particle', 'unstable_matter_bit_%d.png' % index), [[hexc(colour, 255)] * 4 for _ in range(4)])
