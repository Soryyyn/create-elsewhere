# Create: Elsewhere

A Create addon for Fabric 26.3 (Create Fly) around **Unstable Matter**, a dark matter from the void under the End. **Cloning Chambers** grow copies of mobs from it.

All Rights Reserved. The models and textures in here are placeholders.

## How it works

- **Ponder.** The Cloning
  Chamber has three: taking samples (also on the Sampling Syringe), growing copies, and keeping it running. The pressure machines have one
  each: filling a Void Lung on a rope pulley, storing in a Vacuum Tank (and two joined into one), the engine and its strength, the
  condenser, growing crystals in a Crystallization Chamber (`PressureScenes`), and pulling pearls apart in a Destabilizer
  (`DestabilizerScenes`). The engine's shows on the lung and the tank too. The Void Dome's is a raft on a rope that hangs in the void,
  its bubble growing, shrinking and going down with it (`DomeScenes`). The Void Tap's is a line over an island's edge that feeds an
  engine, until a block under it shuts it (`VoidTapScenes`), the Vacuum Regulator's sits between a tank and an Intake whose flaps follow it
  (`RegulatorScenes`), and the Intake's sends items on a belt, tears a gap into a bush and holds a zombie at its mouth (`IntakeScenes`).
  The Voidport's sends a package from one plate to another of End stone (`VoidportScenes`). Vacuum Canister, Canister Pump and Canister
  Rack share one: a canister is filled, emptied by hand and in a rack, and an arm brings it back (`CanisterScenes`).
  Vacuum Line and Vacuum Pump have none.
  The engine is in Create's Kinetic Sources tag, the dome in Kinetic Appliances, the Voidport in High Logistics, the Cloning Chamber, the
  tank, the Destabilizer and the three of the canister in Fluids. The Canister Pump and the rack are also among the arm's targets.
  Ponder text and goggle tooltips colour "Unstable Matter" like the fluid, in the palette's
  lightest violet (6A48C4; the fluid's own are too dark to read). Our Ponder texts mark what matters (`PaletteWords`):
  `_what to do or know_` is orange and italic, `*a block or item to use*` cyan, `!what stops it!` red and italic.
- **JEI.** With JEI installed, a page of our own. Cloning: one a mob, with the syringe full of its samples, 100 mB of
  Unstable Matter a copy, the chamber, and the mob drawn in Unstable Matter; a spawn egg's recipes lead to its page. Destabilizing:
  what goes in, what comes out, and the machine at work over a Basin. Both machines stand there in 3D like Create's
  (`MachinePictureRenderer`). The JEI test runs only with JEI:
  `bash gradlew runClientGameTest -PhiddenTests -Pwith_jei -PonlyTest=Jei`.
- **Creative tab.** Only the mod's own items and its two Potions of Void Resistance, in three sections (`ElsewhereCreativeTab`), each on rows of its own under its own banner:
  Vacuum (what makes, moves and uses vacuum, and the parts of it), Matter (Unstable Matter, cloning, the Voidport, the Unstable Station and the Matter Cell) and Below Void (the blocks,
  crystals and materials under the End, the Driftsilver Sheet, the cables, the Void Dome and Abyssal Glue). The tab's icon is the Bucket of Unstable Matter.

## Cloning

Create has no way to make spawners; this grows mobs the way a lab clones them, from samples.

- **Sampling Syringe.** Use it on a mob to take a sample: once per mob, one kind of mob per syringe, 30 at most. The
  poke deals 0.5 damage (its own damage type, `create_elsewhere:sampling_syringe`, no knockback: "was poked to death
  by"), so neutral mobs take offence. It has a sound of its own, at three pitches, and so has emptying the syringe (`ElsewhereSounds`). The liquid in it rises as it fills (its texture changes at 8, 15, 23 and 30
  samples), its bar too, a full one glints, and it says why it refuses (a copy, so also a mob sampled before, another kind, full).
  A sampled mob turns into an unstable copy on the spot, the same as a grown one (see unstable copies), but
  leaves no Stabilized Matter.
  Bosses (the Ender Dragon, the Wither and the Warden, tag `create_elsewhere:unclonable`) give no samples. Villagers
  give one instead of opening their trades. Crafted on a
  diagonal: copper nugget top right, glass bottle in the middle, copper sheet bottom left.
- **Unstable Matter.** A dark-matter fluid from the End, almost black and violet, with specks of colour that slowly come and go in it.
  A Destabilizer makes it, from ender pearls and vacuum of strength 10 (see Negative pressure). End Stone Dust sets it into Stabilized Matter, and a
  mixer turns that back into some of it (see Stabilized Matter). It falls upward, in every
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
  the syringe). Pipe Unstable Matter in from the top (only the top takes it, and shows the opening of a pipe; 2000 mB tank, 100 mB a copy); it
  needs no rotation. Like a spawner it lets copies out in batches, 3 to 6 at random: a batch takes 10 seconds
  (`ElsewhereConfig.CHAMBER_BATCH_TICKS`) and needs its Unstable Matter (300 to 600 mB) in the tank first. The Unstable Matter shows inside
  at its level, hanging from the top, and grows down as it is piped in. When a batch
  is grown the Unstable Matter bubbles for 2 seconds, puffing violet out of the top, then it bursts, each with a sound of its own (`ElsewhereSounds`): Unstable Matter puffs and splashes out
  all round it, a ring of Unstable Matter lands on the ground, and the copies climb out dripping Unstable Matter, within 4 blocks, light or
  dark. As a spawner, it waits while 6 copies of its mob are around and stops letting a batch out once there are 6. A
  redstone signal pauses it: nothing grows or comes out until the signal goes.
  Goggles show its mob, its Unstable Matter, the seconds until the next wave, or what it waits for; a comparator reads its Unstable Matter like a tank's. Broken, it keeps its mob (the Unstable Matter is lost). Hard to make: a mechanical crafter puts it together from 5 framed glass, 2 Matter
  Cells, a nether star, 2 brass sheets and a brass casing (` GGG  / GPNPG /  BCB `).
- **Unstable copies.** What a Cloning Chamber grows, and what a sampled mob turns into. The mob in Unstable Matter: drawn with its own shape in a dark Unstable Matter texture with specks of colour, without its layers
  (armour, held items, wool). Same AI; a Chamber never grows babies; they do not breed or trade. Half the drops (from any of their
  loot tables), a quarter of the experience. They sound like their mob, only lower (`Cloning.COPY_PITCH`), also a mob of
  another mod. Hurt, they squish; dead, they splat into Unstable Matter. They are marked with a
  synced data attachment (`create_elsewhere:unstable_copy`), stay copies when they split (slimes, magma cubes) or turn
  into another mob (a zombie drowning, a tadpole growing up), and give no samples.
- **Stabilized Matter.** A copy a Cloning Chamber grew has a 50% chance to leave one with its loot when it dies: 70%,
  85% and 100% with Looting I, II and III (loot table `entities/stabilized_matter`, which is not halved), unless it is a baby, the game rule for mob drops
  is off or it blows itself up, like a creeper (a second attachment, `create_elsewhere:coagulates`). The pieces a slime or magma cube splits
  into leave none: one big slime could give back more Unstable Matter than it cost. A mixer makes it as well: 4 End Stone Dust set 100 mB of
  Unstable Matter into one, like cement, without heat. A mixer also turns 4, a Nugget of Experience and 250 mB of water back into
  200 mB of Unstable Matter, so a copy of 100 mB gives back 25 on average, or 50 with Looting III, and one set with dust gives back half of what it took. Its rarity is uncommon (a yellow name), like the Heart of the Sea.
- **End Stone Dust.** Crushing Wheels turn an End stone into 1, half the time 2, with the numbers of Create's Cinder Flour from Netherrack. A
  Destabilizer makes End stone from cobblestone, so all that goes into a line for Stabilized Matter is cobblestone, ender pearls and vacuum of strength 10, wherever it stands.

