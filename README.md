# Create: Sticky Situation

A Create addon for Fabric 26.3 (Create Fly): bees fly your packages. An **Apiary** next to a packager sends
packages to other hives and to players, even into the Nether and the End.

Private, All Rights Reserved. The models and textures in here are placeholders.

## How it works

- **Apiary.** One block: a box of wooden boards, a beehive gone mechanical, with a glass window front and back
  (the front faces you when placed). Through it you see the honey filling up (gliding, like in Create's tanks) and
  the frames standing in it; the bees leave through the top. It houses up to 4 Mechanical Bees and holds 4000 mB of honey; more throughput means more Apiaries.
  Use it with an empty hand to open its screen: the address on top, the bee and frame slots (empty ones show
  faintly what goes there), the honey, 9 slots of packages waiting for a bee and 9 slots of what bees brought in.
  Type the hive's address there, or name it with a name tag (or place a hive item renamed in an anvil). Its network
  is the one of the Stock Link on the packager next to it. Goggles show the address, network, bees home and out,
  honey and frames. Breaking it drops everything in it.
- **Mechanical Bees.** Crafted from 2 brass sheets, a cogwheel, andesite alloy and a honeycomb. Use one on the
  Apiary (or put it in a bee slot) to move it in. A bee looks like the vanilla bee in brass and andesite, and you see
  the stack it carries hanging below it. Back from a trip, a bee rests 10 s before it flies again.
- **Hive frames.** The Apiary's upgrades: frames that go inside the hive, one in each frame slot. Use one on the
  Apiary (or put it in its slot) and it shows on the hive. They count for every bee of that hive. Take one out in the
  screen.
  - **Blaze Frame** (2 brass sheets, 2 magma cream): bees fly to and from the Nether.
  - **Chorus Frame** (2 brass sheets, 2 phantom membranes, popped chorus fruit): bees fly to and from the End.
  - **Compass Frame** (2 iron nuggets, a compass): bees find players, so the hive sends to `@PlayerName`.
- **Honey.** Pipe in Create's honey, or use honey bottles and buckets on the hive. Every flight costs honey.
- **Recipe.** Honeycomb, a precision mechanism, brass ingots, a beehive and a brass casing: bees that fly anywhere
  are a brass-age machine.
- **Sending.** A bee carries one stack. The hive takes packages from packagers next to it (only ones its bees can
  take where they are addressed), from funnels and hoppers, or put in its screen, and sends a bee with each stack:
  a package of 5 stacks takes 5 bees, one leaving every half second, and what's left waits until bees are back. Create packs an order at every
  packager that holds part of it: for a package waiting at a packager on the hive's network that no hive is next
  to, the hive sends a bee there for each stack, and it flies on from there.
  - Address a package to another hive's address (`*` wildcards work as in Create). If several hives match, it
    goes to one the sending hive's frames reach, then the nearest in the same dimension.
  - Address it to `@PlayerName` to send it to a player (needs a Compass Frame). Hives only send to players, never
    take from them. A player who moved to a dimension the bee can't reach gets nothing: the bee takes it back.
- **Flight.** A bee grows out of the hive as honey and sets into brass, loops once around it while climbing and flies
  off at a steady pace (about 5.6 blocks a second) on a round arc, leaning into curves, the stack swinging below it and
  honey dripping, buzzing (softly while it hovers). Every bee flies its own shape, up to 15% higher or lower and wider
  or narrower than the next, so bees sent together don't fly one line. It comes in on a curve and slows down: on top of the target hive it drops the stack off and turns
  back. At a player it hovers in front of them, turned to them, and waits ("Your order arrived" shows for a moment):
  right click it with an empty hand to take the stack (sneaking, from every bee waiting for you). Bees for the same
  player each fly to their own place in front of them and hover side by side. A bee heads for where the player looks, but turns after them slowly,
  so a glance round as it comes in doesn't swing its way in. Once there it holds still while they look around, so it
  is easy to click; it follows only once they walk off, trailing well behind. After 20 seconds the bee puts the stack in the player's inventory itself (at their feet if it is full).
  Only its own hive takes a bee in: it melts and shrinks into it. Within about 28 blocks it is seen all the way;
  further away it goes out of sight in the sky in between. Bees from a hive with a Blaze Frame leave a trail of small
  flames, with a Chorus Frame purple sparkles, and a portal swirl opens where a bee leaves for or comes from another
  dimension (to or from the Nether mostly flames). Growing and
  shrinking (out of its hive, into it, into the sky or a portal) eases in and out hard.
  - **Coats.** In the Nether a bee's brass glows red hot, in the End it is purpur. Going through a portal it changes
    coat, half before it shrinks into the swirl and the rest as it comes out on the other side.
  - **Around what is built.** If a block is in the way, the bee tries a higher arc, curving the other way, and
    without the loop or the swoop. A hive (or packager) with its top covered lets bees out and in at an open side.
  - **Through it, as honey.** Mechanical Bees run on honey: where nothing gets the bee clear (a hive under a roof, a
    player in a shut room, something built in its way since it set off) it turns to honey just before, seeps through
    the block and stays honey a moment on the other side before it sets back into brass. While it is honey, specks of
    honey a pixel big come off it. It leaves a honey stain sprayed on the block's face where it went in and where it
    came out (it fades after about 10 s), and a few drops. It sounds like it too: a deep wet squelch going in, a
    slow gurgle while it seeps through, a higher one and a drip coming out. Bees always get there.
- **Flight board.** A Display Link on an Apiary has the source Bee Flights: its bees out, soonest landing first, like
  Create's train departure boards. On a Display Board each bee is a row: when it lands, where it flies (a hive's
  address, `@player`, Home or Pickup) and what it carries. On a sign or lectern it is a line per bee.
