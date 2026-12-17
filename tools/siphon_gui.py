"""The Gloam Siphon screen's art: textures/gui/gloam_siphon.png (256x256), a placeholder to repaint. The same netherite
and dark pool as the Gloam Gullet's, whose mode buttons (textures/gui/gloam_gullet.png) the screen uses too. The screen
is the top left 178x150.

Run: python3 -I tools/siphon_gui.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gullet_gui as gui  # noqa: E402
from drone_textures import png  # noqa: E402

if __name__ == '__main__':
    gui.panel(178, 150, [8, 25])
    for i in range(2):
        gui.well(10 + 19 * i, 34, gui.BRIGHT)
    gui.well(55, 34, gui.BRIGHT)
    gui.inventory(67)
    png(os.path.join(gui.TEXTURES, 'gui', 'gloam_siphon.png'), gui.img)
