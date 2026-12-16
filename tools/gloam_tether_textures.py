"""The Gloam Tether's placeholder art. Run: python3 -I tools/gloam_tether_textures.py [--force]

Keeps files that are there (they may have been repainted), unless --force.

textures/item/gloam_tether.png          vanilla's recovery compass in Gloam's colours
textures/gui/gloam_tether.png           the order screen, as the Gloam Gullet's (gullet_gui.py): the top left 178x191.
                                        The sprites are at the positions TetherScreen and TetherButton use:
    180,0    the button that turns the page, 18x18 each: off, hovered
    180,20   its icons, 8x8 each: to the links, back to the order
    0,194    Send to me, 162x18 each, one below the other: ready, hovered, disabled
textures/gui/gloam_tether_links.png     the links page, 178x181
"""
import os
import sys
import zipfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gullet_gui as gui  # noqa: E402
from drone_textures import png  # noqa: E402
from png_read import decode  # noqa: E402
from gullet_model import BLACK, BRIGHT, JAR, STREAKS, VIOLET, rgb  # noqa: E402

CLEAR = (0, 0, 0, 0)
LINKS = '.##..... #..#.... #..##... .##..#.. ..#..##. ...##..# ....#..# .....##.'
BACK = '...#.... ..##.... .####### ######## .####### ..##.... ...#.... ........'


def order():
    gui.clear()
    gui.panel(178, 191, [8, 131])
    gui.field(10, 18, 138)
    for i in range(9):
        for row in range(5):
            gui.well(8 + 18 * i, 38 + 18 * row)
        gui.well(8 + 18 * i, 140, gui.BRIGHT)
    for n in range(2):
        gui.button(180 + 18 * n, 0, 18, gui.BUTTONS[n])
    gui.icon(180, 20, LINKS)
    gui.icon(188, 20, BACK)
    off, hovered, ready, disabled = gui.BUTTONS
    for n, look in enumerate((ready, hovered, disabled)):
        gui.button(0, 194 + 18 * n, 162, look)
    return gui.img


def links():
    gui.clear()
    gui.panel(178, 181, [8, 25])
    for i in range(6):
        for n in range(2):
            gui.well(11 + 59 * (i % 3) + 19 * n, 36 + 25 * (i // 3), gui.BRIGHT)
    gui.inventory(98)
    return gui.img


def item():
    """Greys become violet, teals the streaks."""
    violets = [(20, BLACK), (40, VIOLET), (80, 0x40307A), (110, 0x5D4AA0), (140, 0x8672C8), (200, 0xB5A6E8), (256, 0xF1ECFF)]
    teals = [(70, BRIGHT), (120, 0x9C4A9A), (160, STREAKS[0]), (256, 0xFFC4F2)]

    def colour(p):
        r, g, b, a = p
        if not a:
            return CLEAR
        ramp = teals if b - r > 40 else violets
        return rgb(next(c for top, c in ramp if (r + g + b) / 3 < top))

    return [[colour(p) for p in row]
            for row in decode(zipfile.ZipFile(JAR).read('assets/minecraft/textures/item/recovery_compass_00.png'))[2]]


def main():
    for name, make in (('item/gloam_tether', item), ('gui/gloam_tether', order), ('gui/gloam_tether_links', links)):
        out = os.path.join(gui.TEXTURES, name + '.png')
        if os.path.exists(out) and '--force' not in sys.argv:
            print('kept', name)
            continue
        png(out, make())
        print('wrote', name)


if __name__ == '__main__':
    main()
