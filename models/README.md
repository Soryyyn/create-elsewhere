# Models to edit

Blockbench projects of the mod's blocks and entities, with their textures. `tools/blockbench_files.py` makes those of the
blocks. Running it again only adds what is missing: it never writes over a file here.

```bash
python3 -I tools/blockbench_files.py
```

## blocks/

One `.bbmodel` per block model file (Java Block format), with copies of the mod's own textures it uses. Textures from
Create or Minecraft (brass casing, andesite casing, slime block) are not copied, only named: Blockbench shows them
as missing and keeps their id when it exports.

To put a block back in the game: export it as a Java Block model to
`src/main/resources/assets/create_sticky/models/block/<name>.json` and copy its textures to
`src/main/resources/assets/create_sticky/textures/block/`.

- `apiary/`: `apiary.bbmodel` is the hive (facing north: the front is the north side), and one project per frame
  (`apiary_<frame>_frame.bbmodel`), each standing where it sits in the hive. The honey is not in the model: the game
  draws it between x 2 and 14, from y 3 up to 3 + 10 x how full the hive is, just inside the glass panes (z 1 to 15).
  Keep the window (x 2..14, y 3..13 on the front and back) or tell me where it moves.
- `wax_recorder/`, `cylinder_player/`: one project per look (empty, loaded, recording).
- `slime_rebounder/`
- `gloam_siphon/`: `sender_open.bbmodel` and `receiver_open.bbmodel`, standing with the mouth up. The closed ones are the
  same with the dark Gloam (`gloam_gullet_pool_closed`). They export to
  `src/main/resources/assets/create_elsewhere/models/block/gloam_siphon/`. The game draws the liquid between the Gloam's
  face (y 7) and the end of the glass (y 13 on the sender, 11 on the receiver), 11.4 wide, and the filter's item on the
  plates: keep those where they are or tell me where they move.
- `cloning_chamber/`: `cloning_chamber.bbmodel`. The game draws the Gloam between x and z 2 and 14, from y 15 down to y 1:
  keep that clear, or tell me where it moves. The locked `gloam` cube only shows where it goes: hide or delete it before
  you export. It exports to `src/main/resources/assets/create_elsewhere/models/block/cloning_chamber.json`.
  Its texture is `cloning_chamber_new.png`, in the game `textures/block/cloning_chamber.png`.
- `magma_burner/`: `magma_burner_cage.bbmodel` is the cage, shared by both burners; `magma_burner_item.bbmodel` is
  the burner's item, the cage with a cube in it. In the world the game draws vanilla's magma cube in the cage, its
  feet on the floor (y 3), 0.7 to 1.2 times a small magma cube: keep the inside (x and z 3..13, y 3..12) clear.

## entities/

- `mechanical_bee/`: the bee as the game builds it (Modded Entity format, the vanilla bee's shape), and `bee.png`,
  its UV map painted in plain brass and andesite to paint over. In the game the bee still wears the vanilla bee
  texture recoloured; a painted `bee.png` copied to
  `src/main/resources/assets/create_sticky/textures/entity/mechanical_bee/bee.png` replaces that (with `nether/`,
  `end/` and `honey/` folders next to it for the other coats). A new shape needs code: send me the project.
