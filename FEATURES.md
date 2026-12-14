# Create: Sticky Situation

A Create addon for Fabric 26.3 (Create Fly): drones fly your packages. A **Droneport** next to a packager sends
packages to other ports and to players, even into the Nether and the End.

All Rights Reserved. The models and textures in here are placeholders.

## How it works

- **Droneport.** One block of brass casing (its front faces you when placed), with a slim window in each side: you
  see the wax filling up (gliding, like in Create's tanks) and one drone docked on a sprung pad in it. On top is the
  hatch, two brass flaps, with the modules plugged into the rim round it. It houses up to 4 Wax Drones and holds
  4000 mB of wax; more throughput means more Droneports.
  Use it with an empty hand to open its screen: the address on top, the drone and module slots (empty ones show
  faintly what goes there), the wax, 9 slots of packages waiting for a drone and 9 slots of what drones brought in.
  Type the port's address there, or name it with a name tag (or place a port item renamed in an anvil). Its network
  is the one of the Stock Link on the packager next to it. Goggles show the address, network, drones home and out,
  wax and modules. Breaking it drops everything in it.
- **Launch and landing.** To send a drone the hatch opens, the pad lifts it out of the wax, dripping, and a spring pops
  it up into the air; the hatch shuts behind it and the next drone rises onto the pad. At another port the drone hovers
  over it, the hatch opens and the drone drops the package in. Coming home it drops in onto the pad, which sinks back
  into the wax.
- **Blocked hatch.** A block on the hatch closes the port: it sends nothing and takes nothing in (goggles, its screen
  and the Buzzer say why). Other ports treat it as closed, and a drone on its way there brings the stack back. Its own
  drones still come home, melting through as wax.
- **Wax Drones.** Crafted from 2 brass sheets, a cogwheel, andesite alloy and a honeycomb. Use one on the
  Droneport (or put it in a drone slot) to move it in. A drone looks like the vanilla bee in brass and andesite, and
  you see the stack it carries hanging below it. It ticks as it buzzes, and wax drips off it. Docked in its port, it
  sits on the pad with its wings folded. Back from a trip, a drone rests 10 s before it flies again.
- **Modules.** The Droneport's upgrades: brass plugs, one in each module slot. Use one on the Droneport (or put it in
  its slot) and it plugs into the rim on top (Blaze left, Chorus at the back, Compass right). They count for every drone of that port. Take one out in the
  screen.
  - **Blaze Module** (2 brass sheets, 2 magma cream): drones fly to and from the Nether.
  - **Chorus Module** (2 brass sheets, 2 phantom membranes, popped chorus fruit): drones fly to and from the End.
  - **Compass Module** (2 iron nuggets, a compass): drones find players, so the port sends to `@PlayerName`.
