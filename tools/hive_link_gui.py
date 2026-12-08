"""The Hive Link screen's art: textures/gui/hive_link.png (256x256), a placeholder to repaint.

A hive box: a light wooden frame with brass corners, a beeswax banner glazed with honey that drips over the top, the
dark hive inside (with a faint honeycomb) holding the stock, a wax shelf for the order, honeycomb cells for the bees and
a honey Send to me button. The honey tank on the left is a glass tube in brass; the honey in it (and its bubbles) is
drawn by HiveLinkScreen. The screen is the top 256x196; the sprites below it are at the positions HiveLinkScreen uses:

    0,200  tab, 22x21           22,200  open tab, 22x21     58,200  Send to me hovered, 70x20
    128,200 / 140,200 / 152,200 / 176,200  bee icons (plain, Nether, End, Sculk), 12x12
    164,200 / 170,200  network light on / off, 6x6

Run: python3 -I tools/hive_link_gui.py [--preview out.png]
"""
import colorsys
import math
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from bee_palette import png_bytes, write  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(REPO, 'src', 'main', 'resources', 'assets', 'create_sticky', 'textures', 'gui', 'hive_link.png')


def hsv(h, s, v, a=255):
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360, s, v)
    return round(r * 255), round(g * 255), round(b * 255), a


# Ramps light to dark, hue-shifted: warm shades lean red as they darken.
WOOD = [hsv(36, .46, .88), hsv(31, .54, .78), hsv(26, .61, .66), hsv(20, .67, .52), hsv(14, .70, .38)]
HIVE = [hsv(26, .46, .44), hsv(22, .50, .37), hsv(18, .54, .31), hsv(14, .58, .25), hsv(10, .60, .19)]
HONEY = [hsv(50, .66, 1), hsv(42, .82, .98), hsv(34, .92, .88), hsv(26, .95, .70), hsv(19, .96, .50)]
WAX = [hsv(53, .18, 1), hsv(49, .28, .98), hsv(44, .38, .93), hsv(38, .48, .83), hsv(31, .56, .68)]
BRASS = [hsv(50, .34, 1), hsv(45, .58, .96), hsv(38, .70, .82), hsv(30, .76, .62), hsv(23, .80, .42)]
GLASS = [hsv(196, .10, .95, 170), hsv(30, .55, .16)]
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


def bevel(x0, y0, x1, y1, fill, light, dark, line=LINE, inset=False):
    """A box with a 1 px outline, lit from the top left (or sunk in, lit from the bottom right)."""
    rect(x0, y0, x1, y1, fill)
    top, bottom = (dark, light) if inset else (light, dark)
    rect(x0 + 1, y0 + 1, x1 - 1, y0 + 2, top)
    rect(x0 + 1, y0 + 1, x0 + 2, y1 - 1, top)
    rect(x0 + 1, y1 - 2, x1 - 1, y1 - 1, bottom)
    rect(x1 - 2, y0 + 1, x1 - 1, y1 - 1, bottom)
    if line:
        rect(x0, y0, x1, y0 + 1, line)
        rect(x0, y1 - 1, x1, y1, line)
        rect(x0, y0, x0 + 1, y1, line)
        rect(x1 - 1, y0, x1, y1, line)


