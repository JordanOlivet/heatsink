# R-16: why Wildcrest decorates differently at each launch

## Plan

Goal: find what makes Wildcrest place its decoration (ore blobs, trees, plants) elsewhere at each launch from the same seed, while the biomes stay and the terrain's height moves in a few percent of its columns (R-12, `docs/journal/2026-12-13-r12-density-function-compiler.md`), and whether a world can be made reproducible for the parity checks of R-3 and R-13.

Approach:

1. Read the kept worlds of R-12 block type by block type: what keeps its place between two launches and what does not.
2. A feature's random is seeded by the world seed, the chunk and the feature's index in its decoration step; that index comes from the order of the generator's possible biomes. A diagnostic mod, `tools/worldgen-probe`, writes that order for each dimension at the server's start; two launches compared show whether it moves.
3. Then the next cause that fits, one test at a time, each with two launches.

Test level: the probe's logic (the report's lines and digests) has unit tests, run by the check; the probe itself ran in two games of the chunks bench (`--add-mod`). The tests were seen failing with a planted bug, a digest over the sorted names: the order test failed (`3 tests completed, 1 failed`); the two others hold the lines' and the summary's form, written before the code.

## Which blocks keep their place

`tools/bench/worlddiff.py`'s reader, on 600 chunks of the two reference games `run-1` and `run-2` of `2026-12-13-2138`: for each block type, 2 x the blocks at the same place in both over the blocks in either (1.0 when the same seed places it).

