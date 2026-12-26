# Create: Elsewhere

A Create addon for Fabric 26.3 (Create Fly). `docs/features.md` describes what is built, `docs/glossary.md` the words
we use. Ideas, features, bugs and art to do are GitHub issues: `docs/workflow.md` says how to pick one up and take it
through its pull request. For 26.3, Create and Fabric APIs, builds and game tests, use the `create-addon` skill.

## Working in this repo

- **An issue is built on its own branch, in a worktree, and goes to `main` through a pull request** with
  `Closes #<issue>`. The user merges. Only small things go straight to `main` (`docs/workflow.md`).
- **Stage only your own files.** Run `git status --short` first, then `git add <paths>`. Never `git add -A` or
  `git add .`: the user works in the same tree (Blockbench models under `models/`, Aseprite files next to textures),
  and `-A` once pushed their unfinished Apiary remodel. Anything under `models/` is the user's unless you made it in
  this session.
- **Game tests:** `bash gradlew runClientGameTest -PhiddenTests -PonlyTest=<Class>[,<Class>]`, only new test classes
  and the ones whose tests use the feature you changed. Leave the rest out. They run at up to 1000 ticks a second
  (`-PtestTicks=20` for normal speed), so wait in ticks, never in real time. Every test starts with hotbar, hand and
  chat hidden; `Hud.shot` takes a picture that has them. Screenshots land in
  `build/run/clientGameTest/screenshots`. The full suite runs on GitHub Actions on every pull
  request, not on `main` (`.github/workflows/tests.yml`, about 8 minutes: `runServerSmoke`, where a dedicated
  server boots with the mod and stops, and the client game tests split over four machines); `/bump` runs it on `main`
  before a release.
- **Names are temporary.** Every item and block name can still change. A rename goes all the way: the registry id,
  classes, fields, packages, file names (textures, `.aseprite`, models, blockstates, recipes), lang keys, data
  components and tags, tests, tools and docs (the glossary too). Search the old name before you finish; none of it
  stays. Worlds made with the old id lose those items, which is fine until a release.
- **Ponder:** no new Ponder scenes until the user asks, the mechanics still change. Keep the existing ones. When
  asked: short texts, colored boxes (`.colored(PonderPalette.X)`).
- **Looks:** show a block or entity with the `minecraft-block-entity-preview` skill (offline render). Launch the game
  (`launch-client`) only to play-test or for in-world behaviour. `runClient` includes JEI and MezzConfig (`-Pno_jei`
  leaves them out); game tests never do.
- **Sodium:** All of the mod should work with sodium installed on the client.

## Art

- Palettes in `palettes/`: `unstable_matter.gpl` for Unstable Matter (the mod's dark matter: a near-black violet ramp
  and four streak colours). A copy is in Aseprite's palette folder. New palettes go to both places.
- Placeholder art uses the palettes, hue-shifted, and starts from the closest vanilla or Create texture.
- The user repaints placeholders in Aseprite: keep the `.aseprite` next to the `.png`.
- Placeholders are prototype art: the user replaces most of them later. Make one, render it, show it to the user. Don't
  look at it, critique it or iterate on it yourself first.
- Sounds: `docs/sounds.md` says how ElevenLabs takes become sounds, and the credit a release owes ElevenLabs.
