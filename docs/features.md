# Create: Elsewhere

A Create addon for Fabric 26.3 (Create Fly): drones fly your packages. A **Droneport** next to a packager sends
packages to other ports and to players, even into the Nether and the End.

All Rights Reserved. The models and textures in here are placeholders.

## How it works

- **Droneport.** One block of brass casing (its front faces you when placed), with a slim window in each side: you
  see the Gloam filling up from the top down (it falls upward; gliding, like in Create's tanks) and one drone docked on a sprung pad in it. On top is the
  hatch, two brass flaps, in a rim. It houses up to 4 Gloam Drones and holds
  4000 mB of Gloam; more throughput means more Droneports.
  Use it with an empty hand to open its screen: the address on top, the drone slots (empty ones show
  faintly what goes there), the Gloam, 9 slots of packages waiting for a drone and 9 slots of what drones brought in.
  Type the port's address there, or name it with a name tag (or place a port item renamed in an anvil). Its network
  is the one of the Stock Link on the packager next to it. Goggles show the address, network, drones home and out,
  and Gloam. Breaking it drops everything in it.
- **Launch and landing.** To send a drone the hatch opens, the pad lifts it out of the Gloam, dripping, and a spring pops
  it up into the air; the hatch shuts behind it and the next drone rises onto the pad. At another port the drone hovers
  over it, the hatch opens and the drone drops the package in. Coming home it drops in onto the pad, which sinks back
  into the Gloam.
- **Blocked hatch.** A block on the hatch closes the port: it sends nothing and takes nothing in (goggles and its
  screen say why). Other ports treat it as closed, and a drone on its way there brings the stack back. Its own
  drones still come home, seeping through as Gloam.
- **Gloam Drones.** Crafted from 2 brass sheets, a cogwheel, andesite alloy and a honeycomb. Use one on the
  Droneport (or put it in a drone slot) to move it in. A drone looks like the vanilla bee in brass and andesite, and
  you see the stack it carries hanging below it. It ticks as it buzzes, and Gloam drips off it. Docked in its port, it
  sits on the pad with its wings folded. Back from a trip, a drone rests 10 s before it flies again.
- **Anywhere.** Every Droneport flies into, out of and within the Nether, the End and other dimensions, and delivers
  to players (`@PlayerName`), with nothing more than drones and Gloam.
- **Gloam.** Gloam Drones burn Gloam: pipe it in, or empty a Gloam bucket on the port (no other fluid goes in).
  Every flight costs Gloam.
- **Recipe.** 2 brass sheets, a precision mechanism, 2 framed glass, a fluid tank and a brass casing: drones that
  fly anywhere are a brass-age machine.
- **Sending.** A drone carries one stack. The port takes packages from packagers next to it (only ones its drones can
  take where they are addressed), from funnels and hoppers, or put in its screen, and sends a drone with each stack:
  a package of 5 stacks takes 5 drones, one leaving every half second, and what's left waits until drones are back. Create packs an order at every
  packager that holds part of it: for a package waiting at a packager on the port's network that no port is next
  to, the port sends a drone there for each stack, and it flies on from there.
  - Address a package to another port's address (`*` wildcards work as in Create). If several ports match, it
    goes to the nearest in the same dimension, then to one in another dimension.
  - Address it to `@PlayerName` to send it to a player, in any dimension. Ports only send to players, never take from
    them. A player who goes offline or turns spectator before the drone arrives gets nothing: the drone takes it back.
- **Flight.** A drone grows out of the port as Gloam and sets into brass, loops once around it while climbing and flies
  off at a steady pace (about 5.6 blocks a second) on a round arc, leaning into curves, the stack swinging below it and
  Gloam dripping, buzzing (softly while it hovers). Every drone flies its own shape, up to 15% higher or lower and wider
  or narrower than the next, so drones sent together don't fly one line. It comes in on a curve and slows down: on top of the target port it drops the stack off and turns
  back. At a player it hovers in front of them, turned to them, and waits ("Your order arrived" shows for a moment):
  right click it with an empty hand to take the stack (sneaking, from every drone waiting for you). Drones for the same
  player each fly to their own place in front of them and hover side by side. A drone heads for where the player looks, but turns after them slowly,
  so a glance round as it comes in doesn't swing its way in. Once there it holds still while they look around, so it
  is easy to click; it follows only once they walk off, trailing well behind. After 20 seconds the drone puts the stack in the player's inventory itself (at their feet if it is full).
  Only its own port takes a drone in: it melts and shrinks into it. Within about 28 blocks it is seen all the way;
  further away it goes out of sight in the sky in between. Drones flying to or from the Nether leave a trail of small
  flames, to or from the End purple sparkles, and a portal swirl opens where a drone leaves for or comes from another
  dimension (to or from the Nether mostly flames). Growing and
  shrinking (out of its port, into it, into the sky or a portal) eases in and out hard.
  - **Coats.** In the Nether a drone's brass glows red hot, in the End it is purpur. Going through a portal it changes
    coat, half before it shrinks into the swirl and the rest as it comes out on the other side.
  - **Around what is built.** If a block is in the way, the drone tries a higher arc, curving the other way, and
    without the loop or the swoop. A port (or packager) with its top covered lets drones out and in at an open side.
  - **Through it, as Gloam.** Gloam Drones run on Gloam: where nothing gets the drone clear (a port under a roof, a
    player in a shut room, something built in its way since it set off) it turns to Gloam just before, seeps through
    the block and stays Gloam a moment on the other side before it sets back into brass. While it is Gloam, specks of
    it a pixel big come off it, mostly near-black with now and then a fleck of streak colour. It leaves a Gloam stain
    sprayed on the block's face where it went in and where it
    came out (it fades after about 10 s), and a few drops. It sounds like it too: a deep wet squelch going in, a
    slow gurgle while it seeps through, a higher one and a drip coming out. Drones always get there.
- **Flight board.** A Display Link on a Droneport has the source Drone Flights: its drones out, soonest landing first, like
  Create's train departure boards. On a Display Board each drone is a row: when it lands, where it flies (a port's
  address, `@player`, Home or Pickup) and what it carries. On a sign or lectern it is a line per drone.
