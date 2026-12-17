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
GLASS_BEHIND_LIQUID = {0x69B66B: 0x767E9C, 0x76C481: 0x5D6485, 0x5BA755: 0x4C5272, 0x438950: 0x3D4160}
SURFACE = 0xA5E3A4
# x + 15 - y counts up from the needle; cut here, 25%, 53% and 76% of the liquid's pixels stay
LEVELS = {'empty': 0, '25': 10, '50': 14, '75': 17}


def drained(rows, level):
    out = [list(row) for row in rows]
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            green = pixel[0] << 16 | pixel[1] << 8 | pixel[2]
            if green not in GLASS_BEHIND_LIQUID:
                continue
            step = x + 15 - y
            if step > level:
                out[y][x] = hexc(GLASS_BEHIND_LIQUID[green])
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