## The void

The End goes down to -512 (`dimension_type/the_end.json`), and the void under its islands is a place. It kills from -64, as it
always did, all but players in creative or spectator mode, who has Void Resistance and what is in the bubble of a Void Dome
(`Depths.deadlyBottom`). Dropped items and packages fall all the way down to -576 before they are gone. Chunks generated before keep an empty void.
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
- **Their machines** still stand where they were used: a **Void Dome** on a cogwheel beside the huts, which opens its bubble
  again once somebody turns the cogwheel, and a Mechanical Drill at the diggings. The wheel of the Lost Rigs hauled up buckets
  of stone, and the light of the ruined tower was a lamp before a mirror that a shaft turned.
- **Loot** lies in a barrel in every hut, Lost Rig and digging, and in two chests in the ruins, one beside the tower's lamp
  (`Loot`, `loot_table/chests`, from `CHESTS` in `tools/void_data.py`): food and household things in the huts, Create's parts on
  the rigs, Umbrite Dust and tools at the diggings, Hadalite Dust, Driftsilver, diamonds, enchanted things and Stabilized Matter in
  the ruins. No chest holds a shard: those are grown.
- **Materials.** Driftsilver Ore gives Raw Driftsilver, which smelts into ingots. Every layer has an ore of its own crystal,
  named after the zones of the deep sea: **Littorite** (pale lilac) hangs in clusters under the edges of the islands, pointing
  down into the void, so mining it means leaning out over the drop; **Pelagite** (icy blue) grows on the Driftstone of the
  Shallows, on the spikes and the islets (`Crystals`); **Umbrite** in the split rocks of the Lightless, **Hadalite** on the
  rocks of the Event Horizon. Mined, a cluster gives only its dust, 1 or 2 and more with Fortune, even with Silk Touch. A block
  of crystal gives 2 to 4 dust, or itself with Silk Touch. Whole crystals, the shards, grow from the dust in a Crystallization Chamber;
  4 make a block. Crushing Wheels turn them back: a shard gives 1 dust and half the time a second, a block as much as its 4 shards.
  As a chamber grows a shard from each dust, chambers and wheels together farm a crystal for the vacuum it takes. What falls in the void below -64 is gone, also what a broken block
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
  ones stand in groves and reach far down. Their wood makes planks, slabs and fences like any other (by hand or in a
  Mechanical Saw), works wherever a recipe takes any log or any planks, and burns in a furnace.
- **The Lightless.** Groups of rock columns as tall as towers stand in the dark, Umbrite in the cracks of some
  (`Stacks`). Between them rocks of Dark Driftstone, some split open with Umbrite inside. At a third of the big split
  ones is a **digging** (`Digging`): a deck with rails, and a crane with a bucket. **Great chains** of Hull Casing hang
  from the islands, most of them broken. On many sits a **Lost Rig**: a platform, lamps, and a wheel that falling stone
  once turned, bucket by bucket.
- **The stone** is one rock in three states, and the state shows how deep you are: Driftstone with open pores in the
  Shallows, Dark Driftstone with its pores squashed flat in the Lightless, and **Tidestone** with its pores pulled long in
  the Event Horizon. Each makes bricks as stone does: 4 give 4, or one at a time in a stonecutter. Tidestone Bricks stand
  upright, as the pores of their stone run.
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
  bubble keeps the mist out, and so do the bubbles joined to it, up to 8 of them. The hills end at 1.5 times the render distance. From there on it is one flat face.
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
- **Nothing lives there** for now. The jellyfish, rays, shoals and the False Light are archived on the branch `archive/creatures`.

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
  Nothing of it stays. Down in the void comets tear past close by, light up the dark for a moment. Some hit what hangs
  there: that hurts who is on it and breaks nothing.
- **Pressure Wind.** One can walk in it, until a gust comes, 11 to 21 seconds after the one before, at no steady beat, and now
  and then one stays away for half a minute. Gusts move over the land at 12 blocks a second
  (`EndWeather.front`), and a low line of dust comes closer with them. Over 5 seconds a dark haze closes in, to 55 blocks
  (`EndWeather.dust`, `DepthLight`), and the lights of the sky go out from the side of the wind, over the eye
  (`EndWeather.dark`). For the last 2 seconds it howls and draws its breath: the dust flows back towards it, the ground
  trembles, then for a moment nothing moves and the wind is all but silent. Then it blows: the view jolts, crumbs of the ground fly up, and the gust
  shoves for 3 seconds, also off an edge. Who crouches on the ground isn't
  moved at all. Neither is who has a wall at eye height within 6 blocks on the side of the wind, or is in a dome. Mobs are
  thrown the same way, all but bosses, and one that walks into the wind is carried back; those that fly
  are carried along. It does nothing to
  items and builds on the islands. Gusts tilt and shake the view (as much as the Damage Tilt setting
  allows). Contraptions in the void break sooner. Chips of end stone and petals of chorus tumble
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
  `IceAround`). Those in the air hang where they are. Who hits one breaks its ice and wakes it, and 4 seconds after the last hit the ice grows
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

- **A strength and an amount, like a battery.** Every block that holds vacuum is a `PressureHolder`. What it holds (`Held`) has one strength, a
  whole number from 1 to 10, and an amount, shown as a percentage of what it can hold. Using vacuum lowers only the amount. The strength stays
  until the holder is empty. A Void Lung (size 1) holds 10 of it at any strength, a tank 80 a block, so a full holder of strength 1 lasts a
  machine as long as one of strength 10.
  - The strength comes from the depth: 1 just under the islands, then evenly stronger down to 10 at the bottom
    (`Pressure`). It is rounded down, except that 9.5 and more counts as 10, so -128 gives 3, -320 gives 6 and -480
    gives 9. Outside the End there is none.
  - A holder has one strength at a time. Vacuum of another strength does not go in until it is empty, whether from a pump, a canister or a
    Regulator. Nothing is lost or mixed.
  - Goggles show "Vacuum: 10" and "60% left", and "No vacuum" on an empty one. A machine shows how much is left only while that is too little to run it.
    On a pipe they show its run, all holders it joins without a pump between (`LineRun`). Where those have more than one strength they list
    them, without a percentage. A pipe or a pump that reaches several blocks of one tank counts it once (`PressureHolder.vessel`).
  - Machines that need one strength (Destabilizer, Voidport, Crystallization Chamber) take only that. Goggles then say what they need,
    "Vacuum too weak" or "Vacuum too strong". Engines and Intakes take any.
  - Worlds from 0.26.0 and before saved how hard a holder pulled, and how much of what strength was in it. It gets the strength of the largest part,
    and stays as full as it was, measured against what that strength could fill it to before (`Held.convert`), at most
    full. The same goes for items.
- **How pressure shows.** Never as a fluid. A lung has a gauge at one end and a tank one on each side: a round
  cream dial in an industrial iron case, its red needle from empty at the lower left to full at the lower right (`DIAL`,
  0 to 10). Past that is a red wedge: a lung's needle goes there when it strains. A tank bigger than one block
  has one gauge on each side, in the middle at the bottom, like Create's boiler. Strong vacuum frosts pipes over.
