**Heatsink: Tick** takes off the tick and world generation work that other mods repeat for nothing, on the server and, for code both sides run, on the client, and fixes what a performance mod breaks in another mod. Each fix was found in a large Fabric modpack (over 500 mods), targets one mod, and was measured before and after.

Fabric · Minecraft 1.21.1 · server, single player, and client

## What it does

- **Extra Spell Attributes**: its dissolution check runs on every read of a creature's health and, with Origins installed, goes through the creature's powers each time. Heatsink: Tick lets it run only for creatures under the dissolution effect, the only ones it can change: the health is the same.
- **Origins (apoli)**, attributes: on every read of any attribute of any creature, apoli looks through the creature's attribute powers. When none of them changes that attribute, Heatsink: Tick skips the search; otherwise apoli works as usual.
- **Origins (apoli)**, inventory: on every tick of every creature, apoli tries every inventory slot number of the game, about 113, and lists the creature's inventory powers. Heatsink: Tick tries only the equipment slots of a creature that has no others (the player, horses, villagers and the like keep the full walk), makes the slot numbers once, and skips the listing for a creature without any power.
- **Origins (apoli)**, the rest: apoli records a creature again each time its type is asked and lists the powers of creatures that hold none; on the client, it builds its check of a creature's pose twice a tick. Heatsink: Tick skips each of these where the answer is already known.
- **AdditionalEntityAttributes** (bundled in Medieval Origins, among others): each tick, a creature's hitbox size is worked out from six attribute lookups. Heatsink: Tick keeps the creature's attributes and works out the same size, to the last bit.
- **Accessories**: every question about a creature's accessories first checks that its slots are set up, a lookup in a cache. Heatsink: Tick keeps Accessories' yes for 50 ms, never a no. In a test game Accessories gave the same answer every time, 25 million compared; the slots of a creature nothing asks about for 30 s may be checked again up to 50 ms sooner than without Heatsink: Tick.
- **Better Combat**: on every read of a player's equipment, Better Combat looks up the weapons in both hands, which it needs only when the off hand is read. Heatsink: Tick lets it look only then.
- **Frostiful**: on every tick of every creature, Frostiful reads the block underfoot to see whether it skates on ice. Heatsink: Tick reads it only for a creature that wears skates.
- **Puffish's Biome Dither**: for each block of the surface, Biome Dither picks the biome of one of the nearby areas at random. Where all of them hold one biome, 82 % of these lookups in the modpack, Heatsink: Tick gives that biome at once.

Apart from BCLib's fix below and the 50 ms above, the targeted mods give the same answers as before. With Origins, a creature with a power that does change an attribute costs a little more than before for that attribute; every other one, less. With Frostiful, a creature's skates are now checked once more each tick, which costs less than the block read it saves.

## Fixed under a performance mod

- **BCLib** (BetterEnd, BetterNether): BCLib reseeds each feature a chunk's decoration places with a count kept in one place for the whole dimension. With C2ME, which decorates several chunks at once, the chunks share that count, so the same seed gives different ores, trees and plants at each launch. Heatsink: Tick keeps a count for each chunk being decorated: every chunk gets the seeds BCLib gives it on one thread, apart from two rare cases that are the same at every launch. In the modpack, with C2ME's nine workers, two launches of the same seed differed by about 8,070 blocks a chunk, and by about 385 with Heatsink: Tick (what still differs probably comes from other effects of decorating in parallel: a world is not yet identical from one launch to the next); chunk generation runs as fast as before.

New chunks then get BCLib's seeds as on one thread; in a world made before, chunks already generated stay as they are.

## Measured

In the modpack where they were found, in single player, one game before a fix and one after, back to back, unless said otherwise:

- Since 0.1.0, with Heatsink: Render in both games, at a spawn with about 185 entities around: Extra Spell Attributes' health check took 5.4 % of the server thread's time, 1.0 % with Heatsink: Tick; apoli's attribute check 5.3 %, 1.1 %. The server's tick fell from 23.7 ms to 20.5 ms in one game, and to 21.4 and 21.7 ms in two rounds of a second one (its third round had a 42 ms spike): 8 to 13 %. Places with fewer entities showed no measurable gain.
- New in 0.3.0, Origins and AdditionalEntityAttributes: about 6 more points of the server thread's time removed, summed over four measures of one game on each side; 0.9 of them, apoli's pose check, only where the client runs the server (single player).
- New in 0.3.0, Accessories, Better Combat and Frostiful: about 3.9 points of the render thread's time removed, and 0.7 of the server thread's, in one game with Heatsink: Tick's earlier fixes and one with these too, the profiler on in both. With Heatsink: Render 0.2.0's own fixes added in the same games, the frame rate rose by 2.1 % and the 1 % lows by 5.2 %, a gain one game on each side cannot tell apart from the difference between two games.
- New in 0.3.0, Puffish's Biome Dither: its lookups took 9.6 % of the time of C2ME's world generation threads, 3.2 % with the fix. The chunks generated per second did not change in that test, where something other than those threads' time held them back.

Expect the gain to depend on your pack.

## Safe by design

- A fix applies only when its mod is installed and its code still has the shape the fix needs. Otherwise the fix is skipped, the log says why, and the game runs as it would without Heatsink.
- Each fix that applies writes one line to the log: `patched <mod> <version>: ...`.
- Without any of the mods above, Heatsink: Tick does nothing.

## Compatibility

Tested on Fabric Loader 0.20.1, in single player, in the modpack, with Extra Spell Attributes 1.6.0, Origins 1.13.0-pre.3 (apoli 2.12.0-pre.3), AdditionalEntityAttributes 2.0.0, Accessories 1.1.0-beta.53, Better Combat 2.3.2, Frostiful 2.3.1, Puffish's Biome Dither 1.0.0, BCLib 21.0.13 and C2ME 0.3.0+alpha.0.362. Heatsink: Tick 0.1.0 was also run in a game with only Extra Spell Attributes, Origins and their requirements.

## Packs

- Install it where the server runs: on a dedicated server, or on the client for single player. Players joining a server do not need it; with it, their client gets the fixes of the code it runs too, all but Biome Dither's and BCLib's; those measured on its render thread are Accessories', Better Combat's, Frostiful's and apoli's pose check, in single player only.
- MixinSquared, the library it uses, and Heatsink: Core, the code both Heatsink mods share, come bundled with it: no dependency to install.
- LGPL-3.0-only: use it in any modpack.

## Feedback

Bugs and ideas: [GitHub issues](https://github.com/JordanOlivet/heatsink/issues). Source: [github.com/JordanOlivet/heatsink](https://github.com/JordanOlivet/heatsink).
