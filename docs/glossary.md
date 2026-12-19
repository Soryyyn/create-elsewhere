# Glossary

Words used in this project. Names are temporary: a rename updates this list too.

## The mod

| Word                     | Meaning                                                                                                                                                                                |
| ------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Abyssal Pulley           | A pulley that lowers a hose into the void of the End and draws Gloam up into its tank, with rotation.                                                                                  |
| Block of Gloam           | A solid-looking block that everything flies through and keeps its speed in. `gloam_block` in the code.                                                                                 |
| Bucket of Gloam          | A bucket full of Gloam. Opens a Gloam Gullet or a Gloam Siphon, or is poured out.                                                                                                      |
| Cloning Chamber          | A block that grows Gloam copies of one mob, from a full Sampling Syringe and Gloam.                                                                                                    |
| Coagulated Gloam         | What half the Gloam copies leave when they die. A mixer turns it back into Gloam, and Gloam Gullets and Gloam Siphons are crafted with it.                                             |
| Drifting Rubble          | Pieces of Fallstone Bricks that hang in the air. They can be stood on.                                                                                                                 |
| Fallstone                | The dark grey stone of the Ruins. Bricks, tiles, pillars and more are made from it.                                                                                                    |
| Flickergrass             | The glowing grass of the Ruins, one or two blocks high. Its colour depends on where it grows.                                                                                          |
| Flickerturf              | The ground of the Ruins: Fallstone with glowing grass on top, in the colour of the place.                                                                                              |
| Fraying Fallstone Bricks | Fallstone Bricks whose upper half comes apart into cubes.                                                                                                                              |
| Gloam                    | The mod's dark matter: a near-black violet fluid from the End with streaks of colour. The Cloning Chamber grows copies from it, a bucket of it opens a Gloam Gullet or a Gloam Siphon. |
| Gloam Gullet             | A pool over 3x3 blocks that sends packages to other Gullets, in any dimension: by address, or over a link.                                                                             |
| Gloam Siphon             | A Gullet for liquids: they go into the opening of a sender and come out of a receiver's spout, in any dimension.                                                                       |
| Gloam Tether             | An item with up to 6 links: the Gloam Gullets on them bring its carrier packages, and it orders from the stock behind them.                                                            |
| Gloam copy               | A mob grown by the Cloning Chamber, or one that gave a sample, drawn in Gloam. Half the drops, no breeding or trading, gives no samples.                                               |
| Glyph Fallstone          | Fallstone with a glyph on each side that lights up when a player comes near.                                                                                                           |
| Islet                    | A small piece of ground that hangs in the sky of the Ruins.                                                                                                                            |
| Risevine                 | A glowing vine of the Ruins that grows upward and can be climbed.                                                                                                                      |
| Sampling Syringe         | Takes samples from mobs, 30 of one kind, to set a Cloning Chamber's mob.                                                                                                               |
| Seamlit Fallstone        | A pillar of Fallstone with a line of light in it, in the colour of one of the big ruins.                                                                                               |
| The Ruins                | A biome of the End's outer islands, full of ruins that fall up. `the_ruins` in the code.                                                                                               |
| Upwell                   | A block with a current on it that carries players, mobs and items up. Found in fallen wells.                                                                                           |
| Voidglass                | A glass that shows stars. Blocks next to each other are one window.                                                                                                                    |
| address                  | A Gloam Gullet's name; packages addressed to it go there. `@PlayerName` sends to a player.                                                                                             |
| link                     | Two items that link Gullets or Siphons: those with the same two send only to each other. A Gloam Tether holds up to 6. Code: `GulletChannel`.                                          |
| postbox                  | A receiving Gloam Gullet with the address `@Name` or `@*`: it takes packages for players who are away.                                                                                 |
| sample                   | One poke of a mob with the Sampling Syringe. Each mob gives one, and turns into a Gloam copy.                                                                                          |
| section                  | A group of features around one theme, with its own creative tab banner. One for now: Elsewhere.                                                                                        |

## Working on it

| Word        | Meaning                                                                                                               |
| ----------- | --------------------------------------------------------------------------------------------------------------------- |
| Create Fly  | The Create build for Minecraft 26.3 on Fabric this mod depends on.                                                    |
| game test   | A scripted client run of the game that checks a feature and takes screenshots (`runClientGameTest`).                  |
| placeholder | Prototype art from a tool or a recolour, until the user repaints it in Aseprite.                                      |
| Ponder      | Create's in-game animated tutorials, for the Gloam Gullet, Abyssal Pulley, Cloning Chamber and Sampling Syringe.      |
| preview     | An offline render of a block, item, entity or particle, without starting the game (`minecraft-block-entity-preview`). |