- **Void Lung.** In the void it fills with vacuum of the strength of its depth, wherever it is: placed, or hanging on a
  contraption (`LungMovement`). That takes 5 minutes divided by the void's pull: 30 seconds at the bottom, 5 minutes just under the
  islands. Raised or brought home it keeps its strength and its amount, so deeper is stronger. Lowered to a depth with
  stronger vacuum, what it holds takes on the new strength and its amount shrinks by the same ratio, so nothing is
  gained. A lung full of strength 3 is a third full of strength 9.
  In the void it also strains: it withstands 25 minutes divided by the pull, added up: two and a half minutes at the bottom. One that
  hangs on a Rope Pulley comes home from there full at 128 RPM, and at 256 RPM still if it is pulled up once it creaks. From three quarters it creaks, faster and faster, from nine tenths it
  hisses and gives off frost, and then it implodes and is gone. In the near vacuum it leaves,
  water within 3 blocks freezes and whoever stands there freezes too. On a contraption `Strain` takes it off, with what no
  longer touches the rest; on the rope it leaves air. Out of the void its strain eases off within a minute. Specks of
  the void are drawn into it while it fills. It is a leather bellows between two iron plates: the fuller it is, the narrower the
  bellows are sucked in (`VoidLungParts`). Once it creaks the bellows, the plates and the glass of its gauge crack. All of it
  shows on a contraption too.
  One plate is its output, the only side that lines, pumps and engines join (`PressureHolder.opensAt`), to fill it as well as to
  empty it; the other has its gauge. The void fills it whichever way it points. Put on a line, on an end of a pump or on the back
  of an engine, it has its output there, else to the player, and the other way round when they sneak. A wrench turns it.
  Mined, it keeps its vacuum and its strain. Goggles show both. The void's pressure never breaks it off a contraption.
- **Atmospheric Engine.** Newcomen's atmospheric engine: it runs on the holder at its back, like Create's steam engine on
  its tank, and turns the shaft at its front at 64 RPM. It takes vacuum of any strength, and the stronger that is the stronger it is: 16 stress
  units per RPM for each step (`strength`, looked at once a second), so 1024 SU at strength 1 and 10240 at 10. It uses 2 a minute at any strength, so a
  full lung runs it 5 minutes, at full strength until it is empty. It starts once the holder has enough for 10 seconds, so on one that
  fills slower than it uses, it runs and rests in turn. Several engines can share one tank. Pipes do not
  join it. Put on a holder, or on the output of a lung, it has it at its back, however the player looks, unless they sneak. It does not start on a
  Crystallization Chamber, which gives nothing back. Goggles show the strength of the holder's vacuum and what the engine gives. It is one big piston in an iron cylinder: once a turn of the shaft the air
  slams it in and it creeps back out (`AtmosphericEngineRig`, the same for Flywheel and without it). Under Flywheel its shaft
  is one of Create's rotating instances, so it stays in step with the shaft joined to it when the server lags. Each hit thumps quietly and
  blows steam out of a side, the same at every strength. Of many engines only the nearest is heard (`EngineStroke`).
- **Vacuum Line.** 6 pixels across, a pixel thinner all round than Create's pipe, so the two are told apart.
  Joins pressure holders, pumps (at their two ends) and other vacuum lines, and nothing else, engines neither: not Create's pipes, not tanks or chests. Like Create's pipe, a lone one runs
  straight. A ribbed hose, with a flange where it meets a holder, as Create's pipe
  wears a rim at a tank (`VacuumLineModel`, a Create wrapper model that looks at the neighbour). The stronger the vacuum in
  it, the thicker the frost on it and the more snow drifts off it (`Frost`), whether the vacuum moves or not. Strength 1 and 2 leave
  it bare, and from 3, 6 and 9 it has one of three levels. A line with vacuum of more than one strength goes by the strongest.
  Frost grows a level a second and melts one every 3 seconds, so it stays while a canister at the end is swapped. One look a second does for a
  whole line (`VacuumLineBlockEntity`). From the second level icicles
  hang from a line that lies flat, at the third longer ones, and from a pump that lies too. Nothing else in a line frosts over. Goggles show its run's
  vacuum, in the void how far down it goes, which tells where a piece is gone, and at what height one needs a cable.
- **Void Tap** (`VoidTapBlockEntity`). Vacuum of strength 10 without a trip down: it hangs at the lower end of a vacuum line over the edge of an End
  island. It draws only in the End with no block under it, all the way down; else it holds nothing, and goggles say which of the two is wrong.
  How deep it hangs changes nothing. It is a holder of size 1, and what is taken out of it the void makes up for with 20 a minute, which is what
  ten Atmospheric Engines use. It never strains or runs empty, and nothing can be pumped into it. A line, a pump or an engine joins it only on top.
  It looks down twice a second.
  - It is a steel frame as big as the block, with leather sides one pixel inside it. The more it draws, the further they are sucked in and
    the further its floor drops open, a flap on a hinge. The flap shuts when the Tap is full or something is under it (`VoidTapParts`). Dark
    specks, small and big, are drawn up into it out of the void, more of them the more it draws (`DrawnInParticle`).
- **The rig**: a vacuum line that hangs deep in the void, with a Void Tap at its end. Since the Tap draws the same at every height, nothing needs one any more.
  - **Cables along the line** (`LineCable`). Used on a line, by hand or by a Deployer, a cable is tied to that piece and winds round 16 pieces
    (`ElsewhereConfig.CABLE_SPANS`), along the line and down it, never up. Used on a piece that has one, the next cable is tied where the cables
    end, so a whole string can be wound from its top. A line with cables all along takes no more. Each goes as deep as it lets a Rope Pulley down:
    Littorite to y -128, Pelagite to -320, Umbrite to -512, so one string can have all three. A cable that is not used up goes on along pieces that are added later:
    the piece it is tied to looks down the line once a second, and every piece remembers where its cable is tied. A wrench on any piece takes off the
    cable round it. Mined where one is tied, that one drops. Cut in between, the line loses it below the cut until it is whole again.
    A string from y 0 to the bottom takes 32.
  - **Without a cable** (`Stretch`). A cable holds every piece it winds round. A machine or an open end holds the piece at it, and so does the edge
    of the void at y 0. Where two held pieces are more than 16 apart, the one furthest from them creaks and shakes for 20 seconds, harder and
    harder (`VacuumLineRenderer`), and then caves in and is gone. What is left hangs on, and caves in further only where it is still too long.
    So a line up to 16 long needs no cable.
  - **Reach.** A line carries pressure through 64 pieces. Those with a cable round them don't count, at home too, so a string to the bottom works.
    A line that hangs straight down is in one chunk, and nothing about it loads chunks.
  - **Building it.** On a Rope Pulley's gondola one Deployer lays the line as it goes down, and another one above it uses cables on the line. It only uses one up where the line has none yet. A
    Void Tap that rides below the line ends up under its last piece. The gondola has to hold it from the side, as it draws nothing with a block under it. All of it withstands the void's pressure.
  - The cable on the hose has the colours of its item and glows.
- **Vacuum Pump.** Turned like a cogwheel, as Create's pump is, it moves pressure each tick from the holders its
  back reaches to the ones its front reaches, through up to 64 pipes, any number with a cable: 10 a minute at 64 RPM, what a lung holds, in
  proportion to the speed. **It never changes the strength.** Vacuum of each strength goes only to holders that take it (`Transfer`): to what is
  empty, what holds the same strength, and machines that need it. So one line can carry vacuum of several strengths, from a Condenser and from a
  lung say, and neither keeps the other from what needs it. Each tick another strength goes first. An empty holder gets what there is most of, so
  an engine or a tank does not change its strength all the time. Like Create's pump it pumps to its front whichever way it turns, so pumps can mesh; a wrench turns it round.
  Several holders on one side share alike (`share`): two Destabilizers on a line fill side by side. A pump whose back its lines
  reach takes on what it brings (`takeOn`), so pumps in a row carry pressure further than 64 pipes, as much as the slowest of them
  moves. Set down by hand it lies as Create's does, but never so that it pumps into a condenser or out of a Crystallization
  Chamber, where nothing would move. 4 stress units per RPM. It looks the pipes up
  again once a second, or when something beside it changes, and never loads a chunk for it. A slim barrel, its cog's teeth reaching the block's edge to mesh with
  cogwheels. The barrel frosts over as the pipes do, by the strongest vacuum at either end, also while it stands still. Its cog does not. A few small snowflakes fall off all that is frosted (`Frost.drift`, `SnowParticle`), fewest off a line, which is many blocks long. A Destabilizer's hood drops them too, and throws some when it lets go.
