"""The Sampling Syringe's placeholder textures for when it is not full. Run: python3 -I tools/syringe_textures.py [--force]

Drains textures/item/sampling_syringe.png (the full one, painted by hand) towards the needle and writes, each with
its .aseprite: sampling_syringe_empty, sampling_syringe_25, sampling_syringe_50 and sampling_syringe_75.
Keeps files that are there (they may have been repainted), unless --force.
"""
import os
import struct
import sys
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from drone_textures import hexc, png  # noqa: E402
from png_read import decode  # noqa: E402

FULL = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_elsewhere', 'textures', 'item', 'sampling_syringe')
GLASS_BEHIND_LIQUID = {0x2B195B: 0x9AA2BF, 0x231747: 0x848CAB, 0x1B1433: 0x737B9B, 0x151026: 0x626A8A,
                       0x52309E: 0x848CAB, 0xF773DB: 0x848CAB, 0x81F7B0: 0x737B9B, 0x8BDCF7: 0x626A8A}
SURFACE = 0x52309E
# x + 15 - y counts up from the needle; cut here, 25%, 53% and 76% of the liquid's pixels stay
LEVELS = {'empty': 0, '25': 10, '50': 14, '75': 17}


def drained(rows, level):
    out = [list(row) for row in rows]
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            colour = pixel[0] << 16 | pixel[1] << 8 | pixel[2]
            if colour not in GLASS_BEHIND_LIQUID:
                continue
            step = x + 15 - y
            if step > level:
                out[y][x] = hexc(GLASS_BEHIND_LIQUID[colour])
            elif step == level:
                out[y][x] = hexc(SURFACE)
    return out


def aseprite(source, rows):
    """The one-layer, one-frame, RGBA file {@code source} with {@code rows} as its picture."""
    start, pos = 128, 128 + 16
    end = start + struct.unpack('<I', source[start:start + 4])[0]
    chunks = b''
    while pos < end:
        size, kind = struct.unpack('<IH', source[pos:pos + 6])
        chunk = source[pos:pos + size]
        if kind == 0x2005:
            # Aseprite's file format: 6 bytes of chunk header, 16 of cel header, width and height, then the pixels
            x, y = struct.unpack('<hh', chunk[8:12])
            w, h = struct.unpack('<HH', chunk[22:26])
            assert (x, y, w, h) == (0, 0, 16, 16), 'the cel has to cover the whole 16x16 picture'
            body = chunk[4:26] + zlib.compress(b''.join(bytes(pixel) for row in rows for pixel in row))
            chunk = struct.pack('<I', len(body) + 4) + body
        chunks += chunk
        pos += size
    frame = struct.pack('<I', len(chunks) + 16) + source[start + 4:start + 16] + chunks
    return struct.pack('<I', start + len(frame)) + source[4:start] + frame


def main():
    with open(FULL + '.png', 'rb') as f:
        rows = decode(f.read())[2]
    with open(FULL + '.aseprite', 'rb') as f:
        source = f.read()
    for name, level in LEVELS.items():
        path = f'{FULL}_{name}'
        if os.path.exists(path + '.png') and '--force' not in sys.argv:
            print('kept', path)
            continue
        picture = drained(rows, level)
        png(path + '.png', picture)
        with open(path + '.aseprite', 'wb') as f:
            f.write(aseprite(source, picture))
        print('wrote', path)


if __name__ == '__main__':
    main()
