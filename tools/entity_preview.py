"""Renders Minecraft entity models offline, as the game builds, poses and draws them, for a quick look without launching
the game: any vanilla mob, or a model from this project's code, standing still or moving (.mp4 or .gif).

python3 -I tools/entity_preview.py out.png ENTITY [ENTITY ...] [--views front,back] [--size 240]
python3 -I tools/entity_preview.py out.mp4 ENTITY [ENTITY ...] [--frames 40] [--fps 20] [--walk 0.8]
                                   [--set field=value] [--start field] [--model a.b.SomeModel] [--turntable]

Each ENTITY is a row of the sheet, one picture per view. A row can be a scene: pieces joined with +, each with
moves after it (@turn, @spin, @sway, @bob, @move, @scale, @keys, @pivot, as in tools/block_preview.py, in pixels
round the entity's feet; turns go about the entity's middle unless @pivot says otherwise):
  minecraft:bee@sway:z:20             an entity rocking side to side
  item:minecraft:wheat[:ground]       an item as the game shows it there (ground, gui, fixed, head, ...)
  block:minecraft:stone, model:ns:block/x    a block or a model, standing on the feet's spot
  fx:create_elsewhere:unstable_matter_rise:rate=1.5:at=0,5,0    particles (see below)
  A>B as a texture blends A into B and back through the clip (e.g. bee>bee_angry); @keys:blend:0=0,0.5=1 times it
Particles (fx): the sprites are the particle's own (particles/NAME.json), the motion is the game's (gravity, friction)
with these settings, in the units the particle's Java code uses: rate (a tick), at and spread (pixels), speed and
up (blocks a tick), gravity, friction, life (ticks, 8-18), size (half size in blocks, 0.028-0.04), shrink (last ticks
it shrinks in), fade, seed, sprite=age (sprites in turn over its life, else one at random), tint=RRGGBB (for grey
sprites the code colours, such as portal). The emitter's spot
follows its moves.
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
from block_preview import (Assets, angles_for, billboards, blockstate_models, cross, encode, fit,  # noqa: E402
                           gradle_jars, item_quads, keyed, layout, moved, option, parse_emitter, parse_moves, png_bytes,
                           quads, render, simulate, split, sub as minus, turntable, views_of)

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
    """A frame of the export as faces: in pixels, y up, the feet at 0, facing south; (corners, uvs, texture, normal)."""
    out = []
    for face in frame:
        normal, corners = face[0], face[1:]
        pts = [(x * 16, 24 - y * 16, -z * 16) for x, y, z, _, _ in corners]
        uvs = [(u * 16, v * 16) for _, _, _, u, v in corners]
        out.append((pts, uvs, texture, (normal[0], -normal[1], -normal[2])))
    return out


def with_normals(faces, offset=(0, 0, 0)):
    """Model faces ((corners, uvs, texture, shaded) each, from block_preview) moved by {@code offset}, with the normal
    pointing out of each (None where the model says not to shade it)."""
    out = []
    for pts, uvs, tex, shaded in faces:
        pts = [[p[i] + offset[i] for i in range(3)] for p in pts]
        n = cross(minus(pts[1], pts[0]), minus(pts[2], pts[0]))
        length = sum(k * k for k in n) ** 0.5 or 1
        out.append((pts, uvs, tex, [-k / length for k in n] if shaded else None))
    return out


def blend_step(texture, moves, t):
    """{@code texture}, or for a blend A>B the step of it at {@code t}: as @keys:blend says, else A at the start and
    end and B halfway."""
    if '>' not in texture:
        return texture
    import math
    keys = [args[1] for kind, args in moves if kind == 'keys' and args[0] == 'blend']
    amount = keyed(keys[0], t) if keys else (1 - math.cos(2 * math.pi * t)) / 2
    return f'{texture}%{round(16 * max(0.0, min(1.0, amount)))}'


class Piece:
    """A part of a scene: an entity (a pose a frame), an item or block (standing still) or particles, with its moves."""

    def __init__(self, posed, moves, pivot, texture=None, particles=None):
        self.posed, self.moves, self.pivot, self.texture, self.particles = posed, moves, pivot, texture, particles

    def faces(self, frame, t):
        if self.particles is not None:
            return []
        out = []
        for pts, uvs, tex, normal in self.posed[min(frame, len(self.posed) - 1)]:
            pts = [moved(p, self.moves, t, self.pivot) for p in pts] if self.moves else pts
            light = shade(moved(normal, self.moves, t, direction=True)) if normal is not None else 1.0
            out.append((pts, uvs, blend_step(tex, self.moves, t) if self.texture else tex, light))
        return out


def piece_of(assets, text, frames, fps, passed, ticks):
    """One piece of a scene, from its text (see the top of this file)."""
    base, moves = text.split('@')[0], parse_moves(text)
    if base.startswith('fx:'):
        emitter = parse_emitter(assets, text)
        return Piece(None, [], (0, 0, 0), particles=simulate(emitter, ticks, (0, 0, 0)))
    if base.startswith('item:'):
        ns, name, *context = base[len('item:'):].split(':')
        faces = item_quads(assets, f'{ns}:{name}', context[0] if context else 'ground')
        return Piece([with_normals(faces)], moves, (0, 0, 0))
    if base.startswith(('block:', 'model:')):
        ref = base.split(':', 1)[1]
        parts = blockstate_models(assets, ref, {}) if base.startswith('block:') else None
        faces = quads(assets, parts if parts is not None else [(ref, 0, 0)])
        return Piece([with_normals(faces, (-8, 0, -8))], moves, (0, 8, 0))
    source, _, texture = base.partition('=')
    with tempfile.TemporaryDirectory() as folder:
        target = os.path.join(folder, 'model.json')
        where = ['--definition', source[len('code:'):]] if source.startswith('code:') else ['--layer', source]
        export(where + ['--frames', str(frames), '--fps', str(fps), '--out', target] + passed)
        data = json.load(open(target, encoding='utf-8'))
    if not texture:
        texture = guess_texture(assets, data['layer']) if not source.startswith('code:') else None
        if texture is None:
            sys.exit(f'no texture found for {source}: give one, {source}=namespace:entity/...')
    print(f'{data["layer"]}: {data["model"] or "standing still"}, texture {texture}', file=sys.stderr)
    posed = [faces_of(frame, texture) for frame in data['frames']]
    ys = [p[1] for pts, _, _, _ in posed[0] for p in pts]
    return Piece(posed, moves, (0, (min(ys) + max(ys)) / 2, 0), texture='>' in texture)


def main():
    args = sys.argv[1:]
    if '--list' in args:
        print(export(['--list']), end='')
        return
    named = '--views' in args
    views = views_of(option(args, '--views', 'front,back'), VIEWS)
    turns = turntable(args)
    # a view's name says where the camera is: not while it goes round
    named = named and not turns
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

    ticks = max(1, round(frames * 20 / fps))
    rows = []
    for scene in entities:
        pieces = [piece_of(assets, text, frames, fps, passed, ticks) for text in scene.split('+')]
        solid = [p for piece in pieces for pts, _, _, _ in piece.faces(0, 0) for p in pts]
        if not solid:
            sys.exit(f'{scene}: nothing to draw')
        middle = [(min(p[i] for p in solid) + max(p[i] for p in solid)) / 2 for i in range(3)]
        samples = range(0, frames, max(1, frames // 4))
        scale = min(fit([f for piece in pieces for f in piece.faces(frame, frame / frames)], angles_for(views, turns),
                        size, middle, least=1.0) for frame in samples)
        rows.append((pieces, middle, scale))

    pictures = []
    for frame in range(frames):
        t = frame / frames
        tick, spin = frame * 20 / fps, 360 * turns * t
        drawn = []
        for pieces, middle, scale in rows:
            faces = [f for piece in pieces for f in piece.faces(frame, t)]
            sparks = [p for piece in pieces if piece.particles is not None
                      for p in piece.particles[min(int(tick), len(piece.particles) - 1)]]
            pictures_row = []
            for name, (yaw, pitch) in views:
                angles = (yaw + spin, pitch)
                pictures_row.append(render(assets, faces + billboards(sparks, angles), angles, size, scale, tick,
                                           middle, name if named else None))
            drawn.append(pictures_row)
        pictures.append(png_bytes(layout(drawn, columns)))
    if not animated:
        with open(out, 'wb') as f:
            f.write(pictures[0])
        return
    encode(pictures, fps, out)


if __name__ == '__main__':
    main()
