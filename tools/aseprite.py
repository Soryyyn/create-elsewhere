"""Writes the .aseprite file of a texture sheet from its PNGs: the sheet on the lowest layer, and in the group "looks" a hidden
layer for each of its other looks with only the pixels that differ. export_sheets.py makes the PNGs from it again. Format:
https://github.com/aseprite/aseprite/blob/main/docs/ase-file-specs.md"""
import colorsys
import struct
import zlib

from png_read import decode
from png_write import hexc

VISIBLE, EDITABLE, LINKS = 1, 2, 16


def chunk(kind, data):
    return struct.pack('<IH', len(data) + 6, kind) + data


def text(value):
    return struct.pack('<H', len(value.encode())) + value.encode()


def layer(name, level=0, group=False, flags=VISIBLE):
    return chunk(0x2004, struct.pack('<HHHHHHB3x', flags | EDITABLE, group, level, 0, 0, 0, 255) + text(name))


def corner(picture):
    return min(x for x, _ in picture), min(y for _, y in picture)


def cel(at, picture):
    """A layer's pixels in one frame, {(x, y): colour}."""
    left, top = corner(picture)
    w, h = max(x for x, _ in picture) + 1 - left, max(y for _, y in picture) + 1 - top
    data = b''.join(bytes(picture.get((left + x, top + y), (0, 0, 0, 0))) for y in range(h) for x in range(w))
    return chunk(0x2005, struct.pack('<HhhBHh5xHH', at, left, top, 255, 2, 0, w, h) + zlib.compress(data, 9))


def linked(at, picture):
    """The picture of the first frame once more. Without that one's own corner Aseprite makes a copy instead of a link."""
    return chunk(0x2005, struct.pack('<HhhBHh5xH', at, *corner(picture), 255, 1, 0, 0))


def palette(colours):
    def ramp(colour):
        hue, light, strong = colorsys.rgb_to_hls(*(value / 255 for value in colour[:3]))
        return round(hue * 12) % 12 + 1 if strong > 0.16 else 0, light
    colours = sorted(colours, key=ramp)[:256] or [(0, 0, 0, 255)]
    return len(colours), chunk(0x2019, struct.pack('<III8x', len(colours), 0, len(colours) - 1) + b''.join(b'\0\0' + bytes(c) for c in colours))


def laid_over(under, over):
    """Aseprite's own way to blend a colour over an opaque one."""
    def channel(b, s):
        step = (s - b) * over[3]
        return b + (step // 255 if step >= 0 else -(-step // 255))
    return tuple(channel(b, s) for b, s in zip(under[:3], over[:3])) + (255,)


def frosted(under, seen, frost):
    """The see-through colour that makes the one below it look like that, if it is one of the colours of frost, else None. It stays
    right when the sheet under it is painted anew."""
    best = None
    for ice in frost:
        far = [i - u for i, u in zip(ice, under[:3])]
        most = sum(f * f for f in far)
        thick = most and sum(f * (s - u) for f, s, u in zip(far, seen, under)) / most
        if 0 < thick < 1:
            off = max(abs(u + f * thick - s) for u, f, s in zip(under, far, seen))
            if off <= 1 and (best is None or off < best[0]):
                best = off, ice, round(thick * 255)
    for alpha in range(best[2], 256) if best else ():
        colour = []
        for u, i, s in zip(under, best[1], seen):
            fit = [c for c in range(256) if laid_over((u,), (c, 0, 0, alpha))[0] == s]
            if not fit:
                break
            colour.append(min(fit, key=lambda c: abs(c - i)))
        else:
            return (*colour, alpha)
    return None


def change(under, seen, frost):
    """What has to lie over a pixel of the sheet for a look."""
    if seen[3] < 255 and under[3]:
        raise ValueError(f'{under} cannot become {seen} with something painted over it')
    return under[3] == 255 and frosted(under, seen, frost) or seen


def write(path, looks=None, pictures=(), frost=()):
    """path: the PNG without its ending. looks: how many ticks each look <path>_<look>.png shows a frame, 0 when it has only one.
    pictures: (name, x, y, wide, high), which become slices."""
    def read(name):
        with open(name + '.png', 'rb') as f:
            w, h, rows = decode(f.read())
        return [rows[i:i + w] for i in range(0, h, w)]
    sheet, looks = read(path)[0], looks or {}
    size, frost = len(sheet), [hexc(c)[:3] for c in frost]
    pages = {look: [{(x, y): change(sheet[y][x], pixel, frost) for y, row in enumerate(page) for x, pixel in enumerate(row) if pixel != sheet[y][x]}
                    for page in read(f'{path}_{look}')] for look in looks}
    length = max(map(len, pages.values()), default=1)
    frames, layers = [[] for _ in range(length)], []

    def add(name, level, cels, flags):
        layers.append(layer(name, level, flags=flags))
        for i, picture in enumerate(cels):
            if picture:
                frames[i].append((linked if i and picture is cels[0] else cel)(len(layers) - 1, picture))
    add('sheet', 0, [{(x, y): pixel for y, row in enumerate(sheet) for x, pixel in enumerate(row) if pixel[3]}] * length, VISIBLE | LINKS)
    if looks:
        layers.append(layer('looks', group=True))
    for look, cels in pages.items():
        if len(cels) == 1:
            add(look, 1, cels, 0)
            continue
        layers.append(layer(look, 1, True, 0))
        still = {spot: pixel for spot, pixel in cels[0].items() if all(other.get(spot) == pixel for other in cels)}
        if still:
            add('still', 2, [still] * len(cels), VISIBLE | LINKS)
        add('moving', 2, [{spot: pixel for spot, pixel in one.items() if spot not in still} for one in cels], VISIBLE)
    see_through = any(pixel[3] < 255 for cels in pages.values() for one in cels for pixel in one.values())
    amount, colours = palette({pixel for row in sheet for pixel in row if pixel[3] == 255} | {(*c, 255) for c in frost if see_through})
    slices = [chunk(0x2022, struct.pack('<III', 1, 0, 0) + text(name) + struct.pack('<IiiII', 0, *at)) for name, *at in pictures]
    frames[0] = [colours, *layers, *slices, *frames[0]]
    save(path, size, size, frames, amount, max(looks.values(), default=0) * 50 or 100)


def write_film(path, high, ticks, name='banner'):
    """path: the PNG without its ending, whose frames of that height lie one below the other, each shown for some ticks. name: of its layer."""
    with open(path + '.png', 'rb') as f:
        w, h, rows = decode(f.read())
    amount, colours = palette({pixel for row in rows for pixel in row})
    frames = [[cel(0, {(x, y): pixel for y, row in enumerate(rows[top:top + high]) for x, pixel in enumerate(row)})] for top in range(0, h, high)]
    frames[0] = [colours, layer(name), *frames[0]]
    save(path, w, high, frames, amount, ticks * 50)


def save(path, w, h, frames, amount, milliseconds):
    frames[0].insert(0, chunk(0x2007, struct.pack('<HHI8x', 1, 0, 0)))
    body = b''.join(struct.pack('<IHHH2xI', sum(map(len, frame)) + 16, 0xF1FA, len(frame), milliseconds, len(frame)) + b''.join(frame) for frame in frames)
    head = struct.pack('<IHHHHHIHIIB3xHBBhhHH84x', 128 + len(body), 0xA5E0, len(frames), w, h, 32, 1, 100, 0, 0, 0, amount, 1, 1, 0, 0, 16, 16)
    with open(path + '.aseprite', 'wb') as f:
        f.write(head + body)
    print('wrote', path.rsplit('/', 1)[-1] + '.aseprite')

