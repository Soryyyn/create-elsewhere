# Accepted ideas

Ideas we agreed to build. Each one moves to the README once it's in the mod.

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
  - **Homing Antennae:** the hive can send to players (`@PlayerName`, the Stock Ticker's `@` button, the Hive Link's
    Send to me). Real bees smell with their antennae, and honeybees can learn human faces.
- **Stays:** the Hive Link.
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

## Ooze Well, Dowsing Rod & Magma Heater

Gives slime chunks a use beyond slime farms, and magma cream a use beyond fire resistance potions and magma blocks.

- **Ooze Well:** a pumpjack driven by rotation. It pumps a fluid out of the ground, but only in two places:
  - on a **slime chunk** (the chunks where slimes spawn): **Liquid Slime**. Compacting turns it into slimeballs and
    slime blocks.
  - in **basalt deltas** (where magma cubes spawn): **Liquid Magma**.
  - Anywhere else it does nothing; goggles say there's no slime (or magma) under it.
  - Real-world precedent: oil pumpjacks.
- **Dowsing Rod:** a stick with a slimeball, for finding slime chunks. Held in hand, it bends toward the nearest
  slime chunk and drips while you stand in one. Real dowsers searched for water and oil the same way.
- **Liquid Magma:** molten magma cream. A heated mixer melts magma cream into it, so magma cube farms feed it as
  well; compacting turns it back into magma cream.
- **Magma Heater:** sits under a basin or a boiler and heats it like a fueled blaze burner, with no blaze needed.
  It's fed Liquid Magma by pipe, so one tank heats a whole row of basins and boilers. Magma cream works as a solid
  fuel too. Superheating stays with the blaze burner and blaze cake.
  - Real-world precedent: geothermal plants pump hot fluid from deep underground, and district heating pipes heat
    across a whole city.
- **Fire Resistant Wings** (the Apiary upgrade) are crafted with magma cream, the same way it brews fire resistance.
- **Similar mods:** Slime Tech has a pump and a slime fluid, but not tied to slime chunks; Slimy Chunks has a slime
  chunk sensor. No Create addon pipes heat as a fluid.
