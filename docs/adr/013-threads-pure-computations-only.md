# ADR-013 — Threads: pure computations off the main threads, the parallel tick apart

**Date**: 2026-12-09 · **Status**: accepted

The game ticks on the server thread and draws on the render thread; it already hands some work to worker threads (chunk generation, lighting, the building of chunk meshes). Nearly every mod assumes that its code runs on one of the two main threads.

A Heatsink mod may move a computation off a main thread only when it shares no state with the game: it works on a copy of its inputs, and its result is applied on the thread it came from. Other mods' code keeps running on the thread it expects. Work the game already does on its worker threads is not concerned: it may stay there, and be organized better.

Ticking entities, block entities or dimensions in parallel is not part of that rule. It is a research track (R-11): a mod of its own (ADR-015), experimental, off by default since it changes the order of the ticks (ADR-012), with a plan and a stop criterion written when it opens. No other mod depends on it; if it fails, the rule above stays.

Rejected:

- No thread at all: most cores stay idle in play, and the ceiling of the gain stays low.
- The parallel tick as the design everything is built on. Of the attempts known when this was decided, MCMT ticks in parallel with the mods unchanged and is known for the mods it breaks, and Folia asks every plugin to be written for it; neither was studied again for this decision, which is the track's first work. Whatever were built on a parallel tick would be to redo if the track failed, and nothing could be released before it held with a heavy pack's mods.
