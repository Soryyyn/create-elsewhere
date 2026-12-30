# Negative pressure (idea, only the dust of the comets is built)

The idea: negative pressure from the void is a resource the player brings home. Numbers are first guesses. Each part says
whose idea it is: the user's, or a suggestion still to be agreed.

This is the old plan. Since 2026-12-28 vacuum has a strength from 1 to 10 and an amount, and no unit. `docs/features.md` describes it.

## Pressure (the user's)

The deeper, the higher the negative pressure. At the very bottom of the void it is 10.

| Place         | Where          | Pressure (suggested values) | Crystal              |
|---------------|----------------|-----------------------------|----------------------|
| Overworld     |                | 0                           |                      |
| End islands   | above y 0      | 1                           | Littorite            |
| Shallows      | y 0 to -128    | 1 to 3                      | Pelagite             |
| Lightless     | y -128 to -320 | 3 to 6                      | Umbrite              |
| Event Horizon | y -320 to -512 | 6 to 10                     | Hadalite             |

It grows smoothly with depth, so deeper in a layer is worth more than its top (agreed).

## Crystals (the user's)

- Every layer has an ore of its own crystal, the End islands too. Mined, even with Silk Touch, it gives only its dust.
- The islands' crystal is Littorite, after the littoral zone, the shore: the islands are the shore of the void, and
  Pelagite, Umbrite and Hadalite follow the zones of the deep sea below it. It hangs in clusters under the edges of the
  islands, pointing down into the void, so mining it means leaning out over the drop. Suggested: pale chorus lilac.
- Dust grows into whole crystals in a crystallization chamber. The chamber needs negative pressure and water.
  It is one block, and can be stacked into a pillar up to 5 high, in which the crystal grows taller.
- Crystals make a cable that reaches the next layer: the islands' crystal one to the Shallows, Pelagite one to the
  Lightless, and so on. So each trip down brings back what the next one needs.
- The crystals should also go into other recipes. Open: which.
- Already built: comets are blocks of these crystals, and one in 20 leaves their dust.

The first negative pressure comes from home: a condenser in the Overworld makes it from heat and a potion. Which
potion is open. Without it the first cable would need a crystal that needs negative pressure that needs a cable.

Suggested:
- Create's rope ends at 384 blocks, so from an island at y 60 it only reaches -324. With our cables it can be as long as their
  layer needs.

## The lung (the user's)

- It fills with negative pressure where it hangs: the deeper, the more.
- The deeper it hangs, the shorter it may stay: 25 minutes divided by the pressure, so 25 minutes at 1, 5 at 5 and
  two and a half at 10. It was 10 minutes at first, but then a lung on a pulley burst on its way up from the bottom.
- If it stays longer, it implodes. Before that it creaks, and its gauge turns red (agreed).
- Negative pressure is moved and stored by blocks of its own, which work like Create's but move only pressure, no fluid
  and no items: vacuum lines, vacuum pumps and a Vacuum Tank that works like a fluid tank.
- Several machines working together turn negative pressure into SU, built like Create's steam engine. Their model is the
  Newcomen engine, the first steam engine, in which a vacuum pulled the piston (agreed). How is still to be worked out.

Suggested earlier and still open:
- Crafted with crystals from every layer.
- A full lung can be carried, so trains and Frogports bring power to any base. A boiler can't do that (a full
  one gives 294,912 SU, so more SU alone is no reason to dive).
- Lungs wear out, and crystals repair them.
- Two sets of lungs on one pulley keep a factory running: one is on the way while the other one gives.

## Cold

- Negative pressure freezes things. In a near vacuum water boils and freezes at once.
- Built: an imploding lung freezes the water within 3 blocks and frost-bites whoever is there.

## First lung (built, see docs/features.md)

Placeholder art, no crystals, names temporary. Numbers to tune by playing.

- Pressure: 0 outside the End, 1 on the islands (y 0 and up), then evenly deeper to 10 at y -512.
- The Void Lung fills in the void, below the islands, wherever it is: placed, or hanging on a contraption. At 10
  it is full in 30 seconds, just under the islands in 5 minutes. On the islands it does not fill, or nobody would dive.
- Strain: in the void it may stay 25 minutes divided by the pressure, added up over the way down and up. From three
  quarters it creaks, faster and faster, and from nine tenths it hisses. Then it implodes and is gone, with all it held.
  Out of the void its strain eases off within a minute. Setting it down in the void does not help.
- Mined, it keeps its pressure, so it can be carried home.
- The Atmospheric Engine turns the lung next to it into rotation: 64 RPM while it has pressure. A full lung runs it for
  5 minutes.
- Goggles show how full a lung is and how strained.
- It belongs to the blocks the void's pressure never breaks off a contraption.

