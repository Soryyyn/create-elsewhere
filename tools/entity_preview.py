"""Renders Minecraft entity models offline, as the game builds, poses and draws them, for a quick look without launching
the game: any vanilla mob, or a model from this project's code, standing still or moving (.mp4 or .gif).

python3 -I tools/entity_preview.py out.png ENTITY [ENTITY ...] [--views front,back] [--size 240]
python3 -I tools/entity_preview.py out.mp4 ENTITY [ENTITY ...] [--frames 40] [--fps 20] [--walk 0.8]
                                   [--set field=value] [--start field] [--model a.b.SomeModel] [--turntable]

Each ENTITY is a row of the sheet, one picture per view:
  minecraft:bee                       a vanilla model layer (its #main layer; minecraft:zombie#helmet for another)
  minecraft:bee=minecraft:entity/bee/bee_angry       with that texture (else it is looked for by the entity's name);
                                      a .png file works too, e.g. a texture being painted
  code:io.github.x.SomeModel#createBodyLayer=ns:entity/some    a model from this project's code: the static method
                                      giving its LayerDefinition, and its texture
--list prints every vanilla model layer. --views and --turntable work as in tools/block_preview.py; the entity faces
south, so front (the default, with back) is from the south-east and south is straight at its face.

The model is built and posed by the game's own code (tools run src/gametest/.../EntityModelExport.java through
Gradle, without starting the game): the model class that poses a vanilla layer is found from its name (AdultBeeModel
for minecraft:bee), --model names it otherwise. A clip poses it a frame at a time with setupAnim: --walk sets how fast
it walks (0 to 1), --set a field of its render state every frame (isAngry=true, isBaby=true), --start runs one of
its AnimationStates (e.g. idleAnimationState). Textures come from the same places as tools/block_preview.py.
Not drawn: layers renderers add on top (armour, held items, saddles, glowing eyes), and tints (a sheep's wool colour).
"""
import json
import os
import shlex
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from block_preview import (Assets, angles_for, encode, fit, gradle_jars, layout, option, png_bytes, render,  # noqa: E402
                           split, turntable, views_of)

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# where the camera looks from (yaw, pitch): the entity faces south, so the front is seen from the south-east
VIEWS = {'front': (135, 20), 'back': (-45, 20), 'side': (90, 5)}
# the two lights the game shades entities with, and how much light there is anyway
LIGHTS = [(0.2, 1.0, -0.7), (-0.2, 1.0, 0.7)]


def export(args):
    """Runs EntityModelExport with {@code args}: its JSON, or what it printed (for --list)."""
    command = ['bash', 'gradlew', '-q', 'exportEntityModel', '--args=' + shlex.join(args)]
    result = subprocess.run(command, cwd=PROJECT, capture_output=True, text=True)
    if result.returncode != 0:
        sys.exit(result.stderr[-3000:] or result.stdout[-3000:])
    for line in result.stderr.splitlines():
        if not line.startswith(('WARNING', '[')) and line.strip():
            print(line, file=sys.stderr)
    return result.stdout


def guess_texture(assets, layer):
    """The texture of the entity {@code layer} (ns:name#layer) by its name: entity/name/name, entity/name, ..."""
    ns, path = split(layer.split('#')[0])
    names = [path, path.replace('_baby', ''), path.split('_')[0]]
    for name in names:
        for candidate in (f'{ns}/textures/entity/{name}/{name}.png', f'{ns}/textures/entity/{name}.png'):
            if assets.read(candidate) is not None:
                return to_ref(candidate)
    for name in names:
        # in a folder of variants, the plain one: cow_temperate rather than cow_cold, and not a baby
        folder = sorted((p for p in assets.list(f'{ns}/textures/entity/{name}/') if p.endswith('.png')),
                        key=lambda p: ('baby' in p, not any(w in p for w in ('temperate', 'normal', 'default'))))
        if folder:
            return to_ref(folder[0])
        anywhere = [p for p in assets.list(f'{ns}/textures/entity/') if p.endswith('.png')
                    and os.path.basename(p).startswith(name)]
        if anywhere:
            return to_ref(anywhere[0])
    return None