- At 0.86 to 1.00: what the noise, the surface rules and the structures place: lava (the aquifers), terracotta, grass block, Nature's Spirit's pink sandstone, kaolin, sandy soil and travertine, sandstone, stone and tuff bricks, polished tuff.
- At 0.03 to 0.55: every decoration feature, the game's as much as the mods': the ores of every mod (coal 0.23, iron 0.30, diamond 0.29, Mekanism's, Mythic Metals', Krios'), the stone blobs (tuff, andesite, diorite, granite, gravel at 0.33 to 0.36), the trees (jungle log 0.03, oak leaves 0.37, spruce leaves 0.51), vines, grass, seagrass 0.45, kelp 0.54, sculk, clay, the geodes' amethyst.

Those two games ran with the compiler off, on the template of 01:35; the games below ran with it on, on the template of 23:19.

## The order of the biomes and features

The probe (`tools/worldgen-probe`, Heatsink: Worldgen Probe 0.1.0, a development tool, not released) ran in two chunks games (`2026-12-13-2325`, `2026-12-13-2331`; its files in each run's `worldgen-probe/`). 20 dimensions; 16 the same in both games, 4 not:

| Dimension | Biomes | What moves |
|-----------|--------|------------|
| Overworld | 186, the same set | the 16 biomes of Blooming Nature; in steps 4 and 5, only Blooming Nature's 24 features; the ores' step (6) and the vegetation's (9) keep their order |
| The End | 27, the same set | 26 biomes (BetterEnd, Biomes O' Plenty, the game's); in the vegetation's step 104 of 111 features |
| The Nether | 32, the same set | 28 biomes (BetterNether, Biomes O' Plenty, the game's); 78 of 109 vegetation features, 31 of 59 underground decorations |
| The Bumblezone | 9, the same set | its 9 biomes, 16 features |

So the biome order does move from one launch to the next, and with it the seeds of those dimensions' decoration; but in the overworld it moves only Blooming Nature's own features, and the overworld's ores and trees, which vary everywhere, keep their index. Their variation has another cause.

## One worker

Two chunks games with C2ME on one worker (`--change config/c2me.toml:globalExecutorParallelism=1`; the game's log: `Config globalExecutorParallelism changed from 9 to 1`), `2026-12-13-2339` and `2026-12-13-2344`, on the template made with the compiler on (R-12):

- Every decoration feature keeps its place: tuff 1.000, andesite 0.993, diorite and granite 0.998, coal ore 0.965, iron ore 0.999, Mekanism's ores 0.997 to 1.000, oak leaves 0.975, kelp 0.997, amethyst 1.000; vines 0.916, short grass 0.948 and cobblestone 0.726 the least.
- `worlddiff`: of 2155 chunks full in both, 1372 identical; 783 differ by 165832 blocks, about 77 a compared chunk; no biome, no structure start differs. The two probe games, on nine workers with the same template and compiler (`2026-12-13-2325`, `2026-12-13-2331`): of 14669 chunks full in both, 2 identical, about 8070 blocks a compared chunk, the structure starts of 43 chunks differing (their pieces), no biome. What still differs is mostly cobblestone, gravel, stone and andesite swapped, in clusters of neighbouring chunks.
- The cost: 15.0 and 14.2 chunks/s, against about 90 with nine workers.

So the decoration varies with the order in which C2ME's workers decorate.

## The cause: BCLib's feature seed counter

The mod jars that name the decoration's seeding or its feature application (`ChunkGenerator.applyBiomeDecoration`, `WorldgenRandom.setDecorationSeed` and `setFeatureSeed`, `featuresPerStep`, in their mixin maps and classes): BCLib, Fabric API's biome modification, Farfield, FasterRandom, Lithostitched, Mekanism, the Bumblezone, WorldWeaver, YUNG's API, dungeonz, voidz, redirected and the structure mods that only use the class.

BCLib 21.0.13's `ChunkGeneratorMixin` adds an instance field to `ChunkGenerator`, `bclib_featureIteratorSeed`. It sets it to 0 at the head of `applyBiomeDecoration`, and changes the seed each `setFeatureSeed` call receives there to `Long.rotateRight(seed, counter++)`. The field belongs to the dimension's one generator, not to the call: when C2ME's workers decorate several chunks at once, they reset and advance the same counter, and each feature of each chunk gets a rotation that depends on how the threads interleave. On one worker the calls follow one another, and the result repeats. This fits every reading above: the game's own ores and trees vary as much as the mods', only with several workers, the biomes, seeded elsewhere, never; the structures' pieces, which differ in 43 chunks on nine workers, not on one.

FasterRandom, the other candidate, replaces `RandomSource.create(seed)` and the thread-local and "thread-safe" sources with its own generator; its numbers are a function of the seed, so it does not make two launches differ by itself.

## Not explained

- The biome order that moves between launches (Blooming Nature in the overworld; BetterEnd, BetterNether, Biomes O' Plenty and the game's in the End and the Nether; the Bumblezone): which code builds those lists in an order that changes was not looked for. In the overworld it moves only Blooming Nature's own features; in the End and the Nether most of the decoration.
- What still differs on one worker (about 77 blocks a chunk, cobblestone and gravel in clusters): only 10.5 % of those chunks hold a Blooming Nature biome, against 4.6 % of the identical ones, so the moving biome order explains little of it.

## Conclusion

Everything read points to BCLib's counter, kept in a field of the dimension's generator and shared by C2ME's parallel workers, as what makes the decoration differ at each launch. A world is reproducible to about 77 blocks a compared chunk with C2ME on one worker, which a parity check can use at a sixth of the rate. A patch that keeps BCLib's counter per call (what BCLib does on one thread) would give back the reproducibility at full rate; proposed to the user, with the biome order and the remaining difference.

## Not verified

- That BCLib's counter is the whole cause was not shown by removing it: BetterNether and BetterEnd need BCLib, so the test is a patch that makes the counter per call, then two games on nine workers.
- The probe's dump is read at the server's start; a mod that rebuilt the order later would not show.
- A runtime error in one dimension's dump stops the dumps of the dimensions after it; it is a development tool, and the error shows in the log.

## R-16.2: BCLib's count per decorating thread

A Tick patch (`BclibFeatureSeedMixin`, `BclibFeatureSeeds`), through MixinSquared into BCLib's handler `bclib_updateFeatureSeed` merged in `ChunkGenerator`: the seed is rotated by a count of the decorating thread's current decoration, known by its generator and decoration seed, which starts again when either changes. A chunk is decorated once, and two chunks of a dimension have two decoration seeds, so each decoration gets what BCLib gives it on one thread, apart from two rare cases that stay the same at every launch (one chunk decorated twice in a row on a thread, a decoration within another; `BclibFeatureSeeds`); BCLib's own reset handler, which still runs, is checked as the second shape the patch relies on.

A first design had a second mixin in BCLib's reset handler; its handler takes the game's types, which `PatchesMatchMixinsTest` compares in two namings, so the count keyed on the decoration replaced it.

The first game with the patch logged `the patch's injector did not land in bclib_updateFeatureSeed`. A game run with Mixin's class export showed why: Mixin merges BCLib's handler as `modify$cfd000$bclib$updateFeatureSeed`, the name's own `bclib_` prefix dropped, and the injector was there, called from it. The plugin's check looked for a name ending in `$bclib_updateFeatureSeed`; it now also takes the name without its mod id prefix (`HandlerCallsInjectorTest.aMergedHandlerWhoseModIdPrefixMixinDroppedIsPatched`, which failed before the fix). apoli's handler `apoli$modifyAttribute` passed only because its prefix and the mod id segment read alike. The next game logged `patched bclib 21.0.13: BCLib's feature seeds, in each chunk's decoration, counted per decoration and decorating thread`.

Two chunks games on nine workers, the compiler on, with the patch (`2026-12-14-0117`, whose injector had landed though the log said otherwise, and `2026-12-14-0136`), on the template of 01:17:

| | Blocks differing a compared chunk | Identical chunks |
|-|-----------------------------------|------------------|
| Nine workers, without the patch (`2026-12-13-2325`, `2331`) | about 8070 | 2 of 14669 |
| Nine workers, with the patch | about 385 | 2950 of 15058 |
| One worker, without the patch (`2339`, `2344`) | about 77 | 1372 of 2155 |

The stone blobs and most ores keep their place (tuff 0.998, andesite 0.992, iron ore 0.997, Mekanism's 0.98 to 1.00); what still moves is mostly trees (oak leaves 0.63), sculk (0.68) and coal ore (0.93), in clusters of chunks. 85.6 and 87.2 chunks/s, as without the patch. One biome cell and 7 chunks' structure starts differ.

So BCLib's shared count made about 95 % of the difference. The rest probably comes from another order effect of decorating in parallel (features that reach into neighbouring chunks, placed in the order the workers get to them); one worker leaves about 77 blocks a compared chunk, read on a smaller set of chunks (2155 against 15058). A world is not reproducible on nine workers yet.

Tests: `BclibFeatureSeedsTest` (one decoration, the next chunk's, another dimension's chunk with the same seed, the same chunk twice in a row, two threads interleaved feature by feature) saw a planted shared count fail the two-thread test; `ShapesFitTargetModsTest` held both shapes against BCLib 21.0.13's jar (`HEATSINK_MODS_DIR`, not skipped). From the review: that test stopped at the first targeted mod missing from the folder, so in a pack without apoli BCLib's shapes could go unchecked; it now checks every patch whose mod is there (run on a folder holding only BCLib: its patch checked, the others named as not checked), and Gradle runs it again when the folder changes.

Commits on `main` (pull request 11): `493280b` the patch, `5f5bc3a` the plugin's check of a name Mixin stripped, `eff019a` the measure, `7b07592` the shape test checking every patch whose mod is there, `bc788d0` the count's tests and limits, `91f4082` the review's corrections. The user kept the patch in Tick and wrote the rule as ADR-017 (pull request 12).

Not verified: why trees and sculk still move on nine workers; the generator's weak reference once collected (no test); whether the patch is in the right mod: it fixes another mod's code, as Tick does, but it removes no repeated work, which is Tick's promise (ADR-015). Proposed to the user.