- **Receiving.** What bees bring goes into the hive's arrived slots; funnels, hoppers and chutes take it out from
  there. A hive with no room left sends the bee home with the stack, and the sending hive tries again later.
  Redstone power closes a hive: it takes nothing while powered.
- **Buzzer.** A pager for your hives (crafted from a Stock Link and a honeycomb). Use it on a hive to link it, up to
  8 hives; sneak-use a hive to unlink it. Use it anywhere to open its screen, from any distance and dimension:
  - **Order tab:** one stock of every linked hive's network together (two hives on the same network count it once),
    the order, all their honey and bees, and Send to me with the flight time. You order items, not hives: each stack
    comes from the nearest hive that has it and can fly to you, same dimension first; if one doesn't have enough, the
    next adds the rest. Items only hives that can't reach you have are greyed out, with the reason (no Compass
    Frame, no Blaze or Chorus Frame for the dimension you're in, no bee, the hive is gone or locked).
  - **Hives tab:** every linked hive with its name, distance (or dimension), upgrades, honey and bees, and a cross to
    unlink it from afar (or right click the row); hover a row for all of it.
  - **In flight tab:** every bee of the linked hives that is out, to anyone: what it carries, from which hive to
    where (a hive, a player, a packager to fetch from, or home), and when it gets there or that it waits.
  - Use (right click unless you bound it elsewhere) adds to the order, Attack (left click) takes away; tabs and
    buttons take either.
  - While the screen is open, and a minute after, the hives and the blocks on their networks stay loaded, so ordering
    works from far away.
- **Deliver to me.** Create's stock ticker request screen gets an `@` button beside the address field. It
  addresses the order to you, and the screen shows how long the bee takes, or why no bee can come.
- **Ponder.** Hold W over the Grease Syringe, a bucket of Molten Wax or an Encased Fan for scenes on bulk waxing and
  greasing. The Apiary and Buzzer are in Create's High Logistics tag. (The Apiary's scenes come back after its
  redesign.) Ponder text and goggle tooltips colour the fluids' names like the fluids: "Mysterious Ooze" and any
  "ooze" in the ooze green (76C481), "Molten Wax" and "hot wax" in the wax cream (EFDA9C).
