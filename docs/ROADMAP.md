# Roadmap

All of Heatsink's planned work, in order: one section per coming version of each mod, then "Not scheduled", "Dropped" and "Released". One file and one ID sequence for both mods; each version's title names its mod. The reasons are in `docs/journal/`, the decisions in `docs/adr/`.

States: `[ ]` todo, `[~]` in progress, `[x]` done and verified, `[-]` dropped (with the reason).

## Not scheduled

- [x] R-7 The decisions of the vision for optimizing the game itself, as ADRs: its scope and depth, parity, threads, living with the performance mods, one mod per subsystem, publication (ADR-011 to ADR-016, `docs/journal/2026-12-09-vanilla-optimization-vision.md`)
- [x] R-8 A map of the game's own costs in Wildcrest
  - [x] R-8.1 The play, chunks and world benches profiled on A1
  - [x] R-8.2 The profile tool ranks by subsystem of the game, not only by mod (Wildcrest `d85f1e8`)
  - [x] R-8.3 The map: each subsystem's share of each thread, who covers it already, the lever; the subjects it opens (`docs/cost-map.md`)
- [x] R-12 C2ME's density function compiler (`useDensityFunctionCompiler`, off in Wildcrest): an A/B on the chunks bench, and the generated world read against the pack's own variation, since the pack does not decorate twice alike (`docs/cost-map.md`, subject 1)
- [ ] R-14 Listing the zip resource packs at the start, about 43 % of the render thread's start samples: an index of a zip pack's entries built once, after reading whether ModernFix covers it; its line, the world bench's `start_s` beyond its noise, two games on each side (`docs/cost-map.md`, subject 3)
- [ ] R-15 Tag checks on the server thread, 4 to 6 % of it: first the parity question of comparing tag keys by identity (ADR-012), then a measure against ADR-011's 1 % line (`docs/cost-map.md`, subject 4)
- [~] R-16 What makes Wildcrest's decoration differ at each launch from the same seed (ore blobs, trees, plants; the biomes and the terrain stay): the mod or setting that does it, and whether a world can be made reproducible for the parity checks of R-3 and R-13 (`docs/journal/2026-12-13-r12-density-function-compiler.md`, `docs/journal/2026-12-13-r16-decoration-variation.md`); remains: what still moves on nine workers with R-16.2 (about 385 blocks a compared chunk, trees and sculk most), and the biome order of the End, the Nether, the Bumblezone and Blooming Nature
  - [x] R-16.1 The cause: the biome order read by a probe (`tools/worldgen-probe`), the decoration repeating on one C2ME worker, BCLib's feature seed counter in the dimension's generator
  - [x] R-16.2 A Tick patch that keeps BCLib's feature seed counter per thread and per call, as BCLib does on one thread: on nine workers the blocks differing between two launches fall from about 8070 to about 385 a chunk (one worker: 77)
- [ ] R-19 BCLib's handler on `WorldGenRegion` (`be_alterBlockCheck`), called at each block check during world generation, about 2 % of C2ME's workers with the compiler on (R-12's profiled game): what it repeats, and a Tick patch if it repeats for nothing
- [ ] R-20 zfastnoise's aquifer (`refreshDistPosIdx`), 3.3 % of C2ME's workers with the compiler on: what it recomputes, read in its jar before any lever
- [ ] R-9 The bench moves into Heatsink, the instance as a parameter, and Wildcrest calls it; an ADR supersedes ADR-006
- [ ] R-22 The chunks bench's spread: its reference games ranged from 24.0 to 31.4 chunks/s (about 27 %, R-12), too wide for a small A/B; a fixed area generated to its end, or longer games, measured against that spread
- [ ] R-10 The benches by resource
  - [ ] R-10.1 Memory: allocation rate and garbage collection pauses
  - [ ] R-10.2 Real use: a 2560 x 1440 run, made again at each milestone
  - [ ] R-10.3 The dedicated server, with simulated players
- [ ] R-3 An integration level: a dev run that loads the targeted mods and fails when a patch does not apply, and the comparison of parity in game (the same seed and ticks, with and without a mod, give the same world state)
- [ ] R-11 The parallel tick, a research track: an experimental mod, its plan and its stop criterion
- [x] R-4 The stores: Modrinth and CurseForge projects, and a release workflow
  - [x] R-4.1 The store texts and the icons (`docs/listing/`, `docs/art/icons/`)
  - [x] R-4.2 The projects on Modrinth and CurseForge, their settings and texts entered (the user, 2026-12-07; ids in `docs/listing/README.md`)
  - [x] R-4.3 A release workflow (ADR-009)

## Dropped

- [-] R-13 The height and column queries of structure placement, 9.3 % of C2ME's workers with the compiler on: a cache of their answers would remove about 1.1 % of the workers, a per-thread cache of their one-cell `NoiseChunk`s about 0.64 % (19.5 % of the queries find their cell), both at or under ADR-011's 1 % line; two thirds of their cost is each column's own walk, which neither removes (the user, 2026-12-14; `docs/journal/2026-12-14-r13-height-queries.md`)
- [-] R-6 apoli's owner writes on each attribute read and each `getType` (`ThreadLocal.set`, about 1.2 % of Wildcrest's server thread at its spawn each): setting only when the value differs would trade the `set` for a `get`, which costs about half of it in the same profile, for a gain no one could state without a measure (the user, 2026-12-08; `docs/journal/2026-12-07-r5-apoli-slots.md`)

