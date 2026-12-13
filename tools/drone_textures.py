"""Placeholder art for the Wax Drone (its item, and its own texture for WaxDroneModel, which the game recolours per coat)
and the Droneport screen: plain shapes to be replaced by real art. The modules and the Droneport's block textures are
tools/droneport_textures.py's. Warm shades lean red as they darken, cool ones blue.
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


# ---- the Wax Drone's own texture (textures/entity/wax_drone/wax_drone.png), laid out for WaxDroneModel ----

# dark -> light. Brass leans red as it darkens; the wax belly is Molten Wax (palettes/molten_wax.gpl), cooled and
# solid, its shadows leaning orange; iron for the key and claws leans blue.
D_BRASS = [hexc(0x5A2C12), hexc(0x8E5A1C), hexc(0xC89236), hexc(0xF0C860), hexc(0xFCE8A0)]
D_WAX = [hexc(0xB89A62), hexc(0xD9C68E), hexc(0xEFDA9C), hexc(0xF2E5CE)]
D_IRON = [hexc(0x34303E), hexc(0x5E5C6E), hexc(0x9A9AAC)]
D_GLASS = [hexc(0xC8E4EC, 150), hexc(0xEEF8FA, 110)]
D_LENS = hexc(0x16141E)
D_GLINT = hexc(0x86E0EA)


def box_faces(u, v, w, h, d):
    """Where each face of a box at texOffs(u, v), size w x h x d, lies in the texture, as (x, y, width, height):
    top (seen from above), bottom, right side, front, left side, back."""
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def fill(img, rect, colour):
    x0, y0, w, h = rect
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            img[y][x] = colour


def wax_drone_entity():
    img = blank(32, 32)
    # the brass frame: 5 x 3 x 6 at (0, 0). Plates with a light top edge, a dark lower edge and rivets.
    frame = box_faces(0, 0, 5, 3, 6)
    for name in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = frame[name]
        for x in range(x0, x0 + w):
            img[y0][x] = D_BRASS[3]
            img[y0 + 1][x] = D_BRASS[2]
            img[y0 + 2][x] = D_BRASS[1]
        # rivets along the middle row, every other pixel
        for x in range(x0 + 1, x0 + w - 1, 2):
            img[y0 + 1][x] = D_BRASS[4]
    x0, y0, w, h = frame['top']
    fill(img, frame['top'], D_BRASS[2])
    for x in range(x0, x0 + w):
        img[y0][x] = D_BRASS[3]
    for y in range(y0, y0 + h):
        img[y][x0] = D_BRASS[3]
        img[y][x0 + w - 1] = D_BRASS[1]
    for (rx, ry) in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
        img[y0 + ry][x0 + rx] = D_BRASS[4]
    # the slot the key turns in, a dark seam across the back half
    img[y0 + 4][x0 + 2] = D_BRASS[0]
    fill(img, frame['bottom'], D_BRASS[1])
    # the wax belly: 4 x 3 x 5 at (0, 9). Cream wax, a light shine along its top, a brass strap round its middle.
    belly = box_faces(0, 9, 4, 3, 5)
    for name in ('right', 'front', 'left', 'back', 'bottom'):
        x0, y0, w, h = belly[name]
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                depth = (y - y0) / max(1, h - 1) if name != 'bottom' else 1
                img[y][x] = D_WAX[3] if depth < 0.2 else D_WAX[2] if depth < 0.7 else D_WAX[1]
    for name in ('right', 'left'):
        x0, y0, w, h = belly[name]
        for y in range(y0, y0 + h):
            img[y][x0 + w // 2] = D_BRASS[1]
    x0, y0, w, h = belly['bottom']
    for x in range(x0, x0 + w):
        img[y0 + h // 2][x] = D_BRASS[1]
    for y in range(y0, y0 + h):
        img[y][x0] = D_WAX[0]
    fill(img, belly['top'], D_WAX[1])
    # the head: 4 x 3 x 2 at (0, 17). Brass with two dark lenses in front, a glint in each.
    head = box_faces(0, 17, 4, 3, 2)
    for name, rect in head.items():
        fill(img, rect, D_BRASS[2] if name != 'bottom' else D_BRASS[1])
    x0, y0, w, h = head['front']
    for x in range(x0, x0 + w):
        img[y0][x] = D_BRASS[3]
        img[y0 + h - 1][x] = D_BRASS[1]
    # two lenses, two pixels each, a glint in the outer one
    for x in range(x0, x0 + 4):
        img[y0 + 1][x] = D_GLINT if x in (x0, x0 + 3) else D_LENS
    x0, y0, w, h = head['top']
    for x in range(x0, x0 + w):
        img[y0][x] = D_BRASS[3]
    # antennae: 1 x 2 x 1 at (12, 17) and (16, 17), dark brass with a bright tip
    for u in (12, 16):
        for name, rect in box_faces(u, 17, 1, 2, 1).items():
            fill(img, rect, D_BRASS[1])
            x0, y0, w, h = rect
            if name not in ('top', 'bottom'):
                img[y0][x0] = D_BRASS[4]
        x0, y0, w, h = box_faces(u, 17, 1, 2, 1)['top']
        img[y0][x0] = D_BRASS[4]
    # the key: an iron stem (1 x 2 x 1 at (20, 17)) and a flat bow of two lobes (4 x 3 x 0 at (22, 0))
    for name, rect in box_faces(20, 17, 1, 2, 1).items():
        fill(img, rect, D_IRON[1])
    for x0 in (22, 26):
        for y, row in enumerate(('X..X', 'XXXX', 'X..X')):
            for x, c in enumerate(row):
                if c == 'X':
                    img[y][x0 + x] = D_IRON[2] if y == 0 or x in (0, 3) and y == 1 else D_IRON[1]
        img[1][x0 + 1] = D_IRON[0]
        img[1][x0 + 2] = D_IRON[0]
    # wings: glass panes with a brass vein along the front edge and one back from the root.
    # front pair 5 x 0 x 3 at (0, 22), back pair 4 x 0 x 3 at (16, 22)
    for u, w in ((0, 5), (16, 4)):
        faces = box_faces(u, 22, w, 0, 3)
        for name in ('top', 'bottom'):
            x0, y0, fw, fh = faces[name]
            for y in range(y0, y0 + fh):
                for x in range(x0, x0 + fw):
                    img[y][x] = D_GLASS[0] if (x + y) % 3 else D_GLASS[1]
            for x in range(x0, x0 + fw):
                img[y0][x] = D_BRASS[2]
            # the root: the right wing's root is on its +x end in the texture, mirrored for the left
            img[y0 + 1][x0 + fw - 1] = D_BRASS[1]
            img[y0 + 2][x0 + fw - 2] = D_BRASS[1]
    # claws: 1 x 3 x 2 at (18, 9). Iron, light along the top, a dark hooked tip at the bottom
    claw = box_faces(18, 9, 1, 3, 2)
    for name, rect in claw.items():
        fill(img, rect, D_IRON[1])
        x0, y0, w, h = rect
        if name in ('right', 'left', 'front', 'back'):
            for x in range(x0, x0 + w):
                img[y0][x] = D_IRON[2]
                img[y0 + h - 1][x] = D_IRON[0]
    return img


def wax_drone():
    """The Wax Drone as an item, side on: brass frame over a cream wax belly, a lens in front, the key on its back, a
    glass wing raised and a claw under it."""
    img = blank()
    for y in range(5, 9):
        for x in range(3, 13):
            img[y][x] = D_BRASS[3] if y == 5 else D_BRASS[2] if y < 8 else D_BRASS[1]
    for x in range(4, 12, 2):
        img[6][x] = D_BRASS[4]
    for y in range(9, 12):
        for x in range(4, 12):
            if not (y == 11 and x in (4, 11)):
                img[y][x] = D_WAX[3] if y == 9 else D_WAX[2] if y == 10 else D_WAX[1]
    for x in range(4, 12):
        img[10][x] = D_BRASS[1] if x == 8 else img[10][x]
    # the head and its lens
    for y in range(6, 10):
        for x in range(12, 15):
            img[y][x] = D_BRASS[2] if y < 9 else D_BRASS[1]
    img[7][14] = D_LENS
    img[7][13] = D_GLINT
    # the key on its back
    img[4][6] = D_IRON[1]
    for y, row in ((1, 'X.X'), (2, 'XXX'), (3, 'X.X')):
        for i, c in enumerate(row):
            if c == 'X':
                img[y][5 + i] = D_IRON[2] if y == 1 else D_IRON[1]
    # a glass wing, raised
    for y in range(1, 5):
        for x in range(8, 13):
            if (x - 8) + (4 - y) <= 5 and not (y == 4 and x > 11):
                img[y][x] = D_GLASS[1] if y == 1 else D_GLASS[0]
    for x in range(8, 12):
        img[4][x] = D_BRASS[2]
    # a claw
    img[12][6] = D_IRON[1]
    img[13][6] = D_IRON[0]
    img[12][10] = D_IRON[1]
    img[13][10] = D_IRON[0]
    return outline(img)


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
    png(os.path.join(ROOT, 'entity', 'wax_drone', 'wax_drone.png'), wax_drone_entity())
    png(os.path.join(ROOT, 'gui', 'droneport.png'), gui())


if __name__ == '__main__':
    main()
