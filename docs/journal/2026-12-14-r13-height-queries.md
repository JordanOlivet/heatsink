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

## Conclusion

Keeping the queries' answers would remove about 1 % of the workers. What the queries cost is computing a column's density at all, once per question; a lever there is not a narrow patch. Proposed to the user: drop R-13, or keep it for a deeper lever. The probe's query tally stays, for the next measure.

## Not verified

- Two games of one bench: the share asked again may move with where Chunky generates (more or fewer structures).
- The counts take the generator and the random state by their identity hash; two objects sharing one would merge their queries, which would raise the share counted, not lower it.
