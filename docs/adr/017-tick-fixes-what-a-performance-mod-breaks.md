# ADR-017 — Tick also fixes another mod's code that a performance mod breaks

**Date**: 2026-12-14 · **Status**: accepted · **Amends**: ADR-015, whose promise for Tick (patches of the work that other mods repeat) gains a second kind of patch

BCLib keeps its feature seed counter in a field of the dimension's chunk generator. Generating one chunk at a time, that is harmless. With C2ME's parallel workers the threads race on the field, and the same seed decorates differently at each launch (R-16). Tick's patch of BCLib's handler (R-16.2) keeps the count per decorating thread. It removes no repeated work: it fixes a mod's code that a performance mod breaks.

Such a fix is Heatsink's business: ADR-014 has Heatsink live with the performance mods a pack holds, and a player who adds C2ME should not lose a reproducible world by it. Tick takes these fixes, on the server's side, in the shape of its other patches:

- a patch of another mod's handler or method, applied only where that mod is loaded and its code has the shape the fix was written against (ADR-007, ADR-008, ADR-010);
- the fix gives what the mod gives without the performance mod: BCLib's seeds as BCLib gives them on one thread, apart from rare cases that stay the same at every launch, which its journal names;
- its journal names the performance mod that exposes the fault; the fix applies whether or not that mod is installed, since it changes nothing without it.

Its store page says it, from the release that ships the first fix: Tick takes off repeated work, and fixes what a performance mod breaks in another mod.

Rejected:

- A mod of its own for these fixes ("Heatsink: Fixes"): one patch today, and a mod, a store page and a release to keep for it.
- Leaving it in Tick unwritten: two natures of patch under one promise, which ADR-015 meant to avoid.
- A fix that needs the performance mod's own code changed: that is the performance mod's to fix, and its maintainers are told.
