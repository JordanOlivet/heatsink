# The game's own costs in Wildcrest

Where the CPU time of the game goes in Wildcrest, subsystem by subsystem, read from one profiled game of each of its three benches on A1 (2026-12-13, R-8). It is the map the vision's rule reads (ADR-011): a subject opens where a subsystem weighs at least 5 % of a thread that bounds a metric and no installed mod already covers it well. The subjects it opens are at the end; they enter the roadmap on the user's word.

## How it was read

- Wildcrest's benches with `--profile` (JFR execution samples, `DebugNonSafepoints`), one game each: world (15.8 min), play (13.6 min, three rounds of three scenes), chunks (8.9 min). Kept as Wildcrest's `.bench/results/2026-12-13-0119`, `-0135` and `-0148`, each with its readings in `readings/`. A second chunks game kept 512 frames of a stack instead of 64 (`-0230`), to read the callers of world generation's deep recursion.
- Read with Wildcrest's `tools/bench/profile.py`, which ranks each thread's samples by subsystem of the game (R-8.2): the share of the thread where the subsystem **does the work** (the first frame from the leaf up that belongs to a subsystem), and whose code runs that work. A subsystem's own methods were then read one level down: which game methods do the work, and which mod asked for it (the nearest mod frame above).
- The shares are of the samples of one thread; they say where that thread's time goes, not how long a frame or a tick lasts. Profiling slows the game, and Gradle builds of another project ran during the games: the frame rates below are noisier than a bench's, the shares much less so.
- "Who covers it" names the installed mod that already works on that subsystem, from its classes in the stacks and its configuration.

## What bounds each metric

| Metric | Bench figure (profiled) | Thread that bounds it |
|--------|-------------------------|------------------------|
| Chunk generation | 14.3 chunks/s | the C2ME workers: 14 082 samples, nine times the server thread's 1 505 |
| Frame rate | 56 to 104 FPS, GPU in P0 at 18 to 32 % load | the render thread (the GPU waits on it), and Sodium's meshing threads for chunks that appear |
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

Inside world generation, **about half of the workers' samples are inside a density function's `mapAll`**: the tree of density functions rebuilt each time a `NoiseChunk` is made, when it wraps the noise router (`NoiseChunk.wrap`). Each wrap looks the function up in a hash map, and the records of the tree hash and compare themselves field by field, down the whole tree: 12.4 % of the samples end in such a `hashCode` or `equals`. Computing the noise itself (`ImprovedNoise`, `PerlinNoise`) is about 10 % of the work, most of it under zfastnoise.

**Most of that time goes to `NoiseChunk`s that are not a chunk's.** JFR keeps 64 frames of a stack by default, and the recursion of `mapAll` is deeper: 98 % of its samples had their stack cut, which hid their callers. A second chunks game kept 512 frames (`2026-12-13-0230`, 15.8 chunks/s, 0.1 % of stacks cut). There, 55.4 % of the workers' samples are inside `mapAll`, and 54.1 % are under `NoiseChunk`'s constructor. Those samples, by who built the `NoiseChunk`:

| Built by | Share |
|----------|------:|
| a height query, `getBaseHeight`, from `ChunkGenerator.getFirstFreeHeight` or `getFirstOccupiedHeight` | 47.8 % |
| a column query, `getBaseColumn`, from `NetherFossilStructure.findGenerationPoint`, moogs structures' extra spawning checks and others | 22.3 % |
| the chunk itself, `NoiseChunk.forChunk` when its biomes are made | 29.8 % |

