# The game's own costs in Wildcrest

Where the CPU time of the game goes in Wildcrest, subsystem by subsystem, read from one profiled game of each of its three benches on A1 (2026-12-13, R-8). It is the map the vision's rule reads (ADR-011): a subject opens where a subsystem weighs at least 5 % of a thread that bounds a metric and no installed mod already covers it well. The subjects it opens are at the end; they enter the roadmap on the user's word.

## How it was read

- Wildcrest's benches with `--profile` (JFR execution samples, `DebugNonSafepoints`), one game each: world (15.8 min), play (13.6 min, three rounds of three scenes), chunks (8.9 min). Kept as Wildcrest's `.bench/results/2026-12-13-0119`, `-0135` and `-0148`.
- Read with Wildcrest's `tools/bench/profile.py`, which ranks each thread's samples by subsystem of the game (R-8.2): the share of the thread where the subsystem **does the work** (the first frame from the leaf up that belongs to a subsystem), and whose code runs that work. A subsystem's own methods were then read one level down: which game methods do the work, and which mod asked for it (the nearest mod frame above).
- The shares are of the samples of one thread; they say where that thread's time goes, not how long a frame or a tick lasts. Profiling slows the game, and Gradle builds of another project ran during the games: the frame rates below are noisier than a bench's, the shares much less so.
- "Who covers it" names the installed mod that already works on that subsystem, from its classes in the stacks and its configuration.

## What bounds each metric

| Metric | Bench figure (profiled) | Thread that bounds it |
|--------|-------------------------|------------------------|
| Chunk generation | 14.3 chunks/s | the C2ME workers: 14 082 samples, nine times the server thread's 1 505 |
| Frame rate | 56 to 104 FPS, GPU in P0 at 18 to 34 % load | the render thread (the GPU waits on it), and Sodium's meshing threads for chunks that appear |
| Server tick | 14 to 30 ms | the server thread |
| Start | 133 s | the render thread (resource loading) and the main thread (class loading) |
| World creation | 4.8 s, then the spawn settles | the server thread and the `Worker-Main` threads |

## Chunk generation: the C2ME workers

| Subsystem | Work share | Who runs it | Who covers it | The lever |
|-----------|-----------:|-------------|---------------|-----------|
| World generation | 77.6 % | the game 57 %, the JDK 32 % | C2ME (threads; its density function compiler is off in Wildcrest), zfastnoise (noise sampling) | see below |
| Biomes | 8.1 % | the game 74 % | Biolith, TerraBlender (their own lookups) | none yet |
| Registries and tags | 4.4 % | the game 65 % | none | under the line |
| Chunk data | 3.9 % | the game 82 % | Lithium | under the line |

Inside world generation, **48.6 % of all the workers' samples are inside a density function's `mapAll`**: the tree of density functions rebuilt for each chunk when `NoiseChunk` wraps the noise router (`NoiseChunk.wrap`, 26.9 % of the samples). Each wrap looks the function up in a hash map, and the records of the tree hash and compare themselves field by field, down the whole tree: 12.4 % of the samples end in such a `hashCode` or `equals`. Computing the noise itself (`ImprovedNoise`, `PerlinNoise`) is about 10 % of the work, most of it under zfastnoise. The world bench's travel phase reads the same: 53.4 % of the workers' samples inside `mapAll`.

The density functions of Wildcrest's world generation (Tectonic, TerraBlender, Lithostitched and others) make that tree far larger than vanilla's, which is why a per-chunk rebuild costs half the generation here.

## Server tick: the server thread

| Subsystem | Work share (spawn, forest, peaks) | Who runs it | Who covers it | The lever |
|-----------|-----------------------------------|-------------|---------------|-----------|
| Entities | 31 %, 30 %, 27 % | the game 30 %, the JDK 27 %; no game method above 3.4 % of it | Heatsink: Tick (other mods' handlers), Lithium | the other mods' handlers merged into `Entity` and `LivingEntity` (Apoli, Cobblemon, Ice and Fire, Thermoo, Eternal Starlight): Tick's model, not the game's code |
| Chunk data | 9.7 %, 9.3 %, 9.7 % | the game 80 % | Lithium (block collisions) | `PalettedContainer.get` is 56 % of it: block reads asked by entity ticks, each cheap; the count of calls, not the read, costs |
| World tick | 8.1 %, 8.7 %, 8.3 % | the game 30 % | none | mods' handlers on `ServerLevel` (Mekanism's post tick 15 % of it, Serene Seasons) |
| Entity AI | 6.6 %, 5.8 %, 5.7 % | the game 60 % | Lithium (AI) | spread over brains and goals |
| Chunk loading | 6.2 %, 8.8 %, 7.0 % | the game 44 %, C2ME 26 % | C2ME, ServerCore | `ChunkMap.getUpdatingChunkIfPresent` 22 % of it |
| Registries and tags | 6.0 %, 4.8 %, 6.0 % | the game 30 %, the JDK 70 % | none | tag checks: `TagKey.equals` 48 % of it, `Holder.Reference.is` 18 %, `TagKey.hashCode` 16 %, asked by mods (Aether, The Bumblezone, Soulslike Weaponry, Scorchful) |
| Attributes | 5.6 %, 6.1 %, 4.5 % | Heatsink: Tick 36 %, libraries 31 % | Heatsink: Tick (R-2) | covered |
| Entity storage | 5.3 %, 4.8 %, 4.3 % | the game 63 % | Lithium | under the line |
| Blocks | 4.1 %, 3.2 %, 5.2 % | PassableFoliage 28 to 63 % | none | another mod's hook |

