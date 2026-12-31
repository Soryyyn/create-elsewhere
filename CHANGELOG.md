# Changelog

## 0.29.0 - 2026-12-31

**The void below the End is gone, the Void Tap, and a new crossing for trains**

- **Make a backup of your world before you update.** Everything below the End is gone, and the End is 256 blocks high again, as in vanilla. A world from an older version loses everything below y 0, and all removed blocks and items anywhere else. That includes every Foot Valve.
  - Removed: the layers of the void with their stones, plants, ores, crystals and ruins, Driftsilver, the Void Dome, the Void Lung, the Crystallization Chamber, the cables, Abyssal Glue and the Potion of Void Resistance.
  - The weather in the End stays. Comets are made of Packed Ice now, and one in 20 leaves some of it.
- What was made with crystals or Driftsilver has a new recipe:
  - **Atmospheric Engine**: a Piston in place of the Littorite Shard.
  - **Destabilizer** and **Matter Cell**: a Sturdy Sheet.
  - **Voidport** and **Unstable Station**: 2 ender pearls in place of the Hadalite Shards.
- The new **Void Tap** makes vacuum of strength 10 and never runs empty. Hang it at the lower end of a Vacuum Line over the edge of an End island, with nothing but void below it. How deep it hangs doesn't matter. One runs ten Atmospheric Engines. You craft it from a Hull Casing, a Vacuum Line, 2 One-Way Valves, 2 leather and 3 iron bars.
- The **Condenser** cooks more liquids, and each makes vacuum of its own strength: water 1, a Potion of Slow Falling 4, a Potion of Wind Charging 6.
  - Pipes can fill it, and so can buckets and bottles. It holds one bucket, which is three bottles.
  - Pipes, Vacuum Lines, pumps and engines join any of its four sides.
  - The coil glows brighter and more steam comes out when the vacuum is stronger.
- A train that leaves an **Unstable Station** is covered in specks of Unstable Matter until it is gone, and appears out of them at the other station. The windows of both stations light up, and the crossing has sounds.
  - From a seat you see the matter creep over the windows. That view also covers the loading screen.
  - The station gives a redstone signal that rises from 1 to 15 until the train goes or comes. A line of lamps along the platform lights up one after the other.
  - A filled map marks the station, like Create's Train Station.
  - It has a Ponder scene.
  - Fixed: a train stayed hidden for a few seconds for a player who came to the station after it.
- The **Intake** moves players from strength 9 and golems from strength 6. Both were 8. It no longer moves minecarts, boats, lit TNT, sand and gravel.
- Recipes and amounts of vacuum may still change, and most of the art is still placeholder.

## 0.28.0 - 2026-12-29

**Trains to the End and back**

- The new **Unstable Station** is a Train Station that sends a whole train to another Unstable Station, in any dimension. So a railway can go to the End and come back.
  - Give the train a schedule with the new entry "Teleport to Unstable Station" and the name of the other station. The train drives to the nearest Unstable Station on its tracks, which sends it to the other side, where it goes on with its schedule.
  - Seated players, animals and cargo come along. Anyone who only stands on the train stays behind.
  - The station the train leaves from pays for it: one Stabilized Matter for each wagon, and vacuum of strength 10. A full station has enough vacuum for ten wagons. The other station pays nothing.
  - The train waits while vacuum, matter or room on the other side is missing. Goggles on the station show which one is missing.
  - It loads no chunks. A train without a schedule can't be sent yet.
  - You craft it from a Train Station, a Vacuum Line, 2 Airtight Seals, 2 Hadalite Shards and a Matter Cell.
- The **Intake** works on contraptions and trains. It draws in what it is moved past and puts it into the chests, barrels and vaults on board. Its vacuum comes from Vacuum Tanks, Void Lungs, Vacuum Canisters or Canister Racks that touch it. Contraption Controls shut it.
- Most blocks, items and machines have new textures. The Condenser, the Crystallization Chamber and the Cloning Chamber have new models too. Stones, bricks, Plumbwood and Undermoss come in several drawings, so large walls and floors repeat less.
- The **Voidport** can only stand on a level belt, like Create's Belt Tunnels, and drops when that belt is broken. One that stands anywhere else in your world drops when the block below it changes.
- The **Destabilizer** can't stand directly on a Basin any more. It leaves the gap for its hood by itself, above a Basin, a belt or a Depot.
- Vacuum Tanks in your inventory show how full they are with a bar, like Vacuum Canisters.
- New advancement: Handle with Care, for the first package that arrives at a Voidport.
- Fixed: the Destabilizer's hood was black when the machine stood on a block and Flywheel was off.
- Recipes, amounts of vacuum and the art may still change.

## 0.27.0 - 2026-12-28

**Vacuum with a strength, and a gauge to read it**

- Make a backup of your world before you update. Tanks, lungs, canisters and machines from older worlds are converted when they load. We tested the conversion with old save data, but not yet with a real older world.
- Vacuum no longer has a unit. Everything that holds it has a strength from 1 to 10 and a percentage left. Goggles say "Vacuum: 10" and "60% left".
  - Using vacuum lowers only the percentage, so a machine runs at full strength until its tank is empty.
  - The depth sets the strength. Strength 10 starts at about y -484. The Condenser always makes strength 1.
  - A tank, lung or canister holds one strength at a time. Once it is empty, it can take another strength.
  - The Destabilizer and the Voidport need strength 10, and each crystal needs a strength of its own. Goggles say when the vacuum is too weak or too strong. A Vacuum Regulator makes it weaker.
  - The Atmospheric Engine and the Intake take any strength and do more with a higher one.