Open: since the time down is 25 minutes divided by the pressure, one trip fills it the same at any depth, only faster
deeper. What else makes deeper worth more.

## The whole loop (being built, 2026-12-21)

The user asked for all of the above at once. Decided for it, to tune by playing:

- **Pressure** is counted in lungs: 1 is what a full Void Lung holds. Every block that holds some is a `PressureHolder`.
- **The way down**, one layer a trip:
  1. Overworld: a **Condenser** on a heat source (Create's heat: kindled, twice as fast seething) turns a Potion of
     Slow Falling (thin air) into 1 lung of pressure in 60 seconds, and gives the bottle back. It holds 2. (Changed since: it takes
     water and other potions too, and each makes vacuum of its own strength.)
  2. **Littorite** clusters hang under the edges of the islands, pointing down. Every crystal ore (Littorite on the
     islands, Pelagite in the Shallows, Umbrite in the Lightless, Hadalite in the Event Horizon) gives only its dust,
     even with Silk Touch. So do the comets' crystal blocks.
  3. A **Crystallization Chamber** grows dust into whole crystals (the shards): water, dust and pressure. It
     stacks into a pillar of up to 5, and a taller one grows a taller crystal, a shard for each block.
  4. **Cables.** In the End a Rope Pulley stops at y 0 unless it holds a cable: Littorite Cable reaches the
     bottom of the Shallows (-128), Pelagite Cable the Lightless (-320), Umbrite Cable the bottom (-512).
  5. **Void Lungs** (Littorite) are lowered on that rope and fill as they do now; down there is the next layer's ore.
- **Moving pressure:** vacuum lines connect holders; a vacuum pump, turned by a shaft, moves pressure from
  its back to its front, a lung a minute at 64 RPM, faster when faster; a Vacuum Tank holds 8 lungs. None of
  them takes fluid or items, and Create's pipes don't take pressure.
- **Engines** (the Newcomen idea): an Atmospheric Engine runs on the holder it touches or on what a pipe brings it; several
  engines on one tank work together.
- **The lung's gauge** turns red as it strains.
- **The look:** the vacuum lines, pumps and tanks are made of Create's industrial iron, as it is. Unstable Matter's dark ramp is kept for what
  comes from the void: recoloured into it, machines looked muddy. Pressure never shows as a fluid: the lilac core and
  glow read as a purple liquid, and the user did not want that (2026-12-21). It shows as a gauge on each side and frosted
  pipes while a pump pumps. Frost rising up the lungs and tanks read as dirt, and the lungs and tanks looked
  alike: now the lung is a round vessel with a lifting lug, the tank a drum between flanges, and the gauge one
  clean dial from 0 to 10. Since 2026-12-23 the lung is a bellows between two plates, with one output and one gauge.

## Made clear (the user's answers, 2026-12-21)

After play-testing the user found it unclear how the pipes, the pressure, the engine and the lung work, and the blocks
looked unfinished. "Pressure" meant two things (the void's 1 to 10, how fast a lung filled, and 0 to 1, how full
it was), so deeper was only faster, never worth more. Decided:

- **One number, 0 to 10** (changed since to a strength and an amount)**.** The void pulls with 1 just under the
  islands and 10 at the bottom. A lung is emptied
  until it pulls as hard as the void where it hangs, and keeps it. Deeper is stronger. What a holder holds is that number
  times its size (a lung 1, a tank 8).
- **Each crystal grows only at its layer's strength:** Littorite 1, Pelagite 3, Umbrite 6, Hadalite 10, what a lung brings
  from the deepest place the crystal grows.
- **Piston engine**, Newcomen's atmospheric engine: air pushes a piston into the vacuum, once for each turn of the shaft. It
  runs on the holder at its back, like Create's steam engine on its tank.
- **Its power grows with the strength**, like a boiler's level: 16 SU an RPM for each step its holder's gauge shows. It starts at
  1 and stops when the gauge falls to 0. It lets in a tenth of what a lung holds in
  30 seconds at any strength, so the bigger the holder, the longer it lasts.
- Suggested and taken: pumps squeeze many weak lungs into one strong holder, up to 10 (since changed: never harder than what the pressure came from); the condenser makes at most 1, as
  hard as it gets at home (since changed: up to 6, by its liquid). Strain is 25 minutes divided by the pull.
- **The look:** one clean gauge, the lung a round iron vessel with a lifting lug like a bathysphere, the tank a
  tank between two flanges. The pump stayed Create's, slimmed to the thinner pipe, with no arrow.
- **Ponder scenes** for every pressure block, once it is reworked.

## Order

1. The weather of the End. This is done.
2. A first lung with placeholder art and no crystals: lower it, watch it fill, pull it up in time, run a machine with it. Done, to play-test.