- **Receiving.** What drones bring goes into the port's arrived slots; funnels, hoppers and chutes take it out from
  there. A port with no room left sends the drone home with the stack, and the sending port tries again later.
  Redstone power closes a port: it takes nothing while powered.
- **Ponder.** The Gloam Gullet has six scenes: opening one and sending by address, feeding one, packages
  falling out, into another dimension, who gets the next package, and a private link. The
  other blocks have none for now: their mechanics still change. The Gloam Gullet, Gloam Tether and Droneport are in Create's
  High Logistics tag. Ponder text and goggle tooltips colour "Gloam", "Gloam Gullet", "Gloam Tether" and "Gloam Siphon" like the fluid, in a lighter shade
  of its violet (6A48C4; the palette's own is too dark to read). Our Ponder texts mark what matters (`PaletteWords`):
  `_what to do or know_` is orange and italic, `*a block or item to use*` cyan, `!what stops it!` red and italic.
- **JEI.** With JEI installed, a page of our own. Cloning: one a mob, with the syringe full of its samples, 250 mB of
  Gloam a copy, the chamber, and the mob drawn in Gloam; a spawn egg's recipes lead to its page. The JEI
  test runs only with JEI: `bash gradlew runClientGameTest -PhiddenTests -Pwith_jei -PonlyTest=Jei`.
- **Creative tab.** Two sections, each under a banner of its own: Droneworks (the Droneport, the Gloam Drone
  and a Gloam bucket), then Elsewhere (cloning, Gel Cubes, and full cubes of water, lava and Gloam). The rows under the banners are left empty; each section
  starts on the row after its banner. Only the mod's own items, in the order you use them.
- **On a schedule.** Create's Redstone Requester sends a fixed order to an address on each redstone pulse. Address
  it to a port (or `@PlayerName`) and put a Pulse Timer in front of it: worker drones on a schedule, no extra block.

## Cloning

Create has no way to make spawners; this grows mobs the way a lab clones them, from samples.

- **Gloam Syringe.** Use it on a mob to take a sample: once per mob, one kind of mob per syringe, 30 at most. The
  poke deals 0.5 damage (its own damage type, `create_elsewhere:syringe`, no knockback: "was poked to death by"), so
  neutral mobs take offence. Its bar fills as it goes, a full one glints, and it says why it refuses (already
  sampled, a copy, another kind, full). Sampled mobs now and then drip a green speck above their heads; while you hold a syringe they drip a
  lot more and the ones in sight get a quiet Gloam-green outline (a synced data attachment, `create_elsewhere:sampled`; a
  mob that turns into another, like a villager into a witch, starts afresh and can be sampled again).
  Bosses (the Ender Dragon, the Wither and the Warden, tag `create_elsewhere:unclonable`) give no samples. Villagers
  give one instead of opening their trades. Crafted on a
  diagonal: copper nugget top right, glass bottle in the middle, copper sheet bottom left.
- **Gloam.** A dark-matter fluid from the End, almost black and violet, with specks of colour that slowly come and go in it.
  Nothing mixes into it: it comes from the void under the End, through an Abyssal Pulley. It falls upward, in every
  dimension (a bucket empties in the Nether too): poured out it rises, spreads out under a ceiling and pools against it
  up to the roof's edge. Under open sky (nothing solid above it, up to the top of the world) it flows up the same way,
  0.8 blocks a second, but each block of it, source or flowing, is gone 4 seconds after it appeared: a short column that
  climbs to the top of the world, each block leaving a few rising specks. Now and then a speck rises into the
  underside of a pool under a roof. About every 10 seconds a pool of 5x5 drips: a drop stretches out of its underside,
  snaps off and floats back up. About once a minute an arc leaves it, curves through the air below and dives back in
  nearby, like a solar flare. Both with a quiet sound; bigger pools do it more often. Under water it can't rise and is gone after the 4 seconds.
  Entities go through it as through air: no swimming, drowning or drifting, it doesn't put out fire, and you see
  clearly inside it. Water and lava next to it still fall. Contained it floats too: a Fluid Tank's Gloam hangs from the
  lid and grows down (multi-block tanks too), a Spout shows it at the top, and so do the Droneport and the Cloning
  Chamber. In pipes and Gel Cubes nothing changes.
- **Abyssal Pulley.** A strengthened Hose Pulley that draws Gloam out of the void under the End. At the edge of an End
  island, turned like a Hose Pulley, it lowers an armoured hose down to the bottom of the world. Once the hose is there
  through open air, it fills its own 1000 mB tank with Gloam, 5 mB a second at 256 RPM and less in proportion when
  slower (`ElsewhereConfig.ABYSSAL_PULLEY_*`), and never runs out; a pump pulls it out of the pipe side (opposite the
  shaft), and when the tank is full it waits, still taking its stress (16 SU per RPM). A block or water in the column,
  or anywhere but the End: it draws nothing, and a normal Hose Pulley gets nothing from the void. Pulleys side by side
  all draw. Goggles show how fast it draws or why it doesn't; Gloam specks rise slowly in a ring round the
  top of the hose while it draws.
  Crafted in a mechanical crafter: a Shulker Shell, a Hose Pulley, a Shulker Shell and a Netherite Ingot, top to
  bottom.
- **Gloam Gullet.** A square pool over 3x3 blocks that sends packages to other Gullets, in any dimension. One item puts all
  nine blocks down; its front faces you. Breaking any block breaks them all.
  A Gloam Bucket or a Gel Cube of Gloam on any of its blocks opens it, for good: it needs no more Gloam and no rotation.
  A redstone signal closes it while it lasts. Broken, the Gloam is lost.
  A click opens its screen, as with a Frogport: the address, the two items it is linked by, the mode (send, receive or
  both), who gets the packages (round robin, random or nearest first, its own dimension first), what waits and what
  arrived. Packages can be taken out of there, and put in to be sent.
  Without items a package goes to a Gullet whose address fits the one on it, with `*` for anything as in Create. Such
  Gullets are open to everyone on a server. Two items make a private link: Gullets with the same two in the same order
  send only to each other, all packages, or only those with its address to one that has an address. They are not on the
  redstone network. The front shows the two items. A Gullet with neither can only send. A package nobody takes waits and
  doesn't hold up the others. One addressed to a player goes to them, if they carry a Gloam Tether with the Gullet's link.
  With a player's address a receiving Gullet is a postbox: `@Name` for one player, `@*` for all. It takes their packages
  from the other Gullets on its link while they are away: offline, a spectator, without a Tether on that link or with 8
  packages floating already. Those for a player who is there but has no floor near them only go there once 8 packages
  wait. They stay there for the player to collect. A player's own postbox comes before a shared one. Gullets without a
  link, with any other address or with none take no packages for players.
  A clipboard copies all settings.
  Packages go in at the top and the sides and come out at the bottom. Only packages go in, no loose items. Belts,
  funnels, hoppers and chutes feed all nine blocks: 9 slots wait to be sent, 9 hold what arrived. Once the first 9 are
  full, belts and hoppers wait, as at any full machine. Nothing pulls packages out. What arrived falls out of the middle
  of the underside, one after the other, as soon as the first block below it, up to 4 down, has room for it: a belt, a
  depot, a chute, a chest or anything else that takes items from above (`GulletOutlet`). A package stays in its slot until
  what is below has taken it; if that is gone by then, it falls into the world. With nothing below, packages stay inside. The open pool of a Gullet that sends also takes packages that fall into it, so players can throw them and
  Weighted Ejectors can aim at it: it catches them in the air, up to 7 ticks before they land. Into a full Gullet they
  don't go, they lie on the pool. It sends a package every 2 seconds, first
  in first out, and two a second while more than one waits. A receiver that is closed, full or not loaded is
  skipped, and when none is left the packages wait in the sender. A Gullet never loads chunks, that is up to the
  players: packages only move between Gullets that are both loaded. Numbers: `ElsewhereConfig.GULLET_*`. Goggles show
  what it does or waits for, also that no receiver is loaded, and nothing while it is just open.
  Whoever holds a Gullet sees a see-through one where it would go (`GulletPreview`). It is red if it doesn't fit, with a box
  round each block that is in the way.
  Its pool is level, 1 px below the rim like an End portal in its frame. Open, the pool turns slowly, and a few specks
  and now and then a streak (`gloam_comet`) circle down into its middle. Nothing rests over the pool. A package that
  falls in alone floats to the middle and soaks up Gloam from the bottom up, as dark as the pool within half a second.
  Then square rings slide down round it (`GloamHoop`) and take it into the pool, which shines (`GloamPassing`). One that
  comes while another is still going in falls straight on, darkens near the pool and goes under where it fell, within
  a second. The underside has the same pool. Of what arrives only rings are seen: on the underside if something below
  takes it, else on both pools. It falls out dark, in a burst of specks (`gloam_shed`). The Gloam drains from it on the
  way down, and the Gullet pulls the specks back up.
  The dark on the package and the light of the pool are shaders (`shaders/core/gloam_package`, `gloam_glow`).
  Crafted in mechanical crafters, two at a time: 12 obsidian, 4 netherite ingots, 4 Eyes of Ender and a nether star.
- **Gloam Siphon.** A Gloam Gullet for liquids, one block: liquid goes into the opening of a sender and comes out of the
  spout of a receiver, in any dimension (package `siphon`).
  - **Opening and linking:** a bucket of Gloam opens it for good, a redstone signal closes it. A click opens its screen: the
    two items, the filter, and round robin or nearest first. Without the items or the filter it does nothing. Siphons and
    Gullets with the same items don't connect.
  - **Sender or receiver:** a new one is a sender. A wrench makes it a receiver and back, its mouth stays where it is.
    A sender's opening is flush with its frame, a receiver's spout sticks out; goggles and the screen say it too.
  - **Copying:** a click on a Siphon with another in hand copies its link, filter and order to that one, which glints and is
    placed as the other end (`SiphonSettings`, `GloamSiphonItem`). It is only for the next one placed; a sneaking click in
    the air clears it. Clipboards copy the same but leave a sender a sender.
  - **Filter:** a bucket or anything else that holds a liquid. Each Siphon is for that one liquid: a sender takes in nothing
    else, and a receiver gets nothing else. One link can still carry several, with Siphons for each. Create's List Filters
    don't go in. It shows on the plates at its sides, and a click there with the bucket sets it as well as the screen does
    (`SiphonFilterSlot`). After a change of the filter, what is already in it still comes out.
  - **Placing:** it only stands or hangs, its mouth is up or down. On or under a block, a receiver's spout points at the
    block and a sender's opening away from it; at the side of one the opening is up and the spout down. Sneaking turns it
    over. Contraptions can't move it.
  - **What goes through:** it holds 4000 mB of one liquid. A sender passes up to 256 mB a tick on, so one pair keeps up with
    a Mechanical Pump at 256 RPM. Several senders to one full receiver get an even share of its room. A receiver pours out
    of its spout into the first block within 4 that takes liquids (`SiphonOutlet`), or a pump pulls it out. Nothing spills
    into the world. Numbers: `ElsewhereConfig.SIPHON_*`.
  - **Chunks:** it never loads any. The liquid waits in the sender while the receivers are full, closed, hold something else,
    don't let it in or aren't loaded (`SiphonDirectory` knows of those); goggles say which.
  - **Look:** the liquid stands behind the glass as high as the Siphon is full, at least a bit over half while some flows
    through, and is darker at the Gloam, whose tongues reach into it (`GloamSiphonRenderer`). No particles.
- **Gloam Tether.** Carry it and Gloam Gullets bring you packages, in any dimension. It holds up to 6 links, the two items
  that also link Gullets: the Gullets with one of them bring you what is addressed to `@YourName`. It works from anywhere
  in the inventory, also several. Crafted from a Netherite Scrap, an Eye of Ender and a Stock Link, top to bottom.
  - **Linking:** click a Gullet with it to add the Gullet's link, or set the two items on its links page. Looked at with
    goggles, a Gullet whose link you carry says "Gloam Tether linked". If it has that link already, all 6 are taken or the
    Gullet has no items, the click opens the Gullet's screen instead.
  - **What comes:** only packages addressed to you. Those for a player who is offline, a spectator or without a Tether on
    that link go to a postbox on the link (see Gloam Gullet). Without one that is loaded and has room they wait in the Gullet, and the others go past
    them until 8 wait: then it takes no more for any player. Nobody gets a message. A Gullet without items has no link
    and brings nothing to players. Nothing else on a link ever reaches a player.
  - **How it comes:** a small, square pool opens on the floor in front of you, as the Gloam Gullet's. The
    package rises out of it, dark and with rings round it, and floats over it. Without a floor within two blocks it
    waits. Right click takes it; after 20 seconds it goes into your inventory by itself, or keeps floating while that
    is full. More packages come out of the same pool, each once the one before is taken. It closes after the last one,
    and waits up to 3 seconds for those still in a Gloam Gullet. It holds 8 packages at most. A package
    stays yours over a logout, a death, a change of dimension and a restart of the server. Numbers:
    `ElsewhereConfig.TETHER_*`.
  - **Order screen:** use the Tether in the air. It shows the stock of every Create stock network that has a packager with
    a Stock Link next to a Gullet on one of the links, all together, and Send to me orders from it. Use adds to the order,
    Attack takes away. What that packager packs, the Gullet takes by itself; other packagers on the network need a belt to
    the Gullet. Of several Gullets at one packager the one that reaches the player takes it, else one with a postbox on
    its link, else any. Items no Gullet can bring are greyed out with the reason (it only receives, is not loaded, is closed by redstone or
    has no Gloam). Networks locked by someone else are left out. The corner says what stops an order and what came of the
    last one.
  - **Loading:** the Tether never loads chunks, that is up to the players. Ordering and delivery work from any distance, but
    only while the Gullet, its packagers and their Stock Links are loaded. If the Gullet isn't, the order screen and the
    stock ticker say so, and packages wait in it until it is loaded again.
  - **Links page:** the button at the top right of the order screen, and back. The items are only copied, you keep yours.
- **Players as address.** Type `@` in one of Create's address fields (stock ticker, redstone requester, factory gauge,
  package filter) and it suggests the players who are online, you first. Tab or a click takes one. In the stock ticker
  the field also says why, when no Gloam Gullet can bring you the order; point at it for a sentence.
