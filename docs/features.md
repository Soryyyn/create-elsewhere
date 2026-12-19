# Create: Elsewhere

A Create addon for Fabric 26.3 (Create Fly) around **Gloam**, a dark matter from the void under the End. **Gloam Gullets**
send packages to any dimension and to players, **Cloning Chambers** grow copies of mobs, **Unmakers** take
items apart, and the End has three more biomes: **the Ruins**, **the Spires** and **the Steps**.

All Rights Reserved. The models and textures in here are placeholders.

## How it works

- **Ponder.** The Gloam Gullet has six scenes: opening one and sending by address, feeding one, packages
  falling out, into another dimension, who gets the next package, and a private link. The Abyssal Pulley has one: its
  hose goes down past a block in the way, then it draws Gloam and a pump pulls it out. The Cloning
  Chamber has three: taking samples (also on the Sampling Syringe), growing copies, and keeping it running. The
  Gloam Tether, the Gloam Siphon and the Unmaker have none for now. The Gloam Gullet and Gloam Tether are in Create's High Logistics tag, the Abyssal
  Pulley and the Cloning Chamber in its Fluids tag. Ponder text and goggle tooltips colour "Gloam", "Gloam Gullet", "Gloam Tether" and "Gloam Siphon" like the fluid, in the palette's
  lightest violet (6A48C4; the fluid's own are too dark to read). Our Ponder texts mark what matters (`PaletteWords`):
  `_what to do or know_` is orange and italic, `*a block or item to use*` cyan, `!what stops it!` red and italic.
- **Advancements.** A tab of our own (`data/create_elsewhere/advancement`) that comes with entering the End and leads from
  the three biomes to the machines: Ruins, fallen well, Upwell; Spires, Gloamthorn, Gloam, and from there the Abyssal Pulley,
  cloning, Coagulated Gloam and what is made of it; Steps, Cairnlight, Unmaker. A biome's comes with being there, the others
  with having the item. Each text says in a sentence what to do.
- **JEI.** With JEI installed, two pages of our own. Unmaking: one for each item an Unmaker takes apart, with its parts.
  Cloning: one a mob, with the syringe full of its samples, 250 mB of
  Gloam a copy, the chamber, and the mob drawn in Gloam; a spawn egg's recipes lead to its page. The JEI
  test runs only with JEI: `bash gradlew runClientGameTest -PhiddenTests -Pwith_jei -PonlyTest=Jei`.
- **Creative tab.** Only the mod's own items, in the order you use them, under the Elsewhere banner. The row under the
  banner is left empty, and the items start on the row after it. The tab's icon is the Gloam Gullet.
- **On a schedule.** Create's Redstone Requester sends a fixed order to an address on each redstone pulse. Address
  it to a Gloam Gullet (or `@PlayerName`) and put a Pulse Timer in front of it: deliveries on a schedule, no extra block.

## Cloning

Create has no way to make spawners; this grows mobs the way a lab clones them, from samples.

- **Sampling Syringe.** Use it on a mob to take a sample: once per mob, one kind of mob per syringe, 30 at most. The
  poke deals 0.5 damage (its own damage type, `create_elsewhere:sampling_syringe`, no knockback: "was poked to death
  by"), so neutral mobs take offence. It has a sound of its own, at three pitches, and so has emptying the syringe (`ElsewhereSounds`). The liquid in it rises as it fills (its texture changes at 8, 15, 23 and 30
  samples), its bar too, a full one glints, and it says why it refuses (a copy, so also a mob sampled before, another kind, full).
  A sampled mob turns into a Gloam copy on the spot, the same as a grown one (see Gloam copies), Coagulated Gloam
  included.
  Bosses (the Ender Dragon, the Wither and the Warden, tag `create_elsewhere:unclonable`) give no samples. Villagers
  give one instead of opening their trades. Crafted on a
  diagonal: copper nugget top right, glass bottle in the middle, copper sheet bottom left.
- **Gloam.** A dark-matter fluid from the End, almost black and violet, with specks of colour that slowly come and go in it.
  It comes from the void under the End, drop by drop off Gloamthorns or through an Abyssal Pulley; a mixer only gives part
  of it back (see Coagulated Gloam). It falls upward, in every
  dimension (a bucket empties in the Nether too): poured out it rises, spreads out under a ceiling and pools against it
  up to the roof's edge. Under open sky (nothing solid above it, up to the top of the world) it flows up the same way,
  0.8 blocks a second, but each block of it, source or flowing, is gone 4 seconds after it appeared: a short column that
  climbs to the top of the world, each block leaving a few rising specks. Now and then a speck rises into the
  underside of a pool under a roof. About every 10 seconds a pool of 5x5 drips: a drop stretches out of its underside,
  snaps off and floats back up. About once a minute an arc leaves it, curves through the air below and dives back in
  nearby, like a solar flare. Both with a quiet sound; bigger pools do it more often. Under water it can't rise and is gone after the 4 seconds.
  Entities go through it as through air: no swimming, drowning or drifting, it doesn't put out fire, and you see
  clearly inside it. Water and lava next to it still fall. Contained it floats too: a Fluid Tank's Gloam hangs from the
  lid and grows down (multi-block tanks too), a Spout shows it at the top, and so does the Cloning
  Chamber. In pipes nothing changes.
- **Gloamthorn.** A pointed stone that only grows on the spires of the Spires: no recipe, it breaks with a pickaxe and
  stands on any solid block. In the End it sweats Gloam: about every 68 seconds a drop of 10 mB swells on its tip, lets
  go and rises into the first block within 8 above that takes liquids, like a Fluid Tank, a Basin or the opening of a
  Gloam Siphon (`GloamthornBlock`, `LiquidOutlet`, `ElsewhereConfig.GLOAMTHORN_*`). A block in the way stops the drop.
  With nothing above, it is lost. Some 35 of them give as much as an Abyssal Pulley at 256 RPM. Falling onto one hurts as
  on pointed dripstone.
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
  nine blocks down, the targeted one in the middle; its front faces you. Breaking any block breaks them all.
  A Bucket of Gloam on any of its blocks opens it, for good: it needs no more Gloam and no rotation. It opens with one of
  three sounds at random and closes with one at three pitches (`ElsewhereSounds`); a Gloam Siphon plays the same ones, higher.
  A package landing, sent (as it sinks in) or received each has a quiet sound of its own; dropping out underneath has none.
  A redstone signal closes it while it lasts. Broken, the Gloam is lost. Printed from a schematic, it is closed and has none.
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
  Crafted in mechanical crafters, two at a time: 8 obsidian, 4 Coagulated Gloam, 4 netherite ingots, 4 Eyes of Ender and
  a nether star (` OCO  / OIEIO / CENEC / OIEIO /  OCO `).
- **Gloam Siphon.** A Gloam Gullet for liquids, one block: liquid goes into the opening of a sender and comes out of the
  spout of a receiver, in any dimension (package `siphon`).
  - **Opening and linking:** a Bucket of Gloam opens it for good, a redstone signal closes it. A click opens its screen: the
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
  - **Placing:** it only stands or hangs, its mouth is up or down. It points at the player, as with other
    directional blocks: up for one who looks down, down for one who looks up. Sneaking turns it over. Contraptions can't
    move it.
  - **What goes through:** it holds 4000 mB of one liquid. A sender passes up to 256 mB a tick on, so one pair keeps up with
    a Mechanical Pump at 256 RPM. Several senders to one full receiver get an even share of its room. A receiver pours out
    of its spout into the first block within 4 that takes liquids (`LiquidOutlet`), or a pump pulls it out. Nothing spills
    into the world. Numbers: `ElsewhereConfig.SIPHON_*`.
  - **Chunks:** it never loads any. The liquid waits in the sender while the receivers are full, closed, hold something else,
    don't let it in or aren't loaded (`SiphonDirectory` knows of those); goggles say which.
  - **Look:** the liquid stands behind the glass as high as the Siphon is full, at least a bit over half while some flows
    through, and is darker at the Gloam, whose tongues reach into it (`GloamSiphonRenderer`). No particles.
  - **Recipe:** in mechanical crafters, two at a time: the Gullet's, with a Mechanical Pump, 2 Fluid Tanks and a Fluid Pipe
    in place of the Eyes of Ender (` OCO  / OIPIO / CTNTC / OIFIO /  OCO `).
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
    and waits up to 3 seconds for those still in a Gloam Gullet. Opening and closing each have a sound of their own, and
    a package rising out plays the Gullet's receiving sound (`ElsewhereSounds`). Taking one plays the closing sound,
    higher, and adding a Gullet's link the opening one. While a package waits to be taken the pool hums, a quiet
    loop (`TetherPoolSound`). It holds 8 packages at most. A package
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
  the syringe). Pipe Gloam in from the top (only the top takes it, and shows the opening of a pipe; 2000 mB tank, 250 mB a copy); it
  needs no rotation. Like a spawner it lets copies out in batches, 3 to 6 at random: a batch takes 10 seconds
  (`ElsewhereConfig.CHAMBER_BATCH_TICKS`) and needs its Gloam (750 to 1500 mB) in the tank first. The Gloam shows inside
  at its level, hanging from the top, and grows down as it is piped in. When a batch
  is grown the Gloam bubbles for 2 seconds, puffing violet out of the top, then it bursts, each with a sound of its own (`ElsewhereSounds`): Gloam puffs and splashes out
  all round it, a ring of Gloam lands on the ground, and the copies climb out dripping Gloam, within 4 blocks, light or
  dark. As a spawner, it waits while 6 copies of its mob are around and stops letting a batch out once there are 6. A
  redstone signal pauses it: nothing grows or comes out until the signal goes.
  Goggles show its mob, its Gloam, the seconds until the next wave, or what it waits for; a comparator reads its Gloam like a tank's. Broken, it keeps its mob (the Gloam is lost). Hard to make: a mechanical crafter puts it together from 5 framed glass, 2 precision
  mechanisms, a nether star, 2 brass sheets and a brass casing (` GGG  / GPNPG /  BCB `).