def planks(x0, y0, x1, y1, ramp, height=6, seed=0):
    """Boards across, grain along them, a dark seam between."""
    for y in range(y0, y1):
        row = (y - y0) // height
        for x in range(x0, x1):
            if (y - y0) % height == height - 1:
                c = ramp[3]
            else:
                grain = (x * 3 + row * 17 + seed + ((x + row * 5) // 9) * 7) % 23
                c = ramp[0] if grain == 0 else ramp[2] if grain in (5, 13) else ramp[1]
            px(x, y, c)


def honeycomb(x0, y0, x1, y1, base, wall, size=7.0):
    """A faint honeycomb: the walls where the two nearest cell middles are as near as each other."""
    w, h = size * 1.732, size * 1.5
    for y in range(y0, y1):
        for x in range(x0, x1):
            near = []
            j0 = int((y - y0) / h)
            for j in range(j0 - 1, j0 + 2):
                for i in range(int((x - x0) / w) - 1, int((x - x0) / w) + 2):
                    cx = x0 + i * w + (w / 2 if j % 2 else 0)
                    cy = y0 + j * h
                    near.append((x - cx) ** 2 + (y - cy) ** 2)
            near.sort()
            px(x, y, wall if near[1] ** .5 - near[0] ** .5 < 1.1 else base)


def brass_corner(x0, y0, flip_x, flip_y):
    """An L-shaped brass corner plate with a rivet, 9x9."""
    for dy in range(9):
        for dx in range(9):
            if dx > 3 and dy > 3:
                continue
            x = x0 + (8 - dx if flip_x else dx)
            y = y0 + (8 - dy if flip_y else dy)
            edge = dx == 0 or dy == 0 or (dx == 3 and dy > 3) or (dy == 3 and dx > 3) or dx == 8 or dy == 8
            px(x, y, BRASS[3] if edge else BRASS[1] if dx + dy < 5 else BRASS[2])
    rx, ry = x0 + (6 if flip_x else 2), y0 + (6 if flip_y else 2)
    px(rx, ry, BRASS[0])
    px(rx + 1, ry + 1, BRASS[4])


def drip(x, y0, length, wide=3):
    """Honey running down from y0: a strand, a round drop at the end, light on its left, shade on its right."""
    for y in range(y0, y0 + length):
        for dx in range(wide):
            px(x + dx, y, HONEY[0] if dx == 0 else HONEY[3] if dx == wide - 1 else HONEY[1])
    end = y0 + length
    for dy, (lo, hi) in enumerate(((-1, wide + 1), (-1, wide + 1), (0, wide))):
        for dx in range(lo, hi):
            c = HONEY[0] if (dx, dy) == (0, 0) else HONEY[3] if dx == hi - 1 or dy == 2 else HONEY[1]
            px(x + dx, end + dy, c)
    px(x - 1 + (wide + 1) // 2, end + 3, HONEY[4])


def long_hex(x0, y0, w, h, fill, light, dark, line):
    """A cell stretched long: a box with pointed ends, like a honeycomb cell on its side."""
    mid = (h - 1) / 2
    for dy in range(h):
        cut = round(abs(dy - mid) / mid * 3)
        for dx in range(cut, w - cut):
            edge = dx in (cut, w - cut - 1) or dy in (0, h - 1)
            shade = light if dy < 2 or dx < cut + 2 else dark if dy > h - 3 or dx > w - cut - 3 else fill
            px(x0 + dx, y0 + dy, line if edge else shade)


def screen():
    # the frame: a light wooden hive box with brass corners
    rect(24, 14, 232, 196, LINE)
    planks(25, 15, 231, 195, WOOD, height=7)
    for x0, y0, fx, fy in ((25, 15, 0, 0), (222, 15, 1, 0), (25, 186, 0, 1), (222, 186, 1, 1)):
        brass_corner(x0, y0, fx, fy)

    # the hive inside, where the stock is: dark wood with a faint honeycomb
    bevel(32, 15, 224, 118, HIVE[1], HIVE[3], HIVE[0], inset=True)
    honeycomb(34, 37, 222, 116, HIVE[1], HIVE[2])
    rect(33, 36, 223, 37, HIVE[3])
    # its top bar: the network light's plate, the search slot, the waiting badge
    bevel(37, 17, 55, 35, BRASS[2], BRASS[0], BRASS[3])
    bevel(41, 21, 51, 31, HIVE[4], HIVE[4], HIVE[2], line=BRASS[4], inset=True)
    bevel(62, 18, 195, 34, HIVE[3], HIVE[4], HIVE[1], line=HIVE[4], inset=True)
    # a brass magnifier at the start of the search slot
    for dx, dy in ((2, 0), (3, 0), (4, 0), (1, 1), (5, 1), (0, 2), (6, 2), (0, 3), (6, 3), (1, 4), (5, 4), (2, 5),
                   (3, 5), (4, 5)):
        px(66 + dx, 21 + dy, BRASS[1])
    for dx, dy in ((2, 2), (3, 2), (2, 3)):
        px(66 + dx, 21 + dy, WAX[0])
    for i in range(3):
        px(71 + i, 26 + i, BRASS[3])
        px(72 + i, 26 + i, BRASS[2])
    long_hex(199, 19, 23, 15, HONEY[3], HONEY[2], HONEY[4], LINE)

    # the order shelf: beeswax with brass ends, nine slots
    bevel(28, 119, 228, 144, WAX[3], WAX[1], WAX[4])
    for x0 in (28, 220):
        bevel(x0, 118, x0 + 8, 145, BRASS[2], BRASS[0], BRASS[3])
        px(x0 + 3, 124, BRASS[0])
        px(x0 + 3, 138, BRASS[0])
    for i in range(9):
        bevel(38 + 20 * i, 122, 56 + 20 * i, 140, WAX[2], WAX[4], WAX[0], line=WAX[4], inset=True)
    # under the shelf a little tray, and the bees' honeycomb
    rect(35, 145, 221, 151, HIVE[2])
    rect(35, 145, 221, 146, HIVE[4])
    bevel(32, 151, 166, 177, HIVE[2], HIVE[3], HIVE[1], inset=True)
    honeycomb(33, 152, 165, 176, HIVE[2], HIVE[3], size=6)
    for k in range(4):
        long_hex(36 + 33 * k, 156, 31, 18, WAX[1], WAX[0], WAX[3], LINE)

    # the hive's entrance at the bottom: a dark slit over a landing board, a bee walking in
    rect(58, 181, 146, 185, LINE)
    rect(59, 182, 145, 185, HIVE[4])
    rect(59, 182, 145, 183, hsv(10, .6, .1))
    bevel(54, 185, 150, 190, WOOD[1], WOOD[0], WOOD[3])
    for dx, dy, c in ((0, 0, HONEY[1]), (1, 0, LINE), (2, 0, HONEY[1]), (3, 0, LINE), (1, -1, hsv(200, .1, 1, 220)),
                      (2, -1, hsv(200, .1, 1, 220)), (0, 1, LINE), (2, 1, LINE)):
        px(120 + dx, 183 + dy, c)

    # Send to me: a honey button pointing right
    send(170, 155, hover=False)

    # the honey tank: a glass tube in brass, sticking out on the left
    bevel(3, 34, 23, 118, GLASS[1], GLASS[1], GLASS[1])
    rect(4, 38, 6, 114, hsv(30, .35, .40))
    rect(20, 38, 22, 114, hsv(24, .45, .28))
    rect(6, 38, 20, 114, GLASS[1])
    rect(7, 38, 8, 114, hsv(30, .40, .24))
    for y0 in (34, 114):
        bevel(2, y0, 24, y0 + 4, BRASS[2], BRASS[0], BRASS[3])
    for y in range(46, 114, 12):
        rect(17, y, 20, y + 1, hsv(40, .25, .55))

    # the banner: beeswax glazed with honey, dripping over the top
    bevel(20, 1, 236, 16, WAX[1], WAX[0], WAX[3])
    for x0 in (16, 232):
        bevel(x0, 3, x0 + 8, 14, BRASS[2], BRASS[0], BRASS[3])
    # honey poured over the top: a glaze, thicker towards the ends (the title is in the middle), running down
    for x in range(21, 235):
        middle = abs(x - 128) / 107
        glaze = 3 + int(2 * middle + (math.sin(x * .45) + math.sin(x * .17 + 1)) * .8 * (.4 + middle))
        for y in range(2, 2 + max(2, glaze)):
            px(x, y, HONEY[0] if y == 2 else HONEY[3] if y == 1 + max(2, glaze) else HONEY[1])
    rect(20, 1, 236, 2, LINE)
    for x, length in ((30, 8), (44, 5), (205, 6), (221, 9)):
        drip(x, 5, length)
    # and over the banner's edge onto the hive below
    for x, length in ((26, 10), (57, 4), (99, 2), (157, 3), (195, 8), (227, 5)):
        drip(x, 15, length)


def send(x0, y0, hover):
    """The Send to me button, 70x20 with a point on the right (the hover one lighter)."""
    body, light, dark = (HONEY[0], WAX[0], HONEY[2]) if hover else (HONEY[1], HONEY[0], HONEY[3])
    for dy in range(20):
        point = 6 - abs(dy - 9.5) if dy < 19 else 0
        end = 63 + int(max(0, point))
        for dx in range(end + 1):
            edge = dx == 0 or dy in (0, 19) or dx == end
            px(x0 + dx, y0 + dy, LINE if edge else light if dy < 3 or dx < 2 else dark if dy > 16 else body)
    if not hover:
        for x in range(x0 + 4, x0 + 60, 9):
            px(x, y0 + 2, WAX[0])


def tab(x0, y0, open_):
    """A tab above the banner for a linked hive: wood, the open one lighter and joined to the banner."""
    fill, light, dark = (WAX[1], WAX[0], WAX[3]) if open_ else (WOOD[2], WOOD[1], WOOD[4])
    bevel(x0, y0, x0 + 22, y0 + 21, fill, light, dark)
    if open_:
        rect(x0 + 1, y0 + 19, x0 + 21, y0 + 21, fill)


# Bee icons, 12x12: wings, a striped body facing right, an eye, a stinger.
BEE = [
    '...ww.ww....',
    '..wWWwWWw...',
    '...wwwww....',
    '..ooooooooo.',
    '.oFFBFFBFFFo',
    'sFFFBFFBFFEo',
    '.oFFBFFBFFFo',
    '..ooooooooo.',
    '...l..l..l..',
    '............',
]
KINDS = {  # fur, band
    128: (hsv(46, .72, .98), hsv(20, .70, .35)),   # plain
    140: (hsv(356, .75, .85), hsv(345, .70, .32)),  # Nether
    152: (hsv(55, .20, .96), hsv(278, .55, .55)),   # End
    176: (hsv(192, .62, .48), hsv(208, .55, .14)),  # Sculk
}


def bee_icon(x0, fur, band, eye=None):
    for dy, row in enumerate(BEE):
        for dx, ch in enumerate(row):
            c = {'w': hsv(200, .10, 1, 230), 'W': hsv(200, .04, 1, 150), 'o': LINE, 'F': fur, 'B': band,
                 'E': eye or LINE, 's': LINE, 'l': LINE}.get(ch)
            if c:
                px(x0 + dx, 201 + dy, c)


def sprites():
    tab(0, 200, False)
    tab(22, 200, True)
    send(58, 200, hover=True)
    for x0, (fur, band) in KINDS.items():
        bee_icon(x0, fur, band, eye=hsv(184, .8, 1) if x0 == 176 else None)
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
