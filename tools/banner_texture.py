"""Draws the banners in the mod's creative tab in the manner of Create Aeronautics' banners: a few big flat shapes that the frame cuts
off, coarsely dithered, and a left side that belongs to the scene but stays calm for the title, which CreativeBanner draws over it.
- vacuum: a Vacuum Line with a Vacuum Tank, a Vacuum Pump and a Condenser on it, frozen over more and more to the right.
- matter: a pool of Unstable Matter overhead; a strand leaves it and dives back in, a drop floats up again (palettes/unstable_matter.gpl).
- below_void: the way down from left to right: End stone, Driftstone with its strands, Umbrite, a ruin and Hadalite (palettes/void.gpl).

Writes textures/gui/creative_banner_<name>.png, FRAMES pictures of 162x18 (the width of the 9 item slots, a row high) one below the
other, and the .aseprite file to paint it in; tools/export_sheets.py makes the PNG from that again. Round each picture is a pixel wide
bevel sunk in like a slot's. It skips a banner that is already there (it may have been repainted); --force writes it anyway.
Run: python3 -B tools/banner_texture.py [--force]"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import aseprite  # noqa: E402
from png_write import hexc, png  # noqa: E402

GUI = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures', 'gui')
W, H = 160, 16
FRAMES, TICKS = 16, 4
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def threshold(x, y):
    return (BAYER[y % 4][x % 4] + .5) / 16


def ramp(colours, value, x, y):
    """The colour at value (0 to 1) of the way through them, dithered between two."""
    value = max(0, min(.9999, value)) * (len(colours) - 1)
    return colours[int(value) + (value % 1 > threshold(x, y))]


def scene(fill):
    return [[fill(x, y) for x in range(W)] for y in range(H)]


def put(img, x, y, colour):
    x, y = int(x), int(y)
    if 0 <= x < W and 0 <= y < H:
        img[y][x] = colour


def paint(img, spots, colour):
    for x, y in spots:
        put(img, x, y, colour(x, y) if callable(colour) else colour)


def box(x0, x1, y0=0, y1=H):
    return {(x, y) for x in range(x0, min(x1, W)) for y in range(y0, y1)}


def polygon(corners):
    def inside(x, y):
        hit = False
        for (xa, ya), (xb, yb) in zip(corners, corners[-1:] + corners[:-1]):
            if (ya > y) != (yb > y) and x < (xb - xa) * (y - ya) / (yb - ya) + xa:
                hit = not hit
        return hit
    return {(x, y) for x in range(W) for y in range(H) if inside(x + .5, y + .5)}


def edge(shape, dx, dy):
    """The spots of the shape with nothing of it next to them on that side."""
    return {(x, y) for x, y in shape if (x + dx, y + dy) not in shape}


def slope(points, x):
    """The height at x of a soft line through the points."""
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        if x0 <= x <= x1:
            t = (x - x0) / (x1 - x0)
            return y0 + (y1 - y0) * t * t * (3 - 2 * t)
    return points[-1][1]


METAL = [0x999CA3, 0x78777F, 0x636163, 0x535253, 0x403F43, 0x35343A, 0x2A2930]
SHINE = 0xBCC4C8
COPPER = [0xF2A57A, 0xDB7B52, 0xC05F3E, 0x97432F, 0x6E2D26]
FROST = [0xFFFFFF, 0xE4F6F8, 0xC0E1ED]
COLD = [0x2F3F6B, 0x3C5280, 0x4A689A, 0x5D80AE, 0x6C95BE, 0x7FAACC, 0x90BCD7]
TANK, COG = (83, 109), (123, 135)
FROST_FROM, CONDENSER = 109, 148


def vacuum(frame):
    turn = frame / FRAMES

    def air(x, y):
        value = (x - 50 - (y - 8) * .9) / 40
        if value <= 0:
            return COLD[(x % 4 == 0 and y % 4 == 1) or (x % 4 == 2 and y % 4 == 3)]
        if value >= 1:
            return 0x9FC8DF if (x + 2 * (y // 2 % 2)) % 4 == 0 and y % 2 == 0 else COLD[6]
        return ramp(COLD, value, x, y)

    def line(x0, x1):
        def shade(x, y):
            if (x - x0) % 4 == 3:
                return METAL[6]
            return METAL[min(6, [0, 1, 1, 2, 3, 3, 4, 4, 5, 6][y - 3] + ((x - x0) % 4 == 2))]
        return {(x, y) for x, y in box(x0, x1 + 1, 3, 13) if (x - x0) % 4 != 3 or 4 <= y < 12}, shade

    def flange(x0):
        def shade(x, y):
            if y == 1 or (x == x0 and y < 8):
                return SHINE
            return METAL[[0, 1, 2, 4][x - x0] if y < 12 else [2, 3, 4, 5][x - x0]]
        return box(x0, x0 + 4, 1, 15), shade

    def tank(x, y):
        x -= TANK[0]
        if x < 3:
            return [SHINE, METAL[0], METAL[1]][x]
        return METAL[x - 21 if x > 22 else [3, 4, 6, 6][(x - 3) % 4]]

    def barrel(x, y):
        return METAL[5 if x in (118, 139) else [0, 1, 1, 2, 3, 3, 4, 4, 5, 6][y - 3]]

    def cog(x, y):
        tooth = int((y - turn * 4) % 4)
        if x in (COG[0], COG[1] - 1):
            return METAL[6 if tooth >= 2 else 4]
        return ([0xD8DEE2, METAL[0], METAL[5], METAL[6]] if x < 131 else [METAL[0], METAL[1], METAL[6], METAL[6]])[tooth]

    def condenser(x, y):
        x -= CONDENSER
        if y >= 11:
            return METAL[6 if y == 11 else [1, 2, 3, 4, 4, 5][min(5, x // 2)]]
        return COPPER[min(4, (x >= 2) + (x >= 5) + (x >= 9) + 2 * (y % 4 == 2))]

    img = scene(air)
    parts = [line(62, 82), flange(58), flange(79), (box(*TANK), tank), line(112, 119), flange(109), (box(118, 140, 3, 13), barrel),
             (box(*COG), cog), line(140, 146), flange(144), (box(CONDENSER, W), condenser)]
    metal = set().union(*(spots for spots, _ in parts))
    for off in (1, 2):
        paint(img, {(x + off, y + off) for x, y in metal} - metal, COLD[3])
    for spots, shade in parts:
        paint(img, spots, shade)
    dial(img, 95.5, 7.5, math.radians(55 + 14 * math.sin(2 * math.pi * turn)))
    for x in range(FROST_FROM, W):
        if COG[0] <= x < COG[1]:
            continue
        rows = [y for y in range(H) if (x, y) in metal]
        cold = (x - 100) / 60
        cap = 2 + (x % 5 < 2) if x >= CONDENSER else 1 + int(cold * 3 * (.6 + .4 * math.sin(x * 1.7)) + .3)
        for y in range(cap):
            put(img, x, rows[0] + y, FROST[y > 0])
        if x >= CONDENSER or x * 7 % 5 < 2:
            put(img, x, rows[0] + cap, FROST[2])
        icicle = int([0, 0, 3, 1, 0, 2, 0, 4, 1, 0, 0, 2, 1][x % 13] * (.5 + cold) + .4)
        for y in range(icicle):
            put(img, x, rows[-1] + 1 + y, FROST[y == icicle - 1])
    for x, start in ((52, 3), (68, 12), (113, 7)):
        y = int((start + turn * 18) % 18 - 1) - 1
        flake = {(x + 1, y), (x, y + 1), (x + 2, y + 1), (x + 1, y + 2)}
        paint(img, flake - metal, FROST[1])
        paint(img, {(x + 1, y + 1)} - metal, FROST[0])
    return img


def dial(img, cx, cy, angle):
    for x, y in box(*TANK):
        far = math.hypot(x - cx, y - cy)
        if far < 5.7:
            put(img, x, y, 0xF2E6C4 if y < 11 else 0xD8C79C)
        elif far < 7.6:
            put(img, x, y, METAL[6] if far >= 6.9 else SHINE if x + y < cx + cy else METAL[1])
    for i in range(5):
        put(img, round(cx - .5 + math.sin(angle) * i), round(cy + 1.5 - math.cos(angle) * i), 0xC4342E)
        mark = math.radians(30 * i - 60)
        put(img, round(cx + math.sin(mark) * 4.6), round(cy - math.cos(mark) * 4.6), 0x6B5B45)
    paint(img, box(95, 97, 9, 11), METAL[6])


GLOW = [0x2B195B, 0x3D2482, 0x52309E, 0x6A48C4, 0x8E6FE0, 0xC77BE0, 0xF773DB]
BLACK, RIM, LIT = 0x0F0C18, 0x6A48C4, 0xB9A4F4
PINK, MINT, CYAN, PEACH = 0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B
POOL = [(54, 17), (62, 13), (70, 8), (80, 3.2), (92, 2.2), (104, 1.4), (116, 2), (128, 3.4), (140, 2.2), (150, 2.6), (160, 5)]
SPOTS = [(66, 3, PINK, 0), (73, 5, MINT, 2), (60, 9, CYAN, 4), (99, 10, PINK, 1), (107, 11, CYAN, 3), (144, 10, MINT, 0), (122, 1, PEACH, 5),
         (151, 1, PINK, 2)]


def matter(frame):
    turn = 2 * math.pi * frame / FRAMES
    img = scene(lambda x, y: ramp(GLOW, .18 + y / 15 * .62 + .16 * math.exp(-((x - 112) / 26) ** 2), x, y))
    paint(img, {(x, y) for x, y in box(60, W) if y <= int(3 + 1.6 * math.sin(x * .11 + 1) + 1.2 * math.sin(x * .27 + .5 * math.sin(turn)))}, GLOW[1])
    body = {(x, y) for x, y in box(0, W) if x < POOL[0][0] or y <= slope(POOL, x) + .5 * math.sin(x * .35 + turn)}
    for i in range(120):
        along = i / 119
        x, y = 82 + 40 * along, 12.9 * max(0, math.sin(math.pi * along)) ** .85 - 1
        thick = 1.7 + 1.5 * math.sin(math.pi * along) + .5 * math.sin(3 * math.pi * along - turn)
        body |= {(a, b) for a, b in box(max(0, int(x - 5)), int(x + 6)) if math.hypot(a + .5 - x, b + .5 - y) < thick}
    middle = 9.6 - 1.3 * math.sin(turn)
    for x, y in box(135, 154):
        down = y + .5 - middle
        if abs(x + .5 - 144) < (4.2 * math.sqrt(max(0, 1 - (down / 4.2) ** 2)) if down > -1.5 else 3.9 + (down + 1.5) * 1.15):
            body.add((x, y))

    def fluid(x, y):
        return 0x231747 if (y * 5 + x // 5 * 3) % 11 == 0 else 0x1B1433 if (y * 7 + x // 4 * 5) % 13 == 0 else BLACK
    paint(img, body, fluid)
    paint(img, {(x, y) for x, y in edge(body, 0, 1) | edge(body, 1, 0) | edge(body, -1, 0) if 0 < x < W - 1 and y < H - 1}, RIM)
    paint(img, {(x, y) for x, y in edge(body, -1, 0) & edge(body, 0, -1) if x and y}, LIT)
    for x, y, colour, later in SPOTS:
        if (x, y) in body and (frame + later * FRAMES // 6) % FRAMES < FRAMES * .7:
            paint(img, {(x, y), (x + 1, y)}, colour)
    for x, start, size in ((78, 2, 2), (127, 9, 2), (134, 5, 1), (154, 12, 2), (91, 7, 1)):
        y = int(15 - (start + frame * 16 / FRAMES) % 16)
        if (x, y) not in body:
            paint(img, {(x + a, y + b) for a in range(size) for b in range(size)}, BLACK if size == 2 else 0x231747)
    return img


END_STONE = [0xF6FABD, 0xEEF6B4, 0xDEE6A4, 0xD5DA94, 0xCDC68B]
TO_DRIFTSTONE = [0xCDC68B, 0xB0A68D, 0x968AAA, 0x877A9F, 0x746890, 0x5E5279]
MOSS = [0x206C88, 0x2F8D96, 0x55B8AE]
SHALLOWS = [0x2F8D96, 0x206C88, 0x1A5279, 0x163C66, 0x12294F, 0x0E1A3D, 0x0B0914]
HORIZON = [0x07040A, 0x0A2030, 0x073A44, 0x0C5F5B, 0x1C8F70, 0x3CC886]
UMBRITE = [0xFFF6CF, 0xF9B45A, 0xEE8A3E, 0x9E3526]
HADALITE = [0xF4FFE4, 0x78EFA4, 0x3CC886, 0x0C5F5B]
CLIFF = [(58, 17), (64, 14), (69, 10.5), (76, 9), (82, 5), (89, 3.5), (94, 0), (95, -2)]
STRANDS = [(66, 2, False), (71, 4, False), (77, 6, True), (81, 4, False), (85, 6, False), (90, 5, True)]
ARCH = 128.5, 10


def below_void(frame):
    turn = 2 * math.pi * frame / FRAMES

    def depth(x, y):
        if x < 104 or (x < 114 and (114 - x) / 10 > threshold(x, y)):
            return ramp(SHALLOWS, (x - 62) / 42 + .1 * y / 15, x, y)
        return ramp(HORIZON, max(0, (y - 1) / 12.5 * min(1, (x - 104) / 14) * (1 - .35 * max(0, (x - 140) / 20)) + .03 * math.sin(turn)), x, y)

    def stone(x, y):
        fade = (x + y * .7 - 63) / 21
        if fade > 0:
            return ramp(TO_DRIFTSTONE, fade, x, y)
        blot = math.sin(x * .55 + 2.1 * math.sin(y * .5)) + math.sin(y * .9 + 1.7 * math.sin(x * .31 + 1)) + .6 * math.sin(x * .23 - y * .7) - .05 * (y - 8)
        if -fade / .35 < threshold(x, y):
            return END_STONE[4]
        return END_STONE[sum(blot <= step for step in (1.75, .75, -.65, -1.45))]

    img = scene(depth)
    arch(img)
    rock = polygon([(93, -1), (117, -1), (115, 2), (111, 3), (108, 5), (103, 5), (99, 3), (95, 2)])
    paint(img, rock, lambda x, y: ramp([0x4C4072, 0x342B53, 0x231D3D], y / 5 + .1 * math.sin(x), x, y))
    paint(img, edge(rock, 0, 1), 0x16112A)
    for x, y, high, wide, lean in ((101, 3, 7, 3, -3), (110, 2, 8, 3, 3), (105, 3, 12, 5, 0)):
        crystal(img, x, y, high, wide, lean, UMBRITE, 1, .3)
    paint(img, {(98, 2), (103, 3), (108, 4), (112, 2), (107, 1)}, UMBRITE[3])
    floor = {(x, y) for x, y in box(108, W) if y >= round(15.4 - 1.6 * max(0, min(1, (x - 136) / 10)) - .4 * math.sin(x * .5))}
    paint(img, floor, 0x140A15)
    paint(img, edge(floor, 0, -1), 0x57263A)
    for x, high, wide, lean in ((149, 8, 4, -5), (157, 10, 4, 3), (153, 15, 5, -1)):
        crystal(img, x, 15, high, wide, lean, HADALITE, -1, .62)
    cliff = {(x, y) for x, y in box(0, 95) if x < CLIFF[0][0] or y <= slope(CLIFF, x) + .7 * math.sin(x * 1.1)}
    paint(img, cliff, stone)
    for x, y in edge(cliff, 0, 1):
        if y < H - 1:
            put(img, x, y, MOSS[2])
            put(img, x, y - 1, MOSS[x % 3 > 0])
            if x % 5 == 0:
                put(img, x, y - 2, MOSS[0])
    for x, long, globe in STRANDS:
        top = max((y for a, y in cliff if a == x), default=0)
        swing = round(.6 * math.sin(turn + x))
        for i in range(1, long + 1):
            put(img, x + (swing if i > long * .6 else 0), top + i, MOSS[2 if i < long - 1 else 1])
        if globe:
            x, y = x + swing, top + long + 1
            paint(img, {(x, y - 1), (x - 1, y), (x, y + 1)}, 0xEE62C4)
            paint(img, {(x - 1, y + 1), (x + 1, y + 1)}, 0xC63AA6)
            put(img, x, y, 0xFFD9EC)
            put(img, x + 1, y, 0xFF97D6)
    for x, start, colour in ((97, 3, 0xA8EDD6), (101, 12, UMBRITE[2]), (113, 6, UMBRITE[2]), (129, 1, HADALITE[1]), (134, 9, 0xBDFDC4)):
        put(img, x, 15 - (start + frame * 16 / FRAMES) % 16, colour)
    return img


def arch(img):
    """A round arch of Tidestone, a piece broken out of it."""
    def stands(x, y):
        dx, dy = x + .5 - ARCH[0], y + .5 - ARCH[1]
        if dy > 0:
            return 7.5 <= abs(dx) < 12.5
        return math.hypot(dx / 12.5, dy / 10) < 1 <= math.hypot(dx / 7.5, dy / 6.2) and not .3 < math.atan2(-dy, dx) < .86

    def bricks(x, y):
        dx, dy = x + .5 - ARCH[0], y + .5 - ARCH[1]
        return 0x381A2B if int(y // 3 if dy > 0 else math.atan2(-dy, dx) / .42) % 2 else 0x221122
    ruin = {spot for spot in box(112, 146) if stands(*spot)} | {(139, 2), (140, 2), (139, 3), (140, 3), (141, 3), (143, 5), (144, 5), (143, 6), (144, 6)}
    paint(img, ruin, bricks)
    lit = edge(ruin, 0, 1) | {spot for spot in edge(ruin, 1, 0) if spot[0] < ARCH[0]} | {spot for spot in edge(ruin, -1, 0) if spot[0] > ARCH[0]}
    paint(img, {(x, y) for x, y in lit if y < H - 1}, 0x7C3349)


def crystal(img, x, y, high, wide, lean, colours, way, neck):
    """From its foot at x, y down (way 1) or up (-1), its tip that far aside; it narrows from the neck on."""
    for i in range(high):
        along = i / (high - 1)
        middle, half = x + lean * along, wide / 2 * min(1, (1 - along) / (1 - neck))
        left = round(middle - half)
        right = max(left + 1, round(middle + half))
        for a in range(left, right):
            across = (a - left) / (right - left)
            put(img, a, y + way * i, colours[0 if a == left and along > .2 else 1 if across < .45 else 2 if across < .8 else 3])


def framed(img):
    dark, light, corner = 0x373737, 0xFFFFFF, 0x8B8B8B
    rows = [[dark] * (W + 1) + [corner]] + [[dark] + row + [light] for row in img] + [[corner] + [light] * (W + 1)]
    return [[hexc(colour) for colour in row] for row in rows]


def main():
    for name, draw in (('vacuum', vacuum), ('matter', matter), ('below_void', below_void)):
        path = os.path.join(GUI, f'creative_banner_{name}')
        if os.path.exists(path + '.png') and '--force' not in sys.argv:
            print('kept', name)
            continue
        png(path + '.png', [row for frame in range(FRAMES) for row in framed(draw(frame))])
        aseprite.write_film(path, H + 2, TICKS)


if __name__ == '__main__':
    main()
