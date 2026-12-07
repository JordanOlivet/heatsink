# Status

Where Heatsink stands. What comes next, in order, is in `docs/ROADMAP.md`; the reasons are in `docs/journal/`; the decisions in `docs/adr/`.

## Current state

- Bootstrapped on 2026-12-07 (`docs/journal/2026-12-07-bootstrap.md`): two Fabric 1.21.1 mods, Heatsink: Render (`mods/render`) and Heatsink: Tick (`mods/tick`), each a Gradle build with a `fabric` subproject. Render holds its first patches (R-1): FancyMenu's and JourneyMap's lookups of absent classes, answered from kept lookups, applied only where the targeted code fits (ADR-007). Tick holds its first patches (R-2): Extra Spell Attributes' health handler and apoli's attribute handler, reached through MixinSquared (ADR-008).
- The check is `uv run tools/check.py` (ADR-004), CI runs it (ADR-005).
- No release. The first patches are R-1 (Render) and R-2 (Tick), found by profiling the Wildcrest modpack; their proof is Wildcrest's play bench (ADR-006).
- The four store projects exist (ids in `docs/listing/README.md`), their texts and icons in `docs/listing/` and `docs/art/icons/`. A tag `<mod>/v<version>` publishes that mod (ADR-009); none was pushed yet.
