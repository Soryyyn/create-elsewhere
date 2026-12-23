# Progression

The planned way from the edge of the End's islands down to the bottom of the void, agreed with the user on 2026-12-21.
The Decompressor and the advancements are built. What is still open is at the end. `docs/features.md` describes what is built today.

## The idea

Lungs go down first, on ropes, and bring pressure back up. The pressure from each depth grows the crystal that makes the
rope to the next depth. The player follows in a Void Dome. Only lungs from the bottom pull -10 atm, and only -10 atm turns
ender pearls into Unstable Matter, which makes the otherworldly things.

## The ladder

```
 y > 0    1 Edge            Littorite, Condenser, first shards
                            -> Void Lung, Atmospheric Engine, Littorite Rope
 0..-64   2 Under           Driftsilver, Plumbglobes, Pelagite
                            -> Void Dome, the ticket down
 -64      the void is lethal from here, except inside a dome
 -128     3 Lightless       Umbrite, diggings
                            -> Umbrite shards, Umbrite Rope
 -320     4 Event Horizon   Hadalite, ruins, Singularity
                            -> lungs come back at -10 atm
 home     5 Unstable        Decompressor: pearls + -10 atm
                            -> Unstable Matter
```

| Stage            | Where                     | How the player gets there                                       | Found there                                         | Made there                                                         | Opens                                                                  |
|------------------|---------------------------|-----------------------------------------------------------------|-----------------------------------------------------|--------------------------------------------------------------------|------------------------------------------------------------------------|
| 1 Edge           | island edges, above y 0   | walking, leaning out over the drop                              | Littorite clusters (dust)                           | Condenser (-1 atm from potions), Crystallization Chamber, Littorite shards | Void Lung, Atmospheric Engine (1024 SU at -1 atm), Littorite Rope      |
| 2 Under          | y 0 to -64, no dome needed | a Rope Pulley gondola to y 0, then a Littorite Rope              | Driftstone, Driftsilver, Plumbglobes, Pelagite, huts | Mooring Iron, Void Dome; lungs at -128 bring -3 atm: Pelagite shards | going below -64, Pelagite Rope                                         |
| 3 Lightless      | -128 to -320              | a dome on the gondola, built of void blocks (they withstand the pressure) | Umbrite, diggings, Lost Rigs                        | lungs at -320 bring -6 atm: Umbrite shards                         | Umbrite Rope                                                           |
| 4 Event Horizon  | -320 to -512              | the Umbrite Rope                                                 | Hadalite, ruins (Stabilized Matter, diamonds), the Singularity | lungs at the bottom bring -10 atm: Hadalite shards                 | Resonator, Phaser, Singularity, Heart, Gravity Inverter, 10240 SU engines |
| 5 Unstable       | anywhere                  | -10 atm brought up                                               |                                                     | Decompressor: Unstable Matter                                      | Abyssal Glue (any block can go down), cloning, Block of Unstable Matter |

- **The Void Dome needs no Unstable Matter.** Everything in it (Driftsilver, an ender pearl, a Plumbglobe, Mooring Iron,
  a shaft) comes from above -64, where the void is not lethal yet.
- **Gondolas** below -64 are built from void blocks, which withstand the void's pressure. Abyssal Glue, made with Unstable
  Matter, later lets any block go down.
- **Engines** grow with depth: a lung from under the islands gives 1024 SU, one from the bottom 10240.

## The Decompressor

A machine over a Basin, joined to a vacuum line. Ender pearls go into the Basin, its hood slams down on it at -10 atm, and
Unstable Matter is left in the Basin. Each stroke uses up some of the vacuum. No rotation, like the Condenser. It is made
with Hadalite, so only a player who has reached the Event Horizon can build one. It replaced the Bell Jar on 2026-12-22.

Built: a stroke makes 100 mB from a pearl in 5 seconds and uses up a lung's 1 atm. It pulls from a full -10 atm until the
gauge falls below -10, then waits until it is full again (`docs/features.md`, Negative pressure).

## What has to change

1. **The dark matter is renamed Unstable Matter**, all the way. Done.
2. **The Decompressor** is the only source of Unstable Matter. Built.
3. **The Abyssal Pulley goes.** Done.
4. **The Crystallization Chamber no longer needs Stabilized Matter.** Otherwise the first shard needs it, and it comes
   only from the ruins or from cloning, which needs Unstable Matter. Done.
5. **Pumps keep squeezing** weak holders into a strong one, so a Vacuum Receiver can still be filled to -10 atm. That
   also lets -1 atm from Condensers or shallow lungs reach -10, so the dive is gated by crystals instead: Hadalite dust
   only comes from the Event Horizon, and the Decompressor is made with Hadalite.
6. **The Heart and the Gravity Inverter** need Stabilized Matter, so they come with the ruins, not the Shallows. Done.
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
| Rock Bottom      | bringing a lung up from the bottom, at -10 atm |
| Unstable         | making Unstable Matter with a Decompressor  |
| Bring Everything | a contraption with Abyssal Glue at the bottom |

## Decided along the way

- Pumps keep squeezing. A pump that could not make pressure deeper would only even out its two sides, and a receiver
  could then never be filled to -10 atm. The Decompressor's recipe gates Unstable Matter instead.
- The advancements are the nine above.
- Stages after Unstable Matter are left open for now.
