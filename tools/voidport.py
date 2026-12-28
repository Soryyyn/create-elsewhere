"""Paints the Voidport: a steel tunnel over a belt, held by eight corner pieces, with a door at each end, and the matter that a package
is made of while it comes out. Run: python3 -B -I tools/voidport.py [--force]

VoidportRenderer draws the tunnel from boxes of its own, so its look is one sheet (voidport.png) with its pictures at fixed places
(PLACES, the same numbers as in the renderer): the sides whole with the corner pieces on them, then what is inside, then what
moves. The item's model stands still and takes its pictures from the same sheet, so a repainted sheet changes both. A sheet that
is there is kept (it may have been repainted) unless --force."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pressure_models as pm  # noqa: E402
from painted import HOLE, IRON, STEEL, Pic, noise  # noqa: E402

VOID, STREAK = pm.VOID, pm.STREAK
PLACES = {'top': (0, 0), 'side': (16, 0), 'end': (32, 0), 'under': (48, 0), 'inner': (0, 24), 'lit_1': (16, 24), 'lit_2': (32, 24), 'door': (0, 40),
          'piece': (16, 40), 'piece_1': (24, 40), 'piece_2': (32, 40), 'piece_3': (40, 40)}
ROOF, TALL, SOCKET, CORNER, SUNK = 6, 21, (5, 7), 4, 0.5
"""The roof is 6 pixels thick; the walls reach 5 pixels below the block, round the belt's edge. In each wall is a socket for a piece of
Stabilized Matter, its upper left corner there on the picture. A corner piece is 4 pixels each way, and the plates between the
corner pieces lie half a pixel deeper at the sides, level with them on top."""
COLD = [0x22242C, 0x30343F, 0x424A57, 0x535E6D, 0x667382, 0x7C8A98, 0x99A8B3, 0xC1CDD5]
"""The doors' steel: bluer and darker than the frame's, so that a shut tunnel is not one grey."""
GLOW = [0x24123F, 0x3A1F72, 0x5530A6, 0x7540DC, 0x9A62FF, 0xB987FF, 0xD9BAFF, 0xFFFFFF]


def matter(w, h, seed, streaks=2):
    """Stabilized Matter: calm dark violet, lit from above, with a streak or two."""
    out = Pic(w, h, VOID, 4, round=False, seed=seed)
    for y in range(h):
        for x in range(w):
            out.tone(x, y, round(2.6 * (noise(x // 3, y // 2, seed) - 0.5)) + (2 if y == 0 else -2 if y == h - 1 else 0))
    for i in range(streaks):
        x, y = 1 + int(noise(i, 1, seed) * (w - 3)), 1 + int(noise(i, 2, seed) * (h - 2))
        out.put(x, y, STREAK[i % 4]).put(x + 1, y, STREAK[i % 4])
    return out


def drawn(rows, wash=None):
    """A picture drawn pixel by pixel: a digit is that tone of STEEL, a letter from "a" that tone of IRON, from "A" that one of COLD.
    "#" is a hole, "%" its upper edge, "." nothing. wash(x, y): how many tones lighter a plate ("d" or "D") is there."""
    out = Pic(len(rows[0]), len(rows))
    for y, row in enumerate(rows):
        assert len(row) == out.w, (y, row)
        for x, mark in enumerate(row):
            if mark == '.':
                continue
            if mark in '#%':
                out.put(x, y, HOLE if mark == '#' else 0x08080A)
                continue
            ramp, tone = (STEEL, int(mark)) if mark.isdigit() else (IRON, ord(mark) - ord('a')) if mark.islower() else (COLD, ord(mark) - ord('A'))
            out.put(x, y, ramp[max(0, min(len(ramp) - 1, tone + (wash(x, y) if wash and mark in 'dD' else 0)))])
    return out


def sheen(start):
    """Light that falls slantwise over a plate, in one broad and one thin stripe, as on Create's metals."""
    return lambda x, y: (1, 1, 1, 0, 0, 1, 0, 0, 0)[(x + y + start) % 9]


