"""The Buzzer screen's art: textures/gui/buzzer.png (256x256), a placeholder to repaint.

A hive box: a wooden frame with brass corners, a beeswax banner glazed with honey that drips over the top, the dark
hive inside (with a faint honeycomb) holding the stock, a wax shelf for the order, wax cells where the hive's bees buzz
(drawn by BuzzerScreen, one of each kind), a honey Send to me button over a plaque for the flight time, and the hive
entrance at the bottom. The honey tank on the left is a glass tube in brass; the honey in it is drawn by the screen.
Light comes from the top left: raised parts cast a shadow down and right, sunk ones are shaded inside.

The screen is the top 256x196; the sprites below it are at the positions BuzzerScreen uses:

    0,200  tab, 22x21           22,200  open tab, 22x21     48,200  Send to me hovered, 70x20
    164,200 / 170,200  network light on / off, 6x6
    0,224  a hive's row in the Hives tab, 184x20 (its icon cell at 1,1)
    186,224 / 196,224  unlink button / hovered, 9x9

Run: python3 -I tools/buzzer_gui.py [--preview out.png]
"""
import colorsys
import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from bee_palette import png_bytes, write  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures', 'gui', 'buzzer.png')


def hsv(h, s, v, a=255):
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360, s, v)
    return round(r * 255), round(g * 255), round(b * 255), a


# Ramps light to dark, hue-shifted: warm shades lean red as they darken.
WOOD = [hsv(36, .46, .88), hsv(31, .54, .78), hsv(26, .61, .66), hsv(20, .67, .52), hsv(14, .70, .38)]
HIVE = [hsv(26, .46, .44), hsv(22, .50, .37), hsv(18, .54, .31), hsv(14, .58, .25), hsv(10, .60, .19)]
HONEY = [hsv(50, .66, 1), hsv(42, .82, .98), hsv(34, .92, .88), hsv(26, .95, .70), hsv(19, .96, .50)]
WAX = [hsv(53, .18, 1), hsv(49, .28, .98), hsv(44, .38, .93), hsv(38, .48, .83), hsv(31, .56, .68)]
BRASS = [hsv(50, .34, 1), hsv(45, .58, .96), hsv(38, .70, .82), hsv(30, .76, .62), hsv(23, .80, .42)]
LINE = hsv(14, .62, .17)
CLEAR = (0, 0, 0, 0)

img = [[CLEAR] * 256 for _ in range(256)]


def px(x, y, c):
    if 0 <= x < 256 and 0 <= y < 256:
        img[y][x] = c


def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(x, y, c)


def shade(x0, y0, x1, y1, k):
    """Darkens what is drawn there already (a shadow), k the light left: 0.7 is a fair shadow."""
    for y in range(max(0, y0), min(256, y1)):
        for x in range(max(0, x0), min(256, x1)):
            r, g, b, a = img[y][x]
            if a:
                # shadows go a little cooler and redder in warm wood: hue-shift by keeping red longer
                img[y][x] = (round(r * (k + (1 - k) * .15)), round(g * k), round(b * k * .95), a)


def shadow(x0, y0, x1, y1, depth=2):
    """The shadow a raised box at x0..x1, y0..y1 casts down and to the right."""
    for d in range(depth):
        k = .52 + .2 * d
        shade(x0 + 1 + d, y1 + d, x1 + 1 + d, y1 + d + 1, k)
        shade(x1 + d, y0 + 1 + d, x1 + d + 1, y1 + d, k)


def bevel(x0, y0, x1, y1, fill, light, dark, line=LINE, inset=False, soft=None):
    """A box with a 1 px outline, lit from the top left (or sunk in, lit from the bottom right). soft: a second,
    softer ring inside for more depth."""
    rect(x0, y0, x1, y1, fill)
    top, bottom = (dark, light) if inset else (light, dark)
    rect(x0 + 1, y0 + 1, x1 - 1, y0 + 2, top)
    rect(x0 + 1, y0 + 1, x0 + 2, y1 - 1, top)
    rect(x0 + 1, y1 - 2, x1 - 1, y1 - 1, bottom)
    rect(x1 - 2, y0 + 1, x1 - 1, y1 - 1, bottom)
    if soft:
        top2, bottom2 = (soft[1], soft[0]) if inset else soft
        rect(x0 + 2, y0 + 2, x1 - 2, y0 + 3, top2)
        rect(x0 + 2, y0 + 2, x0 + 3, y1 - 2, top2)
        rect(x0 + 2, y1 - 3, x1 - 2, y1 - 2, bottom2)
        rect(x1 - 3, y0 + 2, x1 - 2, y1 - 2, bottom2)
    if line:
        rect(x0, y0, x1, y0 + 1, line)
        rect(x0, y1 - 1, x1, y1, line)
        rect(x0, y0, x0 + 1, y1, line)
        rect(x1 - 1, y0, x1, y1, line)


