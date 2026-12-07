# ADR-001 — Monorepo of Fabric mods, one Gradle build each

**Date**: 2026-12-07 · **Status**: accepted

One git repository holds the docs, the tools and every Heatsink mod, under `mods/<name>/`. Each mod is a standalone Gradle build whose code lives in a `fabric` subproject (`mods/render/fabric`), the shape of Krios's mods: the shared CI workflow reads the jars from `<mod>/*/build/libs`, and a second loader would be a sibling subproject.

Two mods so far, split by side: Heatsink: Render (`heatsink_render`, client only) takes work off the render thread, Heatsink: Tick (`heatsink_tick`) takes work off the server's tick. A player installs the side that helps, a dedicated server needs only Tick, and a patch that goes wrong is turned off by removing one jar.

Rejected: one repository per mod, which doubles the check, the CI and the docs of two small mods.