- **Cloning Chamber.** One block, like a spawner. Use a syringe with 30 samples on it to set its mob (that empties
  the syringe). Pipe Gloam in from the top (only the top takes it; 2000 mB tank, 250 mB a copy) and turn
  it with a shaft from below (2 SU per RPM). Like a spawner it lets copies out in batches, 3 to 6 at random: a
  batch takes 10 seconds at 256 RPM, longer the slower it turns, and needs its Gloam (750 to 1500 mB) in the tank
  first. The Gloam shows inside at its level, with a stream pouring in from the top while it is piped in. When a batch
  is grown the Gloam bubbles for 2 seconds, puffing green out of the top, then it bursts: Gloam puffs and splashes out
  all round it, a ring of Gloam lands on the ground, and the copies climb out dripping Gloam, within 4 blocks, light or
  dark. As a spawner, it waits while 6 copies of its mob are around and stops letting a batch out once there are 6. A
  redstone signal pauses it: nothing grows or comes out until the signal goes.
  Goggles show its mob, its Gloam, the seconds until the next wave, or what it waits for; a comparator reads its Gloam like a tank's. Broken, it keeps its mob (the Gloam is lost). Hard to make: a mechanical crafter puts it together from 5 framed glass, 2 precision
  mechanisms, a nether star, 2 brass sheets and a brass casing (` GGG  / GPNPG /  BCB `).