- **JEI.** With JEI installed, two pages of our own. Bulk Waxing: one for each thing a fan through Molten Wax
  waxes, drawn like Create's bulk washing. Cloning: one a mob, with the syringe full of its samples, 250 mB of
  Mysterious Ooze a copy, the chamber, and the mob drawn in ooze; a spawn egg's recipes lead to its page. The JEI
  test runs only with JEI: `bash gradlew runClientGameTest -PhiddenTests -Pwith_jei -PonlyTest=Jei`.
- **Creative tab.** A banner over the first row: honey meeting slime, titled Sticky Situation. The row under it is
  left empty; the items start on the second row.
- **On a schedule.** Create's Redstone Requester sends a fixed order to an address on each redstone pulse. Address
  it to a hive (or `@PlayerName`) and put a Pulse Timer in front of it: worker bees on a schedule, no extra block.

## Honey

- **Bulk Waxing.** A fan processing like Create's washing: an encased fan blowing through Molten Wax, still or
  flowing, waxes what it blows on. Copper blocks, Create's copper shingles and tiles and everything else a honeycomb
  can wax turn into their waxed version, and string into candles. Mobs in the air stream get sticky and slow. The
  catalysts are the fluid tag `create_sticky:fan_processing_catalysts/waxing` (Molten Wax) and the block tag of that
  name (empty, for packs).
- **Grease Syringe.** A syringe of wax grease, like Create's super glue, holds 5 coats; its bar shows how many are
  left. Use it on a machine (sneak if
  the machine takes items from your hand) and it needs a quarter less stress until it has turned 30,000 times: about
  2 hours at 256 RPM, 31 hours at 16 RPM, never while it stands still. A worn machine takes a new coat any time:
  it costs a whole coat and fills it back to 30,000 turns (a Mechanical Arm only regreases below a quarter). Goggles show the lower stress and the grease left; greased machines twinkle with wax now and then (a small star in the wax palette, `textures/particle/grease_glint_*.png` from `tools/grease_particles.py`, on the faces that show), and a lot more while you hold a syringe; a fresh coat twinkles all over. An empty
  syringe (crafted on a diagonal, iron nugget top right, glass bottle in the middle, iron sheet bottom left; or
  used up) fills with 250 mB of Molten Wax in a spout; the spout only takes an empty one. Wax, not honey: honey sticks, wax is what woodworkers rub on drawer runners. A Mechanical Arm can grease too: give it the syringe from a chest and the machines as outputs
  (with "Prefer First Target" and a chest last, the syringe comes back once nothing needs grease or it is empty).

## Cloning

Create has no way to make spawners; this grows mobs the way a lab clones them, from samples.

- **Ooze Syringe.** Use it on a mob to take a sample: once per mob, one kind of mob per syringe, 30 at most. The
  poke deals 0.5 damage (its own damage type, `create_sticky:syringe`, no knockback: "was poked to death by"), so
  neutral mobs take offence. Its bar fills as it goes, a full one glints, and it says why it refuses (already
  sampled, a copy, another kind, full). Sampled mobs now and then drip a green speck above their heads; while you hold a syringe they drip a
  lot more and the ones in sight get a quiet ooze-green outline (a synced data attachment, `create_sticky:sampled`; a
  mob that turns into another, like a villager into a witch, starts afresh and can be sampled again).
  Bosses (the Ender Dragon, the Wither and the Warden, tag `create_sticky:unclonable`) give no samples. Villagers
  give one instead of opening their trades. Crafted on a
  diagonal: copper nugget top right, glass bottle in the middle, copper sheet bottom left.
