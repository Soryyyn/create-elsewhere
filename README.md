# Create: Sticky Situation

A Create addon for Fabric 26.3 (Create Fly): bees fly your packages. An **Apiary** next to a packager sends
packages to other hives and to players, even into the Nether and the End.

Private, All Rights Reserved. The models and textures in here are placeholders.

## How it works

- **Apiary.** Apiary blocks placed next to each other join into one hive, like Create's fluid tanks: up to
  3x3 wide and 8 high. Each block is one box of wooden boards, a beehive gone mechanical; joined, they look like a
  stack of boxes with brass corner straps, an andesite rim around the roof (with the upper entrance the bees fly
  from) and a landing board at the bottom. Every block houses 3 bees and 2000 mB of honey, so a bigger hive sends
  more bees at once. A sight glass runs up every column of boxes: in it you see the honey (or Royal Jelly) inside,
  filled as high as the hive is full, and the dark comb above it.
  The hive has no screen. Name it with a name tag (or place a hive item renamed in an anvil) to give it its address.
  Its network is the one of the Stock Link on the packager next to it. Goggles show both.
- **Bees.**
  - Catch a bee with a Bee Cage (4 sticks around iron bars, like a beekeeper's queen cage) and use the Caged Bee on
    the hive to move it in; the empty cage comes back. A Bee Cage on the hive takes a bee out. A Caged Bee's tooltip
    says which bee is inside.
  - Every bee has a spawn egg (vanilla's for the common bee): the vanilla egg in the bee's colours, next to vanilla's
    and in the mod's creative tab. The tab also holds the vanilla things the mod works with: bee nests, beehives,
    honey bottles and buckets, honey and honeycomb blocks.
  - Feed a bee crimson fungus and it becomes a crimson bee, warped fungus a warped bee: both are Nether bees. Chorus
    fruit makes an End bee. Each looks like the vanilla bee in its own colours, and its eyes' shine glows in the dark.
    They pollinate only their own flowers, so they make honey at home: crimson fungus and roots, warped fungus, roots
    and sprouts, chorus flowers. With nectar they grow nether wart (Nether bees) and chorus flowers (End bees).
  - Feed a bee a sculk vein and it becomes a Sculk bee: dark sculk teal with glowing cyan eyes. It is silent: no
    buzzing, and nothing it does sets off sculk sensors or shriekers. It gathers nectar at sculk sensors (and
    calibrated ones. As for flying, it is a plain bee.
  - Plain bees take the look of the biome they live in: warm bees (desert, savanna, badlands, jungle), cold bees
    (snowy and taiga biomes, peaks), cherry bees (cherry grove), swamp bees (swamp, mangrove swamp), lush bees
    (lush caves: moss green with pink azalea pollen), common bees elsewhere. A plain bee changes its look where it gathers nectar, so bees brought to a desert become warm bees.
    New bees (out of a nest, from a spawn egg) take the look of where they are, babies one parent's. The biomes are
    the `create_sticky:spawns_<bee>_bees` biome tags, the flowers `create_sticky:bee_flowers/<bee>` and what they
    grow `create_sticky:bee_growables/<bee>` block tags.
- **Honey.** Pipe in Create's honey, or use honey bottles and buckets on the hive. Every flight costs honey.
- **Recipe.** Honeycomb, a precision mechanism, brass ingots, a beehive and a brass casing: bees that fly anywhere
  are a brass-age machine.
- **Sending.** Like a frogport, the hive takes packages from packagers next to it. It also takes packages from
  funnels. Create packs an order at every packager that holds part of it: for a package waiting at a packager on
  the hive's network that no hive is next to, the hive sends a bee there to pick it up. A package of at most 4
  stacks goes straight on from there; a bigger one goes to the hive first, which splits it. Each package goes out with a bee once one is home and there's honey for the trip.
  - Address a package to another hive's address (`*` wildcards work as in Create). If several hives match, it
    goes to one the sending hive has a bee for, then the nearest in the same dimension.
  - Address it to `@PlayerName` to send it to a player. Hives only send to players, never take from them.
  - A package with more than 2 stacks is split, one bee per 2 stacks.
- **Receiving.** Packages addressed to a hive go to the packager next to it, which unpacks them, or into any
  inventory next to it. Redstone power closes a hive: it takes no packages while powered.
- **Hive Link.** A handheld remote (crafted from a Stock Link and a honeycomb). Use it on a hive to link it, up to 8
  hives; sneak-use a hive or right-click its tab to unlink it. Use it anywhere to open its order screen, from any
  distance and dimension: a tab per linked hive, that hive's network stock, the order, its honey and bees, and Send
  to me with the flight time. While the screen is open, and a minute after, the hive and the blocks on its network
  stay loaded, so ordering works from far away.
- **Deliver to me.** Create's stock ticker request screen gets an `@` button beside the address field. It
  addresses the order to you, and the screen shows how long the bee takes, or why no bee can come.
- **Carry On.** Pick up a hive of one block with Carry On and it keeps its address, bees, honey and packages.
  Bees out flying wait at the old spot until it's put down (up to 10 minutes), then fly home to the new spot; Hive
  Links find it there, and show "being carried" meanwhile. One block of a bigger hive can't be picked up (use a
  wrench), and courier bees can't be grabbed out of the air. If Carry On's own config lists
  `create_sticky:apiary` or `create_sticky:*`, hives stay where they are.
- **Slime Rebounder.** A slime pad on an andesite casing (a slime block over an andesite casing) that throws on what
  a Weighted Ejector throws at it, so throws can go further than an ejector's 32 blocks or around corners. Aim it like
  an ejector: hold it, sneak-click the target, then place it (each throw is at most 32 blocks, on a straight line).
  It needs no rotation.
  - Items an ejector (or another rebounder) throws at it fly on to its target. Belts, funnels and chutes can't feed
    it: it only throws on what is thrown at it.
  - Players and mobs an ejector throws at it bounce on too. Anything else that falls on it only lands softly, without
    fall damage, and walking over it does nothing.
  - To aim it elsewhere, break it and place it again (Create's wrench re-aiming is for ejectors only).
- **Sticky Belts.** Use a honey bottle or a slimeball on any belt to coat the whole belt: see-through honey-yellow or
  slime-green, and items stick to it. In survival the bottle comes back empty.
  - It works with everything a belt does (funnels, tunnels, casing, processing on flat parts). A coated belt can't be
    dyed; water (a water bucket or bottle, as Create washes dye off) takes the coat off, and what was stuck
    underneath drops.
  - Items ride a coated belt straight up or down too (Create's belts only carry them flat or at 45 degrees). On a
    vertical one they stick to one face and go in from the sides or the bottom. At the top they go over the edge, as
    round the pulley, onto the block beside the top on the far side: into it if it takes items (a belt, depot,
    chute), else they land on it. Going down, they go into the block below or drop out. Players and mobs are not
    carried up.
  - Two-way: an item reaching an open end sticks underneath and rides back the other way, then wraps over the top
    again at the other end (nothing falls off). At an end with a block that takes items, it goes in. An item fed into
    the end the top runs out of goes straight underneath. On an upright belt, the back face is the return lane.
  - A Mechanical Arm takes items from underneath its segment when there's none on top.
  - So one straight coated belt is a loop. Sequenced assembly needs no return line: deployers (or presses, spouts)
    over the top, and items come round until the recipe is done. A Belt Scraper underneath with a deny-list filter
    (everything except the half-built item) takes off the finished ones and the junk. `AssemblyLoopClientGameTest`
    makes precision mechanisms this way.
- **Belt Scraper.** Placed against the underside of a coated belt (or the back of an upright one), its blade peels
  off the items riding past that match its filter, and puts them in the block behind it (a chest, belt, depot), or
  drops them there. A redstone signal pauses it.
- **Ponder.** Hold W over the Apiary, Hive Link, Pollen Duster, Bee Cage, Pollen, Honey Grease, Grease Tube, Slime
  Rebounder, Belt Scraper, a belt, a Honeycomb Block or an Encased Fan for scenes on building a hive, sending packages,
  the Hive Link, the Pollen Duster, bulk waxing, Honey Grease, the rebounder, coated belts and the Belt Scraper. The
  Apiary and Hive Link are in Create's High Logistics tag, the Pollen Duster in Kinetic Appliances, the Slime Rebounder
  and Belt Scraper in Item Transportation.
- **On a schedule.** Create's Redstone Requester sends a fixed order to an address on each redstone pulse. Address
  it to a hive (or `@PlayerName`) and put a Pulse Timer in front of it: worker bees on a schedule, no extra block.

## Honey

- **Bulk Waxing.** A fan processing like Create's washing: an encased fan blowing through a honeycomb block (the air
  goes through its cells) waxes what it blows on. Copper blocks, Create's copper shingles and tiles and everything
  else a honeycomb can wax turn into their waxed version, and string into candles. Mobs in the air stream get sticky
  and slow. The catalyst blocks are the block tag `create_sticky:fan_processing_catalysts/waxing`.
- **Pollen.** Bees back from a flower are full of nectar (it drips off them). Shears on such a bee take its pollen;
  then it has to visit a flower again. A deployer holding shears does it too, so a bee kept with a flower and a
  deployer makes pollen on its own. Crushing wheels also get the pollen stored in honeycomb: 1 pollen, 25% chance
  of a second.
- **Honey Grease.** A tube of honey grease, like Create's super glue, holds 5 coats. Use it on a machine (sneak if
  the machine takes items from your hand) and it needs a quarter less stress until it has turned 10,000 times: about
  39 minutes at 256 RPM, 10 hours at 16 RPM, never while it stands still. It takes a new coat once less than a
  quarter is left. Goggles show the lower stress and the grease left; greased machines drip honey. The last coat
  leaves an empty tube: fill it with 250 mB of honey in a spout, or craft it with a honey bottle (empty tube: iron
  sheet + iron nugget). A Mechanical Arm can grease too: give it the tube from a chest and the machines as outputs
  (with "Prefer First Target" and a chest last, the tube comes back once nothing needs grease).
- **Royal Jelly.** Mix 1000 mB of honey, 4 pollen and a glow berry over a superheated blaze burner for 250 mB of
  Royal Jelly. It's a Create fluid (pipes, tanks, buckets). A hive holds honey or jelly, one at a time; on jelly its
  bees fly 1.5 times as fast (every leg of the trip), for the same amount per trip. Goggles, the Hive Link and the ticker's
  arrival time show it.
- **Royal Jelly Block.** A honey block made of jelly, a little denser so the pale jelly hides what's behind it as
  well as honey does: slows you, you slide down its sides, sounds like honey, and a piston drags blocks stuck to it
  (but not slime). Compact 1000 mB of Royal Jelly into one; heated mixing melts it back.
- **Pollen Duster.** Built like an encased fan (an encased fan, two honeycomb and two pollen), driven by a shaft at its
  back. Hang it above a field facing down (look down as you place it): it covers the 5x5x5 blocks in front of it and
  grows one crop there that can still grow, like bone meal, with a golden sparkle, while a cloud of pollen drifts down
  over the whole area. One pollen lasts 4 times. Faster shafts dust more often: every 6 s at 16 RPM, 1.5 s at 64,
  0.75 s at 128, 0.5 s from 192 RPM up. Pollen goes in by hand, funnel or hopper; goggles show how much it holds and
  how often it dusts. What it grows is the `create_sticky:dustable` block tag (crops, sweet berries, cocoa). It counts
  as 2 stress units per RPM, like the fan.

## Flight times

A flight is a visible takeoff, a timer, and a visible landing. A bee arriving at a hive nobody is near still
delivers: the hive's chunk is loaded for a moment.

| Trip | Time | Honey | Bees |
|---|---|---|---|
| Within the Overworld | 2 s + 1 s per 16 blocks | 25 mB per started 200 blocks | any |
| Into, out of or within the Nether | 30 s | 500 mB | Nether bees |
| Into, out of or within the End | 40 s | 500 mB | End bees |
| Between two other dimensions (mods) | 30 s | 500 mB | any |

On top of the trip, every stack the bee carries costs 25 mB. Over long distances bees are slower than a train (about
16 blocks a second against a train's 28) but need no track: trains win long hauls, bees win short trips and orders
to yourself.

After delivering, the bee flies home the same way. If it can't deliver, because the player went offline or somewhere
the bee can't fly, or the hive is full, closed or gone, it brings the package back (and tells the player). The hive
then waits 10 s before sending again. A pickup at another packager costs the honey of both legs. Back home, a bee
rests 10 s before it flies again.

The numbers are in `StickyConfig`.

## Replacing the placeholder art

- Apiary: `assets/create_sticky/models/block/apiary.json` and `textures/block/apiary_*.png` (the placeholders come
  from `tools/apiary_textures.py`).
  Joined hives use connected textures, one 16x16 tile per way a face joins its neighbours, like Create's fluid tank:
  `apiary_side_connected/1..15.png` and `apiary_{top,bottom}_connected/1..9.png`. A lone hive
  uses the plain `apiary_{side,top,bottom}.png`. Side tiles: 1 is the top of a one-block-wide column and
  2-4 the top-left corner, top edge and top-right corner of a wider face; 5-8 the same for the middle rows, 9-12 for
  the bottom row; 13-15 a one-block-tall row (left end, middle, right end). Top and bottom tiles are the 3x3 of a
  square face, 1 top-left to 9 bottom-right; the roof's middle tile 5 has the entrance. Every side tile is one box
  (seam on top, the sight glass up its middle); the top row adds the roof's rim, the bottom row the entrance slit
  and landing board, and the outer columns the brass corner straps. The sight glass is see-through (alpha below
  255). Behind it `ApiaryRenderer` draws the hive's inside: the comb walls 1 px in from the outer faces, with
  `apiary_inside.png` tiled once per block, and the honey 2 px in from the walls, from 2 px above the bottom to 3 px
  under the top. The comb faces look inward, so a see-through pixel anywhere shows the hive's far wall, never the
  world behind it.
- Bee Cage: a 3D model, `models/item/bee_cage.json` with `textures/item/bee_cage.png` (64x64, 2 texels per model
  pixel: planks, end grain, wire screen, brass bands, candy plug; the layout is at the top of
  `tools/bee_cage_model.py`, which writes both). The screen's see-through pixels show the bee. A Caged Bee is the same
  cage with the real bee model inside (`CagedBeeSpecialRenderer`), small, wings folded, in its variant's colours and
  glow, so it needs no art of its own. Move or resize the bee there (`SCALE`, `place`) if you change the chamber.
- Hive Link: `textures/item/hive_link.png`.
- Honey Grease and the empty tube: `textures/item/honey_grease.png`, `textures/item/grease_tube.png`.
- Pollen: `textures/item/pollen.png`.
- Slime Rebounder: `models/block/slime_rebounder.json`, built from Create's andesite casing and the vanilla slime
  block textures (by reference, nothing copied): a casing base, a backboard on the side opposite the throw and a
  slime cube with an inner core like the slime block's. Facing north it throws north, so the backboard is south.
- Royal Jelly (fluid, bucket and block) has no textures of its own: it is the honey's (Create's honey fluid and
  bucket, the vanilla honey block) recoloured as the game loads, by vanilla's `paletted_permutations` atlas source
  (`assets/minecraft/atlases/blocks.json` and `items.json`). The colours are `textures/palettes/honey_key.png`
  (honey) and `royal_jelly.png` (jelly), made by `tools/jelly_palette.py`: edit the jelly palette to change the look.
  To draw your own instead, point the models (`models/block/royal_jelly_block.json`, `royal_jelly.json`,
  `models/item/royal_jelly_bucket.json`) and the fluid model in `CreateStickyClient` at your textures.
- Hive Link screen: `textures/gui/hive_link.png`, 256x256, written by `tools/hive_link_gui.py` (a hive box: wooden
  frame with brass corners, honey-glazed wax banner, the dark hive with a faint honeycomb for the stock, a wax shelf
  for the order, wax cells for the bees, a honey Send button over a plaque for the flight time, the entrance at the
  bottom). The screen is the top 256x196; below it are the sprites (linked hive tab and open tab, Send to me hovered,
  the network lights), listed at the top of the tool, used by `HiveLinkScreen`. The screen draws the rest: Create's
  honey (or Royal Jelly) in the tank, moving as in the world, the drop running down the frame, and in each bee cell a real bee of that kind buzzing
  (sitting still when none are at home).
- Bee variants (warm, cold, cherry, swamp, lush, crimson, warped, End, Sculk) are the vanilla bee recoloured as the game loads (`BeeVariantTextures`): every vanilla
  bee colour (`textures/palettes/bee_key.png`) becomes the variant's (`textures/palettes/bee_<variant>.png`, row 0),
  and what glows in the dark is row 1. The palettes come from `tools/bee_palette.py` (one hue-shifted ramp per part:
  fur, stripes, eyes, wings, pollen); `--preview` renders them on the bee. A new variant is a new palette there. Own
  textures win: `textures/entity/bee/<variant>/<vanilla name>.png` (for example `crimson/bee_angry_nectar.png`), with
  `<vanilla name>_glow.png` beside it for what glows.
- Pollen Duster: its model is Create's encased fan model with our textures (`textures/block/pollen_duster_side.png`,
  the casing, and `pollen_duster_grill.png`, the front grate; see-through pixels show the propeller). The shaft and
  propeller are Create's. The pollen puffs are `textures/particle/pollen_0..3.png` (8x8, near white: the particle
  tints them gold).