- **Gloam copies.** What a Cloning Chamber grows, and what a sampled mob turns into. The mob in Gloam: drawn with its own shape in a dark Gloam texture with specks of colour, without its layers
  (armour, held items, wool). Same AI; a Chamber never grows babies; they do not breed or trade. Half the drops (from any of their
  loot tables), a quarter of the experience. Hurt, they squish; dead, they splat into Gloam. They are marked with a
  synced data attachment (`create_elsewhere:gloam_copy`), stay copies when they split (slimes, magma cubes) or turn
  into another mob (a zombie drowning, a tadpole growing up), and give no samples.
- **Coagulated Gloam.** A copy a Cloning Chamber grew, or a sampled mob, has a 50% chance to leave one with its loot when it dies: 70%,
  85% and 100% with Looting I, II and III (loot table `entities/coagulated_gloam`, which is not halved), unless it is a baby, the game rule for mob drops
  is off or it blows itself up, like a creeper (a second attachment, `create_elsewhere:coagulates`). The pieces a slime or magma cube splits
  into leave none: one big slime could give back more Gloam than it cost. A mixer turns 4, a Nugget of Experience and 250 mB of water into
  200 mB of Gloam, so a copy of 250 mB gives back 25 on average, or 50 with Looting III. Gloam Gullets and Blocks of
  Gloam are crafted with it. Its rarity is uncommon (a yellow name), like the Heart of the Sea.