- **Vacuum Tank.** Size 8, so 8 full lungs fill it. It never fills by itself; pumps fill and
  empty it, and engines run on it. Tanks side by side join into one, standing up, as Create's Fluid Tanks do
  (`IMultiBlockEntityContainer`, `ConnectivityHandler`): square, 1 to 3 wide, as tall as a fluid tank may be (Create's
  limit, 32). Every block adds size 8, so a bigger tank holds more; its vacuum gets no stronger. The tank's controller, its
  lowest north-west block, holds the whole tank's vacuum, and every block passes fill, drain and size on to
  it, so lines, pumps and engines work on any block of it. Tanks that join add up what they hold. Tanks with vacuum of different strength stay
  apart, as Create's do with two liquids: they join once one of them is empty and a block is placed beside it. A block that leaves the tank, mined or split off, takes its
  share (what the tank holds divided by its blocks), so every part is as full as the whole was. Mined, it keeps that share
  (`stored_vacuum`), and as long as it holds any it does not stack, so a package takes 9 of them, and a bar on the item shows how full it is (`VacuumHolderItem`). A contraption that takes one block of a tank takes all of it, as with Create's tanks
  (`PressureBlocks.register`), and one that sets it down on its side keeps each block's share (`Share`). Goggles
  show the tank's vacuum, and its size (e.g. 2x2x3) once it is more than one block. A lone one is a ribbed iron tank with a gauge on each side. In a bigger tank each block shows its part of it
  (`SHAPE`, `TOP`, `BOTTOM`), and its controller draws one gauge on each side, in the middle of its lowest blocks, like
  the gauges of Create's boiler (`VacuumTankParts`).
- **Creative Vacuum Tank.** A Vacuum Tank that is always full at strength 10, however much is drawn from it. Creative only, no
  recipe. It joins only its own kind, and pumps bring it nothing. It has the purple and the bright band of Create's Creative Fluid Tank.
- **Vacuum Canister** (`VacuumCanisterItem`, `VacuumCanisterBlockEntity`). The bucket for vacuum: size 4, so it carries as much as 4 lungs.
  - A click with it on a tank, a machine or a standing canister empties it into that. An empty one fills from it, and so does any while
    sneaking. Both follow the rule of every pump: vacuum goes only where there is none or some of the same strength. A canister filled at the
    bottom of the void gives nothing to a tank filled by Condensers. It takes no time.
  - Anywhere else it is set down. A line, a pump or an engine joins its valve, on top. An empty hand picks it up again; it needs no pickaxe.
    The gauge on its front shows how full it is, in the world (`FILL`) and on the item (`CanisterFill`).
  - Empty ones stack to 16. One that holds anything does not stack, so a package takes 9 of them.
  - On belts and Depots and in Mechanical Arms it is as small as any other block, in a Canister Pump and a Canister Rack 0.8 of its size. On a belt
    and a Depot it stands straight and in the middle (`TransportedItemStackCanisterMixin`, `DepotBehaviourCanisterMixin`), and an arm holds it upright
    (`ArmRendererCanisterMixin`).
- **Canister Pump** (`CanisterPumpBlockEntity`). Fills canisters, one at a time. An open frame, two blocks tall. A line joins it low at the
  back or on top.
  - A Mechanical Arm sets a canister down in it and another takes it out (`CanisterPumpArmPoint`). Belts, funnels, hoppers and hands can too.
    A click with a canister puts it in and gives back the one that was there, an empty hand takes it out at any time.
  - It has no pull of its own and needs a Vacuum Pump that pumps into its line, or a Vacuum Regulator with its front to it (`LineRun.feeds`).
    It only fills: nothing draws a canister empty in it. The Canister Rack does that.
  - It takes no full canister from a machine, and none without a pump. A machine gets a canister out only once it is done.
  - Once a canister stands in it the hood drops on that, and what is pumped goes into the canister. That takes as long as a tank of its size
    would, a minute at 256 RPM and 4 at 64.
  - The leather over the hood squeezes at every stroke. It gets narrower the fuller the canister is, and wide again when the hood lets go
    (`CanisterPumpHood`). A few snowflakes fall when the canister is nearly full.
  - It lets go of a canister once that is full. One that holds vacuum of another strength than what is pumped it leaves alone, and goggles say so. A dry
    source or a standing pump makes the canister wait.
  - Its two halves break, turn and move on contraptions together, and the canister in it drops with it or goes along.
- **Canister Rack** (`CanisterRackBlockEntity`). Empties canisters. One block: a floor and a roof on four posts, open on all sides, with one canister in it.
  - Racks that touch, side by side or stacked in any shape, are one tank (`RackWall`), as big as the canisters in it. Each canister keeps its own
    strength, and a line takes from those that fit. A line joins any of them on top or below, and one line is enough for all.
  - Pumps, engines and machines draw from it as from a Vacuum Tank. Nothing fills it. The canister with the least in it gives first, so
    they run empty one after another, and the empty ones can go while the others still give.
  - Mechanical Arms (`CanisterRackArmPoint`), belts, funnels and hoppers only put in canisters that hold something, and only take out empty
    ones. A hand puts in and takes out any.
  - The canister shows its own gauge, on the side the rack looks to. It is part of the block's model, so a big wall costs no more to draw than plain blocks.
  - Goggles show the vacuum in all the racks that touch, every strength there is, and how many of their canisters still hold something.
  - Racks at the edge of what is loaded work with those that are.
- **Vacuum Regulator** (`VacuumRegulatorBlockEntity`). Makes strong vacuum weaker, so that one tank from the bottom of the void runs everything: in at
  its back, out at its front, the end with the steel plate. The player sets the strength from 0 to 10 with Create's value box, on the wheel or on a gauge,
  as on the Rotation Speed Controller. New, it is at 10 and changes nothing.
  What comes in goes out at the strength that is set, **and the amount stays the same, so nothing is lost**. What is
  weaker than that goes through as it is, so it never
  makes vacuum stronger. Set to 0 it is shut.
  It keeps nothing at its front. Lines, pumps and engines there take straight from what is at its back, so once it is turned they get the new strength at once. A
  tank at its front keeps the vacuum it has until that is used up. It fills what is at its front by itself, up to 40 a minute, as much as a pump at
  256 RPM moves. A pump can also pump straight into its back. Redstone does nothing, as with the Speed Controller. On a line that goes up or down its
  wheel is on a side.
  A new one turns its back to where the vacuum comes from, whichever way the player stood: to the side a pump pumps in from, else to the one with
  the stronger vacuum. With no vacuum on either side it waits for some. After that only a wrench turns it round (`VacuumRegulatorBlockEntity.settle`).
  Goggles show the strength that goes out, and in gold what comes in when that is weaker than what is set, or that nothing does. On a line between
  a pump and its back they show what the pump makes there. It is a
  full block of industrial iron with a red handwheel on top, which turns once round from 0 to 10, and on both sides a gauge of the strength that goes out, with a black
  mark at what it is set to. For a second after it is turned down, steam hisses out from under the wheel (`RegulatorGauge`).
- **Vacuum Gauge** (`VacuumGaugeBlockEntity`). Shows how strong the vacuum in a line is, as Create's gauges show speed and stress. The line runs
  straight through it. Its needle goes from 0 to 10 over a cream dial that ends in red, and falls to 0 when the line has none left. It looks every
  half a second. If the line joins vacuum of more than one strength it shows the strongest. In a line that joins nothing, such as one from pump to pump, it shows
  what the pumps bring (`Flows`).
  A comparator reads the strength, 10 gives a signal of 10. Goggles show what they show on the line.
  It is built, placed and turned like Create's gauges: on a floor or a ceiling it has a dial on both sides, on a wall one that looks away from it. Put on
  a line it goes on with it and looks to the player. A hanging line holds at it, as at a pump.