The nearest mod above the constructor: C2ME 29.9 % (its scheduling of the chunk's own path), moogs structures 28.9 %, Lithostitched 20.1 %, Structurify 13.7 %, Ice and Fire 5.3 %.

The game answers each height or column query by building a `NoiseChunk` for that one column, which rebuilds the whole tree; nothing keeps the answer. Structure mods ask many such queries for each structure they try to place, so about 38 % of the workers' time goes to rebuilding the tree for a single column. That the modded tree is larger than vanilla's is likely but was not measured.

With C2ME's density function compiler on (R-12, `docs/journal/2026-12-13-r12-density-function-compiler.md`), the chunks bench generates 3.4 times as fast on A2 (90.4 chunks/s against 26.8), and its profiled game (`2026-12-13-2235`, on A2; the shares above are A1's) has 5.2 % of the workers' samples inside `mapAll`, 4.7 % under `NoiseChunk`'s constructor. The height and column queries whole are 9.3 % of the workers (41.6 % without the compiler, on A1), of which 1.7 % rebuilds the tree and the rest computes the column with the compiled functions. What the workers do then: the noise's sampling (`ImprovedNoise`, `PerlinNoise`), about 24 %, called by the compiled functions; the biome lookups of Puffish's Biome Dither, Biolith and TerraBlender, about 13 %; zfastnoise's aquifer, 3.3 %.

## Server tick: the server thread

| Subsystem | Work share (spawn, forest, peaks) | Who runs it | Who covers it | The lever |
|-----------|-----------------------------------|-------------|---------------|-----------|
| Entities | 31 %, 30 %, 27 % | the game 30 %, the JDK 27 %; no game method above 3.4 % of it | Heatsink: Tick (other mods' handlers), Lithium | the other mods' handlers merged into `Entity` and `LivingEntity` (Apoli, Cobblemon, Ice and Fire, Thermoo, Eternal Starlight): Tick's model, not the game's code |
| Chunk data | 9.7 %, 9.3 %, 9.7 % | the game 80 % | Lithium (block collisions) | `PalettedContainer.get` is 56 % of it: block reads asked by entity ticks, each cheap; the count of calls, not the read, costs |
| World tick | 8.1 %, 8.7 %, 8.3 % | the game 30 % | none | mods' handlers on `ServerLevel` (Mekanism's post tick 15 % of it, Serene Seasons) |
| Entity AI | 6.6 %, 5.8 %, 5.7 % | the game 60 % | Lithium (AI) | spread over brains and goals |
| Chunk loading | 6.2 %, 8.8 %, 7.0 % | the game 44 %, C2ME 26 % | C2ME, ServerCore | covered; while generating (chunks bench, 10.0 %), `ChunkMap.getUpdatingChunkIfPresent` is 22 % of it |
| Registries and tags | 6.0 %, 4.8 %, 6.0 % | the game 30 %, the JDK 70 % | none | tag checks: `TagKey.equals` 48 % of it, `Holder.Reference.is` 18 %, `TagKey.hashCode` 16 %, asked by mods (Aether, The Bumblezone, Soulslike Weaponry, Scorchful) |
| Attributes | 5.6 %, 6.1 %, 4.5 % | Heatsink: Tick 36 %, libraries 31 % | Heatsink: Tick (R-2) | covered |
| Entity storage | 5.3 %, 4.8 %, 4.3 % | the game 63 % | Lithium | covered by Lithium |
| Blocks | 4.1 %, 3.2 %, 5.2 % | PassableFoliage 28 to 63 % | none | another mod's hook |

## Frame rate: the render thread and the meshing threads

Render thread:

| Subsystem | Work share (spawn, forest, peaks) | Who runs it | Who covers it | The lever |
|-----------|-----------------------------------|-------------|---------------|-----------|
| World rendering | 11.6 %, 14.0 %, 15.8 % | Farfield 37 to 45 % | Farfield, Sodium | Farfield's own: its roadmap |
| Entity rendering | 11.5 %, 9.0 %, 9.4 % | mods: Accessories, Soft Imprints, Transmog, Entity Model Features | Entity Culling, ImmediatelyFast | other mods' wrappers around entity rendering: Render's model |
| Entities (client tick) | 10.1 %, 9.9 %, 8.6 % | the game 35 %, mods | Entity Culling | spread over many mods' handlers |
| Shaders | 8.9 %, 8.4 %, 9.1 % | Iris 59 to 74 % | Iris | Iris stays the base (ADR-011) |
| Graphics calls | 7.7 %, 4.2 %, 3.7 % | the game 46 %; asked by Entity Model Features 39 % | ImmediatelyFast, Sodium | vertex writes of modded entity models |
| Chunk rendering | 5.6 %, 6.5 %, 12.5 % | Sodium 79 to 86 % | Sodium | Sodium stays the base (ADR-011) |
| Biomes | 5.4 %, 5.1 %, 4.7 % | the game 75 % | none | `BiomeManager.getBiome` (its fuzzy zoom) asked each frame by Wavify 41 % and Cosy Critters 33 %: other mods' repeated work, Render's model |
| Chunk data | 4.7 %, 5.6 %, 3.1 % | the game 60 %, C2ME 27 % | Lithium | covered by Lithium |