## The Unmaker

A machine with an Upwell in it that takes items apart into what they were crafted from (`UnmakerBlockEntity`,
`ElsewhereConfig.UNMAKER_*`).

- **In.** It pulls what it can take apart off a belt or a depot under it. What has no room yet waits on the belt, the rest
  passes by. Belts, funnels, hoppers, chutes and Upwells feed it from any side but the top, and so does a click with the
  item. A click with an empty hand takes out what waits. It holds one stack. Clients know what comes apart
  (`Unmaking.Known`), so that a click does the same on both sides.
- **Runs on** rotation, through two of its sides (8x RPM stress), and 50 mB of Gloam an item, piped into the other two or
  poured in with a bucket. It holds 2000 mB. An item takes 1 second at 256 RPM, 4 at 64 RPM.
- **Out.** The item floats in the machine, comes apart, and its parts circle it and rise through the opening on top: into
  the block above if that takes items from below, else up into the world. If the block above has no room or doesn't take
  them, the machine waits, and nothing gets lost. A chute with a fan or a funnel on top pulls them out (`UnmakerParts`).
- **What it takes apart** (`Unmaking`). Items that exactly one recipe of any kind makes, one at a time, by crafting by hand
  or in Mechanical Crafters. So crafting can't make anything out of nothing, and ingots, planks or sticks stay whole. What
  was bought or found comes apart too: diamond gear from villagers and End cities gives diamonds. Of what an
  ingredient allows it gives the first, Oak Planks for any planks. What crafting gives back, like the buckets of a cake,
  is not part of it.
- **Damage.** Each part is gone with the chance of the damage: a sword with a quarter of its durability left gives a
  quarter of its parts on average. Enchantments and names are lost. An item with anything else on it, like a Shulker Box
  with something in it, stays whole.
