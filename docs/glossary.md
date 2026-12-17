# Glossary

Words used in this project. Names are temporary: a rename updates this list too.

## The mod

| Word            | Meaning                                                                                                                                           |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| Abyssal Pulley  | A pulley that lowers a hose into the void of the End and draws Gloam up into its tank, with rotation.                                             |
| Cloning Chamber | A block that grows Gloam copies of one mob, from a full Gloam Syringe, Gloam and rotation.                                                        |
| Droneport       | The block next to a packager that houses Gloam Drones and sends and takes in packages, in any dimension.                                          |
| Drone Flights   | The Display Link source on a Droneport: its drones out, like a train departure board.                                                             |
| Gel Cube        | A slime skin in a copper frame holding up to 8 buckets of one fluid. Empty Gel Cube when it holds none.                                           |
| Gloam           | The mod's dark matter: a near-black violet fluid from the End with streaks of colour. Drones burn it, the Cloning Chamber grows copies from it.   |
| Gloam copy      | A mob grown by the Cloning Chamber, drawn in Gloam. Half the drops, no breeding or trading, gives no samples.                                     |
| Gloam Drone     | A drone (the vanilla bee's shape in brass and andesite) that flies one stack between ports and to players.                                        |
| Gloam Gullet    | A pool over 3x3 blocks that sends packages to other Gullets, in any dimension: by address, or over a link.                                        |
| Gloam Siphon    | A Gullet for liquids: they go into the opening of a sender and come out of a receiver's spout, in any dimension.                                  |
| Gloam Syringe   | Takes samples from mobs, 30 of one kind, to set a Cloning Chamber's mob.                                                                          |
| Gloam Tether    | An item with up to 6 links: the Gloam Gullets on them bring its carrier packages, and it orders from the stock behind them.                       |
| Slime Sheet     | A slimeball pressed flat. Part of the Empty Gel Cube.                                                                                             |
| address         | A Droneport's or Gloam Gullet's name; packages addressed to it go there. `@PlayerName` sends to a player.                                         |
| blocked hatch   | A block on a Droneport's hatch: the port sends and takes nothing.                                                                                 |
| coat            | How a drone looks in a dimension: brass in the Overworld, red-hot brass in the Nether, purpur in the End. It changes coat going through a portal. |
| link            | Two items that link Gullets or Siphons: those with the same two send only to each other. A Gloam Tether holds up to 6. Code: `GulletChannel`.     |
| network         | The Stock Link network of the packager next to a Droneport.                                                                                       |
| postbox         | A receiving Gloam Gullet with the address `@Name` or `@*`: it takes packages for players who are away.                                            |
| sample          | One poke of a mob with the Gloam Syringe. Each mob gives one.                                                                                     |
| section         | A group of features around one theme, with its own creative tab banner: Droneworks, Elsewhere.                                                    |

## Working on it

| Word        | Meaning                                                                                                               |
| ----------- | --------------------------------------------------------------------------------------------------------------------- |
| Create Fly  | The Create build for Minecraft 26.3 on Fabric this mod depends on.                                                    |
| game test   | A scripted client run of the game that checks a feature and takes screenshots (`runClientGameTest`).                  |
| placeholder | Prototype art from a tool or a recolour, until the user repaints it in Aseprite.                                      |
| Ponder      | Create's in-game animated tutorials. None for now: the mechanics still change.                                        |
| preview     | An offline render of a block, item, entity or particle, without starting the game (`minecraft-block-entity-preview`). |