def to_ref(path):
    ns, rest = path.split('/', 1)
    return f'{ns}:{rest[len("textures/"):-len(".png")]}'


def shade(normal):
    """How brightly the game lights a face with this normal (in the world: y up)."""
    lit = 0.0
    for light in LIGHTS:
        length = sum(k * k for k in light) ** 0.5
        lit += max(0.0, sum(normal[i] * light[i] / length for i in range(3)))
    return min(1.0, 0.4 + 0.6 * lit)


def faces_of(frame, texture):
    """A frame of the export as faces the block renderer draws: in pixels, y up, the feet at 0, facing south."""
    out = []
    for face in frame:
        normal, corners = face[0], face[1:]
        pts = [(x * 16, 24 - y * 16, -z * 16) for x, y, z, _, _ in corners]
        uvs = [(u * 16, v * 16) for _, _, _, u, v in corners]
        out.append((pts, uvs, texture, shade((normal[0], -normal[1], -normal[2]))))
    return out


def main():
    args = sys.argv[1:]
    if '--list' in args:
        print(export(['--list']), end='')
        return
    named = '--views' in args
    views = views_of(option(args, '--views', 'front,back'), VIEWS)
    turns = turntable(args)
    columns = min(len(views), int(option(args, '--columns', '5')))
    size = int(option(args, '--size', '240'))
    animated = turns or '--frames' in args or args and args[0].endswith(('.mp4', '.gif'))
    frames = int(option(args, '--frames', '40')) if animated else 1
    fps = float(option(args, '--fps', '20'))
    passed = []
    for name in ('--walk', '--model'):
        value = option(args, name)
        if value is not None:
            passed += [name, value]
    for name in ('--set', '--start'):
        for value in option(args, name, many=True):
            passed += [name, value]
    extra_jars = option(args, '--jar', many=True)
    extra_assets = option(args, '--assets', many=True)
    if len(args) < 2:
        sys.exit(__doc__)
    out, entities = args[0], args[1:]
    import glob
    folders = sorted(glob.glob(os.path.join(PROJECT, 'src', '*', 'resources', 'assets'))) + sorted(
        glob.glob(os.path.join(PROJECT, 'src', '*', 'generated', 'assets'))) + extra_assets
    assets = Assets(PROJECT, folders, extra_jars + gradle_jars(PROJECT))

    rows = []
    for entity in entities:
        source, _, texture = entity.partition('=')
        with tempfile.TemporaryDirectory() as folder:
            target = os.path.join(folder, 'model.json')
            where = ['--definition', source[len('code:'):]] if source.startswith('code:') else ['--layer', source]
            export(where + ['--frames', str(frames), '--fps', str(fps), '--out', target] + passed)
            data = json.load(open(target, encoding='utf-8'))
        if not texture:
            texture = guess_texture(assets, data['layer']) if not source.startswith('code:') else None
            if texture is None:
                sys.exit(f'no texture found for {entity}: give one, {source}=namespace:entity/...')
        print(f'{data["layer"]}: {data["model"] or "standing still"}, texture {texture}', file=sys.stderr)
        posed = [faces_of(frame, texture) for frame in data['frames']]
        points = [p for pts, _, _, _ in posed[0] for p in pts]
        middle = [(min(p[i] for p in points) + max(p[i] for p in points)) / 2 for i in range(3)]
        scale = min(fit(faces, angles_for(views, turns), size, middle, least=1.0)
                    for faces in posed[::max(1, len(posed) // 4)])
        rows.append((posed, middle, scale))

    pictures = []
    for frame in range(frames):
        tick, spin = frame * 20 / fps, 360 * turns * frame / frames
        drawn = []
        for posed, middle, scale in rows:
            faces = posed[min(frame, len(posed) - 1)]
            drawn.append([render(assets, faces, (yaw + spin, pitch), size, scale, tick, middle,
                                 name if named else None) for name, (yaw, pitch) in views])
        pictures.append(png_bytes(layout(drawn, columns)))
    if not animated:
        with open(out, 'wb') as f:
            f.write(pictures[0])
        return
    encode(pictures, fps, out)


if __name__ == '__main__':
    main()