- **Goggles** show its Gloam and what stops it. Its recipe: an Upwell, 4 Cairnlights, 2 Shafts, a Fluid Tank and a Chiseled
  Fallstone.

## Block of Gloam

A block that looks solid, and everything flies through it and keeps its speed: for lanes, launch columns and trampolines.

- **Inside.** No gravity, no drag, no steering: what enters keeps its speed and direction until it is out again, and
  what is slower than a walk (0.2 blocks a tick, `ElsewhereConfig.GLOAM_BLOCK_MIN_SPEED`) is brought up to that. What
  stands still, like a player the block is placed on, is pushed out the shortest way that nothing solid is in. Off a
  solid block it bounces and loses no speed, so between two walls it goes to and fro for good. A sneaking player is
  pushed out the shortest way, or holds still when walled in, to mine their way out.
- **Reach.** Whoever's eyes are inside looks and reaches through all Gloam: they break, use and hit what is behind it,
  but can't break Gloam itself. They place blocks where there is room; Gloam isn't replaced. From outside it breaks as
  any block.
- **What changes the speed.** Whatever acts from outside, for good: fans, hits, explosions.
- **Falls** start anew: through any Gloam no fall hurts, and a pit of it on the ground throws you back up.
- **Who.** Players, mobs, items, packages, projectiles, TNT, falling blocks, boats, and minecarts off their rails. What a
  Weighted Ejector throws is let go of its arc there. Not contraptions, minecarts on rails, fishing hooks, players who
  fly in creative, spectators, or riders: they go with what they ride.
- **Looks.** Opaque, but light goes through and it darkens no corners; touching blocks have no faces between them. From
  inside one sees out, in the dark, up to 48 blocks far and no sky (`GloamView`), and specks hang still (`gloam_mote`).
- **Handling.** Breaks fast with anything. Mobs walk neither through nor over it, liquids don't flow into it, nothing
  can be attached to it, pistons and contraptions move it. On a moving contraption it does nothing.
- **How.** `GloamDrift` wraps the tick of every entity where it is simulated, for players on their own client. Their
  moves are replaced by the speed they hold, and what changes it between two ticks counts.
- Pressed in a basin, without heat: 4 Coagulated Gloam and a magma cream give 4.

## The End biomes

Three biomes of the End's outer islands. They have the End's own sky and its chorus plants. Each has a stone and a turf in
colours that vanilla has no stairs, slabs or walls of, and two brighter colours for what grows there.

| | Stone | Turf | Glows | Petals | Landmark |
|---|---|---|---|---|---|
| The Ruins | Fallstone, ink blue | Flickerturf, teal | pink | apricot | ruins that fall up |
| The Spires | Spirestone, plum | Duskturf, periwinkle | amber | rose | leaning spikes with Gloamthorns on them, and glowing drops over their tips |
| The Steps | Stepstone, pistachio | Deepturf, forest green | coral | lilac | hills of stone columns, some afloat over a light |

- **Where.** Each has about a seventh of the outer islands, from their middle to their edge, never the main island. Within
  a region of some 640 blocks there is only one of the three (`EndBiomes`). `/locate biome create_elsewhere:the_ruins`,
  `the_spires` and `the_steps` find them. End cities don't generate in them.
- **Ground.** Turf, 2 to 5 blocks of the biome's stone under it, then End stone (`TurfFeature`). On the turf grow meadows
  of grass and beds of petals with bells among them (`GrassFeature`).
- **Blossoms.** Trees with a trunk of stone and a crown of leaves with lights in it (`BlossomFeature`). In the Ruins the top
  of the crown comes apart and rises, in the Spires it ends in a point, in the Steps it is flat, with a smaller one on a
  branch.
- **Motes.** Specks of light rise off blossoms and bells.
- **Cairn.** A creature of the Steps: four stones on top of each other, the upper ones afloat over a light (`Cairn`,
  `CairnModel`). Looked at straight, up to 32 blocks away, it settles into a heap and keeps still for as long and 1.5
  seconds more (`ElsewhereConfig.CAIRN_*`). Else it wanders. Hit, it runs for 5 seconds, looked at or not. It attacks
  nobody and a fall does it no harm. They come and go like bats do in caves, and count as ambient mobs.
- **Cairnlight.** 0 to 2 from a Cairn, more with Looting, and up to 2 Stepstone. The Sampling Syringe and the Cloning
  Chamber work on Cairns like on any mob, so a copy leaves half.