- The new **Vacuum Gauge** goes into a Vacuum Line and shows how strong the vacuum in it is. Comparators and Display Links can read it. You craft it from a Leather Pressure Indicator and a Hull Casing.
- Vacuum Lines and Vacuum Pumps frost over by how strong the vacuum in them is, also when nothing moves. None of our other machines frost over any more.
- The **Airtight Seal** has a new recipe. A Deployer puts dried kelp on dried kelp and a Spout adds 125 mB of honey, which makes 2 seals. So you need a Deployer before you can build the vacuum machines.
- The **Destabilizer** takes 1 cobblestone or 1 obsidian in a stroke, not 16.
- The **Atmospheric Engine** thumps at the same volume at every strength.
- The Destabilizer, the Voidport and the Canister Pump fit into their inventory slots. The Vacuum Line and the Vacuum Pump are shown lying down there, like Create's pipe and pump.
- Recipes and amounts of vacuum may still change, and most of the art is still placeholder.

## 0.26.0 - 2026-12-27

**Parts for the machines, End Stone Dust, and a start at home**

- Our machines are now built from parts that Create's machines make. All of them except the Crystallization Chamber have a new recipe, so look them up in JEI.
  - **Airtight Seal**: a Mixer makes 4 from 4 dried kelp and 1 honeycomb.
  - **One-Way Valve**: Deployers add an Airtight Seal and an iron nugget to a Copper Sheet.
  - **Leather Pressure Indicator**: Deployers add leather, an Airtight Seal and an iron nugget to an Iron Sheet. Then it goes under a Mechanical Press.
  - **Driftsilver Sheet**: a Mechanical Press makes it from a Driftsilver Ingot.
  - **Matter Cell**: Deployers add a glass pane and an Airtight Seal to a Driftsilver Sheet, and a Spout adds 250 mB of Unstable Matter. Then it goes under a Mechanical Press.
- Crushing Wheels turn End stone into **End Stone Dust**. A Mixer makes 1 Stabilized Matter from 4 dust and 100 mB of Unstable Matter, so a busy Voidport no longer depends on killing copies from a Cloning Chamber.
- An Iron Sheet now also turns deepslate and cobbled deepslate into **Hull Casing**. So you can build a Condenser, a Vacuum Pump, Vacuum Tanks, Vacuum Canisters and an Intake before you go to the End.
- The Decompressor is now called **Destabilizer**. Decompressors in older worlds become Destabilizers and keep their vacuum. The Destabilizer also turns cobblestone into End stone and obsidian into Crying obsidian, 16 in a stroke.
- Bulk Destabilizing is gone. A fan that blows through Unstable Matter does nothing special any more.
- A **Void Lung** lasts 2.5 times as long in the void, which is two and a half minutes at the bottom.
- A copy in the **Cloning Chamber** costs 100 mB of Unstable Matter instead of 250.
- One craft makes 2 **Vacuum Canisters**.
- There are twice as many **Littorite** clusters under the edges of the End islands. Only new chunks have them.
- Our machines and Void Domes draw much faster. You notice it most with many machines or large domes. Moving parts now get the same shading as the blocks around them.
- The **Voidport** has its own sounds. You can hear whether a package leaves or arrives.
- The **Atmospheric Engine** is quieter, and its shaft lines up with the shafts attached to it.
- Unstable copies sound a third lower than their mob. This works for mobs from other mods too.
- The specks, drips and strands of Unstable Matter have new textures. The banners in the creative tab are redrawn and move while the mouse is on them.
- Every machine's tooltip is one short sentence.
- Recipes may still change, and most of the art is still placeholder.

## 0.25.0 - 2026-12-26

**Joined Void Domes, and a fan that turns things into their End versions**

- **Void Domes** that touch or overlap now make one bubble, with walls only on the outside. They join and part as they grow, shrink or move past each other.
- An **Encased Fan** that blows through Unstable Matter turns items into their End version, the way it does other things through water or fire. The matter is never used up. JEI calls it **Bulk Destabilizing**.
  - Cobblestone becomes End stone, apples Chorus fruit, saplings Chorus flowers, obsidian Crying obsidian, torches End rods, glass Tinted glass and feathers Phantom membranes.
  - One snowball in ten becomes an ender pearl. The others are lost.
  - Loose items fall upward for 3 seconds after they change, about 10 blocks in the open. On belts and Depots they stay.
  - Mobs and players drift up in the stream. A silverfish becomes an endermite after 5 seconds.
- A **Decompressor** placed on top of a Basin leaves the gap its hood needs by itself, like Create's Mechanical Press.
- The JEI pages for decompressing and cloning show the machine in 3D.
- With Sodium installed, the matter in the Decompressor's window and the streaks on a running Atmospheric Engine move again.
- With Sodium installed, Unstable Matter hangs from the ceiling as it should. It was drawn like water before.
- Recipes may still change, and most of the art is still placeholder.

Some sounds were made with ElevenLabs (elevenlabs.io).

## 0.24.0 - 2026-12-26

**Send packages through the void, and carry vacuum in canisters**

- The **Voidport** is a tunnel over a belt that sends packages to another Voidport, however far away, even in another dimension.
  - Right-click it to give it a name. A package with that name as its address comes out there. All other packages ride through.
  - Both ends need a full 10 VU from a Vacuum Line on the roof, and a package costs each end 1 VU. The end that gets it also uses up one Stabilized Matter.
  - When something is missing, the package waits in front and nothing is lost. Voidports never load chunks, so both ends have to be loaded.
  - You craft it from an Andesite Tunnel, a Vacuum Line, 2 Iron Sheets, 2 Hadalite Shards and 1 Stabilized Matter.