- **Gloam copies.** The mob in Gloam: drawn with its own shape in a dark Gloam texture with specks of colour, without its layers
  (armour, held items, wool). Same AI; never babies; they do not breed or trade. Half the drops (from any of their
  loot tables), a quarter of the experience. Hurt, they squish; dead, they splat into Gloam. They are marked with a
  synced data attachment (`create_elsewhere:gloam_copy`), stay copies when they split (slimes, magma cubes) or turn
  into another mob (a zombie drowning, a tadpole growing up), and give no samples.

## Gel Cubes

- **Slime Sheet.** A mechanical press presses a slimeball (any in `#c:slime_balls`) into one.
- **Empty Gel Cube.** A slime skin in a copper frame: copper sheets in a plus, Slime Sheets in the corners, the
  middle empty. Does not stack: a depot under a spout grows only the item it holds, so a stack of empty cubes would
  come out as small ones.
- **Filling.** A spout fills it on a depot or belt with any fluid, a bucket at a time, up to 8 buckets of one fluid
  (another fluid does not go in). On a depot the spout keeps pouring until the cube is full; on a belt it pours once
  as the cube goes by. The filled cube is named after its fluid ("Lava Gel Cube") and shows its size and amount in
  the tooltip (small at 1 bucket, medium up to 4, large up to 8).
