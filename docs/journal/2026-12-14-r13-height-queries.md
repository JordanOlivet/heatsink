# R-13: the height and column queries of structure placement

## Plan

Goal: the height and column queries (`NoiseBasedChunkGenerator.getBaseHeight` and `getBaseColumn`), 9.3 % of C2ME's workers with the density function compiler on (R-12), answered once per question: a narrow patch that keeps each answer, in a world generation mod (ADR-015), parity read in its code (ADR-012).

Such a cache removes only the queries asked again. Before a mod is made, measure how many are: the worldgen probe (`tools/worldgen-probe`) counts each query by what its answer depends on (the generator, the kind, the column, the level's height range, the random state) and logs the total and the distinct ones. A share asked again that removes less than ADR-011's 1 % of the workers ends the subject's lever.

Test level: the tally's logic has unit tests (`QueryTallyTest`), run by the check; a planted tally that records every query as one failed two of its three tests. The probe ran in two chunks games.

## The measure

The probe in two chunks games on A2, nine C2ME workers, the compiler on, with R-16.2's Tick jar (`2026-12-14-0117`, 6.1 min, `DONE`):

`worldgen-probe: height and column queries 30343, distinct 26597, repeated 3746 (12.3 %)`

A second game (`2026-12-14-0136`): `30301, distinct 26597, repeated 3704 (12.2 %)`.

About 1.5 queries a chunk generated: each is asked once in most cases. A cache of every answer, never evicted, would serve 12.3 % of them: about 12.3 % of the 9.3 %, 1.1 % of the workers, at ADR-011's line for a narrow patch, before the cost of the cache itself (a concurrent map read and written by nine workers). Not worth a new mod.

The probe's own mixin checks no other mod's patch of the two methods: none of Wildcrest's jars names `getBaseHeight` or `getBaseColumn` in a mixin map, apart from DesignerRaid on its own generator and Medieval Buildings (End) as a caller.

## The measure again, after the review

The review found the share counted too low. `getBaseHeight` depends on the heightmap's block predicate, which several heightmaps share (`WORLD_SURFACE` and `WORLD_SURFACE_WG`, `OCEAN_FLOOR` and `OCEAN_FLOOR_WG`), not on its name, so one answer was counted under two keys. A whole column holds every height of it. And a height and a column cost differently. The tally now keys a height by its predicate, counts each kind apart, and counts the queries of a column already asked, whatever their kind.

On the template made again after Wildcrest's level tags (`2026-12-14-1247`, 88.5 chunks/s, nine workers, the compiler and R-16.2's jar):

`worldgen-probe: height and column queries 31430, repeated 3882 (12.4 %); heights 21666, repeated 3333 (15.4 %); columns 9764, repeated 549 (5.6 %); asked again of a column already asked, whatever the kind, 4338 (13.8 %)`

Weighted by each kind's share of the workers (R-12's profile: heights 6.0 %, columns 3.3 %), a cache of the answers would remove about 0.9 % + 0.2 %, 1.1 % of the workers. A cache of whole columns, serving the heights too, at most 13.8 % of the 9.3 %, about 1.3 %; but a height query stops at its first matching block, and a column fills the whole height, so the heights it would serve would cost more to fill first.

## Conclusion

Keeping the queries' answers would remove about 1.1 % of the workers, before the cost of the cache itself: at ADR-011's line for a narrow patch, not worth a new mod. Another lever is narrow too: each query builds a `NoiseChunk` for its column, which rebuilds the density function tree (`mapAll`), 1.7 % of the workers with the compiler (R-12's profile); a query that reused a tree already wrapped for its generator would save that much, whether the query repeats or not. Proposed to the user: R-13 aimed at that reuse (about 1.7 %), or dropped. The probe's query tally stays, for the next measure.

## The user's answer, and what the tree reuse meets

The user aimed R-13 at the tree reuse (2026-12-14); the roadmap's line says so. Before any code, which mods already patch `NoiseChunk` (its class name in their mixin maps and mixin classes, Wildcrest's jars): C2ME (16 classes: its density function compiler, its allocation and interpolation changes), ModernFix (`worldgen_allocation.NoiseChunkMixin`), YUNG's API, BetterEnd, the Bumblezone and Fabric API's biome API; zfastnoise patches `NoiseBasedChunkGenerator`. A patch that reuses a wrapped tree changes what `NoiseChunk` holds between two columns, under all of them. ADR-014 has a Heatsink patch step aside where another mod took its target, so in Wildcrest it would not apply unless its plan settles how it lives with C2ME and ModernFix first (theirs turned off through a mechanism they give, or ours aside); that plan is R-13's first step, validated by the user before code.

## Where R-16.2's patch lives

R-16.2's patch of BCLib went into Tick (pull request 11, merged). It removes no repeated work, which ADR-015 had as Tick's promise. The user chose, on 2026-12-14, to keep it there and write the rule: ADR-017, Tick also fixes another mod's code that a performance mod breaks; its store page says it from the release that ships the first such fix.

## Plan: the tree reuse (proposed 2026-12-14, to validate)

Goal: the height and column queries without their `NoiseChunk` built anew, about 1.7 % of C2ME's workers with the compiler (R-12's profile), in a world generation mod (ADR-015), parity with vanilla strict (ADR-012).