## Frame rate: the render thread and the meshing threads

Render thread:

| Subsystem | Work share (spawn, forest, peaks) | Who runs it | Who covers it | The lever |
|-----------|-----------------------------------|-------------|---------------|-----------|
| World rendering | 11.6 %, 14.0 %, 15.8 % | Farfield 37 to 45 % | Farfield, Sodium | Farfield's own: its roadmap |
| Entity rendering | 11.5 %, 9.0 %, 9.4 % | mods: Accessories, Soft Imprints, Transmog, Entity Model Features | Entity Culling, ImmediatelyFast | other mods' wrappers around entity rendering: Render's model |
| Entities (client tick) | 10.1 %, 9.9 %, 8.6 % | the game 35 %, mods | Entity Culling | spread over many mods' handlers |
| Shaders | 8.9 %, 8.4 %, 9.1 % | Iris 60 to 74 % | Iris | Iris stays the base (ADR-011) |
| Graphics calls | 7.7 %, 4.2 %, 3.7 % | the game 46 %; asked by Entity Model Features 39 % | ImmediatelyFast, Sodium | vertex writes of modded entity models |
| Chunk rendering | 5.6 %, 6.5 %, 12.5 % | Sodium 80 to 86 % | Sodium | Sodium stays the base (ADR-011) |
| Biomes | 5.4 %, 5.1 %, 4.7 % | the game 75 % | none | `BiomeManager.getBiome` (its fuzzy zoom) asked each frame by Wavify 41 % and Cosy Critters 33 %: other mods' repeated work, Render's model |
| Chunk data | 4.7 %, 5.6 %, 3.1 % | the game 60 %, C2ME 27 % | Lithium | under the line |

Sodium's meshing threads (`Chunk Render Task Executor`, forest): chunk rendering 47 % (Sodium), block models 16 % (Continuity, Sodium), blocks 17 % (`BlockState.getBlock` asked by BetterGrassify and Continuity, Charm's light emission hook, PassableFoliage), world generation 9 % (simplex noise asked by Ambient Environment, 80 % of it): other mods' work inside the mesher, Render's model.

## Start: the render thread and the main thread

- The render thread spends 58.7 % of its samples of the start in resource loading, and 74 % of that in `FilePackResources.listResources`: listing the entries of the zip resource packs, which walks a zip's whole entry list on each call. The bench's game enables 40 zip packs. ModernFix's resource options are on; whether one of them covers zip packs is to be checked.
- The main thread spends 71 % in class loading and mixin transformation (the JDK, ASM, Mixin): not the game's code.

## World creation

The server thread spends 38 % of the creation window outside any subsystem (the JDK, AdvancedCoreInfo), 18 % in items and 14 % in biomes; the `Worker-Main` threads 63 % in world generation and 34 % in biomes (the spawn search). A one-off cost of a few seconds; no subject.

## The subjects it opens

Proposed in this order; each enters the roadmap only on the user's word.

1. **C2ME's density function compiler in Wildcrest** (Wildcrest, not Heatsink): an A/B of `useDensityFunctionCompiler` on the chunks bench, and a check that the generated world matches. It may cover the largest cost on the map with a setting; it decides the next subject. About 30 minutes.
2. **The per-chunk rebuild of the density function tree** (a Heatsink mod for world generation, ADR-015): about half of the generation workers' time. A narrow patch first (hashes kept in the records, or the mapped tree reused between chunks of one generator), parity checked chunk by chunk (ADR-012). Only if subject 1 leaves it there.
3. **Listing the zip resource packs at the start**: about 43 % of the render thread's start samples. A narrow patch: an index of a zip pack's entries, built once. Before it, read whether ModernFix covers it.
4. **Tag checks on the server thread**: 4 to 6 % of it. A narrow patch: `TagKey.create` interns its keys, so an identity check ahead of the record's field comparison answers most calls, and the comparison still answers the rest (parity holds). To measure against ADR-011's 1 % line.

Seen and left to the existing models, not the game's own code: the biome lookups of Wavify and Cosy Critters and Ambient Environment's noise in the mesher (Render's model), the other mods' entity handlers (Tick's model), and Farfield's world rendering (Farfield's roadmap).
