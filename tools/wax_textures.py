"""Placeholder art for step 2 (wax tools, cylinders, Wax Recorder, Cylinder Player): plain shapes to be replaced by
real art. Hue-shifted ramps: the deep shades lean warm, the light ones cool.
Run: python3 -I tools/wax_textures.py"""
import os
import struct
import zlib

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures')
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
WAX = [hexc(0x9A5E2C), hexc(0xC8924A), hexc(0xE8C67C), hexc(0xF6E3A8), hexc(0xFDF6D8)]
METAL = [hexc(0x3E3A48), hexc(0x6B6878), hexc(0x9C9CAA), hexc(0xC8CCD6), hexc(0xEEF2F8)]
PATINA = [hexc(0x1E5A58), hexc(0x2F8A7C), hexc(0x4FB39A), hexc(0x86D6BE)]
GLASS = [hexc(0x6E8C98, 200), hexc(0xA8C4CC, 170), hexc(0xD8ECF0, 150)]
BRASS = [hexc(0x6A3A16), hexc(0x9A6A1E), hexc(0xE0B24A), hexc(0xF8DC86)]
WOOD = [hexc(0x24140E), hexc(0x3A2418), hexc(0x553624)]
OUTLINE = hexc(0x1E1620)


def blank():
    return [[CLEAR] * 16 for _ in range(16)]


def outline(img):
    """Dark edge on every filled pixel that touches an empty one (or the image border)."""
    out = [row[:] for row in img]
    for y in range(16):
        for x in range(16):
            if img[y][x][3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < 16 and 0 <= ny < 16) or img[ny][nx][3] == 0:
                    out[y][x] = OUTLINE
                    break
    return out


def inside(x, y, cx, cy, rx, ry):
    return ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1


def tin(filled):
    img = blank()
    for y in range(16):
        for x in range(16):
            if inside(x, y, 7.5, 12, 6.5, 2.2) or (1 <= x <= 14 and 7 <= y <= 12):
                img[y][x] = METAL[3] if x <= 3 else METAL[1] if x >= 12 else METAL[2]
                if y == 8:
                    img[y][x] = METAL[4] if x <= 3 else METAL[3]
            if inside(x, y, 7.5, 6.5, 6.5, 2.6):
                img[y][x] = METAL[3]
                if inside(x, y, 7.5, 6.5, 5.2, 1.8):
                    if filled:
                        img[y][x] = WAX[4] if inside(x, y, 6, 6, 2.2, 0.9) else WAX[3] if y <= 6 else WAX[2]
                    else:
                        img[y][x] = METAL[0] if y >= 6 else METAL[1]
    return outline(img)


def bottle(full):
    img = blank()
    for y in range(16):
        for x in range(16):
            if 4 <= x <= 11 and 8 <= y <= 14 and not ((x in (4, 11)) and y == 14):
                if full and y >= 10:
                    img[y][x] = PATINA[3] if x == 5 else PATINA[1] if x >= 10 else PATINA[2]
                else:
                    img[y][x] = GLASS[2] if x == 5 else GLASS[0] if x >= 10 else GLASS[1]
            if 6 <= x <= 9 and 6 <= y <= 7:
                img[y][x] = GLASS[1]
            if 5 <= x <= 11 and 2 <= y <= 5:
                img[y][x] = METAL[3] if y == 2 else METAL[2] if x < 10 else METAL[1]
            if 2 <= x <= 4 and y == 3:
                img[y][x] = METAL[2]
            if x == 4 and 5 <= y <= 7:
                img[y][x] = METAL[1]
    return outline(img)


def cylinder(grooves):
    img = blank()
    shade = {5: WAX[3], 6: WAX[4], 7: WAX[3], 8: WAX[2], 9: WAX[2], 10: WAX[1]}
    for y in range(16):
        for x in range(16):
            if 2 <= x <= 12 and 5 <= y <= 10:
                img[y][x] = shade[y]
                if grooves and x % 2 == 0 and 3 <= x <= 11 and 6 <= y <= 9:
                    img[y][x] = WAX[2] if y <= 7 else WAX[1]
            if inside(x, y, 13, 7.5, 1.6, 3.2):
                img[y][x] = WAX[3] if y <= 7 else WAX[2]
                if x == 13 and 7 <= y <= 8:
                    img[y][x] = WAX[0]
            if inside(x, y, 2, 7.5, 1.2, 3.0) and x <= 2:
                img[y][x] = shade.get(y, WAX[2])
    return outline(img)


def front(loaded, light=None):
    """A machine face: brass frame, dark inside, a window showing the cylinder when one is in."""
    img = [[WOOD[1]] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                img[y][x] = BRASS[1]
            elif edge == 1:
                img[y][x] = BRASS[3] if x == 1 or y == 1 else BRASS[2]
            if 3 <= x <= 12 and 6 <= y <= 10:
                img[y][x] = WOOD[0]
                if loaded and 4 <= x <= 11 and 7 <= y <= 9:
                    img[y][x] = WAX[3] if y == 7 else WAX[2] if x % 2 else WAX[1]
            if 3 <= x <= 12 and y in (5, 11):
                img[y][x] = BRASS[1]
    if light is not None:
        for x, y in ((12, 3), (13, 3), (12, 2), (13, 2)):
            img[y][x] = light
    return img


def main():
    item = os.path.join(ROOT, 'item')
    block = os.path.join(ROOT, 'block')
    png(os.path.join(item, 'beeswax_polish.png'), tin(True))
    png(os.path.join(item, 'polish_tin.png'), tin(False))
    png(os.path.join(item, 'patina_spray.png'), bottle(True))
    png(os.path.join(item, 'spray_bottle.png'), bottle(False))
    png(os.path.join(item, 'blank_wax_cylinder.png'), cylinder(False))
    png(os.path.join(item, 'wax_cylinder.png'), cylinder(True))
    idle, rec = hexc(0x5A2420), hexc(0xF0402C)
    png(os.path.join(block, 'wax_recorder_front.png'), front(False, idle))
    png(os.path.join(block, 'wax_recorder_front_loaded.png'), front(True, idle))
    png(os.path.join(block, 'wax_recorder_front_recording.png'), front(True, rec))
    png(os.path.join(block, 'cylinder_player_front.png'), front(False))
    png(os.path.join(block, 'cylinder_player_front_loaded.png'), front(True))


if __name__ == '__main__':
    main()