- The **Vacuum Canister** carries 40 VU, as much as 4 lungs. Click a tank or a machine with it to empty it there. An empty one fills from a tank, and sneaking fills any. You can also set it down under a Vacuum Line.
- The **Canister Pump** fills canisters. It needs a Vacuum Pump in the line at its back or on top. Its hood drops on the canister, and the leather shrinks as it fills. A canister takes 4 minutes at 64 RPM and 1 minute at 256.
- The **Canister Rack** empties canisters into your machines. Racks that touch are one tank, and one Vacuum Line on top or below is enough for all of them. The canisters run empty one after another.
- Mechanical Arms, funnels and belts load and unload the Canister Pump and the rack. They take a canister from the pump once it is done, and from the rack once it is empty.
- **Intakes** that touch share their outputs. What any of them sucks in goes to the nearest belt or inventory with room behind one of them.
- A new **Vacuum Regulator** turns its back to where the vacuum comes from. Before, it could sit the wrong way round and let nothing through. It also lets off less steam.
- Small snowflakes fall off frosted machines and lines.
- Vacuum Tanks that hold vacuum no longer stack.
- The Potions of Void Resistance are now in the mod's creative tab.
- There are Ponder scenes for the Voidport, and one for the canister, the Canister Pump and the rack.
- Recipes may still change, and most of the art is still placeholder.

Some sounds were made with ElevenLabs (elevenlabs.io).

## 0.23.0 - 2026-12-24

**A casing for the machines, and a potion against the void**

**Before you update.** Mooring Iron is now Hull Casing and the crystal ropes are now cables, under new ids. All Mooring Iron and every crystal rope you placed or stored disappears, also the ropes in Rope Pulleys and on Vacuum Lines. Pull your gondolas up first. A Vacuum Line with more than 16 blocks in the void loses its ropes and caves in, so take it down as well.

- The **Potion of Void Resistance** keeps the void from hurting you. You brew it from an Awkward Potion and Umbrite Dust, in a Brewing Stand or in Create's Mixer.
  - It lasts 8 minutes, or 16 with redstone. There are splash and lingering potions and tipped arrows too.
  - The deeper you are in the void, the faster it runs out: 8 minutes last 3:46 at y -64 and 48 seconds at the bottom. In a Void Dome's bubble it runs at normal speed.
  - It creaks in the last 10 seconds. After that the void kills you as before.
- **Hull Casing** is the casing of the vacuum machines, as Andesite Casing is for Create's. Use an Iron Sheet on End Stone or Driftstone to make it, by hand or with a Deployer over a Depot or belt.
  - Nine machines need one now: Condenser, Crystallization Chamber, Void Lung, Vacuum Pump, Vacuum Tank, Atmospheric Engine, Decompressor, Foot Valve and Void Dome.
  - It withstands the void's pressure and breaks as fast as an iron block.
- **Littorite, Pelagite and Umbrite Cables** replace the crystal ropes. One cable holds 16 blocks of Vacuum Line, so a long line needs several. Use the next one on the line and it goes on where the last one ends. 4 shards round a Lead make 4. A Rope Pulley still needs only one.
- **Crushing Wheels turn crystals back into dust.** A Littorite, Pelagite, Umbrite or Hadalite Shard gives 1 dust and half the time a second. A block gives as much as its 4 shards. With a Crystallization Chamber, which grows a shard from one dust, that makes a slow crystal farm.
- **Display Links** read the VU of everything that pulls. On a Vacuum Line they also show how deep it and its Foot Valve go, and on a Rope Pulley where the gondola is.
- The **Intake** pulls only what is straight in front of it, one block far for each VU, up to the first wall. Frost covers only its front and flaps, and there is less of it.
- **Shafts** on the Atmospheric Engine and the Void Dome match Create's in colour and direction, and turn red when the network is overstressed. The engine's piston has a leather seal in place of the black rim.
- Most of the art is still placeholder.

Some sounds were made with ElevenLabs (elevenlabs.io).

## 0.22.0 - 2026-12-24

**A line into the void, and a mouth that sucks things in**

**Before you update.** The Vacuum Receiver is now the Vacuum Tank, under a new id. Every Vacuum Receiver you placed or stored disappears with what it held, and so does every Block of Unstable Matter. Use up what is in them first.

- **Vacuum is measured in VU now, from 0 to 10.** More is stronger, and -10 atm became 10 VU. All tooltips are shorter and say what a part does in one sentence.
- The **Intake** sucks in what is loose in front of it and passes it to the block behind it: a belt, a chest or the open air.
  - 1 VU moves items and experience, which comes out as Nuggets of Experience. 4 VU tear off leaves and move small animals, 6 move monsters, and 8 move players and sand.
  - Mobs and players are held at the mouth and never go through.
  - Intakes side by side join into one wide mouth, up to 9x9, and one line feeds them all.
  - At 10 VU it reaches 12 blocks in the open and 100 down a passage. Redstone shuts it.
  - You craft it from 4 Iron Sheets, an Iron Trapdoor, a Chute and a Vacuum Line.
- The **Foot Valve** goes on the lower end of a Vacuum Line in the void, so you no longer have to carry lungs up and down.
  - It is as strong as the void around it and never runs empty. At the bottom it fills 2 lungs a minute, enough for 10 Atmospheric Engines.
  - A line with more than 16 blocks in the void caves in. Tie a crystal rope to it and it holds: Littorite down to y -128, Pelagite to -320, Umbrite to -512.
  - It is expensive: 8 Driftsilver Ingots, 6 Stabilized Matter, 4 Hadalite Shards, a Void Lung, a Vacuum Line and a Block of Industrial Iron, in Mechanical Crafters.