- **Wax.** Wax Drones burn Molten Wax: pipe it in, or empty a Molten Wax bucket on the port (honey doesn't go in).
  Every flight costs wax.
- **Recipe.** 2 brass sheets, a precision mechanism, 2 framed glass, a fluid tank and a brass casing: drones that
  fly anywhere are a brass-age machine.
- **Sending.** A drone carries one stack. The port takes packages from packagers next to it (only ones its drones can
  take where they are addressed), from funnels and hoppers, or put in its screen, and sends a drone with each stack:
  a package of 5 stacks takes 5 drones, one leaving every half second, and what's left waits until drones are back. Create packs an order at every
  packager that holds part of it: for a package waiting at a packager on the port's network that no port is next
  to, the port sends a drone there for each stack, and it flies on from there.
  - Address a package to another port's address (`*` wildcards work as in Create). If several ports match, it
    goes to one the sending port's modules reach, then the nearest in the same dimension.
  - Address it to `@PlayerName` to send it to a player (needs a Compass Module). Ports only send to players, never
    take from them. A player who moved to a dimension the drone can't reach gets nothing: the drone takes it back.
- **Flight.** A drone grows out of the port as wax and sets into brass, loops once around it while climbing and flies
  off at a steady pace (about 5.6 blocks a second) on a round arc, leaning into curves, the stack swinging below it and
  wax dripping, buzzing (softly while it hovers). Every drone flies its own shape, up to 15% higher or lower and wider
  or narrower than the next, so drones sent together don't fly one line. It comes in on a curve and slows down: on top of the target port it drops the stack off and turns
  back. At a player it hovers in front of them, turned to them, and waits ("Your order arrived" shows for a moment):
  right click it with an empty hand to take the stack (sneaking, from every drone waiting for you). Drones for the same
  player each fly to their own place in front of them and hover side by side. A drone heads for where the player looks, but turns after them slowly,
  so a glance round as it comes in doesn't swing its way in. Once there it holds still while they look around, so it
  is easy to click; it follows only once they walk off, trailing well behind. After 20 seconds the drone puts the stack in the player's inventory itself (at their feet if it is full).
  Only its own port takes a drone in: it melts and shrinks into it. Within about 28 blocks it is seen all the way;
  further away it goes out of sight in the sky in between. Drones from a port with a Blaze Module leave a trail of small
  flames, with a Chorus Module purple sparkles, and a portal swirl opens where a drone leaves for or comes from another
  dimension (to or from the Nether mostly flames). Growing and
  shrinking (out of its port, into it, into the sky or a portal) eases in and out hard.
  - **Coats.** In the Nether a drone's brass glows red hot, in the End it is purpur. Going through a portal it changes
    coat, half before it shrinks into the swirl and the rest as it comes out on the other side.
  - **Around what is built.** If a block is in the way, the drone tries a higher arc, curving the other way, and
    without the loop or the swoop. A port (or packager) with its top covered lets drones out and in at an open side.
  - **Through it, as wax.** Wax Drones run on wax: where nothing gets the drone clear (a port under a roof, a
    player in a shut room, something built in its way since it set off) it turns to wax just before, seeps through
    the block and stays wax a moment on the other side before it sets back into brass. While it is wax, specks of
    wax a pixel big come off it. It leaves a wax stain sprayed on the block's face where it went in and where it
    came out (it fades after about 10 s), and a few drops. It sounds like it too: a deep wet squelch going in, a
    slow gurgle while it seeps through, a higher one and a drip coming out. Drones always get there.
- **Flight board.** A Display Link on a Droneport has the source Drone Flights: its drones out, soonest landing first, like
  Create's train departure boards. On a Display Board each drone is a row: when it lands, where it flies (a port's
  address, `@player`, Home or Pickup) and what it carries. On a sign or lectern it is a line per drone.
- **Receiving.** What drones bring goes into the port's arrived slots; funnels, hoppers and chutes take it out from
  there. A port with no room left sends the drone home with the stack, and the sending port tries again later.
  Redstone power closes a port: it takes nothing while powered.
- **Buzzer.** A pager for your ports (crafted from a Stock Link and a honeycomb). Use it on a port to link it, up to
  8 ports; sneak-use a port to unlink it. Use it anywhere to open its screen, from any distance and dimension:
  - **Order tab:** one stock of every linked port's network together (two ports on the same network count it once),
    the order, all their wax and drones, and Send to me with the flight time. You order items, not ports: each stack
    comes from the nearest port that has it and can fly to you, same dimension first; if one doesn't have enough, the
    next adds the rest. Items only ports that can't reach you have are greyed out, with the reason (no Compass
    Module, no Blaze or Chorus Module for the dimension you're in, no drone, the port is gone or locked).
  - **Ports tab:** every linked port with its name, distance (or dimension), modules, wax and drones, and a cross to
    unlink it from afar (or right click the row); hover a row for all of it.
  - **In flight tab:** every drone of the linked ports that is out, to anyone: what it carries, from which port to
    where (a port, a player, a packager to fetch from, or home), and when it gets there or that it waits.
  - Use (right click unless you bound it elsewhere) adds to the order, Attack (left click) takes away; tabs and
    buttons take either.
  - While the screen is open, and a minute after, the ports and the blocks on their networks stay loaded, so ordering
    works from far away.
