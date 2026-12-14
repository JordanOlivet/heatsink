# R-17: the biome lookups of mods in world generation

## What the profile shows

R-12's profiled chunks game with C2ME's density function compiler on (`2026-12-13-2235`, nine workers), the workers' biome work drilled (`profile.py --drill biomes`, `readings/r17-callers.txt`): 17.4 % of the workers' samples do biome work, in two halves.

- **Puffish's Biome Dither, 9.6 % of the workers.** 99 % of it is asked by the surface rules (`SurfaceSystem.buildSurface`, through the rules' biome supplier): the biome of each block a column's rules test. The game methods doing it: `BiomeManager.getFiddledDistance` (31.2 % of the biome work), `getFiddle` (10.6 %), `getBiome` (7.1 %), with `LinearCongruentialGenerator.next` and `Math.floorMod`.
- **Biolith's climate search, 7.8 % of the workers.** 97 % of it fills a chunk's biomes (zfastnoise's `FastBiomeGen.populateBiomes`), one search per quart: `Climate$RTree.biolith$searchTreeGet` (22.8 % of the biome work), `Climate$RTree$Node.distance` and `Climate$Parameter.distance`.

## What each does, read in the jars

Puffish's Biome Dither 1.0.0 (`DitheringBiomeAccess.getBiome`): a positional random from the world seed and the block's position, three draws in [-2, 2] that move the position, then the game's `BiomeManager.getBiome` at the moved position. The game's method weighs the 8 quarts around the position with its fiddle and returns one of their noise biomes. So the answer is always the noise biome of a quart near the block: with the position moved by at most 2 blocks and the game's corners, a quart whose x lies in `[(x - 4) >> 2, (x >> 2) + 1]`, and the same for y and z, 27 quarts at most. Where they all hold one biome, the answer is that biome, whatever the draws and the fiddle: the random and the 8 fiddled distances are computed for nothing. In most of the world a biome spans many quarts, so this should be the common case.

Biolith 3.0.10 (`MixinSearchTree.biolith$searchTreeGet`): a search of the climate tree for the two fittest nodes, from the two found last on the thread. It keeps the game's warm start; it does more than the game's search (two nodes, not one), which is what Biolith needs. No work repeated for nothing appears: no narrow lever.

## Plan (proposed 2026-12-14, to validate)

Goal: Puffish's dithered lookup answered at once where the quarts it can pick from all hold one biome, in Heatsink: Tick, a patch of a mod's own method (ADR-010), parity exact: the answer is the one the mod gives.

1. Measure, before any patch, with the worldgen probe in one chunks game: how many of Puffish's lookups have their candidate quarts all of one biome; how many distinct columns follow each other (the surface rules ask the blocks of a column in turn, so the 3 x 3 quarts around it repeat). The patch is worth it if the uniform share times the lookups' 9.6 % passes ADR-011's 1 % line with the check's own cost paid: the check reads up to 27 noise biomes where the mod reads one, so it likely needs the column's quart layers kept while the rules walk down a column.
2. The patch: an `@Inject` at the head of `DitheringBiomeAccess.getBiome`, cancellable, reading the noise biomes through the game's `BiomeManager`; a `Patch` entry holding the method's shape (the random, the three draws, the call); unit tests of the candidate quarts' bounds against a brute force of every draw.
3. Parity in game: for one game, every lookup answered both ways, a difference logged; none is the proof.
4. Measure: a profiled chunks game before and after, the share of `getBiome`'s work removed, the rate; then the release, as Tick's next MINOR.

Risks: the uniform share may be lower where many small biomes meet (the pack has many); the check's reads cost more than the fiddle saves if they are not kept per column; another mod that patches `BiomeManager.getBiome` (to read in the jars at step 2).

## Step 1: how many lookups have their quarts of one biome

The probe (`DitherTally`, a mixin at the head of Puffish's `DitheringBiomeAccess.getBiome`, named in the game's intermediary names and applied only with the mod) reads the noise biomes of every quart a lookup can pick from, through the game's `BiomeManager`, and counts those all of one biome, and whether a thread's lookups follow each other in one column or one window of quart columns. Its candidate bounds are tested against every draw (`DitherTally.lowQuart`, `highQuart`, from x - 4 >> 2 to (x >> 2) + 1), seen failing with a planted bound one block off. One chunks game on nine workers, the compiler and R-16.2's jar on, the template of 16:33 (`2026-12-14-1736`, 75.6 chunks/s under the probe):

`dithered biome lookups 399700944, their candidate quarts of one biome 329409481 (82.4 %); the same column as the thread's previous lookup 396059600 (99.1 %), the same quart columns 398790608 (99.8 %)`

About 400 million lookups in four minutes of generation: with 99.1 % of them in the column of the one before, the surface rules likely ask the biome of most blocks of a column, one after the other. 82.4 % of them have their answer known before the mod's random and the game's fiddle. And a thread's lookups stay in one column 99.1 % of the time, in one window of 3 x 3 quart columns 99.8 %: a check that keeps the window's quart layers while the rules walk down a column reads each quart about once per column, not 27 times per lookup.

The lookups took 9.6 % of the workers in R-12's profiled game (without R-16.2's jar); answering 82.4 % of them at once bounds the gain at about 7.9 % of the workers, from which the kept layers' cost comes off. That cost is not measured yet: step 4's profile gives the net gain. The bound is far above ADR-011's 1 % line, so the plan goes on to step 2, the patch, on the user's word.