What the game's code allows (read in 1.21.1's bytecode): `iterateNoiseColumn`, which answers both queries, builds `new NoiseChunk(1, random, cellX * w, cellZ * w, settings clamped to the level's height, Beardifier marker, generator settings, fluid picker, Blender.empty())`. The wrapped tree is bound to that instance (its interpolators and caches are its own), and the instance holds its position besides: the cell's origin in final fields, an aquifer, flat caches filled at construction, a map of preliminary surface levels. So "reuse the tree for another column" splits in two:

- A. Reuse a `NoiseChunk` for another query in the same cell: its constructor's arguments are the same, so the instance is the one the game would build. A per-thread cache keyed by the generator, the random state, the cell and the level's height range, filled in `iterateNoiseColumn` (no mod of Wildcrest patches that method: the scan of R-13's first part). Nothing in `NoiseChunk` changes. Two things to settle: a height query returns as soon as its block matches, in the middle of the interpolation, so a reused instance needs `stopInterpolation` first; and every state `NoiseChunk` keeps from one column to the next must be keyed by position, in vanilla and under each of the six mods that patch it (C2ME, ModernFix, YUNG's API, BetterEnd, the Bumblezone, Fabric API). Its gain is 1.7 % times the share of queries whose cell was built before on that thread.
- B. A `NoiseChunk` retargeted to another cell, its tree kept: up to 1.7 %, but its final fields, aquifer and caches rebuilt per cell under six mods that patch its construction, C2ME's compiled functions bound per instance. That is a rewrite of its construction: ADR-012 asks for differential tests in game, at R-3's integration level, which does not exist yet; not proposed.

Steps, each stopping when its result says no:

1. Measure A's share: the probe tallies each query's cell, and how many were built before on the same thread, overall and with a cache of 1, 16 and 256 cells. ADR-011's line is 1 % of the workers, so A is worth a patch only if about 60 % of the queries find their cell. One chunks game, about 6 minutes. No mod yet.
2. If it passes: read each of the six mods' `NoiseChunk` patches for state a second column would find (C2ME's caches and compiled functions first), and write it down in this journal.
3. The mod: `mods/worldgen`, named when it is made (ADR-015), with the patch on `iterateNoiseColumn`, its switch in the mod's configuration file and its step aside where another mod has taken the method (ADR-014); unit tests of the cache's keying. Parity in game: for one game, each query is answered both ways and any difference logged; none is the proof (ADR-012, a narrow patch's parity read in its code, here also checked).
4. Measure: a profiled chunks game before and after, the queries' share of the workers (ADR-011, at least 1 % removed), and the rate.

Risks: the six mods' state in `NoiseChunk` (step 2 may end it); the cache's own cost under nine workers (per-thread, so no lock); the memory of 256 kept `NoiseChunk`s per thread (to measure in step 1's game, with the cache sizes).

## Step 1: the share of queries whose cell was built before

The probe tallies each query's cell (the generator, the random state, the cell's origin from the generator's cell width, the level's height range), and whether the same thread built it before, with caches of 1, 16 and 256 cells kept in order of use, unbounded, and on any thread (`CellTally`, its tests seen failing with a planted cache that kept nothing; from the review, one that tells a cache in order of use from one in order of arrival). One chunks game on nine workers, the compiler and R-16.2's jar on, the template of 13:58 placed by the new fingerprint (`2026-12-14-1606`, 76.8 chunks/s under the probe):

`cells of the queries 28445, found on the same thread with a cache of 1: 2769 (9.7 %), of 16: 5400 (19.0 %), of 256: 5541 (19.5 %), unbounded: 5557 (19.5 %); on any thread: 6473 (22.8 %)`

A per-thread cache of `NoiseChunk`s would serve about 19.5 % of the queries, whatever its size past 16 cells; shared between the threads, 22.8 %.

The review pointed out that a reused `NoiseChunk` skips more than the tree's rebuild: also the density at the cell's corners, filled for the whole height by `initializeForFirstCellX` and `advanceCellX`, the same for every column of the cell. R-12's profiled game, the queries split by the `NoiseChunk` step they are in (`readings/query-split.txt` of `2026-12-13-2235`): construction 1.7 % of the workers, the corner fills 1.6 %, the column's walk block by block 6.0 % (of the queries' 9.3 %). A query whose cell was built saves the first two, 3.3 % of the workers if every query did; 19.5 % do, so about 0.64 % (0.75 % with a cache shared between the threads), under ADR-011's 1 % line, before the cache's own cost. The plan's threshold of about 60 % counted the construction only; with the corner fills it is about 30 %, and the measure is under it too.

The plan stops at its first step. B, a `NoiseChunk` moved to another cell, stays not proposed (a rewrite under six mods, and R-3's level first). Proposed to the user: drop R-13. Two thirds of what the queries cost is the column's own walk, which a reuse of the cell does not remove.

The user dropped R-13 on 2026-12-14, after step 1.

## Commits

On `main` (pull request 12): `51a81ff` the probe's query tally, `3fea30e` the second game's tally, `bd80cc1` the tally keyed by predicate and counted per kind, `704e352` the corrected measure and the tree reuse lever, `b0248ef` R-13 aimed at the tree reuse and ADR-017, `3ea3db6` the review's corrections to both.

## Not verified

- Three games of one bench: the share asked again may move with where Chunky generates (more or fewer structures).
- The cost of a cache read and write by nine workers was not measured, nor the tree reuse's gain.
- The counts take the generator and the random state by their identity hash; two objects sharing one would merge their queries, which would raise the share counted, not lower it.