- **Deliver to me.** Create's stock ticker request screen gets an `@` button beside the address field. It
  addresses the order to you, and the screen shows how long the drone takes, or why no drone can come.
- **Ponder.** Hold W over the Grease Syringe, a bucket of Molten Wax or an Encased Fan for scenes on bulk waxing and
  greasing. The Droneport and Buzzer are in Create's High Logistics tag. (The Droneport's scenes come back after its
  redesign.) Ponder text and goggle tooltips colour the fluids' names like the fluids: "Mysterious Ooze" and any
  "ooze" in the ooze green (76C481), "Molten Wax" and "hot wax" in the wax cream (EFDA9C).
- **JEI.** With JEI installed, two pages of our own. Bulk Waxing: one for each thing a fan through Molten Wax
  waxes, drawn like Create's bulk washing. Cloning: one a mob, with the syringe full of its samples, 250 mB of
  Mysterious Ooze a copy, the chamber, and the mob drawn in ooze; a spawn egg's recipes lead to its page. The JEI
  test runs only with JEI: `bash gradlew runClientGameTest -PhiddenTests -Pwith_jei -PonlyTest=Jei`.
- **Creative tab.** Two sections, each under a banner of its own: Waxworks (the Droneport and what goes in it,
  wax), then Oozeworks (cloning). The rows under the banners are left empty; each section
  starts on the row after its banner. Only the mod's own items, in the order you use them.
- **On a schedule.** Create's Redstone Requester sends a fixed order to an address on each redstone pulse. Address
  it to a port (or `@PlayerName`) and put a Pulse Timer in front of it: worker drones on a schedule, no extra block.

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

## Slimeline power

Create stores no rotation and moves it only by shafts, belts and chains. The Slime Accumulator stores it in squashed
slime and keeps it until it is used. The Slimeline carries it far as ooze pressure, in a hose hung between pylons.

- **Slime Accumulator** (shapeless: a fluid tank and a slime block). Copper casing with a window, the slime inside
  showing. Blocks join like Create's fluid tanks, up to 3 x 3 wide and 6 high. Each block stores 2048 SU for a
  minute (`ACCUMULATOR_BLOCK_CHARGE` in `StickyConfig`), and it gives up to 2048 SU for each block of its floor, so
  height sets how much it stores and width how fast it gives. The charge stays as long as you like. Breaking a
  block out of it loses only that block's share of the charge; the blocks left keep theirs. A press plate on top sinks as it fills, and the slime heaves while charge
  goes in or out. Goggles show the size, the charge, what goes in and out and how long until it is full or empty.
- **Squeezer** (shaft, piston, copper casing in a column). Placed on a side of an accumulator or a pylon, its shaft
  pointing away. A load of 8 SU per RPM on its network: all of it goes into its line. With accumulators on the line, it
  presses while one of them has room; once they are all full it lets go (no load), and presses again when one is below
  95%. Without an accumulator, it presses while an Ooze Engine is on the line. Mysterious Ooze piped into its sides
  (1000 mB tank) fills the empty hoses of its line first: once 250 mB are in its tank (or what the hose still needs),
  it presses the ooze in, |RPM|/16 mB a tick, until the tank is empty, and is a load while it does.
- **Ooze Engine** (a shaft over copper casing between 2 copper sheets, a slimeball under it). Placed on a side of an
  accumulator or a pylon, it turns its shaft at the speed you scroll on it (like a creative motor, 32 RPM to start, up
  to 256) with up to 8192 SU. It draws what its network uses. The engines on one line share what it gives. With
  nothing to give, it stands still.
- **Charging and using at once.** The Squeezers and Engines sit on networks of their own, so an accumulator charges
  and gives at the same time. Run empty, it passes on only what comes in, until it is charged to 5% again.
