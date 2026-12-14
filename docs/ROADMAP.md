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
- [~] R-13 The height and column queries of structure placement: each builds a `NoiseChunk` for its column, which rebuilds the density function tree, 1.7 % of C2ME's workers with the compiler (R-12); a query that reuses a tree already wrapped for its generator, in a world generation mod (ADR-015). `NoiseChunk` is patched by C2ME, ModernFix, YUNG's API, BetterEnd, the Bumblezone and Fabric API: its plan first settles how it lives with them (ADR-014) (`docs/journal/2026-12-14-r13-height-queries.md`); remains: the user's word on dropping it, since step 1 found a cell built before for 19.5 % of the queries, about 0.64 % of the workers
- [ ] R-14 Listing the zip resource packs at the start, about 43 % of the render thread's start samples: an index of a zip pack's entries built once, after reading whether ModernFix covers it; its line, the world bench's `start_s` beyond its noise, two games on each side (`docs/cost-map.md`, subject 3)
- [ ] R-15 Tag checks on the server thread, 4 to 6 % of it: first the parity question of comparing tag keys by identity (ADR-012), then a measure against ADR-011's 1 % line (`docs/cost-map.md`, subject 4)
- [~] R-16 What makes Wildcrest's decoration differ at each launch from the same seed (ore blobs, trees, plants; the biomes and the terrain stay): the mod or setting that does it, and whether a world can be made reproducible for the parity checks of R-3 and R-13 (`docs/journal/2026-12-13-r12-density-function-compiler.md`, `docs/journal/2026-12-13-r16-decoration-variation.md`); remains: what still moves on nine workers with R-16.2 (about 385 blocks a compared chunk, trees and sculk most), and the biome order of the End, the Nether, the Bumblezone and Blooming Nature
  - [x] R-16.1 The cause: the biome order read by a probe (`tools/worldgen-probe`), the decoration repeating on one C2ME worker, BCLib's feature seed counter in the dimension's generator
  - [x] R-16.2 A Tick patch that keeps BCLib's feature seed counter per thread and per call, as BCLib does on one thread: on nine workers the blocks differing between two launches fall from about 8070 to about 385 a chunk (one worker: 77)
- [ ] R-17 The biome lookups of mods in world generation, about 13 % of the C2ME workers with the compiler on: Puffish's Biome Dither, Biolith's and TerraBlender's climate search; who covers them, and the lever (`docs/journal/2026-12-13-r12-density-function-compiler.md`)
- [ ] R-9 The bench moves into Heatsink, the instance as a parameter, and Wildcrest calls it; an ADR supersedes ADR-006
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

- [-] R-6 apoli's owner writes on each attribute read and each `getType` (`ThreadLocal.set`, about 1.2 % of Wildcrest's server thread at its spawn each): setting only when the value differs would trade the `set` for a `get`, which costs about half of it in the same profile, for a gain no one could state without a measure (the user, 2026-12-08; `docs/journal/2026-12-07-r5-apoli-slots.md`)

## Released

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
