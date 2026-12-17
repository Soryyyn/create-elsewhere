"""A small PNG writer for the texture tools, and colours as it takes them."""
import os
import struct
import zlib


def png(path, rows):
    """Writes rows of (r, g, b, a) to {@code path}."""
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def hexc(value, alpha=255):
    """0xRRGGBB as (r, g, b, a)."""
    return ((value >> 16) & 255, (value >> 8) & 255, value & 255, alpha)
