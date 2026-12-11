"""Glint sprites, a 7x7 twinkle played in and out (particles/<name>.json lists the frames):
- grease_glint_0..3.png, in the wax palette (palettes/molten_wax.gpl): a GreaseGlintParticle on a greased machine's face;
- quick_ox_mist_0..3.png, in the Swiftness potion's colours (33EBFF, hue-shifted): a QuickOxMistParticle in a spray.
It skips a sprite that is already there (it may have been repainted). Run: python3 -I tools/grease_particles.py"""
import os
import struct
import sys
import zlib

sys.dont_write_bytecode = True
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'create_sticky', 'textures', 'particle')
# a: the white heart, b, c, d: lighter to deeper
PALETTES = {
    # wax cream
    'grease_glint': {'a': (0xF5, 0xEF, 0xFF, 255), 'b': (0xF2, 0xE5, 0xCE, 255), 'c': (0xEF, 0xDA, 0x9C, 255),
                     'd': (0xD9, 0xC6, 0x8E, 200), '.': (0, 0, 0, 0)},
    # Swiftness: pale cyan to the potion's colour, the deep shade leaning blue
    'quick_ox_mist': {'a': (0xF0, 0xFE, 0xFF, 255), 'b': (0xB4, 0xF6, 0xFF, 255), 'c': (0x33, 0xEB, 0xFF, 255),
                      'd': (0x23, 0x8E, 0xD8, 200), '.': (0, 0, 0, 0)},
}
FRAMES = [
    ['.......',
     '.......',
     '.......',
     '...a...',
     '.......',
     '.......',
     '.......'],
    ['.......',
     '.......',
     '...c...',
     '..cac..',
     '...c...',
     '.......',
     '.......'],
    ['...c...',
     '...b...',
     '..dbd..',
     'cbbabbc',
     '..dbd..',
     '...b...',
     '...c...'],
    ['.......',
     '...c...',
     '...b...',
     '.cbabc.',
     '...b...',
     '...c...',
     '.......'],
]


def png(path, rows):
    h, w = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


def main():
    os.makedirs(ROOT, exist_ok=True)
    for name, colors in PALETTES.items():
        for i, frame in enumerate(FRAMES):
            path = os.path.join(ROOT, '%s_%d.png' % (name, i))
            if os.path.exists(path):
                print('kept', path)
                continue
            png(path, [[colors[c] for c in row] for row in frame])
            print('wrote', path)


if __name__ == '__main__':
    main()