- **Small ruins.** In the Ruins, a broken wall or a row of broken pillars, in one of 4 chunks.
- **Fallen well.** In the Ruins, a round tower with an Upwell at its bottom, one in 8x8 chunks at most, and only where all
  of it fits in the biome. The current goes up to a floating island with a chest.
  `/locate structure create_elsewhere:fallen_well` finds it.
- **Falling up.** A ruin is drawn whole, then its top is broken into a few big pieces that hang higher the further up they
  were (`Blueprint`).
- **Loot.** The chest holds Coagulated Gloam, Create parts like cogwheels, Electron Tubes and now and then a Precision
  Mechanism.
- **Gateways.** An End gateway into one of the biomes leads to the ground, not onto something that stands on it or hangs
  over it (`EndGatewayGroundMixin`).

Their blocks:

- **Fallstone, Spirestone and Stepstone.** Bricks, Pillar and the Chiseled stone are made from each by hand or in a
  stonecutter, Cracked Bricks in a furnace. The plain stone and its bricks have stairs, slabs and walls.
- **Turf and grass.** Turf drops its stone without Silk Touch. Grass only drops with shears. Chorus plants grow on turf.
- **Bells and petals.** Flickerbell, Duskbell and Deepbell are flowers that glow. Flickerpetals, Duskpetals and Deeppetals
  lie on the ground, up to four on a block, like Pink Petals.
- **Leaves.** Flickerleaves, Duskleaves and Deepleaves drop with shears or Silk Touch, else now and then a bell. Those of a
  grown tree don't decay.
- **Blooms.** Flickerbloom, Duskbloom and Deepbloom are the lights in the blossoms, a full block. 4 bells make one.
- **Upwell.** A current stands on it, 48 blocks high or up to the first block in its way (`ElsewhereConfig`). It carries
  players, mobs and items up and floats them at its top. Who sneaks sinks, and nothing takes fall damage in it. Items that
  reach the top, packages too, go into the block there, if it takes items from below, like a chest, a Gloam Gullet or an
  Unmaker (`ItemOutlet`). The first
  one has to be found in a fallen well and can be taken with a pickaxe. With 4 Cairnlights and 4 Chiseled Fallstone, one
  Upwell makes two.
- **Gloamthorn.** Stands on the spires, 1 to a few on each (`SpireFeature`). See Cloning for what it does.
- **Filled by a Spout, with Gloam.** 10 mB turn End stone into Fallstone, a Dripstone Block into Spirestone and Basalt into
  Stepstone. 25 mB turn each stone into its turf.

## Replacing the placeholder art

- The End biomes: the textures in `textures/block/`, the Cairn's (`textures/entity/cairn.png`, 64x64, and `cairn_glow.png`,
  the part that glows), the Cairnlight's and the spawn egg's come from `tools/end_textures.py`, which lists them at its top and keeps
  repainted ones. Models, blockstates, recipes and loot tables come from `tools/end_data.py`, which writes over them.
  The Upwell's current is a shader in `src/client/resources/assets/create_elsewhere/shaders/`. Palette:
  `palettes/end.gpl`. The Cairn's sounds are vanilla's basalt and amethyst at other pitches (`sounds.json`).

- Blockbench projects of the blocks, with their textures, are in `models/` (see its README).
- Sampling Syringe: `textures/item/sampling_syringe.png` when full; `_empty`, `_25`, `_50` and `_75` are placeholders
  drained from it by `tools/syringe_textures.py`, which keeps repainted ones. `SyringeFill` picks one by its samples.
- Abyssal Pulley: Create's Hose Pulley models with its textures swapped, in `models/block/abyssal_pulley/` (`block`,
  `item`, and the moving `coil`, `hose`, `hose_half`, `nozzle`, `nozzle_half` that `AbyssalPulleyRenderer` and
  `AbyssalPulleyVisual` draw). Textures: `textures/block/abyssal_pulley.png` (the casing, its copper turned to
  netherite), `abyssal_pulley_coil.png` and `abyssal_pulley_coil_scroll.png` (the wound hose) and `abyssal_hose.png`
  (the hose and its nozzle), netherite with ring lines for an armoured hose. Placeholders from
  `tools/abyssal_textures.py` (keeps repainted ones). The rising specks use the two violet `gloam_bit`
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
- Unmaker: models in `models/block/unmaker/`, the blockstate and the textures `textures/block/unmaker*.png` (frame, claws,
  the light round the opening) from `tools/unmaker_model.py`, which keeps repainted textures. `UnmakerRenderer` draws the
  Gloam in its base and the item.
