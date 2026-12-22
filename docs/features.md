# Create: Elsewhere

A Create addon for Fabric 26.3 (Create Fly) around **Unstable Matter**, a dark matter from the void under the End. **Cloning Chambers** grow copies of mobs from it.

All Rights Reserved. The models and textures in here are placeholders.

## How it works

- **Ponder.** The Cloning
  Chamber has three: taking samples (also on the Sampling Syringe), growing copies, and keeping it running. The pressure blocks have one each (`PressureScenes`): filling a
  Void Lung on a rope pulley, a pump squeezing lungs through pipes (on the pipe and the pump), storing in a receiver (and two stacked into one tank),
  the engine and its strength, the condenser, and growing crystals in a Crystallization Chamber; the engine scene shows on the lung
  and the receiver too. The engine is in Create's Kinetic Sources tag, the pump in Kinetic Appliances, the pipe, pump
  and receiver in Fluids. The Cloning Chamber is in its Fluids tag. Ponder text and goggle tooltips colour "Unstable Matter" like the fluid, in the palette's
  lightest violet (6A48C4; the fluid's own are too dark to read). Our Ponder texts mark what matters (`PaletteWords`):
  `_what to do or know_` is orange and italic, `*a block or item to use*` cyan, `!what stops it!` red and italic.
- **JEI.** With JEI installed, a page of our own. Cloning: one a mob, with the syringe full of its samples, 250 mB of
  Unstable Matter a copy, the chamber, and the mob drawn in Unstable Matter; a spawn egg's recipes lead to its page. The JEI
  test runs only with JEI: `bash gradlew runClientGameTest -PhiddenTests -Pwith_jei -PonlyTest=Jei`.
- **Creative tab.** Only the mod's own items, in the order you use them, under the Elsewhere banner. The row under the
  banner is left empty, and the items start on the row after it. The tab's icon is the Bucket of Unstable Matter.

## Cloning

Create has no way to make spawners; this grows mobs the way a lab clones them, from samples.

- **Sampling Syringe.** Use it on a mob to take a sample: once per mob, one kind of mob per syringe, 30 at most. The
  poke deals 0.5 damage (its own damage type, `create_elsewhere:sampling_syringe`, no knockback: "was poked to death
  by"), so neutral mobs take offence. It has a sound of its own, at three pitches, and so has emptying the syringe (`ElsewhereSounds`). The liquid in it rises as it fills (its texture changes at 8, 15, 23 and 30
  samples), its atm too, a full one glints, and it says why it refuses (a copy, so also a mob sampled before, another kind, full).
  A sampled mob turns into an unstable copy on the spot, the same as a grown one (see unstable copies), Stabilized Matter
  included.
  Bosses (the Ender Dragon, the Wither and the Warden, tag `create_elsewhere:unclonable`) give no samples. Villagers
  give one instead of opening their trades. Crafted on a
  diagonal: copper nugget top right, glass bottle in the middle, copper sheet bottom left.
- **Unstable Matter.** A dark-matter fluid from the End, almost black and violet, with specks of colour that slowly come and go in it.
  A Bell Jar makes it, from ender pearls at -10 atm (see Negative pressure); a mixer turns Stabilized Matter back into some of
  it (see Stabilized Matter). It falls upward, in every
  dimension (a bucket empties in the Nether too): poured out it rises, spreads out under a ceiling and pools against it
  up to the roof's edge. Under open sky (nothing solid above it, up to the top of the world) it flows up the same way,
  0.8 blocks a second, but each block of it, source or flowing, is gone 4 seconds after it appeared: a short column that
  climbs to the top of the world, each block leaving a few rising specks. Now and then a speck rises into the
  underside of a pool under a roof. About every 10 seconds a pool of 5x5 drips: a drop stretches out of its underside,
  snaps off and floats back up. About once a minute an arc leaves it, curves through the air below and dives back in
  nearby, like a solar flare. Both with a quiet sound; bigger pools do it more often. Under water it can't rise and is gone after the 4 seconds.
  Entities go through it as through air: no swimming, drowning or drifting, it doesn't put out fire, and you see
  clearly inside it. Water and lava next to it still fall. Contained it floats too: a Fluid Tank's Unstable Matter hangs from the
  lid and grows down (multi-block tanks too), a Spout shows it at the top, and so does the Cloning
  Chamber. In pipes nothing changes.
- **Cloning Chamber.** One block, like a spawner. Use a syringe with 30 samples on it to set its mob (that empties
  the syringe). Pipe Unstable Matter in from the top (only the top takes it, and shows the opening of a pipe; 2000 mB tank, 250 mB a copy); it
  needs no rotation. Like a spawner it lets copies out in batches, 3 to 6 at random: a batch takes 10 seconds
  (`ElsewhereConfig.CHAMBER_BATCH_TICKS`) and needs its Unstable Matter (750 to 1500 mB) in the tank first. The Unstable Matter shows inside
  at its level, hanging from the top, and grows down as it is piped in. When a batch
  is grown the Unstable Matter bubbles for 2 seconds, puffing violet out of the top, then it bursts, each with a sound of its own (`ElsewhereSounds`): Unstable Matter puffs and splashes out
  all round it, a ring of Unstable Matter lands on the ground, and the copies climb out dripping Unstable Matter, within 4 blocks, light or
  dark. As a spawner, it waits while 6 copies of its mob are around and stops letting a batch out once there are 6. A
  redstone signal pauses it: nothing grows or comes out until the signal goes.
  Goggles show its mob, its Unstable Matter, the seconds until the next wave, or what it waits for; a comparator reads its Unstable Matter like a tank's. Broken, it keeps its mob (the Unstable Matter is lost). Hard to make: a mechanical crafter puts it together from 5 framed glass, 2 precision
  mechanisms, a nether star, 2 brass sheets and a brass casing (` GGG  / GPNPG /  BCB `).
- **Unstable copies.** What a Cloning Chamber grows, and what a sampled mob turns into. The mob in Unstable Matter: drawn with its own shape in a dark Unstable Matter texture with specks of colour, without its layers
  (armour, held items, wool). Same AI; a Chamber never grows babies; they do not breed or trade. Half the drops (from any of their
  loot tables), a quarter of the experience. Hurt, they squish; dead, they splat into Unstable Matter. They are marked with a
  synced data attachment (`create_elsewhere:unstable_copy`), stay copies when they split (slimes, magma cubes) or turn
  into another mob (a zombie drowning, a tadpole growing up), and give no samples.
- **Stabilized Matter.** A copy a Cloning Chamber grew, or a sampled mob, has a 50% chance to leave one with its loot when it dies: 70%,
  85% and 100% with Looting I, II and III (loot table `entities/stabilized_matter`, which is not halved), unless it is a baby, the game rule for mob drops
  is off or it blows itself up, like a creeper (a second attachment, `create_elsewhere:coagulates`). The pieces a slime or magma cube splits
  into leave none: one big slime could give back more Unstable Matter than it cost. A mixer turns 4, a Nugget of Experience and 250 mB of water into
  200 mB of Unstable Matter, so a copy of 250 mB gives back 25 on average, or 50 with Looting III. Blocks of
  Unstable Matter are crafted with it. Its rarity is uncommon (a yellow name), like the Heart of the Sea.

## Block of Unstable Matter

A block that looks solid, and everything flies through it and keeps its speed: for lanes, launch columns and trampolines.

- **Inside.** No gravity, no drag, no steering: what enters keeps its speed and direction until it is out again, and
  what is slower than a walk (0.2 blocks a tick, `ElsewhereConfig.UNSTABLE_MATTER_BLOCK_MIN_SPEED`) is brought up to that. What
  stands still, like a player the block is placed on, is pushed out the shortest way that nothing solid is in. Off a
  solid block it bounces and loses no speed, so between two walls it goes to and fro for good. A sneaking player is
  pushed out the shortest way, or holds still when walled in, to mine their way out.
- **Reach.** Whoever's eyes are inside looks and reaches through all Unstable Matter: they break, use and hit what is behind it,
  but can't break Unstable Matter itself. They place blocks where there is room; Unstable Matter isn't replaced. From outside it breaks as
  any block.
- **What changes the speed.** Whatever acts from outside, for good: fans, hits, explosions.
- **Falls** start anew: through any Unstable Matter no fall hurts, and a pit of it on the ground throws you back up.
- **Who.** Players, mobs, items, packages, projectiles, TNT, falling blocks, boats, and minecarts off their rails. What a
  Weighted Ejector throws is let go of its arc there. Not contraptions, minecarts on rails, fishing hooks, players who
  fly in creative, spectators, or riders: they go with what they ride.
- **Looks.** Opaque, but light goes through and it darkens no corners; touching blocks have no faces between them. From
  inside one sees out, in the dark, up to 48 blocks far and no sky (`UnstableMatterView`), and specks hang still (`unstable_matter_mote`).
- **Handling.** Breaks fast with anything. Mobs walk neither through nor over it, liquids don't flow into it, nothing
  can be attached to it, pistons and contraptions move it. On a moving contraption it does nothing.
- **How.** `UnstableMatterDrift` wraps the tick of every entity where it is simulated, for players on their own client. Their
  moves are replaced by the speed they hold, and what changes it between two ticks counts.
- Pressed in a basin, without heat: 4 Stabilized Matter and a magma cream give 4.

## The void

The End goes down to -512 (`dimension_type/the_end.json`), and the void under its islands is a place. It kills from -64, as it
always did, all but what lives there, players in creative or spectator mode, and what is in the bubble of a Void Dome
(`Depths.deadlyBottom`). Dropped items fall all the way down to -576 before they are gone. Chunks generated before keep an empty void.
The planned way down, from the island edge to the bottom, is in `docs/progression.md`.

- **Three depths** (`Depth`), each a biome: the Shallows from 0, the Lightless from -128, the Event Horizon from -320. Their
  light and fog change bit by bit on the way down (`DepthLight`), because biomes alone would change them within a few blocks.
  The air goes one way round the colour wheel: icy blue, a violet that is nearly black, then crimson, which is nowhere above.
  What one finds in each has a colour of Unstable Matter's streaks: blue, apricot, mint. Pink is kept for what is alive.
  Mods that set their own fog and sky colours in every level, such as Atmospherics, don't get to change them in the End
  (`ClientLevelEndAirMixin`).
- **Who was here.** Every depth has traces of the same people, at a size a player could build: where they lived (the huts), where
  they worked (Lost Rigs and diggings) and what is left of their town (the ruins). Copper, Plumbwood and Umbrite Lamps
  that still burn tie them together.
- **Their machines** still stand where they were used, and still work (see Lost machines): a **Void Dome** on a starved Heart
  beside the huts, which opens its bubble again once somebody feeds the Heart, a **Resonator** at the diggings, **Gravity
  Inverters** under the wheel of the Lost Rigs, and a **Singularity** in the top of the ruined tower, which drifts above it.
- **Loot** lies in a barrel in every hut, Lost Rig and digging, and in two chests in the ruins, one beside the Singularity
  (`Loot`, `loot_table/chests`, from `CHESTS` in `tools/void_data.py`): food and household things in the huts, Create's parts on
  the rigs, Umbrite and tools at the diggings, Driftsilver, diamonds, enchanted things and Stabilized Matter in the ruins.
- **Materials.** Driftsilver Ore gives Raw Driftsilver, which smelts into ingots. Every layer has an ore of its own crystal,
  named after the zones of the deep sea: **Littorite** (pale lilac) hangs in clusters under the edges of the islands, pointing
  down into the void, so mining it means leaning out over the drop; **Pelagite** (icy blue) grows on the Driftstone of the
  Shallows, on the spikes and the islets (`Crystals`); **Umbrite** in the split rocks of the Lightless, **Hadalite** on the
  rocks of the Event Horizon. Mined, a cluster gives only its dust, 1 or 2 and more with Fortune, even with Silk Touch. A block
  of crystal gives 2 to 4 dust, or itself with Silk Touch. Whole crystals, the shards, grow from the dust in a Crystallization Chamber;
  4 make a block. The lost machines are made of shards. What falls in the void below -64 is gone, also what a broken block
  drops.
- **Everything hangs.** One feature, `create_elsewhere:depths`, draws a whole chunk (`depths/world`). What is wider than a
  chunk is drawn by each chunk it is in, from the same numbers (`Pen`).
- **Nothing of it shows from the End.** Islands keep at least 7 blocks of End stone over all that hangs below them, nothing hangs
  near their edges but Littorite, and all of it lies in the first bank of mist or under it (`Underside`).
- **The Shallows.** Islands turn to Driftstone below and hang down in spikes, with Undermoss and its strands,
  Plumbvines, Driftsilver Ore and Plumbwoods. A few Plumbglobes light them. Islets drift below. Now and then up to three
  **huts** (`Huts`) hang on iron chains among the trees, with copper roofs and sagging walkways between them.
- **Plumbwoods** (`Plumbwoods`) grow down from the stone, straight as a plumb line, and their crowns open below like
  bells, some with a Plumbglobe for a clapper. Small ones grow all over the undersides, one in four of them bare. The old
  ones stand in groves and reach far down.
- **The Lightless.** Groups of rock columns as tall as towers stand in the dark, Umbrite in the cracks of some
  (`Stacks`). Between them rocks of Dark Driftstone, some split open with Umbrite inside. At a third of the big split
  ones is a **digging** (`Digging`): a deck with rails, and a crane with a bucket. **Great chains** of Mooring Iron hang
  from the islands, most of them broken. On many sits a **Lost Rig**: a platform, lamps, and a wheel that falling stone
  once turned, bucket by bucket.
- **The stone** is one rock in three states, and the state shows how deep you are: Driftstone with open pores in the
  Shallows, Dark Driftstone with its pores squashed flat in the Lightless, and **Tidestone** with its pores pulled long in
  the Event Horizon.
- **The Event Horizon.** Rocks of Tidestone that come apart downwards, all bent the same way, and Hadalite grows out of
  some of them. In about two of three cells of 176 blocks float **ruins** (`Ruins`): a tower, the bridge that led to its
  door, a gate at the bridge's other end and a hall beside them. They broke apart and drifted, but all still face the
  same way. Hadalite grows through them, and a few lamps still burn.
- **The sky** (`VoidSky`, `void_sky.fsh`). Some stars show round the Shallows, none in the Lightless. Under the last mist
  there is a whirl of stars all round, with a black hole straight down.
- **Mist** (`VoidMist`, `void_mist.vsh`) lies in three banks: round the feet of the islands, and where the Lightless and the
  Event Horizon begin. It is made like Minecraft's clouds: hills of plain cells 8 blocks wide and up to 3 steps of 4 blocks
  high, which drift slowly, and thin wisps over them that drift the other way. The hills are opaque, but hollow. Who comes close
  sees less and less far, by the game's own fog, down to 9 blocks, so the hollow never shows (`VoidMist.closeIn`). A dome's
  bubble keeps the mist out. The hills end at 1.5 times the render distance. From there on it is one flat face.
- **What the mist hides isn't drawn** (`VoidMist.sightFrom`): no blocks, block entities, mobs or particles past the next bank
  below or above (`FrustumMistMixin`, and `ViewportMistMixin` for Sodium). It starts 16 blocks from the hills, so all of it
  is there again before one is through. Not drawn does not mean not there: the server runs as before.
- **Sight** (`DepthLight`) is 170 blocks in the Shallows, 110 in the Lightless and 200 in the Event Horizon. In the Lightless
  it goes down to 82 and up again every 11 seconds. Grey specks hang in the air, so that one sees how fast one sinks. In
  the Event Horizon they stream down to the hole, faster the deeper it is.
- **Sound.** The End's music fades out on the way down. Each depth has a loop and some far-off noises of its own
  (`ambient.the_*` in `sounds.json`), made of vanilla sounds played lower.
- **Pressure** (`Strain`). From -64 down the void presses on every moving contraption. It groans, and now and then one block creaks
  and breaks off, corners and edges first, the floor last. What no longer touches the rest falls with it. At the top that is
  a block every nine seconds, at the bottom two a second, and sooner in a Pressure Wind. Nothing is dropped. The block on the rope or
  the bearing always stays, and so do blocks that come from the void and its machines (`#create_elsewhere:withstands_pressure`).
- **Abyssal Glue** holds the rest. It glues like Super Glue and shows in violet. A Spout makes it from Super Glue and 250 mB of
  Unstable Matter. It is Create's glue with a mark on it (`AbyssalGlue`), and a contraption remembers which blocks were in it.
- **Swing** (`Swing`). What hangs on a Rope Pulley under the End swings and tips, further on a longer rope and much further in a
  Pressure Wind, up to about 4 blocks. It carries along who stands on it. It hangs straight near the pulley and wherever it is put down.
- **Driftrays** glide in rounds in the Shallows. They do no harm.
- **Driftbells** are jellyfish of the Shallows. Each beat of the bell lifts one a little, and it sinks until the next.
  They come in groups of 2 to 4, most of them small. Whoever touches one takes 2 damage and is slow for 3 seconds. One
  that is hit swims away.
- A **Knell** is their large, rare kin, about 5 blocks wide. It comes with 4 to 7 Driftbells, and those near it keep
  close to it. Its arms hang 11 blocks down and sting for 4 damage. It has 60 health, never flees, and tolls now and
  then, a bell heard far off.
- **Shoals** of tiny silver fish swim in the Shallows, up to three near a player, 26 fish each. The whole shoal bolts from
  who comes within 9 blocks. They are particles, so only the client knows of them (`SmallLife`, `Shoal`). Fewer particles
  in the options means fewer fish, and Minimal none.
- The **False Light** hunts in the Lightless (`FalseLight.Mood`), behind a lamp like those on the Lost Rigs that lights
  nothing round it. It comes closer while its prey looks away. After 10 seconds within 44 blocks its lamp goes out and its
  heart beats, for at least 3 and a half seconds. Then the lamp burns again right before the prey's eyes, and it bites: 10
  damage and a push down, or 2 blocks off the radius of a Void Dome's bubble, which grow back in about 8 seconds
  (`Domes.bite`). It can't get into a bubble. A hit drives it off. There is never more than one within 110 blocks.

## The weather of the End

It comes as often as rain comes to the Overworld and lasts as long as a thunderstorm there (`EndWeather`, `Weathers`): each time
one of the three terrors. While a dragon lives the sky stays clear. The gamerule `advance_weather` stops all of it, and
`/elsewhere weather <kind> [seconds]` starts one. Each terror is heard coming (`WeatherView.nears`): thunder far above
before comets, a deep groan below before the wind, ice cracking far off before the frost. Then the sky (`WeatherSky`,
`weather_sky.fsh`), the light and the fog (`DepthLight`) change with it, down to where the Lightless begins. Below that the air keeps some of
its colour, and the arms of the whirl in the Event Horizon take on its colours (`VoidSky`). The End's own
flashes stay away until it is over (`EndFlashStateMixin`). Each weather has
something of its own in the open air, on the islands and down in the void alike.

- **Comet Shower.** All comets come from one place in the sky, another one each time, and light fans out from it. Most fall
  past the islands and burst in the void between -80 and -300. Each is a block of the crystal of one layer (`Crystal`): 6 in
  10 are Pelagite, 3 Umbrite and 1 Hadalite. Most are about a block large, few up to three, and the larger one is, the further
  and harder everything shakes. Its trail of sparks (`CometTrail`), its light and its burst have the colour of
  the crystal. Small comets come down all round, the same way, a few every second: they burn out in the air, or go out in a
  few sparks where they land, and make no sound (`Meteors`). Motes of crystal dust drift down the same way wherever the
  sky is open (`ChipParticle`). One in 20 big ones that hit something leaves the dust of its
  crystal (`loot_table/gameplay/comet`). Some hit the
  ground, and about once a minute one is meant for a player (`Comet`): it whistles, deeper and louder the closer it is, and
  for the last 3 seconds it no longer follows them. Who stays loses about half the hearts and is thrown. It
  breaks no blocks, and every roof holds, but the view shakes and dust falls from the ceiling (`Impacts`).
  Nothing of it stays. Down in the void comets tear past close by, light up the dark for a moment and make what hangs there
  swing. Some hit it: that hurts who is on it and breaks nothing.
- **Pressure Wind.** One can walk in it, until a gust comes, 11 to 21 seconds after the one before, at no steady beat, and now
  and then one stays away for half a minute. Gusts move over the land at 12 blocks a second
  (`EndWeather.front`), and a low line of dust comes closer with them. Over 5 seconds a dark haze closes in, to 55 blocks
  (`EndWeather.dust`, `DepthLight`), and the lights of the sky go out from the side of the wind, over the eye
  (`EndWeather.dark`). For the last 2 seconds it howls and draws its breath: the dust flows back towards it, the ground
  trembles, then for a moment nothing moves and the wind is all but silent. Then it blows: the view jolts, crumbs of the ground fly up, and the gust
  shoves for 3 seconds, also off an edge. Who crouches on the ground isn't
  moved at all. Neither is who has a wall at eye height within 6 blocks on the side of the wind, or is in a dome. Mobs are
  thrown the same way, all but bosses, and one that walks into the wind is carried back; those that steer themselves
  through the void are carried along. It does nothing to
  items and builds on the islands. Gusts tilt and shake the view (as much as the Damage Tilt setting
  allows). Gondolas swing far, and contraptions in the void break sooner. Chips of end stone and petals of chorus tumble
  past with the wind, a few in the calm and many in a gust (`ChipParticle`). Down in the void grit flies past instead,
  and the mist flows along with the wind, a block a tick in a gust (`VoidMist.blow`).
- **Black Frost.** The stars go dim, and curtains of northern lights in cyan and white hang over the sky and wave slowly
  (`weather_sky.fsh`). A dark teal fog closes in at 26 blocks. Water under the open sky turns to ice. Specks of frost hang
  still in the open air, also down in the void, light up and go out again. Now and then one catches the light and
  flashes, and one in six is a flake that turns slowly (`FrostGlintParticle`). In the void its own motes die away
  meanwhile, so the frost hangs there alone (`VoidMoteParticle`). Who is not within 5 blocks of something warm (a
  campfire, fire, lava, a Magma Block, a Blaze Burner) or in a dome freezes within 15 seconds, as in Powder Snow, but keeps
  3 hearts. Leather armor helps. Every mob but a boss freezes, one after another, within 8 seconds
  after the frost sets in: each slows down, the ice crackles, frost gathers on it and the ice grows up from its feet in 3
  seconds, until it stands frozen, eyes open, in ice a little bigger than itself (`FrozenMobs`, drawn by
  `IceAround`). Those in the void hang where they are. Who hits one breaks its ice and wakes it, and 4 seconds after the last hit the ice grows
  over it again. When the frost is over they all move again.
  This holds for mobs of other mods and resource packs too: the ice is drawn round every entity, whatever renderer it has
  (`EntityRendererFrostMixin`, `EntityRenderDispatcherFrostMixin`). On the client a frozen mob grows no older, so nothing
  in its model moves, and it makes no particles (`ClientLevelFrostMixin`). Entity Model Features counts time by itself and
  is stopped in `EmfMathFrostMixin`, in a mixin config that is not required.
  The ground freezes along with the mobs, from the first to the last (`FrozenMobs.ground`): every block grows as slippery
  as ice, for players, mobs, items and boats (`Weathers.friction`), and every step rings of ice and crunches
  (`Weathers.stepOnIce`).

## Negative pressure

A first try, with placeholder art (`docs/negative-pressure.md` has the whole plan).

- **One number: atm**, how hard something pulls, from 0 (the air) to -10. The void pulls -1 atm just under the islands,
  then evenly harder down to -10 at the bottom (`Pressure`); outside the End there is none. Every block that holds some
  is a `PressureHolder` with a size (a Void Lung is 1, a receiver 8 a block); what it holds is its atm times its size, so a lung
  at -10 holds 10 and a full receiver 80. Goggles show the atm with one decimal; on a pipe they show its run, the holders
  it joins without a pump between, as if they were one vessel (`LineRun`). A pipe or a pump that reaches several blocks
  of one receiver tank counts the tank once (`PressureHolder.vessel`).
- **How pressure shows** (`tools/pressure_look.py`). Never as a fluid. Every holder has a gauge on each side: a round
  cream dial in an industrial iron case, its red needle from 0 atm at the lower left to -10 at the lower right (`ATM`,
  0 to 10). Past -10 is a red wedge: a lung's needle goes there when it strains. A receiver tank bigger than one block
  has one gauge on each side, in the middle at the bottom, like Create's boiler. Pipes frost over while pressure moves through them.
- **Void Lung.** In the void the void empties it until it pulls as hard as the void where it hangs, wherever it is:
  placed, or hanging on a contraption (`LungMovement`). That takes 5 minutes divided by the pull: 30 seconds at the
  bottom, 5 minutes just under the islands. It keeps its pull when it rises or is brought home, so deeper is stronger.
  In the void it also strains: it withstands 10 minutes divided by the pull, added up. From three quarters it creaks, faster and faster, from nine tenths it
  hisses and gives off frost, and then it implodes and is gone. In the near vacuum it leaves,
  water within 3 blocks freezes and whoever stands there freezes too. On a contraption `Strain` takes it off, with what no
  longer touches the rest; on the rope it leaves air. Out of the void its strain eases off within a minute. Specks of
  the void are drawn into it while it fills. It is a round industrial iron vessel, like a bathysphere, with a lifting lug
  on top; once it creaks its needles swing into the red and its iron cracks, on a contraption too.
  Mined, it keeps its pressure and its strain. Goggles show its pressure in atm and its strain. The void's pressure never breaks it off a contraption.
- **Atmospheric Engine.** Newcomen's atmospheric engine: it runs on the holder at its back, like Create's steam engine on
  its tank, and turns the shaft at its front at 64 RPM. It starts once the holder pulls a whole atm, and is as strong as
  the holder's gauge shows (`strength`, looked at once a second), until the gauge falls to 0: 16 stress units per RPM a
  step, so 1024 SU at -1 atm and 10240 at -10. It lets in the same a tick at any strength, a lung's 1 atm in 30 seconds,
  so a lung at -10 runs it 5 minutes and it weakens a step every 30 seconds; on a holder that fills slower, such as a
  kindled condenser, it runs and rests in turn. Its capacity changes with the step, as Create's boiler level does. Several engines can share one receiver. Pipes do not
  join it. Goggles show the holder's atm and what it gives. It looks like Newcomen's engine: a crank on the shaft drives a rod up into a
  piston that slides in and out of an iron cylinder piped back to the holder (`AtmosphericEngineRig`, the same for Flywheel
  and without it; `tools/atmospheric_engine.py`).
- **Vacuum Line.** 6 pixels across, a pixel thinner all round than Create's pipe, so the two are told apart.
  Joins pressure holders, pumps (at their two ends) and other vacuum lines, and nothing else, engines neither: not Create's pipes, not tanks or chests. Like Create's pipe, a lone one runs
  straight. Grey, with a dark collar on a straight piece, and the pump's flange where it meets a holder, as Create's pipe
  wears a rim at a tank (`VacuumLineModel`, a Create wrapper model that looks at the neighbour). While a pump moves pressure through
  it, it frosts over and snow drifts off it (`FROSTED`); the pump keeps it frosted a second and a half at a time
  (`VacuumLineBlockEntity`). Goggles show its run's pressure.
- **Vacuum Pump.** Turned like a cogwheel, as Create's pump is, it moves pressure each tick from the holders its
  back reaches to the ones its front reaches, through up to 64 pipes: a lung's -10 atm a minute at 64 RPM, in
  proportion to the speed. It pushes on until the front is full at -10 atm, so it squeezes many weak lungs into one
  strong holder. Turned the other way it moves it back; a wrench turns it round. 4 stress units per RPM. It looks the pipes up
  again once a second, or when something beside it changes. Create's pump in grey, slimmed to the thinner pipe: flanges
  10 pixels across (its outline too), the drum 11, the teeth thinner but still reaching the block's edge to mesh with
  cogwheels. While it pumps its flanges frost over with the pipes, its cog not.
- **Vacuum Receiver.** Size 8, so 8 lungs at -10 atm fill it to -10. It never fills by itself; pumps fill and
  empty it, and engines run on it. Receivers side by side join into one tank, standing up, as Create's Fluid Tanks do
  (`IMultiBlockEntityContainer`, `ConnectivityHandler`): square, 1 to 3 wide, as tall as a fluid tank may be (Create's
  limit, 32). Every block adds size 8, so a bigger tank holds more; it does not pull harder. The tank's controller, its
  lowest north-west block, holds the whole tank's pressure, and every block passes fill, drain, pressure and size on to
  it, so lines, pumps and engines work on any block of it. Tanks that join add up what they hold, so the atm settles in
  between; a placed receiver brings what its item held. A block that leaves the tank, mined or split off, takes its
  share (the tank's pressure divided by its blocks), so every part keeps the atm. Mined, it keeps that share
  (`stored_pressure`). A contraption that takes one block of a tank takes all of it, as with Create's tanks
  (`PressureBlocks.register`), and one that sets it down on its side keeps the atm in every block (`Share`). Goggles
  show the tank's pressure, and its size (e.g. 2x2x3) once it is more than one block. A lone receiver is a rounded tank between two square flanges, a post at each corner, its gauge on each side, on a
  contraption too. In a bigger tank each block shows its part of that (`SHAPE`, `TOP`, `BOTTOM`): the flanges only on
  the tank's top and bottom, the rounded iron and the posts only on its outer sides; its controller draws one gauge
  on each side, in the middle of its lowest blocks and as big as a lone receiver's, like the gauges of Create's boiler
  (`VacuumReceiverRenderer`, a plain block entity renderer).
- The three are Create's industrial iron and withstand the void's pressure.
  Crafted from Create's fluid pipe, mechanical pump and fluid tank with iron sheets. `tools/pressure_network.py` writes
  their art and data.
- **Crystal ropes** (`CrystalRopeItem`). In the End a Rope Pulley, or an Elevator Pulley, lets its rope down only to y 0.
  Used on one, a crystal rope goes in, and the one that was in comes back: a **Littorite Rope** lets it down to the bottom of
  the Shallows (-128), a **Pelagite Rope** to the bottom of the Lightless (-320), an **Umbrite Rope** to the bottom (-512). A
  shorter one goes in only while what hangs is no deeper than it reaches, as Create would pull it straight up. The pulley
  keeps its rope (`PulleyBlockEntityRopeMixin`), also on a contraption, drops it when broken, and goggles show it. Out of the
  End a rope changes nothing. Made of 4 shards round a Lead.
- **Recipes.** Void Lung: a Fluid Tank between 2 Littorite Shards and 2 Iron Sheets. Atmospheric Engine: a Littorite Shard
  over Andesite Alloy between 2 Iron Sheets, on a Block of Industrial Iron.
- **Sounds** of the lung are vanilla's for now (`block.void_lung.*` in `sounds.json`).
- **Condenser** (`CondenserBlockEntity`). On Create's heat, as a Basin reads it, it cooks a Potion of Slow
  Falling (or the long one) in 60 seconds, 30 seething; with no heat or a smouldering burner it does nothing. It works
  anywhere. Its size is 2 and it pulls at most -1 atm, as hard as it gets outside the void: two potions fill it, and
  it stops cooking when full. The potion goes in by hand or from a hopper
  or funnel, the empty bottles (up to 16) come out to an empty hand or to a hopper or funnel. Pressure can only be
  taken out of it, by an engine or a pump. Mined, it keeps its pressure (`stored_pressure`) and drops what is in the pot. It steams and bubbles while it cooks. Create's Basin with an industrial
  iron lid and weight, and a gauge on each side showing its atm (`ATM`).
- **Crystallization Chamber** (`CrystallizationChamberBlockEntity`). Stacks into a pillar of up to 5 (`STOREY` counts the layers under
  one, so a sixth starts a new pillar and breaking one in the middle splits it). The bottom layer holds everything; the
  others hand hoppers, funnels, pipes, pumps and clicks down to it. A cycle needs the water full (1000 mB a layer, by
  bucket or pipe, not used up), a dust a layer of one crystal, and the pull of the crystal's
  layer: Littorite -1 atm, Pelagite -3, Umbrite -6, Hadalite -10, what a lung brings from the deepest place it grows
  (`Seed.atm`). It takes the dust when it starts, draws half of a lung's 1 atm a layer over its 2
  minutes (and waits while it pulls too weakly), and grows a shard a layer. Dusts go by id (`Seed`): Littorite, Pelagite, Umbrite and Hadalite, each if its dust and
  shard exist. Shards come out to an empty hand or to a hopper or funnel. Through the glass the water rises as it
  fills, thin enough to see through, and the crystal (a column of its block with its cluster on top) grows up the
  pillar as the cycle goes, and stays full grown until the shards are taken. Mined, the bottom layer keeps the pillar's pressure (`stored_pressure`) and drops its dust, the
  dust of a crystal still growing too, and its shards; its water is lost. Its size is 2. A glass column between
  industrial iron posts, with dark-seamed caps under the pillar and over it.
- **Bell Jar** (`BellJarBlockEntity`). The block that makes Unstable Matter. Its size is 1, like a lung, and it never
  fills by itself: pumps fill and empty it through vacuum lines. Once it is at a full -10 atm, it boils an ender pearl
  into 100 mB of Unstable Matter in 5 seconds: it takes the pearl when it starts and draws a lung's 1 atm over the cycle.
  When its gauge falls below -10 (`PressureHolder.needle`, so at -9.5 atm), it waits, keeping its progress, until it is
  full again (`pulls`), so a slow pump boils in long stretches instead of stuttering. Alone at -10 it boils
  half a pearl and waits, so a pump has to keep it there: at 64 RPM a pump brings 1 atm in 6 seconds, a little slower
  than a pearl boils, so about every third pearl it stops for 3 seconds. Up to 16 pearls go in by hand or from a hopper or
  funnel on the top or a side, and none come out. Its 1000 mB of Unstable Matter comes out to Create's pipes and pumps on any side, or 1000 mB at a time to an empty
  bucket; nothing goes in, and it starts no pearl without room for 100 mB. Under the glass the pearl boils on the plate,
  shrinking as the cycle goes, up to four more wait round it, and the Unstable Matter rises into the dome and hangs there,
  growing down as the tank fills (`BellJarRenderer`). Specks of it rise off the pearl, it bubbles while it boils and pops
  when it takes a pearl (vanilla's sounds, lower). Mined, it keeps its pressure (`stored_pressure`) and drops its pearls;
  its Unstable Matter is lost. Goggles show its atm, pearls and Unstable Matter, and in gold what stops it: -10 atm,
  pearls or room. A glass dome in steps on an industrial iron plate, with a riveted rim, an iron knob on top and a small
  gauge on each side of the plate (`ATM`). Made with Hadalite, so only a player who has been to the Event Horizon builds
  one: glass over a Hadalite Shard, on iron sheets round a vacuum line (`GGG / GHG / IVI`).
- Goggles show the condenser's and the chamber's atm, the condenser's progress, and the chamber's water, what grows, and
  what is missing to start, the atm its crystal needs too. Placeholder art and data of the three come from
  `tools/pressure_machines.py`.

## Lost machines

Machines of one block, driven by a shaft at their back, that bend one rule each. The RPM says how far. All need Mooring Iron
(iron and Driftstone). What else they need decides how deep one has to go first: the Void Dome comes from the Shallows, and the Heart and the
Gravity Inverter need Stabilized Matter, which lies in the ruins of the Event Horizon (or comes from unstable copies), as
do the Phaser, Resonator and Singularity.

| Machine          | What it does                                                                                      | What the RPM sets                                             |
|------------------|---------------------------------------------------------------------------------------------------|---------------------------------------------------------------|
| Void Dome        | Keeps the void out of a bubble of whole blocks. It shrinks slowly when the rotation stops.        | Its radius: 3 blocks at 16 RPM, one more for every 16 RPM     |
| Gravity Inverter | Changes how much everything weighs in the 5x5x12 blocks before it, sand too.                      | 64: weightless. 128: things fall up. Backwards: heavier       |
| Phaser           | Turns the 3x3 blocks before it into ghosts that anything walks through.                           | How deep: a block for every 32 RPM                            |
| Resonator        | Shakes one kind of block loose in the 9x9x12 blocks before it, and leaves all others.             | Which kind: every block has a note. Click it with one to hear |
| Singularity      | Swallows items round it and crushes nine of a kind into a block. It gives back when turned back.  | How far it reaches                                            |
| Heart            | Makes rotation out of food, on all its sides. No shaft needed.                                    | It beats at 16, 32 or 64 RPM for one, two or three kinds      |

- **Veins** carry the Heart's rotation round any corner.
- **On contraptions** (`LostMachineMovement`) the Void Dome, Gravity Inverter, Phaser and Resonator go on as strong as they
  were when it set off. A Phaser lets a contraption through solid rock, which closes behind it, and a Resonator mines into its chests.
- **Ghosts** (`PhasedBlock`) remember what they were. They come back when no Phaser holds them, but never round a creature or a
  contraption. Blocks with an inventory, unbreakable ones and those in `#create_elsewhere:never_phased` (ropes and poles) stay solid.
- **The Singularity** bursts and drops all it swallowed if it stands still for half a second.
- **Notes** (`ResonatorBlockEntity.note`) come from the block's id, between 32 and 256 RPM, so they are the same in every world.
- Models, textures, recipes and names come from `tools/lost_machines.py`. The art is placeholder art.

## Advancements

A tab of its own leads down the void, the way `docs/progression.md` lays it out. Each description says what to do next.
The icons are the thing each one is about, the background is Dark Driftstone. Six wait for triggers of our own
(`ElsewhereTriggers`, each an `ElsewhereTrigger`, a copy of Create's `CreateTrigger`), fired where it happens; the
others are vanilla's.

| Advancement      | Comes with                                                                              | Trigger (where it fires)                        |
|------------------|-----------------------------------------------------------------------------------------|-------------------------------------------------|
| Elsewhere        | being in the End, so who is there already gets it too. The root, without a toast.       | `minecraft:location`                            |
| Over the Edge    | Littorite Dust in the inventory, which is what a mined cluster gives                    | `minecraft:inventory_changed`                   |
| Seed Crystal     | a Crystallization Chamber growing its shards, within 16 blocks                          | `shard_grown` (`CrystallizationChamberBlockEntity`) |
| Under the World  | being in the End below y 0                                                              | `minecraft:location`                            |
| Air Pocket       | standing in a Void Dome's bubble in the End below y -64, where the void would kill: not in creative or spectator mode | `in_bubble` (`Depths.deadlyBottom`) |
| Lightless        | being in the Lightless                                                                  | `minecraft:location`                            |
| Lights Out       | being hurt by a False Light, or a False Light biting a piece off the bubble one is in. Hidden until then. | `minecraft:entity_hurt_player`, `bubble_bitten` (`FalseLight`) |
| Event Horizon    | being in the Event Horizon. A goal.                                                     | `minecraft:location`                            |
| Rock Bottom      | a Void Lung that was at the bottom (`lung_from_bottom`) and whose gauge still shows -10, set down by a contraption or placed at y 0 or higher in the End, within 32 blocks. One only pumped to -10 does not count. | `lung_brought_up` (`VoidLungBlock.setPlacedBy`, `VoidLungBlockEntity.transform`) |
| Unstable         | a Bell Jar boiling a pearl, within 16 blocks. A goal.                                   | `pearl_boiled` (`BellJarBlockEntity`)           |
| Bring Everything | a contraption with Abyssal Glue in it below y -480 in the End, riding it or within 32 blocks. A challenge. | `glue_at_bottom` (`Strain`)          |

`AdvancementsClientGameTest` earns each one the way a player would, checks it was not there before, and takes pictures
of the tab.

## Replacing the placeholder art

- Blockbench projects of the blocks, with their textures, are in `models/` (see its README).
- Sampling Syringe: `textures/item/sampling_syringe.png` when full; `_empty`, `_25`, `_50` and `_75` are placeholders
  drained from it by `tools/syringe_textures.py`, which keeps repainted ones. `SyringeFill` picks one by its samples.
- Cloning Chamber: `models/block/cloning_chamber.json` and its one texture, `textures/block/cloning_chamber.png`
  (64x64), from `models/blocks/cloning_chamber/`. A dark frame with glass on the sides and underneath, and the opening of
  a pipe on top. The game draws the Unstable Matter in it, 12 px wide, from y 15 down to 1. Unstable Matter
  copies: `textures/entity/unstable_copy.png`, a 6x6 tile repeated over a texture the size of each mob's own, so an Unstable Matter
  pixel is a pixel of the mob (dark, nearly opaque). A placeholder from
  `tools/cloning_textures.py`, which keeps a repainted one. Unstable Matter: `textures/block/unstable_matter_still.png`
  (38 frames of 16x16) and `unstable_matter_flow.png` (32 frames of 32x32), 6 ticks a frame and interpolated, each with variants
  `_1.png` to `_7.png` that differ only in their specks. Neighbouring blocks in the world show different ones
  (`UnstableMatterFluidRenderHandler`), tanks and machines only the first. They are
  placeholders from vanilla's lava in `palettes/unstable_matter.gpl`, written by `tools/unstable_matter_textures.py` (keeps repainted ones). Bucket:
  `textures/item/bucket_of_unstable_matter.png`, vanilla's lava bucket with Unstable Matter in it, by the same tool. Stabilized Matter:
  `textures/item/stabilized_matter.png`, a lumpy clot with one glowing edge in the Unstable Matter palette, by the same tool.
- Block of Unstable Matter: `textures/block/unstable_matter_block.png`, 40 frames of 16x16, 6 ticks a frame and interpolated. A placeholder
  from `tools/unstable_matter_textures.py` (keeps a repainted one): a still frame of the fluid, darker, with specks that come and go
  like stars. The blockstate turns it 8 ways at random. The specks inside use the `unstable_matter_pull` sprites.
- Palette for painting (GIMP `.gpl`, Aseprite loads it): `palettes/unstable_matter.gpl` for Unstable Matter (vanilla slimes keep their
  colours).
- Creative tab banner: `textures/gui/creative_banner_unstable_matter.png`, in the Unstable Matter palette, 162x18 (the width of the 9 item
  slots, a row high). Keep the left third calm, the title goes there. Its border, a slot-like bevel as Aeronautics'
  banners have, is painted in. A placeholder from `tools/banner_texture.py` (which keeps a repainted one). The title is
  drawn over it by `CreativeBanner`, in Unstable Matter's violet, lit pink from above (`create_elsewhere.creative_banner.unstable_matter` in
  `en_us.json`).
- The void: the blocks in `textures/block/` from `tools/void_textures.py` (stones, moss, tree, lamp and crystals drawn
  by hand as letters in `tools/void_drawings.py`, the rest vanilla's textures in `palettes/void.gpl`; `*_glow` and
  `*_berries` are the parts that shine on their own), their models and other JSON from `tools/void_data.py`, and
  `textures/entity/driftray.png`, `driftbell.png`, `knell.png` and `false_light.png`, each with a `_glow`, from `tools/void_creatures.py`. The texture
  tools keep repainted ones.
- `tools/placeholder_textures.py` writes the Unstable Matter speck particles (`unstable_matter_bit`), in the Unstable Matter palette.

## Development

```bash
bash gradlew build                                   # jar in build/libs
bash gradlew runClient                               # play, with JEI (-Pno_jei: without)
bash gradlew runClientGameTest -PhiddenTests         # scripted test + screenshots (build/run/clientGameTest/screenshots)
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=Cloning   # only the tests whose names contain these
bash gradlew runClientGameTest -PhiddenTests -PponderSchematics -PonlyTest=PonderSchematics   # rebuild the Ponder schematics
python3 -I tools/block_preview.py out.png create_elsewhere:cloning_chamber create:mechanical_press   # draw blocks, no game
python3 -I tools/block_preview.py out.mp4 'create:block/cogwheel/shaftless@spin:y'      # a part moving
python3 -I tools/entity_preview.py out.png minecraft:bee minecraft:zombie            # draw entities, no game
python3 -I tools/entity_preview.py out.mp4 minecraft:zombie --walk 0.8               # walking
python3 -I tools/block_preview.py out.png create_elsewhere:cloning_chamber --views all            # every side, top and bottom
python3 -I tools/entity_preview.py out.mp4 minecraft:bee --turntable                  # the camera goes round it
python3 -I tools/entity_preview.py out.mp4 'minecraft:bee@sway:z:14+item:create:cardboard_package_12x12@move:0,-5,0+fx:create_elsewhere:unstable_matter_rise'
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
`-PponderSchematics`); change a layout there, not by hand.

`PlayWorldClientGameTest` builds a creative world to play-test negative pressure in (only with `-PplayWorld=<name>`): the
dragon dead, a platform at the main island's east edge with every pressure block in a few states, working lines,
condensers, Crystallization Chambers, a Rope Pulley over the void for each crystal rope and chests of everything. The world lands
in `build/run/clientGameTest/saves`; copy it to `run/saves` to play it. `PonderClientGameTest` plays every scene, checks that
its texts are in `en_us.json` (if not, it writes the expected entries to `build/run/clientGameTest/ponder_lang.json`
and fails) and takes screenshots every 5 seconds.
