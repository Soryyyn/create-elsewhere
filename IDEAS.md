# Accepted ideas

Ideas we agreed to build. Each one moves to the README once it's in the mod.

## Build order

1. Honey sticks, slime bounces: Honey Blob, recipe swaps, resource pack
2. Wax Cylinder, Beeswax Polish & Patina Spray, candles
3. Apiary and Mechanical Bees redesign, Buzzer
4. Honey harvest, Molten Wax, Wax Grease
5. Magma Burner, Magma Brulee, Heat Pipe
6. Slime Bumper, Coil Shaft, Ooze Well, Dowsing Rod
7. Detonation Chamber, Mining Charges, Brimstone Glass

## Wax Cylinder, Wax Recorder & Cylinder Player

Record a machine by driving it once, then replay it forever. Vanilla only uses wax to stop copper from oxidizing; real
beeswax was also the first sound recording medium (Edison's wax cylinders).

- **Problem:** Create lets you drive cranes, gantries and pulleys by hand with the Linked Controller, but turning that
  into automation takes redstone timers or the Sequenced Gearshift, which only knows a few simple steps.
- **Recorder:** drive the machine with a Linked Controller while the Recorder writes the Redstone Link signals, with
  their timing, onto a blank wax cylinder (made from beeswax).
- **Cylinder Player:** plays a cylinder back on a loop and sends the same Redstone Link signals in the same rhythm.
  It's turned by rotation: faster RPM plays faster, like a real phonograph.
- **Copies:** a press copies a recorded cylinder onto a blank one, the way records were pressed.
- **Uses:** pick-and-place cranes, multi-step gantry cycles, drawbridges, light shows, moving statues.
- **Real-world precedent:** "teach mode" for factory robot arms: an operator moves the arm by hand once and it
  repeats the motion.

## Apiary and Mechanical Bees (redesign)

Replaces the multiblock hive and the living bee variants.

- **Apiary:** a single block, not a multiblock. It houses 4 Mechanical Bees and holds 4000 mB of honey. More
  throughput means more Apiaries.
- **Mechanical Bee:** one kind of bee, crafted from 2 brass sheets (wings), a cogwheel, andesite alloy and a
  honeycomb. Put it into an Apiary to give the hive a bee.
- **Cargo:** a bee carries at most 1 stack of 1 item type, and you see it carrying that item. The Apiary still takes
  Create packages (from a packager, a funnel or a Stock Ticker order), opens them and sends one bee per stack. On
  arrival the items go into the inventory next to the target hive, or straight into the player's inventory.
- **Flight:** visible takeoff and landing with a timer in between, so it works across unloaded chunks and
  dimensions. Every flight costs honey.
- **Hive upgrades:** used on the Apiary, shown on its model, taken off with a wrench. An Apiary can hold all three,
  each once. They apply to every bee in that hive.
  - **Fire Resistant Wings:** bees can fly to and from the Nether.
  - **Low Gravity Wings:** bees can fly to and from the End.
  - **Homing Antennae:** the hive can send to players (`@PlayerName`, the Stock Ticker's `@` button, the Buzzer's
    Send to me). Real bees smell with their antennae, and honeybees can learn human faces.
  - **Recipes:** Fire Resistant Wings: 2 brass sheets + 2 magma cream. Low Gravity Wings: 2 brass sheets + 2 phantom
    membranes + popped chorus fruit. Homing Antennae: 2 iron nuggets + a compass.
- **Flight board:** the Apiary is a Display Link source. A Display Board lists its bees out, where they fly, what
  they carry and when they land, like Create's train departure boards.
- **Buzzer** (renamed from the Hive Link: bees buzz, and a buzzer is a pager): a handheld remote for ordering from
  hives anywhere, in any dimension. Use it on a hive to link it, up to 8.
  - **One shared stock:** the order screen shows the stock of every linked hive's network together, like a Stock
    Ticker shows one network. You order items, not hives: the Buzzer picks where each stack comes from (the nearest
    hive that has it, same dimension first; if one hive doesn't have enough, the next nearest adds the rest). Two
    linked hives on the same network count their stock once.
  - **Only what can reach you:** items whose hives can't fly to you are greyed out with the reason (no Homing
    Antennae, or no Fire Resistant / Low Gravity Wings for the dimension you're in).
  - **Linked hives tab:** lists every linked hive with its address, dimension, distance, upgrades, bees and honey.
    Unlink a hive there; no need to walk back to it.
- **Goes:** all bee variants (crimson, warped, End, Sculk, biome looks), their spawn eggs, the Bee Cage and Caged Bee,
  and the flower and growth rules. Vanilla bees go back to plain vanilla.

## Beeswax Polish & Patina Spray

Wax and age copper without one honeycomb per block or waiting for days. Craftsmen do the same: beeswax furniture
polish, and patina solution that ages a copper roof in hours instead of decades.

- **Beeswax Polish:** a tin with a rag. Use it on a copper block to wax it; sneak to wax a 3x3 patch. Filled by a
  spout with **Molten Wax**, a new fluid: honeycomb melted in a heated mixer.
- **Patina Spray:** a spray bottle. Each spray makes copper one stage older; sneak for a 3x3 patch. Filled by a spout
  with water.
- **Uses:** 1000 mB fills either one, enough for 50 uses (20 mB each). One click is one use, single block or 3x3
  patch. Refill at a spout, like the Grease Tube.
- **Works on:** everything that ages like copper: vanilla copper blocks, stairs, slabs, doors, trapdoors, grates,
  bulbs, chests, lanterns, the copper golem, and Create's copper shingles and tiles.
- An axe still scrapes, as in vanilla, to remove the wax or go back a stage.

## Ooze Well, Dowsing Rod & Magma Burner

Gives slime chunks a use beyond slime farms, and magma cream a use beyond fire resistance potions and magma blocks.

- **Ooze Well:** a pumpjack driven by rotation. It pumps a fluid out of the ground, but only in two places:
  - on a **slime chunk** (the chunks where slimes spawn): **Liquid Slime**. Compacting turns it into slimeballs and
    slime blocks.
  - in **basalt deltas** (where magma cubes spawn): **Liquid Magma**. Compacting turns it into magma cream and magma blocks.
  - Anywhere else it does nothing; goggles say there's no slime (or magma) under it.
  - Real-world precedent: oil pumpjacks.
- **Dowsing Rod:** two sticks with sticky (slime green) tips, for finding slime chunks. When clicked it checks if user is in slimechunk. Real dowsers searched for water and oil the same way.
- **Liquid Magma:** molten magma cream. A heated mixer melts magma cream into it (100 mB each), so magma cube farms feed it as
  well; compacting turns it back into magma cream. Can also combine lava and magma cream in a mixer to get liquid magma
  Like vanilla's magma cream (slimeball + blaze powder), a heated mixer also turns Liquid Slime and blaze powder into
  Liquid Magma, so the slime well feeds the Magma Burner too.
- **Magma Burner:** a caged magma cube, Create's Blaze Burner for magma cubes. Use the empty Magma Burner on a magma
  cube to catch it, like an empty blaze burner catches a blaze. It heats the basin or boiler above it like a fueled
  blaze burner, with no blaze needed. A Magma Brulee superheats it, like a blaze cake does a blaze burner.
  - **It eats any item,** by hand, funnel, chute or belt: overflow, cobblestone, rotten flesh, seeds, dirt. So it
    destroys a factory's junk and turns it into heat at the same time. What it's fed only changes how long the heat
    lasts, not how hot it gets (except the Magma Brulee):

    | Fed | Heat | Lasts |
    |---|---|---|
    | Junk (anything that isn't fuel) | heated | 5 s |
    | Wood (logs, planks, sticks, wooden items) | heated | 15 s |
    | Coal, charcoal | heated | 30 s |
    | Block of coal | heated | 270 s |
    | Lava bucket | heated | 60 s |
    | Magma cream | heated | 90 s |
    | Liquid Magma by pipe | heated | 100 mB per 90 s, the same as the magma cream it melts from |
    | Magma Brulee | superheated | 160 s, like a blaze cake (3200 ticks in Create) |

    It holds up to 500 s of heat, like a blaze burner; the cube is small up to a third full, medium up to two thirds,
    large above.
  - **Or Liquid Magma by pipe,** so one tank heats a whole row of basins and boilers.
  - **Two modes,** switched on its side like a brass tunnel's mode (scroll with a wrench):
    - **Heat:** everything above (burn times, Heat Pipes, the Magma Brulee). A burner that heats nothing pauses and
      keeps its fuel.
    - **Disperse:** a trash can. It destroys 1 item per second, whatever the item, and gives no heat (it doesn't count
      on a heat network).
  - **Filter slot,** like a funnel's, in both modes: only matching items go in, everything else stays out (and can
    go elsewhere).
  - **Its size is the fuel gauge:** the cube grows from small to medium to large as it's fed and shrinks as it burns.
    Once it's full it takes nothing more, so funnels back up and overflow can go elsewhere.
  - Real-world precedent: waste-to-energy plants (Copenhagen's Copenhill burns the city's trash for heat and power),
    and geothermal plants that pump hot fluid up from deep underground.
  - Similar mods: Create: Blaze Burner Fuels and Burn Everything add a few fuels; nothing takes any item or voids junk.
- **Magma Brulee:** the Magma Burner's blaze cake. Creme brulee means "burnt cream": magma cream is the cream. Mix
  magma cream, an egg and a honey bottle into a Brulee Base, then a spout pours 250 mB of Liquid Magma over it to burn
  the top, like the torched sugar on a real creme brulee. Fed to a Magma Burner it superheats it for a while.
- **Heat Pipe:** carries a Magma Burner's heat to basins and boilers elsewhere, so burners can stay together in one
  boiler room and big boilers no longer need a burner under every block. Only Magma Burners connect to it.
  - **Heat network,** like Create's stress: every lit Magma Burner on a pipe network can heat up to 4 basins or
    boilers sitting on the pipes; more burners on the network add up (2 burners, 8 targets). Goggles on a pipe or
    burner show the load ("Heat 7 / 8") and the level.
  - **Fuel doesn't depend on the load:** a burner burns its normal times (the table above) whether it heats 1 target
    or 4. That's the payoff for the expensive recipes.
  - **Overloaded** (more targets than the burners can heat): the whole network goes cold, like overstress. The burners
    pause: their burn time stops counting down, so no fuel is wasted, and they still take items until they're full.
    Once a burner is added or a target removed, they carry on.
  - **Level:** the network is as hot as its coldest lit burner, so superheating every target takes a Magma Brulee in
    every burner. A burner without fuel doesn't count.
  - **No length limit;** the recipe makes long lines expensive enough.
  - **Recipes (endgame):** Empty Magma Burner: mechanical crafting with an empty blaze burner in the middle, 4 sturdy
    sheets, 2 magma blocks and a precision mechanism. Heat Pipe: sequenced assembly, 1 pipe per run: copper sheet,
    spout 100 mB of Liquid Magma (the working fluid inside, like real heat pipes), deployer seals it with a brass
    nugget, press.
  - Real-world precedent: laptops carry heat from the chip to the fan in copper heat pipes, and district heating runs
    a whole town from a few boiler houses.
- **Fire Resistant Wings** (the Apiary upgrade) are crafted with magma cream, the same way it brews fire resistance.

## Honey harvest & Molten Wax

Honey and wax fuel most of the mod (Mechanical Bees, Honey Grease, Royal Jelly, Beeswax Polish, Wax Cylinders), but
vanilla only gives honey a bottle at a time. This is how beekeepers really harvest: removable frames, a knife to cut
the wax caps off, and a spinning extractor (invented in 1865).

- **Frame Hive:** a beehive that vanilla bees live in. Instead of a honey level it fills its 4 frames with comb. Full
  frames come out by funnel or Mechanical Arm; empty frames go back in.
- **Uncapping:** Create's Mechanical Saw cuts the wax caps off a full frame: an uncapped frame and wax cappings.
- **Extracting:** a mixer spins uncapped frames in a basin: honey (fluid) and the empty frame. No new machine.
- Frames are reused, so a Frame Hive, a saw and a mixer make a loop on belts or with a Mechanical Arm.
- **Molten Wax:** honeycomb or wax cappings melted in a heated mixer. Uses:
  - fills the Beeswax Polish.
  - **Candle dipping:** a spout pours Molten Wax onto string on a belt to make candles; dye them in a mixer. Real
    candles are made by dipping wicks into wax.
  - **Blank Wax Cylinders** are cast from Molten Wax at a spout.

## Honey sticks, slime bounces

One rule for the whole mod: whatever sticks or glues is honey, whatever bounces is slime, and magma cream is heat.

- **Honey Blob:** a new item, honey's slimeball. A honey bottle crafts into one (the bottle comes back), a basin
  compacts 250 mB of honey into one, and 4 make a honey block (which crafts back into 4).
- **Recipes:** these take a Honey Blob instead of a slimeball:
  - Minecraft: sticky piston, lead.
  - Create: Super Glue, Sticker, Sticky Mechanical Piston, Frogport (its sticky tongue).
- **Removed:** Create's dough + lime dye slimeball. Slime then only comes from slimes and the Ooze Well, and only goes
  into bouncy things: slime blocks, the Slime Rebounder, magma cream.
- **Built-in resource pack**, on by default and switchable in the Resource Packs screen: sticky things look like
  honey (the sticky piston's face, the Sticker, the Sticky Mechanical Piston, Super Glue).
  - Create's and Minecraft's textures can't be shipped edited. The pack recolors their slime-green pixels to honey
    while the game loads (`paletted_permutations`), so it ships only our own palettes and models. New textures
    painted from scratch work too.

## Wax Grease (replaces Honey Grease)

Honey sticks, so it doesn't belong in a bearing; wax does. Woodworkers wax drawer runners and saw blades, and cyclists
hot-wax their chains so they run cleaner and longer than with oil.

- Works like Honey Grease today: a Grease Tube holds 5 coats; a coated machine needs a quarter less stress until it
  has turned 10,000 times, and takes a new coat once less than a quarter is left. A Mechanical Arm can still grease.
- Works on every machine that takes stress, chain drives and Chain Conveyors included.
- **Refill:** a spout fills an empty tube with 250 mB of Molten Wax, or craft it with a honeycomb.
- Greased machines show a waxy shine instead of dripping honey; goggles show the lower stress and the wax left.
- Gives Molten Wax a big, steady use, which ties the honey harvest back to the factory's machines.

## Slime Bumper

Slime bounces, so contraptions that hit it bounce back.

- **Problem:** a contraption that goes back and forth (farm harvesters, drills, quarries) needs two Redstone Contacts,
  a Gearshift and redstone wiring, one of the most common and fiddliest Create builds.
- **Slime Bumper:** a slime pad on a casing (built from slime blocks). A moving contraption that hits it bounces back:
  its direction reverses although the shaft keeps turning the same way. Two bumpers make endless back-and-forth with
  no redstone and no gearshift.
  - Mechanical Piston, Gantry, Rope Pulley: back and forth between two bumpers.
  - Mechanical Bearing: the arm swings like a windshield wiper, good for sweeping harvesters.
  - Minecart contraptions bounce off at the end of their rails.
- The pad squishes with a boing; mobs and players walking into it bounce too.
- Real-world precedent: pinball bumpers, windshield wipers, buffer stops at the end of a track.

## Coil Shaft

A flexible shaft: carries rotation along a bent path between two shafts at any angle. Real flexible shafts are
tightly wound wire coils in a rubber sheath (a Dremel's flex shaft, old car speedometer cables, early dentist drills);
here the sheath is slime.

- **Placing:** like Create's belt or chain. Hold the Coil Shaft, click one shaft end, then another; the cable hangs
  between them. Any angle, any height, any direction, up to 16 blocks.
- Both shafts turn at the same speed. Create's belts only join parallel shafts, and gearboxes need a staircase of parts.
- Costs a little stress for friction, like a real flex shaft.
- One Coil Shaft item per 4 blocks of length, like Create's belts. Blocks in the way stop it being placed, like a
  chain conveyor. A wrench on either end takes it down and gives the items back.

## Detonation Chamber & Mining Charges

The sulfur cube is rigid and hard to kill, and in vanilla one that swallows TNT turns into a ticking bomb. These put
that to work, and give the new sulfur blocks a use.

- **Detonation Chamber:** a sealed chamber built from sulfur bricks with a sulfur cube living inside. Feed it TNT and
  the cube swallows it like in vanilla; the fuse runs, it blows, the cube survives and takes the blast, and the batch
  inside is processed. A new Create processing type, 1 TNT per blast (Create already makes gunpowder renewably):
  - coal block: a chance of diamond dust; 9 dust compact into a diamond.
  - ingots: a whole stack of sheets in one blast (the press makes one at a time).
  - stone and cobblestone: gravel, and gravel: sand, a whole stack per blast (crushing wheels do it one at a time).
  - Real-world precedent: industry makes diamond powder from carbon with explosions in sealed chambers, and shapes
    metal parts with them.
- **Mining Charges:** placed by hand or by a Deployer, set off with redstone. They clear exactly their shape, drop
  every block as an item and never harm anything outside it, contraptions included.
  - **Tunnel Charge:** 3x3, 16 blocks deep in the direction it faces.
  - **Layer Charge:** a flat 9x9 layer.
  - The Create world eater: a gantry sets a Layer Charge, it blows, the gantry moves down, a moving funnel collects.
    No TNT-duping exploit: every charge costs gunpowder and sulfur.
  - Real-world precedent: quarries blast rock away in flat steps ("benches").

## Brimstone Glass

A weather forecaster. Brimstone is the old name for sulfur; a storm glass is a real 1800s weather instrument sailors
used. Falling air pressure before rain lets gases out of the ground, which is why ditches and sulfur springs smell
stronger before a storm ("When the ditch and pond offend the nose, look out for rain and stormy blows").

- **The block:** a glass with sulfur in it (crafted from glass, a sulfur block and redstone). Before rain the sulfur
  fumes: yellow clouds rise inside the glass, higher the closer the weather comes.
- **Redstone:** its signal grows as the rain gets closer and is 15 while it rains. A wrench switches it between
  watching for rain and for thunder.
- **Display Link:** shows "Rain in 4 min", "Thunder in 2 min" or "Clear for 12 min".
- **Uses:** close roofs and cover farms before rain, get ready for thunder (lightning rods, trident channeling,
  charged creepers).
