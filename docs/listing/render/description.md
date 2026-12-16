**Heatsink: Render** takes off the client's render thread work that other mods repeat for nothing. Each fix was found by profiling a large Fabric modpack (over 500 mods), targets one mod, and was measured before and after.

Fabric · Minecraft 1.21.1 · client only

## What it does

- **FancyMenu**: on every client tick, FancyMenu checks whether the MCEF browser library is installed. Without MCEF, each check failed again, at a cost. Heatsink keeps the first answer.
- **JourneyMap**: for each entity on its radar, JourneyMap checks whether it is a Cobblemon or a Pixelmon creature. When one of those mods is not installed, each check for it failed again. Heatsink keeps the first answer too, so the saving should grow with the number of entities around you.
- **Cosy Critters**: for each block the client animates, about 1,300 a tick, Cosy Critters looks up the block's biome before it checks whether it is night, when its moths can appear. By day, Heatsink: Render skips the lookup.
- **Cobblemon, with ModernFix**: for each item Cobblemon draws flat (Poké Balls, Pokédexes and others, in a menu or a frame), Cobblemon asks for its flat model, which ModernFix builds again on each request. Heatsink: Render keeps each model until the next resource reload.
- **Wavify**: every half second, Wavify walks the water around you to find river spots for its waves, and checks the biome of each spot and of its eight neighbours, most of them shared with the next spot. Heatsink: Render checks each spot once per walk.
- **Atmosfera**: for each of its forty ambient sounds, each tick, Atmosfera finds the sound's volume setting in a list sorted by the settings' names in your language, and translates those names again at each comparison. Heatsink: Render keeps each translated name until the language changes.

The targeted mods give the same answers and draw the same models as before, only faster.

## Measured

In the modpack where they were found, in three places:

- In one game without Heatsink: Render and one with it, back to back, FancyMenu's and JourneyMap's checks took 7 % of the render thread at the spawn; with Heatsink: Render, none. The 1 % lows rose by 5 to 17 %; the mean frame rate by 3 % at the spawn, 0 % in a forest and 9 % on a mountain top, where only the last stands out of the 5 % two games of the same pack can differ by.
- New in 0.2.0, in one game with Heatsink: Render 0.1.0's fixes and one with 0.2.0's, back to back, the profiler on in both, on another machine, the share of the render thread's time each targeted code took before and after: Cosy Critters' moth check 2.6 %, none; Cobblemon's flat models 2.05 %, 0.05 %; Wavify's walk 2.8 %, 1.2 %; Atmosfera's volumes 0.86 %, 0.49 %. With Heatsink: Tick 0.3.0's fixes of the client in the same games, the render thread's share of all these fell from 13.1 % to 2.7 %, and the frame rate rose by 2.1 % and the 1 % lows by 5.2 %, a gain one game on each side cannot tell apart from the difference between two games.

Expect the gain to depend on your pack.

## Safe by design

- A fix applies only when its mod is installed and its code still has the shape the fix needs. Otherwise the fix is skipped, the log says why, and the game runs as it would without Heatsink.
- Each fix that applies writes one line to the log: `patched <mod> <version>: ...`.
- Without any of the mods above, Heatsink: Render does nothing.

## Compatibility

Tested on Fabric Loader 0.20.1, in the modpack, with FancyMenu 3.8.1, JourneyMap 6.0.0-beta.66, Cosy Critters 0.3.3, Cobblemon 1.8.4 with ModernFix 5.25.1, Wavify 1.5.0 and Atmosfera 2.7.2.

## Packs

- Client only: servers do not need it.
- No dependency to install, not even Fabric API: MixinSquared, the library it uses, and Heatsink: Core, the code both Heatsink mods share, come bundled with it.
- LGPL-3.0-only: use it in any modpack.

## Feedback

Bugs and ideas: [GitHub issues](https://github.com/JordanOlivet/heatsink/issues). Source: [github.com/JordanOlivet/heatsink](https://github.com/JordanOlivet/heatsink).
