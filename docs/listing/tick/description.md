**Heatsink: Tick** takes off the server tick work that other mods repeat for nothing, and fixes what a performance mod breaks in another mod. Each fix was found in a large Fabric modpack (over 500 mods), targets one mod, and was measured before and after.

Fabric · Minecraft 1.21.1 · server, and single player

## What it does

- **Extra Spell Attributes**: its dissolution check runs on every read of a creature's health and, with Origins installed, goes through the creature's powers each time. Heatsink: Tick lets it run only for creatures under the dissolution effect, the only ones it can change: the health is the same.
- **Origins (apoli)**: on every read of any attribute of any creature, apoli looks through the creature's attribute powers. When none of them changes that attribute, Heatsink gives the value straight away; otherwise apoli works as usual.
- **Origins (apoli)**, on every tick of every creature: apoli goes through the numbers of all inventory slots, and makes a new number object for most of them each time. Heatsink hands it a copy of that list whose numbers are made once.

Extra Spell Attributes and Origins give the same values as before. A creature with a power that does change an attribute costs a little more than before for that attribute; every other one, less.

## Fixed under a performance mod

- **BCLib** (BetterEnd, BetterNether): BCLib reseeds each feature a chunk's decoration places with a count kept in one place for the whole dimension. With C2ME, which decorates several chunks at once, the chunks share that count, so the same seed gives different ores, trees and plants at each launch. Heatsink: Tick keeps a count for each chunk being decorated: every chunk gets the seeds BCLib gives it on one thread, apart from two rare cases that are the same at every launch. In the modpack, with C2ME's nine workers, two launches of the same seed differed by about 8,070 blocks a chunk, and by about 385 with Heatsink: Tick (what still differs probably comes from other effects of decorating in parallel: a world is not yet identical from one launch to the next); chunk generation runs as fast as before.

New chunks then get BCLib's seeds as on one thread; in a world made before, chunks already generated stay as they are.

## Measured

In the modpack where they were found, in single player with Heatsink: Render installed in both cases, at a spawn with about 185 entities around: Extra Spell Attributes' health check took 5.4 % of the server thread, 1.0 % with Heatsink: Tick; apoli's attribute check 5.3 %, 1.1 % with it. The server's tick there fell from 23.7 ms to 20.5 ms in one game, and to 21.4 and 21.7 ms in two rounds of a second one (its third round had a 42 ms spike): 8 to 13 %. Places with fewer entities showed no measurable gain. apoli's slot walk took 3.0 % of the server thread over the whole test, 2.1 % with Heatsink: Tick 0.1.1. Expect the gain to depend on your pack.

## Safe by design

- A fix applies only when its mod is installed and its code still has the shape the fix needs. Otherwise the fix is skipped, the log says why, and the game runs as it would without Heatsink.
- Each fix that applies writes one line to the log: `patched <mod> <version>: ...`.
- Without Extra Spell Attributes, Origins or BCLib, Heatsink: Tick does nothing.

## Compatibility

Tested with Extra Spell Attributes 1.6.0 and Origins 1.13.0-pre.3 (apoli 2.12.0-pre.3), on Fabric Loader 0.20.1, in single player: in the modpack, and in a game with only those mods and their requirements. BCLib's fix: with BCLib 21.0.13 and C2ME 0.3.0+alpha.0.362, in the modpack.

## Packs

- Install it where the server runs: on a dedicated server, or on the client for single player. Players joining a server do not need it.
- MixinSquared, the library it uses, comes bundled with it: no dependency to install.
- LGPL-3.0-only: use it in any modpack.

## Feedback

Bugs and ideas: [GitHub issues](https://github.com/JordanOlivet/heatsink/issues). Source: [github.com/JordanOlivet/heatsink](https://github.com/JordanOlivet/heatsink).