- **Slimeline Pylon** (2 from a glass pane, andesite alloy and copper casing in a column). A copper base, a post and
  an ooze socket on top, where the hoses hang. It holds up to 4 hoses, and joins every accumulator it touches to its
  line. Goggles show its hoses, the line's length, what is on it, what goes in, comes out and is lost, and the ooze
  still needed to fill it. Contraptions can't move it.
- **Slimeline** (4 from a glass pane and 2 slimeballs). Use it on a pylon, then on another up to 32 blocks away: it
  hangs a hose between them, one pixel thick and one ooze-green colour, sagging a little (3% of its length), for one
  Slimeline per 4 blocks. The same
  on two joined pylons takes the hose down and gives the Slimelines back; sneak-use elsewhere to let go of the first
  pylon. A hose carries once a Squeezer on its line has filled it with 25 mB of Mysterious Ooze a block: it fills
  from the end the ooze comes in at. While charge goes along its line, drops of ooze, a pixel each, hang from the hose
  and fall, anywhere along it: about one a second per 8 blocks at 2048 SU, from half that to twice as many with the
  flow. A broken pylon drops its hoses' Slimelines; their ooze is lost.
- **The line.** Accumulators and pylons joined by full hoses make one line; each Squeezer and Engine belongs to the
  one it sits on. With accumulators on it, each Squeezer presses into its nearest accumulators that have room and each
  Engine draws from its nearest that hold charge. Without, what the Squeezers press goes straight to the Engines, and
  what they do not use is lost. The ooze loses 1% per 64 blocks of hose it travels (compounding, by the shortest way:
  about 15% over 1000 blocks; `SLIMELINE_LOSS` in `StickyConfig`), on the way into an accumulator and again on the way
  out. A line stops at chunks that are not loaded.
- Squeezers and Engines drop off when the block behind them goes.

## Wax

- **Molten Wax.** A fluid: a heated mixer melts 1 honeycomb into 100 mB. You swim in it as in Create's honey (it puts
  fire out, you can drown), but it is thick: Slowness II, slow swimming, and you sink very slowly.
- **Wax Cylinders.** A basin compacts 250 mB of Molten Wax into a Blank Wax Cylinder.
- **Wax Recorder** (brass casing + Redstone Link + iron nugget). Put a blank cylinder in, then click it with a Linked
  Controller: that binds the controller's 6 buttons. Recording starts at the first press. To stop, switch to another
  hotbar slot and click the Recorder (5 minutes at most): while armed, a controller click on it just turns the
  controller on. It listens on the buttons' Redstone Link frequencies, so it records whatever transmits on them. Click it
  empty-handed to take the cylinder out.
- **Cylinder Player** (brass casing + Redstone Link + shaft). Plays a recorded cylinder on a loop, holding the
  recorded buttons on their frequencies in the recorded rhythm. The shaft goes in at its back (placed beside a shaft,
  it turns its back to it): 32 RPM plays as recorded, 64 twice as fast, 16 at half speed; standing still, it lets go of
  every button.
- **Copies.** A Deployer holding a recorded cylinder presses it onto a blank one on a depot or belt and keeps the
  master.

## Flight times

A flight is a visible takeoff, a timer, and a visible landing, flown at the drone's own pace: a trip is never shorter
than the drone takes to be seen taking off and landing (about 7 s to 9 s). A drone arriving at a port nobody is near still
delivers: the port's chunk is loaded for a moment.

| Trip | Time | Wax | Needs |
|---|---|---|---|
| Within the Overworld | 2 s + 1 s per 16 blocks, at least the seen takeoff and landing | 25 mB per started 200 blocks | - |
| Into, out of or within the Nether | 30 s | 500 mB | Blaze Module |
| Into, out of or within the End | 40 s | 500 mB | Chorus Module |
| Between two other dimensions (mods) | 30 s | 500 mB | - |
| To a player | as above | as above | Compass Module too |