- The **Vacuum Regulator** sets how strong the vacuum in a line is, from 0 to 10 VU. It only makes it weaker. You craft it from a Hand Crank, 2 Iron Sheets, a Vacuum Line and a Compass.
- The **Vacuum Tank** takes 4 Iron Sheets round a Fluid Tank. In creative there is also a **Creative Vacuum Tank**, which is always at 10 VU.
- The **Void Lung** is a bellows with one output, across from its gauge. A Wrench turns it. You craft it from 2 Iron Sheets, 2 Littorite Shards and a Fluid Tank.
- **Vacuum Pumps** never make vacuum stronger than where it comes from, and a **Condenser** fills to 1 VU at most. For 10 VU you have to go to the bottom of the void.
- **Crystal ropes** reach their depth from any height in the End. Gondolas no longer swing.
- Chests in the void hold crystal dust instead of shards. Mobs you took a sample from no longer drop Stabilized Matter.
- You can craft planks, slabs and fences from Plumbwood.
- **New looks.** The Cloning Chamber is a full block in the metal of the other machines. The void's crystals, ground, plants and metal are redrawn, and the Void Dome has a new casing. The Decompressor's hood frosts over as it fills, and fewer machines have a gauge.
- **New Ponder scenes** for the Intake, Foot Valve, Vacuum Regulator, Decompressor and Void Dome.
- The creative tab has three sections: Vacuum, Matter and Below Void.
- Most of the art is still placeholder.

Some sounds were made with ElevenLabs (elevenlabs.io).

## 0.21.1 - 2026-12-23

**Vacuum Pumps that always pump the way they point**

**Before you update.** If you turned a Vacuum Pump round to make it work, turn it back with a wrench.

- **Vacuum Pumps** push to their front whichever way their cog turns, like Create's pumps. Before, every second one in a row of meshed pumps pushed back into its Condenser, and the pressure stayed there.
  - A pump shares evenly between several machines on one line, and pumps in a row pass pressure on.
  - Placed at a machine, pumps and Atmospheric Engines face the way that works. Sneak to turn that off.
- **Condensers** stop cooking when they are full, so no potion is wasted. Goggles say when one is full of empty bottles.
- An **Atmospheric Engine** on a Crystallization Chamber no longer starts and stops all the time. It stays still there.
- Large **Vacuum Receivers** no longer lose small amounts of pressure.

Some sounds were made with ElevenLabs (elevenlabs.io).

## 0.21.0 - 2026-12-23

**Pressure machines that slam, and an emptier void**

**Before you update.** This release removes the Bell Jar, Gravity Inverter, Phaser, Resonator, Singularity, Heart and Vein. Every one you placed or stored disappears, and so do Driftrays and False Lights. End chunks you already generated keep their old terrain, so look for the new trees and rocks in new ones.

- **The six old machines are out.** The pressure machines replace the Gravity Inverter, Phaser, Resonator, Singularity, Heart and Vein. The Void Dome stays.
  - The Void Dome beside the hanging huts now sits on a cogwheel. Turn it and the bubble opens again.
  - The diggings have a Mechanical Drill where the Resonator stood.
- **Nothing lives in the void for now.** This release removes the Driftray, the False Light and the Lights Out advancement. New creatures may come later.
- **The void looks different.**
  - Plumbwoods grow straight down and open like bells, and old ones stand in groves. The Lightless has groups of tall rock columns.
  - The Event Horizon has its own stone, **Tidestone**, in rocks that come apart downwards. The dust in its air streams down to the black hole.
  - **Undermoss Strands** are a block of their own.
- **The mist between the layers** is made of blocky hills, like Minecraft's clouds, and takes far less time to draw. The game doesn't draw what the mist hides, so the End runs faster. With Sodium the gain is small.
- The **Decompressor** replaces the Bell Jar. It hangs two blocks above a Basin and needs no shaft. At -10 atm its hood slams down and turns an ender pearl into 100 mB of Unstable Matter in 5 seconds. You craft it from a Vacuum Line, 2 Iron Sheets, a Hadalite Shard and a Block of Industrial Iron.
- **All pressure machines look new, and most of them move.**
  - The Atmospheric Engine is one big piston that slams in once a turn and blows out steam.
  - Gauge needles swing with the pressure and tremble near -10 atm.
  - Frost on Vacuum Lines and Vacuum Pumps grows with the pressure they move, in four levels. Icicles hang from the thicker ones.
- The Void Dome is a gyroscope whose rings rise and turn when its bubble opens.
- The void's stones, moss, trees and crystals have their own textures instead of recoloured vanilla ones.
- Most of the art is still placeholder.

Some sounds were made with ElevenLabs (elevenlabs.io).

## 0.20.0 - 2026-12-22

**The void under the End, its weather, and machines that run on negative pressure**

**Before you update.** Worlds from 0.19 lose everything named Gloam. The Gloam Gullet, Gloam Siphon, Gloam Tether and Abyssal Pulley are gone too. End chunks generated before this update keep an empty void.

- **The void.** The End now goes down to y -512, in three layers: the Shallows, the Lightless and the Event Horizon. There are hanging trees, huts, rigs, diggings and ruins with loot, and creatures. From y -64 down the void still kills you, unless you are in the bubble of a Void Dome.
  - It breaks blocks off moving contraptions, faster the deeper they are. **Abyssal Glue** holds them together: a Spout makes it from Super Glue and 250 mB of Unstable Matter.
  - Anything that hangs on a Rope Pulley under the End swings.
  - In the End a Rope Pulley or Elevator Pulley stops at y 0. A **Littorite**, **Pelagite** or **Umbrite Rope** used on it lets it down to -128, -320 or -512. You craft each from 4 shards around a Lead.
- **The End has weather**, about as often as the Overworld has rain. Each kind has a warning sound.
  - **Comet Shower.** Blocks of crystal fall from the sky, and some are aimed at you. A roof protects you.
  - **Pressure Wind.** Gusts throw you unless you crouch or stand behind a wall.
  - **Black Frost.** Mobs freeze in ice, the ground is slippery, and you freeze away from a campfire, lava or other heat.
