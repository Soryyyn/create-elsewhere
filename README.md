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
  player each fly to their own place in front of them and hover side by side. They drift after the player lazily, not stuck to their view: a glance around leaves
  them where they are, and they trail well behind someone walking. After 20 seconds the bee puts the stack in the player's inventory itself (at their feet if it is full).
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
- **Slime Rebounder.** A slime pad on an andesite casing (a slime block over an andesite casing) that throws on what
  a Weighted Ejector throws at it, so throws can go further than an ejector's 32 blocks or around corners. Aim it like
  an ejector: hold it, sneak-click the target, then place it (each throw is at most 32 blocks, on a straight line).
  It needs no rotation.
  - Items an ejector (or another rebounder) throws at it fly on to its target. Belts, funnels and chutes can't feed
    it: it only throws on what is thrown at it.
  - Players and mobs an ejector throws at it bounce on too. Anything else that falls on it only lands softly, without
    fall damage, and walking over it does nothing.
  - To aim it elsewhere, break it and place it again (Create's wrench re-aiming is for ejectors only).
- **Ponder.** Hold W over Wax Grease, a Grease Tube, the Slime Rebounder, a Honeycomb Block or an Encased Fan for
  scenes on bulk waxing, Wax Grease and the rebounder. The Apiary and Buzzer are in Create's High Logistics
  tag, the Slime Rebounder in Item Transportation. (The Apiary's scenes come back after its redesign.)
- **On a schedule.** Create's Redstone Requester sends a fixed order to an address on each redstone pulse. Address
  it to a hive (or `@PlayerName`) and put a Pulse Timer in front of it: worker bees on a schedule, no extra block.

## Honey

- **Bulk Waxing.** A fan processing like Create's washing: an encased fan blowing through a honeycomb block (the air
  goes through its cells) waxes what it blows on. Copper blocks, Create's copper shingles and tiles and everything
  else a honeycomb can wax turn into their waxed version, and string into candles. Mobs in the air stream get sticky
  and slow. The catalyst blocks are the block tag `create_sticky:fan_processing_catalysts/waxing`.
- **Wax Grease.** A tube of wax grease, like Create's super glue, holds 5 coats. Use it on a machine (sneak if
  the machine takes items from your hand) and it needs a quarter less stress until it has turned 10,000 times: about
  39 minutes at 256 RPM, 10 hours at 16 RPM, never while it stands still. It takes a new coat once less than a
  quarter is left. Goggles show the lower stress and the grease left; greased machines glint with wax. The last
  coat leaves an empty tube: fill it with 250 mB of Molten Wax in a spout, or craft it with a honeycomb (empty
  tube: iron sheet + iron nugget). Wax, not honey: honey sticks, wax is what woodworkers rub on drawer runners. A Mechanical Arm can grease too: give it the tube from a chest and the machines as outputs
  (with "Prefer First Target" and a chest last, the tube comes back once nothing needs grease).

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

## Magma

A magma cube in a cage eats what a factory throws away and heats with it.

- **Empty Magma Burner** (mechanical crafting: an Empty Blaze Burner between sturdy sheets, two magma blocks on top, a
  precision mechanism below). Use it on a magma cube of any size to catch it: a **Magma Burner**.