- Cloning Chamber: `models/block/cloning_chamber.json` and its one texture, `textures/block/cloning_chamber.png`
  (64x64), from `models/blocks/cloning_chamber/`. A dark frame with glass on the sides and underneath, and the opening of
  a pipe on top. The game draws the Gloam in it, 12 px wide, from y 15 down to 1. Gloam
  copies: `textures/entity/gloam_copy.png`, a 6x6 tile repeated over a texture the size of each mob's own, so a Gloam
  pixel is a pixel of the mob (dark, nearly opaque). A placeholder from
  `tools/cloning_textures.py`, which keeps a repainted one. Gloam: `textures/block/gloam_still.png`
  (38 frames of 16x16) and `gloam_flow.png` (32 frames of 32x32), 6 ticks a frame and interpolated, each with variants
  `_1.png` to `_7.png` that differ only in their specks. Neighbouring blocks in the world show different ones
  (`GloamFluidRenderHandler`), tanks and machines only the first. They are
  placeholders from vanilla's lava in `palettes/gloam.gpl`, written by `tools/gloam_textures.py` (keeps repainted ones). Bucket:
  `textures/item/bucket_of_gloam.png`, vanilla's lava bucket with Gloam in it, by the same tool. Coagulated Gloam:
  `textures/item/coagulated_gloam.png`, a lumpy clot with one glowing edge in the Gloam palette, by the same tool.
- Block of Gloam: `textures/block/gloam_block.png`, 40 frames of 16x16, 6 ticks a frame and interpolated. A placeholder
  from `tools/gloam_textures.py` (keeps a repainted one): a still frame of the fluid, darker, with specks that come and go
  like stars. The blockstate turns it 8 ways at random. The specks inside use the Gullet's `gloam_pull` sprites.
- Palette for painting (GIMP `.gpl`, Aseprite loads it): `palettes/gloam.gpl` for Gloam (vanilla slimes keep their
  colours).
- Gloam Tether, written by `tools/gloam_tether_textures.py` (keeps repainted ones): `textures/item/gloam_tether.png`
  (vanilla's recovery compass in the Gloam palette), the order screen, `textures/gui/gloam_tether.png`, and the links page,
  `gloam_tether_links.png`, both drawn like the Gloam Gullet's screen. The sprites are listed at the top of the tool.
  The player's pool shows the middle of the Gloam Gullet's pool, `textures/block/gloam_gullet_pool.png`.
- Creative tab banner: `textures/gui/creative_banner_gloam.png`, in the Gloam palette, 162x18 (the width of the 9 item
  slots, a row high). Keep the left third calm, the title goes there. Its border, a slot-like bevel as Aeronautics'
  banners have, is painted in. A placeholder from `tools/banner_texture.py` (which keeps a repainted one). The title is
  drawn over it by `CreativeBanner`, in Gloam's violet, lit pink from above (`create_elsewhere.creative_banner.gloam` in
  `en_us.json`).
- `tools/placeholder_textures.py` writes the Gloam speck particles (`gloam_bit`), in the Gloam palette.

## Development

```bash
bash gradlew build                                   # jar in build/libs
bash gradlew runClient                               # play, with JEI (-Pno_jei: without)
bash gradlew runClientGameTest -PhiddenTests         # scripted test + screenshots (build/run/clientGameTest/screenshots)
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=GloamGullet,Cloning   # only the tests whose names contain these
bash gradlew runClientGameTest -PhiddenTests -PponderSchematics -PonlyTest=PonderSchematics   # rebuild the Ponder schematics
python3 -I tools/block_preview.py out.png create_elsewhere:cloning_chamber create:mechanical_press   # draw blocks, no game
python3 -I tools/block_preview.py out.mp4 'create:block/cogwheel/shaftless@spin:y'      # a part moving
python3 -I tools/entity_preview.py out.png minecraft:bee minecraft:zombie            # draw entities, no game
python3 -I tools/entity_preview.py out.mp4 minecraft:zombie --walk 0.8               # walking
python3 -I tools/block_preview.py out.png create_elsewhere:cloning_chamber --views all            # every side, top and bottom
python3 -I tools/entity_preview.py out.mp4 minecraft:bee --turntable                  # the camera goes round it
python3 -I tools/entity_preview.py out.mp4 'minecraft:bee@sway:z:14+item:create:cardboard_package_12x12@move:0,-5,0+fx:create_elsewhere:gloam_rise'
                                                                    # a scene: entity, item and particles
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