- **Mysterious Ooze.** A fluid: a mixer turns a slime ball, an experience nugget and 250 mB of water into 250 mB.
  Its own still, flow and bucket textures (placeholders recoloured from Create's honey).
- **Cloning Chamber.** One block, like a spawner. Use a syringe with 30 samples on it to set its mob (that empties
  the syringe). Pipe Mysterious Ooze in from the top (only the top takes it; 2000 mB tank, 250 mB a copy) and turn
  it with a shaft from below (2 SU per RPM). Like a spawner it lets copies out in batches, 3 to 6 at random: a
  batch takes 10 seconds at 256 RPM, longer the slower it turns, and needs its ooze (750 to 1500 mB) in the tank
  first. The ooze shows inside at its level, with a stream pouring in from the top while it is piped in. When a batch
  is grown the ooze bubbles for 2 seconds, puffing green out of the top, then it bursts: ooze puffs and splashes out
  all round it, a ring of ooze lands on the ground, and the copies climb out dripping ooze, within 4 blocks, light or
  dark. As a spawner, it waits while 6 copies of its mob are around and stops letting a batch out once there are 6. A
  redstone signal pauses it: nothing grows or comes out until the signal goes.
  Goggles show its mob, its ooze, the seconds until the next wave, or what it waits for; a comparator reads its ooze like a tank's. Broken, it keeps its mob (the ooze is lost). Hard to make: a mechanical crafter puts it together from 5 framed glass, 2 precision
  mechanisms, a nether star, 2 brass sheets and a brass casing (` GGG  / GPNPG /  BCB `).
- **Ooze copies.** The mob in ooze: drawn with its own shape in a see-through ooze texture, without its layers
  (armour, held items, wool). Same AI; never babies; they do not breed or trade. Half the drops (from any of their
  loot tables), a quarter of the experience. Hurt, they squish; dead, they splat into ooze. They are marked with a
  synced data attachment (`create_sticky:ooze_copy`), stay copies when they split (slimes, magma cubes) or turn
  into another mob (a zombie drowning, a tadpole growing up), and give no samples.

## Honey harvest

How beekeepers really do it: removable combs, a knife for the wax caps, a spinning extractor.

- **Comb Hive** (planks, 3 Empty Combs, planks). A beehive for vanilla bees that holds up to 4 combs instead of a
  honey level. Every 4 loads of nectar the bees bring in cap the next Empty Comb; the comb tops stick out of the lid,
  bare wood when empty, golden when capped. Use it with an Empty Comb to put one in; with an empty hand it gives a
  Capped Comb (sneak: an empty one). As with a beehive, the bees get angry unless a campfire smokes them from below.
  Hoppers, funnels and Mechanical Arms put Empty Combs in and take Capped Combs out; a comparator reads the capped
  ones.
- **Empty Comb** (8 sticks round a honeycomb, makes 2): a frame of wax foundation.
- **Uncapping.** A Mechanical Saw cuts a Capped Comb into an Uncapped Comb and Wax Cappings.
- **Extracting.** A mixer spins 250 mB of honey out of an Uncapped Comb in a basin and leaves the Empty Comb, so the
  combs go round: hive, saw, mixer, hive.
- **Wax Cappings.** A heated mixer melts them into 100 mB of Molten Wax.

## Wax

- **Molten Wax.** A fluid: a heated mixer melts 1 honeycomb into 100 mB. You swim in it as in Create's honey (it puts
  fire out, you can drown), but it is thick: Slowness II, slow swimming, and you sink very slowly.
- **Quick Ox.** A spray of quick oxidation: ages copper one stage per spray: one block, the 3x3 patch when sneaking, or the copper golem.
  Waxed copper doesn't age. The Spray Bottle (glass bottle + 2 copper nuggets) fills with 1000 mB (4 bottles) of
  Swiftness at a spout: 50 sprays from Swiftness, 75 from strong Swiftness, 100 from long Swiftness. Used up, it
  leaves the empty Spray Bottle. The liquid and the use bar are Swiftness blue; a
  spray shoots twinkling Swiftness-blue stars from the bottle onto the copper. An axe still scrapes, as in vanilla.
