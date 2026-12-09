# Accepted ideas

Ideas we agreed to build. Each one moves to the README once it's in the mod.

## Wax Cylinder

Record a machine by driving it once, then replay it forever. Vanilla only uses wax to stop copper from oxidizing; real
beeswax was also the first sound recording medium (Edison's wax cylinders).

- **Problem:** Create lets you drive cranes, gantries and pulleys by hand with the Linked Controller, but turning that
  into automation takes redstone timers or the Sequenced Gearshift, which only knows a few simple steps.
- **Recorder:** drive the machine with a Linked Controller while the Recorder writes the Redstone Link signals, with
  their timing, onto a blank wax cylinder (made from beeswax).
- **Cylinder Player:** plays a cylinder back on a loop and sends the same Redstone Link signals in the same rhythm.
  It's turned by rotation: faster RPM plays faster, like a real phonograph.
- **Copies:** a press copies a recorded cylinder onto a blank one, the way records were pressed.
- **Uses:** pick-and-place cranes, multi-step gantry cycles, drawbridges, light shows, moving statues.
- **Real-world precedent:** "teach mode" for factory robot arms: an operator moves the arm by hand once and it
  repeats the motion.
- **Similar mods:** none for Create. Capture & Playback (Fabric) records and replays redstone, but not Create's
  Redstone Links or the Linked Controller.
