# Progression

The planned way from the first vacuum at home down to the bottom of the void, agreed with the user on 2026-12-21. It began at the edge
of the End's islands at first. Since 2026-12-27 it begins at home, as a Hull Casing can be made from deepslate.
The Destabilizer and the advancements are built. What is still open is at the end. `docs/features.md` describes what is built today.

## The idea

Lungs go down first, on a Rope Pulley, and bring pressure back up. The pressure from each depth grows the crystal that makes the
cable to the next depth. The player follows in a Void Dome, or for a short time with a Potion of Void Resistance. Only lungs from the bottom pull 10 VU, and only 10 VU turns
ender pearls into Unstable Matter, which makes the otherworldly things.

## The ladder

```
 home     0 Start           Hull Casing from deepslate, Condenser
                            -> 1 VU, Vacuum Pump, Vacuum Tank, Intake
 y > 0    1 Edge            Littorite, first shards
                            -> Void Lung, Atmospheric Engine, Littorite Cable
 0..-64   2 Under           Driftsilver, Plumbglobes, Pelagite
                            -> Void Dome, the ticket down
 -64      the void is lethal from here, except inside a dome
          or with a Potion of Void Resistance
 -128     3 Lightless       Umbrite, diggings
                            -> Umbrite shards, Umbrite Cable
 -320     4 Event Horizon   Hadalite, ruins
                            -> lungs come back at 10 VU
 home     5 Unstable        Destabilizer: pearls + 10 VU
                            -> Unstable Matter
```

| Stage            | Where                     | How the player gets there                                       | Found there                                         | Made there                                                         | Opens                                                                  |
|------------------|---------------------------|-----------------------------------------------------------------|-----------------------------------------------------|--------------------------------------------------------------------|------------------------------------------------------------------------|
| 0 Start          | the Overworld, and the Nether for the potion | already there                                | deepslate, dried kelp, honey                        | Hull Casing (an Iron Sheet on deepslate), Condenser (1 VU from Potions of Slow Falling), Vacuum Pump, Vacuum Tank, Vacuum Canisters | an Intake that reaches one block, and the VU for the first shards |
| 1 Edge           | island edges, above y 0   | walking, leaning out over the drop                              | Littorite clusters (dust)                           | Crystallization Chamber, Littorite shards | Void Lung, Atmospheric Engine (1024 SU at 1 VU), Littorite Cable      |
| 2 Under          | y 0 to -64, no dome needed | a Rope Pulley gondola to y 0, then a Littorite Cable              | Driftstone, Driftsilver, Plumbglobes, Pelagite, huts | Void Dome; lungs at -128 bring 3 VU: Pelagite shards | going below -64, Pelagite Cable                                         |
| 3 Lightless      | -128 to -320              | a dome on the gondola, built of void blocks (they withstand the pressure) | Umbrite, diggings, Lost Rigs                        | lungs at -320 bring 6 VU: Umbrite shards                         | Umbrite Cable                                                           |
| 4 Event Horizon  | -320 to -512              | the Umbrite Cable                                                 | Hadalite, ruins (Stabilized Matter, diamonds) | lungs at the bottom bring 10 VU: Hadalite shards                 | the Destabilizer, 10240 SU engines |
| 5 Unstable       | anywhere                  | 10 VU brought up                                               |                                                     | Destabilizer: Unstable Matter                                      | Abyssal Glue (any block can go down), Matter Cells for cloning, Voidports and the rig |

- **The Void Dome needs no Unstable Matter.** Everything in it (Driftsilver, an ender pearl, a Plumbglobe, Hull Casing,
  a shaft) comes from above -64, where the void is not lethal yet.
- **Machine parts.** Airtight Seals, One-Way Valves and Leather Pressure Indicators are made of things from the overworld. Valves and indicators
  take a Deployer, so the first Void Lung, Vacuum Pump and Vacuum Tank come after Create's brass. Driftsilver Sheets come from the Shallows.
  Matter Cells take Unstable Matter, so the Cloning Chamber, the Voidport and the Foot Valve come after the Destabilizer. Stabilized Matter from the
  ruins gives a little of it before that.
- **The Potion of Void Resistance** is the way down without a dome, for a short time: an Awkward Potion and Umbrite Dust. The
  dust comes from the Lightless, so the first trip there takes a dome. The potion runs out as many times faster as VU pull,
  so it lasts minutes in the Lightless and less than one at the bottom.