def pictures():
    """A steel frame with a bright edge runs from corner piece to corner piece, with ribbed plates of dark iron let into it; a steel
    holder is bolted to each side, with the piece of Stabilized Matter in its middle."""
    side = drawn(['5555' + '55555555' + '5555',
                  '5555' + '33333332' + '5555',
                  '5555' + 'aaaaaaaa' + '5555',
                  '5555' + 'dgbddgbd' + '5555',
                  '52aa' + 'cgbccgbc' + 'aa52',
                  '52bd' + 'dgbddgbd' + 'bd52',
                  '52gb' + '66666665' + 'gb52']
                 + ['52gb' + '6######4' + 'gb52'] * 6 +
                 ['52gb' + '54444443' + 'gb52',
                  '52gb' + 'aaaaaaaa' + 'gb52',
                  '52gb' + 'dgbddgbd' + 'gb52',
                  '52gb' + 'dgbddgbd' + 'gb52',
                  '5555' + 'dgbddgbd' + '5555',
                  '5555' + 'dgbddgbd' + '5555',
                  '5555' + '55555555' + '5555',
                  '5555' + '22222222' + '5555'])
    end = drawn(['5' * 16, '5555' + '33333332' + '5555', '5555' + 'aaaaaaaa' + '5555', '5555' + 'dddddddd' + '5555', '3aaadddddddddaaa', '3455555555555541']
                + ['25' + '.' * 12 + '51'] * 15, sheen(2))
    top = drawn(['5' * 16, '5555' + '33333332' + '5555', '5555' + 'aaaaaaaa' + '5555', '5555' + 'dddddddd' + '5555',
                 '53aa' + '66666665' + 'aa52'] + ['53ad' + '6' + '%' * 6 + '4' + 'ad52'] + ['53ad' + '6' + '%#####' + '4' + 'ad52'] * 5 + ['53ad' + '54444443' + 'ad52']
                + ['5555' + 'aaaaaaaa' + '5555', '5555' + 'dddddddd' + '5555', '5555' + '55555555' + '5555', '5555' + '22222222' + '5555'], sheen(1))
    inner = drawn(['a' * 16] + ['c%#ebbdbbdbbe%#c'] * 14 + ['b%#cbbbbbbbbc%#b'])
    foot = Pic(16, 16, IRON, 2, round=False, seed=9)
    under = Pic(16, 16).paste(foot.copy(0, 0, 16, 2), 0, 0).paste(foot.copy(0, 14, 16, 2), 0, 14)
    for picture in (side, end, top, under):
        for x in (0, 12):
            for y in (0, picture.h - 4):
                picture.paste(drawn(['6554', '5752', '5422', '4221']), x, y)
    return {'side': side, 'end': end, 'top': top, 'under': under, 'inner': inner,
            'piece': lump(0), 'piece_1': lump(1), 'piece_2': lump(2), 'piece_3': lump(3),
            'door': door(), 'lit_1': lit(inner, 0), 'lit_2': lit(inner, 2)}


