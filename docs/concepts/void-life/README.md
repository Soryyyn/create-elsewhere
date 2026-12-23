# Void life: concepts

Seven ideas for creatures of the void and a new body for the False Light. The issue they belong to describes them. Nothing
here is in the game.

- `NAME.png` shows a creature calm and then doing what it does, `NAME.gif` how it moves, `sizes.png` all of them beside a player.
- `creatures.py` has the models: boxes, joints and UVs as `LayerDefinition` takes them, and textures painted with
  `palettes/void.gpl`. `kit.py` draws them with the raster of `tools/block_preview.py`, without starting Minecraft. The
  Tally wears the game's own mob textures, read from the jar that Loom keeps (`JAR` in `tools/void_textures.py`).

```bash
python3 -I docs/concepts/void-life/draw.py                 # all of them, over a minute
python3 -I docs/concepts/void-life/draw.py drawn --stills  # one, only its still
```
