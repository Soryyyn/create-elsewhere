# Accepted ideas

Ideas we agreed to build. Each one moves to FEATURES.md once it's in the mod.

## Build order

1. ~~Honey sticks, slime bounces: Honey Blob, recipe swaps~~ (built, see FEATURES.md; the Honey Look resource pack
   dropped 2026-12-10, the Honey Blob and the recipe swaps 2026-12-11: slimeballs are slimeballs again)
2. ~~Wax Cylinder, Beeswax Polish & Patina Spray, Molten Wax~~ (built, see FEATURES.md; candle dipping dropped; the
   Beeswax Polish dropped 2026-12-11, bulk waxing and honeycombs wax copper; the Patina Spray, renamed Quick Ox,
   dropped 2026-12-11 too: Create: Aquatic Ambitions already ages copper)
3. ~~Apiary and Mechanical Bees redesign: single-block Apiary, Mechanical Bee, upgrades, flight looks, flight board,
   Buzzer~~ (built, see FEATURES.md)
4. ~~Wax Grease~~ (built, see FEATURES.md). The honey harvest (Comb Hive, Empty, Capped and Uncapped Comb,
   Wax Cappings) was dropped on 2026-12-13: all wax comes from vanilla honeycombs.

Steps 5-7 (Magma Burner, Heat Pipe, Ooze Well, Dowsing Rod, Bendy Shaft, Detonation Hood, Mining Charges, Brimstone
Glass) and the Slime Rebounder were dropped on 2026-12-10: they drifted off the theme. They are kept on the branch
`archive/drift`. What comes next is decided fresh.

5. ~~Cloning: Ooze Syringe, Mysterious Ooze, Cloning Chamber, ooze copies~~ (built 2026-12-11, see FEATURES.md).
   Two ideas before it were dropped: the Ooze Clutch (a smart-fluid clutch) and ooze in Create's own clutch.
6. ~~Drones: Droneport, Wax Drone, modules, blocked hatch, spring launch and drop-off, Molten Wax fuel~~ (built
   2026-12-13, see FEATURES.md). The drone kept the vanilla bee's shape in brass and andesite: a model of its own was
   tried and dropped. Not now: a shaft that winds the drones.
7. Oozeworks: Gel Cubes (below).
8. Oozeworks: Slimeline power (below). The Slime Accumulator, Squeezer and Ooze Engine are built (2026-12-13, see
   FEATURES.md); the Slimeline and its pylons come next.

A Magmaworks section built on magma cream was planned and dropped on 2026-12-13, the same day: one item was too thin
for a section of its own. Gel Cubes moved to Oozeworks and are made from slime. Magma cream stays in the Blaze Module
recipe only.

## Gel Cubes

Slime holds goo together as a cube. A Gel Cube does that to any fluid, so the fluid travels as an item. Create's
packages carry items only, and a bucket holds 1000 mB and doesn't stack. A large Gel Cube holds as much as a fluid
tank block.

- **Slime Sheet.** A mechanical press presses a slimeball into a Slime Sheet.
- **Empty Gel Cube.** Copper sheets in a plus (top, bottom, left, right), Slime Sheets in the 4 corners, the middle
  slot empty. Copper, like Create's other fluid parts.
- **Filling.** A spout pours a fluid into an Empty Gel Cube on a depot or belt. Any fluid works: water, honey, Molten
  Wax, Mysterious Ooze, lava (a lava cube looks like a small magma cube).
- **Three sizes,** like slimes. The spout keeps pouring to grow it: small 1000 mB, medium 4000 mB, large 8000 mB. One
  cube per stack.
- **Emptying.** An item drain empties it. The skin pops: the 4 copper sheets come back, the Slime Sheets are gone.
- **Only an item.** Placed or thrown, it does nothing.
- **Looks.** Like a slime: a see-through skin with the fluid, in its own texture, as the inner cube, and copper bands
  on its edges like a small fluid tank. It wobbles on belts and depots.
- **With the rest of the mod.** The Droneport takes Molten Wax cubes, so a port far away refuels by drone, with no
  pipes. The Cloning Chamber takes Mysterious Ooze cubes through a funnel on top. The Buzzer and stock tickers order
  cubes like any item.
- Real-world precedent: spherification in cooking (a liquid in a thin gel skin) and Notpla's Ooho water pods.
- When building, check whether the spout's and the item drain's tanks are smaller than a cube. If they are, filling
  and emptying take several passes.

## Slimeline power

Create moves rotation only by shafts, belts and chains, and stores none of it. The Slimeline carries it far as
pressure in Mysterious Ooze, and the Slime Accumulator stores it.

- **Squeezer.** A shaft drives it, and it presses Mysterious Ooze into the Slimeline. On its own network it is a load,
  like any machine. Pipe Mysterious Ooze into it to fill the line.
- **Slimeline.** A see-through ooze hose that hangs between Slimeline Pylons like a powerline, the ooze pulsing along
  it. It spans and branches at pylons like Create's chain conveyor. Filling it takes Mysterious Ooze (about 25 mB a
  block to start with, in `StickyConfig`), so a long line costs a lot of ooze. Several Squeezers on one line add up.
- **Loss.** A little: 1% per 64 blocks of line (in `StickyConfig`), so a 1000-block line loses about 15%. Ooze drips
  from the lowest point of each span. Goggles show the stress going in and coming out.
- **Ooze Engine.** At the far end it turns the pressure back into rotation, as a source on its own network. You set
  its speed by scrolling, like a creative motor.
- **Slime Accumulator.** Casing blocks filled with slime that join like fluid tanks, up to 3 x 3 wide and 6 high.
  Height sets how much it stores, width how much it gives at once. It sits on a Slimeline, or with a Squeezer and an
  Ooze Engine right next to it. It fills while more goes in than out and gives while less does, so it works while it
  charges. Empty, it passes on what comes in.
- **Looks.** A press plate on top squeezes the slime down as it fills, and the slime shows through a window: how low
  the plate sits is the charge.
- **Why separate networks.** Create's stress is used the moment it is made. A block that flips between load and
  source on one network makes it recalculate all the time. The Squeezer and the Ooze Engine each sit on a network of
  their own.
- Real-world precedent: the London Hydraulic Power Company (1883 to 1977) piped pressurized water under the streets
  to lifts, cranes and theatre stages, and stored it in accumulator towers.

Maybe later: charged slime cubes that carry an accumulator's charge by belt, train or drone to an accumulator
elsewhere, like battery swapping.

## Art to come

- Buzzer: a look of its own, not Create's Linked Controller. For now it borrows that controller's 3D model with a
  honey recolor of its texture.
