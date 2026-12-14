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

## Commits

On `main` (pull request 12): `51a81ff` the probe's query tally, `3fea30e` the second game's tally, `bd80cc1` the tally keyed by predicate and counted per kind, `704e352` the corrected measure and the tree reuse lever, `b0248ef` R-13 aimed at the tree reuse and ADR-017, `3ea3db6` the review's corrections to both.

## Not verified

- Three games of one bench: the share asked again may move with where Chunky generates (more or fewer structures).
- The cost of a cache read and write by nine workers was not measured, nor the tree reuse's gain.
- The counts take the generator and the random state by their identity hash; two objects sharing one would merge their queries, which would raise the share counted, not lower it.