- **Wax Cylinders.** A basin compacts 250 mB of Molten Wax into a Blank Wax Cylinder.
- **Wax Recorder** (brass casing + Redstone Link + iron nugget). Put a blank cylinder in, then click it with a Linked
  Controller: that binds the controller's 6 buttons. Recording starts at the first press; click the Recorder again to
  stop (5 minutes at most). It listens on the buttons' Redstone Link frequencies, so it records whatever transmits on
  them. Click it empty-handed to take the cylinder out.
- **Cylinder Player** (brass casing + Redstone Link + shaft). Plays a recorded cylinder on a loop, holding the
  recorded buttons on their frequencies in the recorded rhythm. The shaft goes in at its back: 32 RPM plays as
  recorded, 64 twice as fast, 16 at half speed; standing still, it lets go of every button.
- **Copies.** A Deployer holding a recorded cylinder presses it onto a blank one on a depot or belt and keeps the
  master.

## Flight times

A flight is a visible takeoff, a timer, and a visible landing, flown at the bee's own pace: a trip is never shorter
than the bee takes to be seen taking off and landing (about 7 s to 9 s). A bee arriving at a hive nobody is near still
delivers: the hive's chunk is loaded for a moment.

| Trip | Time | Honey | Needs |
|---|---|---|---|
| Within the Overworld | 2 s + 1 s per 16 blocks, at least the seen takeoff and landing | 25 mB per started 200 blocks | - |
| Into, out of or within the Nether | 30 s | 500 mB | Blaze Frame |
| Into, out of or within the End | 40 s | 500 mB | Chorus Frame |
| Between two other dimensions (mods) | 30 s | 500 mB | - |
| To a player | as above | as above | Compass Frame too |