def gradient(x0, y0, x1, y1, ramp):
    """Top to bottom through the ramp."""
    for y in range(y0, y1):
        c = ramp[min(len(ramp) - 1, (y - y0) * len(ramp) // max(1, y1 - y0))]
        rect(x0, y, x1, y + 1, c)


def planks(x0, y0, x1, y1, ramp, height=7):
    """Boards across, each lit on its top edge, grain along it, butt joints staggered, a dark seam under it."""
    for y in range(y0, y1):
        row, at = (y - y0) // height, (y - y0) % height
        for x in range(x0, x1):
            joint = (x - x0 + row * 29) % 61 == 0
            if at == height - 1 or joint:
                c = ramp[4] if joint and at < height - 1 else ramp[3]
            elif at == 0:
                c = ramp[0]
            else:
                grain = (x * 3 + row * 17 + ((x + row * 5) // 9) * 7) % 23
                c = ramp[2] if grain in (5, 13) or at == height - 2 else ramp[1]
            px(x, y, c)


def honeycomb(x0, y0, x1, y1, base, wall, lit, size=7.0):
    """A faint honeycomb, pressed in: the walls where the two nearest cell middles are as near as each other, each wall
    lit on its lower side."""
    w, h = size * 1.732, size * 1.5
    walls = set()
    for y in range(y0, y1):
        for x in range(x0, x1):
            near = []
            j0 = int((y - y0) / h)
            for j in range(j0 - 1, j0 + 2):
                for i in range(int((x - x0) / w) - 1, int((x - x0) / w) + 2):
                    cx = x0 + i * w + (w / 2 if j % 2 else 0)
                    near.append((x - cx) ** 2 + (y - (y0 + j * h)) ** 2)
            near.sort()
            if near[1] ** .5 - near[0] ** .5 < 1.1:
                walls.add((x, y))
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(x, y, wall if (x, y) in walls else lit if (x, y - 1) in walls else base)


def brass_corner(x0, y0, flip_x, flip_y):
    """An L-shaped brass corner plate with a rivet, 9x9, and its shadow."""
    for dy in range(9):
        for dx in range(9):
            if dx > 3 and dy > 3:
                continue
            x = x0 + (8 - dx if flip_x else dx)
            y = y0 + (8 - dy if flip_y else dy)
            edge = dx == 0 or dy == 0 or (dx == 3 and dy > 3) or (dy == 3 and dx > 3) or dx == 8 or dy == 8
            lit = (dx if not flip_x else 8 - dx) + (dy if not flip_y else 8 - dy) < 6
            px(x, y, BRASS[4] if edge else BRASS[0] if lit and (dx < 2 or dy < 2) else BRASS[1] if lit else BRASS[2])
    rx, ry = x0 + (6 if flip_x else 2), y0 + (6 if flip_y else 2)
    px(rx, ry, BRASS[0])
    px(rx + 1, ry + 1, BRASS[4])


def drip(x, y0, length, wide=3):
    """Honey running down from y0: a strand, a round drop at the end, light on its left, shade on its right, and a
    soft shadow beside it."""
    shade(x + wide, y0 + 1, x + wide + 1, y0 + length + 3, .72)
    for y in range(y0, y0 + length):
        for dx in range(wide):
            px(x + dx, y, HONEY[0] if dx == 0 else HONEY[3] if dx == wide - 1 else HONEY[1])
    end = y0 + length
    for dy, (lo, hi) in enumerate(((-1, wide + 1), (-1, wide + 1), (0, wide))):
        for dx in range(lo, hi):
            c = HONEY[0] if (dx, dy) == (0, 0) else HONEY[3] if dx == hi - 1 or dy == 2 else HONEY[1]
            px(x + dx, end + dy, c)
    px(x - 1 + (wide + 1) // 2, end + 3, HONEY[4])


def long_hex(x0, y0, w, h, ramp, line):
    """A cell stretched long, like a honeycomb cell on its side: pointed ends, lit top, shaded bottom."""
    mid = (h - 1) / 2
    for dy in range(h):
        cut = round(abs(dy - mid) / mid * 3)
        c = ramp[0] if dy < 2 else ramp[1] if dy < h * .45 else ramp[2] if dy < h - 3 else ramp[3]
        for dx in range(cut, w - cut):
            edge = dx in (cut, w - cut - 1) or dy in (0, h - 1)
            px(x0 + dx, y0 + dy, line if edge else ramp[0] if dx == cut + 1 and dy < h - 3 else c)


def send(x0, y0, hover):
    """The Send to me button, 70x20 pointing right: a glossy honey bar (the hovered one brighter)."""
    ramp = [WAX[0], HONEY[0], HONEY[0], HONEY[1]] if hover else [HONEY[0], HONEY[1], HONEY[1], HONEY[2]]
    for dy in range(20):
        point = 6 - abs(dy - 9.5) if dy < 19 else 0
        end = 63 + int(max(0, point))
        c = ramp[0] if dy < 3 else ramp[1] if dy < 9 else ramp[2] if dy < 15 else ramp[3]
        for dx in range(end + 1):
            edge = dx == 0 or dy in (0, 19) or dx == end
            px(x0 + dx, y0 + dy, LINE if edge else HONEY[3] if dy == 18 or dx == end - 1 else
               WAX[0] if dy == 1 or dx == 1 else c)
    for x in range(x0 + 6, x0 + 58, 11):
        px(x, y0 + 3, WAX[0])
        px(x + 1, y0 + 3, WAX[0])


def screen():
    # the frame: a wooden hive box, lit on its top and left edges, brass on the corners
    rect(24, 14, 232, 196, LINE)
    planks(25, 15, 231, 195, WOOD)
    for row, k in ((1, .92), (4, .95), (6, .9), (9, .94), (12, .91), (15, .95), (17, .92), (20, .9), (23, .94)):
        shade(25, 15 + 7 * row, 231, 22 + 7 * row, k)
    # the whole box casts a soft shadow to its right onto whatever is behind the screen
    for d, a in enumerate((90, 55, 25)):
        rect(232 + d, 18 + d, 233 + d, 196, (20, 8, 4, a))
    rect(25, 15, 231, 16, WOOD[0])
    rect(25, 15, 26, 195, WOOD[0])
    rect(25, 194, 231, 195, WOOD[4])
    rect(230, 15, 231, 195, WOOD[4])
    for x0, y0, fx, fy in ((25, 15, 0, 0), (222, 15, 1, 0), (25, 186, 0, 1), (222, 186, 1, 1)):
        brass_corner(x0, y0, fx, fy)

    # the hive inside, where the stock is: dark wood with a pressed honeycomb, shaded under its top edge
    bevel(32, 15, 224, 118, HIVE[1], HIVE[3], HIVE[0], inset=True)
    honeycomb(34, 37, 222, 116, HIVE[1], HIVE[3], HIVE[0])
    # sunk deep: its top and left edges in shadow, fading in
    for d, k in enumerate((.5, .66, .8, .9)):
        shade(33 + d, 37 + d, 223, 38 + d, k)
        shade(33 + d, 38 + d, 34 + d, 117, k)
    rect(33, 36, 223, 37, HIVE[4])
    rect(33, 16, 223, 36, HIVE[2])
    shade(33, 16, 223, 18, .75)
    # its top bar: the network light's plate, the search slot, the waiting badge
    bevel(37, 17, 55, 35, BRASS[2], BRASS[0], BRASS[3], soft=(BRASS[1], BRASS[3]))
    shadow(37, 17, 55, 35, 1)
    bevel(41, 21, 51, 31, HIVE[4], HIVE[4], HIVE[2], line=BRASS[4], inset=True)
    bevel(62, 18, 195, 34, HIVE[4], HIVE[4], HIVE[2], line=LINE, inset=True)
    shade(63, 19, 194, 21, .7)
    for dx, dy in ((2, 0), (3, 0), (4, 0), (1, 1), (5, 1), (0, 2), (6, 2), (0, 3), (6, 3), (1, 4), (5, 4), (2, 5),
                   (3, 5), (4, 5)):
        px(66 + dx, 21 + dy, BRASS[1] if dx + dy < 5 else BRASS[2])
    for dx, dy in ((2, 2), (3, 2), (2, 3)):
        px(66 + dx, 21 + dy, WAX[0])
    for i in range(3):
        px(71 + i, 26 + i, BRASS[3])
        px(72 + i, 26 + i, BRASS[2])
    long_hex(199, 19, 23, 15, [HONEY[2], HONEY[3], HONEY[3], HONEY[4]], LINE)
    shadow(199, 19, 222, 34, 1)

    # the order shelf: beeswax with brass ends, nine sunk slots, its shadow on the tray
    bevel(28, 119, 228, 144, WAX[3], WAX[1], WAX[4], soft=(WAX[2], WAX[4]))
    for i in range(9):
        x0 = 38 + 20 * i
        bevel(x0, 122, x0 + 18, 140, WAX[2], WAX[4], WAX[0], line=WAX[4], inset=True)
        shade(x0 + 1, 123, x0 + 17, 125, .78)
        shade(x0 + 1, 123, x0 + 3, 139, .85)
    for x0 in (28, 220):
        bevel(x0, 118, x0 + 8, 145, BRASS[2], BRASS[0], BRASS[3], soft=(BRASS[1], BRASS[3]))
        for y in (123, 139):
            px(x0 + 3, y, BRASS[0])
            px(x0 + 4, y + 1, BRASS[4])
    rect(35, 145, 221, 151, HIVE[2])
    rect(35, 145, 221, 146, HIVE[4])
    shade(29, 145, 229, 147, .6)
    shade(29, 147, 229, 148, .8)

    # the bees' corner: honeycomb behind three wax cells, one per kind of bee (the screen draws them buzzing in it)
    bevel(32, 151, 157, 177, HIVE[2], HIVE[3], HIVE[1], inset=True)
    honeycomb(33, 152, 156, 176, HIVE[2], HIVE[4], HIVE[1], size=6)
    shade(33, 152, 156, 154, .7)
    for k in range(3):
        x0 = 36 + 40 * k
        long_hex(x0, 156, 38, 18, [WAX[0], WAX[1], WAX[2], WAX[3]], LINE)
        shade(x0 + 3, 174, x0 + 37, 175, .62)

    # Send to me, and under it a sunk plaque where the screen writes how long the bee takes
    send(160, 155, hover=False)
    shadow(160, 155, 224, 175, 2)
    bevel(161, 178, 226, 190, HIVE[3], HIVE[4], HIVE[1], line=LINE, inset=True)
    shade(162, 179, 225, 180, .65)

    # the hive's entrance at the bottom: a dark slit over a landing board, a bee walking in
    rect(58, 181, 146, 185, LINE)
    rect(59, 182, 145, 185, HIVE[4])
    shade(59, 182, 145, 183, .6)
    bevel(54, 185, 150, 190, WOOD[1], WOOD[0], WOOD[3])
    shadow(54, 185, 150, 190, 1)
    for dx, dy, c in ((0, 0, HONEY[1]), (1, 0, LINE), (2, 0, HONEY[1]), (3, 0, LINE), (1, -1, hsv(200, .1, 1, 220)),
                      (2, -1, hsv(200, .1, 1, 220)), (0, 1, LINE), (2, 1, LINE)):
        px(120 + dx, 183 + dy, c)

    # the honey tank: a glass tube between brass caps, sticking out on the left; empty, it shows dark glass with a
    # streak of light down it (the screen draws the honey, and the streak again over it)
    rect(3, 34, 24, 118, LINE)
    gradient(4, 38, 23, 114, [hsv(28, .5, .26), hsv(24, .55, .2), hsv(20, .6, .16), hsv(16, .62, .13)])
    rect(4, 38, 6, 114, hsv(32, .30, .46))
    rect(4, 38, 5, 114, hsv(36, .22, .58))
    rect(20, 38, 23, 114, hsv(22, .48, .26))
    rect(22, 38, 23, 114, hsv(16, .55, .18))
    rect(8, 38, 9, 114, hsv(30, .35, .34))
    shade(6, 38, 20, 41, .7)
    for y0, up in ((33, True), (113, False)):
        bevel(2, y0, 25, y0 + 6, BRASS[2], BRASS[0], BRASS[4], soft=(BRASS[1], BRASS[3]))
        rect(3, y0 + 2, 24, y0 + 3, BRASS[0] if up else BRASS[1])
    shadow(2, 33, 25, 119, 2)
    shade(3, 39, 24, 41, .7)

    # the banner: beeswax, lit on top, shaded below, glazed with honey, dripping, casting its shadow on the hive
    shadow(20, 1, 236, 16, 2)
    shade(21, 16, 237, 17, .65)
    bevel(20, 1, 236, 16, WAX[1], WAX[0], WAX[3], soft=(WAX[0], WAX[2]))
    rect(21, 13, 235, 15, WAX[3])
    rect(21, 14, 235, 15, WAX[4])
    for x0 in (16, 232):
        bevel(x0, 3, x0 + 8, 14, BRASS[2], BRASS[0], BRASS[3], soft=(BRASS[1], BRASS[3]))
        px(x0 + 3, 6, BRASS[0])
        px(x0 + 4, 7, BRASS[4])
    for x in range(21, 235):
        middle = abs(x - 128) / 107
        glaze = 3 + int(2 * middle + (math.sin(x * .45) + math.sin(x * .17 + 1)) * .8 * (.4 + middle))
        depth = max(2, glaze)
        for y in range(2, 2 + depth):
            px(x, y, HONEY[0] if y == 2 else HONEY[3] if y == 1 + depth else HONEY[1] if y < 4 else HONEY[2])
        shade(x, 2 + depth, x + 1, 3 + depth, .82)
    rect(20, 1, 236, 2, LINE)
    for x, length in ((30, 8), (44, 5), (205, 6), (221, 9)):
        drip(x, 5, length)
    for x, length in ((26, 10), (57, 4), (99, 2), (157, 3), (195, 8), (227, 5)):
        drip(x, 15, length)


def tab(x0, y0, open_):
    """A tab above the banner for a linked hive: wood, the open one wax and joined to the banner."""
    if open_:
        bevel(x0, y0, x0 + 22, y0 + 21, WAX[1], WAX[0], WAX[3], soft=(WAX[0], WAX[2]))
        rect(x0 + 1, y0 + 19, x0 + 21, y0 + 21, WAX[1])
    else:
        bevel(x0, y0, x0 + 22, y0 + 21, WOOD[2], WOOD[1], WOOD[4], soft=(WOOD[1], WOOD[3]))
        shade(x0 + 1, y0 + 17, x0 + 21, y0 + 21, .8)


def row_plate(x0, y0):
    """A linked hive's row in the Hives tab: a wax plate lying on the honeycomb, its icon in a sunk cell."""
    shadow(x0, y0, x0 + 184, y0 + 20, 1)
    bevel(x0, y0, x0 + 184, y0 + 20, WAX[2], WAX[0], WAX[4], soft=(WAX[1], WAX[3]))
    bevel(x0 + 1, y0 + 1, x0 + 19, y0 + 19, WAX[3], WAX[4], WAX[1], line=WAX[4], inset=True)
    shade(x0 + 2, y0 + 2, x0 + 18, y0 + 4, .8)


def unlink_button(x0, y0, hover):
    """A small brass button with a cross, red when hovered."""
    fill = hsv(6, .62, .86) if hover else BRASS[2]
    bevel(x0, y0, x0 + 9, y0 + 9, fill, hsv(16, .4, 1) if hover else BRASS[0], BRASS[4])
    for i in range(5):
        px(x0 + 2 + i, y0 + 2 + i, LINE)
        px(x0 + 6 - i, y0 + 2 + i, LINE)


def sprites():
    tab(0, 200, False)
    tab(22, 200, True)
    send(48, 200, hover=True)
    row_plate(0, 224)
    unlink_button(186, 224, False)
    unlink_button(196, 224, True)
    for x0, c in ((164, hsv(110, .70, .80)), (170, hsv(4, .75, .78))):
        bevel(x0, 200, x0 + 6, 206, c, hsv(0, 0, 1, 200), LINE, line=LINE)
        rect(x0 + 1, 201, x0 + 5, 205, c)
        px(x0 + 1, 201, (255, 255, 255, 220))


def main():
    screen()
    sprites()
    write(OUT, png_bytes(img))
    if '--preview' in sys.argv:
        k = 3
        out = []
        for y in range(222):
            row = []
            for x in range(256):
                p = img[y][x]
                bg = (90, 90, 110) if (x // 4 + y // 4) % 2 else (120, 120, 140)
                a = p[3] / 255
                c = tuple(round(p[i] * a + bg[i] * (1 - a)) for i in range(3)) + (255,)
                row += [c] * k
            for _ in range(k):
                out.append(list(row))
        write(sys.argv[sys.argv.index('--preview') + 1], png_bytes(out))


if __name__ == '__main__':
    main()