- All of them are Create's industrial iron and withstand the void's pressure, the canister in an orange lacquer.
  Line, pump and tank are crafted from Create's fluid pipe, mechanical pump and fluid tank with an Airtight Seal, a One-Way Valve and a
  Leather Pressure Indicator, the regulator from a Vacuum Line, a Hand Crank, a Leather Pressure Indicator and 2 Iron Sheets,
  the gauge from a Leather Pressure Indicator on a Hull Casing.
- **What moves on them** is drawn by Flywheel, like Create's own shafts (`MovingParts`). A machine says once where its parts are,
  and only a part that has moved is sent to the graphics card again. In Ponder, and where there is no Flywheel,
  `MovingPartsRenderer` draws the same parts.
- **Gauges** (`Gauge`). The needles of the lung, the tank, the regulator and the Vacuum Gauge swing
  after what they show and tremble more the stronger the vacuum is. From strength 9 on, lungs, tanks and Destabilizers creak now
  and then.
- **Cables** (`CableItem`). In the End a Rope Pulley, or an Elevator Pulley, lets its rope down only to y 0.
  Used on one, a cable goes in, and the one that was in comes back: a **Littorite Cable** lets it down to the bottom of
  the Shallows (-128), a **Pelagite Cable** to the bottom of the Lightless (-320), an **Umbrite Cable** to the bottom (-512),
  from any height: in the End Create's limit of 384 blocks doesn't count. A shorter one goes in only while what hangs is no deeper than it reaches, as Create would pull it straight up. The pulley
  keeps its cable (`PulleyBlockEntityCableMixin`), also on a contraption, drops it when broken, and goggles show it. Out of the
  End a cable changes nothing. A pulley needs only one, however deep it goes. On a vacuum line each holds 16 pieces (see the rig). 4 shards round a Lead make 4.
- **Display Links** (`ElsewhereDisplaySources`). On anything with vacuum, a Display Link reads its strength or how much is left
  (`VacuumDisplaySource`): of a line or a Vacuum Gauge what the line joins, of a pump what it pumps from, of a Vacuum Regulator only the strength at its front.
  On a Vacuum Line it can also read how deep the line goes with the Void Taps at its end, and on a Rope Pulley where what
  hangs on it is, both as a y level (`DepthDisplaySource`). Both work on everything Create can write to and take a label.
- **Hull Casing** is the casing of the pressure machines, as Andesite Casing is Create's. An Iron Sheet used on deepslate (cobbled too),
  End Stone or Driftstone turns the block into one (Create's `item_application`), by hand or by a Deployer over a Depot or a belt. Create
  Fly's Deployers put no casing on a block standing in the world, Create's own neither. It withstands the void's pressure. With deepslate
  a player can make the first vacuum before they have been to the End: the Condenser and all that moves and keeps vacuum take nothing from there.
- **Recipes.** One Hull Casing each is in the Condenser, Crystallization Chamber (which makes 2), Void Lung, Vacuum Pump,
  Vacuum Tank, Vacuum Gauge, Canister Pump, Atmospheric Engine, Destabilizer, Void Tap and Void Dome. All but the Crystallization Chamber also need
  machine parts (below). Void Lung: a Fluid Tank between 2 Littorite Shards, a Leather Pressure Indicator over it, on a Hull Casing. Atmospheric
  Engine: a Littorite Shard over Andesite Alloy between 2 Airtight Seals, on a Hull Casing. Canister Pump: a Leather Pressure Indicator between 2
  Iron Sheets under a Vacuum Line, on a Hull Casing. A One-Way Valve, a Leather Pressure Indicator and 3 Iron Sheets make 2 Vacuum
  Canisters. 6 Iron Sheets and 2 One-Way Valves make 2 Canister Racks. A Void Tap: a Hull Casing
  between 2 One-Way Valves, a Vacuum Line between 2 leather over it and 3 iron bars under it.
- **Sounds** of the lung, the canister and the Canister Pump are vanilla's for now (`block.void_lung.*`, `block.vacuum_canister.*` and
  `block.canister_pump.*` in `sounds.json`).
- **Condenser** (`CondenserBlockEntity`). On Create's heat, as a Basin reads it, it cooks a liquid into vacuum; with no heat or a
  smouldering burner it does nothing. It works anywhere. The liquid sets the strength (`Liquid`): water 1, Slow Falling (or the long one) 4,
  Wind Charging 6. A bottle takes 60 seconds, 30 seething, and makes as much as a full lung holds, whatever is in it. Its size is 2, so two
  bottles fill it. It stops cooking when full, and cooks on once some is drawn, so a bottle makes as much however slowly it is drawn.
  - Its tank holds a bucket, which is three bottles, of one liquid. Pipes fill it from any of its four sides, a bucket or a bottle by hand
    anywhere. Nothing takes the liquid out again. Another liquid goes in only once the first is used up.
  - A hopper or funnel puts bottles in, one at a time. The empty ones (up to 16) come out to an empty hand or to a hopper or funnel.
  - Vacuum of two strengths never mixes, so a new liquid waits until what the last one made is drawn. Less than a 40th of what it holds is
    thrown away then, because an engine does not start on so little.
  - Vacuum can only be taken out of it, by an engine, a pump or a line on any of its four sides. Nothing joins its lid. Mined, it keeps its vacuum (`stored_vacuum`), drops its bottles and loses the liquid.

  An iron pot with a copper coil on it, which goes on over the top to a shut lid. Where something joins a side, a port
  shows there (`CondenserModel`): copper for a pipe, steel for a line, pump, regulator or engine.

  While it cooks (`COOKING`) the coil and the lid glow, brighter the stronger the vacuum its liquid (`LIQUID`) makes: orange over water, gold over Slow Falling, pale yellow over Wind Charging. A slow swell of heat climbs the coil, and steam
  (`SteamParticle`) leaves the lid in the colour of the liquid: white, peach or light blue. The puffs are all small, more and faster the
  stronger the vacuum. Nothing on it moves but the texture. It has no gauge.
