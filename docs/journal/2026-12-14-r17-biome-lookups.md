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


## Step 2: the patch

Heatsink: Tick, `DitherKnownBiomeMixin`: an `@Inject` at the head of Puffish's `DitheringBiomeAccess.getBiome` (`method_22393`, the mod's own method, ADR-010), cancellable, that returns the biome every candidate quart holds when they hold one, read through the game's public `BiomeManager.getNoiseBiomeAtQuart`. The logic is `DitherShortcut`: the candidate quarts are the 3 x 3 x 3 around the block's quart (`(x >> 2) - 1` to `(x >> 2) + 1`, the same as step 1's bounds); each thread keeps the layers of its current window of 3 x 3 quart columns, for one biome manager (a generation region makes its own), so a column reads each quart once. Its `Patch` entry holds the method's whole body (the positional random, the three draws, the call to the game's `getBiome`, the return), checked against Biome Dither 1.0.0's jar by `ShapesFitTargetModsTest`. `PatchesMatchMixinsTest` let an injector at a mod's own method's head pass: its place is the start the shape holds, there is no call to find.

C2ME 0.3.0's `natives_math` patches the game's `BiomeManager.getBiome`; the patch does not touch it, and gives the answer any correct `getBiome` gives where the candidates hold one biome. A known limit: the patch's parity rests on the game's `getBiome` answering one of the 8 quarts around the moved block, which its `Patch` cannot check (a shape reads the class as shipped, before other mods' mixins). In Wildcrest's 540 jars, nested ones included, only C2ME's `MixinBiomeAccess` patches it: it replaces the method, still picks one of the 8 corners `((p - 2) >> 2) + {0, 1}` and reads it from the same source (read in its bytecode by the review).

Tests: `DitherShortcutTest`, against a brute force of every draw and the game's 8 corners on a field of biomes in blocks of 3 to 6 quarts (a biome given exactly where every possible answer is that biome), a column reading each quart of its window once, another manager read again, heights past the kept layers. Seen failing with a planted window one quart column wide, and with a planted window that was never cleared.

## Step 3: parity in game

The probe checks, at the return of Puffish's lookup, the mod's own answer against the biome the candidates hold, in a game without the new patch (`2026-12-14-1957`, Tick with R-16.2 only, nine workers, the compiler on):

`dithered biome lookups 390531118, their candidate quarts of one biome 322149221 (82.5 %); [...] uniform lookups whose answer was checked 322149221, answered another biome 0`

In 322 million lookups the mod gave the biome the patch gives, every time, with Wildcrest's mods (C2ME's native `getBiome` among them).

## Step 4: measured

Two profiled chunks games back to back on the template of 16:33, Tick with R-16.2 before (`2026-12-14-2003`), with this patch after (`2026-12-14-2009`, its log: `patched puffish_biome_dither 1.0.0: Biome Dither's lookups, on each block of the surface, given at once where every quart they can pick from holds one biome`):

| | Biome Dither's lookups | The workers' biome work | Chunks/s under the recording |
|-|------------------------|-------------------------|------------------------------|
| Before | 9.6 % of the workers | 17.3 % | 87.3 |
| After | 4.4 % | 11.6 % | 87.8 |
| After, final (`2026-12-14-2036`, the array, the review's fixes) | 3.2 % | 11.5 % | 87.2 |

5.2 points of the workers' time removed, more than five times ADR-011's line. What stayed in the lookups after (`readings/r17-after-split.txt`): the patch's check 2.3 % of the workers, of which its map of layers about 0.8 % (`HashMap.computeIfAbsent` and its hashing); the mod's random and the game's fiddle for the lookups whose quarts differ, 2.1 %. The map was then replaced by an array indexed by the quart's height and cleared by a stamp (`d23ce27`). The final jar (`ef3789c`, the review's fixes too) was profiled in one more game: the check fell to 1.2 % of the workers (its leaves now the thread's local window, 0.22 %, and the reads themselves), the fiddle of the mixed lookups stayed at 2.0 %, and Biome Dither's lookups in all at 3.2 % of the workers, against 9.6 % without the patch: 6.4 points removed (`readings/r17-after-split.txt` of each game).

The generation rate did not move beyond one game's noise (87.3 and 87.8 chunks/s; the reference games spread by about 27 %, R-22): the workers' time freed went to the rest of generation, which other limits than the workers' time bound in this bench.

## Review

An agent without the session's context reviewed the diff: no defect in the answer, the bounds (negative coordinates included), the holders' equality, the window's life (Puffish makes a `DitheringBiomeAccess` per `buildSurface` call, its source final), the threads or the shape (its 25 tokens match `method_22393`'s bytecode). Fixed after it, each test seen failing first (a planted identity comparison, a planted far height dropped, and the old code's exception):

- a quart without a noise biome no longer throws in a worker: the lookup is left to the mod, with one warning;
- the window lets the last manager's biomes go when another manager comes, and makes its weak reference only then;
- the tests of heights past the kept layers read two biomes, and holders are compared by equality with distinct equal objects;
- the plugin's BCLib comment is back above its entry.

Left as it is: no game checked the patched lookups' own answers, because the probe's check at the return does not run where the patch returns at the head. The game without the patch (step 3) shows the answer is the uniform biome; the patch's own logic is held by `DitherShortcutTest`, against a brute force of every draw.

## Where R-17 stands

The Biome Dither patch is done, verified in game (parity over 322 million lookups, 6.4 points of the workers removed). Its release is Tick's next MINOR, 0.3.0 by ADR-009, on the user's word. Biolith's climate search (7.6 to 8.1 % of the workers in these games) has no narrow lever found: it keeps a warm start and searches for two nodes (the lookups read, at the top of this journal); it stays under R-17, to be read again or dropped on the user's word. TerraBlender's search was not seen apart in these profiles.

Closed on the user's word (2026-12-14): with no lever found for Biolith's climate search, R-17.2 is dropped and R-17 is done with R-17.1.