On top of the trip, the stack the bee carries costs 25 mB. Over long distances bees are slower than a train (about
16 blocks a second against a train's 28) but need no track: trains win long hauls, bees win short trips and orders
to yourself.

After delivering, the bee flies home the same way. If it can't deliver, because the player went offline or somewhere
the bee can't fly, or the hive is full, closed or gone, it brings the stack back (and tells the player): it waits in
the hive again, addressed as before, and the hive waits 10 s before sending again. A pickup at another packager costs the honey of both legs. Back home, a bee
rests 10 s before it flies again.

The numbers are in `StickyConfig`.

## Replacing the placeholder art

- Blockbench projects of the blocks and the Mechanical Bee, with their textures, are in `models/` (see its README).
- Apiary: `assets/create_sticky/models/block/apiary.json` with
  `textures/block/apiary_{side,top,bottom,front,glass}.png` (the placeholders come from `tools/apiary_textures.py`,
  which never writes over a file that is there). The model faces north; the blockstate turns it. Front and back are
  `apiary_front.png` round an open window, with a clear pane (`apiary_glass.png`) set 1 px in; inside, the walls
  (2 px thick), the bottom board (3 px) and the rim (3 px) look inward. `ApiaryRenderer` draws the honey between the
  walls, just inside the panes, from the bottom board up to its level.
- Frames in the hive: `models/block/apiary_{blaze_frame,chorus_frame,compass_frame}.json` (parts of the multipart
  `blockstates/apiary.json`), standing front to back, Blaze left, Chorus middle, Compass right seen from the front,
  with `textures/block/hive_frame_{blaze,chorus,compass}.png`: the frame face on, its first two columns also its
  ends seen through the glass.
- Mechanical Bee: `textures/item/mechanical_bee.png`. The frame items: `textures/item/{blaze,chorus,compass}_frame.png`,
  each its frame's block face (`hive_frame_<kind>.png`) held face-on with the top bar's lugs sticking out; after
  repainting a face, `frame_item` in `tools/hive_textures.py` makes its item again. The Apiary screen:
  `textures/gui/apiary.png` (176x214 of a 256x256 sheet; the slots sit where `ApiaryMenu` puts them). All written by
  `tools/hive_textures.py`.
- The flying Mechanical Bee is the vanilla bee recoloured as the game loads (`MechanicalBeeTextures`): every vanilla
  bee colour (`textures/palettes/bee_key.png`) becomes the one in `textures/palettes/bee_mechanical.png`, both from
  `tools/bee_palette.py` (one hue-shifted ramp per part: brass fur, andesite stripes, glass wings). Own textures win:
  `textures/entity/mechanical_bee/<vanilla name>.png` (for example `bee_angry.png`).
- Buzzer: `textures/item/buzzer.png`, a honey recolor of the texture of Create's Linked Controller, on that
  controller's 3D model (`models/item/buzzer.json`). A stand-in until the Buzzer has a look of its own.
- Grease Syringe: `textures/item/grease_syringe.png` (one texture; the bar shows how full it is).
- Ooze Syringe: `textures/item/ooze_syringe.png`.
- Cloning Chamber: `textures/block/cloning_chamber.png` (a cut-out cage; the model is a plain cube for now). Ooze
  copies: `textures/entity/ooze_copy.png`, a 6x6 tile repeated over a texture the size of each mob's own, so an ooze
  pixel is a pixel of the mob (keep it see-through). Placeholders from
  `tools/cloning_textures.py`, which keeps repainted ones. Mysterious Ooze: `textures/block/mysterious_ooze_still.png`
  (32 frames of 16x16, like water's) and `textures/block/mysterious_ooze_flow.png` (32 frames of 32x32), each with
  `frametime` 2 in its `.mcmeta`; placeholders recoloured from Create's honey, the still one made to wobble. Bucket:
  `textures/item/mysterious_ooze_bucket.png`, a placeholder recoloured from Create's honey bucket.
- Palettes for painting (GIMP `.gpl`, Aseprite loads them): `palettes/molten_wax.gpl` for the hot wax liquid,
  `palettes/ooze.gpl` for the mod's own ooze and slime (vanilla slimes keep their colours).
- Comb Hive: `models/block/comb_hive.json` with `textures/block/comb_hive_{side,front,top,bottom}.png`; the comb tops
  in the lid are `models/block/comb_hive_comb[_capped]_{1..4}.json` (parts of the multipart
  `blockstates/comb_hive.json`) with `textures/block/comb_hive_bar[_capped].png` (rows 0-1 the long side, rows 2-3
  the top). The combs and cappings: `textures/item/{empty,capped,uncapped}_comb.png`, `textures/item/wax_cappings.png`.
  All written by `tools/harvest_textures.py`.
- Buzzer screen: `textures/gui/buzzer.png`, 256x256, written by `tools/buzzer_gui.py` (a hive box: wooden
  frame with brass corners, honey-glazed wax banner, the dark hive with a faint honeycomb for the stock, a wax shelf
  for the order, wax cells for the bees, a honey Send button over a plaque for the flight time, the entrance at the
  bottom). The screen is the top 256x196; below it are the sprites (tab and open tab, Send to me hovered,
  the network lights, a Hives tab row's wax plate and its unlink cross), listed at the top of the tool, used by
  `BuzzerScreen`. The screen draws the rest: Create's
  honey in the tank, moving as in the world, the drop running down the frame, a Mechanical Bee buzzing in the bee
  cell (sitting still when none are at home) and the hives' frames.
- Molten Wax: the fluid is Create's honey recoloured as the game loads (`paletted_permutations`): palette
  `textures/palettes/molten_wax.png`, written by `tools/wax_palette.py`. Bucket: `textures/item/molten_wax_bucket.png`,
  a placeholder recoloured from Create's honey bucket.
- Quick Ox, Spray Bottle, Blank Wax Cylinder, Wax Cylinder: `textures/item/<name>.png`.
- Wax Recorder and Cylinder Player: Create's brass casing (by reference) with our fronts,
  `textures/block/wax_recorder_front{,_loaded,_recording}.png` and `cylinder_player_front{,_loaded}.png`. The
  Player's half shaft at the back is Create's.
- `tools/wax_textures.py` writes the wax placeholders.
- Creative tab banner: `textures/gui/creative_banner.png`, 162x18 (the width of the 9 item slots, a row high). Keep
  the left third calm, the title goes there. Its border, a slot-like bevel as Aeronautics' banners
  have, is painted in. Placeholder from `tools/banner_texture.py` (which keeps a repainted one). The title is drawn over it by
  `CreativeBanner`, "Sticky" in honey and "Situation" in slime (`create_sticky.creative_banner.*` in `en_us.json`).
- `tools/placeholder_textures.py` writes the current placeholder textures (honey splat, stain and speck particles
  among them).

## Development

```bash
bash gradlew build                                   # jar in build/libs
bash gradlew runClient                               # play, with JEI (-Pno_jei: without)
bash gradlew runClientGameTest -PhiddenTests         # scripted test + screenshots (build/run/clientGameTest/screenshots)
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=Hive,FlightRoute   # only the tests whose names contain these
bash gradlew runClientGameTest -PhiddenTests -PrealClock   # bees rest and cross dimensions at real speed (fast by default)
bash gradlew runClientGameTest -PhiddenTests -PponderSchematics -PonlyTest=PonderSchematics   # rebuild the Ponder schematics
python3 -I tools/block_preview.py out.png create_sticky:apiary create:mechanical_press   # draw blocks, no game
python3 -I tools/block_preview.py out.mp4 'create:block/cogwheel/shaftless@spin:y'      # a part moving
python3 -I tools/entity_preview.py out.png minecraft:bee minecraft:zombie            # draw entities, no game
python3 -I tools/entity_preview.py out.mp4 minecraft:zombie --walk 0.8               # walking
python3 -I tools/block_preview.py out.png create_sticky:apiary --views all            # every side, top and bottom
python3 -I tools/entity_preview.py out.mp4 minecraft:bee --turntable                  # the camera goes round it
python3 -I tools/entity_preview.py out.mp4 'minecraft:bee@sway:z:14+item:create:cardboard_package_12x12@move:0,-5,0+fx:create_sticky:honey_bit'
                                                                    # a scene: entity, item and particles
python3 -I tools/bee_palette.py --preview out.png      # the vanilla, Mechanical and honey bee
```

`tools/block_preview.py` draws block models as the game does (blockstates, parents, rotations, UVs, side shading,
animated textures), from this project's assets, the mod jars `build.gradle` depends on and Minecraft's; parts a
block entity renderer moves are added with `+` and moved with `@spin`, `@bob`, `@turn` and `@move`.
`tools/entity_preview.py` draws entity models built and posed by the game's own code (`EntityModelExport` in the
game test sources, run by `bash gradlew exportEntityModel` without starting the game): any vanilla layer, or a
model from code, walking or with its render state set; a row can be a scene of entities, items, blocks and a mod's
particles together, with keyframed moves and texture blends. Run either without arguments for all options; the project
skill `minecraft-block-entity-preview` says when to use which.

Item descriptions work like Create's ("Hold [Shift] for Summary"): the text is in `en_us.json` under
`<item key>.tooltip.summary`, `.tooltip.condition1`, `.tooltip.behaviour1` and so on (`_word_` is highlighted), and
the item is listed in `client/StickyTooltips.java`. `TooltipClientGameTest` checks every one has a summary and no
line is too wide.

The Ponder scenes are in `src/client/.../client/ponder`, their schematics in `assets/create_sticky/ponder`.
`PonderSchematicsClientGameTest` builds each schematic in a test world and saves it there (only with
`-PponderSchematics`); change a layout there, not by hand. `PonderClientGameTest` plays every scene, checks that
its texts are in `en_us.json` (if not, it writes the expected entries to `build/run/clientGameTest/ponder_lang.json`
and fails) and takes screenshots every 5 seconds.