- **Four crystals**, one for the End islands and one for each layer: Littorite, Pelagite, Umbrite and Hadalite. Mining them gives dust. Shards grow from the dust in a Crystallization Chamber.
- **Negative pressure** is measured in atm, from 0 to -10.
  - A **Void Lung** fills in the void, harder the deeper it hangs. Bring it up before it implodes.
  - An **Atmospheric Engine** turns pressure into rotation: 1024 SU at -1 atm, 10240 SU at -10 atm.
  - **Vacuum Lines** and **Vacuum Pumps** move pressure. **Vacuum Receivers** store it and join into tanks up to 3x3 wide.
  - A **Condenser** makes -1 atm anywhere from heat and Potions of Slow Falling.
  - A **Crystallization Chamber** grows shards from dust, water and pressure. It stacks up to 5 high.
  - A **Bell Jar** boils an ender pearl into 100 mB of Unstable Matter at -10 atm.
- **Lost machines** stand in the void, and you can craft your own: the **Void Dome**, **Gravity Inverter**, **Phaser**, **Resonator**, **Singularity** and **Heart**. For most of them the RPM sets how strong they are or how far they reach.
- Gloam is now **Unstable Matter**, and Coagulated Gloam is **Stabilized Matter**. Unstable Matter comes from a Bell Jar.
- New advancements lead down the void, and every pressure machine but the Bell Jar has a Ponder scene.
- Our blocks no longer always drop when an explosion breaks them.
- Most of the art is still placeholder.

Some sounds were made with ElevenLabs (elevenlabs.io).

## 0.19.0 - 2026-12-18

**The Gloam Siphon, the Block of Gloam, and no more drones**

- New **Gloam Siphon**, a Gloam Gullet for liquids. What you pump into one comes out of another with the same two items, in any dimension.
  - A Bucket of Gloam opens it, a redstone signal closes it, and a wrench switches it between sender and receiver.
  - Each Siphon is for one liquid, set with a bucket of it. It holds 4000 mB, and a pair keeps up with a Mechanical Pump at 256 RPM.
  - Two are crafted in mechanical crafters from 8 obsidian, 4 Coagulated Gloam, 4 netherite ingots, 2 Fluid Tanks, a Mechanical Pump, a Fluid Pipe and a nether star.
- New **Block of Gloam**. It looks solid, but players, mobs, items and projectiles fly through it and keep their speed, with no gravity or drag. They bounce off solid blocks inside it, and no fall through it hurts. Players inside can reach out of it. 4 Coagulated Gloam and a magma cream in a basin under a press give 4.
- New **Coagulated Gloam**. Gloam copies, sampled mobs included, leave one half of the time when they die, always with Looting III. Babies never do. A mixer turns 4 of them, a Nugget of Experience and 250 mB of water into 200 mB of Gloam.
- The Cloning Chamber needs no rotation any more, only Gloam. A batch takes 10 seconds.
- The Gloam Syringe is now the **Sampling Syringe**. Its liquid rises as it fills, and a mob you take a sample from turns into a Gloam copy.
- Gloam Gullet:
  - It no longer loads chunks. Packages only move between Gullets that are both loaded, and wait otherwise.
  - A receiving Gullet with the address `@Name`, or `@*` for everyone, is a postbox. It takes packages for players who are offline or have no Gloam Tether on its link.
  - The block you aim at is now its middle, not its front.
  - Printed from a schematic it is closed and has to be opened with Gloam.
  - The recipe now has 8 obsidian and 4 Coagulated Gloam instead of 12 obsidian.
- The Gloam Bucket is now the **Bucket of Gloam**.
- Removed: the Droneport, Gloam Drones, the Gel Cubes and Slime Sheets. Worlds from 0.18 lose those, and any Gloam Syringes and Gloam Buckets.
- The Cloning Chamber, Gloam Gullet, Gloam Tether and Sampling Syringe have their own sounds. The Gloam Siphon opens and closes with the Gullet's.
- The Abyssal Pulley has a Ponder scene and the Cloning Chamber has three.
- The Cloning Chamber has a new model. The Sampling Syringe, the Bucket of Gloam and the Gloam copies have new textures. Most other art is still placeholder.

## 0.18.0 - 2026-12-16

**Gloam, the Gloam Gullet and the Gloam Tether**

- The mod is now called **Create: Elsewhere** and has a new mod id. Worlds from 0.17 lose all of the mod's blocks and items.
- New fluid **Gloam**, a near-black dark matter from the End. It replaces Mysterious Ooze and Molten Wax.
  - It falls upward in every dimension, pools under ceilings and, under open sky, is gone after 4 seconds.
  - It also floats in Fluid Tanks, Spouts and the mod's own machines. You can walk through it.
- New **Abyssal Pulley**. At the edge of an End island it lowers a hose to the bottom of the world and draws Gloam out of the void, up to 5 mB a second. It is crafted in mechanical crafters from 2 shulker shells, a Hose Pulley and a netherite ingot.
- New **Gloam Gullet**, a 3x3 pool that sends packages to other Gullets in any dimension.
  - One bucket of Gloam opens it for good. A redstone signal closes it.
  - Packages go to the Gullet with their address. Two items set in its menu make a private link between Gullets.
  - Belts, funnels, hoppers and chutes feed it, or throw packages into the pool. They come out of the underside onto a belt, chute or chest.
  - Two are crafted in mechanical crafters from 12 obsidian, 4 netherite ingots, 4 Eyes of Ender and a nether star.
- New **Gloam Tether**, which replaces the Buzzer.
  - Click a Gullet with it to add its link, up to 6. Packages addressed to `@YourName` at those Gullets then rise out of a small pool in front of you.
  - Use it in the air to order from the stock behind those Gullets, from any dimension. The base has to be loaded.
  - It is crafted from a netherite scrap, an Eye of Ender and a Stock Link.