def lump(bright):
    """The piece of Stabilized Matter in a wall, like the Foot Valve's cube: lit from above, with a streak and a speck of its
    colours. While the tunnel works it glows, in three steps."""
    out = Pic(6, 6)
    for y, row in enumerate(('877766', '73p332', '7pp322', '633232', '523g22', '422211')):
        for x, mark in enumerate(row):
            if bright:
                out.put(x, y, GLOW[7] if mark in 'pg' else GLOW[min(6, int(mark) // 2 + bright)])
            else:
                out.put(x, y, STREAK['pg'.index(mark)] if mark in 'pg' else VOID[int(mark)])
    return out


def lit(inner, bright):
    """The inside of a wall in the light of the matter between the doors: brightest in its middle."""
    out = Pic(inner.w, inner.h)
    for y in range(inner.h):
        for x in range(inner.w):
            rail = x in (1, 2, 13, 14)
            middle = 2 - int(abs(x - 7.5) // 3)
            out.put(x, y, GLOW[max(0, min(7, middle + bright + (x in (3, 6, 9, 12)) - rail * 2 + (4 < y < 12)))])
    return out


def door():
    """One plate of cold steel in a bright rim, lit from above like Create's vaults, a bolt in each corner and a few scratches, and a
    strip of leather along its foot that seals it."""
    out = drawn(['355555555553', '5AAAAAAAAAA3'] + ['5AFFFFFFFFB3', '5AFFFFFFFFB3', '5AFEEEEEEEB3', '5AEEEEEEEEB3', '5AEEEEEEEDB3', '5AEDDDDDDDB3',
                 '5ADDDDDDDDB3', '5ADDDDDDDDB3'] + ['344444444441', 'A' * 12, 'A' * 12])
    for x, y, long in ((4, 4, 2), (5, 7, 3)):
        for step in range(long):
            out.put(x + step, y, COLD[6 if y == 4 else 4])
    for x in (2, 9):
        for y in (2, 8):
            out.put(x, y, STEEL[6]).put(x, y + 1, COLD[0])
    for x in range(12):
        out.put(x, 11, pm.LEATHER[4 if x % 3 == 1 else 3]).put(x, 12, pm.LEATHER[1])
    return out


def sheet(name, places):
    """64 by 64 pixels, with each picture where it belongs. places: (name, (x, y), picture)."""
    rows = [[(0, 0, 0, 0)] * 64 for _ in range(64)]
    for _, (x0, y0), picture in places:
        for y, row in enumerate(picture.rows):
            rows[y0 + y][x0:x0 + len(row)] = row
    pm.save(name, rows)
    pm.source(name, [(label, *at, picture.w, picture.h) for label, at, picture in places])


def turning():
    """What a package is made of as the doors open: a column for whole, and for three steps in which it turns into the package below it,
    from its foot upward. A row for each side: across the belt, along it, from behind, above and below."""
    places = []
    for step in range(4):
        for f in range(5):
            picture = matter(12, 12, 20 + f, 3)
            for y in range(12):
                for x in range(12):
                    front = 12 - 3 * step + (noise(x // 2, f, 90) > 0.5)
                    if step and f < 3 and y >= front:
                        picture.put(x, y, (0, 0, 0, 0))
                    elif step and f < 3 and y == front - 1 and noise(x, f, 91 + step) > 0.55:
                        picture.put(x, y, STREAK[(x + f) % 4])
            places.append((f'{("across", "along", "behind", "above", "below")[f]} {step}', (12 * step, 12 * f), picture))
    sheet('voidport_matter', places)


def face(place, x, y, w, h):
    """So much of a picture, from there on it."""
    u, v = PLACES[place]
    return {'uv': [(u + x) / 4, (v + y) / 4, (u + x + w) / 4, (v + y + h) / 4], 'texture': '#all'}


def box(low, high, **faces):
    return {'from': list(low), 'to': list(high), 'faces': faces}


def model():
    """The tunnel standing still: a roof and two walls, the eight corner pieces that hold them, each the same on every side, and the
    piece of Stabilized Matter that shows in the socket of each wall."""
    s, c, far, wide, low = SUNK, CORNER, 16 - SUNK, 16 - 2 * SUNK, TALL - ROOF
    out = [box((s, 16 - ROOF, s), (far, 15.98, far), north=face('side', s, 0, wide, ROOF), south=face('side', s, 0, wide, ROOF), east=face('end', s, 0, wide, ROOF),
               west=face('end', s, 0, wide, ROOF), up=face('top', s, s, wide, wide), down=face('inner', s, s, wide, wide))]
    for a, b, outside, inside in ((s, 2, 'north', 'south'), (14, far, 'south', 'north')):
        out.append(box((s, 16 - TALL, a), (far, 16 - ROOF, b), **{
            outside: face('side', s, ROOF, wide, low), inside: face('inner', s, 0, wide, low), 'east': face('end', 16 - b, ROOF, b - a, low),
            'west': face('end', a, ROOF, b - a, low), 'down': face('under', s, a, wide, b - a)}))
    for east in (False, True):
        for south in (False, True):
            for high in (False, True):
                deep = c if high else 1.97
                x, y, z = 16 - c if east else 0, 16 - c if high else 16 - TALL, 16 - deep if south else 0
                out.append(box((x, y, z), (x + c, y + c, z + deep), north=face('side', 12 - x, 12 - y, c, c), south=face('side', x, 12 - y, c, c), up=face('top', x, 0, c, deep),
                               down=face('under', x, 0, c, deep), east=face('end', 16 - deep - z, 12 - y, deep, c), west=face('end', z, 12 - y, deep, c)))
    x, y = SOCKET
    out.append(box((x, 10 - y, s - 0.03), (x + 6, 16 - y, far + 0.03), north=face('piece', 0, 0, 6, 6), south=face('piece', 0, 0, 6, 6)))
    pm.write('models/block/voidport/item.json', {
        'parent': 'minecraft:block/block', 'textures': {'particle': pm.PARTICLE, 'all': f'{pm.ID}:block/voidport'},
        'display': pm.in_slot(0.54, 1.15), 'elements': out})
    pm.write('models/block/voidport/block.json', {'textures': {'particle': pm.PARTICLE}})


if __name__ == '__main__':
    sheet('voidport', [(name, PLACES[name], picture) for name, picture in pictures().items()])
    turning()
    model()
    pm.write('blockstates/voidport.json', {'variants': {'': {'model': f'{pm.ID}:block/voidport/block'}}})
    pm.item('voidport', 'voidport/item')