Sodium's meshing threads (`Chunk Render Task Executor`, forest): chunk rendering 47 % (Sodium), block models 16 % (Continuity, Sodium), blocks 17 % (`BlockState.getBlock` asked by BetterGrassify and Continuity, Charm's light emission hook, PassableFoliage), world generation 9 % (simplex noise asked by Ambient Environment, 80 % of it): other mods' work inside the mesher, Render's model.

## Start: the render thread and the main thread

- The render thread spends 58.7 % of its samples of the start in resource loading, and 74 % of that in `FilePackResources.listResources`: listing the entries of the zip resource packs, which walks a zip's whole entry list on each call. The bench's game enables 40 zip packs. Most listings are asked by mods: Cobblemon 34 % of the listing's samples, Ambient Sounds 7 %, Entity Model Features 6 %; the game's own reload 21 %. ModernFix's resource options are on; whether one of them covers zip packs is to be checked.
- The main thread spends 71 % in class loading and mixin transformation (the JDK, ASM, Mixin): not the game's code.

## World creation

The window read runs from the title screen to the world's first frame, 152 s, and holds the data packs' load, the server's start and the spawn area's generation. The server thread spends 38 % of it outside any subsystem (the JDK, AdvancedCoreInfo), 18 % in items and 14 % in biomes; the `Worker-Main` threads 63 % in world generation and 34 % in biomes. A cost paid once per world; no subject.

## The subjects it opens

Proposed in this order; the user put all four in the roadmap, in this order, as R-12 to R-15 (2026-12-13).

1. **C2ME's density function compiler in Wildcrest** (Wildcrest, not Heatsink): an A/B of `useDensityFunctionCompiler` on the chunks bench, and a check that the generated world matches. It may cover the largest cost on the map with a setting; it decides the next subject. About 30 minutes.
2. **The height queries of structure placement** (a Heatsink mod for world generation, ADR-015): about 38 % of the generation workers' time rebuilds the density function tree for one column. A narrow patch first: the answer of a height or column query depends only on the generator, the column and the heightmap type, so it can be kept and reused, or the column's `NoiseChunk` can reuse a wrapped tree. Parity checked chunk by chunk (ADR-012). The per-chunk rebuild (about 16 %) comes after. Only if subject 1 leaves them there. With subject 1's compiler on, they are 9.3 % of the workers, their tree rebuild 1.7 % (R-12): what remains is keeping a query's answer.
3. **Listing the zip resource packs at the start**: about 43 % of the render thread's start samples, mostly asked by mods. A narrow patch: an index of a zip pack's entries, built once. Before it, read whether ModernFix covers it. ADR-011 asks a subject on the start for its own line; proposed: the start's time it removes, read from the world bench's `start_s`, beyond its noise, two games on each side.
4. **Tag checks on the server thread**: 4 to 6 % of it. A record's `equals` already returns at once on the same instance, so the cost is in the misses: an immutable set's probe compares keys that only share a slot, field by field. The lever would compare tag keys by identity alone, which holds only if every key comes from `TagKey.create`, which interns them: a parity question (ADR-012) to settle before any patch, then a measure against ADR-011's 1 % line.

Seen and left to the existing models, not the game's own code: the biome lookups of Wavify and Cosy Critters and Ambient Environment's noise in the mesher (Render's model), the other mods' entity handlers (Tick's model), and Farfield's world rendering (Farfield's roadmap).
