# Glossary

Words used in this project. Names are temporary: a rename updates this list too.

## The mod

| Word             | Meaning                                                                                                                                                                                |
| ---------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Abyssal Pulley   | A pulley that lowers a hose into the void of the End and draws Gloam up into its tank, with rotation.                                                                                  |
| Block of Gloam   | A solid-looking block that everything flies through and keeps its speed in. `gloam_block` in the code.                                                                                 |
| Bucket of Gloam  | A bucket full of Gloam. Opens a Gloam Gullet or a Gloam Siphon, or is poured out.                                                                                                      |
| Cairn            | A creature of the Steps: a pile of stones that walks while nobody looks and settles into a heap when looked at.                                                                       |
| Cairnlight       | The light that held up the stones of a Cairn, what it leaves.                                                                                                                         |
| Cloning Chamber  | A block that grows Gloam copies of one mob, from a full Sampling Syringe and Gloam.                                                                                                    |
| Coagulated Gloam | What half the Gloam copies leave when they die. A mixer turns it back into Gloam, and Gloam Gullets and Gloam Siphons are crafted with it.                                             |
| Deepbell         | The coral flower of the Steps. It glows.                                                                                                                                               |
| Deepbloom        | The coral light in the blossoms of the Steps and under their floating columns, a full block.                                                                                           |
| Deepgrass        | The forest green grass of the Steps.                                                                                                                                                   |
| Deepleaves       | The coral leaves of the blossoms in the Steps.                                                                                                                                         |
| Deeppetals       | Lilac petals on the ground of the Steps.                                                                                                                                               |
| Deepturf         | The forest green turf that covers the Steps, on Stepstone.                                                                                                                             |
| Duskbell         | The amber flower of the Spires. It glows.                                                                                                                                              |
| Duskbloom        | The amber light in the blossoms of the Spires, and the drops over their spikes, a full block.                                                                                          |
| Duskgrass        | The periwinkle grass of the Spires.                                                                                                                                                    |
| Duskleaves       | The amber leaves of the blossoms in the Spires.                                                                                                                                        |
| Duskpetals       | Rose petals on the ground of the Spires.                                                                                                                                               |
| Duskturf         | The periwinkle turf that covers the Spires, on Spirestone.                                                                                                                             |
| Fallen well      | The big ruin of the Ruins: a round tower with an Upwell, and a chest on a floating island above it.                                                                                    |
| Fallstone        | The ink blue stone of the Ruins.                                                                                                                                                       |
| Flickerbell      | The pink flower of the Ruins. It glows.                                                                                                                                                |
| Flickerbloom     | The pink light in the blossoms of the Ruins, a full block.                                                                                                                             |
| Flickergrass     | The teal grass of the Ruins.                                                                                                                                                           |
| Flickerleaves    | The pink leaves of the blossoms in the Ruins.                                                                                                                                          |
| Flickerpetals    | Apricot petals on the ground of the Ruins.                                                                                                                                             |
| Flickerturf      | The teal turf that covers the Ruins, on Fallstone.                                                                                                                                     |
| Gloam            | The mod's dark matter: a near-black violet fluid from the End with streaks of colour. The Cloning Chamber grows copies from it, a bucket of it opens a Gloam Gullet or a Gloam Siphon. |
| Gloam copy       | A mob grown by the Cloning Chamber, or one that gave a sample, drawn in Gloam. Half the drops, no breeding or trading, gives no samples.                                               |
| Gloam Gullet     | A pool over 3x3 blocks that sends packages to other Gullets, in any dimension: by address, or over a link.                                                                             |
| Gloam Siphon     | A Gullet for liquids: they go into the opening of a sender and come out of a receiver's spout, in any dimension.                                                                       |
| Gloam Tether     | An item with up to 6 links: the Gloam Gullets on them bring its carrier packages, and it orders from the stock behind them.                                                            |
| Gloamthorn       | A pointed stone on the spires of the Spires that sweats Gloam, whose drops rise.                                                                                                       |
| Sampling Syringe | Takes samples from mobs, 30 of one kind, to set a Cloning Chamber's mob.                                                                                                               |
| Spirestone       | The plum stone of the Spires.                                                                                                                                                          |
| Stepstone        | The pistachio stone of the Steps.                                                                                                                                                      |
| The Ruins        | A biome of the End's outer islands, with ruins that fall up. `the_ruins` in the code.                                                                                                  |
| The Spires       | A biome of the End's outer islands, with leaning spikes of stone that drips up. `the_spires` in the code.                                                                              |
| The Steps        | A biome of the End's outer islands, with hills of stone columns. `the_steps` in the code.                                                                                              |
| Unmaker          | A machine that takes items apart into what they were crafted from, with rotation and Gloam.                                                                                            |
| Upwell           | A block with a current on it that carries players, mobs and items up. The first one is found in a fallen well.                                                                         |
| address          | A Gloam Gullet's name; packages addressed to it go there. `@PlayerName` sends to a player.                                                                                             |
| blossom          | A tree of the End biomes, with a trunk of stone and a crown of leaves with lights in it.                                                                                               |
| link             | Two items that link Gullets or Siphons: those with the same two send only to each other. A Gloam Tether holds up to 6. Code: `GulletChannel`.                                          |
| postbox          | A receiving Gloam Gullet with the address `@Name` or `@*`: it takes packages for players who are away.                                                                                 |
| sample           | One poke of a mob with the Sampling Syringe. Each mob gives one, and turns into a Gloam copy.                                                                                          |
| section          | A group of features around one theme, with its own creative tab banner. One for now: Elsewhere.                                                                                        |

## Working on it

| Word        | Meaning                                                                                                               |
| ----------- | --------------------------------------------------------------------------------------------------------------------- |
| Create Fly  | The Create build for Minecraft 26.3 on Fabric this mod depends on.                                                    |
| game test   | A scripted client run of the game that checks a feature and takes screenshots (`runClientGameTest`).                  |
| placeholder | Prototype art from a tool or a recolour, until the user repaints it in Aseprite.                                      |
| Ponder      | Create's in-game animated tutorials, for the Gloam Gullet, Abyssal Pulley, Cloning Chamber and Sampling Syringe.      |
| preview     | An offline render of a block, item, entity or particle, without starting the game (`minecraft-block-entity-preview`). |