- Typing `@` in Create's address fields suggests the players who are online. The `@` button in the stock ticker is gone.
- New **Gel Cubes**, which hold up to 8 buckets of one fluid as an item. A spout fills them and an item drain empties them. An Empty Gel Cube is crafted from 4 copper sheets and 4 **Slime Sheets**, which are pressed from slimeballs.
- The Droneport now runs on Gloam, and Wax Drones are **Gloam Drones**. Every port flies to the Nether, the End and players, so the Blaze, Chorus and Compass Modules are gone.
- The Ooze Syringe is now the **Gloam Syringe**, and the Cloning Chamber takes Gloam.
- Removed: the Grease Syringe, the Wax Recorder, the Cylinder Player, wax cylinders and Bulk Waxing.
- The Gloam Gullet has six Ponder scenes.
- The art for the new items and blocks is placeholder.

## 0.17.1 - 2026-12-13

**A waxier Grease Syringe**

- The Grease Syringe has a new texture that looks more like wax.

## 0.17.0 - 2026-12-13

**Wax Drones, cloning, and a lot less honey**

- The Apiary and its bees are gone: bees, the Bee Cage, the bee variants and their spawn eggs, the Hive Link, Pollen, Royal Jelly, the Pollen Duster and the Carry On support. Worlds from 0.16.0 lose those blocks and items.
- New **Droneport**, a brass block that sends packages by **Wax Drone** to other ports and to players, into the Nether and the End.
  - It holds up to 4 drones and 4000 mB of Molten Wax. Every flight costs wax.
  - Its screen has the address, the drone and module slots, the wax, 9 slots of packages waiting to go and 9 of what arrived.
  - A drone carries one stack. It launches through the hatch on top, flies around what is built or seeps through it as wax, and drops the stack into the target port or hovers in front of the player.
  - A block on the hatch or a redstone signal closes the port.
  - The Droneport is crafted from 2 brass sheets, a precision mechanism, 2 framed glass, a fluid tank and a brass casing. A Wax Drone is crafted from 2 brass sheets, a cogwheel, andesite alloy and a honeycomb.
- **Modules** plug into a Droneport: the **Blaze Module** flies to the Nether, the **Chorus Module** to the End, and the **Compass Module** to `@PlayerName`.
- The **Buzzer** replaces the Hive Link. Its order tab is one stock across up to 8 linked ports, and each stack comes from the nearest port that can reach you. It also has a Ports tab and an In flight tab.
- A Display Link on a Droneport lists its drones in flight, like Create's train departure boards.
- The **Grease Syringe** replaces Honey Grease and the Grease Tube. It holds 5 coats, and a coat makes a machine need a quarter less stress for 30,000 turns. A worn machine takes a fresh coat. A spout fills the syringe with 250 mB of Molten Wax.
- **Cloning**:
  - The **Ooze Syringe** takes a sample from a mob (0.5 damage), up to 30 of one kind.
  - A mixer makes 250 mB of **Mysterious Ooze** from a slime ball, an experience nugget and 250 mB of water.
  - The **Cloning Chamber** is built in a mechanical crafter and takes a nether star. Set its mob with a full Ooze Syringe, pipe ooze in from the top and turn it from below. Like a spawner, it lets out 3 to 6 ooze copies at a time. Copies drop half the loot and a quarter of the experience.