- **Heat.** Under a basin it heats like a blaze burner, only longer, and Create's boilers take its heat too. It eats anything,
  one item at a time, by hand, funnel, chute, belt or hopper (anything without a better use is junk):
  junk 5 s, wood and other furnace fuel 22.5 s, coal 120 s, magma cream 180 s (half again a blaze burner's times);
  a lava bucket (the bucket comes back) or a block of coal fills it. Liquid Magma comes in by pipe: 100 mB is worth a
  magma cream. It holds 1000 s and takes only what fits, except nearly out, when it takes anything and fills to the
  top; what it won't take is used as against any block (a block is placed). The cube in the cage grows as it fills: small up to a
  third, medium up to two thirds, large above. With no fuel it smoulders; with nothing above to heat it pauses and
  keeps its fuel.
- **Magma Brulee.** Fed one, it superheats for 320 s (soul flames), twice as long as a blaze cake does a blaze burner.
- **Filter and mode** on its sides: the filter lets only matching items in; the mode (Wrench, like any scroll
  value) is Heat or Disperse. Dispersing, it is a trash can: it takes whole stacks and destroys one item a second,
  with no heat and its fuel kept.
- **Liquid Magma.** A heated mixer melts a magma cream into 100 mB; lava (100 mB) and a magma cream make 200 mB, no
  heat needed. A press compacts 100 mB back into a magma cream. It is lava (it sets you on fire and burns you), but
  water hardens it into a magma block from a source and netherrack from flowing. It is thick like Molten Wax:
  Slowness II, slow swimming, and you sink very slowly.
- **Brulee Base.** A mixer stirs a magma cream, an egg and a honey bottle into it (the bottle comes back). A spout
  burns its top with 250 mB of Liquid Magma: a Magma Brulee.
- **Heat Pipe** (crafted as Create's fluid pipe, in iron: an iron ingot between two iron sheets, makes 4). Carries
  Magma Burners' heat to basins and boilers elsewhere, so the burners can stay together in one boiler room. It is
  shaped like Create's fluid pipe: pipes join each other, open with a rim up into the burners standing on them and under a
  basin or boiler on top, and a junction gets a casing. Iron, dark and a little rusty; dark red going orange when
  heated, blue and purple (steel's temper colours) when superheated. Like Create's stress:
  - every lit burner on a network heats up to 4 basins or boilers sitting on its pipes (or on the burners
    themselves); more burners add up. Goggles on a pipe or burner show the load ("Heat 7 / 8") and the heat.
  - a burner burns its usual times whether it heats 1 target or 4.
  - overloaded (more targets than the burners can heat), the whole network goes cold and the burners pause, keeping
    their fuel and still taking items until full. A burner more or a target less and they carry on.
  - the network is as hot as its coldest lit burner: superheating every target takes a Magma Brulee in every burner.
    A burner without fuel, or dispersing, doesn't count.
  - no length limit.

## Ooze

Slime chunks and the basalt deltas get a use beyond mob farms.

- **Ooze Well** (iron sheet, shaft, iron sheet over a Mechanical Pump over a fluid pipe). A well pump: a gearbox with
  the shaft through it and, on top, a glass pump chamber in copper that strokes up and down over a plunger once a
  turn, rising a fifth of a block over the well, with what it pumped showing inside. On a slime chunk (where slimes
  spawn) it pumps **Liquid Slime**, in the basalt deltas **Liquid Magma**; anywhere else it finds nothing. It pumps
  1 mB a tick for every 16 RPM into its own 1000 mB tank; pipes take it at the copper flanges on its two sides across
  the shaft. Stress 8 per RPM. A chunk gives all its wells together 80 mB a second (one well at 64 RPM): when more
  would pump more, each slows alike. Goggles show what it pumps and how fast, or that there is nothing below, and
  how tapped out the chunk is.
- **Liquid Slime.** Water, like Create's honey, but thick (Slowness II, slow swimming, you sink very slowly). A press
  compacts 100 mB into a slimeball (and slimeballs into slime blocks, as Create compacts any 3x3 recipe). A heated
  mixer turns 100 mB and a blaze powder into 100 mB of Liquid Magma, as a slimeball and blaze powder make magma
  cream, so a slime well also feeds the Magma Burner.
- **Dowsing Rod** (two slimeballs on a Y of three sticks). Use it to learn whether you stand on a slime chunk, in the
  basalt deltas or on nothing: the sticks twitch, a squish, and a line over the hotbar. One use a second.

## Bendy Shaft

A flexible shaft: rotation between two shafts round a bend, where belts only join parallel shafts and gearboxes need
a staircase of parts. Real flex shafts are a wire coil in a rubber sheath; here it is a shaft wound in slime.

- **Bendy Shaft** (a shaft, an iron sheet and two slimeballs). Click the free end of a plain shaft (nothing turning
  on it), then the end of another: both get a square collar of slime held in an iron cage, and the cable hangs
  between them: a shaft
  drawn out of a slime block, Create's axle inside a square slime shell, both turning together; the shell swells in
  slow waves, hangs a little below the shaft and now and then drips. Up to 8 blocks of cable,
  one Bendy Shaft per 2 blocks; blocks in the way stop it, like a chain conveyor. Stress 0.5 per RPM at each end.
- **The far shaft turns the same way at the same speed.**
- **The tighter it bends, the slower it may turn**, and the longer the cable, the further it may bend: what counts is
  the bend per block of cable. Up to 10° per block it turns at any speed, up to 20° at 128 RPM, up to 30° at 64 RPM.
  So a right angle over 7 blocks turns at 128 RPM and over 3 at 64, but over 2 it tears; turning round takes 6 blocks.
  Turned faster or bent tighter, it tears: the goo bursts, its Bendy Shafts drop at its middle, and both ends turn back
  into shafts. The bend counts the whole curve, so an S-bend between offset shafts counts both of its bends; the sag
  doesn't count.
- While you pick the second end a line shows where the cable would hang: green turns at any speed, yellow is limited,
  red can't hang (too long, in the way) or would tear as soon as it turns; a line over the hotbar says the bend, the
  length, the fastest it may turn and the cost. Goggles on an end say the same. Sneak-use the item to forget a first end.
- A wrench on either end takes it down and gives the items back; breaking an end drops them and the shaft, and the
  other end turns back into a shaft.

## Detonation Hood

The sulfur cube takes blasts that kill everything else, and one that swallows TNT turns into a ticking bomb. The
Detonation Hood puts that to work over a Create basin: industry really does make diamond powder from carbon and shape
metal parts with explosions in sealed chambers.

- **Detonation Hood** (a shaft over sulfur bricks round an andesite casing, sulfur bricks and glass under it). It sits
  two blocks over a basin like a press or mixer, turned by a shaft (4 stress units per RPM). Under it hangs a glass
  bell on a rod. Use a **Sulfur Cube Bucket** on the hood to put a grown cube into the bell (babies can't swallow
  TNT), an empty bucket to take it out again (not while the bell is down). Breaking the hood lets the cube out alive.
- **TNT and a batch go into the basin**, by hand, funnel, chute or hopper. When the basin holds something a blast
  works on and TNT, the bell comes down onto the basin (faster the faster it turns), the cube swallows one TNT, the
  fuse runs 4 s, the cube swells and it blows: smoke bursts out under the bell's rim, the cube is squashed flat and
  wobbles back, and the recipe is done **up to 64 times at once**, as often as the basin holds the ingredients and
  has room for the results. Then the bell rises. Nothing outside is hurt and no block breaks.
- **What a blast makes**, per item: iron, gold, copper and brass ingots into their sheets; stone and cobblestone into
  gravel, gravel into sand; coal blocks into **Diamond Dust**, one in five on average. Nine Diamond Dust craft a
  diamond.
- Results come out of the basin the Create way: its spout onto a belt or depot, or a funnel. Goggles on the hood say
  why it is or isn't blasting (no basin, no cube, not turning, nothing to blast, waiting for TNT) and its stress.
- More blasts are data: `data/<namespace>/recipe/*.json` with `"type": "create_sticky:detonating"`, written like
  Create's mixing (`ingredients`, `fluid_ingredients`, `results`, `fluid_results`, `heat_requirement`) for one go.

## Mining Charges

Quarries blast rock away in flat steps. These do it the Create way: exactly their shape, every block kept.

- **Tunnel Charge** clears a 3x3 tunnel 16 blocks deep in the direction it faces. **Layer Charge** clears a flat
  9x9 layer in front of it. Both: sulfur, gunpowder and paper.
- A charge faces **away from whoever placed it**: into the wall you look at, or down into the floor when placed
  looking down. A Deployer places it facing the Deployer's way. Look at a placed charge, or hold one, to see the
  outline of what it will clear (red once lit).
- **Redstone** lights the fuse (smoke and sparks at its back) and it blows 3 s later. Every block in the shape drops
  what a netherite pickaxe would mine from it (stone as cobblestone, ores as their drops, containers with their
  contents), gathered as a few stacks in the middle of the shape. **Nothing outside the shape is touched** and no
  mob, player or contraption is hurt. Fluids, bedrock and what TNT can't break (obsidian and the like) stay.
- **Charges in the shape go off after it**: a Layer Charge in the layer another one clears sets off and clears the
  next layer down. A Create world eater: a gantry with a Deployer sets a Layer Charge, it blows, the gantry moves
  down, a moving funnel picks up.

## Honey sticks, slime bounces

One rule for the whole mod: whatever sticks or glues is honey, whatever bounces is slime.

- **Honey Blob.** Honey's slimeball. A honey bottle crafts into one (the bottle comes back), a basin compacts 250 mB
  of honey into one, 4 make a honey block and a honey block crafts back into 4.
- **What sticks takes a Honey Blob, not a slimeball:** the sticky piston, Create's Sticky Mechanical Piston,
  Sticker, Super Glue and Package Frogport, and a chassis side turns sticky with a Honey Blob in hand (or Super Glue,
  as before; a slimeball no longer does). Create's dough + lime dye slimeball is gone: slime only comes from slimes.
- **Honey Look.** A built-in resource pack, on by default (switch it off in the Resource Packs screen): the sticky
  piston face and the sticky chassis sides look like honey instead of slime, and the Sticker's sticky face is a honey
  block. Super Glue stays green. The Frogport's tongue tip is honey too.

## Wax

- **Molten Wax.** A fluid: a heated mixer melts 1 honeycomb into 100 mB. You swim in it as in Create's honey (it puts
  fire out, you can drown), but it is thick: Slowness II, slow swimming, and you sink very slowly.
- **Beeswax Polish.** Waxes copper like a honeycomb: one block, or sneak for the 3x3 patch facing you, and the copper
  golem. 50 uses; the empty Polish Tin (iron sheet + white wool) fills with 1000 mB of Molten Wax at a spout.
- **Patina Spray.** Ages copper one stage per spray: one block, the 3x3 patch when sneaking, or the copper golem.
  Waxed copper doesn't age. 50 uses; the empty Spray Bottle (glass bottle + 2 copper nuggets) fills with 1000 mB of
  water at a spout. An axe still scrapes, as in vanilla.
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
- Mechanical Bee and the upgrade items: `textures/item/{mechanical_bee,blaze_frame,chorus_frame,
  compass_frame}.png`. The Apiary screen: `textures/gui/apiary.png` (176x214 of a 256x256 sheet; the slots sit
  where `ApiaryMenu` puts them). All written by `tools/hive_textures.py`.
- The flying Mechanical Bee is the vanilla bee recoloured as the game loads (`MechanicalBeeTextures`): every vanilla
  bee colour (`textures/palettes/bee_key.png`) becomes the one in `textures/palettes/bee_mechanical.png`, both from
  `tools/bee_palette.py` (one hue-shifted ramp per part: brass fur, andesite stripes, glass wings). Own textures win:
  `textures/entity/mechanical_bee/<vanilla name>.png` (for example `bee_angry.png`).
- Buzzer: `textures/item/buzzer.png` (still the Hive Link's art).
- Wax Grease and the empty tube: `textures/item/wax_grease.png`, `textures/item/grease_tube.png`.
- Comb Hive: `models/block/comb_hive.json` with `textures/block/comb_hive_{side,front,top,bottom}.png`; the comb tops
  in the lid are `models/block/comb_hive_comb[_capped]_{1..4}.json` (parts of the multipart
  `blockstates/comb_hive.json`) with `textures/block/comb_hive_bar[_capped].png` (rows 0-1 the long side, rows 2-3
  the top). The combs and cappings: `textures/item/{empty,capped,uncapped}_comb.png`, `textures/item/wax_cappings.png`.
  All written by `tools/harvest_textures.py`.
- Slime Rebounder: `models/block/slime_rebounder.json`, built from Create's andesite casing and the vanilla slime
  block textures (by reference, nothing copied): a casing base, a backboard on the side opposite the throw and a
  slime cube with an inner core like the slime block's. Facing north it throws north, so the backboard is south.
- Buzzer screen: `textures/gui/buzzer.png`, 256x256, written by `tools/buzzer_gui.py` (a hive box: wooden
  frame with brass corners, honey-glazed wax banner, the dark hive with a faint honeycomb for the stock, a wax shelf
  for the order, wax cells for the bees, a honey Send button over a plaque for the flight time, the entrance at the
  bottom). The screen is the top 256x196; below it are the sprites (tab and open tab, Send to me hovered,
  the network lights, a Hives tab row's wax plate and its unlink cross), listed at the top of the tool, used by
  `BuzzerScreen`. The screen draws the rest: Create's
  honey in the tank, moving as in the world, the drop running down the frame, a Mechanical Bee buzzing in the bee
  cell (sitting still when none are at home) and the hives' frames.
- Honey Blob: vanilla's slimeball recoloured to honey as the game loads (`paletted_permutations` in
  `assets/minecraft/atlases/items.json`, palettes `textures/palettes/slime_ball_key.png` and `honey_blob.png`). To draw
  your own, point `models/item/honey_blob.json` at `create_sticky:item/honey_blob` and add
  `textures/item/honey_blob.png`.
- Honey Look: `resourcepacks/honey_look/assets/create_sticky/honey_look.json` lists the textures it recolours and a
  ramp from slime brightness to honey colour (`HoneyLook`: every slime-green pixel takes the honey colour of its
  brightness), and patches: squares it paints with other textures instead (the Sticker's face gets the honey block's
  shell over its core, read from whatever packs are loaded). Own textures win: put a honey PNG at the texture's own path in the pack (for example
  `resourcepacks/honey_look/assets/minecraft/textures/block/piston_top_sticky.png`); with no slime-green left in it,
  nothing is recoloured. `tools/honey_look.py` writes the list, the ramp and the Honey Blob palettes.
- Molten Wax (fluid and bucket) is Create's honey recoloured as the game loads (`paletted_permutations`): palette
  `textures/palettes/molten_wax.png`, written by `tools/wax_palette.py`.
- Beeswax Polish, Polish Tin, Patina Spray, Spray Bottle, Blank Wax Cylinder, Wax Cylinder:
  `textures/item/<name>.png`.
- Wax Recorder and Cylinder Player: Create's brass casing (by reference) with our fronts,
  `textures/block/wax_recorder_front{,_loaded,_recording}.png` and `cylinder_player_front{,_loaded}.png`. The
  Player's half shaft at the back is Create's.
- `tools/wax_textures.py` writes the wax placeholders.
- Honey Look regions: rectangles of a texture whose slime-green turns to honey, for textures that also have green
  that isn't slime (the Frogport's tongue tip on `create:block/port2`).
- Magma Burner and Empty Magma Burner: `models/block/magma_burner_cage.json` (a blackstone floor with glowing
  cracks, corner posts, bars and a rim), `textures/block/magma_burner_{cage,floor}.png`; the burner's item adds a cube
  (`models/block/magma_burner_item.json`, `textures/block/magma_burner_cube.png`). In the world `MagmaBurnerRenderer`
  draws vanilla's magma cube in the cage, sized by how full it is and squishing faster the hotter it burns.
- Brulee Base and Magma Brulee: `textures/item/{brulee_base,magma_brulee}.png`. All written by
  `tools/magma_textures.py`.
- Heat Pipe: Create's fluid pipe models (as parents) with Create's pipe textures recoloured to iron as the game loads
  (`paletted_permutations` of `create:block/pipes` and `pipes_connected`): key `textures/palettes/heat_pipe_key.png`,
  palettes `heat_iron.png` (cold), `heat_iron_hot.png` and `heat_iron_superheated.png`, written by
  `tools/heat_pipe_palette.py`. Repaint a palette to recolour, or draw own textures and point the models at them:
  `blockstates/heat_pipe.json` and `models/block/heat_pipe/{cold,hot,superheated}/` are written by
  `tools/heat_pipe_models.py` (texture `0` of each model; the cores use the `_connected` texture).
- Liquid Magma (fluid and bucket) is Create's honey recoloured as the game loads (`paletted_permutations`): palette
  `textures/palettes/liquid_magma.png`, written by `tools/magma_palette.py`.
- Bendy Shaft: the item `textures/item/bendy_shaft.png`, written by `tools/bendy_textures.py`. The cable is drawn
  with Create's axle (`create:block/axis`, its middle 4 px) inside vanilla's slime (`minecraft:block/slime_block`,
  its middle 8 px); paint `textures/block/bendy_shaft/core.png` or `goo.png` (16x16, along the cable top to bottom,
  a block of it per texture; the cable shows the middle 4 or 8 px across) and they are used instead. The collar on
  each end is `models/block/bendy_coupling/cuff.json` (modelled on the top end, drawn see-through, turning with the
  shaft); the shaft through it is Create's. Its iron cage is `textures/block/bendy_shaft/cage_side.png` (the band,
  bars and posts, 12 x 7 px in the middle top; the cable's side on top) and `cage_end.png` (the ring round the cable,
  12 x 12 px in the middle), written by `tools/bendy_textures.py`.
- Detonation Hood: `models/block/detonation_hood/{block,bell,item}.json`, drawn with vanilla's sulfur bricks,
  polished and chiseled sulfur and glass and Create's andesite casing; the bell and its rod are the moving part. The
  cube inside is vanilla's sulfur cube. Diamond Dust is `textures/item/diamond_dust.png`, written by
  `tools/detonation_textures.py`.
- Mining Charges: `textures/block/mining_charge/{side,back,back_lit,tunnel_front,layer_front}.png`, written by
  `tools/charge_textures.py`; one model for both, `models/block/mining_charge/base.json` (front north, back south).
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
