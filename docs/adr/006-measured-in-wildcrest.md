# ADR-006 — Every patch is measured in Wildcrest's play bench

**Date**: 2026-12-07 · **Status**: accepted

A Heatsink patch exists to save time in a real pack, so its proof is a measure there: the Wildcrest instance's play bench (`tools/bench/bench.py --bench play`, its `docs/perf.md`), one game of a warm-up and three measured rounds in three scenes, the GPU in P0, before and after the patch's jar, back to back on the same machine. The JFR profile of the same bench (`--profile`, `tools/bench/profile.py`) shows the patched code's share of its thread before and after. A patch whose gain does not show there is not kept.
