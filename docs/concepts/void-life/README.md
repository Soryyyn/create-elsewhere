# Void life: concepts

Nine ideas for creatures of the void, three for each layer. The issue they belong to describes them. Nothing here is in
the game.

- `NAME.png` shows a creature calm and then doing what it does, `NAME.gif` how it moves, `sizes.png` all nine beside a player.
- `creatures.py` has the models: boxes, joints and UVs as `LayerDefinition` takes them, and textures painted with
  `palettes/void.gpl`. `kit.py` draws them with the raster of `tools/block_preview.py`, without Minecraft.

```bash
python3 -I docs/concepts/void-life/draw.py                 # all of them, about a minute
python3 -I docs/concepts/void-life/draw.py drawn --stills  # one, only its still
```