- Coated belts: no textures of their own. Create's belt textures are recoloured to honey or slime as the game loads,
  like Royal Jelly: `textures/palettes/belt_key.png` lists the belt's colours, `honey_belt.png` and `slime_belt.png`
  the see-through coat colour for each; all from `tools/sticky_belt_palette.py`. The models in
  `models/block/honey_belt/` and `models/block/slime_belt/` are Create's belt models (by reference) with those
  textures; point them at your own textures to draw your own.
- Belt Scraper: a placeholder model (`models/block/scraper.json`) using Create's andesite casing and vanilla iron
  textures by reference.
- `tools/placeholder_textures.py` writes the current placeholder textures.

## Development

```bash
bash gradlew build                                   # jar in build/libs
bash gradlew runClient                               # play
bash gradlew runClientGameTest -PhiddenTests         # scripted test + screenshots (build/run/clientGameTest/screenshots)
bash gradlew runClientGameTest -PhiddenTests -Pcarryon   # also with Carry On (CarryOnClientGameTest)
bash gradlew runClientGameTest -PhiddenTests -PponderSchematics -PonlyTest=PonderSchematics   # rebuild the Ponder schematics
```

Item descriptions work like Create's ("Hold [Shift] for Summary"): the text is in `en_us.json` under
`<item key>.tooltip.summary`, `.tooltip.condition1`, `.tooltip.behaviour1` and so on (`_word_` is highlighted), and
the item is listed in `client/StickyTooltips.java`. `TooltipClientGameTest` checks every one has a summary and no
line is too wide.

The Ponder scenes are in `src/client/.../client/ponder`, their schematics in `assets/create_sticky/ponder`.
`PonderSchematicsClientGameTest` builds each schematic in a test world and saves it there (only with
`-PponderSchematics`); change a layout there, not by hand. `PonderClientGameTest` plays every scene, checks that
its texts are in `en_us.json` (if not, it writes the expected entries to `build/run/clientGameTest/ponder_lang.json`
and fails) and takes screenshots every 5 seconds.