On top of the trip, the stack the drone carries costs 25 mB. Over long distances drones are slower than a train (about
16 blocks a second against a train's 28) but need no track: trains win long hauls, drones win short trips and orders
to yourself.

After delivering, the drone flies home the same way. If it can't deliver, because the player went offline or somewhere
the drone can't fly, or the port is full, closed or gone, it brings the stack back (and tells the player): it waits in
the port again, addressed as before, and the port waits 10 s before sending again. A pickup at another packager costs the wax of both legs. Back home, a drone
rests 10 s before it flies again.

The numbers are in `StickyConfig`.

## Replacing the placeholder art

- Blockbench projects of the blocks and the Wax Drone, with their textures, are in `models/` (see its README).
- Droneport: `models/block/droneport.json` (the casing: floor, four walls with a window each and the rim round the
  open hatch) and `droneport_item.json` (the same, hatch shut), with Create's brass casing and
  `textures/block/droneport_{side,top}.png`; the parts `DroneportRenderer` moves are in `models/block/droneport/`:
  `hatch_left`, `hatch_right` (`droneport_hatch.png`), `pad` (`droneport_pad.png`) and `spring`
  (`droneport_spring.png`). The models and `blockstates/droneport.json` come from `tools/droneport_model.py` (edit it,
  not them), the textures from `tools/droneport_textures.py` (which keeps a repainted one unless `--force`). The
  models face north; the blockstate turns them. The renderer draws the wax inside the walls, from the floor (y 2) up to
  the rim (y 14), and the docked drone on the pad.
- Modules in the port: `models/block/droneport/module_{blaze,chorus,compass}.json` (parts of the multipart), plugs in
  the rim, with `textures/block/droneport_module_{blaze,chorus,compass}.png` (the top at x/y 4-7, rows 0-1 the sides).
  The module items: `textures/item/{blaze,chorus,compass}_module.png`, from `tools/droneport_textures.py` too.
- Wax Drone: `textures/item/wax_drone.png`; the Droneport screen: `textures/gui/droneport.png` (176x214 of a 256x256
  sheet; the slots sit where `DroneportMenu` puts them). Both written by `tools/drone_textures.py`.
- The flying Wax Drone is the vanilla bee recoloured as the game loads (`WaxDroneTextures`): every vanilla
  bee colour (`textures/palettes/drone_key.png`) becomes the one in `textures/palettes/drone_brass.png`, both from
  `tools/drone_palette.py` (one hue-shifted ramp per part: brass fur, andesite stripes, glass wings), and in
  `drone_wax.png` (cream Molten Wax), `drone_nether.png` and `drone_end.png` for its other coats. Own textures win:
  `textures/entity/wax_drone/<vanilla name>.png` (for example `bee_angry.png`), with `nether/`, `end/` and `wax/`
  folders for the other coats.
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
- Slime Accumulator: `textures/block/slime_accumulator_{side,top}.png` (the side's window is cut out, so the slime
  the renderer draws shows). Squeezer and Ooze Engine: `textures/block/{squeezer,ooze_engine}_side.png`, with Create's
  copper casing (by reference) on the front and back; the half shaft at the front is Create's. The press plate in the
  accumulator is Create's copper casing. Slimeline Pylon: `models/block/slimeline_pylon.json` (Create's copper casing
  base, andesite casing post) with `textures/block/slimeline_pylon_socket.png` on the socket. Slimeline item:
  `textures/item/slimeline.png`. The hose: `textures/entity/slimeline.png`, one flat colour, drawn by
  `SlimelinePylonRenderer` as a tube one pixel across. The drops: `textures/particle/ooze_drip_{0,1}.png` (2x2,
  `OozeDripParticle`). Placeholders from `tools/slimeline_textures.py`, which keeps repainted ones.