## Released

### Render 0.2.0 — 2026-12-16 (`render/v0.2.0`)

- [x] R-26 The release of R-23.2, Render's four patches of the render thread (Cosy Critters, Cobblemon with ModernFix, Wavify, Atmosfera), its first jar that embeds Heatsink: Core and MixinSquared: GitHub, Modrinth and CurseForge (ADR-009), as Render 0.2.0 (`docs/journal/2026-12-16-release-tick-0.3.0-render-0.2.0.md`)

### Tick 0.3.0 — 2026-12-16 (`tick/v0.3.0`)

- [x] R-17 The biome lookups of mods in world generation, about 13 % of the C2ME workers with the compiler on: Puffish's Biome Dither, Biolith's and TerraBlender's climate search; who covers them, and the lever (`docs/journal/2026-12-13-r12-density-function-compiler.md`) (`docs/journal/2026-12-14-r17-biome-lookups.md`)
  - [x] R-17.1 A Tick patch that gives Puffish's Biome Dither lookups at once where every quart they can pick from holds one biome: parity over 322 million lookups, the lookups from 9.6 % to 3.2 % of C2ME's workers; released with Tick's next version
  - [-] R-17.2 Biolith's climate search, about 8 % of C2ME's workers: dropped, no lever found (it keeps the game's warm start and searches the two nodes Biolith needs; the user, 2026-12-14)
- [x] R-21 The other mods' handlers merged into `Entity` and `LivingEntity` (Cobblemon, Ice and Fire, Thermoo, Eternal Starlight), 27 to 31 % of the server thread (`docs/cost-map.md`): a profile handler by handler at the spawn, then Tick patches where one repeats for nothing
  - [x] R-21.1 A Tick patch of apoli's handler on `Entity.getType`, which stored the entity again on each call: from 1.94 % to 0.80 % of the server thread
  - [x] R-21.2 Two Tick patches of apoli's item stack links, on each living entity's tick: the slot walk keeps the equipment's numbers for an entity that keeps the game's slots, and no inventory power is listed for an entity that holds none; from 1.79 % to 0.95 % of the server thread
  - [x] R-21.3 Three Tick patches of apoli read again at 1 ms: its pose test answered from the entity's field (0.90 % to nothing), its listing of power types answered at once for an entity that holds none (1.46 % to 0.62 %), and Tick's own check of its attribute powers through a redirect and a shared empty list (about 2.5 % to 0.79 %); a patch holds the shapes of the mod's other classes it rests on (ADR-019)
  - [x] R-21.4 The next levers read at 1 ms: a Tick patch that keeps AdditionalEntityAttributes' attribute instances on the entity for its hitbox sizes (1.31 % to about 0.9 %); the pack on Java 25 tried and impossible while Cobblemon's battle engine needs Java 21; Eternal Starlight's armor list and apoli's attribute owners tried and not kept
- [x] R-24 Heatsink: Core, the patch machinery (the shapes, the mixin plugin, the tests of the patches) once, in a library mod embedded in Render's and Tick's jars, before R-23's patches: four of them are Render's and need what only Tick has
- [x] R-23 The render thread read at 1 ms, as R-21 read the server thread: the mods' handlers and wrappers in entity rendering and in the client's tick (`docs/cost-map.md`: entity rendering 9 to 11 % of the render thread, the client's entity tick 9 to 10 %), then Render or Tick patches where one repeats work for nothing (ADR-018, ADR-019)
  - [x] R-23.1 The reading, mod by mod, Farfield by its own timers; with it, Farfield's performance lines and spark's background profiler off in Wildcrest, and ZGC ruled out against G1 at the pack's 8 GB
  - [x] R-23.2 Render's patches: Cosy Critters' moths looked for by day, Wavify's river test asked again for each neighbour, Cobblemon's item models baked on each draw under ModernFix, Atmosfera's volume settings; all four applied in a bench game (`docs/journal/2026-12-16-r23-render-patches.md`), Atmosfera's two redirects by ordinal in R-23.4's game, F3+T with Poke Balls shown
  - [x] R-23.3 Tick's patches, on both sides' threads: Accessories' slot check repeated on each question, Better Combat's weapon lookups for slots that need none, Frostiful's block read without skates; all three applied in a bench game, Accessories' kept yes the mod's own answer in every comparison (`docs/journal/2026-12-16-r23-tick-patches.md`)
  - [x] R-23.4 Their measure together (ADR-018): one profiled game before and after both jars, and the bench, spark's background profiler off; 10.4 points of the render thread and 0.7 of the server thread, each patch above 0.3 %, the bench not regressing (`docs/journal/2026-12-16-r23-measure.md`)
- [x] R-25 The release of R-17.1, R-21 and R-23.3, Tick's first jar that embeds Heatsink: Core: GitHub, Modrinth and CurseForge (ADR-009), as Tick 0.3.0 (`docs/journal/2026-12-16-release-tick-0.3.0-render-0.2.0.md`)

### Tick 0.2.0 — 2026-12-14 (`tick/v0.2.0`)

- [x] R-18 The release of R-16.2, BCLib's feature seed counted per decorating thread (ADR-017): GitHub, Modrinth and CurseForge (ADR-009), as Tick 0.2.0

### Tick 0.1.1 — 2026-12-08 (`tick/v0.1.1`)

- [x] R-5 apoli's item stack holder update on each living entity's tick, about 3.6 % of Wildcrest's server thread at its spawn
  - [x] R-5.1 What `InventoryUtil.forEachStack` repeats for nothing (apoli 2.12.0-pre.3): the slot numbers' boxing
  - [x] R-5.2 The patch: a read-only copy of the slot set, boxed once
  - [x] R-5.3 Measured in Wildcrest's play bench, before and after (ADR-006)
  - [x] R-5.4 The release: GitHub, Modrinth and CurseForge (ADR-009), as Tick 0.1.1

### Render 0.1.0 — 2026-12-07 (`render/v0.1.0`)

- [x] R-1 Lookups of absent classes on the render thread, 7 % of it at Wildcrest's spawn (Wildcrest's R-5.5)
  - [x] R-1.1 FancyMenu 3.8.1: `MCEFUtil.isMCEFLoaded`, each client tick
  - [x] R-1.2 JourneyMap 6.0.0-beta.66: the radar's Pokémon check, for each entity drawn
  - [x] R-1.3 Measured in Wildcrest's play bench, before and after (ADR-006)
  - [x] R-1.4 The release: GitHub, Modrinth and CurseForge (ADR-009)

### Tick 0.1.0 — 2026-12-07 (`tick/v0.1.0`)

- [x] R-2 Server tick costs at Wildcrest's spawn (Wildcrest's R-5.6)
  - [x] R-2.1 What apoli's attribute and type tag streams and Extra Spell Attributes' `getHealthDissolution` compute each tick, and what can be skipped or kept safely
  - [x] R-2.2 The apoli patch (Origins 1.13.0-pre.3)
  - [x] R-2.3 The Extra Spell Attributes patch (1.6.0)
  - [x] R-2.4 Measured in Wildcrest's play bench, before and after (ADR-006)
  - [x] R-2.5 The release: GitHub, Modrinth and CurseForge (ADR-009)
