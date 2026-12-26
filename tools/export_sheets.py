"""Writes the textures of blocks, items and the creative tab's banners as PNGs from the .aseprite files next to them. Run: python3 -B tools/export_sheets.py [sheet ...] [--force]

In such a file the layers outside the group "looks" are the sheet, <sheet>.png, its frames one below the other. Each layer or group in "looks" is another look of it (cracks,
frost, running), <sheet>_<look>.png: the sheet with that over it, and a frame below the other if it has several. Layers in "looks"
may be hidden, it makes no difference.

Without names it takes every .aseprite file in textures/block, textures/item and textures/gui. A PNG whose pixels are the same is left as it is, and one
that was painted later than its .aseprite file is only overwritten with --force."""
import glob
import os
import subprocess
import sys
import tempfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from png_read import decode  # noqa: E402
from png_write import png  # noqa: E402

TOOLS = os.path.dirname(os.path.abspath(__file__))
TEXTURES = os.path.join(os.path.dirname(TOOLS), 'src', 'main', 'resources', 'assets', 'create_elsewhere', 'textures')
ASEPRITE = os.environ.get('ASEPRITE') or os.path.expanduser(
    '~/Library/Application Support/Steam/steamapps/common/Aseprite/Aseprite.app/Contents/MacOS/aseprite')


def pixels(path):
    if not os.path.exists(path):
        return None
    with open(path, 'rb') as f:
        return [[pixel if pixel[3] else (0, 0, 0, 0) for pixel in row] for row in decode(f.read())[2]]


def main():
    names = [name for name in sys.argv[1:] if not name.startswith('-')]
    found = {name: [path for kind in ('block', 'item', 'gui') for path in glob.glob(os.path.join(TEXTURES, kind, name + '.ase*'))] for name in names or ['*']}
    if not all(found.values()):
        sys.exit('No .aseprite file for ' + ', '.join(name for name in found if not found[name]))
    sources = sorted(sum(found.values(), []))
    late = False
    for source in sources:
        with tempfile.TemporaryDirectory() as folder:
            subprocess.run([ASEPRITE, '-b', '--script-param', 'file=' + source, '--script-param', 'to=' + folder, '--script',
                            os.path.join(TOOLS, 'export_sheets.lua')], check=True)
            made = sorted(os.listdir(folder))
            if not made:
                sys.exit(f'Aseprite made nothing from {source}')
            for name in made:
                path, new = os.path.join(os.path.dirname(source), name), pixels(os.path.join(folder, name))
                if pixels(path) == new:
                    print('same', name)
                elif os.path.exists(path) and os.path.getmtime(path) > os.path.getmtime(source) and '--force' not in sys.argv:
                    print(f'NOT written: {name} was painted later than {os.path.basename(source)} (--force overwrites it)')
                    late = True
                else:
                    png(path, new)
                    print('wrote', name)
    sys.exit(late)


if __name__ == '__main__':
    main()
