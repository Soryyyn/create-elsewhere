---
name: minecraft-block-entity-preview
description: Render Minecraft blocks and entities to a PNG, MP4 or GIF offline, in seconds, instead of launching the game. Any block model or blockstate (this mod's, Create's, vanilla's) and any entity model (vanilla mobs or models from this project's code), standing still or animated (spinning shafts and cogs, a press head, walking and flying mobs, animated textures). Use when you want to see or show what a block, model, texture, mob or recolor looks like, compare variants, or check a before and after.
---

# Preview blocks and entities without the game

`tools/block_preview.py` and `tools/entity_preview.py` draw models the way the game does: same UVs, rotations and
shading. They write a PNG, or a looping MP4 or GIF if the output name ends that way. A still takes about a second,
a clip a few seconds. Reach for them first, and launch the game (a client game test) only for what they can't show.

Write output to `$CLAUDE_JOB_DIR/tmp` (or `$TMPDIR`), never into the project. Show the result with `show_image` or
`show_video`, then send the same file with `SendUserFile`. Run either tool without arguments for its full help.

## Views (both tools)

`--views` takes names, angles and groups, comma separated. Named views are labelled in the picture's corner, and
views wrap after `--columns` (default 5), each model on rows of its own.

| View | Seen from |
|---|---|
| `front`, `back` (default) | blocks: north-west and south-east; entities face south, so south-east and north-west |
| `north`, `east`, `south`, `west` | straight at that side |
| `top`, `bottom` | straight down, straight up |
| `nw`, `ne`, `se`, `sw` | that corner, a little above |
| `YAW/PITCH` | any angle: yaw 0 looks at the north side, 90 at the east; pitch 90 from above, `-30` from below |
| `all` | the 4 corners, the 4 sides, top and bottom (10 pictures) |
| `around` | 8 views every 45 degrees, a little above |
| `sides` | the 4 sides, top and bottom, straight on (like a texture net) |

`--turntable` (with `--turns N`, default 1) turns the camera round the model through a clip, for every view.
Combine it with animation, e.g. a walking mob seen from all round:

```bash
python3 -I tools/entity_preview.py "$CLAUDE_JOB_DIR/tmp/zombie.mp4" minecraft:zombie --walk 0.6 --turntable --frames 60
python3 -I tools/block_preview.py "$CLAUDE_JOB_DIR/tmp/apiary.png" create_sticky:apiary --views all
```

For a quick look, use the default pair. To check every side of a new model or texture, use `all`. To show the user
something in 3D, use a turntable.

## Blocks: `tools/block_preview.py`

```bash
python3 -I tools/block_preview.py "$CLAUDE_JOB_DIR/tmp/blocks.png" create_sticky:apiary create:mechanical_press minecraft:furnace
```

Each model argument is a row; each view is a column (default `front,back`).

| Argument | Draws |
|---|---|
| `create_sticky:apiary` | the block's blockstate: the unrotated variant, or the multipart parts that apply |
| `create_sticky:block/apiary_antennae` | one model by id |
| `path/to/model.json` | a model file |
| `a+b` | models together, e.g. a block plus a part its block entity renderer draws |

Options:

- `--state facing=east,antennae=true`: pick a variant or multipart parts.
- `--views`, `--columns`, `--turntable`, `--size 240`: see Views above.
- `--jar x.jar`, `--assets dir`: more places to look for assets.

Models, textures and blockstates come from the project's `src/*/resources` and `src/*/generated` assets. After
that, the jars of every mod in `build.gradle` (found in the Gradle cache), then Minecraft's client jar. A missing
texture is drawn magenta and named on stderr.

### Animating blocks

Block entity renderers move parts in code, so you say how each part moves, with `@moves` after a model, in order:

| Move | Meaning |
|---|---|
| `@turn:AXIS:DEG` | turned about the block's middle, standing still (lay a vertical shaft along x: `@turn:z:90`) |
| `@spin:AXIS[:TURNS[:START]]` | spins about the block's middle, TURNS a clip (default 1, minus reverses), from START degrees |
| `@bob:AXIS:PX` | moves PX pixels along AXIS and back, once a clip |
| `@move:X,Y,Z` | moved by pixels, standing still |

```bash
python3 -I tools/block_preview.py "$CLAUDE_JOB_DIR/tmp/press.mp4" \
  'create:mechanical_press+create:block/shaft@turn:x:90@spin:z+create:block/mechanical_press/head@bob:y:-14' \
  'create:block/cogwheel/shaftless@spin:y+create:block/shaft@spin:y' --views front --frames 40 --fps 20
```

Look up a block's part models in the mod's jar (`unzip -l <jar> | grep models/block/<name>`) or its renderer.
Animated textures (`.mcmeta`) run at their own speed. Not drawn: tints (grass, leaves), connected textures, custom
model loaders.

## Entities: `tools/entity_preview.py`

```bash
python3 -I tools/entity_preview.py "$CLAUDE_JOB_DIR/tmp/mobs.png" minecraft:bee minecraft:zombie minecraft:cow
python3 -I tools/entity_preview.py "$CLAUDE_JOB_DIR/tmp/walk.mp4" minecraft:zombie --walk 0.8 --frames 30
```

Entity models are Java code, so the geometry comes from the game itself. `src/gametest/.../EntityModelExport.java`
builds the model layer, poses it with the model's own `setupAnim`, and writes the faces. It runs through Gradle
(`bash gradlew -q exportEntityModel`) in about 3 s, without starting the game. The Python side draws them.

| Argument | Draws |
|---|---|
| `minecraft:bee` | a vanilla model layer (`#main`; `minecraft:zombie#helmet` for another) |
| `minecraft:bee=minecraft:entity/bee/bee_angry` | with that texture; otherwise it is guessed from the name and printed |
| `minecraft:bee=/path/to/texture.png` | with a texture file, e.g. one being painted or a recolor to try |
| `code:a.b.SomeModel#createBodyLayer=ns:entity/some` | a model from this project's code: its static `LayerDefinition` method, and its texture |

- `--list`: every vanilla layer name.
- `--model a.b.SomeModel`: the model class that poses it. For vanilla it is found from the layer name
  (`AdultBeeModel` for `minecraft:bee`); with `code:` it is the class of the method.
- `--walk 0.8`: walk speed, 0 to 1.
- `--set isAngry=true`: a render state field, every frame (numbers, true/false, enums).
- `--start idleAnimationState`: run one of the state's `AnimationState`s (keyframe-animated mobs).
- `--frames`, `--fps`, and `--views`, `--turntable`, `--size` as above.

Not drawn: layers that renderers add on top (armour, held items, saddles, glowing eyes) and tints (sheep wool). The
stderr line says which model class and texture were used: check it when something looks off.

The bee palettes: `python3 -I tools/bee_palette.py --preview out.png` draws the vanilla, Mechanical and honey bee
through `entity_preview.py`.

## In another mod project

Copy `tools/block_preview.py`, `tools/entity_preview.py`, `tools/png_read.py`, `EntityModelExport.java` (into a
source set that has the client classes, such as the client game test one) and the `exportEntityModel` task from
`build.gradle`.

## When to launch the game instead

Use a client game test for what only shows in the world: flights, particles, lighting and glow, light levels, how
things look next to each other in a build, videos of the mod at work. Run only the tests involved, hidden:

```bash
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=FlightRoute
```