- Bulk Waxing blows through Molten Wax instead of a honeycomb block.
- You can swim in Molten Wax, but it is thick: Slowness II, and you sink slowly.
- The Wax Recorder starts recording at the first button press. To stop, switch to another hotbar slot and click the Recorder.
- Removed: the Honey Blob (Create's dough slimeball recipe is back), the Honey Look pack, Beeswax Polish, Patina Spray and the Slime Rebounder.
- The creative tab holds only the mod's items, in two sections: Waxworks and Oozeworks.
- JEI has pages for Bulk Waxing and Cloning.
- The art for the new items and blocks is placeholder.

## 0.16.0 - 2026-12-09

**Honey sticks, slime bounces, and wax**

- Coated belts and the Belt Scraper are gone again.
- New **Honey Blob**, honey's slimeball: from a honey bottle (the bottle comes back), 250 mB of honey in a compacting basin, or a honey block (4). 4 make a honey block.
- Whatever sticks takes a Honey Blob instead of a slimeball: the sticky piston, Sticky Mechanical Piston, Sticker, Super Glue, Package Frogport, and a chassis side. Create's dough slimeball recipe is removed.
- **Honey Look**, a built-in resource pack that is on by default: sticky piston faces, sticky chassis sides and the Frogport's tongue tip turn honey, and the Sticker's face becomes a honey block. Super Glue stays green.
- New fluid **Molten Wax**: a heated mixer melts 1 honeycomb into 100 mB.
- New **Beeswax Polish** (waxes copper) and **Patina Spray** (ages copper one stage). Each does one block, or the 3x3 patch when you sneak, and works on the copper golem. 50 uses each. Fill the empty Polish Tin (iron sheet + white wool) with 1000 mB of Molten Wax at a spout, and the Spray Bottle (glass bottle + 2 copper nuggets) with 1000 mB of water.
- **Wax Cylinders**: a basin compacts 250 mB of Molten Wax into a blank one.
  - The **Wax Recorder** records a Linked Controller onto it: click the Recorder with the controller, press buttons, then click it again to stop (5 minutes at most).
  - The **Cylinder Player** plays the cylinder back on Redstone Link in a loop. 32 RPM plays it as recorded, 64 twice as fast, and a stopped Player lets go of every button.
  - A Deployer holding a recorded cylinder copies it onto a blank one and keeps the master.
- The art for the new items and blocks is placeholder.

## 0.15.0 - 2026-12-08

**Coated belts, two-way lanes and the Belt Scraper**

- Use a honey bottle or a slimeball on any belt to coat the whole belt. Only the texture changes: see-through honey-yellow or slime-green. Water (a water bucket or bottle) takes the coat off. A coated belt can't be dyed.
- The Sticky Belt item is gone. Belts that were already sticky load as honey-coated.
- Two-way belts: an item reaching an open end sticks underneath and rides back, then wraps over the top again at the other end. Nothing falls off. On an upright belt the back face is the return lane.
- A Mechanical Arm takes items from underneath its segment when there is none on top.
- New **Belt Scraper**: place it against the underside of a coated belt (or the back of an upright one). It peels off the items that match its filter into the block behind it, or drops them there. Redstone pauses it. Recipe: an iron sheet over andesite alloy. Placeholder model.
- New Ponder scenes on belts and the Belt Scraper.

## 0.14.0 - 2026-12-08

Sticky Belts and the Slime Rebounder.

- Sticky Belt: Create's belt with a honey coat, see-through honey-yellow. Fill a belt connector with 250 mB of honey in a spout, or craft one with a honey bottle, then place it like a belt connector (one shaft, then the other).
- Items stick to it, so it carries them straight up (and down). At the top they go over the edge onto the block beside it, on the far side: into it if it takes items (a belt, depot, chute), else they land on it. Players and mobs are not carried.
- A Sticky Belt can't be dyed, gives a Sticky Belt back when broken, and only a Sticky Belt extends it. Plain and sticky belts don't join.
- Slime Rebounder: a slime pad on an andesite casing that throws on what a Weighted Ejector (or another rebounder) throws at it. Aim it like an ejector before placing it. Thrown players and mobs bounce too; anything else lands softly.
- Ponder scenes for both, and shorter texts in all Ponder scenes.

## 0.13.0 - 2026-12-08

Bee Cage, Sculk and lush bees, and a new Hive Link screen.

- Bees are caught in a Bee Cage (4 sticks around iron bars) instead of a glass bottle. The Caged Bee is a 3D cage with the real bee inside, in its own colours. Bottled Bees from older versions are gone.
- Sculk bee: feed a bee an echo shard. Dark sculk teal with glowing cyan eyes, silent, and it sets off no sculk sensor, not even standing on one. It gathers nectar at sculk sensors and flies like a plain bee.
- Lush bee: a plain bee living in lush caves turns moss green with pink pollen.
- Cold, warm and cherry bees are easier to tell apart.
- Hive Link screen redone as a hive: wooden frame with brass corners, honey dripping over the banner, a honeycomb behind the stock. Each bee cell has a live bee of its kind that buzzes while bees are at home and turns toward the mouse. The tank shows Create's honey (or Royal Jelly) moving as in the world. The flight time has its own plaque under Send to me.

## 0.12.0 - 2026-12-08

Biome bees, and Nether and End bees that pollinate at home.

- Plain bees take the look of the biome they live in: warm bees (desert, savanna, badlands, jungle), cold bees (snowy and taiga biomes, peaks), cherry bees (cherry grove), swamp bees (swamp, mangrove swamp), common bees elsewhere.
- A plain bee changes its look where it gathers nectar, so bees brought to a desert become warm bees. New bees take the look of where they are, babies one parent's. Bees already in a world take their biome's look when they next load.
- Crimson bees pollinate only crimson fungus and roots, warped bees warped fungus, roots and sprouts, End bees chorus flowers. With nectar, Nether bees grow nether wart and End bees chorus flowers.
- Biomes, flowers and what bees grow are tags (create_sticky:spawns_<bee>_bees, bee_flowers/<bee>, bee_growables/<bee>).

## 0.11.0 - 2026-12-08

Bee variants now look like the vanilla bee in their own colours.

- Crimson fungus makes a crimson bee, warped fungus a warped bee. Both are Nether bees and fly Nether trips. Old Nether bees load as crimson bees.
- Chorus fruit still makes an End bee.
- Each variant is the vanilla bee recoloured as the game loads (resource pack bees too), and its eyes' shine glows in the dark.
- Bottled crimson and warped bees.
- The Hive Link counts bees by kind (plain, Nether, End); its tooltip lists crimson and warped apart.

## 0.10.0 - 2026-12-08

- **Honeyed Tracks removed**: honey bottles no longer coat train track, and trains no longer brake on honey. Honey already on track in a world is dropped.

Honey client test passes on this build.

## 0.9.4 - 2026-12-08

- **Honeyed Tracks**: the honey on the rails is more lowkey: small, soft beads of honey instead of big drops.

Placeholder art. Track look test passes on this build.

## 0.9.3 - 2026-12-08

- **Honeyed Tracks**: where honeyed track runs on into plain track, the honey on the rails thins out over half a block, so the two meet without a hard edge. Works along straight, diagonal and sloped track.

Placeholder art. Track look and honey client tests pass on this build.

## 0.9.2 - 2026-12-08

- **Honeyed Tracks**: the honey film on the rails now has thick, glossy drops where honey pooled, placed differently on every block, so it no longer looks the same all along.

Placeholder art. Track look test passes on this build.

## 0.9.1 - 2026-12-08

- **Honeyed Tracks**: the honey is now only a thin, see-through amber film on the metal rails. No drips, no particles. It still fits every track shape and other mods' track blocks.
- **Royal Jelly**: the pearl highlights are a little less blue.

Placeholder art. Track, jelly and honey client tests pass on this build (Carry On passed on 0.9.0; its code did not change).

## 0.9.0 - 2026-12-08

- **Royal Jelly** now uses the honey's own art (Create's honey fluid and bucket, the vanilla honey block), recolored when the game loads: milky cream, warm peach shadows, cool pearly highlights. The flowing jelly animates like honey. No copy of the honey art ships with the mod.
- **Honeyed Tracks** show the honey as a texture laid over the track itself, so it fits every track shape (straight, diagonal, slope, crossing) and track blocks from other mods. Honey drips off the rails now and then.
- **Pollen Duster** hangs above a field and dusts a 5x5x5 area below (or ahead of) it, faster the faster it spins (6 s at 16 RPM down to 0.5 s at 256 RPM).
- **Sticky Soles** removed: Create already keeps a player standing still on a moving contraption.

