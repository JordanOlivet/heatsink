# R-12: C2ME's density function compiler in Wildcrest

## Plan

Goal: learn whether C2ME's density function compiler (`useDensityFunctionCompiler` in Wildcrest's `config/c2me.toml`, off by default) removes the largest cost of the map (`docs/cost-map.md`): about half of the C2ME workers' samples inside the density function tree that each `NoiseChunk` builds, most of them for one-column height queries of structure placement. It decides R-13.

Approach:

1. Wildcrest's bench learns what the A/B needs: `--change` sets an indented `key = value` line of a TOML table; the chunks bench keeps each run's `region` folder; `tools/bench/worlddiff.py` compares two runs' chunks block by block (block states, biomes, structure starts), the chunks both runs brought to full status and the template world lacks.
2. The PC was upgraded (Wildcrest's machine A2, Ryzen 9850X3D, DDR5): A1's chunks row does not compare. One throwaway chunks game first, on the user's word, then the reference: three games of the chunks bench as committed on A2.
3. The A/B: three games with `--change config/c2me.toml:useDensityFunctionCompiler=true`, back to back.
4. Parity: `worlddiff` between two reference runs (the floor: the generation's threads may order work differently), then between a reference run and an A/B run.
5. If the rate gains beyond the spread of the runs and the world matches, a profiled game with the compiler shows what stays of the density function cost, for R-13.

Test level: none of Heatsink's; Wildcrest's bench has no unit tests. The bench's changes are checked by scripts on real data: `changed_line` on the real `c2me.toml` and the forms it already knew (seen failing on the old code), `worlddiff`'s reader on the template world (every section unpacked, seen failing with a planted wrong bit width).

Risks: the compiler may change the world (it claims to implement every vanilla function, and falls back for others); the other Wildcrest session may run its own bench in the same `.bench/run`.

## The bench's changes

Wildcrest commits `3e95a77` (`--change` sets an indented TOML key), `82af855` (the chunks bench keeps its region files; `worlddiff.py`) and `7916767` (the review's fixes), fast-forwarded onto its `main`.

- `changed_line` on the real `c2me.toml`: one line found, rewritten `\tuseDensityFunctionCompiler = true`; six cases (properties, `options.txt`, JSON, TOML, a comment, a longer key) pass, and the old code fails the TOML case and finds no line in `c2me.toml`.
- `worlddiff`'s reader on the template world: 3969 chunks (zlib), 1074 at full status, 25776 sections unpacked with every index inside its palette, the counts a world's (air, deepslate, stone, water first); with the block width planted at 5 bits instead of 4, 2790 sections fail.
- The review (an agent without this context) found one defect: run from a worktree, `worlddiff` looked for the template inside the worktree, found none, and compared the template's own chunks too. It now takes the template beside the kept runs and stops when it finds none (seen: a fake run folder stops with that message). Also from the review: structure starts are compared with their pieces, a chunk past the end of its file or kept in a `.mcc` file stops it with a message, names are decoded strictly, `perf.md` names the kept `region` folder (110 to 131 MB a run).

## The games

The dry pass, on the user's word after the upgrade (`2026-12-13-2132`): 35.1 chunks/s, 67.6 FPS at the spawn while generating, 28.3 ms of tick, the GPU in P0. Not a row.

The reference, three games of the pack as committed on A2 (`2026-12-13-2138`): 31.4, 24.0 and 26.8 chunks/s, median 26.8; 61.2 / 26.4 FPS, 28 ms of tick, 3/3 in P0. The games spread by about 27 % of the median, more than the A1 row's games: an A/B needs to be beyond that.

## Wildcrest's world is not the same from one launch to the next

`worlddiff` between two reference games (`run-1` and `run-2` of `2026-12-13-2138`): 4209 chunks full in both and absent from the template; 3 identical. 4206 differ, by 32.5 million blocks: stone types swapped (tuff and deepslate, stone and andesite, diorite, granite, dirt; each pair as often one way as the other), and air against trees, vines, grass and some deepslate. The biomes are identical in every chunk. The structures start in the same chunks; Ice and Fire's pixie villages differ in their pieces in 18 chunks.

So the noise that places the biomes is the same, and what the decoration step places (ore blobs, trees, plants, some underground features) is not: the same seed gives another decoration at each launch. A block-by-block comparison cannot prove a change leaves the world as it was; the biomes can, for the climate's density functions, since their floor is zero.

The terrain's height, column by column, is a second measure: the highest block the noise and the surface rules place (stone, deepslate, the stone types, water, lava, the surface blocks such as grass, sand, gravel, snow, terracotta), which trees and plants do not change. Between two reference games 4.1 to 4.4 % of the columns differ, as often up as down, most by one block. A density function that computed another terrain would move far more columns.

## The A/B

Three games with `--change config/c2me.toml:useDensityFunctionCompiler=true` (`2026-12-13-2202`), back to back with the reference; the game's log shows `Config vanillaWorldGenOptimizations.useDensityFunctionCompiler changed from false to true` and 22 `Density function compilation finished` lines in each game.

| | Chunks/s | FPS mean / 1 % low while generating | Tick (ms) | GPU in P0 |
|-|----------|--------------------------------------|-----------|-----------|
| Reference | 26.8 (24.0, 26.8, 31.4) | 61.2 / 26.4 | 28 | 3/3 |
| Compiler on | 90.4 (85.4, 90.4, 91.0) | 57.1 / 20.6 | 26 | 3/3 |

The rate is 3.4 times the reference's, with no overlap between the games. The frame rate at the spawn while generating overlaps the reference's (53.7 to 60.5 against 58.4 to 72.1), its 1 % low lower (17.1 to 21.5 against 25.7 to 30.2): the workers generate three times more chunks a second on the same cores.

Parity, against the reference:

- Biomes: no cell differs, in any of the nine pairs of a reference game and a compiler game.
- Terrain heights: 4.0, 4.8 and 4.4 % of the columns differ (reference against compiler, game by game), within the reference's own 4.1 to 4.4 %, as often up as down.
- Blocks, on the 4209 chunks every game brought to full status: 7650 to 7720 blocks a chunk differ between two reference games, 9280 to 9370 between two compiler games, 8780 to 8920 between a reference and a compiler game. A change of the world would put the reference-compiler pairs beyond both floors; they lie between them, as when the compiler's games only decorate with more variation, generating three times faster. The kinds of differences are the floor's: stone types swapped, trees, plants, kelp.
- Errors: the compiler's games log two kinds of world generation errors the reference's do not (`Tried to load invalid item` with an old attribute name, and `MalformedJsonException`, on C2ME's workers), each after Chunky passed 9946 chunks, where no reference game went (5371 at most): they come from what lies farther, not from the compiler. Amendments' and Supplementaries' texture errors at the start show in one compiler game of three.

## What stays of the cost

One profiled chunks game with the compiler (`2026-12-13-2235`, 74.3 chunks/s under the recording, 0.2 % of stacks cut; readings in its `readings/`):

- 5.2 % of the workers' samples are inside a density function's `mapAll`, against 55.4 % without the compiler (`2026-12-13-0230`, A1); 4.7 % under `NoiseChunk`'s constructor, of which 62 % for the chunk's own `forChunk` and about 35 % for height and column queries: about 1.7 % of the workers, under ADR-011's 5 % line. The nearest mods above the constructor: C2ME 64 %, moogs structures 20 %, Lithostitched 7 %, Structurify 6 %.
- The workers' largest costs are then the noise's sampling (`ImprovedNoise.sampleAndLerp` 18.4 %, `PerlinNoise.getValue` 3.3 %, `ImprovedNoise.noise` 2.3 %), called by the compiled functions, and the biome lookups of mods: Puffish's Biome Dither (`BiomeManager.getFiddledDistance`, `LinearCongruentialGenerator.next`, `Math.floorMod`, about 7 %), Biolith and TerraBlender's climate search (`searchTreeGet`, `Climate.distance`, about 6 %). zfastnoise's aquifer is 3.3 %.

## Conclusion

The compiler removes the largest cost the map found, with the world unchanged as far as the pack's own variation lets it be read. R-13 was to patch the height queries "only if R-12 leaves them there": with the compiler they are about 1.7 % of the workers. Turning the compiler on is Wildcrest's decision (its `config/c2me.toml`); proposed to the user, with R-13's drop.

The pack's decoration differing at each launch also bears on R-3, whose parity comparison in game assumes the same seed and ticks give the same world state: proposed to the user as a subject.

## Not verified

- The rates come from one series of three games on each side, on the PC just upgraded, after one throwaway game; the reference's games spread by about 27 %, the compiler's by 6 %.
- The parity is read through the biomes, the terrain's height and a block floor, not block by block, since the pack does not generate the same decoration twice; a difference smaller than that variation, in the decoration itself, would not show.
- What makes the decoration vary from one launch to the next was not looked for.
- The compiler's frame rate at the spawn while generating was not measured apart from the chunks bench's one scene.
