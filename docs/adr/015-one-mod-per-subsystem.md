# ADR-015 — One mod per subsystem of the game; Render and Tick keep their promise

**Date**: 2026-12-09 · **Status**: accepted · **Amends**: ADR-001, its split of the mods by side

Render and Tick stay what they are: patches of the work that other mods repeat, each applied only where the targeted mod is, so either mod changes nothing in a pack that has none of its targets.

Work on the game's own code (ADR-011) does not go into them. Each subsystem of the game that Heatsink optimizes is a mod of its own under `mods/<name>/`, in the shape of ADR-001, with its own version and tags (ADR-009), created when its subject starts and named then. The experimental mod of ADR-013 is one of them.

A player installs the subsystems that help, an unstable one delays no other's release, and a mod that goes wrong is removed alone.

Rejected:

- One mod with a switch per patch, as Lithium is: one jar for the player, but one version for everything.
- The new work inside Render and Tick: two natures of patch under one promise, and their store pages to write again.