- **Emptying.** An item drain takes a bucket each pass. Taking the last bucket pops the skin: the 4 copper sheets
  come back, the Slime Sheets are gone.
- **By hand.** A basin clicked with an Empty Gel Cube fills it with a bucket; clicked with a filled one, it takes a
  bucket. (Create's fluid tanks take clicks in creative only.)
- **Look.** The fluid, in its own texture and colour, inside a see-through slime skin with copper bars on its edges,
  filled as high as the cube is full for its size. It is as big as its size (an empty one is small) and wobbles
  outside the inventory: on a belt, a depot, the ground, in the hand. Create stands it upright on belts and depots,
  as it does buckets.
- **Droneport.** Gloam cubes in its arrived slots (a drone brought them) go into its tank, a bucket every half
  second while it has room; the copper sheets stay in the slot for funnels. So a port far away refuels by drone. Used
  on the port by hand, a cube gives it a bucket, like a Gloam bucket.
- **Cloning Chamber.** A funnel on top puts a Gloam cube in (one at a time; other cubes stay out). The
  chamber fills its tank from it a bucket every half second while there is room. The copper sheets of emptied cubes
  wait inside until a funnel or hopper on a side takes them; while 64 wait, the last bucket of the next cube does
  too. Breaking the chamber drops both.
- How Create sees it: `GelCubeFluidInventory`, put in Create's own list of fluid items (`AllFluidItemInventory`), as
  a bucket is. The fluid is in the `create_elsewhere:gel_contents` component: the fluid, its components (a potion's
  effect) and the buckets.

## Flight times

A flight is a visible takeoff, a timer, and a visible landing, flown at the drone's own pace: a trip is never shorter
than the drone takes to be seen taking off and landing (about 7 s to 9 s). A drone arriving at a port nobody is near still
delivers: the port's chunk is loaded for a moment.

| Trip | Time | Gloam |
|---|---|---|
| Within the Overworld | 2 s + 1 s per 16 blocks, at least the seen takeoff and landing | 25 mB per started 200 blocks |
| Into, out of or within the Nether | 30 s | 500 mB |
| Into, out of or within the End | 40 s | 500 mB |
| Between two other dimensions (mods) | 30 s | 500 mB |
| To a player | as above | as above |

On top of the trip, the stack the drone carries costs 25 mB. Over long distances drones are slower than a train (about
16 blocks a second against a train's 28) but need no track: trains win long hauls, drones win short trips and orders
to yourself.

After delivering, the drone flies home the same way. If it can't deliver, because the player went offline or turned spectator,
or the port is full, closed or gone, it brings the stack back (and tells the player): it waits in
the port again, addressed as before, and the port waits 10 s before sending again. A pickup at another packager costs the Gloam of both legs. Back home, a drone
rests 10 s before it flies again.

The numbers are in `ElsewhereConfig`.

## Replacing the placeholder art

- Blockbench projects of the blocks and the Gloam Drone, with their textures, are in `models/` (see its README).
- Droneport: `models/block/droneport.json` (the casing: floor, four walls with a window each and the rim round the
  open hatch) and `droneport_item.json` (the same, hatch shut), with Create's brass casing and
  `textures/block/droneport_{side,top}.png`; the parts `DroneportRenderer` moves are in `models/block/droneport/`:
  `hatch_left`, `hatch_right` (`droneport_hatch.png`), `pad` (`droneport_pad.png`) and `spring`
  (`droneport_spring.png`). The models and `blockstates/droneport.json` come from `tools/droneport_model.py` (edit it,
  not them), the textures from `tools/droneport_textures.py` (which keeps a repainted one unless `--force`). The
  models face north; the blockstate turns them. The renderer draws the Gloam inside the walls, from the floor (y 2) up to
  the rim (y 14), and the docked drone on the pad.
- Gloam Drone: `textures/item/gloam_drone.png`; the Droneport screen: `textures/gui/droneport.png` (176x214 of a 256x256
  sheet; the slots sit where `DroneportMenu` puts them). Both written by `tools/drone_textures.py`.
- The flying Gloam Drone is the vanilla bee recoloured as the game loads (`GloamDroneTextures`): every vanilla
  bee colour (`textures/palettes/drone_key.png`) becomes the one in `textures/palettes/drone_brass.png`, both from
  `tools/drone_palette.py` (one hue-shifted ramp per part: brass fur, andesite stripes, glass wings), and in
  `drone_gloam.png` (the drone as Gloam, in the Gloam palette), `drone_nether.png` and `drone_end.png` for its other
  coats. Own textures win: `textures/entity/gloam_drone/<vanilla name>.png` (for example `bee_angry.png`), with
  `nether/`, `end/` and `gloam/` folders for the other coats.

- Gloam Syringe: `textures/item/gloam_syringe.png`.
- Slime Sheet: `textures/item/slime_sheet.png` (Create's copper sheet in the Gloam palette). Gel Cube: drawn in code
  (`GelCubeRenderer`, a special item model in `items/gel_cube.json` and `empty_gel_cube.json`): the skin is
  `textures/block/gel_cube_skin.png` (the vanilla slime's face in the Gloam palette, see-through), the 12 bars on its
  edges use the top row of Create's copper casing, the fluid its own still texture. `models/item/gel_cube.json` only
  sets its size on depots, belts and the ground. `tools/gel_textures.py` writes the skin and the Slime Sheet.
- Abyssal Pulley: Create's Hose Pulley models with its textures swapped, in `models/block/abyssal_pulley/` (`block`,
  `item`, and the moving `coil`, `hose`, `hose_half`, `nozzle`, `nozzle_half` that `AbyssalPulleyRenderer` and
  `AbyssalPulleyVisual` draw). Textures: `textures/block/abyssal_pulley.png` (the casing, its copper turned to
  netherite), `abyssal_pulley_coil.png` and `abyssal_pulley_coil_scroll.png` (the wound hose) and `abyssal_hose.png`
  (the hose and its nozzle), netherite with ring lines for an armoured hose. Placeholders from
  `tools/abyssal_textures.py` (keeps repainted ones). The rising specks use the two dark `gloam_bit`
  sprites (not the pink one), at full brightness so they show in the End.
- Gloam Gullet: models and blockstates from `tools/gullet_model.py`, in `models/block/gloam_gullet/` (nine parts, open and
  closed, the slots' plates and the `ripple`). Textures in `textures/block/`: `gloam_gullet.png` (a copy of vanilla's
  netherite block), `gloam_gullet_slot.png`, `gloam_gullet_pool.png` (32 frames of 48x48, over all 3x3 blocks),
  `gloam_gullet_pool_closed.png` and `gloam_gullet_ripple.png`; the specks and streaks are
  `textures/particle/gloam_pull_*.png`. The tool keeps repainted ones. Its screen: `textures/gui/gloam_gullet.png`, a
  placeholder from `tools/gullet_gui.py`, which writes over it.
- Gloam Siphon: models in `models/block/gloam_siphon/`, the blockstate and the textures `textures/block/gloam_siphon*.png`
  (frame, glass, Gloam, end of the spout) from `tools/siphon_model.py`. The sender's opening is Create's pipe texture. What
  is behind the glass is 11.4 px wide, the face of the Gloam 7 px high: the liquid is drawn from there up to the frame.
  Its screen: `textures/gui/gloam_siphon.png`, from
  `tools/siphon_gui.py`, with the buttons of the Gullet's.
- Cloning Chamber: `textures/block/cloning_chamber.png` (a cut-out cage; the model is a plain cube for now). Gloam
  copies: `textures/entity/gloam_copy.png`, a 6x6 tile repeated over a texture the size of each mob's own, so a Gloam
  pixel is a pixel of the mob (dark, nearly opaque). Placeholders from
  `tools/cloning_textures.py`, which keeps repainted ones. Gloam: `textures/block/gloam_still.png`
  (38 frames of 16x16) and `gloam_flow.png` (32 frames of 32x32), 6 ticks a frame and interpolated, each with variants
  `_1.png` to `_7.png` that differ only in their specks. Neighbouring blocks in the world show different ones
  (`GloamFluidRenderHandler`), tanks and machines only the first. They are
  placeholders from vanilla's lava in `palettes/gloam.gpl`, written by `tools/gloam_textures.py` (keeps repainted ones). Bucket:
  `textures/item/gloam_bucket.png`, vanilla's lava bucket with Gloam in it, by the same tool.
- Palette for painting (GIMP `.gpl`, Aseprite loads it): `palettes/gloam.gpl` for Gloam (vanilla slimes keep their
  colours).
- Gloam Tether, written by `tools/gloam_tether_textures.py` (keeps repainted ones): `textures/item/gloam_tether.png`
  (vanilla's recovery compass in the Gloam palette), the order screen, `textures/gui/gloam_tether.png`, and the links page,
  `gloam_tether_links.png`, both drawn like the Gloam Gullet's screen. The sprites are listed at the top of the tool.
  The player's pool shows the middle of the Gloam Gullet's pool, `textures/block/gloam_gullet_pool.png`.
- Creative tab banners: `textures/gui/creative_banner_drones.png` and `creative_banner_gloam.png`, both in the Gloam
  palette, 162x18 (the width
  of the 9 item slots, a row high). Keep the left third calm, the title goes there. Their border, a slot-like bevel
  as Aeronautics' banners have, is painted in. Placeholders from `tools/banner_texture.py` (which keeps a repainted
  one). The titles are drawn over them by `CreativeBanner`, "Droneworks" in brass and "Elsewhere" in Gloam's violet
  (`create_elsewhere.creative_banner.*` in `en_us.json`).
- `tools/placeholder_textures.py` writes the current placeholder textures (the Gloam splat, stain and speck particles,
  in the Gloam palette, among them).

## Development

```bash
bash gradlew build                                   # jar in build/libs
bash gradlew runClient                               # play, with JEI (-Pno_jei: without)
bash gradlew runClientGameTest -PhiddenTests         # scripted test + screenshots (build/run/clientGameTest/screenshots)
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=GloamGullet,GelCube   # only the tests whose names contain these
bash gradlew runClientGameTest -PhiddenTests -PrealClock   # drones rest and cross dimensions at real speed (fast by default)
bash gradlew runClientGameTest -PhiddenTests -PponderSchematics -PonlyTest=PonderSchematics   # rebuild the Ponder schematics
python3 -I tools/block_preview.py out.png create_elsewhere:droneport create:mechanical_press   # draw blocks, no game
python3 -I tools/block_preview.py out.mp4 'create:block/cogwheel/shaftless@spin:y'      # a part moving
python3 -I tools/entity_preview.py out.png minecraft:bee minecraft:zombie            # draw entities, no game
python3 -I tools/entity_preview.py out.mp4 minecraft:zombie --walk 0.8               # walking
python3 -I tools/block_preview.py out.png create_elsewhere:droneport --views all            # every side, top and bottom
python3 -I tools/entity_preview.py out.mp4 minecraft:bee --turntable                  # the camera goes round it
python3 -I tools/entity_preview.py out.mp4 'minecraft:bee@sway:z:14+item:create:cardboard_package_12x12@move:0,-5,0+fx:create_elsewhere:gloam_bit'
                                                                    # a scene: entity, item and particles
python3 -I tools/drone_palette.py --preview out.png      # the vanilla bee, and the Gloam Drone in each coat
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
the item is listed in `client/ElsewhereTooltips.java`. `TooltipClientGameTest` checks every one has a summary and no
line is too wide.

The Ponder scenes are in `src/client/.../client/ponder`, their schematics in `assets/create_elsewhere/ponder`.
`PonderSchematicsClientGameTest` builds each schematic in a test world and saves it there (only with
`-PponderSchematics`); change a layout there, not by hand. `PonderClientGameTest` plays every scene, checks that
its texts are in `en_us.json` (if not, it writes the expected entries to `build/run/clientGameTest/ponder_lang.json`
and fails) and takes screenshots every 5 seconds.
