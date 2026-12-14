---
name: minecraft-block-entity-preview
description: Render Minecraft blocks, items, entities and particles to a PNG, MP4 or GIF offline, in seconds, instead of launching the game. Any block model or blockstate (this mod's, Create's, vanilla's), any item, any entity model (vanilla mobs or models from this project's code) and a mod's particles, standing still or animated (spinning shafts and cogs, a press head, walking and flying mobs, keyframed moves, texture blends, animated textures), alone or together in a scene. Use when you want to see or show what a block, model, texture, mob, particle effect or recolor looks like, or how something will move, compare variants, or check a before and after.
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
python3 -I tools/block_preview.py "$CLAUDE_JOB_DIR/tmp/droneport.png" create_elsewhere:droneport --views all
```

For a quick look, use the default pair. To check every side of a new model or texture, use `all`. To show the user
something in 3D, use a turntable.

## Blocks: `tools/block_preview.py`

```bash
python3 -I tools/block_preview.py "$CLAUDE_JOB_DIR/tmp/blocks.png" create_elsewhere:droneport create:mechanical_press minecraft:furnace
```

Each model argument is a row; each view is a column (default `front,back`).

| Argument | Draws |
|---|---|
| `create_elsewhere:droneport` | the block's blockstate: the unrotated variant, or the multipart parts that apply |
| `create_elsewhere:block/droneport/module_compass` | one model by id |
| `path/to/model.json` | a model file |
| `a+b` | models together, e.g. a block plus a part its block entity renderer draws |

Options:

- `--state facing=east,compass_module=true`: pick a variant or multipart parts.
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
| `@sway:AXIS:DEG[:CYCLES[:PHASE]]` | rocks DEG either way about AXIS, CYCLES times a clip (default 1), PHASE (0 to 1) later |
| `@bob:AXIS:PX` | moves PX pixels along AXIS and back, once a clip |
| `@move:X,Y,Z` | moved by pixels, standing still |
| `@scale:K` | K times as big, standing still |
| `@keys:WHAT:T=V,T=V,...` | keyframes, T from 0 to 1 of the clip, eased in and out between them: WHAT is `rx`, `ry`, `rz` (degrees), `x`, `y`, `z` (pixels), `s` (scale) or, for entities, `blend` (see Scenes) |
| `@pivot:X,Y,Z` | turns and scales after it go about this point (pixels) instead of the middle |

Moves apply in order, each to where the one before left the part, so `@move:0,-5,0@pivot:0,2,0@sway:z:20` hangs a part
5 pixels lower and swings it from a point above it.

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

Not drawn: layers that renderers add on top (armour, held items, saddles, glowing eyes) and tints (sheep wool); put
those in as scene pieces. The stderr line says which model class and texture were used: check it when something
looks off.

### Scenes: entities, items, blocks and particles together

A row of `entity_preview.py` can be a scene: pieces joined with `+`, each with its own moves (the moves above; on an
entity they go about its middle, in pixels round its feet). Use scenes to show how something will look in motion
before building it in the game: a bee carrying cargo, a block with its particles, an item spinning on a display.

| Piece | Draws |
|---|---|
| `minecraft:bee=TEX` | an entity, as above |
| `minecraft:bee=A>B` | its texture blending from A into B (two textures of one size, e.g. two recolors); `@keys:blend:0=0,0.5=1,1=0` times it, else B is reached halfway and back |
| `item:create:cardboard_package_12x12[:CONTEXT]` | an item as the game shows it: its item model and display transform for CONTEXT (`ground` default, `gui`, `fixed`, `head`, `thirdperson_righthand`...); flat sprites are made solid like the game does |
| `block:create_elsewhere:droneport`, `model:create:block/shaft` | a block (its blockstate) or one model, standing on the feet's spot |
| `fx:NS:NAME[:key=value...]` | a particle emitter: the particle's sprites (`particles/NAME.json`) moving as the game moves particles |

Particle settings take the numbers from the particle's Java code: `rate` (a tick; `rate=0=0,0.4=3` follows keyframes
over the clip), `at` and `spread` (pixels), `speed` and `up` (blocks a tick), `gravity`, `friction`, `life` (ticks,
`8-17`), `size` (the quad size: half the width in blocks, `0.028-0.04`), `shrink` and `fade` (last ticks), `seed`,
`sprite=age` (sprites in turn over a particle's life, else one at random), `tint=RRGGBB` (grey sprites the code
colours, such as `minecraft:portal`: look up its colour in the particle's class). The emitter follows its own moves, so give
it the same `@bob` as the entity it comes off. The clip starts full: particles run a lifetime before the first frame.

```bash
B="$CLAUDE_JOB_DIR/tmp/drones"; python3 -I tools/drone_palette.py --drones "$B"
python3 -I tools/entity_preview.py "$CLAUDE_JOB_DIR/tmp/drone.mp4" \
  "minecraft:bee=$B/mechanical.png>$B/wax.png@sway:z:14@bob:y:3@keys:blend:0=0,0.3=0,0.45=1,0.6=1,0.8=0+item:create:cardboard_package_12x12@move:0,-5,0@pivot:0,2,0@sway:z:22:1:-0.12@bob:y:3+fx:create_elsewhere:wax_bit:rate=0=0,0.32=0,0.4=2.5,0.62=2.5,0.72=0:at=0,6,0:spread=7,5,9:gravity=0.35:friction=0.9:life=8-17:size=0.028-0.04@bob:y:3" \
  --views front --turntable --frames 80 --size 360
```

Put long scenes in a script file: bash 3.2 refuses some long command lines.

The drone's coats: `python3 -I tools/drone_palette.py --preview out.png` draws the vanilla bee, then the Wax Drone in
brass, as wax, in the Nether and in the End on the bee model through `entity_preview.py`; `--drones DIR` writes those
textures (`vanilla.png`, `mechanical.png`, `wax.png`, `nether.png`, `end.png`) for scenes.

## In another mod project

Copy `tools/block_preview.py`, `tools/entity_preview.py`, `tools/png_read.py`, `EntityModelExport.java` (into a
source set that has the client classes, such as the client game test one) and the `exportEntityModel` task from
`build.gradle`.

## When to launch the game instead

Use a client game test for what only shows in the world: real flights along their paths, particles the code spawns
where it spawns them, lighting and glow, light levels, how things look next to each other in a build, videos of the
mod at work. A scene shows how a part looks and moves; the game shows that the code does it. Run only the tests involved, hidden:

```bash
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=FlightRoute
```