Placeholder art. All client tests pass, including Carry On.

## 0.8.0 - 2026-12-08

Pre-release. Everything from the honey list:

- **Apiary** replaces the Mechanical Hive (new id `create_sticky:apiary`, no alias): stacked wooden hive boxes with a glass lid and a window in every box. You see the honey or Royal Jelly inside, filled as high as the hive is full, like a Create fluid tank.
- **Honey Grease**: a tube (5 coats) that greases a machine for 25% less stress until it has turned 10,000 times. By hand or by a Mechanical Arm.
- **Royal Jelly** looks like honey with pink and purple swirls; **Royal Jelly Block** works like a honey block (sticky for pistons, not with slime).
- **Pollen Duster**: an encased-fan-like block that blows pollen over crops ahead and grows them like bone meal. Reach 2 to 8 blocks by speed.
- **Honeyed Tracks**: a honey bottle on a Create track makes a slow zone (honey puddles on the ties); trains brake to a quarter of their top speed. Water washes it off.
- **Sticky Soles**: craft boots with a honey bottle; standing still on a moving contraption or train you stay on your spot and turn with it. 32 rides.
- Split packages now leave with all their bees at once.
- Fixed: a server crash when a fan waxed items (Bulk Waxing, since 0.7.0).

Placeholder art. All client tests pass, including Carry On (first run). Not tested with a real moving train: Honeyed Tracks (the braking logic and train hook are tested). Sticky Soles: in the test, Create on its own already keeps a still player on a spinning platform (even at 256 RPM), so the soles add little there yet.

## 0.7.2 - 2026-12-08

Crushing wheels turn honeycomb into pollen (1, plus 25% chance of a second). Otherwise as 0.7.1: Bulk Waxing, pollen from shearing bees (deployers too), Royal Jelly at 1.5x bee speed. Placeholder textures. Pre-release: client game tests not run yet.

## 0.7.1 - 2026-12-08

Royal Jelly bees now fly 1.5 times as fast (was 2x). Everything else as in 0.7.0: Bulk Waxing, pollen from shearing bees (deployers too), Royal Jelly mixing. Placeholder textures. Pre-release: client game tests not run yet.

## 0.7.0 - 2026-12-08

Honey features:

- Bulk Waxing: an encased fan blowing through a honeycomb block waxes copper (vanilla and Create's shingles and tiles) and turns string into candles. Mobs in the stream get slow.
- Pollen: shears on a bee full of nectar (back from a flower) take its pollen. Deployers with shears work too.
- Royal Jelly: 1000 mB honey + 4 pollen + glow berry, superheated mixing, makes 250 mB. A hive on jelly sends bees that fly twice as fast.

Includes 0.6.0 balance. Placeholder textures. Pre-release: client game tests not run yet.

## 0.6.0 - 2026-12-08

Balance pass: bees are slower than trains over long distances but need no track.

- Overworld: 2 s + 1 s per 16 blocks, no cap. Nether 30 s, End 40 s, other dimensions 30 s.
- Honey: 25 mB per started 200 blocks (500 mB between dimensions), plus 25 mB per stack carried.
- Bees carry 2 stacks (bigger packages split) and rest 10 s at home after a trip.
- Mechanical Hive recipe: honeycomb, precision mechanism, brass ingots, beehive, brass casing.
- Flight times show as minutes and seconds.

Includes 0.5.0 (joined hive look). Pre-release: client game tests not run yet.

## 0.5.0 - 2026-12-07

Mechanical Hive blocks joined into one hive now look like one big hive (connected textures, like Create's fluid tanks): one frame around each whole face, the comb running on inside, the entrance on the middle of a 3x3 top. Only blocks of the same hive join; a hive pushed against another stays separate.

Textures are placeholders. Includes everything from 0.2.0 to 0.4.0 (Hive Link, request logic, Carry On).

Pre-release: the client game tests have not run yet.

## 0.4.0 - 2026-12-07

Carry On support: pick up a Mechanical Hive of one block and it keeps its address, bees, honey and packages. Bees out flying wait at the old spot until it is put down, then fly home to the new spot. Hive Links find the hive at its new spot and show "being carried" meanwhile. One block of a bigger hive cannot be picked up, and courier bees cannot be grabbed out of the air.

Pre-release: builds, and a server with Carry On starts with the compat applied; the in-game test (CarryOnClientGameTest) has not run yet. Includes everything from 0.3.0.

## 0.3.0 - 2026-12-07

Request logic decisions:
- Bees pick up packages at packagers on the network that no hive is next to (then fly on, or home to split big ones).
- The Hive Link keeps its hive and network loaded while open and a minute after.
- Right-click a tab to unlink; gone hives show on their tab.
- Redstone power closes a hive to incoming packages.
- Hive-to-hive picks a hive the sender has a bee for.
- A bee that cannot follow you tells you it turned back.

Pre-release: compiles and the server boots; the client game test has not run yet (test machine locked).

## 0.2.0 - 2026-12-07

Hive Link: order from up to 8 linked hives from anywhere, Stock Keeper-style screen with tabs. The Mechanical Hive has no screen anymore: name it with a name tag, its network comes from the Stock Link on the packager next to it.

Pre-release: the order screen compiles and the server boots, but the client game test has not run yet (the test machine was locked). Placeholder art for the screen and the item.

## 0.1.0 - 2026-12-07

First test build (needs Create Fly 6.0.9). Mechanical Hive, bottled bees (Nether/End variants), hive-to-hive and hive-to-player delivery, @ button with arrival time in the stock ticker screen, goggles. Models and textures are placeholders.