- **Crystals can be farmed at home.** Crushing Wheels turn a shard into 1 dust, half the time 2, and a Crystallization Chamber
  grows each into a shard again. The first dust still comes from its layer, and so does the VU to grow it.
- **Stabilized Matter can be made at home.** Crushing Wheels grind End stone into End Stone Dust, and a mixer sets 100 mB of
  Unstable Matter with 4 of it. A Voidport uses up one for every package, so a busy one needs a line of its own. Copies still leave it too.
- **Gondolas** below -64 are built from void blocks, which withstand the void's pressure. Abyssal Glue, made with Unstable
  Matter, later lets any block go down.
- **Engines** grow with depth: a lung from under the islands gives 1024 SU, one from the bottom 10240.
- **The rig** ends the trips with lungs, so it comes last and costs the most. A Foot Valve hangs at the end of a vacuum line, a gondola lays
  the line, and cables along it hold it down to the bottom, one for every 16 blocks. One valve at the bottom keeps ten engines at full strength. The
  valve carries the price: 21 Mechanical Crafters, 6 Stabilized Matter, 4 Matter Cells, 8 Driftsilver Sheets and a
  Void Lung. The line to the bottom is about 510 pieces, with 255 Airtight Seals in them (16 buckets of Honey), and 32 cables, of which 4 shards and a Lead make 4.

## The Destabilizer

A machine over a Basin, joined to a vacuum line. Ender pearls go into the Basin, its hood slams down on it at 10 VU, and
Unstable Matter is left in the Basin. Each stroke uses up some of the vacuum. No rotation, like the Condenser. It is made
with Hadalite, so only a player who has reached the Event Horizon can build one. It replaced the Bell Jar on 2026-12-22.

Built: a stroke makes 100 mB from a pearl in 5 seconds and uses up a lung's 1 VU. It also turns 16 cobblestone into End stone or 16 obsidian into Crying obsidian. It pulls from a full 10 VU until the
gauge falls below 10, then waits until it is full again (`docs/features.md`, Negative pressure).

## What has to change

1. **The dark matter is renamed Unstable Matter**, all the way. Done.
2. **The Destabilizer** is the main source of Unstable Matter. Built.
3. **The Abyssal Pulley goes.** Done.
4. **The Crystallization Chamber no longer needs Stabilized Matter.** Otherwise the first shard needs it, and it comes
   only from the ruins or from Unstable Matter. Done.
5. **Pumps never make pressure stronger than its source.** Condensers fill anything to 1 VU, and only lungs from the
   bottom of the void reach 10, so a Destabilizer needs somebody or something down there again and again. Many lungs from
   one depth still fill a big Vacuum Tank. Done.
6. **The lost machines go**, all but the Void Dome: the pressure machines took their place. The branch `archive/creatures` still
   has them. Done.
7. **Advancements**, in a tab of their own. Built (`docs/features.md`, Advancements).
8. **The Gullet, Siphon and Tether are archived** on the branch `archive/gullet`, to come back later.
9. **The creatures of the void are archived** on the branch `archive/creatures`, with the Lights Out advancement, to come
   back later.

## Advancements

Built: what grants each, and their triggers, are in `docs/features.md` (Advancements).

| Advancement      | For                                         |
|------------------|---------------------------------------------|
| Over the Edge    | mining Littorite                            |
| Seed Crystal     | growing a shard                             |
| Under the World  | going below y 0                             |
| Air Pocket       | standing in a Void Dome's bubble below -64  |
| Lightless        | reaching the Lightless                      |
| Event Horizon    | reaching the Event Horizon                  |
| Rock Bottom      | bringing a lung up from the bottom, at 10 VU |
| Unstable         | making Unstable Matter with a Destabilizer  |
| Bring Everything | a contraption with Abyssal Glue at the bottom |

## Decided along the way

- Pumps push until the front pulls as hard as the pressure's source did, not only until both sides are even. So lungs from
  the bottom fill a tank to 10 VU and end up empty. At first pumps squeezed any weak pressure up to 10; then the
  deep void was needed only once, for the Destabilizer's Hadalite.
- The advancements are the nine above.
- Stages after Unstable Matter are left open for now.
