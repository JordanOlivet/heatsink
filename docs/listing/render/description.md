**Heatsink: Render** takes off the client's render thread work that other mods repeat for nothing. Each fix was found by profiling a large Fabric modpack (over 500 mods), targets one mod, and was measured before and after.

Fabric · Minecraft 1.21.1 · client only

## What it does

- **FancyMenu**: on every client tick, FancyMenu checks whether the MCEF browser library is installed. Without MCEF, each check failed again, at a cost. Heatsink keeps the first answer.
- **JourneyMap**: for each entity on its radar, JourneyMap checks whether it is a Cobblemon or a Pixelmon creature. When one of those mods is not installed, each check for it failed again. Heatsink keeps the first answer too, so the saving should grow with the number of entities around you.

The targeted mods give the same answers as before, only faster.

## Measured

In the modpack where they were found, these checks took 7 % of the render thread at the spawn; with Heatsink: Render, none. One game with it and one without, back to back, in three places: the 1 % lows rose by 5 to 17 %; the mean frame rate by 3 % at the spawn, 0 % in a forest and 9 % on a mountain top, where only the last stands out of the 5 % two games of the same pack can differ by. Expect the gain to depend on your pack.

## Safe by design

- A fix applies only when its mod is installed and its code still has the shape the fix needs. Otherwise the fix is skipped, the log says why, and the game runs as it would without Heatsink.
- Each fix that applies writes one line to the log: `patched <mod> <version>: ...`.
- Without FancyMenu or JourneyMap, Heatsink: Render does nothing.

## Compatibility

Tested with FancyMenu 3.8.1 and JourneyMap 6.0.0-beta.66, on Fabric Loader 0.20.1.

## Packs

- Client only: servers do not need it.
- No dependency, not even Fabric API.
- LGPL-3.0-only: use it in any modpack.

## Feedback

Bugs and ideas: [GitHub issues](https://github.com/JordanOlivet/heatsink/issues). Source: [github.com/JordanOlivet/heatsink](https://github.com/JordanOlivet/heatsink).
