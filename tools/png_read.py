"""A small PNG reader (palette, grey, RGB, RGBA; 8 bit or less) for the texture tools."""
import struct, sys, zipfile, zlib

def decode(data):
    """(width, height, rows of (r, g, b, a)) of the PNG bytes."""
    i, idat, pal, trns = 8, b'', None, None
    while i < len(data):
        n = struct.unpack('>I', data[i:i + 4])[0]
        k, c = data[i + 4:i + 8], data[i + 8:i + 8 + n]
        i += 12 + n
        if k == b'IHDR': w, h, depth, ct = struct.unpack('>IIBB', c[:10])
        elif k == b'IDAT': idat += c
        elif k == b'PLTE': pal = [tuple(c[j:j + 3]) for j in range(0, len(c), 3)]
        elif k == b'tRNS': trns = c
    clear = struct.unpack('>%dH' % (len(trns) // 2), trns) if trns and ct in (0, 2) else None
    raw = zlib.decompress(idat)
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ct]
    bits = channels * depth
    stride = (w * bits + 7) // 8
    bpp = max(1, bits // 8)
    rows, prev, p = [], bytearray(stride), 0
    for _ in range(h):
        f, line = raw[p], bytearray(raw[p + 1:p + 1 + stride]); p += 1 + stride
        for x in range(stride):
            a = line[x - bpp] if x >= bpp else 0; b = prev[x]; cc = prev[x - bpp] if x >= bpp else 0
            if f == 1: line[x] = (line[x] + a) & 255
            elif f == 2: line[x] = (line[x] + b) & 255
            elif f == 3: line[x] = (line[x] + (a + b) // 2) & 255
            elif f == 4:
                pp = a + b - cc; pa, pb, pc = abs(pp - a), abs(pp - b), abs(pp - cc)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else cc)) & 255
        prev = line
        px = []
        for x in range(w):
            if ct == 3:
                if depth == 8: idx = line[x]
                else:
                    per = 8 // depth; byte = line[x // per]; shift = 8 - depth * (x % per + 1)
                    idx = (byte >> shift) & ((1 << depth) - 1)
                al = trns[idx] if trns and idx < len(trns) else 255
                px.append(pal[idx] + (al,))
            elif ct == 6: px.append(tuple(line[x * 4:x * 4 + 4]))
            elif ct == 2:
                rgb = tuple(line[x * 3:x * 3 + 3])
                px.append(rgb + (0 if rgb == clear else 255,))
            elif ct == 4: px.append((line[x * 2],) * 3 + (line[x * 2 + 1],))
            elif ct == 0:
                per = 8 // depth; shift = 8 - depth * (x % per + 1); most = (1 << depth) - 1
                sample = (line[x // per] >> shift) & most
                g = sample * 255 // most
                px.append((g, g, g, 0 if (sample,) == clear else 255))
        rows.append(px)
    return w, h, rows

