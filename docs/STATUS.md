# Status

Where Heatsink stands. What comes next, in order, is in `docs/ROADMAP.md`; the reasons are in `docs/journal/`; the decisions in `docs/adr/`.

## Current state

- Bootstrapped on 2026-12-07 (`docs/journal/2026-12-07-bootstrap.md`): two Fabric 1.21.1 mods, Heatsink: Render (`mods/render`) and Heatsink: Tick (`mods/tick`), each a Gradle build with a `fabric` subproject. Render holds its first patches (R-1): FancyMenu's and JourneyMap's lookups of absent classes, answered from kept lookups, applied only where the targeted code fits (ADR-007). Tick holds its first patches (R-2): Extra Spell Attributes' health handler and apoli's attribute handler, reached through MixinSquared (ADR-008).
- The check is `uv run tools/check.py` (ADR-004), CI runs it (ADR-005).
- Released on 2026-12-07: Heatsink: Render 0.1.0 and Heatsink: Tick 0.1.0 (tags `render/v0.1.0`, `tick/v0.1.0`), on GitHub, CurseForge and Modrinth, published by the release workflows (ADR-009). Their store projects await the stores' first review: Modrinth's public API answers 404 until then.
- Released on 2026-12-08: Heatsink: Tick 0.1.1 (tag `tick/v0.1.1`), on GitHub, CurseForge and Modrinth: its patch of apoli's slot walk on each living entity's tick (R-5, `docs/journal/2026-12-07-r5-apoli-slots.md`), a patch version by exception to ADR-009. Both store projects are approved on CurseForge; Wildcrest ships Render 0.1.0 and Tick 0.1.0 since 2026-12-08.
- Decided on 2026-12-09 (`docs/journal/2026-12-09-vanilla-optimization-vision.md`, ADR-011 to ADR-016): Heatsink also optimizes the game's own code, in mods of their own, one per subsystem, under rules of parity, threads and cohabitation with the performance mods. No such mod exists yet.
- Mapped on 2026-12-13 (R-8, `docs/cost-map.md`, `docs/journal/2026-12-12-r8-cost-map.md`): the game's own costs in Wildcrest, by subsystem and thread, from one profiled game of each bench. The largest is in world generation: about half the C2ME workers' time rebuilds the density function tree, mostly for the one-column height queries of structure placement; the subjects it opens are R-12 to R-15.
- Measured on 2026-12-13 (R-12, `docs/journal/2026-12-13-r12-density-function-compiler.md`): C2ME's density function compiler, off in Wildcrest, generates chunks 3.4 times as fast on A2; no biome differs, and the terrain's height and the blocks stay close to the pack's own variation, which decorates differently at each launch. With it the tree's rebuild is 5 % of the workers on A2, against 55 % without it on A1, and the height queries 9.3 %, against 41.6 %.
- The four store projects: ids in `docs/listing/README.md`, texts and icons in `docs/listing/` and `docs/art/icons/`.