- Palettes for painting (GIMP `.gpl`, Aseprite loads them): `palettes/molten_wax.gpl` for the hot wax liquid,
  `palettes/ooze.gpl` for the mod's own ooze and slime (vanilla slimes keep their colours).
- Buzzer screen: `textures/gui/buzzer.png`, 256x256, written by `tools/buzzer_gui.py` (a Droneport in brass casing:
  dark boards in a brass rim, a brass nameplate banner with hot wax dripping over it, the dark port with faint boards
  for the stock, a wax shelf for the order, three sprung pads in wax for the drones, a wax Send button over a plaque
  for the flight time, the hatch at the bottom). The screen is the top 256x196; below it are the sprites (tab and open
  tab, Send to me hovered, the network lights, a Ports tab row's wax plate and its unlink cross), listed at the top of
  the tool, used by `BuzzerScreen`. The screen draws the rest: the Molten Wax in the tank, moving as in the world, the
  drop running down the frame, a Wax Drone on a pad (sitting still when none are at home) and the ports' modules.
- Molten Wax: the fluid is Create's honey recoloured as the game loads (`paletted_permutations`): palette
  `textures/palettes/molten_wax.png`, written by `tools/wax_palette.py`. Bucket: `textures/item/molten_wax_bucket.png`,
  a placeholder recoloured from Create's honey bucket.
- Blank Wax Cylinder, Wax Cylinder: `textures/item/<name>.png`.
- Wax Recorder and Cylinder Player: Create's brass casing (by reference) with our fronts,
  `textures/block/wax_recorder_front{,_loaded,_recording}.png` and `cylinder_player_front{,_loaded}.png`. The
  Player's half shaft at the back is Create's.
- `tools/wax_textures.py` writes the wax placeholders.
- Creative tab banners: `textures/gui/creative_banner_honey.png` and `creative_banner_ooze.png`, 162x18 (the width
  of the 9 item slots, a row high). Keep the left third calm, the title goes there. Their border, a slot-like bevel
  as Aeronautics' banners have, is painted in. Placeholders from `tools/banner_texture.py` (which keeps a repainted
  one). The titles are drawn over them by `CreativeBanner`, "Waxworks" in honey and "Oozeworks" in ooze
  (`create_sticky.creative_banner.*` in `en_us.json`).
- `tools/placeholder_textures.py` writes the current placeholder textures (honey splat, stain and speck particles
  among them).

## Development

```bash
bash gradlew build                                   # jar in build/libs
bash gradlew runClient                               # play, with JEI (-Pno_jei: without)
bash gradlew runClientGameTest -PhiddenTests         # scripted test + screenshots (build/run/clientGameTest/screenshots)
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=Droneport,FlightRoute   # only the tests whose names contain these
bash gradlew runClientGameTest -PhiddenTests -PrealClock   # drones rest and cross dimensions at real speed (fast by default)
bash gradlew runClientGameTest -PhiddenTests -PponderSchematics -PonlyTest=PonderSchematics   # rebuild the Ponder schematics
python3 -I tools/block_preview.py out.png create_sticky:droneport create:mechanical_press   # draw blocks, no game
python3 -I tools/block_preview.py out.mp4 'create:block/cogwheel/shaftless@spin:y'      # a part moving
python3 -I tools/entity_preview.py out.png minecraft:bee minecraft:zombie            # draw entities, no game
python3 -I tools/entity_preview.py out.mp4 minecraft:zombie --walk 0.8               # walking
python3 -I tools/block_preview.py out.png create_sticky:droneport --views all            # every side, top and bottom
python3 -I tools/entity_preview.py out.mp4 minecraft:bee --turntable                  # the camera goes round it
python3 -I tools/entity_preview.py out.mp4 'minecraft:bee@sway:z:14+item:create:cardboard_package_12x12@move:0,-5,0+fx:create_sticky:wax_bit'
                                                                    # a scene: entity, item and particles
python3 -I tools/drone_palette.py --preview out.png      # the vanilla bee, and the Wax Drone in each coat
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