- **Crystallization Chamber** (`CrystallizationChamberBlockEntity`). Stacks into a pillar of up to 5 (`STOREY` counts the layers under
  one, so a sixth starts a new pillar and breaking one in the middle splits it; a crystal growing then grows on in the layers left, and the others' dust drops). The bottom layer holds everything; the
  others hand hoppers, funnels, pipes, pumps and clicks down to it. A cycle needs the water full (1000 mB a layer, by
  bucket or pipe, not used up), a dust a layer of one crystal, and vacuum of the strength
  of the crystal: Littorite 1, Pelagite 3, Umbrite 6, Hadalite 10, what a lung brings from the deepest place it grows
  (`Seed.strength`). It takes only that strength, and none while there is no dust in it. When its dust changes, what it holds of another
  strength is gone. It takes the dust when it starts, draws a twentieth of what a lung holds for each layer over its 2
  minutes (and waits while it has none), and grows a shard a layer. Dusts go by id (`Seed`): Littorite, Pelagite,
  Umbrite and Hadalite, each if its dust and shard exist. Shards come out to an empty hand or to a hopper or funnel. Through the glass the water rises as it
  fills, thin enough to see through, and the crystal (a column of its block with its cluster on top) grows up the
  pillar as the cycle goes, and stays full grown until the shards are taken. Mined, the bottom layer keeps the pillar's vacuum (`stored_vacuum`) and drops its dust, the
  dust of a crystal still growing too, and its shards; its water is lost. Its size is 2. Glass in an
  industrial iron cage, with a cap under the pillar and one over it.
- **Destabilizer** (`DestabilizerBlockEntity`). The machine that makes Unstable Matter. It hangs over a Basin with a block
  of air between them, and is placed by the rules of Create's Mechanical Mixer: on top of a Basin, a level belt or a Depot it leaves that gap by
  itself, it never goes right on a Basin, nor a Basin right under it (`BasinBlockMixin`), and it may stand on any other block. It needs no shaft, only vacuum of strength 10 through a vacuum line, and takes no other. Its size is 1, like a lung, and it never fills by itself. Once it has enough for a stroke its hood slams down on the Basin, pulls, and lets
  go with a blast of steam; one stroke takes 5 seconds, draws 1, a tenth of what it can hold, and turns one ender pearl in the Basin into
  100 mB of Unstable Matter in it. It also turns cobblestone into End stone and obsidian into Crying obsidian, one in a stroke. Hoppers, funnels, filters and pipes work on the Basin as with Create's own machines.
  When it runs empty in the middle of a stroke it waits with its hood down, keeping its
  progress, until it has enough for a whole stroke again (`pulls`), so a slow pump works in long stretches instead of stuttering. Full, it does ten strokes. It lets go when the Basin is taken away or emptied, and leaves a
  full Basin alone. It has no gauge, goggles show its vacuum. While it pulls, the hood shakes harder and harder, and air rushes in at its rim
  (`DestabilizerHood`). Mined, it keeps its vacuum (`stored_vacuum`). What it makes is a recipe of its own type,
  `create_elsewhere:destabilizing` (`DestabilizingRecipe`: ingredients, the items and fluids they become, and the time of a stroke), which JEI shows.
  Worlds from 0.25.0 and before have it as `create_elsewhere:decompressor`: aliases in `PressureMachines` load it as this block.
  Made with Hadalite, so only a player who has been to the Event Horizon builds one.
- **Intake** (`IntakeBlockEntity`). A mouth that draws in what is loose in front of it and passes it on to what stands at its back: a belt,
  an inventory, or the air when nothing is there. It runs on vacuum alone, of any strength, from a line or a tank at its sides, and works anywhere.
  - **The strength of its vacuum decides what moves** (`Weight`): from 1 items and experience (which comes out as Nuggets of Experience, 3 points
    each), from 4 leaves that grew, packages and small animals, from 6 monsters and all other animals, golems
    too, from 9 players. So a Vacuum Regulator in its line picks what it takes, and turned down it lets go of the rest
    within a second. An Intake that only gets another strength drops the little it still holds. Minecarts, boats, sand,
    placed leaves, armor stands, bosses, sitting pets, and what is on a lead or on a contraption stay.
  - **Creatures are held at its bars**, never swallowed. A player who crouches holds on.
  - **It pulls only what is straight in front of it** (`Draught`): a beam as wide as the mouth and one block long for each step of strength, so 10 blocks
    at most, up to the first wall. What stands beside, above or below it stays. A creature is in it if any part of its height is. Crushing
    Wheels let the air through. Light things ride in the beam and don't fall out of it. It looks again every half second and never loads a chunk.
  - **Side by side they are one mouth** when they face the same way, up to 81 blocks. The first (its lowest north-west block) holds the vacuum for all and does
    the work. A mined one takes its share with it, which is lost.
  - **One output is enough for all that touch**, even for a wall of more than 81. What any of them swallows goes to the nearest belt or inventory
    with room behind one of them. When all are full it waits in front. Only a wall without any output lets things fall out of its open backs.
  - Size 0.25 a block. While something moves, each block uses up 1 a minute, at every strength; with nothing to draw, nothing.
  - What finds no room waits at the bars and shows in gold on goggles, and no more leaves are torn loose. Redstone shuts it. What flies then
    falls, leaves as blocks again.
  - Two flaps click open a step for each strength, tremble, flinch at each thing that goes in, and slam shut with a puff and a gust of steam. No
    gauge: the flaps show it, goggles give the strength and the heaviest it draws in. Specks of dust fly down the beam, and the wind in it is louder and higher the stronger the vacuum is (`IntakeFlaps`).
  - **On contraptions and trains** (`IntakeMovement`, `MovingIntake`) it draws in what it is moved past, by the same rules, along the axis it looks along most.
    Items, experience, packages and torn blocks it caught fly after it when the beam has gone on, up to 4 blocks farther than it reaches, so a train at
    full speed gets them too. Its vacuum comes from what touches its sides there and has its opening on that side: Vacuum Tanks, Void Lungs,
    Vacuum Canisters and Canister Racks (`Aboard`). What it swallows goes into the contraption's chests, barrels and vaults. When those are full it tears nothing loose, and nothing flies after it.
    With none aboard, things fall out of its open back. Contraption Controls shut it, redstone does not. Set down again, it is as open as it was.
  - Made of a Chute between 2 Iron Sheets on a Vacuum Line, with a One-Way Valve between 2 more Iron Sheets over it.
- **Voidport** (`VoidportBlockEntity`). A tunnel over a belt that takes a package apart and builds it again in another
  Voidport, however far away and in any dimension. It takes a Vacuum Line on its roof. Like Create's Belt Tunnels it goes only on a level
  belt, and drops when that is gone.
  - **Names link them.** A click opens the screen for its name (`VoidportNameScreen`), up to 25 letters. A package goes to the Voidport whose
    name its address matches, by Create's own rules for a Frogport (`VoidportNames`, saved with the world). Every other package rides through
    with the doors open, and so does one that has arrived where it is addressed to. Without a name it sends but gets nothing.
  - **What it costs.** Both ends take only vacuum of strength 10 and draw 1 for a package, a tenth of what they can hold. The end that gets it uses up one Stabilized Matter,
    which goes in by hand or from a belt, funnel or arm. Sneaking with an empty hand takes it out.
  - **It waits in front** while no other end is loaded and has matter, vacuum for a package, a running belt and room behind its doors. It never loads a chunk. The other end is
    spoken for before the package leaves its belt (`find`). Of several with one name, the one that got its last package longest ago gets the next.
  - **Nothing is lost.** The package is saved in one of the two ends at any time. A broken end drops the package and the matter in it. When the
    other end goes while the first one still has the package, it goes back on the belt and waits in the middle. Should another package come out
    there, the one that waits is set aside behind the shut doors and put back after it, so two Voidports that hold a package for each other both get theirs.
  - Only its doors move: they fall, shake while the package comes apart, and open on an empty belt (`Act`, `VoidportRenderer`). The windows in its sides
    are dark while there is matter in it, glow while it works, and are empty without. Specks rush in at the doors (`VoidportAir`).
  - A mixin on Create's belts (`BeltInventoryVoidportMixin`) stops packages in front of it and turns them straight. Things get under it only along the belt, from a
    piece of belt in front of it.
  - Size 1. Mined, it keeps its vacuum (`stored_vacuum`) and forgets its name. Goggles show its name, its vacuum, its matter, and in gold what stops it. Made of an
    Andesite Tunnel between 2 Airtight Seals under a Vacuum Line, on a Matter Cell between 2 Hadalite Shards. Its texture comes from `tools/voidport.py`, laid out like the other sheets (below). `VoidportRenderer` has the places of the pictures
    on it, so a picture that moves on the sheet moves there too.
- **Unstable Station** (`UnstableStationBlockEntity`). It is Create's Train Station and does everything that one does. It also sends a train to another Unstable
  Station, in any dimension, so a railway can go to the End and back.
  - **A schedule sends the train.** "Teleport to Unstable Station" is its own schedule entry and holds the name of the station the train goes to
    (`TeleportInstruction`). The box suggests the names of Unstable Stations, and a * stands for any letters. The train drives to the nearest Unstable Station on its
    tracks and is sent from there. It then continues with its next entry on the tracks at the other station.
  - **What it costs.** The station the train leaves from pays 4 of its vacuum of strength 10 and one Stabilized Matter for each wagon. A station holds 40, enough for
    ten wagons. A longer train takes all 40. The other station needs nothing, so nobody has to be there. Matter goes in by hand, or from a belt, hopper, funnel or
    arm.
  - **It waits** while vacuum or matter is missing, no Unstable Station has that name, or the track behind the other one has no room for the whole train (`Wait`).
    Goggles say which. The station pays when the train leaves, not before.
  - **It loads no chunk** (`Crossing`). Create keeps the tracks of the whole world, so the train is put on the other track there. Its wagons appear when someone
    comes near. Players in a seat ride along, and so do animals and cargo. Anyone who is only standing on the train stays behind.
  - **The crossing** (`PassageView`) takes a little over four seconds to leave. The windows of both stations light up (`StationGlow`), they are dark when a
    station has no matter. Specks of Unstable Matter gather close around each wagon, fly to its blocks and wheels one by one and stick there (`Swarm`, `SwarmSpeck`,
    `Skin`). Once it is full of them it is gone at once, like an enderman, and the specks hang where it stood for a moment. At the other station specks rise off
    the track where the train will stand (`WagonPlace`), rush into its shape, and the train is there. A few drift off it. Whoever gets there later finds the train
    as it stands or drives on, without specks or sound.
  - **From a seat** (`RiderView`) matter creeps up the outside of the wagon until the windows are full of it, and then it is dark, with specks drifting past. That also
    covers the loading screen. It opens again once the player's seat and the world around it are there, a second
    after they got off, and after fifteen seconds in any case.
  - **It gives a redstone signal** that rises from 1 to 15 until the train goes, or comes. A line of lamps along the platform lights up one after the other.
    Create's own comparator signal, a train that waits, stays as it is.
  - Its sounds (`block.unstable_station.*`) are the Voidport's and vanilla's until it gets its own. Its waking, the matter that gathers, and the train that goes or comes are heard from 48 blocks away.
  - `Passages` runs the steps of a train on its way (`Step`) and tells the clients. `UnstableStations` keeps the station positions and saves them with the world. If
    someone takes a train's schedule before it leaves, the train stays.
  - Size 4. Mined, it keeps its vacuum. Made like a Voidport, with a Train Station in place of the tunnel. `tools/unstable_station.py` draws it.
- Goggles show the condenser's and the chamber's vacuum, the condenser's liquid, how much of it is left and the strength it makes, and in gold what
  stops it: no heat, no room for empty bottles, or vacuum of another strength still in it. They show the chamber's water, what grows, and
  what is missing to start, the strength its crystal needs too. Goggles on the Destabilizer show its vacuum, and in gold what stops it: no Basin, or
  no vacuum of strength 10.
- The looks of all ten come from `tools/pressure_models.py`, their names, recipes and loot from `tools/pressure_data.py`.
- **Texture sheets.** Every machine has one sheet with each side of the block as one picture (`tools/sides.py`), then what is behind the sides,
  then the moving parts. Only the Cloning Chamber keeps its own. Paint in the `.aseprite` next to the sheet: its slices name the pictures, its group
  `looks` has the cracks, the frost, the running and the creative look as layers over the sheet. All other blocks and items have an `.aseprite` next
  to their PNG too, but for Unstable Matter, which is painted in `UnstableMatter.aseprite`. `python3 -B tools/export_sheets.py [name ...]` writes the PNGs from them.

## Machine parts

Items that only go into our machines and into each other, as an Electron Tube goes into Create's (`MachineParts`). Create's machines make
them, and each goes into more than one of ours.

| Part                       | Made by                                                                                                                                     | Goes into                                                                                                                            |
|----------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------|
| Airtight Seal              | Sequenced assembly on dried kelp: a Deployer adds dried kelp, a Spout 125 mB of Honey. Makes 2                                              | Vacuum Line, Condenser (2), Atmospheric Engine (2), Destabilizer (2), Voidport (2), Unstable Station (2), and the valve, the indicator and the Matter Cell |
| One-Way Valve              | Sequenced assembly on a Copper Sheet: Deployers add an Airtight Seal and an iron nugget                                                     | Vacuum Pump, Vacuum Canister, Canister Rack (2), Intake, Void Tap (2)                                                              |
| Leather Pressure Indicator | Sequenced assembly on an Iron Sheet: Deployers add leather, an Airtight Seal and an iron nugget, then a Press                               | Void Lung, Vacuum Tank, Vacuum Regulator, Vacuum Gauge, Vacuum Canister, Canister Pump                                               |
| Driftsilver Sheet          | A Press on a Driftsilver Ingot                                                                                                              | Void Dome (4), Matter Cell                                                                                                         |
| Matter Cell                | Sequenced assembly on a Driftsilver Sheet: Deployers add a glass pane and an Airtight Seal, a Spout 250 mB of Unstable Matter, then a Press | Voidport, Unstable Station, Cloning Chamber (2)                                                                                                      |

- Seals, valves, indicators and Matter Cells are half finished between two machines (Incomplete Airtight Seal, Incomplete One-Way Valve,
  Incomplete Leather Pressure Indicator, Incomplete Matter Cell), with Create's progress bar. Those four don't stack and are not in the creative tab, like Create's own.
- What a part shows also goes into it: the seal's two rings are the dried kelp and its orange band the Honey (`c:honey`), the valve's steel flap
  is the iron nugget, and the Matter Cell's window the glass pane. Any clear pane will do, also Create's framed ones (`c:glass_panes/colorless`).
- The Driftsilver Sheet is in the common tags `c:plates` and `c:plates/driftsilver`.
- No part takes a crystal, as it is open whether the crystals stay. So the Crystallization Chamber needs no part yet, and machines that took a shard
  still do, except the Void Tap, which can be made without anything from the End.
- The amounts are first guesses. Names, recipes, tags and the placeholder textures come from `tools/machine_parts.py`, the
  machines' own recipes from the tools of the machines. The Cloning Chamber's is only in its JSON file.

## Void Dome

A waist-high casing of the pressure machines' iron and steel with a well in its top, and a gyroscope that sleeps on it and rises
while a shaft at its back drives it. It keeps the void out of a bubble of whole blocks. In there nothing comes to harm from the
void, and nothing dropped is lost.

- The bubble is 3 blocks in radius at 16 RPM, and one more for every 16 RPM. It shrinks slowly when the rotation stops.
- **Bubbles that touch or overlap are one** (`Domes.around`): walls only on the outside, none between them. They join and
  part as they grow, shrink or move past each other. The walls are worked out once for as long as the domes stay the same
  (`BubbleSkin`).
- **On contraptions** (`Domes.Movement`) it keeps the bubble it left with.
- It is made of a Hull Casing, 4 Driftsilver Sheets, an ender pearl, a Plumbglobe and 2 shafts, so it comes from the Shallows.
- Goggles show the bubble's radius.
- Its model, texture, recipe and texts come from `tools/void_dome.py`.

## Potion of Void Resistance

The void does no harm to who has the effect Void Resistance (`VoidResistance`), but the harder it pulls where they are, the
faster the effect runs out. A potion is for a look around or a way back up. To stay and work down there takes a Void Dome.

- **Brewed** from an Awkward Potion and Umbrite Dust, in a Brewing Stand or in Create's Mixer. Redstone makes it last 16 minutes
  in place of 8. Splash and lingering potions and tipped arrows are made as with any potion. The recipes come from
  `potions()` in `tools/void_data.py`, and Create makes the Mixer's from them.
- **It runs out faster in the void**, by as many times as the void pulls there, up to 10. 8 minutes last 3:46 at
  y -64, 2:28 at y -128, 1:12 at y -320 and 48 seconds at the bottom. The timer on the screen runs as fast. Over the islands, in other dimensions and in a
  Void Dome's bubble it runs at normal speed.
- **It creaks** in the last 10 seconds in the void, more and more often. Then the void kills as ever.
- Its times are in `ElsewhereConfig`. Its icon is an hourglass that runs up, because Unstable Matter falls upward.

The lost machines (Gravity Inverter, Phaser, Resonator, Singularity, Heart and Vein) are gone since the pressure machines took
their place. The branch `archive/creatures` still has them.

## Advancements

A tab of its own leads down the void, the way `docs/progression.md` lays it out. Each description says what to do next.
The icons are the thing each one is about, the background is Dark Driftstone. Five wait for triggers of our own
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
| Event Horizon    | being in the Event Horizon. A goal.                                                     | `minecraft:location`                            |
| Rock Bottom      | a Void Lung that was at the bottom (`lung_from_bottom`) and is still full of vacuum of strength 10, set down by a contraption or placed at y 0 or higher in the End, within 32 blocks. One only pumped full does not count. | `lung_brought_up` (`VoidLungBlock.setPlacedBy`, `VoidLungBlockEntity.transform`) |
| Unstable         | a Destabilizer making Unstable Matter, within 16 blocks. A goal.                        | `destabilized` (`DestabilizerBlockEntity`)      |
| Handle with Care | a package coming out of the Voidport it was sent to, within 16 blocks. A goal.                 | `package_arrived` (`VoidportBlockEntity`)       |
| Bring Everything | a contraption with Abyssal Glue in it below y -480 in the End, riding it or within 32 blocks. A challenge. | `glue_at_bottom` (`Strain`)          |

`AdvancementsClientGameTest` earns each one the way a player would, checks it was not there before, and takes pictures
of the tab.

## Replacing the placeholder art

- Blockbench projects of the blocks, with their textures, are in `models/` (see its README).
- Sampling Syringe: `textures/item/sampling_syringe.png` when full; `_empty`, `_25`, `_50` and `_75` are placeholders
  drained from it by `tools/syringe_textures.py`, which keeps repainted ones. `SyringeFill` picks one by its samples.
- Cloning Chamber: `models/block/cloning_chamber/frame.json` and `cloning_chamber_glass/panes.json`, each with one
  texture, from `cloning` in `tools/pressure_models.py` (keeps repainted ones). A full block in the pressure machines' iron:
  a plate below, one above with the copper opening for a pipe, four posts, and glass between them. The game draws the
  Unstable Matter in it, 13.5 px wide, from y 13 down to 3.
- Unstable Matter copies: `textures/entity/unstable_copy.png`, a 6x6 tile repeated over a texture the size of each mob's
  own, so an Unstable Matter pixel is a pixel of the mob (dark, nearly opaque). A placeholder from
  `tools/cloning_textures.py`, which keeps a repainted one.
- Unstable Matter: `textures/block/unstable_matter_still.png`
  (38 frames of 16x16) and `unstable_matter_flow.png` (32 frames of 32x32), 6 ticks a frame and interpolated, each with variants
  `_1.png` to `_7.png` that differ only in their specks. Neighbouring blocks in the world show different ones
  (`UnstableMatterFluidRenderHandler`), tanks and machines only the first. They are
  placeholders from vanilla's lava in `palettes/unstable_matter.gpl`, written by `tools/unstable_matter_textures.py` (keeps repainted ones). Bucket:
  `textures/item/bucket_of_unstable_matter.png`, vanilla's lava bucket with Unstable Matter in it, by the same tool. Stabilized Matter:
  `textures/item/stabilized_matter.png`, a lumpy clot with one glowing edge in the Unstable Matter palette, by the same tool. End Stone Dust:
  `textures/item/end_stone_dust.png`, a heap like the crystals' dusts in the colours of End stone, a placeholder from `tools/void_textures.py`.
- Palette for painting (GIMP `.gpl`, Aseprite loads it): `palettes/unstable_matter.gpl` for Unstable Matter (vanilla slimes keep their
  colours).
- Creative tab banners: `textures/gui/creative_banner_{vacuum,matter,below_void}.png`, matter in the Unstable Matter palette, the others
  in the void's, 16 frames of 162x18 (the width of the 9 item slots, a row high) one below the other. A banner moves while the mouse is
  on it. Keep the left third calm, the title goes there. Their border, a slot-like bevel as Aeronautics' banners have, is painted in.
  They come from `tools/banner_texture.py` (which keeps repainted ones). To repaint one, paint its `.aseprite` and run
  `python3 -B tools/export_sheets.py creative_banner_vacuum`. The titles are drawn over them by `CreativeBanner`, each in two colours, lit from above
  (`create_elsewhere.creative_banner.*` in `en_us.json`).
- The void: its blocks and items come from `tools/void_textures.py`, drawn by hand as letters in `tools/void_drawings.py`, in
  the colours of `palettes/void.gpl`. `*_glow` and `*_berries` are the parts that shine on their own, and `<crystal>_cluster_2`
  is the second of a cluster's two crossed planes. Blocks of crystal have closer shades than the clusters, because a wall of them
  gets loud. The metal follows the pressure machines. Models and other JSON come from `tools/void_data.py`. The texture tools
  keep repainted ones.
- Unstable Matter's particles: `textures/particle/unstable_matter_{crumb_0..3,spot_<colour>,core,edge}.png`, from `tools/matter_particles.py`
  (keeps repainted ones), in the Unstable Matter palette. Specks are crumbs of the fluid, one in five a spot of its colours, one in seven of
  those that rise. A drip or an arc is drawn from squares of `core` with an `edge` round all of them, and carries a spot or two.

## Development

```bash
bash gradlew build                                   # jar in build/libs
bash gradlew runClient                               # play, with JEI (-Pno_jei: without)
bash gradlew runClientGameTest -PhiddenTests         # scripted test + screenshots (build/run/clientGameTest/screenshots)
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=Cloning   # only the tests whose names contain these
bash gradlew runClientGameTest -PhiddenTests -PtestTicks=20   # at the game's own speed instead of up to 1000 ticks a second
bash gradlew runClientGameTest -PhiddenTests -PtestPart=2/4   # every fourth test class from the second on, like one of GitHub's machines
bash gradlew runClientGameTest -PhiddenTests -PponderSchematics -PonlyTest=PonderSchematics   # rebuild the Ponder schematics
bash gradlew runClientGameTest -PhiddenTests -PonlyTest=Load -Pload=all   # what many machines cost, ours beside Create's
                                                                    # (-Pload=dome,tank: some of them; -Pprofile=out.jfr: a profile too)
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
the item is listed in `client/ElsewhereTooltips.java`. A machine gets one short sentence, what it does. Ponder, goggles and JEI tell the rest. `TooltipClientGameTest` checks every one has a summary and no
line is too wide.

The Ponder scenes are in `src/client/.../client/ponder`, their schematics in `assets/create_elsewhere/ponder`.
`PonderSchematicsClientGameTest` builds each schematic in a test world and saves it there (only with
`-PponderSchematics`); change a layout there, not by hand.

`PlayWorldClientGameTest` builds a creative world to play-test negative pressure in (only with `-PplayWorld=<name>`): the
dragon dead, a platform at the main island's east edge with every pressure block in a few states, working lines,
condensers, Crystallization Chambers, a Rope Pulley over the void for each cable and chests of everything. The world lands
in `build/run/clientGameTest/saves`; copy it to `run/saves` to play it. `PonderClientGameTest` plays every scene, checks that
its texts are in `en_us.json` (if not, it writes the expected entries to `build/run/clientGameTest/ponder_lang.json`
and fails) and takes screenshots every 5 seconds.
