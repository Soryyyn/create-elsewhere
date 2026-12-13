"""Placeholder art for step 3 (Wax Drone, the Droneport's frame items, the Droneport screen): plain shapes to be replaced by real
art. Warm shades lean red as they darken, cool ones blue.
Run: python3 -I tools/drone_textures.py"""
import os
import struct
import sys
import zlib

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(__file__))
from png_read import decode  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_sticky', 'textures')
CLEAR = (0, 0, 0, 0)


def png(path, rows):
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


# dark -> light
BRASS = [hexc(0x6A3A16), hexc(0x9A6A1E), hexc(0xE0B24A), hexc(0xF8DC86)]
ANDESITE = [hexc(0x2C2F3A), hexc(0x4F5563), hexc(0x7D8490), hexc(0xA9AFB6)]
IRON = [hexc(0x3E3A48), hexc(0x6B6878), hexc(0x9C9CAA), hexc(0xD8DCE4)]
GLASS = [hexc(0x7C9AA6, 210), hexc(0xB4D0D8, 190), hexc(0xE4F4F6, 170)]
OUTLINE = hexc(0x1E1620)


def blank(w=16, h=16):
    return [[CLEAR] * w for _ in range(h)]


def outline(img):
    """Dark edge on every filled pixel that touches an empty one (or the image border)."""
    h, w = len(img), len(img[0])
    out = [row[:] for row in img]
    for y in range(h):
        for x in range(w):
            if img[y][x][3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < w and 0 <= ny < h) or img[ny][nx][3] == 0:
                    out[y][x] = OUTLINE
                    break
    return out


def inside(x, y, cx, cy, rx, ry):
    return ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1


def wax_drone():
    img = blank()
    # glass wings above the body
    for y in range(1, 7):
        for x in range(4, 12):
            if inside(x, y, 6, 3.5, 2.6, 2.8) or inside(x, y, 10, 3.5, 2.4, 2.6):
                img[y][x] = GLASS[2] if y < 3 else GLASS[1]
    # body: brass and andesite stripes
    for y in range(5, 14):
        for x in range(1, 15):
            if inside(x, y, 7.5, 9.2, 6.6, 4.1):
                stripe = (x // 2) % 2
                shade = 3 if y < 7 else 2 if y < 11 else 1
                img[y][x] = (BRASS if stripe else ANDESITE)[shade if stripe else shade - (1 if shade > 0 else 0)]
    # head with a lens eye, a stinger, antennae
    for y in range(7, 12):
        for x in range(11, 15):
            if inside(x, y, 12.6, 9.2, 2.2, 2.4):
                img[y][x] = BRASS[2]
    img[8][13] = hexc(0x1A1E2A)
    img[8][14] = hexc(0x7CD0DC)
    img[9][0] = ANDESITE[1]
    img[6][12] = IRON[2]
    img[5][13] = IRON[3]
    return outline(img)


def frame_item(kind):
    """A port frame held face-on: its block face (textures/block/droneport_module_<kind>.png, the frame seen through the
    Droneport's glass) cut down so the top bar's lugs stick out on both sides, as on a real frame. Read from the block
    face, so a repainted face carries over when this runs again."""
    _, _, face = decode(open(os.path.join(ROOT, 'block', f'droneport_module_{kind}.png'), 'rb').read())
    face = [[tuple(p) for p in row] for row in face]
    img = blank()
    for x in range(16):
        img[1][x] = face[0][x]
        img[2][x] = face[1][x]
    # the body: the face's side bars (columns 0-1 and 14-15) round the middle of its comb (columns 4-11)
    columns = [0, 1] + list(range(4, 12)) + [14, 15]
    # and its rows: the comb (3-12), then the bottom bar (14-15)
    for y, row in zip(range(3, 15), list(range(3, 13)) + [14, 15]):
        for x, column in zip(range(2, 14), columns):
            img[y][x] = face[row][column]
    return img


def gui():
    """The Droneport screen: a wax-cream panel, slots where DroneportMenu puts them, a frame for the wax."""
    w, h = 176, 214
    PANEL, LIGHT, SHADE, EDGE = hexc(0xE8D3A4), hexc(0xFFF4D4), hexc(0xB08E58), hexc(0x4A2E16)
    SLOT_IN, SLOT_DARK, SLOT_LIGHT = hexc(0x8C6E46), hexc(0x4A321A), hexc(0xFFF4D4)
    img = [[CLEAR] * 256 for _ in range(256)]
    for y in range(h):
        for x in range(w):
            corner = (x < 2 or x >= w - 2) and (y < 2 or y >= h - 2)
            if corner and not ((x == 1 or x == w - 2) and (y == 1 or y == h - 2)):
                continue
            if x == 0 or y == 0 or x == w - 1 or y == h - 1 or corner:
                img[y][x] = EDGE
            elif x <= 2 or y <= 2:
                img[y][x] = LIGHT
            elif x >= w - 3 or y >= h - 3:
                img[y][x] = SHADE
            else:
                img[y][x] = PANEL
    # a faint honeycomb along the top, behind the address
    for y in range(3, 17):
        for x in range(3, w - 3):
            if (x + (y // 4) * 3) % 6 == 0 or y % 4 == 0 and (x // 3) % 2 == 0:
                img[y][x] = hexc(0xDCC290)

    def slot(sx, sy, tint=None):
        for y in range(sy - 1, sy + 17):
            for x in range(sx - 1, sx + 17):
                if x == sx - 1 or y == sy - 1:
                    img[y][x] = SLOT_DARK
                elif x == sx + 16 or y == sy + 16:
                    img[y][x] = SLOT_LIGHT
                else:
                    img[y][x] = tint or SLOT_IN

    def field(x0, y0, x1, y1, fill):
        for y in range(y0 - 1, y1 + 1):
            for x in range(x0 - 1, x1 + 1):
                if x == x0 - 1 or y == y0 - 1:
                    img[y][x] = SLOT_DARK
                elif x == x1 or y == y1:
                    img[y][x] = SLOT_LIGHT
                else:
                    img[y][x] = fill

    # the address field
    field(49, 3, 170, 16, hexc(0x3A2614))
    for i in range(4):
        slot(8 + 18 * i, 20, hexc(0x7E6E52))
    for i in range(3):
        slot(116 + 18 * i, 20, hexc(0x8A6A30))
    field(8, 42, 168, 50, hexc(0x5A3E20))
    for i in range(9):
        slot(8 + 18 * i, 66)
        slot(8 + 18 * i, 98)
    for r in range(3):
        for c in range(9):
            slot(8 + 18 * c, 132 + 18 * r)
    for c in range(9):
        slot(8 + 18 * c, 190)
    return img


def main():
    item = os.path.join(ROOT, 'item')
    png(os.path.join(item, 'wax_drone.png'), wax_drone())
    for kind in ('blaze', 'chorus', 'compass'):
        png(os.path.join(item, f'{kind}_module.png'), frame_item(kind))
    png(os.path.join(ROOT, 'gui', 'droneport.png'), gui())


if __name__ == '__main__':
    main()
